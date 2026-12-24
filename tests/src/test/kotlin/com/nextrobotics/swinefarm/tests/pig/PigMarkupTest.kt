package com.nextrobotics.swinefarm.tests.pig

import com.nextrobotics.swinefarm.tests.support.withPigMarkup
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class PigMarkupTest {
    @Test
    fun setupAndValidation() {
        withPigMarkup("""
            <section><div><svg></svg><span>Sessions Today</span><b>1,002</b></div>
            <div><svg></svg><span>Total Pigs Counted</span><b>50</b></div>
            <div><svg></svg><span>Discrepancy Sessions</span><b>0</b></div></section>
            <nav><button>Counting Section</button><button>Counting History</button></nav>
            <div><span>Select Camera</span><svg></svg><span>Start Counting</span></div>
            <form><label for="zone">Zone</label><select id="zone"></select>
            <select></select><select></select><button>Start</button>
            <label for="batch">Batch ID</label><input id="batch" aria-describedby="err">
            <span id="err">Required</span></form>
        """) { ui, _ ->
            assertEquals(3, ui.boxCount())
            assertEquals(listOf("1,002", "50", "0"), ui.values())
            assertEquals(listOf("Counting Section", "Counting History"), ui.tabNames())
            assertEquals(listOf("Select Camera", "Start Counting"), ui.chipNames())
            assertEquals(3, ui.setupSelects())
            assertTrue(ui.fieldMessage("Batch ID", "Required"))
            assertFalse(ui.fieldMessage("Batch ID", "Wrong"))
        }
    }

    @Test
    fun iconsAndDisabledControls() {
        withPigMarkup("""
            <header><svg class="lucide-clock"></svg><h2>Counting History</h2><span>1</span></header>
            <button disabled>Export<svg class="lucide-download"></svg></button>
            <table><tbody><tr>${"<td>0</td>".repeat(9)}
            <td><span><svg class="lucide-circle-check"></svg>Matched</span></td>
            <td><button disabled>Eye</button></td></tr></tbody></table>
        """) { ui, history ->
            assertTrue(history.historyHeading() && history.headingClock() && history.exportIcon())
            assertTrue(history.statusIcon(0, true))
            assertFalse(history.statusIcon(0, false))
            assertTrue(history.eyeLocked(0) && history.exportLocked())
            history.tryEye(0)
            assertFalse(ui.dialogOpen())
        }
    }

    @Test
    fun regionAndCountFormat() {
        withPigMarkup("""
            <div><span>AI Count</span><b>1,5</b></div>
            <div role="dialog"><svg><circle fill="#000000"></circle></svg>
            <svg><polygon points="0,0 2,0 2,2" stroke="#22D3EE"></polygon>
            <circle fill="#0EA5E9" r="2"></circle></svg></div>
        """) { ui, _ ->
            assertNull(ui.count())
            assertEquals(3, ui.regionSize())
            assertTrue(ui.roiColors().last().matches("#0EA5E9"))
        }
    }
}
