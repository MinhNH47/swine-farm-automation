package com.nextrobotics.swinefarm.tests.ppe

import com.nextrobotics.swinefarm.api.client.PpeApiClient
import com.nextrobotics.swinefarm.pages.ppe.PpePage
import com.nextrobotics.swinefarm.pages.ppe.PpePage.Box
import com.nextrobotics.swinefarm.pages.ppe.PpePage.Tab
import com.nextrobotics.swinefarm.tests.support.below
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

class PpeMobileTest : PpeLiveSupport() {

    @Test
    @Tag("TCPPE_023") @Tag("HappyCase") @Tag("Android")
    @DisplayName("TCPPE_023 PPE Compliance trên Android, màn dọc và ngang")
    fun TCPPE_023() = checkMobile()

    @Test
    @Tag("TCPPE_024") @Tag("HappyCase") @Tag("iOS")
    @DisplayName("TCPPE_024 PPE Compliance trên iOS, màn dọc và ngang")
    fun TCPPE_024() = checkMobile()

    private fun checkMobile() {
        qaOrigin()
        val camera = dedicatedCamera()
        loginAs(waitForSidebar = false)
        assertTrue(layout.waitForMobileMenu(), "Điều kiện đầu: đăng nhập và thấy menu mobile")
        ppe.navigate(PpePage.PATH)
        assertTrue(ppe.waitForTitle(PpePage.TITLE, OPEN_LIMIT), "Bước 1: trang mở")
        numbers(1)
        val boxes = Box.entries.map { ppe.box(it)?.position }
        assertAll(
            { assertFalse(navBar.isMobileSidebarOnScreen(), "Bước 1: sidebar ẩn") },
            { assertTrue(below(boxes.last(), boxes.first()), "Bước 1: 3 box xếp lại nhiều hàng") },
            { assertNoScroll(1) },
        )
        select(camera, 2)
        start(camera, 2)
        assertTrue(video.recentShown() && video.recentFits(), "Bước 3: khối Recent PPE results nằm đủ trong màn hình")
        assertEquals(200, video.refresh(PpeApiClient.LOG)?.status, "Bước 3: icon tải lại gọi API lượt gần đây")
        stop(camera, 4)

        openLog(5)
        assertTrue(accessLog.scrollTableToEnd() && accessLog.scrollOffset().toDouble() > 0, "Bước 5: bảng cuộn ngang trong khung tới cột cuối")
        assertNoScroll(5)
        val row = accessLog.rows().firstOrNull { accessLog.hasEye(it) } ?: blocked(6, "cần ít nhất 1 lượt trong nhật ký")
        assertTrue(accessLog.openEvidence(row) && accessLog.waitForEvidenceContent(), "Bước 6: hộp ảnh bằng chứng mở")
        assertTrue(accessLog.fits(), "Bước 6: hộp vừa màn hình")
        assertTrue(accessLog.closeEvidence(), "Bước 6: X đóng hộp")

        ppe.setViewport(LANDSCAPE_WIDTH, PORTRAIT_WIDTH)
        Tab.entries.reversed().forEach { tab ->
            ppe.openTab(tab)
            assertTrue(ppe.waitUntil { ppe.tabs().map { it.text } == Tab.entries.map { it.en } && ppe.numbers().size == Box.entries.size }, "Bước 7: đủ tab và box ở màn ngang")
            assertNoScroll(7)
        }
    }

    private fun assertNoScroll(step: Int) = assertFalse(ppe.hasHorizontalScroll(), "Bước $step: trang không cuộn ngang")

    private companion object {
        const val LANDSCAPE_WIDTH = 844
        const val PORTRAIT_WIDTH = 390
    }
}
