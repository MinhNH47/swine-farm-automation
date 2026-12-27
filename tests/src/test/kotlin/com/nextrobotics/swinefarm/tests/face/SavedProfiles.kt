package com.nextrobotics.swinefarm.tests.face

import com.google.gson.JsonObject
import com.nextrobotics.swinefarm.api.spec.FaceSpec.ProfileField

/** Đối chiếu hồ sơ trong response API, tách khỏi trang để thử offline các trường hợp dễ đạt sai. */
internal object SavedProfiles {

    /** Các tên không có đúng một hồ sơ, kèm số hồ sơ tìm được; 0 là chưa lưu, từ 2 là lưu trùng. */
    fun notSingle(rows: List<JsonObject>, names: Collection<String>): Map<String, Int> =
        names.associateWith { name -> rows.count { it.holds(name) } }.filterValues { it != 1 }

    /** Hồ sơ [name] khác [before] ở bất kỳ trường nào, mất tên hoặc bị nhân đôi. */
    fun changed(before: JsonObject, rows: List<JsonObject>, name: String): Boolean = rows.singleOrNull { it.holds(name) } != before

    /** Các trường không hồ sơ nào có. Tên trường khai sai đọc ra cũng là trống, nên không dùng để kết luận trường được để trống. */
    fun absentFields(rows: List<JsonObject>, names: Map<ProfileField, String>, fields: Collection<ProfileField>): List<ProfileField> =
        fields.filter { field -> rows.none { it.has(names.getValue(field)) } }
}

/** Hồ sơ có trường bằng đúng [value]; so giá trị nên không cần biết tên trường. */
internal fun JsonObject.holds(value: String, ignoreCase: Boolean = false): Boolean = texts().any { it.equals(value, ignoreCase) }

/** Giá trị các trường của hồ sơ. */
internal fun JsonObject.texts(): List<String> = entrySet().filter { (_, field) -> field.isJsonPrimitive }.map { (_, field) -> field.asString }
