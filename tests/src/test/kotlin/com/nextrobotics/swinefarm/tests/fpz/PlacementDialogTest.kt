package com.nextrobotics.swinefarm.tests.fpz

import com.nextrobotics.swinefarm.pages.common.LayoutPage
import com.nextrobotics.swinefarm.pages.face.FaceAccessPage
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
        assertTrue(colors.dashed, "Bước 3: oval nét đứt")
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
        select(camera)
        val initial = open(1)
        edit(initial)
        close(step)
        assertEquals(initial, open(step), "Bước $step: mở lại giữ nguyên vùng")
        close(step)
    }

    @Test
    @Tag("TCFPZ_004") @Tag("HappyCase")
    @DisplayName("TCFPZ_004 Lấy khung hình mới đúng camera và giữ vùng đang chỉnh")
    fun TCFPZ_004() {
        val camera = fixture()
        select(camera)
        val draft = move(2, open(1))
        val before = zonePage.frameSignature()
        val response = zonePage.preview(camera.code) { zonePage.click(Action.NEW) }
        assertNotNull(response, "Bước 3: request preview đúng camera")
        assertEquals(200, response.first, "Bước 3: preview trả 200")
        if (!response.second || before == null) block("Bước 4 cần đối chứng frame hiển thị với response")
        else if (!face.waitUntil { zonePage.loaded() && zonePage.frameSignature()?.let { it != before } == true }) {
            blocked(4, "ảnh không phân biệt được, cần fixture có chuyển động kiểm soát")
        }
        assertEquals(draft, measured(4, draft), "Bước 4: giữ vùng và số đo")
        finishWithBlockers()
    }

    @Test
    @Tag("TCFPZ_005") @Tag("HappyCase")
    @DisplayName("TCFPZ_005 Đưa bản nháp về mặc định rồi đóng không lưu")
    fun TCFPZ_005() {
        val camera = fixture()
        val original = saved(camera, 1)
        val defaults = requireConfig("SF_TCFPZ_DEFAULT").split('|').mapNotNull { it.trim().toDoubleOrNull() }
        if (defaults.size != 4 || original.values.zip(defaults).all { near(it.first, it.second, 0.1) }) {
            blocked(1, "cần bốn giá trị mặc định khác vùng đã lưu")
        }
        select(camera)
        val initial = open(1)
        checkZone(original, initial, 1)
        zonePage.click(Action.RESET)
        checkZone(Zone.from(defaults), measured(2), 2)
        close(3)
        assertEquals(initial, open(3), "Bước 3: vùng cũ")
        assertEquals(original, saved(camera, 4), "Bước 4: GET giữ vùng cũ")
    }

    @Test
    @Tag("TCFPZ_006") @Tag("NegativeCase")
    @DisplayName("TCFPZ_006 Đóng bằng Close và X đều bỏ thay đổi")
    fun TCFPZ_006() {
        val camera = fixture()
        val original = saved(camera, 1)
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
        live(camera, original, 5)
        assertEquals(original, saved(camera, 6), "Bước 6: GET giữ vùng cũ")
    }

    @Test
    @Tag("TCFPZ_011") @Tag("HappyCase") @Tag("Android")
    @DisplayName("TCFPZ_011 Kéo vùng bằng chạm và xoay ngang trên Android Chrome")
    fun TCFPZ_011() = mobile(false)

    @Test
    @Tag("TCFPZ_012") @Tag("HappyCase") @Tag("iOS")
    @DisplayName("TCFPZ_012 Kéo vùng bằng chạm và xoay ngang trên iOS Safari")
    fun TCFPZ_012() = mobile(true)

    private fun mobile(ios: Boolean) {
        val camera = fixture()
        loginAs(waitForSidebar = false)
        assertTrue(LayoutPage().waitForMobileMenu(), "Bước 1: menu điện thoại")
        face.navigate(FaceAccessPage.PATH)
        chooseCamera(camera)
        val original = open(1, touch = true)
        assertTrue(zonePage.layoutFits(), "Bước 1: hộp, ảnh và đủ bốn nút trong màn dọc")
        assertTrue(zonePage.scrollFits(), "Bước 2: không tràn ngang")
        val moved = move(3, original, touch = true)
        val resized = grow(4, moved, touch = true)
        face.setViewport(844, 390)
        assertTrue(face.waitUntil { zonePage.layoutFits() && zonePage.scrollFits() }, "Bước 5: hộp vừa màn ngang")
        assertEquals(resized, measured(5), "Bước 5: giữ bản nháp khi xoay")
        close(6, touch = true)
        assertEquals(original, open(6, touch = true), "Bước 6: Close không lưu")
        close(6, touch = true)
        if (ios) blocked(3, "WebKit dùng TouchEvent tổng hợp, cần xác nhận kéo và xoay trên Safari thật")
    }

    private companion object {
        const val CYAN = "#00D3F2"
        const val HELP = "Drag inside the box to move it, drag a corner or edge to resize it, or drag on an empty area " +
            "to draw a new box. The dashed oval is the guide people will see on the live view."
    }
}
