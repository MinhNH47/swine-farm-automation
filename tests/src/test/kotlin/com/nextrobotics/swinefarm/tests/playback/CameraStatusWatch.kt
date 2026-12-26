package com.nextrobotics.swinefarm.tests.playback

import java.time.Instant

/** Ghi lần API báo camera mất Online và lần Online lại sau đó. [read] trả null khi chưa đọc được API. */
internal class CameraStatusWatch(private val read: () -> String?) {
    var lostAt: Instant? = null
        private set
    var backAt: Instant? = null
        private set

    fun observe(now: Instant = Instant.now()) {
        val status = read() ?: return
        if (!status.equals("Online", ignoreCase = true)) {
            lostAt = lostAt ?: now
            backAt = null
        } else if (lostAt != null) {
            backAt = backAt ?: now
        }
    }
}
