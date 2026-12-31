package com.nextrobotics.swinefarm.tests.ppe

import com.nextrobotics.swinefarm.api.client.ConfiguredApiClient
import com.nextrobotics.swinefarm.api.client.PigCountingApiClient
import com.nextrobotics.swinefarm.api.spec.CameraListSpec
import com.nextrobotics.swinefarm.api.spec.PigCountingSpec
import com.nextrobotics.swinefarm.api.spec.PpeSpec
import com.nextrobotics.swinefarm.api.spec.PpeSpec.Item
import com.nextrobotics.swinefarm.api.spec.PpeSpec.Status
import com.nextrobotics.swinefarm.pages.common.PigCountingHistoryPage
import com.nextrobotics.swinefarm.pages.common.PigCountingLivePage
import com.nextrobotics.swinefarm.pages.face.Point
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage
import com.nextrobotics.swinefarm.pages.ppe.PpeLogPage
import com.nextrobotics.swinefarm.pages.ppe.PpePage
import org.junit.jupiter.api.assertNotNull
import com.nextrobotics.swinefarm.pages.fmon.ActiveZonePage.Companion.CLEAR
import com.nextrobotics.swinefarm.pages.fmon.ActiveZonePage.Companion.CLOSE
import com.nextrobotics.swinefarm.pages.fmon.ActiveZonePage.Companion.NEW
import com.nextrobotics.swinefarm.pages.fmon.ActiveZonePage.Companion.SAVE
import com.nextrobotics.swinefarm.pages.fmon.ActiveZonePage.Companion.UNDO
import com.nextrobotics.swinefarm.tests.support.near
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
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
        val frameLabel = devTexts("SF_TCPPE_EN_WORK_ZONE_FRAME", 2, "nhãn khung hình")?.singleOrNull()
            ?.replace("{camera}", camera.code)
        assertTrue(zone.count() >= 3, "Bước 2: vùng có ít nhất 3 đỉnh")
        assertColor("#22D3EE", zone.stroke(), "Bước 2: viền vùng")
        zone.vertexColors().forEach { assertColor("#0EA5E9", it, "Bước 2: đỉnh") }
        assertNotNull(zone.lineColor(DRAG_HELP), "Bước 2: hướng dẫn kéo đỉnh")
        if (frameLabel != null) assertNotNull(zone.lineColor(frameLabel), "Bước 2: nhãn khung hình")
        assertAll(
            { assertEquals(BOTTOM, zone.anchor(), "Bước 3: Anchor point mặc định") },
            { assertEquals(listOf(BOTTOM, CENTRE), zone.anchors(), "Bước 3: lựa chọn Anchor point") },
            { assertEquals("3", zone.frames(), "Bước 4: Consecutive frames mặc định") },
        )
        assertNotNull(zone.lineColor(FRAMES_HELP), "Bước 4: câu giải thích số khung")
        assertEquals(emptyList<String>(), listOf(NEW, UNDO, CLEAR, CLOSE, SAVE).filter { zone.state(it) == null }, "Bước 5: nút còn thiếu")

        val saved = savedZone(camera, 6)
        val shown = shownPoints(6)
        assertAll(
            { assertEquals(shown.size, saved.points.size, "Bước 6: số đỉnh") },
            { assertTrue(samePoints(shown, saved.points), "Bước 6: tọa độ các đỉnh") },
            { assertEquals(zone.frames(), saved.frames.toString(), "Bước 6: số khung liên tiếp") },
            { assertEquals("bottom", saved.anchor, "Bước 6: điểm neo") },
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
        keepZone(camera)
        val original = savedZone(camera, 1)
        openAndStart(camera)
        val before = region(1)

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
        val expected = before.mapIndexed { index, (x, y) -> (if (index == vertex) x + SHIFT / image.w else x) to y }
        assertTrue(ppe.waitUntil(OPEN_LIMIT) { samePoints(expected, region(5)) }, "Bước 5: khung camera vẽ vùng mới, đủ đỉnh")
        openZone(camera, 6)
        move(vertex, start, 6)
        save(6, null)
        assertTrue(zone.waitUntil(OPEN_LIMIT) { samePoints(original.points, savedZone(camera, 6).points) }, "Bước 6: vùng về như cũ")
        closeZone(6)
        stop(camera, 7)
        finishWithBlockers()
    }

    @Test
    @Tag("TCPPE_023") @Tag("EdgeCase") @Tag("manual")
    @DisplayName("TCPPE_023 Camera chưa có vùng chấm toàn khung, sau khởi động lại chỉ chấm nửa trái đã vẽ")
    fun TCPPE_023() {
        val camera = sampledCamera("SF_TCPPE_NO_ZONE_CAMERA_ID")
        if (savedZone(camera, 1).points.isNotEmpty()) blocked(1, "camera fixture cần chưa có vùng PPE")
        keepZone(camera)
        open()
        select(camera, 2)
        start(camera, 2)
        assertEquals(null, video.dashedRegion(), "Bước 2: không có viền vùng")
        listOf("trái", "phải").forEachIndexed { index, side ->
            assertScored(pass(camera, 3, "edge-${index + 1}", "$NO_BOOTS, đi qua mép $side khung hình"),
                3, Status.NON_COMPLIANT, listOf(Item.BOOTS))
        }

        openZone(camera, 4)
        val image = zone.photo.imageBox() ?: blocked(4, "không đo được khung hình")
        val vertices = listOf(0.05 to 0.05, 0.49 to 0.05, 0.49 to 0.95, 0.05 to 0.95)
        vertices.forEach { (x, y) -> zone.add(Point(image.x + image.w * x, image.y + image.h * y)) }
        save(4, null)
        assertTrue(zone.waitUntil(OPEN_LIMIT) { samePoints(vertices, savedZone(camera, 4).points) }, "Bước 4: đã lưu bốn đỉnh nửa trái")
        closeZone(4)
        stop(camera, 5)
        start(camera, 5)
        assertTrue(ppe.waitUntil { video.dashedRegion() != null && samePoints(vertices, region(5)) }, "Bước 5: pipeline dùng vùng nửa trái")
        pass(camera, 6, "outside", "$NO_BOOTS, đi hai lượt qua mép phải ngoài vùng", count = 0)
        assertScored(pass(camera, 7, "inside", "$NO_BOOTS, đi qua vùng nửa trái"), 7, Status.NON_COMPLIANT, listOf(Item.BOOTS))
        stop(camera, 8)
        openZone(camera, 8)
        zone.click(CLEAR)
        save(8, null)
        closeZone(8)
        assertTrue(ppe.waitUntil { savedZone(camera, 8).points.isEmpty() }, "Bước 8: API trả vùng trống")
        finishWithBlockers()
    }

    @Test
    @Tag("TCPPE_020") @Tag("E2ECase") @Tag("manual")
    @DisplayName("TCPPE_020 Vi phạm PPE và sửa vùng PPE độc lập với phiên và vùng đếm heo trên cùng camera")
    fun TCPPE_020() {
        val camera = sampledCamera("SF_TCPPE_SHARED_PIG_CAMERA_ID")
        val activePath = requireConfig("SF_TCWALL_PIG_ACTIVE_PATH")
        val resetLabel = requireConfig("SF_TCPIG_RESET_CONFIRM")
        val expected = requireConfig("SF_TCPPE_PIG_EXPECTED_COUNT").toIntOrNull()?.takeIf { it > 1 }
            ?: blocked(1, "cần clip có heo trước và sau lượt người thiếu ủng")
        val inventory = PigCountingApiClient(tokenOf()).use { client ->
            CameraListSpec.completeManagementList(assertOk(client.cameras(0), 1, "API camera đếm"))
        } ?: blocked(1, "cần danh sách camera đếm đầy đủ")
        if (inventory.none { it.identity == camera.code }) blocked(1, "camera PPE cần được gán cả Pig Counting")
        fun active(step: Int) = PigCountingApiClient(tokenOf()).use { client ->
            val contract = PigCountingSpec.activeSessionState(assertOk(client.activeSession(activePath, camera.code), step, "API phiên đếm"))
            assertNotNull(contract, "Bước $step: đúng cấu trúc phiên đếm")
            contract.session
        }
        if (active(1) != null) blocked(1, "camera chung cần chưa có phiên đếm")
        val ppeBefore = savedZone(camera, 1)
        val pigRead = confirmedCall("SF_TCPPE_PIG_ZONE_GET", 1, mapOf("cameraId" to camera.code), "cameraId")
        val fields = requireConfig("SF_TCPPE_PIG_ZONE_FIELDS")
        val size = requireConfig("SF_TCPPE_PIG_ZONE_SIZE")
        fun pigRegion(step: Int) = ConfiguredApiClient(tokenOf()).use { client ->
            val result = assertOk(client.send(pigRead), step, "API vùng đếm heo")
            PpeSpec.workZone(result, fields, size) ?: blocked(step, "thiếu tọa độ vùng đếm heo")
        }
        if (pigRead.method != "GET") blocked(1, "request vùng đếm heo cần là GET")
        val pigBefore = pigRegion(1)
        if (ppeBefore.points.size < 3 || pigBefore.points.size < 3 || ppeBefore.points == pigBefore.points) {
            blocked(1, "cần hai vùng đã vẽ riêng biệt")
        }
        keepZone(camera)
        open()
        select(camera, 2)
        openZone(camera, 2)
        val image = zone.photo.imageBox() ?: blocked(2, "không đo được khung hình")
        val vertex = (0 until zone.count()).firstOrNull { zone.center(it).x + SHIFT < image.corner.x }
            ?: blocked(2, "cần đỉnh còn chỗ trống 40 px bên phải")
        val originalVertex = zone.center(vertex)
        move(vertex, Point(originalVertex.x + SHIFT, originalVertex.y), 2)
        val moved = shownPoints(2)
        save(2, null)
        assertTrue(zone.waitUntil { samePoints(moved, savedZone(camera, 3).points) },
            "Bước 3: API vùng PPE trả đỉnh mới")
        assertEquals(pigBefore, pigRegion(3), "Bước 3: vùng đếm heo giữ nguyên")
        closeZone(3)
        start(camera, 4)
        openNewTab()
        val pig = PigCountingPage()
        val controls = pig.onSameTab(::PigCountingLivePage)
        pig.navigate(PigCountingPage.PATH)
        assertTrue(pig.waitUntil { pig.visible(PigCountingPage.TITLE) } && controls.selectScope(camera.zone, camera.code, camera.name),
            "Bước 5: chọn đúng Pig Counting và camera chung")
        val batch = "TCP" + runName.removePrefix("TC")
        fun reset(step: Int) {
            val owned = active(step) ?: return
            assertEquals(camera.code to batch, owned.cameraId to owned.batchCode, "Bước $step: chỉ Reset phiên đúng camera và mã lô test")
            assertTrue(controls.openReset() && controls.confirmReset(batch, resetLabel), "Bước $step: Reset đúng mã lô")
            assertTrue(controls.waitUntil { active(step) == null }, "Bước $step: camera không còn phiên đang chạy")
        }
        pig.fill(PigCountingPage.BATCH, batch)
        pig.fill(PigCountingPage.EXPECTED, expected.toString())
        pig.choose(PigCountingPage.DIRECTION, PigCountingPage.INBOUND)
        assertTrue(pig.enabled(PigCountingPage.START), "Bước 5: nút Start bấm được")
        onTeardown("dọn phiên đếm của lượt chạy") { reset(9) }
        pig.press(PigCountingPage.START)
        assertTrue(pig.waitUntil { pig.visible(PigCountingPage.RUNNING) && active(5)?.batchCode == batch }, "Bước 5: phiên test RUNNING")
        val watch = pig.onSameTab(::PigCountingPage)
        confirm(6, "pig-before-worker", listOf("Phát đoạn đầu có heo, tạm dừng trước lúc người thiếu ủng đi qua"))
        assertTrue(watch.waitUntil { (watch.count() ?: 0) > 0 }, "Bước 6: heo trước lượt PPE đã được đếm")
        val beforeWorker = watch.count()
        switchToTab(0)
        val violation = pass(camera, 6, "worker-only", "Phát đoạn chỉ có người thiếu ủng đi qua, tạm dừng trước nhóm heo tiếp").single()
        assertScored(listOf(violation), 7, Status.NON_COMPLIANT, listOf(Item.BOOTS))
        assertEquals(beforeWorker, watch.count(), "Bước 6: người không làm tăng số đếm")
        assertEquals(batch, active(6)?.batchCode, "Bước 6: phiên vẫn RUNNING sau vi phạm")
        confirm(6, "pig-after-worker", listOf("Phát phần còn lại có heo tới hết clip"))
        assertTrue(watch.waitUntil { watch.count() == expected && active(6)?.aiCount == expected },
            "Bước 6: số đếm tiếp tục tăng theo tổng heo mẫu")
        val final = watch.count()
        openLog(7)
        val row = rowOf(violation, 7)
        assertEquals(listOf(NON_COMPLIANT, "Boots"), listOf(row.text(PpeLogPage.STATUS), row.text(PpeLogPage.MISSING)),
            "Bước 7: nhật ký ghi vi phạm thiếu ủng của camera chung")
        switchToTab(1)
        assertTrue(watch.visible(PigCountingPage.RUNNING), "Bước 8: phiên vẫn RUNNING")
        assertEquals(final, watch.count(), "Bước 8: AI Count giữ nguyên")
        reset(9)
        val history = PigCountingHistoryPage()
        history.openHistory()
        assertTrue(history.waitForTable() && history.waitUntil {
            history.records().any { it.getOrNull(1) == batch && it.getOrNull(9) == "Cancelled" }
        }, "Bước 9: phiên đúng mã lô chuyển Cancelled")
        switchToTab(0)
        ppe.openTab(PpePage.Tab.VERIFICATION)
        stop(camera, 10)
        openZone(camera, 10)
        move(vertex, originalVertex, 10)
        save(10, null)
        assertTrue(zone.waitUntil { samePoints(ppeBefore.points, savedZone(camera, 10).points) }, "Bước 10: vùng PPE về như cũ")
        closeZone(10)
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
        const val FRAMES_HELP = "How many consecutive frames a worker must stay inside the zone before PPE is checked. Higher values filter noise better; lower values react faster."
        const val BOTTOM = "Bottom of the box (touching the floor)"
        const val CENTRE = "Centre of the box"
        const val SHIFT = 40

        /** Sai số tỉ lệ khung hình, khoảng 4 px trên khung rộng 800 px. */
        const val POINT_TOLERANCE = 0.005
    }
}
