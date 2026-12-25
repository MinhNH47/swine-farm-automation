package com.nextrobotics.swinefarm.tests.uxui

import com.nextrobotics.swinefarm.api.client.EventApiClient
import com.nextrobotics.swinefarm.api.client.UserApiClient
import com.nextrobotics.swinefarm.api.spec.EventResponseSpec
import com.nextrobotics.swinefarm.api.spec.ResponseSpec
import com.nextrobotics.swinefarm.api.spec.UserListSpec
import com.nextrobotics.swinefarm.core.base.UiLanguage
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.data.factory.TestDataFactory
import com.nextrobotics.swinefarm.pages.common.BellPanel
import com.nextrobotics.swinefarm.pages.common.DashboardPage
import com.nextrobotics.swinefarm.pages.common.LayoutPage
import com.nextrobotics.swinefarm.pages.common.LoginPage
import com.nextrobotics.swinefarm.pages.common.NavBarPage
import com.nextrobotics.swinefarm.pages.common.NavBarPage.Companion.ACTIVE_BG
import com.nextrobotics.swinefarm.pages.common.NavBarPage.Companion.ACTIVE_TEXT
import com.nextrobotics.swinefarm.pages.common.NavBarPage.Companion.MAIN_MENU_COUNT
import com.nextrobotics.swinefarm.pages.common.NavBarPage.Companion.MENU_EN
import com.nextrobotics.swinefarm.pages.common.NavBarPage.Companion.MENU_VI
import com.nextrobotics.swinefarm.pages.common.NavBarPage.Companion.USER_MANAGEMENT_EN
import com.nextrobotics.swinefarm.pages.events.EventDetailPage
import com.nextrobotics.swinefarm.pages.events.EventsPage
import com.nextrobotics.swinefarm.pages.user.UserManagementPage
import com.nextrobotics.swinefarm.tests.support.AppTest
import com.nextrobotics.swinefarm.tests.support.below
import com.nextrobotics.swinefarm.tests.support.blockedAt
import com.nextrobotics.swinefarm.tests.support.leftOf
import com.nextrobotics.swinefarm.tests.support.near
import com.nextrobotics.swinefarm.tests.support.sameBox
import com.nextrobotics.swinefarm.tests.support.sameRow
import com.microsoft.playwright.options.BoundingBox
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertAll
import org.junit.jupiter.api.assertNotNull
import kotlin.math.abs
import kotlin.time.TimeSource

/** Module Layout UX / UI: sidebar, header, chuông, màu. */
@Tag("TCUXUI")
class LayoutUxUiTest : AppTest() {

    private fun loadedMenu(): List<NavBarPage.MenuItem> {
        navBar.waitUntil(10_000) {
            navBar.menuNames().any { it == USER_MANAGEMENT_EN || it == NavBarPage.USER_MANAGEMENT_VI }
        }
        return navBar.menuItems()
    }

    private val layout = LayoutPage()
    private val events = EventsPage()
    private val detail = EventDetailPage()

    private val viewportWidth get() = EnvConfig.viewport.first.toDouble()
    private val viewportHeight get() = EnvConfig.viewport.second.toDouble()

    // ═════════════════════════ Nhóm 1: sidebar, bố cục ═════════════════════════

    @Test
    @Tag("TCUXUI_001") @Tag("HappyCase") @Tag("Windows")
    @DisplayName("TCUXUI_001 Xác minh sidebar hiện đủ 12 mục gồm 7 mục chính và 5 ứng dụng, mỗi mục có icon.")
    fun TCUXUI_001() {
        loginAs()

        // Bước 1
        navBar.clickMenu("Dashboard")
        val atDashboard = navBar.waitForPath("/")
        val items = loadedMenu()
        assertAll(
            "Bước 1",
            { assertTrue(atDashboard) { "Path hiện tại: ${navBar.currentPath()}" } },
            { assertEquals(MENU_EN.take(MAIN_MENU_COUNT), items.map { it.name }.take(MAIN_MENU_COUNT), "7 mục menu chính") },
        )

        // Bước 2
        assertAll("Bước 2", *iconChecks(items.take(MAIN_MENU_COUNT)))

        // Bước 3
        val label = navBar.groupLabel()
        val userMgmt = navBar.menuItemBox("User Management")
        assertAll(
            "Bước 3",
            { assertTrue(label.visible) { "Không thấy nhãn nhóm" } },
            { assertEquals(NavBarPage.GROUP_EN, label.renderedText, "Chữ nhãn nhóm (in hoa)") },
            { assertTrue(label.color?.isGray == true) { "Màu nhãn nhóm: ${label.color}" } },
            { assertTrue(below(label.box, userMgmt)) { "Nhãn nhóm ${label.box?.y} không nằm dưới \"User Management\" ${userMgmt?.y}" } },
            { assertTrue(below(navBar.menuItemBox(NavBarPage.FACEID_MENU_EN), label.box), "APPLICATIONS phải nằm trên FaceID") },
        )

        // Bước 4
        val apps = items.drop(MAIN_MENU_COUNT)
        assertAll(
            "Bước 4",
            { assertEquals(MENU_EN.drop(MAIN_MENU_COUNT), apps.map { it.name }, "5 mục của nhóm") },
            { assertEquals("PPE Compliance", apps.lastOrNull()?.name, "Mục cuối nhóm") },
            *iconChecks(apps),
        )

        // Bước 5
        assertAll(
            "Bước 5",
            { assertEquals(emptyList<String>(), items.map { it.name }.filterNot(navBar::menuIsAvailable), "Mục không bấm được") },
            { assertEquals(NavBarPage.ADMIN_MENU_COUNT, items.size, "Số mục của System Admin") },
            { assertEquals(MENU_EN, items.map { it.name }, "Đúng 12 mục, không thừa hoặc thiếu") },
            { assertEquals(emptyList<String>(), navBar.menuItemsClipped(), "Mục bị cắt chữ hoặc xuống dòng") },
        )
    }

    @Test
    @Tag("TCUXUI_002") @Tag("HappyCase") @Tag("Windows")
    @DisplayName("TCUXUI_002 Xác minh bố cục chung sau đăng nhập: sidebar cố định 256 px, header trắng 64 px chỉ có chuông, vùng nội dung nền xám nhạt chứa tiêu đề trang.")
    fun TCUXUI_002() {
        loginAs()

        // Bước 1
        navBar.clickMenu("Dashboard")
        assertTrue(navBar.waitForPath("/")) { "Bước 1: Path hiện tại: ${navBar.currentPath()}" }
        layout.waitForTitle()

        // Bước 2
        val sidebar = navBar.sidebarBox()
        assertAll(
            "Bước 2",
            { assertNotNull(sidebar, "Không thấy sidebar") },
            { assertTrue(near(sidebar?.x, 0.0)) { "Sidebar x = ${sidebar?.x}" } },
            { assertTrue(near(sidebar?.width, 256.0)) { "Sidebar width = ${sidebar?.width}" } },
            { assertTrue(near(sidebar?.height, viewportHeight)) { "Sidebar height = ${sidebar?.height}, cửa sổ = $viewportHeight" } },
            { assertColor("#0F172B", navBar.sidebarBackground(), "Nền sidebar") },
        )

        // Bước 3
        val headerBefore = layout.headerBox()
        // Tiêu đề hiện trước các khối; cuộn khi trang chưa đủ dài sẽ được 0 px
        val dashboard = DashboardPage()
        dashboard.waitUntil { dashboard.panelBoxes().all { it != null } }
        var scrolled = 0.0
        layout.waitUntil { scrolled = layout.scrollContentToBottom(); scrolled > 0 }
        val sidebarAfter = navBar.sidebarBox()
        val headerAfter = layout.headerBox()
        assertAll(
            "Bước 3",
            { assertTrue(scrolled > 0) { "Vùng nội dung không cuộn được" } },
            { assertTrue(sameBox(sidebar, sidebarAfter)) { "Sidebar dịch chuyển khi cuộn $scrolled px: $sidebar → $sidebarAfter" } },
            { assertTrue(sameBox(headerBefore, headerAfter)) { "Header dịch chuyển khi cuộn $scrolled px: $headerBefore → $headerAfter" } },
            { assertFalse(layout.hasHorizontalOverflow()) { "Có thanh cuộn ngang" } },
        )

        // Bước 4
        assertHeaderBox("Bước 4")

        // Bước 5
        assertHeaderOnlyBell("Bước 5")

        // Bước 6
        val content = layout.contentBox()
        assertAll(
            "Bước 6",
            { assertTrue(near(content?.x, 256.0)) { "Vùng nội dung x = ${content?.x}" } },
            { assertColor("#F9FAFB", layout.contentBackground(), "Nền vùng nội dung") },
            { assertTrue(layout.contentHasText("CP Swine Farm System")) { "Tiêu đề trang không nằm trong vùng nội dung" } },
            { assertTrue(layout.contentHasText("Farm Monitoring Overview")) { "Phụ đề không nằm trong vùng nội dung" } },
            { assertFalse(layout.headerHasText("CP Swine Farm System")) { "Tiêu đề trang nằm trong header" } },
            { assertFalse(layout.headerHasText("Farm Monitoring Overview")) { "Phụ đề nằm trong header" } },
        )

        // Bước 7
        navBar.clickMenu("AI Events")
        assertTrue(navBar.waitForPath("/events")) { "Bước 7: Path hiện tại: ${navBar.currentPath()}" }

        // Bước 8
        assertSameLayout("Bước 8")

        // Bước 9
        navBar.clickMenu("Camera Management")
        assertTrue(navBar.waitForPath("/camera-management")) { "Bước 9: Path hiện tại: ${navBar.currentPath()}" }

        // Bước 10
        assertSameLayout("Bước 10")
        assertAll(
            "Bước 10",
            { assertEquals(emptyList<String>(), consoleErrors(), "Lỗi console") },
            { assertEquals(emptyList<String>(), pageErrors(), "Lỗi JavaScript") },
        )
    }

    @Test
    @Tag("TCUXUI_003") @Tag("HappyCase") @Tag("Windows")
    @DisplayName("TCUXUI_003 Xác minh đầu sidebar có logo, tên sản phẩm \"CP Swine Farm System\" 2 dòng chữ trắng đậm, nút thu gọn sát mép phải và tên sản phẩm giữ nguyên ở EN và VI.")
    fun TCUXUI_003() {
        loginAs()

        // Bước 1
        navBar.clickMenu("Dashboard")
        navBar.waitForPath("/")
        val name = navBar.productName()
        val logo = navBar.logoBox()
        assertAll(
            "Bước 1",
            { assertTrue(navBar.isLogoVisible()) { "Không thấy logo" } },
            { assertNotNull(name, "Không thấy tên sản phẩm") },
            { assertTrue(leftOf(logo, name?.box)) { "Logo $logo không nằm bên trái tên sản phẩm ${name?.box}" } },
            { assertEquals(NavBarPage.PRODUCT_NAME, name?.text?.replace(Regex("\\s+"), " ")) },
            { assertEquals(2, name?.lineCount, "Số dòng của tên sản phẩm") },
            { assertFalse(navBar.sidebarText().contains("SW Command Center")) { "Sidebar còn chữ \"SW Command Center\"" } },
        )

        // Bước 2
        assertAll(
            "Bước 2",
            { assertColor("#FFFFFF", name?.color, "Màu tên sản phẩm") },
            { assertTrue((name?.fontWeight ?: 0) > 0) { "font-weight tên sản phẩm: ${name?.fontWeight}" } },
        )
        log.info("{} font-weight tên sản phẩm: {}", testId, name?.fontWeight)

        // Bước 3
        val menuWeight = navBar.menuFontWeight("Dashboard")
        assertAll(
            "Bước 3",
            { assertTrue(name != null && menuWeight < name.fontWeight) { "font-weight \"Dashboard\" = $menuWeight, tên sản phẩm = ${name?.fontWeight}" } },
        )

        // Bước 4
        val toggle = navBar.collapseButtonBox()
        val sidebar = navBar.sidebarBox()
        assertAll(
            "Bước 4",
            { assertNotNull(toggle, "Không thấy nút thu gọn") },
            { assertEquals("Collapse sidebar", navBar.toggleButtonName(), "Tên nút thu gọn") },
            { assertTrue(toggle != null && sidebar != null && (sidebar.x + sidebar.width) - (toggle.x + toggle.width) <= 24) { "Nút thu gọn $toggle không sát mép phải sidebar $sidebar" } },
            { assertTrue(sameRow(toggle, name?.box) || sameRow(toggle, logo)) { "Nút thu gọn $toggle không cùng hàng với logo $logo / tên ${name?.box}" } },
        )

        // Bước 5
        clearNetwork()
        assertEquals(emptyList<Any>(), apiCalls(), "Bước 5: Request /api sau khi xóa bộ ghi")

        // Bước 6
        navBar.switchLanguage("VI")
        assertEquals(MENU_VI, loadedMenu().map { it.name }, "Bước 6: đúng 12 mục tiếng Việt")
        assertAll(
            "Bước 6",
            { assertEquals(NavBarPage.PRODUCT_NAME, navBar.productName()?.text?.replace(Regex("\\s+"), " "), "Tên sản phẩm ở VI") },
            { assertEquals(emptyList<Any>(), apiCallsWithin(), "Request /api khi chuyển ngôn ngữ") },
        )

        // Bước 7
        navBar.switchLanguage("EN")
        val nameAfter = navBar.productName()
        assertAll(
            "Bước 7",
            { assertEquals(MENU_EN, loadedMenu().map { it.name }, "Đúng 12 mục tiếng Anh") },
            { assertEquals(NavBarPage.PRODUCT_NAME, nameAfter?.text?.replace(Regex("\\s+"), " "), "Tên sản phẩm ở EN") },
            { assertTrue(sameBox(logo, navBar.logoBox()) && sameBox(name?.box, nameAfter?.box) && sameBox(toggle, navBar.collapseButtonBox())) { "Bố cục đầu sidebar đổi sau khi chuyển ngôn ngữ" } },
            { assertEquals(emptyList<Any>(), apiCallsWithin(), "Request /api khi chuyển ngôn ngữ") },
        )
    }

    @Test
    @Tag("TCUXUI_004") @Tag("HappyCase") @Tag("Windows")
    @DisplayName("TCUXUI_004 Xác minh công tắc \"EN\" / \"VI\" nằm ngay dưới đầu sidebar, phía trên đường kẻ ngăn menu, và nút đang chọn có nền xanh chữ trắng.")
    fun TCUXUI_004() {
        loginAs()

        // Bước 1
        navBar.clickMenu("Dashboard")
        navBar.waitForPath("/")
        val en = navBar.languageButtonBox("EN")
        val vi = navBar.languageButtonBox("VI")
        val head = navBar.productName()?.box ?: navBar.logoBox()
        val nav = navBar.navBox()
        val dividers = navBar.sidebarDividerYs()
        assertAll(
            "Bước 1",
            { assertTrue(navBar.isLanguageButtonVisible("EN") && navBar.isLanguageButtonVisible("VI")) { "Thiếu nút EN hoặc VI" } },
            { assertTrue(sameRow(en, vi) && en != null && vi != null && vi.x > en.x) { "EN $en và VI $vi không nằm ngang nhau" } },
            { assertTrue(below(en, head)) { "Công tắc $en không nằm dưới đầu sidebar $head" } },
            {
                assertTrue(en != null && nav != null && dividers.any { it >= en.y + en.height - 1 && it <= nav.y + 1 }) {
                    "Không có đường kẻ giữa công tắc (đáy ${en?.let { it.y + it.height }}) và menu (đầu ${nav?.y}); đường kẻ: $dividers"
                }
            },
        )

        // Bước 2
        assertAll("Bước 2", *activeLanguageChecks("EN"))

        // Bước 3
        assertAll("Bước 3", *inactiveLanguageChecks("VI"))

        // Bước 4
        clearNetwork()
        assertEquals(emptyList<Any>(), apiCalls(), "Bước 4: Request /api sau khi xóa bộ ghi")

        // Bước 5
        navBar.switchLanguage("VI")
        assertAll(
            "Bước 5",
            { assertColor(ACTIVE_BG, navBar.languageButtonBackground("VI"), "Nền nút VI") },
            { assertTrue(sameBox(en, navBar.languageButtonBox("EN")) && sameBox(vi, navBar.languageButtonBox("VI"))) { "Công tắc đổi vị trí" } },
            { assertEquals(emptyList<Any>(), apiCallsWithin(), "Request /api khi chuyển ngôn ngữ") },
        )

        // Bước 6
        assertAll("Bước 6", *activeLanguageChecks("VI"))

        // Bước 7
        assertAll("Bước 7", *inactiveLanguageChecks("EN"))

        // Bước 8
        navBar.switchLanguage("EN")
        assertAll("Bước 8", *activeLanguageChecks("EN"), *inactiveLanguageChecks("VI"))

        // Bước 9
        navBar.clickMenu("AI Events")
        navBar.waitForPath("/events")
        assertAll(
            "Bước 9",
            { assertTrue(sameBox(en, navBar.languageButtonBox("EN")) && sameBox(vi, navBar.languageButtonBox("VI"))) { "Công tắc đổi vị trí ở AI Events" } },
            *activeLanguageChecks("EN"),
        )

        // Bước 10
        navBar.clickMenu("User Management")
        navBar.waitForPath("/users")
        assertAll(
            "Bước 10",
            { assertTrue(sameBox(en, navBar.languageButtonBox("EN")) && sameBox(vi, navBar.languageButtonBox("VI"))) { "Công tắc đổi vị trí ở User Management" } },
            *activeLanguageChecks("EN"),
        )
    }

    @Test
    @Tag("TCUXUI_005") @Tag("HappyCase") @Tag("Windows")
    @DisplayName("TCUXUI_005 Xác minh ở chế độ VI, sidebar hiện đủ 12 mục đúng tên tiếng Việt và đúng thứ tự.")
    fun TCUXUI_005() {
        loginAs()
        navBar.switchLanguage("VI")

        // Bước 1
        navBar.clickMenu("Bảng điều khiển")
        navBar.waitForPath("/")
        val items = loadedMenu()
        assertAll(
            "Bước 1",
            { assertEquals(MENU_VI.take(MAIN_MENU_COUNT), items.map { it.name }.take(MAIN_MENU_COUNT), "7 mục menu chính") },
            *iconChecks(items.take(MAIN_MENU_COUNT)),
        )

        // Bước 2
        val label = navBar.groupLabel()
        assertAll(
            "Bước 2",
            { assertEquals(NavBarPage.GROUP_VI, label.renderedText, "Chữ nhãn nhóm (in hoa)") },
            { assertTrue(label.color?.isGray == true) { "Màu nhãn nhóm: ${label.color}" } },
            { assertTrue(below(label.box, navBar.menuItemBox("Quản lý người dùng"))) { "Nhãn nhóm không nằm dưới \"Quản lý người dùng\"" } },
            { assertTrue(below(navBar.menuItemBox(NavBarPage.FACEID_MENU_VI), label.box), "ỨNG DỤNG phải nằm trên FaceID") },
        )

        // Bước 3
        assertAll(
            "Bước 3",
            { assertEquals(MENU_VI.drop(MAIN_MENU_COUNT), items.drop(MAIN_MENU_COUNT).map { it.name }, "5 mục của nhóm") },
            { assertEquals("Tuân thủ PPE", items.lastOrNull()?.name, "Mục cuối nhóm") },
        )

        // Bước 4
        assertAll(
            "Bước 4",
            { assertEquals(MENU_VI, items.map { it.name }, "Đúng 12 mục tiếng Việt") },
            *iconChecks(items.drop(MAIN_MENU_COUNT)),
        )
        // Bước 5
        assertAll(
            "Bước 5",
            { assertEquals(emptyList<String>(), navBar.menuItemsClipped(), "Mục bị cắt chữ hoặc tràn khỏi sidebar") },
            { assertTrue(near(navBar.sidebarWidth(), 256.0)) { "Sidebar width = ${navBar.sidebarWidth()}" } },
        )

        // Bước 6
        clearNetwork()
        assertEquals(emptyList<Any>(), apiCalls(), "Bước 6: Request /api sau khi xóa bộ ghi")
        // Bước 7
        navBar.switchLanguage("EN")
        val names = loadedMenu().map { it.name }
        assertAll(
            "Bước 7",
            { assertEquals(MENU_EN, names, "Đúng 12 mục tiếng Anh") },
            { assertEquals("Dashboard", names.firstOrNull()) },
            { assertEquals(emptyList<Any>(), apiCallsWithin(), "Request /api khi chuyển ngôn ngữ") },
        )
    }

    @Test
    @Tag("TCUXUI_006") @Tag("HappyCase") @Tag("Windows")
    @DisplayName("TCUXUI_006 Xác minh bấm 1 mục trên sidebar mở đúng trang và chỉ mục của trang đang mở được tô nền xanh, chữ và icon trắng, bo góc.")
    fun TCUXUI_006() {
        loginAs()

        // Bước 1
        navBar.clickMenu("Dashboard")
        assertAll(
            "Bước 1",
            { assertTrue(navBar.waitForPath("/")) { "Path hiện tại: ${navBar.currentPath()}" } },
            *activeMenuChecks("Dashboard"),
        )

        // Bước 2
        assertAll(
            "Bước 2",
            { assertColor(ACTIVE_BG, navBar.menuBackground("Dashboard"), "Nền \"Dashboard\"") },
            { assertColor(ACTIVE_TEXT, navBar.menuTextColor("Dashboard"), "Chữ \"Dashboard\"") },
            { assertTrue(navBar.menuBorderRadii("Dashboard").all { it > 0 }) { "border-radius \"Dashboard\": ${navBar.menuBorderRadii("Dashboard")}" } },
            { assertFalse(navBar.menuBackground("AI Events").matches(ACTIVE_BG)) { "\"AI Events\" có nền xanh" } },
            { assertColor(NavBarPage.INACTIVE_TEXT, navBar.menuTextColor("AI Events"), "Chữ \"AI Events\"") },
        )

        // Bước 3
        val dashboardTitle = layout.titleText()
        navBar.clickMenu("AI Events")
        assertAll(
            "Bước 3",
            { assertTrue(navBar.waitForPath("/events", 10_000)) { "Path hiện tại: ${navBar.currentPath()}" } },
            { assertTrue(layout.waitForTitleChange(dashboardTitle, 10_000)) { "Nội dung AI Events chưa hiện" } },
            { assertTrue(navBar.waitForMenuColorsToSettle(3_000)) { "Màu menu còn chuyển" } },
            { assertColor(ACTIVE_BG, navBar.menuBackground("AI Events"), "Nền \"AI Events\"") },
            { assertFalse(navBar.menuBackground("Dashboard").matches(ACTIVE_BG)) { "\"Dashboard\" còn nền xanh" } },
            { assertColor(NavBarPage.INACTIVE_TEXT, navBar.menuTextColor("Dashboard"), "Chữ \"Dashboard\"") },
        )

        // Bước 4
        val eventsTitle = layout.titleText()
        navBar.clickMenu("User Management")
        assertAll(
            "Bước 4",
            { assertTrue(navBar.waitForPath("/users", 10_000)) { "Path hiện tại: ${navBar.currentPath()}" } },
            { assertTrue(layout.waitForTitleChange(eventsTitle, 10_000)) { "Nội dung User Management chưa hiện" } },
            { assertTrue(navBar.waitForMenuColorsToSettle(3_000)) { "Màu menu còn chuyển" } },
            { assertEquals(listOf("User Management"), navBar.activeMenuNames(), "Mục có nền xanh") },
        )

        // Bước 5
        val others = MENU_EN - USER_MANAGEMENT_EN
        assertAll(
            "Bước 5",
            { assertEquals(1, navBar.activeMenuNames().size, "Số mục có nền xanh: ${navBar.activeMenuNames()}") },
            { assertEquals(MENU_EN, navBar.menuNames(), "Đủ 12 mục đúng thứ tự, kể cả User Management") },
            *others.map { n -> { assertColor(NavBarPage.INACTIVE_TEXT, navBar.menuTextColor(n), "Chữ \"$n\"") } }.toTypedArray(),
        )
    }

    @Test
    @Tag("TCUXUI_007") @Tag("EdgeCase") @Tag("Windows")
    @DisplayName("TCUXUI_007 Xác minh khi mở trang chi tiết sự kiện (/events/<id>), mục cha \"AI Events\" trên sidebar vẫn được tô nền xanh.")
    fun TCUXUI_007() {
        loginAs()

        // Bước 1
        navBar.clickMenu("AI Events")
        assertAll(
            "Bước 1",
            { assertTrue(navBar.waitForPath("/events")) { "Path hiện tại: ${navBar.currentPath()}" } },
            { assertColor(ACTIVE_BG, navBar.menuBackground("AI Events"), "Nền \"AI Events\"") },
        )
        if (!events.waitForRows()) {
            // Pre-condition: bảng chưa có event thì gửi 1 event qua MQTT
            assertTrue(publishEvent(TestDataFactory.eventPayload("TCUXUI chi tiet $runId"))) { "Gửi event MQTT không thành công" }
            events.reload()
            assertTrue(events.waitForRows()) { "Bảng AI Events không có event sau khi gửi event test" }
        }

        // Bước 2
        events.clickViewFirstRow()
        val id = detail.waitForDetail(EventsPage.DETAIL_TIMEOUT_MS)
        assertNotNull(id, "Bước 2: không mở trang /events/<id> trong 5 giây; path: ${detail.currentPath()}")
        assertTrue(detail.hasBackButton(2_000)) { "Bước 2: không thấy nút ← ở đầu trang" }

        // Bước 3
        assertAll(
            "Bước 3",
            *activeMenuChecks("AI Events"),
            { assertEquals(listOf("AI Events"), navBar.activeMenuNames(), "Mục có nền xanh") },
        )

        // Bước 4
        val result = EventApiClient(tokenOf()).use { it.byId(id) }
        assertAll(
            "Bước 4",
            { assertEquals(200, result.status, "Mã HTTP GET /api/events/<id>") },
            { assertTrue(result.json?.let { ResponseSpec.hasValue(it, id) } == true) { "Body không chứa mã $id" } },
        )
    }

    @Test
    @Tag("TCUXUI_008") @Tag("E2ECase") @Tag("Windows")
    @DisplayName("TCUXUI_008 Xác minh cả 12 mục trên sidebar đều mở được trang của mình và mục vừa bấm được tô nền xanh.")
    fun TCUXUI_008() {
        loginAs()
        navBar.waitForSidebar()
        layout.waitForTitle()
        assertEquals(MENU_EN, loadedMenu().map { it.name }, "Bước 1: đúng 12 mục trước khi điều hướng")
        // Bước 1
        clearNetwork()
        assertEquals(emptyList<Any>(), documentRequests(), "Bước 1: Request document sau khi xóa bộ ghi")

        val shellIssues = mutableListOf<String>()

        // Bước 2
        val mainResults = MENU_EN.take(MAIN_MENU_COUNT).map { openFromSidebar(it, shellIssues) }
        assertAll("Bước 2", *mainResults.map { r -> { assertEquals(null, r.problem, r.name) } }.toTypedArray())
        log.info("{} đường dẫn \"Edge Devices\": {}", testId, mainResults.first { it.name == "Edge Devices" }.path)

        // Bước 3
        val appResults = MENU_EN.drop(MAIN_MENU_COUNT).map { openFromSidebar(it, shellIssues) }
        assertAll("Bước 3", *appResults.map { r -> { assertEquals(null, r.problem, r.name) } }.toTypedArray())

        // Bước 4
        assertEquals(emptyList<String>(), shellIssues, "Bước 4: Sidebar, công tắc, chuông, thẻ tài khoản")

        // Bước 5
        assertAll(
            "Bước 5",
            { assertEquals(MENU_EN, navBar.menuNames(), "Danh sách sidebar đúng 12 mục") },
            { assertEquals(emptyList<Any>(), documentRequests(), "Request document khi chuyển mục") },
        )

        // Bước 6
        assertAll(
            "Bước 6",
            { assertEquals(emptyList<String>(), consoleErrors(), "Lỗi console") },
            { assertEquals(emptyList<String>(), pageErrors(), "Lỗi JavaScript") },
        )
    }

    @Test
    @Tag("TCUXUI_009") @Tag("HappyCase") @Tag("Windows")
    @DisplayName("TCUXUI_009 Xác minh số AI Events chưa đọc trên chuông ở header và ô số đỏ cạnh mục \"AI Events\" trên sidebar hiển thị cùng một giá trị.")
    fun TCUXUI_009() {
        // Dùng số chưa đọc sẵn có; không bấm chuông để giữ nguyên trạng thái đã đọc
        loginAs()

        // Bước 1
        val atDashboard = navBar.waitForPath("/")
        val hasUnread = layout.waitUntil(10_000) { (layout.bellBadgeText()?.firstOrNull() ?: '0') in '1'..'9' }
        if (!hasUnread) {
            val response = EventApiClient(tokenOf()).use { it.unreadCount() }
            assertAll(
                "Bước 1",
                { assertEquals(200, response.status, "GET /api/events/unread-count") },
                { assertEquals(0, EventResponseSpec.count(response), "API còn event chưa đọc nhưng chuông không hiện số") },
            )
        }
        assumeTrue(hasUnread) { "Bỏ qua: tài khoản System Admin chưa có AI Event chưa đọc (Pre-condition)" }
        assertTrue(atDashboard) { "Bước 1: Dashboard chưa mở; path: ${navBar.currentPath()}" }

        // Bước 2: đọc 2 số và chụp ảnh liền nhau, trước khi khẳng định, để giữ bằng chứng cả khi số lệch
        val bellText = layout.bellBadgeText()
        val sidebarText = navBar.menuItemBadgeText("AI Events")
        val screenshot = navBar.menuItemBox("AI Events")?.let { layout.captureUnreadIndicators(it, "${testId}_badges_$runId.png") }
        log.info("{}: chuông={}, cạnh AI Events={}, ảnh={}", testId, bellText, sidebarText, screenshot?.fileName)
        assertAll(
            "Bước 2",
            { assertNotNull(screenshot, "Không chụp được ảnh: không thấy mục AI Events") },
            { assertNotNull(bellText, "Ảnh không có số trên chuông") },
            { assertNotNull(sidebarText, "Ảnh không có ô số cạnh chữ AI Events") },
            {
                val colors = sidebarText?.let { navBar.menuItemBadgeColors("AI Events", it) }
                assertColor(BellPanel.BADGE_BACKGROUND, colors?.second, "Nền badge cạnh AI Events")
                assertColor(BellPanel.BADGE_COLOR, colors?.first, "Chữ badge cạnh AI Events")
            },
            {
                val badge = BellPanel().badge()
                assertColor(BellPanel.BADGE_BACKGROUND, badge?.background, "Nền badge chuông")
                assertColor(BellPanel.BADGE_COLOR, badge?.color, "Chữ badge chuông")
            },
        )

        // Bước 3
        assertEquals(bellText, sidebarText, "Bước 3: Chuỗi số trên chuông và cạnh AI Events (gồm dấu +)")
    }

    @Test
    @Tag("TCUXUI_010") @Tag("HappyCase") @Tag("Windows")
    @UiLanguage("")
    @DisplayName("TCUXUI_010 Xác minh thẻ tài khoản ghim ở đáy sidebar hiện avatar, họ và tên, nhóm quyền của tài khoản đang đăng nhập và icon đăng xuất.")
    fun TCUXUI_010() {
        val fm = credentialsOf(Role.FARM_MANAGER)
        loginPage.open()

        // Bước 1
        val loggedIn = loginPage.loginAndWait(fm, 10_000)
        assertAll(
            "Bước 1",
            { assertTrue(loggedIn && navBar.waitForPath("/", 10_000)) { "Path sau đăng nhập: ${navBar.currentPath()}" } },
            { assertTrue(layout.waitForBell(10_000)) { "Header không có chuông sau 10 giây" } },
            { assertFalse(loginPage.waitForForm(1_000)) { "Còn thẻ đăng nhập" } },
        )

        // Bước 2
        val storedToken = navBar.localStorageItem("cpf_token")
        assertFalse(storedToken.isNullOrBlank()) { "Bước 2: cpf_token rỗng" }

        // Bước 3: dùng token của chính phiên trên trình duyệt, tìm bản ghi theo username hoặc email
        val users = UserApiClient(storedToken).use { it.list() }
        val account = UserListSpec.directory(users)?.find(fm.username)
        assertAll(
            "Bước 3",
            { assertEquals(200, users.status, "Mã HTTP GET /api/users") },
            { assertTrue(account?.fullName != null) { "Thiếu bản ghi duy nhất có username/email khớp và họ tên trong User Management" } },
            { assertEquals("farmmanager", UserListSpec.roleKey(account?.role), "Nhóm quyền trong User Management") },
            { assertFalse(ResponseSpec.hasKeyMatching(users.json, Regex("pass", RegexOption.IGNORE_CASE))) { "Body có trường mật khẩu" } },
        )

        // Bước 4
        val card = navBar.accountCardBox()
        val sidebar = navBar.sidebarBox()
        val dividers = navBar.sidebarDividerYs()
        assertAll(
            "Bước 4",
            { assertTrue(card != null && sidebar != null && (sidebar.y + sidebar.height) - (card.y + card.height) <= 24) { "Thẻ $card không ở đáy sidebar $sidebar" } },
            { assertTrue(card != null && dividers.any { it <= card.y + 1 && it >= card.y - 24 }) { "Không có đường kẻ ngay trên thẻ (y=${card?.y}); đường kẻ: $dividers" } },
        )

        // Bước 5
        val info = navBar.accountCard()
        val logout = navBar.logoutBox()
        assertAll("Bước 5", *accountCardChecks(info, card, logout, account?.fullName))

        // Bước 6
        navBar.clickMenu("User Management")
        assertAll(
            "Bước 6",
            { assertTrue(navBar.waitForPath("/users", 10_000)) { "Path hiện tại: ${navBar.currentPath()}" } },
            { assertTrue(sameBox(card, navBar.accountCardBox())) { "Thẻ đổi vị trí: ${navBar.accountCardBox()}" } },
            { assertEquals(info, navBar.accountCard(), "Nội dung thẻ") },
        )

        // Bước 7
        navBar.clickMenu("AI Events")
        assertAll(
            "Bước 7",
            { assertTrue(navBar.waitForPath("/events", 10_000)) { "Path hiện tại: ${navBar.currentPath()}" } },
            { assertTrue(sameBox(card, navBar.accountCardBox())) { "Thẻ đổi vị trí: ${navBar.accountCardBox()}" } },
            { assertEquals(info, navBar.accountCard(), "Nội dung thẻ") },
        )
    }

    @Test
    @Tag("TCUXUI_011") @Tag("HappyCase") @Tag("Windows")
    @DisplayName("TCUXUI_011 Xác minh nút thu gọn đưa sidebar về thanh icon không có chữ, vùng nội dung và header giãn theo, và bấm lại thì sidebar mở rộng như cũ.")
    fun TCUXUI_011() {
        loginAs()

        // Bước 1
        navBar.clickMenu("User Management")
        navBar.waitForPath("/users")
        val fullName = navBar.accountCard().fullName
        val labels = loadedMenu().map { it.name }
        assertAll(
            "Bước 1",
            { assertTrue(near(navBar.sidebarWidth(), 256.0)) { "Sidebar width = ${navBar.sidebarWidth()}" } },
            { assertEquals(MENU_EN, labels, "12 mục khi mở rộng") },
        )

        // Bước 2
        clearNetwork()
        assertEquals(emptyList<Any>(), apiCalls(), "Bước 2: Request /api sau khi xóa bộ ghi")

        // Bước 3
        navBar.collapse()
        val text = navBar.sidebarText()
        assertAll(
            "Bước 3",
            { assertTrue(navBar.isCollapsed()) { "Sidebar width = ${navBar.sidebarWidth()}" } },
            { assertFalse(text.contains(NavBarPage.PRODUCT_NAME)) { "Còn tên sản phẩm" } },
            { assertEquals(emptyList<String>(), labels.filter { text.contains(it) }, "Còn chữ mục menu") },
            { assertFalse(text.contains(NavBarPage.GROUP_EN, ignoreCase = true)) { "Còn nhãn APPLICATIONS" } },
            { assertFalse(fullName != null && text.contains(fullName)) { "Còn họ tên ở thẻ tài khoản" } },
            { assertEquals(emptyList<Any>(), apiCallsWithin(), "Request /api khi thu gọn sidebar") },
        )

        // Bước 4
        val en = navBar.languageButtonBox("EN")
        val vi = navBar.languageButtonBox("VI")
        val items = navBar.menuItems()
        val userMgmt = navBar.menuItemBox("User Management")
        val faceId = navBar.menuItemBox(NavBarPage.FACEID_MENU_EN)
        assertAll(
            "Bước 4",
            { assertTrue(navBar.isLogoVisible()) { "Không thấy logo" } },
            { assertEquals("Expand sidebar", navBar.toggleButtonName(), "Nút mở rộng") },
            { assertTrue(en != null && vi != null && vi.y >= en.y + en.height - 1 && abs(vi.x - en.x) <= 4) { "EN $en / VI $vi không xếp dọc" } },
            { assertEquals(labels, items.map { it.name }, "Thứ tự 12 icon khi thu gọn") },
            *iconChecks(items, requireLeftOfText = false),
            {
                assertTrue(userMgmt != null && faceId != null && navBar.sidebarDividerYs().any { it >= userMgmt.y + userMgmt.height - 1 && it <= faceId.y + 1 }) {
                    "Không có đường kẻ ngăn nhóm ứng dụng"
                }
            },
            { assertColor(ACTIVE_BG, navBar.menuBackground("User Management"), "Nền icon \"User Management\"") },
        )

        // Bước 5
        val sidebarRight = navBar.sidebarBox()?.let { it.x + it.width } ?: 0.0
        val content = layout.contentBox()
        val header = layout.headerBox()
        val bell = layout.bellBox()
        assertAll(
            "Bước 5",
            { assertTrue(near(content?.x, sidebarRight)) { "Vùng nội dung x = ${content?.x}, sidebar kết thúc ở $sidebarRight" } },
            { assertTrue(near(content?.width, viewportWidth - sidebarRight)) { "Vùng nội dung width = ${content?.width}" } },
            { assertTrue(near(header?.x, sidebarRight)) { "Header x = ${header?.x}" } },
            { assertTrue(bell != null && header != null && (header.x + header.width) - (bell.x + bell.width) <= 32) { "Chuông $bell không ở góc phải header $header" } },
            { assertFalse(layout.hasHorizontalOverflow()) { "Có thanh cuộn ngang" } },
        )

        // Bước 6
        navBar.clickMenu("AI Events")
        assertAll(
            "Bước 6",
            { assertTrue(navBar.waitForPath("/events")) { "Path hiện tại: ${navBar.currentPath()}" } },
            { assertColor(ACTIVE_BG, navBar.menuBackground("AI Events"), "Nền icon \"AI Events\"") },
            { assertTrue(navBar.isCollapsed()) { "Sidebar không còn thu gọn" } },
        )

        // Bước 7
        navBar.expand()
        val textAfter = navBar.sidebarText()
        assertAll(
            "Bước 7",
            { assertTrue(near(navBar.sidebarWidth(), 256.0)) { "Sidebar width = ${navBar.sidebarWidth()}" } },
            { assertEquals(labels, navBar.visibleMenuLabels(), "Chữ 12 mục") },
            { assertTrue(textAfter.contains(NavBarPage.PRODUCT_NAME.split(" ").first()) && navBar.productName() != null) { "Thiếu tên sản phẩm" } },
            { assertEquals(fullName, navBar.accountCard().fullName, "Thẻ tài khoản") },
            { assertTrue(near(layout.contentBox()?.x, 256.0)) { "Vùng nội dung x = ${layout.contentBox()?.x}" } },
        )
    }

    @Test
    @Tag("TCUXUI_012") @Tag("EdgeCase") @Tag("Windows")
    @DisplayName("TCUXUI_012 Sidebar mặc định mở rộng khi chuyển trang, F5, Reload và đăng nhập lại")
    fun TCUXUI_012() {
        loginAs()

        // Bước 1
        assertDefaultSidebar("Bước 1", "/")

        // Bước 2
        navBar.clickMenu("AI Events")
        assertDefaultSidebar("Bước 2", "/events")

        // Bước 3
        navBar.clickMenu("Camera Wall")
        assertDefaultSidebar("Bước 3", "/camera-wall")

        // Bước 4
        navBar.clickMenu("User Management")
        assertDefaultSidebar("Bước 4", "/users")

        // Bước 5
        navBar.reload()
        assertDefaultSidebar("Bước 5", "/users")

        // Bước 6
        navBar.reload()
        assertDefaultSidebar("Bước 6", "/users")

        // Bước 7
        navBar.logout()
        assertAll(
            "Bước 7",
            { assertTrue(navBar.waitForPath("/login", 10_000)) { "Không về /login sau đăng xuất" } },
            { assertTrue(loginPage.waitForForm()) { "Không thấy form đăng nhập" } },
        )

        // Bước 8
        val again = loginPage.loginAndWait(credentialsOf(Role.SYSTEM_ADMIN), 10_000)
        assertTrue(again) { "Bước 8: Đăng nhập lại không rời khỏi /login" }
        assertDefaultSidebar("Bước 8", "/")
    }

    @Test
    @Tag("TCUXUI_025") @Tag("SecurityPermissionCase") @Tag("Windows")
    @UiLanguage("")
    @DisplayName("TCUXUI_025 Farm Manager, Pigpro thấy đủ 12 mục, Operator thấy 11 mục và mở được mọi trang trong menu")
    fun TCUXUI_025() {
        val roles = listOf(Role.FARM_MANAGER to "Farm Manager", Role.PIGPRO to "Pigpro", Role.OPERATOR to "Operator")
        val accounts = roles.map { credentialsOf(it.first) }
        val notice = EnvConfig.optional(NO_ACCESS_KEY)
        loginPage.openFresh()
        assertTrue(loginPage.initialStorageWasClear(), "Pre-condition: đã có khóa token hoặc ngôn ngữ")
        roles.zip(accounts).forEachIndexed { index, (role, credentials) ->
            val step = index * 3 + 1
            val roleLabel = role.second
            val menu = if (role.first == Role.OPERATOR) MENU_EN - USER_MANAGEMENT_EN else MENU_EN
            assertTrue(loginPage.loginAndWait(credentials) && layout.waitForPath("/") && layout.waitForBell() && !loginPage.isFormVisible(),
                "Bước $step: chưa đăng nhập thành công bằng $roleLabel")
            assertTrue(navBar.waitForSidebar(), "Bước $step: thiếu sidebar cho $roleLabel")
            navBar.waitUntil(10_000) { navBar.menuNames() == menu }
            assertAll("Bước $step",
                { assertEquals(roleLabel, navBar.accountCard().role, "Nhóm quyền") },
                { assertEquals(menu, navBar.menuNames(), "Danh sách menu") },
                { assertTrue(menu.all(navBar::menuIsAvailable), "Có mục menu bị ẩn, mờ hoặc bất hoạt") },
                { assertTrue(navBar.isLogoutVisible() && navBar.accountCardBox() != null, "Thiếu thẻ tài khoản và nút đăng xuất") },
            )

            val shellIssues = mutableListOf<String>()
            val problems = menu.flatMap { name ->
                val visit = openFromSidebar(name, shellIssues)
                listOfNotNull(visit.problem?.let { "$name: $it" },
                    if (layout.showsAccessDenied() || notice != null && layout.contentHasText(notice)) "$name: báo không có quyền" else null)
            }
            assertAll("Bước " + (step + 1),
                { assertTrue(problems.isEmpty(), problems.joinToString()) },
                { assertTrue(shellIssues.isEmpty(), shellIssues.joinToString()) },
                // Quyền tải xong sau khi sidebar hiện, nên so lại để không bỏ sót mục xuất hiện muộn
                { assertEquals(menu, navBar.menuNames(), "Danh sách menu sau khi mở các trang") },
            )
            if (role.first != Role.OPERATOR) {
                navBar.logout()
                assertTrue(loginPage.waitOnLoginPage(), "Bước " + (step + 2) + ": chưa về form đăng nhập")
            }
        }
        val users = UserManagementPage()
        layout.navigate(UserManagementPage.PATH)
        assertTrue(navBar.waitForSidebar(10_000), "Bước 9: web chưa tải xong sau khi mở /users")
        assertFalse(users.waitUntil(5_000) { users.showsUserData() }, "Bước 9: còn bảng tài khoản hoặc nút Add User")
        if (notice != null) assertTrue(layout.waitUntil { layout.contentHasText(notice) }, "Bước 9: thiếu câu báo không có quyền")

        val response = EventApiClient(tokenOf(Role.OPERATOR)).use { it.unreadCount() }
        assertAll("Bước 10",
            { assertEquals(200, response.status, "GET /api/events/unread-count") },
            { assertTrue((EventResponseSpec.count(response) ?: -1) >= 0, "Body có count hợp lệ") },
        )
        if (notice == null) blockedAt(9, "cần dev xác nhận $NO_ACCESS_KEY (cách báo không có quyền). " +
            "Bước 2, 5, 8 cũng chưa kết luận được phần không trang nào báo không có quyền")
    }

    @Test
    @Tag("TCUXUI_029") @Tag("EdgeCase") @Tag("Windows")
    @DisplayName("TCUXUI_029 Sidebar desktop mở rộng lại sau F5, Reload, mở tab mới và đăng nhập lại")
    fun TCUXUI_029() {
        loginAs()
        navBar.clickMenu("User Management")
        assertTrue(navBar.waitForPath("/users"), "Bước 1: chưa mở User Management")
        collapseAndCheck(1)

        navBar.reload()
        assertDefaultSidebar("Bước 2", "/users")

        collapseAndCheck(3)
        navBar.reload()
        assertDefaultSidebar("Bước 3", "/users")

        collapseAndCheck(4)
        openNewTab()
        layout.navigate(EventsPage.PATH)
        assertDefaultSidebar("Bước 4", EventsPage.PATH)
        switchToTab(0)
        assertTrue(navBar.isCollapsed(), "Bước 4: sidebar tab đầu vẫn thu gọn")
        switchToTab(1)

        collapseAndCheck(5)
        navBar.logout()
        assertTrue(loginPage.waitOnLoginPage(), "Bước 5: chưa về " + LoginPage.PATH)

        assertTrue(loginPage.loginAndWait(credentialsOf(Role.SYSTEM_ADMIN)), "Bước 6: chưa đăng nhập lại")
        assertDefaultSidebar("Bước 6", "/")
    }

    private fun collapseAndCheck(step: Int) {
        navBar.collapse()
        assertAll("Bước $step",
            { assertTrue(navBar.isCollapsed(), "Sidebar còn mở rộng") },
            { assertEquals("Expand sidebar", navBar.toggleButtonName(), "Nút trên thanh icon") },
            { assertTrue(navBar.visibleMenuLabels().all { it.isBlank() }, "Còn chữ mục menu") },
        )
    }

    /**
     * Sidebar ở trạng thái mặc định tại [path] rộng 256 px, đủ 12 nhãn và có nút "Collapse sidebar".
     * Chờ mục Quản lý người dùng sau khi tải quyền tài khoản, rồi đối chiếu cả danh sách.
     */
    private fun assertDefaultSidebar(step: String, path: String) {
        val atPath = navBar.waitForPath(path, 10_000)
        val shown = navBar.waitForSidebar(10_000)
        val initialLabelCount = navBar.visibleMenuLabels().size
        navBar.waitUntil(10_000) { USER_MANAGEMENT_EN in navBar.menuNames() }
        val labels = navBar.visibleMenuLabels()
        log.info("{} {}: số nhãn khi sidebar vừa hiện={}, sau chờ={}", testId, step, initialLabelCount, labels.size)
        assertAll(
            step,
            { assertTrue(atPath) { "Cần $path, đang ở ${navBar.currentPath()}" } },
            { assertTrue(shown) { "Sidebar chưa hiện" } },
            { assertTrue(near(navBar.sidebarWidth(), 256.0)) { "Sidebar width = ${navBar.sidebarWidth()}, cần 256 px" } },
            { assertEquals(MENU_EN, labels, "Chữ hiển thị của 12 mục") },
            { assertEquals("Collapse sidebar", navBar.toggleButtonName(), "Nút của sidebar mở rộng") },
        )
    }

    // ═════════════════════════ Hàm dùng chung ═════════════════════════

    private data class PageVisit(val name: String, val path: String, val problem: String?)

    /** Bấm mục [name], chờ path đổi và tiêu đề trang (tối đa 10 giây); ghi vấn đề bố cục vào [shellIssues]. */
    private fun openFromSidebar(name: String, shellIssues: MutableList<String>): PageVisit {
        val before = navBar.currentPath()
        val previousTitle = layout.titleText()
        val expected = NavBarPage.KNOWN_PATHS[name]
        val start = TimeSource.Monotonic.markNow()
        navBar.clickMenu(name, timeoutMs = 10_000)
        fun pathMatches() = if (expected == null) navBar.currentPath() != before else navBar.currentPath() == expected
        val remaining = 10_000 - start.elapsedNow().inWholeMilliseconds
        val titleOk = remaining > 0 && navBar.waitUntil(remaining) {
            pathMatches() && layout.titleText()?.let { it.isNotBlank() && (before == expected || it != previousTitle) } == true
        }
        val pathOk = pathMatches()
        val path = navBar.currentPath()
        val problems = buildList {
            if (!pathOk) add("path $path${expected?.let { ", cần $it" } ?: ""}")
            if (!titleOk) add("không hiện tiêu đề trong 10 giây")
            if (layout.showsNotFound()) add("trang hiện 404")
            if (layout.isContentBlank()) add("trang trắng")
            val bg = navBar.menuBackground(name)
            if (!bg.matches(ACTIVE_BG)) add("mục không có nền xanh (nền $bg, mục có nền xanh: ${navBar.activeMenuNames()})")
        }
        val shell = buildList {
            if (!navBar.isSidebarShown()) add("sidebar")
            if (!navBar.isLanguageButtonVisible("EN") || !navBar.isLanguageButtonVisible("VI")) add("công tắc EN/VI")
            if (!layout.isBellVisible()) add("chuông")
            if (!navBar.isLogoutVisible()) add("thẻ tài khoản")
        }
        if (shell.isNotEmpty()) shellIssues += "$name: thiếu ${shell.joinToString()}"
        return PageVisit(name, path, problems.takeIf { it.isNotEmpty() }?.joinToString("; "))
    }

    private fun assertHeaderBox(heading: String) {
        val header = layout.headerBox()
        val sidebar = navBar.sidebarBox()
        val content = layout.contentBox()
        val border = layout.headerBorderBottom()
        assertAll(
            heading,
            { assertNotNull(header, "Không thấy header") },
            { assertTrue(header != null && sidebar != null && header.x >= sidebar.x + sidebar.width - 1) { "Header $header không nằm bên phải sidebar $sidebar" } },
            { assertTrue(header != null && content != null && header.y + header.height <= content.y + 1) { "Header $header không nằm trên vùng nội dung $content" } },
            { assertTrue(near(header?.height, 64.0)) { "Header height = ${header?.height}" } },
            { assertColor(LayoutPage.HEADER_BG, layout.headerBackground(), "Nền header") },
            { assertTrue(border != null && near(border.widthPx, 1.0, 0.1)) { "border-bottom width = ${border?.widthPx}" } },
            { assertColor(LayoutPage.HEADER_BORDER, border?.color, "Màu border-bottom header") },
        )
    }

    private fun assertHeaderOnlyBell(heading: String) {
        val content = layout.headerContent()
        val header = layout.headerBox()
        val bell = layout.bellBox()
        assertAll(
            heading,
            { assertEquals(listOf("Event Violations"), content?.buttonNames, "Nút trong header") },
            { assertEquals(0, content?.inputCount, "Ô tìm kiếm / ô nhập trong header") },
            { assertEquals(0, content?.headingCount, "Tiêu đề trong header") },
            { assertEquals(0, content?.imageCount, "Ảnh / avatar trong header") },
            { assertTrue(content != null && content.text.matches(Regex("\\d*\\+?"))) { "Chữ trong header: \"${content?.text}\"" } },
            { assertTrue(bell != null && header != null && (header.x + header.width) - (bell.x + bell.width) <= 32) { "Chuông $bell không ở góc phải header $header" } },
        )
    }

    /** Sidebar 256 px, header 64 px chỉ có chuông, tiêu đề trang trong vùng nội dung. */
    private fun assertSameLayout(heading: String) {
        layout.waitForTitle()
        val title = layout.titleText()
        assertAll(
            heading,
            { assertTrue(near(navBar.sidebarWidth(), 256.0)) { "Sidebar width = ${navBar.sidebarWidth()}" } },
            { assertTrue(near(layout.headerBox()?.height, 64.0)) { "Header height = ${layout.headerBox()?.height}" } },
            { assertEquals(listOf("Event Violations"), layout.headerContent()?.buttonNames, "Nút trong header") },
            { assertNotNull(title, "Không thấy tiêu đề trang trong vùng nội dung") },
            { assertFalse(title != null && layout.headerHasText(title)) { "Tiêu đề trang nằm trong header" } },
        )
    }

    private fun iconChecks(items: List<NavBarPage.MenuItem>, requireLeftOfText: Boolean = true): Array<() -> Unit> =
        items.map { item ->
            {
                assertTrue(item.hasIcon) { "Mục \"${item.name}\" không có icon" }
                if (requireLeftOfText) assertTrue(item.iconLeftOfText == true) { "Icon mục \"${item.name}\" không nằm bên trái chữ" }
            }
        }.toTypedArray()

    private fun activeMenuChecks(name: String): Array<() -> Unit> = arrayOf(
        { assertColor(ACTIVE_BG, navBar.menuBackground(name), "Nền \"$name\"") },
        { assertColor(ACTIVE_TEXT, navBar.menuTextColor(name), "Chữ \"$name\"") },
        { assertColor(ACTIVE_TEXT, navBar.menuIconColor(name), "Icon \"$name\"") },
        { assertTrue(navBar.menuBorderRadii(name).all { it > 0 }) { "4 góc \"$name\" chưa bo: ${navBar.menuBorderRadii(name)}" } },
    )

    private fun activeLanguageChecks(code: String): Array<() -> Unit> = arrayOf(
        { assertColor(ACTIVE_BG, navBar.languageButtonBackground(code), "Nền nút $code") },
        { assertColor(ACTIVE_TEXT, navBar.languageButtonTextColor(code), "Chữ nút $code") },
    )

    private fun inactiveLanguageChecks(code: String): Array<() -> Unit> = arrayOf(
        { assertFalse(navBar.languageButtonBackground(code).matches(ACTIVE_BG)) { "Nút $code có nền xanh" } },
        { assertTrue(navBar.languageButtonTextColor(code).isGray) { "Chữ nút $code: ${navBar.languageButtonTextColor(code)}" } },
        { assertTrue(navBar.languageButtonEffectiveBackground(code).isDark) { "Nền sau nút $code: ${navBar.languageButtonEffectiveBackground(code)}" } },
    )

    private fun accountCardChecks(
        info: NavBarPage.AccountCard,
        card: BoundingBox?,
        logout: BoundingBox?,
        expectedFullName: String?,
    ): Array<() -> Unit> = arrayOf(
        { assertTrue(info.hasAvatar) { "Không thấy avatar" } },
        { assertTrue(navBar.isAvatarRound()) { "Avatar không tròn" } },
        { assertTrue(navBar.avatarBackground().isBlue) { "Nền avatar: ${navBar.avatarBackground()}" } },
        { assertEquals(expectedFullName, info.fullName, "Dòng 1 theo User Management") },
        { assertColor("#FFFFFF", navBar.accountNameColor(), "Màu dòng 1") },
        { assertEquals("Farm Manager", info.role, "Dòng 2") },
        { assertTrue(navBar.accountRoleColor().isGray) { "Màu dòng 2: ${navBar.accountRoleColor()}" } },
        { assertTrue(info.hasLogoutIcon) { "Không thấy icon đăng xuất" } },
        { assertTrue(card != null && logout != null && (card.x + card.width) - (logout.x + logout.width) <= 16) { "Icon đăng xuất $logout không sát mép phải thẻ $card" } },
        { assertFalse(navBar.sidebarText().contains("Quản trị viên") || navBar.sidebarText().contains("Cán bộ ATSH")) { "Thẻ còn chữ mẫu" } },
    )

    companion object {
        // Câu báo khi Operator mở /users ở chế độ EN
        private const val NO_ACCESS_KEY = "SF_TCROLE_EN_NO_ACCESS"
    }
}
