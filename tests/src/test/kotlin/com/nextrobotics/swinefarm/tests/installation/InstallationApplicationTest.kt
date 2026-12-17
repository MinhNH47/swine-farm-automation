package com.nextrobotics.swinefarm.tests.installation

import com.nextrobotics.swinefarm.api.client.UserApiClient
import com.nextrobotics.swinefarm.api.client.EventApiClient
import com.nextrobotics.swinefarm.api.spec.LoginResponseSpec
import com.nextrobotics.swinefarm.api.spec.ResponseSpec
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.api.spec.UserListSpec
import com.nextrobotics.swinefarm.core.base.UiLanguage
import com.nextrobotics.swinefarm.pages.common.DashboardPage
import com.nextrobotics.swinefarm.pages.common.EdgeDevicesPage
import com.nextrobotics.swinefarm.pages.common.InstallationPage
import com.nextrobotics.swinefarm.pages.common.LoginPage
import com.nextrobotics.swinefarm.pages.common.NavBarPage
import com.nextrobotics.swinefarm.pages.events.EventsPage
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import org.junit.jupiter.api.function.Executable

@UiLanguage("")
class InstallationApplicationTest : InstallationTest() {
    @Test
    @Tag("TCINS_006")
    @Tag("EdgeCase")
    @DisplayName("TCINS_006 · Tài nguyên, realtime và video camera chạy qua kết nối an toàn")
    fun TCINS_006() {
        val s = session(farm(1), 1)
        val knownOnline = fixtureTile(s.site, 4)
        val traffic = s.browser.captureTraffic(s.origin, auditMixedContent = true)
        login(s, 1, 1)
        val landing = s.browser.refresh(TEN_SECONDS)
        assertDocument(landing, 1)
        assertTrue(landing.https && s.browser.at(s.origin, DashboardPage.PATH)) { "Bước 1: mất phiên HTTPS" }
        val dashboardStarted = System.nanoTime()
        s.menu.clickMenu(DASHBOARD, 0, remaining(dashboardStarted))
        dashboard(s, 2, started = dashboardStarted)
        val token = browserToken(s, 3)
        val eventSeed = EventApiClient(token, s.origin.toString()).use { it.list(1) }
        assertEquals(200, eventSeed.status, "Bước 3: API kiểm tiền điều kiện AI Events")
        if (ResponseSpec.rootItems(eventSeed.json)?.isEmpty() == true) blocked(3, "chưa có event trong AI Events")
        val started = System.nanoTime()
        s.menu.clickMenu(NavBarPage.EVENTS_MENU_EN, 0, remaining(started))
        val events = s.browser.onSameTab(::EventsPage)
        assertTrue(events.waitForPath(EventsPage.PATH, remaining(started)) && events.waitForRows(remaining(started)) &&
            remaining(started) > 1) { "Bước 3: AI Events thiếu bảng có dữ liệu trong 10 giây" }
        cameraWall(s, 4, knownOnline = knownOnline, onlineTiles = onlineTiles(s, token, knownOnline, 4))
        assertEquals(0, traffic.mixedContent, "Bước 5: có cảnh báo Mixed Content")
        assertTrue(traffic.consoleErrors == 0 && traffic.scriptErrors == 0 && traffic.failedSameOrigin == 0) {
            "Bước 5: Console có lỗi hoặc request nội bộ trả lỗi"
        }
        val requests = traffic.endpoints.filterNot { it.scheme in NON_NETWORK || it.type == InstallationPage.WEBSOCKET }
        assertTrue(requests.isNotEmpty() && requests.all { it.scheme == "https" }) {
            "Bước 6: request hoặc SSE qua giao thức khác HTTPS"
        }
        assertTrue(traffic.sseResponses.isNotEmpty() && traffic.sseResponses.all { it.scheme == "https" }) {
            "Bước 6: chưa ghi nhận kết nối SSE HTTPS trả 200 với media type text/event-stream"
        }
        assertTrue(traffic.endpoints.filter { it.type == InstallationPage.WEBSOCKET || it.scheme in SOCKET_SCHEMES }
            .all { it.scheme == "wss" }) { "Bước 7: có WebSocket dùng giao thức khác WSS" }
    }

    @Test
    @Tag("TCINS_007")
    @Tag("SecurityPermissionCase")
    @DisplayName("TCINS_007 · Host của tài nguyên và API thuộc allowlist của môi trường")
    fun TCINS_007() {
        val s = session(site(), 3)
        val allowlistKey = s.site.key("ALLOWED_HOSTS")
        val allowlist = requireValue(allowlistKey, 8).split(',').map { it.trim().lowercase() }.toSet()
        require(allowlist.all { HOST.matches(it) } && s.origin.host.lowercase() in allowlist) {
            "$allowlistKey cần danh sách hostname/IP cụ thể, gồm host web của môi trường"
        }
        val knownOnline = fixtureTile(s.site, 6)
        val traffic = s.browser.captureTraffic(s.origin)
        login(s, 3, 4, DashboardPage.PATH)
        assertTrue(s.browser.waitUntil(TEN_SECONDS) { s.menu.menuIsAvailable(NavBarPage.USER_MANAGEMENT_EN) }) {
            "Bước 5: sidebar chưa tải quyền System Admin"
        }
        val names = s.menu.menuNames()
        val paths = s.menu.menuPaths()
        assertTrue(names.isNotEmpty() && names.size == paths.size && NavBarPage.WALL_MENU_EN in names) {
            "Bước 5: không lấy được mục hiển thị và đường dẫn tương ứng của sidebar"
        }
        val routes = names.zip(paths).filter { it.first != NavBarPage.WALL_MENU_EN }.map { (name, path) ->
            Executable { visitSidebar(s, name, path) }
        }
        val token = browserToken(s, 6)
        val online = onlineTiles(s, token, knownOnline, 6)
        assertAll(routes + listOf(
            Executable { cameraWall(s, 6, knownOnline = knownOnline, onlineTiles = online) },
            Executable { verifyAllowlist(traffic, allowlist) },
        ))
    }

    private fun visitSidebar(s: FarmSession, name: String, path: String) {
        val started = System.nanoTime()
        val expectedPath = NavBarPage.KNOWN_PATHS[name] ?: if (name == EDGE_DEVICES) EdgeDevicesPage.PATH else path
        assertTrue(expectedPath.startsWith("/") && !expectedPath.startsWith("//") &&
            (expectedPath != "/" || name == DASHBOARD)) { "Bước 5: đường dẫn sidebar của $name không hợp lệ" }
        // Tên mục và tiêu đề trang có thể khác nhau. Khi đổi route, loại tiêu đề cũ còn trên DOM.
        val previousTitle = if (s.browser.at(s.origin, expectedPath)) null else s.layout.titleText()
        s.menu.clickMenu(name, 0, remaining(started))
        assertTrue(s.browser.waitForPath(expectedPath, remaining(started)) &&
            s.layout.waitForTitleChange(previousTitle, remaining(started)) &&
            s.browser.at(s.origin, expectedPath) && (name != DASHBOARD || s.layout.titleText() == DashboardPage.TITLE) &&
            !s.layout.showsNotFound() && !s.layout.showsAccessDenied() && remaining(started) > 1) {
            "Bước 5: $name không mở đúng path hoặc tiêu đề trong 10 giây"
        }
    }

    private fun verifyAllowlist(traffic: InstallationPage.Traffic, allowlist: Set<String>) {
        val network = traffic.endpoints.filterNot { it.scheme in NON_NETWORK }
        assertTrue(network.any { it.type == "document" } && network.any { it.type in API_TYPES }) {
            "Bước 8: thiếu document hoặc request API trong bản ghi"
        }
        val outside = network.filter { it.host !in allowlist || it.host in FORBIDDEN_HOSTS }
        assertTrue(outside.isEmpty()) { "Bước 8: có ${outside.size} endpoint ngoài allowlist hoặc thuộc Google Fonts" }
        assertTrue(traffic.consoleErrors == 0 && traffic.scriptErrors == 0 && traffic.failedSameOrigin == 0) {
            "Bước 5–6: Console có lỗi hoặc request nội bộ trả lỗi"
        }
    }

    @Test
    @Tag("TCINS_009")
    @Tag("HappyCase")
    @DisplayName("TCINS_009 · Tài khoản System Admin khớp thẻ sidebar và hai API")
    fun TCINS_009() {
        val s = session(site(), 1)
        val response = s.browser.open(s.origin.resolve(LoginPage.PATH))
        requireNetworkResponse(response, 1)
        assertTrue(s.browser.at(s.origin, LoginPage.PATH)) { "Bước 1: sai origin hoặc path login" }
        assertLoginForm(s.login, 1)
        assertTrue(!s.login.hasStoredToken() && s.login.languageStorage() == null) {
            "Bước 1: phiên Chrome không có Local Storage sạch"
        }
        s.login.fillUsername(s.credentials.username)
        assertTrue(s.login.usernameValue() == s.credentials.username) { "Bước 2: Username sai dữ liệu" }
        s.login.fillPassword(s.credentials.password)
        assertTrue(s.login.passwordLength() > 0 && s.login.fields().lastOrNull()?.type == "password") {
            "Bước 3: ô Password rỗng hoặc không che ký tự"
        }
        val started = System.nanoTime()
        s.login.submitByClick()
        assertHome(s, 4, started)

        s.browser.waitUntil(TEN_SECONDS) {
            val current = s.menu.accountCard()
            !current.fullName.isNullOrBlank() && !current.role.isNullOrBlank()
        }
        val card = s.menu.accountCard()
        val menu = s.menu.menuNames()
        val roleKey = s.site.key("ADMIN_ROLE")
        val expectedRole = EnvConfig.optional(roleKey)
        assertAll(
            {
                assertTrue(!card.fullName.isNullOrBlank() && card.role == SYSTEM_ADMIN) {
                    "Bước 5: thẻ thiếu họ tên hoặc dòng nhóm quyền khác System Admin"
                }
            },
            {
                assertTrue(menu == NavBarPage.MENU_EN) {
                    "Bước 5: sidebar có ${menu.size} mục hoặc sai danh sách/thứ tự 12 mục"
                }
            },
            {
                s.menu.clickMenu(NavBarPage.USER_MANAGEMENT_EN, 0, TEN_SECONDS)
                assertTrue(s.browser.waitUntil(TEN_SECONDS) { s.browser.at(s.origin, USERS_PATH) && s.layout.addUserVisible() }) {
                    "Bước 6: không mở được User Management hoặc thiếu Add User"
                }
            },
            { verifyAdminApi(s, card, expectedRole) },
        )
        if (expectedRole == null) blocked(7, "dev cần xác nhận giá trị role qua $roleKey")
    }

    private fun verifyAdminApi(s: FarmSession, card: NavBarPage.AccountCard, expectedRole: String?) {
        val login = apiLogin(s, 7)
        assertNoCredentials(login, s.credentials.password, 7)
        val token = responseToken(login, 7)
        val users = UserApiClient(token, s.origin.toString()).use { it.list() }
        assertEquals(200, users.status, "Bước 8: GET /api/users")
        assertNoCredentials(users, s.credentials.password, 8)

        val profile = LoginResponseSpec.user(login)
        val account = UserListSpec.installationAccount(users, s.credentials.username)
        assertAll(
            {
                assertNotNull(profile, "Bước 7: thiếu user trong JSON")
                assertTrue(profile.email == s.credentials.username && !profile.role.isNullOrBlank() &&
                    (expectedRole == null || profile.role == expectedRole)) {
                    "Bước 7: user.email hoặc user.role không khớp fixture System Admin"
                }
            },
            {
                assertNotNull(account, "Bước 8: API thiếu bản ghi email duy nhất")
                assertTrue(!account.role.isNullOrBlank() && (expectedRole == null || account.role == expectedRole)) {
                    "Bước 8: role không khớp fixture System Admin"
                }
            },
            {
                assertTrue(!card.fullName.isNullOrBlank() && profile?.name == card.fullName &&
                    account?.fullName == card.fullName && card.role == SYSTEM_ADMIN &&
                    profile?.role?.let { it.isNotBlank() && it == account?.role } == true) {
                    "Bước 9: họ tên hoặc nhóm quyền trên hai API lệch thẻ tài khoản"
                }
            },
        )
    }

    private fun assertNoCredentials(result: ApiResult, secret: String, step: Int) {
        val json = result.json
        assertNotNull(json, "Bước $step: phản hồi không phải JSON")
        assertFalse(LoginResponseSpec.hasPasswordOrHash(result) || ResponseSpec.hasValue(json, secret) ||
            result.body.contains(secret)) { "Bước $step: phản hồi chứa mật khẩu hoặc hash" }
    }

    private fun browserToken(s: FarmSession, step: Int): String {
        val token = s.login.storedSessionToken()
        assertNotNull(token, "Bước $step: phiên Chrome thiếu token")
        return token
    }

    private fun fixtureTile(site: Site, step: Int) =
        CameraTile(requireValue(site.key("LIVE_CAMERA_NAME"), step), requireValue(site.key("LIVE_CAMERA_ZONE"), step))

    companion object {
        private const val DASHBOARD = "Dashboard"
        private const val EDGE_DEVICES = "Edge Devices"
        private const val EVENT_SOURCE = "eventsource"
        private val NON_NETWORK = setOf("data", "blob")
        private val SOCKET_SCHEMES = setOf("ws", "wss")
        private val API_TYPES = setOf("xhr", "fetch", EVENT_SOURCE)
        private val FORBIDDEN_HOSTS = setOf("fonts.googleapis.com", "fonts.gstatic.com")
        private val HOST = Regex("""(?:[a-z0-9]+(?:[.-][a-z0-9]+)*|\[[a-f0-9:]+])""")
    }
}
