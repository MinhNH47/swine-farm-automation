package com.nextrobotics.swinefarm.tests.installation

import com.nextrobotics.swinefarm.core.utils.TimeText
import com.nextrobotics.swinefarm.tests.support.InstallationCheckpoints
import java.nio.file.Files
import java.text.Normalizer
import java.time.Duration
import java.time.Instant

/** Kết quả quan sát loa và đèn sau một event: giờ bật của từng thiết bị, null là không bật. */
internal class AlarmReport private constructor(private val times: Map<String, Instant?>) {
    /** Thiết bị không bật hoặc bật muộn hơn [LIMIT] sau [occurred]. */
    fun failures(occurred: Instant): List<String> = times.mapNotNull { (device, time) ->
        when {
            time == null -> "$device không bật"
            Duration.between(occurred, time) > LIMIT -> "$device bật sau ${Duration.between(occurred, time).toSeconds()} giây"
            else -> null
        }
    }

    /** Thiết bị có giờ bật trước [occurred]: không chứng minh được do event này. */
    fun early(occurred: Instant): List<String> = times.filterValues { it != null && it < occurred }.keys.toList()

    companion object {
        private const val SPEAKER = "loa"
        private const val LIGHT = "den"
        private const val OFF = "khong-bat"
        private val LIMIT: Duration = Duration.ofSeconds(5)

        /** Hướng dẫn gửi kèm tệp ready cho người đứng tại phòng bảo vệ. */
        val NOTE = listOf(
            "Trước khi có event, loa và đèn ở phòng bảo vệ phải đang tắt. Dùng cùng nguồn giờ với người tạo event.",
            "Quan sát hết 5 giây sau event rồi ghi tệp confirmed đúng 2 dòng, chữ không dấu:",
            "$SPEAKER = <giờ loa phát, ví dụ 2026-12-16T21:14:32+07:00> hoặc $SPEAKER = $OFF",
            "$LIGHT = <giờ đèn sáng> hoặc $LIGHT = $OFF",
        )

        /** null khi chưa có kết quả dùng được; tệp có nội dung mà sai dạng thì gửi nội dung cho [rejected]. */
        fun read(request: InstallationCheckpoints.Request, rejected: (String) -> Unit = {}): AlarmReport? {
            // Đọc byte để tệp lưu sai mã hóa vẫn báo được là sai dạng
            val text = runCatching { String(Files.readAllBytes(request.confirmed)) }.getOrNull()?.takeIf(String::isNotBlank) ?: return null
            return parse(text) ?: null.also { rejected(text) }
        }

        /** null khi thiếu kết quả của loa hoặc đèn, sai dạng, hoặc giờ còn ở tương lai. */
        fun parse(text: String): AlarmReport? {
            val lines = text.removePrefix("\uFEFF").lines().map(String::trim).filter(String::isNotEmpty).map { line ->
                plain(line.substringBefore('=')) to line.substringAfter('=', "").trim()
            }
            if (lines.map { it.first }.sorted() != listOf(SPEAKER, LIGHT).sorted()) return null
            return AlarmReport(lines.associate { (device, value) ->
                device to if (plain(value) == OFF) null
                    else TimeText.parseInstant(value)?.takeIf { it <= Instant.now() } ?: return null
            })
        }

        /** "Không bật", "khong bat" và "khong-bat" là một, dù dấu gõ dựng sẵn hay tổ hợp. */
        private fun plain(text: String): String = Normalizer.normalize(text, Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "").lowercase().replace('đ', 'd').trim().replace(Regex("[\\s-]+"), "-")
    }
}
