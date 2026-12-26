package com.nextrobotics.swinefarm.tests.dashboard

import com.nextrobotics.swinefarm.api.client.PigCountingApiClient
import com.nextrobotics.swinefarm.api.spec.CameraListSpec
import com.nextrobotics.swinefarm.api.spec.PigCountingSpec
import com.nextrobotics.swinefarm.api.spec.PigHistorySpec
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.pages.common.PigCountingHistoryPage
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

/** Chạy phiên đếm heo thật trên web. Phiên đã lưu không xóa được nên chỉ chạy trên web QA đã khai. */
@Tag("TCDASH")
class DashboardPigSessionTest : DashboardTestSupport() {
    private val pigs = PigCountingPage()
    private val history = PigCountingHistoryPage()

    @Test
    @Tag("TCDASH_039")
    @Tag("E2ECase")
    @DisplayName("TCDASH_039 Ô phiên đếm heo bị lệch hôm nay tăng 1 trong 5 giây sau khi chốt phiên lệch; phiên khớp, phiên hủy không làm tăng")
    fun TCDASH_039() {
        duringDay(1)
        val label = fixture(1, "SF_DASH_DIFFERENCE_EN", "Cần nhãn EN của ô phiên đếm heo bị lệch hôm nay")
        val camera = fixture(2, "SF_TCPIG_CAMERA", "Cần mã camera đếm heo Online, không có heo đi qua")
        val stopName = fixture(2, "SF_TCPIG_STOP_CONFIRM", "Cần chữ nút xác nhận dừng phiên")
        val resetName = fixture(4, "SF_TCPIG_RESET_CONFIRM", "Cần chữ nút xác nhận hủy phiên")
        val names = fixture(2, "SF_TCPIG_FIELDS", "Cần tên trường saved,expected,camera,batch của phiên đếm").split(',').map(String::trim)
        if (names.size != 4 || names.any(String::isEmpty)) blocked(2, "SF_TCPIG_FIELDS cần saved,expected,camera,batch")
        val fields = PigHistorySpec.Fields(names[0], names[1], names[2], names[3])
        if (EnvConfig.optional("SF_TCPIG_QA_ORIGIN") != EnvConfig.baseUrl) blocked(2, "SF_TCPIG_QA_ORIGIN phải là web đang chạy vì phiên đã lưu không xóa được")
        val target = target(camera)
        if (running(fields, camera).isNotEmpty()) blocked(2, "Camera đếm đang có phiên chạy")

        openDashboard()
        fun shown(): Int? = dashboard.metrics(listOf(label)).single()?.replace(",", "")?.toIntOrNull()
        assertTrue(dashboard.waitUntil { shown() != null }, "Bước 1: Ô $label phải có số nguyên")
        val initial = present(shown(), "Bước 1: Thiếu số ở ô $label")
        openNewTab()
        pigs.navigate(PigCountingPage.PATH)
        assertTrue(pigs.waitUntil(OPEN_LIMIT) { pigs.visible(PigCountingPage.TITLE) && pigs.visible(PigCountingPage.SECTION) },
            "Bước 2: Trang Pig Counting")
        switchToTab(DASHBOARD_TAB)
        clearNetwork()

        val matched = "TCK$runId"
        run(2, target, matched, expected = 0, fields) { finish(2, matched, PigCountingPage.STOP, stopName) }
        assertUnchanged(3, initial, ::shown)
        assertHistory(2, matched, "0", "0", "Matched")

        val cancelled = "TCH$runId"
        run(4, target, cancelled, expected = 5, fields) { finish(4, cancelled, PigCountingPage.RESET, resetName) }
        assertUnchanged(5, initial, ::shown)
        assertHistory(4, cancelled, null, null, CANCELLED)

        val different = "TCL$runId"
        val confirmed = run(6, target, different, expected = 5, fields) { finish(6, different, PigCountingPage.STOP, stopName) }
        switchToTab(DASHBOARD_TAB)
        assertTrue(observedWithin(confirmed) { shown() == initial + 1 }, "Bước 7: Ô phải thành ${initial + 1} trong 5 giây sau khi chốt phiên lệch")
        assertNoReload(7)
        assertHistory(6, different, "0", "-5", "Discrepancy")

        assertDevNumber(8, "SF_DASH_DIFFERENCE_FIELD", "số phiên đếm heo bị lệch hôm nay", initial + 1, response(8))
        val api = sessions(8)
        devText(8, "SF_DASH_PIG_STATUS_FIELD", "tên trường trạng thái phiên đếm")?.let { field ->
            val statuses = listOf(matched, cancelled, different).map { PigCountingSpec.status(api, it, field)?.lowercase() }
            assertEquals(listOf("matched", "cancelled", "discrepancy"), statuses, "Bước 8: Trạng thái 3 phiên qua API")
        }
        finishWithBlockers()
    }

    private data class Target(val zone: String, val camera: String)

    private fun target(id: String): Target {
        val result = PigCountingApiClient(tokenOf()).use { it.cameras(0) }
        assertEquals(200, result.status, "Bước 2: GET camera của Pig Counting")
        val item = CameraListSpec.managementItems(result)?.singleOrNull { it.cameraId == id && it.reportedStatus.equals("online", ignoreCase = true) }
            ?: blocked(2, "Cần camera đếm Online, đã gán Pig Counting")
        return Target(item.zone ?: blocked(2, "Camera đếm chưa có khu vực"), "${item.name ?: blocked(2, "Camera đếm chưa có tên")} ($id)")
    }

    /** Bắt đầu phiên [code] rồi chạy [finish]; phiên còn chạy khi test lỗi thì được hủy lúc dọn. Trả thời điểm bấm xác nhận. */
    private fun run(step: Int, target: Target, code: String, expected: Int, fields: PigHistorySpec.Fields, finish: () -> Long): Long {
        switchToTab(PIG_TAB)
        pigs.choose(PigCountingPage.ZONE, target.zone)
        pigs.choose(PigCountingPage.CAMERA, target.camera)
        pigs.fill(PigCountingPage.BATCH, code)
        pigs.fill(PigCountingPage.EXPECTED, expected.toString())
        pigs.choose(PigCountingPage.DIRECTION, PigCountingPage.INBOUND)
        assertTrue(pigs.waitUntil { pigs.enabled(PigCountingPage.START) }, "Bước $step: Nút Start phải bấm được")
        onTeardown("hủy phiên đếm $code nếu còn chạy") { cancelIfRunning(code, fields) }
        pigs.press(PigCountingPage.START)
        assertTrue(pigs.waitUntil(OPEN_LIMIT) { pigs.visible(PigCountingPage.RUNNING) }, "Bước $step: Phiên phải chạy")
        return finish()
    }

    /** Bấm [action], gõ đúng mã lô và xác nhận. */
    private fun finish(step: Int, code: String, action: String, confirmName: String): Long {
        pigs.press(action)
        assertTrue(pigs.waitUntil { pigs.dialogOpen() }, "Bước $step: Hộp xác nhận $action")
        assertTrue(code in pigs.dialogText() && pigs.confirmLabel() == confirmName, "Bước $step: Hộp xác nhận phải đúng mã lô và nút $confirmName")
        pigs.typeCode(code)
        assertTrue(pigs.waitUntil { pigs.canConfirm() }, "Bước $step: Gõ đúng mã lô thì nút xác nhận bấm được")
        val confirmed = System.nanoTime()
        pigs.accept()
        assertTrue(pigs.waitUntil { !pigs.dialogOpen() && !pigs.visible(PigCountingPage.RUNNING) }, "Bước $step: Phiên phải dừng")
        return confirmed
    }

    private fun cancelIfRunning(code: String, fields: PigHistorySpec.Fields) {
        if (batches(fields).none { it.batch == code && it.session.stop == null }) return
        switchToTab(PIG_TAB)
        pigs.navigate(PigCountingPage.PATH)
        assertTrue(pigs.waitUntil(OPEN_LIMIT) { pigs.visible(PigCountingPage.RUNNING) && pigs.value(PigCountingPage.BATCH) == code },
            "Trang chưa hiện phiên $code đang chạy, cần hủy thủ công")
        finish(0, code, PigCountingPage.RESET, fixture(0, "SF_TCPIG_RESET_CONFIRM", "Cần chữ nút xác nhận hủy phiên"))
        assertTrue(batches(fields).none { it.batch == code && it.session.stop == null }, "Phiên $code còn chạy, cần hủy thủ công")
    }

    private fun assertUnchanged(step: Int, expected: Int, shown: () -> Int?) {
        switchToTab(DASHBOARD_TAB)
        assertFalse(dashboard.waitUntil(10_000) { shown() != expected }, "Bước $step: Ô phiên bị lệch phải giữ $expected trong 10 giây")
        assertNoReload(step)
    }

    /** Dòng của phiên ở Counting History, rồi trở lại tab Counting Section. null là ô không cần kiểm. */
    private fun assertHistory(step: Int, code: String, count: String?, difference: String?, status: String) {
        switchToTab(PIG_TAB)
        history.openHistory()
        assertTrue(history.waitForTable() && history.waitUntil { history.records().any { it[BATCH_COLUMN] == code } },
            "Bước $step: Counting History phải có phiên $code")
        val row = history.records().single { it[BATCH_COLUMN] == code }
        assertEquals(status, row[STATUS_COLUMN], "Bước $step: Trạng thái phiên $code")
        if (count != null) assertEquals(count, row[COUNT_COLUMN], "Bước $step: AI Count phiên $code")
        if (difference != null) assertEquals(difference, row[DIFF_COLUMN].replace('−', '-'), "Bước $step: Difference phiên $code")
        pigs.press(PigCountingPage.SECTION)
    }

    private fun running(fields: PigHistorySpec.Fields, camera: String) = batches(fields).filter { it.camera == camera && it.session.stop == null }

    private fun batches(fields: PigHistorySpec.Fields): List<PigHistorySpec.Entry> =
        PigHistorySpec.entries(sessions(2), fields) ?: blocked(2, "API sessions không khớp SF_TCPIG_FIELDS")

    private fun sessions(step: Int): ApiResult = PigCountingApiClient(tokenOf()).use { it.sessions(0) }.also {
        assertEquals(200, it.status, "Bước $step: GET /api/pig-counting/sessions?limit=200")
    }

    companion object {
        private const val DASHBOARD_TAB = 0
        private const val PIG_TAB = 1
        private const val BATCH_COLUMN = 1
        private const val COUNT_COLUMN = 7
        private const val DIFF_COLUMN = 8
        private const val STATUS_COLUMN = 9
        private const val CANCELLED = "Cancelled"
    }
}
