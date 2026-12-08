package com.nextrobotics.swinefarm.tests.uxui

import com.nextrobotics.swinefarm.api.client.EventApiClient
import com.nextrobotics.swinefarm.api.spec.EventResponseSpec
import com.nextrobotics.swinefarm.core.base.UiLanguage
import com.nextrobotics.swinefarm.core.config.Credentials
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.pages.common.BellPanel
import com.nextrobotics.swinefarm.pages.common.NavBarPage
import com.nextrobotics.swinefarm.pages.events.EventsPage
import com.nextrobotics.swinefarm.tests.support.near
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertAll
import org.junit.jupiter.api.assertNotNull
import java.time.LocalDate

@Tag("TCUXUI")
@UiLanguage("")
class MobileUxUiTest : EventUxUiSupport() {
    @Test
    @Tag("TCUXUI_029") @Tag("Android") @Tag("HappyCase")
    @DisplayName("TCUXUI_029 Sidebar phủ nội dung trên Chrome Android màn dọc")
    fun TCUXUI_029() = checkPortrait()

    @Test
    @Tag("TCUXUI_030") @Tag("iOS") @Tag("HappyCase")
    @DisplayName("TCUXUI_030 Sidebar phủ nội dung trên Safari iOS màn dọc")
    fun TCUXUI_030() = checkPortrait()

    @Test
    @Tag("TCUXUI_031") @Tag("Android") @Tag("EdgeCase")
    @DisplayName("TCUXUI_031 Bố cục và hộp chuông trên Chrome Android khi xoay ngang")
    fun TCUXUI_031() = checkLandscape("xoay ngang")

    @Test
    @Tag("TCUXUI_032") @Tag("iOS") @Tag("EdgeCase")
    @DisplayName("TCUXUI_032 Bố cục và hộp chuông trên Safari iOS khi xoay ngang")
    fun TCUXUI_032() = checkLandscape("xoay ngang iOS")

    @Test
    @Tag("TCUXUI_034") @Tag("Android") @Tag("EdgeCase")
    @DisplayName("TCUXUI_034 Sidebar Android trở về ẩn sau tải lại, tab mới và đăng nhập lại")
    fun TCUXUI_034() = checkReset()

    @Test
    @Tag("TCUXUI_035") @Tag("iOS") @Tag("EdgeCase")
    @DisplayName("TCUXUI_035 Sidebar iOS trở về ẩn sau tải lại, tab mới và đăng nhập lại")
    fun TCUXUI_035() = checkReset()

    private fun checkPortrait() {
        val account = credentialsOf(Role.SYSTEM_ADMIN)
        layout.navigate(DASHBOARD)
        assertAll("Bước 1",
            { assertTrue(loginPage.waitOnLoginPage(), "Form đăng nhập chưa hiện") },
            { assertTrue(loginPage.credentialsFitViewport(), "Các ô Username, Password và nút Sign In phải nằm trong viewport") },
            { assertFalse(layout.hasHorizontalScroll(), "Trang đăng nhập cuộn ngang") },
        )
        assertTrue(loginPage.loginAndWait(account), "Bước 2: đăng nhập chưa thành công")
        assertMobileDefault(2, DASHBOARD)
        assertFullWidth(2, PORTRAIT_WIDTH)

        assertFalse(layout.hasHorizontalScroll(), "Bước 3: Dashboard cuộn ngang hoặc bị cắt mép")
        openSidebar(4)
        assertFullWidth(4, PORTRAIT_WIDTH)
        assertMobileControls(5, checkBrandAndLanguage = true)

        navBar.selectMobileMenu(EVENTS_MENU)
        assertMobileDefault(6, EventsPage.PATH)
        assertFalse(layout.hasHorizontalScroll(), "Bước 6: AI Events cuộn ngang")
        assertFullWidth(6, PORTRAIT_WIDTH)

        layout.reload()
        assertMobileDefault(7, EventsPage.PATH)
    }

    private fun checkLandscape(fixtureName: String) {
        loginOnMobile()
        val day = LocalDate.now(VN)
        val response = EventApiClient(tokenOf()).use { it.recent() }
        assertEquals(200, response.status, "Pre-condition: GET /api/events/recent")
        if (recentRowsAboveCutoff(EventResponseSpec.items(response), day).isEmpty()) {
            publish(1, fixture(fixtureName))
        }

        layout.setViewport(PORTRAIT_HEIGHT, PORTRAIT_WIDTH)
        assertMobileDefault(1, DASHBOARD)
        assertFullWidth(1, PORTRAIT_HEIGHT)
        assertTrue(layout.metricsFit(), "Bước 1: box Dashboard chồng nhau hoặc bị cắt")
        assertFalse(layout.hasHorizontalScroll(), "Bước 2: Dashboard cuộn ngang")

        layout.reload()
        assertMobileDefault(3, DASHBOARD)
        openSidebar(4)
        assertTrue(navBar.scrollToMobileAccount(), "Bước 4: không cuộn tới được thẻ tài khoản")

        navBar.selectMobileMenu(DASHBOARD_MENU)
        assertMobileDefault(5, DASHBOARD)
        assertFalse(layout.hasHorizontalScroll(), "Bước 5: Dashboard cuộn ngang")

        bell.toggle()
        assertTrue(bell.waitUntil(LIVE_MS) { bell.isOpen() && bell.rows().isNotEmpty() }, "Bước 6: hộp chuông chưa mở có dữ liệu")
        assertAll("Bước 6",
            { assertTrue(bell.withinViewport(), "Hộp chuông vượt mép màn hình") },
            { assertTrue(bell.scrollList(), "Danh sách trong hộp không cuộn được") },
            { assertTrue(bell.footerVisible() && bell.footerText() == BellPanel.FOOTER_EN, "Thiếu View All Events") },
        )

        layout.setViewport(PORTRAIT_WIDTH, PORTRAIT_HEIGHT)
        assertMobileDefault(7, DASHBOARD)
        assertFullWidth(7, PORTRAIT_WIDTH)
        assertAll("Bước 7",
            { assertFalse(layout.hasHorizontalScroll(), "Dashboard màn dọc cuộn ngang") },
            { assertTrue(layout.metricsFit(), "Box Dashboard chồng nhau hoặc bị cắt sau khi xoay dọc") },
        )
    }

    private fun checkReset() {
        val account = loginOnMobile()

        openSidebar(1)
        assertMobileControls(1)
        layout.reload()
        assertMobileDefault(2, DASHBOARD)

        openSidebar(3)
        layout.reload()
        assertMobileDefault(3, DASHBOARD)

        openSidebar(4)
        openNewTab()
        layout.navigate(EventsPage.PATH)
        assertMobileDefault(4, EventsPage.PATH)

        openSidebar(5)
        navBar.logout()
        assertTrue(loginPage.waitOnLoginPage(), "Bước 5: chưa trở về form đăng nhập")
        assertTrue(loginPage.loginAndWait(account), "Bước 6: đăng nhập lại thất bại")
        assertMobileDefault(6, DASHBOARD)
    }

    private fun loginOnMobile(): Credentials {
        val account = credentialsOf(Role.SYSTEM_ADMIN)
        loginPage.openFresh()
        assertTrue(loginPage.initialStorageWasClear(), "Pre-condition: chưa có context trình duyệt mới")
        assertTrue(loginPage.loginAndWait(account), "Pre-condition: đăng nhập thất bại")
        assertMobileDefault(0, DASHBOARD)
        return account
    }

    private fun assertMobileDefault(step: Int, path: String) {
        val heading = if (step == 0) "Pre-condition" else "Bước $step"
        assertAll(heading,
            { assertTrue(layout.waitForPath(path) && layout.waitForTitle(), "Chưa mở nội dung $path") },
            { assertTrue(layout.waitForBell(), "Không hiện chuông") },
            { assertTrue(navBar.mobileMenuVisible(), "Không hiện nút ≡") },
            { assertTrue(layout.waitUntil { !navBar.mobileSidebarVisible() }, "Sidebar chưa ẩn") },
        )
    }

    private fun assertFullWidth(step: Int, width: Int) {
        val content = layout.contentBox()
        assertNotNull(content, "Bước $step: thiếu vùng nội dung")
        assertTrue(near(content.x, 0.0) && near(content.width, width.toDouble()),
            "Bước $step: nội dung không phủ hết viewport hoặc bị sidebar đẩy lệch")
    }

    private fun openSidebar(step: Int) {
        navBar.openMobileMenu()
        assertTrue(layout.waitUntil { navBar.mobileSidebarVisible() && navBar.mobileSidebarOverlaysContent() },
            "Bước $step: sidebar chưa mở phủ lên nội dung")
    }

    private fun assertMobileControls(step: Int, checkBrandAndLanguage: Boolean = false) {
        assertAll("Bước $step",
            { assertTrue(navBar.waitUntil { NavBarPage.USER_MANAGEMENT_EN in navBar.menuNames() }, "Chưa tải mục User Management") },
            { assertEquals(NavBarPage.MENU_EN, navBar.menuNames(), "12 mục theo thứ tự") },
            { assertTrue(navBar.scrollToMobileAccount() && navBar.accountCard().hasLogoutIcon, "Thiếu thẻ tài khoản hoặc icon đăng xuất") },
        )
        if (checkBrandAndLanguage) {
            assertEquals(emptyList<String>(), navBar.missingMobileSidebarControls(), "Bước $step: thành phần thiếu trong sidebar")
        }
    }

    companion object {
        private const val PORTRAIT_WIDTH = 390
        private const val PORTRAIT_HEIGHT = 844
        private const val DASHBOARD = "/"
    }
}
