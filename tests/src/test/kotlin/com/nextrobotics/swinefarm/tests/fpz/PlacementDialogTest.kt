package com.nextrobotics.swinefarm.tests.fpz

import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.pages.face.FacePlacementZonePage
import com.nextrobotics.swinefarm.pages.face.FacePlacementZonePage.Action
import com.nextrobotics.swinefarm.pages.face.FaceVerificationPage.Button
import com.nextrobotics.swinefarm.pages.face.Zone
import com.nextrobotics.swinefarm.tests.support.near
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull

@Tag("TCFPZ")
class PlacementDialogTest : PlacementSupport() {
    @Test
    @Tag("TCFPZ_001") @Tag("HappyCase")
    @DisplayName("TCFPZ_001 Kiểm tra bố cục, màu sắc, nội dung và công cụ vùng đặt mặt")
    fun TCFPZ_001() {
        val camera = fixture()
        savedZone(camera)
        select(camera)
        val response = zonePage.preview(camera.code) { verification.press(Button.PLACEMENT_ZONE) }
        opened(1)
        val center = zonePage.center()
        assertTrue(near(center?.x, 720.0, 3.0) && near(center?.y, 450.0, 3.0) && dialog.coversPage(),
            "Bước 1: hộp giữa màn hình có lớp phủ tối")
        val top = zonePage.header()
        val sub = zonePage.subtitle(camera.code)
        assertTrue(top != null && sub != null && sub.y >= top.corner.y - 1 && (zonePage.titleWeight() ?: 0) >= 600 &&
            zonePage.rightCorner(), "Bước 2: tiêu đề đậm, mã camera phía dưới, X góc phải")
        if (response?.second != true) block("Bước 3 cần xác nhận ảnh thuộc camera qua request preview và nguồn img")
        measured(3)
        val colors = zonePage.colors()
        assertColor("#F3F4F6", colors.base, "Bước 3: nền khung")
        assertColor(CYAN, colors.line, "Bước 3: viền")
        assertColor(CYAN, colors.fill, "Bước 3: nền vùng")
        assertTrue(near(colors.opacity, 0.15, 0.005), "Bước 3: độ mờ 0.15")
        assertTrue(colors.dots.size == 8 && colors.dots.all { it.matches("#00A6F4") }, "Bước 3: màu điểm kéo")
        assertColor("#FBBF24", colors.oval, "Bước 3: màu oval")
        assertColor("#6A7282", zonePage.helpColor(HELP), "Bước 4: hướng dẫn")
        measured(4)
        for (a in Action.entries) {
            assertTrue(zonePage.hasAction(a) && (a == Action.SAVE || zonePage.outlined(a)), "Bước 5: nút và icon ${a.label}")
        }
        assertColor("#155DFC", zonePage.saveColor(), "Bước 5: nền Save zone")
        assertFalse(zonePage.polygonTools(), "Bước 6: không có công cụ đa giác")
        finishWithBlockers()
    }

    @Test
    @Tag("TCFPZ_002") @Tag("HappyCase")
    @DisplayName("TCFPZ_002 Kéo sang phải và xuống, đối chiếu số đo trong lúc kéo")
    fun TCFPZ_002() = editWithoutSaving(5) { initial ->
        val right = move(2, initial, dx = 10.0, heldStep = 3)
        measured(3, right)
        move(4, right, dx = 0.0, dy = 5.0, heldStep = 4)
    }

    @Test
    @Tag("TCFPZ_003") @Tag("HappyCase")
    @DisplayName("TCFPZ_003 Kéo góc, kéo cạnh trái và vẽ lại vùng từ khoảng trống")
    fun TCFPZ_003() = editWithoutSaving(6) { initial -> redraw(grow(2, initial)) }

    private fun editWithoutSaving(step: Int, edit: (Zone) -> Unit) {
        val camera = fixture()
        val original = savedZone(camera)
        select(camera)
        val initial = open(1)
        edit(initial)
        close(step)
        independently(
            {
                assertEquals(initial, open(step), "Bước $step: mở lại giữ nguyên vùng")
                close(step)
            },
            { assertEquals(original, zoneNow(camera, step), "Bước $step: vùng đã lưu của ${camera.code} không đổi") },
        )
    }

    @Test
    @Tag("TCFPZ_004") @Tag("HappyCase")
    @DisplayName("TCFPZ_004 Lấy khung hình mới đúng camera và giữ vùng đang chỉnh")
    fun TCFPZ_004() {
        val custom = EnvConfig.optional(FRAME_KEY)
        if (custom != null && !(custom.startsWith("/api/") && "{cameraId}" in custom)) blocked(3, "$FRAME_KEY cần là đường dẫn /api/ có {cameraId}")
        val camera = fixture()
        savedZone(camera)
        select(camera)
        val draft = move(2, open(1))
        val before = zonePage.frameSignature()
        clearNetwork()
        val response = zonePage.preview(camera.code, listOfNotNull(FacePlacementZonePage.PREVIEW, custom)) { zonePage.click(Action.NEW) }
        independently(
            { assertFrameRequest(camera, response?.first, custom) },
            {
                val changed = before != null && face.waitUntil { zonePage.loaded() && zonePage.frameSignature()?.let { it != before } == true }
                if (!changed) block("Bước 4 ảnh không phân biệt được với ảnh trước, cần camera có chuyển động kiểm soát")
                assertEquals(draft, measured(4, draft), "Bước 4: giữ vùng và số đo")
            },
        )
        finishWithBlockers()
    }

    /** TC nhận request preview hoặc request do dev cung cấp. Web gửi request khác mà dev chưa cung cấp thì chưa kết luận được. */
    private fun assertFrameRequest(camera: FaceCamera, status: Int?, custom: String?) {
        if (status == null && custom == null && startedRequests().isNotEmpty()) {
            return block("Bước 3 không thấy request preview, cần dev xác nhận $FRAME_KEY (request của nút New frame)")
        }
        assertNotNull(status, "Bước 3: có request lấy ảnh mới của ${camera.code}")
        assertEquals(200, status, "Bước 3: request lấy ảnh mới trả 200")
    }

    @Test
    @Tag("TCFPZ_005") @Tag("HappyCase")
    @DisplayName("TCFPZ_005 Đưa bản nháp về mặc định rồi đóng không lưu")
    fun TCFPZ_005() {
        val camera = fixture()
        val original = savedZone(camera)
        val default = defaultZone()
        if (default != null && sameZone(default, original, 0.1)) blocked(1, "vùng đang lưu của ${camera.code} cần khác vùng mặc định")
        select(camera)
        val initial = open(1)
        checkZone(original, initial, 1)
        zonePage.click(Action.RESET)
        face.waitUntil { zonePage.labelled()?.let { if (default == null) it != initial else sameZone(default, it) } == true }
        val reset = measured(2)
        if (default != null) checkZone(default, reset, 2)
        close(3)
        independently(
            { assertEquals(initial, open(3), "Bước 3: hộp mở lại với vùng đang lưu") },
            { assertEquals(original, zoneNow(camera, 4), "Bước 4: API giữ vùng đang lưu của ${camera.code}") },
        )
        finishWithBlockers()
    }

    /** Vùng mặc định do dev cung cấp; chưa có thì chỉ phần so số liệu mặc định bị chặn. */
    private fun defaultZone(): Zone? {
        val values = devTexts(DEFAULT_KEY, 2, "vùng mặc định theo %") ?: return null
        val numbers = values.mapNotNull(String::toDoubleOrNull)
        if (values.size != 4 || numbers.size != 4) blocked(2, "$DEFAULT_KEY cần bốn số trái|trên|rộng|cao")
        return Zone.from(numbers)
    }

    @Test
    @Tag("TCFPZ_006") @Tag("NegativeCase")
    @DisplayName("TCFPZ_006 Đóng bằng Close và X đều bỏ thay đổi")
    fun TCFPZ_006() {
        val camera = fixture()
        val original = savedZone(camera)
        select(camera)
        val initial = open(1)
        checkZone(original, initial, 1)
        move(2, initial)
        close(2)
        assertEquals(initial, open(3), "Bước 3: Close đã bỏ thay đổi")
        move(3, initial)
        close(3, cross = true)
        assertEquals(initial, open(4), "Bước 4: X đã bỏ thay đổi")
        close(4)
        independently(
            { live(camera, original, 5) },
            { assertEquals(original, zoneNow(camera, 6), "Bước 6: API giữ vùng đã lưu của ${camera.code}") },
        )
    }

    private companion object {
        const val DEFAULT_KEY = "SF_TCFPZ_DEFAULT"
        const val FRAME_KEY = "SF_TCFPZ_FRAME_PATH"
        const val CYAN = "#00D3F2"
        const val HELP = "Drag inside the box to move it, drag a corner or edge to resize it, or drag on an empty area " +
            "to draw a new box. The dashed oval is the guide people will see on the live view."
    }
}
