package com.nextrobotics.swinefarm.tests.vehicle

import com.microsoft.playwright.Page
import com.nextrobotics.swinefarm.pages.vehicle.VehicleGatePage
import com.nextrobotics.swinefarm.pages.vehicle.VehicleGatePage.Duration
import com.nextrobotics.swinefarm.pages.vehicle.VehicleGatePage.Step
import com.nextrobotics.swinefarm.tests.support.leftOf
import com.nextrobotics.swinefarm.tests.support.withMarkup
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Trang tự viết có [content] dưới tiêu đề. Khối nội dung của trang là cha thứ ba của tiêu đề. */
internal fun vehiclePage(content: String) = "<main><div><div><h1>Vehicle Access Control</h1></div></div>$content</main>"

/** Bài offline: nhận đúng camera, ô video, thẻ và dòng theo bố cục TC mô tả. Tên và mã nằm ở hai thẻ sát nhau, mã này là phần đầu của mã khác. */
class VehicleGateLayoutTest {

    // ── Danh sách camera (TCVEH_005) ──────────────────────────────────────────

    @Test
    fun eachCameraRowIsFoundByItsCode() = gate(setup(CODES.joinToString("") { cameraRow(it, checked = it == "CAM-10") })) { gate ->
        assertAll(
            { assertEquals(CODES.map { listOf("Gate $it", "$it · 2 zone", "Draw zone") }, CODES.map(gate::cameraLines)) },
            { assertEquals(listOf(false, true, false), CODES.map(gate::isTicked)) },
            { assertEquals(listOf(false, true, false), CODES.map { gate.camera(it)?.checked }) },
            { assertNull(gate.camera("CAM"), "mã là phần đầu của mã khác") },
        )
        gate.setCamera("CAM-1", true)
        gate.setCamera("CAM-10", false)
        assertEquals(listOf(true, false, false), CODES.map(gate::isTicked))
    }

    @Test
    fun rowWithoutCheckboxDoesNotBorrowAnotherOne() = gate(setup(cameraRow("CAM-1") + cameraRow("CAM-2").replace("<input type=checkbox >", ""))) { gate ->
        assertNotNull(gate.camera("CAM-1"))
        assertNull(gate.camera("CAM-2"))
    }

    // ── Khung xanh, mục Per camera (TCVEH_010) ────────────────────────────────

    @Test
    fun perCameraListsOnlyRunningPipelines() = gate(running("CAM-1", "CAM-10")) { gate ->
        assertAll(
            { assertTrue(gate.showsRunning("CAM-1", "CAM-10")) },
            { assertFalse(gate.showsRunning("CAM-1", "CAM-2")) },
            { assertFalse(gate.showsRunning("CAM"), "mã là phần đầu của mã khác") },
            { assertTrue(gate.perCamera("CAM-1")?.lines.orEmpty().let { "CAM-1" in it && "CAM-10" !in it }) },
            { assertEquals("#00C950", gate.perCamera("CAM-10")?.dot?.hex) },
            { assertEquals("#008236", gate.perCamera("CAM-10")?.status?.hex) },
            { assertNull(gate.perCamera("CAM-2"), "camera chỉ có ở danh sách camera") },
            { assertFalse(gate.listsStopped("CAM-10")) },
        )
    }

    @Test
    fun stoppedCameraMustStayInTheList() {
        gate(running("CAM-1", "CAM-10", stopped = "CAM-10")) { gate ->
            assertTrue(gate.listsStopped("CAM-10"))
            assertEquals("Start pipeline for this camera", gate.perCameraButton("CAM-10")?.text)
            assertFalse(gate.listsStopped("CAM-1"))
        }
        gate(running("CAM-1")) { assertFalse(it.listsStopped("CAM-10"), "dòng bị gỡ khỏi danh sách") }
    }

    // ── Ô video (TCVEH_011) ───────────────────────────────────────────────────

    @Test
    fun tilesSideBySideAreReadSeparately() = gate(live(tile("CAM-1"), tile("CAM-10", dashed = false))) { gate ->
        val codes = listOf("CAM-1", "CAM-10")
        val (first, second) = codes.map { gate.tile(it, codes) }
        assertAll(
            { assertEquals(listOf("LIVE", "Vehicle zone", "CAM-1", "10:00:00"), first?.lines) },
            { assertEquals(listOf(true, false), listOf(first, second).map { it?.zoneDashed }) },
            { assertEquals(listOf(true, false), codes.map { gate.showsDashedZone(it, codes) }) },
            { assertEquals(listOf(true, true), codes.map { gate.showsZone(it, codes) }) },
            { assertEquals("#3B82F6", first?.zoneStroke?.hex) },
            { assertTrue(leftOf(first?.box, second?.box)) },
            { assertEquals(listOf(true, true), codes.map { gate.isPlaying(it, codes) }, "mã ở thanh dưới, hình ở phần trên") },
        )
    }

    @Test
    fun tileWithoutPictureDoesNotUseTheNextOne() {
        val codes = listOf("CAM-1", "CAM-10")
        listOf("", BROKEN, """<video width="90" height="40"></video>""", """<video width="90" height="40"></video>$PICTURE""").forEach { media ->
            gate(live(tile("CAM-1", media), tile("CAM-10"))) { gate ->
                assertEquals(listOf(false, true), codes.map { gate.isPlaying(it, codes) }, media)
                assertTrue(gate.showsTile("CAM-1", codes), media)
            }
        }
        gate(live(tile("CAM-1").replace("LIVE", "OFF"), tile("CAM-10"))) { gate ->
            assertFalse(gate.showsTile("CAM-1", codes), "ô không có nhãn LIVE")
            assertNull(gate.tile("CAM-1", codes))
            assertFalse(gate.showsTile("CAM-2", codes + "CAM-2"), "không có ô của camera")
        }
    }

    @Test
    fun playingVideoIsRecognised() = gate(
        live(tile("CAM-1", """<video id="stream" width="90" height="40" muted></video>""")) + """<canvas id="source"></canvas><script>
            const brush = source.getContext('2d'); setInterval(() => brush.fillRect(0, 0, Math.random() * 90, 40), 50);
            stream.srcObject = source.captureStream(); stream.play();</script>""",
    ) { gate -> assertTrue(gate.waitUntil(LIMIT) { gate.isPlaying("CAM-1", listOf("CAM-1")) }) }

    // ── Khối thời gian, thẻ bước, kết quả gần đây ─────────────────────────────

    @Test
    fun durationBlockWithoutButtonsDoesNotBorrowTheOtherBlock() {
        val spray = duration("Required disinfection time", "3")
        val isolation = duration("Required isolation time", "30")
        gate(setup(spray + isolation)) { gate -> assertEquals(listOf("3", "30"), Duration.entries.map { gate.duration(it)?.value }) }
        gate(setup(spray + isolation.replace(Regex("<button.*?</button>"), ""))) { gate ->
            assertEquals("3", gate.duration(Duration.DISINFECTION)?.value)
            assertNull(gate.duration(Duration.ISOLATION))
        }
    }

    @Test
    fun stepCardWithoutBorderDoesNotUseTheWholePanel() {
        gate(steps()) { gate ->
            assertEquals(listOf("Disinfection", "1m 05s"), gate.stepLines(Step.DISINFECTION))
            assertEquals("#00A63E", gate.step(Step.DISINFECTION)?.colors?.get("1m 05s")?.hex)
        }
        gate(steps().replace("""<div class="rounded-lg"><p>Disinfection""", "<div><p>Disinfection")) { assertNull(it.step(Step.DISINFECTION)) }
    }

    @Test
    fun recentRowWithoutPhotoIsNotGivenAnotherPhoto() = gate(
        """<div class="rounded"><h3>Recent results</h3><div>${recent("60C-1", PICTURE)}${recent("60C-2", "")}${recent("60C-3", PICTURE)}</div></div>""",
    ) { gate ->
        val rows = gate.recentRows()
        assertAll(
            { assertEquals(listOf(true, false, true), rows.map { it.hasImage }) },
            { assertEquals(listOf("60C-1", "60C-2", "60C-3").map { listOf(it, "Expired on 01/02/2026", "Passed", "27/12/2026", "10:00:00") }, gate.recentLines()) },
            { assertEquals(gate.recentLines(), rows.map { it.lines }) },
        )
    }

    // ── Trang mẫu ─────────────────────────────────────────────────────────────

    private fun gate(content: String, check: (VehicleGatePage) -> Unit) = withMarkup(vehiclePage(content)) { tab: Page ->
        tab.setDefaultTimeout(LIMIT)
        check(VehicleGatePage(tab))
    }

    /** Mọi phần nằm chung một khối con, để thấy lỗi lấy nhầm khối chung. */
    private fun setup(content: String) = """<div class="rounded"><h3>Vehicle Gate Setup</h3><div>$content</div></div>"""

    private fun cameraRow(code: String, checked: Boolean = false) =
        """<div><input type=checkbox ${if (checked) "checked" else ""}><div><p>Gate $code</p><p>$code · 2 zone</p></div><button>Draw zone</button></div>"""

    private fun running(vararg codes: String, stopped: String? = null) = setup(
        CODES.joinToString("") { cameraRow(it) } +
            """<div class="bg-green-50"><p>Watching ${codes.size} cameras</p><p>${codes.joinToString("") { "<span>$it</span>" }}</p></div><div><h4>Per camera</h4><div>""" +
            codes.joinToString("") { code ->
                if (code == stopped) perCamera(code, "Stopped", "Start") else perCamera(code, "Running", "Stop")
            } + "</div></div>",
    )

    private fun perCamera(code: String, state: String, action: String) =
        """<div><span class="rounded-full" style="background:#00C950"></span><p>Gate</p><p>$code</p><span style="color:#008236">$state</span><button>$action pipeline for this camera</button></div>"""

    private fun live(vararg tiles: String) =
        """<div class="rounded"><h3>Live Gate Monitoring</h3><div style="display:flex">${tiles.joinToString("")}</div></div>"""

    private fun tile(code: String, media: String = PICTURE, dashed: Boolean = true) =
        """<div><div><div><span class="rounded-full"></span><span>LIVE</span></div>$media
            <svg width="90" height="40"><polygon points="0,0 80,0 80,30" fill="none" stroke="#3B82F6" ${if (dashed) "stroke-dasharray='4 4'" else ""}></polygon></svg>
            <div>Vehicle zone</div></div><div style="display:flex"><span>$code</span><span style="display:block">10:00:00</span></div></div>"""

    private fun duration(label: String, value: String) =
        """<div><svg width="9" height="9"></svg><p>$label</p><input value="$value"><button>Save</button><button>Use default</button></div>"""

    private fun steps() = """<div class="rounded"><h3>Safety</h3>${listOf("Prewash", "Disinfection", "Isolation").joinToString("") {
        """<div class="rounded-lg"><p>$it</p><p style="color:#00A63E">1m 05s</p></div>"""
    }}</div>"""

    private fun recent(plate: String, photo: String) =
        """<div>$photo<p>$plate</p><p>Expired on 01/02/2026</p><span class="border bg-green-100">Passed</span><p>27/12/2026</p><p>10:00:00</p></div>"""

    private companion object {
        val CODES = listOf("CAM-1", "CAM-10", "CAM-2")
        const val LIMIT = 5_000.0
        const val PICTURE = """<img width="90" height="40" src="data:image/gif;base64,R0lGODlhAQABAIAAAAAAAP///yH5BAEAAAAALAAAAAABAAEAAAIBRAA7">"""
        const val BROKEN = """<img width="90" height="40" src="data:image/gif;base64,">"""
    }
}
