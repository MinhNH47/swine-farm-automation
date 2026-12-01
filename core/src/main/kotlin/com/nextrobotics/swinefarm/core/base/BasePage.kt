package com.nextrobotics.swinefarm.core.base

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.TimeoutError
import com.microsoft.playwright.options.BoundingBox
import com.microsoft.playwright.options.LoadState
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.driver.DriverManager
import com.nextrobotics.swinefarm.core.utils.CssColor
import com.nextrobotics.swinefarm.core.utils.NetworkRecorder
import java.util.function.Predicate

/**
 * Lớp nền cho page object. Page object không chứa assertion: hàm trả giá trị để test khẳng định.
 *
 * @param tab tab cố định (ví dụ tab của tài khoản thứ 2); null thì dùng tab hiện tại của session.
 */
abstract class BasePage(private val tab: Page? = null) {

    protected val page: Page get() = tab ?: DriverManager.page

    // ── Điều hướng ────────────────────────────────────────────────────────────

    /** Mở [path] tương đối với `SF_URL`, ví dụ `/events`. */
    fun navigate(path: String) {
        page.navigate(EnvConfig.baseUrl + (if (path.startsWith("/")) path else "/$path"))
        page.waitForLoadState(LoadState.LOAD)
    }

    fun currentPath(): String = NetworkRecorder.pathOf(page.url())

    /** Chờ path bằng [path]; false khi hết giờ. */
    fun waitForPath(path: String, timeoutMs: Number = EnvConfig.defaultTimeoutMs): Boolean =
        try {
            page.waitForURL(
                Predicate<String> { NetworkRecorder.pathOf(it) == path },
                Page.WaitForURLOptions().setTimeout(timeoutMs.toDouble()),
            )
            true
        } catch (_: TimeoutError) {
            false
        }

    fun reload() {
        page.reload()
    }

    // ── Trình duyệt ───────────────────────────────────────────────────────────

    fun localStorageItem(key: String): String? = page.evaluate("k => window.localStorage.getItem(k)", key) as String?

    fun hasHorizontalScroll(): Boolean =
        page.evaluate("() => document.documentElement.scrollWidth > window.innerWidth") as Boolean

    // ── Đo phần tử ────────────────────────────────────────────────────────────

    /** Màu thuộc tính CSS [prop] (`background-color`, `color`…) của [locator]. */
    fun colorOf(locator: Locator, prop: String): CssColor.Rgba = CssColor.of(locator, prop)

    /** Màu nền nhìn thấy (đi lên phần tử cha tới khi gặp nền không trong suốt). */
    fun effectiveBackground(locator: Locator): CssColor.Rgba = CssColor.effectiveBackground(locator)

    /** Vị trí, kích thước (px); null khi phần tử không hiển thị. */
    fun boxOf(locator: Locator): BoundingBox? = locator.boundingBox()

    // ── Thao tác chung ────────────────────────────────────────────────────────

    /**
     * Chờ tới khi [condition] đúng, tối đa [timeoutMs], trên tab của page object này.
     * Playwright vẫn xử lý sự kiện trong lúc chờ. Trả false khi hết giờ.
     */
    protected fun waitUntil(timeoutMs: Number = EnvConfig.defaultTimeoutMs, condition: () -> Boolean): Boolean =
        try {
            page.waitForCondition({ condition() }, Page.WaitForConditionOptions().setTimeout(timeoutMs.toDouble()))
            true
        } catch (_: TimeoutError) {
            false
        }

    /** Chờ [condition] đúng trên tab của page object này, tối đa [timeoutMs]; false khi hết giờ. */
    fun waitUntilTrue(timeoutMs: Number = EnvConfig.defaultTimeoutMs, condition: () -> Boolean): Boolean =
        waitUntil(timeoutMs, condition)

    /** true khi [locator] hiện ra trong [timeoutMs]. */
    protected fun appears(locator: Locator, timeoutMs: Number = EnvConfig.defaultTimeoutMs): Boolean =
        try {
            locator.waitFor(Locator.WaitForOptions().setTimeout(timeoutMs.toDouble()))
            true
        } catch (_: TimeoutError) {
            false
        }
}
