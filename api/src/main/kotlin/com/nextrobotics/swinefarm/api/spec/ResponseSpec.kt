package com.nextrobotics.swinefarm.api.spec

import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject

/**
 * Đọc JSON response mà không giả định cấu trúc chưa có trong tài liệu API.
 *
 * Trường đã biết: `status` (New, Resolved, False Positive), `count`, `cameraId`, `name`.
 * Tên trường id, mô tả, thời gian của event chưa có: so theo giá trị (PB-005).
 */
object ResponseSpec {

    fun integerField(json: JsonElement?, key: String): Int? {
        val primitive = json?.takeIf { it.isJsonObject }?.asJsonObject?.get(key)
            ?.takeIf { it.isJsonPrimitive }?.asJsonPrimitive
        return primitive?.takeIf { it.isNumber }?.asString?.toIntOrNull()
    }

    /** Tổng số dòng server đang lưu; null khi API không trả trường tổng. */
    /** Chuỗi thật trên object gốc; dùng với khóa do hợp đồng API cung cấp. */
    fun stringField(json: JsonElement?, key: String): String? =
        json?.takeIf { it.isJsonObject }?.asJsonObject?.text(key)

    fun total(json: JsonElement?): Int? = listOf("total", "totalItems", "totalCount").firstNotNullOfOrNull { integerField(json, it) }

    private val LIST_KEYS = listOf("items", "data", "events", "results", "content", "rows", "users", "cameras")

    /** Danh sách object: body là mảng, hoặc mảng đầu tiên trong object (ưu tiên `items`, `data`…). */
    fun items(json: JsonElement?): List<JsonObject> {
        val array: JsonArray = when {
            json == null || json.isJsonNull -> return emptyList()
            json.isJsonArray -> json.asJsonArray
            json.isJsonObject -> {
                val obj = json.asJsonObject
                LIST_KEYS.firstNotNullOfOrNull { k -> obj.get(k)?.takeIf { it.isJsonArray }?.asJsonArray }
                    ?: obj.entrySet().firstNotNullOfOrNull { it.value.takeIf { v -> v.isJsonArray }?.asJsonArray }
                    ?: LIST_KEYS.firstNotNullOfOrNull { k -> obj.objectAt(k) }?.let { return items(it) }
                    ?: return emptyList()
            }
            else -> return emptyList()
        }
        return array.filter { it.isJsonObject }.map { it.asJsonObject }
    }

    /** Mảng items tại gốc, với mọi phần tử là object. */
    fun rootItems(json: JsonElement?): List<JsonObject>? {
        val array = json?.takeIf { it.isJsonObject }?.asJsonObject?.get("items")
            ?.takeIf { it.isJsonArray }?.asJsonArray ?: return null
        if (array.any { !it.isJsonObject }) return null
        return array.map { it.asJsonObject }
    }

    /** true khi [json] có giá trị chuỗi hoặc số (ở bất kỳ độ sâu nào) bằng [value]. */
    fun hasValue(json: JsonElement, value: String, ignoreCase: Boolean = false): Boolean =
        primitives(json).any { it.equals(value, ignoreCase) }

    /** true khi [json] có khóa (ở bất kỳ độ sâu nào) khớp [keyPattern]. */
    fun hasKeyMatching(json: JsonElement?, keyPattern: Regex): Boolean = when {
        json == null -> false
        json.isJsonObject -> json.asJsonObject.entrySet().any { keyPattern.containsMatchIn(it.key) || hasKeyMatching(it.value, keyPattern) }
        json.isJsonArray -> json.asJsonArray.any { hasKeyMatching(it, keyPattern) }
        else -> false
    }

    /** true khi [json] có giá trị chuỗi (ở bất kỳ độ sâu nào) khớp [pattern]. */
    fun hasStringMatching(json: JsonElement?, pattern: Regex): Boolean = when {
        json == null -> false
        json.isJsonObject -> json.asJsonObject.entrySet().any { hasStringMatching(it.value, pattern) }
        json.isJsonArray -> json.asJsonArray.any { hasStringMatching(it, pattern) }
        json.isJsonPrimitive && json.asJsonPrimitive.isString -> pattern.containsMatchIn(json.asString)
        else -> false
    }

    private fun primitives(e: JsonElement): List<String> = when {
        e.isJsonPrimitive -> listOf(e.asString)
        e.isJsonArray -> e.asJsonArray.flatMap { primitives(it) }
        e.isJsonObject -> e.asJsonObject.entrySet().flatMap { primitives(it.value) }
        else -> emptyList()
    }
}
