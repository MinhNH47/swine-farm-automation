package com.nextrobotics.swinefarm.tests.playback

import com.nextrobotics.swinefarm.tests.support.InstallationCheckpoints
import java.nio.file.Files
import java.text.Normalizer
import java.time.Duration
import java.time.LocalTime

/** Giờ người kiểm đọc trên đồng hồ đặt trong khung hình; [time] null là không thấy đồng hồ. */
internal class ClockReading private constructor(val time: LocalTime?) {
    companion object {
        private val CLOCK = Regex("""\d{2}:\d{2}:\d{2}""")
        private val NOT_SEEN = Regex("""khong[\s-]*thay""")
        private const val HALF_DAY = 43_200L
        private const val DAY = 86_400L

        const val NOTE = "Đọc đồng hồ trong khung hình đang dừng, ghi tệp .confirmed cùng tên đúng 1 dòng: hh:mm:ss, hoặc khong thay"

        /** null khi chưa có kết quả dùng được; tệp có nội dung mà sai dạng thì gửi nội dung cho [rejected]. */
        fun read(request: InstallationCheckpoints.Request, rejected: (String) -> Unit): ClockReading? {
            val text = runCatching { String(Files.readAllBytes(request.confirmed)) }.getOrNull()?.takeIf(String::isNotBlank) ?: return null
            return parse(text) ?: null.also { rejected(text) }
        }

        fun parse(text: String): ClockReading? {
            val value = Normalizer.normalize(text.removePrefix("\uFEFF").trim(), Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "").lowercase()
            if (NOT_SEEN.matches(value)) return ClockReading(null)
            return value.takeIf(CLOCK::matches)?.let { runCatching { LocalTime.parse(it) }.getOrNull() }?.let(::ClockReading)
        }

        /** Số giây [shown] nhanh hơn [actual], âm khi chậm hơn. Hai mốc ở hai phía 0 giờ vẫn tính đúng. */
        fun offsetSeconds(shown: LocalTime, actual: LocalTime): Long {
            val difference = Duration.between(actual, shown).toSeconds()
            return when {
                difference > HALF_DAY -> difference - DAY
                difference < -HALF_DAY -> difference + DAY
                else -> difference
            }
        }
    }
}
