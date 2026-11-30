package com.nextrobotics.swinefarm.pages.common

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.TimeoutError
import com.microsoft.playwright.options.AriaRole
import com.nextrobotics.swinefarm.core.base.BasePage
import com.nextrobotics.swinefarm.core.config.Credentials
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.utils.NetworkRecorder
import java.util.function.Predicate
import java.util.regex.Pattern

/** Trang `/login`. */
class LoginPage(tab: Page? = null) : BasePage(tab) {

    fun open(): LoginPage {
        navigate(PATH)
        return this
    }

    /** Điền tài khoản và gửi: bấm nút "Sign in" / "Đăng nhập", không có nút thì nhấn Enter. Không chờ chuyển trang. */
    fun login(credentials: Credentials) {
        usernameInput().fill(credentials.username)
        passwordInput().fill(credentials.password)
        val submit = submitButton()
        if (submit.count() > 0) submit.first().click() else passwordInput().press("Enter")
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

    // Locator giả định theo TC, kiểm lại khi chạy lần đầu.
    private fun usernameInput(): Locator = page.getByRole(AriaRole.TEXTBOX).first()

    private fun passwordInput(): Locator = page.locator("input[type=password]").first()

    private fun submitButton(): Locator =
        page.getByRole(AriaRole.BUTTON, Page.GetByRoleOptions().setName(SUBMIT_NAME))

    companion object {
        const val PATH = "/login"
        private val SUBMIT_NAME: Pattern = Pattern.compile("^(sign in|đăng nhập)$", Pattern.CASE_INSENSITIVE)
    }
}
