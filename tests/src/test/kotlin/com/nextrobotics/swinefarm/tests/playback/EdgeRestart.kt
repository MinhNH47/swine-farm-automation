package com.nextrobotics.swinefarm.tests.playback

import com.nextrobotics.swinefarm.tests.support.blockedAt
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.assertNotNull
import java.time.Duration
import java.time.Instant

/** Ghi lúc web bắt đầu ngừng trả lời và lúc mở lại. [answers] hỏi API, [opens] mở trang trong trình duyệt. */
internal class ServerWatch(private val answers: () -> Boolean, private val opens: () -> Boolean, private val clock: () -> Instant = Instant::now) {
    private var missedAt: Instant? = null

    /** Lần không trả lời đầu tiên của chuỗi hai lần liên tiếp; một lần lẻ có thể do mạng chập chờn. */
    var stoppedAt: Instant? = null
        private set
    var reopenedAt: Instant? = null
        private set

    fun observe() {
        if (reopenedAt != null) return
        // Lấy giờ trước khi hỏi: máy chủ đã dừng thì request có thể treo tới hết hạn mới báo lỗi.
        val now = clock()
        when {
            stoppedAt != null -> if (answers() && opens()) reopenedAt = clock()
            answers() -> missedAt = null
            missedAt == null -> missedAt = now
            else -> stoppedAt = missedAt
        }
    }
}

/** Người thao tác khởi động lại máy Edge, ở [STEP] của TCCPB_014; web phải tự mở lại trong [limit]. */
internal class EdgeRestart(
    private val operator: OperatorWatch, private val server: ServerWatch, private val limit: Duration, private val confirmLimit: Duration = CONFIRM_LIMIT,
) {
    class Times(val started: Instant, val reopened: Instant)

    fun measure(): Times {
        val request = operator.ask("edge-restarted", STEP, "Khởi động lại máy Edge, ghi giờ bắt đầu khởi động lại. Sau đó không thao tác gì trên máy Edge.")
        val started = operator.follow(request, confirmLimit, limit, { server.reopenedAt != null }, server::observe)
            ?: blockedAt(STEP, "chưa có xác nhận đã khởi động lại máy Edge")
        val stopped = server.stoppedAt ?: blockedAt(STEP, "không thấy web ngừng trả lời nên chưa có bằng chứng máy Edge đã khởi động lại")
        if (stopped < started) blockedAt(STEP, "giờ khởi động lại được ghi muộn hơn lúc web ngừng trả lời nên không đo được thời gian")
        val reopened = server.reopenedAt
        assertTrue(reopened != null && reopened <= started + limit, "Bước $STEP: web chưa mở lại trong ${limit.toSeconds()} giây từ lúc khởi động lại")
        assertNotNull(reopened)
        return Times(started, reopened)
    }

    companion object {
        val CONFIRM_LIMIT: Duration = Duration.ofMinutes(15)
        private const val STEP = 5
    }
}
