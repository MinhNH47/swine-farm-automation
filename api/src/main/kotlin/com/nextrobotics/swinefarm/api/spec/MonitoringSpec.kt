package com.nextrobotics.swinefarm.api.spec

import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.nextrobotics.swinefarm.api.client.MonitoringClient
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.utils.TimeText
import java.time.Instant
import java.time.LocalDate
import kotlin.math.abs

/** Nhật ký, số đếm và vùng hoạt động của Face Monitoring. Tên trường nhật ký, summary do dev xác nhận, không suy diễn theo FaceID Access. */
object MonitoringSpec {
    const val APPROVED = "Approved"
    const val DENIED = "Denied"
    const val UNKNOWN = "Unknown"
    private val RESULTS = listOf(APPROVED, DENIED, UNKNOWN)
    private const val ZONE = "zone"
    private const val PERSON = 4

    /** [person] rỗng khi lượt không gắn hồ sơ. */
    class Entry(val id: String, val at: Instant, val camera: String, val person: String, val type: String, val result: String) {
        val day: LocalDate get() = at.atZone(TimeText.VN_ZONE).toLocalDate()
    }

    /** Vùng đang lưu; [corners] là tọa độ x, y của từng đỉnh theo đơn vị của API. */
    data class SavedZone(val corners: List<List<Double>>, val anchor: String?, val minFrames: Int?) {
        /** Cùng thứ tự đỉnh, mỗi tọa độ lệch không quá 1% khung hình. */
        fun matches(other: SavedZone): Boolean {
            if (anchor != other.anchor || minFrames != other.minFrames || corners.size != other.corners.size) return false
            val mine = corners.flatten()
            val others = other.corners.flatten()
            val largest = (mine + others).maxOfOrNull(::abs) ?: return true
            val frame = if (largest <= 1) 1.0 else if (largest <= 100) 100.0 else largest
            return mine.zip(others).all { (a, b) -> abs(a - b) <= frame / 100 }
        }
    }

    private fun fields(names: String, count: Int) =
        names.split('|').takeIf { it.size == count && it.distinct().size == count && it.none(String::isBlank) }

    private fun data(response: ApiResult) = response.json?.takeIf { it.isJsonObject }?.asJsonObject?.let {
        it.objectAt("data") ?: it
    }

    fun summary(response: ApiResult, names: String): List<Int>? {
        val obj = data(response) ?: return null
        return fields(names, 4)?.map { obj.get(it)?.toString()?.toIntOrNull()?.takeIf { n -> n >= 0 } ?: return null }
    }

    /** null khi không có danh sách đỉnh đọc được; không đồng nghĩa với "chưa vẽ vùng". */
    fun zone(response: ApiResult): SavedZone? {
        val corners = cornersOf(response)?.map { corner(it) ?: return null } ?: return null
        return SavedZone(corners, anchor(response), minFrames(response))
    }

    /** Số đỉnh ở trường zone; null khi trường này không phải danh sách. */
    fun cornerCount(response: ApiResult): Int? = cornersOf(response)?.size()

    /** Các đỉnh đúng như API trả, để gửi lại nguyên vùng đang lưu; null khi không đọc được. */
    fun rawCorners(response: ApiResult): String? = cornersOf(response)?.toString()

    /** Response có ít nhất một vùng từ 3 đỉnh, dùng cho vùng của dịch vụ khác vì chưa biết tên trường. */
    fun hasPolygon(json: JsonElement?): Boolean = when {
        json == null -> false
        json.isJsonArray -> json.asJsonArray.let { items -> items.size() >= 3 && items.all { it.isJsonArray || it.isJsonObject } || items.any(::hasPolygon) }
        json.isJsonObject -> json.asJsonObject.entrySet().any { hasPolygon(it.value) }
        else -> false
    }

    fun anchor(response: ApiResult): String? = data(response)?.text("anchor")
    fun minFrames(response: ApiResult): Int? = ResponseSpec.integerField(data(response), "minFrames")

    private fun cornersOf(response: ApiResult) = data(response)?.get(ZONE)?.takeIf { it.isJsonArray }?.asJsonArray

    private fun corner(point: JsonElement): List<Double>? {
        val values = when {
            point.isJsonArray -> point.asJsonArray.toList()
            point.isJsonObject -> listOf(point.asJsonObject.get("x"), point.asJsonObject.get("y"))
            else -> return null
        }
        if (values.size != 2) return null
        return values.map { it?.takeIf { v -> v.isJsonPrimitive && v.asJsonPrimitive.isNumber }?.asDouble ?: return null }
    }

    /** Camera không còn vùng. Chỉ có nghĩa khi trước đó [zone] đã đọc được vùng của camera này, để tên trường sai không bị hiểu là đã xóa. */
    fun isCleared(response: ApiResult): Boolean {
        if (response.json?.isJsonNull == true) return true
        val zone = (data(response) ?: return false).get(ZONE)
        return zone == null || zone.isJsonNull || zone.isJsonArray && zone.asJsonArray.isEmpty
    }

    /** null khi thiếu trường, sai service hoặc trùng ID. Tên người được trống, nhưng trường đó phải có trong response. */
    fun entries(response: ApiResult, names: String): List<Entry>? {
        val keys = fields(names, 7) ?: return null
        val root = response.json ?: return null
        val holder = data(response) ?: root
        val array = when {
            holder.isJsonArray -> holder.asJsonArray
            holder.isJsonObject -> holder.asJsonObject.entrySet().singleOrNull { it.value.isJsonArray }?.value?.asJsonArray
            else -> null
        } ?: return null
        val rows = array.map { it.takeIf { row -> row.isJsonObject }?.asJsonObject ?: return null }
        if (rows.isNotEmpty() && rows.none { it.has(keys[PERSON]) }) return null
        val seen = mutableSetOf<String>()
        return rows.map { row ->
            val values = keys.mapIndexed { index, key -> value(row, key) ?: if (index == PERSON) "" else return null }
            if (values[0] != MonitoringClient.SERVICE || !seen.add(values[1])) return null
            val result = RESULTS.firstOrNull { it.equals(values[6], ignoreCase = true) } ?: values[6]
            Entry(values[1], TimeText.parseInstant(values[2]) ?: return null, values[3], values[PERSON].trim(), values[5], result)
        }
    }

    private fun value(row: JsonObject, key: String): String? =
        row.get(key)?.takeIf { it.isJsonPrimitive }?.asString?.takeIf(String::isNotBlank)

    fun validService(response: ApiResult, names: String): Boolean? {
        val service = fields(names, 7)?.first() ?: return null
        val rows = FaceSpec.rows(response) ?: return null
        if (rows.any { it.get(service)?.isJsonPrimitive != true }) return null
        return rows.all { it.get(service).asString == MonitoringClient.SERVICE }
    }

    /** Tổng số lượt, lượt Approved, lượt Denied của [day]; lượt Unknown chỉ nằm trong tổng. null khi có kết quả ngoài 3 giá trị. */
    fun counts(rows: List<Entry>, day: LocalDate): List<Int>? {
        val ofDay = rows.filter { it.day == day }
        if (ofDay.any { it.result !in RESULTS }) return null
        return listOf(ofDay.size, ofDay.count { it.result == APPROVED }, ofDay.count { it.result == DENIED })
    }
}
