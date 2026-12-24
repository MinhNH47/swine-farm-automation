package com.nextrobotics.swinefarm.tests.pig

import com.nextrobotics.swinefarm.api.client.EventApiClient
import com.nextrobotics.swinefarm.api.spec.EventResponseSpec
import com.nextrobotics.swinefarm.api.spec.PigHistorySpec
import com.nextrobotics.swinefarm.api.spec.PigHistorySpec.Entry
import com.nextrobotics.swinefarm.api.spec.PigHistorySpec.vietnam
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.pages.common.PigCountingHistoryPage
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage.Companion.BATCH
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage.Companion.CAMERA
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage.Companion.DIRECTION
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage.Companion.EXPECTED
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage.Companion.LIVE
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage.Companion.PATH
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage.Companion.RESET
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage.Companion.RUNNING
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage.Companion.SECTION
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage.Companion.START
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage.Companion.STOP
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage.Companion.ZONE
import com.nextrobotics.swinefarm.tests.support.*
import com.nextrobotics.swinefarm.pages.events.EventsPage
import java.time.Instant
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

class PigSessionTest : PigSessionSupport() {
    @Test
    @Tag("TCPIG_004")
    @Tag("NegativeCase")
    @Tag("partial")
    @DisplayName("TCPIG_004 Dữ liệu sai và biên đếm bằng không")
    fun TCPIG_004() {
        open()
        select()
        val camera = fixture("CAMERA")
        fun invalid(code: String, raw: String, field: String, step: Int) {
            ui.fill(BATCH, code)
            ui.typeNumber(raw)
            val a = guard(camera, code, step)
            val refused = raw == "abc" && ui.value(EXPECTED).isBlank()
            if (ui.enabled(START)) ui.press(START)
            assertTrue(refused || ui.waitUntil { ui.invalid(field) }, "Bước $step: Lỗi tại ô $field")
            assertFalse(sessions(step).any { it.camera == camera && it.id !in a.before }, "Bước $step: Tạo phiên sai")
            a.finished = true
        }
        invalid("", "50", BATCH, 2)
        invalid("   ", "50", BATCH, 3)
        listOf("", "-5", "2.5", "abc").forEach { invalid(batch, it, EXPECTED, 4) }
        val a = start(5, expected = 0)
        assertTrue(ui.visible(fixture("ZERO_HINT", 5)), "Bước 5: Số dự kiến 0")
        cancel(a, 6)
        blocked(2, "Chờ nội dung lỗi và theo dõi request tạo phiên bị chặn")
    }

    @Test
    @Tag("TCPIG_005")
    @Tag("E2ECase")
    @Tag("partial")
    @DisplayName("TCPIG_005 Bắt đầu, đếm trực tiếp và khóa thông tin")
    fun TCPIG_005() {
        open()
        val before = boxes(1)
        val a = start(2)
        assertEquals(0, ui.count(), "Bước 2: AI Count ban đầu")
        assertColor("#00A63E", ui.textStyle(RUNNING, "background-color"), "Bước 3: Trạng thái")
        assertColor("#FFFFFF", ui.textStyle(RUNNING, "color"), "Bước 3: Chữ")
        assertTrue(ui.visible(LIVE) && ui.visible(a.camera) && ui.visible("Pig Counting Camera"), "Bước 3: Khung LIVE")
        val doc = ui.documentIdentity()
        signal("play", 4)
        assertTrue(ui.waitUntil(10_000) { count() > 0 } && doc == ui.documentIdentity(), "Bước 4: Tăng không F5")
        assertTrue(listOf(ZONE, CAMERA, BATCH, EXPECTED, DIRECTION).all(ui::fieldLocked), "Bước 5: Khóa cấu hình")
        assertTrue(ui.locked(START) && ui.enabled(STOP) && ui.enabled(RESET) && !ui.visible(fixture("SAVE", 5)), "Bước 5: Nút")
        running(a, 6)
        openHistory()
        val row = history.records().first()
        assertTrue(row[0] == a.id && row[5] == "–" && row[8] == "—" && row[9] == "—" && history.eyeLocked(0),
            "Bước 7: Dòng chạy")
        assertEquals(before, boxes(7), "Bước 7: Tổng chưa tăng")
        ui.press(SECTION)
        cancel(a, 8)
        blocked(3, "Chờ DOM lớp AI, viền vùng và dòng phụ")
    }

    @Test
    @Tag("TCPIG_006")
    @Tag("AccuracyAcceptanceCase")
    @DisplayName("TCPIG_006 Hai camera đếm theo hướng video đối chứng")
    fun TCPIG_006() {
        open()
        val sample = fixture("SAMPLE").toIntOrNull()?.takeIf { it > 0 } ?: blocked(1, "Cần mẫu dương")
        val other = fixture("CAMERA2")
        if (other == fixture("CAMERA")) blocked(1, "Cần hai camera")
        val first = start()
        assertEquals(0, count(), "Bước 1: Camera thứ nhất về 0")
        secondTab()
        val second = start(2, other, "TCQ$stamp")
        assertEquals(0, count(), "Bước 2: Camera thứ hai về 0")
        activate(0)
        running(first, 2)
        signal("both-videos-finished", 3, listOf(first.camera, second.camera))
        val actual = count()
        assertTrue(PigHistorySpec.withinTolerance(actual, sample), "Bước 4: Sai số quá 2%")
        activate(1)
        running(second, 4)
        assertEquals(0, count(), "Bước 4: Ngược chiều")
        cancel(second, 5)
        activate(0)
        cancel(first, 5)
    }

    @Test
    @Tag("TCPIG_007")
    @Tag("NegativeCase")
    @Tag("partial")
    @DisplayName("TCPIG_007 Chặn trùng camera và tách phiên cùng lô")
    fun TCPIG_007() {
        open()
        val first = start()
        secondTab()
        select()
        prepare("TCQ$stamp")
        assertTrue(sessions(2).single { it.camera == first.camera && it.session.stop == null }.id == first.id,
            "Bước 2: Đúng phiên đầu")
        val duplicate = guard(first.camera, "TCQ$stamp", 2, first)
        assertTrue(ui.enabled(START), "Bước 2: Phải thử Start")
        ui.press(START)
        assertTrue(ui.waitUntil { ui.visible(fixture("BUSY", 2)) }, "Bước 2: Thông báo camera bận")
        assertEquals(1, sessions(2).count { it.camera == first.camera && it.session.stop == null }, "Bước 2: Số phiên")
        duplicate.finished = true
        activate(0)
        val one = save(first, 3)
        val two = save(start(4), 5)
        openHistory()
        val rows = history.records()
        if (history.totalRows() != rows.size) blocked(6, "Cần đọc thêm trang")
        assertEquals(rows.size, rows.distinctBy { it[0] }.size, "Bước 6: ID duy nhất")
        assertTrue(one.id != two.id && rows.count { it[1] == batch } == 2, "Bước 6: Hai dòng")
        listOf(one, two).forEach { saved ->
            assertTrue(saved.id.matches(Regex("CNT-[0-9]+")), "Bước 6: Mã phiên")
            checkSaved(rows.single { it.first() == saved.id }, saved, 6)
        }
        blocked(3, "Cần kiểm nhãn trạng thái ngay sau mỗi lần Stop")
    }

    @Test
    @Tag("TCPIG_008")
    @Tag("HappyCase")
    @Tag("partial")
    @DisplayName("TCPIG_008 Nhập mã và hủy hộp dừng")
    fun TCPIG_008() {
        open()
        val a = start()
        confirmation(a, 2, false)
        assertTrue(ui.dialogText().contains("/ 50"), "Bước 3: Số dự kiến")
        ui.press(fixture("CANCEL", 6))
        assertTrue(ui.waitUntil { !ui.dialogOpen() }, "Bước 6: Đóng hộp")
        running(a, 6)
        val initial = count()
        signal("continue", 6)
        assertTrue(ui.waitUntil { count() > initial }, "Bước 6: Tiếp tục đếm")
        cancel(a, 7)
        blocked(3, "Chờ nội dung hậu quả, số đếm trong hộp và style khung")
    }

    @Test
    @Tag("TCPIG_009")
    @Tag("E2ECase")
    @Tag("partial")
    @DisplayName("TCPIG_009 Lưu kết quả và đối chiếu tổng sau dừng")
    fun TCPIG_009() {
        open()
        val before = boxes(1)
        val a = start()
        signal("play", 2)
        val saved = save(a, 2, note = true)
        openHistory()
        checkSaved(history.records().first(), saved, 7)
        if (saved.session.stop?.atZoneSameInstant(vietnam)?.toLocalDate() != today) blocked(8, "Qua ngày")
        assertEquals(listOf(before[0]+1, before[1]+saved.session.count, before[2]+if (saved.diff == 0) 0 else 1),
            boxes(8), "Bước 8: Mức tăng ba box")
        event(a, 9, saved.diff != 0)
        blocked(4, "Thiếu tóm tắt, độ tin cậy, khóa AI Count, countStatus và ghi chú API")
    }

    @Test
    @Tag("TCPIG_010")
    @Tag("HappyCase")
    @Tag("partial")
    @DisplayName("TCPIG_010 Hủy và dùng lại mã lô")
    fun TCPIG_010() {
        open()
        val a = start()
        signal("play", 2)
        cancel(a, 4)
        assertEquals(0, count(), "Bước 5: Đếm về 0")
        openHistory()
        val rows = history.records()
        if (rows.size != history.totalRows()) blocked(6, "Chưa đọc đủ History")
        assertFalse(rows.any { it.first() == a.id }, "Bước 6: Còn phiên hủy")
        event(a, 6, false)
        ui.press(SECTION)
        cancel(start(7), 8)
        blocked(3, "Thiếu kiểm câu cảnh báo, màu khung và số bị hủy")
    }

    @Test
    @Tag("TCPIG_012")
    @Tag("RecoveryCase")
    @DisplayName("TCPIG_012 Khôi phục sau F5, điều hướng và đăng nhập lại")
    fun TCPIG_012() {
        open()
        val a = start()
        val before = count()
        ui.reload()
        running(a, 2)
        assertTrue(count() >= before, "Bước 2: Số giảm sau F5")
        val next = count()
        navBar.clickMenu("Dashboard")
        assertTrue(ui.waitUntil { ui.currentPath() != PATH }, "Bước 3: Rời trang")
        navBar.clickMenu(MENU)
        running(a, 3)
        assertTrue(count() >= next, "Bước 3: Số giảm")
        navBar.logout()
        open()
        running(a, 4)
        assertTrue(ui.enabled(STOP) && ui.enabled(RESET), "Bước 4: Nút")
        cancel(a, 5)
    }

    @Test
    @Tag("TCPIG_013")
    @Tag("RecoveryCase")
    @Tag("partial")
    @DisplayName("TCPIG_013 Tạm dừng khi mất camera và tiếp tục thủ công")
    fun TCPIG_013() {
        open()
        val pause = fixture("PAUSED")
        val resume = fixture("RESUME")
        val a = start()
        signal("play", 1)
        assertTrue(ui.waitUntil { count() > 0 }, "Bước 1: Chưa tăng")
        val held = count()
        signal("staff-on-site", 2)
        try {
            signal("disconnect", 2)
            assertTrue(ui.waitUntil(35_000) { ui.visible(pause) }, "Bước 2: Không tạm dừng")
            assertEquals(held, count(), "Bước 2: Giữ số")
            event(a, 3, true)
        } finally {
            signal("reconnect", 4)
            assertTrue(ui.waitUntil(60_000) { cameras(4).any { it.cameraId == a.camera } }, "Bước 4: Camera chưa Online")
        }
        ui.navigate(PATH)
        ready()
        assertTrue(ui.visible(pause) && ui.enabled(resume) && count() == held, "Bước 4: Chờ tiếp tục")
        ui.press(resume)
        running(a, 5)
        signal("continue", 5)
        assertTrue(ui.waitUntil { count() > held }, "Bước 5: Tăng từ mốc cũ")
        val saved = save(a, 6)
        openHistory()
        checkSaved(history.records().first(), saved, 6)
        blocked(3, "Còn đồng bộ thời điểm ngắt thực tế")
    }

    @Test
    @Tag("TCPIG_016")
    @Tag("SecurityPermissionCase")
    @Tag("partial")
    @DisplayName("TCPIG_016 Operator chỉ xem thiết lập và phiên đếm")
    fun TCPIG_016() {
        open(Role.OPERATOR)
        boxes(1)
        assertTrue(ui.visible(PigCountingHistoryPage.HISTORY), "Bước 1: Tab")
        select()
        prepare()
        assertTrue(listOf(START, STOP, RESET, fixture("ROI")).all(ui::locked), "Bước 3: Khóa thao tác")
        assertFalse(ui.dialogOpen(), "Bước 3: Không mở hộp")
        blocked(4, "Chờ body tạo, dừng và hoàn nguyên khi Operator ghi thành công")
    }

    private fun count() = ui.count() ?: fail<Int>("Bước 1: AI Count phải là số nguyên")

    private fun checkSaved(row: List<String>, saved: Entry, step: Int) {
        assertTrue(row[0] == saved.id && row[5] != "–" && row[6].toInt() == saved.expected &&
            row[7].replace(",", "").toInt() == saved.session.count && row[8].toInt() == saved.diff &&
            row[9] == saved.status, "Bước $step: Dòng kết quả")
    }

    private fun event(a: Attempt, step: Int, required: Boolean) {
        val offline = step == 3
        val field = if (offline) null else fixture("EVENT_SESSION", step)
        val items = EventApiClient(tokenOf()).use { api ->
            pages(step, { offset -> api.list(mapOf("limit" to 200, "offset" to offset)) },
                { EventResponseSpec.list(it)?.items }, EventResponseSpec::id)
        }
        val matches = items.filter { e ->
            val type = EventResponseSpec.type(e) ?: blocked(step, "Thiếu loại event")
            if (type != (if (offline) "Camera Offline" else MENU)) return@filter false
            val time = EventResponseSpec.time(e) ?: blocked(step, "Thiếu giờ event")
            val camera = EventResponseSpec.camera(e) ?: blocked(step, "Thiếu camera")
            val id = field?.let { EventResponseSpec.string(e, it) ?: blocked(step, "Thiếu ID liên kết") }
            camera == a.camera && (offline || id == a.id) && time >= a.issued.minusSeconds(1) && time <= Instant.now()
        }
        if (required) assertTrue(matches.any {
            EventResponseSpec.severity(it) == "Medium" && EventResponseSpec.status(it) == "New"
        }, "Bước $step: Thiếu Medium New")
        if (step == 6) {
            assertTrue(matches.isEmpty(), "Bước 6: Có sự kiện phiên hủy")
            return
        }
        val codes = matches.map { EventResponseSpec.code(it) ?: blocked(step, "Thiếu mã sự kiện") }
        if (codes.isEmpty()) blocked(step, "Cần khóa liên kết trực tiếp trên UI khi API không cung cấp mã")
        val events = EventsPage().open()
        if (!events.heading() || !events.chooseAllTime()) blocked(step, "Chưa mở được toàn bộ lịch sử")
        val found = events.scanNewestRows { _, row ->
            row.code in codes && (!required || row.values.containsAll(listOf("Medium", "New")))
        } ?: blocked(step, "Thiếu trang sự kiện")
        assertEquals(required, found, "Bước $step: Hiển thị trên AI Events")
    }
}
