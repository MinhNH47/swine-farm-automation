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

    fun currentUrl(): String = page.url()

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

    /** Tải lại bỏ cache (Ctrl+Shift+R). Chromium: xóa cache qua CDP rồi tải lại; trình duyệt khác: tải lại thường. */
    fun hardReload() {
        val isChromium = page.context().browser()?.browserType()?.name() == "chromium"
        if (isChromium) {
            val cdp = page.context().newCDPSession(page)
            try {
                cdp.send("Network.clearBrowserCache")
            } finally {
                runCatching { cdp.detach() }
            }
        }
        page.reload()
    }

    fun pageTitle(): String = page.title()

    // ── Trình duyệt ───────────────────────────────────────────────────────────

    fun localStorageItem(key: String): String? = page.evaluate("k => window.localStorage.getItem(k)", key) as String?

    /** Đổi kích thước viewport, dùng để xoay màn (390×844 ↔ 844×390). */
    fun setViewport(width: Int, height: Int) {
        page.setViewportSize(width, height)
    }

    fun hasHorizontalScroll(): Boolean =
        page.evaluate("() => document.documentElement.scrollWidth > window.innerWidth") as Boolean

    /** Độ lệch múi giờ của trình duyệt theo `Date.getTimezoneOffset()` (phút; Việt Nam = -420). */
    fun browserUtcOffsetMinutes(): Int = (page.evaluate("() => new Date().getTimezoneOffset()") as Number).toInt()

    /** Kích thước cửa sổ hiển thị (`innerWidth`, `innerHeight`). */
    fun viewportSize(): Pair<Int, Int> {
        val m = page.evaluate("() => [window.innerWidth, window.innerHeight]") as List<*>
        return (m[0] as Number).toInt() to (m[1] as Number).toInt()
    }

    /** Đánh dấu tài liệu hiện tại; sau đó [isSameDocument] trả false nếu trang đã tải lại toàn bộ. */
    fun markDocument() {
        page.evaluate("() => { window.__sfDocMark = true; }")
    }

    /** true khi dấu của [markDocument] vẫn còn (chuyển trang phía client, không tải lại tài liệu). */
    fun isSameDocument(): Boolean = page.evaluate("() => window.__sfDocMark === true") as Boolean

    /** Vị trí cuộn ngang của cửa sổ sau khi thử cuộn sang phải [dx] px (0 khi trang không cuộn ngang được). */
    fun tryScrollHorizontally(dx: Int): Int =
        (page.evaluate("dx => { window.scrollBy(dx, 0); const x = window.scrollX; window.scrollTo(0, window.scrollY); return x; }", dx) as Number)
            .toInt()

    // ── Đo phần tử ────────────────────────────────────────────────────────────

    /** Màu thuộc tính CSS [prop] (`background-color`, `color`…) của [locator]. */
    fun colorOf(locator: Locator, prop: String): CssColor.Rgba = CssColor.of(locator, prop)

    /** Màu nền nhìn thấy (đi lên phần tử cha tới khi gặp nền không trong suốt). */
    fun effectiveBackground(locator: Locator): CssColor.Rgba = CssColor.effectiveBackground(locator)

    /** Vị trí, kích thước (px); null khi phần tử không hiển thị. */
    fun boxOf(locator: Locator): BoundingBox? = locator.boundingBox()

    /** Chữ của dòng chứa [locator] (dòng bảng, `role=row` hoặc mục danh sách). */
    fun rowTextNear(locator: Locator): String =
        locator.evaluate(
            "e => (e.closest('tr, [role=row], li') || e.parentElement || e).innerText",
        ) as String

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
