package com.nextrobotics.swinefarm.tests.ppe

import com.nextrobotics.swinefarm.pages.ppe.PpeLogPage
import com.nextrobotics.swinefarm.pages.ppe.PpePage
import com.nextrobotics.swinefarm.pages.ppe.PpePage.Box
import com.nextrobotics.swinefarm.pages.ppe.PpePage.Companion.CAMERA
import com.nextrobotics.swinefarm.pages.ppe.PpePage.Companion.CHIPS
import com.nextrobotics.swinefarm.pages.ppe.PpePage.Companion.STOP
import com.nextrobotics.swinefarm.pages.ppe.PpePage.Companion.ZONE
import com.nextrobotics.swinefarm.pages.ppe.PpePage.Tool
import com.nextrobotics.swinefarm.pages.ppe.PpeVideoPage
import com.nextrobotics.swinefarm.pages.ppe.UniformColoursPage
import com.nextrobotics.swinefarm.pages.ppe.UniformColoursPage.Colour
import com.nextrobotics.swinefarm.pages.ppe.UniformColoursPage.SetRow
import com.nextrobotics.swinefarm.tests.support.withMarkup
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Kiểm page object trên HTML tự viết theo mô tả của TC. Đạt ở đây chưa chứng minh locator khớp DOM thật. */
class PpeMarkupOfflineTest {

    private fun box(label: String, value: String) =
        """<div class="rounded-lg"><div><svg width="20" height="20" style="color:#155DFC"></svg></div><p>$label</p><h2>$value</h2></div>"""

    private fun body(content: String) = """<div id="root"><div><div>
        <svg class="lucide lucide-shield-check" width="20" height="20" style="color:#155DFC"></svg><h1 style="display:inline">PPE Compliance</h1>
        <p>${PpePage.SUBTITLE}</p></div></div>$content</div>"""

    @Test
    fun setupPanel() = withMarkup(
        body(
            """<div style="display:flex">${Box.entries.joinToString("") { box(it.label, "1,204") }}</div>
            <div class="rounded-lg"><p>PPE CHECK SETUP</p>
            <div style="display:flex"><span class="border">Select Camera</span><i>›</i><span class="border">Start PPE Check</span><i>›</i><span class="border">Review Results</span></div>
            <div style="display:flex"><div><label>Zone</label><select><option value="">Select</option><option>Gate A</option></select></div>
            <div><label>Camera</label><select disabled><option value="">Select</option><option>Cam (C-1)</option></select></div></div>
            <button style="border:1px solid;border-radius:4px"><svg class="lucide lucide-crop" width="9" height="9"></svg>Work zone</button>
            <button>Uniform colours</button><button>Start Pipeline</button><button disabled>Stop Pipeline</button></div>""",
        ),
    ) { tab ->
        val ppe = PpePage(tab)
        assertEquals(Box.entries.map { it.label }, ppe.boxLabels())
        assertEquals(listOf(1204, 1204, 1204), ppe.numbers())
        assertEquals(true, ppe.shield()?.beforeTitle)
        assertEquals(CHIPS, ppe.chips(CHIPS).map { it.text })
        assertEquals(2, ppe.chipSeparators(CHIPS))
        assertEquals(listOf("Gate A"), ppe.options(ZONE))
        assertTrue(ppe.canChoose(ZONE))
        assertFalse(ppe.canChoose(CAMERA))
        assertTrue(ppe.hasToolIcon(Tool.WORK_ZONE) && ppe.isToolOutlined(Tool.WORK_ZONE))
        assertFalse(ppe.hasToolIcon(Tool.COLOURS))
        assertEquals(false, ppe.buttonState(STOP)?.enabled)
        assertNull(ppe.runningFrame())
    }

    private fun result(clock: String, status: String, detail: String) =
        """<div style="display:flex"><img src="data:," width="30" height="30"><div><p>$detail</p><span style="font-family:monospace">$clock</span></div><span>$status</span></div>"""

    private fun live(rows: String) = body(
        """<div class="rounded-lg"><div><svg class="lucide lucide-shield" width="9" height="9" style="color:#FF6900"></svg><span>Cam A</span><span>● LIVE</span></div>
        <div class="rounded bg-gray-900" style="position:relative;width:600px;height:300px;background:#111827"><video style="width:600px;height:300px"></video>
        <svg style="position:absolute;left:0;top:0" width="600" height="300"><polygon points="10,10 200,10 200,200" style="stroke:#22D3EE;stroke-dasharray:4 2"></polygon></svg>
        <span style="position:absolute;left:4px;bottom:4px">C-1</span></div></div>
        <div class="rounded-lg"><div style="display:flex"><svg class="lucide lucide-activity" width="9" height="9"></svg><h3>Recent PPE results</h3><button><svg width="9" height="9"></svg></button></div>
        <div>$rows</div></div>""",
    )

    @Test
    fun cameraPanelAndRecentRows() = withMarkup(
        live(result("10:00:09", "Non-compliant", "Missing: Boots") + result("10:00:01", "Compliant", "Set one")),
    ) { tab ->
        val video = PpeVideoPage(tab)
        val rows = video.recent(listOf("Compliant", "Non-compliant"))
        assertEquals(
            listOf(listOf("10:00:09", "Non-compliant", "Missing: Boots"), listOf("10:00:01", "Compliant", "Set one")),
            rows.map { listOf(it.clock, it.status, it.detail) },
        )
        assertTrue(rows.all { it.photo && it.clockStyle?.monospace == true })
        assertTrue(video.isLive() && video.cardShows("Cam A") && video.codeAtBottomLeft("C-1"))
        assertEquals(true, video.shieldColor()?.matches("#FF6900"))
        assertEquals(true, video.dashedRegion()?.matches("#22D3EE"))
        assertTrue(video.refreshHasIcon() && video.refreshOnRight())
    }

    @Test
    fun singleRecentRowKeepsItsPhoto() = withMarkup(live(result("10:00:09", "Compliant", "Set one"))) { tab ->
        val row = PpeVideoPage(tab).recent(listOf("Compliant")).single()
        assertEquals(listOf("Set one", "Compliant"), listOf(row.detail, row.status))
        assertTrue(row.photo)
    }

    private fun colour(name: String, trash: Boolean) = """<div><p>$name</p><p>95–140°</p>""" +
        (if (trash) """<button onclick="document.title='$name'"><svg class="lucide lucide-trash-2" width="9" height="9"></svg></button>""" else "") + "</div>"

    private fun colourDialog(rows: String) = body("") + """<div class="fixed inset-0" role="dialog"><h2>Uniform colours for this camera</h2>
        <div style="display:flex"><div><h3>Colour library</h3>$rows</div><div><h3>Uniform sets</h3></div></div></div>"""

    @Test
    fun colourWithoutTrashNeverUsesAnotherRow() = withMarkup(colourDialog(colour("TC1", false) + colour("Shared", true))) { tab ->
        val dialog = UniformColoursPage(tab)
        assertFalse(dialog.trashColour("TC1"))
        assertEquals("", tab.title())
        assertNull(dialog.colourTrash("TC1"))
        assertFalse(dialog.colourLooks().all { it.trash })
        assertTrue(dialog.trashColour("Shared"))
        assertEquals("Shared", tab.title())
    }

    @Test
    fun repeatedColourNameIsNotTrashed() = withMarkup(colourDialog(colour("TC1", true) + colour("TC1", true))) { tab ->
        assertFalse(UniformColoursPage(tab).trashColour("TC1"))
        assertEquals("", tab.title())
    }

    @Test
    fun uniformColoursDialog() = withMarkup(
        body("") + """<div class="fixed inset-0" role="dialog"><div><svg class="lucide lucide-shirt" width="9" height="9" style="color:#155DFC"></svg>
        <h2>Uniform colours for this camera</h2><p>C-1</p><button><svg class="lucide lucide-x" width="9" height="9"></svg></button></div>
        <div style="display:flex"><div><h3>Colour library</h3>
        <div><i style="background:green;display:inline-block;width:9px;height:9px"></i><p>Green</p><p style="font-family:monospace">95–140°</p><p>2</p><button><svg class="lucide lucide-trash-2" width="9" height="9"></svg></button></div>
        <div><i style="background:gray;display:inline-block;width:9px;height:9px"></i><p>White</p><p style="font-family:monospace">no hue</p><button><svg class="lucide lucide-trash-2" width="9" height="9"></svg></button></div>
        <div class="border-dashed"><input><button>From a gamut</button><button>From a code</button><button>From a photo</button><button>Red</button><button>Blue</button><button disabled>Add colour</button></div></div>
        <div><h3>Uniform sets</h3><table><tr><th>Set</th><th>Shirt</th><th>Trousers</th><th>Boots</th><th></th></tr>
        <tr><td><input value="Set one"></td><td><select><option>Green</option></select></td><td><select><option>Green</option></select></td><td><select><option>— not checked —</option></select></td>
        <td><button><svg class="lucide lucide-trash-2" width="9" height="9"></svg></button></td></tr></table><button>Add a set</button></div></div>
        <button>Close</button><button>Save</button></div>""",
    ) { tab ->
        val dialog = UniformColoursPage(tab)
        assertTrue(dialog.isOpen() && dialog.shows("C-1") && dialog.hasCross() && dialog.hasDashedForm())
        assertEquals(listOf(Colour("Green", "95–140°", 2), Colour("White", "no hue", null)), dialog.colours())
        assertTrue(dialog.colourLooks().all { it.swatch && it.trash && it.range?.monospace == true })
        assertEquals(listOf("Red", "Blue"), dialog.samples())
        assertEquals(UniformColoursPage.HEADERS, dialog.setHeaders())
        assertEquals(listOf(SetRow("Set one", listOf("Green", "Green", "— not checked —"), true)), dialog.sets())
        assertEquals(true, dialog.colourTrash("White")?.enabled)
        assertEquals(false, dialog.state(UniformColoursPage.ADD_COLOUR)?.enabled)
    }

    private fun log(lastCell: String, viewer: String = "") = body(
        """<div class="rounded-lg"><div style="display:flex"><svg class="lucide lucide-shield" width="9" height="9" style="color:#FF6900"></svg><h3>Access Log</h3><span>1,204</span><button><svg class="lucide lucide-download" width="9" height="9"></svg>Export</button></div>
        <select><option>All</option></select><input type="date">
        <table><thead><tr><th>Time</th><th>Camera</th><th>PPE Status</th><th>Missing Item</th><th>Evidence</th></tr></thead>
        <tbody><tr><td><p>24/12/2026</p><p style="font-family:monospace">10:00:09</p></td><td>C-1</td><td><span class="border">Non-compliant</span></td><td>Trousers, Boots</td>$lastCell</tr></tbody></table></div>""",
    ) + viewer

    @Test
    fun accessLogTable() = withMarkup(log("""<td><button><svg class="lucide lucide-eye" width="9" height="9"></svg></button></td>""")) { tab ->
        val log = PpeLogPage(tab)
        val row = log.rows().single()
        assertEquals(listOf("TIME", "CAMERA", "PPE STATUS", "MISSING ITEM", "EVIDENCE"), log.headers())
        assertEquals(listOf("24/12/2026", "10:00:09"), row.lines(PpeLogPage.TIME))
        assertEquals("Trousers, Boots", row.text(PpeLogPage.MISSING))
        assertEquals(1204, log.badge())
        assertEquals(true, log.shield()?.matches("#FF6900"))
        assertEquals(true, log.lineStyle(row, PpeLogPage.TIME, "10:00:09")?.monospace)
        assertTrue(log.titleShown() && log.hasEye(row) && !log.lockedEye(row) && log.cellsAligned())
        assertFalse(log.hasSearch())
    }

    @Test
    fun shiftedCellsAreReported() = withMarkup(log("""<td></td><td>x</td>""")) { tab -> assertFalse(PpeLogPage(tab).cellsAligned()) }

    @Test
    fun evidenceDialog() = withMarkup(
        log(
            "<td></td>",
            """<div role="dialog" style="position:fixed;top:0;left:0;width:600px"><div style="display:flex;justify-content:space-between"><h2>Non-compliant</h2>
            <div><button><svg class="lucide lucide-download" width="9" height="9"></svg></button><button><svg class="lucide lucide-x" width="9" height="9"></svg></button></div></div>
            <p>C-1 · 10:00:09</p><p style="font-family:monospace">ppe/C-1/2026-12-24/100009_worker-1.jpg</p></div>""",
        ),
    ) { tab ->
        val log = PpeLogPage(tab)
        assertTrue(log.evidenceControlsOnRight() && log.viewerVisible() && log.fits())
        assertEquals(true, log.evidenceLineStyle("ppe/C-1/2026-12-24/100009_worker-1.jpg")?.monospace)
    }

    @Test
    fun emptyRecentPanel() = withMarkup(live("")) { tab -> assertTrue(PpeVideoPage(tab).recent(listOf("Compliant")).isEmpty()) }

    @Test
    fun fourthBoxIsReported() = withMarkup(
        body("""<div style="display:flex">${(Box.entries.map { it.label } + "To Review Today").joinToString("") { box(it, "2") }}</div>"""),
    ) { tab -> assertEquals(Box.entries.map { it.label } + "", PpePage(tab).boxLabels()) }
}
