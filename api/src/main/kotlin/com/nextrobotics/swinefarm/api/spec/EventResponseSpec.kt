package com.nextrobotics.swinefarm.api.spec

import com.google.gson.JsonObject
import com.nextrobotics.swinefarm.core.base.ApiResult
import java.time.Instant
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

object EventResponseSpec {
    private val COUNT_KEY = Regex("^count$", RegexOption.IGNORE_CASE)
    private val DISPLAY_TIME = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm:ss")
    private val VN = ZoneId.of("Asia/Ho_Chi_Minh")

    fun count(result: ApiResult): Int? =
        ResponseSpec.integerField(result.json, "count")

    fun hasCountField(result: ApiResult): Boolean = ResponseSpec.hasKeyMatching(result.json, COUNT_KEY)

    fun items(result: ApiResult): List<JsonObject> = ResponseSpec.items(result.json)

    fun find(result: ApiResult, marker: String): JsonObject? =
        items(result).singleOrNull { ResponseSpec.hasValue(it, marker) }

    fun status(event: JsonObject?): String? = event?.text("status")
        ?.replace('_', ' ')?.lowercase()?.split(' ')?.joinToString(" ") { it.replaceFirstChar(Char::uppercaseChar) }

    fun title(event: JsonObject): String? = event.text("detectedObject") ?: event.text("title")

    fun id(event: JsonObject): String? = event.text("id") ?: event.text("eventId")

    fun severity(event: JsonObject): String? = event.text("severity")?.lowercase()?.replaceFirstChar(Char::uppercaseChar)

    fun type(event: JsonObject): String? = event.text("eventType")

    fun zone(event: JsonObject): String? = event.text("zone")

    fun time(event: JsonObject): Instant? {
        val value = event.text("ts") ?: event.text("time") ?: event.text("detectedAt")
            ?: event.text("timestamp") ?: event.text("occurredAt") ?: return null
        return try {
            if (' ' in value) LocalDateTime.parse(value, DISPLAY_TIME).atZone(VN).toInstant()
            else OffsetDateTime.parse(value).toInstant()
        } catch (_: DateTimeParseException) {
            null
        }
    }
}
