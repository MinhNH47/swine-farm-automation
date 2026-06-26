package base

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.options.LoadState
import com.microsoft.playwright.options.SelectOption
import com.microsoft.playwright.options.WaitForSelectorState
import driver.DriverManager
import java.nio.file.Paths

/**
 * Lớp nền tảng cho tất cả Page Object trong module pages/.
 *
 * Cung cấp:
 * - Truy cập trực tiếp vào [page] từ DriverManager
 * - Các helper điều hướng (navigate, waitForLoad)
 * - Wrapper ngắn gọn cho các thao tác Playwright thường dùng
 *
 * Quy tắc: Page Object KHÔNG được chứa assertion.
 * Assertion thuộc về test class trong module tests/.
 */
abstract class BasePage {

    /** Page instance của thread hiện tại */
    protected val page: Page
        get() = DriverManager.page

    /**
     * Điều hướng đến một path tương đối so với BASE_URL.
     * Đợi trang tải xong cơ bản trước khi trả về.
     * @param path Ví dụ: "/dashboard", "/faceid/register"
     */
    fun navigate(path: String) {
        val url = "${config.EnvConfig.baseUrl}$path"
        page.navigate(url)
        waitForPageLoad()
    }

    /**
     * Đợi page load xong.
     * Đã chuyển từ NETWORKIDLE sang LOAD để tránh flaky test do tracking/polling ngầm.
     */
    fun waitForPageLoad(state: LoadState = LoadState.LOAD) {
        page.waitForLoadState(state)
    }

    /**
     * Lấy tiêu đề của trang hiện tại.
     */
    fun getPageTitle(): String = page.title()

    /**
     * Lấy URL hiện tại của trang.
     */
    fun getCurrentUrl(): String = page.url()

    // ── Element interactions ──────────────────────────────────────────────────

    /**
     * Click vào element. Playwright tự động chờ element visible, enabled và stable.
     * @param selector CSS selector hoặc Playwright locator string
     */
    protected fun click(selector: String) {
        page.locator(selector).click()
    }

    /**
     * Điền text vào input field. Playwright tự động chờ actionability và clear text cũ.
     * @param selector CSS selector của input
     * @param value Giá trị cần điền
     */
    protected fun fill(selector: String, value: String) {
        page.locator(selector).fill(value)
    }

    /**
     * Chọn option trong dropdown theo visible text.
     * @param selector CSS selector của <select>
     * @param visibleText Text hiển thị của option cần chọn
     */
    protected fun selectByText(selector: String, visibleText: String) {
        page.locator(selector).selectOption(
            SelectOption().setLabel(visibleText)
        )
    }

    /**
     * Lấy text content của một element.
     * @return Text đã trim, empty string nếu element không có text
     */
    protected fun getText(selector: String): String =
        page.locator(selector).textContent()?.trim() ?: ""

    /**
     * Lấy giá trị của input field.
     */
    protected fun getValue(selector: String): String =
        page.locator(selector).inputValue()

    /**
     * Kiểm tra element có visible trên trang không.
     */
    protected fun isVisible(selector: String): Boolean =
        page.locator(selector).isVisible

    /**
     * Kiểm tra element có enabled không (không bị disabled).
     */
    protected fun isEnabled(selector: String): Boolean =
        page.locator(selector).isEnabled

    /**
     * Đợi element xuất hiện với trạng thái cụ thể.
     * @param selector CSS selector
     * @param state VISIBLE, HIDDEN, ATTACHED, DETACHED
     * @param timeoutMs Thời gian chờ tối đa (ms), mặc định dùng EnvConfig
     */
    protected fun waitFor(
        selector: String,
        state: WaitForSelectorState = WaitForSelectorState.VISIBLE,
        timeoutMs: Double = config.EnvConfig.defaultTimeoutMs.toDouble()
    ) {
        page.locator(selector).waitFor(
            Locator.WaitForOptions().setState(state).setTimeout(timeoutMs)
        )
    }

    /**
     * Upload file vào input[type=file].
     * @param selector CSS selector của input file
     * @param filePath Đường dẫn tuyệt đối hoặc tương đối tới file
     */
    protected fun uploadFile(selector: String, filePath: String) {
        page.locator(selector).setInputFiles(Paths.get(filePath))
    }

    /**
     * Hover vào element — dùng khi cần trigger tooltip hoặc dropdown.
     */
    protected fun hover(selector: String) {
        page.locator(selector).hover()
    }

    /**
     * Nhấn phím bàn phím trên element.
     * @param selector CSS selector
     * @param key Tên phím: "Enter", "Tab", "Escape", "ArrowDown"...
     */
    protected fun pressKey(selector: String, key: String) {
        page.locator(selector).press(key)
    }
}