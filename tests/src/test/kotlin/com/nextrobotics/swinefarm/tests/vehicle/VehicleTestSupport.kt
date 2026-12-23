package com.nextrobotics.swinefarm.tests.vehicle

import com.nextrobotics.swinefarm.api.client.ApiCall
import com.nextrobotics.swinefarm.api.client.UserApiClient
import com.nextrobotics.swinefarm.api.client.VehicleApiClient
import com.nextrobotics.swinefarm.api.spec.CameraListSpec
import com.nextrobotics.swinefarm.api.spec.PermissionGroupSpec
import com.nextrobotics.swinefarm.api.spec.VehicleGateSpec
import com.nextrobotics.swinefarm.api.spec.VehicleGateSpec.PipelineState
import com.nextrobotics.swinefarm.api.spec.VehicleLogSpec
import com.nextrobotics.swinefarm.api.spec.VehicleWhitelistSpec
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.core.utils.TimeText
import com.nextrobotics.swinefarm.pages.common.ConfirmDialogPage
import com.nextrobotics.swinefarm.pages.common.NavBarPage
import com.nextrobotics.swinefarm.pages.vehicle.Paint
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
import com.nextrobotics.swinefarm.tests.support.BlockerTest
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assumptions.abort
import org.junit.jupiter.api.assertNotNull
import org.junit.jupiter.api.function.Executable
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit

/** Mở trang, kiểm fixture qua API và trả lại cấu hình cho các test Vehicle Access Control. */
abstract class VehicleTestSupport : BlockerTest() {
    protected val vehicle = VehicleAccessPage()
    protected val gate = VehicleGatePage()
    protected val zoneDialog = VehicleZoneDialog()
    protected val accessLog = VehicleLogPage()
    protected val registration = VehicleRegistrationPage()
    protected val batch = VehicleBatchPage()
    protected val fleet = RegisteredVehiclesPage()
    protected val dialog = ConfirmDialogPage()

    @TempDir
    protected lateinit var files: Path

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

    private class Restore(val name: String, val action: () -> Unit)

    /** Tài khoản đang đăng nhập ở phiên chính. */
    protected var sessionRole = Role.SYSTEM_ADMIN

    private val restores = ArrayDeque<Restore>()

    /** Lúc mọi lệnh bật đã gửi phải có kết quả, theo System.nanoTime; null khi test chưa gửi lệnh bật. */
    private var startSettled: Long? = null

    protected fun blocked(step: Int, reason: String): Nothing = abort("Blocked: Bước $step $reason")

    // ── Mở trang ──────────────────────────────────────────────────────────────

    protected fun openModule(role: Role = Role.SYSTEM_ADMIN, step: Int = 1) {
        loginAs(role)
        sessionRole = role
        vehicle.setViewport(1440, 900)
        val start = System.nanoTime()
        fun remainingMs() = (OPEN_LIMIT - TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start)).coerceAtLeast(1)
        navBar.clickMenu(VehicleAccessPage.TITLE_EN, settleMs = 1, timeoutMs = remainingMs())
        assertTrue(vehicle.waitForPath(VehicleAccessPage.PATH, remainingMs()), "Bước $step: URL ${VehicleAccessPage.PATH} trong 10 giây")
        assertTrue(vehicle.waitForTitle(VehicleAccessPage.TITLE_EN, remainingMs()), "Bước $step: tiêu đề trang trong 10 giây")
    }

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

    /** Ngày của API (yyyy-MM-dd, dd/MM/yyyy hoặc mốc thời gian) có phải ngày [expected] giờ Việt Nam. */
    protected fun isDate(text: String?, expected: LocalDate): Boolean = text != null &&
        (text == expected.toString() || text == displayDate(expected) || TimeText.parseInstant(text)?.atZone(TimeText.VN_ZONE)?.toLocalDate() == expected)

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

    protected fun assertOk(result: ApiResult, step: Int, what: String): ApiResult =
        result.also { assertEquals(200, it.status, "Bước $step: $what trả 200") }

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

    /** Request do dev cung cấp trong [key]; chưa có thì ghi blocker và trả null. */
    protected fun devCall(key: String, step: Int, values: Map<String, String> = emptyMap()): ApiCall? {
        val text = EnvConfig.optional(key)
        if (text == null) {
            block("Bước $step cần dev cung cấp request $key")
            return null
        }
        return (ApiCall.parse(text) ?: blocked(step, "$key sai dạng \"METHOD /api/path [body]\"")).with(values)
    }

    /** Kỳ vọng 403 và response không phải tệp. */
    protected fun assertForbidden(call: ApiCall, step: Int, what: String, role: Role = Role.OPERATOR) {
        val result = api(role) { send(call) }
        assertEquals(403, result.status, "Bước $step: $what trả 403")
        assertTrue(result.body.isBlank() || result.json != null, "Bước $step: $what không trả nội dung tệp")
    }

    /** Request ghi dữ liệu phát sinh khi chạy [action] và trong 1 giây sau đó. */
    protected fun writesDuring(action: () -> Unit): List<String> {
        clearNetwork()
        action()
        fun writes() = startedRequests().filter { it.path.startsWith("/api/") && it.method != "GET" }.map { "${it.method} ${it.path}" }
        vehicle.waitUntil(WRITE_WINDOW) { writes().isNotEmpty() }
        return writes()
    }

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

    /** Quyền Operator phải ở giá trị mặc định; test không tự đổi quyền nhóm. */
    protected fun requireDefaultOperator() {
        credentialsOf(Role.OPERATOR)
        val groups = PermissionGroupSpec.groups(UserApiClient(tokenOf()).use { it.permissionGroups() })
        val operator = groups?.firstOrNull { it.name == "Operator" }?.permissions ?: blocked(1, "không đọc được quyền nhóm Operator")
        if (OPERATOR_DEFAULTS.any { (index, value) -> operator[index] != value }) blocked(1, "quyền nhóm Operator khác mặc định")
    }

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

    // ── Chữ do dev cung cấp ───────────────────────────────────────────────────

    /** Mọi chữ trong biến [key] hiện trên trang. */
    protected fun assertDevShown(key: String, step: Int, what: String) =
        assertEquals(emptyList<String>(), devMissing(key, step, what), "Bước $step: $what còn thiếu trên trang")

    /** Chờ rồi trả các chữ của [key] chưa từng hiện; thông báo có thể tự tắt nên chỉ cần thấy một lần. */
    protected fun devMissing(key: String, step: Int, what: String): List<String> {
        val waiting = devTexts(key, step, what).orEmpty().toMutableList()
        vehicle.waitUntil { waiting.removeAll(vehicle::shows); waiting.isEmpty() }
        return waiting
    }

    protected fun devTexts(key: String, step: Int, what: String): List<String>? {
        val texts = EnvConfig.optional(key)?.split('|')?.map(String::trim)
        if (texts == null) block("Bước $step cần dev xác nhận $key ($what)")
        return texts
    }

    protected fun assertPaint(expected: List<String>, actual: Paint?, what: String) {
        assertNotNull(actual, "$what: không thấy nhãn")
        assertAll(
            listOf("nền" to actual.background, "chữ" to actual.color, "viền" to actual.border).zip(expected)
                .map { (part, hex) -> Executable { assertColor(hex, part.second, "$what, ${part.first}") } },
        )
    }

    protected fun formatted(seconds: Int): String = "${seconds / 60}m %02ds".format(seconds % 60)

    protected fun displayDate(date: LocalDate): String = DATE.format(date)

    protected val today: LocalDate get() = LocalDate.now(TimeText.VN_ZONE)

    // ── Trả lại môi trường ────────────────────────────────────────────────────

    /** Đăng ký việc trả lại trước khi test đổi dữ liệu; chạy ngược thứ tự kể cả khi test lỗi. */
    protected fun onTeardown(name: String, action: () -> Unit) = restores.addFirst(Restore(name, action))

    @AfterEach
    fun restoreEnvironment() {
        val steps = restores.map { Executable { log.info("Trả lại: {}", it.name); it.action() } }
        restores.clear()
        assertAll("Trả lại môi trường", steps)
    }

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

    /** Mọi thao tác có thể bật pipeline phải đi qua đây để [keepStopped] biết phải theo dõi tới khi nào. */
    protected fun <T> issueStart(action: () -> T): T {
        val limit = startLimit()
        try {
            return action()
        } finally {
            startSettled = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(limit)
        }
    }

    /** Mili giây còn phải theo dõi sau lệnh bật cuối, tối thiểu 1 vì 0 là chờ không giới hạn. */
    private fun startRemaining(): Long =
        startSettled?.let { TimeUnit.NANOSECONDS.toMillis(it - System.nanoTime()) }?.coerceAtLeast(1) ?: 1

    /** Thời gian khởi động pipeline tối đa do dev cung cấp, tính bằng mili giây. */
    protected fun startLimit(): Long = requireConfig("SF_TCVEH_START_SECONDS").toLongOrNull()?.times(1_000)
        ?: blocked(1, "SF_TCVEH_START_SECONDS cần là số giây")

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
        const val DOWNLOAD_LIMIT = 30_000L
        const val NO_DOWNLOAD_WINDOW = 3_000L
        const val SAVE_ZONES = "SF_TCVEH_API_SAVE_ZONES"
        const val BLUE = NavBarPage.ACTIVE_BG
        const val GRAY_TEXT = "#6A7282"
        const val WHITE = "#FFFFFF"
        const val DASH = "—"

        /** Cột DISINFECTION khi lượt không phun (gạch ngắn, khác [DASH]). */
        const val NO_SPRAY = "–"
        const val VENDOR = "An Phát"
        const val DRIVER = "Nguyễn Văn Trường"
        val FAR_DATE: LocalDate = LocalDate.of(2027, 12, 31)
        private const val PLATE_NUMBERS = 10_000
        val INVALID_NUMBERS = listOf("0", "-5", "12.5", "abc", "@#", "")
        val GREEN_TAG = listOf("#DCFCE7", "#016630", "#B9F8CF")
        val RED_TAG = listOf("#FFE2E2", "#9F0712", "#FFC9C9")
        val GRAY_TAG = listOf("#F3F4F6", "#1E2939", "#E5E7EB")
        val AMBER_TAG = listOf("#FEF3C6", "#973C00", "#FEE685")
        val ORANGE_TAG = listOf("#FFEDD4", "#9F2D00", "#FFD6A7")
        val DATE_TEXT = Regex("""\d{2}/\d{2}/\d{4}""")
        val CLOCK_TEXT = Regex("""\d{2}:\d{2}:\d{2}""")
        val UPDATED_TIME = Regex("""\d{2}/\d{2}/\d{4} \d{2}:\d{2}:\d{2}""")
        const val FADED = 0.6
        private const val WRITE_WINDOW = 1_000L
        private const val STOP_STABLE = 3_000L
        private val DATE = DateTimeFormatter.ofPattern("dd/MM/uuuu")

        /** Vị trí quyền trong `PermissionGroupSpec` → giá trị mặc định của Operator. */
        private val OPERATOR_DEFAULTS = mapOf(0 to "false", 1 to "false", 3 to "false", 4 to "true")
    }
}
