package com.nextrobotics.swinefarm.tests.security

import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.google.gson.JsonPrimitive
import com.nextrobotics.swinefarm.api.client.ApiCall
import com.nextrobotics.swinefarm.api.client.AuditWorkflowApiClient
import com.nextrobotics.swinefarm.api.spec.ResponseSpec
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.core.utils.TimeText
import com.nextrobotics.swinefarm.pages.common.EdgeDevicesPage
import com.nextrobotics.swinefarm.pages.common.EdgeServicesPage
import com.nextrobotics.swinefarm.pages.common.OperationLogPage
import com.nextrobotics.swinefarm.pages.events.EventDetailPage
import com.nextrobotics.swinefarm.tests.support.WaveOneTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import java.time.Duration
import java.time.Instant

@Tag("TCSEC")
@Tag("wave1")
class AuditLogTest : WaveOneTest() {
    private data class Operation(val step: Int, val name: String, val actor: Role, val resource: String, val target: String)
    private data class Contract(
        val actionLabel: String,
        val request: String,
        val read: String,
        val field: String,
        val expected: JsonElement,
        val resultField: String?,
    )
    private data class Recovery(val key: String, val read: String, val field: String, val request: String)

    private lateinit var auditPath: String
    private lateinit var auditTitle: String
    private lateinit var auditApi: String
    private lateinit var columns: List<Int>
    private lateinit var fields: List<String>
    private lateinit var labels: Map<String, String>
    private lateinit var contracts: Map<String, Contract>
    private lateinit var recovery: List<Recovery>
    private lateinit var replacements: MutableMap<String, String>
    private val expected = mutableListOf<ExpectedOperation>()

    override fun checkPreconditions() {
        super.checkPreconditions()
        requireIsolatedDeployment(1)
        requireQaAccounts(Role.SYSTEM_ADMIN, Role.FARM_MANAGER)
        auditPath = requireConfig("SF_TC01B_AUDIT_PATH")
        auditTitle = requireConfig("SF_TC01B_AUDIT_TITLE")
        auditApi = requireConfig("SF_TC01B_AUDIT_API")
        if (!PATH.matches(auditPath) || !auditApi.startsWith("/api/") || !PATH.matches(auditApi)) {
            blocked(1, "cần đường dẫn UI/API nhật ký do dev cấp")
        }
        columns = devList("SF_WAVE1_AUDIT_COLUMNS", 10, ROW_FIELDS).map {
            it.toIntOrNull()?.takeIf { index -> index >= 0 } ?: blocked(10, "cột nhật ký phải là số từ 0")
        }
        fields = devList("SF_WAVE1_AUDIT_FIELDS", 11, ROW_FIELDS)
        if (columns.distinct().size != ROW_FIELDS || fields.distinct().size != ROW_FIELDS) {
            blocked(10, "cần sáu cột và sáu trường nhật ký khác nhau")
        }

        val plan = runCatching { JsonParser.parseString(requireConfig("SF_WAVE1_AUDIT_WORKFLOW")).asJsonObject }.getOrNull()
            ?: blocked(1, "cần hợp đồng thao tác QA ở dạng JSON")
        val bindings = objectAt(plan, "fixture", 1)
        val marker = runId
        replacements = FIXTURE_KEYS.associateWith { key -> text(bindings, key, 1) }.toMutableMap().apply {
            putAll(mapOf(
                "marker" to marker,
                "person" to "TCNK Nguoi $marker",
                "vehicle" to ("61C-2" + marker.takeLast(4)),
                "user" to "tcnk$marker@cpf.co.th",
                "batch" to "TCNK$marker",
                "note" to "Da kiem tra the $marker",
                "temporaryPassword" to requireConfig("SF_WAVE1_AUDIT_USER_PASS"),
            ))
        }
        if (replacements.getValue("admin") == replacements.getValue("manager")) {
            blocked(1, "hai tên người thực hiện trong nhật ký phải khác nhau")
        }

        labels = listOf("login", "eventNote", "eventResolve", "edgeRestart").associateWith {
            text(objectAt(plan, "labels", 1), it, 1)
        }
        val operations = objectAt(plan, "operations", 1)
        if (operations.keySet() != ACTIONS.map { it.name }.toSet()) blocked(1, "thiếu hoặc dư thao tác trong hợp đồng")
        contracts = ACTIONS.associate { action ->
            val detail = objectAt(operations, action.name, action.step)
            val request = text(detail, "request", action.step)
            val read = text(detail, "read", action.step)
            val assertValue = detail.get("expected") ?: blocked(action.step, "thiếu giá trị kiểm sau thao tác")
            if (!request.substringAfter(' ').startsWith(action.resource) || !read.startsWith("GET " + action.resource)) {
                blocked(action.step, "request và kiểm đọc phải thuộc API tài nguyên của thao tác")
            }
            if (!scoped(action, request)) blocked(action.step, "request phải có biến nhận diện chính đối tượng QA")
            val referenceField = ResponseSpec.stringField(detail, "resultId")
            if (action.name in CREATES && referenceField.isNullOrBlank()) blocked(action.step, "cần trường mã tài nguyên trả về sau tạo")
            action.name to Contract(
                text(detail, "label", action.step), request, read, text(detail, "field", action.step), assertValue, referenceField,
            )
        }

        val cleanup = objectAt(plan, "cleanup", 12)
        if (cleanup.keySet() != RESTORE_KEYS.toSet()) blocked(12, "thiếu hoặc dư hợp đồng dọn và khôi phục fixture")
        recovery = RESTORE_KEYS.map { key ->
            val detail = objectAt(cleanup, key, 12)
            val request = text(detail, "request", 12)
            val read = text(detail, "read", 12)
            val target = when (key) {
                "ppe" -> "camera"
                "counting" -> "batch"
                else -> key
            }
            if (!read.startsWith("GET /api/") || "{$target}" !in read ||
                !request.substringAfter(' ').startsWith("/api/qa/") || "{$target}" !in request) {
                blocked(12, "cần GET kiểm trạng thái và cơ chế dọn QA riêng, có phạm vi tới fixture")
            }
            Recovery(key, read, text(detail, "field", 12), request)
        }

        // Dò template trước khi tạo phiên. Các khóa Id chỉ được điền từ phản hồi tạo mới của lượt này.
        val placeholders = replacements + CREATES.associate { (it + "Id") to "fixture-id" }
        val calls = contracts.values.flatMap { listOf(it.request, it.read) } + recovery.flatMap { listOf(it.request, it.read) }
        for (template in calls) materialize(template, placeholders, JsonObject(), 1)
    }

    @Test
    @Tag("TCSEC_008") @Tag("E2ECase")
    @DisplayName("TCSEC_008 Nhật ký web và API ghi đủ thao tác, đúng người, giờ, đối tượng")
    fun TCSEC_008() {
        val admin = signInQa(Role.SYSTEM_ADMIN, 1)
        val adminToken = browserToken(admin)
        val initialRows = readAudit(adminToken, 1).mapNotNull { values(it).firstOrNull()?.takeIf(String::isNotBlank) }.toSet()
        val before = recovery.associateWith { readValue(adminToken, it.read, it.field, 1) }
        for (item in recovery) {
            val snapshot = before.getValue(item)
            onTeardown("trả fixture QA " + item.key) {
                val actual = readValue(adminToken, item.read, item.field, 12)
                if (actual != snapshot) {
                    send(adminToken, materialize(item.request, replacements, snapshot, 12), 12)
                    assertTrue(readValue(adminToken, item.read, item.field, 12) == snapshot,
                        "Bước 12: trạng thái fixture đã khớp lại giá trị ban đầu")
                }
            }
        }

        val loginTime = Instant.now()
        val manager = signInQa(Role.FARM_MANAGER, 1, isolated = true)
        record(loginTime, Role.FARM_MANAGER, labels.getValue("login"), "manager")
        val managerToken = browserToken(manager)

        for (action in ACTIONS.filter { it.step < 6 }) {
            perform(action, if (action.actor == Role.SYSTEM_ADMIN) adminToken else managerToken)
        }

        val event = manager.onSameTab(::EventDetailPage)
        event.open(replacements.getValue("event"))
        assertTrue(event.waitForContent(OPEN_LIMIT) && event.statusIs("New") &&
            event.informationValue(replacements.getValue("eventDecisionLabel")) == "Unknown",
            "Bước 6: event fixture của lượt Unknown đang ở New")
        val reason = replacements.getValue("note")
        event.clickAction("Note")
        event.fillNote(reason)
        logged("eventNote", "event", reason) { event.clickAction("Save Note") }
        assertTrue(event.waitUntil { event.noteVisible(reason) && event.statusIs("New") },
            "Bước 6: lưu đúng ghi chú, trạng thái vẫn New")
        logged("eventResolve", "event") { event.clickAction("Resolve") }
        assertTrue(event.waitForStatus("Resolved") && event.informationValue(replacements.getValue("eventDecisionLabel")) == "Unknown",
            "Bước 7: event chuyển Resolved, kết quả AI vẫn Unknown")

        for (action in ACTIONS.filter { it.step == 8 }) perform(action, managerToken)

        val edge = manager.onSameTab(::EdgeServicesPage)
        edge.navigate(EdgeDevicesPage.PATH)
        edge.openServices()
        val service = replacements.getValue("service")
        val running = replacements.getValue("serviceRunning")
        assertTrue(edge.waitUntil { edge.rowOrNull(service)?.status == running }, "Bước 9: đúng container QA đang Running")
        val original = edge.rowData(service)
        edge.openRestartConfirmation(service)
        assertTrue(edge.waitUntil { edge.confirmationInputVisible() }, "Bước 9: hộp xác nhận có ô tên container")
        logged("edgeRestart", "service") { edge.confirmRestart(service, replacements.getValue("restartConfirm")) }
        assertTrue(edge.waitUntil(60_000) {
            edge.rowOrNull(service)?.let { it.status == running && it.restartCount != original.restartCount } == true
        }, "Bước 9: container QA khởi động lại và trở về Running")

        val audit = admin.onSameTab(::OperationLogPage)
        audit.navigate(auditPath)
        assertTrue(audit.waitUntil {
            audit.headingVisible(auditTitle) && audit.rows().size >= expected.size
        }, "Bước 10: bảng nhật ký có đủ dòng để đối chiếu")
        val webRows = audit.rows().map { row -> columns.map { row.getOrNull(it).orEmpty() } }
        val apiRows = readAudit(adminToken, 11).map(::values)
        compareRows(webRows, apiRows, initialRows)
    }

    private fun perform(action: Operation, token: String) {
        val contract = contracts.getValue(action.name)
        val at = Instant.now()
        val output = send(token, materialize(contract.request, replacements, JsonObject(), action.step), action.step)
        contract.resultField?.let { key ->
            val id = ResponseSpec.stringField(output.json, key)
            assertNotNull(id, "Bước " + action.step + ": có mã tài nguyên từ phản hồi tạo mới")
            assertTrue(SAFE_ID.matches(id), "Bước " + action.step + ": mã tài nguyên hợp lệ")
            replacements[action.name + "Id"] = id
        }
        val actual = readValue(token, contract.read, contract.field, action.step)
        val wanted = resolveExpected(contract.expected, replacements)
        assertTrue(actual == wanted, "Bước " + action.step + ": server đã lưu kết quả đúng cho " + action.name)
        record(at, action.actor, contract.actionLabel, action.target)
    }

    private fun logged(label: String, target: String, note: String = "", action: () -> Unit) {
        val at = Instant.now()
        action()
        record(at, Role.FARM_MANAGER, labels.getValue(label), target, note)
    }

    private fun record(at: Instant, role: Role, label: String, target: String, note: String = "") {
        val actor = replacements.getValue(if (role == Role.SYSTEM_ADMIN) "admin" else "manager")
        expected += ExpectedOperation("", actor, at, label, replacements.getValue(target), note)
    }

    private fun compareRows(webRows: List<List<String>>, apiRows: List<List<String>>, oldIds: Set<String>) {
        val available = webRows.filter { it[0].isNotBlank() && it[0] !in oldIds }
        val ids = mutableSetOf<String>()
        for ((key, actions) in expected.groupBy { Triple(it.actor, it.operation, it.target) }) {
            val web = available.filter { Triple(it[1], it[3], it[4]) == key &&
                actions.any { action -> matches(it, action.copy(id = it[0])) } }.sortedBy { TimeText.parseInstant(it[2]) }
            assertEquals(actions.size, web.size, "Bước 10: một dòng UI cho mỗi thao tác cùng người và đối tượng")
            for ((row, action) in web.zip(actions)) {
                assertTrue(ids.add(row[0]) && matches(row, action.copy(id = row[0])),
                    "Bước 10: khớp người, giờ trong một phút, thao tác, đối tượng và ghi chú")
                val api = apiRows.singleOrNull { it[0] == row[0] }
                assertNotNull(api, "Bước 11: đúng một dòng API cùng mã với UI")
                assertTrue(matches(api, action.copy(id = row[0])) &&
                    api[1] == row[1] && api[3] == row[3] && api[4] == row[4] && api[5] == row[5] &&
                    TimeText.parseInstant(api[2]) == TimeText.parseInstant(row[2]),
                    "Bước 11: các trường nhật ký UI và API khớp nhau")
            }
        }
        assertEquals(20, ids.size, "Bước 11: đối chiếu đủ 20 thao tác của ca kiểm")
    }

    private fun readAudit(token: String, step: Int) =
        ResponseSpec.items(send(token, ApiCall("GET", auditApi, null), step).json)

    private fun values(row: JsonObject) = fields.map { ResponseSpec.stringField(row, it).orEmpty() }

    private fun readValue(token: String, template: String, field: String, step: Int): JsonElement {
        val reply = send(token, materialize(template, replacements, JsonObject(), step), step)
        val root = reply.json
        assertNotNull(root, "Bước $step: API kiểm trạng thái trả JSON")
        val selected = if (field == "@") root else field.split('.').fold(root as JsonElement?) { node, key ->
            node?.takeIf { it.isJsonObject }?.asJsonObject?.get(key)
        }
        assertNotNull(selected, "Bước $step: đọc được trường kiểm trạng thái theo hợp đồng")
        return selected
    }

    private fun send(token: String, call: ApiCall, step: Int): ApiResult =
        AuditWorkflowApiClient(token, apiOrigin).use { it.execute(call) }.also {
            assertTrue(it.status in 200..299, "Bước $step: API sản phẩm hoàn tất thao tác (HTTP " + it.status + ")")
        }

    private fun scoped(action: Operation, request: String): Boolean {
        val reference = when (action.name) {
            "personEdit", "personLock" -> "personCreateId"
            "vehicleEdit", "vehicleLock" -> "vehicleCreateId"
            "userEdit", "userDelete" -> "userCreateId"
            "countStop" -> "countStartFirstId"
            "countReset" -> "countStartSecondId"
            else -> action.target
        }
        return "{$reference}" in request
    }

    private fun materialize(template: String, given: Map<String, String>, snapshot: JsonElement, step: Int): ApiCall {
        val parts = template.trim().split(Regex("""\s+"""), limit = 3)
        if (parts.size < 2 || parts[0] !in METHODS) blocked(step, "cần method và endpoint nội bộ theo hợp đồng")
        fun render(text: String, json: Boolean) = PLACEHOLDER.replace(text) { match ->
            val key = match.groupValues[1]
            if (key == "snapshot" && json) return@replace snapshot.toString()
            val value = given[key] ?: blocked(step, "template dùng biến không có trong fixture")
            if (json) JsonPrimitive(value).toString().removeSurrounding("\"")
            else java.net.URLEncoder.encode(value, Charsets.UTF_8).replace("+", "%20")
        }
        val path = render(parts[1], false)
        if (!path.startsWith("/api/") || !PATH.matches(path)) blocked(step, "hợp đồng chỉ nhận path API QA nội bộ")
        val body = parts.getOrNull(2)?.let { render(it, true) }
        if (body != null && runCatching { JsonParser.parseString(body) }.getOrNull() == null) {
            blocked(step, "body theo hợp đồng cần JSON hợp lệ sau khi điền fixture")
        }
        if (parts[0] in setOf("PUT", "PATCH") && body == null) blocked(step, "thiếu body JSON cho thao tác ghi")
        return ApiCall(parts[0], path, body)
    }

    private fun resolveExpected(value: JsonElement, entries: Map<String, String>): JsonElement =
        if (value.isJsonPrimitive && value.asJsonPrimitive.isString) {
            JsonPrimitive(PLACEHOLDER.replace(value.asString) { match ->
                entries[match.groupValues[1]] ?: error("Hợp đồng kiểm trạng thái dùng biến chưa có")
            })
        } else value

    private fun objectAt(value: JsonObject, key: String, step: Int): JsonObject =
        value.get(key)?.takeIf { it.isJsonObject }?.asJsonObject ?: blocked(step, "thiếu khối $key trong hợp đồng")

    private fun text(value: JsonObject, key: String, step: Int): String =
        ResponseSpec.stringField(value, key)?.takeIf(String::isNotBlank) ?: blocked(step, "thiếu trường $key trong hợp đồng")

    private companion object {
        val PATH = Regex("/[A-Za-z0-9_-]+(?:/[A-Za-z0-9_-]+)*")
        val SAFE_ID = Regex("[A-Za-z0-9_-]+")
        val PLACEHOLDER = Regex("""\{([a-zA-Z][a-zA-Z0-9]*)}""")
        val METHODS = setOf("GET", "POST", "PUT", "PATCH", "DELETE")
        val FIXTURE_KEYS = listOf("admin", "manager", "operator", "camera", "countCamera", "event", "eventDecisionLabel",
            "service", "serviceRunning", "restartConfirm")
        val RESTORE_KEYS = listOf("person", "vehicle", "user", "operator", "camera", "ppe", "event", "counting")
        val CREATES = setOf("personCreate", "vehicleCreate", "userCreate", "countStartFirst", "countStartSecond")
        val ACTIONS = listOf(
            Operation(2, "personCreate", Role.FARM_MANAGER, "/api/faceid/", "person"),
            Operation(2, "personEdit", Role.FARM_MANAGER, "/api/faceid/", "person"),
            Operation(2, "personLock", Role.FARM_MANAGER, "/api/faceid/", "person"),
            Operation(3, "vehicleCreate", Role.FARM_MANAGER, "/api/vehicle-access/", "vehicle"),
            Operation(3, "vehicleEdit", Role.FARM_MANAGER, "/api/vehicle-access/", "vehicle"),
            Operation(3, "vehicleLock", Role.FARM_MANAGER, "/api/vehicle-access/", "vehicle"),
            Operation(4, "userCreate", Role.SYSTEM_ADMIN, "/api/users", "user"),
            Operation(4, "userEdit", Role.SYSTEM_ADMIN, "/api/users", "user"),
            Operation(4, "userDelete", Role.SYSTEM_ADMIN, "/api/users", "user"),
            Operation(4, "operatorPermissionEdit", Role.SYSTEM_ADMIN, "/api/permission-groups", "operator"),
            Operation(5, "cameraEdit", Role.FARM_MANAGER, "/api/cameras/", "camera"),
            Operation(5, "ppeZoneSave", Role.FARM_MANAGER, "/api/cameras/", "camera"),
            Operation(8, "countStartFirst", Role.FARM_MANAGER, "/api/pig-counting/", "batch"),
            Operation(8, "countStop", Role.FARM_MANAGER, "/api/pig-counting/", "batch"),
            Operation(8, "countStartSecond", Role.FARM_MANAGER, "/api/pig-counting/", "batch"),
            Operation(8, "countReset", Role.FARM_MANAGER, "/api/pig-counting/", "batch"),
        )
    }
}

private const val ROW_FIELDS = 6

internal data class ExpectedOperation(
    val id: String, val actor: String, val at: Instant, val operation: String, val target: String, val note: String,
)

internal fun matches(row: List<String>, operation: ExpectedOperation): Boolean {
    if (row.size != ROW_FIELDS) return false
    val at = TimeText.parseInstant(row[2]) ?: return false
    return row[0] == operation.id && row[1] == operation.actor &&
        Duration.between(at, operation.at).abs() <= Duration.ofMinutes(1) &&
        row[3] == operation.operation && row[4] == operation.target &&
        (operation.note.isEmpty() || row[5] == operation.note)
}
