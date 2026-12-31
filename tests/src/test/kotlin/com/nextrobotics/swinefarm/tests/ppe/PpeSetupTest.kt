package com.nextrobotics.swinefarm.tests.ppe

import com.nextrobotics.swinefarm.api.client.EventApiClient
import com.nextrobotics.swinefarm.api.spec.EventResponseSpec
import com.nextrobotics.swinefarm.api.spec.PpeSpec
import com.nextrobotics.swinefarm.api.spec.PpeSpec.Status
import com.nextrobotics.swinefarm.api.spec.VehicleGateSpec.PipelineState
import com.nextrobotics.swinefarm.pages.common.NavBarPage
import com.nextrobotics.swinefarm.pages.events.EventDetailPage
import com.nextrobotics.swinefarm.pages.events.EventsPage
import com.nextrobotics.swinefarm.pages.events.EventsPage.Companion.FALSE_POSITIVE
import com.nextrobotics.swinefarm.pages.ppe.PpeLogPage
import com.nextrobotics.swinefarm.pages.ppe.PpePage
import com.nextrobotics.swinefarm.pages.ppe.PpePage.Box
import com.nextrobotics.swinefarm.pages.ppe.PpePage.Companion.CAMERA
import com.nextrobotics.swinefarm.pages.ppe.PpePage.Companion.CHIPS
import com.nextrobotics.swinefarm.pages.ppe.PpePage.Companion.START
import com.nextrobotics.swinefarm.pages.ppe.PpePage.Companion.STOP
import com.nextrobotics.swinefarm.pages.ppe.PpePage.Companion.ZONE
import com.nextrobotics.swinefarm.pages.ppe.PpePage.Tab
import com.nextrobotics.swinefarm.pages.ppe.PpePage.Tool
import com.nextrobotics.swinefarm.tests.support.leftOf
import com.nextrobotics.swinefarm.tests.support.sameRow
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull

class PpeSetupTest : PpeLiveSupport() {

    @Test
    @Tag("TCPPE_001") @Tag("HappyCase")
    @DisplayName("TCPPE_001 Bố cục EN: icon khiên, tiêu đề, đúng 3 box, 2 tab, 3 chip bước, không có Farm")
    fun TCPPE_001() {
        open()
        val shield = ppe.shield()
        assertNotNull(shield, "Bước 2: có icon khiên")
        assertAll(
            { assertColor(BLUE, shield.color, "Bước 2: icon khiên") },
            { assertTrue(shield.beforeTitle, "Bước 2: icon đứng trước tiêu đề") },
            { assertEquals(PpePage.SUBTITLE, ppe.subtitle(), "Bước 2: phụ đề") },
        )
        assertBoxes()
        val tabs = ppe.tabs()
        assertEquals(Tab.entries.map { it.en }, tabs.map { it.text }, "Bước 4: đúng 2 tab")
        assertAll(
            { assertColor(BLUE, tabs.first().color, "Bước 4: chữ tab đang chọn") },
            { assertColor(BLUE, tabs.first().underline, "Bước 4: gạch dưới tab đang chọn") },
            { assertFalse(tabs.last().color.matches(BLUE), "Bước 4: tab Access Log chưa chọn") },
        )
        assertChips()
        assertFalse(FARM.containsMatchIn(ppe.shownText()), "Bước 6: không có ô, chữ Farm")
    }

    private fun assertBoxes() {
        assertEquals(Box.entries.map { it.label }, ppe.boxLabels(), "Bước 3: đúng 3 box theo thứ tự")
        val states = Box.entries.map { box ->
            val state = ppe.box(box)
            assertNotNull(state, "Bước 3: box ${box.label} có icon và số")
            assertAll(
                { assertColor(box.color, state.color, "Bước 3: số ${box.label}") },
                { assertColor(box.color, state.iconColor, "Bước 3: icon ${box.label}") },
                { assertColor(box.iconBackground, state.iconBackground, "Bước 3: nền icon ${box.label}") },
                { assertTrue(state.iconOnTop, "Bước 3: icon ở trên nhãn ${box.label}") },
            )
            state
        }
        assertTrue(states.zipWithNext().all { (a, b) -> leftOf(a.position, b.position) }, "Bước 3: 3 box từ trái sang phải")
    }

    private fun assertChips() {
        assertTrue(ppe.shows(PpePage.SETUP), "Bước 5: nhãn ${PpePage.SETUP}")
        val chips = ppe.chips(CHIPS)
        assertEquals(CHIPS, chips.map { it.text }, "Bước 5: 3 chip")
        chips.forEach { assertPaint(CHIP, it.paint, "Bước 5: chip ${it.text}") }
        val places = ppe.chipBoxes(CHIPS)
        assertTrue(places.zipWithNext().all { (a, b) -> leftOf(a, b) }, "Bước 5: thứ tự chip")
        assertEquals(CHIPS.size - 1, ppe.chipSeparators(CHIPS), "Bước 5: dấu nối giữa các chip")
        val before = listOf(ppe.currentPath(), selection(), ppe.tabs())
        val writes = writesDuring { ppe.pressChip(CHIPS[1]) }
        assertAll(
            { assertEquals(emptyList<String>(), writes, "Bước 5: bấm chip không gửi request ghi") },
            { assertEquals(before, listOf(ppe.currentPath(), selection(), ppe.tabs()), "Bước 5: bấm chip không đổi trang") },
        )
    }

    @Test
    @Tag("TCPPE_002") @Tag("AccuracyAcceptanceCase")
    @DisplayName("TCPPE_002 Ba box khớp nhật ký trong ngày và số camera đang chạy PPE; bật rồi tắt cập nhật số camera")
    fun TCPPE_002() {
        val camera = dedicatedCamera()
        open()
        val before = numbers(1)
        val day = today
        assertEquals(before, summary(2), "Bước 2: summary khớp 3 box")
        val counts = PpeSpec.counts(entries(3), day)
        val inventory = cameras(4)
        val running = inventory.map { pipeline(it.identity ?: blocked(4, "camera PPE thiếu ID"), 4) }
            .count { it == PipelineState.RUNNING }
        if (numbers(5) != before || today != day) blocked(5, "dữ liệu đổi lúc đối chiếu, cần chạy lại khi nguồn lượt đứng yên")
        assertAll(
            { assertEquals(counts, before.take(2), "Bước 5: tổng lượt hôm nay và lượt Violation") },
            { assertEquals(running, before.last(), "Bước 5: Active Cameras chỉ đếm pipeline đang chạy") },
        )
        select(camera, 6)
        start(camera, 6)
        assertTrue(ppe.waitUntil(LIVE_LIMIT) { ppe.numbers().lastOrNull() == running + 1 }, "Bước 6: Active Cameras tăng một")
        stop(camera, 7)
        assertTrue(ppe.waitUntil(LIVE_LIMIT) { ppe.numbers().lastOrNull() == running }, "Bước 7: Active Cameras về số ban đầu")
    }

    /** Dùng hết một event New mỗi lần chạy: web không có cách đưa event về New nên trạng thái False Positive được giữ lại. */
    @Test
    @Tag("TCPPE_003") @Tag("AccuracyAcceptanceCase")
    @DisplayName("TCPPE_003 Đánh báo động giả ở AI Events không làm giảm 3 box và không mất dòng Access Log")
    fun TCPPE_003() {
        val camera = stoppedCamera()
        val id = requireConfig("SF_TCPPE_NEW_EVENT_ID")
        val entry = entries(1).singleOrNull { it.event == id } ?: blocked(1, "SF_TCPPE_NEW_EVENT_ID cần gắn với đúng 1 lượt trong nhật ký")
        if (entry.status != Status.NON_COMPLIANT || entry.camera != camera.code || !isDate(entry.at.toString(), today)) {
            blocked(1, "lượt của event cần là Non-compliant hôm nay tại ${camera.code}")
        }
        val event = event(id, 1)
        if (EventResponseSpec.status(event) != "New") blocked(1, "event cần đang ở trạng thái New")
        open()
        val before = numbers(1)
        assertEquals(before, summary(1), "Bước 1: summary khớp 3 box")

        assertEquals("High", EventResponseSpec.severity(event), "Bước 2: event của lượt Non-compliant ở mức High")
        markFalsePositive(id)
        assertEquals(FALSE_POSITIVE, EventResponseSpec.status(event(id, 2)), "Bước 2: trạng thái event trên API")

        navBar.clickMenu(PpePage.TITLE)
        assertEquals(before, numbers(3), "Bước 3: 3 box khi quay lại")
        assertFalse(ppe.waitUntil(LIVE_LIMIT) { ppe.numbers() != before }, "Bước 3: 3 box không đổi trong 5 giây")
        openLog(4)
        assertEquals(NON_COMPLIANT, rowOf(entry, 4).text(PpeLogPage.STATUS), "Bước 4: PPE STATUS của lượt")
        assertEquals(before, summary(5), "Bước 5: summary không đổi")
    }

    private fun event(id: String, step: Int) =
        EventResponseSpec.event(assertOk(EventApiClient(tokenOf()).use { it.byId(id) }, step, "API event"))
            ?: blocked(step, "chưa đọc được event")

    private fun markFalsePositive(id: String) {
        val events = EventsPage()
        val detail = EventDetailPage()
        navBar.clickMenu(NavBarPage.EVENTS_MENU_EN)
        assertTrue(events.waitForRows(), "Bước 2: danh sách AI Events hiện")
        if (!events.waitUntil(OPEN_LIMIT) { events.rows().any { it.id == id } }) {
            blocked(2, "event cần nằm ở trang đầu của AI Events với bộ lọc mặc định")
        }
        assertTrue(events.viewById(id), "Bước 2: bấm xem event")
        assertTrue(detail.waitForDetail(OPEN_LIMIT) == id && detail.waitForContent(OPEN_LIMIT), "Bước 2: mở đúng event")
        log.info("Event {} chuyển sang False Positive và giữ nguyên sau test", id)
        detail.clickAction(FALSE_POSITIVE)
        assertTrue(detail.waitForStatus(FALSE_POSITIVE), "Bước 2: event chuyển trạng thái báo động giả")
    }

    @Test
    @Tag("TCPPE_004") @Tag("HappyCase")
    @DisplayName("TCPPE_004 Khối thiết lập: Zone và Camera cùng hàng, camera PPE Online theo khu vực, 2 nút cấu hình, trạng thái khi pipeline tắt")
    fun TCPPE_004() {
        val camera = stoppedCamera()
        open()
        assertTrue(sameRow(ppe.fieldBox(ZONE), ppe.fieldBox(CAMERA)), "Bước 2: Zone và Camera nằm trên 1 hàng")
        ppe.choose(ZONE, camera.zone)
        val expected = onlineCameras(4).filter { it.zone == camera.zone }.map { "${it.name} (${it.identity})" }.sorted()
        assertTrue(ppe.waitUntil(OPEN_LIMIT) { ppe.options(CAMERA).sorted() == expected }) {
            "Bước 3, 4: dropdown Camera là ${ppe.options(CAMERA)}, API trả $expected"
        }
        select(camera, 5)
        Tool.entries.forEach { tool ->
            assertAll(
                { assertNotNull(ppe.buttonState(tool.label), "Bước 5: có nút ${tool.label}") },
                { assertTrue(ppe.isToolOutlined(tool), "Bước 5: ${tool.label} dạng viền") },
                { assertTrue(ppe.hasToolIcon(tool), "Bước 5: icon của ${tool.label}") },
            )
        }
        val stop = ppe.buttonState(STOP)
        assertAll(
            { assertTrue(ppe.shows(PpePage.STOPPED), "Bước 6: dòng báo pipeline đã dừng") },
            { assertEquals(true, ppe.buttonState(START)?.enabled, "Bước 6: Start Pipeline bấm được") },
            { assertTrue(stop?.enabled == false && stop.dimmed, "Bước 6: Stop Pipeline mờ") },
        )
        assertEquals(PipelineState.STOPPED, pipeline(camera.code, 6), "Bước 6: API ghi pipeline đang tắt")
    }

    private companion object {
        val CHIP = listOf("#EFF6FF", "#1447E6", "#BEDBFF")
        val FARM = Regex("""\bFarm\b""", RegexOption.IGNORE_CASE)
    }
}
