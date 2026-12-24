package com.nextrobotics.swinefarm.tests.fmon

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import com.nextrobotics.swinefarm.api.spec.MonitoringSpec
import com.nextrobotics.swinefarm.pages.fmon.MonitoringPage
import com.nextrobotics.swinefarm.pages.fmon.MonitoringPage.Companion.CAMERA
import com.nextrobotics.swinefarm.pages.fmon.MonitoringPage.Companion.ZONE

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
        assertEquals(listOf("Live Monitoring", MonitoringPage.LOG), tabs.map { it.text }, "Bước 4: đúng hai tab")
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
    @DisplayName("TCFMON_003 Đếm theo lượt trong ngày Việt Nam và camera đang chạy")
    fun TCFMON_003() {
        open()
        val boxes = numbers(1)
        assertEquals(boxes[0], boxes[1] + boxes[2], "Bước 1: tổng hai nhóm")
        summary(2, boxes)
        val rows = entries(3)
        assertTrue(rows.all { it.type == types[if (it.result == "Unknown") 1 else 0] }, "Bước 3: Loại theo kết quả")
        assertEquals(boxes.take(3), MonitoringSpec.counts(rows, today), "Bước 3: số lượt hôm nay")
        val count = watching(4, cameras(4)).size
        assertTrue(count in 0..1 && count == boxes.last(), "Bước 4: 0 hoặc 1 camera")
        openLog(5, false)
        assertTrue(table.waitUntil { table.day() == today.toString() && table.badge() == boxes.first() }, "Bước 5: badge hôm nay")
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
        blocked(4, "cần xác nhận có camera đối chứng cùng Zone khác service")
    }
}
