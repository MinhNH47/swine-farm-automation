package com.nextrobotics.swinefarm.tests.fmon

import com.google.gson.JsonElement
import com.nextrobotics.swinefarm.api.client.ApiCall
import com.nextrobotics.swinefarm.api.client.ConfiguredApiClient
import com.nextrobotics.swinefarm.api.spec.MonitoringSpec
import com.nextrobotics.swinefarm.pages.face.Point
import com.nextrobotics.swinefarm.pages.face.Zone
import com.nextrobotics.swinefarm.pages.fmon.ActiveZonePage.Companion.CLEAR
import com.nextrobotics.swinefarm.pages.fmon.ActiveZonePage.Companion.CLOSE
import com.nextrobotics.swinefarm.pages.fmon.ActiveZonePage.Companion.NEW
import com.nextrobotics.swinefarm.pages.fmon.ActiveZonePage.Companion.SAVE
import com.nextrobotics.swinefarm.pages.fmon.ActiveZonePage.Companion.UNDO
import com.nextrobotics.swinefarm.tests.support.near
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull

class ActiveZoneTest : PipelineSupport() {
    private fun stored(step: Int) = assertOk(api { zone(code) }, step, "vùng Monitoring").json
        ?.takeUnless { it.isJsonNull } ?: blocked(step, "không đọc được vùng đã lưu")

    /** Mở hộp có vùng đã lưu. Trả về phần đóng hộp ở bước [last], kiểm là chưa lưu gì. */
    private fun edit(last: Int): () -> Unit {
        open()
        select()
        val before = stored(1)
        openZone(1)
        assertTrue(zone.count() >= 3, "Bước 1: có đa giác đã lưu")
        return {
            zone.click(CLOSE)
            assertTrue(zone.waitUntil { !zone.photo.visibleDialog() }, "Bước $last: Close đóng hộp")
            assertTrue(stored(last) == before, "Bước $last: Close giữ nguyên dữ liệu vùng")
        }
    }

    private fun point(x: Double, y: Double) = zone.point(x, y) ?: blocked(1, "thiếu kích thước phần ảnh thực")

    private fun saveLocked() = zone.state(SAVE)?.let { !it.enabled && it.dimmed } == true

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
                assertEquals(ANCHOR, MonitoringSpec.anchor(response), "Bước 4: anchor")
                assertEquals(MIN_FRAMES, MonitoringSpec.minFrames(response), "Bước 4: minFrames")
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
        assertNull(controls.draw(LEFT_HALF), "Bước 8: vẽ lại vùng 4 đỉnh")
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
    @DisplayName("TCFMON_011 Lưu vùng mới khi pipeline chưa chạy: khối trực tiếp hiện vùng mới, API ghi đủ 4 đỉnh, vùng PPE của camera không đổi")
    fun TCFMON_011() {
        open()
        val camera = camera()
        select(camera = camera)
        val before = outlineBox(1)
        openZone(1)
        val original = originalZone(1)
        requireDedicatedPipeline()
        val ppeCall = ppeZoneCall(6)
        val ppeZone = ppeCall?.let { readPpeZone(it, 6) }
        // Hai vùng gần giống nhau thì không phân biệt được vùng mới với vùng cũ còn hiện.
        val drawn = LEFT_ZONES.first { !isSameBox(boundsOf(it), boundsOf(original.corners)) }
        keepZone(original, camera)

        saveZone(drawn, 3)
        independently(
            { assertOutline(4, "vùng mới ở nửa trái") { it.corner.x <= HALF && !isSameBox(it, before) } },
            {
                val response = assertOk(api { zone(code) }, 5, "vùng Monitoring")
                val corners = MonitoringSpec.zone(response)?.points()
                assertNotNull(corners, "Bước 5: API ghi các đỉnh theo % khung hình")
                assertTrue(sameCorners(drawn, corners), "Bước 5: 4 đỉnh vừa vẽ, đang là $corners")
                assertEquals(ANCHOR, MonitoringSpec.anchor(response), "Bước 5: điểm neo")
                assertEquals(MIN_FRAMES, MonitoringSpec.minFrames(response), "Bước 5: số khung liên tiếp")
            },
            { ppeCall?.let { assertTrue(readPpeZone(it, 6) == ppeZone, "Bước 6: vùng PPE của $code không đổi") } },
        )

        openZone(7)
        saveZone(original.corners, 7, original.saved)
        finishWithBlockers()
    }

    /** Request đọc vùng PPE do dev cung cấp; chưa có thì chỉ bước này chờ, các bước khác vẫn chạy. */
    private fun ppeZoneCall(step: Int): ApiCall? {
        val call = devCall(PPE_ZONE, step, mapOf("cameraId" to code)) ?: return null
        if (call.method != "GET" || code !in call.path) blocked(step, "$PPE_ZONE phải là request GET có {cameraId}")
        return call
    }

    private fun readPpeZone(call: ApiCall, step: Int): JsonElement {
        val json = assertOk(ConfiguredApiClient(tokenOf()).use { it.send(call) }, step, "vùng PPE").json
        return json?.takeIf(MonitoringSpec::hasPolygon) ?: blocked(step, "camera $code cần đã có vùng PPE")
    }

    private fun boundsOf(corners: List<Point>): Zone {
        val left = corners.minOf { it.x }
        val top = corners.minOf { it.y }
        return Zone(left, top, corners.maxOf { it.x } - left, corners.maxOf { it.y } - top)
    }

    @Test
    @Tag("TCFMON_012") @Tag("E2ECase")
    @DisplayName("TCFMON_012 Đổi vùng khi pipeline đang chạy: áp dụng ngay sau khi lưu, không phải tắt rồi bật lại; người đi ngoài vùng mới không sinh lượt")
    fun TCFMON_012() {
        open()
        val camera = camera(active = true)
        select(active = true, camera = camera)
        val before = outlineBox(1)
        openZone(1)
        val original = originalZone(1)
        if (original.corners.any { it.x > HALF }) blocked(1, "vùng đang lưu phải nằm trọn ở nửa trái khung hình")
        requirePeople()
        requireDedicatedPipeline()
        val visitor = listOf(registered(person))
        keepZone(original, camera)

        saveZone(RIGHT_HALF, 2)
        assertOutline(2, "vùng mới ở nửa phải") { it.x >= HALF }
        assertStillWatching(2)
        observePass(3, "right-half", "Người A đi vào giữa nửa phải khung hình rồi ra khỏi khung hình", visitor)
        assertNoPass(4, "left-half-outside-zone", "Người A đi vào giữa nửa trái khung hình, ngoài vùng vừa vẽ, rồi ra khỏi khung hình", quietMs = OUTSIDE_WINDOW)

        openZone(5)
        saveZone(original.corners, 5, original.saved)
        assertOutline(5, "vùng ban đầu") { isSameBox(it, before) }
        // Lượt trong vùng chứng minh pipeline vẫn nhận diện, nên bước 4 không có lượt là do vùng.
        observePass(6, "original-zone", "Người A đi vào vùng ban đầu ở nửa trái khung hình rồi ra khỏi khung hình", visitor)
        assertStillWatching(6)
        finishWithBlockers()
    }

    private fun assertStillWatching(step: Int) {
        assertTrue(view.isWatching(), "Bước $step: khung xanh đang chạy còn hiện")
        assertTrue(running(code, step), "Bước $step: pipeline vẫn chạy")
    }

    private companion object {
        const val PPE_ZONE = "SF_TCFMON_API_PPE_ZONE"

        /** Thời gian chờ ở bước 4 của TCFMON_012. */
        const val OUTSIDE_WINDOW = 10_000L

        /** Hai vùng ở nửa trái, khác nhau đủ để luôn có một vùng khác vùng đang lưu. */
        val LEFT_ZONES = listOf(LEFT_HALF, listOf(Point(.1, .2), Point(.4, .2), Point(.4, .7), Point(.1, .7)))
        const val ZONE_NOTE = "Only faces inside the active zone are recognised and logged. Without a zone, the whole frame is monitored."
    }
}
