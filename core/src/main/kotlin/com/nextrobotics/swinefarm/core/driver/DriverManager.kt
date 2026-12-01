package com.nextrobotics.swinefarm.core.driver

import com.microsoft.playwright.Browser
import com.microsoft.playwright.BrowserContext
import com.microsoft.playwright.Page
import com.microsoft.playwright.Playwright
import com.microsoft.playwright.TimeoutError
import com.nextrobotics.swinefarm.core.config.BrowserConfig
import com.nextrobotics.swinefarm.core.config.DeviceProfile
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.utils.ConsoleCollector
import com.nextrobotics.swinefarm.core.utils.NetworkRecorder
import org.slf4j.LoggerFactory

/**
 * Session Playwright theo thread: playwright, browser, context chính, context và tab hiện tại,
 * cùng bộ gom console, network của mọi tab.
 */
object DriverManager {

    private val log = LoggerFactory.getLogger(DriverManager::class.java)

    class Session internal constructor(
        val playwright: Playwright,
        val browser: Browser,
        val profile: DeviceProfile,
        /** Mã `cpf_lang` đặt trước khi mở trang; null thì không đặt. */
        val language: String?,
        val primaryContext: BrowserContext,
    ) {
        var context: BrowserContext = primaryContext
            internal set
        lateinit var page: Page
            internal set
        val console = ConsoleCollector()
        val network = NetworkRecorder()
        internal val extraContexts = mutableListOf<BrowserContext>()
    }

    private val holder = ThreadLocal<Session>()

    val session: Session get() = holder.get() ?: error("Session chưa khởi tạo. Gọi DriverManager.start() trước.")
    val isStarted: Boolean get() = holder.get() != null
    val page: Page get() = session.page
    val context: BrowserContext get() = session.context

    // ── Vòng đời ──────────────────────────────────────────────────────────────

    fun start(profile: DeviceProfile, language: String?) {
        if (holder.get() != null) stop()
        log.debug("Khởi tạo Playwright ({}) cho luồng {}", profile, Thread.currentThread().name)
        val playwright = Playwright.create()
        try {
            val type = when (profile.engine) {
                DeviceProfile.Engine.CHROMIUM -> playwright.chromium()
                DeviceProfile.Engine.WEBKIT -> playwright.webkit()
            }
            val browser = type.launch(BrowserConfig.launchOptions(profile))
            val context = newContext(browser, profile, language, EnvConfig.timezone, null, null)
            val session = Session(playwright, browser, profile, language, context)
            holder.set(session)
            wire(session, context)
            BrowserConfig.startTracing(context)
            session.page = context.newPage()
        } catch (e: Exception) {
            holder.remove()
            runCatching { playwright.close() }
            throw e
        }
    }

    fun stop() {
        val s = holder.get() ?: return
        try {
            s.extraContexts.forEach { runCatching { it.close() } }
            runCatching { s.context.close() }
            runCatching { s.primaryContext.close() }
            runCatching { s.browser.close() }
            runCatching { s.playwright.close() }
        } finally {
            holder.remove()
        }
    }

    // ── Tab và context ────────────────────────────────────────────────────────

    /** Mở tab mới (about:blank) trong context hiện tại và chuyển sang tab đó. */
    fun openNewTab(): Page {
        val page = session.context.newPage()
        session.page = page
        return page
    }

    /** Chuyển thao tác sang [page] (tab đã mở trong session). */
    fun switchTo(page: Page) {
        session.page = page
    }

    /** Chuyển sang tab thứ [index] (tính từ 0) của context hiện tại và đưa tab lên trước. */
    fun switchToTab(index: Int): Page {
        val pages = session.context.pages()
        require(index in pages.indices) { "Không có tab $index (đang có ${pages.size} tab)" }
        session.page = pages[index]
        session.page.bringToFront()
        return session.page
    }

    /**
     * Mở context mới với múi giờ [timezoneId], chép storageState (phiên đăng nhập, localStorage)
     * và URL hiện tại sang. Context cũ đóng lại; trace tiếp tục ở context mới.
     */
    fun reopenContext(timezoneId: String): Page {
        val s = session
        val state = s.context.storageState()
        val url = s.page.url()
        val old = s.context
        val ctx = newContext(s.browser, s.profile, s.language, timezoneId, state, s)
        BrowserConfig.stopTracing(old, "", save = false)
        BrowserConfig.startTracing(ctx)
        if (old !== s.primaryContext) s.extraContexts.remove(old)
        runCatching { old.close() }
        s.context = ctx
        s.page = ctx.newPage()
        if (url.startsWith("http")) s.page.navigate(url)
        return s.page
    }

    /** Chạy [block] trong context riêng (không chung phiên đăng nhập), đóng context khi xong. */
    fun <T> runInIsolatedContext(block: (Page) -> T): T {
        val s = session
        val ctx = newContext(s.browser, s.profile, s.language, EnvConfig.timezone, null, s)
        return try {
            block(ctx.newPage())
        } finally {
            runCatching { ctx.close() }
        }
    }

    /**
     * Context thứ 2 cho TC cần 2 tài khoản cùng lúc. Trả tab của context đó; việc đăng nhập
     * do lớp test làm (page object nhận tab này qua constructor). Context đóng khi test kết thúc.
     */
    fun newSecondSession(): Page {
        val s = session
        val ctx = newContext(s.browser, s.profile, s.language, EnvConfig.timezone, null, s)
        s.extraContexts += ctx
        return ctx.newPage()
    }

    // ── Trace ─────────────────────────────────────────────────────────────────

    /**
     * Chạy [block] mà không ghi trace (dùng khi nhập mật khẩu). Phần trace đã ghi trước đó bị bỏ,
     * trace ghi tiếp từ sau [block]. Chỉ tác động lên context đang ghi trace của session.
     */
    fun <T> withoutTracing(context: BrowserContext, block: () -> T): T {
        val s = holder.get()
        if (!EnvConfig.trace || s == null || context !== s.context) return block()
        runCatching { context.tracing().stopChunk() }
        try {
            return block()
        } finally {
            runCatching { context.tracing().startChunk() }
        }
    }

    // ── Chờ ───────────────────────────────────────────────────────────────────

    /**
     * Chờ tới khi [condition] đúng, tối đa [timeoutMs]. Trong lúc chờ Playwright vẫn xử lý sự kiện
     * (response, console), khác với `Thread.sleep`. Trả false khi hết giờ.
     */
    fun waitUntil(timeoutMs: Number = EnvConfig.defaultTimeoutMs, condition: () -> Boolean): Boolean =
        try {
            session.page.waitForCondition({ condition() }, Page.WaitForConditionOptions().setTimeout(timeoutMs.toDouble()))
            true
        } catch (_: TimeoutError) {
            false
        }

    /** Chờ response đầu tiên thỏa [predicate] (kể cả response đã ghi trước đó); null khi hết giờ. */
    fun waitForNetwork(
        timeoutMs: Number = EnvConfig.defaultTimeoutMs,
        predicate: (NetworkRecorder.Entry) -> Boolean,
    ): NetworkRecorder.Entry? {
        var found: NetworkRecorder.Entry? = null
        waitUntil(timeoutMs) {
            found = session.network.entries().firstOrNull(predicate)
            found != null
        }
        return found
    }

    // ── Nội bộ ────────────────────────────────────────────────────────────────

    private fun newContext(
        browser: Browser,
        profile: DeviceProfile,
        language: String?,
        timezoneId: String,
        storageState: String?,
        session: Session?,
    ): BrowserContext {
        val ctx = browser.newContext(BrowserConfig.contextOptions(profile, timezoneId, storageState))
        if (!language.isNullOrEmpty()) ctx.addInitScript(langScript(language))
        if (session != null) wire(session, ctx)
        return ctx
    }

    /** Mọi tab mở trong [ctx] đều được gắn timeout, console, network. */
    private fun wire(session: Session, ctx: BrowserContext) {
        ctx.onPage { p ->
            BrowserConfig.applyDefaultTimeout(p)
            session.console.attach(p)
            session.network.attach(p)
        }
    }

    private val LANG_CODE = Regex("^[a-z]{2}(-[A-Z]{2})?$")

    private fun langScript(lang: String): String {
        require(LANG_CODE.matches(lang)) { "Mã ngôn ngữ không hợp lệ: $lang" }
        return """
        try {
          if (location.protocol.startsWith('http') && !window.localStorage.getItem('cpf_lang')) {
            window.localStorage.setItem('cpf_lang', '$lang');
          }
        } catch (e) {}
        """.trimIndent()
    }
}
