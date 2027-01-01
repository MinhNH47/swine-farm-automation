package com.nextrobotics.swinefarm.tests.login

import com.nextrobotics.swinefarm.api.client.AuthApiClient
import com.nextrobotics.swinefarm.api.spec.LoginResponseSpec
import com.nextrobotics.swinefarm.core.base.UiLanguage
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.core.utils.NetworkRecorder
import com.nextrobotics.swinefarm.pages.camera.CameraManagementPage
import com.nextrobotics.swinefarm.pages.common.DashboardPage
import com.nextrobotics.swinefarm.pages.common.InstallationPage
import com.nextrobotics.swinefarm.pages.common.LayoutPage
import com.nextrobotics.swinefarm.pages.common.LoginPage
import com.nextrobotics.swinefarm.pages.common.NavBarPage
import com.nextrobotics.swinefarm.pages.events.EventsPage
import com.nextrobotics.swinefarm.pages.user.PermissionGroupsPage
import com.nextrobotics.swinefarm.pages.user.UserManagementPage
import com.nextrobotics.swinefarm.tests.support.BlockerTest
import com.nextrobotics.swinefarm.tests.support.HandoverEvidence
import com.nextrobotics.swinefarm.tests.support.InstallationCheckpoints
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import java.net.URI
import java.nio.file.Files
import java.nio.file.Path
import java.time.Duration
import java.time.Instant

@Tag("TCLOG")
@UiLanguage("")
class LoginMfaTest : BlockerTest() {
    override val captureSessionArtifacts = false
    private val layout = LayoutPage()
    private val events = EventsPage()
    private lateinit var challenge: String
    private lateinit var mfaPath: String

    override fun checkPreconditions() {
        if (testId == "TCLOG_030") return
        if (EnvConfig.headless) blocked(1, "cần trình duyệt hiển thị để người giữ tài khoản tự nhập mã")
        challenge = EnvConfig.optional(CHALLENGE) ?: blocked(1, "dev cung cấp $CHALLENGE")
        mfaPath = EnvConfig.optional(MFA_API) ?: blocked(1, "dev cung cấp $MFA_API")
        if (!MFA_PATH.matches(mfaPath) || mfaPath == LoginPage.LOGIN_API) blocked(1, "$MFA_API cần là path API xác nhận riêng")
    }

    @Test
    @Tag("TCLOG_027") @Tag("manual") @Tag("HappyCase")
    @DisplayName("TCLOG_027 System Admin cần hoàn tất MFA trước khi vào Dashboard và gọi API")
    fun TCLOG_027() = independently({
        openAnonymous()
        beginMfa(1)
        assertFalse(loginPage.hasStoredToken(), "Bước 2: Local Storage chưa có cpf_token")
        loginPage.navigate(EventsPage.PATH)
        assertTrue(loginPage.waitUntil(LIMIT) { loginPage.isFormVisible() || loginPage.feedbackVisible(challenge) },
            "Bước 3: /events yêu cầu đăng nhập hoặc nhập mã")
        assertFalse(events.isTableVisible() || navBar.isSidebarShown() || loginPage.didShowProtectedUi(), "Bước 3: không hiện dữ liệu bảo vệ")
        loginPage.open()
        beginMfa(4)
        validateMfa(4)
        assertEquals(ROLE_NAMES.first(), navBar.accountCard().role, "Bước 5: thẻ ghi System Admin")
    }, {
        val api = HandoverEvidence.open(testId)
        validateApiReceipt(api)
        api.no(6, "password.usableToken")
        api.yes(6, "password.challengeIssued")
        api.yes(7, "verify.sameChallenge", "verify.usableToken", "users.sameVerification", "users.nonempty")
        api.equal(7, "verify.status", HTTP_OK)
        api.equal(7, "users.status", HTTP_OK)
    })

    @Test
    @Tag("TCLOG_028") @Tag("manual") @Tag("NegativeCase")
    @DisplayName("TCLOG_028 MFA từ chối mã trống, sai hoặc hết hạn và chấp nhận mã hợp lệ")
    fun TCLOG_028() {
        val validity = EnvConfig.optional(VALIDITY)?.toLongOrNull()?.takeIf { it > 0 }
            ?: blocked(1, "dev cung cấp thời hạn hiệu lực $VALIDITY gồm cả dung sai")
        EnvConfig.optional(ATTEMPT_LIMIT)?.toIntOrNull()?.takeIf { it > 3 }
            ?: blocked(1, "dev xác nhận ngưỡng $ATTEMPT_LIMIT cho phép ít nhất ba lần thử riêng của ca")
        val required = requireConfig(REQUIRED)
        val incorrect = requireConfig(INCORRECT)
        val expired = requireConfig(EXPIRED)
        val confirm = requireConfig(MFA_CONFIRM)
        val markers = checkpointFolder()
        val checkpoints = InstallationCheckpoints(markers, testId)
        independently({
            openAnonymous()
            beginMfa(1)
            handoff(checkpoints, "mfa-empty", "Bấm xác nhận khi ô mã đang trống, ghi mốc sau thao tác.", 2)
            assertTrue(loginPage.feedbackVisible(required) || loginPage.mfaConfirmationDisabled(confirm), "Bước 2: mã trống bị từ chối")
            assertPending(2)

            rejected(checkpoints, "mfa-incorrect", "Nhập một mã sai do dev cấp trực tiếp vào trình duyệt.", 3, setOf(incorrect))
            val captured = handoff(checkpoints, "mfa-expiry-start", "Giữ riêng mã hiện còn hạn. Chỉ ghi thời điểm lấy mã.", 4)
            rejected(checkpoints, "mfa-expired", "Sau ít nhất $validity giây tính từ mốc trước, nhập đúng mã đã giữ riêng.", 4,
                setOf(incorrect, expired)) { requestAt ->
                assertTrue(Duration.between(captured, requestAt).seconds >= validity, "Bước 4: mã đã quá thời hạn kể cả dung sai")
            }
            assertFalse(loginPage.hasStoredToken(), "Bước 5: Local Storage không có cpf_token")
            if (!loginPage.feedbackVisible(challenge)) {
                loginPage.open()
                beginMfa(7)
            }
            validateMfa(7)
        }, {
            val api = HandoverEvidence.open(testId)
            validateApiReceipt(api)
            api.no(6, "password.usableToken", "verify.usableToken")
            api.yes(6, "password.challengeIssued", "verify.sameChallenge", "verify.invalidCode")
            api.check(6, "verify.status", api.number(6, "verify.status") in 400..499 && api.number(6, "verify.status") != 429L)
        })
    }

    @Test
    @Tag("TCLOG_029") @Tag("manual") @Tag("EdgeCase")
    @DisplayName("TCLOG_029 System Admin dùng MFA trong LAN khi trại mất Internet")
    fun TCLOG_029() {
        val public = URI(requireConfig(PUBLIC_SITE))
        require(public.scheme == "https" && public.host != null && public.userInfo == null && public.rawQuery == null && public.rawFragment == null) {
            "$PUBLIC_SITE cần địa chỉ HTTPS dùng kiểm kết nối Internet"
        }
        if (URI(EnvConfig.baseUrl).scheme != "https" || EnvConfig.ignoreHttpsErrors) blocked(1, "dùng URL HTTPS chính thức với chứng chỉ phát hành")
        val checkpoints = InstallationCheckpoints(checkpointFolder(), testId)
        val external = InstallationPage(openNewTab())
        assertTrue(external.open(public, documentOnly = true).status in 200..299,
            "Bước 1: máy kiểm truy cập được trang đối chứng trước khi ngắt Internet")
        var restored = false
        fun restore() {
            handoff(checkpoints, "internet-on", "IT mở lại đường Internet của LAN, ghi thời điểm hoàn tất.", 6)
            assertTrue(external.open(public, documentOnly = true).status in 200..299, "Bước 6: Internet truy cập lại được")
            restored = true
        }
        onTeardown("mở lại Internet của LAN") { if (!restored) restore() }
        handoff(checkpoints, "internet-off", "IT ngắt Internet và giữ LAN, ghi thời điểm hoàn tất.", 1)
        val disconnected = external.open(public, documentOnly = true)
        assertTrue(disconnected.status == null && disconnected.error != null, "Bước 1: trình duyệt báo không kết nối Internet")
        openAnonymous(2)
        beginMfa(3)
        val delivery = HandoverEvidence.open(testId)
        validateApiReceipt(delivery)
        delivery.no(3, "challenge.emailRequested", "challenge.smsRequested")
        validateMfa(4)
        delivery.no(4, "verify.emailSent", "verify.smsSent")
        navBar.clickMenu(CAMERA_MENU)
        val cameras = loginPage.onSameTab(::CameraManagementPage)
        assertTrue(cameras.waitUntil { cameras.isCameraTableVisible() && (cameras.total() ?: 0) > 0 }, "Bước 5: Camera Management có dữ liệu")
        navBar.clickMenu(NavBarPage.USER_MANAGEMENT_EN)
        val users = loginPage.onSameTab(::UserManagementPage)
        assertTrue(users.waitUntil { users.showsUserData() && users.rows().isNotEmpty() }, "Bước 5: User Management có dữ liệu")
        restore()
    }

    @Test
    @Tag("TCLOG_030") @Tag("SecurityPermissionCase")
    @DisplayName("TCLOG_030 Farm Manager, Pigpro và Operator đăng nhập chỉ bằng mật khẩu")
    fun TCLOG_030() {
        openAnonymous()
        val roles = Role.entries.drop(1)
        val credentials = roles.map(::credentialsOf)
        independently({
            roles.indices.forEach { index ->
                val step = index + 1
                if (index > 0) logout(step)
                loginPage.fillUsername(credentials[index].username)
                loginPage.fillPassword(credentials[index].password)
                val started = System.nanoTime()
                loginPage.submitByClick()
                assertTrue(observeWithin(loginPage, started, LIMIT, ::home), "Bước $step: vào Dashboard trực tiếp trong 10 giây")
                assertEquals(ROLE_NAMES[index + 1], navBar.accountCard().role, "Bước $step: đúng nhóm trên thẻ tài khoản")
            }
        }, {
            AuthApiClient().use { api ->
                for (credential in credentials) {
                    val response = api.login(credential)
                    if (response.status == LoginPage.TOO_MANY_REQUESTS) blocked(4, "API giới hạn lượt, chưa đánh giá được")
                    assertEquals(200, response.status, "Bước 4: POST đăng nhập trả 200")
                    val token = LoginResponseSpec.tokenField(response)
                    assertTrue(token?.value?.isNotBlank() == true && token.path in SESSION_TOKEN_FIELDS,
                        "Bước 4: phản hồi trả token phiên, không chỉ trả mã giao dịch xác thực")
                }
            }
        }, { if (navBar.isLogoutVisible()) logout(5) })
    }

    private fun validateApiReceipt(evidence: HandoverEvidence) {
        evidence.equal(1, "account.alias", requireConfig(MFA_ACCOUNT_ALIAS))
        val previous = evidence.moment(1, "observedAt")
        assertTrue(previous <= Instant.now(), "Bước 1: biên nhận MFA có thời điểm quan sát hợp lệ")
    }

    private fun openAnonymous(step: Int = 1) {
        loginPage.setViewport(1440, 900)
        loginPage.open()
        assertTrue(loginPage.waitForForm(LIMIT) && loginPage.selectedLanguage() == "EN", "Bước $step: mở form EN")
        assertFalse(loginPage.hasStoredToken() || loginPage.localStorageItem("cpf_lang") != null,
            "Bước $step: context mới không có token hoặc ngôn ngữ lưu trước lúc mở form EN")
        loginPage.watchProtectedUi()
    }

    private fun beginMfa(step: Int) {
        loginPage.activateTab()
        log.info("Bước {}: người giữ tài khoản tự đăng nhập đến màn nhập MFA. Chờ hướng dẫn tiếp theo trước khi nhập mã.", step)
        if (!loginPage.waitUntil(OPERATOR_MS) { loginPage.feedbackVisible(challenge) || home() }) {
            blocked(step, "chưa có thao tác đăng nhập hoặc chưa nhận diện được màn MFA")
        }
        assertTrue(loginPage.feedbackVisible(challenge), "Bước $step: mật khẩu dẫn đến màn yêu cầu MFA")
        assertPending(step)
    }

    private fun assertPending(step: Int) =
        assertFalse(loginPage.currentPath() == DashboardPage.PATH || navBar.isSidebarShown() || loginPage.hasStoredToken(),
            "Bước $step: chưa vào vùng đã đăng nhập và chưa cấp cpf_token")

    private fun validateMfa(step: Int) {
        val request = waitForVerification(step, "Nhập và xác nhận mã hợp lệ trực tiếp trong trình duyệt.")
        assertTrue(observeWithin(loginPage, request.observedAtNanos, LIMIT, ::home), "Bước $step: Dashboard mở trong 10 giây từ request xác nhận")
    }

    private fun rejected(
        checkpoints: InstallationCheckpoints, label: String, instruction: String, step: Int, errors: Set<String>,
        verifyTime: (Instant) -> Unit = {},
    ) {
        val mark = startedRequests().size
        val responseMark = apiCalls().size
        val startNanos = System.nanoTime()
        val startWallTime = Instant.now()
        handoff(checkpoints, label, instruction, step)
        val requests = startedRequests().drop(mark).filter { it.method == "POST" && it.path == mfaPath }
        val request = requests.singleOrNull()
        assertNotNull(request, "Bước $step: đúng một request xác thực của lần này")
        verifyTime(startWallTime.plusNanos(request.observedAtNanos - startNanos))
        assertTrue(loginPage.waitUntil(LIMIT) {
            apiCalls().drop(responseMark).any { it.method == "POST" && it.path == mfaPath && it.status in 400..499 && it.status != 429 }
        }, "Bước $step: chính request này bị từ chối do mã")
        assertTrue(loginPage.waitUntil(LIMIT) { errors.any(loginPage::feedbackVisible) }, "Bước $step: màn hình báo từ chối mã")
        assertPending(step)
    }

    private fun waitForVerification(step: Int, instruction: String): NetworkRecorder.RequestStart {
        val mark = startedRequests().size
        fun request() = startedRequests().drop(mark).firstOrNull { it.method == "POST" && it.path == mfaPath }
        log.info("Bước {}: {}", step, instruction)
        if (!loginPage.waitUntil(OPERATOR_MS) { request() != null }) blocked(step, "chưa có request xác nhận tại màn nhập mã")
        val sent = request()
        assertNotNull(sent, "Bước $step: ghi nhận thời điểm gửi request xác nhận")
        return sent
    }

    private fun logout(step: Int) {
        navBar.logout()
        assertTrue(loginPage.waitForPath(LoginPage.PATH, LIMIT) && !loginPage.hasStoredToken(), "Bước $step: trở về /login và xóa phiên")
    }

    private fun home(): Boolean = loginPage.currentPath() == DashboardPage.PATH &&
        navBar.isSidebarShown() && layout.isBellVisible() && loginPage.hasNonBlankStoredToken()

    private fun checkpointFolder(): Path = Path.of(requireConfig(CHECKPOINTS)).also {
        if (!Files.isDirectory(it) || !Files.isWritable(it)) blocked(1, "$CHECKPOINTS cần thư mục đã tạo và ghi được")
    }

    private fun handoff(checkpoints: InstallationCheckpoints, label: String, instruction: String, step: Int): Instant {
        val request = checkpoints.request(label, listOf(instruction, "Tệp xác nhận chỉ chứa thời điểm ISO 8601, không chứa mã hay mật khẩu."))
        log.info("Bước {}: checkpoint {}", step, request.label)
        return checkpoints.await(request, Duration.ofMinutes(5)) { loginPage.waitUntil(30) { false } }
            ?: blocked(step, "chưa có mốc xác nhận của người phụ trách")
    }

    private companion object {
        val ROLE_NAMES = PermissionGroupsPage.GROUPS_EN
        val MFA_PATH = Regex("/api/[A-Za-z0-9/_-]+")
        val SESSION_TOKEN_FIELDS = setOf("token", "access_token", "accessToken", "data.token", "data.access_token", "data.accessToken")
        const val LIMIT = 10_000L
        const val OPERATOR_MS = 180_000L
        const val HTTP_OK = "200"
        const val CHALLENGE = "SF_TCLOG_MFA_CHALLENGE"
        const val MFA_API = "SF_TCLOG_MFA_VERIFY_PATH"
        const val REQUIRED = "SF_TCLOG_MFA_REQUIRED"
        const val INCORRECT = "SF_TCLOG_MFA_INCORRECT"
        const val EXPIRED = "SF_TCLOG_MFA_EXPIRED"
        const val MFA_ACCOUNT_ALIAS = "SF_TCLOG_MFA_ACCOUNT_ALIAS"
        const val MFA_CONFIRM = "SF_TCLOG_MFA_CONFIRM"
        const val VALIDITY = "SF_TCLOG_MFA_VALID_SECONDS"
        const val ATTEMPT_LIMIT = "SF_TCLOG_MFA_ATTEMPT_LIMIT"
        const val CHECKPOINTS = "SF_TCINS_CHECKPOINTS_DIR"
        const val PUBLIC_SITE = "SF_TC01B_PUBLIC_SITE"
        const val CAMERA_MENU = "Camera Management"
    }
}
