package com.nextrobotics.swinefarm.tests.fmon

import com.nextrobotics.swinefarm.api.client.FaceApiClient
import com.nextrobotics.swinefarm.api.client.MonitoringClient
import com.nextrobotics.swinefarm.api.spec.CameraListSpec
import com.nextrobotics.swinefarm.api.spec.FaceSpec
import com.nextrobotics.swinefarm.api.spec.MonitoringSpec
import com.nextrobotics.swinefarm.api.spec.MonitoringSpec.Entry
import com.nextrobotics.swinefarm.api.spec.ResponseSpec
import com.nextrobotics.swinefarm.api.spec.VehicleGateSpec
import com.nextrobotics.swinefarm.api.spec.VehicleGateSpec.PipelineState
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.core.utils.TimeText
import com.nextrobotics.swinefarm.pages.common.AccessLogPage.Row
import com.nextrobotics.swinefarm.pages.fmon.ActiveZonePage
import com.nextrobotics.swinefarm.pages.fmon.MonitoringLogPage
import com.nextrobotics.swinefarm.pages.fmon.MonitoringLogPage.Eye
import com.nextrobotics.swinefarm.pages.fmon.MonitoringPage
import com.nextrobotics.swinefarm.pages.fmon.MonitoringPage.Companion.CAMERA
import com.nextrobotics.swinefarm.pages.fmon.MonitoringPage.Companion.ZONE
import com.nextrobotics.swinefarm.pages.fmon.MonitoringVideoPage
import com.nextrobotics.swinefarm.tests.support.AccessTestSupport
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assertions.fail
import org.junit.jupiter.api.Tag
import org.opentest4j.TestAbortedException
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

/** Loại của một lượt, cùng thứ tự với `SF_TCFMON_TYPES`; mỗi Loại đi với đúng một Kết quả. */
internal enum class Kind(val result: String) {
    REGISTERED(MonitoringSpec.APPROVED),
    STRANGER(MonitoringSpec.DENIED),
    UNCLEAR(MonitoringSpec.UNKNOWN),
}

@Tag("TCFMON")
abstract class MonitoringSupport : AccessTestSupport() {
    override val captureSessionArtifacts = false
    override val checkpointKey = "SF_TCFMON_CHECKPOINT_DIR"
    override val startSecondsKey = "SF_TCFMON_START_SECONDS"

    override fun checkPreconditions() {
        val cell = PENDING_PIPELINE_PRECONDITIONS[testId] ?: return
        blocked(1, "chờ Rin xác nhận trạng thái pipeline ở Testcases!$cell vì cùng ô ghi điều kiện chạy và dừng")
    }

    protected val view = MonitoringPage()
    protected val video = MonitoringVideoPage()
    protected val table = MonitoringLogPage()
    protected val zone = ActiveZonePage()
    internal val controls by lazy { MonitoringControls(view, zone, code) }
    protected val code by lazy {
        requireConfig("SF_TCFMON_CAMERA_ID").takeIf { it.matches(Regex("[A-Za-z0-9_-]+")) }
            ?: blocked(1, "mã camera không hợp lệ")
    }

    /** Nhãn Loại trên web theo thứ tự của [Kind]. */
    protected val types by lazy { distinctList("SF_TCFMON_TYPES") }
    private val apiTypes by lazy { if (EnvConfig.optional(API_TYPES) == null) null else distinctList(API_TYPES) }
    protected val person by lazy { requireConfig("SF_TCFMON_PERSON_A") }
    override fun shows(text: String) = view.shows(text)

    private fun distinctList(key: String) = devList(key, 1, Kind.entries.size).also {
        if (it.distinct().size != it.size) blocked(1, "$key cần 3 giá trị khác nhau: đã đăng ký, người lạ, không xác định")
    }

    internal fun label(kind: Kind): String = types[kind.ordinal]

    // ── Mở trang ──────────────────────────────────────────────────────────────

    protected fun open(role: Role = Role.SYSTEM_ADMIN) {
        qaOrigin()
        if (role == Role.OPERATOR) requireDefaultOperator()
        openModule(view, MonitoringPage.PATH, MonitoringPage.TITLE, role, 1)
        numbers(1)
    }

    protected fun numbers(step: Int): List<Int> {
        var snapshot = emptyList<Int>()
        assertTrue(view.waitUntil(OPEN_LIMIT) {
            snapshot = view.values()
            snapshot.size == 4
        }, "Bước $step: đủ số 4 box")
        return snapshot
    }

    protected fun openLog(step: Int = 1, rows: Boolean = true) {
        view.openLog()
        assertTrue(table.waitForTable(OPEN_LIMIT), "Bước $step: hiện bảng Access Log")
        if (rows) assertTrue(table.waitForRows(OPEN_LIMIT), "Bước $step: bảng hiện các lượt của fixture")
    }

    /** Trang đã tải xong, lần tải nhật ký cuối trả 200. Gọi trước khi kết luận trang không có một nút hay cột. */
    protected fun assertLogLoaded(step: Int) {
        assertPageSettled(table, step)
        assertEquals(200, apiCalls().lastOrNull { it.path == MonitoringClient.LOG }?.status, "Bước $step: web tải được nhật ký")
    }

    /**
     * Chạy [check] với số 4 box và ngày hôm nay. Có lượt mới hoặc qua 0 giờ trong lúc chạy thì web và API khác mốc, nên đọc lại từ đầu;
     * lần nào cũng đổi thì Blocked. Số không đổi thì lỗi của [check] được giữ nguyên.
     */
    protected fun whileSteady(step: Int, check: (List<Int>, LocalDate) -> Unit) {
        repeat(STEADY_ATTEMPTS) {
            val day = today
            val boxes = numbers(step)
            fun moved(cause: Throwable): Boolean {
                val moved = today != day || view.waitUntil(LIVE_LIMIT) { view.values().let { it.size == 4 && it != boxes } }
                if (moved) log.info("Số liệu đổi trong lúc đối chiếu, đọc lại: {}", cause.message)
                return moved
            }
            try {
                return check(boxes, day)
            } catch (e: AssertionError) {
                if (!moved(e)) throw e
            } catch (e: TestAbortedException) {
                if (!moved(e)) throw e
            }
        }
        blocked(step, "có lượt mới liên tục trong lúc đối chiếu, cần chạy lại khi không có người qua camera")
    }

    /** Như [whileSteady] cho phần đọc nhiều lệnh theo số thứ tự dòng của Access Log. Đóng hộp ảnh còn mở từ lần đọc trước. */
    protected fun whileRowsSteady(step: Int, check: () -> Unit) = whileSteady(step) { _, _ ->
        if (table.viewerVisible()) table.closeEvidence()
        check()
    }

    /** Chữ TC ghi sẵn nhưng còn chờ dev chốt: có biến [key] thì so với biến đó, chưa có thì chữ khác [expected] là chờ dev. Không in chữ trên web. */
    protected fun assertPendingText(key: String, expected: List<String>, actual: List<String>, step: Int, what: String) {
        val confirmed = EnvConfig.optional(key)?.split('|')?.map(String::trim)
        if (confirmed != null) assertTrue(confirmed == actual, "Bước $step: $what đúng chữ trong $key")
        else if (expected != actual) block("Bước $step cần dev xác nhận $key ($what), web đang hiện khác chữ của TC")
    }

    // ── API ───────────────────────────────────────────────────────────────────

    protected fun <T> api(call: MonitoringClient.() -> T) = MonitoringClient(tokenOf(sessionRole)).use(call)

    protected fun summary(step: Int, values: List<Int>) {
        val response = assertOk(api { summary() }, step, "summary")
        val expected = MonitoringSpec.summary(response, requireConfig("SF_TCFMON_SUMMARY_FIELDS"))
            ?: blocked(step, "kiểm schema summary")
        assertEquals(expected, values, "Bước $step: summary khớp UI")
    }

    /** Tổng số lượt của nhật ký. */
    protected fun logTotal(step: Int): Int {
        val response = assertOk(api { logPage() }, step, "access-log")
        return ResponseSpec.total(response.json) ?: FaceSpec.rows(response)?.size?.takeIf { it < LOG_LIMIT }
            ?: blocked(step, "response access-log không có tổng số lượt")
    }

    /** [recent] đọc 5 lượt mới nhất của camera. [from] dừng khi đã gặp lượt cũ hơn ngày này, chỉ khi API xếp mới nhất trước. */
    protected fun entries(
        step: Int, recent: Boolean = false, filters: Map<String, String> = emptyMap(), from: LocalDate? = null,
    ): List<Entry> {
        val names = requireConfig("SF_TCFMON_LOG_FIELDS")
        val all = mutableListOf<Entry>()
        val seen = mutableSetOf<String>()
        var total: Int? = null
        var query = filters
        while (true) {
            val response = assertOk(api { logPage(if (recent) code else null, query) }, step, "access-log")
            val rows = read(response, names, step)
            if (recent) {
                assertTrue(rows.all { it.camera == code } && rows.size <= MonitoringClient.RECENT, "Bước $step: chỉ lượt của camera đã chọn")
                return rows
            }
            val count = ResponseSpec.total(response.json) ?: blocked(step, "thiếu total")
            if (total != null && count != total) blocked(step, "tổng thay đổi trong khi đọc")
            total = count
            if (rows.any { !seen.add(it.id) }) blocked(step, "các trang chồng ID")
            all += rows
            if (all.size == count) return all
            if (rows.isEmpty() || all.size > count) blocked(step, "tổng không khớp dữ liệu")
            if (from != null && all.last().day < from && newestFirst(all)) return all
            query = filters + (offsetKey(filters.keys, step) to all.size.toString())
        }
    }

    protected fun read(response: ApiResult, names: String, step: Int): List<Entry> {
        if (MonitoringSpec.validService(response, names) == false) fail<Unit>("Bước $step: trả lượt khác service Monitoring")
        return MonitoringSpec.entries(response, names) ?: blocked(step, "cần schema lượt, service và ID duy nhất")
    }

    /** Tên tham số vị trí bắt đầu của trang; nhật ký dài hơn một trang mà chưa có tên này thì Blocked. */
    protected fun offsetKey(used: Set<String>, step: Int): String {
        val key = requireConfig("SF_TCFMON_OFFSET_PARAM")
        if (key in used || key in setOf("service", "limit", "cameraId")) blocked(step, "tên tham số offset xung đột")
        return key
    }

    protected fun momentOf(at: Instant): LocalDateTime = LocalDateTime.ofInstant(at, TimeText.VN_ZONE).truncatedTo(ChronoUnit.SECONDS)

    protected fun newestFirst(rows: List<Entry>) = rows.zipWithNext().all { (newer, older) -> newer.at >= older.at }

    // ── So lượt của web và API ────────────────────────────────────────────────

    /** Nhãn Loại trên web tương ứng với giá trị API của lượt. */
    protected fun typeOf(entry: Entry, step: Int): String {
        types.getOrNull((apiTypes ?: types).indexOf(entry.type))?.let { return it }
        if (apiTypes == null) blocked(step, "giá trị Loại của API khác nhãn trên web, cần $API_TYPES")
        return entry.type
    }

    protected fun Entry.key(step: Int) = listOf(personOf(person), CLOCK.format(at), typeOf(this, step))
    protected fun Row.key() = listOf(personOf(text(MonitoringLogPage.PERSON)), MonitoringLogPage.clock(this), text(MonitoringLogPage.TYPE))

    /** Phần so được của tên, giờ, Loại: hồ sơ hết hạn, bị khóa cũng không có nhãn đã đăng ký và TC chưa nêu dòng đó ghi tên hay không. */
    protected fun List<String>.comparable(): List<String> = if (last() == label(Kind.REGISTERED)) this else drop(1)

    /** Tên, giờ, Loại của các dòng nhận dạng gần đây đang hiện. */
    protected fun recentKeys(): List<List<String>> = video.recentKeys(types).map { listOf(personOf(it.first())) + it.drop(1) }

    /** Lượt không gắn hồ sơ có thể ghi "Unknown Face", dấu "—", chữ của dev hoặc để trống; đưa về một chữ để so. */
    private fun personOf(name: String): String {
        val nobody = EnvConfig.optional(NOBODY_KEY) ?: UNKNOWN
        return if (name in ANONYMOUS) nobody else name
    }

    /** [name] không phải tên hồ sơ nào. Chữ lạ mà trùng một hồ sơ là lỗi; không trùng thì chờ dev xác nhận. */
    protected fun assertNobody(name: String, step: Int, place: String) {
        val confirmed = EnvConfig.optional(NOBODY_KEY)
        if (confirmed == name || confirmed == null && name in ANONYMOUS) return
        if (confirmed != null || isProfileName(name, step)) fail<Unit>("Bước $step: $place không ghi tên hồ sơ nào (không in dữ liệu)")
        block("Bước $step cần dev xác nhận $NOBODY_KEY (chữ hiện ở $place thay cho $UNKNOWN)")
    }

    private fun isProfileName(name: String, step: Int): Boolean = FaceApiClient(tokenOf(sessionRole)).use { client ->
        repeat(PROFILE_PAGES) { page ->
            val response = client.profiles(page * FaceApiClient.PROFILE_PAGE)
            val rows = FaceSpec.rows(response)?.takeIf { response.status == 200 } ?: blocked(step, "không đọc được danh sách hồ sơ FaceID")
            if (rows.any { ResponseSpec.hasValue(it, name) }) return true
            if (rows.size < FaceApiClient.PROFILE_PAGE) return false
        }
        blocked(step, "danh sách hồ sơ FaceID quá dài, chưa đọc hết")
    }

    /** Chạy thao tác chuyển trang rồi chờ bảng tải xong. */
    protected fun settleLog(action: () -> Unit) = settle(table, MonitoringClient.LOG, table::rows, action)

    internal fun walk() = MonitoringLogWalk(table, ::settleLog)

    /** Dòng đầu tiên thỏa [matches] trong nhật ký; bảng dừng ở trang có dòng đó. Không thấy là thiếu dữ liệu của tiền điều kiện. */
    protected fun findRow(step: Int, what: String, matches: (Row) -> Boolean): Row = rowIn(walk().find(matches = matches), step, what)

    /** Như [findRow], tìm theo cả icon mắt của dòng. */
    protected fun findByEye(step: Int, what: String, matches: (Row, Eye) -> Boolean): Row = rowIn(walk().findByEye(matches), step, what)

    private fun rowIn(reading: MonitoringLogWalk.Reading, step: Int, what: String): Row {
        return reading.match ?: blocked(step, if (reading.complete) "cần $what trong nhật ký" else "đã đọc ${reading.read} dòng, chưa thấy $what")
    }

    // ── Camera, pipeline ──────────────────────────────────────────────────────

    protected fun cameras(step: Int): List<CameraListSpec.Camera> {
        val response = assertOk(api { cameras() }, step, "cameras")
        val rows = CameraListSpec.cameras(response)
        if (rows.isEmpty() || rows.size != FaceSpec.rows(response)?.size || ResponseSpec.total(response.json) != rows.size ||
            rows.any { it.identity.isNullOrBlank() || it.status.isNullOrBlank() } || rows.distinctBy { it.identity }.size != rows.size
        ) blocked(step, "cần đủ danh sách camera Monitoring, tổng và trạng thái")
        return rows
    }

    protected fun running(id: String, step: Int): Boolean =
        when (VehicleGateSpec.pipelineState(assertOk(api { state(id) }, step, "camera-state"))) {
            PipelineState.RUNNING -> true
            PipelineState.STOPPED -> false
            else -> blocked(step, "pipeline đang chuyển hoặc thiếu trạng thái")
        }

    protected fun watching(step: Int, all: List<CameraListSpec.Camera>) = all.filter { running(it.identity.orEmpty(), step) }

    /** Camera của fixture. [active] là pipeline chỉ chạy trên camera này; ngược lại không camera nào đang chạy. */
    protected fun camera(step: Int = 1, active: Boolean = false, all: List<CameraListSpec.Camera> = cameras(step)): Camera {
        val row = all.singleOrNull { it.identity == code && it.status.equals("Online", true) }
            ?: blocked(step, "cần camera Online gán Face Monitoring")
        val live = watching(step, all).map { it.identity }
        if (live != listOfNotNull(code.takeIf { active })) blocked(step, "sai trạng thái pipeline fixture, đang có ${live.size} camera chạy")
        return Camera(row.zone ?: blocked(step, "thiếu Zone"), row.name ?: blocked(step, "thiếu tên"), code)
    }

    protected class Camera(val zone: String, val name: String, id: String) {
        val label = "$name ($id)"
    }

    protected fun select(step: Int = 1, active: Boolean = false, camera: Camera = camera(step, active)) {
        fun chosen() = view.selected(ZONE) == camera.zone && view.selected(CAMERA) == camera.label
        if (!active) {
            view.choose(ZONE, camera.zone)
            assertTrue(view.waitUntil { camera.label in view.options(CAMERA) }, "Bước $step: có camera trong Zone")
            view.choose(CAMERA, camera.label)
        }
        assertTrue(view.waitUntil { chosen() }, "Bước $step: chọn đúng camera và Zone")
        assertTrue(video.waitForLiveVideo(OPEN_LIMIT), "Bước $step: video phát trong 10 giây")
    }

    protected fun openZone(step: Int) = openZone(view, controls, "Bước $step")

    /** Trang cũng đọc vùng khi chọn camera, hộp có thể dùng lại lần đọc đó nên phải chờ nó xong rồi mới mở. */
    internal fun openZone(on: MonitoringPage, controls: MonitoringControls, place: String) {
        on.waitUntil(OPEN_LIMIT) { allAnswered(MonitoringClient.zonePath(code)) }
        controls.openZone(place)
    }

    protected companion object {
        private val PENDING_PIPELINE_PRECONDITIONS = mapOf("TCFMON_012" to "F425", "TCFMON_014" to "F427")

        val CLOCK: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss").withZone(TimeText.VN_ZONE)
        const val BLUE = "#155DFC"

        /** Giá trị mặc định của vùng, hộp không có ô để đổi. */
        const val ANCHOR = "faceCenter"
        const val MIN_FRAMES = 3

        /** Giữa khung hình, theo tỉ lệ 0–1. */
        const val HALF = 0.5
        const val UNKNOWN = "Unknown Face"

        /** Lượt mới, box phải hiện trong 5 giây. */
        const val LIVE_LIMIT = 5_000L
        private const val API_TYPES = "SF_TCFMON_API_TYPES"
        private const val NOBODY_KEY = "SF_TCFMON_UNKNOWN_PERSON"
        private const val STEADY_ATTEMPTS = 3
        private const val PROFILE_PAGES = 100
        private const val LOG_LIMIT = 100
        private val ANONYMOUS = setOf("", DASH, UNKNOWN)
    }
}
