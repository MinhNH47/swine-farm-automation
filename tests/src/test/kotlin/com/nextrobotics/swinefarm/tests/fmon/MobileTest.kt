package com.nextrobotics.swinefarm.tests.fmon

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import com.nextrobotics.swinefarm.pages.common.LayoutPage
import com.nextrobotics.swinefarm.pages.fmon.MonitoringPage
import com.nextrobotics.swinefarm.tests.support.below

class MobileTest : MonitoringSupport() {
    @Test
    @Tag("TCFMON_024") @Tag("HappyCase") @Tag("Android")
    @DisplayName("TCFMON_024 Android Chrome dọc và ngang")
    fun TCFMON_024() = mobile()

    @Test
    @Tag("TCFMON_025") @Tag("HappyCase") @Tag("iOS")
    @DisplayName("TCFMON_025 iOS Safari dọc và ngang")
    fun TCFMON_025() = mobile()

    private fun mobile() {
        qaOrigin()
        loginAs(waitForSidebar = false)
        val start = System.nanoTime()
        view.navigate(MonitoringPage.PATH)
        assertTrue(observeWithin(view, start, OPEN_LIMIT) { view.values().size == 4 && view.currentPath() == MonitoringPage.PATH },
            "Bước 1: mở trong 10 giây")
        assertTrue(!navBar.isMobileSidebarOnScreen() && LayoutPage().waitForMobileMenu(), "Bước 1: sidebar ẩn, có menu")
        val boxes = view.boxes().mapNotNull { it.position }
        assertTrue(boxes.size == 4 && below(boxes.last(), boxes.first()) && boxes.all { it.x >= 0 && it.x + it.width <= 390 },
            "Bước 1: xếp lại bốn box")
        select(2)
        assertTrue(video.recentBelow() && !view.hasHorizontalScroll(), "Bước 2: danh sách dưới video, không tràn")
        assertTrue(view.buttonState(MonitoringPage.START)?.enabled == true && view.buttonState(MonitoringPage.STOP)?.enabled == false,
            "Bước 2: pipeline dừng")
        openLog(3)
        val left = table.scrollOffset().toDouble()
        assertTrue(table.scrollTableToEnd() && table.scrollOffset().toDouble() > left && !view.hasHorizontalScroll(), "Bước 3: cuộn trong bảng")
        val row = table.rows().firstOrNull { table.hasEye(it) && !table.lockedEye(it) } ?: blocked(4, "cần ảnh")
        assertTrue(table.openEvidence(row) && table.waitForEvidenceContent() && table.fits(), "Bước 4: ảnh và hộp vừa màn hình")
        val file = table.pressEvidenceDownload(OPEN_LIMIT).singleOrNull()
        assertTrue(file != null && isImage(file.bytes) && table.closeEvidence(), "Bước 4: tải ảnh và đóng")
        view.setViewport(844, 390)
        assertTrue(view.waitUntil { !view.hasHorizontalScroll() && view.boxes().size == 4 &&
            table.headers().size == 8 && !navBar.isMobileSidebarOnScreen() }, "Bước 5: ngang không tràn")
        blocked(5, "cần vuốt và xoay trên thiết bị thật")
    }
}
