package com.nextrobotics.swinefarm.api.spec

import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.nextrobotics.swinefarm.core.base.ApiResult

// Đọc response theo tên trường khai báo trong cấu hình, khi tài liệu API chưa ghi tên trường.

/** Các tên cách nhau bằng dấu `|`; null khi sai số lượng [count] hoặc có tên trống. */
internal fun fieldNames(names: String, count: Int): List<String>? =
    names.split('|').map(String::trim).takeIf { it.size == count && it.none(String::isBlank) }

/** Object `data` của response, hoặc chính response; null khi response không phải object. */
internal fun ApiResult.payload(): JsonObject? =
    json?.takeIf { it.isJsonObject }?.asJsonObject?.let { it.objectAt("data") ?: it }

/** Các số đếm không âm theo [names]; null khi thiếu một trường. */
internal fun ApiResult.counts(names: String, count: Int): List<Int>? {
    val source = payload() ?: return null
    return fieldNames(names, count)?.map { ResponseSpec.integerField(source, it)?.takeIf { n -> n >= 0 } ?: return null }
}

/** Phần tử tại đường dẫn từ gốc JSON, các khóa cách nhau bằng dấu chấm; null khi thiếu khóa. */
internal fun JsonElement.at(path: String): JsonElement? = path.split('.').fold(this as JsonElement?) { found, key ->
    found?.takeIf { it.isJsonObject }?.asJsonObject?.get(key)
}

/** Tọa độ các đỉnh dạng `[x, y]` hoặc `{x, y}`; null khi có đỉnh sai dạng. */
internal fun JsonElement.points(): List<Pair<Double, Double>>? {
    if (!isJsonArray) return null
    return asJsonArray.map { point ->
        when {
            point.isJsonArray && point.asJsonArray.size() == 2 -> point.asJsonArray.let { it[0].asDouble to it[1].asDouble }
            point.isJsonObject && point.asJsonObject.has("x") && point.asJsonObject.has("y") ->
                point.asJsonObject.let { it["x"].asDouble to it["y"].asDouble }
            else -> return null
        }
    }
}
