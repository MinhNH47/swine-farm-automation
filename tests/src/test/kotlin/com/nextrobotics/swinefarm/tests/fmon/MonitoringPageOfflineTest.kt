package com.nextrobotics.swinefarm.tests.fmon

import com.nextrobotics.swinefarm.pages.face.Point
import com.nextrobotics.swinefarm.pages.fmon.ActiveZonePage
import com.nextrobotics.swinefarm.pages.fmon.MonitoringPage
import com.nextrobotics.swinefarm.pages.fmon.MonitoringVideoPage
import com.nextrobotics.swinefarm.tests.support.below
import com.nextrobotics.swinefarm.tests.support.leftOf
import com.nextrobotics.swinefarm.tests.support.near
import com.nextrobotics.swinefarm.tests.support.withMarkup
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

/** Tab Live Monitoring và hộp Active zone trên trang tự viết. */
class MonitoringPageOfflineTest {

    @Test
    @DisplayName("Dòng nhận dạng gần đây: tên, giờ, Loại; dòng thiếu ảnh không mượn ảnh của dòng khác")
    fun readsRecentRows() = withMarkup(live(recentRow("An", "10:00:02", "Registered"), recentRow("", "10:00:01", "Stranger", photo = false), recentRow("Unknown Face", "10:00:00", "Other"))) { page ->
        val video = MonitoringVideoPage(page)
        assertEquals(listOf(listOf("An", "10:00:02", "Registered"), listOf("", "10:00:01", "Stranger"), listOf("Unknown Face", "10:00:00", "")), video.recentKeys(TYPES).map { if (it.last().isEmpty()) it.take(2) + "" else it })
        val rows = video.recent(TYPES)
        assertAll(
            { assertEquals(listOf(true, false, true), rows.map { it.photo }) },
            { assertTrue(rows.first().style?.background?.matches("#DCFCE7") == true) },
            { assertNull(rows.last().style, "nhãn ngoài các Loại đã khai") },
            { assertTrue(rows.all { it.clock?.monospace == true }) },
            { assertTrue(leftOf(video.recentTitleBox(), video.refreshBox())) },
        )
    }

    @Test
    @DisplayName("Danh sách chỉ có một dòng, hoặc chưa có dòng nào")
    fun readsShortLists() {
        withMarkup(live(recentRow("An", "10:00:02", "Registered"))) { page ->
            assertEquals(listOf(listOf("An", "10:00:02", "Registered")), MonitoringVideoPage(page).recent(TYPES).map { it.key })
        }
        withMarkup(live()) { page -> assertEquals(emptyList<List<String>>(), MonitoringVideoPage(page).recentKeys(TYPES)) }
    }

    @Test
    @DisplayName("Vùng nét đứt đo theo khung video; icon có hình đa giác không phải vùng")
    fun measuresTheDashedZone() {
        val zone = """<svg style="position:absolute;left:0;top:0;width:400px;height:200px"><polygon points="20,20 180,20 180,180 20,180" stroke="#22D3EE" stroke-dasharray="4" fill="#22D3EE" fill-opacity="0.12"></polygon></svg>"""
        withMarkup(live(overlay = zone)) { page ->
            val video = MonitoringVideoPage(page)
            val outline = video.outline()
            assertTrue(outline?.dashed == true)
            assertTrue(near(outline?.box?.x, 0.05, 0.01) && near(outline?.box?.corner?.x, 0.45, 0.01), "$outline")
        }
        withMarkup(live(overlay = """<svg class="lucide lucide-play" width="16" height="16"><polygon points="1,1 15,8 1,15"></polygon></svg>""")) { page ->
            assertNull(MonitoringVideoPage(page).outline())
        }
    }

    @Test
    @DisplayName("Thẻ của khối trực tiếp: vị trí icon, tên, LIVE; nhãn góc trên trái tìm theo vị trí, không nhầm nhãn ở góc khác")
    fun measuresTheLiveCard() {
        val corner = "<span style='position:absolute;left:8px;top:8px;background:rgba(0, 0, 0, 0.5);color:#fff'>Cam feed</span>"
        val clock = "<span style='position:absolute;right:8px;top:8px'>10:00:00</span>"
        withMarkup(live(overlay = clock + corner)) { page ->
            val video = MonitoringVideoPage(page)
            val label = requireNotNull(video.cornerLabel())
            assertAll(
                { assertEquals("Cam feed", label.text) },
                { assertTrue(label.background.matches("#000000") && label.background.a in 1..254, "${label.background}") },
                { assertTrue(label.color.matches("#FFFFFF")) },
                { assertTrue(leftOf(video.iconBox(), video.cameraBox("Gate 1"))) },
                { assertTrue(leftOf(video.cameraBox("Gate 1"), video.liveBox())) },
                { assertTrue(near(video.videoBox()?.width, 400.0)) },
            )
        }
        withMarkup(live(overlay = clock)) { page -> assertNull(MonitoringVideoPage(page).cornerLabel()) }
    }

    @Test
    @DisplayName("Khung đang chạy: chữ, màu, vị trí; khung chờ hiện thoáng qua được thấy, nhãn và nút thì không tính")
    fun readsTheRunningFrame() {
        withMarkup(live()) { page ->
            val view = MonitoringPage(page)
            assertNull(view.runningFrame())
            assertFalse(view.isWatching())
            assertEquals(listOf(MonitoringPage.SETUP), view.setupNotices())
            assertTrue(view.canChoose(MonitoringPage.CAMERA))
        }
        withMarkup(live(setup = "<div class='border'>Waiting for the pipeline</div>")) { page ->
            assertEquals(listOf(MonitoringPage.SETUP, "Waiting for the pipeline"), MonitoringPage(page).setupNotices())
        }
        val running = "<div class='border rounded' style='background:#F0FDF4;border:1px solid #B9F8CF'><p style='color:#016630'>${MonitoringPage.WATCHING}</p><p>Camera CAM-1</p></div>"
        withMarkup(live(setup = running, locked = "disabled")) { page ->
            val view = MonitoringPage(page)
            val frame = requireNotNull(view.runningFrame())
            assertAll(
                { assertTrue(view.isWatching()) },
                { assertEquals(listOf(MonitoringPage.WATCHING, "Camera CAM-1"), frame.lines) },
                { assertTrue(frame.paint.background.matches("#F0FDF4") && frame.paint.border.matches("#B9F8CF")) },
                { assertTrue(frame.textColor.matches("#016630")) },
                { assertTrue(below(view.runningBox(), view.drawBox())) },
                { assertFalse(view.canChoose(MonitoringPage.ZONE)) },
            )
        }
    }

    @Test
    @DisplayName("Hộp Active zone: đỉnh theo tỉ lệ ảnh, chú thích dưới các nút, ô chọn cũ bị thấy")
    fun readsTheZoneDialog() {
        withMarkup(dialog("")) { page ->
            val zone = ActiveZonePage(tab = page)
            assertTrue(zone.waitUntil { zone.photo.loaded() }, "nhận đúng hộp Active zone")
            assertTrue(zone.photo.visibleDialog())
            val corners = requireNotNull(zone.corners())
            assertEquals(3, corners.size)
            corners.zip(listOf(Point(.1, .1), Point(.5, .1), Point(.5, .8))).forEach { (actual, expected) ->
                assertTrue(near(actual.x, expected.x, .01) && near(actual.y, expected.y, .01), "$actual khác $expected")
            }
            assertEquals(0, zone.fieldCount())
            assertTrue(zone.isBelowButtons("Note"))
            assertFalse(zone.isBelowButtons("Help"))
        }
        withMarkup(dialog("<select><option>Face center</option></select><input type='number' value='3'>")) { page -> assertEquals(2, ActiveZonePage(tab = page).fieldCount()) }
    }

    private fun recentRow(name: String, clock: String, type: String, photo: Boolean = true) = """<div class="flex">${if (photo) """<img src="$PIXEL" width="20" height="20">""" else ""}
        <div><span>$name</span><div style="font-family:monospace">$clock</div></div><span style="background:#DCFCE7">$type</span></div>"""

    private fun live(vararg rows: String, overlay: String = "", setup: String = "", locked: String = "") = """<main><div><div><h1>Face Monitoring</h1></div></div>
        <div class="rounded"><h2>${MonitoringPage.SETUP}</h2><div><label>Zone</label><select $locked><option>Z</option></select></div><div><label>Camera</label><select $locked><option>C</option></select></div>
            <button>Draw active zone</button>$setup<button>Start Pipeline</button></div>
        <div style="display:flex;width:400px"><svg class="lucide lucide-scan-face" width="16" height="16"></svg><b>Gate 1</b><span style="margin-left:auto">● LIVE</span></div>
        <div class="rounded" style="position:relative;width:400px;height:200px"><video width="400" height="200" style="display:block"></video>$overlay</div>
        <div class="rounded"><div style="display:flex;justify-content:space-between"><h2>Recent recognitions</h2><button>Refresh</button></div><section>${rows.joinToString("")}</section></div></main>"""

    /** Ảnh 400×200, vùng 3 đỉnh ở 10%–50% chiều ngang, 10%–80% chiều dọc. */
    private fun dialog(extra: String) = """<h1>Face Monitoring</h1><div role="dialog"><h2>Active zone</h2><p>Help</p>$extra
        <div style="position:relative;width:400px;height:200px"><img src="$PIXEL" style="width:400px;height:200px">
            <svg style="position:absolute;left:0;top:0;width:400px;height:200px"><polygon points="40,20 200,20 200,160"></polygon>
                <circle cx="40" cy="20" r="5"></circle><circle cx="200" cy="20" r="5"></circle><circle cx="200" cy="160" r="5"></circle></svg></div>
        <button>New frame</button><button>Undo point</button><button>Clear zone</button><p>Note</p><button>Close</button><button>Save zone</button></div>"""

    private companion object {
        val TYPES = listOf("Registered", "Stranger", "Not clear")
        const val PIXEL = "data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNk+M9QDwADhgGAWjR9awAAAABJRU5ErkJggg=="
    }
}
