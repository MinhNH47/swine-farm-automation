package com.nextrobotics.swinefarm.tests.playback

import java.time.Instant

/** Ghi lần API báo camera mất Online và các lần Online lại sau đó. [read] trả null khi chưa đọc được API. */
internal class CameraStatusWatch(private val read: () -> String?) {
    var lostAt: Instant? = null
        private set

    /** Lần đọc gần nhất còn mất kết nối. Camera Online lại trong khoảng từ đây tới [backAt]. */
    var lostUntil: Instant? = null
        private set

    /** Lần đầu Online lại, dùng để biết giờ thao tác được ghi có muộn không. */
    var firstBackAt: Instant? = null
        private set

    /** Lần Online gần nhất mà sau đó camera chưa rớt lại. */
    var backAt: Instant? = null
        private set

    /** [now] lấy trước khi đọc API: trạng thái mới đã có muộn nhất ở lần đọc này. */
    fun observe(now: Instant = Instant.now()) {
        val status = read() ?: return
        if (!status.equals("Online", ignoreCase = true)) {
            lostAt = lostAt ?: now
            lostUntil = now
            backAt = null
        } else if (lostAt != null) {
            firstBackAt = firstBackAt ?: now
            backAt = backAt ?: now
        }
    }
}
