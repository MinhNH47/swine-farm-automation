package com.nextrobotics.swinefarm.tests.lang

import com.nextrobotics.swinefarm.pages.common.DashboardPage

import com.nextrobotics.swinefarm.core.base.UiLanguage
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.pages.common.NavBarPage
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull

class LanguageMobileTest : LanguageTest() {

    @Test
    @Tag("TCLANG_021")
    @Tag("HappyCase")
    @Tag("Android")
    @UiLanguage("")
    @DisplayName("TCLANG_021 Android Chrome giữ VI sau tải lại và đăng xuất")
    fun TCLANG_021() = verifyMobileSession()

    @Test
    @Tag("TCLANG_022")
    @Tag("HappyCase")
    @Tag("iOS")
    @UiLanguage("")
    @DisplayName("TCLANG_022 iOS WebKit giữ VI sau tải lại và đăng xuất")
    fun TCLANG_022() = verifyMobileSession()

    @Test
    @Tag("TCLANG_023")
    @Tag("EdgeCase")
    @Tag("Android")
    @DisplayName("TCLANG_023 Android Chrome bố cục VI khi xoay ngang và dọc")
    fun TCLANG_023() = verifyRotation()

    @Test
    @Tag("TCLANG_024")
    @Tag("EdgeCase")
    @Tag("iOS")
    @DisplayName("TCLANG_024 iOS WebKit bố cục VI khi xoay ngang và dọc")
    fun TCLANG_024() = verifyRotation()

    private fun verifyMobileSession() {
        portrait()
        loginPage.openFresh()
        loginIn(1, vi = false)
        assertTrue(loginPage.initialStorageWasClear(), "Bước 1: hồ sơ riêng tư chưa đặt ngôn ngữ")
        assertTrue(layout.viewportMatches(PORTRAIT_WIDTH, PORTRAIT_HEIGHT), "Bước 1: viewport dọc đúng kích thước")

        mobileLogin(2, freshLoginPage = false)
        drawerClosed(2)
        assertTrue(layout.isMobileMenuVisible() && layout.isBellVisible(), "Bước 2: header có nút menu và chuông")
        openDrawer(3)
        selected(3, vi = false)
        val document = layout.documentIdentity()
        navBar.tapLanguage(VI)
        sidebarIn(4, vi = true)
        assertTrue(NavBarPage.EVENTS_MENU_VI in navBar.menuNames(), "Bước 4: sidebar có Sự kiện AI")
        assertEquals(document, layout.documentIdentity(), "Bước 4: đổi VI không tải lại document")

        navBar.tapMenu(NavBarPage.MENU_VI.first())
        drawerClosed(5)
        dashboardIn(5, vi = true)
        assertTrue(DASH_METRICS_VI.all(layout::contentHasText), "Bước 5: đủ bốn nhãn box Dashboard VI")
        assertFalse(layout.hasHorizontalScroll(), "Bước 5: không cuộn ngang")
        layout.reload()
        dashboardIn(6, vi = true)
        drawerClosed(6)
        assertEquals("vi", loginPage.languageStorage(), "Bước 6: cpf_lang còn vi")
        assertFalse(layout.hasHorizontalScroll(), "Bước 6: tải lại không cuộn ngang")

        openBell(7, vi = true, touch = true)
        assertTrue(bell.fitsHorizontally(), "Bước 7: hộp chuông nằm trọn theo bề ngang viewport")
        openDrawer(8)
        assertTrue(navBar.isAccountCardInViewport() && navBar.isLogoutVisible(), "Bước 8: thấy thẻ tài khoản và nút đăng xuất")
        navBar.tapLogout()
        loginIn(9, vi = true)
        loginPage.switchLanguage(EN, touch = true)
        loginIn(10, vi = false)
        val card = loginPage.cardBox()
        assertNotNull(card, "Bước 10: thẻ đăng nhập có bố cục hiển thị")
        assertTrue(card.x >= 0 && card.x + card.width <= PORTRAIT_WIDTH && !loginPage.hasHorizontalScroll(),
            "Bước 10: thẻ đăng nhập vừa viewport và trang không cuộn ngang")
    }

    private fun verifyRotation() {
        portrait()
        mobileLogin(1, freshLoginPage = true)
        openDrawer(1)
        selected(1, vi = false)
        navBar.tapLanguage(VI)
        sidebarIn(2, vi = true)
        localizedMenuFits(2)

        navBar.tapMenu(NavBarPage.MENU_VI.first())
        drawerClosed(3)
        dashboardIn(3, vi = true)
        assertTrue(dashboard.waitUntil(TIMEOUT) { dashboard.metricLabelsClearOfValues(MOBILE_METRICS_VI) },
            "Bước 3: sáu nhãn trong box, không chồng số")
        assertFalse(dashboard.hasHorizontalScroll(), "Bước 3: Dashboard không cuộn ngang")
        assertTrue(layout.scrollContentToBottom() > 0, "Bước 4: cuộn tới cuối Dashboard")
        assertTrue(layout.visibleHeadingFits(LIVE_VI), "Bước 4: tiêu đề Live nằm trọn viewport")

        openDrawer(5)
        navBar.tapMenu(NavBarPage.EVENTS_MENU_VI)
        drawerClosed(6)
        eventsIn(6, vi = true)
        assertTrue(events.waitForRows(), "Bước 6: trang Sự kiện AI đã tải dữ liệu")
        assertTrue(events.summaryLabelsFit(), "Bước 6: bốn nhãn box Sự kiện AI vừa khung và không chồng số")
        contentFits(6)
        openDrawer(7)
        navBar.tapMenu(NavBarPage.USER_MANAGEMENT_VI)
        drawerClosed(8)
        assertTrue(layout.waitUntil(TIMEOUT) { layout.currentPath() == USERS &&
            layout.isHeadingVisible(NavBarPage.USER_MANAGEMENT_VI) }, "Bước 8: User Management mở ở VI")
        contentFits(8)

        layout.setViewport(PORTRAIT_HEIGHT, PORTRAIT_WIDTH)
        assertTrue(layout.viewportMatches(PORTRAIT_HEIGHT, PORTRAIT_WIDTH), "Bước 9: viewport xoay ngang")
        drawerClosed(9)
        assertTrue(layout.isHeadingVisible(NavBarPage.USER_MANAGEMENT_VI), "Bước 9: trang /users giữ ngôn ngữ VI")
        contentFits(9)
        openDrawer(10)
        navBar.scrollToAccountCard()
        assertTrue(navBar.isAccountCardInViewport(), "Bước 10: cuộn để thẻ tài khoản nằm trong viewport")
        localizedMenuFits(10)

        navBar.tapLanguage(EN)
        sidebarIn(11, vi = false)
        assertEquals(NavBarPage.MENU_EN, navBar.menuNames(), "Bước 11: đủ 12 nhãn EN")
        assertTrue(layout.waitUntil(TIMEOUT) { layout.isHeadingVisible(NavBarPage.USER_MANAGEMENT_EN) },
            "Bước 11: trang /users đã đổi sang EN")
        portrait()
        assertTrue(layout.viewportMatches(PORTRAIT_WIDTH, PORTRAIT_HEIGHT), "Bước 12: xoay về viewport dọc")
        contentFits(12)
    }

    private fun mobileLogin(step: Int, freshLoginPage: Boolean) {
        if (freshLoginPage) loginPage.open()
        assertTrue(loginPage.loginAndWait(credentialsOf(Role.SYSTEM_ADMIN)), "Bước $step: đăng nhập trên điện thoại")
        assertTrue(layout.waitForBell(), "Bước $step: header đã tải")
        dashboardIn(step, vi = false)
    }

    private fun openDrawer(step: Int) {
        layout.tapMobileMenu()
        assertTrue(layout.waitUntil(TIMEOUT) { navBar.isMobileSidebarOnScreen() && layout.hasMobileMenuBackdrop() },
            "Bước $step: drawer trượt ra và phủ lên trang")
    }

    private fun drawerClosed(step: Int) {
        assertTrue(layout.waitUntil(TIMEOUT) { !navBar.isMobileSidebarOnScreen() && !layout.hasMobileMenuBackdrop() },
            "Bước $step: drawer ẩn")
    }

    private fun localizedMenuFits(step: Int) {
        assertEquals(NavBarPage.MENU_VI, navBar.menuNames(), "Bước $step: đủ 12 nhãn VI với đúng thứ tự")
        assertTrue(navBar.menuItemsClipped(allowWrapping = true).isEmpty(), "Bước $step: các nhãn không bị cắt hoặc chồng mục khác")
    }

    private fun contentFits(step: Int) = assertAll(
        { assertTrue(layout.visibleControlTextFits(), "Bước $step: chữ nút, tiêu đề và tab nằm trong khung") },
        { assertTrue(layout.filterAndActionLayoutFits(), "Bước $step: nút, tab và lọc không chồng nhau hoặc tràn") },
        { assertFalse(layout.hasHorizontalScroll(), "Bước $step: không cuộn ngang cả trang") },
    )

    private fun portrait() = layout.setViewport(PORTRAIT_WIDTH, PORTRAIT_HEIGHT)

    companion object {
        private const val PORTRAIT_WIDTH = 390
        private const val PORTRAIT_HEIGHT = 844
        private const val LIVE_VI = "Sự kiện nghiêm trọng — Trực tiếp"
        private val MOBILE_METRICS_VI = DASH_METRICS_VI + DashboardPage.MOBILE_TIME_VI
    }
}
