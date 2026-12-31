package com.nextrobotics.swinefarm.core.base

import com.microsoft.playwright.BrowserContext
import com.microsoft.playwright.Page
import com.nextrobotics.swinefarm.core.config.BrowserConfig
import com.nextrobotics.swinefarm.core.config.BrowserTarget
import com.nextrobotics.swinefarm.core.config.DeviceProfile
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.driver.DriverManager
import com.nextrobotics.swinefarm.core.utils.ConsoleCollector
import com.nextrobotics.swinefarm.core.utils.NetworkRecorder
import com.nextrobotics.swinefarm.core.utils.ScreenshotUtils
import io.qameta.allure.Allure
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assumptions
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.TestInfo
import org.junit.jupiter.api.extension.AfterTestExecutionCallback
import org.junit.jupiter.api.extension.ExtendWith
import org.junit.jupiter.api.extension.ExtensionContext
import org.junit.jupiter.api.extension.LifecycleMethodExecutionExceptionHandler
import org.junit.jupiter.api.extension.TestExecutionExceptionHandler
import org.opentest4j.TestAbortedException
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import java.nio.file.Files
import java.nio.file.Path

/**
 * Lớp nền cho mọi test class.
 *
 * Mỗi test 1 session Playwright mới. Profile thiết bị chọn theo tag `Android` / `iOS`;
 * ngôn ngữ theo [UiLanguage]. Test không tự mở trang: việc mở trang và đăng nhập do test làm.
 * Screenshot, trace, video đặt tên theo tag TC_ID (`TCUXUI_002`).
 */
@ExtendWith(BaseTest.TestStatusExtension::class)
abstract class BaseTest {

    /** Logger của class test; không ghi mật khẩu, token hay body response chưa che. */
    protected val log: Logger = LoggerFactory.getLogger(this::class.java)

    companion object {
        private val failed = ThreadLocal.withInitial { false }
        private val TC_ID = Regex("""^TC[A-Z]+_\d{3}$""")
        const val DEFAULT_LANGUAGE = "en"
    }

    /** Ghi nhận test lỗi (kể cả AssertionError) trước khi @AfterEach chạy. */
    class TestStatusExtension : AfterTestExecutionCallback, TestExecutionExceptionHandler, LifecycleMethodExecutionExceptionHandler {
        override fun afterTestExecution(context: ExtensionContext) {
            failed.set(context.executionException.isPresent)
        }

        /** TC lỗi khi web đã mất kết nối giữa chừng: báo lỗi kết nối, giữ lỗi gốc ở phần suppressed. */
        override fun handleTestExecutionException(context: ExtensionContext, throwable: Throwable): Unit =
            rethrowWithServerState(throwable)

        override fun handleAfterEachMethodExecutionException(context: ExtensionContext, throwable: Throwable): Unit =
            rethrowWithServerState(throwable)

        private fun rethrowWithServerState(throwable: Throwable): Nothing {
            if (throwable !is TestAbortedException) {
                try {
                    ServerCheck.verifyCurrent()
                } catch (lost: AssertionError) {
                    lost.addSuppressed(throwable)
                    throw lost
                }
            }
            throw throwable
        }
    }

    protected val page: Page get() = DriverManager.page
    protected val context: BrowserContext get() = DriverManager.context

    /** TC_ID của test đang chạy (lấy từ tag), dùng đặt tên file báo cáo. */
    protected lateinit var testId: String
        private set

    @BeforeEach
    fun startSession(testInfo: TestInfo) {
        failed.set(false)
        testId = testInfo.tags.firstOrNull { TC_ID.matches(it) } ?: sanitize(testInfo.displayName)
        checkPreconditions()
        val profile = DeviceProfile.fromTags(testInfo.tags)
        val language = languageOf(testInfo)
        log.info("▶ {} [{}{}]", testInfo.displayName, profile, language?.let { ", cpf_lang=$it" } ?: "")
        ServerCheck.reset()
        val target = browserTarget(profile)
        serverUrl?.let { ServerCheck.verify(testId, it) }
        DriverManager.start(profile, language, captureSessionArtifacts, captureVisualArtifacts, target)
    }

    /** Kiểm điều kiện đã biết trước khi kiểm máy chủ và tạo phiên trình duyệt. */
    protected open fun checkPreconditions() = Unit

    /** TC nhiều máy chủ kiểm từng địa chỉ khi chọn trại. */
    protected open fun browserTarget(profile: DeviceProfile): BrowserTarget? = null

    protected open val serverUrl: String? get() = EnvConfig.baseUrl

    /** Tắt ảnh lỗi, ảnh trong trace và video cho test có thể hiện dữ liệu nhạy cảm. */
    protected open val captureVisualArtifacts: Boolean get() = true

    /** Cho phép test chứa thông tin xác thực tắt screenshot, video và trace. */
    protected open val captureSessionArtifacts: Boolean get() = true

    @AfterEach
    fun stopSession(testInfo: TestInfo) {
        if (!DriverManager.isStarted) return
        val isFailed = failed.get()
        try {
            if (isFailed) {
                log.warn("✗ {}", testInfo.displayName)
                if (captureSessionArtifacts && captureVisualArtifacts) attachScreenshot()
            } else {
                log.info("✔ {}", testInfo.displayName)
            }
            val videoPath = if (captureSessionArtifacts && captureVisualArtifacts) runCatching { page.video()?.path() }.getOrNull() else null
            if (captureSessionArtifacts) BrowserConfig.stopTracing(context, testId, save = isFailed)
            runCatching { context.close() } // đóng để Playwright ghi xong video
            if (videoPath != null) {
                if (isFailed) attachVideo(videoPath) else runCatching { Files.deleteIfExists(videoPath) }
            }
        } finally {
            DriverManager.stop()
        }
    }

    // ── Lỗi trình duyệt, network ──────────────────────────────────────────────

    protected fun consoleErrors(): List<String> = DriverManager.session.console.consoleErrors()

    protected fun pageErrors(): List<String> = DriverManager.session.console.pageErrors()

    protected fun missingTranslationWarnings(): Int = DriverManager.session.console.missingTranslationWarnings()

    /** Request đã phát đi (kể cả khi response chưa về), theo thứ tự. */
    protected fun startedRequests(): List<NetworkRecorder.RequestStart> = DriverManager.session.network.startedRequests()

    protected fun pendingRequests(): List<NetworkRecorder.RequestStart> = DriverManager.session.network.pendingRequests()

    /** Số kết nối SSE đang mở, không phụ thuộc [clearNetwork]. */
    protected fun openStreams(): Int = DriverManager.session.network.openStreams()

    /** Response gọi `/api` đã ghi từ đầu test hoặc từ lần [clearNetwork] gần nhất. */
    protected fun basicChallengeInSession(): Boolean = DriverManager.session.network.basicChallenge

    protected fun apiCalls(): List<NetworkRecorder.Entry> = DriverManager.session.network.apiCalls()

    /** Request tải toàn trang (loại `document`) từ đầu test hoặc từ lần [clearNetwork] gần nhất. */
    protected fun documentRequests(): List<NetworkRecorder.Entry> = DriverManager.session.network.documentRequests()

    /** Path main frame đã đi qua từ đầu test hoặc từ lần [clearNetwork] gần nhất. */
    protected fun visitedPaths(): List<String> = DriverManager.session.network.visitedPaths()

    /** Xóa network, điều hướng và console đã gom để chỉ kiểm phần sau thời điểm này. */
    protected fun clearNetwork() {
        DriverManager.session.network.clear()
        DriverManager.session.console.clear()
    }

    /**
     * Chờ tối đa [timeoutMs] xem có request `/api` nào phát sinh; trả danh sách đã ghi.
     * Dùng sau thao tác không được gọi API (đổi ngôn ngữ, thu gọn sidebar). Về sớm khi có request.
     */
    protected fun apiCallsWithin(timeoutMs: Number = 1_500): List<NetworkRecorder.Entry> {
        DriverManager.waitUntil(timeoutMs) { apiCalls().isNotEmpty() }
        return apiCalls()
    }

    /** Chờ trang nhận đủ dữ liệu: mọi Fetch/XHR tới `/api` đã có response và yên [quietMs]. false khi hết [timeoutMs]. */
    protected fun waitForApiQuiet(timeoutMs: Number, quietMs: Number = 1_000): Boolean {
        val started = System.nanoTime()
        return DriverManager.waitUntil(timeoutMs) { DriverManager.session.network.isApiQuietSince(started, quietMs) }
    }

    /** Bộ ghi riêng cho tab hiện tại, dùng khi tab khác trong phiên vẫn có thể chạy request nền. */
    protected class TabObservations(page: Page) {
        val network = NetworkRecorder().also { it.attach(page) }
        val console = ConsoleCollector().also { it.attach(page) }
    }

    protected fun observeCurrentTab(): TabObservations = TabObservations(page)

    // ── Tab ───────────────────────────────────────────────────────────────────

    protected fun openNewTab(): Page = DriverManager.openNewTab()

    protected fun openIsolatedTab(locale: String = EnvConfig.locale): Page =
        DriverManager.newSecondSession(language = null, locale = locale)

    protected fun openChromiumProfile(directory: Path) =
        DriverManager.openPersistentChromium(directory, DEFAULT_LANGUAGE)

    protected fun restartChromiumProfile() = DriverManager.restartPersistentChromium()

    /** Chuyển sang tab thứ [index] (tính từ 0). */
    protected fun switchToTab(index: Int) {
        DriverManager.switchToTab(index)
    }

    // ── Điều kiện chạy ────────────────────────────────────────────────────────

    /** Bỏ qua test (không tính lỗi) khi biến cấu hình [key] chưa khai báo; trả giá trị khi có. */
    protected fun requireConfig(key: String, value: String? = EnvConfig.optional(key)): String {
        if (value.isNullOrBlank()) Assumptions.abort<Nothing>("Bỏ qua: thiếu biến cấu hình $key (xem .env.example)")
        return value
    }

    // ── Nội bộ ────────────────────────────────────────────────────────────────

    private fun languageOf(testInfo: TestInfo): String? {
        val ann = testInfo.testMethod.orElse(null)?.getAnnotation(UiLanguage::class.java)
            ?: testInfo.testClass.orElse(null)?.getAnnotation(UiLanguage::class.java)
        val lang = ann?.value ?: DEFAULT_LANGUAGE
        return lang.ifEmpty { null }
    }

    private fun attachScreenshot() {
        runCatching {
            val path = ScreenshotUtils.captureFullPage(page, testId)
            Files.newInputStream(path).use { Allure.addAttachment("Screenshot – $testId", "image/png", it, ".png") }
        }.onFailure { log.error("Không chụp được screenshot: {}", it.message) }
    }

    private fun attachVideo(videoPath: Path) {
        runCatching {
            if (Files.exists(videoPath)) {
                Files.newInputStream(videoPath).use { Allure.addAttachment("Video – $testId", "video/webm", it, ".webm") }
            }
        }.onFailure { log.error("Không đính được video: {}", it.message) }
    }

    private fun sanitize(name: String): String =
        name.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").replace(Regex("_+"), "_").take(100)
}
