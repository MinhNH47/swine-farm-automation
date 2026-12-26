package com.nextrobotics.swinefarm.tests.support

import com.google.gson.JsonObject
import com.nextrobotics.swinefarm.api.spec.EventResponseSpec
import com.nextrobotics.swinefarm.core.utils.TimeText
import java.time.LocalDate
import java.util.Locale

/** Số event đã đóng trong ngày mà web hiện, theo từng Status. */
data class ClosedToday(val resolved: Int, val falsePositive: Int) {
    /** Chữ box "False Positive Rate" phải hiện. */
    val rate: String get() = if (resolved + falsePositive == 0) NO_RATE
        else String.format(Locale.ROOT, "%.1f%%", 100.0 * falsePositive / (resolved + falsePositive))

    fun plus(resolved: Int, falsePositive: Int) = ClosedToday(this.resolved + resolved, this.falsePositive + falsePositive)

    companion object {
        const val NO_RATE = "—"
        private const val LOW = "Low"

        /** Mức Low chỉ có trong nhật ký, web không hiện và không tính vào box dù API có thể trả về. */
        fun shown(events: List<JsonObject>): List<JsonObject> = events.filter { EventResponseSpec.severity(it) != LOW }

        /** Số event có giờ phát hiện trong ngày [day] theo giờ Việt Nam. null khi có event không đọc được giờ. */
        fun count(events: List<JsonObject>, day: LocalDate): Int? {
            val days = events.map { EventResponseSpec.time(it)?.atZone(TimeText.VN_ZONE)?.toLocalDate() ?: return null }
            return days.count { it == day }
        }
    }
}

/**
 * Lỗi của box "False Positive Rate" quanh lần đổi Status cuối [change], null khi box đúng.
 * Box phải đang đúng [from] rồi mới đổi sang [to]: box đứng yên có thể trùng sẵn với [to].
 * [observe] chờ điều kiện trong hạn của TC, tính từ mốc `System.nanoTime()` được truyền vào.
 */
internal fun rateProblem(
    from: ClosedToday,
    to: ClosedToday,
    read: () -> String?,
    observe: (started: Long, condition: () -> Boolean) -> Boolean,
    change: () -> Unit,
): String? {
    val ready = observe(System.nanoTime()) { read() == from.rate }
    val before = read()
    val started = System.nanoTime()
    change()
    val updated = observe(started) { read() == to.rate }
    return when {
        !ready -> "trước lần đổi Status cuối đang là $before, cần ${from.rate}"
        !updated -> "sau 5 giây đang là ${read()}, cần ${to.rate}"
        else -> null
    }
}
