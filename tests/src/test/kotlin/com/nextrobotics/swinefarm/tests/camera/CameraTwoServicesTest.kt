package com.nextrobotics.swinefarm.tests.camera

import com.nextrobotics.swinefarm.api.client.ApiCall
import com.nextrobotics.swinefarm.api.client.CameraApiClient
import com.nextrobotics.swinefarm.api.client.ConfiguredApiClient
import com.nextrobotics.swinefarm.api.client.PigCountingApiClient
import com.nextrobotics.swinefarm.api.spec.CameraActivitySpec
import com.nextrobotics.swinefarm.api.spec.CameraListSpec
import com.nextrobotics.swinefarm.api.spec.CameraListSpec.ManagementCamera
import com.nextrobotics.swinefarm.api.spec.PigCountingSpec
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.pages.camera.CameraManagementPage.PipelineAction
import com.nextrobotics.swinefarm.pages.camera.CameraManagementPage.PipelineTarget
import com.nextrobotics.swinefarm.pages.common.CompatibilityPage
import com.nextrobotics.swinefarm.pages.face.Point
import com.nextrobotics.swinefarm.pages.fmon.ActiveZonePage
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import java.time.Instant
import java.util.concurrent.TimeUnit
import kotlin.math.hypot

/** Một camera chạy hai dịch vụ AI, nhiều camera chung một dịch vụ. Ca này chạy phiên đếm, sửa vùng PPE, dừng và bật pipeline thật rồi trả lại. */
@Tag("TCCAM")
class CameraTwoServicesTest : CameraFlowSupport() {

    /** Camera do dev cung cấp ở biến [key]; [label] là tên trong dropdown của trang ứng dụng. */
    private class Fixture(val key: String, val id: String, val zone: String, val label: String, val record: ManagementCamera)

    @Test
    @Tag("TCCAM_037") @Tag("EdgeCase")
    @DisplayName("TCCAM_037 Một camera chạy hai dịch vụ theo vùng riêng, dừng và bật pipeline camera này không ảnh hưởng camera khác")
    fun TCCAM_037() {
        qaOrigin()
        if (!EnvConfig.boolean(CONFIRMED, false)) blocked(1, "cần $CONFIRMED=true: được điều khiển 3 camera và có heo, người đi qua khi chạy")
        openManagement()
        independently(::checkTwoServices, ::checkOtherCamera, ::finishWithBlockers)
    }

    // ── Bước 1, 2 ─────────────────────────────────────────────────────────────

    private fun checkTwoServices() {
        val timeField = EnvConfig.optional(PPE_LOG_TIME) ?: blocked(1, "cần dev cung cấp $PPE_LOG_TIME để đọc nhật ký PPE")
        val camera = fixture(TWO_SERVICES, 1, PPE, PIG_COUNTING)
        val countingZone = countingZone(openPig(camera, 1), 1)
        val pig = openPig(camera, 1)
        startPpe(camera)
        val batch = "TCCAM$runId"
        val lastResult = lastPpeResult(camera, timeField)
        startSession(pig, camera, batch)
        var nextCheck = System.nanoTime()
        val interrupted = pig.waitUntil(TimeUnit.MINUTES.toMillis(RUN_MINUTES)) {
            if (System.nanoTime() < nextCheck) return@waitUntil false
            nextCheck = System.nanoTime() + TimeUnit.SECONDS.toNanos(CHECK_SECONDS)
            !bothRunning(camera, batch)
        }
        assertFalse(interrupted, "Bước 1: PPE Compliance, Pig Counting và phiên đếm chạy liên tục $RUN_MINUTES phút")
        assertAll(
            { assertTrue((pig.count() ?: 0) > 0, "Bước 1: phiên đếm heo có kết quả") },
            {
                val latest = lastPpeResult(camera, timeField)
                assertTrue(latest != null && (lastResult == null || latest > lastResult), "Bước 1: nhật ký PPE có lượt mới của camera")
            },
        )
        endSession(pig, camera, batch, 2)
        movePpeCorner(camera)
        assertEquals(countingZone, countingZone(openPig(camera, 2), 2), "Bước 2: vùng đếm heo giữ nguyên sau khi sửa vùng PPE")
    }

    private fun openPig(camera: Fixture, step: Int): PigCountingPage {
        val pig = PigCountingPage(openNewTab())
        pig.navigate(PigCountingPage.PATH)
        assertTrue(pig.waitUntil { camera.zone in pig.options(PigCountingPage.ZONE) }, "Bước $step: trang Pig Counting có khu vực của ${camera.key}")
        waitForQuietNetwork(pig)
        // Đang có phiên thì trang tự chọn lại khu vực, camera và khóa hai ô.
        if (!pig.fieldLocked(PigCountingPage.ZONE)) {
            pig.choose(PigCountingPage.ZONE, camera.zone)
            assertTrue(pig.waitUntil { camera.label in pig.options(PigCountingPage.CAMERA) }, "Bước $step: trang Pig Counting có ${camera.key}")
            pig.choose(PigCountingPage.CAMERA, camera.label)
            waitForQuietNetwork(pig)
        }
        assertEquals(camera.label, pig.selected(PigCountingPage.CAMERA), "Bước $step: trang Pig Counting chọn đúng ${camera.key}")
        return pig
    }

    /** Các đỉnh vùng đếm heo đọc ở hộp vùng đếm. */
    private fun countingZone(pig: PigCountingPage, step: Int): String {
        if (pig.visible(PigCountingPage.RUNNING)) blocked(step, "$TWO_SERVICES đang có phiên đếm")
        pig.press(COUNTING_ZONE)
        assertTrue(pig.waitUntil { pig.dialogOpen() }, "Bước $step: hộp vùng đếm heo mở")
        val vertices = pig.vertices()
        assertNotNull(vertices, "Bước $step: camera đã có vùng đếm heo")
        pig.press(CLOSE)
        assertTrue(pig.waitUntil { !pig.dialogOpen() }, "Bước $step: hộp vùng đếm heo đóng")
        return vertices
    }

    private fun startPpe(camera: Fixture) {
        openRow(camera, 1)
        val state = records(1).state(camera.id, PPE)
        if (state == RUNNING) return
        if (state != STOPPED) blocked(1, "pipeline PPE Compliance của $TWO_SERVICES cần đang dừng hoặc đang chạy")
        val target = pipelineTarget(camera.record, PPE, 1)
        val stopped = requireConfig(STOPPED_LABEL)
        onTeardown("pipeline PPE của $TWO_SERVICES") {
            if (records(2).state(camera.id, PPE) != STOPPED) {
                openRow(camera, 2)
                command(management, target, PipelineAction.STOP, 10_000, RUNNING_LABEL, stopped, 2)
            }
        }
        command(management, target, PipelineAction.START, 30_000, stopped, RUNNING_LABEL, 1)
    }

    private fun startSession(pig: PigCountingPage, camera: Fixture, batch: String) {
        pig.fill(PigCountingPage.BATCH, batch)
        pig.fill(PigCountingPage.EXPECTED, "50")
        pig.choose(PigCountingPage.DIRECTION, PigCountingPage.INBOUND)
        assertTrue(pig.waitUntil { pig.enabled(PigCountingPage.START) }, "Bước 1: nút Start bật khi đã nhập đủ")
        onTeardown("phiên đếm của ca này") {
            if (sessionRunning(batch, 2)) endSession(openPig(camera, 2), camera, batch, 2)
        }
        pig.press(PigCountingPage.START)
        assertTrue(pig.waitUntil { pig.visible(PigCountingPage.RUNNING) && sessionRunning(batch, 1) }, "Bước 1: phiên đếm heo chạy")
        assertTrue(pig.waitUntil(30_000) { bothRunning(camera, batch) }, "Bước 1: hai dịch vụ cùng ở trạng thái đang chạy")
    }

    /** Dừng phiên bằng Reset: phiên chuyển Cancelled, không tính vào kết quả đếm. */
    private fun endSession(pig: PigCountingPage, camera: Fixture, batch: String, step: Int) {
        assertTrue(pig.waitUntil { pig.visible(PigCountingPage.RUNNING) && pig.value(PigCountingPage.BATCH) == batch },
            "Bước $step: trang hiện đúng phiên của ca này")
        pig.press(PigCountingPage.RESET)
        assertTrue(pig.waitUntil { pig.dialogOpen() } && pig.dialogText().let { batch in it && camera.id in it }, "Bước $step: hộp Reset của đúng phiên")
        pig.typeCode(batch)
        assertTrue(pig.waitUntil { pig.canConfirm() }, "Bước $step: nút xác nhận bật khi gõ đúng mã lô")
        pig.accept()
        assertTrue(pig.waitUntil { !pig.dialogOpen() && !sessionRunning(batch, step) }, "Bước $step: phiên đếm đã dừng")
    }

    private fun sessionRunning(batch: String, step: Int): Boolean {
        val result = PigCountingApiClient(tokenOf()).use { it.sessions(0) }
        assertEquals(200, result.status, "Bước $step: GET /api/pig-counting/sessions")
        val sessions = PigCountingSpec.batchSessions(result, batch)
        assertNotNull(sessions, "Bước $step: danh sách phiên đếm")
        return sessions.any { it.stopped == false }
    }

    private fun bothRunning(camera: Fixture, batch: String): Boolean = records(1).let { list ->
        list.state(camera.id, PPE) == RUNNING && list.state(camera.id, PIG_COUNTING) == RUNNING
    } && sessionRunning(batch, 1)

    /** Thời điểm lượt PPE mới nhất của camera; null khi nhật ký chưa có lượt nào. */
    private fun lastPpeResult(camera: Fixture, timeField: String): Instant? {
        val result = CameraApiClient(tokenOf()).use { it.ppeLog(camera.id) }
        assertEquals(200, result.status, "Bước 1: GET /api/pig-counting/ppe-events")
        return (CameraActivitySpec.times(result, timeField) ?: blocked(1, "$PPE_LOG_TIME không đọc được thời điểm trong nhật ký PPE")).maxOrNull()
    }

    /** Kéo đỉnh trái nhất của vùng PPE sang phải rồi lưu; cuối ca kéo về chỗ cũ. */
    private fun movePpeCorner(camera: Fixture) {
        val before = corners(openPpeZone(camera))
        val corner = before.minBy(Point::x)
        val moved = Point(corner.x + CORNER_SHIFT, corner.y)
        onTeardown("vùng PPE của $TWO_SERVICES") {
            if (!samePoints(before, corners(openPpeZone(camera)))) {
                assertTrue(samePoints(before, dragCorner(camera, moved, corner)), "Bước 2: vùng PPE về vị trí ban đầu")
            }
        }
        assertTrue(dragCorner(camera, corner, moved).any { distance(it, moved) <= TOLERANCE }, "Bước 2: vùng PPE mới đã lưu")
    }

    /** Kéo đỉnh gần [from] nhất tới [to], lưu, rồi mở lại hộp ở tab mới để đọc vùng đã lưu. */
    private fun dragCorner(camera: Fixture, from: Point, to: Point): List<Point> {
        val editor = openPpeZone(camera)
        editor.photo.drag(corners(editor).minBy { distance(it, from) }, to, touch = false) {}
        settle(editor, "/api/", editor::shape) { editor.click(ActiveZonePage.SAVE) }
        return corners(openPpeZone(camera))
    }

    private fun openPpeZone(camera: Fixture): ActiveZonePage {
        openNewTab()
        val ppe = CompatibilityPage()
        ppe.navigate(PPE_PATH)
        assertTrue(ppe.selectPpe(camera.zone, camera.label), "Bước 2: trang PPE Compliance có ${camera.key} trong danh sách camera Online")
        ppe.press(PPE_ZONE)
        return ActiveZonePage().also { editor ->
            assertTrue(editor.waitUntil { editor.count() >= 3 }, "Bước 2: hộp vùng PPE mở và có vùng đã vẽ")
        }
    }

    private fun corners(editor: ActiveZonePage): List<Point> = (0 until editor.count()).map(editor::center)

    private fun distance(a: Point, b: Point): Double = hypot(a.x - b.x, a.y - b.y)

    private fun samePoints(expected: List<Point>, actual: List<Point>): Boolean =
        expected.size == actual.size && expected.all { point -> actual.any { distance(it, point) <= TOLERANCE } }

    // ── Bước 3 tới 5 ──────────────────────────────────────────────────────────

    private fun checkOtherCamera() {
        val first = fixture(CAMERA_A, 3, PPE)
        val second = fixture(CAMERA_B, 3, PPE)
        val ids = setOf(first.id, second.id, EnvConfig.optional(TWO_SERVICES))
        if (ids.size != 3 || listOf(first, second).any { it.record.pipelines.orEmpty().none { p -> p.service == PPE && p.state == RUNNING } }) {
            blocked(3, "$CAMERA_A, $CAMERA_B cần khác nhau, khác $TWO_SERVICES và đang chạy PPE Compliance")
        }
        val stopped = requireConfig(STOPPED_LABEL)
        val frames = frameRequest(second)
        val targetA = pipelineTarget(first.record, PPE, 3)
        val targetB = pipelineTarget(second.record, PPE, 3)
        openRow(first, 3)
        openRow(second, 3)
        onTeardown("pipeline PPE của $CAMERA_A") {
            if (records(5).state(first.id, PPE) != RUNNING) {
                openRow(first, 5)
                command(management, targetA, PipelineAction.START, 30_000, stopped, RUNNING_LABEL, 5)
            }
        }
        command(management, targetA, PipelineAction.STOP, 10_000, RUNNING_LABEL, stopped, 3)
        assertKeepsProcessing(frames, targetB, 3)
        command(management, targetA, PipelineAction.START, 30_000, stopped, RUNNING_LABEL, 4)
        assertKeepsProcessing(frames, targetB, 4)
        val result = CameraApiClient(tokenOf()).use { it.list() }
        assertEquals(200, result.status, "Bước 5: GET /api/cameras?limit=500")
        val cameras = CameraListSpec.managementCameras(result)
        assertAll(
            { assertEquals(RUNNING, cameras.state(first.id, PPE), "Bước 5: pipeline của $CAMERA_A đang chạy") },
            { assertEquals(RUNNING, cameras.state(second.id, PPE), "Bước 5: pipeline của $CAMERA_B đang chạy") },
        )
    }

    /** Request đọc thời điểm xử lý khung hình của [camera]; dev chưa cung cấp thì ghi blocker, các phần khác của bước 3 tới 5 vẫn chạy. */
    private fun frameRequest(camera: Fixture): ApiCall? {
        val missing = listOf(FRAME_REQUEST, FRAME_TIME).filter { EnvConfig.optional(it) == null }
        if (missing.isNotEmpty()) {
            block("Bước 3, 4 cần dev cung cấp ${missing.joinToString()} để xem thời điểm xử lý khung hình của $CAMERA_B")
            return null
        }
        val call = confirmedCall(FRAME_REQUEST, 3, mapOf("cameraId" to camera.id), "cameraId")
        if (call.method != "GET") blocked(3, "$FRAME_REQUEST phải là GET")
        if (frameTime(call, 3) == null) blocked(3, "$FRAME_TIME không đọc được thời điểm xử lý khung hình")
        return call
    }

    private fun frameTime(call: ApiCall, step: Int): Instant? {
        val result = ConfiguredApiClient(tokenOf(), qaOrigin()).use { it.send(call) }
        assertEquals(200, result.status, "Bước $step: API thời điểm xử lý khung hình")
        return CameraActivitySpec.instantAt(result, requireConfig(FRAME_TIME))
    }

    private fun assertKeepsProcessing(frames: ApiCall?, target: PipelineTarget, step: Int) {
        if (frames != null) {
            val before = frameTime(frames, step)
            assertNotNull(before, "Bước $step: thời điểm xử lý khung hình của $CAMERA_B")
            assertTrue(management.waitUntil { frameTime(frames, step)?.isAfter(before) == true }, "Bước $step: $CAMERA_B tự xử lý tiếp khung hình mới")
        }
        assertTrue(management.serviceHasStatus(target, RUNNING_LABEL), "Bước $step: pipeline của $CAMERA_B vẫn Running")
    }

    // ── Dùng chung ────────────────────────────────────────────────────────────

    private fun fixture(key: String, step: Int, vararg services: String): Fixture {
        val id = EnvConfig.optional(key) ?: blocked(step, "cần dev cung cấp $key")
        val record = records(step).singleOrNull { it.identity == id }
        val name = record?.name
        val zone = record?.zone
        val assigned = record?.pipelines.orEmpty().map { it.service }
        if (record == null || name == null || zone == null || !record.reportedStatus.equals(ONLINE, true) || !assigned.containsAll(services.asList())) {
            blocked(step, "$key cần là camera Online đã gán ${services.joinToString()}")
        }
        return Fixture(key, id, zone, "$name ($id)", record)
    }

    private fun openRow(camera: Fixture, step: Int) {
        openList(management, step)
        assertTrue(management.waitUntil { management.hasCamera(camera.id) }, "Bước $step: trang đầu của bảng có ${camera.key}")
    }

    private companion object {
        const val CONFIRMED = "SF_CAM_TWO_SERVICES_CONFIRMED"
        const val TWO_SERVICES = "SF_CAM_TWO_SERVICES_ID"
        const val CAMERA_A = "SF_CAM_PPE_A_ID"
        const val CAMERA_B = "SF_CAM_PPE_B_ID"
        const val PPE_LOG_TIME = "SF_CAM_PPE_LOG_TIME_FIELD"
        const val FRAME_REQUEST = "SF_CAM_API_FRAME_TIME"
        const val FRAME_TIME = "SF_CAM_FRAME_TIME_PATH"
        const val STOPPED_LABEL = "SF_CAM_EN_STOPPED"
        const val PPE_PATH = "/applications/ppe-compliance"
        const val PPE_ZONE = "Work zone"
        const val COUNTING_ZONE = "Counting zone (ROI)"
        const val CLOSE = "Close"
        const val RUN_MINUTES = 10L
        const val CHECK_SECONDS = 10L
        const val CORNER_SHIFT = 40.0
        const val TOLERANCE = 3.0
    }
}
