package com.nextrobotics.swinefarm.api.spec

import com.google.gson.JsonElement
import com.google.gson.GsonBuilder
import com.google.gson.Strictness
import com.nextrobotics.swinefarm.core.base.ApiResult

/** Đọc vùng đặt mặt từ `GET /api/cameras/{id}/face-roi`. Tên trường vị trí do dev xác nhận. */
object FaceRoiSpec {

    /** Mọi số đo của vùng theo đường dẫn trường. Số lớn hơn [MAX_PIXELS] là mốc thời gian, không phải số đo. */
    fun numbers(result: ApiResult): Map<String, Double> = buildMap { collect(result.json, "") }

    /** Giá trị trường [field] của vùng; null khi không có đúng một trường tên đó. */
    fun value(result: ApiResult, field: String): Double? =
        numbers(result).filterKeys { it.substringAfterLast('.') == field }.values.singleOrNull()

    fun percentages(result: ApiResult, fields: List<String>, scale: Double): List<Double>? =
        percentages(numbers(result), fields, scale)

    fun payload(body: String, fields: List<String>, scale: Double): List<Double>? {
        val gson = GsonBuilder().setStrictness(Strictness.STRICT).create()
        val json = runCatching { gson.fromJson(body, JsonElement::class.java) }.getOrNull() ?: return null
        return percentages(buildMap { collect(json, "") }, fields, scale)
    }

    /** Đường dẫn chính xác từ gốc JSON, theo thứ tự x,y,w,h. Đơn vị do dev xác nhận. */
    private fun percentages(numbers: Map<String, Double>, fields: List<String>, scale: Double): List<Double>? {
        val paths = fields.map { "." + it.trim().removePrefix(".") }
        if (paths.size != 4 || paths.distinct().size != 4 || scale !in setOf(1.0, 100.0)) return null
        val v = paths.map { (numbers[it] ?: return null) * 100 / scale }
        return v.takeIf {
            v.all { it in 0.0..100.0 } && v[2] > 0 && v[3] > 0 &&
                v[0] + v[2] <= 100.000001 && v[1] + v[3] <= 100.000001
        }
    }

    private fun MutableMap<String, Double>.collect(element: JsonElement?, path: String) {
        when {
            element == null -> return
            element.isJsonObject -> element.asJsonObject.entrySet().forEach { (key, value) -> collect(value, "$path.$key") }
            element.isJsonArray -> element.asJsonArray.forEachIndexed { index, value -> collect(value, "$path.$index") }
            element.isJsonPrimitive && element.asJsonPrimitive.isNumber ->
                element.asDouble.takeIf { it <= MAX_PIXELS }?.let { put(path, it) }
        }
    }

    private const val MAX_PIXELS = 10_000
}
