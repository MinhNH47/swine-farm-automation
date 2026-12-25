package com.nextrobotics.swinefarm.tests.events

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
    fun alarmControlsAreFoundByTextOrIcon() {
        val usual = """<header><button title="Event Violations"><svg class="lucide lucide-bell-ring"></svg>3</button>
            <button>Light mode</button></header><button title="Mark as False Positive"></button>
            <a href="/events/EVT-2">Turn off siren đèn</a><button style="display:none">Mute siren</button>"""
        withEventMarkup(usual) { assertEquals(emptyList<String>(), EventsPage(it).alarmControls()) }
        withEventMarkup("""$usual<button>Turn off
            siren</button><a href="/alarm" title="Tắt đèn">x</a><button><svg class="lucide lucide-volume-x"></svg></button>
            <button role="switch" aria-label="Guard room lights"></button>""") {
            assertEquals(listOf("Turn off siren", "x Tắt đèn", "lucide-volume-x", "Guard room lights"), EventsPage(it).alarmControls())
        }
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
        withEventMarkup("""<a href="/clip.mp4" download>Clip</a>""") { assertTrue(EventDetailPage(it).downloadControlVisible()) }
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
