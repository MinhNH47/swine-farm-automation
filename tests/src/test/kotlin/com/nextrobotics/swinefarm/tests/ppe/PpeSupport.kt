package com.nextrobotics.swinefarm.tests.ppe

import com.nextrobotics.swinefarm.api.client.PpeApiClient
import com.nextrobotics.swinefarm.api.spec.CameraListSpec
import com.nextrobotics.swinefarm.api.spec.PpeSpec
import com.nextrobotics.swinefarm.api.spec.PpeSpec.Entry
import com.nextrobotics.swinefarm.api.spec.PpeSpec.Status
import com.nextrobotics.swinefarm.api.spec.VehicleGateSpec
import com.nextrobotics.swinefarm.api.spec.VehicleGateSpec.PipelineState
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.core.utils.TimeText
import com.nextrobotics.swinefarm.pages.common.AccessLogPage.Row
import com.nextrobotics.swinefarm.pages.ppe.PpeLogPage
import com.nextrobotics.swinefarm.pages.ppe.PpePage
import com.nextrobotics.swinefarm.pages.ppe.PpePage.Box
import com.nextrobotics.swinefarm.pages.ppe.PpePage.Companion.CAMERA
import com.nextrobotics.swinefarm.pages.ppe.PpePage.Companion.ZONE
import com.nextrobotics.swinefarm.pages.ppe.PpePage.Tab
import com.nextrobotics.swinefarm.tests.support.PipelineTestSupport
import com.nextrobotics.swinefarm.tests.support.readAllPages
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Tag

/** Mở trang, đọc API và chọn camera cho các test PPE Compliance. Trang có hình người nên không lưu ảnh, video, trace. */
@Tag("TCPPE")
abstract class PpeSupport : PipelineTestSupport() {
    override val captureSessionArtifacts = false
    override val startSecondsKey = "SF_TCPPE_START_SECONDS"
    override val checkpointKey = "SF_TCPPE_CHECKPOINT_DIR"

    protected val ppe = PpePage()
    protected val accessLog = PpeLogPage()

    protected class Camera(val code: String, val name: String, val zone: String) {
        val label = "$name ($code)"
    }

    private val contract by lazy {
        PpeSpec.LogContract(
            requireConfig("SF_TCPPE_LOG_FIELDS"), requireConfig("SF_TCPPE_STATUS_VALUES"), requireConfig("SF_TCPPE_ITEM_VALUES"),
        )
    }

    /** Các phần của [key]; thiếu hoặc thừa so với [count] thì ghi blocker thay vì so nhầm phần. */
    protected fun devParts(key: String, count: Int, step: Int, what: String): List<String>? {
        val parts = devTexts(key, step, what) ?: return null
        if (parts.size == count && parts.none(String::isEmpty)) return parts
        block("Bước $step $key cần đúng $count phần ($what)")
        return null
    }

    override fun shows(text: String): Boolean = ppe.shows(text)

    // ── Mở trang ──────────────────────────────────────────────────────────────

    protected fun open(role: Role = Role.SYSTEM_ADMIN, step: Int = 1) {
        qaOrigin()
        if (role == Role.OPERATOR) requireDefaultOperator()
        openModule(ppe, PpePage.PATH, PpePage.TITLE, role, step)
        numbers(step)
    }

    /** Số của 3 box theo thứ tự trên trang. */
    protected fun numbers(step: Int, page: PpePage = ppe): List<Int> {
        assertTrue(page.waitUntil(OPEN_LIMIT) { page.numbers().size == Box.entries.size }, "Bước $step: 3 box có số")
        return page.numbers()
    }

    protected fun openLog(step: Int, page: PpePage = ppe, log: PpeLogPage = accessLog) {
        page.openTab(Tab.LOG)
        assertTrue(log.waitForTable(OPEN_LIMIT) && log.waitForRows(OPEN_LIMIT), "Bước $step: tab Access Log hiện các lượt")
    }

    /** Chọn khu vực rồi camera; chỉ dùng khi pipeline của camera chưa chạy vì lúc chạy hai ô bị khóa. */
    protected fun select(camera: Camera, step: Int) {
        assertTrue(ppe.waitUntil(OPEN_LIMIT) { ppe.canChoose(ZONE) }, "Bước $step: ô Zone chọn được")
        ppe.choose(ZONE, camera.zone)
        assertTrue(ppe.waitUntil(OPEN_LIMIT) { camera.label in ppe.options(CAMERA) }, "Bước $step: danh sách có ${camera.label}")
        ppe.choose(CAMERA, camera.label)
        assertTrue(ppe.waitUntil { selection() == listOf(camera.zone, camera.label) }, "Bước $step: đang chọn ${camera.label}")
    }

    protected fun selection(): List<String> = listOf(ppe.selected(ZONE), ppe.selected(CAMERA))

    // ── API ───────────────────────────────────────────────────────────────────

    protected fun <T> api(role: Role = Role.SYSTEM_ADMIN, call: PpeApiClient.() -> T): T = PpeApiClient(tokenOf(role)).use(call)

    protected fun summary(step: Int): List<Int> =
        PpeSpec.summary(assertOk(api { summary() }, step, "API summary"), requireConfig("SF_TCPPE_SUMMARY_FIELDS"))
            ?: blocked(step, "response summary không có đủ 3 trường SF_TCPPE_SUMMARY_FIELDS")

    /** Mọi camera gán PPE, kể cả camera Offline. */
    protected fun cameras(step: Int): List<CameraListSpec.ManagementCamera> =
        CameraListSpec.completeManagementList(assertOk(api { cameras() }, step, "API camera"))
            ?: blocked(step, "API camera chưa trả đủ danh sách và tổng")

    protected fun onlineCameras(step: Int): List<CameraListSpec.ManagementCamera> = cameras(step).filter {
        (it.reportedStatus ?: blocked(step, "API camera thiếu trạng thái")).equals("online", ignoreCase = true)
    }

    protected fun pipeline(code: String, step: Int): PipelineState =
        VehicleGateSpec.pipelineState(assertOk(api { state(code) }, step, "API trạng thái pipeline"))
            ?: blocked(step, "chưa nhận ra trạng thái trong response camera-state")

    /** Toàn bộ nhật ký, theo thứ tự API trả về. */
    protected fun entries(step: Int, role: Role = Role.SYSTEM_ADMIN): List<Entry> =
        readAllPages({ parse(it, step) }, { it.id }, { blocked(step, "API nhật ký: $it") }) { read ->
            val offset = if (read == 0) emptyMap() else mapOf(requireConfig("SF_TCPPE_OFFSET_PARAM") to read)
            assertOk(api(role) { log(offset) }, step, "API nhật ký")
        }

    protected fun parse(result: ApiResult, step: Int): List<Entry> =
        PpeSpec.entries(result, contract) ?: blocked(step, "response nhật ký khác SF_TCPPE_LOG_FIELDS, STATUS_VALUES hoặc ITEM_VALUES")

    // ── Fixture ───────────────────────────────────────────────────────────────

    /** Camera gán PPE, Online, khai báo ở [key]. */
    protected fun cameraOf(key: String): Camera {
        val code = requireConfig(key)
        val found = onlineCameras(1).singleOrNull { it.identity == code } ?: blocked(1, "$key cần là camera gán PPE đang Online")
        return Camera(code, found.name ?: blocked(1, "camera $code thiếu tên"), found.zone ?: blocked(1, "camera $code thiếu khu vực"))
    }

    /** Camera chính của module, pipeline chưa chạy. */
    protected fun stoppedCamera(): Camera = cameraOf("SF_TCPPE_CAMERA_ID").also {
        if (pipeline(it.code, 1) != PipelineState.STOPPED) blocked(1, "pipeline PPE của ${it.code} cần đang tắt")
    }

    // ── Đối chiếu lượt với bảng ───────────────────────────────────────────────

    protected fun statusText(status: Status, step: Int): String = when (status) {
        Status.COMPLIANT -> COMPLIANT
        Status.NON_COMPLIANT -> NON_COMPLIANT
        Status.UNDETERMINED -> requireUndetermined(step)
    }

    private fun requireUndetermined(step: Int): String =
        devTexts(UNDETERMINED_KEY, step, "chữ trạng thái không xác định")?.first() ?: blocked(step, "thiếu $UNDETERMINED_KEY")

    /** Dòng của bảng ứng với [entry]: đúng giờ, camera. Hai lượt cùng giây của một camera thì trả cả hai. */
    protected fun isRowOf(row: Row, entry: Entry): Boolean =
        row.lines(PpeLogPage.TIME) == TimeText.vietnamLines(entry.at) && row.text(PpeLogPage.CAMERA) == entry.camera

    /** Tìm dòng của [entry], lật trang nếu bảng có phân trang. */
    protected fun rowOf(entry: Entry, step: Int): Row {
        var found = accessLog.rows().filter { isRowOf(it, entry) }
        while (found.isEmpty() && accessLog.nextPageEnabled() && accessLog.openNextPage()) {
            found = accessLog.rows().filter { isRowOf(it, entry) }
        }
        assertEquals(1, found.size, "Bước $step: bảng có đúng 1 dòng của lượt ${TimeText.vietnamLines(entry.at)} tại ${entry.camera}")
        return found.single()
    }

    protected companion object {
        const val COMPLIANT = "Compliant"
        const val NON_COMPLIANT = "Non-compliant"
        const val UNDETERMINED_KEY = "SF_TCPPE_EN_UNDETERMINED"
        const val LIVE_LIMIT = 5_000L
    }
}
