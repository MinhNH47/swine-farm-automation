package com.nextrobotics.swinefarm.tests.vehicle

import com.google.gson.JsonObject
import com.nextrobotics.swinefarm.api.spec.EventResponseSpec
import com.nextrobotics.swinefarm.core.utils.TimeText
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * Trang AI Events tại một thời điểm. So hai lần đọc để biết box tăng vì lượt xe đang kiểm hay vì event khác.
 * [rows] là nội dung dòng trên bảng theo mã event, [counts] là 3 box đếm, [rate] null khi box hiện "—",
 * [closed] là tổng event Resolved và False Positive trên API.
 */
data class EventBoard(
    val day: LocalDate,
    val events: List<JsonObject>,
    val rows: Map<String, String>,
    val counts: List<Int>,
    val rate: Double?,
    val closed: List<Int?>,
) {
    /** [failures] là lỗi do lượt xe; [unclear] là lý do chưa kết luận được vì có event khác xen vào. */
    class Change(val failures: List<String>, val unclear: List<String>)

    private val ids = events.mapNotNull(EventResponseSpec::id).toSet() + rows.keys

    /** Event trong [current] đến sau lần đọc này. Mức Low không hiện trên web nên không tính. */
    fun arrivals(current: List<JsonObject>): List<JsonObject> =
        current.filter { EventResponseSpec.id(it) !in ids && EventResponseSpec.severity(it) != LOW }

    fun changeTo(later: EventBoard, scope: PassScope): Change {
        val failures = mutableListOf<String>()
        val unclear = mutableListOf<String>()
        val (own, others) = arrivals(later.events).partition(scope::owns)
        val shown = later.rows.filter { (id, text) -> id !in ids && scope.names(text) }.keys
        val found = own.mapNotNull(EventResponseSpec::id).toSet() + shown
        if (found.isNotEmpty()) failures += "có event của lượt: $found"
        when {
            later.day != day -> unclear += "qua 00:00 trong lúc chạy nên box đã đếm lại"
            later.events.isNotEmpty() && later.events.none { EventResponseSpec.id(it) in ids } && events.isNotEmpty() ->
                unclear += "event mới lấp hết trang API nên không đếm đủ"
            others.any { EventResponseSpec.time(it) == null } -> unclear += "có event khác không đọc được giờ"
            else -> compareBoxes(later, others, failures, unclear)
        }
        if (others.isNotEmpty()) unclear += otherEventNote(others)
        return Change(failures, unclear)
    }

    private fun compareBoxes(later: EventBoard, others: List<JsonObject>, failures: MutableList<String>, unclear: MutableList<String>) {
        val severities = others.filter { EventResponseSpec.time(it)?.atZone(TimeText.VN_ZONE)?.toLocalDate() == day }
            .map(EventResponseSpec::severity)
        val expected = listOf(severities.size, severities.count { it in URGENT }, severities.count { it == MEDIUM })
        BOXES.forEachIndexed { i, box ->
            val extra = later.counts[i] - counts[i] - expected[i]
            if (extra > 0) failures += "box $box tăng ${later.counts[i] - counts[i]}, event khác chỉ có ${expected[i]}"
            if (extra < 0 && expected[i] > 0) unclear += "box $box chưa cộng đủ ${expected[i]} event khác"
        }
        if ((later.rate ?: 0.0) > (rate ?: 0.0)) {
            if (null !in closed && closed == later.closed) failures += "tỉ lệ báo động giả tăng từ $rate lên ${later.rate}"
            else unclear += "có event khác đổi trạng thái nên không xét được tỉ lệ báo động giả"
        }
    }

    companion object {
        private const val LOW = "Low"
        private const val MEDIUM = "Medium"
        private val URGENT = setOf("Critical", "High")
        private val BOXES = listOf("sự kiện hôm nay", "Critical và High", "Medium")
        private val CLOCK = DateTimeFormatter.ofPattern("HH:mm:ss")

        /** Lý do Blocked khi có [events] không phải của lượt. */
        fun otherEventNote(events: List<JsonObject>): String = "có event không phải của lượt ở camera " + events.joinToString {
            "${EventResponseSpec.camera(it)} lúc ${EventResponseSpec.time(it)?.atZone(TimeText.VN_ZONE)?.format(CLOCK)}"
        } + ", cần dev tạm dừng pipeline của các camera khác"
    }
}
