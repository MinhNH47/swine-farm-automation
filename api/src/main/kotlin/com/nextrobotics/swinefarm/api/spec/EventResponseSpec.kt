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
    data class EventList(val items: List<JsonObject>, val total: Int, val limit: Int, val offset: Int)

    fun list(result: ApiResult): EventList? {
        val root = event(result) ?: return null
        val items = root.get("items")?.takeIf { it.isJsonArray }?.asJsonArray ?: return null
        if (items.any { !it.isJsonObject }) return null
        return EventList(
            items.map { it.asJsonObject },
            root.integer("total") ?: return null,
            root.integer("limit") ?: return null,
            root.integer("offset") ?: return null,
        )
    }

    /** Số nguyên ở các trường [fields], đúng thứ tự; null khi thiếu một trường hoặc giá trị không phải số nguyên. */
    fun integers(result: ApiResult, fields: List<String>): List<Int>? =
        event(result)?.let { body -> fields.map { body.integer(it) ?: return null } }

    fun event(result: ApiResult): JsonObject? = result.json?.takeIf { it.isJsonObject }?.asJsonObject
    fun camera(event: JsonObject): String? = event.text("cameraId") ?: event.text("camera")
    fun note(event: JsonObject): String? = event.text("note")
    fun code(event: JsonObject): String? = event.text("eventCode") ?: id(event)
    fun decimal(event: JsonObject, field: String): Double? = event.number(field)
    fun string(event: JsonObject, field: String): String? = event.text(field)

    data class Evidence(val photo: Boolean, val clip: Boolean)

    /** Một trường vắng hoặc sai kiểu không chứng minh được event chỉ có ảnh. */
    fun evidence(event: JsonObject, expectedId: String, imageField: String, clipField: String): Evidence? {
        if (id(event) != expectedId || imageField == clipField) return null
        fun present(key: String): Boolean? {
            val value = event.get(key) ?: return null
            if (value.isJsonNull) return false
            if (!value.isJsonPrimitive || !value.asJsonPrimitive.isString) return null
            return value.asString.isNotBlank()
        }
        return Evidence(present(imageField) ?: return null, present(clipField) ?: return null)
    }

    fun isMissingValue(event: JsonObject, field: String): Boolean {
        val value = event.get(field) ?: return true
        return value.isJsonNull || (value.isJsonPrimitive && value.asJsonPrimitive.isString && value.asString.isBlank())
    }

    private fun JsonObject.integer(key: String): Int? =
        number(key)?.takeIf { it == it.toInt().toDouble() }?.toInt()

    private fun JsonObject.number(key: String): Double? =
        get(key)?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isNumber }?.asDouble

    private val COUNT_KEY = Regex("^count$", RegexOption.IGNORE_CASE)
    private val DISPLAY_TIME = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm:ss")
    private val VN = ZoneId.of("Asia/Ho_Chi_Minh")

    fun newEvents(result: ApiResult): Int? = event(result)?.integer("newEvents")
    fun falsePositiveRate(result: ApiResult): Double? = event(result)?.number("falsePositiveRate")

    fun noStackTrace(result: ApiResult): Boolean =
        !Regex("stack.?trace|traceback|exception in thread", RegexOption.IGNORE_CASE).containsMatchIn(result.body)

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
