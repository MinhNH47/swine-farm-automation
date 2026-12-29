package com.nextrobotics.swinefarm.tests.support

import com.microsoft.playwright.Page
import com.nextrobotics.swinefarm.api.client.AuthApiClient
import com.nextrobotics.swinefarm.api.client.MqttEventPublisher
import com.nextrobotics.swinefarm.api.client.UserApiClient
import com.nextrobotics.swinefarm.api.spec.UserListSpec
import com.nextrobotics.swinefarm.core.base.BaseTest
import com.nextrobotics.swinefarm.core.base.BasePage
import java.nio.file.Path
import java.time.Duration
import java.time.Instant
import java.util.concurrent.TimeUnit
import com.nextrobotics.swinefarm.core.config.Credentials
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.core.driver.DriverManager
import com.nextrobotics.swinefarm.core.utils.CssColor
import com.nextrobotics.swinefarm.core.utils.RunId
import com.nextrobotics.swinefarm.data.model.EventPayload
import com.nextrobotics.swinefarm.pages.camera.CameraWallPage
import com.nextrobotics.swinefarm.pages.common.LoginPage
import com.nextrobotics.swinefarm.pages.common.NavBarPage
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assumptions
import org.junit.jupiter.api.assertNotNull

/**
 * Lớp cha của mọi test class: page object dùng chung, đăng nhập, gửi event MQTT, gọi API chuẩn bị.
 * Page object riêng của module khai báo trong class test của module đó.
 */
abstract class AppTest : BaseTest() {

    protected val loginPage = LoginPage()
    protected val navBar = NavBarPage()

    /** Mã chạy `yyyyMMddHHmmss`, gắn vào dữ liệu test (ví dụ `detectedObject`). */
    protected val runId: String get() = RunId.value

    private val tokens = mutableMapOf<Role, String>()

    /** Tài khoản của [role]; thiếu biến trong `.env` thì bỏ qua test và nêu tên biến. */
    protected fun credentialsOf(role: Role): Credentials {
        Assumptions.assumeTrue(EnvConfig.hasCredentials(role)) {
            "Bỏ qua: thiếu ${role.userKey} hoặc ${role.passKey} (xem .env.example)"
        }
        return EnvConfig.credentials(role)
    }

    /** Sau khi đã đăng nhập bằng System Admin trên desktop EN. */
    protected fun assertAdminMenu(step: Int) {
        assertTrue(navBar.waitUntil { NavBarPage.USER_MANAGEMENT_EN in navBar.menuNames() },
            "Bước $step: chưa tải quyền System Admin")
        val names = navBar.menuNames()
        assertEquals(NavBarPage.ADMIN_MENU_COUNT, names.size, "Bước $step: số mục sidebar System Admin")
        assertEquals(NavBarPage.MENU_EN, names, "Bước $step: 7 mục chính và 5 ứng dụng theo thứ tự")
    }

    /** Mở `/login`, đăng nhập bằng [role] và chờ rời khỏi `/login`. */
    protected fun loginAs(role: Role = Role.SYSTEM_ADMIN, waitForSidebar: Boolean = true) {
        val credentials = credentialsOf(role)
        loginPage.open()
        assertTrue(loginPage.loginAndWait(credentials)) { "Đăng nhập bằng ${role.name} không rời khỏi /login" }
        if (waitForSidebar) assertTrue(navBar.waitForSidebar()) { "Sidebar không hiện sau khi đăng nhập bằng ${role.name}" }
    }

    /**
     * Tab của tài khoản thứ 2 (context riêng) đã đăng nhập bằng [role].
     * Truyền tab này vào constructor page object: `NavBarPage(tab)`.
     */
    protected fun newSecondSession(role: Role): Page {
        val credentials = credentialsOf(role)
        val tab = DriverManager.newSecondSession()
        val login = LoginPage(tab).open()
        assertTrue(login.loginAndWait(credentials)) { "Đăng nhập phiên thứ 2 bằng ${role.name} không rời khỏi /login" }
        return tab
    }

    /**
     * Gửi event qua MQTT; trả true khi broker nhận. Thiếu `SF_MQTT_HOST` hoặc `SF_CAMERA_ID` thì bỏ qua test.
     * Test tự khẳng định kết quả theo Expected của bước gửi.
     */
    protected fun publishEvent(payload: EventPayload): Boolean {
        requireConfig("SF_MQTT_HOST")
        requireConfig("SF_CAMERA_ID", payload.cameraId)
        return MqttEventPublisher.fromEnv().use { it.publish(payload) }
    }

    /** Origin cố định cho request đăng nhập và đọc tài khoản; khác null thì không theo redirect sang máy khác. */
    protected open val apiOrigin: String? get() = null

    /** Bearer token của [role] qua API đăng nhập; lưu lại trong phạm vi 1 test. */
    protected fun tokenOf(role: Role = Role.SYSTEM_ADMIN): String =
        tokens.getOrPut(role) {
            val credentials = credentialsOf(role)
            val token = AuthApiClient(apiOrigin).use {
                if (role == Role.SYSTEM_ADMIN) it.systemAdminToken(credentials) else it.token(credentials)
            }
            assertNotNull(token, "Không lấy được token cho ${role.name}")
            token
        }

    /** Danh sách tài khoản qua `GET /api/users` bằng [token] (mặc định token System Admin). */
    protected fun userDirectory(token: String = tokenOf()): UserListSpec.Directory {
        val response = UserApiClient(token, apiOrigin).use { it.list() }
        assertEquals(200, response.status, "GET /api/users")
        val directory = UserListSpec.directory(response)
        assertNotNull(directory, "Chưa nhận diện được schema GET /api/users")
        return directory
    }

    protected fun qaOrigin(): String {
        val configured = requireConfig("SF_CAM_QA_ORIGIN").trimEnd('/')
        val uri = runCatching { java.net.URI(configured) }.getOrNull()
        if (uri == null || uri.scheme !in setOf("http", "https") || uri.host == null || uri.rawUserInfo != null ||
            uri.path.isNotEmpty() || uri.rawQuery != null || uri.rawFragment != null || configured != EnvConfig.baseUrl.trimEnd('/')) {
            Assumptions.abort<Nothing>("Blocked: SF_CAM_QA_ORIGIN phải là origin QA đã xác nhận và trùng SF_URL")
        }
        return configured
    }

    /** Token `cpf_token` của phiên đang mở ở tab của [login]. */
    protected fun browserToken(login: LoginPage): String {
        val token = login.storedSessionToken()
        assertNotNull(token, "Bước 1: thiếu cpf_token của phiên UI")
        return token
    }

    /** Chờ [condition] trong [limitMs] tính từ [started] (System.nanoTime), không tính lại từ lúc gọi. */
    protected fun observeWithin(view: BasePage, started: Long, limitMs: Long, condition: () -> Boolean): Boolean {
        val deadline = started + TimeUnit.MILLISECONDS.toNanos(limitMs)
        val remaining = TimeUnit.NANOSECONDS.toMillis(deadline - System.nanoTime())
        return remaining > 0 && view.waitUntil(remaining) { condition() && System.nanoTime() <= deadline }
    }

    internal fun watchWall(targets: List<Pair<String, String>>, step: Int): WallRecovery {
        if (targets.distinct().size != targets.size) blockedAt(step, "trùng tên và khu vực camera trên Camera Wall")
        val wall = CameraWallPage(openNewTab())
        return try {
            wall.navigate(CameraWallPage.PATH)
            WallRecovery(wall, targets.toSet()).also { it.requireLive(step) }
        } finally {
            switchToTab(0)
        }
    }

    /** TCWALL_014 và TCCAM_015 dùng cùng mốc đo. Kỹ thuật viên thao tác dây mạng. */
    protected fun verifyCameraRecovery(
        view: BasePage,
        apiMatches: (Boolean) -> Boolean,
        uiMatches: (Boolean) -> Boolean,
        apiPollMs: Long = 0,
        checkpointDetails: List<String> = emptyList(),
    ) {
        val checkpoints = InstallationCheckpoints(Path.of(requireConfig("SF_CAMERA_CHECKPOINTS")), testId)
        val document = view.documentIdentity()
        fun transition(online: Boolean) {
            val step = if (online) 5 else 2
            val request = checkpoints.request(if (online) "camera-reconnected" else "camera-disconnected", checkpointDetails)
            log.info("Bước {}: chờ xác nhận thao tác {}", step, request.label)
            val confirmed = checkpoints.await(request)
                ?: Assumptions.abort<Instant>("Blocked: chưa có xác nhận thao tác bước $step")
            val deadline = confirmed.plusSeconds(if (online) 60 else 30)
            val budget = Duration.between(Instant.now(), deadline).toMillis()
            var nextPoll = System.nanoTime()
            assertTrue(budget > 0 && view.waitUntil(budget) {
                if (System.nanoTime() < nextPoll) return@waitUntil false
                nextPoll = System.nanoTime() + apiPollMs * 1_000_000
                apiMatches(online)
            } && !Instant.now().isAfter(deadline),
                "Bước ${step + 1}: quá hạn đổi trạng thái camera trên API")
            val observedAt = System.nanoTime()
            assertTrue(view.waitUntil(5_000) { uiMatches(online) } && System.nanoTime() - observedAt <= 5_000_000_000L,
                "Bước ${step + 2}: UI chưa đồng bộ trong 5 giây từ khi API đổi")
            assertEquals(document, view.documentIdentity(), "Bước ${step + 2}: trang không tải lại")
        }
        AutoCloseable { transition(true) }.use { transition(false) }
    }

    /** Màu [actual] khớp mã [expectedHex] của TC (sai số ±2 mỗi kênh, PB-001). */
    protected fun assertColor(expectedHex: String, actual: CssColor.Rgba?, what: String) {
        assertTrue(actual != null && actual.matches(expectedHex)) { "$what: $actual, cần $expectedHex" }
    }
}
