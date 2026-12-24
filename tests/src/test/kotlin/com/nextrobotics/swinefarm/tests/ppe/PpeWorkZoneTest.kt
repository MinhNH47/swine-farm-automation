package com.nextrobotics.swinefarm.tests.ppe

import com.nextrobotics.swinefarm.pages.face.Point
import com.nextrobotics.swinefarm.pages.fmon.ActiveZonePage.Companion.CLEAR
import com.nextrobotics.swinefarm.pages.fmon.ActiveZonePage.Companion.CLOSE
import com.nextrobotics.swinefarm.pages.fmon.ActiveZonePage.Companion.NEW
import com.nextrobotics.swinefarm.pages.fmon.ActiveZonePage.Companion.SAVE
import com.nextrobotics.swinefarm.pages.fmon.ActiveZonePage.Companion.UNDO
import com.nextrobotics.swinefarm.tests.support.near
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

class PpeWorkZoneTest : PpeConfigSupport() {

    @Test
    @Tag("TCPPE_010") @Tag("HappyCase")
    @DisplayName("TCPPE_010 Hộp Work zone: tiêu đề, mã camera, vùng nhiều cạnh, điểm neo, số khung liên tiếp, các nút, khớp API")
    fun TCPPE_010() {
        val camera = stoppedCamera()
        keepZone(camera)
        open()
        select(camera, 1)
        openZone(camera, 1)
        val texts = devTexts("SF_TCPPE_EN_WORK_ZONE", 2, "nhãn khung hình, câu giải thích số khung")?.map { it.replace("{camera}", camera.code) }
        assertTrue(zone.count() >= 3, "Bước 2: vùng có ít nhất 3 đỉnh")
        assertColor("#22D3EE", zone.stroke(), "Bước 2: viền vùng")
        zone.vertexColors().forEach { assertColor("#0EA5E9", it, "Bước 2: đỉnh") }
        assertNotNull(zone.lineColor(DRAG_HELP), "Bước 2: hướng dẫn kéo đỉnh")
        if (texts != null) assertNotNull(zone.lineColor(texts.first()), "Bước 2: nhãn khung hình")
        assertAll(
            { assertEquals(BOTTOM, zone.anchor(), "Bước 3: Anchor point mặc định") },
            { assertEquals(listOf(BOTTOM, CENTRE), zone.anchors(), "Bước 3: lựa chọn Anchor point") },
            { assertEquals("3", zone.frames(), "Bước 4: Consecutive frames mặc định") },
        )
        if (texts != null) assertNotNull(zone.lineColor(texts.last()), "Bước 4: câu giải thích số khung")
        assertEquals(emptyList<String>(), listOf(NEW, UNDO, CLEAR, CLOSE, SAVE).filter { zone.state(it) == null }, "Bước 5: nút còn thiếu")

        val saved = savedZone(camera, 6)
        val shown = shownPoints(6)
        val anchors = devTexts("SF_TCPPE_ANCHOR_VALUES", 6, "giá trị điểm neo trong API")
        assertAll(
            { assertEquals(shown.size, saved.points.size, "Bước 6: số đỉnh") },
            { assertTrue(samePoints(shown, saved.points), "Bước 6: tọa độ các đỉnh") },
            { assertEquals(zone.frames(), saved.frames.toString(), "Bước 6: số khung liên tiếp") },
            { if (anchors != null) assertEquals(anchors.first(), saved.anchor, "Bước 6: điểm neo") },
        )
        closeZone(7)
        assertEquals(saved, savedZone(camera, 7), "Bước 7: Close không lưu thay đổi")
        finishWithBlockers()
    }

    @Test
    @Tag("TCPPE_011") @Tag("HappyCase")
    @DisplayName("TCPPE_011 Lưu vùng khi pipeline đang chạy: báo chỉ áp dụng sau khi khởi động lại, khởi động lại thì khung camera vẽ vùng mới")
    fun TCPPE_011() {
        val camera = dedicatedCamera()
        requireConfig(SAVE_ZONE)
        val original = savedZone(camera, 1)
        openAndStart(camera)
        val before = region(1)
        keepZone(camera)

        openZone(camera, 2)
        val image = zone.photo.imageBox() ?: blocked(2, "không đo được khung hình")
        val vertex = (0 until zone.count()).filter { zone.center(it).x + SHIFT < image.corner.x }.maxByOrNull { zone.center(it).x }
            ?: blocked(2, "vùng cần có đỉnh cách mép phải khung hình hơn $SHIFT px")
        val start = zone.center(vertex)
        move(vertex, Point(start.x + SHIFT, start.y), 2)
        val moved = shownPoints(2)
        save(2, "SF_TCPPE_EN_ZONE_SAVED")
        assertTrue(zone.waitUntil(OPEN_LIMIT) { samePoints(moved, savedZone(camera, 3).points) }, "Bước 3: API trả tọa độ vùng mới")

        closeZone(4)
        assertTrue(!ppe.waitUntil(LIVE_LIMIT) { !samePoints(before, region(4)) }, "Bước 4: pipeline đang chạy vẫn vẽ vùng cũ")
        stop(camera, 5)
        start(camera, 5)
        val shift = SHIFT / image.w
        assertTrue(
            ppe.waitUntil(OPEN_LIMIT) {
                region(5).withIndex().all { (index, point) ->
                    near(point.first - before[index].first, if (index == vertex) shift else 0.0, POINT_TOLERANCE)
                }
            },
            "Bước 5: khung camera vẽ vùng mới",
        )
        openZone(camera, 6)
        move(vertex, start, 6)
        save(6, null)
        assertTrue(zone.waitUntil(OPEN_LIMIT) { samePoints(original.points, savedZone(camera, 6).points) }, "Bước 6: vùng về như cũ")
        closeZone(6)
        stop(camera, 7)
        finishWithBlockers()
    }

    private fun move(vertex: Int, target: Point, step: Int) {
        zone.photo.drag(zone.center(vertex), target, touch = false) {}
        val end = zone.center(vertex)
        assertTrue(near(end.x, target.x, 2.0) && near(end.y, target.y, 2.0), "Bước $step: đỉnh theo chuột")
    }

    /** [notice] là biến chứa dòng báo màu xanh; TC chỉ nêu chữ ở lần lưu khi pipeline đang chạy. */
    private fun save(step: Int, notice: String?) {
        assertEquals(true, zone.state(SAVE)?.enabled, "Bước $step: Save zone bấm được")
        zone.click(SAVE)
        val text = notice?.let { devTexts(it, step, "dòng báo đã lưu vùng")?.first() } ?: return
        assertTrue(zone.waitUntil { zone.lineColor(text)?.isGreen == true }, "Bước $step: dòng chữ xanh báo đã lưu vùng")
    }

    /** Các đỉnh trong hộp theo tỉ lệ khung hình. */
    private fun shownPoints(step: Int): List<Pair<Double, Double>> {
        val image = zone.photo.imageBox() ?: blocked(step, "không đo được khung hình")
        return (0 until zone.count()).map(zone::center).map { (it.x - image.x) / image.w to (it.y - image.y) / image.h }
    }

    private fun region(step: Int): List<Pair<Double, Double>> =
        video.regionPoints()?.map { it.x to it.y } ?: blocked(step, "không đọc được đa giác PPE monitoring zone ở khung camera")

    private fun samePoints(a: List<Pair<Double, Double>>, b: List<Pair<Double, Double>>): Boolean = a.size == b.size &&
        a.zip(b).all { (p, q) -> near(p.first, q.first, POINT_TOLERANCE) && near(p.second, q.second, POINT_TOLERANCE) }

    private companion object {
        const val DRAG_HELP = "Drag a corner to move it. Right-click (or Alt-click) a corner to remove it."
        const val BOTTOM = "Bottom of the box (touching the floor)"
        const val CENTRE = "Centre of the box"
        const val SHIFT = 40

        /** Sai số tỉ lệ khung hình, khoảng 4 px trên khung rộng 800 px. */
        const val POINT_TOLERANCE = 0.005
    }
}
