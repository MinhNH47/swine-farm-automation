package com.nextrobotics.swinefarm.tests.pig

import com.google.gson.JsonParser
import com.google.gson.JsonElement
import com.nextrobotics.swinefarm.api.client.ApiCall
import com.nextrobotics.swinefarm.api.client.ConfiguredApiClient
import com.nextrobotics.swinefarm.api.spec.ResponseSpec
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.pages.common.PigCountingHistoryPage
import com.nextrobotics.swinefarm.pages.pig.PigConfirmationFormPage
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage
import com.nextrobotics.swinefarm.tests.support.WaveOneTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

@Tag("TCPIG")
@Tag("wave1")
@Tag("E2ECase")
class PigConfirmationLiveTest : WaveOneTest() {
    private val history = PigCountingHistoryPage()
    private val form = PigConfirmationFormPage()
    private lateinit var sessions: List<String>
    private lateinit var runCode: String
    private lateinit var columns: Map<String, String>
    private lateinit var fields: Map<String, String>
    private lateinit var actions: Map<String, String>
    private lateinit var layoutSelector: String
    private lateinit var layout: List<String>
    private lateinit var createForCancelled: ApiCall
    private lateinit var lookupPath: String
    private lateinit var lookupArray: String
    private lateinit var formIdField: String
    private lateinit var sessionIdField: String
    private var sourceLookup: String? = null
    private var sourceFields: Map<String, String>? = null
    private var rejectedStatus: Int = 0

    override fun checkPreconditions() {
        super.checkPreconditions()
        requireIsolatedDeployment(1)
        requireQaAccounts(Role.SYSTEM_ADMIN)
        runCode = requireConfig("SF_TCPIG_FORM_RUN")
        if (!runCode.matches(Regex("[0-9]{14}"))) blocked(1, "SF_TCPIG_FORM_RUN cần mã yyyymmddhhmmss")
        sessions = (1..4).map { requireConfig("SF_WAVE1_PIG_P" + it) }
        if (sessions.distinct().size != 4 || sessions.any { !SAFE_ID.matches(it) }) {
            blocked(1, "cần bốn mã phiên hợp lệ và khác nhau")
        }
        columns = mapping("SF_WAVE1_PIG_HISTORY_COLUMNS", SESSION_FIELDS + "status", 2)
        fields = mapping("SF_WAVE1_PIG_FORM_FIELDS", SESSION_FIELDS + listOf("status", "driver", "plate"), 2)
        if (columns.values.map(String::uppercase).toSet().size != columns.size || fields.values.toSet().size != fields.size) {
            blocked(2, "mỗi trường phiên cần cột hoặc selector riêng")
        }
        actions = mapping("SF_WAVE1_PIG_FORM_LABELS", listOf("create", "open", "save", "close", "pending", "stopped"), 1)
        layoutSelector = requireConfig("SF_WAVE1_PIG_LAYOUT_SELECTOR")
        layout = requireConfig("SF_TCPIG_027_CP_LAYOUT").split('|').map(String::trim)
        if (layout.any(String::isEmpty)) blocked(5, "cần thứ tự nhãn theo mẫu CP")
        lookupPath = requireConfig("SF_WAVE1_PIG_FORM_LOOKUP")
        if (!lookupPath.contains("{id}") || !formPath(lookupPath.replace("{id}", sessions.last()))) {
            blocked(8, "cần GET danh sách biểu mẫu của đúng một phiên trên API Pig Counting")
        }
        lookupArray = requireConfig("SF_WAVE1_PIG_FORM_ARRAY")
        formIdField = requireConfig("SF_WAVE1_PIG_FORM_ID_FIELD")
        sessionIdField = requireConfig("SF_WAVE1_PIG_FORM_SESSION_FIELD")
        val template = ApiCall.parse(requireConfig("SF_WAVE1_PIG_CREATE_FORM"))
            ?.takeIf { it.method == "POST" && ("{id}" in it.path || "{id}" in it.body.orEmpty()) }
            ?: blocked(8, "cần hợp đồng POST tạo biểu mẫu do dev cấp")
        createForCancelled = template.with(mapOf("id" to sessions.last()))
        if (!formPath(createForCancelled.path) || createForCancelled.path == "/api/pig-counting/sessions" ||
            (createForCancelled.body != null && runCatching { JsonParser.parseString(createForCancelled.body).isJsonObject }.getOrNull() != true)) {
            blocked(8, "cần POST biểu mẫu và body đúng hợp đồng nội bộ")
        }
        val source = EnvConfig.optional("SF_WAVE1_PIG_SESSION_LOOKUP")?.takeIf(String::isNotBlank)
        if (source != null) {
            if (!source.contains("{id}") || !formPath(source.replace("{id}", sessions.first()))) {
                blocked(2, "cần API chi tiết phiên nội bộ nhận đúng mã phiên")
            }
            sourceLookup = source
            sourceFields = mapping("SF_WAVE1_PIG_SESSION_FIELDS", SESSION_FIELDS, 2)
        }
        rejectedStatus = requireConfig("SF_TCPIG_027_CREATE_ERROR").toIntOrNull()?.takeIf { it in 400..499 }
            ?: blocked(8, "cần mã HTTP 4xx do dev chốt")
    }

    @Test
    @Tag("TCPIG_027")
    @DisplayName("TCPIG_027 Lập biểu mẫu cho phiên đã chốt và từ chối phiên đang chờ hoặc đã hủy")
    fun TCPIG_027() {
        val login = signInQa(Role.SYSTEM_ADMIN, 1)
        val token = browserToken(login)
        val (p1, p2, p3, p4) = sessions
        history.navigate(PigCountingPage.PATH)
        history.openHistory()
        assertTrue(history.waitForTable() && history.waitUntil { sessions.all { history.sessionFields(it) != null } },
            "Bước 1: tìm đủ bốn dòng phiên QA ở Counting History")
        val rows = sessions.associateWith { id ->
            history.sessionFields(id) ?: error("Bước 1: mất dòng phiên fixture")
        }
        fun value(id: String, key: String) = rows.getValue(id)[columns.getValue(key).uppercase()]
            ?: blocked(1, "Counting History cần cột $key để nhận dạng bốn phiên")
        assertTrue(sessions.all { runCode in value(it, "batch") }, "Bước 1: bốn phiên thuộc mã chạy riêng")
        val statuses = sessions.associateWith { value(it, "status") }
        assertEquals(listOf("Matched", "Discrepancy", actions.getValue("stopped"), "Cancelled"),
            sessions.map(statuses::getValue), "Bước 1: đúng trạng thái bốn phiên đã cấp")
        val p2Visible = SESSION_FIELDS.mapNotNull { key ->
            rows.getValue(p2)[columns.getValue(key).uppercase()]?.let { key to it }
        }.toMap()
        assertTrue(sessions.all { findForms(token, it, 1).isEmpty() },
            "Bước 1: cả bốn phiên chưa có biểu mẫu trước khi thử")

        val required = SESSION_FIELDS.toSet() - p2Visible.keys
        val p2Fields = if (required.isEmpty()) p2Visible else sessionSource(token, p2, required) + p2Visible
        val expected = SESSION_FIELDS.map(p2Fields::getValue)
        openForm(p2, "create", 1)
        assertPending(1)
        assertTrue(expected.none(String::isBlank) && read("direction", 2) == "Outbound",
            "Bước 2: P2 chiều xuất có đủ dữ liệu phiên")
        assertEquals(expected, SESSION_FIELDS.map { read(it, 2) }, "Bước 2: đủ mười hai trường khớp phiên P2")
        for (key in listOf("aiCount", "difference")) {
            val original = read(key, 3)
            val replacement = if (original == "987654") "987653" else "987654"
            assertTrue(form.tryReplaceNumber(fields.getValue(key), replacement), "Bước 3: ô $key giữ nguyên khi thử gõ số khác")
        }
        val p2Form = save(token, p2, 4)
        assertPending(4)

        form.click(actions.getValue("close"))
        assertTrue(form.waitUntil { !form.isOpen() }, "Bước 5: đã đóng biểu mẫu")
        openForm(p2, "open", 5)
        assertEquals(p2Form, findForms(token, p2, 5).singleOrNull(), "Bước 5: mở lại đúng biểu mẫu P2")
        assertEquals(listOf(DRIVER, PLATE), listOf(read("driver", 5), read("plate", 5)), "Bước 5: giữ tên tài xế và biển số")
        assertEquals(expected, SESSION_FIELDS.map { read(it, 5) }, "Bước 5: giữ các trường từ phiên")
        assertEquals(layout, form.layout(layoutSelector), "Bước 5: thứ tự nhóm và trường khớp mẫu CP")
        form.click(actions.getValue("close"))
        assertTrue(form.waitUntil { !form.isOpen() }, "Bước 6: đóng biểu mẫu P2")

        openForm(p1, "create", 6)
        assertEquals(listOf("Inbound", "0", ""), listOf("direction", "difference", "reason").map { read(it, 6) },
            "Bước 6: P1 chiều nhập, chênh lệch 0 và lý do trống")
        assertTrue(save(token, p1, 6) != p2Form, "Bước 6: lưu P1 thành biểu mẫu riêng")
        assertPending(6)
        form.click(actions.getValue("close"))
        assertTrue(form.waitUntil { !form.isOpen() }, "Bước 6: đóng biểu mẫu P1 sau lưu")
        openForm(p1, "open", 6)
        assertEquals(listOf("Inbound", "0", ""), listOf("direction", "difference", "reason").map { read(it, 6) },
            "Bước 6: P1 giữ giá trị sau khi mở lại")
        form.click(actions.getValue("close"))
        assertTrue(form.waitUntil { !form.isOpen() }, "Bước 7: trở lại bảng Counting History")
        for (session in listOf(p3, p4)) {
            assertTrue(history.waitUntil { history.sessionFields(session) != null }, "Bước 7: tìm lại đúng dòng phiên")
            val status = history.sessionFields(session)?.get(columns.getValue("status").uppercase())
            assertEquals(statuses.getValue(session), status, "Bước 7: phiên vẫn chưa chốt hoặc đã hủy")
            assertFalse(history.sessionActionEnabled(session, actions.getValue("create")),
                "Bước 7: phiên chưa chốt và phiên đã hủy không có thao tác lập biểu mẫu khả dụng")
        }

        val rejection = ConfiguredApiClient(token, apiOrigin).use { it.send(createForCancelled) }
        val after = findForms(token, p4, 8)
        org.junit.jupiter.api.Assertions.assertAll(
            { assertEquals(rejectedStatus, rejection.status, "Bước 8: POST từ chối lập biểu mẫu cho P4") },
            { assertTrue(after.isEmpty(), "Bước 8: GET xác nhận P4 vẫn không có biểu mẫu") },
        )
    }

    private fun save(token: String, session: String, step: Int): String {
        form.fill(fields.getValue("driver"), DRIVER)
        form.fill(fields.getValue("plate"), PLATE)
        form.click(actions.getValue("save"))
        var result: List<String> = emptyList()
        assertTrue(form.waitUntil {
            result = findForms(token, session, step)
            result.isNotEmpty()
        }, "Bước $step: server ghi biểu mẫu")
        return result.singleOrNull() ?: error("Bước $step: server cần ghi đúng một biểu mẫu")
    }

    private fun openForm(session: String, action: String, step: Int) {
        val label = actions.getValue(action)
        assertTrue(history.waitUntil { history.sessionActionEnabled(session, label) }, "Bước $step: thao tác đúng dòng phiên")
        history.openSessionAction(session, label)
        assertTrue(form.waitUntil { form.isOpen() }, "Bước $step: hộp biểu mẫu mở")
    }

    private fun assertPending(step: Int) =
        assertEquals(actions.getValue("pending"), read("status", step), "Bước $step: biểu mẫu chờ xác nhận")

    private fun read(key: String, step: Int): String =
        form.value(fields.getValue(key)) ?: error("Bước $step: thiếu đúng một trường biểu mẫu $key")

    private fun findForms(token: String, session: String, step: Int): List<String> {
        val path = lookupPath.replace("{id}", session)
        val response = ConfiguredApiClient(token, apiOrigin).use { it.send(ApiCall("GET", path, null)) }
        assertEquals(200, response.status, "Bước $step: GET biểu mẫu của phiên trả 200")
        val array = if (lookupArray == "@") response.json else response.json?.takeIf { it.isJsonObject }
            ?.asJsonObject?.get(lookupArray)
        assertTrue(array?.isJsonArray == true, "Bước $step: GET biểu mẫu có mảng được khai báo")
        return ResponseSpec.items(array).map { item ->
            assertEquals(session, ResponseSpec.stringField(item, sessionIdField), "Bước $step: biểu mẫu thuộc đúng phiên")
            ResponseSpec.stringField(item, formIdField)?.takeIf(String::isNotBlank)
                ?: error("Bước $step: thiếu mã biểu mẫu")
        }.also { assertEquals(array?.asJsonArray?.size(), it.size, "Bước $step: tất cả phần tử tuân thủ schema") }
    }

    private fun sessionSource(token: String, id: String, missing: Set<String>): Map<String, String> {
        if ("status" in missing) blocked(2, "thiếu cột status ở Counting History")
        val lookup = sourceLookup ?: blocked(2, "Counting History thiếu trường nguồn " + missing.joinToString())
        val fields = sourceFields ?: blocked(2, "cần ánh xạ trường API chi tiết phiên")
        val result = ConfiguredApiClient(token, apiOrigin).use { it.send(ApiCall("GET", lookup.replace("{id}", id), null)) }
        assertEquals(200, result.status, "Bước 2: API chi tiết phiên fixture trả 200")
        val session = result.json
        assertEquals(id, sourceValue(session, fields.getValue("session")), "Bước 2: dữ liệu nguồn thuộc đúng phiên")
        return missing.associateWith { name ->
            sourceValue(session, fields.getValue(name)) ?: blocked(2, "thiếu trường nguồn $name trong UI và API chi tiết phiên")
        }
    }

    private fun sourceValue(root: JsonElement?, path: String): String? {
        val value = path.split('.').fold(root) { node, key -> node?.takeIf { it.isJsonObject }?.asJsonObject?.get(key) }
        return when {
            value?.isJsonNull == true -> ""
            value?.isJsonPrimitive == true -> value.asString
            else -> null
        }
    }

    private fun mapping(key: String, keys: List<String>, step: Int): Map<String, String> {
        val raw = requireConfig(key)
        val objectValue = runCatching { JsonParser.parseString(raw).asJsonObject }.getOrNull()
            ?: blocked(step, "cần object JSON cấu hình $key")
        if (keys.toSet() != objectValue.keySet()) blocked(step, "thiếu hoặc dư khóa trong $key")
        return keys.associateWith { name ->
            ResponseSpec.stringField(objectValue, name)?.takeIf(String::isNotBlank)
                ?: blocked(step, "$key thiếu giá trị")
        }
    }

    private fun formPath(path: String): Boolean {
        val uri = runCatching { java.net.URI(path) }.getOrNull() ?: return false
        return !uri.isAbsolute && uri.rawAuthority == null && uri.rawFragment == null &&
            uri.rawPath.startsWith("/api/pig-counting/") && PATH.matches(uri.rawPath)
    }

    private companion object {
        const val DRIVER = "Trần Văn Bình"
        const val PLATE = "51D-67890"
        val SESSION_FIELDS = listOf("session", "batch", "document", "farm", "gate", "direction", "start", "end", "expected", "aiCount", "difference", "reason")
        val SAFE_ID = Regex("[A-Za-z0-9_-]+")
        val PATH = Regex("/[A-Za-z0-9_-]+(?:/[A-Za-z0-9_-]+)*")
    }
}
