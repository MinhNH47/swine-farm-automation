package com.nextrobotics.swinefarm.api.spec

import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.nextrobotics.swinefarm.core.base.ApiResult

object DashboardSpec {
    val requiredKeys = setOf(
        "activeCameras", "offlineCameras", "criticalEvents7d", "pigInOut", "eventTrend7d",
        "criticalEvents", "cameraHealth", "pigInOutHistory",
    )

    data class Totals(val active: Int, val offline: Int, val critical: Int)
    data class CameraTotals(val active: Int, val offline: Int)
    data class Trend(val date: String, val total: Int, val breakdown: Map<String, Int>)

    fun missingKeys(result: ApiResult): Set<String> = requiredKeys - root(result)?.keySet().orEmpty()

    fun includesDashboardData(result: ApiResult): Boolean =
        root(result)?.let { json ->
            json.keySet().any { it in requiredKeys } ||
                json.objectAt("kpi")?.keySet()?.any { it in requiredKeys } == true ||
                json.has("pigInOutTotal")
        } ?: false

    // TC001 kiểm tên khóa nguyên văn. Các TC so số liệu cũng đọc schema kpi đang phục vụ UI.
    fun totals(result: ApiResult): Totals? {
        val kpi = kpi(result) ?: return null
        val cameras = cameraTotals(kpi) ?: return null
        return Totals(
            cameras.active,
            cameras.offline,
            kpi.intAt("criticalEvents7d") ?: return null,
        )
    }

    fun cameraTotals(result: ApiResult): CameraTotals? = kpi(result)?.let(::cameraTotals)

    fun cameraTotalFields(result: ApiResult): Set<String> {
        val body = root(result) ?: return emptySet()
        val kpi = body.objectAt("kpi")
        val fields = kpi?.keySet() ?: body.keySet()
        return fields.filter { it.contains("camera", ignoreCase = true) }
            .map { if (kpi == null) it else "kpi.$it" }.toSortedSet()
    }

    private fun kpi(result: ApiResult): JsonObject? = root(result)?.let { it.objectAt("kpi") ?: it }

    private fun cameraTotals(kpi: JsonObject): CameraTotals? {
        return CameraTotals(
            kpi.intAt("activeCameras") ?: return null,
            kpi.intAt("offlineCameras") ?: return null,
        )
    }

    fun pigCounts(result: ApiResult): Pair<Int, Int>? {
        val body = root(result) ?: return null
        val pig = body.objectAt("pigInOut") ?: body.objectAt("pigInOutTotal") ?: return null
        return (pig.intAt("in") ?: return null) to (pig.intAt("out") ?: return null)
    }

    fun live(result: ApiResult): List<JsonObject>? = objects(result, "criticalEvents")

    fun containsEvent(events: List<JsonObject>, detection: String): Boolean =
        events.any { ResponseSpec.hasValue(it, detection) }

    fun cameraHealth(result: ApiResult): Map<String, Int>? =
        objects(result, "cameraHealth")?.associate {
            (it.text("status") ?: return null).lowercase() to (it.intAt("count") ?: return null)
        }

    fun trend(result: ApiResult): List<Trend>? = objects(result, "eventTrend7d")?.map { point ->
        Trend(
            point.text("date") ?: return null,
            point.intAt("total") ?: return null,
            breakdown(point.get("breakdown")) ?: return null,
        )
    }

    fun pigHistory(result: ApiResult): List<JsonObject>? = objects(result, "pigInOutHistory")

    private fun breakdown(element: JsonElement?): Map<String, Int>? {
        if (element?.isJsonObject == true) {
            return element.asJsonObject.entrySet().associate { (key, value) -> key to (value.integer() ?: return null) }
        }
        val items = element?.takeIf(JsonElement::isJsonArray)?.asJsonArray ?: return null
        val byType = items.associate { entry ->
            val item = entry.takeIf(JsonElement::isJsonObject)?.asJsonObject ?: return null
            (item.text("type") ?: return null) to (item.intAt("count") ?: return null)
        }
        return byType.takeIf { it.size == items.size() }
    }

    private fun root(result: ApiResult): JsonObject? = result.json?.takeIf(JsonElement::isJsonObject)?.asJsonObject

    private fun objects(result: ApiResult, key: String): List<JsonObject>? =
        root(result)?.get(key)?.takeIf(JsonElement::isJsonArray)?.asJsonArray?.map {
            it.takeIf(JsonElement::isJsonObject)?.asJsonObject ?: return null
        }

    private fun JsonObject.intAt(key: String): Int? = get(key)?.integer()

    private fun JsonElement.integer(): Int? =
        takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isNumber }?.asString?.toIntOrNull()
}
