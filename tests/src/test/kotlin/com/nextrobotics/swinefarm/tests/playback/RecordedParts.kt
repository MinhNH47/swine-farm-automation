package com.nextrobotics.swinefarm.tests.playback

import com.nextrobotics.swinefarm.api.spec.CameraRecordingSpec.Coverage
import com.nextrobotics.swinefarm.api.spec.CameraRecordingSpec.Interval
import com.nextrobotics.swinefarm.core.utils.TimeText.VN_ZONE
import java.time.Duration
import java.time.Instant
import java.time.LocalDate

/** Phần có bản ghi của một ô 30 phút, đọc từ nhãn hiện khi rê chuột và màu của ô. */
internal object RecordedParts {
    private val RANGE = Regex("""(\d{2}):(\d{2})\s*[–-]\s*(\d{2}):(\d{2})""")

    /** Nhãn chỉ ghi tới phút, nên mỗi đầu khoảng được lệch tối đa 1 phút. */
    val TOLERANCE: Duration = Duration.ofMinutes(1)

    /**
     * Nhãn luôn có khung giờ [slot]; các khoảng còn lại là phần đã ghi. Không có khoảng nào khác thì ô ghi đủ hoặc trống theo [recorded].
     * null khi nhãn thiếu khung giờ của ô.
     */
    fun read(day: LocalDate, slot: String, tooltip: String?, recorded: Boolean): List<Interval>? {
        val ranges = RANGE.findAll(tooltip.orEmpty()).map { interval(day, it) }.toMutableList()
        val frame = interval(day, RANGE.matchEntire(slot) ?: return null)
        if (!ranges.remove(frame)) return null
        return ranges.ifEmpty { if (recorded) listOf(frame) else emptyList() }
    }

    /**
     * Khoảng mất ghi từ [lost] tới [back] phải nằm ngoài phần có bản ghi, ghi lại từ [back] tới chậm nhất [online] và duy trì tới [until].
     * [before] khác null thì phần [before] ngay trước [lost] cũng phải có bản ghi. Trả các điểm sai.
     */
    fun gapProblems(shown: Coverage, lost: Instant, back: Instant, until: Instant, before: Duration?, online: Instant = back): List<String> = listOfNotNull(
        "khoảng mất ghi vẫn nằm trong phần có bản ghi".takeIf { shown.intersects(lost + TOLERANCE, back - TOLERANCE) },
        "phần trước lúc mất ghi không có bản ghi".takeIf { before != null && !shown.covers(lost - before, lost - TOLERANCE - com.nextrobotics.swinefarm.tests.support.OPERATOR_CLOCK_LEAD) },
        "phần sau khi camera Online không có bản ghi".takeIf { !shown.covers(online + TOLERANCE, until) },
    )

    /**
     * true khi [reopened] chỉ kịp [limit] nhờ giờ khởi động lại được ghi [started]: bản ghi trong [parts] đã dừng trước đó và
     * tính từ lúc dừng thì quá hạn. Bản ghi dừng sớm có thể do mất đoạn cuối, cũng có thể do giờ được ghi muộn, nên không kết luận được.
     */
    fun dependsOnWrittenTime(parts: List<Interval>, started: Instant, reopened: Instant, limit: Duration): Boolean {
        val last = parts.filter { it.start < started }.maxOfOrNull { minOf(it.end, started) } ?: return true
        return last < started - TOLERANCE && reopened > last + limit
    }

    private fun interval(day: LocalDate, match: MatchResult): Interval {
        val (startHour, startMinute, endHour, endMinute) = match.destructured
        fun at(hour: String, minute: String) = day.atStartOfDay(VN_ZONE).plusMinutes(hour.toLong() * 60 + minute.toLong()).toInstant()
        return Interval(at(startHour, startMinute), at(endHour, endMinute))
    }
}
