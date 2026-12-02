package com.nextrobotics.swinefarm.api.spec

import com.google.gson.JsonObject
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.utils.TimeText
import java.time.Instant

/** Các trường của items trong GET /api/events dùng để đối chiếu điều hướng vào event. */
object NavEventSpec {
    data class Event(val id: String, val detection: String, val severity: String, val status: String, val time: Instant?)

    fun find(result: ApiResult, detectedObject: String): Event? {
        val match = ResponseSpec.items(result.json).singleOrNull { it.text("detectedObject") == detectedObject } ?: return null
        return event(match)
    }

    fun first(result: ApiResult): Event? = ResponseSpec.items(result.json).firstOrNull()?.let(::event)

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
