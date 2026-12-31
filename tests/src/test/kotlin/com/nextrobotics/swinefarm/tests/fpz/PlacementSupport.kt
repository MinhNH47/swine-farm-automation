package com.nextrobotics.swinefarm.tests.fpz

import com.nextrobotics.swinefarm.api.spec.VehicleGateSpec.PipelineState
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.pages.face.FaceAccessPage.Tab
import com.nextrobotics.swinefarm.pages.face.FacePlacementZonePage
import com.nextrobotics.swinefarm.pages.face.FacePlacementZonePage.Action
import com.nextrobotics.swinefarm.pages.face.FacePlacementZonePage.Drawing
import com.nextrobotics.swinefarm.pages.face.FaceScreenPage.Guide
import com.nextrobotics.swinefarm.pages.face.FaceVerificationPage.Button
import com.nextrobotics.swinefarm.pages.face.Point
import com.nextrobotics.swinefarm.pages.face.Zone
import com.nextrobotics.swinefarm.tests.face.FacePassSupport
import com.nextrobotics.swinefarm.tests.support.FaceZones
import com.nextrobotics.swinefarm.tests.support.near
import com.nextrobotics.swinefarm.tests.support.settled
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.assertNotNull
import org.opentest4j.TestAbortedException

abstract class PlacementSupport : FacePassSupport() {
    protected val zonePage = FacePlacementZonePage()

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

    /**
     * Vùng đặt mặt riêng đang lưu của [camera] ở đầu ca. Chưa có vùng thì Blocked, ca không tự vẽ.
     * Vùng phủ cả khung hình là chưa đặt vùng.
     */
    protected fun savedZone(camera: FaceCamera): Zone {
        val zone = FaceZones.requireSaved(camera.code, referenceCameras(camera), tokenOf(), 1)
        if (zone.isFullFrame) blocked(1, "vùng đang lưu của ${camera.code} phủ cả khung hình, chưa có vùng đặt mặt riêng")
        return zone
    }

    /** Các camera FaceID khác đã khai, dùng để biết tên trường vùng có đúng không. */
    protected fun referenceCameras(camera: FaceCamera): List<String> =
        listOfNotNull(EnvConfig.optional(CAMERA_KEY), EnvConfig.optional(SECOND_CAMERA)) - camera.code

    /** Vùng trên API sau khi đầu ca đã đọc được vùng. Lúc này thiếu trường hoặc sai số liệu là web làm mất vùng, không phải thiếu cấu hình. */
    protected fun zoneNow(camera: FaceCamera, step: Int, token: String = tokenOf()): Zone {
        val zone = try {
            FaceZones.readIfSaved(camera.code, token, step)
        } catch (e: TestAbortedException) {
            log.info("Vùng của camera không còn hợp lệ: {}", e.message)
            null
        }
        assertNotNull(zone, "Bước $step: API còn vùng hợp lệ của ${camera.code}")
        return zone
    }

    protected fun open(step: Int): Zone {
        verification.press(Button.PLACEMENT_ZONE)
        return opened(step)
    }

    protected fun opened(step: Int): Zone {
        assertTrue(face.waitUntil(OPEN_LIMIT) { zonePage.visibleDialog() }, "Bước $step: hộp mở")
        if (zonePage.hasCanvas() && !zonePage.loaded()) blocked(step, "cần đối chứng ảnh canvas")
        assertTrue(face.waitUntil(OPEN_LIMIT) { zonePage.loaded() }, "Bước $step: ảnh đã tải")
        // Vùng đang lưu có thể về sau ảnh: đọc hoặc kéo sớm thì gặp vùng tạm, sau đó bị vùng vừa tải ghi đè.
        assertNotNull(
            face.settled(ZONE_STILL, OPEN_LIMIT, ready = { allAnswered("/api/cameras/") }, read = zonePage::labelled),
            "Bước $step: nhãn vùng đã lưu ổn định sau khi tải",
        )
        return measured(step)
    }

    protected fun close(step: Int, cross: Boolean = false) {
        if (cross) zonePage.dismissX() else zonePage.click(Action.CLOSE)
        closed(step)
    }

    protected fun closed(step: Int) =
        assertTrue(face.waitUntil { !zonePage.visibleDialog() }, "Bước $step: hộp đóng")

    protected fun checkZone(expected: Zone, actual: Zone, step: Int, tolerance: Double = LABEL_TOLERANCE) {
        assertTrue(sameZone(expected, actual, tolerance),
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
        // Số và khung vẽ lại sau thao tác chuột, không nhất thiết trong cùng một khung hình.
        if (expected != null) face.waitUntil(REDRAW) { zonePage.labelled()?.let { sameZone(expected, it, 1.0) } == true }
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
        val tolerance = 100 / minOf(d.image.w, d.image.h) + LABEL_TOLERANCE
        if (tolerance > 1) blocked(step, "ảnh quá nhỏ để phân biệt thao tác")
        checkZone(region, label, step, tolerance)
        if (expected != null) {
            checkZone(expected, region, step, tolerance)
            checkZone(expected, label, step, tolerance)
        }
        return label
    }

    protected fun drag(step: Int, from: Point, dx: Double, dy: Double, target: Zone, heldStep: Int? = null): Zone {
        val image = geometry(step).image
        if (target.x < 0 || target.y < 0 || target.corner.x > 100 || target.corner.y > 100 ||
            target.w < 4 || target.h < 4) blocked(step, "fixture thiếu chỗ kéo đủ khoảng cách")
        val end = Point(from.x + dx * image.w / 100, from.y + dy * image.h / 100)
        zonePage.drag(from, end) { if (heldStep != null) measured(heldStep, target) }
        return measured(step, target)
    }

    protected fun move(step: Int, old: Zone, dx: Double = 5.0, dy: Double = 0.0, heldStep: Int? = null): Zone {
        val next = drag(step, geometry(step).frames.single().center, dx, dy, old.copy(x = old.x + dx, y = old.y + dy), heldStep)
        assertEquals(old.w to old.h, next.w to next.h, "Bước $step: giữ kích thước")
        if (dx == 0.0) assertEquals(old.x, next.x, "Bước $step: giữ trái")
        if (dy == 0.0) assertEquals(old.y, next.y, "Bước $step: giữ trên")
        return next
    }

    /** Mở hộp và kéo vùng về [original], chưa lưu. Trả vùng đang hiện, lệch [original] không quá 1 px của ảnh. */
    protected fun returnDraft(step: Int, original: Zone): Zone {
        dragBack(
            original, open(step),
            resize = { now, target -> drag(step, geometry(step).frames.single().corner, target.w - now.w, target.h - now.h, target) },
            move = { now, target -> drag(step, geometry(step).frames.single().center, target.x - now.x, target.y - now.y, target) },
        )
        return measured(step, original)
    }

    protected fun grow(step: Int, old: Zone): Zone {
        val next = drag(step, geometry(step).frames.single().corner, 5.0, 5.0, old.copy(w = old.w + 5, h = old.h + 5))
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

    /** Hình bầu dục trên khung trực tiếp đúng [expected]; chờ web vẽ lại sau khi hộp vừa đóng. */
    protected fun live(camera: FaceCamera, expected: Zone, step: Int) {
        assertTrue(verification.waitForLiveVideo(OPEN_LIMIT) && verification.showsCamera(camera.code), "Bước $step: live đúng camera")
        fun Guide.zone() = Zone(x * 100, y * 100, width * 100, height * 100)
        face.waitUntil { verification.guide()?.let { sameZone(expected, it.zone(), GUIDE_TOLERANCE) } == true }
        val guide = verification.guide()
        assertNotNull(guide, "Bước $step: có oval trực tiếp")
        assertColor("#FFFFFF", guide.stroke, "Bước $step: oval trắng")
        checkZone(expected, guide.zone(), step, GUIDE_TOLERANCE)
    }

    protected companion object {
        const val SECOND_CAMERA = "SF_TCFPZ_CAMERA_B"
        private const val REDRAW = 1_000L
        private const val ZONE_STILL = 500L
        private const val GUIDE_TOLERANCE = 0.5
    }
}
