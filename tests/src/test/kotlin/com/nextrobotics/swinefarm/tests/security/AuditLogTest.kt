package com.nextrobotics.swinefarm.tests.security

import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.nextrobotics.swinefarm.api.client.ApiCall
import com.nextrobotics.swinefarm.api.client.ConfiguredApiClient
import com.nextrobotics.swinefarm.api.spec.ResponseSpec
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.core.utils.TimeText
import com.nextrobotics.swinefarm.pages.common.LoginPage
import com.nextrobotics.swinefarm.pages.common.NavBarPage
import com.nextrobotics.swinefarm.pages.common.OperationLogPage
import com.nextrobotics.swinefarm.pages.user.PermissionGroupsPage
import com.nextrobotics.swinefarm.tests.support.BlockerTest
import com.nextrobotics.swinefarm.tests.support.HandoverEvidence
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import java.security.MessageDigest
import java.time.Duration
import java.time.Instant

@Tag("TCSEC")
@Tag("manual")
class AuditLogTest : BlockerTest() {
    override val captureSessionArtifacts = false
    private lateinit var path: String
    private lateinit var title: String
    private lateinit var endpoint: ApiCall

    override fun checkPreconditions() {
        if (EnvConfig.headless) blocked(1, "cần trình duyệt hiển thị cho người giữ tài khoản System Admin")
        path = requireConfig(AUDIT_PATH)
        title = requireConfig(AUDIT_TITLE)
        val apiPath = requireConfig(AUDIT_API)
        if (!LOCAL_PATH.matches(path) || !apiPath.startsWith("/api/") || !LOCAL_PATH.matches(apiPath)) {
            blocked(1, "cần đường dẫn web và hợp đồng GET API nội bộ do dev cung cấp")
        }
        endpoint = ApiCall("GET", apiPath, null)
    }

    @Test
    @Tag("TCSEC_008") @Tag("E2ECase")
    @DisplayName("TCSEC_008 Nhật ký web và API ghi đủ thao tác, đúng người, giờ, đối tượng")
    fun TCSEC_008() {
        val evidence = HandoverEvidence.open(testId)
        val actions = expectedOperations(evidence)
        val audit = openAdmin(10)
        assertTrue(audit.waitUntil(LIMIT) { audit.rows().isNotEmpty() }, "Bước 10: bảng nhật ký có dữ liệu")
        val uiRows = audit.rows()
        val columns = evidence.list(10, "ui.columns").map { it.toIntOrNull() ?: blocked(10, "ui.columns cần chỉ số cột từ 0") }
        val fields = evidence.list(11, "api.fields")
        assertTrue(columns.size == ROW_FIELDS && columns.distinct().size == ROW_FIELDS && columns.all { it >= 0 } &&
            fields.size == ROW_FIELDS && fields.distinct().size == ROW_FIELDS,
            "Bước 10, 11: cần ánh xạ cột và khóa đại diện cho id, người thao tác, thời gian, hành động, đối tượng và ghi chú")
        val apiRows = list(browserToken(loginPage), 11)
        for ((index, expected) in actions.withIndex()) {
            val ui = uiRows.singleOrNull { it.getOrNull(columns.first()) == expected.id }
            assertNotNull(ui, "Bước 10: một dòng web cho thao tác ${index + 1}")
            val api = apiRows.singleOrNull { string(it, fields.first()) == expected.id }
            assertNotNull(api, "Bước 11: một dòng API cùng mã cho thao tác ${index + 1}")
            val actualUi = columns.map { ui.getOrNull(it).orEmpty() }
            val actualApi = fields.map { string(api, it).orEmpty() }
            assertTrue(matches(actualUi, expected), "Bước 10: thao tác ${index + 1} khớp người, thời điểm, hành động, đối tượng và lý do")
            assertTrue(matches(actualApi, expected), "Bước 11: thao tác ${index + 1} trên API khớp bằng chứng gốc")
            assertTrue(actualUi[1] == actualApi[1] && actualUi[4] == actualApi[4] && actualUi[5] == actualApi[5] &&
                TimeText.parseInstant(actualUi[2]) == TimeText.parseInstant(actualApi[2]),
                "Bước 11: dữ liệu cùng mã trên web và API khớp")
        }
        for (setting in listOf("cameraDescription", "ppeZone", "operatorPermission")) {
            evidence.equal(12, "$setting.after", evidence.text(1, "$setting.before"))
        }
        evidence.no(12, "person.presentAfter", "vehicle.presentAfter", "user.presentAfter")
    }

    @Test
    @Tag("TCSEC_009") @Tag("SecurityPermissionCase")
    @DisplayName("TCSEC_009 Chỉ System Admin đọc được nhật ký thao tác")
    fun TCSEC_009() {
        val admin = openAdmin(1)
        assertTrue(admin.currentPath() == path && admin.rows().isNotEmpty(), "Bước 1: System Admin thấy bảng có dữ liệu")
        val users = Role.entries.drop(1).mapIndexed { index, role ->
            val step = index + 2
            val login = LoginPage(openIsolatedTab())
            login.setViewport(1440, 900)
            login.open()
            assertTrue(login.loginAndWait(credentialsOf(role), LIMIT), "Bước $step: tài khoản fixture đăng nhập được")
            val menu = login.onSameTab(::NavBarPage)
            assertTrue(login.waitUntil(LIMIT) { menu.accountCard().role == PermissionGroupsPage.GROUPS_EN[role.ordinal] },
                "Bước $step: dùng đúng nhóm trong phiên riêng")
            assertPageSettled(login, step)
            assertFalse(title in menu.menuNames(), "Bước $step: không có mục nhật ký trong sidebar")
            val audit = login.onSameTab(::OperationLogPage)
            audit.navigate(path)
            assertPageSettled(audit, step)
            assertTrue(audit.rows().isEmpty(), "Bước $step: không có dòng dữ liệu nhật ký")
            assertFalse(audit.headingVisible(title) && audit.tableVisible(), "Bước $step: không mở được bảng nhật ký")
            browserToken(login)
        }
        val allowed = list(browserToken(loginPage), 5)
        assertTrue(allowed.isNotEmpty(), "Bước 5: System Admin nhận danh sách thao tác")
        val idField = requireConfig(ID_FIELD)
        val ids = allowed.mapNotNull { string(it, idField) }
        assertTrue(ids.isNotEmpty(), "Bước 5: nhận dạng được mã nhật ký")
        for (token in users) {
            assertDenied(6, 403, send(token), idField, ids)
        }
        assertDenied(7, 401, send(null), idField, ids)
    }

    @Test
    @Tag("TCSEC_010") @Tag("SecurityPermissionCase")
    @DisplayName("TCSEC_010 Nhật ký không có điều khiển sửa xóa và bằng chứng xác nhận dữ liệu còn nguyên")
    fun TCSEC_010() {
        val audit = openAdmin(1)
        assertTrue(audit.rows().isNotEmpty(), "Bước 1: có dòng nhật ký để quan sát")
        assertPageSettled(audit, 1)
        assertTrue(audit.editOrDeleteControls().isEmpty() && !audit.bulkSelectionVisible(), "Bước 1: không có sửa, xóa hoặc chọn xóa nhiều dòng")
        val evidence = HandoverEvidence.open(testId)
        val id = evidence.text(2, "target.id")
        val field = requireConfig(ID_FIELD)
        val before = send(browserToken(loginPage))
        val oldRow = ResponseSpec.items(before.json).singleOrNull { string(it, field) == id }
        assertEquals(200, before.status, "Bước 2: đọc bản ghi nhật ký hợp lệ")
        assertNotNull(oldRow, "Bước 2: có dữ liệu đúng dòng dùng để đối chiếu")
        val total = ResponseSpec.total(before.json)
        assertNotNull(total, "Bước 2: API cho biết tổng số bản ghi")
        verifyImmutabilityReport(evidence, id, auditSnapshot(oldRow))

        val after = send(browserToken(loginPage))
        assertEquals(200, after.status, "Bước 5: đọc lại nhật ký")
        assertTrue(ResponseSpec.items(after.json).singleOrNull { string(it, field) == id } == oldRow &&
            (ResponseSpec.total(after.json) ?: -1) >= total, "Bước 5: dòng còn nguyên nội dung và tổng số dòng không giảm")
    }

    private fun openAdmin(step: Int): OperationLogPage {
        loginPage.open()
        loginPage.setViewport(1440, 900)
        log.info("Bước {}: người giữ tài khoản System Admin tự nhập thông tin xác thực.", step)
        if (!loginPage.waitUntil(180_000) {
            loginPage.hasNonBlankStoredToken() && navBar.accountCard().role == PermissionGroupsPage.GROUPS_EN.first()
        }) blocked(step, "chưa có phiên System Admin")
        return loginPage.onSameTab(::OperationLogPage).also { audit ->
            audit.navigate(path)
            assertTrue(audit.waitUntil(LIMIT) { audit.headingVisible(title) && audit.tableVisible() }, "Bước $step: đúng trang nhật ký")
        }
    }

    private fun send(token: String?): ApiResult = ConfiguredApiClient(token).use { it.send(endpoint) }

    private fun list(token: String, step: Int): List<JsonObject> {
        val response = send(token)
        assertEquals(200, response.status, "Bước $step: API đọc nhật ký trả 200")
        return ResponseSpec.items(response.json)
    }

    private fun assertDenied(step: Int, status: Int, result: ApiResult, idField: String, existingIds: List<String>) {
        assertEquals(status, result.status, "Bước $step: API quyền đọc nhật ký")
        val json = result.json
        assertTrue(ResponseSpec.items(json).isEmpty() &&
            !ResponseSpec.hasKeyMatching(json, Regex("^" + Regex.escape(idField) + "$")) &&
            (json == null || existingIds.none { ResponseSpec.hasValue(json, it) }),
            "Bước $step: phản hồi lỗi không chứa dữ liệu nhật ký")
    }

    private companion object {
        const val AUDIT_PATH = "SF_TC01B_AUDIT_PATH"
        const val AUDIT_TITLE = "SF_TC01B_AUDIT_TITLE"
        const val AUDIT_API = "SF_TC01B_AUDIT_API"
        const val ID_FIELD = "SF_TC01B_AUDIT_ID_FIELD"
        const val LIMIT = 10_000L
        val LOCAL_PATH = Regex("/[A-Za-z0-9/_-]+")
    }
}

private const val ROW_FIELDS = 6

internal data class ExpectedOperation(
    val id: String, val actor: String, val at: Instant, val operation: String, val target: String, val note: String,
)

private val OPERATION_GROUPS = listOf(
    1 to listOf("login"),
    2 to listOf("personCreate", "personEdit", "personLock"),
    3 to listOf("vehicleCreate", "vehicleEdit", "vehicleLock"),
    4 to listOf("userCreate", "userEdit", "userDelete", "operatorPermissionEdit"),
    5 to listOf("cameraEdit", "ppeZoneSave"),
    6 to listOf("eventNote"),
    7 to listOf("eventResolve"),
    8 to listOf("countStartFirst", "countStop", "countStartSecond", "countReset"),
    9 to listOf("edgeRestart"),
)

internal fun expectedOperations(evidence: HandoverEvidence): List<ExpectedOperation> {
    val marker = evidence.text(1, "operation.marker")
    evidence.check(1, "operation.marker", marker.matches(Regex("[0-9]{14}")))
    val expectedTargets = mapOf(
        "person" to "TCNK Nguoi $marker",
        "vehicle" to ("61C-2" + marker.takeLast(4)),
        "user" to "tcnk$marker@cpf.co.th",
        "count" to "TCNK$marker",
    )
    evidence.equal(6, "eventNote.reason", "Da kiem tra the $marker")
    val adminIdentity = evidence.text(1, "admin.actor")
    val managerIdentity = evidence.text(1, "manager.actor")
    evidence.check(1, "actor", adminIdentity != managerIdentity)
    val actions = OPERATION_GROUPS.flatMap { (step, codes) ->
        codes.map { code ->
            ExpectedOperation(
                evidence.text(step, "$code.id"),
                if (step == 4) adminIdentity else managerIdentity,
                evidence.moment(step, "$code.at"),
                evidence.text(step, "$code.action"),
                evidence.text(step, "$code.target"),
                if (code == "eventNote") evidence.text(step, "eventNote.reason") else "",
            )
        }
    }
    for ((prefix, expected) in expectedTargets) {
        OPERATION_GROUPS.flatMap { it.second }.filter { it.startsWith(prefix) }.forEach { code ->
            evidence.equal(10, "$code.target", expected)
        }
    }
    evidence.equal(10, "eventResolve.target", evidence.text(6, "eventNote.target"))
    evidence.equal(10, "ppeZoneSave.target", evidence.text(5, "cameraEdit.target"))
    evidence.check(10, "operation.id", actions.map { it.id }.distinct().size == actions.size)
    evidence.check(10, "operation.at", actions.zipWithNext().all { (first, second) -> first.at <= second.at })
    evidence.equal(6, "eventNote.status", "New")
    evidence.equal(7, "eventResolve.status", "Resolved")
    evidence.equal(7, "eventResolve.decision", "Unknown")
    evidence.yes(8, "countStop.saved")
    evidence.equal(8, "countReset.status", "Cancelled")
    evidence.equal(9, "edgeRestart.status", "Running")
    return actions
}

internal fun matches(row: List<String>, operation: ExpectedOperation): Boolean {
    if (row.size != ROW_FIELDS) return false
    val at = TimeText.parseInstant(row[2]) ?: return false
    return row[0] == operation.id && row[1] == operation.actor &&
        Duration.between(at, operation.at).abs() <= Duration.ofMinutes(1) &&
        row[3] == operation.operation && row[4] == operation.target &&
        (operation.note.isEmpty() || row[5] == operation.note)
}

internal fun verifyImmutabilityReport(evidence: HandoverEvidence, id: String, currentSnapshot: String) {
    for (role in Role.entries) {
        evidence.equal(3, "edit.${role.name}.target", id)
        evidence.equal(4, "delete.${role.name}.target", id)
        for ((step, kind) in listOf(3 to "edit", 4 to "delete")) {
            val key = "$kind.${role.name}.status"
            evidence.check(step, key, evidence.number(step, key) in setOf(403L, 404L, 405L))
        }
    }
    evidence.equal(2, "before.status", "200")
    evidence.equal(5, "after.status", "200")
    evidence.equal(2, "before.id", id)
    evidence.equal(5, "after.id", id)
    evidence.equal(2, "before.snapshot", currentSnapshot)
    evidence.equal(5, "after.snapshot", currentSnapshot)
    evidence.check(5, "after.total", evidence.number(2, "before.total") > 0 &&
        evidence.number(5, "after.total") >= evidence.number(2, "before.total"))
}

internal fun auditSnapshot(record: JsonObject): String = MessageDigest.getInstance("SHA-256")
    .digest(canonicalJson(record).toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }

private fun canonicalJson(value: JsonElement): String = when {
    value.isJsonObject -> value.asJsonObject.entrySet().sortedBy { it.key }.joinToString(",", "{", "}") { entry ->
        com.google.gson.JsonPrimitive(entry.key).toString() + ":" + canonicalJson(entry.value)
    }
    value.isJsonArray -> value.asJsonArray.joinToString(",", "[", "]", transform = ::canonicalJson)
    else -> value.toString()
}

private fun string(record: JsonObject, key: String): String? = record.get(key)?.takeIf { it.isJsonPrimitive }?.asString
