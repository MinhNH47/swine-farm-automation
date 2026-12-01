package com.nextrobotics.swinefarm.api.spec

import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.nextrobotics.swinefarm.core.utils.TimeText
import java.time.Instant

/**
 * Đọc JSON response mà không giả định cấu trúc chưa có trong tài liệu API.
 *
 * Trường đã biết: `status` (New, Resolved, False Positive), `count`, `cameraId`, `name`.
 * Tên trường id, mô tả, thời gian của event chưa có: so theo giá trị.
 */
object ResponseSpec {

    private val LIST_KEYS = listOf("items", "data", "events", "results", "content", "rows", "users", "cameras")
    private val TOKEN_KEYS = listOf("token", "accessToken", "access_token", "jwt", "idToken")
    private val JWT = Regex("""^[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+$""")

    /** Danh sách object: body là mảng, hoặc mảng đầu tiên trong object (ưu tiên `items`, `data`…). */
    fun items(json: JsonElement?): List<JsonObject> {
        val array: JsonArray = when {
            json == null || json.isJsonNull -> return emptyList()
            json.isJsonArray -> json.asJsonArray
            json.isJsonObject -> {
                val obj = json.asJsonObject
                LIST_KEYS.firstNotNullOfOrNull { k -> obj.get(k)?.takeIf { it.isJsonArray }?.asJsonArray }
                    ?: obj.entrySet().firstNotNullOfOrNull { it.value.takeIf { v -> v.isJsonArray }?.asJsonArray }
                    ?: LIST_KEYS.firstNotNullOfOrNull { k -> obj.get(k)?.takeIf { it.isJsonObject } }
                        ?.let { return items(it) }
                    ?: return emptyList()
            }
            else -> return emptyList()
        }
        return array.filter { it.isJsonObject }.map { it.asJsonObject }
    }

    /** Object đầu tiên có 1 giá trị (ở bất kỳ độ sâu nào) bằng [value]. */
    fun findByValue(items: List<JsonObject>, value: String, ignoreCase: Boolean = false): JsonObject? =
        items.firstOrNull { hasValue(it, value, ignoreCase) }

    /** true khi [obj] có giá trị chuỗi hoặc số bằng [value]. */
    fun hasValue(obj: JsonElement, value: String, ignoreCase: Boolean = false): Boolean =
        primitives(obj).any { it.equals(value, ignoreCase) }

    /** true khi [obj] có giá trị chuỗi chứa [text]. */
    fun containsText(obj: JsonElement, text: String, ignoreCase: Boolean = false): Boolean =
        primitives(obj).any { it.contains(text, ignoreCase) }

    /** Mọi giá trị trong [obj] đọc được thành thời điểm ISO-8601. */
    fun instants(obj: JsonElement): List<Instant> = primitives(obj).mapNotNull { TimeText.parseInstant(it) }

    /** Token trong response đăng nhập: khóa `token`, `accessToken`… hoặc chuỗi dạng JWT. */
    fun findToken(json: JsonElement?): String? {
        if (json == null) return null
        findKey(json, TOKEN_KEYS)?.let { return it }
        return primitives(json).firstOrNull { JWT.matches(it) }
    }

    /** true khi [json] có khóa (ở bất kỳ độ sâu nào) khớp [keyPattern]. */
    fun hasKeyMatching(json: JsonElement?, keyPattern: Regex): Boolean = when {
        json == null -> false
        json.isJsonObject -> json.asJsonObject.entrySet().any { keyPattern.containsMatchIn(it.key) || hasKeyMatching(it.value, keyPattern) }
        json.isJsonArray -> json.asJsonArray.any { hasKeyMatching(it, keyPattern) }
        else -> false
    }

    /** Trường `count` ở gốc object. */
    fun count(json: JsonElement?): Int? =
        json?.takeIf { it.isJsonObject }?.asJsonObject?.get("count")
            ?.takeIf { it.isJsonPrimitive }?.asJsonPrimitive?.takeIf { it.isNumber }?.asInt

    // ── Nội bộ ────────────────────────────────────────────────────────────────

    private fun primitives(e: JsonElement): List<String> = when {
        e.isJsonPrimitive -> listOf(e.asString)
        e.isJsonArray -> e.asJsonArray.flatMap { primitives(it) }
        e.isJsonObject -> e.asJsonObject.entrySet().flatMap { primitives(it.value) }
        else -> emptyList()
    }

    private fun findKey(e: JsonElement, keys: List<String>): String? = when {
        e.isJsonObject -> {
            val obj = e.asJsonObject
            keys.firstNotNullOfOrNull { k -> obj.get(k)?.takeIf { it.isJsonPrimitive }?.asString }
                ?: obj.entrySet().firstNotNullOfOrNull { findKey(it.value, keys) }
        }
        e.isJsonArray -> e.asJsonArray.firstNotNullOfOrNull { findKey(it, keys) }
        else -> null
    }
}
