package com.nextrobotics.swinefarm.tests.security

import com.google.gson.JsonObject

/** So hai danh sách bản ghi của cùng một API. */
internal object RecordSets {
    private val ID_KEYS = listOf("sessionId", "profileId", "userId", "id")

    /**
     * Số bản ghi của [actual] không có trong [expected]. So theo khóa mã có ở mọi bản ghi, vì phiên đang chạy đổi số liệu giữa 2 lần gọi;
     * không có khóa chung thì so cả bản ghi.
     */
    fun countOutside(expected: List<JsonObject>, actual: List<JsonObject>): Int {
        val key = ID_KEYS.firstOrNull { key -> (expected + actual).all { it.get(key)?.isJsonPrimitive == true } }
        val known = expected.map { identity(it, key) }.toSet()
        return actual.count { identity(it, key) !in known }
    }

    private fun identity(record: JsonObject, key: String?): Any = if (key == null) record else record.get(key).asString
}
