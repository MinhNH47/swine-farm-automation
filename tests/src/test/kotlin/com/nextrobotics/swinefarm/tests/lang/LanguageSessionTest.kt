package com.nextrobotics.swinefarm.tests.lang

import com.nextrobotics.swinefarm.api.client.EventApiClient
import com.nextrobotics.swinefarm.api.client.UserApiClient
import com.nextrobotics.swinefarm.api.spec.UserListSpec
import com.nextrobotics.swinefarm.core.base.UiLanguage
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.pages.camera.CameraManagementPage
import com.nextrobotics.swinefarm.pages.common.DashboardPage
import com.nextrobotics.swinefarm.pages.common.EventBellPage
import com.nextrobotics.swinefarm.pages.common.LayoutPage
import com.nextrobotics.swinefarm.pages.common.LoginPage
import com.nextrobotics.swinefarm.pages.common.NavBarPage
import com.nextrobotics.swinefarm.pages.events.EventDetailPage
import com.nextrobotics.swinefarm.pages.events.EventsPage
import java.nio.file.Path
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import org.junit.jupiter.api.io.TempDir

@Tag("Windows")
class LanguageSessionTest : LanguageTest() {

    @Test
    @Tag("TCLANG_001")
    @Tag("HappyCase")
    @DisplayName("TCLANG_001 Đổi ngôn ngữ tức thì ở Dashboard, sidebar và chuông")
    fun TCLANG_001() {
        loginAs()
        dashboardIn(1, vi = false)
        assertTrue(dashboard.waitUntil(TIMEOUT) {
            dashboard.metricValues(DASH_METRICS_EN).all { it?.firstOrNull()?.isDigit() == true }
        },
            "Bước 1: số của 4 box Dashboard đã tải")
        val numbers = dashboard.metricValues(DASH_METRICS_EN)
        val document = layout.documentIdentity()
        layout.watchContentVisibility(NavBarPage.PRODUCT_NAME)
        clearNetwork()
        assertTrue(startedRequests().isEmpty(), "Bước 1: Network trống")

        navBar.switchLanguage(VI)
        sidebarIn(2, vi = true)
        switchColors(2, vi = true)
        assertFalse(layout.contentDisappeared(), "Bước 2: tiêu đề Dashboard không biến mất trong lúc đổi ngôn ngữ")
        assertEquals(document, layout.documentIdentity(), "Bước 2: không tải lại hoặc thay document")
        dashboardIn(3, vi = true)
        assertEquals(numbers, dashboard.metricValues(DASH_METRICS_VI), "Bước 3: số trong 4 box camera, event và heo giữ nguyên")
        assertNoLanguageCalls(4)
        assertEquals("vi", loginPage.languageStorage(), "Bước 5: cpf_lang là vi")
        openBell(6, vi = true)
        bell.toggle()
        assertTrue(bell.waitUntil(TIMEOUT) { !bell.isOpen() }, "Bước 7: bấm lại đóng hộp")
        switchToEnglish(8)
        dashboardIn(8, vi = false)
        assertEquals(document, layout.documentIdentity(), "Bước 8: chiều EN cũng giữ document")
        openBell(9, vi = false)
        assertEquals("en", loginPage.languageStorage(), "Bước 10: cpf_lang là en")
    }

    @Test
    @Tag("TCLANG_002")
    @Tag("EdgeCase")
    @DisplayName("TCLANG_002 Giữ event, đường dẫn và phiên khi đổi ngôn ngữ")
    fun TCLANG_002() {
        val fixture = seed(1, "TCLANG trang sau seed")
        publish(1, fixture, setup = true)
        loginAs()
        val token = browserToken(1)
        val detail = EventDetailPage()
        navBar.clickMenu(NavBarPage.EVENTS_MENU_EN)
        awaitFixture(1, fixture)
        val eventCode = events.eventCode(fixture.detectedObject)
        events.clickViewEvidence(fixture.detectedObject)
        val id = detail.waitForDetail()
        assertNotNull(id, "Bước 1: mở được đường dẫn chi tiết event")
        val path = "${EventsPage.PATH}/$id"
        assertTrue(detail.waitUntil(TIMEOUT) { detail.currentPath() == path && detail.isEventHeadingVisible(eventCode) },
            "Bước 1: /events/<id> thuộc đúng event Seed")

        navBar.switchLanguage(VI)
        verifyDetail(2, detail, path, eventCode)
        activeMenu(2, NavBarPage.EVENTS_MENU_VI)
        clearNetwork()
        detail.reload()
        verifyDetail(3, detail, path, eventCode)
        assertFalse(visitedPaths().any { it == DashboardPage.PATH || it == LoginPage.PATH },
            "Bước 3: F5 không đi qua Dashboard hoặc đăng nhập")

        val viUsers = NavBarPage.USER_MANAGEMENT_VI
        val enUsers = NavBarPage.USER_MANAGEMENT_EN
        navBar.clickMenu(viUsers)
        assertTrue(layout.waitUntil(TIMEOUT) { layout.currentPath() == USERS && layout.isHeadingVisible(viUsers) &&
            layout.dataRowCount() > 0 }, "Bước 4: /users ở tiếng Việt và đã tải danh sách")
        activeMenu(4, viUsers)
        val rows = layout.dataRowCount()
        navBar.switchLanguage(EN)
        assertTrue(layout.waitUntil(TIMEOUT) { layout.currentPath() == USERS && layout.isHeadingVisible(enUsers) },
            "Bước 5: trang giữ /users và đổi sang tiếng Anh")
        activeMenu(5, enUsers)
        assertEquals(rows, layout.dataRowCount(), "Bước 5: giữ số dòng người dùng")
        assertTrue(token == browserToken(6) && LoginPage.PATH !in visitedPaths(), "Bước 6: token giữ nguyên, không đăng xuất")
        assertEquals(200, UserApiClient(token).use { it.list().status }, "Bước 7: GET /api/users với token mốc trả 200")
    }

    @Test
    @Tag("TCLANG_003")
    @Tag("EdgeCase")
    @DisplayName("TCLANG_003 Bấm nhanh EN và VI hai lượt, giao diện và giá trị lưu theo lần bấm cuối")
    fun TCLANG_003() {
        loginAs()
        navBar.clickMenu(NavBarPage.EVENTS_MENU_EN)
        eventsIn(1, vi = false)
        assertTrue(events.waitForRows(), "Bước 1: bảng đã tải trước khi ghi Network")
        val initialConsoleIssues = consoleIssueCount()
        val document = layout.documentIdentity()

        toggleRapidly(first = EN, last = VI)
        eventsScreenIn(2, vi = true)
        assertEquals(document, layout.documentIdentity(), "Bước 2: trang không tải lại sau 20 lần bấm")
        switchColors(3, vi = true)
        assertOneLanguageSelected(3)
        assertNoLanguageCalls(4)
        assertEquals("vi", loginPage.languageStorage(), "Bước 5: cpf_lang là vi")
        events.reload()
        eventsScreenIn(6, vi = true)
        assertTrue(events.waitForRows(), "Bước 6: bảng đã tải lại")
        val firstRoundIssues = consoleIssueCount()

        val reloaded = layout.documentIdentity()
        toggleRapidly(first = VI, last = EN)
        eventsScreenIn(7, vi = false)
        assertEquals(reloaded, layout.documentIdentity(), "Bước 7: trang không tải lại sau 20 lần bấm")
        switchColors(8, vi = false)
        assertOneLanguageSelected(8)
        assertNoLanguageCalls(9)
        assertEquals("en", loginPage.languageStorage(), "Bước 9: cpf_lang là en")
        events.reload()
        eventsScreenIn(10, vi = false)
        assertTrue(events.waitForRows(), "Bước 10: bảng đã tải lại")
        val secondRoundIssues = consoleIssueCount()
        assertAll(
            { assertEquals(0, initialConsoleIssues, "Bước 1: Console chưa có lỗi đỏ") },
            { assertEquals(0, firstRoundIssues, "Bước 6: Console không có lỗi đỏ ở lượt 1 và sau F5") },
            { assertEquals(0, secondRoundIssues, "Bước 10: Console không có lỗi đỏ ở lượt 2 và sau F5") },
        )
    }

    @Test
    @Tag("TCLANG_004")
    @Tag("EdgeCase")
    @DisplayName("TCLANG_004 Lựa chọn theo hồ sơ trình duyệt qua hai tài khoản")
    fun TCLANG_004() {
        val operator = Role.OPERATOR
        if (!EnvConfig.hasCredentials(operator)) blocked(3, "thiếu tài khoản Operator riêng")
        val credentials = credentialsOf(operator)
        loginAs()
        val account = userDirectory(browserToken(1)).find(credentials.username)
            ?: blocked(3, "GET users chưa có bản ghi Operator fixture")
        if (UserListSpec.roleKey(account.role) != OPERATOR_ROLE_KEY) blocked(3, "GET users chưa xác nhận nhóm quyền Operator của fixture")
        val operatorName = account.fullName ?: blocked(3, "GET users chưa có họ tên Operator fixture")

        navBar.switchLanguage(VI)
        sidebarIn(1, vi = true)
        navBar.logout()
        loginIn(2, vi = true)
        assertTrue(loginPage.loginAndWait(credentials), "Bước 3: đăng nhập Operator trên cùng hồ sơ")
        assertTrue(navBar.waitForSidebar(), "Bước 3: sidebar đã tải")
        sidebarIn(3, vi = true)
        assertAll(
            { assertTrue(navBar.waitUntil(TIMEOUT) { navBar.accountCard().fullName == operatorName },
                "Bước 3: thẻ có họ tên của tài khoản Operator") },
            { assertEquals(OPERATOR_VI, navBar.accountCard().role, "Bước 3: thẻ có tên nhóm quyền ở VI") },
            { assertFalse(sidebarShowsRole(OPERATOR_EN, operatorName), "Bước 3: không hiện tên nhóm quyền tiếng Anh") },
        )
        assertEquals("vi", loginPage.languageStorage(), "Bước 4: cpf_lang còn vi")

        val tab = openIsolatedTab()
        val secondLogin = LoginPage(tab).openFresh()
        val secondSidebar = NavBarPage(tab)
        assertTrue(secondLogin.initialStorageWasClear(), "Bước 5: context mới có Local Storage trống")
        loginIn(5, vi = false, on = secondLogin)
        assertTrue(secondLogin.loginAndWait(credentialsOf(Role.SYSTEM_ADMIN)), "Bước 6: phiên thứ hai đăng nhập được")
        dashboardIn(6, vi = false, on = LayoutPage(tab))
        sidebarIn(6, vi = false, on = secondSidebar)
        assertDefaultStorage(7, secondLogin)
        navBar.switchLanguage(EN)
        sidebarIn(8, vi = false)
        sidebarIn(8, vi = false, on = secondSidebar)
        assertDefaultStorage(8, secondLogin)
    }

    @Test
    @Tag("TCLANG_005")
    @Tag("HappyCase")
    @DisplayName("TCLANG_005 Giữ ngôn ngữ qua route, F5, tab và mở lại Chrome")
    fun TCLANG_005(@TempDir profile: Path) {
        openChromiumProfile(profile)
        loginAs()
        dashboardIn(1, vi = false)
        navBar.switchLanguage(VI)
        dashboardIn(1, vi = true)
        sidebarIn(1, vi = true)
        navBar.clickMenu(NavBarPage.EVENTS_MENU_VI)
        eventsIn(2, vi = true)
        selected(2, vi = true)
        layout.watchRenderedText(EVENTS_EN)
        events.reload()
        eventsIn(3, vi = true)
        assertFalse(layout.sawWatchedText(), "Bước 3: không vẽ tiêu đề EN trước khi hiện VI")

        navBar.clickMenu(CameraManagementPage.TITLE_VI)
        assertTrue(layout.waitUntil(TIMEOUT) {
            layout.currentPath() == CameraManagementPage.PATH && layout.isHeadingVisible(CameraManagementPage.TITLE_VI)
        }, "Bước 4: Camera Management mở ở VI")

        openNewTab()
        layout.navigate(NavBarPage.KNOWN_PATHS.getValue(NavBarPage.WALL_MENU_EN))
        assertTrue(layout.waitUntil(TIMEOUT) {
            layout.currentPath() == NavBarPage.KNOWN_PATHS[NavBarPage.WALL_MENU_EN] && layout.isHeadingVisible(NavBarPage.WALL_MENU_VI)
        }, "Bước 5: tab mới mở thẳng Camera Wall ở VI")
        sidebarIn(5, vi = true)

        restartChromiumProfile()
        layout.navigate(DashboardPage.PATH)
        dashboardIn(6, vi = true)
        sidebarIn(6, vi = true)
        assertTrue(loginPage.hasNonBlankStoredToken(), "Bước 6: phiên hồ sơ còn hiệu lực")
        assertEquals("vi", loginPage.languageStorage(), "Bước 6: cpf_lang đọc lại từ hồ sơ Chrome là vi")
        switchToEnglish(7)
        dashboardIn(7, vi = false)
        layout.reload()
        dashboardIn(8, vi = false)
        sidebarIn(8, vi = false)
        assertEquals("en", loginPage.languageStorage(), "Bước 9: cpf_lang là en")
    }

    @Test
    @Tag("TCLANG_006")
    @Tag("E2ECase")
    @DisplayName("TCLANG_006 Giữ VI qua đăng xuất và đăng nhập lại")
    fun TCLANG_006() {
        loginAs()
        navBar.switchLanguage(VI)
        dashboardIn(1, vi = true)
        activeMenu(1, NavBarPage.MENU_VI.first())
        navBar.clickMenu(NavBarPage.EVENTS_MENU_VI)
        eventsIn(2, vi = true)
        events.reload()
        eventsIn(3, vi = true)
        navBar.logout()
        loginIn(4, vi = true)
        assertFalse(loginPage.hasNonBlankStoredToken(), "Bước 5: khóa xác thực mất hoặc rỗng")
        assertEquals("vi", loginPage.languageStorage(), "Bước 5: cpf_lang vẫn vi")

        layout.watchRenderedText(DASH_EN)
        clearNetwork()
        assertTrue(startedRequests().isEmpty(), "Bước 6: Network đang ghi từ mốc trống")
        val credentials = credentialsOf(Role.SYSTEM_ADMIN)
        val started = System.nanoTime()
        val metadata = loginPage.loginRequestMetadata {
            assertTrue(loginPage.loginAndWait(credentials, TIMEOUT), "Bước 7: đăng nhập lại thành công")
        }
        dashboardIn(7, vi = true)
        sidebarIn(7, vi = true)
        assertTrue(System.nanoTime() - started <= TIMEOUT * 1_000_000, "Bước 7: Dashboard VI hiện trong 10 giây")
        assertFalse(layout.sawWatchedText(), "Bước 7: không vẽ phụ đề EN sau đăng nhập lại")
        assertFalse(EventsPage.PATH in visitedPaths(), "Bước 7: không quay lại /events")
        assertEquals(200, metadata.status, "Bước 8: POST /api/auth/login trả 200")
        assertTrue(metadata.payloadKeys == LOGIN_KEYS, "Bước 8: payload chỉ có hai khóa username và password")
        switchToEnglish(9)
        dashboardIn(9, vi = false)
    }

    @Test
    @Tag("TCLANG_007")
    @Tag("EdgeCase")
    @DisplayName("TCLANG_007 Đồng bộ lựa chọn giữa hai tab đang mở")
    fun TCLANG_007() {
        loginAs()
        dashboardIn(1, vi = false)
        val tabA = layout.documentIdentity()
        openNewTab()
        events.open()
        eventsIn(1, vi = false)
        val tabB = layout.documentIdentity()
        val tabBEvents = observeCurrentTab()
        switchToTab(0)

        navBar.switchLanguage(VI)
        dashboardIn(1, vi = true)
        switchToTab(1)
        assertTrue(layout.waitUntil(CROSS_TAB_TIMEOUT) { layout.currentPath() == EventsPage.PATH &&
            layout.isHeadingVisible(EVENTS_VI) && events.hasSelectedFilter(ALL_SEVERITY_VI) &&
            navBar.menuNames() == NavBarPage.MENU_VI }) {
            "Bước 2: tab B giữ trang AI Events và đủ 12 mục VI, thực tế sidebar ${navBar.menuNames()}"
        }
        assertFalse(events.hasSelectedFilter(ALL_SEVERITY_EN), "Bước 2: không lẫn bộ lọc EN")
        assertEquals(tabB, layout.documentIdentity(), "Bước 2: tab B không reload")
        selected(2, vi = true)
        assertTrue(tabBEvents.console.consoleErrors().isEmpty() && tabBEvents.console.pageErrors().isEmpty(),
            "Bước 2: tab B không lỗi Console hoặc JavaScript khi đồng bộ")
        events.reload()
        eventsIn(3, vi = true)
        assertTrue(events.hasSelectedFilter(ALL_SEVERITY_VI), "Bước 3: bộ lọc vẫn VI sau F5")
        sidebarIn(3, vi = true)
        navBar.clickMenu(NavBarPage.MENU_VI.first())
        dashboardIn(4, vi = true)
        switchToEnglish(5)
        dashboardIn(5, vi = false)
        switchToTab(0)
        assertTrue(layout.waitUntil(CROSS_TAB_TIMEOUT) {
            layout.contentHasText(DASH_EN) && navBar.menuNames() == NavBarPage.MENU_EN &&
                navBar.groupLabel().renderedText == NavBarPage.GROUP_EN
        }) { "Bước 6: tab A tự trở lại EN cả trang và sidebar, thực tế sidebar ${navBar.menuNames()}" }
        assertEquals(tabA, layout.documentIdentity(), "Bước 6: tab A không reload")
        selected(6, vi = false)
        assertEquals("en", loginPage.languageStorage(), "Bước 7: hai tab chia sẻ cpf_lang = en")
    }

    @Test
    @Tag("TCLANG_008")
    @Tag("HappyCase")
    @DisplayName("TCLANG_008 Mặc định EN với trình duyệt đặt locale vi-VN")
    fun TCLANG_008() {
        val tab = openIsolatedTab(locale = VI_LOCALE)
        val login = LoginPage(tab).openFresh()
        val nav = NavBarPage(tab)
        val app = LayoutPage(tab)
        assertEquals(VI_LOCALE, login.browserLocale(), "Bước 1: locale trình duyệt là vi-VN")
        assertTrue(login.initialStorageWasClear(), "Bước 1: hồ sơ chưa từng đặt ngôn ngữ")
        loginIn(1, vi = false, on = login)
        assertTrue(login.pageText().contains(FOOTER_EN), "Bước 1: chân trang tiếng Anh")
        assertDefaultStorage(2, login)

        assertTrue(login.loginAndWait(credentialsOf(Role.SYSTEM_ADMIN)), "Bước 3: đăng nhập thành công")
        dashboardIn(3, vi = false, on = app)
        assertEquals(NavBarPage.MENU_EN.take(3), nav.menuNames().take(3), "Bước 3: ba mục đầu ở EN")
        sidebarIn(4, vi = false, on = nav)
        switchColors(4, vi = false, on = nav)
        openBell(5, vi = false, on = EventBellPage(tab))
        val pages = listOf(NavBarPage.EVENTS_MENU_EN, NavBarPage.CAMERA_MANAGEMENT_EN, NavBarPage.USER_MANAGEMENT_EN)
        for (menu in pages) {
            nav.clickMenu(menu)
            val title = if (menu == NavBarPage.EVENTS_MENU_EN) EVENTS_EN else menu
            assertTrue(app.waitUntil(TIMEOUT) { app.isHeadingVisible(title) }, "Bước 6: $menu mở ở EN")
            assertEquals(NavBarPage.KNOWN_PATHS[menu], app.currentPath(), "Bước 6: đúng đường dẫn $menu")
            sidebarIn(6, vi = false, on = nav)
            assertDefaultStorage(6, login)
        }
    }

    @Test
    @Tag("TCLANG_009")
    @Tag("EdgeCase")
    @UiLanguage("")
    @DisplayName("TCLANG_009 Xóa cpf_lang đưa web về EN và giữ phiên")
    fun TCLANG_009() {
        loginAs()
        dashboardIn(1, vi = false)
        val token = browserToken(1)
        navBar.switchLanguage(VI)
        dashboardIn(1, vi = true)
        loginPage.setLocalStorageItem(LANG, null)
        assertNull(loginPage.languageStorage(), "Bước 2: đã xóa cpf_lang")
        assertTrue(loginPage.hasNonBlankStoredToken(), "Bước 2: còn khóa xác thực")
        layout.reload()
        dashboardIn(3, vi = false)
        selected(3, vi = false)
        assertTrue(token == browserToken(3), "Bước 3: phiên còn nguyên")
        assertDefaultStorage(4, loginPage)
        assertEquals(200, EventApiClient(token).use { it.unreadCount().status }, "Bước 5: GET unread-count trả 200")
        navBar.logout()
        loginIn(6, vi = false)
    }

    @Test
    @Tag("TCLANG_010")
    @Tag("NegativeCase")
    @DisplayName("TCLANG_010 Xử lý cpf_lang lạ theo ngôn ngữ trước đó")
    fun TCLANG_010() {
        loginAs()
        navBar.switchLanguage(VI)
        dashboardIn(1, vi = true)
        selected(1, vi = true)
        assertColor(NavBarPage.ACTIVE_TEXT, navBar.languageButtonTextColor(VI), "Bước 1: nút VI chữ trắng")
        unusualStorage(2, vi = true)
        reloadUnusual(3, vi = true)
        assertEquals(INVALID_LOCALE, loginPage.languageStorage(), "Bước 4: F5 không ghi đè fr")
        switchToEnglish(5)
        dashboardIn(5, vi = false)
        assertEquals("en", loginPage.languageStorage(), "Bước 6: đã lưu en")
        unusualStorage(7, vi = false)
        reloadUnusual(8, vi = false)
        assertEquals(INVALID_LOCALE, loginPage.languageStorage(), "Bước 8: F5 ở EN không ghi đè fr")
        navBar.switchLanguage(VI)
        sidebarIn(9, vi = true)
        assertEquals("vi", loginPage.languageStorage(), "Bước 10: đã lưu vi")
        switchToEnglish(11)
        dashboardIn(11, vi = false)
        assertEquals("en", loginPage.languageStorage(), "Bước 11: lưu lại en")
    }

    @Test
    @Tag("TCLANG_011")
    @Tag("HappyCase")
    @UiLanguage("")
    @DisplayName("TCLANG_011 Công tắc trên trang đăng nhập dùng cùng cpf_lang")
    fun TCLANG_011() {
        loginPage.openFresh()
        loginIn(1, vi = false)
        assertTrue(loginPage.initialStorageWasClear(), "Bước 1: hồ sơ chưa chọn ngôn ngữ")
        val document = loginPage.documentIdentity()
        loginPage.switchLanguage(VI)
        loginIn(2, vi = true)
        assertEquals(document, loginPage.documentIdentity(), "Bước 2: không tải lại trang")
        assertEquals("vi", loginPage.languageStorage(), "Bước 3: trang đăng nhập ghi cpf_lang=vi")
        loginPage.reload()
        loginIn(4, vi = true)
        assertTrue(loginPage.loginAndWait(credentialsOf(Role.SYSTEM_ADMIN)), "Bước 5: vào web")
        dashboardIn(5, vi = true)
        sidebarIn(5, vi = true)
        switchToEnglish(6)
        dashboardIn(6, vi = false)
        navBar.logout()
        loginIn(7, vi = false)
    }

    /** Bấm xen kẽ 20 lần. Network và Console chỉ còn phần phát sinh từ lần bấm đầu. */
    private fun toggleRapidly(first: String, last: String) {
        clearNetwork()
        navBar.observeSimultaneousLanguageSelection()
        repeat(RAPID_CLICKS) { navBar.clickLanguage(if (it % 2 == 0) first else last) }
    }

    private fun assertOneLanguageSelected(step: Int) {
        val watch = navBar.languageSelectionWatch()
        assertTrue(watch.complete && watch.firstSelected && watch.secondSelected,
            "Bước $step: theo dõi được màu hai nút từ trước lần bấm đầu tới sau lần bấm cuối, thấy cả EN và VI được chọn")
        assertFalse(watch.bothSelected, "Bước $step: không có lúc nào cả hai nút cùng nền xanh đậm, không tính lúc đang chuyển màu")
    }

    private fun eventsScreenIn(step: Int, vi: Boolean) {
        eventsIn(step, vi)
        sidebarIn(step, vi)
        val labels = if (vi) NavBarPage.MENU_VI else NavBarPage.MENU_EN
        assertTrue(navBar.waitUntil(TIMEOUT) { navBar.menuNames() == labels }, "Bước $step: đủ 12 mục sidebar cùng một ngôn ngữ")
        val filters = listOf(ALL_SEVERITY_VI to ALL_SEVERITY_EN, ALL_STATUS_VI to ALL_STATUS_EN)
        assertTrue(events.waitUntil(TIMEOUT) {
            filters.all { (viLabel, enLabel) ->
                events.hasSelectedFilter(if (vi) viLabel else enLabel) && !events.hasSelectedFilter(if (vi) enLabel else viLabel)
            }
        }, "Bước $step: hai bộ lọc cùng một ngôn ngữ")
    }

    /** Bỏ họ tên trước khi tìm, vì tên tài khoản test có thể chứa tên nhóm quyền. */
    private fun sidebarShowsRole(role: String, fullName: String): Boolean =
        navBar.sidebarText().replace(fullName, "").contains(role)

    private fun verifyDetail(step: Int, detail: EventDetailPage, path: String, code: String) {
        assertTrue(detail.waitUntil(TIMEOUT) { detail.isInformationVisible(vietnamese = true) && detail.isEventHeadingVisible(code) },
            "Bước $step: trang chi tiết đúng event và có khối Thông tin sự kiện")
        assertEquals(path, detail.currentPath(), "Bước $step: giữ đường dẫn sâu")
    }

    private fun unusualStorage(step: Int, vi: Boolean) {
        loginPage.setLocalStorageItem(LANG, INVALID_LOCALE)
        assertEquals(INVALID_LOCALE, loginPage.languageStorage(), "Bước $step: đã đặt cpf_lang=fr")
        dashboardIn(step, vi)
    }

    private fun reloadUnusual(step: Int, vi: Boolean) {
        val started = System.nanoTime()
        layout.reload()
        dashboardIn(step, vi)
        assertTrue(System.nanoTime() - started <= TIMEOUT * 1_000_000, "Bước $step: Dashboard tải lại trong 10 giây")
        selected(step, vi)
        assertTrue(loginPage.hasNonBlankStoredToken(), "Bước $step: vẫn có phiên đăng nhập")
        assertFalse(layout.hasBrokenTranslation(), "Bước $step: không có khóa dịch hoặc undefined")
    }

    private fun assertNoLanguageCalls(step: Int) {
        fun apiRequests() = startedRequests().filter { it.path.startsWith("/api/") && it.type in FETCH_TYPES }
        layout.waitUntil(1_500) { apiRequests().isNotEmpty() }
        assertTrue(apiRequests().isEmpty(), "Bước $step: không phát sinh Fetch/XHR đến /api khi đổi ngôn ngữ")
        assertFalse(startedRequests().any { it.type == "document" }, "Bước $step: không có request tải document")
    }

    private fun assertDefaultStorage(step: Int, login: LoginPage) {
        assertTrue(login.languageStorage() in setOf(null, "en"), "Bước $step: cpf_lang trống hoặc en")
    }

    private fun activeMenu(step: Int, name: String) {
        assertTrue(navBar.waitUntil(TIMEOUT) { navBar.menuBackground(name).matches(NavBarPage.ACTIVE_BG) },
            "Bước $step: mục $name có nền xanh")
    }

    @Test
    @Tag("TCLANG_021")
    @Tag("HappyCase")
    @UiLanguage("en")
    @DisplayName("TCLANG_021 Chuyển tên nhóm quyền Farm Manager và Pigpro giữa tiếng Anh và tiếng Việt")
    fun TCLANG_021() {
        val manager = credentialsOf(Role.FARM_MANAGER)
        val pigpro = credentialsOf(Role.PIGPRO)
        loginPage.open()
        assertTrue(loginPage.localStorageItem(TOKEN) == null, "Pre-condition: chưa có phiên đăng nhập")
        assertEquals(EN.lowercase(), loginPage.localStorageItem(LANG), "Pre-condition: cpf_lang là en")

        fun openCard(step: Int, role: Role, label: String): String {
            assertTrue(loginPage.loginAndWait(credentialsOf(role), TIMEOUT) && layout.currentPath() == DashboardPage.PATH,
                "Bước $step: đăng nhập về Dashboard trong 10 giây")
            dashboardIn(step, vi = false)
            selected(step, vi = false)
            val card = navBar.accountCard()
            assertEquals(label, card.role, "Bước $step: nhóm quyền tiếng Anh")
            return card.fullName ?: throw AssertionError("Bước $step: thiếu họ tên trên thẻ")
        }

        fun verifyVietnamese(step: Int, name: String, label: String) {
            val document = layout.documentIdentity()
            navBar.switchLanguage(VI)
            sidebarIn(step, vi = true)
            assertColor(NavBarPage.ACTIVE_TEXT, navBar.languageButtonTextColor(VI), "Bước $step: nút VI chữ trắng")
            assertEquals(document, layout.documentIdentity(), "Bước $step: không tải lại trang")
            val card = navBar.accountCard()
            assertTrue(card.fullName == name, "Bước ${step + 1}: họ tên không đổi")
            assertEquals(label, card.role, "Bước ${step + 1}: tên nhóm quyền ở VI")
        }

        fun restoreEnglishAndLogout(step: Int, label: String) {
            switchToEnglish(step)
            dashboardIn(step, vi = false)
            assertEquals(label, navBar.accountCard().role, "Bước $step: khôi phục nhóm quyền EN")
            navBar.logout()
            loginIn(step + 1, vi = false)
            assertTrue(loginPage.localStorageItem(TOKEN) == null, "Bước ${step + 1}: đã xóa token")
            assertEquals(EN.lowercase(), loginPage.localStorageItem(LANG), "Bước ${step + 1}: giữ cpf_lang là en")
        }

        val managerName = openCard(1, Role.FARM_MANAGER, MANAGER_EN)
        verifyVietnamese(2, managerName, MANAGER_VI)
        assertFalse(sidebarShowsRole(MANAGER_EN, managerName), "Bước 3: không còn nhãn nhóm quyền tiếng Anh")
        val directory = userDirectory(browserToken(4))
        fun verifyRole(username: String, label: String): String {
            val account = directory.find(username)
            assertNotNull(account, "Bước 4: tìm được tài khoản $label")
            assertEquals(UserListSpec.roleKey(label), UserListSpec.roleKey(account.role), "Bước 4: quyền $label không đổi")
            return account.fullName ?: blocked(4, "thiếu họ tên $label để đối chiếu thẻ")
        }
        assertTrue(verifyRole(manager.username, MANAGER_EN) == managerName, "Bước 4: họ tên Farm Manager khớp API")
        val pigproName = verifyRole(pigpro.username, PIGPRO_LABEL)
        restoreEnglishAndLogout(5, MANAGER_EN)

        val name = openCard(7, Role.PIGPRO, PIGPRO_LABEL)
        assertTrue(pigproName == name, "Bước 7: họ tên Pigpro khớp API")
        verifyVietnamese(8, name, PIGPRO_LABEL)
        restoreEnglishAndLogout(10, PIGPRO_LABEL)
    }

    companion object {
        private const val MANAGER_EN = "Farm Manager"
        private const val MANAGER_VI = "Quản lý trại"
        private const val PIGPRO_LABEL = "Pigpro"
        private const val OPERATOR_ROLE_KEY = "operator"
        private const val OPERATOR_EN = "Operator"
        private const val OPERATOR_VI = "Nhân viên vận hành"
        private const val VI_LOCALE = "vi-VN"
        private const val INVALID_LOCALE = "fr"
        private const val RAPID_CLICKS = 20
        private const val CROSS_TAB_TIMEOUT = 1_500L
        private val FETCH_TYPES = setOf("fetch", "xhr")
        private val LOGIN_KEYS = setOf("username", "password")
    }
}
