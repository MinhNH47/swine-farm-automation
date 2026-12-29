package com.nextrobotics.swinefarm.tests.installation

import com.nextrobotics.swinefarm.api.client.AuthApiClient
import com.nextrobotics.swinefarm.api.client.CameraApiClient
import com.nextrobotics.swinefarm.api.spec.CameraListSpec
import com.nextrobotics.swinefarm.api.spec.LoginResponseSpec
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.base.ServerCheck
import com.nextrobotics.swinefarm.core.config.Credentials
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.pages.camera.CameraWallPage
import com.nextrobotics.swinefarm.pages.common.DashboardPage
import com.nextrobotics.swinefarm.pages.common.InstallationPage
import com.nextrobotics.swinefarm.pages.common.LayoutPage
import com.nextrobotics.swinefarm.pages.common.LoginPage
import com.nextrobotics.swinefarm.pages.common.NavBarPage
import com.nextrobotics.swinefarm.tests.support.AppTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assumptions.abort
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.assertNotNull
import java.net.URI
import java.time.Instant
import java.time.ZoneId

@Tag("TCINS")
abstract class InstallationTest : AppTest() {
    override val serverUrl: String? = null
    override val captureSessionArtifacts = false

    protected enum class Site {
        TEST, TC1, TC2;
        fun key(suffix: String) = "SF_TCINS_${name}_$suffix"
    }

    protected class FarmSession(val site: Site, val origin: URI, val browser: InstallationPage, val credentials: Credentials) {
        val login = browser.onSameTab(::LoginPage)
        val menu = browser.onSameTab(::NavBarPage)
        val layout = browser.onSameTab(::LayoutPage)
    }

    protected data class CameraTile(val name: String, val zone: String)

    protected fun site(): Site = EnvConfig.optional("SF_TCINS_SITE")?.let { value ->
        Site.entries.firstOrNull { it.name.equals(value, true) }
            ?: error("SF_TCINS_SITE phải là TEST, TC1 hoặc TC2")
    } ?: Site.TEST

    protected fun farm(step: Int): Site = site().takeUnless { it == Site.TEST }
        ?: blocked(step, "chọn TC1 hoặc TC2 và kết nối mạng trại")

    protected fun requireValue(key: String, step: Int): String =
        EnvConfig.optional(key) ?: blocked(step, "thiếu $key")

    protected fun blocked(step: Int, detail: String): Nothing =
        abort<Nothing>("Blocked · Bước $step: $detail")

    protected fun origin(site: Site, step: Int): URI {
        val key = if (site == Site.TEST) "SF_URL" else site.key("URL")
        val origin = parseOrigin(requireValue(key, step), key)
        if (site != Site.TEST && origin.scheme != "https") error("$key cần là HTTPS")
        if (EnvConfig.ignoreHttpsErrors) blocked(step, "đặt SF_IGNORE_HTTPS_ERRORS=false để kiểm đúng chứng chỉ")
        if (EnvConfig.browserChannel != "chrome") blocked(step, "cần SF_BROWSER_CHANNEL=chrome")
        ServerCheck.verify(testId, origin.toString())
        return origin
    }

    protected fun parseOrigin(value: String, key: String): URI {
        val url = runCatching { URI(value.trimEnd('/')) }.getOrNull()
        check(url?.host != null && url.scheme in setOf("http", "https") && url.rawUserInfo == null &&
            url.rawPath.isNullOrEmpty() && url.rawQuery == null && url.rawFragment == null) { "$key cần là origin web" }
        return url
    }

    protected fun session(site: Site, step: Int, isolated: Boolean = false): FarmSession {
        val origin = origin(site, step)
        val credentials = if (site == Site.TEST) {
            val admin = Role.SYSTEM_ADMIN
            if (!EnvConfig.hasCredentials(admin)) blocked(step, "thiếu ${admin.userKey} hoặc ${admin.passKey}")
            EnvConfig.credentials(admin)
        } else {
            Credentials(requireValue(site.key("ADMIN_USER"), step), requireValue(site.key("ADMIN_PASS"), step))
        }
        val browser = if (isolated) InstallationPage(openIsolatedTab()) else InstallationPage()
        return FarmSession(site, origin, browser, credentials)
    }

    protected fun assertLoginForm(form: LoginPage, step: Int, timeoutMs: Long = TEN_SECONDS) {
        assertTrue(form.waitForForm(timeoutMs)) { "Bước $step: form đăng nhập không mở" }
        assertTrue(form.logoVisible() && form.headingText() == NavBarPage.PRODUCT_NAME &&
            form.fields().map { it.label } == LOGIN_LABELS && form.submitText() == SIGN_IN) {
            "Bước $step: thiếu logo, tên ứng dụng hoặc điều khiển đăng nhập EN"
        }
    }

    protected fun openLogin(s: FarmSession, step: Int, path: String = LoginPage.PATH) {
        ServerCheck.verify(testId, s.origin.toString()) // từ đây kiểm lại kết nối theo trại đang mở
        val started = System.nanoTime()
        val response = s.browser.open(s.origin.resolve(path))
        requireNetworkResponse(response, step)
        assertLoginForm(s.login, step, remaining(started))
        assertTrue(s.browser.at(s.origin, LoginPage.PATH) || s.browser.at(s.origin, path)) {
            "Bước $step: trình duyệt không ở trang login của môi trường"
        }
        assertTrue(remaining(started) > 1) { "Bước $step: login tải quá 10 giây" }
    }

    protected fun assertDocument(response: InstallationPage.Document, step: Int) {
        assertEquals(200, response.status, "Bước $step: document Chrome (lỗi ${response.error ?: "không có"})")
    }

    protected fun login(s: FarmSession, openStep: Int, submitStep: Int, path: String = LoginPage.PATH) {
        openLogin(s, openStep, path)
        submitToHome(s, submitStep)
    }

    protected fun submitToHome(s: FarmSession, step: Int): Long {
        val started = System.nanoTime()
        s.login.fillUsername(s.credentials.username)
        s.login.fillPassword(s.credentials.password)
        s.login.submitByClick()
        assertHome(s, step, started)
        return started
    }

    protected fun assertHome(s: FarmSession, step: Int, started: Long) {
        assertTrue(s.browser.waitForPath(DashboardPage.PATH, remaining(started)) &&
            s.browser.at(s.origin, DashboardPage.PATH)) { "Bước $step: origin hoặc path Dashboard sai" }
        assertTrue(s.layout.waitForBell(remaining(started)) && !s.login.isFormVisible() &&
            s.menu.waitForSidebar(remaining(started)) && remaining(started) > 1) {
            "Bước $step: sidebar/chuông chưa xuất hiện hoặc form đăng nhập còn hiển thị"
        }
    }

    protected fun apiLogin(s: FarmSession, step: Int): ApiResult =
        AuthApiClient(s.origin.toString()).use { it.loginSystemAdmin(s.credentials) }.also {
            assertEquals(200, it.status, "Bước $step: đăng nhập System Admin qua API")
        }

    protected fun responseToken(response: ApiResult, step: Int): String {
        val token = LoginResponseSpec.tokenField(response)
        assertNotNull(token, "Bước $step: API thiếu token")
        return token.value
    }

    protected fun cameraApi(s: FarmSession, token: String, step: Int,
                            strictItems: Boolean = false): List<CameraListSpec.ManagementCamera> {
        val response = CameraApiClient(token, s.origin.toString()).use { it.list(500) }
        assertEquals(200, response.status, "Bước $step: GET /api/cameras?limit=500")
        if (!strictItems) return CameraListSpec.managementCameras(response)
        val items = CameraListSpec.managementItems(response)
        assertNotNull(items, "Bước $step: thiếu items của GET /api/cameras")
        return items
    }

    protected fun onlineTiles(s: FarmSession, token: String, fixture: CameraTile, step: Int): Set<CameraTile> {
        val rows = cameraApi(s, token, step)
        val online = rows.filter {
            it.reportedStatus.equals("online", true) && (s.site == Site.TEST || !it.reportedEdge.isNullOrBlank())
        }
        val expected = online.mapNotNull { camera ->
            val name = camera.name ?: return@mapNotNull null
            val zone = camera.zone ?: return@mapNotNull null
            CameraTile(name, zone)
        }.toSet()
        if (fixture !in expected) blocked(step, "cần camera Online đúng tên/Zone, tại trại cần gán Edge")
        assertEquals(online.size, expected.size, "Bước $step: camera Online thiếu hoặc trùng định danh tile")
        return expected
    }

    protected fun dashboard(s: FarmSession, step: Int, started: Long, charts: Boolean = false) {
        val dashboard = s.browser.onSameTab(::DashboardPage)
        val loaded = s.browser.waitUntil(remaining(started)) {
            dashboard.metrics().all { value -> value?.any(Char::isDigit) == true } &&
                (!charts || dashboard.chartsReady())
        }
        assertTrue(loaded && s.browser.at(s.origin, DashboardPage.PATH) && !dashboard.hasLoadError() && remaining(started) > 1) {
            "Bước $step: Dashboard thiếu số liệu hoặc có lỗi"
        }
    }

    protected fun cameraWall(s: FarmSession, step: Int, expected: Set<CameraTile>? = null,
                             broken: Set<CameraTile> = emptySet(), knownOnline: CameraTile? = null,
                             onlineTiles: Set<CameraTile> = emptySet(), measureFromMenu: Boolean = true): CameraWallPage {
        val started = System.nanoTime()
        s.menu.clickMenu(NavBarPage.WALL_MENU_EN, 0, TEN_SECONDS)
        val wall = s.browser.onSameTab(::CameraWallPage)
        val firstPositions = mutableMapOf<CameraTile, Double>()
        val advancing = mutableMapOf<CameraTile, Long>()
        val ready = wall.waitUntil(if (measureFromMenu) remaining(started) else WALL_READY_MS) {
            val tiles = wall.tiles()
            val identities = tiles.map { CameraTile(it.name, it.location) }
            val active = expected?.minus(broken) ?: onlineTiles
            val hasFixture = knownOnline == null || knownOnline in active
            for (sample in tiles) {
                val position = sample.playbackPosition ?: continue
                val tile = CameraTile(sample.name, sample.location)
                val first = firstPositions.getOrPut(tile) { position }
                if (position > first) advancing.putIfAbsent(tile, System.nanoTime() - started)
            }
            val stillStreaming = tiles.filter { it.status == CameraWallPage.Status.STREAMING }
                .map { CameraTile(it.name, it.location) }.toSet()
            s.browser.at(s.origin, CameraWallPage.PATH) && wall.headingVisible() && hasFixture && (active.isNotEmpty() || !measureFromMenu) &&
                (expected == null || identities.size == expected.size && identities.toSet() == expected) &&
                stillStreaming.containsAll(active) && active.all { it in advancing && (!measureFromMenu || InstallationFixtures.onTime(advancing[it])) }
        }
        assertTrue(ready && (!measureFromMenu || remaining(started) > 1)) { "Bước $step: Camera Wall thiếu tile đúng danh sách hoặc chưa có video tiến thời gian" }
        return wall
    }

    protected fun remaining(startedNanos: Long): Long =
        (TEN_SECONDS - (System.nanoTime() - startedNanos) / 1_000_000).coerceAtLeast(1)

    protected fun requireNetworkResponse(document: InstallationPage.Document, step: Int) {
        if (document.error != null) ServerCheck.verifyCurrent()
        if (document.error in NETWORK_UNAVAILABLE) blocked(step, "không tới được môi trường (${document.error})")
        assertDocument(document, step)
    }

    companion object {
        private const val WALL_READY_MS = 60_000L
        const val TEN_SECONDS = 10_000L
        const val USERS_PATH = "/users"
        const val SYSTEM_ADMIN = "System Admin"
        val VN: ZoneId = ZoneId.of("Asia/Ho_Chi_Minh")
        val NETWORK_UNAVAILABLE = setOf(
            "ERR_INTERNET_DISCONNECTED", "ERR_NAME_NOT_RESOLVED", "ERR_CONNECTION_REFUSED",
            "ERR_CONNECTION_TIMED_OUT", "ERR_ADDRESS_UNREACHABLE", InstallationPage.TIMEOUT,
        )
        private val LOGIN_LABELS = listOf("Username", "Password")
        private const val SIGN_IN = "Sign In"
    }

    protected fun timestamp(instant: Instant = Instant.now()) = instant.atZone(VN).toOffsetDateTime().toString()
}
