package com.nextrobotics.swinefarm.core.utils

import java.time.Instant
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Định dạng và tìm ngày giờ hiển thị trên web (giờ Việt Nam). */
object TimeText {

    val VN_ZONE: ZoneId = ZoneId.of("Asia/Ho_Chi_Minh")

    private val DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy")
    private val TIME = DateTimeFormatter.ofPattern("HH:mm:ss")

    /** Ngày ở cuối 1 dòng, giờ ở đầu dòng kế tiếp. */
    private val STACKED = Regex("""(\d{2}/\d{2}/\d{4})[ \t]*\r?\n[ \t]*(\d{1,2}:\d{2}(?::\d{2})?)""")

    data class Stamp(val date: String, val time: String)

    /** Các cặp ngày + giờ xếp 2 dòng trong [text] (thường lấy từ `innerText`). */
    fun findStacked(text: String): List<Stamp> =
        STACKED.findAll(text).map { Stamp(it.groupValues[1], it.groupValues[2]) }.toList()

    fun vnDate(instant: Instant): String = DATE.format(instant.atZone(VN_ZONE))

    fun vnTime(instant: Instant): String = TIME.format(instant.atZone(VN_ZONE))

    /** Đọc ISO-8601 có hoặc không có offset; không có offset thì coi là giờ Việt Nam. Không đọc được thì null. */
    fun parseInstant(text: String): Instant? {
        val s = text.trim()
        return runCatching { Instant.parse(s) }.getOrNull()
            ?: runCatching { OffsetDateTime.parse(s).toInstant() }.getOrNull()
            ?: runCatching { LocalDateTime.parse(s).atZone(VN_ZONE).toInstant() }.getOrNull()
    }
}
