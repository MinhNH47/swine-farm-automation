package com.nextrobotics.swinefarm.api.spec

import com.google.gson.JsonObject
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.utils.TimeText
import java.time.Instant
import java.time.LocalDate

/** Nhật ký xe. Tên trường theo Review UI tab 05 và danh sách gap, chưa đối chiếu với web test. */
object VehicleLogSpec {
    class Entry internal constructor(private val fields: JsonObject) {
        val plate: String? get() = fields.firstText("plate", "licensePlate", "plateNumber")
        val time: Instant? get() = fields.firstText("arrivalTime", "ts", "timestamp", "time")?.let(TimeText::parseInstant)
        val date: LocalDate? get() = time?.atZone(TimeText.VN_ZONE)?.toLocalDate()
        val decision: String? get() = fields.firstText("decision")
        val compliance: String? get() = fields.firstText("compliance", "complianceStatus")?.let(::normalized)

        /** null khi API không cho biết. `whitelisted` không dùng được: xe hết hạn đã đăng ký nhưng không còn trong danh sách cho phép. */
        val registered: Boolean? get() = REGISTERED_KEYS.firstNotNullOfOrNull { key ->
            fields.get(key)?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isBoolean }?.asBoolean
        }

        /** Giá trị trường do dev cung cấp, viết dạng chuỗi. */
        fun value(field: String): String? = fields.get(field)?.takeIf { it.isJsonPrimitive }?.asString
        fun isNull(field: String): Boolean = fields.get(field)?.isJsonNull == true

        /** `not_performed`, `NotPerformed` và `Not Performed` là cùng một giá trị. */
        private fun normalized(text: String): String = when (text.filter(Char::isLetter).lowercase()) {
            "passed" -> "Passed"
            "failed" -> "Failed"
            "notperformed" -> "Not Performed"
            else -> text
        }
    }

    fun entries(result: ApiResult): List<Entry> = ResponseSpec.items(result.json).map(::Entry)

    /** Tổng số lượt server đang lưu; null khi API không trả trường tổng. */
    fun total(result: ApiResult): Int? = ResponseSpec.total(result.json)

    private val REGISTERED_KEYS = listOf("registered", "isRegistered")
}

/** Thời gian khử trùng, trạng thái pipeline và vùng vẽ của khu vực cổng. */
object VehicleGateSpec {
    enum class ZoneType { VEHICLE, ALGORITHM }
    enum class PipelineState { RUNNING, STOPPED, CHANGING }

    /** [kind] là tên loại vùng nguyên văn trong response. */
    data class Zone(val type: ZoneType, val kind: String?, val name: String?, val points: List<Pair<Double, Double>>)

    /** Giây khử trùng đang áp dụng, đổi theo đơn vị ghi trong tên trường; null khi chưa nhận ra trường. */
    fun disinfectionSeconds(result: ApiResult): Int? {
        val root = result.json?.takeIf { it.isJsonObject }?.asJsonObject ?: return null
        val source = root.objectAt("data") ?: root
        return source.keySet().filterNot { it.contains("default", ignoreCase = true) }.mapNotNull { key ->
            val unit = when {
                SECONDS_KEY.containsMatchIn(key) -> 1
                MINUTES_KEY.containsMatchIn(key) -> 60
                else -> return@mapNotNull null
            }
            ResponseSpec.integerField(source, key)?.times(unit)
        }.distinct().singleOrNull()
    }

    /** null khi chưa nhận ra trường hoặc giá trị trạng thái. */
    fun pipelineState(result: ApiResult): PipelineState? {
        val root = result.json?.takeIf { it.isJsonObject }?.asJsonObject ?: return null
        val source = root.objectAt("data") ?: root
        source.get("running")?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isBoolean }
            ?.let { return if (it.asBoolean) PipelineState.RUNNING else PipelineState.STOPPED }
        return when (source.firstText("state", "status")?.lowercase()) {
            "running" -> PipelineState.RUNNING
            "stopped", "not_running", "idle", "off" -> PipelineState.STOPPED
            "starting", "stopping", "restarting" -> PipelineState.CHANGING
            else -> null
        }
    }

    /** null khi API không trả danh sách vùng hoặc có vùng chưa nhận ra tọa độ. */
    fun zones(result: ApiResult): List<Zone>? {
        if (!result.isSuccess || result.json == null) return null
        return ResponseSpec.items(result.json).map { zone ->
            val points = zone.get("points")?.takeIf { it.isJsonArray }?.asJsonArray ?: return null
            val kind = zone.firstText("type", "kind", "zoneType")
            Zone(
                if (kind?.contains("vehicle", ignoreCase = true) == true) ZoneType.VEHICLE else ZoneType.ALGORITHM, kind,
                zone.firstText("name", "label"),
                points.map { point ->
                    when {
                        point.isJsonArray && point.asJsonArray.size() == 2 -> point.asJsonArray.let { it[0].asDouble to it[1].asDouble }
                        point.isJsonObject && point.asJsonObject.has("x") && point.asJsonObject.has("y") ->
                            point.asJsonObject.let { it["x"].asDouble to it["y"].asDouble }
                        else -> return null
                    }
                },
            )
        }
    }

    /** Mảng vùng nguyên văn trong response, dùng khi trả lại vùng ban đầu; null khi không đọc được. */
    fun rawZones(result: ApiResult): String? =
        if (result.isSuccess && result.json != null) ResponseSpec.items(result.json).joinToString(",", "[", "]") else null

    private val SECONDS_KEY = Regex("sec", RegexOption.IGNORE_CASE)
    private val MINUTES_KEY = Regex("minutes?|mins?$", RegexOption.IGNORE_CASE)
}

internal fun JsonObject.firstText(vararg keys: String): String? = keys.firstNotNullOfOrNull { text(it) }
