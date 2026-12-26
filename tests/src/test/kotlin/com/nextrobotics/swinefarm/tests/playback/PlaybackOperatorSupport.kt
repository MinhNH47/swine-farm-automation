package com.nextrobotics.swinefarm.tests.playback

import com.nextrobotics.swinefarm.tests.support.InstallationCheckpoints
import com.nextrobotics.swinefarm.tests.support.cameraCheckpoints
import com.nextrobotics.swinefarm.tests.support.throwFailureFirst
import java.time.Duration
import java.time.Instant
import java.util.concurrent.TimeUnit

/** Phần dùng chung của các ca có người thao tác camera, máy Edge hoặc tệp video: gửi yêu cầu, chờ xác nhận, trả lại môi trường. */
abstract class PlaybackOperatorSupport : PlaybackTestSupport() {

    internal fun checkpoints(step: Int): InstallationCheckpoints = cameraCheckpoints(testId, step)

    internal fun ask(checkpoints: InstallationCheckpoints, label: String, step: Int, vararg details: String): InstallationCheckpoints.Request {
        val request = checkpoints.request(label, details.toList() + CONFIRM_NOTE)
        log.info("{} bước {}: chờ xác nhận thao tác {}", testId, step, request.label)
        return request
    }

    /** Giờ người thao tác ghi, null khi hết [limit]. */
    internal fun InstallationCheckpoints.answer(request: InstallationCheckpoints.Request, limit: Duration = ACTION_LIMIT): Instant? =
        poll(limit) { confirmation(request) }

    /**
     * Gọi [probe] mỗi [everyMs] trong lúc trang vẫn mở, tới khi có giá trị; null khi hết [limit].
     * Tự dừng ở hạn thay vì để `waitUntil` hết giờ, vì khi đó máy chủ có thể đang khởi động lại và TC bị ngắt giữa chừng.
     */
    protected fun <T : Any> poll(limit: Duration, everyMs: Long = POLL_MS, probe: () -> T?): T? {
        val deadline = System.nanoTime() + limit.toNanos()
        var next = System.nanoTime()
        var found: T? = null
        playback.waitUntil(limit.toMillis() + SLACK_MS) {
            if (System.nanoTime() >= next) {
                found = probe()
                next = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(everyMs)
            }
            found != null || System.nanoTime() >= deadline
        }
        return found
    }

    /** Giữ trang mở tới [moment], dùng khi chờ một đoạn 30 phút ghi xong. */
    protected fun waitTill(moment: Instant) {
        val remaining = Duration.between(Instant.now(), moment)
        if (remaining > Duration.ZERO) poll(remaining) { null }
    }

    /** Chạy [steps] rồi luôn chạy [restore]. Lỗi thật được báo trước, thiếu xác nhận chỉ thành Blocked khi không còn lỗi nào. */
    protected fun runThenRestore(steps: () -> Unit, restore: () -> Unit) =
        throwFailureFirst(listOf(steps, restore).mapNotNull { runCatching(it).exceptionOrNull() })

    companion object {
        val ACTION_LIMIT: Duration = Duration.ofMinutes(15)
        private const val POLL_MS = 5_000L
        private const val SLACK_MS = 120_000L
        private const val CONFIRM_NOTE = "Làm xong thì ghi tệp .confirmed cùng tên, chỉ có giờ thao tác, ví dụ 2026-12-26T14:05:10+07:00"
    }
}
