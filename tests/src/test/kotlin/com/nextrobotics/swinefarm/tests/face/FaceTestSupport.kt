package com.nextrobotics.swinefarm.tests.face

import com.google.gson.JsonObject
import com.nextrobotics.swinefarm.api.client.FaceApiClient
import com.nextrobotics.swinefarm.api.spec.CameraListSpec
import com.nextrobotics.swinefarm.api.spec.FaceSpec
import com.nextrobotics.swinefarm.api.spec.FaceSpec.LogField
import com.nextrobotics.swinefarm.api.spec.FaceSpec.ProfileField
import com.nextrobotics.swinefarm.api.spec.FaceSpec.Record
import com.nextrobotics.swinefarm.api.spec.ResponseSpec
import com.nextrobotics.swinefarm.api.spec.VehicleGateSpec
import com.nextrobotics.swinefarm.api.spec.VehicleGateSpec.PipelineState
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.core.utils.TimeText
import com.nextrobotics.swinefarm.pages.common.AccessLogPage.Row
import com.nextrobotics.swinefarm.pages.common.NavBarPage
import com.nextrobotics.swinefarm.pages.common.PanelPage
import com.nextrobotics.swinefarm.pages.face.FaceAccessPage
import com.nextrobotics.swinefarm.pages.face.FaceAccessPage.Box
import com.nextrobotics.swinefarm.pages.face.FaceAccessPage.Tab
import com.nextrobotics.swinefarm.pages.face.FaceLogPage
import com.nextrobotics.swinefarm.pages.face.FaceVerificationPage
import com.nextrobotics.swinefarm.pages.face.FaceVerificationPage.Button
import com.nextrobotics.swinefarm.pages.face.FaceVerificationPage.Select
import com.nextrobotics.swinefarm.tests.support.AccessTestSupport
import com.nextrobotics.swinefarm.tests.support.near
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assertions.fail
import org.junit.jupiter.api.assertNotNull
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * Mở trang, đọc fixture qua API và trả lại pipeline cho các test FaceID Access Control.
 * Trang có ảnh mặt, tên người nên không lưu ảnh, video, trace; thông báo lỗi không in dữ liệu của người thật.
 */
abstract class FaceTestSupport : AccessTestSupport() {
    override val captureSessionArtifacts = false
    override val startSecondsKey = "SF_TCFACE_START_SECONDS"
    override val checkpointKey = "SF_TCFACE_CHECKPOINT_DIR"

    protected val face = FaceAccessPage()
    protected val verification = FaceVerificationPage()
    protected val accessLog = FaceLogPage()

    /** <mã chạy> của Testcases: thời điểm bắt đầu TC, khác nhau giữa các TC của một lượt chạy. */
    protected val code: String = LocalDateTime.now(TimeText.VN_ZONE).format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))

    protected class FaceCamera(val code: String, name: String, val zone: String) {
        /** Chữ của camera trong dropdown. */
        val option = "$name ($code)"
    }

    override fun shows(text: String): Boolean = face.shows(text)

    // ── Mở trang ──────────────────────────────────────────────────────────────

    protected fun openModule(role: Role = Role.SYSTEM_ADMIN, step: Int = 1) =
        openModule(face, FaceAccessPage.PATH, NavBarPage.FACEID_MENU_EN, role, step)

    protected fun boxes(step: Int): Map<Box, Int?> {
        assertTrue(face.waitForBoxes(OPEN_LIMIT), "Bước $step: 6 box có số")
        return face.boxValues()
    }

    protected fun chooseCamera(camera: FaceCamera, step: Int = 1) {
        assertTrue(verification.waitForSetup(OPEN_LIMIT), "Bước $step: khối thiết lập hiện")
        assertTrue(showCamera(camera), "Bước $step: chọn được khu vực và camera của fixture")
    }

    /** Web tự mở lại lựa chọn cũ và khóa dropdown khi pipeline đang chạy, nên chỉ chọn khi chưa đúng. */
    private fun showCamera(camera: FaceCamera): Boolean {
        fun shown() = verification.selected(Select.ZONE) == camera.zone && verification.selected(Select.CAMERA) == camera.option
        if (isRunning(camera, 0) && face.waitUntil(OPEN_LIMIT, ::shown)) return true
        if (verification.selected(Select.ZONE) != camera.zone) {
            if (!face.waitUntil { verification.canChange(Select.ZONE) && camera.zone in verification.options(Select.ZONE) }) return false
            verification.choose(Select.ZONE, camera.zone)
        }
        if (!face.waitUntil { camera.option in verification.options(Select.CAMERA) }) return false
        verification.choose(Select.CAMERA, camera.option)
        return face.waitUntil(condition = ::shown)
    }

    protected fun openLog(step: Int = 1, page: FaceLogPage = accessLog, module: FaceAccessPage = face) {
        module.openTab(Tab.LOG)
        assertTrue(page.waitForTable(OPEN_LIMIT), "Bước $step: tab Access Log hiện bảng")
        assertTrue(page.waitForRows(OPEN_LIMIT), "Bước $step: bảng hiện các lượt")
    }

    // ── Access Log ────────────────────────────────────────────────────────────

    /** Các dòng mới nhất của [camera] ở trang đang hiện. */
    protected fun logRows(camera: FaceCamera, limit: Int = Int.MAX_VALUE, page: FaceLogPage = accessLog): List<Row> =
        page.rows().filter { it.text(FaceLogPage.CAMERA) == camera.code }.take(limit)

    /** Cột mã người dùng: chữ do dev chốt nên nhận theo cột duy nhất ngoài các cột đã có tên; null khi không có đúng một cột như vậy. */
    protected fun userColumn(): String? = accessLog.headers().filterNot { it in FaceLogPage.COLUMNS }.singleOrNull()

    /** Tên, giờ, kết quả của lượt; cùng dạng với danh sách nhận dạng gần đây. Lượt không gắn hồ sơ có tên là chuỗi rỗng. */
    protected fun passKey(name: String, clock: String, result: String): List<String> = listOf(if (isNobody(name)) "" else name, clock, result)

    protected fun passKey(row: Row): List<String> =
        passKey(row.text(FaceLogPage.PERSON), FaceLogPage.clock(row), row.text(FaceLogPage.STATUS))

    /** Dòng thỏa [matches], bảng dừng ở trang có dòng đó. null khi đã đọc đủ mà không có, chưa đọc đủ thì Blocked. */
    protected fun findLogRow(step: Int, what: String, passed: (Row) -> Boolean = { false }, matches: (Row) -> Boolean): Row? {
        val reading = logWalk().find(passed, matches)
        if (!reading.complete) blocked(step, "mới đọc được ${reading.before}/${reading.total ?: "?"} dòng nhật ký, chưa đủ để kết luận không có $what")
        return reading.match
    }

    internal fun logWalk() = FaceLogWalk(accessLog, ::settleLog)

    /** Chạy [action] rồi chờ bảng nhật ký tải xong. */
    protected fun settleLog(action: () -> Unit) = settle({ accessLog.count() to accessLog.rows().map(Row::cells) }, action)

    protected fun settle(snapshot: () -> Any?, action: () -> Unit) = settle(face, "/api/faceid/", snapshot, action)

    // ── API ───────────────────────────────────────────────────────────────────

    protected fun <T> api(role: Role = Role.SYSTEM_ADMIN, call: FaceApiClient.() -> T): T = FaceApiClient(tokenOf(role)).use(call)

    protected fun rowsOf(result: ApiResult, step: Int, what: String): List<JsonObject> =
        FaceSpec.rows(assertOk(result, step, what)) ?: blocked(step, "chưa nhận ra danh sách trong response $what")

    /** Mọi camera đã gán FaceID; response thiếu camera so với tổng thì Blocked. */
    protected fun faceCameras(step: Int): List<CameraListSpec.Camera> {
        val result = api { cameras() }
        val count = rowsOf(result, step, "API camera FaceID").size
        val total = ResponseSpec.total(result.json)
        if (total?.let { it != count } ?: (count >= FaceApiClient.CAMERA_PAGE)) blocked(step, "API camera FaceID chưa trả đủ camera trong một trang")
        return CameraListSpec.cameras(result)
    }

    /** Đọc hết các trang hồ sơ, mọi trạng thái. */
    protected fun profileRows(step: Int, role: Role = Role.SYSTEM_ADMIN): List<JsonObject> {
        val all = mutableListOf<JsonObject>()
        while (true) {
            val result = api(role) { profiles(all.size) }
            val rows = rowsOf(result, step, "API hồ sơ")
            if (rows.any { it in all }) blocked(step, "API hồ sơ trả lại dòng đã đọc, chưa phân trang theo offset")
            all += rows
            val total = ResponseSpec.total(result.json)
            val finished = rows.isEmpty() || if (total != null) all.size >= total else rows.size < FaceApiClient.PROFILE_PAGE
            if (!finished) continue
            if (total != null && all.size != total) blocked(step, "API hồ sơ trả ${all.size} dòng, trường tổng ghi $total")
            return all
        }
    }

    /** Tên trường nhật ký theo thứ tự [LogField]; null và ghi blocker khi dev chưa cung cấp. */
    protected fun logNames(step: Int): Map<LogField, String>? = fieldNames("SF_TCFACE_LOG_FIELDS", LogField.entries, step, "tên trường của lượt trong API nhật ký")

    protected fun profileNames(step: Int): Map<ProfileField, String>? =
        fieldNames("SF_TCFACE_PROFILE_FIELDS", ProfileField.entries, step, "tên trường của hồ sơ trong API hồ sơ")

    private fun <F : Enum<F>> fieldNames(key: String, fields: List<F>, step: Int, what: String): Map<F, String>? {
        val names = devTexts(key, step, what) ?: return null
        if (names.size != fields.size || names.any(String::isEmpty)) blocked(step, "$key cần ${fields.size} tên trường theo thứ tự $fields")
        return fields.zip(names).toMap()
    }

    /** Các lượt của [result]; mã trả về và danh sách luôn được kiểm, null khi chưa có tên trường. */
    protected fun logEntries(result: ApiResult, step: Int): List<Record<LogField>>? {
        val rows = rowsOf(result, step, "API nhật ký")
        val names = logNames(step) ?: return null
        val entries = rows.map { Record(it, names) }
        if (entries.any { it.time(LogField.TIME) == null }) blocked(step, "không đọc được thời điểm lượt theo SF_TCFACE_LOG_FIELDS")
        return entries
    }

    /** Tên người của lượt trên API; rỗng khi lượt không gắn hồ sơ. */
    protected fun personOf(entry: Record<LogField>): String = entry.text(LogField.PERSON)?.takeUnless(::isNobody).orEmpty()

    /** [text] ghi thời điểm dd/mm/yyyy hh:mm:ss nằm giữa [since] và hiện tại, cho lệch đồng hồ máy chủ 1 phút. */
    protected fun assertJustNow(text: String, since: Instant, step: Int, what: String) {
        assertTrue(text.matches(UPDATED_TIME), "Bước $step: $what dạng dd/mm/yyyy hh:mm:ss")
        val time = LocalDateTime.parse(text, DAY_TIME).atZone(TimeText.VN_ZONE).toInstant()
        assertTrue(time >= since.minusSeconds(CLOCK_SKEW) && time <= Instant.now().plusSeconds(CLOCK_SKEW), "Bước $step: $what là lúc vừa lưu, đang là $text")
    }

    protected fun isStatus(actual: String?, expected: String): Boolean = actual.equals(expected, ignoreCase = true)

    /** So dữ liệu có thể là tên, số điện thoại hoặc đường dẫn ảnh của người thật: khi lệch không in giá trị. */
    protected fun assertSame(expected: Any?, actual: Any?, what: String) = assertSameUnprinted(expected, actual, what)

    /** Chỗ ghi người của lượt không gắn hồ sơ: để trống, "—", hoặc chữ dev cung cấp thay cho "$UNKNOWN_FACE". */
    protected fun isNobody(name: String): Boolean = name.isEmpty() || name == DASH || name == (EnvConfig.optional(NOBODY_KEY) ?: UNKNOWN_FACE)

    /** Lượt của người lạ hoặc lượt Unknown không ghi tên hồ sơ nào. Chữ lạ chỉ được chờ dev xác nhận khi nó không trùng tên hồ sơ. */
    protected fun assertNobody(name: String, step: Int, place: String) {
        if (isNobody(name)) return
        if (EnvConfig.optional(NOBODY_KEY) == null) {
            val names = profileNames(step) ?: return
            val inUse = profileRows(step).any { Record(it, names).text(ProfileField.FULL_NAME) == name }
            if (!inUse) return block("Bước $step cần dev xác nhận $NOBODY_KEY (chữ hiện ở $place thay cho $UNKNOWN_FACE)")
        }
        fail<Unit>("Bước $step: $place không ghi tên hồ sơ nào (không in dữ liệu)")
    }

    /** Ngày của API: yyyy-MM-dd, dd/MM/yyyy hoặc mốc thời gian; null khi trống hoặc sai dạng. */
    protected fun dateOf(text: String?): LocalDate? = text?.let { value ->
        runCatching { LocalDate.parse(value) }.getOrNull()
            ?: runCatching { LocalDate.parse(value, DAY) }.getOrNull()
            ?: TimeText.parseInstant(value)?.atZone(TimeText.VN_ZONE)?.toLocalDate()
    }

    /** Hồ sơ tên [name] có đúng một và thỏa [usable]; chưa có tên trường thì để kết quả nhận diện tự chứng minh. */
    protected fun requireProfile(name: String, what: String, usable: (Record<ProfileField>) -> Boolean) {
        val names = profileNames(1) ?: return
        val found = profileRows(1).map { Record(it, names) }.filter { it.text(ProfileField.FULL_NAME) == name }
        if (found.size != 1 || !usable(found.single())) blocked(1, "cần đúng một hồ sơ $what của người test đã khai báo")
    }

    /** Hồ sơ đang dùng được ở cổng: Active và chưa qua Access Valid To. */
    protected fun requireActiveProfile(name: String) = requireProfile(name, "Active còn hiệu lực") {
        isStatus(it.text(ProfileField.STATUS), "Active") && dateOf(it.text(ProfileField.VALID_TO))?.isBefore(today) != true
    }

    /** Các chip hướng dẫn đủ chữ, đúng thứ tự trên trang, có dấu "›" ở giữa. */
    protected fun assertChips(page: PanelPage, texts: List<String>, step: Int) {
        val boxes = page.chipBoxes(texts)
        assertAll(
            { assertEquals(texts, page.chips(texts).map { it.text }, "Bước $step: ${texts.size} chip") },
            { assertTrue(boxes.filterNotNull().zipWithNext().all { (a, b) -> b.y > a.y + a.height / 2 || near(b.y, a.y, a.height / 2) && b.x > a.x }, "Bước $step: chip đúng thứ tự") },
            { assertEquals(texts.size - 1, page.chipSeparators(texts), "Bước $step: dấu › giữa các chip") },
        )
    }

    /** Nút [button] hiện nhưng mờ, không bấm được. */
    protected fun assertNotUsable(button: Button, step: Int) {
        val state = verification.button(button)
        assertNotNull(state, "Bước $step: nút ${button.name} hiện")
        assertTrue(!state.enabled && state.dimmed, "Bước $step: nút ${button.name} mờ, không bấm được")
    }

    // ── Camera, pipeline ──────────────────────────────────────────────────────

    /** Camera fixture trong [key]: đã gán FaceID, Online; [running] null thì không xét trạng thái pipeline. */
    protected fun faceCamera(running: Boolean? = false, key: String = CAMERA_KEY): FaceCamera {
        val code = requireConfig(key)
        val found = faceCameras(1).singleOrNull { it.identity == code } ?: blocked(1, "camera của $key cần được gán FaceID")
        if (!isOnline(found)) blocked(1, "camera của $key chưa Online")
        val camera = FaceCamera(code, found.name ?: blocked(1, "API không trả tên camera"), found.zone ?: blocked(1, "API không trả khu vực camera"))
        if (running != null && isRunning(camera, 1) != running) {
            blocked(1, "pipeline FaceID của $key cần ở trạng thái ${if (running) "đang chạy" else "chưa chạy"}")
        }
        return camera
    }

    protected fun isOnline(camera: CameraListSpec.Camera): Boolean = camera.status.equals("online", ignoreCase = true)

    protected fun pipeline(camera: FaceCamera, step: Int, role: Role = Role.SYSTEM_ADMIN): PipelineState =
        VehicleGateSpec.pipelineState(assertOk(api(role) { cameraState(camera.code) }, step, "API camera-state"))
            ?: blocked(step, "chưa nhận ra trạng thái trong response camera-state")

    protected fun isRunning(camera: FaceCamera, step: Int): Boolean = pipeline(camera, step) == PipelineState.RUNNING

    /** Chỉ bật, tắt pipeline trên camera QA dành riêng, ở đúng máy chủ QA. */
    protected fun requireDedicatedPipeline(step: Int = 1) {
        qaOrigin()
        if (!EnvConfig.boolean("SF_TCFACE_PIPELINE_DEDICATED", false)) {
            blocked(step, "cần xác nhận $CAMERA_KEY là camera QA dành riêng (SF_TCFACE_PIPELINE_DEDICATED=true)")
        }
        startLimit()
    }

    /**
     * Đăng ký đưa pipeline về trạng thái đọc trước khi test đổi.
     * Pipeline đang khởi động vẫn trả "chưa chạy", nên theo dõi tới hết thời gian khởi động của lệnh bật cuối.
     */
    protected fun keepPipeline(camera: FaceCamera, running: Boolean) = onTeardown("pipeline FaceID về ${if (running) "đang chạy" else "chưa chạy"}") {
        val wanted = if (running) PipelineState.RUNNING else PipelineState.STOPPED
        val action = if (running) Button.START else Button.STOP
        fun differs() = VehicleGateSpec.pipelineState(api { cameraState(camera.code) }) != wanted
        if (differs() || !running && face.waitUntil(startRemaining()) { differs() }) {
            reopen(camera)
            assertTrue(face.waitUntil(startLimit()) { !differs() || verification.button(action)?.enabled == true }, "Trả lại: nút ${action.name} bấm được")
            if (differs()) { if (running) issueStart { verification.press(action) } else verification.press(action) }
            assertTrue(face.waitUntil(startLimit()) { !differs() }, "Trả lại: pipeline về trạng thái đầu")
            if (!running) assertFalse(face.waitUntil(startRemaining().coerceAtLeast(STOP_STABLE)) { differs() }, "Trả lại: pipeline tự chạy lại sau khi tắt")
        }
    }

    private fun reopen(camera: FaceCamera) {
        reopenAsAdmin()
        assertTrue(verification.waitForSetup(OPEN_LIMIT), "Trả lại: mở lại khối thiết lập")
        assertTrue(showCamera(camera), "Trả lại: chọn lại camera của fixture")
    }

    /** Mở lại trang bằng System Admin, không phụ thuộc bước test dừng hay tài khoản đang đăng nhập. */
    protected fun reopenAsAdmin() {
        face.setViewport(1440, 900)
        face.navigate(FaceAccessPage.PATH)
        val signedOut = !face.waitForTitle(FaceAccessPage.TITLE_EN, OPEN_LIMIT)
        if (signedOut || sessionRole != Role.SYSTEM_ADMIN) {
            if (!signedOut) navBar.logout()
            loginAs()
            sessionRole = Role.SYSTEM_ADMIN
            face.navigate(FaceAccessPage.PATH)
            assertTrue(face.waitForTitle(FaceAccessPage.TITLE_EN, OPEN_LIMIT), "Trả lại: mở lại trang bằng System Admin")
        }
    }

    /** Ca cần người đứng trước camera, phối hợp qua tệp ready/confirmed. */
    protected fun requirePeople() {
        if (!EnvConfig.boolean("SF_TCFACE_PEOPLE_READY", false)) blocked(1, "cần người test đứng trước camera (SF_TCFACE_PEOPLE_READY=true)")
        requireConfig(checkpointKey)
    }

    protected companion object {
        const val CAMERA_KEY = "SF_TCFACE_CAMERA_ID"
        const val PERSON_A = "SF_TCFACE_PERSON_A"
        const val PERSON_C = "SF_TCFACE_PERSON_C"
        const val LOG_LIMIT = 100
        const val UNKNOWN_FACE = "Unknown Face"
        const val NOBODY_KEY = "SF_TCFACE_EN_UNKNOWN_PERSON"
        const val UNREGISTERED_KEY = "SF_TCFACE_EN_REASON_UNREGISTERED"
        const val RECOGNISED = "Recognised by FaceID"
        const val MASKED = "Wearing a face mask"
        const val EXPIRED = "FaceID expired"
        val DAY: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/uuuu")
        const val SAVE_LIMIT = 10_000L
        val DAY_TIME: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm:ss")
        private const val CLOCK_SKEW = 60L
        const val HEADER_BACKGROUND = "#F9FAFB"
        const val NO_OPEN_WINDOW = 2_000L
        const val PLAIN_TEXT = "#4A5565"
        const val PALE_TEXT = "#99A1AF"
        val FARM = Regex("""\bfarm\b""", RegexOption.IGNORE_CASE)
        val STEP_CHIP = listOf("#EFF6FF", "#1447E6", "#BEDBFF")
        val RESULT_TAGS = mapOf(
            FaceVerificationPage.APPROVED to GREEN_TAG, FaceVerificationPage.DENIED to RED_TAG, FaceVerificationPage.UNKNOWN to GRAY_TAG,
        )
        private const val STOP_STABLE = 3_000L
    }
}

/** Như `assertEquals` nhưng thông báo không có hai giá trị: báo cáo không được mang tên, số điện thoại của người thật. */
internal fun assertSameUnprinted(expected: Any?, actual: Any?, what: String) = assertTrue(expected == actual, "$what (không in dữ liệu)")
