package driver

import com.microsoft.playwright.Browser
import com.microsoft.playwright.BrowserContext
import com.microsoft.playwright.Page
import com.microsoft.playwright.Playwright
import config.BrowserConfig
import org.slf4j.LoggerFactory

/**
 * Quản lý toàn bộ vòng đời (lifecycle) của Playwright instance.
 *
 * Dùng ThreadLocal để đảm bảo mỗi thread test có bộ
 * Playwright / Browser / Context / Page riêng — an toàn khi chạy parallel.
 */
object DriverManager {

    private val log = LoggerFactory.getLogger(DriverManager::class.java)

    private val playwrightHolder  = ThreadLocal<Playwright>()
    private val browserHolder     = ThreadLocal<Browser>()
    private val contextHolder     = ThreadLocal<BrowserContext>()
    private val pageHolder        = ThreadLocal<Page>()

    val page: Page
        get() = pageHolder.get()
            ?: error("Page chưa được khởi tạo. Gọi DriverManager.init() trước.")

    val context: BrowserContext
        get() = contextHolder.get()
            ?: error("BrowserContext chưa được khởi tạo. Gọi DriverManager.init() trước.")

    /** Kiểm tra DriverManager đã được init trong thread hiện tại chưa */
    val isInitialized: Boolean
        get() = pageHolder.get() != null

    fun init() {
        // [QUAN TRỌNG] Ngăn chặn khởi tạo đè gây rò rỉ bộ nhớ (Zombie Node.js process)
        if (playwrightHolder.get() != null) {
            log.warn("Playwright đã được khởi tạo trên thread này. Bỏ qua init() để tránh memory leak.")
            return
        }

        log.debug("Khởi tạo Playwright & Browser cho luồng: ${Thread.currentThread().name}")
        
        var playwright: Playwright? = null
        var browser: Browser? = null
        var context: BrowserContext? = null
        var page: Page? = null
        
        try {
            playwright = Playwright.create()
            browser    = playwright.chromium().launch(BrowserConfig.launchOptions())
            context    = browser.newContext(BrowserConfig.contextOptions())
            page       = context.newPage()

            BrowserConfig.applyDefaultTimeout(page)

            playwrightHolder.set(playwright)
            browserHolder.set(browser)
            contextHolder.set(context)
            pageHolder.set(page)
        } catch (e: Exception) {
            log.error("Khởi tạo thất bại, dọn dẹp...", e)
            runCatching { page?.close() }
            runCatching { context?.close() }
            runCatching { browser?.close() }
            runCatching { playwright?.close() }
            throw e
        }
    }

    fun teardown() {
        try {
            // Đóng theo thứ tự ngược lại để flush video và trace an toàn
            runCatching { contextHolder.get()?.close() }
            runCatching { browserHolder.get()?.close() }
            runCatching { playwrightHolder.get()?.close() }
        } finally {
            // [QUAN TRỌNG] Đảm bảo ThreadLocal luôn được dọn dẹp, kể cả khi quá trình close() gặp Crash hệ thống
            pageHolder.remove()
            contextHolder.remove()
            browserHolder.remove()
            playwrightHolder.remove()
            log.debug("Đã dọn dẹp toàn bộ ThreadLocal cho luồng: ${Thread.currentThread().name}")
        }
    }

    fun newContext(): BrowserContext =
        browserHolder.get()?.newContext(BrowserConfig.contextOptions())
            ?: error("Browser chưa khởi tạo. Gọi DriverManager.init() trước.")
}