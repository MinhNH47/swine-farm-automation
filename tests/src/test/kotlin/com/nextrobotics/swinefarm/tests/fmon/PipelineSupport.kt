package com.nextrobotics.swinefarm.tests.fmon

import com.nextrobotics.swinefarm.api.client.MonitoringClient
import com.nextrobotics.swinefarm.api.spec.MonitoringSpec
import com.nextrobotics.swinefarm.api.spec.MonitoringSpec.SavedZone
import com.nextrobotics.swinefarm.api.spec.VehicleGateSpec
import com.nextrobotics.swinefarm.api.spec.VehicleGateSpec.PipelineState
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.base.BasePage
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.pages.face.Point
import com.nextrobotics.swinefarm.pages.face.Zone
import com.nextrobotics.swinefarm.pages.fmon.ActiveZonePage
import com.nextrobotics.swinefarm.pages.fmon.MonitoringPage
import com.nextrobotics.swinefarm.tests.support.SentCommand
import com.nextrobotics.swinefarm.tests.support.near
import com.nextrobotics.swinefarm.tests.support.restoreState
import com.nextrobotics.swinefarm.tests.support.retryRestore
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.assertNotNull
import java.util.concurrent.TimeUnit

/** Ca bật, tắt pipeline hoặc đổi vùng hoạt động của camera giám sát, và phần trả camera về như ban đầu. */
abstract class PipelineSupport : PassSupport() {

    /** Trạng thái sau lệnh bật, tắt cuối cùng của ca; null khi chưa gửi lệnh nào. */
    private var commanded: PipelineState? = null

    /** Nhận ra vùng của lần bấm Save zone cuối; null khi chưa bấm lần nào. */
    private var zoneSaved: ((SavedZone) -> Boolean)? = null

    /** [corners] là vị trí các đỉnh trong hộp, tỉ lệ 0–1 của ảnh, để vẽ lại. */
    protected class OriginalZone(val saved: SavedZone, val corners: List<Point>)

    /** Camera giám sát có thể dùng chung nên chỉ đổi pipeline, vùng khi đã xác nhận dành riêng. Gọi trước lần đổi đầu tiên. */
    protected fun requireDedicatedPipeline() {
        if (!EnvConfig.boolean(DEDICATED, false)) blocked(1, "cần xác nhận SF_TCFMON_CAMERA_ID là camera QA dành riêng ($DEDICATED=true)")
    }

    /** Hỏi API mỗi giây tới khi [reached] hoặc hết [limitMs]. */
    private fun poll(on: BasePage, limitMs: Long, reached: () -> Boolean): Boolean {
        var next = System.nanoTime()
        return on.waitUntil(limitMs) {
            if (System.nanoTime() < next) return@waitUntil false
            reached().also { next = System.nanoTime() + TimeUnit.SECONDS.toNanos(1) }
        }
    }

    // ── Pipeline ──────────────────────────────────────────────────────────────

    /** Đọc bằng token Admin, để ca của Operator cũng theo dõi và trả lại được. null khi chưa đọc được hoặc pipeline đang chuyển trạng thái. */
    private fun pipelineState(): PipelineState? = readForRestore { asAdmin { state(code) } }?.let(VehicleGateSpec::pipelineState)
        ?.takeIf { it == PipelineState.RUNNING || it == PipelineState.STOPPED }

    private fun <T> asAdmin(call: MonitoringClient.() -> T): T = MonitoringClient(tokenOf()).use(call)

    /** Bấm Start Pipeline, chờ khung xanh trong thời gian khởi động tối đa; [during] được gọi liên tục trong lúc chờ. Gọi [keepStopped] trước. */
    protected fun startPipeline(step: Int, during: () -> Unit = {}) {
        commanded = PipelineState.RUNNING
        issueStart { view.press(MonitoringPage.START) }
        assertTrue(view.waitUntil(startLimit()) { during(); view.isWatching() }, "Bước $step: pipeline chạy trong thời gian khởi động tối đa")
        assertTrue(poll(view, startRemaining()) { pipelineState() == PipelineState.RUNNING }, "Bước $step: API báo pipeline đang chạy")
    }

    /**
     * [act] là lệnh bật phải bị từ chối. Pipeline đang khởi động vẫn trả "chưa chạy" nên theo dõi hết thời gian khởi động (PB-137).
     * Ghi lệnh trước khi gửi: lỡ bật được thì bước trả lại của [keepStopped] tắt.
     */
    protected fun assertNotStarted(step: Int, what: String, act: () -> Unit) {
        val limit = startLimit()
        val previous = commanded
        commanded = PipelineState.RUNNING
        issueStart(act)
        assertFalse(poll(view, limit) { pipelineState() == PipelineState.RUNNING }, "Bước $step: $what thì pipeline không bật")
        assertTrue(poll(view, OPEN_LIMIT) { pipelineState() == PipelineState.STOPPED }, "Bước $step: API báo pipeline vẫn chưa chạy")
        commanded = previous
    }

    protected fun stopPipeline(step: Int) {
        commanded = PipelineState.STOPPED
        controls.stop("Bước $step", startLimit())
        assertTrue(poll(view, startLimit()) { pipelineState() == PipelineState.STOPPED }, "Bước $step: API báo pipeline đã tắt")
    }

    /** Đăng ký trả pipeline về chưa chạy bằng phiên Admin riêng, không phụ thuộc bước test dừng. Gọi trước lệnh bật đầu tiên. */
    protected fun keepStopped(camera: Camera) {
        val limit = startLimit()
        onTeardown("pipeline Face Monitoring về chưa chạy") {
            val last = commanded ?: return@onTeardown
            val problem = restoreState(
                SentCommand(PipelineState.STOPPED.name, limit), SentCommand(last.name, limit), { pipelineState()?.name },
                { limitMs, reached -> poll(restoreWindow, limitMs, reached) },
            ) {
                val admin = openForRestore(camera)
                assertTrue(admin.waitUntil(limit) { admin.buttonState(MonitoringPage.STOP)?.enabled == true }, "Trả lại: nút Stop Pipeline bấm được")
                admin.press(MonitoringPage.STOP)
            }
            assertNull(problem, "Trả lại: pipeline Face Monitoring của $code")
        }
    }

    private fun openForRestore(camera: Camera): MonitoringPage {
        val admin = restoreWindow.onSameTab(::MonitoringPage)
        admin.navigate(MonitoringPage.PATH)
        assertTrue(admin.waitForTitle(MonitoringPage.TITLE, OPEN_LIMIT), "Trả lại: mở trang Face Monitoring")
        // Camera đang chạy được trang tự chọn; không thì chọn lại như người dùng.
        if (!admin.waitUntil(LIVE_LIMIT) { admin.selected(MonitoringPage.CAMERA) == camera.label }) {
            admin.choose(MonitoringPage.ZONE, camera.zone)
            assertTrue(admin.waitUntil { camera.label in admin.options(MonitoringPage.CAMERA) }, "Trả lại: có camera trong Zone")
            admin.choose(MonitoringPage.CAMERA, camera.label)
        }
        return admin
    }

    // ── Vùng hoạt động ────────────────────────────────────────────────────────

    /**
     * Vùng đang lưu, đọc từ API và khớp hộp đang mở. Không đọc được, khai sai tên trường hoặc không vẽ lại được như cũ thì Blocked:
     * không coi là camera chưa có vùng rồi vẽ đè. Hộp còn mở, đang có bản vẽ lại của vùng ban đầu, chưa lưu gì.
     */
    protected fun originalZone(step: Int): OriginalZone {
        val response = api { this.zone(code) }
        if (response.status == 404) blocked(step, "camera chưa có vùng hoạt động, cần camera đã lưu sẵn vùng")
        val saved = MonitoringSpec.zone(assertOk(response, step, "vùng Monitoring"))
            ?: blocked(step, "không đọc được các đỉnh của vùng đang lưu nên không được xóa hay vẽ đè")
        if (saved.corners.size < 3) blocked(step, "camera cần có sẵn vùng ít nhất 3 đỉnh")
        if (saved.anchor != ANCHOR || saved.minFrames != MIN_FRAMES) blocked(step, "vùng có anchor, minFrames khác mặc định, hộp không trả lại được")
        val drawn = controls.corners() ?: blocked(step, "không đo được vùng trong hộp")
        if (drawn.size != saved.corners.size || saved.points()?.let { sameCorners(it, drawn) } == false) blocked(step, "vùng trong hộp khác vùng của API")
        // Vẽ thử khi chưa lưu gì: đỉnh sát mép ảnh hoặc sát nhau có thể không vẽ lại được.
        controls.draw(drawn)?.let { blocked(step, "không vẽ lại được vùng ban đầu nên không được xóa: $it") }
        log.info("Vùng ban đầu của {}: {}", code, saved.corners)
        return OriginalZone(saved, drawn)
    }

    /** null khi chưa đọc được, [NO_ZONE] khi camera chưa có vùng. Chỉ dùng sau [originalZone], khi đã biết đọc đúng tên trường. */
    protected fun savedZone(): SavedZone? {
        val response = readForRestore { api { this.zone(code) }.let { if (it.status == 404) ApiResult(200, "{}") else it } } ?: return null
        return if (MonitoringSpec.isCleared(response)) NO_ZONE else MonitoringSpec.zone(response)
    }

    /** Khối trực tiếp vẽ nét đứt đúng màu một vùng có khung bao thỏa [isExpected], theo tỉ lệ 0–1 của video. */
    protected fun assertOutline(step: Int, what: String, isExpected: (Zone) -> Boolean) = assertTrue(
        view.waitUntil(OPEN_LIMIT) { video.outline()?.let { it.dashed && isExpected(it.box) } == true },
        "Bước $step: khối trực tiếp vẽ nét đứt $what",
    )

    /** Khung bao vùng đang lưu trên khối trực tiếp, đọc trước khi đổi vùng. */
    protected fun outlineBox(step: Int): Zone {
        view.waitUntil(OPEN_LIMIT) { video.outline() != null }
        val outline = video.outline()
        assertNotNull(outline, "Bước $step: khối trực tiếp hiện vùng đang lưu")
        return outline.box
    }

    protected fun isSameBox(a: Zone, b: Zone): Boolean = a.values.zip(b.values).all { (x, y) -> near(x, y, BOX_GAP) }

    /** Đăng ký vẽ lại vùng ban đầu bằng phiên Admin riêng; đăng ký trước [keepStopped] thì chạy sau khi pipeline đã tắt. */
    protected fun keepZone(original: OriginalZone, camera: Camera) = onTeardown("vùng hoạt động về như ban đầu") {
        // Mỗi lần làm lại đều đọc vùng đang lưu trước khi vẽ.
        if (zoneSaved != null) retryRestore(RESTORE_TIMES, log) { redrawOriginal(original, camera) }
    }

    private fun redrawOriginal(original: OriginalZone, camera: Camera) {
        val last = zoneSaved ?: return
        val problem = restoreZone(original.saved, last, ::savedZone, { limitMs, reached -> poll(restoreWindow, limitMs, reached) }) {
            val admin = openForRestore(camera)
            val editor = MonitoringControls(admin, restoreWindow.onSameTab { ActiveZonePage(tab = it) }, code)
            openZone(admin, editor, "Trả lại")
            assertNull(editor.draw(original.corners), "Trả lại: vẽ lại vùng ban đầu")
            zoneSaved = original.saved::matches
            editor.save("Trả lại")
        }
        assertNull(problem, "Trả lại: vùng hoạt động của $code, ban đầu ${original.saved.corners}")
    }

    /** Xóa vùng trong hộp đang mở và lưu. */
    protected fun clearZone(step: Int) {
        assertNull(controls.draw(emptyList()), "Bước $step: Clear zone xóa hết đỉnh")
        save(step) { it == NO_ZONE }
    }

    /** Vẽ [corners] trong hộp đang mở và lưu; API phải ghi đủ đỉnh, đúng chỗ, khớp [expected] khi có. */
    protected fun saveZone(corners: List<Point>, step: Int, expected: SavedZone? = null) {
        assertNull(controls.draw(corners), "Bước $step: vẽ vùng ${corners.size} đỉnh")
        save(step) { now ->
            if (expected != null) expected.matches(now) else now.corners.size == corners.size && now.points()?.let { sameCorners(corners, it) } != false
        }
    }

    private fun save(step: Int, saved: (SavedZone) -> Boolean) {
        // Ghi trước khi bấm: lệnh lưu báo lỗi vẫn có thể đã tới server.
        zoneSaved = saved
        controls.save("Bước $step")
        assertTrue(poll(view, SAVE_LIMIT) { savedZone()?.let(saved) == true }, "Bước $step: API ghi đúng vùng vừa lưu")
    }

    protected companion object {
        val NO_ZONE = SavedZone(emptyList(), null, null)

        /** 4 đỉnh trong nửa trái, nửa phải khung hình, theo tỉ lệ khung hình. */
        val LEFT_HALF = listOf(Point(.05, .1), Point(.45, .1), Point(.45, .9), Point(.05, .9))
        val RIGHT_HALF = LEFT_HALF.map { Point(it.x + HALF, it.y) }
        private const val DEDICATED = "SF_TCFMON_PIPELINE_DEDICATED"
        private const val RESTORE_TIMES = 3
        private const val BOX_GAP = 0.02
    }
}
