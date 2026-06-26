package base

import config.BrowserConfig
import config.EnvConfig
import driver.DriverManager
import io.qameta.allure.Allure
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.TestInfo
import org.junit.jupiter.api.extension.AfterTestExecutionCallback
import org.junit.jupiter.api.extension.ExtendWith
import org.junit.jupiter.api.extension.ExtensionContext
import org.slf4j.LoggerFactory
import utils.ScreenshotUtils
import java.nio.file.Files
import java.nio.file.Path

/**
 * Lớp nền tảng cho tất cả test class trong module tests/.
 * Sử dụng TestStatusExtension để bắt chính xác trạng thái Pass/Fail từ JUnit 5.
 */
@ExtendWith(BaseTest.TestStatusExtension::class)
abstract class BaseTest {

    private val log = LoggerFactory.getLogger(this::class.java)

    /** ThreadLocal lưu trạng thái fail của test, an toàn khi chạy song song */
    companion object {
        private val isTestFailed = ThreadLocal.withInitial { false }
    }

    /** Extension của JUnit 5 giúp bắt chính xác Exception (kể cả Assertion Error) */
    class TestStatusExtension : AfterTestExecutionCallback {
        override fun afterTestExecution(context: ExtensionContext) {
            // Nếu có exception tồn tại, nghĩa là test đã fail
            isTestFailed.set(context.executionException.isPresent)
        }
    }

    protected val page get() = DriverManager.page
    protected val context get() = DriverManager.context

    @BeforeEach
    fun setUp(testInfo: TestInfo) {
        // Reset trạng thái trước mỗi test
        isTestFailed.set(false)

        val testName = testInfo.displayName
        log.info("▶ START: $testName")

        DriverManager.init()
        BrowserConfig.startTracing(DriverManager.context)

        page.navigate(EnvConfig.baseUrl)
        // Dùng LOAD thay vì NETWORKIDLE theo best practice
        page.waitForLoadState(com.microsoft.playwright.options.LoadState.LOAD)
    }

    @AfterEach
    fun tearDown(testInfo: TestInfo) {
        val testName = testInfo.displayName
        val failed = isTestFailed.get()
        val safeTestName = sanitizeName(testName)

        if (failed) {
            log.warn("✗ FAILED: $testName — Đang đính kèm Screenshot & Video vào Allure")
            attachScreenshotToAllure(safeTestName)
        } else {
            log.info("✔ PASSED: $testName")
        }

        // 1. Lấy đường dẫn video trước khi context bị hủy (file lúc này chưa hoàn thiện)
        val videoPath = runCatching { page.video()?.path() }.getOrNull()

        // 2. Dừng tracing và truyền đúng 3 tham số theo BrowserConfig mới
        BrowserConfig.stopTracing(context, safeTestName, failed)

        // 3. Ép đóng Context ngay tại đây để Playwright FLUSH toàn bộ video/trace xuống ổ cứng
        runCatching { context.close() }

        // 4. BÂY GIỜ đính kèm video mới an toàn (file đã được flush xong)
        if (failed && videoPath != null) {
            attachVideoToAllure(safeTestName, videoPath)
        }

        // Dọn dẹp an toàn các resource còn lại (Browser, Playwright, ThreadLocal)
        DriverManager.teardown()
    }

    // ── Allure attachments ────────────────────────────────────────────────────

    private fun attachScreenshotToAllure(safeTestName: String) {
        runCatching {
            val path = ScreenshotUtils.captureFullPage(
                page = page,
                name = safeTestName
            )
            Allure.addAttachment(
                "Screenshot – $safeTestName",
                "image/png",
                Files.newInputStream(path),
                ".png"
            )
        }.onFailure { log.error("Không thể đính screenshot: ${it.message}") }
    }

    private fun attachVideoToAllure(safeTestName: String, videoPath: Path) {
        runCatching {
            if (Files.exists(videoPath)) {
                Allure.addAttachment(
                    "Video – $safeTestName",
                    "video/webm",
                    Files.newInputStream(videoPath),
                    ".webm"
                )
            }
        }.onFailure { log.error("Không thể đính video: ${it.message}") }
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    protected fun sanitizeName(name: String): String =
        name.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
            .replace(Regex("_+"), "_")
            .take(100)

    protected fun createSecondContext() = DriverManager.newContext()
}