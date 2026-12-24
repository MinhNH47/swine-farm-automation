package com.nextrobotics.swinefarm.tests.pig

import com.nextrobotics.swinefarm.api.client.PigCountingApiClient
import com.nextrobotics.swinefarm.api.spec.PigHistorySpec
import com.nextrobotics.swinefarm.api.spec.PigHistorySpec.vietnam
import com.nextrobotics.swinefarm.pages.common.PigCountingHistoryPage
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage.Companion.BATCH
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage.Companion.BOXES
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage.Companion.CAMERA
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage.Companion.CHIPS
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage.Companion.DIRECTION
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage.Companion.EXPECTED
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage.Companion.INBOUND
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage.Companion.OUTBOUND
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage.Companion.PATH
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage.Companion.RESET
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage.Companion.SECTION
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage.Companion.START
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage.Companion.STOP
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage.Companion.TITLE
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage.Companion.ZONE
import com.nextrobotics.swinefarm.tests.support.*
import java.time.LocalDate
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

class PigSetupTest : PigSupport() {
    @Test
    @Tag("TCPIG_001")
    @Tag("HappyCase")
    @Tag("partial")
    @DisplayName("TCPIG_001 Bố cục tiếng Anh và hướng dẫn đếm")
    fun TCPIG_001() {
        open()
        assertTrue(leftOf(ui.iconPosition(TITLE), ui.position(TITLE)), "Bước 2: Icon trước tiêu đề")
        assertColor("#9810FA", ui.iconColor(TITLE), "Bước 2: Icon heo")
        assertTrue(ui.visible("AI-powered livestock counting across all zones"), "Bước 2: Phụ đề")
        boxes(3)
        BOXES.forEachIndexed { index, name ->
            assertTrue(leftOf(ui.iconPosition(name), ui.position(name)), "Bước 3: Vị trí icon")
            assertColor(INK[index], ui.numberColor(name), "Bước 3: Số")
            assertColor(INK[index], ui.iconColor(name), "Bước 3: Icon")
            assertColor(TILES[index], ui.tileColor(name), "Bước 3: Nền")
        }
        assertTrue(BOXES.zipWithNext().all { (a,b) -> leftOf(ui.position(a), ui.position(b)) }, "Bước 3: Thứ tự box")
        assertTrue(ui.visible(PigCountingHistoryPage.HISTORY), "Bước 4: Tab lịch sử")
        assertColor("#1752D5", ui.textStyle(SECTION, "color"), "Bước 4: Tab chọn")
        assertTrue(ui.textStyle(SECTION, "border-bottom-color").isBlue, "Bước 4: Gạch xanh")
        assertTrue(CHIPS.zipWithNext().all { (a,b) -> leftOf(ui.position(a), ui.position(b)) }, "Bước 5: Thứ tự chip")
        CHIPS.forEach {
            assertColor("#EFF6FF", ui.textStyle(it, "background-color"), "Bước 5: Nền chip")
            assertColor("#BEDBFF", ui.textStyle(it, "border-top-color"), "Bước 5: Viền chip")
            assertColor("#1447E6", ui.textStyle(it, "color"), "Bước 5: Chữ chip")
        }
        val doc = ui.documentIdentity()
        ui.touchChip(CHIPS.first())
        assertTrue(doc == ui.documentIdentity() && ui.currentPath() == PATH && !ui.dialogOpen(), "Bước 5: Chip đổi trang")
        assertFalse(listOf("Active Sessions", "Average Accuracy", "Farm").any(ui::visible) ||
            Regex("""\d{1,4}[-/]\d{1,2}[-/]\d{1,4}""").containsMatchIn(ui.headerText()), "Bước 6: Nội dung thừa")
        blocked(2, "Chờ nhận dạng hình icon và phạm vi đếm chính xác box, tab")
    }

    @Test
    @Tag("TCPIG_002")
    @Tag("AccuracyAcceptanceCase")
    @Tag("partial")
    @DisplayName("TCPIG_002 Tổng phiên đã lưu theo ngày kết thúc ở Việt Nam")
    fun TCPIG_002() {
        open()
        val before = boxes(1)
        val rows = sessions(2)
        if (LocalDate.now(vietnam) != today) blocked(3, "Qua ngày trong khi đo")
        val expected = PigHistorySpec.totals(rows, today)
        assertEquals(expected, before, "Bước 3: Tổng từ AI Count và Diff")
        if (expected.first() != 0L) blocked(4, "Chạy lại khi chưa lưu phiên hôm nay")
        assertEquals(listOf(0L, 0L, 0L), before, "Bước 4: Cả ba số bằng 0")
        blocked(3, "Cần lượt có phiên lưu cả hai chiều và phiên chưa lưu")
    }

    @Test
    @Tag("TCPIG_003")
    @Tag("partial")
    @Tag("HappyCase")
    @DisplayName("TCPIG_003 Chọn Zone trước Camera và kiểm Session Setup")
    fun TCPIG_003() {
        open()
        assertTrue(leftOf(ui.position("Session Setup"), ui.position("Pig Counting Camera")), "Bước 1: Hai khối")
        assertTrue(ui.fieldLocked(CAMERA), "Bước 2: Camera khóa")
        val list = cameras(3)
        val c = list.singleOrNull { it.cameraId == fixture("CAMERA") } ?: blocked(3, "Thiếu camera")
        val zone = requireNotNull(c.zone)
        ui.choose(ZONE, zone)
        val expected = list.filter { it.zone == zone }.map { "${it.name} (${it.cameraId})" }.sorted()
        assertTrue(ui.waitUntil { ui.options(CAMERA).filterNot { it == "Select Camera" }.sorted() == expected },
            "Bước 3: Danh sách camera theo dịch vụ, trạng thái và Zone")
        ui.choose(CAMERA, "${c.name} (${c.cameraId})")
        ui.choose(ZONE, ui.options(ZONE).firstOrNull { z -> z != zone && list.any { it.zone == z } }
            ?: blocked(4, "Cần Zone khác"))
        assertTrue(ui.value(CAMERA).isEmpty(), "Bước 4: Bỏ chọn camera")
        assertTrue(ui.visible("SESSION INFO") && !ui.visible("PPE Camera"), "Bước 5: Nhóm thông tin")
        assertTrue(below(ui.position(EXPECTED), ui.position(BATCH)) && below(ui.position(DIRECTION), ui.position(EXPECTED)),
            "Bước 5: Thứ tự ô")
        assertEquals("e.g. EXP-0501", ui.attribute(BATCH, "placeholder"), "Bước 5: Gợi ý")
        assertEquals("number", ui.attribute(EXPECTED, "type"), "Bước 5: Kiểu số")
        assertEquals(listOf(INBOUND, OUTBOUND), ui.options(DIRECTION), "Bước 5: Hai chiều")
        assertColor("#00A63E", ui.buttonColor(START), "Bước 6: Start")
        assertColor("#E7000B", ui.buttonColor(STOP), "Bước 6: Stop")
        assertTrue(listOf(START, STOP, RESET).all(ui::buttonIcon), "Bước 6: Icon nút")
        assertFalse(ui.visible("Test Camera") || ui.visible(fixture("SAVE", 6)), "Bước 6: Nút thừa")
        blocked(6, "Cần kiểm hình icon, viền và nhãn PPE theo DOM")
    }

    @Test
    @Tag("TCPIG_011")
    @Tag("EdgeCase")
    @DisplayName("TCPIG_011 Đặt lại trước khi bắt đầu phiên")
    fun TCPIG_011() {
        open()
        val camera = fixture("CAMERA")
        fun idle(step: Int) {
            if (sessions(step).any { it.camera == camera && it.session.stop == null } || ui.visible("RUNNING"))
                blocked(step, "Camera cần rảnh trước Reset")
        }
        select(camera)
        idle(1)
        prepare()
        val original = selection()
        idle(2)
        ui.press(RESET)
        checkReset(original, 2)
    }

    @Test
    @Tag("TCPIG_014")
    @Tag("HappyCase")
    @Tag("partial")
    @DisplayName("TCPIG_014 Kiểm hộp vùng đếm và cấu hình camera")
    fun TCPIG_014() {
        open()
        select()
        ui.press(fixture("ROI"))
        assertTrue(ui.waitUntil { ui.dialogOpen() }, "Bước 1: Hộp ROI")
        val text = ui.dialogText()
        assertTrue(text.contains("ROI") && text.contains(fixture("CAMERA")) && text.contains("Close"), "Bước 2: Tiêu đề và mã")
        assertColor("#22D3EE", ui.roiColors()[0], "Bước 2: Viền")
        assertColor("#0EA5E9", ui.roiColors()[1], "Bước 2: Đỉnh")
        roi(3)
        blocked(2, "Chờ schema điểm neo, số khung, tọa độ và nhãn điều khiển trước bước khóa ROI")
    }

    @Test
    @Tag("TCPIG_015")
    @Tag("E2ECase")
    @Tag("partial")
    @DisplayName("TCPIG_015 Di chuyển đỉnh và đóng vùng đếm không lưu")
    fun TCPIG_015() {
        open()
        select()
        val camera = fixture("CAMERA")
        if (sessions(1).any { it.camera == camera && it.session.stop == null }) blocked(1, "Camera đang chạy")
        roi(1)
        val name = fixture("ROI")
        ui.press(name)
        val original = ui.vertices()
        assertFalse(original.isNullOrBlank(), "Bước 1: Vùng gốc")
        ui.dragVertex()
        assertTrue(ui.waitUntil { !ui.vertices().isNullOrBlank() && ui.vertices() != original }, "Bước 2: Đỉnh thay đổi")
        ui.press("Close")
        assertTrue(ui.waitUntil { !ui.dialogOpen() }, "Bước 2: Đóng hộp")
        ui.press(name)
        assertEquals(original, ui.vertices(), "Bước 3: Không lưu")
        blocked(4, "Chờ schema vùng, kích thước ảnh thật và API phục hồi cả vùng trống trước Save")
    }

    private fun roi(step: Int) {
        val result = PigCountingApiClient(tokenOf()).use { it.roi(fixture("CAMERA")) }
        assertEquals(200, result.status, "Bước $step: Đọc ROI")
        assertNotNull(result.json, "Bước $step: JSON ROI")
    }

    companion object {
        private val INK = listOf("#155DFC", "#9810FA", "#F54900")
        private val TILES = listOf("#EFF6FF", "#FAF5FF", "#FFF7ED")
    }
}
