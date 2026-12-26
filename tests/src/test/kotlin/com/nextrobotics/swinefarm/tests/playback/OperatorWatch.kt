package com.nextrobotics.swinefarm.tests.playback

import com.nextrobotics.swinefarm.core.base.BasePage
import com.nextrobotics.swinefarm.tests.support.InstallationCheckpoints
import com.nextrobotics.swinefarm.tests.support.blockedAt
import com.nextrobotics.swinefarm.tests.support.cameraCheckpoints
import org.opentest4j.TestAbortedException
import org.slf4j.Logger
import java.nio.file.Files
import java.time.Duration
import java.time.Instant
import java.util.concurrent.TimeUnit

/** Gửi yêu cầu cho người thao tác rồi chờ giờ họ ghi, vẫn đọc trạng thái web trong lúc chờ. */
internal class OperatorWatch(
    private val view: BasePage, private val checkpoints: InstallationCheckpoints, private val log: Logger, private val pollMs: Long = POLL_MS,
) {
    private val unusable = mutableMapOf<String, String>()

    fun ask(label: String, step: Int, vararg details: String): InstallationCheckpoints.Request =
        send(label, step, details.toList() + CONFIRM_NOTE)

    /** Yêu cầu không trả lời bằng giờ thao tác; [details] tự nêu cách ghi tệp. */
    fun send(label: String, step: Int, details: List<String>): InstallationCheckpoints.Request {
        val request = checkpoints.request(label, details)
        log.info("Bước {}: chờ xác nhận thao tác {}", step, request.label)
        return request
    }

    /**
     * Giờ thao tác của [request], null khi hết [limit] chưa có. Có giờ rồi thì theo dõi tiếp tới khi [done] hoặc quá [after] kể từ giờ đó.
     * [watch] chạy ở mỗi lần hỏi, kể cả trước khi có xác nhận, vì trạng thái có thể đổi trước lúc người thao tác ghi tệp.
     */
    fun follow(
        request: InstallationCheckpoints.Request, limit: Duration, after: Duration = Duration.ZERO, done: () -> Boolean = { true }, watch: () -> Unit = {},
    ): Instant? {
        val giveUp = Instant.now() + limit
        var answered: Instant? = null
        view.poll(limit + after + END_MARGIN, pollMs) {
            watch()
            answered = answered ?: confirmation(request)
            Unit.takeIf { answered?.let { done() || Instant.now() > it + after } ?: (Instant.now() > giveUp) }
        }
        return answered
    }

    /** Tệp có nội dung mà không dùng được thì ghi log, mỗi nội dung một lần, để người thao tác sửa trước khi hết giờ chờ. */
    private fun confirmation(request: InstallationCheckpoints.Request): Instant? {
        val written = runCatching { Files.readString(request.confirmed) }.getOrNull()?.takeIf(String::isNotBlank)
        return checkpoints.confirmation(request).also {
            if (it == null && written != null && unusable.put(request.label, written) != written) log.warn(UNUSABLE, request.label)
        }
    }

    companion object {
        const val POLL_MS = 2_000L
        private val END_MARGIN = Duration.ofMinutes(2)
        private const val EXAMPLE = "2026-12-26T14:05:10+07:00"
        private const val CONFIRM_NOTE = "Làm xong thì ghi tệp .confirmed cùng tên, chỉ có giờ thao tác, ví dụ $EXAMPLE. Ghi giờ đúng lúc thao tác, không ghi giờ lúc tạo tệp."
        private const val UNUSABLE = "Tệp {}.confirmed chưa dùng được: cần đúng 1 dòng giờ thao tác dạng $EXAMPLE, " +
            "không sớm hơn lúc có tệp .ready và không ở tương lai"

        /**
         * Thư mục trao đổi với người thao tác. Thiếu thì Blocked tại [step]; khi đó không gửi được yêu cầu trả lại nào,
         * nên [leftover] nêu việc người chuẩn bị dữ liệu phải tự trả lại.
         */
        fun directory(testId: String, step: Int, leftover: String? = null): InstallationCheckpoints = try {
            cameraCheckpoints(testId, step)
        } catch (missing: TestAbortedException) {
            if (leftover == null) throw missing
            blockedAt(step, "${missing.message?.substringAfter("Bước $step ")}. Không gửi được yêu cầu trả lại: $leftover")
        }
    }
}

/**
 * Gọi [probe] mỗi [everyMs] trong lúc trang vẫn mở, tới khi có giá trị; null khi hết [limit].
 * Tự dừng ở hạn thay vì để `waitUntil` hết giờ, vì khi đó máy chủ có thể đang khởi động lại và TC bị ngắt giữa chừng.
 */
internal fun <T : Any> BasePage.poll(limit: Duration, everyMs: Long = OperatorWatch.POLL_MS, probe: () -> T?): T? {
    val deadline = System.nanoTime() + limit.toNanos()
    var next = System.nanoTime()
    var found: T? = null
    waitUntil(limit.toMillis() + POLL_SLACK_MS) {
        if (System.nanoTime() >= next) {
            found = probe()
            next = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(everyMs)
        }
        found != null || System.nanoTime() >= deadline
    }
    return found
}

private const val POLL_SLACK_MS = 120_000L
