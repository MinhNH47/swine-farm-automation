package com.nextrobotics.swinefarm.tests.camera

import com.nextrobotics.swinefarm.pages.face.DrawnZone
import com.nextrobotics.swinefarm.pages.face.Point
import com.nextrobotics.swinefarm.pages.face.Zone
import com.nextrobotics.swinefarm.pages.fmon.ActiveZonePage
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage
import com.nextrobotics.swinefarm.tests.support.settled
import com.nextrobotics.swinefarm.tests.support.withMarkup
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import java.time.Duration
import java.time.Instant

/** Đọc vùng vẽ và tiến độ khung hình của TCCAM_037 trên trang tự viết, không mở web. */
class CameraZoneOfflineTest {

    /** Đỉnh hiện trước, ảnh tới sau 700 ms làm khung to gấp đôi và vùng vẽ lại theo khung. */
    @Test
    fun readsTheZoneOnlyAfterThePhotoArrived() {
        withMarkup(
            """
            <div role="dialog"><h2>Work zone</h2>
              <div style="position:relative;display:inline-block">
                <img id="photo" style="display:block;width:200px;height:100px;object-fit:fill">
                <svg id="overlay" style="position:absolute;left:0;top:0;width:100%;height:100%"></svg>
              </div>
              <button>Close</button>
            </div>
            <script>
              const draw = (w, h) => {
                const points = [[.1, .2], [.6, .2], [.6, .8]].map(([x, y]) => [x * w, y * h])
                overlay.innerHTML = '<polygon points="' + points.join(' ') + '"></polygon>' + points.map(([x, y]) => `<circle cx="${'$'}{x}" cy="${'$'}{y}" r="4"/>`).join('')
              }
              draw(150, 100)
              setTimeout(() => {
                photo.src = 'data:image/svg+xml,' + encodeURIComponent('<svg xmlns="' + overlay.namespaceURI + '" width="400" height="200"/>')
                photo.onload = () => { photo.style.width = '400px'; photo.style.height = '200px'; draw(400, 200) }
              }, 700)
            </script>
            """,
        ) {
            val editor = ActiveZonePage("Work zone", it)
            val early = editor.drawnZone()
            val zone = editor.settled(500, 5_000, editor.photo::loaded, editor::drawnZone)
            assertNotNull(early, "vùng đã hiện khi ảnh chưa tới")
            assertNotNull(zone, "vùng sau khi ảnh tải xong")
            val drawn = zone.copy(corners = listOf(Point(.1, .2), Point(.6, .2), Point(.6, .8)))
            assertAll(
                { assertFalse(early.matches(drawn, 3.0), "tọa độ đọc sớm bị lệch") },
                { assertTrue(zone.matches(drawn, 0.5), "${zone.corners}") },
                { assertEquals(400.0, zone.frame.w, 0.5) },
            )
        }
    }

    @Test
    fun neverReadsAZoneWithoutItsPhoto() {
        withMarkup(
            """<div role="dialog"><h2>Work zone</h2><img style="width:200px;height:100px"><svg width="200" height="100"><polygon points="0,0 50,0 50,50"/></svg></div>""",
        ) {
            val editor = ActiveZonePage("Work zone", it)
            val pig = PigCountingPage(it)
            assertAll(
                { assertNull(editor.settled(100, 800, editor.photo::loaded, editor::drawnZone)) },
                { assertNull(pig.settled(100, 800, pig::dialogPhotoLoaded, pig::drawnZone)) },
            )
        }
    }

    /** Cùng một vùng trong hai hộp có kích thước và hệ tọa độ khác nhau. */
    @Test
    fun comparesZonesOfDialogsWithDifferentSizes() {
        fun dialog(svg: String, points: String) = """<div role="dialog"><h2>Work zone</h2><svg $svg><polygon points="$points"/></svg></div>"""
        var pig: DrawnZone? = null
        withMarkup(dialog("""width="320" height="180" viewBox="0 0 100 100" preserveAspectRatio="none"""", "10,20 60,20 60,80")) {
            pig = PigCountingPage(it).drawnZone()
        }
        val counting = pig
        assertNotNull(counting, "vùng trong hộp thứ nhất")
        withMarkup(dialog("""width="640" height="360"""", "384,72 384,288 64,72")) { page ->
            val same = ActiveZonePage("Work zone", page).drawnZone()
            assertNotNull(same, "vùng trong hộp thứ hai")
            assertTrue(same.matches(counting, 1.0), "không phụ thuộc kích thước hộp và đỉnh bắt đầu")
            val moved = same.withCorner(same.corners.first(), same.corners.first().let { Point(it.x + 40 / same.frame.w, it.y) })
            assertAll(
                { assertFalse(moved.matches(counting, 3.0), "một đỉnh lệch 40 px là vùng khác") },
                { assertFalse(same.copy(corners = same.corners + Point(.5, .5)).matches(counting, 3.0), "khác số đỉnh") },
            )
        }
    }

    @Test
    fun convertsACornerBackToTheScreen() {
        val zone = DrawnZone(Zone(100.0, 50.0, 400.0, 200.0), listOf(Point(.25, .5)))
        assertEquals(Point(200.0, 150.0), zone.onScreen(zone.corners.single()))
    }

    @Test
    fun oneMoreFrameIsNotEnoughToProveTheServiceRuns() {
        val start = Instant.parse("2026-12-26T01:00:00Z")
        fun runs(vararg seconds: Double): Boolean {
            val progress = FrameProgress(Duration.ofSeconds(3), 2)
            return seconds.map { progress.observe(start + Duration.ofMillis((it * 1000).toLong())) }.last()
        }
        assertAll(
            { assertFalse(runs(0.0, 0.2, 0.2, 0.2), "chỉ xử lý nốt khung đang dở") },
            { assertFalse(runs(0.0, 4.0, 4.0, 4.0), "chạy thêm một lúc rồi đứng") },
            { assertTrue(runs(0.0, 1.0, 2.0, 3.0, 4.0, 5.0, 6.0), "khung mới liên tục") },
            { assertFalse(FrameProgress(Duration.ofSeconds(3), 2).observe(null), "chưa đọc được thời điểm") },
        )
    }
}
