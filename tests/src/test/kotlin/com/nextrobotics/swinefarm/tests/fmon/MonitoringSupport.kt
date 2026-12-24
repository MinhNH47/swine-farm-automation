package com.nextrobotics.swinefarm.tests.fmon

import com.nextrobotics.swinefarm.api.client.MonitoringClient
import com.nextrobotics.swinefarm.api.spec.CameraListSpec
import com.nextrobotics.swinefarm.api.spec.FaceSpec
import com.nextrobotics.swinefarm.api.spec.MonitoringSpec
import com.nextrobotics.swinefarm.api.spec.ResponseSpec
import com.nextrobotics.swinefarm.api.spec.VehicleGateSpec
import com.nextrobotics.swinefarm.api.spec.VehicleGateSpec.PipelineState
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.core.utils.TimeText
import com.nextrobotics.swinefarm.pages.common.AccessLogPage.Row
import com.nextrobotics.swinefarm.pages.fmon.MonitoringLogPage
import com.nextrobotics.swinefarm.pages.fmon.MonitoringPage
import com.nextrobotics.swinefarm.pages.fmon.MonitoringPage.Companion.CAMERA
import com.nextrobotics.swinefarm.pages.fmon.MonitoringPage.Companion.ZONE
import com.nextrobotics.swinefarm.pages.fmon.MonitoringVideoPage
import com.nextrobotics.swinefarm.tests.support.AccessTestSupport
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Tag
import java.time.format.DateTimeFormatter

@Tag("TCFMON")
abstract class MonitoringSupport : AccessTestSupport() {
    override val captureSessionArtifacts = false
    override val checkpointKey = "SF_TCFMON_CHECKPOINT_DIR"
    override val startSecondsKey = "SF_TCFMON_START_SECONDS"
    protected val view = MonitoringPage()
    protected val video = MonitoringVideoPage()
    protected val table = MonitoringLogPage()
    protected val code by lazy {
        requireConfig("SF_TCFMON_CAMERA_ID").takeIf { it.matches(Regex("[A-Za-z0-9_-]+")) }
            ?: blocked(1, "mã camera không hợp lệ")
    }
    protected val types by lazy {
        requireConfig("SF_TCFMON_TYPES").split('|').takeIf { it.size == 2 && it.all(String::isNotBlank) && it.distinct().size == 2 }
            ?: blocked(1, "cần hai nhãn Loại EN")
    }
    protected val person by lazy { requireConfig("SF_TCFMON_PERSON_A") }
    override fun shows(text: String) = view.shows(text)
    protected fun open(role: Role = Role.SYSTEM_ADMIN) {
        qaOrigin()
        if (role == Role.OPERATOR) requireDefaultOperator()
        openModule(view, MonitoringPage.PATH, MonitoringPage.TITLE, role, 1)
        numbers(1)
    }

    protected fun assertRefreshGet(step: Int) {
        assertTrue(startedRequests().any { it.method == "GET" && it.path == MonitoringClient.LOG }, "Bước $step: GET nhật ký")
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

    protected fun <T> api(call: MonitoringClient.() -> T) = MonitoringClient(tokenOf(sessionRole)).use(call)

    protected fun summary(step: Int, values: List<Int>) {
        val response = assertOk(api { summary() }, step, "summary")
        val expected = MonitoringSpec.summary(response, requireConfig("SF_TCFMON_SUMMARY_FIELDS"))
            ?: blocked(step, "kiểm schema summary")
        assertEquals(expected, values, "Bước $step: summary khớp UI")
    }

    protected fun entries(step: Int, recent: Boolean = false, filters: Map<String, String> = emptyMap()): List<MonitoringSpec.Entry> {
        val names = requireConfig("SF_TCFMON_LOG_FIELDS")
        val all = mutableListOf<MonitoringSpec.Entry>()
        val seen = mutableSetOf<String>()
        var total: Int? = null
        var query = filters
        while (true) {
            val response = assertOk(api { logPage(if (recent) code else null, query) }, step, "access-log")
            if (MonitoringSpec.validService(response, names) == false) {
                org.junit.jupiter.api.Assertions.fail<Unit>("Bước $step: trả lượt khác service Monitoring")
            }
            val rows = MonitoringSpec.entries(response, names)
                ?: blocked(step, "cần schema lượt, service và ID duy nhất")
            if (recent) {
                assertTrue(rows.all { it.camera == code } && rows.size <= 5, "Bước $step: chỉ lượt của camera đã chọn")
                return rows
            }
            val count = ResponseSpec.total(response.json) ?: blocked(step, "thiếu total")
            if (total != null && count != total) blocked(step, "tổng thay đổi trong khi đọc")
            total = count
            if (rows.any { !seen.add(it.id) }) blocked(step, "các trang chồng ID")
            all += rows
            if (all.size == count) return all
            if (rows.isEmpty() || all.size > count) blocked(step, "tổng không khớp dữ liệu")
            val key = requireConfig("SF_TCFMON_OFFSET_PARAM")
            if (key in filters || key in setOf("service", "limit", "cameraId")) blocked(step, "tên tham số offset xung đột")
            query = filters + (key to all.size.toString())
        }
    }

    protected fun MonitoringSpec.Entry.key() = listOf(person, CLOCK.format(at), type)
    protected fun Row.key() = listOf(text("PERSON"), text("TIME"), text("TYPE"))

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

    protected fun camera(step: Int = 1, active: Boolean = false, all: List<CameraListSpec.Camera> = cameras(step)): Camera {
        val row = all.singleOrNull { it.identity == code && it.status.equals("Online", true) }
            ?: blocked(step, "cần camera Online gán Face Monitoring")
        val live = watching(step, all)
        assertTrue(live.size <= 1, "Bước $step: không chạy batch nhiều camera")
        if (if (active) live.singleOrNull()?.identity != code else live.isNotEmpty()) blocked(step, "sai trạng thái pipeline fixture")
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

    protected fun filterCamera(step: Int) {
        val row = cameras(step).singleOrNull { it.identity == code } ?: blocked(step, "thiếu camera lọc")
        val label = "${row.name} ($code)"
        table.choose(CAMERA, label)
        assertTrue(table.waitUntil { table.selected(CAMERA) == label && table.rows().let { rows ->
            rows.isNotEmpty() && rows.all { it.text("CAMERA") == code }
        } }, "Bước $step: lọc đúng camera")
    }

    protected companion object {
        val CLOCK: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss").withZone(TimeText.VN_ZONE)
        const val BLUE = "#155DFC"
        const val UNKNOWN = "Unknown Face"
    }
}
