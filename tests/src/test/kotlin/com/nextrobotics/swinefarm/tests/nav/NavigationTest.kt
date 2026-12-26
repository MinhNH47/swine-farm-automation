package com.nextrobotics.swinefarm.tests.nav

import com.nextrobotics.swinefarm.api.client.AuthApiClient
import com.nextrobotics.swinefarm.api.client.CameraApiClient
import com.nextrobotics.swinefarm.api.client.EventApiClient
import com.nextrobotics.swinefarm.api.spec.LoginResponseSpec
import com.nextrobotics.swinefarm.api.spec.NavEventSpec
import com.nextrobotics.swinefarm.api.spec.ResponseSpec
import com.nextrobotics.swinefarm.core.base.UiLanguage
import com.nextrobotics.swinefarm.core.config.Credentials
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.core.utils.NetworkRecorder
import com.nextrobotics.swinefarm.data.factory.TestDataFactory
import com.nextrobotics.swinefarm.pages.camera.CameraManagementPage
import com.nextrobotics.swinefarm.pages.camera.CameraWallPage
import com.nextrobotics.swinefarm.pages.camera.CameraWallPage.Status.OFFLINE
import com.nextrobotics.swinefarm.pages.camera.CameraWallPage.Status.PENDING
import com.nextrobotics.swinefarm.pages.camera.CameraWallPage.Status.STREAMING
import com.nextrobotics.swinefarm.pages.common.LayoutPage
import com.nextrobotics.swinefarm.pages.common.LoginPage
import com.nextrobotics.swinefarm.pages.common.NavBarPage
import com.nextrobotics.swinefarm.pages.common.NotFoundPage
import com.nextrobotics.swinefarm.pages.events.EventDetailPage
import com.nextrobotics.swinefarm.pages.events.EventsPage
import com.nextrobotics.swinefarm.tests.support.AppTest
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assumptions.abort
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import java.time.Duration
import java.time.OffsetDateTime
import java.util.concurrent.TimeUnit.NANOSECONDS

@Tag("TCNAV")
@Tag("Windows")
class NavigationTest : AppTest() {

    override val captureSessionArtifacts = false

    private val layout = LayoutPage()
    private val events = EventsPage()
    private val detail = EventDetailPage()
    private val notFound = NotFoundPage()
    private val cameraManagement = CameraManagementPage()
    private val cameraWall = CameraWallPage()

    @Test
    @Tag("TCNAV_001")
    @Tag("HappyCase")
    @DisplayName("TCNAV_001 Mở trực tiếp từng trang trong tab mới và dùng lại phiên")
    fun TCNAV_001() {
        loginAs()
        openNewTab()
        assertTrue(layout.isBlankTab(), "Bước 1: tab mới trống")
        val tab = observeCurrentTab()
        assertTrue(tab.network.startedRequests().isEmpty(), "Bước 2: bộ ghi Fetch/XHR trống trước khi điều hướng")

        openRoute(3, EVENTS_MENU, EVENTS_TITLE) { layout.navigate(EventsPage.PATH) }
        assertActive(3, EVENTS_MENU)
        assertApiGetAndNoLogin(3, EVENTS_API, tab.network)
        assertFalse(tab.network.visitedPaths().any { it == LoginPage.PATH || it == DASHBOARD_PATH },
            "Bước 3: tab mở AI Events trực tiếp, không qua đăng nhập hay Dashboard")

        openRoute(4, WALL_MENU) { layout.navigate(pathOf(WALL_MENU)) }
        assertActive(4, WALL_MENU)
        openRoute(5, CAMERAS_MENU) { layout.navigate(pathOf(CAMERAS_MENU)) }
        assertActive(5, CAMERAS_MENU)
        openRoute(6, USERS_MENU) { layout.navigate(pathOf(USERS_MENU)) }
        assertActive(6, USERS_MENU)
        openRoute(7, FACEID_MENU) { layout.navigate(pathOf(FACEID_MENU)) }
        assertActive(7, FACEID_MENU)

        val errors = tab.console.consoleErrors().size
        val exceptions = tab.console.pageErrors().size
        assertTrue(errors == 0 && exceptions == 0,
            "Bước 8: Console tab mới có $errors lỗi và $exceptions exception JavaScript khi mở các đường dẫn")
    }

    @Test
    @Tag("TCNAV_002")
    @Tag("HappyCase")
    @DisplayName("TCNAV_002 Giữ đúng trang và đúng sự kiện sau khi tải lại")
    fun TCNAV_002() {
        credentialsOf(Role.SYSTEM_ADMIN)
        val detection = "TCNAV F5 seed $runId"
        publishSeed(detection)

        loginAs()
        navBar.clickMenu(EVENTS_MENU)
        clearNetwork()
        openRoute(1, EVENTS_MENU, EVENTS_TITLE) { layout.reload() }
        assertActive(1, EVENTS_MENU)
        assertFalse(visitedPaths().any { it == LoginPage.PATH || it == DASHBOARD_PATH },
            "Bước 1: tải lại AI Events không qua trang đăng nhập hay Dashboard")
        waitForSeedVisible(detection)
        val code = events.eventCode(detection)
        val id = openEventDetail(2, code) { events.clickViewEvidence(detection) }

        val reloadNetwork = observeCurrentTab().network
        assertTrue(reloadNetwork.startedRequests().isEmpty(), "Bước 3: bộ ghi Fetch/XHR bắt đầu ghi lượt tải lại trang chi tiết")
        val detailPath = "${EventsPage.PATH}/$id"
        val reloadStarted = System.nanoTime()
        detail.reload()
        assertTrue(waitFrom(reloadStarted) { detail.currentPath() == detailPath && detail.isEventHeadingVisible(code) },
            "Bước 4: tải lại đúng mã sự kiện và ID trong tối đa 10 giây")
        assertApiGetAndNoLogin(4, "$EVENTS_API/$id", reloadNetwork)

        navBar.clickMenu(USERS_MENU)
        openRoute(5, USERS_MENU) { layout.hardReload() }
        assertTrue(loginPage.hasNonBlankStoredToken(), "Bước 5: phiên đăng nhập còn hiệu lực trên User Management")

        navBar.clickMenu(WALL_MENU)
        var beforeReload = emptyList<CameraWallPage.Tile>()
        cameraWall.waitUntil(ROUTE_TIMEOUT_MS) {
            beforeReload = cameraWall.tiles().filter { it.name.isNotBlank() }
            beforeReload.isNotEmpty() && beforeReload.none { it.status == PENDING }
        }
        val beforeByCamera = beforeReload.groupBy { it.name to it.location }

        val wallReloadStarted = System.nanoTime()
        openRoute(6, WALL_MENU) { layout.reload() }
        var reloaded = emptyList<CameraWallPage.Tile>()
        assertTrue(waitFrom(wallReloadStarted) {
            reloaded = cameraWall.tiles()
            val afterByCamera = reloaded.groupBy { it.name to it.location }
            reloaded.isNotEmpty() && reloaded.all { tile ->
                tile.name.isNotBlank() && (tile.status == STREAMING || tile.status == OFFLINE)
            } && beforeByCamera.all { (camera, beforeTiles) ->
                val afterTiles = afterByCamera[camera].orEmpty()
                afterTiles.size >= beforeTiles.size &&
                    afterTiles.count { it.status == STREAMING } >= beforeTiles.count { it.status == STREAMING }
            }
        }) {
            val states = reloaded.groupingBy { it.status }.eachCount()
            "Bước 6: các ô camera tải lại đủ dữ liệu, luồng đã quan sát đang phát phục hồi và không báo lỗi " +
                "(trước F5: ${beforeReload.size} ô, sau F5: trạng thái $states)"
        }

        navBar.clickMenu(FACEID_MENU)
        openRoute(7, FACEID_MENU) { layout.reload() }
        assertActive(7, FACEID_MENU)
    }

    @Test
    @Tag("TCNAV_003")
    @Tag("EdgeCase")
    @DisplayName("TCNAV_003 Chép URL chi tiết sang tab mới và mở đúng sự kiện")
    fun TCNAV_003() {
        credentialsOf(Role.SYSTEM_ADMIN)
        val detection = "TCNAV link 1 $runId"
        publishSeed(detection, TestDataFactory.vnIso(OffsetDateTime.now().minusSeconds(1)))
        publishSeed("TCNAV link 2 $runId")

        loginAs()
        navBar.clickMenu(EVENTS_MENU)
        assumeTrue(events.waitUntil(SEED_TIMEOUT_MS) { events.rowHasDetection(1, detection) },
            "Blocked: event Link 1 không ở dòng thứ hai của bảng")
        val code = events.eventCode(detection)
        val id = openEventDetail(1, code) { events.clickEventCode(detection) }
        val original = readDetails(1)

        val url = detail.copyLink()
        val path = "${EventsPage.PATH}/$id"
        assertTrue(url == EnvConfig.baseUrl + path, "Bước 2: URL đầy đủ có dạng /events/<id> trên web test")

        openNewTab()
        val tab = observeCurrentTab()
        val start = System.nanoTime()
        detail.openCopiedLink(url)
        assertTrue(waitFrom(start) { detail.currentPath() == path && detail.isEventHeadingVisible(code) && detail.details() != null },
            "Bước 3: tab mới mở thẳng chi tiết cùng ID và mã sự kiện trong tối đa 10 giây")
        assertTrue(tab.network.visitedPaths().all { it == path }, "Bước 3: tab mới không đi qua danh sách AI Events hay trang khác")
        val copied = detail.details()
        assertEquals(original, copied, "Bước 3: mức, trạng thái, camera và giờ phát hiện của hai tab giống nhau")
        assertActive(4, EVENTS_MENU)

        openRoute(5, EVENTS_MENU, EVENTS_TITLE) { detail.back() }

        val token = storedToken(6)
        val result = EventApiClient(token).use { it.list(EVENT_LIMIT) }
        assertEquals(200, result.status, "Bước 6: GET /api/events?limit=50 trả HTTP 200")
        val item = NavEventSpec.find(result, detection)
        assertNotNull(item, "Bước 6: items chứa đúng event Link 1 và các trường cần đối chiếu")
        assertAll(
            { assertEquals(id, item.id, "Bước 6: id trong API trùng id trên URL") },
            { assertEquals(original.severity, item.severity, "Bước 6: mức trong API trùng trang chi tiết") },
            { assertEquals(original.status, item.status, "Bước 6: trạng thái trong API trùng trang chi tiết") },
        )
    }

    @Test
    @Tag("TCNAV_004")
    @Tag("HappyCase")
    @UiLanguage("")
    @DisplayName("TCNAV_004 Chặn Camera Management khi chưa đăng nhập và quay lại sau khi Farm Manager đăng nhập")
    fun TCNAV_004() {
        val account = credentialsOf(Role.FARM_MANAGER)
        openLoginRedirect(1, pathOf(CAMERAS_MENU))
        assertFalse(cameraManagement.isCameraTableVisible() || layout.isHeadingVisible(CAMERAS_MENU),
            "Bước 1: danh sách camera không hiển thị")

        val blocked = CameraApiClient(null).use { it.list() }
        assertAll(
            { assertEquals(401, blocked.status, "Bước 2: GET /api/cameras?limit=500 không có token trả HTTP 401") },
            { assertTrue(ResponseSpec.items(blocked.json).isEmpty(), "Bước 2: body không chứa danh sách camera") },
        )

        loginPage.fillUsername(account.username)
        loginPage.fillPassword(account.password)
        assertAll(
            { assertTrue(loginPage.usernameValue() == account.username, "Bước 3: Username hiện đúng email") },
            { assertTrue(loginPage.passwordLength() > 0 && loginPage.fields().last().type == "password",
                "Bước 3: ô mật khẩu có dữ liệu được che") },
        )

        assertAll(
            {
                submitLoginTo(4, CameraManagementPage.PATH) {
                    layout.isHeadingVisible(CAMERAS_MENU) && cameraManagement.isCameraTableVisible()
                }
                assertAll(
                    { assertActive(4, CAMERAS_MENU) },
                    { assertFalse(cameraManagement.hasErrorMessage(), "Bước 4: Camera Management không hiện thông báo lỗi") },
                )
            },
            { checkApiLogin(5, account) },
        )
    }

    @Test
    @Tag("TCNAV_005")
    @Tag("EdgeCase")
    @UiLanguage("")
    @DisplayName("TCNAV_005 Quay lại chi tiết sự kiện và FaceID Access Control sau đăng nhập")
    fun TCNAV_005() {
        val account = credentialsOf(Role.SYSTEM_ADMIN)
        val detection = "TCNAV deep seed $runId"
        publishSeed(detection)
        val seed = seededEvent(detection)
        val detailPath = "${EventsPage.PATH}/${seed.id}"

        openLoginRedirect(1, detailPath)
        assertFalse(detail.isEventHeadingVisible(),
            "Bước 1: thông tin sự kiện không hiển thị")
        val blocked = EventApiClient(null).use { it.list(EVENT_LIMIT) }
        assertAll(
            { assertEquals(401, blocked.status, "Bước 2: GET /api/events?limit=50 không có token trả HTTP 401") },
            { assertTrue(ResponseSpec.items(blocked.json).isEmpty(), "Bước 2: body không chứa danh sách sự kiện") },
        )

        loginTo(3, account, detailPath) { detail.isEventHeadingVisible() && detail.isInformationVisible(vietnamese = false) }
        assertEquals(seed.id, detail.idFromPath(), "Bước 3: ID trên trang chi tiết khớp event Seed tìm theo mô tả")
        assertActive(3, EVENTS_MENU)
        logoutToLogin(4)

        openLoginRedirect(5, pathOf(FACEID_MENU))
        assertFalse(layout.isHeadingVisible(FACEID_MENU), "Bước 5: trang FaceID Access Control không hiển thị")
        loginTo(6, account, pathOf(FACEID_MENU)) { layout.isHeadingVisible(FACEID_MENU) }
        assertActive(6, FACEID_MENU)
    }

    @Test
    @Tag("TCNAV_006")
    @Tag("RecoveryCase")
    @Tag("slow")
    @DisplayName("TCNAV_006 Phiên hết hạn khi ở User Management và đăng nhập lại vào đúng trang đang mở")
    fun TCNAV_006() {
        val ttl = requireConfig("SF_SESSION_TTL_MINUTES").toIntOrNull()?.takeIf { it > 0 }
            ?: abort("Blocked: SF_SESSION_TTL_MINUTES phải là số phút dương do dev cung cấp")
        val sessionWait = Duration.ofMinutes(ttl.toLong() + 1)
        val account = credentialsOf(Role.FARM_MANAGER)

        loginAs(Role.FARM_MANAGER)
        val loginTime = System.nanoTime()
        val oldToken = storedToken(1)
        openRoute(2, USERS_MENU) { navBar.clickMenu(USERS_MENU) }
        val userPath = pathOf(USERS_MENU)
        clearNetwork()
        val deadline = loginTime + sessionWait.toNanos()
        assertTrue(layout.waitUntil(sessionWait.plusSeconds(1).toMillis()) {
            System.nanoTime() >= deadline || layout.currentPath() != userPath || !layout.isHeadingVisible(USERS_MENU)
        }, "Bước 2: chờ đến thời điểm T + 1 phút")
        assertTrue(System.nanoTime() >= deadline && layout.currentPath() == userPath &&
            layout.isHeadingVisible(USERS_MENU) && LoginPage.PATH !in visitedPaths(),
            "Bước 2: User Management vẫn hiện suốt thời gian chờ")

        val reloadStarted = System.nanoTime()
        layout.reload()
        assertLoginVisible(3, reloadStarted)
        assertFalse(layout.isHeadingVisible(USERS_MENU), "Bước 3: danh sách người dùng không hiển thị")
        val oldSession = EventApiClient(oldToken).use { it.unreadCount() }
        assertEquals(401, oldSession.status, "Bước 4: GET /api/events/unread-count với token cũ trả HTTP 401")

        loginTo(5, account, userPath) { layout.isHeadingVisible(USERS_MENU) }
        assertFalse(DASHBOARD_PATH in visitedPaths(), "Bước 5: đăng nhập lại không về Dashboard")
        val fresh = checkApiLogin(6, account)
        assertTrue(fresh != oldToken, "Bước 6: token mới khác token phiên đã hết hạn")
    }

    @Test
    @Tag("TCNAV_007")
    @Tag("NegativeCase")
    @DisplayName("TCNAV_007 Đường dẫn sai hiện trang 404 tiếng Anh và nút về Dashboard")
    fun TCNAV_007() {
        loginAs()
        clearNetwork()
        assertTrue(apiCalls().isEmpty(), "Bước 1: bộ ghi Fetch/XHR trống trước khi mở đường dẫn sai")

        layout.navigate(UNKNOWN_PATH)
        assertNotFound(2, UNKNOWN_PATH)
        assertAll(
            { assertFalse(notFound.hasTechnicalError(), "Bước 2: không hiển thị lỗi kỹ thuật hay stack trace") },
            { assertTrue(notFound.hasEnglishMessage(), "Bước 3: thông báo không tìm thấy trang bằng tiếng Anh") },
            { assertTrue(notFound.isDashboardControlInViewport(), "Bước 3: nút hoặc link về Dashboard hiện trong viewport") },
            { assertTrue(apiCalls().none { it.status == 404 || it.status in 500..599 },
                "Bước 4: không có API 404 hoặc 5xx do mở đường dẫn sai") },
            { assertEquals(UNKNOWN_PATH, layout.currentPath(), "Bước 5: thanh địa chỉ giữ nguyên /abc") },
            { assertTrue(pageErrors().isEmpty(), "Bước 5: Console không có lỗi JavaScript chưa xử lý") },
        )

        openRoute(6, DASHBOARD_MENU, DASHBOARD_TITLE) { notFound.backToDashboard() }
        assertTrue(loginPage.hasNonBlankStoredToken(), "Bước 6: Dashboard mở trong phiên đã đăng nhập")
        assertActive(6, DASHBOARD_MENU)
    }

    @Test
    @Tag("TCNAV_008")
    @Tag("EdgeCase")
    @DisplayName("TCNAV_008 Trang 404 qua F5 và trước, sau đăng nhập")
    fun TCNAV_008() {
        val account = credentialsOf(Role.SYSTEM_ADMIN)
        loginPage.open()
        assertLoginToDashboard(1, account)

        layout.navigate(UNKNOWN_NESTED_PATH)
        assertNotFoundWithBack(2, UNKNOWN_NESTED_PATH)
        layout.reload()
        assertNotFoundPage(3, UNKNOWN_NESTED_PATH)
        layout.navigate(UNKNOWN_EVENTS_PATH)
        assertNotFoundPage(4, UNKNOWN_EVENTS_PATH)
        assertFalse(layout.isHeadingVisible(EVENTS_TITLE), "Bước 4: không mở nhầm AI Events")

        openRoute(5, DASHBOARD_MENU, DASHBOARD_TITLE) { notFound.backToDashboard() }
        logoutToLogin(6)
        assertFalse(loginPage.hasNonBlankStoredToken(), "Bước 7: cpf_token vắng mặt hoặc rỗng")

        val denied = EventApiClient(null).use { it.unreadCount() }
        assertAll(
            { assertEquals(401, denied.status, "Bước 8: GET /api/events/unread-count không có token trả HTTP 401") },
            { assertFalse(ResponseSpec.hasKeyMatching(denied.json, UNREAD_COUNT_KEY), "Bước 8: body không tiết lộ số chưa đọc") },
        )

        openLoginRedirect(9, UNKNOWN_VI_PATH)
        assertFalse(notFound.hasNotFoundHeading(), "Bước 9: khi chưa đăng nhập chỉ hiển thị trang đăng nhập")
        assertLoginToDashboard(10, account, UNKNOWN_VI_PATH)

        layout.navigate(UNKNOWN_VI_PATH)
        assertNotFoundWithBack(11, UNKNOWN_VI_PATH)
        openRoute(12, DASHBOARD_MENU, DASHBOARD_TITLE) { notFound.backToDashboard() }
    }

    private fun pathOf(menu: String): String = NavBarPage.KNOWN_PATHS.getValue(menu)

    private fun openRoute(step: Int, menu: String, title: String = menu, action: () -> Unit) =
        openPath(step, pathOf(menu), { layout.isHeadingVisible(title) }, action)

    private fun openPath(step: Int, expectedPath: String, ready: () -> Boolean, action: () -> Unit) {
        val started = System.nanoTime()
        action()
        assertTrue(waitFrom(started) { layout.currentPath() == expectedPath && ready() }) {
            "Bước $step: không mở đúng nội dung tại $expectedPath trong tối đa 10 giây (path hiện tại: ${layout.currentPath()})"
        }
    }

    private fun waitFrom(started: Long, ready: () -> Boolean): Boolean {
        val timeLeft = ROUTE_TIMEOUT_MS - NANOSECONDS.toMillis(System.nanoTime() - started)
        return timeLeft > 0 && layout.waitUntil(timeLeft, ready)
    }

    private fun assertActive(step: Int, menu: String) {
        assertTrue(navBar.waitForMenuColorsToSettle(2_000), "Bước $step: nền mục sidebar không ổn định")
        assertTrue(navBar.menuBackground(menu).isBlue, "Bước $step: mục $menu có nền xanh")
    }

    private fun openEventDetail(step: Int, code: String, action: () -> Unit): String {
        val started = System.nanoTime()
        action()
        assertTrue(waitFrom(started) { detail.idFromPath() != null && detail.isEventHeadingVisible(code) },
            "Bước $step: chi tiết đúng mã sự kiện mở tại /events/<id> trong tối đa 10 giây")
        val id = detail.idFromPath()
        assertNotNull(id, "Bước $step: địa chỉ có ID sự kiện")
        return id
    }

    private fun readDetails(step: Int): EventDetailPage.Details {
        assertTrue(detail.waitUntil(ROUTE_TIMEOUT_MS) { detail.details() != null },
            "Bước $step: thông tin chi tiết sự kiện tải xong")
        val fields = detail.details()
        assertNotNull(fields, "Bước $step: có mức, trạng thái, camera và thời điểm phát hiện")
        return fields
    }

    private fun assertApiGetAndNoLogin(step: Int, path: String, network: NetworkRecorder) {
        val successful = layout.waitUntil(ROUTE_TIMEOUT_MS) {
            network.apiCalls().any { it.method == "GET" && it.path == path && it.status == 200 }
        }
        assertAll(
            { assertTrue(successful, "Bước $step: Network ghi GET $path trả HTTP 200") },
            { assertFalse(network.startedRequests().any { it.method == "POST" && it.path == LoginPage.LOGIN_API },
                "Bước $step: Network không có POST /api/auth/login") },
        )
    }

    private fun openLoginRedirect(step: Int, path: String) {
        val started = System.nanoTime()
        layout.navigate(path)
        assertLoginVisible(step, started)
    }

    private fun assertLoginVisible(step: Int, started: Long) {
        assertTrue(waitFrom(started) { loginPage.currentPath() == LoginPage.PATH && loginPage.isFormVisible() },
            "Bước $step: form đăng nhập xuất hiện tại /login trong tối đa 10 giây")
        assertFalse(navBar.isSidebarShown(), "Bước $step: khung trang dành cho phiên đăng nhập không xuất hiện")
    }

    private fun logoutToLogin(step: Int) {
        val started = System.nanoTime()
        navBar.logout()
        assertLoginVisible(step, started)
    }

    private fun assertLoginToDashboard(step: Int, account: Credentials, vararg excludedPaths: String) {
        loginTo(step, account, DASHBOARD_PATH) { layout.isHeadingVisible(DASHBOARD_TITLE) }
        assertTrue(visitedPaths().none { it in excludedPaths }, "Bước $step: đăng nhập không quay lại đường dẫn đã chặn")
    }

    private fun loginTo(step: Int, account: Credentials, path: String, ready: () -> Boolean) {
        loginPage.fillUsername(account.username)
        loginPage.fillPassword(account.password)
        submitLoginTo(step, path, ready)
    }

    private fun submitLoginTo(step: Int, path: String, ready: () -> Boolean) {
        clearNetwork()
        openPath(step, path, ready) { loginPage.submitByClick() }
    }

    private fun storedToken(step: Int): String {
        val token = loginPage.localStorageItem(TOKEN_KEY)?.takeIf { it.isNotBlank() }
        assertNotNull(token, "Bước $step: lấy được cpf_token của phiên đăng nhập")
        return token
    }

    private fun checkApiLogin(step: Int, account: Credentials): String {
        val result = AuthApiClient().use { it.login(account) }
        assertEquals(200, result.status, "Bước $step: POST /api/auth/login trả HTTP 200")
        val token = LoginResponseSpec.tokenField(result)
        assertNotNull(token, "Bước $step: body có token khác rỗng")
        return token.value
    }

    private fun assertNotFound(step: Int, path: String) {
        assertTrue(notFound.waitUntil(ROUTE_TIMEOUT_MS) { notFound.hasNotFoundHeading() },
            "Bước $step: trang hiển thị thông báo 404 hoặc không tìm thấy")
        assertEquals(path, layout.currentPath(), "Bước $step: giữ đường dẫn sai, không tự chuyển trang")
    }

    private fun assertNotFoundPage(step: Int, path: String) {
        assertNotFound(step, path)
        assertFalse(notFound.hasTechnicalError(), "Bước $step: trang 404 không hiển thị lỗi kỹ thuật")
    }

    private fun assertNotFoundWithBack(step: Int, path: String) {
        assertNotFound(step, path)
        assertAll(
            { assertFalse(notFound.hasTechnicalError(), "Bước $step: trang 404 không hiển thị lỗi kỹ thuật") },
            { assertTrue(notFound.isDashboardControlInViewport(), "Bước $step: khối 404 có điều khiển về Dashboard") },
        )
    }

    private fun publishSeed(detection: String, at: String = TestDataFactory.nowVnIso()) {
        val payload = TestDataFactory.eventPayload(detectedObject = detection, ts = at)
        assumeTrue(publishEvent(payload), "Blocked: broker chưa xác nhận publish event Seed")
    }

    private fun waitForSeedVisible(detection: String) {
        assumeTrue(events.waitUntil(SEED_TIMEOUT_MS) { events.hasDetection(detection) },
            "Blocked: event Seed chưa xuất hiện trong bảng AI Events")
    }

    private fun seededEvent(detection: String): NavEventSpec.Event {
        var seed: NavEventSpec.Event? = null
        EventApiClient(tokenOf()).use { api ->
            assumeTrue(layout.waitUntil(SEED_TIMEOUT_MS) {
                val response = api.list(EVENT_LIMIT)
                assertEquals(200, response.status, "Pre-condition: GET /api/events?limit=50 để lấy event Seed")
                seed = NavEventSpec.find(response, detection)
                seed != null
            }, "Blocked: API chưa trả event Seed")
        }
        val result = seed
        assertNotNull(result, "Pre-condition: lấy được ID của event Seed")
        return result
    }

    companion object {
        private const val ROUTE_TIMEOUT_MS = 10_000L
        private const val SEED_TIMEOUT_MS = 15_000L
        private const val EVENT_LIMIT = 50
        private const val TOKEN_KEY = "cpf_token"
        private const val EVENTS_API = "/api/events"
        private const val DASHBOARD_PATH = "/"
        private const val DASHBOARD_MENU = "Dashboard"
        private const val DASHBOARD_TITLE = "Critical Events — Live"
        private const val EVENTS_MENU = "AI Events"
        private const val EVENTS_TITLE = "AI Event Inbox"
        private const val WALL_MENU = "Camera Wall"
        private const val CAMERAS_MENU = "Camera Management"
        private const val USERS_MENU = "User Management"
        private const val FACEID_MENU = "FaceID Access Control"
        private const val UNKNOWN_PATH = "/abc"
        private const val UNKNOWN_NESTED_PATH = "/abc/def/123"
        private const val UNKNOWN_EVENTS_PATH = "/events-old"
        private const val UNKNOWN_VI_PATH = "/khong-co-trang"
        private val UNREAD_COUNT_KEY = Regex("^(?:unread_?count|count)$", RegexOption.IGNORE_CASE)
    }
}
