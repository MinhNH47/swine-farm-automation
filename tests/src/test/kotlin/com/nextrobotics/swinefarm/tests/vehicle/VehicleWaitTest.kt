package com.nextrobotics.swinefarm.tests.vehicle

import com.nextrobotics.swinefarm.pages.camera.CameraManagementPage
import com.nextrobotics.swinefarm.pages.vehicle.RegisteredVehiclesPage
import com.nextrobotics.swinefarm.pages.vehicle.VehicleBatchPage
import com.nextrobotics.swinefarm.pages.vehicle.VehicleEventPage
import com.nextrobotics.swinefarm.pages.vehicle.VehicleGatePage
import com.nextrobotics.swinefarm.pages.vehicle.VehicleGatePage.Duration
import com.nextrobotics.swinefarm.pages.vehicle.VehicleGatePage.Panel
import com.nextrobotics.swinefarm.pages.vehicle.VehicleGatePage.Step
import com.nextrobotics.swinefarm.pages.vehicle.VehicleLogPage
import com.nextrobotics.swinefarm.pages.vehicle.VehicleRegistrationPage
import com.nextrobotics.swinefarm.pages.vehicle.VehicleRegistrationPage.Field
import com.nextrobotics.swinefarm.pages.vehicle.VehicleZoneDialog
import com.nextrobotics.swinefarm.tests.support.withMarkup
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertDoesNotThrow
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.function.Executable

/** Bài offline: chờ phần tử mất hoặc chỉ hiện thoáng qua, khi trang gỡ phần tử giữa lúc test đang đọc. */
class VehicleWaitTest {

    // ── Khung xanh (TCVEH_009, 058) ───────────────────────────────────────────

    @Test
    fun frameRemovedWhileBeingReadCountsAsGone() {
        frame(REMOVED_WHEN_READ) { gate ->
            assertTrue(gate.showsRunning())
            assertFalse(gate.waitUntil(LIMIT) { gate.runningFrame() == null }, "đối chứng: đọc cả khung thì hết giờ dù khung đã mất")
            assertFalse(gate.showsRunning())
        }
        frame("setTimeout(() => watched.remove(), 300)") { gate -> assertTrue(gate.waitUntil(LIMIT) { !gate.showsRunning() }) }
        frame("") { gate -> assertFalse(gate.waitUntil(SHORT) { !gate.showsRunning() }, "đối chứng: khung còn thì không báo đã mất") }
    }

    @Test
    fun frameShownForOneSecondIsSeen() = frame("watched.hidden = true; setTimeout(() => watched.hidden = false, 500); setTimeout(() => watched.remove(), 1500)") { gate ->
        assertFalse(gate.showsRunning())
        assertTrue(gate.waitUntil(LIMIT) { gate.showsRunning() })
        assertTrue(gate.waitUntil(LIMIT) { !gate.showsRunning() })
    }

    private fun frame(script: String, check: (VehicleGatePage) -> Unit) = withMarkup(vehiclePage(
        """<div class="rounded"><h3>Vehicle Gate Setup</h3><div class="bg-green-50" id="watched">Watching CAM-1</div></div><script>$script</script>""",
    )) { tab ->
        tab.setDefaultTimeout(SHORT.toDouble())
        check(VehicleGatePage(tab))
    }

    // ── Ô file (TCVEH_039, 041, 048) ──────────────────────────────────────────

    @Test
    fun fileRemovedWhileBeingReadCountsAsCleared() = withMarkup(vehiclePage("""<div class="border" id="watched"><p>$FILE</p></div><script>$REMOVED_WHEN_READ</script>""")) { tab ->
        tab.setDefaultTimeout(SHORT.toDouble())
        val batch = VehicleBatchPage(tab)
        assertTrue(batch.showsFile(FILE))
        assertFalse(batch.waitUntil(LIMIT) { batch.fileFrame(FILE) == null }, "đối chứng: đọc cả khung thì hết giờ dù file đã mất")
        assertTrue(batch.waitUntil(LIMIT) { !batch.showsFile(FILE) })
        assertNull(batch.fileBackground(FILE))
    }

    // ── Mọi câu hỏi dùng trong điều kiện chờ ──────────────────────────────────

    /** Nội dung trang bị gỡ sau 0, 1, 2… ms kể từ lúc hỏi: câu hỏi nào đọc bằng nhiều lệnh thì có lần gặp phần tử đã mất và báo hết giờ. */
    @Test
    fun waitQuestionsNeverWaitForAMissingElement() = withMarkup(WHOLE_PAGE) { tab ->
        val gate = VehicleGatePage(tab)
        val zones = VehicleZoneDialog(tab)
        val batch = VehicleBatchPage(tab)
        val registration = VehicleRegistrationPage(tab)
        val fleet = RegisteredVehiclesPage(tab)
        val codes = listOf("CAM-1")
        val questions = listOf(
            Question("showsRunning", listOf(true, true)) { listOf(gate.showsRunning(), gate.showsRunning("CAM-1")) },
            Question("nút pipeline", listOf(false, true, "Stop pipeline for zone (1)")) { listOf(gate.canStart(), gate.canStop(), gate.stopText()) },
            Question("camera", listOf(true, true)) { listOf("CAM-1 · 2 zone" in gate.cameraLines("CAM-1"), gate.isTicked("CAM-1")) },
            Question("listsStopped", true) { gate.listsStopped("CAM-1") },
            Question("ô video", List(4) { true }) {
                listOf(gate.showsTile("CAM-1", codes), gate.showsZone("CAM-1", codes), gate.showsDashedZone("CAM-1", codes), gate.isPlaying("CAM-1", codes))
            },
            Question("thời gian", listOf(listOf(true, true, true, true), listOf(false, true, false, true))) {
                Duration.entries.map { listOf("3m 00s" in gate.durationLines(it), gate.hasDurationValue(it), gate.canSaveDuration(it), gate.canUseDefault(it)) }
            },
            Question("biển số", listOf(listOf("License Plate Result", "60C-1"), listOf("60C-1"), true)) {
                listOf(gate.panelLines(Panel.PLATE), gate.plateLines(), gate.showsUnregistered())
            },
            Question("thẻ bước", listOf(listOf("Isolation", "2m 10s"), "#00A63E")) { listOf(gate.stepLines(Step.ISOLATION), gate.step(Step.ISOLATION)?.colors?.get("2m 10s")?.hex) },
            Question("compliance", "Passed") { gate.compliance("Compliance") },
            Question("recentLines", listOf(listOf("60C-1", "27/12/2026", "10:00:00"))) { gate.recentLines() },
            Question("vùng", listOf(1, 1, listOf("#10B981"), 1)) { listOf(zones.zoneCount(), zones.shapeCount(), zones.shapeStrokes().map { it.hex }, zones.vertexCount()) },
            Question("file", listOf(true, "#F0FDF4", true, true)) {
                listOf(batch.showsFile(FILE), batch.fileBackground(FILE)?.hex, batch.canPress(VehicleBatchPage.Action.VALIDATE), batch.hasPreview())
            },
            Question("đăng ký", listOf(true, 1 to 1)) { listOf(registration.hasError(Field.PLATE), registration.previewSize()) },
            Question("xe đã đăng ký", listOf(3, true)) { listOf(fleet.count()?.shown, fleet.hasEditError(RegisteredVehiclesPage.EditField.VENDOR)) },
            Question("badge nhật ký", 12) { VehicleLogPage(tab).badgeCount() },
            Question("keeps", false) { VehicleEventPage(tab).keeps("không có") },
            Question("trạng thái camera", "Online") { CameraManagementPage(tab).statusText("CAM-1") },
        )
        fun answered() = assertAll(questions.map { Executable { gate.waitUntil(LIMIT) { it.answer() == it.expected }; assertEquals(it.expected, it.answer(), it.name) } })
        answered()
        tab.setDefaultTimeout(SHORT.toDouble())
        assertAll(questions.map { question ->
            Executable {
                (0..LATEST_REMOVAL).forEach { delay ->
                    tab.evaluate("removeAfter($delay)")
                    assertDoesNotThrow({ question.answer() }, "${question.name}, gỡ sau $delay ms")
                }
            }
        })
        tab.evaluate("restore()")
        answered()
    }

    /** Câu hỏi dùng trong điều kiện chờ và câu trả lời đúng với trang mẫu. */
    private class Question(val name: String, val expected: Any, val answer: () -> Any?)

    @Test
    fun errorIsRedTextBesideTheField() {
        fun hasError(note: String): Boolean {
            var found = false
            withMarkup(vehiclePage("""<div><label>License Plate</label><input>$note</div><div><label>Vendor</label><input><p style="color:#E7000B">Other field</p></div>""")) {
                found = VehicleRegistrationPage(it).hasError(Field.PLATE)
                assertEquals(found, VehicleRegistrationPage(it).error(Field.PLATE) != null, note)
            }
            return found
        }
        assertTrue(hasError("""<p style="color:#E7000B">Invalid plate</p>"""))
        assertFalse(hasError("""<p style="color:#6A7282">e.g. 60C-12345</p><span style="color:#E7000B">*</span>"""))
        assertFalse(hasError(""))
    }

    private companion object {
        const val SHORT = 500
        const val LIMIT = 5_000
        const val LATEST_REMOVAL = 30
        const val FILE = "vehicles.csv"

        /** Gỡ phần tử ngay sau lần đọc màu đầu tiên trong nó, nên lần đọc màu sau không còn phần tử. */
        const val REMOVED_WHEN_READ = "const watched = document.getElementById('watched'), read = getComputedStyle; " +
            "window.getComputedStyle = (e, p) => { if (watched.contains(e)) queueMicrotask(() => watched.remove()); return read(e, p) }"
        const val PICTURE = """<img width="9" height="9" src="data:image/gif;base64,R0lGODlhAQABAIAAAAAAAP///yH5BAEAAAAALAAAAAABAAEAAAIBRAA7">"""

        /** Trang có đủ phần tử của các câu hỏi; `removeAfter` dựng lại nội dung rồi gỡ hết sau số mili giây cho trước. */
        val WHOLE_PAGE = """<main><div><div><h1>Vehicle Access Control</h1></div></div><div id="body">
            <div class="rounded"><h3>Vehicle Gate Setup</h3>
                <div><input type="checkbox" checked><p>Gate 1</p><p>CAM-1 · 2 zone</p><button>Draw zone</button></div>
                <div><p>Required disinfection time</p><input value="3"><p>3m 00s</p><button>Save</button><button>Use default</button></div>
                <div><p>Required isolation time</p><input value="30"><p>30 minutes</p><button disabled>Save</button><button>Use default</button></div>
                <button disabled>Start pipeline for zone (0)</button><button>Stop pipeline for zone (1)</button>
                <div class="bg-green-50"><p>Watching</p><p>CAM-1</p></div>
                <div><h4>Per camera</h4><div><p>CAM-1</p><button>Start pipeline for this camera</button></div></div></div>
            <div class="rounded"><h3>License Plate Result</h3><div class="bg-gray-900"><p>60C-1</p></div></div>
            <div class="rounded"><h3>Live Gate Monitoring</h3><div><div><span>LIVE</span>$PICTURE<svg width="9" height="9"><polygon points="0,0 9,0 9,9" stroke-dasharray="4 4"></polygon></svg></div>
                <div><span>CAM-1</span><span>10:00:00</span></div></div></div>
            <div><div class="rounded"><p>Prewash</p></div><div class="rounded"><p>Disinfection</p></div><div class="rounded"><p>Isolation</p><p style="color:#00A63E">2m 10s</p></div>
                <p>Compliance</p><p>Passed</p></div>
            <div><svg class="lucide-ban" width="9" height="9"></svg><p>Not registered</p><button>Register</button></div>
            <div class="rounded"><h3>Recent results</h3><div>$PICTURE<p>60C-1</p><p>27/12/2026</p><p>10:00:00</p></div></div>
            <div class="border" style="background:#F0FDF4"><p>$FILE</p></div><button>Validate File</button><table><tr><td>60C-1</td></tr></table>
            <div><label>License Plate</label><input><p style="color:#E7000B">Invalid plate</p></div>
            <div class="bg-gray-900"><p>PLATE PHOTO (OPTIONAL)</p>$PICTURE</div>
            <p>3 / 5</p><p>12 entries</p>
            <table><tr><td>1</td><td>CAM-1</td><td>Gate</td><td>Zone</td><td>IP</td><td><span>Online</span></td><td><span>Online</span></td><td><span>Online</span></td></tr></table>
            <div role="dialog"><svg width="9" height="9"><polygon points="0,0 9,0 9,9" stroke="#10B981"></polygon><circle r="4" cx="4" cy="4"></circle></svg>
                <div><input value="Zone 1"><button><svg class="lucide-trash-2" width="9" height="9"></svg></button></div>
                <div><label>Vendor</label><input><p style="color:#E7000B">Required</p></div></div>
            </div></main><script>
            const markup = body.innerHTML;
            let timer = 0;
            function restore() { clearTimeout(timer); body.innerHTML = markup; }
            function removeAfter(delay) { restore(); timer = setTimeout(() => { body.innerHTML = ''; }, delay); }</script>"""
    }
}
