package com.nextrobotics.swinefarm.tests.events

import com.google.gson.JsonParser
import com.nextrobotics.swinefarm.api.spec.EventResponseSpec
import com.nextrobotics.swinefarm.pages.common.BellPanel
import com.nextrobotics.swinefarm.pages.events.EventDetailPage
import com.nextrobotics.swinefarm.pages.events.EventsPage
import com.nextrobotics.swinefarm.tests.support.withEventMarkup
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class EventMarkupTest {
    @Test
    fun waitsForBothSourcesInEitherOrder() {
        val photo = "<img src='data:image/gif;base64,R0lGODlhAQABAIAAAAAAAP///ywAAAAAAQABAAACAUwAOw=='>"
        val play = "<button>Play</button>"
        fun ready(first: String, later: String, expected: Boolean) {
            withEventMarkup("""<div class="aspect-video">$first</div>
                <script>setTimeout(() => document.querySelector('.aspect-video').insertAdjacentHTML("beforeend", "$later"), 150)</script>""") {
                assertEquals(expected, EventDetailPage(it).waitForEvidence(true, true, if (expected) 3000 else 350))
            }
        }
        ready(photo, play, true)
        ready(play, photo, true)
        ready(photo, "", false)
        ready(play, "<img src='data:,'>", false)
    }

    @Test
    fun onlyExplicitAbsenceProvesPhotoOnly() {
        fun evidence(fields: String) = EventResponseSpec.evidence(
            JsonParser.parseString("""{"photo":"p",$fields}""").asJsonObject, "E1", "photo", "clip")
        assertEquals(EventResponseSpec.Evidence(true, false), evidence(""""id":"E1","clip":null"""))
        assertNull(evidence(""""id":"E1""""))
        assertNull(evidence(""""id":"E2","clip":null"""))
        assertNull(evidence(""""id":"E1","clip":false"""))
    }

    @Test
    fun distinguishesPhotoClipAndMissingEvidence() {
        fun check(html: String, photo: Boolean, loaded: Boolean, clip: Boolean) =
            withEventMarkup("""<div class="aspect-video">$html</div>""") {
                val detail = EventDetailPage(it)
                assertEquals(photo, detail.hasPhoto())
                assertEquals(loaded, detail.photosLoaded())
                assertEquals(clip, detail.hasClip())
            }
        check("", false, false, false)
        check("<img width=20 height=20 src='data:,'>", true, false, false)
        check("<img src='data:image/gif;base64,R0lGODlhAQABAIAAAAAAAP///ywAAAAAAQABAAACAUwAOw=='>", true, true, false)
        check("<video></video>", false, false, true)
    }


    @Test
    fun alarmControlsAreFoundByTextOrIcon() {
        val usual = """<header><button title="Event Violations"><svg class="lucide lucide-bell-ring"></svg>3</button>
            <button>Light mode</button></header><a href="/events"><svg class="lucide lucide-triangle-alert"></svg>AI Events</a>
            <button title="Mark as False Positive"></button><button>Báo động giả</button><button>Download</button>
            <a href="/events/EVT-2">Turn off siren đèn</a><button style="display:none">Mute siren</button>"""
        val names = controlNames(usual)
        assertEquals(emptyList<String>(), alarmControls(usual, names))
        val named = listOf("Turn off siren", "Tắt đèn", "Guard room lights", "Turn off alert", "Stop alert", "Stop sound", "Unmute",
            "Horn", "Tắt cảnh báo", "Dừng báo động", "Dừng loa", "Tắt âm", "Turn off warning", "Acknowledge")
        val markup = usual + named.joinToString("") { "<button>$it</button>" } +
            """<button><svg class="lucide lucide-volume-x"></svg></button><button><svg class="lucide lucide-megaphone-off"></svg></button>
            <a href="/alarm" title="Tắt đèn">x</a><button role="switch" aria-label="Guard room lights"></button>"""
        // Nút có sẵn cả lúc đèn tắt thì chỉ còn nhận được theo chữ hoặc icon
        assertEquals(named + listOf("lucide-volume-x", "lucide-megaphone-off", "x Tắt đèn", "Guard room lights"),
            alarmControls(markup, controlNames(markup)))
    }

    @Test
    fun controlsAddedWhileTheLightIsOnAreFound() {
        fun page(bell: String, rows: String) = """<header><button title="Event Violations">$bell</button></header>
            <button><svg><path d="M1 1h2"></path></svg></button><input type="checkbox" class="row">$rows"""
        val usual = controlNames(page("", """<button aria-label="Select EVT-20261225-A1">EVT-20261225-A1</button><button>1</button>"""))
        val row = """<button>TCEVT den 1 20261226 Critical 21:14:30</button><button aria-label="Select EVT-20261226-B7">EVT-20261226-B7</button>
            <input type="checkbox" class="row"><button title="Resolved"></button><button>2</button><a href="/events">View All Events</a>"""
        assertEquals(emptyList<String>(), alarmControls(page("12", row), usual))
        val added = """<button>Turn off warning</button><button>Tắt âm</button><button><svg><path d="M9 9h9"></path></svg></button>
            <button class="off"></button><button>Turn off alarm of TCEVT den 1 20261226</button>"""
        assertEquals(listOf("Turn off warning", "Tắt âm", "nút không tên M9 9h9", "nút không tên off", "Turn off alarm of TCEVT den 1 20261226"),
            alarmControls(page("99+", row + added), usual))
    }

    @Test
    fun eventRowsAreNotAlarmControls() {
        val rows = """<button><svg class="lucide lucide-siren"></svg>TCEVT loa den C 20261225 Critical 21:14:30 25/12/2026</button>
            <button>Cảnh báo người lạ 25/12/2026</button>"""
        assertEquals(emptyList<String>(), alarmControls(rows, controlNames(rows)))
        // Dòng của chính event vừa báo có giờ, ngày và icon còi: chỉ là nút tắt đèn khi phần chữ ngoài mã event nói vậy
        val own = """<button><svg class="lucide lucide-siren"></svg>TCEVT den 1 20261226 Critical 21:14:30 26/12/2026</button>"""
        assertEquals(emptyList<String>(), alarmControls(own, emptySet()))
        val off = "Turn off alarm TCEVT den 1 20261226 26/12/2026 21:14:30"
        assertEquals(listOf(off), alarmControls("$own<button>$off</button>", emptySet()))
        // Dòng có giờ mà chưa thấy lúc đèn tắt thì vẫn là nút mới
        assertEquals(listOf("Turn off alarm 00:00:10"), alarmControls("<button>Turn off alarm 00:00:10</button>", emptySet()))
    }

    @Test
    fun onlyTheCloseButtonOfANoticeIsLeftForTheObserver() {
        val icon = """<button><svg class="lucide lucide-x" width="9" height="9"></svg></button>"""
        listOf(
            """<div role="status">New event<button>Close</button></div>""", """<ol aria-live="polite"><li>New event<button title="Dismiss">×</button></li></ol>""",
            """<div class="Toastify__toast">$icon</div>""", """<div role="alert"><button aria-label="Close toast"></button></div>""",
        ).forEach { notice -> assertEquals(emptyList<String>(), alarmControls(notice, emptySet()), notice) }
        listOf(
            "<button>Close</button>" to "Close", icon to "lucide-x", """<div role="status"><button>Turn off light</button></div>""" to "Turn off light",
            """<div role="status"><button>View</button></div>""" to "View",
            """<div role="status"><button title="Close"><svg class="lucide lucide-volume-x"></svg></button></div>""" to "Close lucide-volume-x",
        ).forEach { (html, name) -> assertEquals(listOf(name), alarmControls(html, emptySet()), html) }
    }

    @Test
    fun noticesAreClosedWithoutTouchingOtherControls() {
        // Bấm nhầm nút khác, trong hay ngoài thông báo, thì cả trang bị xóa
        val wipe = "document.body.innerHTML=''"
        fun notice(name: String) = """<div role="status">$name<button onclick="this.parentElement.remove()">Close</button><button onclick="$wipe">View</button></div>"""
        withEventMarkup("""${notice("A")}<button onclick="$wipe">Close</button>${notice("B")}<p>rows</p>""") { page ->
            val events = EventsPage(page)
            assertTrue(events.closeNotices())
            assertEquals(listOf("Close"), events.controls().map { it.name })
            assertFalse(events.closeNotices())
        }
    }

    private fun controlNames(html: String): Set<String> {
        var names = emptySet<String>()
        withEventMarkup(html) { page -> names = EventsPage(page).controls().map { it.name }.toSet() }
        return names
    }

    private fun alarmControls(html: String, usual: Set<String>): List<String> {
        var found = emptyList<String>()
        withEventMarkup(html) { found = EventsPage(it).alarmControls(usual, "TCEVT den 1 20261226") }
        return found
    }

    @Test
    fun saveReportIgnoresTheTextOfTheEarlierSave() {
        // Chữ báo của lần lưu trước tắt sau [hide] ms. Nút Play hiện chữ của lần lưu này trong 300 ms.
        fun report(earlier: String, hide: Int, now: String, limit: Int = 1_500): Pair<Boolean?, Boolean?> {
            var result: Pair<Boolean?, Boolean?>? = null
            withEventMarkup("""<p>$earlier</p><script>
                setTimeout(() => document.querySelector('p').remove(), $hide);
                const save = () => {
                    document.body.insertAdjacentHTML('beforeend', '<div>$now</div>');
                    setTimeout(() => document.querySelector('div').remove(), 300);
                };</script>""") { page ->
                result = EventDetailPage(page).observeSave(limit, "Cannot save") { page.evaluate("save()") }.let { it.succeeded to it.failed }
            }
            return checkNotNull(result)
        }
        assertEquals(false to true, report("Note saved", 700, "Cannot save"))
        assertEquals(true to false, report("Cannot save", 700, "Note saved"))
        assertEquals(null to true, report("Note saved", 60_000, "Cannot save", 500))
        assertEquals(false to null, report("Cannot save", 60_000, "Working", 500))
    }

    @Test
    fun blockedSavesFailWhileReadsStillWork() {
        withEventMarkup("""<div>ready</div><script>
            const call = (method, text) => fetch('/api/events/EVT-1', {method}).then(() => add(text + ' ok'), () => add(text + ' failed'));
            const add = text => document.body.insertAdjacentHTML('beforeend', '<p>' + text + '</p>');
            const save = () => { call('PATCH', 'save'); call('GET', 'read'); };
            </script><button onclick="save()">Play</button>""") { page ->
            val detail = EventDetailPage(page)
            fun click(vararg expected: String) {
                page.evaluate("save()")
                assertTrue(detail.waitUntil(5_000) { expected.all(detail::hasText) }, expected.toList().toString())
                page.evaluate("document.querySelectorAll('p').forEach(p => p.remove())")
            }
            detail.setSavesBlocked(true)
            click("save failed", "read ok")
            detail.setSavesBlocked(false)
            click("save ok", "read ok")
        }
    }

    @Test
    fun successTextIsNotConfusedWithFailure() {
        listOf("Saved successfully", "Note saved", "Saved.", "Lưu thành công").forEach { text ->
            withEventMarkup("<p>$text</p>") { assertTrue(EventDetailPage(it).successVisible(), text) }
        }
        listOf("Could not be saved", "Unsuccessful", "Save Note", "Saved items").forEach { text ->
            withEventMarkup("<p>$text</p>") { assertFalse(EventDetailPage(it).successVisible(), text) }
        }
    }

    @Test
    fun downloadControlConfidenceAndEvidenceTextAreRead() {
        withEventMarkup("""<div class="aspect-video"><video controls></video><p>Evidence expired</p></div>
            <p>PPE</p><a href="/x" download style="display:none">hidden</a>""") {
            val detail = EventDetailPage(it)
            assertFalse(detail.downloadControlVisible() || detail.confidenceVisible())
            assertTrue(detail.evidenceShows("Evidence expired"))
            assertFalse(detail.evidenceShows("PPE"))
        }
        withEventMarkup("""<button title="Download clip"></button><p>AI Confidence</p>""") {
            assertTrue(EventDetailPage(it).downloadControlVisible() && EventDetailPage(it).confidenceVisible())
        }
        listOf(
            """<a href="/clip.mp4" download>Clip</a>""",
            """<button><svg class="lucide lucide-download" width="16" height="16"></svg></button>""",
            """<a href="/clip.mp4"><svg class="lucide lucide-download" width="16" height="16"></svg></a>""",
        ).forEach { html -> withEventMarkup(html) { assertTrue(EventDetailPage(it).downloadControlVisible(), html) } }
    }

    @Test
    fun dotIsReadFromTheRowOfTheEvent() {
        fun row(id: String, color: String) = """<a href="/events/$id" style="display:flex"><span style="width:8px;height:8px;
            border-radius:4px;background:$color"></span><div><p>Camera Offline</p><p>Cam 1</p></div></a>"""
        withEventMarkup("""<div role="dialog"><h3>Event Violations</h3>${row("EVT-1", "#E7000B")}${row("EVT-2", "#155DFC")}</div>""") {
            val bell = BellPanel(it)
            assertEquals(listOf(true, false), listOf("EVT-1", "EVT-2").map { id -> bell.eventDotColor(id)?.isRed })
            assertNull(bell.eventDotColor("EVT-3"))
        }
    }
}
