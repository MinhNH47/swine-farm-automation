package com.nextrobotics.swinefarm.tests.vehicle

import com.google.gson.JsonObject
import com.nextrobotics.swinefarm.api.spec.EventResponseSpec
import com.nextrobotics.swinefarm.api.spec.VehicleWhitelistSpec
import java.time.Instant

/**
 * Nhận event của lượt [plate] phát từ [since] ở khu vực có [cameras] (mã và tên) và [zone].
 * Event ở khu vực không ghi biển số vẫn là của lượt, trừ khi [doubt] nêu lý do chưa chắc.
 */
class PassScope(
    private val plate: String, private val since: Instant, private val cameras: Set<String>, private val zone: String,
    private val doubt: (JsonObject) -> String? = { null },
) {
    fun names(text: String): Boolean = VehicleWhitelistSpec.mentions(text, plate)

    fun owns(event: JsonObject): Boolean = names(event.toString()) || (inArea(event) && doubtOf(event) == null)

    /** Lý do chưa biết event có phải của lượt; null khi đã rõ. */
    fun doubtOf(event: JsonObject): String? {
        val time = EventResponseSpec.time(event)
        return when {
            names(event.toString()) -> null
            !inArea(event) -> if (EventResponseSpec.camera(event) == null) "không ghi camera" else null
            time == null -> "không đọc được giờ"
            time < since -> "có giờ trước lượt"
            else -> doubt(event)
        }
    }

    private fun inArea(event: JsonObject) = EventResponseSpec.camera(event) in cameras || EventResponseSpec.zone(event) == zone

    companion object {
        const val EVENT_TYPES = "SF_TCVEH_EVENT_TYPES"

        /**
         * Khi camera khác vẫn chạy: event không ghi biển số chỉ chắc của lượt [plate] nếu thuộc [types] của Vehicle Access Control
         * và khu vực chỉ có lượt này trong [passes] (biển số các lượt trong nhật ký từ lúc phát).
         */
        fun doubtWithoutPlate(event: JsonObject, types: List<String>?, passes: List<String?>, plate: String): String? {
            val type = EventResponseSpec.type(event)
            return when {
                types == null -> "không ghi biển số, cần dev cung cấp $EVENT_TYPES để biết loại event của Vehicle Access Control"
                type == null -> "không ghi biển số, không đọc được loại event"
                types.none { it.equals(type, ignoreCase = true) } -> "không ghi biển số, loại $type không thuộc $EVENT_TYPES"
                passes.size != 1 || !VehicleWhitelistSpec.samePlate(passes.single().orEmpty(), plate) ->
                    "không ghi biển số, nhật ký khu vực có ${passes.size} lượt từ lúc phát"
                else -> null
            }
        }
    }
}
