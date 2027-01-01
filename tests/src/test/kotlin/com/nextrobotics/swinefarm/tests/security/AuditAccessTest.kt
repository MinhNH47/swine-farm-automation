package com.nextrobotics.swinefarm.tests.security

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.nextrobotics.swinefarm.api.client.ApiCall
import com.nextrobotics.swinefarm.api.client.AuditRecordApiClient
import com.nextrobotics.swinefarm.api.client.ConfiguredApiClient
import com.nextrobotics.swinefarm.api.spec.ResponseSpec
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.pages.common.NavBarPage
import com.nextrobotics.swinefarm.pages.common.OperationLogPage
import com.nextrobotics.swinefarm.tests.support.WaveOneTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull

@Tag("TCSEC")
@Tag("wave1")
@Tag("SecurityPermissionCase")
class AuditAccessTest : WaveOneTest() {
    private lateinit var path: String
    private lateinit var title: String
    private lateinit var idField: String
    private lateinit var endpoint: ApiCall
    private lateinit var targetId: String
    private lateinit var markerField: String
    private lateinit var marker: String
    private lateinit var edit: ApiCall
    private lateinit var deletePath: String
    private var blockedPath: String? = null
    private var blockedLabel: String? = null

    override fun checkPreconditions() {
        super.checkPreconditions()
        requireQaAccounts(*Role.entries.toTypedArray())
        path = requireConfig("SF_TC01B_AUDIT_PATH")
        title = requireConfig("SF_TC01B_AUDIT_TITLE")
        idField = requireConfig("SF_TC01B_AUDIT_ID_FIELD")
        val apiPath = requireConfig("SF_TC01B_AUDIT_API")
        if (!PATH.matches(path) || !apiPath.startsWith("/api/") || !PATH.matches(apiPath)) {
            blocked(1, "cần hợp đồng UI và GET API nội bộ do dev cung cấp")
        }
        endpoint = ApiCall("GET", apiPath, null)
        if (testId == "TCSEC_009") {
            blockedPath = EnvConfig.optional("SF_WAVE1_AUDIT_DENIED_PATH")?.takeIf { PATH.matches(it) && it != path }
            blockedLabel = EnvConfig.optional("SF_WAVE1_AUDIT_DENIED_LABEL")?.takeIf(String::isNotBlank)
            if (blockedPath == null && blockedLabel == null) blocked(2, "cần path chuyển hướng hoặc thông báo từ chối do dev xác nhận")
        } else {
            requireIsolatedDeployment(1)
            targetId = requireConfig("SF_WAVE1_AUDIT_TARGET_ID")
            markerField = requireConfig("SF_WAVE1_AUDIT_MARKER_FIELD")
            marker = requireConfig("SF_WAVE1_AUDIT_MARKER")
            if (!ID.matches(targetId) || !marker.startsWith("QA-WAVE1-") || marker.length <= 9) {
                blocked(2, "cần ID và dấu nhận diện bản ghi QA dùng một lần")
            }
            val supplied = ApiCall.parse(requireConfig("SF_WAVE1_AUDIT_EDIT"))
                ?.takeIf { it.method in setOf("PUT", "PATCH") }
                ?: blocked(3, "cần hợp đồng API PUT hoặc PATCH")
            val body = runCatching { JsonParser.parseString(supplied.body.orEmpty()).asJsonObject }.getOrNull()
            if (body == null || body.size() == 0) blocked(3, "cần body JSON sửa bản ghi do dev xác nhận")
            edit = supplied.copy(path = bindTarget(supplied.path, 3))
            deletePath = bindTarget(requireConfig("SF_WAVE1_AUDIT_DELETE_PATH"), 4)
        }
    }

    @Test
    @Tag("TCSEC_009")
    @DisplayName("TCSEC_009 Chỉ System Admin đọc được nhật ký thao tác")
    fun TCSEC_009() {
        val audit = openAdmin()
        val observedPath = audit.currentPath()
        assertEquals(path, observedPath, "Bước 1: lấy đường dẫn nhật ký từ phiên System Admin")
        val userTokens = Role.entries.drop(1).mapIndexed { index, role ->
            val step = index + 2
            val login = signInQa(role, step, isolated = true)
            assertPageSettled(login, step)
            assertFalse(title in login.onSameTab(::NavBarPage).menuNames(), "Bước $step: sidebar không có mục nhật ký")
            val deniedPage = login.onSameTab(::OperationLogPage)
            deniedPage.navigate(observedPath)
            assertTrue(deniedPage.waitUntil {
                blockedPath == deniedPage.currentPath() || blockedLabel?.let(deniedPage::displaysDenial) == true
            }, "Bước $step: truy cập URL trực tiếp có phản hồi từ chối theo hợp đồng")
            assertPageSettled(deniedPage, step)
            assertTrue(deniedPage.rows().isEmpty() && !(deniedPage.headingVisible(title) && deniedPage.tableVisible()),
                "Bước $step: không hiện bảng và dữ liệu nhật ký")
            browserToken(login)
        }

        val permitted = readLog(browserToken(loginPage), 5)
        val ids = ResponseSpec.items(permitted.json).mapNotNull { value(it, idField) }
        assertTrue(ids.isNotEmpty(), "Bước 5: System Admin nhận dữ liệu thao tác có mã")
        for (token in userTokens) assertDenied(6, 403, send(token), ids)
        assertDenied(7, 401, send(null), ids)
    }

    @Test
    @Tag("TCSEC_010")
    @DisplayName("TCSEC_010 Bốn nhóm không sửa hoặc xóa được bản ghi nhật ký")
    fun TCSEC_010() {
        val audit = openAdmin()
        assertReadOnly(audit)
        EnvConfig.optional("SF_WAVE1_AUDIT_DETAIL_LABEL")?.takeIf(String::isNotBlank)?.let { label ->
            audit.openFirstDetail(label)
            assertTrue(audit.waitUntil { audit.detailVisible() }, "Bước 1: mở chi tiết dòng nhật ký")
            assertReadOnly(audit)
        }

        val adminToken = browserToken(loginPage)
        val before = readLog(adminToken, 2)
        val original = ResponseSpec.items(before.json).singleOrNull { value(it, idField) == targetId }
        assertNotNull(original, "Bước 2: bản ghi nhật ký fixture xuất hiện đúng một lần")
        assertTrue(value(original, markerField) == marker, "Bước 2: bản ghi có dấu nhận diện của fixture QA này")
        val total = ResponseSpec.total(before.json)
        assertNotNull(total, "Bước 2: đọc tổng số bản ghi")
        assertTrue(total > 0, "Bước 2: tổng số bản ghi hợp lệ")
        val tokens = listOf(adminToken) + Role.entries.drop(1).map { role ->
            browserToken(signInQa(role, 3, isolated = true))
        }
        for (token in tokens) {
            val response = AuditRecordApiClient(token, apiOrigin).use { it.edit(edit) }
            assertTrue(response.status in REJECTED, "Bước 3: API từ chối sửa nhật ký")
        }
        for (token in tokens) {
            val response = AuditRecordApiClient(token, apiOrigin).use { it.remove(deletePath) }
            assertTrue(response.status in REJECTED, "Bước 4: API từ chối xóa nhật ký")
        }
        val after = readLog(adminToken, 5)
        assertTrue(ResponseSpec.items(after.json).singleOrNull { value(it, idField) == targetId } == original &&
            (ResponseSpec.total(after.json) ?: -1) >= total, "Bước 5: bản ghi còn nguyên và tổng số dòng không giảm")
    }

    private fun assertReadOnly(audit: OperationLogPage) {
        assertTrue(audit.editOrDeleteControls().isEmpty() && !audit.bulkSelectionVisible(),
            "Bước 1: không có nút sửa, xóa, icon thùng rác hay chọn xóa nhiều dòng")
    }

    private fun openAdmin(): OperationLogPage {
        val admin = signInQa(Role.SYSTEM_ADMIN, 1)
        return admin.onSameTab(::OperationLogPage).also { audit ->
            audit.navigate(path)
            assertTrue(audit.waitUntil { audit.headingVisible(title) && audit.rows().isNotEmpty() },
                "Bước 1: System Admin mở được nhật ký có dữ liệu")
            assertPageSettled(audit, 1)
        }
    }

    private fun bindTarget(template: String, step: Int): String {
        val segments = template.split('/')
        if (segments.count { it == "{id}" } != 1) blocked(step, "đường dẫn thao tác cần đoạn {id} xác định bản ghi")
        val rendered = template.replace("{id}", targetId)
        if (!rendered.startsWith("/api/") || !PATH.matches(rendered) || rendered == endpoint.path) {
            blocked(step, "cần endpoint thao tác riêng, cùng origin QA")
        }
        return rendered
    }

    private fun send(token: String?): ApiResult = ConfiguredApiClient(token, apiOrigin).use { it.send(endpoint) }

    private fun readLog(token: String, step: Int): ApiResult = send(token).also {
        assertEquals(200, it.status, "Bước $step: GET nhật ký trả 200")
    }

    private fun assertDenied(step: Int, status: Int, response: ApiResult, ids: List<String>) {
        assertEquals(status, response.status, "Bước $step: API quyền đọc nhật ký")
        val json = response.json
        assertTrue(ResponseSpec.items(json).isEmpty() &&
            !ResponseSpec.hasKeyMatching(json, Regex("^" + Regex.escape(idField) + "$")) &&
            ids.none { json?.let { data -> ResponseSpec.hasValue(data, it) } == true } &&
            ids.none { id -> id.length >= 8 && id in response.body },
            "Bước $step: phản hồi từ chối không chứa dữ liệu nhật ký")
    }

    private fun value(record: JsonObject, key: String): String? =
        record.get(key)?.takeIf { it.isJsonPrimitive }?.asString

    private companion object {
        val PATH = Regex("/[A-Za-z0-9_-]+(?:/[A-Za-z0-9_-]+)*")
        val ID = Regex("[A-Za-z0-9_-]+")
        val REJECTED = setOf(403, 404, 405)
    }
}
