package com.nextrobotics.swinefarm.api.spec

import com.google.gson.JsonElement
import com.nextrobotics.swinefarm.core.base.ApiResult

/** Đọc vùng đặt mặt từ `GET /api/cameras/{id}/face-roi`. Tên trường vị trí do dev xác nhận. */
object FaceRoiSpec {

    /** Mọi số đo của vùng theo đường dẫn trường. Số lớn hơn [MAX_PIXELS] là mốc thời gian, không phải số đo. */
    fun numbers(result: ApiResult): Map<String, Double> = buildMap { collect(result.json, "") }

    /** Giá trị trường [field] của vùng; null khi không có đúng một trường tên đó. */
    fun value(result: ApiResult, field: String): Double? =
        numbers(result).filterKeys { it.substringAfterLast('.') == field }.values.singleOrNull()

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
