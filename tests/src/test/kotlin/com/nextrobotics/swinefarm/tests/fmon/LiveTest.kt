package com.nextrobotics.swinefarm.tests.fmon

import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import com.nextrobotics.swinefarm.api.client.CameraApiClient
import com.nextrobotics.swinefarm.api.spec.CameraListSpec
import com.nextrobotics.swinefarm.api.spec.MonitoringSpec
import com.nextrobotics.swinefarm.pages.fmon.MonitoringLogPage
import com.nextrobotics.swinefarm.pages.fmon.MonitoringPage
import com.nextrobotics.swinefarm.pages.fmon.MonitoringPage.Companion.CAMERA
import com.nextrobotics.swinefarm.pages.fmon.MonitoringPage.Companion.ZONE
import java.time.LocalDate

class LiveTest : MonitoringSupport() {
    @Test
    @Tag("TCFMON_001") @Tag("HappyCase")
    @DisplayName("TCFMON_001 Tiêu đề, bốn box và tab mặc định")
    fun TCFMON_001() {
        open()
        assertTrue(MonitoringPage.TITLE in navBar.activeMenuNames(), "Bước 1: nền xanh ở sidebar")
        header(2)
        assertEquals(MonitoringPage.LABELS, view.boxLabels(), "Bước 3: đúng thứ tự bốn box")
        assertTrue(view.boxes().let { it.size == 4 && it.all { box -> box.iconOnTop && listOf("#EFF6FF", "#F0FDF4", "#FEF2F2").any { box.iconBackground.matches(it) } } },
            "Bước 3: icon nền nhạt phía trên")
        val tabs = view.tabs()
        assertEquals(listOf(MonitoringPage.LIVE, MonitoringPage.LOG), tabs.map { it.text }, "Bước 4: đúng hai tab")
        assertColor(BLUE, tabs.first().color, "Bước 4: chữ")
        assertColor(BLUE, tabs.first().underline, "Bước 4: gạch dưới")
        assertTrue(view.shows(MonitoringPage.SETUP), "Bước 4: mặc định Live Monitoring")
        assertTrue(!Regex("""\b(Farm|Realtime Feed)\b""").containsMatchIn(view.shownText()), "Bước 5: không có Farm, Realtime Feed")
        summary(6, numbers(6))
    }

    private fun header(step: Int) {
        assertTrue(view.waitForTitle(MonitoringPage.TITLE, OPEN_LIMIT), "Bước $step: tiêu đề")
        assertColor(BLUE, view.iconColor(), "Bước $step: icon quét bên trái")
        assertEquals("Continuously recognise people entering a camera's field of view and log every sighting",
            view.subtitle(), "Bước $step: phụ đề")
        assertColor("#4A5565", view.subtitleColor(), "Bước $step: màu phụ đề")
    }

    @Test
    @Tag("TCFMON_002") @Tag("HappyCase")
    @DisplayName("TCFMON_002 Màu bốn box trên cả hai tab")
    fun TCFMON_002() {
        open()
        val before = numbers(1)
        for (step in 2..3) {
            if (step == 3) openLog(step, false)
            header(step)
            assertEquals(before, numbers(step), "Bước $step: số giữ nguyên")
            assertEquals(MonitoringPage.LABELS, view.boxLabels(), "Bước $step: nhãn giữ nguyên")
            val boxes = view.boxes()
            assertEquals(4, boxes.size, "Bước $step: bốn icon")
            boxes.forEachIndexed { i, box ->
                val color = listOf(BLUE, "#00A63E", "#E7000B", "#00A63E")[i]
                assertColor(color, box.color, "Bước $step: số")
                assertColor(color, box.iconColor, "Bước $step: icon")
                assertColor(listOf("#EFF6FF", "#F0FDF4", "#FEF2F2", "#F0FDF4")[i], box.iconBackground, "Bước $step: nền")
            }
        }
        assertTrue(table.noSubtitle(), "Bước 4: không thêm phụ đề")
    }

    @Test
    @Tag("TCFMON_003") @Tag("AccuracyAcceptanceCase")
    @DisplayName("TCFMON_003 Sightings Today bằng tổng 3 Loại trong ngày Việt Nam, Registered đếm Approved, Strangers đếm Denied; Cameras Watching bằng số camera đang chạy")
    fun TCFMON_003() {
        open()
        whileSteady(1) { boxes, day ->
            assertTrue(boxes[0] >= boxes[1] + boxes[2], "Bước 1: Sightings Today không nhỏ hơn Registered + Strangers")
            independently(
                { summary(2, boxes) },
                { assertCounts(boxes, day, 3) },
                { assertEquals(watching(4, cameras(4)).size, boxes.last(), "Bước 4: số camera đang chạy pipeline") },
                { assertRowsOfDay(boxes.first(), day, 5) },
            )
        }
    }

    private fun assertCounts(boxes: List<Int>, day: LocalDate, step: Int) {
        val rows = entries(step, from = day).filter { it.day == day }
        if (rows.isNotEmpty() && rows.none { row -> Kind.entries.any { it.result == row.result } }) blocked(step, "cần đúng tên trường kết quả trong SF_TCFMON_LOG_FIELDS")
        if (rows.isEmpty() && boxes.first() == 0) blocked(step, "chưa có lượt nào trong ngày nên chưa kiểm được cách đếm 3 Loại")
        val byResult = MonitoringSpec.counts(rows, day)
        assertNotNull(byResult, "Bước $step: lượt hôm nay chỉ có 3 giá trị kết quả")
        val shown = rows.map { typeOf(it, step) }
        val byType = types.map { type -> shown.count { it == type } }
        types.zip(byType).filter { it.second == 0 }.forEach { (type, _) -> log.info("Bước {}: hôm nay chưa có lượt Loại {}, mới kiểm được các Loại còn lại", step, type) }
        assertAll(
            { assertEquals(boxes[0], byType.sum(), "Bước $step: tổng 3 Loại trong ngày bằng Sightings Today") },
            { assertEquals(boxes[1], byResult[1], "Bước $step: lượt Approved bằng Registered") },
            { assertEquals(boxes[2], byResult[2], "Bước $step: lượt Denied bằng Strangers") },
            { assertEquals(boxes[0] - boxes[1] - boxes[2], byType[Kind.UNCLEAR.ordinal], "Bước $step: lượt không xác định chỉ nằm trong Sightings Today") },
        )
    }

    /** Đếm từng dòng có ngày [day] trên bảng; bảng xếp mới nhất trước nên dừng ở dòng đầu tiên của ngày trước. */
    private fun assertRowsOfDay(expected: Int, day: LocalDate, step: Int) {
        openLog(step, rows = expected > 0)
        val reading = walk().find(passed = { MonitoringLogPage.moment(it)?.toLocalDate()?.isBefore(day) == true }) { MonitoringLogPage.moment(it) == null }
        assertNull(reading.match, "Bước $step: dòng nào cũng có ngày dd/mm/yyyy và giờ hh:mm:ss")
        if (!reading.complete) blocked(step, "đã đọc ${reading.read} dòng, chưa tới lượt của ngày trước")
        assertEquals(expected, reading.read, "Bước $step: số dòng của hôm nay bằng Sightings Today")
    }

    @Test
    @Tag("TCFMON_004") @Tag("HappyCase")
    @DisplayName("TCFMON_004 Lọc camera Online theo khu vực và xóa lựa chọn")
    fun TCFMON_004() {
        open()
        assertTrue(view.shows(MonitoringPage.SETUP), "Bước 1: Live Monitoring")
        assertTrue(view.setupLayout() && view.buttonState(MonitoringPage.START) != null &&
            view.buttonState(MonitoringPage.STOP) != null, "Bước 2: điều khiển không có chip")
        val all = cameras(3)
        val cam = camera(3, all = all)
        val expected = all.filter { it.zone == cam.zone && it.status.equals("online", true) }.map { "${it.name} (${it.identity})" }
        view.choose(ZONE, cam.zone)
        assertTrue(view.waitUntil { view.options(CAMERA).sorted() == expected.sorted() }, "Bước 4: đúng tập camera Online")
        select(5, camera = cam)
        assertTrue(view.shows(cam.name), "Bước 5: thẻ tên camera")
        view.choose(ZONE, view.options(ZONE).firstOrNull { it != cam.zone } ?: blocked(6, "cần Zone khác"))
        assertTrue(view.waitUntil { view.selected(CAMERA) == "Select a camera…" &&
            view.buttonState(MonitoringPage.START)?.dimmed == true }, "Bước 6: bỏ camera, Start mờ")
        // Danh sách vừa so chỉ nói lên việc lọc theo service khi Zone này còn camera Online khác chưa gán Face Monitoring.
        if (unassigned(cam.zone, all.mapNotNull { it.identity }, 4).isEmpty()) blocked(4, "cần camera Online trong ${cam.zone} chưa gán Face Monitoring để đối chứng")
    }

    /** Mã camera Online trong [zone] mà danh sách Face Monitoring [assigned] không có, theo danh sách của mọi service. */
    private fun unassigned(zone: String, assigned: List<String>, step: Int): List<String> {
        val response = assertOk(CameraApiClient(tokenOf()).use { it.list() }, step, "GET /api/cameras")
        val all = CameraListSpec.completeManagementList(response) ?: blocked(step, "không đọc đủ danh sách camera")
        return all.filter { it.zone == zone && it.reportedStatus.equals("online", true) }.mapNotNull { it.identity } - assigned.toSet()
    }
}
