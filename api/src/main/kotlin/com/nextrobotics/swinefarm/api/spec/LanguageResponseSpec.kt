package com.nextrobotics.swinefarm.api.spec

import com.google.gson.JsonElement
import com.nextrobotics.swinefarm.core.base.ApiResult
import java.math.BigDecimal

object LanguageResponseSpec {
    fun eventType(response: ApiResult, detection: String): String? = ResponseSpec.items(response.json)
        .singleOrNull { it.text("detectedObject") == detection }?.text("eventType")

    fun total(response: ApiResult): Int? = field(response, "total")?.takeIf { it.isJsonPrimitive }
        ?.asString?.toIntOrNull()

    fun falsePositiveRate(response: ApiResult): BigDecimal? =
        field(response, "falsePositiveRate")?.takeIf { it.isJsonPrimitive }?.asString?.toBigDecimalOrNull()

    fun recentCount(response: ApiResult): Int? {
        val root = response.json ?: return null
        val rows = if (root.isJsonArray) root else if (root.isJsonObject) {
            listOf("items", "events", "data").firstNotNullOfOrNull { name ->
                root.asJsonObject.get(name)?.takeIf { it.isJsonArray }
            }
        } else null
        return rows?.asJsonArray?.takeIf { array -> array.all { it.isJsonObject } }?.size()
    }

    fun containsCamera(response: ApiResult, name: String, zone: String): Boolean =
        ResponseSpec.items(response.json).any { it.text("name") == name && it.text("zone") == zone }

    private fun field(response: ApiResult, name: String): JsonElement? =
        response.json?.takeIf { it.isJsonObject }?.asJsonObject?.get(name)
}
