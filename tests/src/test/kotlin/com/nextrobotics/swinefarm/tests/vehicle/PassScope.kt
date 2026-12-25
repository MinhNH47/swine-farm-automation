package com.nextrobotics.swinefarm.tests.vehicle

import com.google.gson.JsonObject
import com.nextrobotics.swinefarm.api.spec.EventResponseSpec
import com.nextrobotics.swinefarm.api.spec.VehicleWhitelistSpec
import java.time.Instant

/**
 * Nhận event của lượt [plate] (null khi không đọc được biển) phát từ [since] ở khu vực có [cameras] (mã và tên) và [zone].
 * Dùng cho TC có Pre-condition dừng camera khác: event ở khu vực từ lúc phát là của lượt, dù không ghi biển số.
 */
class PassScope(private val plate: String?, private val since: Instant, private val cameras: Set<String>, private val zone: String) {
    fun names(text: String): Boolean = plate != null && VehicleWhitelistSpec.mentions(text, plate)

    fun owns(event: JsonObject): Boolean =
        names(event.toString()) || (inArea(event) && EventResponseSpec.time(event)?.isBefore(since) == false)

    private fun inArea(event: JsonObject) = EventResponseSpec.camera(event) in cameras || EventResponseSpec.zone(event) == zone
}
