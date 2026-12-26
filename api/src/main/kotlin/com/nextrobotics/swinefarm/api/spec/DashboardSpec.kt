package com.nextrobotics.swinefarm.api.spec

import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.utils.TimeText
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

object DashboardSpec {
    val requiredKeys = setOf(
        "activeCameras", "offlineCameras", "criticalEvents7d", "pigInOut", "eventTrend7d",
        "criticalEvents", "cameraHealth", "pigInOutHistory",
    )

    data class CameraTotals(val active: Int, val offline: Int)
    /** Tên trường dev cung cấp cho mảng số liệu của một biểu đồ, dạng `đường dẫn mảng|trường mốc|trường số liệu…`. */
    data class SeriesFields(val path: String, val mark: String, val values: List<String>) {
        companion object {
            /** null khi [text] không đủ mảng, mốc và đúng [count] trường số liệu. */
            fun parse(text: String, count: Int): SeriesFields? {
                val names = text.split('|').map(String::trim)
                return if (names.size != count + 2 || names.any(String::isEmpty)) null else SeriesFields(names[0], names[1], names.drop(2))
            }
        }
    }

    /** Một lượt trong nhật ký của module AI. */
    data class Pass(val at: Instant, val result: String)

    data class Trend(val date: String, val total: Int, val breakdown: Map<String, Int>)

    fun includesDashboardData(result: ApiResult): Boolean =
        root(result)?.let { json ->
            json.keySet().any { it in requiredKeys } ||
                json.objectAt("kpi")?.keySet()?.any { it in requiredKeys } == true ||
                json.has("pigInOutTotal")
        } ?: false

    /** Số tại [path] do dev đặt tên (các cấp cách nhau bằng dấu chấm), tìm trong `kpi` rồi ở gốc; null khi thiếu hoặc không phải số. */
    fun number(result: ApiResult, path: String): BigDecimal? = element(result, path)?.decimal()

    /** true khi response có trường [path] và giá trị là null. */
    fun isNull(result: ApiResult, path: String): Boolean = element(result, path)?.isJsonNull == true

    /** Mảng object tại [path]; null khi thiếu hoặc có phần tử không phải object. */
    fun rows(result: ApiResult, path: String): List<JsonObject>? =
        element(result, path)?.takeIf(JsonElement::isJsonArray)?.asJsonArray?.map {
            it.takeIf(JsonElement::isJsonObject)?.asJsonObject ?: return null
        }

    /** Số liệu tại mốc [label] (dd/MM hoặc MM/yyyy); phần tử null là giá trị null trong JSON. Trả null khi không có đúng 1 mốc hoặc trường không phải số. */
    fun valuesAt(result: ApiResult, fields: SeriesFields, label: String): List<BigDecimal?>? {
        val row = rows(result, fields.path)?.singleOrNull { label in labelsOf(it.text(fields.mark)) } ?: return null
        return fields.values.map { name ->
            val value = row.at(name) ?: return null
            if (value.isJsonNull) null else value.decimal() ?: return null
        }
    }

    /** Các lượt trong nhật ký theo 2 tên trường dev cung cấp; null khi không có danh sách hoặc có lượt chưa đọc được giờ. */
    fun passes(result: ApiResult, timeField: String, resultField: String): List<Pass>? = FaceSpec.rows(result)?.map {
        Pass(it.text(timeField)?.let(TimeText::parseInstant) ?: return null, it.text(resultField).orEmpty())
    }

    private fun labelsOf(mark: String?): Set<String> {
        if (mark == null) return emptySet()
        val day = runCatching { LocalDate.parse(mark.take(10)) }.getOrNull()
        val month = day?.let(YearMonth::from) ?: runCatching { YearMonth.parse(mark) }.getOrNull()
        return setOfNotNull(mark, day?.format(DAY), month?.format(MONTH))
    }

    private fun element(result: ApiResult, path: String): JsonElement? =
        root(result)?.let { body -> body.objectAt("kpi")?.at(path) ?: body.at(path) }

    private fun JsonObject.at(path: String): JsonElement? {
        val names = path.split('.')
        return names.dropLast(1).fold(this as JsonObject?) { node, name -> node?.objectAt(name) }?.get(names.last())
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

    fun trend(result: ApiResult): List<Trend>? = objects(result, "eventTrend7d")?.map { point ->
        Trend(
            point.text("date") ?: return null,
            point.intAt("total") ?: return null,
            breakdown(point.get("breakdown")) ?: return null,
        )
    }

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

    private val DAY = DateTimeFormatter.ofPattern("dd/MM")
    private val MONTH = DateTimeFormatter.ofPattern("MM/yyyy")

    private fun root(result: ApiResult): JsonObject? = result.json?.takeIf(JsonElement::isJsonObject)?.asJsonObject

    private fun objects(result: ApiResult, key: String): List<JsonObject>? =
        root(result)?.get(key)?.takeIf(JsonElement::isJsonArray)?.asJsonArray?.map {
            it.takeIf(JsonElement::isJsonObject)?.asJsonObject ?: return null
        }

    private fun JsonObject.intAt(key: String): Int? = get(key)?.integer()

    private fun JsonElement.integer(): Int? =
        takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isNumber }?.asString?.toIntOrNull()

    private fun JsonElement.decimal(): BigDecimal? =
        takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isNumber }?.asString?.toBigDecimalOrNull()
}
