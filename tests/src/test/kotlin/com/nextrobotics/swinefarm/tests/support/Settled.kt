package com.nextrobotics.swinefarm.tests.support

import com.nextrobotics.swinefarm.core.base.BasePage
import java.util.concurrent.TimeUnit

/** Giá trị của [read] sau khi [ready] và giữ nguyên trong [stillMs]; null khi hết [timeoutMs] vẫn chưa có hoặc còn đổi. */
internal fun <T : Any> BasePage.settled(stillMs: Long, timeoutMs: Long, ready: () -> Boolean, read: () -> T?): T? {
    var value: T? = null
    var since = System.nanoTime()
    val still = waitUntil(timeoutMs) {
        val now = if (ready()) read() else null
        if (now != value) {
            value = now
            since = System.nanoTime()
        }
        now != null && TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - since) >= stillMs
    }
    return value.takeIf { still }
}
