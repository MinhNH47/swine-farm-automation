package com.nextrobotics.swinefarm.tests.vehicle

import com.nextrobotics.swinefarm.api.spec.VehicleGateSpec
import com.nextrobotics.swinefarm.api.spec.VehicleWhitelistSpec
import com.nextrobotics.swinefarm.core.base.ApiResult
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.LocalDate

/** Bài offline: đọc thời gian khử trùng và hạn đăng ký từ response mẫu. */
class VehicleSpecTest {
    private val today = LocalDate.of(2026, 12, 25)

    private fun seconds(body: String) = VehicleGateSpec.disinfectionSeconds(ApiResult(200, body))

    private fun expired(fields: String) =
        VehicleWhitelistSpec.vehicles(ApiResult(200, """{"items":[{"plate":"60C-50001",$fields}]}""")).single().expired(today)

    @Test
    fun disinfectionUnitComesFromFieldName() {
        assertEquals(180, seconds("""{"requiredSeconds":180,"defaultSeconds":60}"""))
        assertEquals(180, seconds("""{"data":{"requiredMinutes":3,"defaultMinutes":1}}"""))
        assertEquals(60, seconds("""{"disinfectionMin":1,"disinfectionSec":60}"""))
        assertEquals(null, seconds("""{"disinfectionTime":3}"""), "không ghi đơn vị")
        assertEquals(null, seconds("""{"requiredMinutes":3,"requiredSeconds":60}"""), "hai trường không khớp")
        assertEquals(null, seconds("""{"minimum":3}"""))
    }

    @Test
    fun recordsOfOnePlateAreComparedWhole() {
        fun same(vararg after: String): Boolean {
            val (first, second) = listOf(listOf(OLD, OTHER), after.toList()).map { ApiResult(200, it.joinToString(",", "[", "]")) }
            return VehicleWhitelistSpec.sameRecords(first, second, "51D-678.90")
        }
        assertEquals(true, same(OLD, OTHER))
        assertEquals(true, same(OTHER.replace("An", "Ba"), OLD), "hồ sơ xe khác đổi, thứ tự đổi")
        assertEquals(false, same(OLD, OTHER, OLD), "ghi thêm dòng trùng")
        assertEquals(false, same(OLD.replace("CP Logistics", "An Phát"), OTHER), "ghi đè")
        assertEquals(false, same(OTHER), "mất hồ sơ")
    }

    @Test
    fun expiredByLabelOrDate() {
        assertEquals(true, expired(""""status":"Expired","validTo":"2027-12-31""""))
        assertEquals(true, expired(""""status":"active","validTo":"24/12/2026""""))
        assertEquals(true, expired(""""active":true,"validTo":"2026-12-24T16:59:59Z""""))
        assertEquals(false, expired(""""status":"active","validTo":"2026-12-25""""))
        assertEquals(false, expired(""""status":"active","validTo":"2026-12-24T17:00:00Z""""), "đã sang 25/12 giờ Việt Nam")
        assertEquals(false, expired(""""status":"active""""), "không có Valid to")
    }

    private companion object {
        const val OLD = """{"id":"7","plate":"51D-67890","vendor":"CP Logistics"}"""
        const val OTHER = """{"id":"8","plate":"60C-50001","vendor":"An"}"""
    }
}
