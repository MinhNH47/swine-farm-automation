package config

import com.microsoft.playwright.Browser
import com.microsoft.playwright.BrowserContext
import com.microsoft.playwright.BrowserType
import com.microsoft.playwright.Page
import com.microsoft.playwright.Tracing
import org.slf4j.LoggerFactory
import java.nio.file.Files
import java.nio.file.Paths

object BrowserConfig {

    private val log = LoggerFactory.getLogger(BrowserConfig::class.java)

    fun launchOptions(): BrowserType.LaunchOptions =
        BrowserType.LaunchOptions()
            .setHeadless(EnvConfig.headless)
            .setSlowMo(EnvConfig.slowMoMs)
            .setArgs(
                listOf(
                    "--disable-extensions",
                    "--disable-infobars",
                    "--no-sandbox",
                    "--disable-gpu",
                    "--disable-dev-shm-usage"
                )
            )

    fun contextOptions(): Browser.NewContextOptions {
        val options = Browser.NewContextOptions()
            .setViewportSize(1920, 1080)
            .setIgnoreHTTPSErrors(true)
            .setLocale("vi-VN")
            .setTimezoneId("Asia/Ho_Chi_Minh")

        if (EnvConfig.recordVideo) {
            val videoPath = Paths.get(EnvConfig.videoDir)
            try {
                // Khởi tạo thư mục Video an toàn
                if (Files.notExists(videoPath)) {
                    Files.createDirectories(videoPath)
                }
                options.setRecordVideoDir(videoPath)
                options.setRecordVideoSize(1920, 1080)
            } catch (e: Exception) {
                log.error("Lỗi khi tạo thư mục video tại: ${videoPath.toAbsolutePath()}", e)
                // Tuỳ chọn: Bạn có thể chọn tắt record video tại đây nếu thư mục lỗi, hoặc để cấu hình chạy tiếp.
            }
        }
        return options
    }

    fun applyDefaultTimeout(page: Page) {
        page.setDefaultTimeout(EnvConfig.defaultTimeoutMs.toDouble())
        page.setDefaultNavigationTimeout(EnvConfig.defaultTimeoutMs.toDouble())
    }

    fun startTracing(context: BrowserContext) {
        if (!EnvConfig.enableTracing) return
        context.tracing().start(
            Tracing.StartOptions()
                .setScreenshots(true)
                .setSnapshots(true)
                .setSources(false)
        )
    }

    fun stopTracing(context: BrowserContext, testName: String, isFailed: Boolean) {
        if (!EnvConfig.enableTracing) return

        if (isFailed) {
            // Làm sạch testName để đảm bảo tên file hợp lệ trên mọi hệ điều hành
            val safeTestName = testName.replace(Regex("[^a-zA-Z0-9.\\-_]"), "_")
            val tracePath = Paths.get("${EnvConfig.screenshotDir}/traces/$safeTestName.zip")
            val parentDir = tracePath.parent

            try {
                // Đảm bảo thư mục cha tồn tại
                if (parentDir != null && Files.notExists(parentDir)) {
                    Files.createDirectories(parentDir)
                }
                context.tracing().stop(
                    Tracing.StopOptions().setPath(tracePath)
                )
            } catch (e: Exception) {
                log.error("Lỗi IO khi lưu file trace cho test: $safeTestName", e)
                // Đảm bảo tracing vẫn được tắt để giải phóng memory ngay cả khi không lưu được file
                context.tracing().stop()
            }
        } else {
            context.tracing().stop()
        }
    }
}