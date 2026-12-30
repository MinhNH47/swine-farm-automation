package com.nextrobotics.swinefarm.tests.fpz

import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.pages.face.FacePlacementZonePage
import com.nextrobotics.swinefarm.pages.face.Point
import com.nextrobotics.swinefarm.pages.face.Zone
import com.nextrobotics.swinefarm.pages.face.isFrameRequest
import com.nextrobotics.swinefarm.tests.support.FaceZones
import com.nextrobotics.swinefarm.tests.support.OfflineConfig
import com.nextrobotics.swinefarm.tests.support.withMarkup
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.function.Executable
import org.opentest4j.TestAbortedException
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.round

/** Điều kiện "đã lưu vùng đặt mặt", cách trả vùng gốc và nhận request lấy ảnh, thử bằng response và vùng tự đặt. */
class PlacementOfflineTest {
    private val config = OfflineConfig()

    /** Vùng trên máy chủ giả; null là không có vùng. */
    private var stored: Zone? = ORIGINAL
    private val sends = mutableListOf<Zone>()

    /** Lệnh lưu có hiệu lực sau khi API được đọc thêm ngần này lần. */
    private var late: Pair<Int, Zone>? = null

    @BeforeEach
    fun fields() = config.set("SF_TCFPZ_SCALE" to "100", "SF_TCFACE_ROI_FIELDS" to "roi.x|roi.y|roi.w|roi.h")

    @AfterEach
    fun restore() = config.restore()

    private fun response(zone: Zone?) =
        ApiResult(200, if (zone == null) """{"roi":null}""" else """{"roi":{"x":${zone.x},"y":${zone.y},"w":${zone.w},"h":${zone.h}}}""")

    private fun read(): ApiResult {
        late?.let { (reads, zone) ->
            late = if (reads == 0) null.also { stored = zone } else reads - 1 to zone
        }
        return response(stored)
    }

    private fun zoneReturn(read: () -> ApiResult? = ::read) = ZoneReturn("cam-a", ORIGINAL, 1_000, read) { _, done -> (1..5).any { done() } }

    private fun save(zone: Zone) {
        sends += zone
        stored = zone
    }

    // ── Pre-condition ─────────────────────────────────────────────────────────

    @Test
    @DisplayName("Chưa lưu vùng và khai sai tên trường đều Blocked nhưng nêu lý do khác nhau; đọc được thì trả đúng vùng")
    fun missingZoneIsNotAWrongFieldName() {
        fun reason(result: ApiResult, vararg others: ApiResult) =
            assertThrows(TestAbortedException::class.java) { FaceZones.requireSaved(result, 1) { others.toList() } }.message.orEmpty()

        assertAll(
            { assertEquals(ORIGINAL, FaceZones.requireSaved(response(ORIGINAL), 1) { emptyList() }) },
            { assertTrue(reason(response(null), response(DRAFT)).contains("chưa lưu vùng đặt mặt")) },
            { assertTrue(reason(response(null)).contains("SF_TCFACE_ROI_FIELDS"), "không có camera nào để đối chứng") },
            { assertTrue(reason(response(null), response(null)).contains("SF_TCFACE_ROI_FIELDS")) },
        )
        config.set("SF_TCFACE_ROI_FIELDS" to "roi.left|roi.top|roi.width|roi.height")
        assertTrue(reason(response(ORIGINAL), response(DRAFT)).contains("SF_TCFACE_ROI_FIELDS"), "camera có vùng thật mà khai sai tên trường")
    }

    // ── Trả vùng gốc ──────────────────────────────────────────────────────────

    @Test
    @DisplayName("Vùng chưa đổi thì không gửi lệnh nào; vùng đã đổi thì gửi một lần và chờ API xác nhận")
    fun sendsOnlyWhenTheZoneChanged() {
        zoneReturn().putBack { save(ORIGINAL) }
        assertEquals(emptyList<Zone>(), sends)
        stored = DRAFT
        zoneReturn().apply { sending(DRAFT) }.putBack { save(ORIGINAL) }
        assertAll({ assertEquals(listOf(ORIGINAL), sends) }, { assertEquals(ORIGINAL, stored) })
    }

    @Test
    @DisplayName("Lệnh lưu của ca được ghi muộn: chờ thấy vùng mới rồi mới trả, không kết luận sớm là vùng chưa đổi")
    fun waitsForALateSave() {
        late = 2 to DRAFT
        zoneReturn().apply { sending(DRAFT) }.putBack { save(ORIGINAL) }
        assertAll({ assertEquals(listOf(ORIGINAL), sends) }, { assertEquals(ORIGINAL, stored) })
    }

    @Test
    @DisplayName("Lệnh lưu không rõ kết quả mà vùng vẫn như cũ thì báo lỗi, vì vùng còn có thể đổi; server đã từ chối thì không báo")
    fun unknownResultIsReported() {
        assertProblem(zoneReturn().apply { sending(DRAFT) }) { save(ORIGINAL) }
        zoneReturn().apply { sending(DRAFT); settled() }.putBack { save(ORIGINAL) }
        assertEquals(emptyList<Zone>(), sends)
    }

    @Test
    @DisplayName("Vùng kéo trả lệch vùng gốc trong 1 px được nhận; vùng lệch như vậy do nguyên nhân khác thì không")
    fun acceptsTheZoneThatWasDraggedBack() {
        stored = DRAGGED
        zoneReturn().apply { returning(DRAGGED); settled() }.putBack { save(ORIGINAL) }
        assertEquals(emptyList<Zone>(), sends)
        zoneReturn().putBack { save(ORIGINAL) }
        assertEquals(listOf(ORIGINAL), sends)
    }

    @Test
    @DisplayName("Web làm mất vùng thì trả lại; API không đọc được thì không ghi đè và báo camera cần dev sửa")
    fun missingZoneIsRestored() {
        stored = null
        zoneReturn().apply { sending(DRAFT); settled() }.putBack { save(ORIGINAL) }
        assertEquals(listOf(ORIGINAL), sends)
        assertProblem(zoneReturn(read = { null })) { save(ORIGINAL) }
        assertEquals(1, sends.size, "không ghi khi chưa biết vùng đang lưu")
    }

    @Test
    @DisplayName("Thao tác trả lại lỗi, bị Blocked hoặc không có hiệu lực: đều báo lỗi nêu camera và vùng gốc")
    fun failedRestoreIsAnError() {
        stored = DRAFT
        val attempts = listOf<() -> Unit>({ error("nút Save zone không bấm được") }, { throw TestAbortedException("Blocked: thiếu chỗ kéo") }, {})
        assertAll(attempts.map { send -> Executable { assertProblem(zoneReturn().apply { sending(DRAFT) }, send) } })
    }

    private fun assertProblem(zone: ZoneReturn, send: () -> Unit) {
        val message = assertThrows(AssertionError::class.java) { zone.putBack(send) }.message.orEmpty()
        assertTrue("cam-a" in message && ORIGINAL.toString() in message, message)
    }

    @Test
    @DisplayName("Kéo trả từ mọi vị trí: không lần kéo nào vượt mép ảnh, kết quả lệch vùng gốc không quá 1 px dù chuột làm tròn px")
    fun dragsBackWithinOnePixel() {
        val zones = listOf(
            Zone(0.0, 0.0, 40.0, 60.0), Zone(59.97, 39.96, 40.03, 60.04), Zone(33.33, 12.5, 25.0, 50.0),
            Zone(5.0, 80.0, 90.0, 20.0), Zone(70.0, 2.0, 4.0, 96.0), Zone(0.0, 0.0, 100.0, 100.0),
        )
        assertAll(zones.flatMap { original -> zones.map { original to it } }.map { (original, start) ->
            Executable {
                val page = DragPage(start)
                dragBack(original, page.label(), page::resize, page::move)
                val error = page.zone.values.zip(original.values).map { (a, b) -> a - b }
                val pixel = listOf(100 / IMAGE_WIDTH, 100 / IMAGE_HEIGHT, 100 / IMAGE_WIDTH, 100 / IMAGE_HEIGHT)
                assertTrue(error.zip(pixel).all { (e, one) -> abs(e) <= one + LABEL_TOLERANCE }, "từ $start về $original còn lệch $error")
            }
        })
    }

    @Test
    @DisplayName("Kéo trả bằng chuột trên hộp tự viết: đọc đúng dòng Position, Size và đưa vùng về vùng gốc")
    fun dragsBackOnAPage() = withMarkup(DIALOG) { tab ->
        val page = FacePlacementZonePage(tab)
        assertTrue(page.waitUntil { page.loaded() })
        val original = Zone(33.33, 12.5, 25.0, 50.0)
        fun drawing() = page.drawing() ?: error("không đo được hộp")
        fun label() = page.labelled() ?: error("không đọc được dòng Position, Size")
        fun drag(from: Point, dx: Double, dy: Double): Zone {
            val image = drawing().image
            page.drag(from, Point(from.x + dx * image.w / 100, from.y + dy * image.h / 100)) {}
            return label()
        }
        assertEquals(Zone(40.0, 20.0, 50.0, 30.0), label())
        dragBack(
            original, label(),
            resize = { now, target -> drag(drawing().frames.single().corner, target.w - now.w, target.h - now.h) },
            move = { now, target -> drag(drawing().frames.single().center, target.x - now.x, target.y - now.y) },
        )
        assertTrue(sameZone(original, label(), 100 / IMAGE_HEIGHT + LABEL_TOLERANCE), "vùng sau khi kéo trả ${label()}")
    }

    /** Trang giả: chuột chỉ tới px nguyên, nhãn ghi một chữ số thập phân, vùng không ra khỏi ảnh. */
    private class DragPage(var zone: Zone) {
        fun label() = Zone.from(zone.values.map { round(it * 10) / 10 })

        private fun moved(from: Double, delta: Double, size: Double) = floor((from + delta) * size / 100) * 100 / size - floor(from * size / 100) * 100 / size

        fun resize(now: Zone, target: Zone): Zone {
            requireInside(target)
            val dx = moved(zone.corner.x, target.w - now.w, IMAGE_WIDTH)
            val dy = moved(zone.corner.y, target.h - now.h, IMAGE_HEIGHT)
            zone = zone.copy(w = minOf(zone.w + dx, 100 - zone.x), h = minOf(zone.h + dy, 100 - zone.y))
            return label()
        }

        fun move(now: Zone, target: Zone): Zone {
            requireInside(target)
            val dx = moved(zone.center.x, target.x - now.x, IMAGE_WIDTH)
            val dy = moved(zone.center.y, target.y - now.y, IMAGE_HEIGHT)
            zone = zone.copy(x = (zone.x + dx).coerceIn(0.0, 100 - zone.w), y = (zone.y + dy).coerceIn(0.0, 100 - zone.h))
            return label()
        }

        private fun requireInside(target: Zone) =
            assertTrue(target.x >= 0 && target.y >= 0 && target.corner.x <= 100.000001 && target.corner.y <= 100.000001 && target.w >= 4 && target.h >= 4, "đích $target")
    }

    // ── Request lấy ảnh ───────────────────────────────────────────────────────

    @Test
    @DisplayName("Chỉ nhận request lấy ảnh đúng đường dẫn và đúng camera; tham số chống cache không ảnh hưởng")
    fun recognisesTheFrameRequest() {
        fun preview(url: String) = isFrameRequest(url, FacePlacementZonePage.PREVIEW, "cam 1")
        val custom = "/api/cameras/{cameraId}/frame?size=full"
        assertAll(
            { assertTrue(preview("/api/ai-services/faceid/preview?camera=cam%201&t=17")) },
            { assertFalse(preview("/api/ai-services/faceid/preview?camera=cam%2012")) },
            { assertFalse(preview("/api/ai-services/faceid/preview?camera=cam%201&camera=cam%202")) },
            { assertFalse(preview("/api/ai-services/faceid/preview")) },
            { assertFalse(preview("/api/ai-services/faceid/state?camera=cam%201")) },
            { assertTrue(isFrameRequest("/api/cameras/cam-a/frame?t=1&size=full", custom, "cam-a")) },
            { assertFalse(isFrameRequest("/api/cameras/cam-b/frame?size=full", custom, "cam-a")) },
        )
    }

    private companion object {
        val ORIGINAL = Zone(20.0, 30.0, 40.0, 50.0)
        val DRAFT = Zone(25.0, 30.0, 40.0, 50.0)
        val DRAGGED = Zone(20.1, 30.2, 40.0, 50.0)
        /** Vùng hiện ở 40, 20, cỡ 50 × 30. Kéo góc dưới phải để đổi cỡ, kéo bên trong để dời. */
        const val DIALOG = """<div role="dialog"><h2>Face placement zone</h2>
            <div style="position:relative;width:856px;height:481.5px"><img style="width:100%;height:100%">
            <div class="cursor-move" style="position:absolute;box-sizing:border-box;border:2px solid"></div></div><p></p>
            <script>
                const canvas = document.createElement('canvas'), image = document.querySelector('img'), box = document.querySelector('.cursor-move');
                canvas.width = 1280; canvas.height = 720; image.src = canvas.toDataURL();
                const zone = { x: 40, y: 20, w: 50, h: 30 };
                let held = null;
                function draw() {
                    Object.assign(box.style, { left: zone.x + '%', top: zone.y + '%', width: zone.w + '%', height: zone.h + '%' });
                    const [x, y, w, h] = [zone.x, zone.y, zone.w, zone.h].map(value => value.toFixed(1));
                    document.querySelector('p').textContent = 'Position ' + x + '%, ' + y + '% · Size ' + w + '% × ' + h + '%';
                }
                addEventListener('mousedown', event => {
                    const b = box.getBoundingClientRect(), corner = Math.hypot(event.clientX - b.right, event.clientY - b.bottom) < 8;
                    held = { corner, x: event.clientX, y: event.clientY, zone: { ...zone } };
                    event.preventDefault();
                });
                addEventListener('mousemove', event => {
                    if (!held) return;
                    const frame = image.getBoundingClientRect(), start = held.zone;
                    const dx = (event.clientX - held.x) * 100 / frame.width, dy = (event.clientY - held.y) * 100 / frame.height;
                    if (held.corner) Object.assign(zone, { w: Math.min(start.w + dx, 100 - start.x), h: Math.min(start.h + dy, 100 - start.y) });
                    else Object.assign(zone, { x: Math.min(Math.max(start.x + dx, 0), 100 - start.w), y: Math.min(Math.max(start.y + dy, 0), 100 - start.h) });
                    draw();
                });
                addEventListener('mouseup', () => { held = null; });
                draw();
            </script></div>"""
        const val IMAGE_WIDTH = 856.0
        const val IMAGE_HEIGHT = 481.5
    }
}
