package com.nextrobotics.swinefarm.tests.face

import com.nextrobotics.swinefarm.pages.face.FacePlacementZonePage
import com.nextrobotics.swinefarm.pages.face.FacePlacementZonePage.Action
import com.nextrobotics.swinefarm.pages.face.FaceVerificationPage
import com.nextrobotics.swinefarm.pages.face.FaceVerificationPage.Button
import com.nextrobotics.swinefarm.pages.face.Point
import com.nextrobotics.swinefarm.pages.face.Zone
import com.nextrobotics.swinefarm.tests.support.FaceZones
import com.nextrobotics.swinefarm.tests.support.near
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull

/** Camera FaceID chưa vẽ vùng đặt mặt. Web không có nút xóa vùng nên cần dev xóa vùng test đã lưu. */
@Tag("TCFACE")
class FaceWithoutZoneTest : FacePassSupport() {
    private val zonePage = FacePlacementZonePage()

    /** Đã bấm lưu vùng test nhưng API chưa trả đúng vùng đó. */
    private var saveUnconfirmed = false

    @Test
    @Tag("TCFACE_046") @Tag("EdgeCase")
    @DisplayName("TCFACE_046 Chưa vẽ vùng vẫn bật được pipeline và nhận diện toàn khung hình; vẽ vùng rồi bật lại thì chỉ nhận trong vùng")
    fun TCFACE_046() {
        requirePeople()
        requireDedicatedPipeline()
        val personA = requireConfig(PERSON_A)
        requireActiveProfile(personA)
        val camera = faceCamera(running = false, key = NO_ZONE_KEY)
        val drawnCamera = requireConfig(CAMERA_KEY)
        if (camera.code == drawnCamera) blocked(1, "camera của $NO_ZONE_KEY cần khác camera của $CAMERA_KEY, camera này đã có vùng")
        FaceZones.requireReadable(drawnCamera, tokenOf(), 1)
        val initial = zoneOf(camera, 1)
        openModule()
        chooseCamera(camera, 2)
        keepPipeline(camera, running = false)
        start(camera, 2)
        val screens = listOf(recentScreen(2))
        fun approvedAt(step: Int, label: String, instruction: String) =
            assertPersonPass(arrival(step, label, instruction, screens, within = LIVE_LIMIT), personA, FaceVerificationPage.APPROVED, step)
        approvedAt(3, "left-edge", "Người A đứng sát mép trái khung hình 5 giây rồi ra khỏi khung hình")
        approvedAt(4, "right-edge", "Người A đứng sát mép phải khung hình 5 giây rồi ra khỏi khung hình")
        stopPipeline(camera, 5)
        // Có thể là vùng thật của camera hoặc vùng mặc định của web: vẽ đè thì không trả lại được bằng cách nhờ dev xóa.
        if (initial?.isFullFrame == false) blocked(6, "API trả vùng $initial ở bước 1 dù camera khai là chưa vẽ vùng, dừng trước khi vẽ để không ghi đè; cần dev xác nhận vùng này")

        keepZone(camera, initial)
        drawZone(camera, 6)
        start(camera, 7)
        val before = recentScreen(8).keys()
        awaitPerson(8, "right-edge-outside-zone", "Người A đứng sát mép phải khung hình, ngoài vùng vừa vẽ, 10 giây rồi ra khỏi khung hình") {}
        assertFalse(face.waitUntil(LIVE_LIMIT) { screens.single().keys() != before }, "Bước 8: danh sách không có dòng mới khi người đứng ngoài vùng")
        // Lượt trong vùng chứng minh pipeline vẫn nhận diện, nên bước 8 không có dòng là do vùng.
        approvedAt(9, "inside-zone", "Người A đứng trong hình bầu dục 5 giây rồi ra khỏi khung hình")
        stopPipeline(camera, 10)
        confirm(10, "zone-removed", listOf(REMOVE_ZONE))
        assertTrue(zoneOf(camera, 11) == initial, "Bước 11: vùng của camera giống bước 1, ban đầu $initial")
        finishWithBlockers()
    }

    private fun zoneOf(camera: FaceCamera, step: Int): Zone? = FaceZones.readIfSaved(camera.code, tokenOf(), step)

    private fun start(camera: FaceCamera, step: Int) {
        startPipeline(camera, step)
        assertTrue(face.waitUntil(OPEN_LIMIT) { verification.runningFrame() != null }, "Bước $step: khung xanh đang chạy hiện")
    }

    /** Ca dừng giữa chừng, hoặc đã bấm lưu mà chưa đọc thấy vùng, thì vẫn nhờ dev xóa vùng test rồi đọc lại API. */
    private fun keepZone(camera: FaceCamera, initial: Zone?) = onTeardown("vùng đặt mặt của camera về lúc chưa vẽ") {
        if (saveUnconfirmed || zoneOf(camera, 0) != initial) {
            confirm(0, "zone-removed-after-stop", listOf(REMOVE_ZONE))
            assertTrue(zoneOf(camera, 0) == initial, "Trả lại: vùng test còn trên camera, cần dev xóa")
        }
    }

    private fun drawZone(camera: FaceCamera, step: Int) {
        verification.press(Button.PLACEMENT_ZONE)
        assertTrue(face.waitUntil(OPEN_LIMIT) { zonePage.visibleDialog() && zonePage.loaded() }, "Bước $step: hộp vùng đặt mặt mở, ảnh đã tải")
        val drawing = zonePage.drawing() ?: blocked(step, "không đo được phần ảnh thực")
        val (from, to) = diagonal(drawing.frames.singleOrNull()?.relativeTo(drawing.image))
        fun onScreen(point: Point) = Point(drawing.image.x + point.x * drawing.image.w / 100, drawing.image.y + point.y * drawing.image.h / 100)
        zonePage.drag(onScreen(from), onScreen(to), touch = false) {}
        val drawn = zonePage.drawing()?.let { Zone.parse(it.label) }
        assertNotNull(drawn, "Bước $step: hộp ghi Position, Size của vùng vừa vẽ")
        assertTrue(sameZone(TARGET, drawn, DRAW_TOLERANCE), "Bước $step: vùng vẽ khoảng $TARGET, đang là $drawn")
        saveUnconfirmed = true
        zonePage.click(Action.SAVE)
        assertTrue(face.waitUntil(SAVE_LIMIT) { !zonePage.visibleDialog() }, "Bước $step: lưu xong, hộp đóng")
        val saved = zoneOf(camera, step)
        assertTrue(saved != null && sameZone(drawn, saved, SAVE_TOLERANCE), "Bước $step: API ghi vùng vừa vẽ $drawn, đang là $saved")
        saveUnconfirmed = false
        assertTrue(face.waitUntil(OPEN_LIMIT) { verification.guide().let { it != null && it.x + it.width <= 0.5 } }, "Bước $step: hình bầu dục ở nửa trái khung trực tiếp")
        assertColor(WHITE, verification.guide()?.stroke, "Bước $step: viền hình bầu dục")
    }

    /** Đường chéo của vùng test, bắt đầu ở góc nằm ngoài khung có sẵn để kéo là vẽ mới, không phải dời khung. */
    private fun diagonal(shown: Zone?): Pair<Point, Point> {
        val near = Point(TARGET.x, TARGET.y)
        val far = TARGET.corner
        val ways = listOf(near to far, far to near, Point(near.x, far.y) to Point(far.x, near.y), Point(far.x, near.y) to Point(near.x, far.y))
        fun Zone.holds(point: Point) = point.x in (x - EDGE)..(corner.x + EDGE) && point.y in (y - EDGE)..(corner.y + EDGE)
        return ways.firstOrNull { (start, _) -> shown?.holds(start) != true } ?: ways.first()
    }

    private fun sameZone(expected: Zone, actual: Zone, tolerance: Double): Boolean =
        expected.values.zip(actual.values).all { (a, b) -> near(b, a, tolerance) }

    private companion object {
        const val NO_ZONE_KEY = "SF_TCFACE_NO_ZONE_CAMERA_ID"
        /** Vùng test của Testcases, tính theo % khung hình. */
        val TARGET = Zone(5.0, 15.0, 35.0, 65.0)
        const val DRAW_TOLERANCE = 3.0
        const val SAVE_TOLERANCE = 0.5
        const val EDGE = 3.0
        const val REMOVE_ZONE = "Dev xóa vùng đặt mặt test vừa lưu của camera trong SF_TCFACE_NO_ZONE_CAMERA_ID, đưa về lúc chưa có vùng"
    }
}
