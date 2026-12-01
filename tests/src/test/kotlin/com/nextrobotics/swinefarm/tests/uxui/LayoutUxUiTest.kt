package com.nextrobotics.swinefarm.tests.uxui

import com.nextrobotics.swinefarm.api.client.EventApiClient
import com.nextrobotics.swinefarm.api.client.UserApiClient
import com.nextrobotics.swinefarm.api.spec.ResponseSpec
import com.nextrobotics.swinefarm.core.base.UiLanguage
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.core.utils.CssColor
import com.nextrobotics.swinefarm.data.factory.TestDataFactory
import com.nextrobotics.swinefarm.pages.common.LayoutPage
import com.nextrobotics.swinefarm.pages.common.NavBarPage
import com.nextrobotics.swinefarm.pages.common.NavBarPage.Companion.ACTIVE_BG
import com.nextrobotics.swinefarm.pages.common.NavBarPage.Companion.ACTIVE_TEXT
import com.nextrobotics.swinefarm.pages.common.NavBarPage.Companion.MENU_EN
import com.nextrobotics.swinefarm.pages.common.NavBarPage.Companion.MENU_VI
import com.nextrobotics.swinefarm.pages.events.EventDetailPage
import com.nextrobotics.swinefarm.pages.events.EventsPage
import com.nextrobotics.swinefarm.tests.support.AppTest
import com.microsoft.playwright.options.BoundingBox
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertAll
import kotlin.math.abs

/** Module Layout UX / UI: sidebar, header, chuông, màu, bố cục trên điện thoại. */
@Tag("TCUXUI")
class LayoutUxUiTest : AppTest() {

    private val layout get() = LayoutPage()
    private val events get() = EventsPage()
    private val detail get() = EventDetailPage()

    private val viewportWidth get() = EnvConfig.viewport.first.toDouble()
    private val viewportHeight get() = EnvConfig.viewport.second.toDouble()

    // ═════════════════════════ Nhóm 1: sidebar, bố cục ═════════════════════════

    @Test
    @Tag("TCUXUI_001") @Tag("HappyCase") @Tag("Windows")
    @DisplayName("TCUXUI_001 Xác minh sidebar hiện đủ 13 mục đúng thứ tự: 8 mục menu chính và 5 mục của nhóm \"APPLICATIONS\", mỗi mục có icon.")
    fun TCUXUI_001() {
        loginAs()

        // Bước 1
        navBar.clickMenu("Dashboard")
        val atDashboard = navBar.waitForPath("/")
        val items = navBar.menuItems()
        assertAll(
            "Bước 1",
            { assertTrue(atDashboard) { "Path hiện tại: ${navBar.currentPath()}" } },
            { assertEquals(MENU_EN.take(8), items.map { it.name }.take(8), "8 mục menu chính") },
        )

        // Bước 2
        assertAll("Bước 2", *iconChecks(items.take(8)))

        // Bước 3
        val label = navBar.groupLabel()
        val userMgmt = navBar.menuItemBox("User Management")
        assertAll(
            "Bước 3",
            { assertTrue(label.visible) { "Không thấy nhãn nhóm" } },
            { assertEquals(NavBarPage.GROUP_EN, label.renderedText, "Chữ nhãn nhóm (in hoa)") },
            { assertTrue(label.color != null && isGray(label.color!!)) { "Màu nhãn nhóm: ${label.color}" } },
            { assertTrue(below(label.box, userMgmt)) { "Nhãn nhóm ${label.box?.y} không nằm dưới \"User Management\" ${userMgmt?.y}" } },
        )

        // Bước 4
        val apps = items.drop(8)
        assertAll(
            "Bước 4",
            { assertEquals(MENU_EN.drop(8), apps.map { it.name }, "5 mục của nhóm") },
            { assertEquals("PPE Compliance", apps.lastOrNull()?.name, "Mục cuối nhóm") },
            *iconChecks(apps),
        )

        // Bước 5
        assertAll(
            "Bước 5",
            { assertEquals(13, items.size, "Tổng số mục: ${items.map { it.name }}") },
            { assertEquals(MENU_EN, items.map { it.name }, "Không thừa, không thiếu mục") },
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
        assertAll("Bước 1", { assertTrue(navBar.waitForPath("/")) { "Path hiện tại: ${navBar.currentPath()}" } })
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
        val scrolled = layout.scrollContentToBottom()
        val sidebarAfter = navBar.sidebarBox()
        val headerAfter = layout.headerBox()
        assertAll(
            "Bước 3",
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
        assertAll("Bước 7", { assertTrue(navBar.waitForPath("/events")) { "Path hiện tại: ${navBar.currentPath()}" } })

        // Bước 8
        assertSameLayout("Bước 8")

        // Bước 9
        navBar.clickMenu("Camera Management")
        assertAll("Bước 9", { assertTrue(navBar.waitForPath("/camera-management")) { "Path hiện tại: ${navBar.currentPath()}" } })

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
            { assertColor("#FFFFFF", name!!.color, "Màu tên sản phẩm") },
            { assertTrue(name!!.fontWeight > 0) { "font-weight tên sản phẩm: ${name.fontWeight}" } },
        )
        println("TCUXUI_003 font-weight tên sản phẩm: ${name?.fontWeight}")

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
        assertAll("Bước 5", { assertEquals(emptyList<Any>(), apiCalls(), "Request /api sau khi xóa bộ ghi") })

        // Bước 6
        navBar.switchLanguage("VI")
        assertAll(
            "Bước 6",
            { assertEquals(MENU_VI, navBar.menuNames(), "Mục menu tiếng Việt") },
            { assertEquals(NavBarPage.PRODUCT_NAME, navBar.productName()?.text?.replace(Regex("\\s+"), " "), "Tên sản phẩm ở VI") },
            { assertEquals(emptyList<Any>(), apiCallsWithin(), "Request /api khi chuyển ngôn ngữ") },
        )

        // Bước 7
        navBar.switchLanguage("EN")
        val nameAfter = navBar.productName()
        assertAll(
            "Bước 7",
            { assertEquals(MENU_EN, navBar.menuNames(), "Mục menu tiếng Anh") },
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
        assertAll("Bước 4", { assertEquals(emptyList<Any>(), apiCalls(), "Request /api sau khi xóa bộ ghi") })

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
    @DisplayName("TCUXUI_005 Xác minh ở chế độ VI, sidebar hiện đủ 13 mục đúng tên tiếng Việt và đúng thứ tự.")
    fun TCUXUI_005() {
        loginAs()
        navBar.switchLanguage("VI")

        // Bước 1
        navBar.clickMenu("Bảng điều khiển")
        navBar.waitForPath("/")
        val items = navBar.menuItems()
        assertAll(
            "Bước 1",
            { assertEquals(MENU_VI.take(8), items.map { it.name }.take(8), "8 mục menu chính") },
            *iconChecks(items.take(8)),
        )

        // Bước 2
        val label = navBar.groupLabel()
        assertAll(
            "Bước 2",
            { assertEquals(NavBarPage.GROUP_VI, label.renderedText, "Chữ nhãn nhóm (in hoa)") },
            { assertTrue(label.color != null && isGray(label.color!!)) { "Màu nhãn nhóm: ${label.color}" } },
            { assertTrue(below(label.box, navBar.menuItemBox("Quản lý người dùng"))) { "Nhãn nhóm không nằm dưới \"Quản lý người dùng\"" } },
        )

        // Bước 3
        assertAll(
            "Bước 3",
            { assertEquals(MENU_VI.drop(8), items.drop(8).map { it.name }, "5 mục của nhóm") },
            { assertEquals("Tuân thủ PPE", items.lastOrNull()?.name, "Mục cuối nhóm") },
        )

        // Bước 4
        assertAll(
            "Bước 4",
            { assertEquals(MENU_VI, items.map { it.name }, "Tên mục tiếng Việt") },
            { assertEquals(emptyList<String>(), navBar.menuItemsClipped(), "Mục bị cắt chữ hoặc tràn khỏi sidebar") },
            { assertTrue(near(navBar.sidebarWidth(), 256.0)) { "Sidebar width = ${navBar.sidebarWidth()}" } },
        )

        // Bước 5
        clearNetwork()
        assertAll("Bước 5", { assertEquals(emptyList<Any>(), apiCalls(), "Request /api sau khi xóa bộ ghi") })

        // Bước 6
        navBar.switchLanguage("EN")
        val names = navBar.menuNames()
        assertAll(
            "Bước 6",
            { assertEquals(MENU_EN, names, "Mục menu tiếng Anh") },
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
        navBar.clickMenu("AI Events")
        assertAll(
            "Bước 3",
            { assertTrue(navBar.waitForPath("/events")) { "Path hiện tại: ${navBar.currentPath()}" } },
            { assertColor(ACTIVE_BG, navBar.menuBackground("AI Events"), "Nền \"AI Events\"") },
            { assertFalse(navBar.menuBackground("Dashboard").matches(ACTIVE_BG)) { "\"Dashboard\" còn nền xanh" } },
            { assertColor(NavBarPage.INACTIVE_TEXT, navBar.menuTextColor("Dashboard"), "Chữ \"Dashboard\"") },
        )

        // Bước 4
        navBar.clickMenu("User Management")
        assertAll(
            "Bước 4",
            { assertTrue(navBar.waitForPath("/users")) { "Path hiện tại: ${navBar.currentPath()}" } },
            { assertEquals(listOf("User Management"), navBar.activeMenuNames(), "Mục có nền xanh") },
        )

        // Bước 5
        val others = MENU_EN - "User Management"
        assertAll(
            "Bước 5",
            { assertEquals(1, navBar.activeMenuNames().size, "Số mục có nền xanh: ${navBar.activeMenuNames()}") },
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
        assertAll(
            "Bước 2",
            { assertNotNull(id, "Không mở trang /events/<id> trong 5 giây; path: ${detail.currentPath()}") },
            { assertTrue(detail.hasBackButton(2_000)) { "Không thấy nút ← ở đầu trang" } },
        )

        // Bước 3
        assertAll(
            "Bước 3",
            *activeMenuChecks("AI Events"),
            { assertEquals(listOf("AI Events"), navBar.activeMenuNames(), "Mục có nền xanh") },
        )

        // Bước 4
        val result = EventApiClient(tokenOf()).use { it.byId(id!!) }
        assertAll(
            "Bước 4",
            { assertEquals(200, result.status, "Mã HTTP GET /api/events/<id>") },
            { assertTrue(result.json != null && ResponseSpec.hasValue(result.json!!, id!!)) { "Body không chứa mã $id" } },
        )
    }

    @Test
    @Tag("TCUXUI_008") @Tag("E2ECase") @Tag("Windows")
    @DisplayName("TCUXUI_008 Xác minh cả 13 mục trên sidebar đều mở được trang của mình và mục vừa bấm được tô nền xanh.")
    fun TCUXUI_008() {
        loginAs()
        navBar.waitForSidebar()
        layout.waitForTitle()

        // Bước 1
        clearNetwork()
        assertAll("Bước 1", { assertEquals(emptyList<Any>(), documentRequests(), "Request document sau khi xóa bộ ghi") })

        val shellIssues = mutableListOf<String>()

        // Bước 2
        val mainResults = MENU_EN.take(8).map { openFromSidebar(it, shellIssues) }
        assertAll("Bước 2", *mainResults.map { r -> { assertEquals(null, r.problem, r.name) } }.toTypedArray())
        println("TCUXUI_008 đường dẫn \"Edge Devices\": ${mainResults.first { it.name == "Edge Devices" }.path}")

        // Bước 3
        val appResults = MENU_EN.drop(8).map { openFromSidebar(it, shellIssues) }
        assertAll("Bước 3", *appResults.map { r -> { assertEquals(null, r.problem, r.name) } }.toTypedArray())

        // Bước 4
        assertAll("Bước 4", { assertEquals(emptyList<String>(), shellIssues, "Sidebar, công tắc, chuông, thẻ tài khoản") })

        // Bước 5
        assertAll("Bước 5", { assertEquals(emptyList<Any>(), documentRequests(), "Request document khi chuyển mục") })

        // Bước 6
        assertAll(
            "Bước 6",
            { assertEquals(emptyList<String>(), consoleErrors(), "Lỗi console") },
            { assertEquals(emptyList<String>(), pageErrors(), "Lỗi JavaScript") },
        )
    }

    @Test
    @Tag("TCUXUI_009") @Tag("HappyCase") @Tag("Windows") @Tag("manual")
    @DisplayName("TCUXUI_009 Xác minh mục \"AI Events\" trên sidebar không có ô số đỏ, kể cả khi chuông đang có số chưa đọc.")
    fun TCUXUI_009() {
        // Pre-condition có bước thủ công: dev tạm dừng pipeline AI của camera thật trong lúc chạy
        requireConfig("SF_MQTT_HOST")
        requireConfig("SF_CAMERA_ID")
        loginAs()

        // Bước 1
        val sent = publishEvent(TestDataFactory.eventPayload("TCUXUI so do $runId"))
        assertAll("Bước 1", { assertTrue(sent) { "Gửi event MQTT không thành công" } })

        // Bước 2
        val hasNumber = navBar.waitUntilTrue(5_000) { (layout.bellBadgeNumber() ?: 0) >= 1 }
        val bellNumber = layout.bellBadgeNumber()
        assertAll("Bước 2", { assertTrue(hasNumber) { "Chuông không có số sau 5 giây: $bellNumber" } })

        // Bước 3
        assertAll("Bước 3", { assertFalse(navBar.menuItemHasBadge("AI Events")) { "Mục \"AI Events\" có ô số" } })

        // Bước 4
        navBar.collapse()
        assertAll(
            "Bước 4",
            { assertTrue(navBar.isCollapsed()) { "Sidebar chưa thu gọn" } },
            { assertFalse(navBar.menuItemHasBadge("AI Events")) { "Icon \"AI Events\" có số hoặc chấm đỏ" } },
        )

        // Bước 5
        navBar.expand()
        assertAll(
            "Bước 5",
            { assertFalse(navBar.isCollapsed()) { "Sidebar chưa mở rộng" } },
            { assertFalse(navBar.menuItemHasBadge("AI Events")) { "Mục \"AI Events\" có ô số" } },
        )

        // Bước 6
        navBar.clickMenu("AI Events")
        navBar.waitForPath("/events")
        assertAll(
            "Bước 6",
            { assertColor(ACTIVE_BG, navBar.menuBackground("AI Events"), "Nền \"AI Events\"") },
            { assertFalse(navBar.menuItemHasBadge("AI Events")) { "Mục \"AI Events\" có ô số" } },
        )

        // Bước 7
        val unread = EventApiClient(tokenOf()).use { it.unreadCount() }
        val count = ResponseSpec.count(unread.json)
        assertAll(
            "Bước 7",
            { assertEquals(200, unread.status, "Mã HTTP unread-count") },
            { assertTrue(count != null && count >= 1) { "count = $count" } },
            { assertEquals(layout.bellBadgeNumber(), count, "Số trên chuông và count") },
            { assertFalse(navBar.menuItemHasBadge("AI Events")) { "Sidebar hiện số chưa đọc" } },
        )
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
            { assertFalse(loginPage.isDisplayed(1_000)) { "Còn thẻ đăng nhập" } },
        )

        // Bước 2
        val card = navBar.accountCardBox()
        val sidebar = navBar.sidebarBox()
        val dividers = navBar.sidebarDividerYs()
        assertAll(
            "Bước 2",
            { assertTrue(card != null && sidebar != null && (sidebar.y + sidebar.height) - (card.y + card.height) <= 24) { "Thẻ $card không ở đáy sidebar $sidebar" } },
            { assertTrue(card != null && dividers.any { it <= card.y + 1 && it >= card.y - 24 }) { "Không có đường kẻ ngay trên thẻ (y=${card?.y}); đường kẻ: $dividers" } },
        )

        // Bước 3
        val info = navBar.accountCard()
        val logout = navBar.logoutBox()
        assertAll("Bước 3", *accountCardChecks(info, card, logout))

        // Bước 4
        navBar.clickMenu("User Management")
        navBar.waitForPath("/users")
        assertAll(
            "Bước 4",
            { assertTrue(sameBox(card, navBar.accountCardBox())) { "Thẻ đổi vị trí: ${navBar.accountCardBox()}" } },
            { assertEquals(info, navBar.accountCard(), "Nội dung thẻ") },
        )

        // Bước 5
        navBar.clickMenu("AI Events")
        navBar.waitForPath("/events")
        assertAll(
            "Bước 5",
            { assertTrue(sameBox(card, navBar.accountCardBox())) { "Thẻ đổi vị trí: ${navBar.accountCardBox()}" } },
            { assertEquals(info, navBar.accountCard(), "Nội dung thẻ") },
        )

        // Bước 6
        val storedToken = navBar.localStorageItem("cpf_token")
        assertAll("Bước 6", { assertFalse(storedToken.isNullOrBlank()) { "cpf_token rỗng" } })

        // Bước 7
        val users = UserApiClient(tokenOf(Role.FARM_MANAGER)).use { it.list() }
        val record = ResponseSpec.findByValue(ResponseSpec.items(users.json), FM_FULL_NAME)
        assertAll(
            "Bước 7",
            { assertEquals(200, users.status, "Mã HTTP GET /api/users") },
            { assertNotNull(record, "Không có bản ghi họ tên \"$FM_FULL_NAME\"") },
            { assertTrue(record != null && ResponseSpec.hasValue(record, fm.username, ignoreCase = true)) { "Bản ghi \"$FM_FULL_NAME\" không phải tài khoản đang đăng nhập" } },
            { assertTrue(record != null && ResponseSpec.containsText(record, "manager", ignoreCase = true)) { "Bản ghi không có nhóm Farm Manager" } },
            { assertFalse(ResponseSpec.hasKeyMatching(users.json, Regex("pass", RegexOption.IGNORE_CASE))) { "Body có trường mật khẩu" } },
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
        assertAll(
            "Bước 1",
            { assertTrue(near(navBar.sidebarWidth(), 256.0)) { "Sidebar width = ${navBar.sidebarWidth()}" } },
            { assertEquals(MENU_EN, navBar.menuNames(), "Chữ các mục") },
        )

        // Bước 2
        clearNetwork()
        assertAll("Bước 2", { assertEquals(emptyList<Any>(), apiCalls(), "Request /api sau khi xóa bộ ghi") })

        // Bước 3
        navBar.collapse()
        val text = navBar.sidebarText()
        assertAll(
            "Bước 3",
            { assertTrue(navBar.isCollapsed()) { "Sidebar width = ${navBar.sidebarWidth()}" } },
            { assertFalse(text.contains(NavBarPage.PRODUCT_NAME)) { "Còn tên sản phẩm" } },
            { assertEquals(emptyList<String>(), MENU_EN.filter { text.contains(it) }, "Còn chữ mục menu") },
            { assertFalse(text.contains(NavBarPage.GROUP_EN, ignoreCase = true)) { "Còn nhãn APPLICATIONS" } },
            { assertFalse(fullName != null && text.contains(fullName)) { "Còn họ tên ở thẻ tài khoản" } },
            { assertEquals(emptyList<Any>(), apiCallsWithin(), "Request /api khi thu gọn sidebar") },
        )

        // Bước 4
        val en = navBar.languageButtonBox("EN")
        val vi = navBar.languageButtonBox("VI")
        val items = navBar.menuItems()
        val userMgmt = navBar.menuItemBox("User Management")
        val faceId = navBar.menuItemBox("FaceID Access Control")
        assertAll(
            "Bước 4",
            { assertTrue(navBar.isLogoVisible()) { "Không thấy logo" } },
            { assertEquals("Expand sidebar", navBar.toggleButtonName(), "Nút mở rộng") },
            { assertTrue(en != null && vi != null && vi.y >= en.y + en.height - 1 && abs(vi.x - en.x) <= 4) { "EN $en / VI $vi không xếp dọc" } },
            { assertEquals(MENU_EN, items.map { it.name }, "Icon 13 mục theo thứ tự") },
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
            { assertEquals(MENU_EN, navBar.menuNames(), "Chữ 13 mục") },
            { assertTrue(textAfter.contains(NavBarPage.PRODUCT_NAME.split(" ").first()) && navBar.productName() != null) { "Thiếu tên sản phẩm" } },
            { assertEquals(fullName, navBar.accountCard().fullName, "Thẻ tài khoản") },
            { assertTrue(near(layout.contentBox()?.x, 256.0)) { "Vùng nội dung x = ${layout.contentBox()?.x}" } },
        )
    }

    @Test
    @Tag("TCUXUI_012") @Tag("EdgeCase") @Tag("Windows")
    @DisplayName("TCUXUI_012 Xác minh trạng thái thu gọn của sidebar được giữ khi chuyển trang, còn nhấn F5 hoặc đăng nhập lại thì sidebar về mở rộng.")
    fun TCUXUI_012() {
        val admin = credentialsOf(Role.SYSTEM_ADMIN)
        loginAs()
        navBar.waitForSidebar()

        // Bước 1
        navBar.collapse()
        assertAll("Bước 1", { assertTrue(navBar.isCollapsed()) { "Sidebar width = ${navBar.sidebarWidth()}" } })

        // Bước 2
        navBar.clickMenu("AI Events")
        assertAll(
            "Bước 2",
            { assertTrue(navBar.waitForPath("/events")) { "Path hiện tại: ${navBar.currentPath()}" } },
            { assertTrue(navBar.isCollapsed()) { "Sidebar không còn thu gọn" } },
        )

        // Bước 3
        navBar.clickMenu("Camera Wall")
        assertAll(
            "Bước 3",
            { assertTrue(navBar.waitForPath("/camera-wall")) { "Path hiện tại: ${navBar.currentPath()}" } },
            { assertTrue(navBar.isCollapsed()) { "Sidebar không còn thu gọn" } },
        )

        // Bước 4
        navBar.clickMenu("User Management")
        assertAll(
            "Bước 4",
            { assertTrue(navBar.waitForPath("/users")) { "Path hiện tại: ${navBar.currentPath()}" } },
            { assertTrue(navBar.isCollapsed()) { "Sidebar không còn thu gọn" } },
        )

        // Bước 5
        navBar.reload()
        navBar.waitForSidebar()
        assertAll(
            "Bước 5",
            { assertEquals("/users", navBar.currentPath(), "Path sau F5") },
            { assertTrue(near(navBar.sidebarWidth(), 256.0)) { "Sidebar sau F5: width = ${navBar.sidebarWidth()}" } },
        )

        // Bước 6
        navBar.collapse()
        assertAll("Bước 6", { assertTrue(navBar.isCollapsed()) { "Sidebar width = ${navBar.sidebarWidth()}" } })

        // Bước 7
        openNewTab()
        navBar.navigate("/")
        assertAll(
            "Bước 7",
            { assertTrue(navBar.waitForSidebar()) { "Tab 2 không vào Dashboard đã đăng nhập; path: ${navBar.currentPath()}" } },
            { assertEquals("/", navBar.currentPath(), "Path tab 2") },
        )

        // Bước 8
        navBar.logout()
        assertAll(
            "Bước 8",
            { assertTrue(loginPage.isDisplayed() && navBar.waitForPath("/login")) { "Tab 2 không về trang đăng nhập; path: ${navBar.currentPath()}" } },
        )

        // Bước 9
        switchToTab(0)
        navBar.clickMenu("AI Events")
        assertAll("Bước 9", { assertTrue(navBar.waitForPath("/login", 5_000)) { "Tab 1 không về /login trong 5 giây; path: ${navBar.currentPath()}" } })

        // Bước 10
        val again = loginPage.loginAndWait(admin, 10_000)
        assertAll(
            "Bước 10",
            { assertTrue(again && navBar.waitForPath("/", 10_000)) { "Path sau đăng nhập lại: ${navBar.currentPath()}" } },
            { assertTrue(navBar.waitForSidebar() && near(navBar.sidebarWidth(), 256.0)) { "Sidebar width = ${navBar.sidebarWidth()}" } },
        )
    }

    // ═════════════════════════ Hàm dùng chung ═════════════════════════

    private data class PageVisit(val name: String, val path: String, val problem: String?)

    /** Bấm mục [name], chờ path đổi và tiêu đề trang (tối đa 10 giây); ghi vấn đề bố cục vào [shellIssues]. */
    private fun openFromSidebar(name: String, shellIssues: MutableList<String>): PageVisit {
        val before = navBar.currentPath()
        navBar.clickMenu(name)
        val expected = NavBarPage.KNOWN_PATHS[name]
        val pathOk = if (expected != null) navBar.waitForPath(expected, 10_000) else navBar.waitUntilTrue(10_000) { navBar.currentPath() != before }
        val titleOk = layout.waitForTitle(10_000)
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
        { assertTrue(isGray(navBar.languageButtonTextColor(code))) { "Chữ nút $code: ${navBar.languageButtonTextColor(code)}" } },
        { assertTrue(isDark(navBar.languageButtonEffectiveBackground(code))) { "Nền sau nút $code: ${navBar.languageButtonEffectiveBackground(code)}" } },
    )

    private fun accountCardChecks(info: NavBarPage.AccountCard, card: BoundingBox?, logout: BoundingBox?): Array<() -> Unit> = arrayOf(
        { assertTrue(info.hasAvatar) { "Không thấy avatar" } },
        { assertTrue(navBar.isAvatarRound()) { "Avatar không tròn" } },
        { assertTrue(isBlue(navBar.avatarBackground())) { "Nền avatar: ${navBar.avatarBackground()}" } },
        { assertEquals(FM_FULL_NAME, info.fullName, "Dòng 1") },
        { assertColor("#FFFFFF", navBar.accountNameColor(), "Màu dòng 1") },
        { assertEquals("Farm Manager", info.role, "Dòng 2") },
        { assertTrue(isGray(navBar.accountRoleColor())) { "Màu dòng 2: ${navBar.accountRoleColor()}" } },
        { assertTrue(info.hasLogoutIcon) { "Không thấy icon đăng xuất" } },
        { assertTrue(card != null && logout != null && (card.x + card.width) - (logout.x + logout.width) <= 16) { "Icon đăng xuất $logout không sát mép phải thẻ $card" } },
        { assertFalse(navBar.sidebarText().contains("Quản trị viên") || navBar.sidebarText().contains("Cán bộ ATSH")) { "Thẻ còn chữ mẫu" } },
    )

    private fun assertColor(expectedHex: String, actual: CssColor.Rgba?, what: String) {
        assertTrue(actual != null && actual.matches(expectedHex)) { "$what: $actual, cần $expectedHex" }
    }

    private fun near(actual: Double?, expected: Double, tolerance: Double = 1.0) = actual != null && abs(actual - expected) <= tolerance

    private fun sameBox(a: BoundingBox?, b: BoundingBox?) =
        a != null && b != null && near(a.x, b.x) && near(a.y, b.y) && near(a.width, b.width) && near(a.height, b.height)

    /** [a] nằm dưới [b]: mép trên của a không cao hơn mép dưới của b. */
    private fun below(a: BoundingBox?, b: BoundingBox?) = a != null && b != null && a.y >= b.y + b.height - 1

    private fun leftOf(a: BoundingBox?, b: BoundingBox?) =
        a != null && b != null && a.x + a.width <= b.x + 1 && a.y < b.y + b.height && b.y < a.y + a.height

    /** 2 khối giao nhau theo chiều dọc (cùng hàng). */
    private fun sameRow(a: BoundingBox?, b: BoundingBox?) = a != null && b != null && a.y < b.y + b.height && b.y < a.y + a.height

    /** Màu xám (gồm xám ánh xanh slate của Tailwind): độ bão hòa HSL ≤ 25%, độ sáng 30–90%. */
    private fun isGray(c: CssColor.Rgba): Boolean {
        val max = maxOf(c.r, c.g, c.b) / 255.0
        val min = minOf(c.r, c.g, c.b) / 255.0
        val l = (max + min) / 2
        val s = if (max == min) 0.0 else (max - min) / (1 - abs(2 * l - 1))
        return s <= 0.25 && l in 0.30..0.90
    }

    private fun isDark(c: CssColor.Rgba) = (0.299 * c.r + 0.587 * c.g + 0.114 * c.b) < 80

    private fun isBlue(c: CssColor.Rgba) = c.b >= c.r + 40 && c.b >= c.g

    private companion object {
        const val FM_FULL_NAME = "Hoàng Thu Hà"
    }
}
