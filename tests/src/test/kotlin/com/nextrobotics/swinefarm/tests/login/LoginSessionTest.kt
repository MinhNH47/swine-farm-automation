package com.nextrobotics.swinefarm.tests.login

import com.nextrobotics.swinefarm.api.client.AuthApiClient
import com.nextrobotics.swinefarm.api.client.EventApiClient
import com.nextrobotics.swinefarm.api.client.UserApiClient
import com.nextrobotics.swinefarm.api.spec.LoginResponseSpec
import com.nextrobotics.swinefarm.api.spec.SessionResponseSpec
import com.nextrobotics.swinefarm.api.spec.UserListSpec
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.base.UiLanguage
import com.nextrobotics.swinefarm.core.config.Credentials
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.core.utils.NetworkRecorder
import com.nextrobotics.swinefarm.data.fixture.FirstLoginData
import com.nextrobotics.swinefarm.data.fixture.LoginNegativeData
import com.nextrobotics.swinefarm.pages.common.DashboardPage
import com.nextrobotics.swinefarm.pages.common.LayoutPage
import com.nextrobotics.swinefarm.pages.common.LoginBrowserProfile
import com.nextrobotics.swinefarm.pages.common.LoginPage
import com.nextrobotics.swinefarm.pages.common.NavBarPage
import com.nextrobotics.swinefarm.pages.events.EventsPage
import com.nextrobotics.swinefarm.tests.support.BlockerTest
import com.nextrobotics.swinefarm.tests.support.InstallationCheckpoints
import com.nextrobotics.swinefarm.tests.support.CreatedUsers
import com.nextrobotics.swinefarm.tests.support.temporaryPassword
import com.nextrobotics.swinefarm.pages.user.UserManagementPage
import com.nextrobotics.swinefarm.tests.support.near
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
import java.net.URI
import java.nio.file.Path
import java.time.Duration
import java.time.Instant
import java.util.Locale

@Tag("TCLOG")
@UiLanguage("")
class LoginSessionTest : BlockerTest() {
    /** Màn hình lúc lỗi có thể còn form đăng nhập đã điền tài khoản. */
    override val captureVisualArtifacts: Boolean get() = false
    override val captureSessionArtifacts: Boolean get() = testId != "TCLOG_033" && super.captureSessionArtifacts

    private val layout = LayoutPage()

    @Test
    @Tag("TCLOG_001")
    @Tag("Windows")
    @Tag("HappyCase")
    @DisplayName("TCLOG_001 Xác minh trang đăng nhập ở chế độ EN hiển thị đúng bố cục, logo, tiêu đề, 2 ô nhập, nút, chân trang và không có link quên mật khẩu, đăng ký.")
    fun TCLOG_001() {
        openLogin()
        val backgrounds = loginPage.pageBackgroundSamples()
        assertTrue(backgrounds.all { it.isDark }, "Bước 1: nền trang phải tối tại cả sáu điểm, thực tế $backgrounds")
        assertFalse(navBar.isSidebarShown(), "Bước 1: có sidebar trên /login")
        assertFalse(layout.isBellVisible(), "Bước 1: có chuông trên /login")
        val consoleCleanOnOpen = consoleErrors().isEmpty() && pageErrors().isEmpty()
        assertAll(
            "TCLOG_001: Console và giao diện đăng nhập EN",
            { assertTrue(consoleCleanOnOpen, "Bước 1: Console có lỗi từ lúc mở trang") },
            ::assertEnglishLoginForm,
        )
    }

    private fun assertEnglishLoginForm() {
        val logo = loginPage.logoColors()
        val logoBox = loginPage.logoBox()
        assertNotNull(logo, "Bước 2: thiếu logo CP")
        assertNotNull(logoBox, "Bước 2: không đo được logo CP")
        assertTrue(near(logoBox.width, logoBox.height), "Bước 2: logo phải có tỷ lệ hình tròn")
        assertTrue(logo.yellow > 0 && logo.red > 0 && logo.yellowCorners * 4 < logo.corners, "Bước 2: màu và hình logo CP")
        assertEquals(PRODUCT, loginPage.headingText(), "Bước 2: tiêu đề")
        assertEquals("Biosecurity & Risk Monitoring Platform", loginPage.subtitleText(), "Bước 2: phụ đề")
        assertFalse(loginPage.pageText().contains("SW Command Center"), "Bước 2: còn tên sản phẩm cũ")

        val card = loginPage.cardBox()
        val en = loginPage.languageBox(LANG_EN)
        val vi = loginPage.languageBox(LANG_VI)
        assertNotNull(card, "Bước 3: không đo được thẻ đăng nhập")
        assertNotNull(en, "Bước 3: không thấy nút EN")
        assertNotNull(vi, "Bước 3: không thấy nút VI")
        assertEquals(FLAG_EN, loginPage.languageText(LANG_EN).replace(Regex("\\s+"), " "), "Bước 3: nút EN")
        assertEquals(FLAG_VI, loginPage.languageText(LANG_VI).replace(Regex("\\s+"), " "), "Bước 3: nút VI")
        assertTrue(listOf(en, vi).all { it.x > card.x + card.width / 2 && it.x + it.width <= card.x + card.width + 1 && it.y <= card.y + 1 }, "Bước 3: cụm ngôn ngữ phải ở góc trên phải")
        assertTrue(loginPage.waitUntil(2_000) { loginPage.selectedLanguage() == LANG_EN }, "Bước 3: EN phải đang chọn")
        assertFieldLabels(EN)
        assertFalse(loginPage.containsEmailField(), "Bước 4: có ô hoặc nhãn Email")
        val (username, password) = loginPage.fields()
        assertEquals(PASSWORD_INPUT_TYPE, password.type, "Bước 6: thuộc tính type của Password")
        assertFalse(username.type == PASSWORD_INPUT_TYPE, "Bước 6: Username bị che")
        assertEquals(5, loginPage.visibleControlCount(), "Bước 7: chỉ có 2 ô nhập và 3 nút")
        assertFalse(FORBIDDEN_LINKS.containsMatchIn(loginPage.cardText()), "Bước 7: có chữ quên mật khẩu hoặc đăng ký")
        assertEquals(listOf(COPYRIGHT, FOOTER_EN), loginPage.footerText(COPYRIGHT, FOOTER_EN), "Bước 8: chữ chân trang")
        assertTrue(loginPage.footerFitsBelowCard(COPYRIGHT, FOOTER_EN), "Bước 8: chân trang chồng thẻ hoặc chữ bị cắt")
    }

    @Test
    @Tag("TCLOG_002")
    @Tag("Windows")
    @Tag("HappyCase")
    @DisplayName("TCLOG_002 Xác minh trang đăng nhập ở chế độ VI hiển thị đúng chữ tiếng Việt và giữ nguyên tên sản phẩm.")
    fun TCLOG_002() {
        openLogin()
        assertLanguageSwitch(LANG_VI, VI)
        assertEquals(PRODUCT, loginPage.headingText(), "Bước 3: giữ nguyên tên sản phẩm")
        assertEquals("Nền tảng giám sát an toàn sinh học & rủi ro", loginPage.subtitleText(), "Bước 3: phụ đề VI")
        assertEquals(listOf(COPYRIGHT, FOOTER_VI), loginPage.footerText(COPYRIGHT, FOOTER_VI), "Bước 3: chân trang VI")
        assertTrue(loginPage.formFitsCard(), "Bước 4: bố cục tiếng Việt")
        assertFalse(loginPage.hasStoredToken(), "Bước 5: đã có cpf_token")
        assertLanguageSwitch(LANG_EN, EN)
        assertFalse(loginPage.hasStoredToken(), "Bước 6: xuất hiện cpf_token khi đổi về EN")
    }

    @Test
    @Tag("TCLOG_003")
    @Tag("Windows")
    @Tag("HappyCase")
    @DisplayName("TCLOG_003 Xác minh đăng nhập đúng bằng nút \"Sign In\" vào Dashboard (/), mật khẩu hiện dạng che và API trả token.")
    fun TCLOG_003() {
        val manager = credentialsOf(Role.FARM_MANAGER)
        openLogin()
        fillLogin(manager)
        assertSignedIn(loginPage, "Bước 4")
        assertTrue(loginPage.hasNonBlankStoredToken(), "Bước 5: cpf_token rỗng hoặc chưa có")
        val response = loginApi(manager)
        assertTokenResponse(response, "Bước 6")
        assertFalse(response.body.contains(manager.password), "Bước 6: body chứa mật khẩu đã gửi")
        assertFalse(LoginResponseSpec.hasPasswordOrHash(response), "Bước 6: body có khóa password hoặc chuỗi giống hash mật khẩu")
    }

    @Test
    @Tag("TCLOG_004")
    @Tag("Windows")
    @Tag("HappyCase")
    @DisplayName("TCLOG_004 Xác minh nhấn Enter ở ô \"Password\" đăng nhập được như bấm nút \"Sign In\".")
    fun TCLOG_004() {
        openLogin()
        fillLogin(credentialsOf(Role.FARM_MANAGER))
        assertTrue(loginPage.passwordFocused(), "Bước 3: focus phải ở ô Password")
        val mark = startedRequests().size
        lateinit var response: ApiResult
        assertSignedIn(loginPage, "Bước 4") { response = loginPage.loginResponse(loginPage::submitByEnter) }
        val loginPosts = observeRequests(mark, { it.path == LoginPage.LOGIN_API && it.method == "POST" }, maximum = 1)
        assertEquals(1, loginPosts.size, "Bước 5: số POST /api/auth/login từ phím Enter")
        assertTokenResponse(response, "Bước 5")
    }

    @Test
    @Tag("TCLOG_005")
    @Tag("Windows")
    @Tag("EdgeCase")
    @DisplayName("TCLOG_005 Xác minh ô \"Username\" phân biệt hoa thường: Username viết HOA của tài khoản có thật bị từ chối với thông báo \"Invalid username or password.\" như đăng nhập sai; sửa về đúng chữ thường thì đăng nhập được.")
    fun TCLOG_005() {
        val admin = credentialsOf(Role.SYSTEM_ADMIN)
        val uppercase = admin.username.uppercase(Locale.ROOT)
        assumeTrue(admin.username == admin.username.lowercase(Locale.ROOT) && uppercase != admin.username,
            "Blocked: cần Username System Admin viết thường có chữ cái")
        val capitalized = admin.copy(username = uppercase)
        openLogin()
        fillLogin(capitalized)
        independently(
            {
                submitForRejection("Bước 4")
                assertRejected(ERROR_EN, "Bước 4")
                assertEquals(uppercase, loginPage.usernameValue(), "Bước 4: Username viết HOA bị thay đổi")
            },
            { assertFalse(loginPage.hasStoredToken(), "Bước 5: xuất hiện cpf_token") },
            {
                val result = loginApi(capitalized)
                val wrong = loginApi(wrongAdminCredentials())
                assertDeniedApi(result, "Bước 6")
                assertDeniedApi(wrong, "Bước 6: đối chứng sai mật khẩu")
                assertEquals(wrong.status, result.status, "Bước 6: mã HTTP phải như khi sai mật khẩu")
            },
            {
                loginPage.fillUsername(admin.username)
                assertEquals(admin.username, loginPage.usernameValue(), "Bước 7: Username chữ thường")
                assertMasked("Bước 7")
                assertSignedIn(loginPage, "Bước 8")
            },
        )
    }

    @Test
    @Tag("TCLOG_006")
    @Tag("Windows")
    @Tag("NegativeCase")
    @DisplayName("TCLOG_006 Xác minh đăng nhập sai mật khẩu bị từ chối: viền đỏ cả 2 ô, dòng chữ đỏ dưới ô \"Password\", giữ giá trị đã nhập và API không trả token.")
    fun TCLOG_006() {
        val wrong = wrongAdminCredentials()
        openLogin()
        fillLogin(wrong)
        submitForRejection("Bước 4")
        val error = assertRejected(ERROR_EN, "Bước 4")
        val (username, password) = loginPage.fieldStyles()
        independently(
            { assertRetained(wrong, "Bước 4") },
            { assertInvalidFieldStyle("Username", username) },
            { assertInvalidFieldStyle("Password", password) },
            {
                assertTrue(error.color.a == OPAQUE_ALPHA, "Bước 5: chữ lỗi không được trong suốt")
                assertColor(ERROR_TEXT_COLOR, error.color, "Bước 5: chữ lỗi")
            },
            { assertFalse(loginPage.hasStoredToken(), "Bước 6: đã có cpf_token") },
            { rejectedDetail(loginApi(wrong), "Bước 7") },
            { assertVietnameseRejection(wrong) },
        )
    }

    private fun assertInvalidFieldStyle(field: String, style: LoginPage.FieldStyle) {
        assertAll(
            "Bước 5: màu lỗi của $field",
            {
                style.borders.forEach { border ->
                    assertTrue(border.a == OPAQUE_ALPHA, "Bước 5: viền $field không được trong suốt")
                    assertColor(ERROR_BORDER_COLOR, border, "Bước 5: viền $field")
                }
            },
            {
                assertTrue(style.background.a == OPAQUE_ALPHA, "Bước 5: nền $field không được trong suốt")
                assertColor(ERROR_BACKGROUND_COLOR, style.background, "Bước 5: nền $field")
            },
        )
    }

    private fun assertVietnameseRejection(wrong: Credentials) {
        loginPage.switchLanguage(LANG_VI)
        awaitLabels(VI, "Bước 8")
        assertFieldLabels(VI)
        if (loginPage.usernameValue().isEmpty()) loginPage.fillUsername(wrong.username)
        if (loginPage.passwordLength() == 0) loginPage.fillPassword(wrong.password)
        assertRetained(wrong, "Bước 9")
        assertMasked("Bước 9")
        submitLogin("Bước 10")
        assertRejected(ERROR_VI, "Bước 10")
        assertRetained(wrong, "Bước 10")
        loginPage.switchLanguage(LANG_EN)
        awaitLabels(EN, "Bước 11")
        assertFieldLabels(EN)
        log.info("{}: bước 8–11 đã đạt", testId)
    }

    @Test
    @Tag("TCLOG_007")
    @Tag("Windows")
    @Tag("SecurityPermissionCase")
    @DisplayName("TCLOG_007 Xác minh đăng nhập bằng tài khoản chưa có nhận cùng 1 thông báo và cùng phản hồi API như khi sai mật khẩu, không lộ email có tồn tại hay không.")
    fun TCLOG_007() {
        val wrong = wrongAdminCredentials()
        val unknown = Credentials(LoginNegativeData.UNREGISTERED_USERNAME, LoginNegativeData.UNREGISTERED_PASSWORD)
        openLogin()
        val users = accountDirectory()
        assumeTrue(users.isComplete && users.accounts.any { it.matches(wrong.username) }, "Blocked: GET /api/users chưa xác minh được danh sách đầy đủ")
        assumeTrue(users.accounts.none { it.matches(unknown.username) }, "Blocked: email kiểm thử đã có tài khoản")

        fillLogin(unknown)
        submitLogin("Bước 4")
        val first = assertRejected(ERROR_EN, "Bước 4")
        fillLogin(wrong, "Bước 5–6")
        submitLogin("Bước 7")
        val second = assertRejected(ERROR_EN, "Bước 7")
        assertEquals(first.text, second.text, "Bước 7: nguyên văn thông báo A/B")
        assertEquals(first.color, second.color, "Bước 7: màu chữ thông báo A/B")
        assertTrue(near(first.xFromPassword, second.xFromPassword, 0.5), "Bước 7: vị trí ngang tương đối A/B")
        assertTrue(near(first.yFromPassword, second.yFromPassword, 0.5), "Bước 7: vị trí dọc tương đối A/B")

        val requestA = loginApi(unknown)
        val detailA = rejectedDetail(requestA, "Bước 8")
        val requestB = loginApi(wrong)
        val detailB = rejectedDetail(requestB, "Bước 9")
        assertEquals(requestA.status, requestB.status, "Bước 9: status A/B")
        assertTrue(detailA == detailB, "Bước 9: detail A/B khác nhau")
    }

    @Test
    @Tag("TCLOG_008")
    @Tag("EdgeCase")
    @Tag("Windows")
    @DisplayName("TCLOG_008 Xác minh mật khẩu phân biệt hoa thường: đổi hoa thường 1 ký tự của mật khẩu đúng thì đăng nhập bị từ chối.")
    fun TCLOG_008() {
        val deniedStatus = requireConfig("SF_INVALID_LOGIN_STATUS").toIntOrNull()
        assumeTrue(deniedStatus != null && deniedStatus in 400..499 && deniedStatus != LoginPage.TOO_MANY_REQUESTS,
            "Blocked: cần mã 4xx do dev xác nhận cho sai mật khẩu, không dùng mã giới hạn tần suất")
        val admin = credentialsOf(Role.SYSTEM_ADMIN)
        val index = admin.password.indexOfFirst { it in 'a'..'z' || it in 'A'..'Z' }
        assumeTrue(index >= 0, "Blocked: mật khẩu test cần có chữ Latin")
        val letter = admin.password[index]
        val changed = admin.password.replaceRange(index, index + 1, if (letter.isLowerCase()) letter.uppercase() else letter.lowercase())
        openLogin()
        val modified = admin.copy(password = changed)
        fillLogin(modified)
        val mark = startedRequests().size
        submitForRejection("Bước 4")
        assertRejected(ERROR_EN, "Bước 4")
        assertEquals(1, observeRequests(mark, ::isLoginPost, maximum = 1).size, "Bước 4: chỉ một POST đăng nhập từ web")
        val response = loginApi(modified)
        assertDeniedApi(response, "Bước 5")
        assertEquals(deniedStatus, response.status, "Bước 5: cùng mã với sai mật khẩu")
        loginPage.fillPassword(admin.password)
        assertMasked("Bước 6")
        assertSignedIn(loginPage, "Bước 7")
    }

    @Test
    @Tag("TCLOG_009")
    @Tag("NegativeCase")
    @Tag("Windows")
    @DisplayName("TCLOG_009 Xác minh mật khẩu sai quy tắc (7 ký tự, 33 ký tự, có chữ có dấu) bị từ chối với cùng thông báo như đăng nhập sai.")
    fun TCLOG_009() {
        val admin = credentialsOf(Role.SYSTEM_ADMIN)
        val variants = LoginNegativeData.INVALID_PASSWORDS
        assumeTrue(admin.password !in variants, "Blocked: dữ liệu sai trùng mật khẩu test")
        openLogin()
        fillUsername(admin.username, "Bước 2")
        variants.forEachIndexed { index, password ->
            val submitStep = 4 + index * 2
            loginPage.fillPassword(password)
            assertMasked("Bước " + (submitStep - 1))
            assertFreshRejection("Bước $submitStep")
            assertTrue(loginPage.usernameValue() == admin.username, "Bước $submitStep: Username phải giữ nguyên")
        }
        variants.forEachIndexed { index, password ->
            assertDeniedApi(loginApi(admin.copy(password = password)), "Bước " + (9 + index))
        }
    }

    @Test
    @Tag("TCLOG_010")
    @Tag("EdgeCase")
    @Tag("Windows")
    @DisplayName("TCLOG_010 Xác minh mật khẩu ở 2 biên hợp lệ (đúng 8 ký tự và đúng 32 ký tự) đăng nhập được.")
    fun TCLOG_010() {
        val accounts = listOf(8, 32).map { length ->
            val prefix = "SF_OP" + length
            val credentials = Credentials(requireConfig(prefix + "_USER"), requireConfig(prefix + "_PASS"))
            assumeTrue(credentials.password.length == length, "Blocked: sai độ dài " + prefix + "_PASS")
            credentials
        }
        assumeTrue(!accounts[0].username.equals(accounts[1].username, true), "Blocked: cần hai tài khoản Operator riêng")
        openLogin()
        accounts.forEachIndexed { index, account ->
            if (index == 1) assertLogout(loginPage, "Bước 5")
            val inputStep = 3 + index * 4
            val submitStep = "Bước " + (inputStep + 1)
            fillLogin(account, "Bước ${inputStep - 1}–$inputStep")
            assertEquals(listOf(8, 32)[index], loginPage.passwordLength(), "Bước $inputStep: độ dài Password")
            assertSignedIn(loginPage, submitStep)
            assertEquals(OPERATOR_ROLE_LABEL, navBar.accountCard().role, "$submitStep: nhóm quyền")
        }
        accounts.forEachIndexed { index, account -> assertTokenResponse(loginApi(account), "Bước " + (9 + index)) }
    }

    @Test
    @Tag("TCLOG_011")
    @Tag("NegativeCase")
    @Tag("Windows")
    @DisplayName("TCLOG_011 Xác minh ô \"Password\" không tự cắt khoảng trắng: mật khẩu đúng có thêm khoảng trắng ở đầu hoặc cuối bị từ chối.")
    fun TCLOG_011() {
        val admin = credentialsOf(Role.SYSTEM_ADMIN)
        val variants = listOf(" " + admin.password, admin.password + " ")
        openLogin()
        fillUsername(admin.username, "Bước 2")
        variants.forEachIndexed { index, password ->
            val submitStep = 4 + index * 2
            val inputStep = submitStep - 1
            loginPage.fillPassword(password)
            assertMasked("Bước $inputStep")
            assertTrue(loginPage.passwordMatches(password), "Bước $inputStep: Password mất biến thể khoảng trắng")
            assertFreshRejection("Bước $submitStep")
        }
        assertFalse(loginPage.hasStoredToken(), "Bước 7: cpf_token xuất hiện")
        variants.forEachIndexed { index, password ->
            assertDeniedApi(loginApi(admin.copy(password = password)), "Bước " + (8 + index))
        }
    }

    @Test
    @Tag("TCLOG_012")
    @Tag("NegativeCase")
    @Tag("Windows")
    @DisplayName("TCLOG_012 Xác minh \"Username\" sai định dạng (không phải email đúng quy tắc) bị từ chối với cùng thông báo \"Invalid username or password.\" như đăng nhập sai, không có thông báo riêng tại ô \"Username\".")
    fun TCLOG_012() {
        val usernames = LoginNegativeData.MALFORMED_USERNAMES
        openLoginForUsernameValidation()
        usernames.forEachIndexed { index, username -> rejectUsername(username, 4 + index * 2) }
        assertFalse(loginPage.hasStoredToken(), "Bước 11: cpf_token xuất hiện")
        assertDeniedApi(loginApi(Credentials(usernames.first(), LoginNegativeData.UNREGISTERED_PASSWORD)), "Bước 12")
    }

    @Test
    @Tag("TCLOG_013")
    @Tag("EdgeCase")
    @Tag("Windows")
    @DisplayName("TCLOG_013 Xác minh biên độ dài phần trước @ của \"Username\" (5, 6, 30, 31 ký tự): ô nhận đủ chuỗi, cả 4 giá trị đều bị từ chối với thông báo \"Invalid username or password.\" (5 và 31 ký tự sai định dạng, 6 và 30 ký tự đúng định dạng nhưng tài khoản chưa có), không có thông báo riêng tại ô \"Username\".")
    fun TCLOG_013() {
        val lengths = LoginNegativeData.USERNAME_LENGTHS
        requireMissingAccounts(lengths.filterKeys { it == 6 || it == 30 }.values)
        openLoginForUsernameValidation()
        lengths.entries.forEachIndexed { index, (length, username) ->
            rejectUsername(username, 4 + index * 2, requirePost = length == 6 || length == 30)
        }
        assertFalse(loginPage.hasStoredToken(), "Bước 11: cpf_token xuất hiện")
    }

    @Test
    @Tag("TCLOG_014")
    @Tag("EdgeCase")
    @Tag("Windows")
    @DisplayName("TCLOG_014 Xác minh quy tắc ký tự phần trước @ của \"Username\" (chỉ a–z, 0–9 và dấu chấm, không 2 dấu chấm liền nhau, không bắt đầu hoặc kết thúc bằng dấu chấm): giá trị sai quy tắc bị từ chối với thông báo \"Invalid username or password.\", không có thông báo riêng tại ô \"Username\".")
    fun TCLOG_014() {
        val valid = LoginNegativeData.VALID_SINGLE_DOT
        requireMissingAccounts(listOf(valid))
        openLoginForUsernameValidation()
        LoginNegativeData.INVALID_DOTS.forEachIndexed { index, username ->
            rejectUsername(username, 4 + index * 2)
        }
        rejectUsername(valid, 12, requirePost = true)
        assertFalse(loginPage.hasStoredToken(), "Bước 12: cpf_token xuất hiện")
    }

    @Test
    @Tag("TCLOG_015")
    @Tag("NegativeCase")
    @Tag("Windows")
    @DisplayName("TCLOG_015 Xác minh bỏ trống 1 hoặc cả 2 ô thì web không gửi đăng nhập và trình duyệt hiện thông báo có sẵn tại ô trống.")
    fun TCLOG_015() {
        val admin = credentialsOf(Role.SYSTEM_ADMIN)
        openLogin()
        assertRequiredField(0, "Bước 2", loginPage::submitByClick)
        loginPage.fillUsername(admin.username)
        assertEquals(admin.username, loginPage.usernameValue(), "Bước 3: Username")
        assertEquals(0, loginPage.passwordLength(), "Bước 3: Password trống")
        assertRequiredField(1, "Bước 4", loginPage::submitByClick)
        assertEquals(admin.username, loginPage.usernameValue(), "Bước 4: giữ Username")
        loginPage.fillUsername("")
        loginPage.fillPassword(admin.password)
        assertEquals("", loginPage.usernameValue(), "Bước 5: Username trống")
        assertMasked("Bước 5")
        assertRequiredField(0, "Bước 6", loginPage::submitByEnter)
        assertFalse(loginPage.hasStoredToken(), "Bước 7: cpf_token xuất hiện")
    }

    @Test
    @Tag("TCLOG_016")
    @Tag("EdgeCase")
    @Tag("Windows")
    @DisplayName("TCLOG_016 Xác minh ô \"Password\" chỉ chứa khoảng trắng bị coi là mật khẩu sai quy tắc và ô \"Username\" chỉ chứa khoảng trắng bị coi là sai định dạng: đăng nhập bị từ chối với thông báo \"Invalid username or password.\".")
    fun TCLOG_016() {
        val admin = credentialsOf(Role.SYSTEM_ADMIN)
        openLogin()
        independently(
            {
                fillUsername(admin.username, "Bước 2")
                loginPage.fillPassword(" ".repeat(8))
                assertMasked("Bước 3")
                assertEquals(8, loginPage.passwordLength(), "Bước 3: Password có 8 ký tự")
                independently(
                    { assertFreshRejection("Bước 4") },
                    { assertTrue(loginPage.nativeValidation().none { it }, "Bước 4: có thông báo HTML5") },
                )
            },
            {
                loginPage.fillUsername(" ".repeat(3))
                assertTrue(loginPage.usernameValue().isBlank(), "Bước 5: Username hiển thị ký tự")
                loginPage.fillPassword(admin.password)
                assertMasked("Bước 6")
                independently(
                    {
                        assertFreshRejection("Bước 7")
                        assertFalse(loginPage.hasStoredToken(), "Bước 7: cpf_token xuất hiện")
                    },
                    { assertTrue(loginPage.nativeValidation().none { it }, "Bước 7: có thông báo HTML5") },
                    { assertFalse(loginPage.hasStoredToken(), "Bước 8: cpf_token xuất hiện") },
                )
            },
        )
    }

    private fun openLoginForUsernameValidation() {
        openLogin()
        loginPage.fillPassword(LoginNegativeData.UNREGISTERED_PASSWORD)
        assertMasked("Bước 2")
    }

    private fun rejectUsername(username: String, submitStep: Int, requirePost: Boolean = false) {
        fillUsername(username, "Bước " + (submitStep - 1))
        val step = "Bước $submitStep"
        if (requirePost) {
            val mark = startedRequests().size
            val response = submitLogin(step)
            assertEquals(1, observeRequests(mark, ::isLoginPost, maximum = 1).size, "$step: số POST /api/auth/login")
            assertDeniedApi(response, step)
            assertRejected(ERROR_EN, step)
        } else {
            assertFreshRejection(step)
        }
        assertFalse(loginPage.usernameHasFieldError(), "$step: có thông báo riêng tại Username")
    }

    private fun assertFreshRejection(step: String) {
        var rejected = false
        blockIfRateLimited(step, loginPage.loginStatuses { rejected = loginPage.submitAndWaitForFreshRejection(ERROR_EN) })
        assertTrue(rejected, "$step: chưa quan sát được lần từ chối mới")
        assertRejected(ERROR_EN, step)
    }

    /** Bấm đăng nhập với form chưa có dòng lỗi rồi chờ dòng lỗi hiện. */
    private fun submitForRejection(step: String) = blockIfRateLimited(step, loginPage.loginStatuses {
        loginPage.submitByClick()
        loginPage.waitUntil { loginPage.feedbackVisible(ERROR_EN) }
    })

    /** Bấm đăng nhập khi dữ liệu chắc chắn được gửi lên máy chủ, trả phản hồi của lần gửi. */
    private fun submitLogin(step: String): ApiResult =
        loginPage.loginResponse(loginPage::submitByClick).also { blockIfRateLimited(step, listOf(it.status)) }

    /** Mã 429 nghĩa là máy chủ chưa xét tài khoản, mật khẩu: không tính là từ chối, cũng không tính là đăng nhập lỗi. */
    private fun blockIfRateLimited(step: String, statuses: List<Int>) {
        if (LoginPage.TOO_MANY_REQUESTS in statuses) {
            abort<Nothing>("Blocked: $step bị giới hạn số lần đăng nhập (HTTP ${LoginPage.TOO_MANY_REQUESTS}), chạy lại sau ít nhất 1 phút")
        }
    }

    /** Danh sách tài khoản đọc bằng token System Admin lấy qua API. */
    private fun accountDirectory(): UserListSpec.Directory {
        val response = AuthApiClient().use { it.loginSystemAdmin(credentialsOf(Role.SYSTEM_ADMIN)) }
        return userDirectory(assertTokenResponse(response, "Pre-condition: đăng nhập System Admin qua API"))
    }

    private fun requireMissingAccounts(usernames: Collection<String>) {
        val users = accountDirectory()
        val admin = credentialsOf(Role.SYSTEM_ADMIN)
        assumeTrue(users.isComplete && users.find(admin.username) != null, "Blocked: danh sách tài khoản chưa được xác minh đầy đủ")
        assumeTrue(users.accounts.none { record -> usernames.any(record::matches) }, "Blocked: email kiểm thử đã có tài khoản")
    }

    private fun assertRequiredField(index: Int, step: String, submit: () -> Unit) {
        val mark = startedRequests().size
        submit()
        assertEquals(LoginPage.PATH, loginPage.currentPath(), "$step: URL")
        assertTrue(loginPage.focusedInvalidFields()[index] && loginPage.nativeValidation()[index], "$step: thiếu thông báo HTML5")
        assertTrue(observeRequests(mark, ::isLoginPost, maximum = 0).isEmpty(), "$step: có POST /api/auth/login")
    }

    private fun isLoginPost(request: NetworkRecorder.RequestStart): Boolean =
        request.path == LoginPage.LOGIN_API && request.method == "POST"

    private fun assertDeniedApi(result: ApiResult, step: String) {
        blockIfRateLimited(step, listOf(result.status))
        assertTrue(result.status in 400..499, "$step: expected 4xx, actual " + result.status)
        assertFalse(LoginResponseSpec.hasTokenField(result), "$step: phản hồi từ chối chứa token")
    }

    private fun assertLogout(tab: LoginPage, step: String, timeoutMs: Long? = null) {
        val started = System.nanoTime()
        tab.onSameTab(::NavBarPage).logout()
        val redirected = if (timeoutMs == null) tab.waitOnLoginPage() else reachedLoginWithin(tab, started, timeoutMs)
        assertTrue(redirected, "$step: không trở về /login")
        assertEquals(EN.submit, tab.submitText(), "$step: nút Sign In")
        assertEquals(listOf(EN.username, EN.password), tab.fields().map { it.label }, "$step: nhãn form")
    }

    private fun reachedLoginWithin(tab: LoginPage, started: Long, timeoutMs: Long): Boolean {
        val remaining = timeoutMs - (System.nanoTime() - started) / 1_000_000
        return remaining > 0 && tab.waitForPath(LoginPage.PATH, remaining) && tab.waitForForm()
    }

    @Test
    @Tag("TCLOG_017")
    @Tag("HappyCase")
    @Tag("Windows")
    @DisplayName("TCLOG_017 Xác minh phiên đăng nhập được giữ khi nhấn F5, mở tab mới và đóng rồi mở lại trình duyệt.")
    fun TCLOG_017() {
        val admin = credentialsOf(Role.SYSTEM_ADMIN)
        LoginBrowserProfile().use { profile ->
            val accountOnSecondTab = profile.open { tab ->
                tab.openFresh()
                assertTrue(tab.initialStorageWasClear(), "Bước 1: hồ sơ phải mới")
                assertTrue(tab.waitForForm(), "Bước 1: thiếu form")
                assertSignedIn(tab, "Bước 2", credentials = admin)
                tab.onSameTab(::NavBarPage).clickMenu(EVENTS_MENU)
                assertTrue(isAuthenticatedAt(tab, EventsPage.PATH), "Bước 3: AI Events")
                tab.reload()
                assertTrue(isAuthenticatedAt(tab, EventsPage.PATH), "Bước 4: giữ phiên khi F5")
                val second = tab.newTab()
                second.navigate(CAMERA_MANAGEMENT_PATH)
                assertTrue(isAuthenticatedAt(second, CAMERA_MANAGEMENT_PATH), "Bước 5: phiên ở tab mới")
                assertTrue(sessionToken(second, "Bước 5") == sessionToken(tab, "Bước 5"), "Bước 5: phiên không trùng")
                second.onSameTab(::NavBarPage).accountCard()
            }
            profile.open { tab ->
                tab.navigate(DASHBOARD_PATH)
                assertTrue(isAuthenticatedAt(tab, DASHBOARD_PATH), "Bước 7: giữ phiên khi mở lại Chromium")
                val token = sessionToken(tab, "Bước 8")
                val events = EventApiClient(token).use { it.list(limit = EVENT_LIMIT) }
                assertEquals(200, events.status, "Bước 9: status")
                assertTrue(SessionResponseSpec.hasEventPage(events), "Bước 9: thiếu items, total, limit hoặc offset")
                assertLogout(tab, "Bước 10")
                assertFalse(tab.hasStoredToken(), "Bước 10: còn khóa cpf_token")
            }
            val record = accountDirectory().find(admin.username)
            assertNotNull(record, "Bước 5: GET /api/users thiếu bản ghi System Admin")
            assertAll(
                "Bước 5: thẻ tài khoản trong tab mới",
                {
                    assertNotNull(record.fullName, "Bước 5: bản ghi thiếu họ tên")
                    assertEquals(record.fullName, accountOnSecondTab.fullName, "Bước 5: họ tên theo bản ghi")
                },
                { assertEquals(ADMIN_ROLE_LABEL, accountOnSecondTab.role, "Bước 5: nhóm quyền") },
            )
        }
    }

    @Test
    @Tag("TCLOG_018")
    @Tag("EnduranceTest")
    @Tag("Windows")
    @Tag("manual")
    @DisplayName("TCLOG_018 Xác minh để yên web 60 phút không thao tác rồi dùng liên tục 30 phút thì phiên không tự đăng xuất, kể cả khi web tự làm mới token.")
    fun TCLOG_018() {
        assumeTrue(EnvConfig.optional("SF_SESSION_IDLE_CONFIRMED") == "true",
            "Blocked: cần xác nhận TTL 14 ngày và máy test không ngủ bằng SF_SESSION_IDLE_CONFIRMED")
        startAdminSession("Bước 1")
        val network = observeCurrentTab().network
        val token = sessionToken(loginPage, "Bước 2")
        val unexpectedLogout = loginPage.waitUntil(Duration.ofHours(1).toMillis()) {
            loginPage.currentPath() == LoginPage.PATH || layout.sessionExpiredNoticeVisible()
        }
        assertFalse(unexpectedLogout, "Bước 3: đăng xuất hoặc báo hết phiên trong 60 phút")
        assertSignedIn(loginPage, "Bước 4", expectedPath = EventsPage.PATH) { navBar.clickMenu(EVENTS_MENU) }
        assertTrue(loginPage.onSameTab(::EventsPage).isTableVisible(), "Bước 4: thiếu bảng sự kiện")
        val started = System.nanoTime()
        for (minute in 1..30) {
            waitForSessionCheckpoint(started, minute * 60L)
            switchSessionMenu(events = minute % 2 == 0, step = 5)
        }
        assertFalse(network.basicChallenge, "Bước 5: có yêu cầu đăng nhập Basic")
        val current = sessionToken(loginPage, "Bước 6")
        log.info("{}: bước 6, token đã đổi = {}", testId, current != token)
        assertUnreadCount(current, "Bước 7")
    }

    private fun switchSessionMenu(events: Boolean, step: Int) {
        val path = if (events) EventsPage.PATH else DASHBOARD_PATH
        assertSignedIn(loginPage, "Bước $step", expectedPath = path) {
            navBar.clickMenu(if (events) EVENTS_MENU else DASHBOARD_MENU)
        }
        assertFalse(layout.sessionExpiredNoticeVisible(), "Bước $step: báo hết phiên tại $path")
    }

    @Test
    @Tag("TCLOG_019")
    @Tag("EdgeCase")
    @Tag("Windows")
    @Tag("manual")
    @DisplayName("TCLOG_019 Xác minh phiên hết hạn đúng thời hạn tính từ lúc đăng nhập (14 ngày, kiểm bằng thời hạn rút ngắn): trước hạn còn dùng được; sau hạn, tab đang mở tự về trang đăng nhập khi quay lại tab mà không hiện hộp đăng nhập của trình duyệt, F5 cũng về trang đăng nhập, API trả 401 và đăng nhập lại thì web vào lại trang đang mở trước khi hết phiên.")
    fun TCLOG_019() {
        assumeTrue(EnvConfig.optional("SF_SESSION_TTL_CONFIRMED") == "true",
            "Blocked: cần dev xác nhận TTL đã rút ngắn bằng SF_SESSION_TTL_CONFIRMED")
        val minutes = requireConfig("SF_SESSION_TTL_MINUTES").toIntOrNull() ?: 0
        assumeTrue(minutes >= 2, "Blocked: cần ít nhất hai phút để chuyển trang trước khi hết phiên")
        val admin = credentialsOf(Role.SYSTEM_ADMIN)
        openLogin()
        val network = observeCurrentTab().network
        assertSignedIn(loginPage, "Bước 1", credentials = admin)
        val started = System.nanoTime()
        log.info("{}: mốc đăng nhập {}", testId, Instant.now())
        sessionToken(loginPage, "Bước 2")
        val other = loginPage.newTab()
        other.navigate(EventsPage.PATH)
        assertTrue(isAuthenticatedAt(other, EventsPage.PATH), "Bước 3: tab B mở AI Events")
        loginPage.activateTab()
        assertTrue(isAuthenticatedAt(loginPage, DASHBOARD_PATH), "Bước 3: tab A giữ Dashboard")
        if (minutes % 2 == 1) switchSessionMenu(events = true, step = 4)
        for (minute in 1 until minutes) {
            waitForSessionCheckpoint(started, minute * 60L)
            switchSessionMenu(events = (minutes - minute) % 2 == 1, step = 4)
        }
        waitForSessionCheckpoint(started, minutes * 60L - 30)
        val token = sessionToken(loginPage, "Bước 5")
        assertUnreadCount(token, "Bước 5")
        assertEquals(0, network.unauthorizedCount, "Bước 6: có phản hồi 401 trước hạn")
        waitForSessionCheckpoint(started, minutes * 60L + 60, allowExpiry = true)
        other.activateTab()
        val tabAReturnStarted = System.nanoTime()
        loginPage.activateTab()
        assertTrue(reachedLoginWithin(loginPage, tabAReturnStarted, SESSION_END_TIMEOUT_MS), "Bước 7: tab A không tự về /login trong 10 giây")
        assertShellHidden(loginPage, "Bước 7")
        assertTrue(loginPage.onSameTab(::DashboardPage).metrics().all { it == null }, "Bước 7: còn số liệu Dashboard")
        assertFalse(loginPage.onSameTab(::EventsPage).isTableVisible(), "Bước 7: còn bảng AI Events")
        assertFalse(basicChallengeInSession(), "Bước 7: trình duyệt yêu cầu đăng nhập Basic")
        assertFalse(network.basicChallenge, "Bước 8: tab A có yêu cầu đăng nhập Basic")
        other.activateTab()
        other.watchProtectedUi()
        other.reload()
        assertTrue(other.waitOnLoginPage(), "Bước 9: tab B vẫn còn phiên")
        assertFalse(other.didShowProtectedUi(), "Bước 9: tab B đã vẽ dữ liệu bảo vệ sau F5")
        assertShellHidden(other, "Bước 9")
        assertRevoked(token, "Bước 10")
        loginPage.activateTab()
        fillLogin(admin, "Bước 11")
        assertSignedIn(loginPage, "Bước 11", expectSidebar = false, expectedPath = EventsPage.PATH)
        assertTrue(sessionToken(loginPage, "Bước 11") != token, "Bước 11: phiên mới phải khác phiên cũ")
        log.info("{}: bước 12 cần dev khôi phục TTL 14 ngày và ghi giờ xác nhận", testId)
    }

    @Test
    @Tag("TCLOG_020")
    @Tag("SecurityPermissionCase")
    @Tag("Windows")
    @DisplayName("TCLOG_020 Xác minh khi chưa đăng nhập, mở đường dẫn bất kỳ của web đều về trang đăng nhập, không lộ dữ liệu và API trả 401.")
    fun TCLOG_020() {
        val mark = apiCalls().size
        for (path in listOf(DASHBOARD_PATH, EventsPage.PATH, CAMERA_WALL_PATH, CAMERA_MANAGEMENT_PATH, USERS_PATH)) {
            assertProtectedRoute(path)
        }
        val protectedCalls = apiCalls().drop(mark).filter { entry ->
            PROTECTED_API_PREFIXES.any(entry.path::startsWith)
        }
        assertTrue(protectedCalls.all { it.status == 401 }, "Bước 6: endpoint bảo vệ trả mã ngoài 401")
        val noToken = EventApiClient(null).use { it.list(limit = EVENT_LIMIT) }
        val malformed = UserApiClient(INVALID_SESSION_TOKEN).use { it.list() }
        assertUnauthorized(noToken, "Bước 7")
        assertUnauthorized(malformed, "Bước 8")
    }

    @Test
    @Tag("TCLOG_021")
    @Tag("EdgeCase")
    @Tag("Windows")
    @DisplayName("TCLOG_021 Xác minh khi đã đăng nhập, mở đường dẫn /login thì web chuyển về Dashboard, không hiện lại trang đăng nhập.")
    fun TCLOG_021() {
        startAdminSession()
        navBar.clickMenu(EVENTS_MENU)
        assertTrue(isAuthenticatedAt(loginPage, EventsPage.PATH), "Bước 1: AI Events")
        val token = sessionToken(loginPage, "Bước 2")
        val previousCard = navBar.accountCard()
        loginPage.open()
        val sameTabRedirected = isAuthenticatedAt(loginPage, DASHBOARD_PATH)
        val second = loginPage.newTab()
        second.open()
        val newTabRedirected = isAuthenticatedAt(second, DASHBOARD_PATH)
        assertAll(
            "TCLOG_021: mở /login khi còn phiên",
            { assertTrue(sameTabRedirected) { loginRedirectFailure(loginPage, "Bước 3: cùng tab") } },
            { assertTrue(newTabRedirected) { loginRedirectFailure(second, "Bước 4: tab mới") } },
            {
                assertEquals(ADMIN_ROLE_LABEL, previousCard.role, "Bước 5: nhóm quyền")
                if (sameTabRedirected) {
                    assertEquals(previousCard, navBar.accountCard(), "Bước 5: giữ nguyên thẻ tài khoản cùng tab")
                }
                if (newTabRedirected) {
                    assertEquals(previousCard, second.onSameTab(::NavBarPage).accountCard(), "Bước 5: giữ nguyên thẻ tài khoản tab mới")
                }
            },
            { assertTrue(token == sessionToken(loginPage, "Bước 6: cùng tab"), "Bước 6: token cùng tab thay đổi") },
            { assertTrue(token == sessionToken(second, "Bước 6: tab mới"), "Bước 6: token tab mới thay đổi") },
        )
    }

    @Test
    @Tag("TCLOG_022")
    @Tag("HappyCase")
    @Tag("Windows")
    @DisplayName("TCLOG_022 Xác minh bấm icon đăng xuất ở thẻ tài khoản thì kết thúc phiên: web về trang đăng nhập, trình duyệt không còn giữ token, mở lại đường dẫn trong web vẫn về trang đăng nhập và token cũ gọi API trả 401 vì phiên đã bị thu hồi trên server.")
    fun TCLOG_022() {
        startAdminSession()
        val token = sessionToken(loginPage, "Bước 1")
        assertUnreadCount(token, "Bước 2")
        assertLogout(loginPage, "Bước 3")
        assertShellHidden(loginPage, "Bước 3")
        assertFalse(loginPage.hasNonBlankStoredToken(), "Bước 4: trình duyệt còn token")
        assertProtectedRoute(EventsPage.PATH, loginPage)
        assertRevoked(token, "Bước 6")
    }

    private fun assertRevoked(token: String, step: String) {
        val result = EventApiClient(token).use { it.unreadCount() }
        assertUnauthorized(result, step)
        assertFalse(SessionResponseSpec.hasUnreadCountField(result), "$step: còn trả số chưa đọc")
    }

    @Test
    @Tag("TCLOG_023")
    @Tag("HappyCase")
    @Tag("Windows")
    @DisplayName("TCLOG_023 Xác minh đăng xuất chủ động khi đang ở trang khác Dashboard rồi đăng nhập lại thì web vào Dashboard (/), không quay lại trang trước khi đăng xuất.")
    fun TCLOG_023() {
        val admin = startAdminSession()
        assertSignedIn(loginPage, "Bước 1", expectedPath = CAMERA_MANAGEMENT_PATH) { navBar.clickMenu(CAMERA_MANAGEMENT_MENU) }
        assertLogout(loginPage, "Bước 2", timeoutMs = SESSION_END_TIMEOUT_MS)
        fillLogin(admin, "Bước 3–4")
        val mark = visitedPaths().size
        assertSignedIn(loginPage, "Bước 5")
        assertFalse(CAMERA_MANAGEMENT_PATH in visitedPaths().drop(mark), "Bước 5: đã quay lại Camera Management")
        assertDashboardSelected("Bước 5")
    }

    @Test
    @Tag("TCLOG_024")
    @Tag("E2ECase")
    @Tag("Windows")
    @DisplayName("TCLOG_024 Xác minh đăng xuất ở 1 tab kết thúc phiên ở mọi tab của trình duyệt.")
    fun TCLOG_024() {
        startAdminSession("Bước 1")
        val events = LoginPage(openNewTab())
        val eventsNetwork = observeCurrentTab().network
        events.navigate(EventsPage.PATH)
        assertTrue(isAuthenticatedAt(events, EventsPage.PATH), "Bước 2: AI Events tab 2")
        val cameras = LoginPage(openNewTab())
        cameras.navigate(CAMERA_MANAGEMENT_PATH)
        assertTrue(isAuthenticatedAt(cameras, CAMERA_MANAGEMENT_PATH), "Bước 3: Camera Management tab 3")
        switchToTab(0)
        assertLogout(loginPage, "Bước 4", timeoutMs = SESSION_END_TIMEOUT_MS)
        val mark = eventsNetwork.startedRequests().size
        val tabSwitchStarted = System.nanoTime()
        switchToTab(1)
        events.onSameTab(::NavBarPage).clickMenuIfSignedIn(DASHBOARD_MENU)
        assertTrue(reachedLoginWithin(events, tabSwitchStarted, SECOND_TAB_REDIRECT_TIMEOUT_MS), "Bước 5: tab 2 không về /login trong 5 giây")
        assertFalse(eventsNetwork.startedRequests().drop(mark).any { it.path == EVENTS_API_PATH }, "Bước 5: tải thêm danh sách event")
        switchToTab(2)
        cameras.watchProtectedUi()
        val reloadStarted = System.nanoTime()
        cameras.reload()
        assertTrue(reachedLoginWithin(cameras, reloadStarted, SESSION_END_TIMEOUT_MS), "Bước 6: tab 3 không về /login trong 10 giây sau F5")
        assertFalse(cameras.didShowProtectedUi(), "Bước 6: tab 3 đã vẽ dữ liệu bảo vệ")
        assertFalse(cameras.hasNonBlankStoredToken(), "Bước 7: tab 3 còn token")
        assertProtectedRoute(USERS_PATH)
    }

    private fun loginRedirectFailure(tab: LoginPage, step: String, expectedPath: String = DASHBOARD_PATH): String =
        "$step: không về $expectedPath, ở /login=" + (tab.currentPath() == LoginPage.PATH) +
            ", form=" + tab.isFormVisible() + ", có token=" + tab.hasNonBlankStoredToken()

    private fun assertProtectedRoute(path: String, tab: LoginPage = loginPage.newTab()) {
        tab.watchProtectedUi()
        tab.navigate(path)
        assertTrue(tab.waitOnLoginPage(), "Đường dẫn $path không chuyển về /login")
        assertFalse(tab.didShowProtectedUi(), "Đường dẫn $path đã vẽ giao diện bảo vệ trước khi chuyển")
        assertShellHidden(tab, path)
    }

    private fun assertUnauthorized(result: ApiResult, step: String) {
        assertEquals(401, result.status, "$step: expected 401")
        assertFalse(SessionResponseSpec.hasPrivateData(result), "$step: phản hồi có dữ liệu được bảo vệ")
    }

    private fun assertUnreadCount(token: String, step: String) {
        val result = EventApiClient(token).use { it.unreadCount() }
        assertEquals(200, result.status, "$step: status unread-count")
        assertTrue(SessionResponseSpec.hasUnreadCount(result), "$step: body thiếu count dạng số")
    }

    private fun waitForSessionCheckpoint(started: Long, seconds: Long, allowExpiry: Boolean = false) {
        val remainingMs = (seconds * 1_000 - (System.nanoTime() - started) / 1_000_000).coerceAtLeast(1)
        val expiredEarly = loginPage.waitUntil(remainingMs) {
            !allowExpiry && (loginPage.currentPath() == LoginPage.PATH || layout.sessionExpiredNoticeVisible())
        }
        assertFalse(expiredEarly, "Phiên chuyển về /login trước mốc kiểm tra")
    }

    private fun sessionToken(tab: LoginPage, step: String): String {
        val token = tab.storedSessionToken()
        assertNotNull(token, "$step: cpf_token không có giá trị")
        return token
    }

    private fun startAdminSession(step: String = "Pre-condition"): Credentials {
        val admin = credentialsOf(Role.SYSTEM_ADMIN)
        openLogin()
        fillLogin(admin, step)
        assertSignedIn(loginPage, step)
        return admin
    }

    private fun assertDashboardSelected(step: String) {
        assertTrue(loginPage.waitUntil(2_000) { navBar.menuBackground(DASHBOARD_MENU).matches(NavBarPage.ACTIVE_BG) },
            "$step: Dashboard không có nền xanh")
    }

    private fun assertShellHidden(tab: LoginPage, step: String) {
        assertFalse(tab.onSameTab(::NavBarPage).isSidebarShown() || tab.onSameTab(::LayoutPage).isBellVisible(), "$step: còn sidebar hoặc chuông")
    }

    @Test
    @Tag("TCLOG_025")
    @Tag("SecurityPermissionCase")
    @Tag("Windows")
    @DisplayName("TCLOG_025 Xác minh mật khẩu chỉ gửi bằng POST (trên web chính thức là qua HTTPS), không xuất hiện trong URL, Console và phản hồi API.")
    fun TCLOG_025() {
        val manager = credentialsOf(Role.FARM_MANAGER)
        val traffic = loginPage.inspectLoginTraffic(manager.password) {
            openLogin()
            fillLogin(manager, "Bước 3–4")
            lateinit var response: ApiResult
            assertSignedIn(loginPage, "Bước 5") { response = loginPage.loginResponse(loginPage::submitByClick) }
            assertFalse(loginPage.addressContains(manager.username) || loginPage.addressContains(manager.password), "Bước 5: URL chứa thông tin đăng nhập")
            assertFalse(LoginResponseSpec.hasPasswordOrHash(response) || response.body.contains(manager.password),
                "Bước 7: phản hồi đăng nhập chứa dữ liệu mật khẩu")
        }
        assertEquals(1, traffic.loginPosts, "Bước 6: số POST /api/auth/login")
        if (URI.create(EnvConfig.baseUrl).scheme.equals(HTTPS_SCHEME, ignoreCase = true)) {
            assertTrue(traffic.loginHttps, "Bước 6: POST đăng nhập phải dùng HTTPS")
        } else {
            log.info("{}: web test dùng HTTP", testId)
        }
        assertTrue(traffic.loginBodyHasPassword, "Bước 7: POST thiếu mật khẩu trong body")
        assertFalse(traffic.incomplete, "Bước 8: dữ liệu quan sát network chưa đầy đủ")
        assertFalse(traffic.requestLeak || traffic.responseLeak, "Bước 8: quan sát thấy mật khẩu ngoài body của POST đăng nhập")
        assertFalse(traffic.consoleLeak, "Bước 9: Console chứa mật khẩu")
        assertFalse(traffic.consoleLoginBody, "Bước 9: Console chứa cấu trúc body đăng nhập")
        assertTrue(loginPage.hasNonBlankStoredToken(), "Bước 10: thiếu cpf_token")
        assertFalse(loginPage.browserStorageContains(manager.password), "Bước 10: browser storage chứa mật khẩu")
        val response = loginApi(manager)
        assertTokenResponse(response, "Bước 11")
        assertFalse(LoginResponseSpec.hasPasswordOrHash(response) || response.body.contains(manager.password),
            "Bước 11: API trả dữ liệu mật khẩu")
    }

    @Test
    @Tag("TCLOG_026")
    @Tag("SecurityPermissionCase")
    @Tag("Windows")
    @DisplayName("TCLOG_026 Xác minh 2 ô đăng nhập chịu được chuỗi đặc biệt (chuỗi kiểu SQL injection, thẻ script, chuỗi 300 ký tự) mà không đăng nhập được, không chạy mã và không lỗi máy chủ.")
    fun TCLOG_026() {
        openLogin()
        val consoleCleanOnOpen = consoleErrors().isEmpty() && pageErrors().isEmpty()
        val values = LoginNegativeData.UNUSUAL_LOGIN_INPUTS
        val uiChecks = values.mapIndexed { index, value ->
            { assertUnusualLoginInput(value, inputStep = 2 + index * 2) }
        }
        val apiChecks = values.mapIndexed { index, value ->
            {
                val step = "Bước " + (9 + index)
                val response = loginApi(Credentials(value, value))
                assertDeniedApi(response, step)
                assertFalse(LoginResponseSpec.hasInternalError(response), "$step: API lộ thông tin lỗi nội bộ")
            }
        }
        independently(
            { assertTrue(consoleCleanOnOpen, "Bước 1: Console có lỗi trước khi nhập") },
            *uiChecks.toTypedArray(),
            { assertTrue(pageErrors().isEmpty(), "Bước 8: có lỗi JavaScript chưa xử lý") },
            *apiChecks.toTypedArray(),
        )
    }

    private fun assertUnusualLoginInput(value: String, inputStep: Int) {
        openLogin()
        val entered = "Bước $inputStep"
        val submitted = "Bước " + (inputStep + 1)
        var statuses = emptyList<Int>()
        val dialogs = loginPage.observeDialogs {
            fillLogin(Credentials(value, value), entered)
            assertTrue(loginPage.passwordMatches(value), "$entered: Password không nhận đủ dữ liệu")
            assertTrue(loginPage.formFitsCard(), "$entered: thẻ đăng nhập bị vỡ")
            statuses = loginPage.loginStatuses {
                loginPage.submitByClick()
                loginPage.waitUntil { loginPage.feedbackVisible(ERROR_EN) }
            }
        }
        independently(
            {
                blockIfRateLimited(submitted, statuses)
                assertRejected(ERROR_EN, submitted)
            },
            { assertEquals(0, dialogs, "$submitted: xuất hiện hộp thoại") },
            { assertFalse(loginPage.usernameHasFieldError(), "$submitted: có thông báo riêng ở Username") },
            { assertFalse(loginPage.hasStoredToken(), "$submitted: xuất hiện token phiên") },
        )
    }

    @Test
    @Tag("TCLOG_031")
    @Tag("EdgeCase")
    @Tag("Windows")
    @DisplayName("TCLOG_031 Xác minh ô \"Username\" tự bỏ khoảng trắng ở đầu và cuối: Username đúng có thêm khoảng trắng ở 2 đầu vẫn đăng nhập được như khi nhập đúng.")
    fun TCLOG_031() {
        val manager = credentialsOf(Role.FARM_MANAGER)
        openLogin()
        val padded = "  ${manager.username}  "
        loginPage.fillUsername(padded)
        assertTrue(loginPage.usernameValue() == padded && !loginPage.usernameHasFieldError(),
            "Bước 2: Username bị thay đổi hoặc báo lỗi")
        loginPage.fillPassword(manager.password)
        assertMasked("Bước 3", loginPage)
        val mark = startedRequests().size
        lateinit var response: ApiResult
        assertSignedIn(loginPage, "Bước 4") { response = loginPage.loginResponse(loginPage::submitByClick) }
        assertEquals(FARM_MANAGER_ROLE_LABEL, navBar.accountCard().role, "Bước 4: nhóm quyền")
        assertEquals(1, observeRequests(mark, ::isLoginPost, maximum = 1).size, "Bước 5: số POST đăng nhập")
        assertTokenResponse(response, "Bước 5")
        sessionToken(loginPage, "Bước 6")
        assertLogout(loginPage, "Bước 7", timeoutMs = SESSION_END_TIMEOUT_MS)
        assertFalse(loginPage.hasStoredToken(), "Bước 7: chưa xóa khóa cpf_token")
    }

    @Test
    @Tag("TCLOG_032")
    @Tag("partial")
    @Tag("manual")
    @Tag("HappyCase")
    @Tag("Windows")
    @DisplayName("TCLOG_032 Xác minh trình duyệt lưu được tên đăng nhập, mật khẩu khi người dùng chọn lưu, và sau khi đăng xuất trang đăng nhập điền sẵn được thông tin đã lưu để đăng nhập lại.")
    fun TCLOG_032() {
        startAdminSession("Bước 2")
        assertLogout(loginPage, "Bước 7")
        assertTrue(loginPage.autocompleteValues().none { it.equals(AUTOCOMPLETE_OFF, ignoreCase = true) },
            "Bước 7: Username hoặc Password có autocomplete=off")
    }

    @Test
    @Tag("TCLOG_033")
    @Tag("partial")
    @Tag("manual")
    @Tag("E2ECase")
    @Tag("Windows")
    @DisplayName("TCLOG_033 Xác minh đăng nhập lần đầu bằng mật khẩu khởi tạo thì web yêu cầu đổi mật khẩu trước khi vào hệ thống, đổi xong mới dùng được các trang.")
    fun TCLOG_033() {
        qaOrigin()
        val email = FirstLoginData.usernameFor(runId)
        val account = Credentials(email, requireConfig("SF_TCLOG_INITIAL_PASS"))
        val checkpoints = InstallationCheckpoints(Path.of(requireConfig(CHECKPOINTS_KEY)), testId)
        val owned = CreatedUsers()
        fun accounts() = userDirectory().also {
            assertTrue(it.isComplete, "Bước 7: API phải trả đủ tài khoản")
        }.accounts
        owned.before(email, accounts(), 1)
        fun remove() {
            val admin = UserManagementPage(newSecondSession(Role.SYSTEM_ADMIN))
            admin.navigate(UserManagementPage.PATH)
            assertTrue(admin.waitForRows(SIGN_IN_TIMEOUT_MS), "Bước 7: System Admin mở User Management")
            owned.remove(admin, email, 7, ::accounts)
        }
        onTeardown("Bước 7: dọn tài khoản thử") {
            val left = runCatching {
                if (owned.pending.isNotEmpty() && accounts().any { it.matches(email) }) remove()
                accounts().any { it.matches(email) }
            }.getOrDefault(true)
            if (left) checkpoints.request("accounts-to-remove", listOf(email))
        }
        val request = checkpoints.request("operator-created", listOf(email, OPERATOR_ROLE_LABEL, "Chưa đăng nhập lần nào"))
        checkpoints.await(request) ?: blocked(1, "System Admin chưa xác nhận tạo tài khoản thử")
        val records = accounts()
        assertTrue(records.singleOrNull { it.email == email }?.role == OPERATOR_ROLE_LABEL, "Bước 1: cần Operator vừa tạo")
        owned.record(email, records, 1)
        openLogin()
        assertPasswordChangeRequired(account)
        val (title, button) = devList("SF_FIRST_CHANGE", 3, 2)
        val error = requireConfig("SF_FIRST_CHANGE_ERROR")
        loginPage.submitNewPassword(com.nextrobotics.swinefarm.data.fixture.AccountFormData.LETTERS_ONLY, button)
        assertTrue(loginPage.waitUntil { loginPage.changeScreen(title) && loginPage.feedbackVisible(error) },
            "Bước 3: báo quy tắc còn thiếu và giữ màn đổi mật khẩu")
        val changed = account.copy(password = temporaryPassword())
        loginPage.submitNewPassword(changed.password, button)
        assertTrue(loginPage.waitForPath(DASHBOARD_PATH) && navBar.waitForSidebar() && navBar.accountCard().role == OPERATOR_ROLE_LABEL,
            "Bước 4: Dashboard và thẻ tài khoản Operator")
        independently(
            {
                assertLogout(loginPage, "Bước 5")
                assertSignedIn(loginPage, "Bước 5", credentials = changed)
                assertFalse(loginPage.changeScreen(title), "Bước 5: không đổi mật khẩu lần nữa")
            },
            {
                val rejected = loginApi(account)
                assertDeniedApi(rejected, "Bước 6")
                assertEquals(loginApi(wrongAdminCredentials()).status, rejected.status, "Bước 6: mã lỗi như đăng nhập sai")
            },
            { remove() },
        )
    }

    @Test
    @Tag("TCLOG_034")
    @Tag("partial")
    @Tag("manual")
    @Tag("E2ECase")
    @Tag("Windows")
    @DisplayName("TCLOG_034 Xác minh người dùng tự đổi được mật khẩu của mình ở thẻ tài khoản và các phiên đăng nhập cũ hết hiệu lực sau khi đổi.")
    fun TCLOG_034() {
        val account = Credentials(requireConfig("SF_TCLOG_SELF_USER"), requireConfig("SF_TCLOG_SELF_PASS"))
        if (Role.entries.any { EnvConfig.optional(it.userKey).equals(account.username, ignoreCase = true) }) {
            blocked(1, "SF_TCLOG_SELF_USER phải là tài khoản dùng riêng, khác 4 tài khoản dùng chung")
        }
        if (!PASSWORD_RULE.matches(account.password)) {
            blocked(1, "SF_TCLOG_SELF_PASS phải có 8–32 ký tự gồm chữ, số, ký hiệu để đổi về được ở bước 7")
        }
        openLogin()
        assertSignedIn(loginPage, "Pre-condition, cửa sổ 1", credentials = account)
        assertEquals(OPERATOR_ROLE_LABEL, navBar.accountCard().role, "Pre-condition: nhóm quyền của tài khoản thử")
        val second = LoginPage(openIsolatedTab()).open()
        assertTrue(second.waitForForm(), "Pre-condition, cửa sổ 2: thiếu form đăng nhập")
        assertSignedIn(second, "Pre-condition, cửa sổ 2", credentials = account)
        assertUnreadCount(sessionToken(second, "Pre-condition, cửa sổ 2"), "Pre-condition, cửa sổ 2")
        blocked(1, "chưa có chức năng đổi mật khẩu ở thẻ tài khoản, dev cần cung cấp vị trí và chữ. Chưa đổi mật khẩu nào")
    }

    /** Mật khẩu khởi tạo đúng nhưng chưa đổi: web chưa cho vào Dashboard và /events. */
    private fun assertPasswordChangeRequired(account: Credentials) {
        val title = devList("SF_FIRST_CHANGE", 1, 2).first()
        independently(
            {
                fillLogin(account, "Bước 1")
                val response = submitLogin("Bước 1")
                assertTrue(response.status < 500, "Bước 1: máy chủ trả " + response.status)
                // Chờ hết giờ để sidebar tải chậm không bị tính là chưa vào web.
                loginPage.waitUntil(SIGN_IN_TIMEOUT_MS) { shellVisible() || loginPage.feedbackVisible(ERROR_EN) }
                assertFalse(loginPage.feedbackVisible(ERROR_EN), "Bước 1: tài khoản thử hoặc mật khẩu khởi tạo bị từ chối")
                assertFalse(shellVisible(), "Bước 1: vào thẳng web, không yêu cầu đổi mật khẩu")
                assertTrue(loginPage.changeScreen(title) && loginPage.currentPath() != DASHBOARD_PATH, "Bước 1: yêu cầu đổi mật khẩu")
            },
            {
                loginPage.watchProtectedUi()
                loginPage.navigate(EventsPage.PATH)
                loginPage.waitUntil(SIGN_IN_TIMEOUT_MS) { loginPage.isFormVisible() || shellVisible() }
                assertFalse(loginPage.didShowProtectedUi(), "Bước 2: mở được /events khi chưa đổi mật khẩu")
                assertTrue(loginPage.changeScreen(title), "Bước 2: vẫn yêu cầu đổi mật khẩu")
            },
        )
    }

    private fun shellVisible(): Boolean = navBar.isSidebarShown() || layout.isBellVisible()

    private var openedLogin = false

    private fun openLogin() {
        loginPage.setViewport(VIEWPORT_WIDTH, VIEWPORT_HEIGHT)
        if (!openedLogin) {
            loginPage.openFresh()
            assertTrue(loginPage.initialStorageWasClear(), "Trước khi app tải, storage phải chưa có cpf_token và cpf_lang")
            openedLogin = true
        } else {
            loginPage.open()
        }
        assertEquals(LoginPage.PATH, loginPage.currentPath(), "Bước 1: đường dẫn")
        assertTrue(loginPage.waitForForm(), "Bước 1: form đăng nhập không hiển thị")
        val card = loginPage.cardBox()
        assertNotNull(card, "Bước 1: thiếu thẻ đăng nhập")
        assertTrue(near(card.x + card.width / 2, VIEWPORT_WIDTH / 2.0, 2.0), "Bước 1: thẻ nằm giữa theo chiều ngang")
        assertTrue(near(card.y + card.height / 2, VIEWPORT_HEIGHT / 2.0, CARD_VERTICAL_TOLERANCE), "Bước 1: thẻ nằm giữa theo chiều dọc")
        assertEquals("", loginPage.usernameValue(), "Bước 1: Username phải trống")
        assertEquals(0, loginPage.passwordLength(), "Bước 1: Password phải trống")
        assertEquals(EN.submit, loginPage.submitText(), "Bước 1: nút Sign In")
    }

    private fun fillLogin(credentials: Credentials, step: String = "Bước 2–3", tab: LoginPage = loginPage) {
        fillUsername(credentials.username, step, tab)
        tab.fillPassword(credentials.password)
        assertMasked(step, tab)
    }

    private fun fillUsername(username: String, step: String, tab: LoginPage = loginPage) {
        tab.fillUsername(username)
        assertTrue(tab.usernameValue() == username, "$step: chuỗi Username")
    }

    private fun assertMasked(step: String, tab: LoginPage = loginPage) {
        assertEquals(PASSWORD_INPUT_TYPE, tab.fields()[1].type, "$step: kiểu input Password")
        assertTrue(tab.passwordLength() > 0, "$step: chưa có dữ liệu trong Password")
    }

    private fun isAuthenticatedAt(tab: LoginPage, path: String): Boolean =
        tab.waitForPath(path, SIGN_IN_TIMEOUT_MS) &&
            tab.onSameTab(::LayoutPage).waitForBell(SIGN_IN_TIMEOUT_MS) && !tab.isFormVisible()

    private fun assertSignedIn(
        tab: LoginPage,
        step: String,
        credentials: Credentials? = null,
        expectSidebar: Boolean = true,
        expectedPath: String = DASHBOARD_PATH,
        submit: () -> Unit = tab::submitByClick,
    ) {
        credentials?.let { fillLogin(it, step, tab) }
        var reached = false
        val statuses = tab.loginStatuses {
            val started = System.nanoTime()
            submit()
            val remaining = SIGN_IN_TIMEOUT_MS - (System.nanoTime() - started) / 1_000_000
            reached = remaining > 0 && tab.waitForPath(expectedPath, remaining)
        }
        blockIfRateLimited(step, statuses)
        assertTrue(reached) {
            loginRedirectFailure(tab, "$step: quá 10 giây", expectedPath)
        }
        assertTrue(tab.onSameTab(::LayoutPage).waitForBell(), "$step: không có chuông")
        if (expectSidebar) {
            assertTrue(tab.onSameTab(::NavBarPage).waitForSidebar(), "$step: không có sidebar")
        }
        assertFalse(tab.isFormVisible(), "$step: còn thẻ đăng nhập")
        assertFalse(tab.feedbackVisible(ERROR_EN) || tab.feedbackVisible(ERROR_VI), "$step: còn thông báo lỗi đăng nhập")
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

    private fun assertTokenResponse(result: ApiResult, step: String): String {
        blockIfRateLimited(step, listOf(result.status))
        assertEquals(200, result.status, "$step: status đăng nhập qua API")
        val token = LoginResponseSpec.tokenField(result)
        assertNotNull(token, "$step: thiếu trường token có giá trị")
        assertEquals(API_TOKEN_FIELD, token.path, "$step: tên trường token")
        log.info("{} {}: trường token {}", testId, step, token.path)
        return token.value
    }

    private fun rejectedDetail(result: ApiResult, step: String): String {
        blockIfRateLimited(step, listOf(result.status))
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
        private const val SIGN_IN_TIMEOUT_MS = 10_000L
        private const val SESSION_END_TIMEOUT_MS = 10_000L
        private const val SECOND_TAB_REDIRECT_TIMEOUT_MS = 5_000L
        private const val DASHBOARD_PATH = "/"
        private const val CAMERA_WALL_PATH = "/camera-wall"
        private const val CAMERA_MANAGEMENT_PATH = "/camera-management"
        private const val USERS_PATH = "/users"
        private const val DASHBOARD_MENU = "Dashboard"
        private const val EVENTS_MENU = "AI Events"
        private const val CAMERA_MANAGEMENT_MENU = "Camera Management"
        private const val ADMIN_ROLE_LABEL = "System Admin"
        private const val FARM_MANAGER_ROLE_LABEL = "Farm Manager"
        private const val OPERATOR_ROLE_LABEL = "Operator"
        private const val CHECKPOINTS_KEY = "SF_TCLOG_CHECKPOINTS"
        private const val LANG_EN = "EN"
        private const val LANG_VI = "VI"
        private const val FLAG_EN = "🇬🇧 EN"
        private const val FLAG_VI = "🇻🇳 VI"
        private const val AUTOCOMPLETE_OFF = "off"
        private const val PASSWORD_INPUT_TYPE = "password"
        private const val HTTPS_SCHEME = "https"
        private const val API_TOKEN_FIELD = "token"
        private const val EVENT_LIMIT = 50
        private const val EVENTS_API_PATH = "/api/events"
        private val PROTECTED_API_PREFIXES = listOf("/api/dashboard", EVENTS_API_PATH, "/api/cameras", "/api/users")
        private const val INVALID_SESSION_TOKEN = "abc.def.ghi"
        private const val CARD_VERTICAL_TOLERANCE = 45.0
        private const val VIEWPORT_WIDTH = 1440
        private const val VIEWPORT_HEIGHT = 900
        private const val PRODUCT = "CP Swine Farm System"
        private const val COPYRIGHT = "© 2026 CP Swine Farm System"
        private const val FOOTER_EN = "Enterprise Biosecurity Monitoring System"
        private const val FOOTER_VI = "Hệ thống giám sát an toàn sinh học doanh nghiệp"
        private const val OPAQUE_ALPHA = 255
        private const val ERROR_BORDER_COLOR = "#FF6467"
        private const val ERROR_BACKGROUND_COLOR = "#FEF2F2"
        private const val ERROR_TEXT_COLOR = "#E7000B"
        private const val ERROR_EN = "Invalid username or password."
        private const val ERROR_VI = "Sai tên đăng nhập hoặc mật khẩu."
        private val EN = Labels("Username", "Enter your username", "Password", "Enter your password", "Sign In")
        private val VI = Labels("Tên đăng nhập", "Nhập tên đăng nhập", "Mật khẩu", "Nhập mật khẩu", "Đăng nhập")
        private val PASSWORD_RULE = Regex("(?=.*[A-Za-z])(?=.*\\d)(?=.*[^A-Za-z0-9\\s]).{8,32}")
        private val FORBIDDEN_LINKS = Regex("forgot|sign\\s*up|register|quên mật khẩu|đăng ký", RegexOption.IGNORE_CASE)
    }
}
