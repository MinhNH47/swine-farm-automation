package com.nextrobotics.swinefarm.tests.fmon

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import com.nextrobotics.swinefarm.api.spec.MonitoringSpec
import com.nextrobotics.swinefarm.pages.fmon.ActiveZonePage
import com.nextrobotics.swinefarm.pages.fmon.ActiveZonePage.Companion.CLEAR
import com.nextrobotics.swinefarm.pages.fmon.ActiveZonePage.Companion.CLOSE
import com.nextrobotics.swinefarm.pages.fmon.ActiveZonePage.Companion.NEW
import com.nextrobotics.swinefarm.pages.fmon.ActiveZonePage.Companion.SAVE
import com.nextrobotics.swinefarm.pages.fmon.ActiveZonePage.Companion.UNDO
import com.nextrobotics.swinefarm.tests.support.near

class ActiveZoneTest : MonitoringSupport() {
    private val zone = ActiveZonePage()
    private fun stored(step: Int) = assertOk(api { zone(code) }, step, "vùng Monitoring").json
        ?.takeUnless { it.isJsonNull } ?: blocked(step, "không đọc được vùng đã lưu")

    private fun edit(active: Boolean = false, last: Int = 2): () -> Unit {
        open()
        select(active = active)
        val before = stored(1)
        view.draw()
        assertTrue(zone.waitUntil { zone.photo.loaded() && zone.title(code) }, "Bước 1: hộp Active zone đúng camera và ảnh")
        assertTrue(zone.count() >= 3, "Bước 1: có đa giác đã lưu")
        return {
            zone.click(CLOSE)
            assertTrue(zone.waitUntil { !zone.photo.visibleDialog() }, "Bước $last: Close đóng hộp")
            assertTrue(stored(last) == before, "Bước $last: Close giữ nguyên dữ liệu vùng")
        }
    }

    private fun point(x: Double, y: Double) = zone.point(x, y) ?: blocked(1, "thiếu kích thước phần ảnh thực")

    private fun saveLocked() = zone.state(SAVE)?.let { !it.enabled && it.dimmed } == true

    private fun draw(right: Boolean = false) {
        val x = if (right) .55 else .05
        zone.click(CLEAR)
        listOf(x to .1, x + .4 to .1, x + .4 to .9, x to .9).forEach { (u, v) -> zone.add(point(u, v)) }
        assertTrue(zone.count() == 4 && zone.shape() != null && zone.state(SAVE)?.enabled == true, "Bước 2: đa giác khép kín")
        repeat(4) {
            val center = zone.center(it)
            assertTrue(if (right) center.x > point(.5, .5).x else center.x < point(.5, .5).x, "Bước 2: đúng nửa ảnh")
        }
    }

    @Test
    @Tag("TCFMON_009") @Tag("HappyCase")
    @DisplayName("TCFMON_009 Hộp Active zone: tiêu đề, mã camera, vùng nhiều cạnh đúng màu, hướng dẫn, nút, chú thích; vùng khớp API; không có ô điểm neo, số khung")
    fun TCFMON_009() {
        val close = edit(last = 6)
        assertTrue(zone.centered() && zone.darkOverlay(), "Bước 1: hộp giữa màn hình và nền tối")
        independently(
            {
                assertColor("#22D3EE", zone.stroke(), "Bước 2: viền vùng")
                assertColor("#22D3EE", zone.fill(), "Bước 2: nền vùng")
                assertTrue(near(zone.opacity().toDouble(), .18, .001), "Bước 2: độ mờ")
                zone.vertexColors().forEach { assertColor("#0EA5E9", it, "Bước 2: đỉnh") }
                assertColor("#F3F4F6", zone.background(), "Bước 2: nền ảnh")
            },
            {
                assertTrue(view.shows("Click the frame to add corners, drag a corner to move it. Right-click (or Alt-click) a corner to remove it."),
                    "Bước 3: hướng dẫn")
            },
            {
                val response = assertOk(api { zone(code) }, 4, "vùng Monitoring")
                assertEquals(MonitoringSpec.cornerCount(response), zone.count(), "Bước 4: số đỉnh ở trường zone bằng số đỉnh trong hộp")
                assertEquals("faceCenter", MonitoringSpec.anchor(response), "Bước 4: anchor")
                assertEquals(3, MonitoringSpec.minFrames(response), "Bước 4: minFrames")
            },
            {
                assertPageSettled(zone, 5)
                assertTrue(zone.tools(), "Bước 5: nút viền và icon Save")
                assertColor(BLUE, zone.state(SAVE)?.paint?.background, "Bước 5: Save")
                assertTrue(zone.isBelowButtons(ZONE_NOTE), "Bước 5: câu chú thích cuối hộp")
                assertEquals(0, zone.fieldCount(), "Bước 5: không có ô chọn điểm neo, ô số khung")
            },
        )
        close()
    }

    @Test
    @Tag("TCFMON_010") @Tag("HappyCase")
    @DisplayName("TCFMON_010 Vẽ, kéo, xóa đỉnh và đổi ảnh không lưu")
    fun TCFMON_010() {
        val close = edit(last = 9)
        zone.click(CLEAR)
        assertTrue(zone.count() == 0 && listOf(UNDO, CLEAR).all { zone.state(it)?.dimmed == true }, "Bước 1: xóa hết")
        zone.add(point(.1, .1))
        zone.add(point(.8, .1))
        assertTrue(zone.count() == 2 && saveLocked(), "Bước 2: chưa lưu được")
        zone.add(point(.8, .8))
        zone.add(point(.1, .8))
        val original = zone.shape()
        assertTrue(original != null && zone.count() == 4 && zone.edgesFollowVertices() && zone.state(SAVE)?.enabled == true, "Bước 3: cho lưu")
        val fixed = (0..2).map(zone::center)
        val target = point(.25, .65)
        zone.photo.drag(zone.center(3), target, false) {}
        val moved = zone.center(3)
        assertTrue(near(moved.x, target.x, 2.0) && near(moved.y, target.y, 2.0) && zone.shape() != original &&
            zone.edgesFollowVertices() && fixed == (0..2).map(zone::center), "Bước 4: kéo đỉnh và hai cạnh kề")
        zone.remove(3, false)
        assertTrue(zone.count() == 3 && (0..2).map(zone::center) == fixed, "Bước 5: chuột phải xóa đỉnh thứ tư")
        zone.remove(2, true)
        assertTrue(zone.count() == 2 && (0..1).map(zone::center) == fixed.take(2) && saveLocked(), "Bước 6: Alt-click")
        zone.click(UNDO)
        assertTrue(zone.count() == 1 && saveLocked(), "Bước 7: Undo")
        draw()
        val points = zone.shape()
        val image = zone.photo.frameSignature()
        val contract = devTexts("SF_TCFMON_PREVIEW", 8, "path và tên query camera")
        if (contract?.size == 2) {
            val request = zone.reload(contract.first())
            assertTrue(request?.status == 200 && request.query[contract.last()] == code, "Bước 8: ảnh mới đúng camera trả 200")
        } else {
            block("Bước 8 chưa kiểm được request New frame")
            zone.click(NEW)
        }
        if (image != null) zone.waitUntil { zone.photo.loaded() && zone.photo.frameSignature()?.let { it != image } == true }
        assertTrue(zone.count() == 4 && points == zone.shape(), "Bước 8: giữ vùng")
        val next = if (zone.photo.loaded()) zone.photo.frameSignature() else null
        if (image == null || next == null) block("Bước 8 cần dấu hiệu frame từ dev")
        else assertTrue(image != next, "Bước 8: pixel ảnh thay đổi")
        close()
        finishWithBlockers()
    }

    @Test
    @Tag("TCFMON_011") @Tag("E2ECase")
    @DisplayName("TCFMON_011 Vẽ vùng trái khi dừng và bảo toàn vùng PPE")
    fun TCFMON_011() {
        val close = edit()
        draw()
        close()
        blocked(3, "thiếu hợp đồng Save, đọc PPE và phục hồi vùng có thứ tự, neo, số khung")
    }

    @Test
    @Tag("TCFMON_012") @Tag("E2ECase")
    @DisplayName("TCFMON_012 Đổi vùng khi đang chạy và kiểm hiệu lực tức thì")
    fun TCFMON_012() {
        val close = edit(active = true)
        assertTrue((0 until zone.count()).all { zone.center(it).x <= point(.5, .5).x }, "Bước 1: vùng trái")
        draw(right = true)
        close()
        blocked(2, "chưa có hợp đồng lưu và phục hồi khi chạy, chưa thử người A hai nửa")
    }

    @Test
    @Tag("TCFMON_013") @Tag("EdgeCase")
    @DisplayName("TCFMON_013 Xóa vùng đã lưu và kiểm điều kiện bật lại")
    fun TCFMON_013() {
        val close = edit()
        zone.click(CLEAR)
        assertTrue(zone.count() == 0 && zone.state(SAVE)?.enabled == true, "Bước 2: cho lưu khi Clear vùng cũ")
        close()
        blocked(2, "chờ hợp đồng phục hồi vùng, Start và Stop trước lần ghi đầu")
    }

    private companion object {
        const val ZONE_NOTE = "Only faces inside the active zone are recognised and logged. Without a zone, the whole frame is monitored."
    }
}
