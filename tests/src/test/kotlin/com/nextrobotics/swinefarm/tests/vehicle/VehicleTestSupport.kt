package com.nextrobotics.swinefarm.tests.vehicle

import com.nextrobotics.swinefarm.api.client.ApiCall
import com.nextrobotics.swinefarm.api.client.VehicleApiClient
import com.nextrobotics.swinefarm.api.spec.CameraListSpec
import com.nextrobotics.swinefarm.api.spec.ResponseSpec
import com.nextrobotics.swinefarm.api.spec.VehicleGateSpec
import com.nextrobotics.swinefarm.api.spec.VehicleGateSpec.PipelineState
import com.nextrobotics.swinefarm.api.spec.VehicleLogSpec
import com.nextrobotics.swinefarm.api.spec.VehicleWhitelistSpec
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.pages.vehicle.RegisteredVehiclesPage
import com.nextrobotics.swinefarm.pages.vehicle.RegisteredVehiclesPage.Column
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
import com.nextrobotics.swinefarm.tests.support.VehicleFixtures
import com.nextrobotics.swinefarm.tests.support.blockedAt
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.assertNotNull

private const val CREATE_VEHICLES = "SF_TCVEH_CREATE_VEHICLES"

/** Web không có thao tác xóa xe nên ca có đăng ký xe để lại xe trên QA. Gọi ở dòng đầu của ca, chưa được phép thì Blocked khi chưa đổi gì. */
internal fun requireVehicleCreation(step: Int = 1, key: String = CREATE_VEHICLES) {
    if (!EnvConfig.boolean(key, false)) blockedAt(step, "ca này để lại xe không xóa được trên web, cần $key=true")
}

/** Mở trang, kiểm fixture qua API và trả lại cấu hình cho các test Vehicle Access Control. */
abstract class VehicleTestSupport : AccessTestSupport() {
    override val startSecondsKey = "SF_TCVEH_START_SECONDS"
    override val checkpointKey = "SF_TCVEH_CHECKPOINT_DIR"

    /** Trang có biển số, tên tài xế và hình xe thật nên không lưu trace, ảnh màn hình, video. */
    override val captureSessionArtifacts = false

    protected val vehicle = VehicleAccessPage()
    protected val gate = VehicleGatePage()
    protected val zoneDialog = VehicleZoneDialog()
    protected val accessLog = VehicleLogPage()
    protected val registration = VehicleRegistrationPage()
    protected val batch = VehicleBatchPage()
    protected val fleet = RegisteredVehiclesPage()
    private val records = VehicleFixtures(vehicle, log, ::tokenOf)

    /** Bộ khu vực và camera; [drawn] là camera nào đã vẽ vùng, theo thứ tự khai báo. */
    protected enum class GateSet(val prefix: String, val drawn: List<Boolean>) {
        FOUR_CAMERAS("SF_TCVEH_SETUP", listOf(true, true, true, false)),
        THREE_CAMERAS("SF_TCVEH_GATE", listOf(true, true, false)),
        ALL_DRAWN("SF_TCVEH_MULTI", listOf(true, true, true)),
        THREE_STEPS("SF_TCVEH_FLOW", listOf(true, true, true, true)),
        ISOLATION_TST("SF_TCVEH_TST", listOf(true, true, true, true)),
        ISOLATION_GATE("SF_TCVEH_EXIT", listOf(true, true, true, true)),
        ;

        val camerasKey: String get() = "${prefix}_CAMERAS"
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

    protected fun chooseZone(gate: Gate, step: Int = 1, view: VehicleGatePage = this.gate) {
        assertTrue(view.waitForPanel(Panel.SETUP, OPEN_LIMIT), "Bước $step: khối thiết lập hiện")
        assertTrue(showZone(gate, view), "Bước $step: danh sách camera của khu vực hiện")
    }

    /** Khu vực đang chạy thì web tự mở lại và khóa ô Zone, nên chờ khôi phục trước rồi mới chọn. */
    protected fun showZone(gate: Gate, view: VehicleGatePage = this.gate): Boolean {
        if (stopped(gate) != true) view.waitUntil(OPEN_LIMIT) { view.selectedZone() == gate.zone }
        if (view.selectedZone() != gate.zone) {
            if (!view.waitUntil(OPEN_LIMIT) { view.zoneCanBeChanged() }) return false
            view.chooseZone(gate.zone)
        }
        return view.waitForCameras(gate.cameras.size)
    }

    /** Bỏ tick mọi camera rồi chỉ tick [codes]. */
    protected fun tickOnly(gate: Gate, vararg codes: String) = gate.codes.forEach { this.gate.setCamera(it, it in codes) }

    protected fun newPlates(vararg prefixes: String): List<String> = records.newPlates(*prefixes)

    /** Web không có thao tác xóa xe: ghi biển số do test sinh trước khi bấm, để vẫn tìm được xe khi bước sau lỗi. */
    protected fun registerVehicles(plates: List<String>, step: Int, role: Role = Role.SYSTEM_ADMIN, press: () -> Unit): List<VehicleWhitelistSpec.Vehicle> {
        requireVehicleCreation(step)
        log.info("Xe test sắp đăng ký, web không xóa được: {}", plates)
        return records.register(plates, step, role, press)
    }

    protected fun findVehicle(plate: String, step: Int): RegisteredVehiclesPage.Vehicle = records.find(fleet, plate, step)

    protected fun openEdit(row: RegisteredVehiclesPage.Vehicle, step: Int) {
        fleet.openAction(row, RegisteredVehiclesPage.Action.EDIT)
        assertTrue(dialog.waitForOpen(), "Bước $step: hộp Edit mở")
    }

    /** Khóa hoặc mở khóa hồ sơ ở Registered Vehicles cho tới khi dòng ghi [status]. */
    protected fun setLock(plate: String, status: String, step: Int) {
        openRegistration(SubTab.VEHICLES, step)
        val row = findVehicle(plate, step)
        if (row.text(Column.STATUS) == status) return
        if (!knowsLock(row)) blocked(step, UNKNOWN_BUTTON)
        assertEquals(true, fleet.lock(row)?.enabled, "Bước $step: thao tác khóa hồ sơ bấm được")
        fleet.pressLock(row)
        if (vehicle.waitUntil(DIALOG_WINDOW) { dialog.isOpen() }) {
            val actions = requireConfig(LOCK_CONFIRM).split('|').map(String::trim)
            if (actions.size != 2) blocked(step, "$LOCK_CONFIRM cần chữ nút khóa và chữ nút mở khóa")
            dialog.confirmAction(if (status == RegisteredVehiclesPage.DISABLED) actions.first() else actions.last())
        }
        assertTrue(vehicle.waitUntil { fleet.rows().singleOrNull { it.text(Column.PLATE) == plate }?.text(Column.STATUS) == status }, "Bước $step: hồ sơ xe về $status")
    }

    /** Ô thao tác không còn nút nào có thể nhầm với nút khóa. */
    protected fun knowsLock(row: RegisteredVehiclesPage.Vehicle): Boolean = fleet.lockNames(row).let { it.size <= 1 && "" !in it }

    // ── API ───────────────────────────────────────────────────────────────────

    protected fun <T> api(role: Role = Role.SYSTEM_ADMIN, call: VehicleApiClient.() -> T): T =
        VehicleApiClient(tokenOf(role)).use(call)

    protected fun whitelist(step: Int, role: Role = Role.SYSTEM_ADMIN): ApiResult = records.whitelist(step, role)

    protected fun disinfectionSeconds(gate: Gate, step: Int, role: Role = Role.SYSTEM_ADMIN): Int =
        VehicleGateSpec.disinfectionSeconds(assertOk(api(role) { disinfection(gate.areaId) }, step, "API thời gian khử trùng"))
            ?: blocked(step, "chưa nhận ra trường thời gian khử trùng trong response API")

    protected fun isolationSeconds(area: Gate, step: Int, role: Role = Role.SYSTEM_ADMIN): Int =
        secondsIn(assertOk(api(role) { send(isolationCall(area, step)) }, step, "API thời gian cách ly"))
            ?: blocked(step, "response không có trường số ${requireConfig(ISOLATION_FIELD)}")

    private fun isolationCall(area: Gate, step: Int): ApiCall = confirmedCall("SF_TCVEH_API_ISOLATION", step, mapOf("areaId" to area.areaId), "areaId")

    private fun secondsIn(isolation: ApiResult): Int? {
        val field = requireConfig(ISOLATION_FIELD)
        return ResponseSpec.integerField(isolation.json, field)?.let { if (field.contains("sec", ignoreCase = true)) it else it * 60 }
    }

    /** Số giây đang áp dụng của khối [kind] khi trả lại; null khi chưa đọc được. */
    private fun appliedSeconds(area: Gate, kind: Duration): Int? = when (kind) {
        Duration.DISINFECTION -> readForRestore { api { disinfection(area.areaId) } }?.let(VehicleGateSpec::disinfectionSeconds)
        Duration.ISOLATION -> readForRestore { api { send(isolationCall(area, 0)) } }?.let(::secondsIn)
    }

    /** Thời gian cách ly mặc định, tính bằng phút. */
    protected fun isolationDefault(): Int = requireConfig("SF_TCVEH_ISOLATION_DEFAULT_MINUTES").toIntOrNull()
        ?: blocked(1, "SF_TCVEH_ISOLATION_DEFAULT_MINUTES cần là số phút")

    /** Dòng đang áp dụng nằm ngoài ô nhập nên không lẫn với số vừa gõ. */
    protected fun isApplied(lines: List<String>, value: String): Boolean = lines.any { Regex("""(^|\D)${Regex.escape(value)}(\D|$)""").containsMatchIn(it) }

    protected fun waitApplied(kind: Duration, value: String, view: VehicleGatePage = gate): Boolean =
        view.waitUntil { isApplied(view.durationLines(kind), value) }

    /** Lưu 2 thời gian (phút) của [area] ở [view], rồi kiểm dòng đang áp dụng và số giây trên API. Giá trị đang đúng sẵn thì nút lưu mờ nên không bấm. */
    protected fun saveTimes(area: Gate, step: Int, disinfection: Int, isolation: Int, view: VehicleGatePage = gate) {
        if (disinfectionSeconds(area, step) != disinfection * 60) saveDuration(view, Duration.DISINFECTION, disinfection, "Bước $step")
        if (isolationSeconds(area, step) != isolation * 60) saveDuration(view, Duration.ISOLATION, isolation, "Bước $step")
        assertAll(
            { assertTrue(waitApplied(Duration.DISINFECTION, formatted(disinfection * 60), view), "Bước $step: dòng đang áp dụng ghi khử trùng $disinfection phút") },
            { assertTrue(waitApplied(Duration.ISOLATION, isolation.toString(), view), "Bước $step: dòng đang áp dụng ghi cách ly $isolation phút") },
        )
        assertEquals(listOf(disinfection * 60, isolation * 60), listOf(disinfectionSeconds(area, step), isolationSeconds(area, step)), "Bước $step: số giây khử trùng, cách ly trên API")
    }

    /** Số nhập ở ô thời gian là phút; giá trị đang áp dụng lẻ giây thì không trả lại được bằng ô này. */
    protected fun wholeMinutes(seconds: Int, step: Int): Int =
        if (seconds % 60 == 0) seconds / 60 else blocked(step, "khu vực đang đặt $seconds giây, không phải số phút chẵn")

    protected fun pipeline(camera: String, step: Int, role: Role = Role.SYSTEM_ADMIN): PipelineState =
        VehicleGateSpec.pipelineState(assertOk(api(role) { cameraState(camera) }, step, "API trạng thái camera"))
            ?: blocked(step, "chưa nhận ra trạng thái trong response camera-state")

    /** Mọi camera của [gate] đã dừng; trạng thái lạ thì chưa coi là đã dừng, null khi có camera chưa đọc được. */
    private fun stopped(gate: Gate): Boolean? {
        val states = gate.codes.map { code -> readForRestore { api { cameraState(code) } }?.let { VehicleGateSpec.pipelineState(it) == PipelineState.STOPPED } }
        return if (false in states) false else if (null in states) null else true
    }

    protected fun isRunning(camera: String, step: Int): Boolean = pipeline(camera, step) == PipelineState.RUNNING

    // ── Fixture ───────────────────────────────────────────────────────────────

    /** Đọc cấu hình của [set] rồi xác nhận qua API: đủ camera, Online, đúng tình trạng vẽ vùng và pipeline. */
    protected fun gateOf(set: GateSet, running: Boolean? = false): Gate {
        val zone = requireConfig("${set.prefix}_ZONE")
        val areaId = requireConfig("${set.prefix}_AREA_ID")
        val codes = requireConfig(set.camerasKey).split('|').map(String::trim)
        if (codes.size != set.drawn.size) blocked(1, "${set.camerasKey} cần đúng ${set.drawn.size} mã camera")
        val found = CameraListSpec.cameras(assertOk(api { areaCameras(zone) }, 1, "API camera của khu vực")).associateBy { it.identity }
        if (found.keys != codes.toSet()) blocked(1, "camera của khu vực trên API khác ${set.camerasKey}")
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

    /** Xe đã đăng ký có biển số khai ở [key]. Thông báo chỉ nêu tên khóa, không nêu biển số. */
    protected fun requireVehicle(key: String): VehicleWhitelistSpec.Vehicle =
        VehicleWhitelistSpec.find(whitelist(1), requireConfig(key)) ?: blocked(1, "cần xe ở $key đã đăng ký")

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

    /** Ba tên cột thêm của nhật ký; null khi dev chưa cung cấp. */
    protected fun extraColumns(step: Int): List<String>? =
        devTexts("SF_TCVEH_EN_LOG_EXTRA", step, "tên cột kết quả xịt rửa, kết quả cách ly, thời gian cách ly", 3)

    /** Đúng [size] giá trị của [key]; thiếu hoặc sai số lượng thì ghi blocker và trả null, các phần khác vẫn kiểm tiếp. */
    protected fun devTexts(key: String, step: Int, what: String, size: Int): List<String>? {
        val texts = devTexts(key, step, what) ?: return null
        if (texts.size == size) return texts
        block("Bước $step cần $key đủ $size giá trị theo thứ tự ghi ở .env.example ($what)")
        return null
    }

    protected fun formatted(seconds: Int): String = "${seconds / 60}m %02ds".format(seconds % 60)

    // ── Trả lại môi trường ────────────────────────────────────────────────────

    /**
     * Theo dõi ít nhất [STABLE_WINDOW] ms rồi mới kết luận đã về giá trị cũ, vì lệnh còn đang xử lý thì API vẫn trả giá trị cũ.
     * [restored] trả null khi chưa đọc được; cần ít nhất một lần đọc đúng và không lần nào lệch.
     */
    protected fun stays(restored: () -> Boolean?, windowMs: Long = STABLE_WINDOW): Boolean {
        var confirmed = false
        val changed = vehicle.waitUntil(windowMs.coerceAtLeast(STABLE_WINDOW)) {
            val state = restored()
            if (state == true) confirmed = true
            state == false
        }
        return confirmed && !changed
    }

    /** Chờ tới khi [restored] đúng rồi theo dõi thêm bằng [stays]. */
    protected fun returned(restored: () -> Boolean?): Boolean = vehicle.waitUntil { restored() == true } && stays(restored)

    /** Mở lại trang bằng System Admin để thao tác trả lại không phụ thuộc bước test dừng hay tài khoản đang đăng nhập. */
    protected fun reopenModule() {
        vehicle.setViewport(1440, 900)
        vehicle.navigate(VehicleAccessPage.PATH)
        val signedOut = !vehicle.waitForTitle(VehicleAccessPage.TITLE_EN, OPEN_LIMIT)
        if (signedOut || sessionRole != Role.SYSTEM_ADMIN) {
            if (!signedOut) navBar.logout()
            loginAs()
            sessionRole = Role.SYSTEM_ADMIN
            vehicle.navigate(VehicleAccessPage.PATH)
            assertTrue(vehicle.waitForTitle(VehicleAccessPage.TITLE_EN, OPEN_LIMIT), "Trả lại: mở lại Vehicle Access Control")
        }
    }

    private fun reopenGate(gate: Gate) {
        reopenModule()
        assertTrue(this.gate.waitForPanel(Panel.SETUP, OPEN_LIMIT), "Trả lại: mở lại khối thiết lập")
        assertTrue(showZone(gate), "Trả lại: danh sách camera của khu vực")
    }

    protected fun keepDisinfection(gate: Gate, original: Int) =
        keepDuration(gate, Duration.DISINFECTION, original, DEFAULT_DISINFECTION)

    /** Trả thời gian của khối [kind] về [original] phút trên giao diện rồi xác nhận bằng API. Chưa đọc được API thì vẫn trả. */
    protected fun keepDuration(area: Gate, kind: Duration, original: Int, default: Int) = onTeardown("${kind.name} của ${area.zone} về $original phút") {
        fun restored(): Boolean? = appliedSeconds(area, kind)?.let { it == original * 60 }
        if (stays(::restored)) return@onTeardown
        reopenGate(area)
        assertTrue(vehicle.waitUntil { gate.hasDurationValue(kind) }, "Trả lại: ô ${kind.name} có giá trị")
        // Trang vừa mở đang ghi đúng giá trị cũ thì nút lưu mờ, không bấm được.
        val kept = restored() ?: (gate.duration(kind)?.value == original.toString())
        if (!kept && original == default) {
            assertTrue(vehicle.waitUntil { gate.canUseDefault(kind) }, "Trả lại: nút mặc định của ${kind.name} bấm được")
            gate.pressDefaultDuration(kind)
        } else if (!kept) {
            saveDuration(gate, kind, original, "Trả lại")
        }
        assertTrue(returned(::restored), "Trả lại: ${kind.name} của ${area.zone} chưa về $original phút")
    }

    /** Nhập [minutes] rồi bấm lưu ở khối [kind] của [view]. */
    protected fun saveDuration(view: VehicleGatePage, kind: Duration, minutes: Int, step: String) {
        view.typeDuration(kind, minutes.toString())
        assertTrue(view.waitUntil { view.canSaveDuration(kind) }, "$step: nút lưu của ${kind.name} bấm được")
        view.pressSaveDuration(kind)
    }

    /**
     * Tắt pipeline do test bật. Chỉ gọi sau khi [gateOf] xác nhận khu vực chưa chạy.
     * Pipeline đang khởi động vẫn trả "chưa chạy", nên theo dõi tới hết thời gian khởi động của lệnh bật cuối.
     * Trạng thái lạ cũng phải bấm tắt, rồi mới báo lỗi nếu API vẫn chưa ghi đã dừng.
     */
    protected fun keepStopped(gate: Gate) = onTeardown("pipeline của khu vực dừng") {
        fun done() = stopped(gate)
        if (!stays(::done, startRemaining())) {
            reopenGate(gate)
            assertTrue(vehicle.waitUntil(startLimit()) { done() == true || this.gate.canStop() }, "Trả lại: nút tắt pipeline bấm được")
            if (done() != true) this.gate.pressStopZone()
            assertTrue(vehicle.waitUntil(startLimit()) { done() == true }, "Trả lại: pipeline dừng")
            assertTrue(stays(::done, startRemaining()), "Trả lại: pipeline tự chạy lại sau khi tắt hoặc chưa đọc được trạng thái")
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
            fun restored(): Boolean? = readForRestore { api { zones(camera) } }?.let(VehicleGateSpec::zones)?.let { it == zones }
            if (!stays(::restored)) {
                val text = EnvConfig.optional(SAVE_ZONES)
                assertNotNull(text, "Trả lại: vùng của $camera đã đổi hoặc chưa đọc được, thiếu $SAVE_ZONES để trả về")
                val call = ApiCall.parse(text)?.with(mapOf("cameraId" to camera, "zones" to original))
                assertNotNull(call, "Trả lại: $SAVE_ZONES sai dạng")
                val saved = api { send(call) }
                assertTrue(saved.isSuccess, "Trả lại: lưu vùng của $camera trả ${saved.status}")
                assertTrue(returned(::restored), "Trả lại: vùng của $camera chưa về ban đầu")
            }
        }
    }

    protected companion object {
        /** Khóa chứa biển số các xe đã đăng ký: xe tải đi qua cổng, xe máy, xe để tìm và sửa hồ sơ, xe hết hạn. */
        const val FLOW_PLATE = "SF_TCVEH_FLOW_PLATE"
        const val MOTORBIKE_PLATE = "SF_TCVEH_MOTORBIKE_PLATE"
        const val FLEET_PLATE = "SF_TCVEH_FLEET_PLATE"
        const val EXPIRED_PLATE = "SF_TCVEH_EXPIRED_PLATE"

        /** Khóa chứa tên tài xế ghi ở hồ sơ xe test. */
        const val DRIVER = "SF_TCVEH_DRIVER"

        /** Giá trị PLATE của lượt không đọc được biển số. */
        const val UNREAD_PLATE = "Unknown"

        /** Phút, theo ô nhập ở Vehicle Gate Setup. */
        const val DEFAULT_DISINFECTION = 3
        const val LOG_LIMIT = 200
        const val SAVE_ZONES = "SF_TCVEH_API_SAVE_ZONES"

        /** Cột DISINFECTION khi lượt không phun (gạch ngắn, khác [DASH]). */
        const val NO_SPRAY = "–"
        const val VENDOR = VehicleFixtures.VENDOR
        val INVALID_NUMBERS = listOf("0", "-5", "12.5", "abc", "@#", "")
        val AMBER_TAG = listOf("#FEF3C6", "#973C00", "#FEE685")
        const val FADED = 0.6
        private const val ISOLATION_FIELD = "SF_TCVEH_ISOLATION_FIELD"
        private const val STABLE_WINDOW = 3_000L
        const val UNKNOWN_BUTTON = "ô thao tác có nút không phân biệt được là khóa hay xóa nên không bấm"
        private const val LOCK_CONFIRM = "SF_TCVEH_EN_LOCK_CONFIRM"
        private const val DIALOG_WINDOW = 1_000L
    }
}
