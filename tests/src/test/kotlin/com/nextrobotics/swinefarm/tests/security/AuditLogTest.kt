package com.nextrobotics.swinefarm.tests.security

import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.google.gson.JsonPrimitive
import com.nextrobotics.swinefarm.api.client.ApiCall
import com.nextrobotics.swinefarm.api.client.AuditWorkflowApiClient
import com.nextrobotics.swinefarm.api.client.UserApiClient
import com.nextrobotics.swinefarm.api.spec.PermissionGroupSpec
import com.nextrobotics.swinefarm.tests.support.PermissionMatrix
import com.nextrobotics.swinefarm.api.spec.ResponseSpec
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.core.utils.TimeText
import com.nextrobotics.swinefarm.pages.common.EdgeDevicesPage
import com.nextrobotics.swinefarm.pages.common.EdgeServicesPage
import com.nextrobotics.swinefarm.pages.common.OperationLogPage
import com.nextrobotics.swinefarm.pages.common.LoginPage
import com.nextrobotics.swinefarm.pages.events.EventDetailPage
import com.nextrobotics.swinefarm.tests.support.WaveOneTest
import com.nextrobotics.swinefarm.tests.support.retryRestore
import com.nextrobotics.swinefarm.tests.support.restorationStays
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
        val read: String,
        val field: String,
        val expected: JsonElement,
        val resultField: String?,
        val targetKey: String,
    )
    private data class Recovery(val key: String, val read: String, val field: String, val request: String)

    private lateinit var auditPath: String
    private lateinit var auditTitle: String
    private lateinit var auditApi: String
    private var apiPageSize: Int = 0
    private var scanPages: Int = 0
    private lateinit var nextLabel: String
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
        val apiPath = requireConfig("SF_TC01B_AUDIT_API")
        auditApi = requireConfig("SF_WAVE1_AUDIT_PAGE_REQUEST")
        if (!PATH.matches(auditPath) || !apiPath.startsWith("/api/") || !PATH.matches(apiPath) || auditApi.substringBefore('?') != apiPath) {
            blocked(1, "cần đường dẫn UI/API nhật ký do dev cấp")
        }
        apiPageSize = requireConfig("SF_WAVE1_AUDIT_PAGE_SIZE").toIntOrNull()?.takeIf { it in 1..200 }
            ?: blocked(11, "cần kích thước trang API nhật ký từ 1 tới 200")
        scanPages = requireConfig("SF_WAVE1_AUDIT_SCAN_PAGES").toIntOrNull()?.takeIf { it in 1..20 }
            ?: blocked(10, "cần số trang tối đa của cửa sổ nhật ký từ 1 tới 20")
        nextLabel = requireConfig("SF_WAVE1_AUDIT_NEXT_LABEL")
        auditRequest(0)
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
                "description" to "QA description $marker",
                "editedDriver" to "QA Driver $marker",
                "initialUserName" to "QA Operator $marker",
                "editedUserName" to "QA Operator Updated $marker",
            ))
        }
        if (replacements.getValue("admin") == replacements.getValue("manager")) {
            blocked(1, "hai tên người thực hiện trong nhật ký phải khác nhau")
        }

        labels = listOf("login", "eventNote", "eventResolve", "edgeRestart").associateWith {
            text(objectAt(plan, "labels", 1), it, 1)
        }
        val points = replacements.getValue("ppePoints").split('|').map { pair ->
            pair.split(',').map(String::toDoubleOrNull)
        }
        if (points.size < 3 || points.distinct().size != points.size || points.any { pair ->
                pair.size != 2 || pair.any { it == null || it !in 0.05..0.95 }
            }) blocked(5, "cần ít nhất ba điểm khác nhau nằm trong ảnh PPE")
        val photo = runCatching { java.nio.file.Path.of(replacements.getValue("facePhoto")).toRealPath() }.getOrNull()
        val extension = photo?.fileName?.toString()?.substringAfterLast('.')?.lowercase()
        if (photo == null || !java.nio.file.Files.isRegularFile(photo) || extension !in setOf("png", "jpg", "jpeg")) {
            blocked(2, "chưa có ảnh người tình nguyện QA được cấp để đăng ký")
        }
        val operations = objectAt(plan, "operations", 1)
        if (operations.keySet() != ACTIONS.map { it.name }.toSet()) blocked(1, "thiếu hoặc dư thao tác trong hợp đồng")
        contracts = ACTIONS.associate { action ->
            val detail = objectAt(operations, action.name, action.step)
            val read = text(detail, "read", action.step)
            val assertValue = detail.get("expected") ?: blocked(action.step, "thiếu giá trị kiểm sau thao tác")
            if (!read.startsWith("GET " + action.resource) || !scoped(action, read)) {
                blocked(action.step, "GET phải thuộc API tài nguyên và gắn đúng đối tượng QA")
            }
            val required = REQUIRED_VALUES[action.name]
            if (required != null && assertValue != required) blocked(action.step, "hợp đồng đọc thiếu giá trị bắt buộc của thao tác")
            val referenceField = ResponseSpec.stringField(detail, "resultId")
            if (action.name in CREATES && referenceField.isNullOrBlank()) blocked(action.step, "cần trường mã tài nguyên trả về sau tạo")
            val targetKey = ResponseSpec.stringField(detail, "targetKey") ?: action.target
            if (targetKey !in allowedTargets(action)) blocked(action.step, "định danh nhật ký không thuộc đối tượng QA của thao tác")
            action.name to Contract(
                text(detail, "label", action.step), read, text(detail, "field", action.step), assertValue, referenceField, targetKey,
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
            val method = request.substringBefore(' ')
            if (method !in METHODS || method == "GET" || !read.startsWith("GET /api/") || "{$target}" !in read ||
                !request.substringAfter(' ').startsWith("/api/qa/") || "{$target}" !in request ||
                (key in setOf("operator", "camera", "ppe") && "{snapshot}" !in request)) {
                blocked(12, "cần GET kiểm trạng thái và cơ chế dọn QA riêng, có phạm vi tới fixture")
            }
            Recovery(key, read, text(detail, "field", 12), request)
        }

        // Dò template trước khi tạo phiên. Các khóa Id chỉ được điền từ phản hồi tạo mới của lượt này.
        val placeholders = replacements + CREATES.associate { (it + "Id") to "fixture-id" }
        val calls = contracts.values.map { it.read } + recovery.flatMap { listOf(it.request, it.read) }
        for (template in calls) materialize(template, placeholders, JsonObject(), 1)
    }

    @Test
    @Tag("TCSEC_008") @Tag("E2ECase")
    @DisplayName("TCSEC_008 Nhật ký web và API ghi đủ thao tác, đúng người, giờ, đối tượng")
    fun TCSEC_008() {
        val admin = signInQa(Role.SYSTEM_ADMIN, 1)
        val adminToken = browserToken(admin)
        val initialRows = readAudit(adminToken, 1, Instant.now().minusSeconds(60)).mapNotNull { values(it).firstOrNull()?.takeIf(String::isNotBlank) }.toSet()
        val before = recovery.associateWith { readValue(adminToken, it.read, it.field, 1) }
        val permissionBefore = permissionGroups(adminToken)
        for ((item, snapshot) in before) {
            if (item.key in setOf("person", "vehicle", "user", "counting")) {
                assertTrue(snapshot.isJsonNull || (snapshot.isJsonArray && snapshot.asJsonArray.size() == 0),
                    "Bước 1: định danh của lượt chưa được dùng bởi hồ sơ hay phiên khác")
            }
        }
        for (item in recovery) {
            val snapshot = before.getValue(item)
            onTeardown("trả fixture QA " + item.key) {
                retryRestore(3, log) {
                    fun restored() = runCatching { readValue(adminToken, item.read, item.field, 12) == snapshot }.getOrNull()
                    if (!restorationStays(admin, RESTORE_WINDOW, ::restored)) {
                        send(adminToken, materialize(item.request, replacements, snapshot, 12), 12)
                        assertTrue(admin.waitUntil { restored() == true } && restorationStays(admin, RESTORE_WINDOW, ::restored),
                            "Bước 12: trạng thái fixture đã khớp và giữ đúng giá trị ban đầu")
                    }
                }
            }
        }

        val loginTime = Instant.now()
        val manager = signInQa(Role.FARM_MANAGER, 1, isolated = true)
        record(loginTime, Role.FARM_MANAGER, labels.getValue("login"), "manager")
        val managerToken = browserToken(manager)

        val actions = ACTIONS.associateBy { it.name }
        val workflow = AuditWorkflowUi(admin, manager, replacements) { name, interaction ->
            val action = actions.getValue(name)
            val isAdmin = action.actor == Role.SYSTEM_ADMIN
            perform(action, if (isAdmin) admin else manager, if (isAdmin) adminToken else managerToken, interaction)
        }
        workflow.person()
        workflow.vehicle()
        workflow.account()
        val permissionAfter = permissionGroups(adminToken)
        val changed = PermissionMatrix.differences(permissionBefore, permissionAfter)
        assertTrue(changed.size == 1 && permissionValue(permissionBefore) != permissionValue(permissionAfter),
            "Bước 4: API xác nhận chỉ một quyền đã chọn của Operator thay đổi")
        workflow.camera()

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

        workflow.counting()
        assertTrue(replacements.getValue("countStartFirstId") != replacements.getValue("countStartSecondId"),
            "Bước 8: Stop và Reset thuộc hai phiên khác nhau của cùng mã lô")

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
        val since = expected.first().at.minusSeconds(60)
        var webRows = emptyList<List<String>>()
        assertTrue(audit.waitUntil(AUDIT_LIMIT) {
            audit.navigate(auditPath)
            webRows = readWeb(audit, since)
            coversOperations(webRows, expected, initialRows)
        }, "Bước 10: nhật ký UI ghi đủ các thao tác mới trong lượt")
        var apiRows = emptyList<List<String>>()
        assertTrue(audit.waitUntil(AUDIT_LIMIT) {
            apiRows = readAudit(adminToken, 11, since).map(::values)
            coversOperations(apiRows, expected, initialRows)
        }, "Bước 11: nhật ký API ghi đủ các thao tác mới trong lượt")
        compareRows(webRows, apiRows, initialRows)
    }

    private fun permissionGroups(token: String): Map<String, Map<String, String>> {
        val result = UserApiClient(token, apiOrigin).use { it.permissionGroups() }
        assertEquals(200, result.status, "Bước 4: đọc đầy đủ quyền của các nhóm")
        val groups = PermissionGroupSpec.matrices(result)
        assertNotNull(groups, "Bước 4: API trả ma trận quyền")
        return groups
    }

    private fun permissionValue(groups: Map<String, Map<String, String>>): String {
        val value = groups[AuditWorkflowUi.OPERATOR]?.get(replacements.getValue("operatorPermissionApiKey"))
        assertNotNull(value, "Bước 4: khóa API của quyền Operator đã chọn tồn tại")
        return value
    }

    private fun perform(action: Operation, view: LoginPage, token: String, interaction: () -> Unit) {
        val contract = contracts.getValue(action.name)
        val at = Instant.now()
        interaction()
        val wanted = resolveExpected(contract.expected, replacements)
        val read = materialize(contract.read, replacements, JsonObject(), action.step)
        var observed: JsonElement? = null
        assertTrue(view.waitUntil(OPEN_LIMIT) {
            val output = send(token, read, action.step)
            observed = output.json
            select(observed, contract.field) == wanted
        }, "Bước " + action.step + ": server đã lưu kết quả đúng cho " + action.name)
        contract.resultField?.let { key ->
            val id = select(observed, key)?.takeIf { it.isJsonPrimitive }?.asString
            assertNotNull(id, "Bước " + action.step + ": có mã tài nguyên mới khi đọc lại")
            assertTrue(SAFE_ID.matches(id), "Bước " + action.step + ": mã tài nguyên hợp lệ")
            replacements[action.name + "Id"] = id
        }
        record(at, action.actor, contract.actionLabel, contract.targetKey)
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
            val web = matchingAuditRows(available, key, actions)
            val apiMatches = matchingAuditRows(apiRows.filter { it[0] !in oldIds }, key, actions)
            assertEquals(web.map { it[0] }.toSet(), apiMatches.map { it[0] }.toSet(), "Bước 11: UI và API có cùng mã cho nhóm thao tác")
            assertEquals(web.size, apiMatches.size, "Bước 11: API không có dòng trùng của nhóm thao tác")
            assertEquals(actions.size, web.size, "Bước 10: một dòng UI cho mỗi thao tác cùng người và đối tượng")
            for ((row, action) in web.zip(actions)) {
                assertTrue(ids.add(row[0]) && matches(row, action.copy(id = row[0])),
                    "Bước 10: khớp người, giờ trong một phút, thao tác, đối tượng và ghi chú")
                val api = apiRows.singleOrNull { it[0] == row[0] }
                assertNotNull(api, "Bước 11: đúng một dòng API cùng mã với UI")
                assertTrue(matches(api, action.copy(id = row[0])) &&
                    api[1] == row[1] && api[3] == row[3] && api[4] == row[4] && api[5] == row[5] &&
                    sameAuditMoment(row[2], api[2]),
                    "Bước 11: các trường nhật ký UI và API khớp nhau")
            }
        }
        assertEquals(20, ids.size, "Bước 11: đối chiếu đủ 20 thao tác của ca kiểm")
    }

    private fun readWeb(audit: OperationLogPage, since: Instant): List<List<String>> {
        assertTrue(audit.waitUntil { audit.headingVisible(auditTitle) && audit.rows().isNotEmpty() },
            "Bước 10: trang nhật ký có bảng dữ liệu")
        val collected = mutableListOf<List<String>>()
        repeat(scanPages) {
            val page = audit.rows().map { row -> columns.map { row.getOrNull(it).orEmpty() } }
            collected += page
            if (nextLabel == ABSENT_NEXT || !audit.hasNextPage(nextLabel) || endsBefore(page, since)) return collected
            assertTrue(audit.openNextPage(nextLabel), "Bước 10: đọc trang nhật ký kế tiếp")
        }
        error("Bước 10: vượt số trang đã cấp trước khi đọc hết cửa sổ thao tác")
    }

    private fun readAudit(token: String, step: Int, since: Instant): List<JsonObject> {
        val collected = mutableListOf<JsonObject>()
        AuditWorkflowApiClient(token, apiOrigin).use { client ->
            repeat(scanPages) { pageIndex ->
                val response = client.execute(auditRequest(pageIndex))
                assertEquals(200, response.status, "Bước $step: GET nhật ký trả 200")
                val rows = ResponseSpec.items(response.json)
                collected += rows
                if ("{offset}" !in auditApi || rows.size < apiPageSize ||
                    ResponseSpec.total(response.json)?.let { collected.size >= it } == true ||
                    endsBefore(rows.map(::values), since)) return collected
            }
        }
        error("Bước $step: vượt số trang API đã cấp trước khi đọc hết cửa sổ thao tác")
    }

    private fun auditRequest(pageIndex: Int): ApiCall = materialize(
        "GET $auditApi", mapOf("offset" to (pageIndex * apiPageSize).toString()), JsonObject(), 11,
    )

    private fun endsBefore(rows: List<List<String>>, since: Instant): Boolean {
        val times = rows.mapNotNull { row -> auditTime(row[2]) }
        return times.size == rows.size && times.isNotEmpty() && times.zipWithNext().all { it.first >= it.second } &&
            times.last() < since
    }

    private fun values(row: JsonObject) = fields.map { ResponseSpec.stringField(row, it).orEmpty() }

    private fun readValue(token: String, template: String, field: String, step: Int): JsonElement {
        val reply = send(token, materialize(template, replacements, JsonObject(), step), step)
        val selected = select(reply.json, field)
        assertNotNull(selected, "Bước $step: đọc được trường kiểm trạng thái theo hợp đồng")
        return selected
    }

    private fun select(root: JsonElement?, field: String): JsonElement? =
        if (field == "@") root else field.split('.').fold(root) { node, key ->
            when {
                node?.isJsonObject == true -> node.asJsonObject.get(key)
                node?.isJsonArray == true -> key.toIntOrNull()?.takeIf { it in 0..<node.asJsonArray.size() }
                    ?.let { node.asJsonArray[it] }
                else -> null
            }
        }

    private fun send(token: String, call: ApiCall, step: Int): ApiResult =
        AuditWorkflowApiClient(token, apiOrigin).use { it.execute(call) }.also {
            assertTrue(it.status in 200..299, "Bước $step: API sản phẩm hoàn tất thao tác (HTTP " + it.status + ")")
        }

    private fun allowedTargets(action: Operation): Set<String> = when (action.target) {
        "person" -> setOf("person", "personCreateId")
        "vehicle" -> setOf("vehicle", "vehicleCreateId")
        "user" -> setOf("user", "userCreateId")
        "batch" -> setOf("batch", if (action.name in setOf("countStartFirst", "countStop")) "countStartFirstId" else "countStartSecondId")
        else -> setOf(action.target)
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
        return "{$reference}" in request || (action.step in 2..4 && "{"+ action.target +"}" in request)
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
        val uri = runCatching { java.net.URI(path) }.getOrNull()
        if (uri == null || uri.isAbsolute || uri.rawAuthority != null || uri.rawFragment != null ||
            !uri.rawPath.startsWith("/api/") || !PATH.matches(uri.rawPath)) {
            blocked(step, "hợp đồng chỉ nhận path API QA nội bộ")
        }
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
        const val AUDIT_LIMIT = 30_000L
        const val RESTORE_WINDOW = 3_000L
        const val ABSENT_NEXT = "absent"
        val PATH = Regex("/[A-Za-z0-9_-]+(?:/[A-Za-z0-9_-]+)*")
        val SAFE_ID = Regex("[A-Za-z0-9_-]+")
        val PLACEHOLDER = Regex("""\{([a-zA-Z][a-zA-Z0-9]*)}""")
        val METHODS = setOf("GET", "POST", "PUT", "PATCH", "DELETE")
        val FIXTURE_KEYS = listOf("admin", "manager", "operator", "camera", "countCamera", "event", "eventDecisionLabel",
            "service", "serviceRunning", "restartConfirm", "faceRole", "faceGate", "facePhoto", "faceLock", "faceLockConfirm",
            "vehicleType", "vehicleGate", "vehicleLockConfirm", "userDeleteTemplate", "userDeleteConfirm", "cancel",
            "permissionLabel", "operatorPermissionApiKey", "cameraDescriptionLabel", "ppeZone", "ppeCameraLabel", "ppeZoneReadPath", "ppePoints",
            "countZone", "countCameraLabel", "countStopConfirm", "countResetConfirm")
        val RESTORE_KEYS = listOf("person", "vehicle", "user", "operator", "camera", "ppe", "event", "counting")
        val CREATES = setOf("personCreate", "vehicleCreate", "userCreate", "countStartFirst", "countStartSecond")
        val REQUIRED_VALUES = mapOf(
            "personCreate" to JsonPrimitive("{person}"),
            "personEdit" to JsonPrimitive("{description}"),
            "vehicleCreate" to JsonPrimitive("{vehicle}"),
            "vehicleEdit" to JsonPrimitive("{editedDriver}"),
            "userCreate" to JsonPrimitive("{user}"),
            "userEdit" to JsonPrimitive("{editedUserName}"),
            "cameraEdit" to JsonPrimitive("{description}"),
            "countStop" to JsonPrimitive(true),
            "countReset" to JsonPrimitive("Cancelled"),
        )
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

internal fun coversOperations(rows: List<List<String>>, expected: List<ExpectedOperation>, oldIds: Set<String>): Boolean {
    val available = rows.filter { it.size == ROW_FIELDS && it[0].isNotBlank() && it[0] !in oldIds }
    return expected.groupBy { Triple(it.actor, it.operation, it.target) }.all { (key, actions) ->
        matchingAuditRows(available, key, actions).map { it[0] }.toSet().size >= actions.size
    }
}

private fun matchingAuditRows(rows: List<List<String>>, key: Triple<String, String, String>, actions: List<ExpectedOperation>) =
    rows.filter { Triple(it[1], it[3], it[4]) == key && actions.any { action -> matches(it, action.copy(id = it[0])) } }
        .sortedBy { auditTime(it[2]) }

private val UI_MINUTE = java.time.format.DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm")
private val UI_SECOND = java.time.format.DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm:ss")
private val SECOND_TEXT = Regex("""\d{2}:\d{2}:\d{2}""")

internal fun auditTime(value: String): Instant? {
    val text = value.trim().replace(Regex("""\s+"""), " ")
    return TimeText.parseInstant(text) ?: runCatching {
        val format = if (SECOND_TEXT.containsMatchIn(text)) UI_SECOND else UI_MINUTE
        java.time.LocalDateTime.parse(text, format).atZone(TimeText.VN_ZONE).toInstant()
    }.getOrNull()
}

internal fun sameAuditMoment(ui: String, api: String): Boolean {
    val a = auditTime(ui) ?: return false
    val b = auditTime(api) ?: return false
    val unit = if (SECOND_TEXT.containsMatchIn(ui)) java.time.temporal.ChronoUnit.SECONDS else java.time.temporal.ChronoUnit.MINUTES
    return a.truncatedTo(unit) == b.truncatedTo(unit)
}

private const val ROW_FIELDS = 6

internal data class ExpectedOperation(
    val id: String, val actor: String, val at: Instant, val operation: String, val target: String, val note: String,
)

internal fun matches(row: List<String>, operation: ExpectedOperation): Boolean {
    if (row.size != ROW_FIELDS) return false
    val at = auditTime(row[2]) ?: return false
    return row[0] == operation.id && row[1] == operation.actor &&
        Duration.between(at, operation.at).abs() <= Duration.ofMinutes(1) &&
        row[3] == operation.operation && row[4] == operation.target &&
        (operation.note.isEmpty() || row[5] == operation.note)
}
