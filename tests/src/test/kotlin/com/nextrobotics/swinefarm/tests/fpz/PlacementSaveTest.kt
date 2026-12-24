package com.nextrobotics.swinefarm.tests.fpz

import com.nextrobotics.swinefarm.api.client.ApiCall
import com.nextrobotics.swinefarm.api.client.ConfiguredApiClient
import com.nextrobotics.swinefarm.api.spec.FaceRoiSpec
import com.nextrobotics.swinefarm.api.spec.VehicleGateSpec.PipelineState
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.pages.face.FacePlacementZonePage.Action
import com.nextrobotics.swinefarm.pages.face.FaceVerificationPage.Button
import com.nextrobotics.swinefarm.pages.face.Zone
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

@Tag("TCFPZ")
class PlacementSaveTest : PlacementSupport() {
    @Test
    @Tag("TCFPZ_007") @Tag("E2ECase")
    @DisplayName("TCFPZ_007 Lưu riêng vùng camera A khi pipeline dừng, kiểm tra B và hoàn nguyên")
    fun TCFPZ_007() {
        requireDedicatedPipeline()
        val a = fixture()
        val b = faceCamera(null, "SF_TCFPZ_CAMERA_B")
        if (a.code == b.code) blocked(1, "cần hai camera khác nhau")
        val other = saved(b, 1)
        val initial = saved(a, 1)
        select(a, 2)
        val draft = prepare(initial, 2)
        val restore = protect(a, initial, false, 9)
        save(4)
        live(a, draft, 5)
        assertEquals(draft, open(6), "Bước 6: mở lại đúng vùng mới")
        close(6)
        checkZone(draft, saved(a, 7), 7)
        assertEquals(other, saved(b, 8), "Bước 8: B không đổi")
        restore()
    }

    @Test
    @Tag("TCFPZ_008") @Tag("E2ECase")
    @DisplayName("TCFPZ_008 Kiểm tra cảnh báo và vùng AI sau khi khởi động lại pipeline")
    fun TCFPZ_008() {
        requireDedicatedPipeline()
        requirePeople()
        val camera = fixture(true)
        val initial = saved(camera, 1)
        select(camera)
        val warning = EnvConfig.optional("SF_TCFPZ_WARNING") ?: blocked(2, "thiếu nội dung cảnh báo EN")
        if (shows(warning)) blocked(2, "cảnh báo có sẵn trước khi lưu")
        val draft = prepare(initial, 1)
        val restore = protect(camera, initial, true, 6)
        zonePage.click(Action.SAVE)
        assertTrue(face.waitUntil { shows(warning) }, "Bước 2: cảnh báo vẫn áp dụng vùng cũ")
        closed(2)
        checkZone(draft, saved(camera, 2), 2)
        live(camera, draft, 3)
        restart(camera, 4)
        running(camera, draft, 5)
        confirm(5, "new-region", listOf("Đối chứng trên camera QA bằng hai điểm chỉ thuộc từng oval. Chỉ xác nhận nếu AI nhận ở điểm mới và bỏ qua điểm cũ."))
        restore()
    }

    private fun prepare(initial: Zone, step: Int): Zone {
        val shown = open(step)
        checkZone(initial, shown, step)
        if (initial.corner.x > 94) blocked(step, "cần đủ chỗ dịch vùng 5 điểm %")
        return move(step + 1, shown)
    }

    private fun save(step: Int) {
        zonePage.click(Action.SAVE)
        closed(step)
    }

    private fun running(camera: FaceCamera, zone: Zone, step: Int) {
        assertTrue(face.waitUntil(startLimit()) { verification.runningFrame() != null }, "Bước $step: khung đang chạy")
        assertPaint(RUNNING_FRAME, verification.runningFrame()?.paint, "Bước $step: khung xanh")
        live(camera, zone, step)
    }

    private fun restart(camera: FaceCamera, step: Int) {
        if (step == 4) assertTrue(isRunning(camera, step), "Bước 4: vẫn đang chạy trước Stop")
        if (isRunning(camera, step)) {
            assertTrue(face.waitUntil { verification.button(Button.STOP)?.enabled == true }, "Bước $step: có thể tắt")
            verification.press(Button.STOP)
        }
        assertTrue(face.waitUntil(startLimit()) {
            pipeline(camera, step) == PipelineState.STOPPED && verification.runningFrame() == null &&
                verification.button(Button.START)?.enabled == true
        }, "Bước $step: đã tắt hẳn")
        issueStart { verification.press(Button.START) }
        assertTrue(face.waitUntil(startLimit()) { isRunning(camera, step) }, "Bước $step: đã chạy lại")
    }

    /** Hoàn nguyên qua UI trước, keepPipeline chạy sau cùng nếu nhánh khôi phục gặp lỗi. */
    private fun protect(camera: FaceCamera, original: Zone, running: Boolean, step: Int): () -> Unit {
        if (original.w < 4 || original.h < 4) blocked(step, "vùng quá nhỏ để kéo trả an toàn")
        requireState(camera, running, step)
        assertEquals(original, saved(camera, step), "Bước $step: vùng chưa đổi trước lần ghi")
        keepPipeline(camera, running)
        var done = false
        fun restore() {
            val stored = saved(camera, step)
            if (stored != original || running) {
                reopenAsAdmin()
                selectVerification(camera, step)
                if (stored != original) {
                    returnDraft(step, stored, original)
                    save(step)
                }
                assertEquals(original, saved(camera, step), "Bước $step: GET xác nhận hoàn nguyên")
                if (running) {
                    restart(camera, step)
                    running(camera, original, step)
                }
            }
            requireState(camera, running, step)
            done = true
            if (running) confirm(step, "original-region", listOf("Thử lại hai điểm sau hoàn nguyên. Chỉ xác nhận khi AI nhận ở điểm gốc và bỏ qua điểm chỉ thuộc vùng mới."))
        }
        onTeardown("vùng đặt mặt và trạng thái pipeline ban đầu") { if (!done) restore() }
        return ::restore
    }

    @Test
    @Tag("TCFPZ_010") @Tag("SecurityPermissionCase")
    @DisplayName("TCFPZ_010 Operator xem được vùng nhưng không mở hộp hay lưu qua API")
    fun TCFPZ_010() {
        requireDedicatedPipeline()
        requireDefaultOperator()
        val camera = fixture()
        val original = saved(camera, 1)
        select(camera, role = Role.OPERATOR)
        assertNotUsable(Button.PLACEMENT_ZONE, 2)
        verification.press(Button.PLACEMENT_ZONE)
        assertFalse(face.waitUntil(NO_OPEN_WINDOW) { zonePage.visibleDialog() }, "Bước 3: hộp không mở")
        live(camera, original, 4)
        val operator = browserToken(loginPage)
        assertEquals(original, saved(camera, 5, operator), "Bước 5: cùng vùng với Admin")
        val unit = scale ?: blocked(6, "thiếu đơn vị")
        val dx = when {
            original.corner.x <= 94 -> 5.0
            original.x >= 6 -> -5.0
            else -> blocked(6, "thiếu khoảng trống để dịch vùng")
        }
        val target = original.copy(x = original.x + dx)
        val template = EnvConfig.optional(SAVE_KEY) ?: blocked(6, "thiếu request lưu đã xác nhận")
        val format = ApiCall.parse(template)
        if (format == null || format.method == "GET" || !format.path.contains("{cameraId}") ||
            !camera.code.matches(SAFE_ID) || !format.path.matches(SAFE_PATH) || ".." in format.path ||
            !COORDINATES.all { format.body?.contains("{$it}") == true }) blocked(6, "request lưu chưa đủ camera và bốn trường")
        val args = COORDINATES.zip(target.values.map { (it * unit / 100).toString() }).toMap()
        val call = format.with(args + ("cameraId" to camera.code))
        val paths = fields ?: blocked(6, "thiếu đường dẫn trường vùng")
        val sent = FaceRoiSpec.payload(call.body.orEmpty(), paths, unit)
            ?: blocked(6, "cần mẫu JSON lưu cùng đường dẫn và đơn vị với GET")
        if (sent.zip(target.values).any { (a, b) -> kotlin.math.abs(a - b) > 0.000001 }) {
            blocked(6, "các trường của mẫu ghi không khớp vùng đích")
        }
        protect(camera, original, false, 7)
        val response = ConfiguredApiClient(operator).use { it.send(call) }
        assertEquals(403, response.status, "Bước 6: từ chối lưu")
        assertEquals(original, saved(camera, 7, operator), "Bước 7: vùng không đổi")
    }

    private companion object {
        const val SAVE_KEY = "SF_TCFPZ_API_SAVE"
        val SAFE_PATH = Regex("""/api/[a-zA-Z0-9_./-]*\{cameraId}[a-zA-Z0-9_./-]*""")
        val SAFE_ID = Regex("""[a-zA-Z0-9_-]+""")
        val COORDINATES = listOf("x", "y", "w", "h")
        val RUNNING_FRAME = listOf("#F0FDF4", "#016630", "#B9F8CF")
    }
}
