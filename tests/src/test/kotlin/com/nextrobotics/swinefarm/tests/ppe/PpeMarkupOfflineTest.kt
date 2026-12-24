package com.nextrobotics.swinefarm.tests.ppe

import com.nextrobotics.swinefarm.pages.ppe.PpePage
import com.nextrobotics.swinefarm.pages.ppe.PpePage.Box
import com.nextrobotics.swinefarm.pages.ppe.PpePage.Companion.CAMERA
import com.nextrobotics.swinefarm.pages.ppe.PpePage.Companion.CHIPS
import com.nextrobotics.swinefarm.pages.ppe.PpePage.Companion.STOP
import com.nextrobotics.swinefarm.pages.ppe.PpePage.Companion.ZONE
import com.nextrobotics.swinefarm.pages.ppe.PpePage.Tool
import com.nextrobotics.swinefarm.tests.support.onMarkup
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
    fun setupPanel() = onMarkup(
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

    @Test
    fun fourthBoxIsReported() = onMarkup(
        body("""<div style="display:flex">${(Box.entries.map { it.label } + "To Review Today").joinToString("") { box(it, "2") }}</div>"""),
    ) { tab -> assertEquals(Box.entries.map { it.label } + "", PpePage(tab).boxLabels()) }
}
