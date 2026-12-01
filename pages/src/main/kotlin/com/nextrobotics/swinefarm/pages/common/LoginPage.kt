package com.nextrobotics.swinefarm.pages.common

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.Response
import com.microsoft.playwright.TimeoutError
import com.microsoft.playwright.options.AriaRole
import com.nextrobotics.swinefarm.core.base.BasePage
import com.nextrobotics.swinefarm.core.config.Credentials
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.driver.DriverManager
import com.nextrobotics.swinefarm.core.utils.NetworkRecorder
import java.util.function.Predicate
import java.util.regex.Pattern

/** Trang `/login`. */
class LoginPage(tab: Page? = null) : BasePage(tab) {

    fun open(): LoginPage {
        navigate(PATH)
        return this
    }

    /**
     * Điền tài khoản và gửi: bấm nút "Sign in" / "Đăng nhập", không có nút thì nhấn Enter; chờ response
     * `POST /api/auth/login`. Không chờ chuyển trang. Trace không ghi đoạn này để không lưu mật khẩu.
     */
    fun login(credentials: Credentials) {
        DriverManager.withoutTracing(page.context()) {
            usernameInput().fill(credentials.username)
            passwordInput().fill(credentials.password)
            val submit = submitButton()
            try {
                page.waitForResponse(
                    Predicate<Response> { it.url().contains(LOGIN_API) },
                    Page.WaitForResponseOptions().setTimeout(EnvConfig.defaultTimeoutMs.toDouble()),
                ) { if (submit.count() > 0) submit.first().click() else passwordInput().press("Enter") }
            } catch (_: TimeoutError) {
                // Không có response đăng nhập (form chặn ở phía trình duyệt); bước sau tự kiểm kết quả
            }
        }
    }

    /** Đăng nhập rồi chờ rời khỏi `/login`; false khi vẫn ở `/login` sau [timeoutMs]. */
    fun loginAndWait(credentials: Credentials, timeoutMs: Number = EnvConfig.defaultTimeoutMs): Boolean {
        login(credentials)
        return try {
            page.waitForURL(
                Predicate<String> { NetworkRecorder.pathOf(it) != PATH },
                Page.WaitForURLOptions().setTimeout(timeoutMs.toDouble()),
            )
            true
        } catch (_: TimeoutError) {
            false
        }
    }

    /** true khi form đăng nhập (ô mật khẩu) hiện ra trong [timeoutMs]. */
    fun isDisplayed(timeoutMs: Number = EnvConfig.defaultTimeoutMs): Boolean = appears(passwordInput(), timeoutMs)

    /** true khi ô có nhãn hoặc placeholder [name] (ví dụ "Username", "Password") hiển thị. */
    fun isFieldVisible(name: String): Boolean {
        val f = page.getByLabel(name, Page.GetByLabelOptions().setExact(true))
            .or(page.getByPlaceholder(name, Page.GetByPlaceholderOptions().setExact(true)))
            .or(page.getByText(name, Page.GetByTextOptions().setExact(true))).first()
        return f.count() > 0 && f.isVisible
    }

    /** true khi nút "Sign In" / "Đăng nhập" hiển thị. */
    fun isSubmitVisible(): Boolean = submitButton().first().let { it.count() > 0 && it.isVisible }

    // Locator theo aria snapshot: textbox "Username" (ô đầu), textbox "Password" (type=password), button "Sign In".
    // Ô mật khẩu tìm theo type để dùng được cả khi nhãn đổi theo ngôn ngữ.
    private fun usernameInput(): Locator = page.getByRole(AriaRole.TEXTBOX).first()

    private fun passwordInput(): Locator = page.locator("input[type=password]").first()

    private fun submitButton(): Locator =
        page.getByRole(AriaRole.BUTTON, Page.GetByRoleOptions().setName(SUBMIT_NAME))

    companion object {
        const val PATH = "/login"
        private const val LOGIN_API = "/api/auth/login"
        private val SUBMIT_NAME: Pattern = Pattern.compile("^(sign in|đăng nhập)$", Pattern.CASE_INSENSITIVE)
    }
}
