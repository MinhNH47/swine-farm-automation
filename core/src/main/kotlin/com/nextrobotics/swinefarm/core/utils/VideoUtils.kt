package com.nextrobotics.swinefarm.core.utils

import com.microsoft.playwright.Page
import com.nextrobotics.swinefarm.core.config.EnvConfig
import org.slf4j.LoggerFactory
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.nio.file.StandardCopyOption
import java.time.Instant
import java.time.temporal.ChronoUnit

/**
 * Helper quản lý video recording từ Playwright.
 *
 * LUỒNG CHUẨN XỬ LÝ VIDEO TRÁNH FILE LOCK:
 * 1. Gọi getVideoPath(page) TRƯỚC khi context.close() để lấy tọa độ file.
 * 2. Gọi context.close() để Playwright xả (flush) dữ liệu và mở khóa file.
 * 3. Gọi saveVideoAs() hoặc deleteVideo() SAU KHI context đã đóng.
 */
object VideoUtils {

    private val log = LoggerFactory.getLogger(this::class.java)

    /**
     * Lấy path video của page hiện tại.
     * BẮT BUỘC gọi TRƯỚC khi context.close().
     */
    fun getVideoPath(page: Page): Path? =
        runCatching {
            page.video()?.path()
        }.onFailure {
            log.warn("Không thể lấy video path: ${it.message}")
        }.getOrNull()

    /**
     * Copy video sang thư mục đích với tên test rõ ràng.
     * BẮT BUỘC gọi SAU khi context.close() để tránh copy file rỗng/lỗi.
     */
    fun saveVideoAs(sourcePath: Path?, testName: String): Path? {
        if (sourcePath == null) return null

        return runCatching {
            // Defense in depth: Sanitize tên file
            val safeName = testName.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").replace(Regex("_+"), "_")
            val targetDir = Paths.get(EnvConfig.videoDir, "saved")

            if (Files.notExists(targetDir)) {
                Files.createDirectories(targetDir)
            }

            val target = targetDir.resolve("${safeName}.webm")
            Files.copy(sourcePath, target, StandardCopyOption.REPLACE_EXISTING)
            log.debug("Video đã lưu → $target")
            target
        }.onFailure {
            log.error("Không thể lưu video: ${it.message}")
        }.getOrNull()
    }

    /**
     * Xóa video của test pass để tiết kiệm dung lượng.
     * BẮT BUỘC gọi SAU khi context.close() để tránh AccessDeniedException.
     *
     * @param videoPath Path đã lấy từ getVideoPath() trước khi close context.
     */
    fun deleteVideo(videoPath: Path?) {
        if (videoPath == null) return

        runCatching {
            Files.deleteIfExists(videoPath)
            log.debug("Video đã xóa (do test pass): $videoPath")
        }.onFailure {
            log.warn("Không thể xóa video: ${it.message}")
        }
    }

    /**
     * Dọn toàn bộ video cũ hơn N ngày trong thư mục video.
     * Tối ưu hóa việc tính toán thời gian bằng java.time thay vì manual math.
     */
    fun cleanOldVideos(daysOld: Long = 7) {
        runCatching {
            val videoDir = Paths.get(EnvConfig.videoDir)
            if (Files.notExists(videoDir)) return

            // Sử dụng Instant để tính thời gian chính xác, tránh Integer Overflow
            val cutoff = Instant.now().minus(daysOld, ChronoUnit.DAYS)

            Files.walk(videoDir)
                .filter { Files.isRegularFile(it) && it.toString().endsWith(".webm") }
                .filter { Files.getLastModifiedTime(it).toInstant().isBefore(cutoff) }
                .forEach {
                    Files.deleteIfExists(it)
                    log.debug("Đã xóa video cũ: $it")
                }
        }.onFailure {
            log.warn("Lỗi khi dọn video cũ: ${it.message}")
        }
    }
}