package com.nextrobotics.swinefarm.api.spec

import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.utils.TimeText
import java.time.Instant
import java.time.LocalDate
import kotlin.math.roundToInt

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

    /** Bộ đồng phục của camera; món không kiểm có giá trị null. */
    data class UniformSet(val name: String, val colours: Map<Item, String?>)

    /**
     * [names]: tên bộ, áo, quần, ủng. Món không kiểm phải là JSON null;
     * thiếu trường, chuỗi rỗng hoặc chuỗi "null" thì trả null cho cả response.
     */
    fun rules(result: ApiResult, names: String): List<UniformSet>? {
        val keys = fieldNames(names, 1 + Item.entries.size) ?: return null
        return FaceSpec.rows(result)?.map { row ->
            val colours = Item.entries.zip(keys.drop(1)).associate { (item, key) ->
                val value = row.get(key) ?: return null
                item to if (value.isJsonNull) null else row.scalar(key)?.takeUnless { it.equals("null", ignoreCase = true) } ?: return null
            }
            UniformSet(row.scalar(keys.first()) ?: return null, colours)
        }
    }

    /** Các bộ đồng phục nguyên dạng JSON, để trả lại đúng cấu hình ban đầu. */
    fun rawRules(result: ApiResult): String? = FaceSpec.rows(result)?.toString()

    /** Như [rawRules] nhưng bộ đầu tiên mang tên [name]; null khi camera chưa có bộ nào. [names] như ở [rules]. */
    fun renamedRules(result: ApiResult, names: String, name: String): String? {
        val key = fieldNames(names, 1 + Item.entries.size)?.first() ?: return null
        val rows = FaceSpec.rows(result)?.map { it.deepCopy() } ?: return null
        val first = rows.firstOrNull() ?: return null
        first.addProperty(key, name)
        return rows.toString()
    }

    /** Màu của thư viện; [range] là khoảng màu theo độ, null khi màu không có sắc độ. */
    data class Colour(val name: String, val range: Pair<Int, Int>?)

    /** [names]: tên màu, độ bắt đầu, độ kết thúc. Màu không có sắc độ phải trả JSON null ở cả hai trường độ. */
    fun colours(result: ApiResult, names: String): List<Colour>? {
        val (name, from, to) = fieldNames(names, 3) ?: return null
        return FaceSpec.rows(result)?.map { row ->
            val limits = listOf(from, to).map { row.get(it) ?: return null }
            val range = if (limits.all { it.isJsonNull }) null
            else limits.map { it.rounded() ?: return null }.let { it[0] to it[1] }
            Colour(row.scalar(name) ?: return null, range)
        }
    }

    /** Vùng hoạt động PPE; tọa độ đỉnh theo tỉ lệ ảnh, từ 0 đến 1. */
    data class WorkZone(val points: List<Pair<Double, Double>>, val anchor: String, val frames: Int)

    /**
     * [paths]: đường dẫn từ gốc JSON tới đỉnh, điểm neo, số khung của riêng vùng PPE, vì camera có thể còn vùng đếm heo.
     * [size]: chiều rộng, chiều cao ứng với tọa độ lớn nhất, ví dụ `1|1` hoặc `1920|1080`.
     */
    fun workZone(result: ApiResult, paths: String, size: String): WorkZone? {
        val (points, anchor, frames) = fieldNames(paths, 3)?.map { result.json?.at(it) ?: return null } ?: return null
        val (width, height) = fieldNames(size, 2)?.map { value -> value.toDoubleOrNull()?.takeIf { it > 0 } ?: return null } ?: return null
        val corners = points.points()?.map { (x, y) -> x / width to y / height } ?: return null
        if (corners.any { (x, y) -> x !in 0.0..1.0 || y !in 0.0..1.0 } || !anchor.isJsonPrimitive) return null
        return WorkZone(corners, anchor.asString, frames.rounded() ?: return null)
    }

    /**
     * Cấu hình vùng của [current] với riêng phần PPE lấy từ [original], [paths] như ở [workZone].
     * Phần khác, ví dụ vùng đếm heo, giữ theo [current]; null khi một trong hai response thiếu phần PPE.
     */
    fun restoredZone(current: ApiResult, original: ApiResult, paths: String): String? {
        val target = current.json?.deepCopy() ?: return null
        fieldNames(paths, 3)?.forEach { path ->
            val value = original.json?.at(path) ?: return null
            val parent = if ('.' in path) target.at(path.substringBeforeLast('.')) else target
            parent?.takeIf { it.isJsonObject }?.asJsonObject?.add(path.substringAfterLast('.'), value) ?: return null
        } ?: return null
        return ApiResult(current.status, target.toString()).payload()?.toString()
    }

    /** Tổng lượt, vi phạm, camera hoạt động. */
    fun summary(result: ApiResult, names: String): List<Int>? = result.counts(names, 3)

    /** Tổng lượt và số lượt vi phạm trong ngày [day] theo giờ Việt Nam. */
    fun counts(entries: List<Entry>, day: LocalDate): List<Int> {
        val found = entries.filter { it.at.atZone(TimeText.VN_ZONE).toLocalDate() == day }
        return listOf(found.size, found.count { it.status == Status.NON_COMPLIANT })
    }

    private fun JsonElement.rounded(): Int? = takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isNumber }?.asDouble?.roundToInt()

    private fun JsonObject.scalar(key: String): String? =
        get(key)?.takeIf { it.isJsonPrimitive }?.asString?.trim()?.takeIf(String::isNotEmpty)
}
