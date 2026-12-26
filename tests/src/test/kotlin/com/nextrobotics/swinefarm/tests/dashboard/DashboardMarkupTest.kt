package com.nextrobotics.swinefarm.tests.dashboard

import com.nextrobotics.swinefarm.pages.common.DashboardPage
import com.nextrobotics.swinefarm.pages.common.DashboardPage.Panel
import com.nextrobotics.swinefarm.tests.support.withMarkup
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Kiểm các hàm đọc trang trên tài liệu giả lập; DOM thật vẫn cần đối chiếu khi chạy trên web. */
class DashboardMarkupTest {
    private fun dashboard(html: String, check: (DashboardPage) -> Unit) = withMarkup(html) { check(DashboardPage(it)) }

    private fun card(title: String, body: String, style: String = "") =
        """<div class="rounded-lg border" style="$style"><h3>$title</h3>$body</div>"""

    @Test
    fun metricKeepsValueAndDropsNote() = dashboard("""
        <div class="rounded-lg"><p>Active Cameras</p><div><h2>4 / 5</h2></div></div>
        <div class="rounded-lg"><p>Pig In / Out</p><div><div style="display:flex"><h2>1,240</h2><span>/</span><b>986</b></div><p>In / Out</p></div></div>
        <div class="rounded-lg"><p>Alert time</p><div><h2>0.82</h2><span>s</span><p>Last 72 hours</p></div></div>
        <div class="rounded-lg"><p>Process time</p><div><h2>—</h2><p>Last 72 hours</p></div></div>
    """) { page ->
        assertEquals(listOf("4 / 5", "1,240 / 986", "0.82 s", "—", null),
            page.metrics(listOf("Active Cameras", "Pig In / Out", "Alert time", "Process time", "Missing")))
        assertTrue(page.metricHasNote("Alert time", "Last 72 hours"))
    }

    @Test
    fun highTableRowsFollowScreenOrder() {
        val rows = (30 downTo 1).joinToString("") { "<tr><td>TCDASH high $it</td><td>High</td><td>New</td></tr>" }
        dashboard(card("High Events", """<div style="height:120px;overflow-y:auto"><table><thead><tr><th>Event</th><th>Severity</th><th>Status</th></tr></thead><tbody>$rows</tbody></table></div>""")) { page ->
            assertNotNull(page.highBox("High Events"))
            assertTrue(page.highHas("High Events", "Severity") && !page.highHas("High Events", "Page 1"))
            assertEquals((30 downTo 1).map { listOf("TCDASH high $it", "High", "New") }, page.highRows("High Events"))
            assertTrue(page.scrollHighToBottom("High Events"))
            assertFalse(page.highHasPagination("High Events"))
        }
    }

    @Test
    fun highTableDetectsPagination() = dashboard(card("High Events", "<table><tbody></tbody></table><button>Next</button>")) { page ->
        assertEquals(emptyList<List<String>>(), page.highRows("High Events"))
        assertTrue(page.highHasPagination("High Events"))
    }

    private fun bars(vararg series: List<Pair<Int, Int>>): String = series.joinToString("") { values ->
        """<g class="recharts-bar">""" + values.joinToString("") { (x, height) ->
            """<g class="recharts-bar-rectangle">""" +
                (if (height == 0) "" else """<path class="recharts-rectangle" d="M$x,${100 - height}h10v${height}h-10Z"></path>""") + "</g>"
        } + "</g>"
    }

    private fun chart(content: String, outside: String = "") =
        """$outside<div class="recharts-wrapper"><svg width="200" height="120">$content<text x="5" y="110">26/12</text></svg></div>"""

    @Test
    fun pigPairsCountEmptyMarksAndRejectOverlap() {
        dashboard(card("Pig In / Out", chart(bars(listOf(0 to 40, 60 to 0), listOf(12 to 20, 72 to 30))))) { assertEquals(2, it.pigPairs()) }
        dashboard(card("Pig In / Out", chart(bars(listOf(0 to 40), listOf(0 to 20))))) { assertNull(it.pigPairs()) }
        dashboard(card("Pig In / Out", chart(bars(listOf(0 to 40))))) { assertNull(it.pigPairs()) }
    }

    @Test
    fun figuresOutsideChartIgnoreAxis() = dashboard(card("Pig In / Out", chart("", "<div><span>In</span><b>1,240</b></div><div>Out 986</div>"))) { page ->
        assertEquals(listOf("Pig In / Out", "In", "1,240", "Out 986"), page.textOutsideChart(Panel.PIG))
    }

    @Test
    fun blankChartDiffersFromZeroChart() {
        val zero = """<path class="recharts-curve recharts-line-curve" d="M0,100L50,100"></path><circle class="recharts-dot recharts-line-dot" cx="0" cy="100" r="3"></circle>"""
        dashboard(card("Biosecurity", chart(zero))) { assertFalse(it.chartIsBlank(Panel.BIO)) }
        dashboard(card("Biosecurity", chart("""<path class="recharts-curve recharts-line-curve"></path>"""))) { assertTrue(it.chartIsBlank(Panel.BIO)) }
        dashboard(card("Biosecurity", chart("", "NaN%"))) { assertFalse(it.chartIsBlank(Panel.BIO)) }
    }

    @Test
    fun titleLinesAndDimmedPanels() {
        val panels = Panel.entries.filter { it != Panel.FACE }.joinToString("") { card(it.en, "<p>note</p>") }
        dashboard(panels + card(Panel.FACE.en, "<p>Last 7 Days</p>", "opacity:.5")) { page ->
            assertEquals(listOf("Face Monitoring", "Last 7 Days"), page.panelTitleLines(Panel.FACE))
            assertEquals(listOf(Panel.FACE.en), page.dimmedPanels())
        }
    }

    @Test
    fun updateTimeIsNotAnEventTime() {
        fun content(text: String) = "<main><header><h1>CP Swine Farm System</h1></header>$text</main>"
        dashboard(content("<p>26/12/2026</p><p>09:00:00</p>")) { assertNull(it.updatedAt()) }
        dashboard(content("<p>Updated 26/12/2026 09:00:05</p>")) { assertEquals("26/12/2026 09:00:05", it.updatedAt()) }
    }
}
