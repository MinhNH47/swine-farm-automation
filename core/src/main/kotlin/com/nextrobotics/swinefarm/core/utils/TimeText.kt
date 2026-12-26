package com.nextrobotics.swinefarm.core.utils

import java.time.Instant
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object TimeText {
    val VN_ZONE: ZoneId = ZoneId.of("Asia/Ho_Chi_Minh")
    private val DATE = DateTimeFormatter.ofPattern("dd/MM/uuuu", Locale.ROOT)
    private val CLOCK = DateTimeFormatter.ofPattern("HH:mm:ss", Locale.ROOT)

    fun vietnamLines(instant: Instant): List<String> {
        val local = instant.atZone(VN_ZONE)
        return listOf(DATE.format(local), CLOCK.format(local))
    }

    /** Giá trị không có offset từ API là giờ địa phương Việt Nam. */
    fun parseInstant(text: String): Instant? =
        runCatching { OffsetDateTime.parse(text).toInstant() }.getOrNull()
            ?: runCatching { LocalDateTime.parse(text.replace(' ', 'T')).atZone(VN_ZONE).toInstant() }.getOrNull()
}
