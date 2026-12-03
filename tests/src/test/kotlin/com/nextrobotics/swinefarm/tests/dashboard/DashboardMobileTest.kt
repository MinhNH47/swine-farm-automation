package com.nextrobotics.swinefarm.tests.dashboard

import com.nextrobotics.swinefarm.api.spec.DashboardSpec
import com.nextrobotics.swinefarm.api.spec.ResponseSpec
import com.nextrobotics.swinefarm.data.factory.TestDataFactory
import com.nextrobotics.swinefarm.pages.common.DashboardPage
import com.nextrobotics.swinefarm.pages.common.NavBarPage
import com.nextrobotics.swinefarm.pages.events.EventDetailPage
import com.nextrobotics.swinefarm.pages.events.EventsPage
import com.nextrobotics.swinefarm.tests.support.below
import com.nextrobotics.swinefarm.tests.support.leftOf
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

@Tag("TCDASH")
class DashboardMobileTest : DashboardTestSupport() {
    @Test
    @Tag("TCDASH_032")
    @Tag("HappyCase")
    @Tag("Android")
    @DisplayName("TCDASH_032 Bố cục và xoay màn hình Android")
    fun TCDASH_032() = verifyMobileLayout()

    @Test
    @Tag("TCDASH_033")
    @Tag("HappyCase")
    @Tag("iOS")
    @DisplayName("TCDASH_033 Bố cục và xoay màn hình iOS")
    fun TCDASH_033() = verifyMobileLayout()

    @Test
    @Tag("TCDASH_034")
    @Tag("E2ECase")
    @Tag("Android")
    @DisplayName("TCDASH_034 Live cập nhật và đổi ngôn ngữ Android")
    fun TCDASH_034() = verifyMobileEvent("phone Android")

    @Test
    @Tag("TCDASH_035")
    @Tag("E2ECase")
    @Tag("iOS")
    @DisplayName("TCDASH_035 Live cập nhật và đổi ngôn ngữ iOS")
    fun TCDASH_035() = verifyMobileEvent("phone iOS")

    private fun verifyMobileLayout() {
        dashboard.setViewport(WIDTH, HEIGHT)
        openDashboard(mobile = true)
        assertAll(
            { assertTrue(!navBar.isMobileSidebarOnScreen(), "Bước 1: Sidebar mặc định ẩn") },
            { assertTrue(layout.waitForMobileMenu(), "Bước 1: Header thiếu nút menu") },
            { assertTrue(layout.waitForBell(), "Bước 1: Header thiếu chuông") },
        )
        assertTrue(layout.titleText() == DashboardPage.TITLE && dashboard.subtitle(), "Bước 1: Tiêu đề và phụ đề")
        assertTwoColumns(2)
        layout.scrollContentToBottom()
        assertAll(
            { assertTrue(dashboard.panelBoxes().zipWithNext().all { (top, bottom) -> below(bottom, top) },
                "Bước 3: Bốn khối phải xếp dọc theo thứ tự") },
            { assertEquals(emptyList<String>(), dashboard.panelsOutsideViewport(WIDTH),
                "Bước 3: Khối Dashboard vượt bề ngang") },
        )
        val tooltip = dashboard.trendTooltip(6, touch = true).joinToString(" ")
        assertTrue(today().format(DAY_LABEL) in tooltip && "Total" in tooltip &&
            Regex("""\d""").containsMatchIn(tooltip), "Bước 4: Một lần chạm hiện ngày và tổng")
        if (dashboard.pigBarCount() == 0) blocked(5, "Dev cung cấp ít nhất một phiên đếm đã lưu")
        val bar = dashboard.pigTooltip(0, touch = true).joinToString(" ")
        assertTrue(PIG_TOOLTIP.all { bar.contains(it, true) }, "Bước 5: Một lần chạm hiện ID, chiều, AI Count và cổng")
        assertTrue(!layout.hasHorizontalOverflow() && dashboard.panelsFit(WIDTH), "Bước 6: Không cuộn ngang hoặc cắt nội dung")
        if (!dashboard.liveScrollable()) blocked(7, "Cần đủ event Live để cuộn trong khối")
        val outer = layout.contentScrollTop()
        assertTrue(dashboard.scrollLiveToBottom() && layout.contentScrollTop() == outer,
            "Bước 7: Khối Live cuộn độc lập với trang")
        dashboard.setViewport(HEIGHT, WIDTH)
        assertTrue(dashboard.waitUntil {
            !navBar.isMobileSidebarOnScreen() && dashboard.panelsFit(HEIGHT) &&
                dashboard.metricLayoutFits(DashboardPage.LABELS) && !layout.hasHorizontalOverflow()
        }, "Bước 8: Bố cục màn ngang vừa khung và sidebar ẩn")
        dashboard.setViewport(WIDTH, HEIGHT)
        assertTwoColumns(9)
        assertTrue(dashboard.panelBoxes().zipWithNext().all { (top, bottom) -> below(bottom, top) } &&
            dashboard.panelsFit(WIDTH) && !layout.hasHorizontalOverflow(), "Bước 9: Trở lại bố cục dọc")
    }

    private fun verifyMobileEvent(prefix: String) {
        mqtt(2, isolated = true)
        dashboard.setViewport(WIDTH, HEIGHT)
        openDashboard(mobile = true)
        val priorCritical = critical(1)
        val priorLive = liveCount(1)
        val seed = event(prefix)
        clearNetwork()
        assertTrue(dashboard.waitUntil(publishTimed(2, seed)) {
            critical() == priorCritical + 1 && dashboard.liveCount() == priorLive + 1 &&
                dashboard.liveRows().firstOrNull()?.contains(seed.detectedObject) == true
        }, "Bước 3: Live và box cập nhật trong 5 giây không tải lại")
        assertNoReload(3)
        val row = present(dashboard.liveRow(seed.detectedObject), "Bước 3: Thiếu dòng mới")
        assertTrue(row.hasIcon && row.fits && listOf(CRITICAL, NEW, TestDataFactory.DEFAULT_ZONE).all { it in row.lines } &&
            row.time.size == 2 && CLOCK_PATTERN.matches(row.time.last()), "Bước 3: Nội dung dòng Live trên điện thoại")
        val response = response(4)
        val apiRows = live(response, 4)
        assertTrue(DashboardSpec.containsEvent(apiRows, seed.detectedObject), "Bước 4: API thiếu event vừa tạo")
        assertEquals(priorCritical + 1, totals(response, 4).critical, "Bước 4: Box phải khớp API")
        dashboard.clickLiveRow(seed.detectedObject, touch = true)
        val id = present(EventDetailPage().waitForDetail(), "Bước 5: Chi tiết event chưa mở")
        assertTrue(!layout.hasHorizontalOverflow() && apiRows.any {
            ResponseSpec.hasValue(it, id) && ResponseSpec.hasValue(it, seed.detectedObject)
        }, "Bước 5: Đúng chi tiết event và không tràn ngang")
        layout.tapMobileMenu()
        assertDrawer(6)
        navBar.switchLanguage("VI")
        assertTrue(navBar.languageButtonBackground("VI").matches(NavBarPage.ACTIVE_BG), "Bước 7: Nút VI nền xanh")
        navBar.tapMenu(DASH_VI)
        assertTrue(dashboard.waitForPath("/") && dashboard.subtitle(true) && !navBar.isMobileSidebarOnScreen(),
            "Bước 8: Dashboard VI và drawer tự ẩn")
        assertTwoColumns(8, vi = true)
        assertTrue(!layout.hasHorizontalOverflow(), "Bước 8: Dashboard VI không cuộn ngang")
        dashboard.clickLiveDetails(languageVi = true, touch = true)
        assertTrue(events.waitForPath(EventsPage.PATH) && layout.titleText() == EVENTS_VI, "Bước 9: Mở Sự kiện AI")
        layout.tapMobileMenu()
        assertDrawer(10)
        navBar.switchLanguage("EN")
        assertTrue(navBar.languageButtonBackground("EN").matches(NavBarPage.ACTIVE_BG) && layout.titleText() == EVENTS_MENU,
            "Bước 11: Giao diện EN và nút EN nền xanh")
    }

    private fun assertDrawer(step: Int) {
        assertTrue(layout.waitUntil { navBar.isMobileSidebarOnScreen() && layout.hasMobileMenuBackdrop() },
            "Bước $step: Drawer chưa phủ lên trang")
    }

    private fun assertTwoColumns(step: Int, vi: Boolean = false) {
        val labels = if (vi) DashboardPage.LABELS_VI else DashboardPage.LABELS
        metrics(step, vi)
        val cards = dashboard.metricBoxes(labels)
        assertTrue(leftOf(cards[0], cards[1]) && leftOf(cards[2], cards[3]) &&
            below(cards[2], cards[0]) && below(cards[3], cards[1]) && dashboard.metricLayoutFits(labels),
            "Bước $step: 4 box phải xếp 2 cột và nhãn/số nằm trọn trong box")
    }

    companion object {
        private const val WIDTH = 390
        private const val HEIGHT = 844
        private const val DASH_VI = "Bảng điều khiển"
        private const val EVENTS_VI = "Sự kiện AI"
        private val CLOCK_PATTERN = Regex("""\d{2}:\d{2}""")
        private val PIG_TOOLTIP = listOf("Session ID", "Direction", "AI Count", "Gate")
    }
}
