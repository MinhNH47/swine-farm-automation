package com.nextrobotics.swinefarm.api.spec

import com.google.gson.JsonElement
import com.nextrobotics.swinefarm.core.base.ApiResult

/** Cấu trúc phản hồi của các API được kiểm trong TC Login & Session. */
object SessionResponseSpec {
    private val PAGE_FIELDS = listOf("total", "limit", "offset")
    private val DATA_FIELDS = listOf("items", "events", "users", "data")

    fun hasEventPage(result: ApiResult): Boolean {
        val json = result.json?.takeIf(JsonElement::isJsonObject)?.asJsonObject ?: return false
        return json.get("items")?.isJsonArray == true && PAGE_FIELDS.all {
            json.get(it)?.takeIf(JsonElement::isJsonPrimitive)?.asJsonPrimitive?.isNumber == true
        }
    }

    fun hasUnreadCount(result: ApiResult): Boolean =
        result.json?.takeIf(JsonElement::isJsonObject)?.asJsonObject?.get("count")
            ?.takeIf(JsonElement::isJsonPrimitive)?.asJsonPrimitive?.isNumber == true

    fun hasUnreadCountField(result: ApiResult): Boolean =
        result.json?.takeIf(JsonElement::isJsonObject)?.asJsonObject?.get("count")?.isJsonNull == false

    fun hasPrivateData(result: ApiResult): Boolean {
        val json = result.json ?: return false
        return json.isJsonArray || (json.isJsonObject && DATA_FIELDS.any { key ->
            val value = json.asJsonObject.get(key)
            value != null && (value.isJsonArray || value.isJsonObject)
        })
    }
}
