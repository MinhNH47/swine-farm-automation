package com.nextrobotics.swinefarm.core.utils

import com.microsoft.playwright.Page
import com.nextrobotics.swinefarm.core.config.EnvConfig
import java.nio.file.Path
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/** Chụp screenshot vào `reports/screenshots/<tên>_<yyyyMMdd_HHmmss>.png`. */
object ScreenshotUtils {

    private val TIMESTAMP = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")
    private val UNSAFE_CHARS = Regex("[^a-zA-Z0-9_-]+")

    /** Timeout ngắn để teardown không treo khi trang không phản hồi. */
    private const val TIMEOUT_MS = 5_000.0

    /** Chụp toàn trang (kể cả phần phải cuộn); tên file chỉ giữ chữ, số, `_`, `-`. */
    fun captureFullPage(page: Page, name: String): Path {
        val fileName = "${name.replace(UNSAFE_CHARS, "_")}_${LocalDateTime.now().format(TIMESTAMP)}.png"
        val path = EnvConfig.reportPath(EnvConfig.screenshotDir, fileName)
        page.screenshot(Page.ScreenshotOptions().setPath(path).setFullPage(true).setTimeout(TIMEOUT_MS))
        return path
    }
}
