package com.nextrobotics.swinefarm.api.spec

import com.google.gson.JsonElement
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.utils.TimeText
import java.time.Instant

/** Dấu hiệu dịch vụ AI của camera còn xử lý. Tên trường do dev xác nhận, thời điểm dạng ISO 8601. */
object CameraActivitySpec {

    /** Thời điểm ở trường [field] của từng dòng; null khi response không có danh sách hoặc có dòng không đọc được. */
    fun times(result: ApiResult, field: String): List<Instant>? =
        FaceSpec.rows(result)?.map { instant(it.get(field)) ?: return null }

    /** Thời điểm tại [path] tính từ gốc JSON, các khóa cách nhau bằng dấu chấm; null khi không có. */
    fun instantAt(result: ApiResult, path: String): Instant? =
        instant(path.split('.').fold(result.json) { node, key -> node?.takeIf { it.isJsonObject }?.asJsonObject?.get(key) })

    private fun instant(value: JsonElement?): Instant? =
        value?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }?.asString?.let(TimeText::parseInstant)
}
