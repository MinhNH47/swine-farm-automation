package com.nextrobotics.swinefarm.api.spec

import com.google.gson.JsonObject
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.utils.TimeText
import java.time.Instant
import java.time.LocalDate

/** Nhật ký và hồ sơ FaceID. Testcases chưa ghi tên trường nên tên lấy từ cấu hình do dev xác nhận. */
object FaceSpec {
    enum class LogField { TIME, PERSON, ROLE, GATE, CAMERA, STATUS, REASON, EVIDENCE }

    enum class ProfileField { USER_ID, FULL_NAME, ROLE, GATE, DEPARTMENT, PHONE, DESCRIPTION, VALID_FROM, VALID_TO, STATUS, UPDATED }

    /** Một dòng của response, đọc theo tên trường trong [names]. */
    class Record<F : Enum<F>>(private val json: JsonObject, private val names: Map<F, String>) {
        /** null khi trường vắng mặt, null hoặc rỗng. */
        fun text(field: F): String? =
            json.get(names.getValue(field))?.takeIf { it.isJsonPrimitive }?.asString?.trim()?.takeIf(String::isNotEmpty)

        fun time(field: F): Instant? = text(field)?.let(TimeText::parseInstant)

        fun day(field: F): LocalDate? = time(field)?.atZone(TimeText.VN_ZONE)?.toLocalDate()

        /** false khi tên trường dev cung cấp không có trong response. */
        fun has(field: F): Boolean = json.has(names.getValue(field))
    }

    /** null khi response không có danh sách; khác với danh sách rỗng. */
    fun rows(result: ApiResult): List<JsonObject>? {
        val root = result.json?.takeIf { it.isJsonObject || it.isJsonArray } ?: return null
        val holder = if (root.isJsonObject) root.asJsonObject.objectAt("data") ?: root else root
        val hasList = holder.isJsonArray || holder.asJsonObject.entrySet().any { it.value.isJsonArray }
        return if (hasList) ResponseSpec.items(holder) else null
    }
}
