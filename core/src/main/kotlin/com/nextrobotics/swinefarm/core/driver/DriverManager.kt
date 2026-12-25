package com.nextrobotics.swinefarm.core.driver

import com.microsoft.playwright.Browser
import com.microsoft.playwright.BrowserContext
import com.microsoft.playwright.Page
import com.microsoft.playwright.Playwright
import com.microsoft.playwright.TimeoutError
import com.nextrobotics.swinefarm.core.base.ServerCheck
import com.nextrobotics.swinefarm.core.config.BrowserConfig
import com.nextrobotics.swinefarm.core.config.BrowserTarget
import com.nextrobotics.swinefarm.core.config.DeviceProfile
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.utils.ConsoleCollector
import com.nextrobotics.swinefarm.core.utils.NetworkRecorder
import org.slf4j.LoggerFactory
import java.nio.file.Path

/**
 * Session Playwright theo thread: playwright, browser, context, tab hiện tại,
 * cùng bộ gom console, network của mọi tab.
 */
object DriverManager {

    private val log = LoggerFactory.getLogger(DriverManager::class.java)

    class Session internal constructor(
        val playwright: Playwright,
        val browser: Browser?,
        val profile: DeviceProfile,
        /** Mã `cpf_lang` đặt trước khi mở trang; null thì không đặt. */
        val language: String?,
        internal val captureVisualArtifacts: Boolean,
        val context: BrowserContext,
        internal val profileDirectory: Path? = null,
    ) {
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

    fun start(
        profile: DeviceProfile,
        language: String?,
        captureSessionArtifacts: Boolean = true,
        captureVisualArtifacts: Boolean = true,
        target: BrowserTarget? = null,
    ) {
        if (holder.get() != null) stop()
        log.debug("Khởi tạo Playwright ({}) cho luồng {}", profile, Thread.currentThread().name)
        val playwright = Playwright.create()
        try {
            val type = when (target?.engine ?: profile.engine) {
                DeviceProfile.Engine.FIREFOX -> playwright.firefox()
                DeviceProfile.Engine.CHROMIUM -> playwright.chromium()
                DeviceProfile.Engine.WEBKIT -> playwright.webkit()
            }
            val browser = try {
                type.launch(BrowserConfig.launchOptions(profile, target))
            } catch (failure: com.microsoft.playwright.PlaywrightException) {
                if (target == null) throw failure
                throw org.opentest4j.TestAbortedException("Blocked: không mở được trình duyệt đã chọn")
            }
            val recordVisuals = captureSessionArtifacts && captureVisualArtifacts
            val context = newContext(browser, profile, language, recordVisuals)
            val session = Session(playwright, browser, profile, language, recordVisuals, context)
            holder.set(session)
            wire(session, context)
            if (captureSessionArtifacts) BrowserConfig.startTracing(context, recordVisuals)
            session.page = context.newPage()
        } catch (e: Exception) {
            holder.remove()
            runCatching { playwright.close() }
            throw e
        }
    }

    /** Đóng tiến trình Chrome cũ và mở hồ sơ từ đĩa. Chỉ lần mở đầu mới đặt cpf_lang. */
    fun openPersistentChromium(directory: Path, language: String?) {
        val profile = session.profile
        require(profile.engine == DeviceProfile.Engine.CHROMIUM && !profile.isMobile)
        stop()
        val playwright = Playwright.create()
        try {
            val context = playwright.chromium().launchPersistentContext(directory, BrowserConfig.persistentContextOptions(profile))
            if (language != null) context.addInitScript(langScript(language))
            val session = Session(playwright, null, profile, language, false, context, directory)
            holder.set(session)
            val existing = context.pages().firstOrNull()
            if (existing != null) attach(session, existing)
            wire(session, context)
            session.page = existing ?: context.newPage()
        } catch (e: Exception) {
            holder.remove()
            runCatching { playwright.close() }
            throw e
        }
    }

    fun restartPersistentChromium() {
        val directory = checkNotNull(session.profileDirectory)
        openPersistentChromium(directory, language = null)
    }

    fun stop() {
        val s = holder.get() ?: return
        try {
            s.extraContexts.forEach { runCatching { it.close() } }
            runCatching { s.context.close() }
            // WebKit có thể đứng khi xác nhận browser.close(); Playwright.close() dọn browser còn mở.
            if (s.profile.engine != DeviceProfile.Engine.WEBKIT) runCatching { s.browser?.close() }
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

    /** Chuyển sang tab thứ [index] (tính từ 0) của context hiện tại và đưa tab lên trước. */
    fun switchToTab(index: Int): Page {
        val pages = session.context.pages()
        require(index in pages.indices) { "Không có tab $index (đang có ${pages.size} tab)" }
        session.page = pages[index]
        session.page.bringToFront()
        return session.page
    }

    /**
     * Context thứ 2 cho TC cần 2 tài khoản cùng lúc. Trả tab của context đó; việc đăng nhập
     * do lớp test làm (page object nhận tab này qua constructor). Context đóng khi test kết thúc.
     */
    fun newSecondSession(language: String? = session.language, locale: String = EnvConfig.locale): Page {
        val s = session
        val ctx = newContext(checkNotNull(s.browser), s.profile, language, s.captureVisualArtifacts, locale)
        wire(s, ctx)
        s.extraContexts += ctx
        return ctx.newPage()
    }

    /** Chuyển tab đang làm việc sang context có múi giờ mới, giữ phiên bằng storage state trong bộ nhớ. */
    fun reopenAtTimezone(timezone: String) {
        val s = session
        val previous = s.page
        val options = BrowserConfig.contextOptions(s.profile, captureVisualArtifacts = false)
            .setTimezoneId(timezone)
            .setStorageState(previous.context().storageState())
        val ctx = checkNotNull(s.browser).newContext(options)
        try {
            wire(s, ctx)
            s.page = ctx.newPage()
            s.extraContexts += ctx
        } catch (e: Exception) {
            runCatching { ctx.close() }
            throw e
        }
        previous.close()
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
            ServerCheck.verifyCurrent()
            false
        }

    // ── Nội bộ ────────────────────────────────────────────────────────────────

    private fun newContext(
        browser: Browser,
        profile: DeviceProfile,
        language: String?,
        captureVisualArtifacts: Boolean,
        locale: String = EnvConfig.locale,
    ): BrowserContext {
        val ctx = browser.newContext(BrowserConfig.contextOptions(profile, captureVisualArtifacts).setLocale(locale))
        if (!language.isNullOrEmpty()) ctx.addInitScript(langScript(language))
        return ctx
    }

    /** Mọi tab mở trong [ctx] đều được gắn timeout, console, network. */
    private fun wire(session: Session, ctx: BrowserContext) {
        ctx.onPage { attach(session, it) }
    }

    private fun attach(session: Session, page: Page) {
        BrowserConfig.applyDefaultTimeout(page)
        session.console.attach(page)
        session.network.attach(page)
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
