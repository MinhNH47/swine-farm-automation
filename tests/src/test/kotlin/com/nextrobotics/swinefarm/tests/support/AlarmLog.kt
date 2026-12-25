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
        fun covers(time: Instant): Boolean = time >= on && (off == null || time <= off)
    }

    /** Thiết bị đã bật từ trước [since]: không biết do event nào, lượt quan sát phải làm lại. */
    fun early(since: Instant): List<String> =
        listOf(SIREN to siren, LIGHT to light).filter { (_, periods) -> periods.any { it.on < since.wholeSecond() } }.map { it.first }

    /** null khi loa phát trong [limit] kể từ [since]. */
    fun sirenStart(since: Instant, limit: Duration = START_LIMIT): String? = lateStart(siren, since, limit)

    /** null khi đèn sáng trong [limit] kể từ [since]. */
    fun lightStart(since: Instant, limit: Duration = START_LIMIT): String? = lateStart(light, since, limit)

    /** null khi loa phát đúng một lần và tự tắt sau 3 đến 5 giây. */
    fun sirenOnce(): String? {
        val period = siren.singleOrNull() ?: return "phát ${siren.size} lần"
        val lasted = Duration.between(period.on, period.off ?: return "chưa tự tắt")
        return if (lasted in SIREN_LENGTH) null else "phát ${seconds(lasted)} giây"
    }

    /** null khi đèn sáng một mạch tới lúc web mở hoặc xử lý event ([handled]) rồi tắt. */
    fun lightUntil(handled: Instant): String? {
        val period = light.singleOrNull() ?: return "sáng ${light.size} lượt"
        val off = period.off ?: return "vẫn sáng"
        val early = Duration.between(off, handled.wholeSecond())
        return if (early.isPositive) "tắt trước đó ${seconds(early)} giây" else null
    }

    private fun lateStart(periods: List<Period>, since: Instant, limit: Duration): String? {
        val first = periods.firstOrNull() ?: return "không bật"
        val delay = Duration.between(since.wholeSecond(), first.on)
        return if (delay > limit) "bật sau ${seconds(delay)} giây" else null
    }

    companion object {
        private const val SIREN = "loa"
        private const val LIGHT = "den"
        private const val NEVER = "khong-bat"
        private const val STILL_ON = "van-bat"
        private const val ARROW = "->"
        private val START_LIMIT: Duration = Duration.ofSeconds(5)
        private val SIREN_LENGTH = Duration.ofSeconds(3)..Duration.ofSeconds(5)
        private val CLOCK = Regex("""\d{2}:\d{2}:\d{2}(\.\d+)?""")

        /** Hướng dẫn gửi kèm tệp ready cho người đứng tại phòng bảo vệ. */
        val NOTE = listOf(
            "Ghi tệp confirmed đúng 2 dòng cho lượt vừa quan sát, giờ theo đồng hồ chỉnh khớp máy chạy test:",
            "$SIREN = <giờ phát> $ARROW <giờ tắt>, ví dụ $SIREN = 21:14:32 $ARROW 21:14:36",
            "$LIGHT = <giờ sáng> $ARROW <giờ tắt>, còn sáng lúc ghi thì viết $STILL_ON thay cho giờ tắt",
            "Bật lại nhiều lần thì ghi đủ các lần, cách nhau bằng dấu phẩy. Không bật lần nào thì ghi $NEVER.",
        )

        /** null khi chưa có kết quả dùng được. Tệp có nội dung mà sai dạng thì gửi nội dung cho [rejected]. */
        fun read(request: InstallationCheckpoints.Request, day: LocalDate, rejected: (String) -> Unit = {}): AlarmLog? {
            // Đọc byte để tệp lưu sai mã hóa vẫn báo được là sai dạng
            val text = runCatching { String(Files.readAllBytes(request.confirmed)) }.getOrNull()?.takeIf(String::isNotBlank) ?: return null
            return parse(text, day) ?: null.also { rejected(text) }
        }

        /** null khi thiếu loa hoặc đèn, sai dạng, các khoảng không theo thứ tự giờ, hoặc giờ còn ở tương lai. */
        fun parse(text: String, day: LocalDate, now: Instant = Instant.now()): AlarmLog? {
            val lines = text.removePrefix("\uFEFF").lines().map(String::trim).filter(String::isNotEmpty)
                .map { line -> plain(line.substringBefore('=')) to line.substringAfter('=', "").trim() }
            if (lines.map { it.first }.sorted() != listOf(SIREN, LIGHT).sorted()) return null
            val periods = lines.associate { (device, value) -> device to (periods(value, day, now) ?: return null) }
            return AlarmLog(periods.getValue(SIREN), periods.getValue(LIGHT))
        }

        private fun periods(value: String, day: LocalDate, now: Instant): List<Period>? {
            if (plain(value) == NEVER) return emptyList()
            val periods = value.split(',').map { part ->
                val ends = part.split(ARROW).map(String::trim)
                if (ends.size != 2) return null
                Period(time(ends[0], day) ?: return null, if (plain(ends[1]) == STILL_ON) null else time(ends[1], day) ?: return null)
            }
            val times = periods.flatMap { listOfNotNull(it.on, it.off) }
            return periods.takeIf {
                periods.dropLast(1).none { it.off == null } && times.zipWithNext().all { (first, next) -> first <= next } && times.last() <= now
            }
        }

        private fun time(text: String, day: LocalDate): Instant? = text.takeIf(CLOCK::matches)
            ?.let { runCatching { LocalTime.parse(it) }.getOrNull() }?.atDate(day)?.atZone(TimeText.VN_ZONE)?.toInstant()

        /** "Không bật", "khong bat" và "khong-bat" là một, dù dấu gõ dựng sẵn hay tổ hợp. */
        private fun plain(text: String): String = Normalizer.normalize(text, Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "").lowercase().replace('đ', 'd').trim().replace(Regex("[\\s-]+"), "-")

        /** Giờ do người ghi chỉ tới giây nên so với mốc đã bỏ phần lẻ. */
        private fun Instant.wholeSecond(): Instant = truncatedTo(ChronoUnit.SECONDS)

        private fun seconds(time: Duration): String = (time.toMillis() / 1000.0).toBigDecimal().stripTrailingZeros().toPlainString()
    }
}
