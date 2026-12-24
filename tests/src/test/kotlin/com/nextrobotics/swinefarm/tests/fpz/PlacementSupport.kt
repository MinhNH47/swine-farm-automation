package com.nextrobotics.swinefarm.tests.fpz

import com.nextrobotics.swinefarm.api.client.CameraApiClient
import com.nextrobotics.swinefarm.api.spec.FaceRoiSpec
import com.nextrobotics.swinefarm.api.spec.VehicleGateSpec.PipelineState
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.pages.face.FaceAccessPage.Tab
import com.nextrobotics.swinefarm.pages.face.FacePlacementZonePage
import com.nextrobotics.swinefarm.pages.face.FacePlacementZonePage.Action
import com.nextrobotics.swinefarm.pages.face.FacePlacementZonePage.Drawing
import com.nextrobotics.swinefarm.pages.face.FaceVerificationPage.Button
import com.nextrobotics.swinefarm.pages.face.Point
import com.nextrobotics.swinefarm.pages.face.Zone
import com.nextrobotics.swinefarm.tests.face.FacePassSupport
import com.nextrobotics.swinefarm.tests.support.near
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.assertNotNull

abstract class PlacementSupport : FacePassSupport() {
    protected val zonePage = FacePlacementZonePage()
    protected val scale get() = EnvConfig.optional("SF_TCFPZ_SCALE")?.toDoubleOrNull()
    protected val fields get() = EnvConfig.optional("SF_TCFACE_ROI_FIELDS")?.split('|')?.map(String::trim)

    protected fun fixture(running: Boolean = false): FaceCamera {
        qaOrigin()
        val camera = faceCamera(running)
        requireState(camera, running, 1)
        return camera
    }

    protected fun requireState(camera: FaceCamera, running: Boolean, step: Int) {
        if (pipeline(camera, step) != if (running) PipelineState.RUNNING else PipelineState.STOPPED) {
            blocked(step, "pipeline chưa ở đúng trạng thái ổn định")
        }
    }

    protected fun select(camera: FaceCamera, step: Int = 1, role: Role = Role.SYSTEM_ADMIN) {
        openModule(role, step)
        selectVerification(camera, step)
    }

    protected fun selectVerification(camera: FaceCamera, step: Int) {
        if (!verification.waitForSetup(1_500)) {
            assertTrue(face.waitUntil { face.shows(Tab.VERIFICATION.en) }, "Bước $step: có tab Face Verification")
            face.openTab(Tab.VERIFICATION)
        }
        chooseCamera(camera, step)
        // QA có thể lấy ảnh từ video vừa giải mã. Vẫn thử mở nếu không có live để kiểm nguồn preview.
        verification.waitForLiveVideo(OPEN_LIMIT)
        assertTrue(face.waitUntil { verification.button(Button.PLACEMENT_ZONE) != null }, "Bước $step: có nút mở vùng")
    }

    protected fun saved(camera: FaceCamera, step: Int, token: String = tokenOf()): Zone {
        val names = fields ?: blocked(step, "thiếu SF_TCFACE_ROI_FIELDS")
        val unit = scale ?: blocked(step, "thiếu SF_TCFPZ_SCALE")
        val result = assertOk(CameraApiClient(token).use { it.faceRoi(camera.code) }, step, "GET face-roi")
        return Zone.from(FaceRoiSpec.percentages(result, names, unit)
            ?: blocked(step, "thiếu đường dẫn hoặc đơn vị vùng hợp lệ trong GET face-roi"))
    }

    protected fun open(step: Int, touch: Boolean = false): Zone {
        if (touch) zonePage.tapLauncher() else verification.press(Button.PLACEMENT_ZONE)
        return opened(step)
    }

    protected fun opened(step: Int): Zone {
        assertTrue(face.waitUntil(OPEN_LIMIT) { zonePage.visibleDialog() }, "Bước $step: hộp mở")
        if (zonePage.hasCanvas() && !zonePage.loaded()) blocked(step, "cần đối chứng ảnh canvas")
        assertTrue(face.waitUntil(OPEN_LIMIT) { zonePage.loaded() }, "Bước $step: ảnh đã tải")
        return measured(step)
    }

    protected fun close(step: Int, cross: Boolean = false, touch: Boolean = false) {
        if (cross) zonePage.dismissX() else zonePage.click(Action.CLOSE, touch)
        closed(step)
    }

    protected fun closed(step: Int) =
        assertTrue(face.waitUntil { !zonePage.visibleDialog() }, "Bước $step: hộp đóng")

    protected fun checkZone(expected: Zone, actual: Zone, step: Int, tolerance: Double = 0.051) {
        assertTrue(expected.values.zip(actual.values).all { (e, a) -> near(a, e, tolerance) },
            "Bước $step: vùng mong đợi $expected, thực tế $actual, sai số $tolerance điểm %")
    }

    private fun geometry(step: Int): Drawing {
        val drawing = zonePage.drawing() ?: blocked(step, "không đo được phần ảnh thực")
        if (drawing.frames.isEmpty() && zonePage.hasCanvas()) blocked(step, "cần đối chứng hình học canvas")
        assertEquals(1, drawing.frames.size, "Bước $step: đúng một khung")
        assertEquals(1, drawing.ovals.size, "Bước $step: đúng một oval")
        assertEquals(8, drawing.handles.size, "Bước $step: tám điểm kéo")
        return drawing
    }

    protected fun measured(step: Int, expected: Zone? = null): Zone {
        val d = geometry(step)
        val frame = d.frames.single()
        val region = frame.relativeTo(d.image)
        val label = Zone.parse(d.label)
        assertNotNull(label, "Bước $step: Position và Size có một số thập phân")
        assertTrue(region.x >= -0.1 && region.y >= -0.1 && region.corner.x <= 100.1 && region.corner.y <= 100.1 &&
            frame.w > 6 && frame.h > 6, "Bước $step: vùng trong ảnh")
        assertTrue(zonePage.ovalOutline(), "Bước $step: ellipse hoặc bốn góc bo 50%, có viền nét đứt nhìn thấy")
        val oval = d.ovals.single()
        assertTrue(frame.values.zip(oval.values).all { (a, b) -> near(a, b, 1.5) }, "Bước $step: oval nội tiếp khung")
        assertTrue(frame.grips.all { grip ->
            d.handles.count { near(it.x, grip.x, 1.5) && near(it.y, grip.y, 1.5) } == 1
        }, "Bước $step: bốn góc và bốn trung điểm")
        val tolerance = 100 / minOf(d.image.w, d.image.h) + 0.051
        if (tolerance > 1) blocked(step, "ảnh quá nhỏ để phân biệt thao tác")
        checkZone(region, label, step, tolerance)
        if (expected != null) {
            checkZone(expected, region, step, tolerance)
            checkZone(expected, label, step, tolerance)
        }
        return label
    }

    protected fun drag(step: Int, from: Point, dx: Double, dy: Double, target: Zone, touch: Boolean = false,
                       heldStep: Int? = null): Zone {
        val image = geometry(step).image
        if (target.x < 0 || target.y < 0 || target.corner.x > 100 || target.corner.y > 100 ||
            target.w < 4 || target.h < 4) blocked(step, "fixture thiếu chỗ kéo đủ khoảng cách")
        val end = Point(from.x + dx * image.w / 100, from.y + dy * image.h / 100)
        zonePage.drag(from, end, touch) { if (heldStep != null) measured(heldStep, target) }
        return measured(step, target)
    }

    protected fun move(step: Int, old: Zone, dx: Double = 5.0, dy: Double = 0.0, touch: Boolean = false,
                       heldStep: Int? = null): Zone {
        val next = drag(step, geometry(step).frames.single().center, dx, dy, old.copy(x = old.x + dx, y = old.y + dy), touch, heldStep)
        assertEquals(old.w to old.h, next.w to next.h, "Bước $step: giữ kích thước")
        if (dx == 0.0) assertEquals(old.x, next.x, "Bước $step: giữ trái")
        if (dy == 0.0) assertEquals(old.y, next.y, "Bước $step: giữ trên")
        return next
    }

    /** Thu gọn trước khi dịch để không đụng biên, sau đó kéo góc ra đúng kích thước gốc. */
    protected fun returnDraft(step: Int, stored: Zone, original: Zone) {
        checkZone(stored, open(step), step)
        var current = stored
        fun resize(w: Double, h: Double) {
            if (current.w == w && current.h == h) return
            val target = current.copy(w = w, h = h)
            drag(step, geometry(step).frames.single().corner, w - current.w, h - current.h, target)
            current = target
        }
        resize(minOf(stored.w, original.w), minOf(stored.h, original.h))
        if (stored.x != original.x || stored.y != original.y) {
            val target = current.copy(x = original.x, y = original.y)
            drag(step, geometry(step).frames.single().center, original.x - stored.x, original.y - stored.y, target)
            current = target
        }
        resize(original.w, original.h)
        checkZone(original, measured(step), step)
    }

    protected fun grow(step: Int, old: Zone, touch: Boolean = false): Zone {
        val next = drag(step, geometry(step).frames.single().corner, 5.0, 5.0, old.copy(w = old.w + 5, h = old.h + 5), touch)
        assertEquals(old.x to old.y, next.x to next.y, "Bước $step: giữ góc trên trái")
        return next
    }

    protected fun redraw(old: Zone) {
        val d = geometry(3)
        val frame = d.frames.single()
        val resized = drag(3, Point(frame.x, frame.center.y), 5.0, 0.0, old.copy(x = old.x + 5, w = old.w - 5))
        assertEquals(old.y to old.h, resized.y to resized.h, "Bước 3: giữ trên và cao")
        val image = d.image
        val start = listOf(3.0, 97.0).flatMap { x -> listOf(Point(x, 3.0), Point(x, 97.0)) }.firstOrNull {
            it.x < resized.x - 3 || it.x > resized.corner.x + 3 || it.y < resized.y - 3 || it.y > resized.corner.y + 3
        } ?: blocked(4, "thiếu vùng trống để vẽ")
        val dx = if (start.x < 50) 30.0 else -30.0
        val dy = if (start.y < 50) 30.0 else -30.0
        drag(4, Point(image.x + start.x * image.w / 100, image.y + start.y * image.h / 100), dx, dy,
            Zone(minOf(start.x, start.x + dx), minOf(start.y, start.y + dy), 30.0, 30.0))
        measured(5)
    }

    protected fun live(camera: FaceCamera, expected: Zone, step: Int) {
        assertTrue(verification.waitForLiveVideo(OPEN_LIMIT) && verification.showsCamera(camera.code), "Bước $step: live đúng camera")
        val guide = verification.guide()
        assertNotNull(guide, "Bước $step: có oval trực tiếp")
        assertColor("#FFFFFF", guide.stroke, "Bước $step: oval trắng")
        checkZone(expected, Zone(guide.x * 100, guide.y * 100, guide.width * 100, guide.height * 100), step, 0.5)
    }
}
