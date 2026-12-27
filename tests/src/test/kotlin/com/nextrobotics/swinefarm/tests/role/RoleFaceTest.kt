package com.nextrobotics.swinefarm.tests.role

import com.nextrobotics.swinefarm.api.client.ConfiguredApiClient
import com.nextrobotics.swinefarm.api.client.FaceApiClient
import com.nextrobotics.swinefarm.api.spec.CameraListSpec
import com.nextrobotics.swinefarm.api.spec.VehicleGateSpec
import com.nextrobotics.swinefarm.api.spec.VehicleGateSpec.PipelineState
import com.nextrobotics.swinefarm.core.base.BasePage
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.pages.common.LayoutPage
import com.nextrobotics.swinefarm.pages.common.NavBarPage
import com.nextrobotics.swinefarm.pages.face.FaceAccessPage
import com.nextrobotics.swinefarm.pages.face.FacePlacementZonePage
import com.nextrobotics.swinefarm.pages.face.FacePlacementZonePage.Action
import com.nextrobotics.swinefarm.pages.face.FaceVerificationPage
import com.nextrobotics.swinefarm.pages.face.FaceVerificationPage.Button
import com.nextrobotics.swinefarm.pages.face.FaceVerificationPage.Select
import com.nextrobotics.swinefarm.pages.face.Point
import com.nextrobotics.swinefarm.pages.face.Zone
import com.nextrobotics.swinefarm.tests.support.FaceZones
import com.nextrobotics.swinefarm.tests.support.Permission
import com.nextrobotics.swinefarm.tests.support.near
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import java.util.concurrent.TimeUnit

/** Đợt 3: quyền camera, pipeline và vùng AI trên trang FaceID Access Control. Trang có ảnh camera nên không lưu ảnh, video, trace. */
class RoleFaceTest : RolePermissionSupport() {

    /** Lúc lệnh bật pipeline cuối phải có kết quả, theo System.nanoTime; null khi chưa gửi lệnh bật. */
    private var startSettled: Long? = null

    private class FaceCamera(val code: String, val zone: String, val option: String)

    /** Trang FaceID Access Control trong một cửa sổ. */
    private inner class FaceWindow(window: BasePage) {
        val menu = window.onSameTab(::NavBarPage)
        val layout = window.onSameTab(::LayoutPage)
        val access = window.onSameTab(::FaceAccessPage)
        val verification = window.onSameTab(::FaceVerificationPage)
        val dialog = window.onSameTab(::FacePlacementZonePage)

        fun open(camera: FaceCamera, step: Int) {
            menu.clickMenu(NavBarPage.FACEID_MENU_EN)
            assertTrue(access.waitForTitle(FaceAccessPage.TITLE_EN, OPEN_LIMIT), "Bước $step: mở FaceID Access Control")
            assertTrue(verification.waitForSetup(OPEN_LIMIT), "Bước $step: khối thiết lập hiện")
            choose(Select.ZONE, camera.zone, step)
            choose(Select.CAMERA, camera.option, step)
        }

        /** Web tự mở lại lựa chọn cũ và khóa dropdown khi pipeline đang chạy, nên chỉ chọn khi chưa đúng. */
        private fun choose(select: Select, label: String, step: Int) {
            fun shown() = verification.selected(select) == label
            assertTrue(access.waitUntil(OPEN_LIMIT) { shown() || verification.canChange(select) && label in verification.options(select) }, "Bước $step: có lựa chọn $label")
            if (!shown()) verification.choose(select, label)
            assertTrue(access.waitUntil(condition = ::shown), "Bước $step: chọn được $label")
        }

        fun enabled(button: Button): Boolean = verification.button(button)?.enabled == true

        fun pressStart() {
            // Ghi trước khi bấm: ca dừng ngay sau lần bấm thì bước trả lại vẫn theo dõi đủ thời gian khởi động.
            startSettled = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(startLimit())
            verification.press(Button.START)
        }

        /** Mở hộp vùng đặt mặt, trả vùng đang hiện. */
        fun openZone(step: Int): Zone {
            verification.waitForLiveVideo(OPEN_LIMIT)
            verification.press(Button.PLACEMENT_ZONE)
            assertTrue(dialog.waitUntil(OPEN_LIMIT) { dialog.visibleDialog() && dialog.loaded() }, "Bước $step: hộp Face placement zone mở, ảnh đã tải")
            return shownZone(step)
        }

        fun shownZone(step: Int): Zone {
            val zone = dialog.drawing()?.let { Zone.parse(it.label) }
            assertNotNull(zone, "Bước $step: hộp hiện Position và Size")
            return zone
        }

        fun saveZone(step: Int) {
            dialog.click(Action.SAVE)
            assertTrue(dialog.waitUntil(OPEN_LIMIT) { !dialog.visibleDialog() }, "Bước $step: hộp đóng sau khi lưu")
            assertFalse(layout.showsAccessDenied(), "Bước $step: không có thông báo lỗi quyền")
        }

        fun assertLocked(button: Button, step: Int) {
            assertTrue(access.waitUntil { verification.button(button) != null }, "Bước $step: nút ${button.name} hiện")
            assertStaysLocked(access, "Bước $step: nút ${button.name} không bấm được") { enabled(button) }
            assertNotNull(verification.button(button), "Bước $step: nút ${button.name} vẫn hiện")
        }
    }

    @Test
    @Tag("TCROLE_008") @Tag("E2ECase")
    @DisplayName("TCROLE_008 Bật quyền camera, pipeline và vùng AI cho Operator thì lưu được vùng đặt mặt, bật và tắt được pipeline; tắt lại thì 2 nút khóa, API lưu vùng trả 403")
    fun TCROLE_008() {
        requireDedicatedPipeline()
        startLimit()
        openGroups(Permission.CAMERAS_AND_AI, 1)
        val camera = faceCamera()
        val operator = window(Role.OPERATOR)
        val token = browserToken(operator)
        val face = FaceWindow(operator)
        val granted = changePermission(Role.OPERATOR, Permission.CAMERAS_AND_AI, on = true, step = 2, openStep = 1)
        independently(
            { assertOnlyChanged(granted, 2) },
            {
                operator.reload()
                face.open(camera, 3)
                independently({ startAndStop(face, camera) }, { moveAndResetZone(face, camera, token) })
            },
            {
                val revoked = changePermission(Role.OPERATOR, Permission.CAMERAS_AND_AI, on = false, step = 7)
                independently(
                    { assertOnlyChanged(revoked, 7) },
                    {
                        operator.reload()
                        face.open(camera, 8)
                        assertPageSettled(operator, 8)
                        if (state(camera, 8) != PipelineState.STOPPED) blocked(8, "pipeline của ${camera.code} phải đang tắt thì mới thử được nút Start Pipeline")
                        independently({ assertStartLocked(face, camera) }, { assertZoneLocked(face) })
                    },
                    {
                        assertRevoked(revoked, 9)
                        assertSaveDenied(camera, token, 9)
                    },
                    { assertPermissionsRestored(10) },
                )
            },
        )
    }

    /** Bước 3: bật pipeline, thấy khung đang chạy và API báo chạy, rồi tắt. */
    private fun startAndStop(face: FaceWindow, camera: FaceCamera) {
        assertTrue(face.access.waitUntil(OPEN_LIMIT) { face.enabled(Button.START) }, "Bước 3: nút Start Pipeline bấm được")
        keepPipelineStopped(camera)
        face.pressStart()
        assertTrue(face.access.waitUntil(startLimit()) { face.verification.runningFrame() != null && state(camera, 3) == PipelineState.RUNNING },
            "Bước 3: pipeline chạy trong thời gian khởi động tối đa")
        assertTrue(face.access.waitUntil { face.enabled(Button.STOP) }, "Bước 3: nút Stop Pipeline bấm được")
        face.verification.press(Button.STOP)
        assertTrue(face.access.waitUntil(startLimit()) { face.enabled(Button.START) && state(camera, 3) == PipelineState.STOPPED }, "Bước 3: pipeline tắt")
    }

    /** Bấm vào nút khóa rồi theo dõi hết thời gian khởi động: chờ ngắn hơn thì lệnh lọt qua vẫn báo đạt. */
    private fun assertStartLocked(face: FaceWindow, camera: FaceCamera) {
        face.assertLocked(Button.START, 8)
        keepPipelineStopped(camera)
        face.pressStart()
        assertFalse(face.access.waitUntil(startLimit()) { state(camera, 8) == PipelineState.RUNNING }, "Bước 8: bấm Start Pipeline không bật pipeline")
    }

    private fun assertZoneLocked(face: FaceWindow) {
        // Bước 3 mở hộp khi khung trực tiếp đã hiện: thiếu khung thì không biết nút khóa vì quyền hay vì chưa có hình.
        if (!face.verification.waitForLiveVideo(OPEN_LIMIT)) blocked(8, "khung trực tiếp chưa hiện nên chưa kết luận được nút Face placement zone")
        face.assertLocked(Button.PLACEMENT_ZONE, 8)
        face.verification.press(Button.PLACEMENT_ZONE)
        assertFalse(face.dialog.waitUntil(SETTLE) { face.dialog.visibleDialog() }, "Bước 8: không mở hộp vùng đặt mặt")
    }

    /** Bước 3 (mở hộp) tới 6. Chỉ lưu khi vùng đang ở mặc định, vì nút Reset to default là cách trả lại. */
    private fun moveAndResetZone(face: FaceWindow, camera: FaceCamera, token: String) {
        val shown = face.openZone(3)
        val original = FaceZones.read(camera.code, tokenOf(), 4)
        face.dialog.click(Action.RESET)
        if (face.dialog.waitUntil(SETTLE) { face.shownZone(4) != shown }) blocked(4, "vùng đặt mặt của ${camera.code} phải đang ở mặc định trước khi chạy")
        if (original.corner.x + SHIFT > 100) blocked(4, "vùng mặc định không còn chỗ kéo sang phải $SHIFT%")
        val drawing = face.dialog.drawing() ?: blocked(4, "không đo được phần ảnh thực")
        if (drawing.frames.isEmpty() && face.dialog.hasCanvas()) blocked(4, "cần đối chứng hình học canvas")
        assertEquals(1, drawing.frames.size, "Bước 4: hộp có đúng một khung vùng")
        val from = drawing.frames.single().center
        face.dialog.drag(from, Point(from.x + drawing.image.w * SHIFT / 100, from.y), touch = false) {}
        val moved = face.shownZone(4)
        assertZone(shown.copy(x = shown.x + SHIFT), moved, DRAG_TOLERANCE, "Bước 4: vùng dời sang phải khoảng $SHIFT%")
        keepFaceZone(camera, original)
        face.saveZone(4)
        independently(
            {
                val guide = if (face.access.waitUntil(OPEN_LIMIT) { guideZone(face)?.let { near(it.x, moved.x, GUIDE_TOLERANCE) } == true }) guideZone(face) else null
                assertNotNull(guide, "Bước 4: hình bầu dục trên khung trực tiếp ở vị trí mới")
                assertZone(moved, guide, GUIDE_TOLERANCE, "Bước 4: hình bầu dục trên khung trực tiếp")
            },
            {
                val saved = FaceZones.read(camera.code, token, 5)
                assertTrue(saved.x > original.x, "Bước 5: vị trí trái ${saved.x} phải lớn hơn mặc định ${original.x}")
            },
            {
                face.openZone(6)
                face.dialog.click(Action.RESET)
                assertTrue(face.dialog.waitUntil { face.shownZone(6) == shown }, "Bước 6: vùng trong hộp về mặc định")
                face.saveZone(6)
                assertEquals(original, FaceZones.read(camera.code, token, 6), "Bước 6: vùng trên server về mặc định")
            },
        )
    }

    private fun guideZone(face: FaceWindow): Zone? =
        face.verification.guide()?.let { Zone(it.x * 100, it.y * 100, it.width * 100, it.height * 100) }

    private fun assertZone(expected: Zone, actual: Zone, tolerance: Double, what: String) =
        assertTrue(expected.values.zip(actual.values).all { (e, a) -> near(a, e, tolerance) }, "$what: cần $expected, thực tế $actual")

    private fun assertSaveDenied(camera: FaceCamera, token: String, step: Int) {
        val current = FaceZones.read(camera.code, tokenOf(), step)
        val call = FaceZones.saveCall(camera.code, current, step)
        assertAll(
            { assertDenied(ConfiguredApiClient(token).use { it.send(call) }, step, "Operator lưu vùng đặt mặt") },
            { assertEquals(current, FaceZones.read(camera.code, tokenOf(), step), "Bước $step: vùng không đổi") },
        )
    }

    private fun state(camera: FaceCamera, step: Int): PipelineState {
        val result = FaceApiClient(tokenOf()).use { it.cameraState(camera.code) }
        assertEquals(200, result.status, "Bước $step: API trạng thái pipeline FaceID")
        return VehicleGateSpec.pipelineState(result) ?: blocked(step, "chưa nhận ra trạng thái pipeline trong response camera-state")
    }

    /** Mã camera không cho biết pipeline của nó có dùng chung hay không, mà dừng pipeline chung là dừng cả nhóm camera (Q55). */
    private fun requireDedicatedPipeline() {
        if (!EnvConfig.boolean(PIPELINE_DEDICATED, false)) blocked(1, "cần $PIPELINE_DEDICATED=true: pipeline FaceID của $FACE_CAMERA không dùng chung với camera khác")
    }

    private fun startLimit(): Long = requireConfig(START_SECONDS).toLongOrNull()?.times(1_000) ?: blocked(1, "$START_SECONDS cần là số giây")

    /** Mili giây còn phải theo dõi sau lệnh bật cuối, tối thiểu 1 vì 0 là chờ không giới hạn. */
    private fun startRemaining(): Long =
        startSettled?.let { TimeUnit.NANOSECONDS.toMillis(it - System.nanoTime()) }?.coerceAtLeast(1) ?: 1

    /** Tắt pipeline bằng phiên System Admin riêng. Pipeline đang khởi động vẫn trả "chưa chạy" nên theo dõi tới hết thời gian khởi động. */
    private fun keepPipelineStopped(camera: FaceCamera) = onTeardown("pipeline FaceID của ${camera.code} về chưa chạy") {
        fun state() = readForRestore { FaceApiClient(tokenOf()).use { it.cameraState(camera.code) } }?.let(VehicleGateSpec::pipelineState)
        if (state() != PipelineState.STOPPED || restoreWindow.waitUntil(startRemaining()) { state() == PipelineState.RUNNING }) {
            val admin = FaceWindow(restoreWindow)
            admin.open(camera, 0)
            assertTrue(restoreWindow.waitUntil(startLimit()) { state() == PipelineState.STOPPED || admin.enabled(Button.STOP) }, "Trả lại: nút Stop Pipeline bấm được")
            if (state() != PipelineState.STOPPED) admin.verification.press(Button.STOP)
            assertTrue(restoreWindow.waitUntil(startLimit()) { state() == PipelineState.STOPPED }, "Trả lại: pipeline FaceID của ${camera.code} chưa tắt, cần tắt bằng tay")
            assertFalse(restoreWindow.waitUntil(startRemaining().coerceAtLeast(STOP_STABLE)) { state() == PipelineState.RUNNING }, "Trả lại: pipeline FaceID tự chạy lại sau khi tắt")
        }
    }

    /** Camera đã gán FaceID, Online, đúng khu vực khai báo, pipeline chưa chạy. */
    private fun faceCamera(): FaceCamera {
        qaOrigin()
        val zone = requireConfig("SF_TCROLE_FACE_ZONE")
        val code = requireConfig(FACE_CAMERA)
        return FaceApiClient(tokenOf()).use { api ->
            val listing = api.cameras()
            assertEquals(200, listing.status, "Bước 1: API camera FaceID")
            val record = CameraListSpec.cameras(listing).singleOrNull { it.identity == code } ?: blocked(1, "camera $code phải được gán FaceID")
            if (record.zone != zone) blocked(1, "camera $code phải thuộc khu vực $zone")
            if (!record.status.equals(ONLINE, true)) blocked(1, "camera $code phải Online")
            if (VehicleGateSpec.pipelineState(api.cameraState(code)) != PipelineState.STOPPED) blocked(1, "pipeline FaceID của $code phải chưa chạy")
            FaceCamera(code, zone, "${record.name} ($code)")
        }
    }

    /** Trả vùng về mặc định bằng phiên System Admin riêng rồi so lại với vùng đọc trước khi test đổi. */
    private fun keepFaceZone(camera: FaceCamera, original: Zone) = onTeardown("vùng đặt mặt của ${camera.code}") {
        if (FaceZones.read(camera.code, tokenOf(), 0) != original) {
            val admin = FaceWindow(restoreWindow)
            admin.open(camera, 0)
            admin.openZone(0)
            admin.dialog.click(Action.RESET)
            admin.saveZone(0)
        }
        assertEquals(original, FaceZones.read(camera.code, tokenOf(), 0), "Trả lại: vùng đặt mặt của ${camera.code}")
    }

    private companion object {
        /** Quãng kéo sang phải, tính theo % bề ngang ảnh. */
        const val SHIFT = 5.0
        const val DRAG_TOLERANCE = 1.0
        const val GUIDE_TOLERANCE = 0.5
        const val START_SECONDS = "SF_TCFACE_START_SECONDS"
        const val PIPELINE_DEDICATED = "SF_TCFACE_PIPELINE_DEDICATED"
        const val FACE_CAMERA = "SF_TCROLE_FACE_CAMERA_ID"
        const val STOP_STABLE = 3_000L
    }
}
