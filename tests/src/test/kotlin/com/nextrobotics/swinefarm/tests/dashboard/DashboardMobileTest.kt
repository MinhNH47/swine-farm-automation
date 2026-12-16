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
import com.nextrobotics.swinefarm.tests.support.near
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

@Tag("TCDASH")
class DashboardMobileTest : DashboardTestSupport() {
    @Test
    @Tag("TCDASH_037")
    @Tag("HappyCase")
    @Tag("Android")
    @DisplayName("TCDASH_037 Bố cục và xoay màn hình Android")
    fun TCDASH_037() = verifyMobileLayout()

    @Test
    @Tag("TCDASH_038")
    @Tag("HappyCase")
    @Tag("iOS")
    @DisplayName("TCDASH_038 Bố cục và xoay màn hình iOS")
    fun TCDASH_038() = verifyMobileLayout()

    @Test
    @Tag("TCDASH_039")
    @Tag("E2ECase")
    @Tag("Android")
    @DisplayName("TCDASH_039 Live cập nhật và đổi ngôn ngữ Android")
    fun TCDASH_039() = verifyMobileEvent("phone Android")

    @Test
    @Tag("TCDASH_040")
    @Tag("E2ECase")
    @Tag("iOS")
    @DisplayName("TCDASH_040 Live cập nhật và đổi ngôn ngữ iOS")
    fun TCDASH_040() = verifyMobileEvent("phone iOS")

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
        verifyVerticalPanels(3)
        val tooltip = present(dashboard.trendPoint(6, touch = true), "Bước 4: Một lần chạm phải mở tooltip ngày hôm nay")
        assertEquals(today().format(DATE_LABEL), tooltip.date, "Bước 4: Ngày của tooltip")
        assertEquals(tooltip.total, tooltip.severity.values.sum(), "Bước 4: Tổng theo mức")
        assertEquals(tooltip.total, tooltip.breakdown.values.sum(), "Bước 4: Tổng khớp các số theo Event Type")
        if (dashboard.pigBarCount() == 0) blocked(5, "Dev cung cấp ít nhất một phiên đếm đã lưu")
        val bar = dashboard.pigTooltip(0, touch = true).joinToString(" ")
        assertTrue(PIG_TOOLTIP.all { bar.contains(it, true) }, "Bước 5: Một lần chạm hiện số In, Out và số phiên")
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
        verifyVerticalPanels(9)
        assertTrue(!layout.hasHorizontalOverflow(), "Bước 9: Trở lại bố cục dọc không tràn ngang")
    }

    private fun verifyVerticalPanels(step: Int) {
        val panels = dashboard.panelBoxes()
        val cards = dashboard.metricBoxes()
        val left = present(cards[0], "Bước $step: Thiếu box bên trái")
        val right = present(cards[1], "Bước $step: Thiếu box bên phải")
        assertAll(
            { assertTrue(panels.zipWithNext().all { (top, bottom) -> below(bottom, top) },
                "Bước $step: Bảy khối phải xếp dọc theo thứ tự") },
            { assertEquals(emptyList<String>(), dashboard.panelsOutsideViewport(WIDTH), "Bước $step: Khối vượt bề ngang") },
            { assertTrue(panels.all { it != null && near(it.x, left.x) && near(it.x + it.width, right.x + right.width) },
                "Bước $step: Mỗi khối phải rộng bằng hàng box") },
            { assertTrue(dashboard.chartLabelsFit(), "Bước $step: Nhãn trục phải nằm trong khung và không đè nhau") },
        )
    }

    private fun verifyMobileEvent(prefix: String) {
        mqtt(2, isolated = true)
        dashboard.setViewport(WIDTH, HEIGHT)
        openDashboard(mobile = true)
        val priorCritical = critical(1)
        val priorLive = liveCount(1)
        val seed = event(prefix)
        clearNetwork()
        assertTrue(observedWithin(publishTimed(2, seed)) {
            critical() == priorCritical + 1 && dashboard.liveCount() == priorLive + 1 &&
                dashboard.liveRows().firstOrNull()?.contains(seed.detectedObject) == true
        }, "Bước 3: Live và box cập nhật trong 5 giây không tải lại")
        assertNoReload(3)
        val row = present(dashboard.liveRow(seed.detectedObject), "Bước 3: Thiếu dòng mới")
        assertTrue(row.hasIcon && row.fits && listOf(CRITICAL, NEW, TestDataFactory.DEFAULT_ZONE).all { it in row.lines } &&
            row.time == eventDisplayTime(seed), "Bước 3: Nội dung dòng Live trên điện thoại")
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
        val labels = if (vi) DashboardPage.LABELS_VI + DashboardPage.MOBILE_TIME_VI else
            DashboardPage.LABELS + listOf(
                fixture(step, "SF_DASH_ALERT_TIME_EN", "Cần nhãn thời gian hiển thị cảnh báo"),
                fixture(step, "SF_DASH_PROCESS_TIME_EN", "Cần nhãn thời gian xử lý"),
            )
        metrics(step, vi)
        val cards = dashboard.metricBoxes(labels)
        val aligned = cards.chunked(2).all { (left, right) ->
            left != null && right != null && leftOf(left, right) &&
                near(left.y, right.y)
        }
        assertTrue(aligned &&
            below(cards[2], cards[0]) && below(cards[3], cards[1]) &&
                below(cards[4], cards[2]) && below(cards[5], cards[3]) && dashboard.metricLayoutFits(labels),
            "Bước $step: 6 box phải xếp 2 cột và nhãn/số nằm trọn trong box")
    }

    companion object {
        private const val WIDTH = 390
        private const val HEIGHT = 844
        private const val DASH_VI = "Bảng điều khiển"
        private const val EVENTS_VI = "Sự kiện AI"
        private val PIG_TOOLTIP = listOf("In", "Out", "Session")
    }
}
