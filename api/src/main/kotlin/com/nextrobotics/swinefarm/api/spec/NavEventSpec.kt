package com.nextrobotics.swinefarm.api.spec

import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.utils.TimeText
import java.time.Instant

/** Các trường của items trong GET /api/events dùng để đối chiếu điều hướng vào event. */
object NavEventSpec {
    data class Event(val id: String, val detection: String, val severity: String, val status: String, val time: Instant?)

    fun find(result: ApiResult, detectedObject: String): Event? {
        val match = items(result)?.singleOrNull {
            it.isJsonObject && it.asJsonObject.text("detectedObject") == detectedObject
        }?.asJsonObject ?: return null
        return event(match)
    }

    /** Đọc đúng items[0] của hợp đồng API. */
    fun firstItem(result: ApiResult): Event? =
        items(result)?.firstOrNull()?.takeIf { it.isJsonObject }?.asJsonObject?.let(::event)

    fun list(result: ApiResult): List<Event>? =
        items(result)?.mapNotNull { it.takeIf { row -> row.isJsonObject }?.asJsonObject?.let(::event) }

    private fun items(result: ApiResult): JsonArray? {
        val root = result.json?.takeIf { it.isJsonObject }?.asJsonObject ?: return null
        return root.get("items")?.takeIf { it.isJsonArray }?.asJsonArray
    }

    private fun event(item: JsonObject): Event? {
        return Event(
            id = item.text("id") ?: return null,
            detection = item.text("detectedObject") ?: return null,
            severity = item.text("severity") ?: return null,
            status = item.text("status") ?: return null,
            time = item.text("time")?.let(TimeText::parseInstant),
        )
    }
}
