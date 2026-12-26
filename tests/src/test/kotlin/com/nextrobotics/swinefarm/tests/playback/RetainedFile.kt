package com.nextrobotics.swinefarm.tests.playback

import com.nextrobotics.swinefarm.api.spec.CameraRecordingSpec
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.utils.TimeText
import com.nextrobotics.swinefarm.tests.support.DeleteTarget
import com.nextrobotics.swinefarm.tests.support.blockedAt
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.util.concurrent.TimeUnit

/** Kiểm tệp còn hạn của TCCPB_013 trước khi dọn dữ liệu, vì tệp chọn sai thì lượt dọn đúng cũng làm ca Fail. */
internal object RetainedFile {
    private const val KEY = "SF_CPB_FILE_RETAINED"

    /** Hạn lưu trong lúc chạy ca. */
    private val RETENTION: Duration = Duration.ofDays(1)

    /** Thời gian để dev rút hạn lưu, dọn dữ liệu và test đọc lại tệp. */
    private val CLEANUP: Duration = Duration.ofMinutes(30)
    private const val TIMER_SLACK_MS = 500L

    /** Bản ghi cho lệnh DELETE vào [file]; [known] là danh sách bản ghi của ngày chạy [today]. Đường dẫn xóa ở khóa [pathKey]. */
    fun target(pathKey: String, file: String, known: ApiResult, today: LocalDate, now: Instant = Instant.now()): DeleteTarget {
        val start = CameraRecordingSpec.startOf(known, file)
            ?: blockedAt(3, "danh sách bản ghi hôm nay của camera không có đúng một đoạn với tệp của $KEY; tệp phải quay trong hôm nay")
        val expires = TimeText.parseInstant(start)?.plus(RETENTION) ?: blockedAt(3, "không đọc được giờ bắt đầu của tệp ở $KEY")
        if (expires < now + CLEANUP) blockedAt(3, "tệp của $KEY sẽ quá 1 ngày trước khi dọn dữ liệu xong, cần tệp quay trong hôm nay và mới hơn")
        return DeleteTarget(pathKey, file, known, listOf(start), mapOf("date" to today))
    }

    /** Chạy [read] trước khi dọn dữ liệu. Một GET không xong trong [limitMs] thì Blocked tại [step], nêu [what]; lỗi mạng khác giữ nguyên. */
    fun <T> readInTime(step: Int, what: String, limitMs: Long = EnvConfig.defaultTimeoutMs.toLong(), read: () -> T): T {
        val started = System.nanoTime()
        return try {
            read()
        } catch (e: IllegalStateException) {
            if (TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - started) < limitMs - TIMER_SLACK_MS) throw e
            blockedAt(step, "$what chưa xong sau ${limitMs / 1000} giây (${e.message}), cần tệp nhỏ hơn; chưa dọn dữ liệu, chưa gửi lệnh xóa")
        }
    }
}
