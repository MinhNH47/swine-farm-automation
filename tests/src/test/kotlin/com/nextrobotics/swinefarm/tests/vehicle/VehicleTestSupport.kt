package com.nextrobotics.swinefarm.tests.vehicle

import com.nextrobotics.swinefarm.api.client.ApiCall
import com.nextrobotics.swinefarm.api.client.VehicleApiClient
import com.nextrobotics.swinefarm.api.spec.CameraListSpec
import com.nextrobotics.swinefarm.api.spec.VehicleGateSpec
import com.nextrobotics.swinefarm.api.spec.VehicleGateSpec.PipelineState
import com.nextrobotics.swinefarm.api.spec.VehicleLogSpec
import com.nextrobotics.swinefarm.api.spec.VehicleWhitelistSpec
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.pages.vehicle.RegisteredVehiclesPage
import com.nextrobotics.swinefarm.pages.vehicle.VehicleAccessPage
import com.nextrobotics.swinefarm.pages.vehicle.VehicleAccessPage.Box
import com.nextrobotics.swinefarm.pages.vehicle.VehicleAccessPage.Tab
import com.nextrobotics.swinefarm.pages.vehicle.VehicleBatchPage
import com.nextrobotics.swinefarm.pages.vehicle.VehicleGatePage
import com.nextrobotics.swinefarm.pages.vehicle.VehicleGatePage.Duration
import com.nextrobotics.swinefarm.pages.vehicle.VehicleGatePage.Panel
import com.nextrobotics.swinefarm.pages.vehicle.VehicleLogPage
import com.nextrobotics.swinefarm.pages.vehicle.VehicleRegistrationPage
import com.nextrobotics.swinefarm.pages.vehicle.VehicleRegistrationPage.SubTab
import com.nextrobotics.swinefarm.pages.vehicle.VehicleZoneDialog
import com.nextrobotics.swinefarm.tests.support.AccessTestSupport
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.assertNotNull

/** Mở trang, kiểm fixture qua API và trả lại cấu hình cho các test Vehicle Access Control. */
abstract class VehicleTestSupport : AccessTestSupport() {
    override val startSecondsKey = "SF_TCVEH_START_SECONDS"
    override val checkpointKey = "SF_TCVEH_CHECKPOINT_DIR"

    protected val vehicle = VehicleAccessPage()
    protected val gate = VehicleGatePage()
    protected val zoneDialog = VehicleZoneDialog()
    protected val accessLog = VehicleLogPage()
    protected val registration = VehicleRegistrationPage()
    protected val batch = VehicleBatchPage()
    protected val fleet = RegisteredVehiclesPage()

    /** Bộ khu vực và camera; [drawn] là camera nào đã vẽ vùng, theo thứ tự khai báo. */
    protected enum class GateSet(val prefix: String, val drawn: List<Boolean>) {
        FOUR_CAMERAS("SF_TCVEH_SETUP", listOf(true, true, true, false)),
        THREE_CAMERAS("SF_TCVEH_GATE", listOf(true, true, false)),
        ALL_DRAWN("SF_TCVEH_MULTI", listOf(true, true, true)),
        THREE_STEPS("SF_TCVEH_FLOW", listOf(true, true, true, true)),
    }

    protected class Gate(val zone: String, val areaId: String, val cameras: List<CameraListSpec.Camera>) {
        val codes: List<String> = cameras.map { it.identity.orEmpty() }
    }

    override fun shows(text: String): Boolean = vehicle.shows(text)

    // ── Mở trang ──────────────────────────────────────────────────────────────

    protected fun openModule(role: Role = Role.SYSTEM_ADMIN, step: Int = 1) =
        openModule(vehicle, VehicleAccessPage.PATH, VehicleAccessPage.TITLE_EN, role, step)

    protected fun openLog(step: Int = 1) {
        vehicle.openTab(Tab.LOG)
        assertTrue(accessLog.waitForTable(OPEN_LIMIT), "Bước $step: tab Access Log hiện bảng")
        assertTrue(accessLog.waitForRows(OPEN_LIMIT), "Bước $step: bảng hiện các lượt")
    }

    protected fun openRegistration(tab: SubTab = SubTab.MANUAL, step: Int = 1) {
        vehicle.openTab(Tab.REGISTRATION)
        assertTrue(registration.waitForForm(OPEN_LIMIT), "Bước $step: tab Vehicle Registration mở")
        if (tab == SubTab.MANUAL) return
        registration.openSubTab(tab)
        val opened = if (tab == SubTab.BATCH) batch.waitForPanel(OPEN_LIMIT) else fleet.waitForRows(OPEN_LIMIT)
        assertTrue(opened, "Bước $step: tab con ${tab.en} mở")
    }

    protected fun chooseZone(gate: Gate, step: Int = 1) {
        assertTrue(this.gate.waitForPanel(Panel.SETUP, OPEN_LIMIT), "Bước $step: khối thiết lập hiện")
        assertTrue(showZone(gate), "Bước $step: danh sách camera của khu vực hiện")
    }

    /** Khu vực đang chạy thì web tự mở lại và khóa ô Zone, nên chờ khôi phục trước rồi mới chọn. */
    private fun showZone(gate: Gate): Boolean {
        if (!allStopped(gate)) vehicle.waitUntil(OPEN_LIMIT) { this.gate.selectedZone() == gate.zone }
        if (this.gate.selectedZone() != gate.zone) {
            if (!vehicle.waitUntil(OPEN_LIMIT) { this.gate.zoneCanBeChanged() }) return false
            this.gate.chooseZone(gate.zone)
        }
        return this.gate.waitForCameras(gate.cameras.size)
    }

    /** Bỏ tick mọi camera rồi chỉ tick [codes]. */
    protected fun tickOnly(gate: Gate, vararg codes: String) = gate.codes.forEach { this.gate.setCamera(it, it in codes) }

    /**
     * Biển mới theo 4 số cuối của mã chạy, là phút và giây nên có thể trùng lượt chạy trước: trùng thì lấy số kế tiếp.
     * Các [prefixes] dùng chung một đuôi số.
     */
    protected fun newPlates(vararg prefixes: String): List<String> {
        val used = whitelist(1)
        val first = runId.takeLast(4).toInt()
        return (0 until PLATE_NUMBERS).asSequence()
            .map { "%04d".format((first + it) % PLATE_NUMBERS) }
            .map { suffix -> prefixes.map { it + suffix } }
            .firstOrNull { plates -> plates.none { VehicleWhitelistSpec.find(used, it) != null } }
            ?: blocked(1, "không còn biển số trống cho ${prefixes.joinToString()}")
    }

    /** Bấm đăng ký rồi chờ xe có trên server. Xe không xóa được nên biển số đã tạo ghi vào log để bàn giao. */
    protected fun registerVehicles(plates: List<String>, step: Int, role: Role = Role.SYSTEM_ADMIN, press: () -> Unit): List<VehicleWhitelistSpec.Vehicle> {
        press()
        var saved = emptyList<VehicleWhitelistSpec.Vehicle>()
        vehicle.waitUntil(OPEN_LIMIT) {
            val result = whitelist(step, role)
            saved = plates.mapNotNull { VehicleWhitelistSpec.find(result, it) }
            saved.size == plates.size
        }
        log.info("Xe đã đăng ký: {}", saved.map { it.plate })
        assertEquals(plates, saved.map { it.plate }, "Bước $step: xe được lưu")
        return saved
    }

    /** Tìm [plate] ở Registered Vehicles, bảng phải còn đúng một dòng. */
    protected fun findVehicle(plate: String, step: Int): RegisteredVehiclesPage.Vehicle {
        fleet.search(plate)
        fun plates() = fleet.rows().map { it.text(RegisteredVehiclesPage.Column.PLATE) }
        assertTrue(vehicle.waitUntil { plates() == listOf(plate) }, "Bước $step: tìm $plate còn đúng 1 dòng")
        return fleet.rows().single()
    }

    protected fun openEdit(row: RegisteredVehiclesPage.Vehicle, step: Int) {
        fleet.openAction(row, RegisteredVehiclesPage.Action.EDIT)
        assertTrue(dialog.waitForOpen(), "Bước $step: hộp Edit mở")
    }

    // ── API ───────────────────────────────────────────────────────────────────

    protected fun <T> api(role: Role = Role.SYSTEM_ADMIN, call: VehicleApiClient.() -> T): T =
        VehicleApiClient(tokenOf(role)).use(call)

    protected fun whitelist(step: Int, role: Role = Role.SYSTEM_ADMIN): ApiResult {
        val result = assertOk(api(role) { whitelist() }, step, "API danh sách xe")
        if (!VehicleWhitelistSpec.isComplete(result)) blocked(step, "API danh sách xe có phân trang, chưa đọc đủ xe")
        return result
    }

    protected fun disinfectionSeconds(gate: Gate, step: Int, role: Role = Role.SYSTEM_ADMIN): Int =
        VehicleGateSpec.disinfectionSeconds(assertOk(api(role) { disinfection(gate.areaId) }, step, "API thời gian khử trùng"))
            ?: blocked(step, "chưa nhận ra trường thời gian khử trùng trong response API")

    protected fun pipeline(camera: String, step: Int, role: Role = Role.SYSTEM_ADMIN): PipelineState =
        VehicleGateSpec.pipelineState(assertOk(api(role) { cameraState(camera) }, step, "API trạng thái camera"))
            ?: blocked(step, "chưa nhận ra trạng thái trong response camera-state")

    /** Không Blocked khi gặp trạng thái lạ hay API lỗi: khi đó chưa thể coi là đã dừng. */
    private fun allStopped(gate: Gate): Boolean =
        gate.codes.all { VehicleGateSpec.pipelineState(api { cameraState(it) }) == PipelineState.STOPPED }

    protected fun isRunning(camera: String, step: Int): Boolean = pipeline(camera, step) == PipelineState.RUNNING

    // ── Fixture ───────────────────────────────────────────────────────────────

    /** Đọc cấu hình của [set] rồi xác nhận qua API: đủ camera, Online, đúng tình trạng vẽ vùng và pipeline. */
    protected fun gateOf(set: GateSet, running: Boolean? = false): Gate {
        val zone = requireConfig("${set.prefix}_ZONE")
        val areaId = requireConfig("${set.prefix}_AREA_ID")
        val codes = requireConfig("${set.prefix}_CAMERAS").split('|').map(String::trim)
        if (codes.size != set.drawn.size) blocked(1, "${set.prefix}_CAMERAS cần đúng ${set.drawn.size} mã camera")
        val found = CameraListSpec.cameras(assertOk(api { areaCameras(zone) }, 1, "API camera của khu vực")).associateBy { it.identity }
        if (found.keys != codes.toSet()) blocked(1, "camera của khu vực trên API khác ${set.prefix}_CAMERAS")
        val cameras = codes.map { found.getValue(it) }
        if (cameras.any { !it.status.equals("online", ignoreCase = true) }) blocked(1, "có camera của ${set.prefix} chưa Online")
        codes.zip(set.drawn).forEachIndexed { index, (code, drawn) ->
            val zones = zonesOf(code, 1)
            if (zones.isNotEmpty() != drawn) blocked(1, "camera thứ ${index + 1} của ${set.prefix} cần ${if (drawn) "đã" else "chưa"} vẽ vùng")
        }
        val required = if (running == true) PipelineState.RUNNING else PipelineState.STOPPED
        if (running != null && codes.any { pipeline(it, 1) != required }) {
            blocked(1, "pipeline của ${set.prefix} cần ở trạng thái ${if (running) "đang chạy" else "chưa chạy"}")
        }
        return Gate(zone, areaId, cameras)
    }

    protected fun zonesOf(camera: String, step: Int): List<VehicleGateSpec.Zone> =
        VehicleGateSpec.zones(assertOk(api { zones(camera) }, step, "API vùng của camera"))
            ?: blocked(step, "chưa nhận ra tọa độ vùng trong response vehicle-zones")

    protected fun requireVehicle(plate: String): VehicleWhitelistSpec.Vehicle =
        VehicleWhitelistSpec.find(whitelist(1), plate) ?: blocked(1, "cần xe $plate đã đăng ký")

    /** Tổng số lượt trên server: trường tổng của API, hoặc số dòng khi API trả hết trong một lần. */
    protected fun logTotal(step: Int): Int {
        val result = assertOk(api { log(LOG_LIMIT) }, step, "API nhật ký")
        val count = VehicleLogSpec.entries(result).size
        return VehicleLogSpec.total(result)
            ?: if (count < LOG_LIMIT) count else blocked(step, "API nhật ký trả $LOG_LIMIT dòng và không có trường tổng, không so được với badge")
    }

    protected fun boxes(step: Int): Map<Box, Int?> {
        assertTrue(vehicle.waitForBoxes(OPEN_LIMIT), "Bước $step: 5 box có số")
        return vehicle.boxValues()
    }

    protected fun formatted(seconds: Int): String = "${seconds / 60}m %02ds".format(seconds % 60)

    // ── Trả lại môi trường ────────────────────────────────────────────────────

    /** Mở lại trang bằng System Admin để thao tác trả lại không phụ thuộc bước test dừng hay tài khoản đang đăng nhập. */
    protected fun reopenGate(gate: Gate) {
        vehicle.setViewport(1440, 900)
        vehicle.navigate(VehicleAccessPage.PATH)
        val signedOut = !vehicle.waitForTitle(VehicleAccessPage.TITLE_EN, OPEN_LIMIT)
        if (signedOut || sessionRole != Role.SYSTEM_ADMIN) {
            if (!signedOut) navBar.logout()
            loginAs()
            sessionRole = Role.SYSTEM_ADMIN
            vehicle.navigate(VehicleAccessPage.PATH)
        }
        assertTrue(this.gate.waitForPanel(Panel.SETUP, OPEN_LIMIT), "Trả lại: mở lại khối thiết lập")
        assertTrue(showZone(gate), "Trả lại: danh sách camera của khu vực")
    }

    protected fun keepDisinfection(gate: Gate, original: Int) =
        keepDuration(gate, Duration.DISINFECTION, original, DEFAULT_DISINFECTION) { disinfectionSeconds(gate, 0) }

    /** Trả thời gian của khối [kind] về [original] trên giao diện rồi đọc lại bằng [read]; cùng đơn vị với ô nhập. */
    protected fun keepDuration(gate: Gate, kind: Duration, original: Int, default: Int, read: () -> Int) = onTeardown("${kind.name} về $original") {
        if (read() != original) {
            reopenGate(gate)
            assertTrue(vehicle.waitUntil { this.gate.duration(kind)?.value?.isNotEmpty() == true }, "Trả lại: ô ${kind.name} có giá trị")
            if (original == default) {
                assertTrue(vehicle.waitUntil { this.gate.duration(kind)?.useDefault?.enabled == true }, "Trả lại: nút mặc định của ${kind.name} bấm được")
                this.gate.pressDefaultDuration(kind)
            } else {
                this.gate.typeDuration(kind, original.toString())
                assertTrue(vehicle.waitUntil { this.gate.duration(kind)?.save?.enabled == true }, "Trả lại: nút Save của ${kind.name} bấm được")
                this.gate.pressSaveDuration(kind)
            }
            assertTrue(vehicle.waitUntil { read() == original }, "Trả lại: ${kind.name} về $original")
        }
    }

    /**
     * Tắt pipeline do test bật. Chỉ gọi sau khi [gateOf] xác nhận khu vực chưa chạy.
     * Pipeline đang khởi động vẫn trả "chưa chạy", nên theo dõi tới hết thời gian khởi động của lệnh bật cuối.
     * Trạng thái lạ cũng phải bấm tắt, rồi mới báo lỗi nếu API vẫn chưa ghi đã dừng.
     */
    protected fun keepStopped(gate: Gate) = onTeardown("pipeline của khu vực dừng") {
        fun active() = !allStopped(gate)
        if (active() || vehicle.waitUntil(startRemaining()) { active() }) {
            reopenGate(gate)
            assertTrue(vehicle.waitUntil(startLimit()) { !active() || this.gate.stopZone()?.enabled == true }, "Trả lại: nút tắt pipeline bấm được")
            if (active()) this.gate.pressStopZone()
            assertTrue(vehicle.waitUntil(startLimit()) { !active() }, "Trả lại: pipeline dừng")
            assertFalse(vehicle.waitUntil(startRemaining().coerceAtLeast(STOP_STABLE)) { active() }, "Trả lại: pipeline tự chạy lại sau khi tắt")
        }
    }

    protected fun waitRunning(camera: String, running: Boolean, step: Int): Boolean =
        vehicle.waitUntil(startLimit()) { pipeline(camera, step) == if (running) PipelineState.RUNNING else PipelineState.STOPPED }

    /** Trả vùng của [camera] về đúng dữ liệu đọc trước test bằng request lưu vùng do dev cung cấp. */
    protected fun keepZones(camera: String) {
        val original = VehicleGateSpec.rawZones(assertOk(api { zones(camera) }, 1, "API vùng của camera"))
            ?: blocked(1, "không đọc được vùng ban đầu của camera")
        val zones = zonesOf(camera, 1)
        onTeardown("vùng của $camera") {
            if (zonesOf(camera, 0) != zones) {
                val text = EnvConfig.optional(SAVE_ZONES)
                assertNotNull(text, "Trả lại: vùng của $camera đã đổi, thiếu $SAVE_ZONES để trả về")
                val call = ApiCall.parse(text)?.with(mapOf("cameraId" to camera, "zones" to original))
                assertNotNull(call, "Trả lại: $SAVE_ZONES sai dạng")
                val saved = api { send(call) }
                assertTrue(saved.isSuccess, "Trả lại: lưu vùng của $camera trả ${saved.status}")
                assertEquals(zones, zonesOf(camera, 0), "Trả lại: vùng của $camera khác ban đầu")
            }
        }
    }

    protected companion object {
        const val FLEET_PLATE = "51D-67890"
        const val DEFAULT_DISINFECTION = 180
        const val LOG_LIMIT = 200
        const val SAVE_ZONES = "SF_TCVEH_API_SAVE_ZONES"

        /** Cột DISINFECTION khi lượt không phun (gạch ngắn, khác [DASH]). */
        const val NO_SPRAY = "–"
        const val VENDOR = "An Phát"
        const val DRIVER = "Nguyễn Văn Trường"
        private const val PLATE_NUMBERS = 10_000
        val INVALID_NUMBERS = listOf("0", "-5", "12.5", "abc", "@#", "")
        val AMBER_TAG = listOf("#FEF3C6", "#973C00", "#FEE685")
        const val FADED = 0.6
        private const val STOP_STABLE = 3_000L
    }
}
