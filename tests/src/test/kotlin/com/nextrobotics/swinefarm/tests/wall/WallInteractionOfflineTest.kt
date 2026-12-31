package com.nextrobotics.swinefarm.tests.wall

import com.nextrobotics.swinefarm.pages.camera.CameraWallPage
import com.nextrobotics.swinefarm.pages.events.EventsPage
import com.nextrobotics.swinefarm.tests.support.withMarkup
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class WallInteractionOfflineTest {
    @Test
    fun labelAndBorderDisappearTogether() = withMarkup(
        """<main><div><header><h1>Camera Wall</h1></header></div><div class="grid grid-cols-1">
            <div id="tile" style="border:2px solid red">
                <div class="aspect-video"><span id="alert">Alert</span></div>
                <div><p class="truncate">Camera A</p><span class="truncate">Zone A</span></div>
            </div>
        </div></main>""",
    ) { tab ->
        val wall = CameraWallPage(tab)
        assertTrue(wall.alertMatches("Camera A", "Zone A", true))
        tab.evaluate("""() => setTimeout(() => {
            document.querySelector('#alert').remove();
            document.querySelector('#tile').style.border = 'none';
        }, 70)""")
        assertTrue(wall.waitUntil(1000) { wall.alertMatches("Camera A", "Zone A", false) })
        assertFalse(wall.alertMatches("Unknown camera", "Zone A", false))
    }

    @Test
    fun statusActionFollowsEventIdWhenRowsMove() = withMarkup(
        """<table><tbody id="events">
            <tr><td><a href="/events/target">EVT-1</a>
                <button id="target" disabled onclick="document.title='target'">Resolved</button>
            </td></tr>
        </tbody></table>
        <template id="later"><tr><td><a href="/events/other">EVT-2</a>
            <button onclick="document.title='other'">Resolved</button>
        </td></tr></template>""",
    ) { tab ->
        val events = EventsPage(tab)
        assertTrue(events.hasEventId("target"))
        tab.evaluate("""() => setTimeout(() => {
            document.querySelector('#events').prepend(document.querySelector('#later').content.cloneNode(true));
            document.querySelector('#target').disabled = false;
        }, 250)""")
        assertTrue(events.changeStatusById("target", EventsPage.RESOLVED))
        assertEquals("target", tab.title())
    }
}
