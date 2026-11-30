package com.nextrobotics.swinefarm.core.utils

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.nextrobotics.swinefarm.core.config.EnvConfig
import org.slf4j.LoggerFactory
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * Helper chụp screenshot và lưu vào thư mục reports/screenshots.
 *
 * Tên file mặc định: <testName>_<timestamp>.png
 * Hỗ trợ 2 chế độ:
 * - Full page: chụp toàn bộ trang kể cả phần scroll
 * - Viewport: chụp phần nhìn thấy trên màn hình
 */
object ScreenshotUtils {

    private val log = LoggerFactory.getLogger(this::class.java)
    private val timestampFormat = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")

    // Timeout ngắn gọn cho việc chụp ảnh (5 giây) tránh treo luồng teardown
    private const val SCREENSHOT_TIMEOUT_MS = 5000.0

    /**
     * Chụp toàn bộ trang (full page scroll).
     */
    fun captureFullPage(page: Page, name: String): Path {
        val path = buildPath(name)
        ensureParentDirs(path)
        page.screenshot(
            Page.ScreenshotOptions()
                .setPath(path)
                .setFullPage(true)
                .setTimeout(SCREENSHOT_TIMEOUT_MS)
        )
        log.debug("Screenshot (full page) → $path")
        return path
    }

    /**
     * Chụp phần viewport hiện tại (không scroll).
     */
    fun captureViewport(page: Page, name: String): Path {
        val path = buildPath(name)
        ensureParentDirs(path)
        page.screenshot(
            Page.ScreenshotOptions()
                .setPath(path)
                .setFullPage(false)
                .setTimeout(SCREENSHOT_TIMEOUT_MS)
        )
        log.debug("Screenshot (viewport) → $path")
        return path
    }

    /**
     * Chụp một element cụ thể trên trang.
     */
    fun captureElement(page: Page, selector: String, name: String): Path {
        val path = buildPath("${name}_element")
        ensureParentDirs(path)
        page.locator(selector).screenshot(
            Locator.ScreenshotOptions()
                .setPath(path)
                .setTimeout(SCREENSHOT_TIMEOUT_MS)
        )
        log.debug("Screenshot (element=$selector) → $path")
        return path
    }

    // ── Private ───────────────────────────────────────────────────────────────

    private fun buildPath(name: String): Path {
        // Defense in depth: Đảm bảo tên file luôn an toàn kể cả khi caller quên sanitize
        val safeName = name.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").replace(Regex("_+"), "_")
        val timestamp = LocalDateTime.now().format(timestampFormat)
        val fileName  = "${safeName}_$timestamp.png"
        return Paths.get(EnvConfig.screenshotDir, fileName)
    }

    private fun ensureParentDirs(path: Path) {
        // Files.createDirectories đã là thread-safe trong Java
        if (Files.notExists(path.parent)) {
            Files.createDirectories(path.parent)
        }
    }
}