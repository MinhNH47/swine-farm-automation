package com.nextrobotics.swinefarm.core.base

import com.google.gson.JsonObject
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

    /** Tạo page object khác giữ đúng tab hiện tại của page object này. */
    fun <T : BasePage> onSameTab(create: (Page) -> T): T = create(page)

    // ── Điều hướng ────────────────────────────────────────────────────────────

    /** Mở [path] tương đối với `SF_URL`, ví dụ `/events`. */
    fun navigate(path: String) {
        page.navigate(EnvConfig.baseUrl + (if (path.startsWith("/")) path else "/$path"))
        page.waitForLoadState(LoadState.LOAD)
    }

    fun currentPath(): String = NetworkRecorder.pathOf(page.url())

    /** Chờ path bằng [path]; false khi hết giờ. */
    fun waitForPath(path: String, timeoutMs: Number = EnvConfig.defaultTimeoutMs): Boolean =
        waitForUrlPath(timeoutMs) { it == path }

    fun reload() {
        page.reload()
    }

    /** Ctrl+Shift+R trên Chromium: bỏ qua cache trong lúc tải lại tab hiện tại. */
    fun hardReload() {
        val session = page.context().newCDPSession(page)
        try {
            val options = JsonObject().apply { addProperty("cacheDisabled", true) }
            session.send("Network.setCacheDisabled", options)
            reload()
        } finally {
            session.detach()
        }
    }

    // ── Trình duyệt ───────────────────────────────────────────────────────────

    fun setViewport(width: Int, height: Int) {
        page.setViewportSize(width, height)
    }

    fun reopenWithTimezone(timezone: String) {
        val path = currentPath()
        DriverManager.reopenAtTimezone(timezone)
        navigate(path)
    }

    fun browserUtcOffsetMinutes(): Int = (page.evaluate("() => -new Date().getTimezoneOffset()") as Number).toInt()

    fun localStorageItem(key: String): String? = page.evaluate("k => window.localStorage.getItem(k)", key) as String?

    fun setLocalStorageItem(key: String, value: String?) {
        page.evaluate("(args) => { const [key, value] = args; if (value == null) localStorage.removeItem(key); else localStorage.setItem(key, value); }",
            listOf(key, value))
    }

    fun documentIdentity(): Double = (page.evaluate("() => performance.timeOrigin") as Number).toDouble()

    fun browserLocale(): String = page.evaluate("() => navigator.language") as String

    fun hasHorizontalScroll(): Boolean =
        page.evaluate("() => document.documentElement.scrollWidth > window.innerWidth") as Boolean

    // ── Chờ ───────────────────────────────────────────────────────────────────

    /**
     * Chờ tới khi [condition] đúng trên tab của page object này, tối đa [timeoutMs]; false khi hết giờ.
     * Playwright vẫn xử lý sự kiện trong lúc chờ (khác `Thread.sleep`, PB-002).
     */
    fun waitUntil(timeoutMs: Number = EnvConfig.defaultTimeoutMs, condition: () -> Boolean): Boolean =
        falseOnTimeout {
            page.waitForCondition({ condition() }, Page.WaitForConditionOptions().setTimeout(timeoutMs.toDouble()))
        }

    /** Chờ path của URL thỏa [matches]; false khi hết giờ. */
    protected fun waitForUrlPath(timeoutMs: Number, matches: (String) -> Boolean): Boolean =
        falseOnTimeout {
            page.waitForURL(
                Predicate<String> { matches(NetworkRecorder.pathOf(it)) },
                Page.WaitForURLOptions().setTimeout(timeoutMs.toDouble()),
            )
        }

    /** true khi [locator] hiện ra trong [timeoutMs]. */
    protected fun appears(locator: Locator, timeoutMs: Number = EnvConfig.defaultTimeoutMs): Boolean =
        falseOnTimeout { locator.waitFor(Locator.WaitForOptions().setTimeout(timeoutMs.toDouble())) }

    // ── Đo phần tử ────────────────────────────────────────────────────────────

    /** Màu thuộc tính CSS [prop] (`background-color`, `color`…) của [locator]. */
    protected fun colorOf(locator: Locator, prop: String): CssColor.Rgba = CssColor.of(locator, prop)

    /** Màu nền nhìn thấy (đi lên phần tử cha tới khi gặp nền không trong suốt). */
    protected fun effectiveBackground(locator: Locator): CssColor.Rgba = CssColor.effectiveBackground(locator)

    /** Vị trí, kích thước (px); null khi phần tử không hiển thị. */
    protected fun boxOf(locator: Locator): BoundingBox? = locator.boundingBox()

    private inline fun falseOnTimeout(wait: () -> Unit): Boolean =
        try {
            wait()
            true
        } catch (_: TimeoutError) {
            ServerCheck.verifyCurrent() // mất kết nối thì ngắt TC tại đây, không chờ tiếp các bước sau
            false
        }
}
