package com.nextrobotics.swinefarm.tests.support

import com.nextrobotics.swinefarm.api.client.VehicleApiClient
import com.nextrobotics.swinefarm.api.spec.VehicleWhitelistSpec
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.base.BasePage
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.core.utils.RunId
import com.nextrobotics.swinefarm.pages.vehicle.RegisteredVehiclesPage
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.slf4j.Logger

/** Biển số mới và xe đăng ký trong lượt chạy; [view] là trang dùng để chờ. */
class VehicleFixtures(private val view: BasePage, private val log: Logger, private val token: (Role) -> String) {

    /**
     * Biển mới theo 4 số cuối của mã chạy, là phút và giây nên có thể trùng lượt chạy trước: trùng thì lấy số kế tiếp.
     * Các [prefixes] dùng chung một đuôi số.
     */
    fun newPlates(vararg prefixes: String): List<String> {
        val used = whitelist(1)
        val first = RunId.value.takeLast(4).toInt()
        return (0 until PLATE_NUMBERS).asSequence()
            .map { "%04d".format((first + it) % PLATE_NUMBERS) }
            .map { suffix -> prefixes.map { it + suffix } }
            .firstOrNull { plates -> plates.none { VehicleWhitelistSpec.find(used, it) != null } }
            ?: blockedAt(1, "không còn biển số trống cho ${prefixes.joinToString()}")
    }

    /** Bấm đăng ký rồi chờ xe có trên server. Xe không xóa được nên biển số đã tạo ghi vào log để bàn giao. */
    fun register(plates: List<String>, step: Int, role: Role, press: () -> Unit): List<VehicleWhitelistSpec.Vehicle> {
        press()
        var saved = emptyList<VehicleWhitelistSpec.Vehicle>()
        view.waitUntil(SAVE_LIMIT) {
            val result = whitelist(step, role)
            saved = plates.mapNotNull { VehicleWhitelistSpec.find(result, it) }
            saved.size == plates.size
        }
        log.info("Xe đã đăng ký: {}", saved.map { it.plate })
        assertEquals(plates, saved.map { it.plate }, "Bước $step: xe được lưu")
        return saved
    }

    fun whitelist(step: Int, role: Role = Role.SYSTEM_ADMIN): ApiResult {
        val result = VehicleApiClient(token(role)).use { it.whitelist() }
        assertEquals(200, result.status, "Bước $step: API danh sách xe trả 200")
        if (!VehicleWhitelistSpec.isComplete(result)) blockedAt(step, "API danh sách xe có phân trang, chưa đọc đủ xe")
        return result
    }

    /** Tìm [plate] ở Registered Vehicles, bảng phải còn đúng một dòng. */
    fun find(fleet: RegisteredVehiclesPage, plate: String, step: Int): RegisteredVehiclesPage.Vehicle {
        fleet.searchFor(plate)
        fun plates() = fleet.rows().map { it.text(RegisteredVehiclesPage.Column.PLATE) }
        assertTrue(view.waitUntil { plates() == listOf(plate) }, "Bước $step: tìm theo biển số còn đúng 1 dòng của xe")
        return fleet.rows().single()
    }

    companion object {
        const val VENDOR = "An Phát"
        private const val PLATE_NUMBERS = 10_000
        private const val SAVE_LIMIT = 10_000L
    }
}
