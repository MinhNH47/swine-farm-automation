package com.nextrobotics.swinefarm.tests.performance

import com.nextrobotics.swinefarm.tests.playback.ServerWatch
import com.nextrobotics.swinefarm.tests.support.ActionTime
import com.nextrobotics.swinefarm.tests.support.blockedAt
import java.time.Duration
import java.time.Instant

internal fun restartClock(start: Instant, watch: ServerWatch): ActionTime {
    val stopped = watch.stoppedAt ?: blockedAt(3, "không thấy Edge ngừng trả lời")
    if (stopped < start) blockedAt(3, "lần ngừng trả lời xảy ra trước giờ khởi động đã ghi")
    return ActionTime(start, start)
}

// Host uptime chỉ hiển thị tới phút. Hai lần đọc cùng phút có thể chênh dưới 60 giây.
internal fun resetObserved(before: Long, after: Long, elapsed: Duration): Boolean =
    before > 0 && !elapsed.isNegative && after in 0..elapsed.toMinutes() && after < before + elapsed.toMinutes()
