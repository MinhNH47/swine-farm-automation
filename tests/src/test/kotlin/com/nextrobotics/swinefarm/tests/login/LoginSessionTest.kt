package com.nextrobotics.swinefarm.tests.login

import com.nextrobotics.swinefarm.api.client.AuthApiClient
import com.nextrobotics.swinefarm.api.spec.LoginResponseSpec
import com.nextrobotics.swinefarm.api.spec.UserListSpec
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.base.UiLanguage
import com.nextrobotics.swinefarm.core.config.Credentials
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.core.utils.NetworkRecorder
import com.nextrobotics.swinefarm.data.fixture.LoginNegativeData
import com.nextrobotics.swinefarm.pages.common.LayoutPage
import com.nextrobotics.swinefarm.pages.common.LoginPage
import com.nextrobotics.swinefarm.tests.support.AppTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import java.util.Locale

@Tag("TCLOG")
@Tag("Windows")
@UiLanguage("")
class LoginSessionTest : AppTest() {
    /** Màn hình lúc lỗi có thể còn form đăng nhập đã điền tài khoản. */
    override val captureFailureScreenshot: Boolean get() = false

    private val layout = LayoutPage()

    @Test
    @Tag("TCLOG_001")
    @Tag("HappyCase")
    @DisplayName("TCLOG_001 Xác minh trang đăng nhập ở chế độ EN hiển thị đúng bố cục, logo, tiêu đề, 2 ô nhập, nút, chân trang và không có link quên mật khẩu, đăng ký.")
    fun TCLOG_001() {
        openLogin()
        val background = loginPage.pageBackground()
        assertTrue(background.isDark, "Bước 1: nền trang phải tối, thực tế $background")
        assertFalse(navBar.isSidebarShown(), "Bước 1: có sidebar trên /login")
        assertFalse(layout.isBellVisible(), "Bước 1: có chuông trên /login")
        assertTrue(consoleErrors().isEmpty() && pageErrors().isEmpty(), "Bước 1: Console có lỗi từ lúc mở trang")

        val logo = loginPage.logoColors()
        val logoBox = loginPage.logoBox()
        assertNotNull(logo, "Bước 2: thiếu logo CP")
        assertNotNull(logoBox, "Bước 2: không đo được logo CP")
        assertEquals(logoBox.width, logoBox.height, 1.0, "Bước 2: logo phải có tỷ lệ hình tròn")
        assertTrue(logo.yellow > 0 && logo.red > 0 && logo.yellowCorners * 4 < logo.corners, "Bước 2: màu và hình logo CP")
        assertEquals(PRODUCT, loginPage.headingText(), "Bước 2: tiêu đề")
        assertEquals("Biosecurity & Risk Monitoring Platform", loginPage.subtitleText(), "Bước 2: phụ đề")
        assertFalse(loginPage.pageText().contains("SW Command Center"), "Bước 2: còn tên sản phẩm cũ")

        val card = loginPage.cardBox()
        val en = loginPage.languageBox("EN")
        val vi = loginPage.languageBox("VI")
        assertNotNull(card, "Bước 3: không đo được thẻ đăng nhập")
        assertNotNull(en, "Bước 3: không thấy nút EN")
        assertNotNull(vi, "Bước 3: không thấy nút VI")
        assertEquals("🇬🇧 EN", loginPage.languageText("EN").replace(Regex("\\s+"), " "), "Bước 3: nút EN")
        assertEquals("🇻🇳 VI", loginPage.languageText("VI").replace(Regex("\\s+"), " "), "Bước 3: nút VI")
        assertTrue(listOf(en, vi).all { it.x > card.x + card.width / 2 && it.y < card.y + card.height / 2 }, "Bước 3: cụm ngôn ngữ phải ở góc trên phải")
        assertTrue(loginPage.waitUntil(2_000) { loginPage.selectedLanguage() == "EN" }, "Bước 3: EN phải đang chọn")
        assertFieldLabels(EN)
        assertFalse(loginPage.containsEmailField(), "Bước 4: có ô hoặc nhãn Email")
        val (username, password) = loginPage.fields()
        assertEquals("password", password.type, "Bước 6: thuộc tính type của Password")
        assertFalse(username.type == "password", "Bước 6: Username bị che")
        assertEquals(5, loginPage.visibleControlCount(), "Bước 7: chỉ có 2 ô nhập và 3 nút")
        assertFalse(FORBIDDEN_LINKS.containsMatchIn(loginPage.cardText()), "Bước 7: có chữ quên mật khẩu hoặc đăng ký")
        assertEquals(listOf(COPYRIGHT, FOOTER_EN), loginPage.footerText(COPYRIGHT, FOOTER_EN), "Bước 8: chữ chân trang")
        assertTrue(loginPage.footerFitsBelowCard(COPYRIGHT, FOOTER_EN), "Bước 8: chân trang chồng thẻ hoặc chữ bị cắt")
    }

    @Test
    @Tag("TCLOG_002")
    @Tag("HappyCase")
    @DisplayName("TCLOG_002 Xác minh trang đăng nhập ở chế độ VI hiển thị đúng chữ tiếng Việt và giữ nguyên tên sản phẩm.")
    fun TCLOG_002() {
        openLogin()
        assertLanguageSwitch("VI", VI)
        assertEquals(PRODUCT, loginPage.headingText(), "Bước 3: giữ nguyên tên sản phẩm")
        assertEquals("Nền tảng giám sát an toàn sinh học & rủi ro", loginPage.subtitleText(), "Bước 3: phụ đề VI")
        assertEquals(listOf(COPYRIGHT, FOOTER_VI), loginPage.footerText(COPYRIGHT, FOOTER_VI), "Bước 3: chân trang VI")
        assertTrue(loginPage.formFitsCard(), "Bước 4: bố cục tiếng Việt")
        assertFalse(loginPage.hasStoredToken(), "Bước 5: đã có cpf_token")
        assertLanguageSwitch("EN", EN)
        assertFalse(loginPage.hasStoredToken(), "Bước 6: xuất hiện cpf_token khi đổi về EN")
    }

    @Test
    @Tag("TCLOG_003")
    @Tag("HappyCase")
    @DisplayName("TCLOG_003 Xác minh đăng nhập đúng bằng nút \"Sign In\" vào Dashboard (/), mật khẩu hiện dạng che và API trả token.")
    fun TCLOG_003() {
        val admin = credentialsOf(Role.SYSTEM_ADMIN)
        openLogin()
        fillLogin(admin)
        val started = System.nanoTime()
        loginPage.submitByClick()
        assertDashboard("Bước 4", started)
        assertTrue(loginPage.hasNonBlankStoredToken(), "Bước 5: cpf_token rỗng hoặc chưa có")
        val response = loginApi(admin)
        assertTokenResponse(response, "Bước 6")
        assertFalse(response.body.contains(admin.password), "Bước 6: body chứa mật khẩu đã gửi")
        assertFalse(LoginResponseSpec.hasPasswordOrHash(response), "Bước 6: body có khóa password hoặc chuỗi giống hash mật khẩu")
    }

    @Test
    @Tag("TCLOG_004")
    @Tag("HappyCase")
    @DisplayName("TCLOG_004 Xác minh nhấn Enter ở ô \"Password\" đăng nhập được như bấm nút \"Sign In\".")
    fun TCLOG_004() {
        val admin = credentialsOf(Role.SYSTEM_ADMIN)
        openLogin()
        fillLogin(admin)
        assertTrue(loginPage.passwordFocused(), "Bước 3: focus phải ở ô Password")
        val mark = startedRequests().size
        val started = System.nanoTime()
        val response = loginPage.loginResponse(loginPage::submitByEnter)
        assertDashboard("Bước 4", started)
        val loginPosts = observeRequests(mark, { it.path == LoginPage.LOGIN_API && it.method == "POST" }, maximum = 1)
        assertEquals(1, loginPosts.size, "Bước 5: số POST /api/auth/login từ phím Enter")
        assertTokenResponse(response, "Bước 5")
    }

    @Test
    @Tag("TCLOG_005")
    @Tag("EdgeCase")
    @DisplayName("TCLOG_005 Xác minh ô \"Username\" không phân biệt hoa thường và tự bỏ khoảng trắng đầu, cuối khi đăng nhập.")
    fun TCLOG_005() {
        val admin = credentialsOf(Role.SYSTEM_ADMIN)
        val uppercase = admin.username.uppercase(Locale.ROOT)
        openLogin()
        fillLogin(admin.copy(username = "  " + uppercase + "  "))
        val started = System.nanoTime()
        loginPage.submitByClick()
        assertDashboard("Bước 4", started)

        val record = userDirectory().find(admin.username)
        assertNotNull(record, "Bước 5: GET /api/users không xác định được bản ghi System Admin")
        val card = navBar.accountCard()
        assertNotNull(record.fullName, "Bước 5: bản ghi không có họ tên")
        assertEquals(record.fullName, card.fullName, "Bước 5: họ tên theo bản ghi tài khoản")
        assertEquals("System Admin", card.role, "Bước 5: nhóm quyền hiển thị")
        assertEquals(UserListSpec.roleKey(record.role), UserListSpec.roleKey(card.role), "Bước 5: nhóm quyền theo bản ghi tài khoản")

        assertTokenResponse(loginApi(admin.copy(username = uppercase)), "Bước 6")
    }

    @Test
    @Tag("TCLOG_006")
    @Tag("NegativeCase")
    @DisplayName("TCLOG_006 Xác minh đăng nhập sai mật khẩu bị từ chối: viền đỏ cả 2 ô, dòng chữ đỏ dưới ô \"Password\", giữ giá trị đã nhập và API không trả token.")
    fun TCLOG_006() {
        val wrong = wrongAdminCredentials()
        openLogin()
        fillLogin(wrong)
        loginPage.submitByClick()
        val error = assertRejected(ERROR_EN, "Bước 4")
        assertRetained(wrong, "Bước 4")
        for (style in loginPage.fieldStyles()) {
            assertTrue(style.borders.all { it.a == 255 && it.matches("#FF6467") }, "Bước 5: viền phải là #FF6467, thực tế " + style.borders)
            assertTrue(style.background.a == 255 && style.background.matches("#FEF2F2"), "Bước 5: nền phải là #FEF2F2, thực tế " + style.background)
        }
        assertTrue(error.color.a == 255 && error.color.matches("#E7000B"), "Bước 5: chữ lỗi phải là #E7000B, thực tế " + error.color)
        assertFalse(loginPage.hasStoredToken(), "Bước 6: đã có cpf_token")
        rejectedDetail(loginApi(wrong), "Bước 7")

        loginPage.switchLanguage("VI")
        awaitLabels(VI, "Bước 8")
        assertFieldLabels(VI)
        if (loginPage.usernameValue().isEmpty()) loginPage.fillUsername(wrong.username)
        if (loginPage.passwordLength() == 0) loginPage.fillPassword(wrong.password)
        assertRetained(wrong, "Bước 9")
        assertMasked("Bước 9")
        loginPage.loginResponse(loginPage::submitByClick)
        assertRejected(ERROR_VI, "Bước 10")
        assertRetained(wrong, "Bước 10")
        loginPage.switchLanguage("EN")
        awaitLabels(EN, "Bước 11")
        assertFieldLabels(EN)
    }

    @Test
    @Tag("TCLOG_007")
    @Tag("SecurityPermissionCase")
    @DisplayName("TCLOG_007 Xác minh đăng nhập bằng tài khoản chưa có nhận cùng 1 thông báo và cùng phản hồi API như khi sai mật khẩu, không lộ email có tồn tại hay không.")
    fun TCLOG_007() {
        val wrong = wrongAdminCredentials()
        val unknown = Credentials(LoginNegativeData.UNREGISTERED_USERNAME, LoginNegativeData.UNREGISTERED_PASSWORD)
        openLogin()
        val users = userDirectory()
        assumeTrue(users.isComplete && users.accounts.any { it.matches(wrong.username) }, "Blocked: GET /api/users chưa xác minh được danh sách đầy đủ")
        assumeTrue(users.accounts.none { it.matches(unknown.username) }, "Blocked: email kiểm thử đã có tài khoản")

        fillLogin(unknown)
        loginPage.loginResponse(loginPage::submitByClick)
        val first = assertRejected(ERROR_EN, "Bước 4")
        fillLogin(wrong, "Bước 5–6")
        loginPage.loginResponse(loginPage::submitByClick)
        val second = assertRejected(ERROR_EN, "Bước 7")
        assertEquals(first.text, second.text, "Bước 7: nguyên văn thông báo A/B")
        assertEquals(first.color, second.color, "Bước 7: màu chữ thông báo A/B")
        assertEquals(first.xFromPassword, second.xFromPassword, 0.5, "Bước 7: vị trí ngang tương đối A/B")
        assertEquals(first.yFromPassword, second.yFromPassword, 0.5, "Bước 7: vị trí dọc tương đối A/B")

        val requestA = loginApi(unknown)
        val detailA = rejectedDetail(requestA, "Bước 8")
        val requestB = loginApi(wrong)
        val detailB = rejectedDetail(requestB, "Bước 9")
        assertEquals(requestA.status, requestB.status, "Bước 9: status A/B")
        assertTrue(detailA == detailB, "Bước 9: detail A/B khác nhau")
    }

    private fun openLogin() {
        loginPage.setViewport(VIEWPORT_WIDTH, VIEWPORT_HEIGHT)
        loginPage.openFresh()
        assertEquals(LoginPage.PATH, loginPage.currentPath(), "Bước 1: đường dẫn")
        assertTrue(loginPage.initialStorageWasClear(), "Trước khi app tải, storage phải chưa có cpf_token và cpf_lang")
        assertTrue(loginPage.waitForForm(), "Bước 1: form đăng nhập không hiển thị")
        val card = loginPage.cardBox()
        assertNotNull(card, "Bước 1: thiếu thẻ đăng nhập")
        assertEquals(VIEWPORT_WIDTH / 2.0, card.x + card.width / 2, 2.0, "Bước 1: thẻ nằm giữa theo chiều ngang")
        assertEquals(VIEWPORT_HEIGHT / 2.0, card.y + card.height / 2, 45.0, "Bước 1: thẻ nằm giữa theo chiều dọc")
        assertEquals("", loginPage.usernameValue(), "Bước 1: Username phải trống")
        assertEquals(0, loginPage.passwordLength(), "Bước 1: Password phải trống")
        assertEquals(EN.submit, loginPage.submitText(), "Bước 1: nút Sign In")
    }

    private fun fillLogin(credentials: Credentials, step: String = "Bước 2–3") {
        loginPage.fillUsername(credentials.username)
        assertEquals(credentials.username, loginPage.usernameValue(), "$step: chuỗi Username")
        loginPage.fillPassword(credentials.password)
        assertMasked(step)
    }

    private fun assertMasked(step: String) {
        assertEquals("password", loginPage.fields()[1].type, "$step: kiểu input Password")
        assertTrue(loginPage.passwordLength() > 0, "$step: chưa có dữ liệu trong Password")
    }

    private fun assertDashboard(step: String, started: Long) {
        val remaining = 10_000 - (System.nanoTime() - started) / 1_000_000
        assertTrue(remaining > 0 && loginPage.waitForPath("/", remaining), "$step: không vào / trong 10 giây")
        assertTrue(layout.waitForBell(), "$step: không có chuông sau khi vào Dashboard")
        assertTrue(navBar.waitForSidebar(), "$step: không có sidebar sau khi vào Dashboard")
        assertFalse(loginPage.isFormVisible(), "$step: còn thẻ đăng nhập")
        assertFalse(loginPage.feedbackVisible(ERROR_EN) || loginPage.feedbackVisible(ERROR_VI), "$step: còn thông báo lỗi đăng nhập")
    }

    private fun assertRejected(expected: String, step: String): LoginPage.Feedback {
        assertTrue(loginPage.waitUntil { loginPage.feedbackVisible(expected) }, "$step: thiếu thông báo $expected")
        assertTrue(loginPage.waitForFieldStyles(), "$step: giao diện báo lỗi chưa ổn định")
        assertEquals(LoginPage.PATH, loginPage.currentPath(), "$step: từ chối phải giữ /login")
        for (style in loginPage.fieldStyles()) {
            assertTrue(style.borders.all { it.isRed }, "$step: cả hai ô phải có viền đỏ, thực tế " + style.borders)
        }
        val error = loginPage.feedback(expected)
        assertNotNull(error, "$step: không đọc được thông báo bên dưới Password")
        assertEquals(expected, error.text, "$step: nội dung lỗi")
        assertTrue(error.yFromPassword >= 0 && error.color.isRed, "$step: thông báo phải màu đỏ bên dưới Password")
        return error
    }

    private fun assertRetained(credentials: Credentials, step: String) {
        assertEquals(credentials.username, loginPage.usernameValue(), "$step: Username bị đổi")
        assertEquals(credentials.password.length, loginPage.passwordLength(), "$step: độ dài Password bị đổi")
        assertTrue(loginPage.passwordMatches(credentials.password), "$step: giá trị Password bị đổi")
    }

    private fun wrongAdminCredentials(): Credentials {
        val admin = credentialsOf(Role.SYSTEM_ADMIN)
        assumeTrue(admin.password != LoginNegativeData.WRONG_PASSWORD, "Blocked: dữ liệu sai trùng mật khẩu thử nghiệm")
        return admin.copy(password = LoginNegativeData.WRONG_PASSWORD)
    }

    private fun loginApi(credentials: Credentials): ApiResult = AuthApiClient().use { it.login(credentials) }

    private fun assertTokenResponse(result: ApiResult, step: String) {
        assertEquals(200, result.status, "$step: status POST /api/auth/login")
        val token = LoginResponseSpec.tokenField(result)
        assertNotNull(token, "$step: thiếu trường token có giá trị")
        log.info("{} {}: trường token {}", testId, step, token.path)
    }

    private fun rejectedDetail(result: ApiResult, step: String): String {
        assertTrue(result.status in 400..499, "$step: expected 4xx, actual " + result.status)
        assertFalse(LoginResponseSpec.hasTokenField(result), "$step: phản hồi từ chối có trường token")
        val detail = LoginResponseSpec.detail(result)
        assertNotNull(detail, "$step: không có detail dạng chuỗi")
        log.info("{} {}: HTTP {}, detail {}", testId, step, result.status,
            if (detail == ERROR_EN) detail else "[ẩn nội dung phản hồi chưa xác minh]")
        return detail
    }

    private fun assertLanguageSwitch(code: String, expected: Labels) {
        val mark = startedRequests().size
        loginPage.switchLanguage(code)
        awaitLabels(expected, "Đổi sang $code")
        assertTrue(loginPage.waitUntil(2_000) { loginPage.selectedLanguage() == code }, "$code chưa ở trạng thái được chọn")
        assertFieldLabels(expected)
        assertEquals(code.lowercase(Locale.ROOT), loginPage.languageStorage(), "cpf_lang sau khi đổi sang $code")
        assertEquals(LoginPage.PATH, loginPage.currentPath(), "Đường dẫn sau khi đổi sang $code")
        val unexpected = observeRequests(mark, { it.type == "document" || it.path.startsWith("/api/") }, maximum = 0)
        assertTrue(unexpected.isEmpty(), "Đổi sang $code tạo request document hoặc /api/: ${unexpected.size}")
    }

    private fun awaitLabels(expected: Labels, step: String) {
        assertTrue(loginPage.waitUntil { loginPage.isFormVisible() && loginPage.submitText() == expected.submit }, "$step: form chưa đổi ngôn ngữ")
    }

    private fun assertFieldLabels(expected: Labels) {
        val (username, password) = loginPage.fields()
        assertEquals(expected.username, username.label, "Nhãn Username")
        assertEquals(expected.usernamePlaceholder, username.placeholder, "Placeholder Username")
        assertEquals(expected.password, password.label, "Nhãn Password")
        assertEquals(expected.passwordPlaceholder, password.placeholder, "Placeholder Password")
        assertEquals(expected.submit, loginPage.submitText(), "Nhãn nút đăng nhập")
    }

    /** Mở cửa sổ tại mark, theo dõi đến khi có request thừa hoặc hết thời gian quan sát sau khi UI ổn định. */
    private fun observeRequests(
        mark: Int,
        matches: (NetworkRecorder.RequestStart) -> Boolean,
        maximum: Int,
    ): List<NetworkRecorder.RequestStart> {
        fun observed() = startedRequests().drop(mark).filter(matches)
        loginPage.waitUntil(500) { observed().size > maximum }
        return observed()
    }

    private data class Labels(
        val username: String,
        val usernamePlaceholder: String,
        val password: String,
        val passwordPlaceholder: String,
        val submit: String,
    )

    companion object {
        private const val VIEWPORT_WIDTH = 1440
        private const val VIEWPORT_HEIGHT = 900
        private const val PRODUCT = "CP Swine Farm System"
        private const val COPYRIGHT = "© 2026 CP Swine Farm System"
        private const val FOOTER_EN = "Enterprise Biosecurity Monitoring System"
        private const val FOOTER_VI = "Hệ thống giám sát an toàn sinh học doanh nghiệp"
        private const val ERROR_EN = "Invalid username or password."
        private const val ERROR_VI = "Sai tên đăng nhập hoặc mật khẩu."
        private val EN = Labels("Username", "Enter your username", "Password", "Enter your password", "Sign In")
        private val VI = Labels("Tên đăng nhập", "Nhập tên đăng nhập", "Mật khẩu", "Nhập mật khẩu", "Đăng nhập")
        private val FORBIDDEN_LINKS = Regex("forgot|sign\\s*up|register|quên mật khẩu|đăng ký", RegexOption.IGNORE_CASE)
    }
}
