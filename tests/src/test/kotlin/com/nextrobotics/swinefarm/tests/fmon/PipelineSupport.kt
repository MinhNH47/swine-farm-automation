package com.nextrobotics.swinefarm.tests.fmon

import com.nextrobotics.swinefarm.api.spec.MonitoringSpec
import com.nextrobotics.swinefarm.api.spec.MonitoringSpec.SavedZone
import com.nextrobotics.swinefarm.api.spec.VehicleGateSpec
import com.nextrobotics.swinefarm.api.spec.VehicleGateSpec.PipelineState
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.base.BasePage
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.pages.face.Point
import com.nextrobotics.swinefarm.pages.fmon.ActiveZonePage
import com.nextrobotics.swinefarm.pages.fmon.MonitoringPage
import com.nextrobotics.swinefarm.tests.support.near
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.assertNotNull
import java.util.concurrent.TimeUnit

/** Ca bật, tắt pipeline hoặc đổi vùng hoạt động của camera giám sát, và phần trả camera về như ban đầu. */
abstract class PipelineSupport : PassSupport() {
    protected val zone = ActiveZonePage()

    /** Trạng thái sau lệnh bật, tắt cuối cùng của ca; null khi chưa gửi lệnh nào. */
    private var commanded: PipelineState? = null

    /** Vùng sau lần lưu cuối của ca có dấu hiệu gì; null khi chưa lưu lần nào. */
    private var zoneSaved: ((SavedZone) -> Boolean)? = null

    /** [corners] là vị trí các đỉnh trong hộp, tỉ lệ 0–1 của ảnh, để vẽ lại. */
    protected class OriginalZone(val saved: SavedZone, val corners: List<Point>)

    /** Camera giám sát có thể dùng chung nên chỉ đổi pipeline, vùng khi đã xác nhận dành riêng. Gọi trước lần đổi đầu tiên. */
    protected fun requireDedicatedPipeline() {
        if (!EnvConfig.boolean(DEDICATED, false)) blocked(1, "cần xác nhận SF_TCFMON_CAMERA_ID là camera QA dành riêng ($DEDICATED=true)")
        startLimit()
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

    /** null khi chưa đọc được hoặc pipeline đang chuyển trạng thái. */
    private fun pipelineState(): PipelineState? = readForRestore { api { state(code) } }?.let(VehicleGateSpec::pipelineState)
        ?.takeIf { it == PipelineState.RUNNING || it == PipelineState.STOPPED }

    /** Bấm Start Pipeline, chờ khung xanh trong thời gian khởi động tối đa; [during] được gọi liên tục trong lúc chờ. Gọi [keepStopped] trước. */
    protected fun startPipeline(step: Int, during: () -> Unit = {}) {
        commanded = PipelineState.RUNNING
        issueStart { view.press(MonitoringPage.START) }
        assertTrue(view.waitUntil(startLimit()) { during(); view.runningFrame() != null }, "Bước $step: pipeline chạy trong thời gian khởi động tối đa")
        assertTrue(poll(view, startRemaining()) { pipelineState() == PipelineState.RUNNING }, "Bước $step: API báo pipeline đang chạy")
    }

    protected fun stopPipeline(step: Int) {
        commanded = PipelineState.STOPPED
        view.press(MonitoringPage.STOP)
        assertTrue(view.waitUntil(startLimit()) { view.runningFrame() == null && view.buttonState(MonitoringPage.START)?.enabled == true },
            "Bước $step: khung xanh không còn, Start Pipeline bấm được")
        assertTrue(poll(view, startLimit()) { pipelineState() == PipelineState.STOPPED }, "Bước $step: API báo pipeline đã tắt")
    }

    /** Đăng ký trả pipeline về chưa chạy bằng phiên Admin riêng, không phụ thuộc bước test dừng. */
    protected fun keepStopped(camera: Camera) = onTeardown("pipeline Face Monitoring về chưa chạy") {
        val last = commanded ?: return@onTeardown
        val problem = putBack(
            PipelineState.STOPPED, startLimit(), settled = { it == last }, same = { a, b -> a == b }, read = ::pipelineState,
            poll = { limit, reached -> poll(restoreWindow, limit, reached) },
        ) {
            val admin = openForRestore(camera)
            assertTrue(admin.waitUntil(startLimit()) { admin.buttonState(MonitoringPage.STOP)?.enabled == true }, "Trả lại: nút Stop Pipeline bấm được")
            admin.press(MonitoringPage.STOP)
        }
        assertNull(problem, "Trả lại: pipeline Face Monitoring của $code")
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

    protected fun openZone(step: Int) = openZone(view, zone, "Bước $step")

    private fun openZone(on: MonitoringPage, dialog: ActiveZonePage, place: String) {
        on.draw()
        assertTrue(dialog.waitUntil(OPEN_LIMIT) { dialog.photo.loaded() && dialog.title(code) }, "$place: hộp Active zone mở đúng camera, có ảnh")
    }

    /**
     * Vùng đang lưu, đọc từ API và khớp hộp đang mở. Không đọc được, khai sai tên trường hoặc không vẽ lại được như cũ thì Blocked:
     * không coi là camera chưa có vùng rồi vẽ đè.
     */
    protected fun originalZone(step: Int): OriginalZone {
        val saved = MonitoringSpec.zone(assertOk(api { this.zone(code) }, step, "vùng Monitoring"))
            ?: blocked(step, "không đọc được các đỉnh của vùng đang lưu nên không được xóa hay vẽ đè")
        if (saved.corners.size < 3) blocked(step, "camera cần có sẵn vùng ít nhất 3 đỉnh")
        if (saved.anchor != "faceCenter" || saved.minFrames != 3) blocked(step, "vùng có anchor, minFrames khác mặc định, hộp không trả lại được")
        zone.waitUntil { zone.count() == saved.corners.size }
        val drawn = zone.corners() ?: blocked(step, "không đo được phần ảnh trong hộp")
        if (drawn.size != saved.corners.size || !sameCorners(saved, drawn)) blocked(step, "vùng trong hộp khác vùng của API")
        log.info("Vùng ban đầu của {}: {}", code, saved.corners)
        return OriginalZone(saved, drawn)
    }

    /** API ghi tọa độ theo tỉ lệ 0–1 hoặc phần trăm thì so từng đỉnh; theo pixel thì chưa biết cỡ khung nên chỉ so số đỉnh. */
    private fun sameCorners(saved: SavedZone, drawn: List<Point>): Boolean {
        val largest = saved.corners.flatten().max()
        val scale = if (largest <= 1) 1.0 else if (largest <= 100) 100.0 else return true
        return saved.corners.zip(drawn).all { (corner, point) ->
            near(corner[0] / scale, point.x, DRAW_GAP) && near(corner[1] / scale, point.y, DRAW_GAP)
        }
    }

    /** null khi chưa đọc được, [NO_ZONE] khi camera chưa có vùng. Chỉ dùng sau [originalZone], khi đã biết đọc đúng tên trường. */
    protected fun savedZone(): SavedZone? {
        val response = readForRestore { api { this.zone(code) }.let { if (it.status == 404) ApiResult(200, "{}") else it } } ?: return null
        return if (MonitoringSpec.isCleared(response)) NO_ZONE else MonitoringSpec.zone(response)
    }

    /** Đăng ký vẽ lại vùng ban đầu bằng phiên Admin riêng; chạy sau khi pipeline đã tắt. */
    protected fun keepZone(original: OriginalZone, camera: Camera) = onTeardown("vùng hoạt động về như ban đầu") {
        val last = zoneSaved ?: return@onTeardown
        val problem = putBack(
            original.saved, SAVE_LIMIT, settled = last, same = SavedZone::matches, read = ::savedZone,
            poll = { limit, reached -> poll(restoreWindow, limit, reached) },
        ) {
            val admin = openForRestore(camera)
            val dialog = restoreWindow.onSameTab { ActiveZonePage(tab = it) }
            openZone(admin, dialog, "Trả lại")
            drawAndSave(dialog, original.corners, "Trả lại")
        }
        assertNull(problem, "Trả lại: vùng hoạt động của $code, ban đầu ${original.saved.corners}")
    }

    /** Xóa vùng trong hộp đang mở và lưu. */
    protected fun clearZone(step: Int) {
        zone.click(ActiveZonePage.CLEAR)
        assertEquals(0, zone.count(), "Bước $step: Clear zone xóa hết đỉnh")
        zoneSaved = { it == NO_ZONE }
        save(zone, "Bước $step")
        assertTrue(poll(view, SAVE_LIMIT) { savedZone() == NO_ZONE }, "Bước $step: API không còn vùng")
    }

    /** Vẽ [corners] trong hộp đang mở và lưu; API phải ghi đủ đỉnh, khớp [expected] khi có. */
    protected fun saveZone(corners: List<Point>, step: Int, expected: SavedZone? = null) {
        val saved = { now: SavedZone -> if (expected != null) expected.matches(now) else now.corners.size == corners.size && sameCorners(now, corners) }
        zoneSaved = saved
        drawAndSave(zone, corners, "Bước $step")
        assertTrue(poll(view, SAVE_LIMIT) { savedZone()?.let(saved) == true }, "Bước $step: API ghi đúng vùng vừa vẽ")
    }

    private fun drawAndSave(dialog: ActiveZonePage, corners: List<Point>, place: String) {
        if (dialog.count() > 0) dialog.click(ActiveZonePage.CLEAR)
        corners.forEach { corner ->
            val target = dialog.point(corner.x, corner.y)
            assertNotNull(target, "$place: đo được phần ảnh trong hộp")
            dialog.add(target)
        }
        assertEquals(corners.size, dialog.count(), "$place: số đỉnh vừa vẽ")
        save(dialog, place)
    }

    private fun save(dialog: ActiveZonePage, place: String) {
        assertTrue(dialog.waitUntil { dialog.state(ActiveZonePage.SAVE)?.enabled == true }, "$place: Save zone bấm được")
        dialog.click(ActiveZonePage.SAVE)
        assertTrue(dialog.waitUntil(SAVE_LIMIT) { !dialog.photo.visibleDialog() }, "$place: lưu xong, hộp đóng")
    }

    protected companion object {
        val NO_ZONE = SavedZone(emptyList(), null, null)
        private const val DEDICATED = "SF_TCFMON_PIPELINE_DEDICATED"
        private const val SAVE_LIMIT = 10_000L

        /** Sai số vị trí đỉnh do bấm chuột và làm tròn, theo tỉ lệ khung hình. */
        private const val DRAW_GAP = 0.02
    }
}
