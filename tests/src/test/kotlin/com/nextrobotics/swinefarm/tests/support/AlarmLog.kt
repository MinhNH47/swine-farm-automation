package com.nextrobotics.swinefarm.tests.support

import com.nextrobotics.swinefarm.core.utils.TimeText
import java.nio.file.Files
import java.text.Normalizer
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit

/** Các khoảng loa phát và đèn sáng trong một lượt quan sát, do người ở phòng bảo vệ ghi lại. */
internal class AlarmLog private constructor(val siren: List<Period>, val light: List<Period>) {

    /** [off] là null khi lúc ghi thiết bị vẫn còn bật. */
    data class Period(val on: Instant, val off: Instant?) {
        fun covers(time: Instant): Boolean =
            time.wholeSecond() >= on.wholeSecond() && (off == null || time.wholeSecond() <= off.wholeSecond())
    }

    /** Thiết bị đã bật từ trước [since]: không biết do event nào, lượt quan sát phải làm lại. */
    fun early(since: Instant): List<String> =
        listOf(SIREN to siren, LIGHT to light).filter { (_, periods) -> periods.any { it.on < since.wholeSecond() } }.map { it.first }

    /** Thiết bị bật kể từ [from], trước [until] nếu có. */
    fun switchedOn(from: Instant, until: Instant? = null): List<String> =
        listOf(SIREN to siren, LIGHT to light)
            .filter { (_, periods) -> periods.any { it.on >= from.wholeSecond() && (until == null || it.on < until.wholeSecond()) } }.map { it.first }

    /** Đèn sáng một mạch từ lần bật đầu tới ít nhất [time]. */
    fun litThrough(time: Instant): Boolean = light.firstOrNull()?.covers(time) == true

    /** null khi loa phát trong [limit] kể từ [since]. */
    fun sirenStart(since: Instant, limit: Duration = START_LIMIT): String? = lateStart(siren, since, limit)

    /** null khi đèn sáng trong [limit] kể từ [since]. */
    fun lightStart(since: Instant, limit: Duration = START_LIMIT): String? = lateStart(light, since, limit)

    /** Số giây từ [since] tới lúc loa phát lần đầu, null khi loa không phát. */
    fun sirenDelay(since: Instant): String? = siren.firstOrNull()?.let { seconds(Duration.between(since, it.on)) }

    /** null khi loa phát đúng một lần và tự tắt sau 3 đến 5 giây. */
    fun sirenOnce(): String? {
        val period = siren.singleOrNull() ?: return "phát ${siren.size} lần"
        val lasted = Duration.between(period.on, period.off ?: return "chưa tự tắt")
        return if (lasted in SIREN_LENGTH) null else "phát ${seconds(lasted)} giây"
    }

    /** null khi đèn sáng một mạch tới lúc web mở hoặc xử lý event ([handled]) rồi tắt trong [LIGHT_OFF_LIMIT]. */
    fun lightUntil(handled: Instant): String? {
        val period = light.singleOrNull() ?: return "sáng ${light.size} lượt"
        val off = period.off ?: return "vẫn sáng"
        val delay = Duration.between(handled.wholeSecond(), off.wholeSecond())
        return when {
            delay.isNegative -> "tắt trước đó ${seconds(delay.negated())} giây"
            delay > LIGHT_OFF_LIMIT -> "tắt sau ${seconds(delay)} giây"
            else -> null
        }
    }

    private fun lateStart(periods: List<Period>, since: Instant, limit: Duration): String? {
        val first = periods.firstOrNull() ?: return "không bật"
        val delay = Duration.between(since.wholeSecond(), first.on.wholeSecond())
        return if (delay > limit) "bật sau ${seconds(delay)} giây" else null
    }

    companion object {
        private const val SIREN = "loa"
        private const val LIGHT = "den"
        private const val NEVER = "khong-bat"
        private const val STILL_ON = "van-bat"
        private const val ARROW = "->"
        private val START_LIMIT: Duration = Duration.ofSeconds(5)

        /** Độ lệch cho phép do người bấm giờ. TC chưa cho lệch nên đang là 0. */
        private val SIREN_TOLERANCE: Duration = Duration.ZERO
        private val SIREN_LENGTH = (Duration.ofSeconds(3) - SIREN_TOLERANCE)..(Duration.ofSeconds(5) + SIREN_TOLERANCE)

        /** Hạn đèn tắt sau khi web mở hoặc xử lý event. TC chưa ghi số nên tạm dùng 10 giây, đổi hạn thì sửa ở đây. */
        val LIGHT_OFF_LIMIT: Duration = Duration.ofSeconds(10)
        private val CLOCK = Regex("""\d{2}:\d{2}:\d{2}(\.\d+)?""")
        private val TENTHS = Regex("""\d{2}:\d{2}:\d{2}\.\d+""")

        /** Hướng dẫn gửi kèm tệp ready cho người đứng tại phòng bảo vệ. */
        val NOTE = listOf(
            "Ghi tệp confirmed đúng 2 dòng cho lượt vừa quan sát, giờ theo đồng hồ chỉnh khớp máy chạy test:",
            "$SIREN = <giờ phát> $ARROW <giờ tắt>, luôn ghi phần mười giây sau dấu chấm kể cả số 0, ví dụ $SIREN = 21:14:32.4 $ARROW 21:14:36.0",
            "$LIGHT = <giờ sáng> $ARROW <giờ tắt>, ghi tới giây, còn sáng lúc ghi thì viết $STILL_ON thay cho giờ tắt",
            "Bật lại nhiều lần thì ghi đủ các lần, cách nhau bằng dấu phẩy. Không bật lần nào thì ghi $NEVER.",
        )

        /** null khi chưa có kết quả dùng được. Tệp có nội dung mà sai dạng thì gửi nội dung cho [rejected]. */
        fun read(request: InstallationCheckpoints.Request, day: LocalDate, rejected: (String) -> Unit = {}): AlarmLog? {
            // Đọc byte để tệp lưu sai mã hóa vẫn báo được là sai dạng
            val text = runCatching { String(Files.readAllBytes(request.confirmed)) }.getOrNull()?.takeIf(String::isNotBlank) ?: return null
            return parse(text, day) ?: null.also { rejected(text) }
        }

        /** Lúc loa chắc chắn đang phát, khi đã biết loa phát sau [delay] kể từ giờ publish. */
        fun whileSirenSounds(published: Instant, delay: Duration): Instant =
            // Giờ publish bỏ phần lẻ nên lúc loa phát lệch tối đa 1 giây về hai phía, còn loa phát ít nhất 3 giây
            published.plus(delay).plusSeconds(1)

        /** null khi thiếu loa hoặc đèn, sai dạng, giờ loa thiếu phần mười giây, các khoảng không theo thứ tự giờ, hoặc giờ còn ở tương lai. */
        fun parse(text: String, day: LocalDate, now: Instant = Instant.now()): AlarmLog? {
            val lines = text.removePrefix("\uFEFF").lines().map(String::trim).filter(String::isNotEmpty)
                .map { line -> plain(line.substringBefore('=')) to line.substringAfter('=', "").trim() }
            if (lines.map { it.first }.sorted() != listOf(SIREN, LIGHT).sorted()) return null
            val periods = lines.associate { (device, value) -> device to (periods(value, day, now, if (device == SIREN) TENTHS else CLOCK) ?: return null) }
            return AlarmLog(periods.getValue(SIREN), periods.getValue(LIGHT))
        }

        private fun periods(value: String, day: LocalDate, now: Instant, clock: Regex): List<Period>? {
            if (plain(value) == NEVER) return emptyList()
            val periods = value.split(',').map { part ->
                val ends = part.split(ARROW).map(String::trim)
                if (ends.size != 2) return null
                Period(time(ends[0], day, clock) ?: return null, if (plain(ends[1]) == STILL_ON) null else time(ends[1], day, clock) ?: return null)
            }
            val times = periods.flatMap { listOfNotNull(it.on, it.off) }
            return periods.takeIf {
                periods.dropLast(1).none { it.off == null } && times.zipWithNext().all { (first, next) -> first <= next } && times.last() <= now
            }
        }

        private fun time(text: String, day: LocalDate, clock: Regex): Instant? = text.takeIf(clock::matches)
            ?.let { runCatching { LocalTime.parse(it) }.getOrNull() }?.atDate(day)?.atZone(TimeText.VN_ZONE)?.toInstant()

        /** "Không bật", "khong bat" và "khong-bat" là một, dù dấu gõ dựng sẵn hay tổ hợp. */
        private fun plain(text: String): String = Normalizer.normalize(text, Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "").lowercase().replace('đ', 'd').trim().replace(Regex("[\\s-]+"), "-")

        /** Giờ publish và giờ đèn chỉ tới giây nên hai mốc được so sau khi bỏ phần lẻ. Riêng độ dài của loa tính cả phần lẻ. */
        private fun Instant.wholeSecond(): Instant = truncatedTo(ChronoUnit.SECONDS)

        private fun seconds(time: Duration): String = (time.toMillis() / 1000.0).toBigDecimal().stripTrailingZeros().toPlainString()
    }
}
