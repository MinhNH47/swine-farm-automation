package com.nextrobotics.swinefarm.api.spec

import com.nextrobotics.swinefarm.core.base.ApiResult

/** Các trường của items trong GET /api/events dùng để đối chiếu điều hướng vào event. */
object NavEventSpec {
    data class Event(val id: String, val severity: String, val status: String)

    fun find(result: ApiResult, detectedObject: String): Event? {
        val match = ResponseSpec.items(result.json).singleOrNull { it.text("detectedObject") == detectedObject } ?: return null
        return Event(
            id = match.text("id") ?: return null,
            severity = match.text("severity") ?: return null,
            status = match.text("status") ?: return null,
        )
    }
}
