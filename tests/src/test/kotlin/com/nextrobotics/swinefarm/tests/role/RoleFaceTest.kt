package com.nextrobotics.swinefarm.tests.role

import com.nextrobotics.swinefarm.api.client.ConfiguredApiClient
import com.nextrobotics.swinefarm.api.client.FaceApiClient
import com.nextrobotics.swinefarm.api.spec.CameraListSpec
import com.nextrobotics.swinefarm.api.spec.VehicleGateSpec
import com.nextrobotics.swinefarm.api.spec.VehicleGateSpec.PipelineState
import com.nextrobotics.swinefarm.core.base.BasePage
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
import com.nextrobotics.swinefarm.tests.support.near
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull

/** Đợt 3: quyền Cấu hình thuật toán AI trên hộp Face placement zone. Trang có ảnh camera nên không lưu ảnh, video, trace. */
class RoleFaceTest : RolePermissionSupport() {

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

        private fun choose(select: Select, label: String, step: Int) {
            if (verification.selected(select) != label) {
                assertTrue(access.waitUntil { verification.canChange(select) && label in verification.options(select) }, "Bước $step: có lựa chọn $label")
                verification.choose(select, label)
            }
            assertTrue(access.waitUntil { verification.selected(select) == label }, "Bước $step: chọn được $label")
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
            assertStaysLocked(access, "Bước $step: nút ${button.name} không bấm được") { verification.button(button)?.enabled == true }
            assertNotNull(verification.button(button), "Bước $step: nút ${button.name} vẫn hiện")
        }
    }

    @Test
    @Tag("TCROLE_008") @Tag("E2ECase")
    @DisplayName("TCROLE_008 Bật quyền Cấu hình thuật toán AI cho Operator thì lưu được vùng đặt mặt, pipeline vẫn khóa; tắt lại thì nút khóa, API trả 403")
    fun TCROLE_008() {
        openPermissionGroups()
        val camera = faceCamera()
        val operator = window(Role.OPERATOR)
        val token = browserToken(operator)
        val face = FaceWindow(operator)
        val document = operator.documentIdentity()
        val granted = changePermission(Role.OPERATOR, Permission.AI, on = true, step = 2, openStep = 1)
        waitOut(operator, granted.savedAt, APPLY_LIMIT)
        independently(
            { assertOnlyChanged(granted, 2) },
            {
                face.open(camera, 3)
                independently({ face.assertLocked(Button.START, 3) }, { moveAndResetZone(face, camera, token) })
            },
            {
                // Hộp còn mở khi bước 4–6 dừng giữa chừng: đóng, không lưu, để bước 8 không đọc nhầm hộp cũ.
                if (face.dialog.visibleDialog()) face.dialog.click(Action.CLOSE)
                val revoked = changePermission(Role.OPERATOR, Permission.AI, on = false, step = 7)
                waitOut(operator, revoked.savedAt, APPLY_LIMIT)
                independently(
                    { assertOnlyChanged(revoked, 7) },
                    {
                        face.assertLocked(Button.PLACEMENT_ZONE, 8)
                        face.verification.press(Button.PLACEMENT_ZONE)
                        assertFalse(face.dialog.waitUntil(SETTLE) { face.dialog.visibleDialog() }, "Bước 8: không mở hộp vùng đặt mặt")
                    },
                    { assertSaveDenied(camera, token, 9) },
                    { assertPermissionsRestored(10) },
                )
            },
            { assertEquals(document, operator.documentIdentity(), "Bước 3–8: trang của Operator không tải lại") },
        )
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

    /** Camera đã gán FaceID, Online, đúng khu vực khai báo, pipeline chưa chạy. */
    private fun faceCamera(): FaceCamera {
        qaOrigin()
        val zone = requireConfig("SF_TCROLE_FACE_ZONE")
        val code = requireConfig("SF_TCROLE_FACE_CAMERA_ID")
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
    }
}
