package com.nextrobotics.swinefarm.tests.installation

import com.nextrobotics.swinefarm.core.utils.TimeText
import com.nextrobotics.swinefarm.tests.support.InstallationCheckpoints
import java.nio.file.Files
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

        /** null khi chưa có tệp, tệp chưa ghi đủ kết quả của cả loa và đèn, hoặc giờ còn ở tương lai. */
        fun read(request: InstallationCheckpoints.Request): AlarmReport? =
            runCatching { Files.readString(request.confirmed) }.getOrNull()?.let(::parse)

        fun parse(text: String): AlarmReport? {
            val lines = text.removePrefix("\uFEFF").lines().map(String::trim).filter(String::isNotEmpty).map { line ->
                line.substringBefore('=').trim().lowercase() to line.substringAfter('=', "").trim()
            }
            if (lines.map { it.first }.sorted() != listOf(SPEAKER, LIGHT).sorted()) return null
            return AlarmReport(lines.associate { (device, value) ->
                device to if (value.equals(OFF, ignoreCase = true)) null
                    else TimeText.parseInstant(value)?.takeIf { it <= Instant.now() } ?: return null
            })
        }
    }
}
