package com.nextrobotics.swinefarm.api.spec

import com.google.gson.JsonObject
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.utils.TimeText
import java.time.Instant
import java.time.LocalDate

/** Dữ liệu PPE. Tên trường và giá trị do dev xác nhận; thiếu một trường thì trả null, không coi là rỗng. */
object PpeSpec {
    enum class Status { COMPLIANT, NON_COMPLIANT, UNDETERMINED }

    enum class Item { SHIRT, TROUSERS, BOOTS }

    /** Lượt kiểm tra; [event] là mã event liên kết, null khi lượt không có event. */
    data class Entry(
        val id: String, val event: String?, val at: Instant, val camera: String,
        val status: Status, val missing: List<Item>, val evidence: String?,
    )

    /**
     * [fields]: mã lượt, mã event, thời điểm, mã camera, trạng thái, món thiếu, đường dẫn ảnh.
     * [statuses], [items]: giá trị trong API theo thứ tự của [Status], [Item].
     */
    class LogContract(fields: String, statuses: String, items: String) {
        private val keys = fieldNames(fields, 7)
        private val statusValues = fieldNames(statuses, Status.entries.size)
        private val itemValues = fieldNames(items, Item.entries.size)

        internal fun entry(row: JsonObject): Entry? {
            val (id, event, time, camera, status) = keys ?: return null
            val (missing, evidence) = keys.drop(5)
            if (!row.has(event) || !row.has(evidence)) return null
            val names = row.get(missing)?.takeIf { it.isJsonArray }?.asJsonArray ?: return null
            return Entry(
                row.scalar(id) ?: return null, row.scalar(event),
                row.scalar(time)?.let(TimeText::parseInstant) ?: return null, row.scalar(camera) ?: return null,
                Status.entries.getOrNull(indexOf(statusValues, row.scalar(status))) ?: return null,
                names.map { name -> Item.entries.getOrNull(indexOf(itemValues, name.takeIf { it.isJsonPrimitive }?.asString)) ?: return null },
                row.scalar(evidence),
            )
        }

        private fun indexOf(values: List<String>?, value: String?): Int = values?.indexOfFirst { it.equals(value, ignoreCase = true) } ?: -1
    }

    /** null khi response không có danh sách hoặc có lượt chưa đọc đủ trường. */
    fun entries(result: ApiResult, contract: LogContract): List<Entry>? =
        FaceSpec.rows(result)?.map { contract.entry(it) ?: return null }

    /** Tổng lượt, vi phạm, camera hoạt động. */
    fun summary(result: ApiResult, names: String): List<Int>? = result.counts(names, 3)

    /** Tổng lượt và số lượt vi phạm trong ngày [day] theo giờ Việt Nam. */
    fun counts(entries: List<Entry>, day: LocalDate): List<Int> {
        val found = entries.filter { it.at.atZone(TimeText.VN_ZONE).toLocalDate() == day }
        return listOf(found.size, found.count { it.status == Status.NON_COMPLIANT })
    }

    private fun JsonObject.scalar(key: String): String? =
        get(key)?.takeIf { it.isJsonPrimitive }?.asString?.trim()?.takeIf(String::isNotEmpty)
}
