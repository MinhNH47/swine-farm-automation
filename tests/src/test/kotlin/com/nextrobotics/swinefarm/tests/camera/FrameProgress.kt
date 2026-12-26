package com.nextrobotics.swinefarm.tests.camera

import java.time.Duration
import java.time.Instant

/**
 * Dịch vụ còn xử lý khi thời điểm khung hình gần nhất tăng đủ [times] lần, mỗi lần ít nhất [gap].
 * Một lần tăng chưa đủ: dịch vụ đã đứng vẫn có thể xử lý nốt khung đang dở.
 */
internal class FrameProgress(private val gap: Duration, private val times: Int) {
    private var last: Instant? = null
    private var advanced = 0

    /** Nhận thời điểm vừa đọc từ API, trả true khi đã tăng đủ. */
    fun observe(time: Instant?): Boolean {
        val previous = last
        if (time != null && (previous == null || time >= previous + gap)) {
            if (previous != null) advanced++
            last = time
        }
        return advanced >= times
    }
}
