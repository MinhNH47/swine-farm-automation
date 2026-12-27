package com.nextrobotics.swinefarm.tests.vehicle

import com.microsoft.playwright.Page
import com.nextrobotics.swinefarm.pages.events.EventsPage
import com.nextrobotics.swinefarm.pages.vehicle.RegisteredVehiclesPage
import com.nextrobotics.swinefarm.pages.vehicle.VehicleBatchPage
import com.nextrobotics.swinefarm.pages.vehicle.VehicleGatePage
import com.nextrobotics.swinefarm.tests.support.withMarkup
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertDoesNotThrow
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.function.Executable
import org.opentest4j.AssertionFailedError

/** Các phép kiểm của Vehicle Access Control trên trang tự viết, trình duyệt ngắt mạng, không mở web. */
class VehicleMarkupTest {

    // ── Nút bật pipeline khi camera mất kết nối ───────────────────────────────

    @Test
    fun buttonDimmedOnlyWhileSendingNeedsTheReason() {
        assertThrows(AssertionFailedError::class.java) { start("""onclick="this.disabled = true; setTimeout(() => this.disabled = false, 1500)"""") }
        assertThrows(AssertionFailedError::class.java) { start("""onclick="this.disabled = true"""") }
        assertThrows(AssertionFailedError::class.java) { start("") }
    }

    @Test
    fun buttonDimmedOnlyWhileLoadingNeedsTheReason() {
        assertThrows(AssertionFailedError::class.java) { start("disabled", "setTimeout(() => start.disabled = false, 1000)") }
    }

    @Test
    fun lockedButtonOrShownReasonPasses() {
        assertDoesNotThrow { start("disabled") }
        assertDoesNotThrow { start("""onclick="this.disabled = true; document.body.insertAdjacentHTML('beforeend', '<p>$LOST</p>')"""") }
    }

    @Test
    fun missingButtonFails() {
        val error = assertThrows(AssertionFailedError::class.java) { start("hidden") }
        assertTrue(error.message.orEmpty().startsWith("Bước 3: có nút bật pipeline"))
    }

    private fun start(attributes: String, script: String = "") = withMarkup(
        page("""<div class="rounded"><h3>Vehicle Gate Setup</h3><button id="start" $attributes>Start pipeline for zone (1)</button></div>
            <script>const start = document.getElementById('start'); $script</script>"""),
    ) { tab ->
        assertStartStopped(VehicleGatePage(tab), 3, { it() }) { assertTrue(tab.getByText(LOST).isVisible, "Bước 3: báo camera mất kết nối") }
    }

    // ── Event ở bảng AI Events ────────────────────────────────────────────────

    @Test
    fun eventIsFoundByIdWhenAnotherHasTheSameName() = withMarkup(events("31" to "Medium", "32" to "Critical", "3" to "High")) { tab ->
        val events = EventsPage(tab)
        assertAll(listOf("31" to "Medium", "32" to "Critical", "3" to "High").map { (id, severity) -> Executable { assertEquals(severity, eventLabels(events, id, 6).severity) } })
        assertEquals("New", eventLabels(events, "31", 6).status)
    }

    @Test
    fun missingEventIsReportedWithoutItsName() = withMarkup(events("31" to "Medium", "31" to "Medium")) { tab ->
        tab.setDefaultTimeout(500.0)
        listOf("31", "4").forEach { id ->
            assertNull(EventsPage(tab).labelsById(id), "mã $id không có đúng một dòng")
        }
        val message = assertThrows(AssertionFailedError::class.java) { eventLabels(EventsPage(tab), "4", 6) }.message.orEmpty()
        assertTrue(message.startsWith("Bước 6: bảng AI Events") && NAME !in message, message)
    }

    private fun events(vararg rows: Pair<String, String>) = """<table><tr><th>Event ID</th><th>Detection</th><th>Severity</th><th>Status</th></tr>""" +
        rows.joinToString("") { (id, severity) ->
            """<tr><td><a href="/events/$id">EVT-$id</a></td><td>$NAME</td><td><span>$severity</span></td><td><span>New</span></td></tr>"""
        } + "</table>"

    // ── Nút khóa hồ sơ ────────────────────────────────────────────────────────

    @Test
    fun deleteButtonIsNeverTakenForTheLock() = listOf(
        "<button>Delete</button>", "<button>Xóa xe</button>", """<button title="Delete">$ICON</button>""", """<button aria-label="Xóa">$ICON</button>""",
        """<button><span title="Delete vehicle">$ICON</span></button>""", """<button><svg class="lucide-trash-2" width="9" height="9"></svg></button>""",
    ).let { deletes ->
        assertAll(deletes.map { delete ->
            Executable {
                withMarkup(vehicles(delete)) { assertNull(fleet(it).lock(row(it)), delete) }
                withMarkup(vehicles("""$delete<button title="Lock profile">$ICON</button>""")) { tab ->
                    fleet(tab).pressLock(row(tab))
                    assertEquals("Lock profile", tab.evaluate("window.pressed"), delete)
                }
            }
        })
    }

    @Test
    fun rowWithoutLockHasNoLock() = withMarkup(vehicles("")) { assertNull(fleet(it).lock(row(it))) }

    private fun fleet(tab: Page) = RegisteredVehiclesPage(tab)

    private fun row(tab: Page) = fleet(tab).rows().single()

    private fun vehicles(actions: String) = page(
        """<table><tbody><tr>${"<td>A</td>".repeat(RegisteredVehiclesPage.Column.ACTIONS.ordinal)}<td>
            <button><svg class="lucide-eye" width="9" height="9"></svg></button><button><svg class="lucide-square-pen" width="9" height="9"></svg></button>$actions
            </td></tr></tbody></table><script>document.addEventListener('click', e => { window.pressed = e.target.closest('button')?.title; });</script>""",
    )

    // ── Tiêu đề khối tải mẫu ──────────────────────────────────────────────────

    @Test
    fun templateTitleIsNotTheStepChip() {
        fun shown(title: String): Boolean {
            var shown = false
            withMarkup(page("""<div>${VehicleBatchPage.CHIPS_EN.joinToString("") { "<div><span>$it</span></div>" }}</div>
                <button>Register Valid Records (0)</button><div>$title<button>Download CSV Template</button></div>""")) {
                shown = VehicleBatchPage(it).showsOutsideChips("Download Template", VehicleBatchPage.CHIPS_EN)
            }
            return shown
        }
        assertTrue(shown("<h3>Download Template</h3>"))
        assertFalse(shown(""))
        assertFalse(shown("<h3 hidden>Download Template</h3>"))
    }

    /** Khối nội dung của trang là cha thứ ba của tiêu đề. */
    private fun page(content: String) = "<main><div><div><h1>Vehicle Access Control</h1></div></div>$content</main>"

    private companion object {
        const val LOST = "Camera disconnected"
        const val NAME = "Xe 60C-50001"
        const val ICON = """<svg class="lucide-lock" width="9" height="9"></svg>"""
    }
}
