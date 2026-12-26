package com.nextrobotics.swinefarm.tests.nav

import com.nextrobotics.swinefarm.api.client.RecordDeleteClient
import com.nextrobotics.swinefarm.pages.common.DeleteControlsPage
import com.nextrobotics.swinefarm.pages.common.DeleteControlsPage.Companion.BUTTON
import com.nextrobotics.swinefarm.pages.common.DeleteControlsPage.Companion.OPTION
import com.nextrobotics.swinefarm.pages.common.DeleteControlsPage.Companion.TRASH_ICON
import com.nextrobotics.swinefarm.tests.support.withMarkup
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.function.Executable

/** Kiểm hàm hỗ trợ của TCNAV_013 trên HTML tự viết, không mở web, không gọi API. */
class DeleteControlsMarkupTest {

    @Test
    fun findsEveryKindOfDeleteControl() {
        val controls = mapOf(
            """<button><svg class="lucide lucide-trash-2" width="16" height="16"></svg></button>""" to listOf(TRASH_ICON),
            """<button>Delete</button>""" to listOf(BUTTON),
            """<button disabled>Delete selected</button>""" to listOf(BUTTON),
            """<button title="Delete camera">x</button>""" to listOf(BUTTON),
            """<a href="#" aria-label="Xóa">x</a>""" to listOf(BUTTON),
            """<div role="button">XOÁ</div>""" to listOf(BUTTON),
            """<input type="button" value="Delete">""" to listOf(BUTTON),
            """<select><option>Mark as resolved</option><option>Delete</option></select>""" to listOf(OPTION),
            """<div role="menuitem">Delete</div>""" to listOf(OPTION),
        )
        assertAll(controls.map { (html, expected) ->
            Executable { withMarkup("<main>$html</main>") { assertEquals(expected, DeleteControlsPage(it).onPage(), html) } }
        })
    }

    @Test
    fun ignoresOtherControlsHiddenOnesAndPlainText() {
        withMarkup(
            """
            <main>
              <button><svg class="lucide lucide-eye" width="16" height="16"></svg></button><button>Undeleted</button>
              <button style="display:none">Delete</button><button style="visibility:hidden">Delete</button>
              <select style="display:none"><option>Delete</option></select>
              <p>Delete is not allowed</p><table><tbody><tr><td>Delete</td></tr></tbody></table>
            </main>
            """,
        ) { assertEquals(emptyList<String>(), DeleteControlsPage(it).onPage()) }
    }

    @Test
    fun readsOnlyTheOpenDialog() {
        val page = """<button>Delete</button>"""
        withMarkup("""$page<div role="dialog"><button>Close</button></div><div role="dialog" hidden><button>Delete</button></div>""") {
            val controls = DeleteControlsPage(it)
            assertAll({ assertEquals(emptyList<String>(), controls.inDialog()) }, { assertEquals(listOf(BUTTON), controls.onPage()) })
        }
        withMarkup("""<div role="dialog"><button>Delete</button></div>""") { assertEquals(listOf(BUTTON), DeleteControlsPage(it).inDialog()) }
    }

    @Test
    fun acceptsOnlyThePathOfOneRecord() {
        assertAll(
            { assertTrue(RecordDeleteClient.isRecordPath("/api/cameras/{id}")) },
            { assertTrue(RecordDeleteClient.isRecordPath("/api/vehicle-access/whitelist/{id}")) },
            {
                listOf("/api/cameras", "/api/cameras/", "/api/{id}", "/api/cameras/{id}/recordings", "/api/cameras/{id}?all=1", "/api/../users/{id}",
                    "//other-host/api/cameras/{id}", "DELETE /api/cameras/{id}").forEach { assertFalse(RecordDeleteClient.isRecordPath(it), it) }
            },
        )
    }
}
