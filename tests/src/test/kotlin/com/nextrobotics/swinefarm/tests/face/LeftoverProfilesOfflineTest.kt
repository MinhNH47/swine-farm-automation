package com.nextrobotics.swinefarm.tests.face

import com.google.gson.JsonObject
import com.microsoft.playwright.Page
import com.nextrobotics.swinefarm.pages.face.FaceProfilesPage
import com.nextrobotics.swinefarm.pages.face.FaceProfilesPage.EditField
import com.nextrobotics.swinefarm.tests.support.withMarkup
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull

/** Khóa hồ sơ do ca tạo trên bảng tự viết có lẫn hồ sơ của người khác: lượt tìm hỏng thì không được bấm vào hồ sơ nào. */
class LeftoverProfilesOfflineTest {
    private val api = mutableMapOf(MINE to "Active", OTHER to "Active", SECOND_OTHER to "Active")

    @Test
    @DisplayName("Lượt tìm lỗi nên bảng còn dòng của người khác: không khóa ai, báo tên hồ sơ của ca cần khóa tay")
    fun staleRowsAreNotLocked() = listOf(api.keys, listOf(OTHER)).forEach { shown ->
        list("", shown) { page ->
            val problem = lockCreated(page)
            assertAll(
                { assertEquals("", page.title(), "hồ sơ đã bị bấm khóa") },
                { assertTrue(problem?.message.orEmpty().contains(MINE), "báo tên cần khóa tay") },
                { assertFalse(problem?.message.orEmpty().contains(OTHER), "không nêu tên người khác") },
            )
        }
    }

    @Test
    @DisplayName("Lượt tìm trả bảng trống: báo tên hồ sơ của ca còn Active, không coi là đã khóa xong")
    fun emptySearchIsReported() = list("rows.forEach(row => row.remove())") { page ->
        assertTrue(lockCreated(page)?.message.orEmpty().contains(MINE))
        assertEquals("", page.title())
    }

    @Test
    @DisplayName("Tìm đúng thì chỉ khóa hồ sơ của ca, hồ sơ của người khác giữ nguyên")
    fun locksOnlyItsOwn() = list(FILTER) { page ->
        val problem = lockCreated(page) { api[MINE] = "Disabled" }
        assertNull(problem, "lỗi gốc: ${problem?.cause}")
        assertEquals(MINE, page.title(), "hồ sơ đã bấm khóa")
    }

    @Test
    @DisplayName("Web báo đã khóa mà API còn Active thì vẫn báo; không đọc được API thì không bấm gì")
    fun trustsOnlyTheApi() = list(FILTER) { page ->
        assertTrue(lockCreated(page)?.message.orEmpty().contains(MINE), "API còn Active")
        var pressed = false
        val unread = assertThrows(AssertionError::class.java) { LeftoverProfiles(CODE, { error("API lỗi") }) { pressed = true }.lockAll(listOf(MINE)) }
        assertAll({ assertFalse(pressed) }, { assertTrue(unread.message.orEmpty().contains(MINE)) })
    }

    @Test
    @DisplayName("Tên không mang mã chạy không bao giờ được khóa tự động; tên lỗi không chặn tên sau")
    fun ignoresNamesOfOtherRuns() {
        val second = "TC Hai $CODE"
        api[second] = "Active"
        val asked = mutableListOf<String>()
        val problem = assertThrows(AssertionError::class.java) {
            LeftoverProfiles(CODE, ::listing) { asked += it; check(it != MINE) { "lỗi" }; api[it] = "Disabled" }.lockAll(listOf(OTHER, MINE, second))
        }
        assertEquals(listOf(MINE, second), asked)
        assertTrue(problem.message.orEmpty().contains(MINE) && second !in problem.message.orEmpty())
    }

    @Test
    @DisplayName("Bảng đổi dòng sau khi tìm thấy: không bấm sang hồ sơ khác đang nằm ở vị trí cũ")
    fun pressFollowsTheProfile() = list(FILTER) { page ->
        val profiles = FaceProfilesPage(page)
        val found = profiles.searchExactly(MINE, listOf(MINE), WAIT)
        assertNotNull(found)
        fun rename(name: String) = page.evaluate("name => { document.querySelector('tbody tr:not([hidden]) td:nth-child(2)').innerText = name }", name)
        rename(OTHER)
        assertFalse(profiles.pressAction(found.single(), LOCK))
        assertEquals("", page.title())
        rename(MINE.replace(" ", " \u00a0"))
        assertTrue(profiles.pressAction(found.single(), LOCK), "đối chứng: dòng đúng tên thì bấm được, khác khoảng trắng cũng được")
    }

    @Test
    @DisplayName("Ô tìm, ô sửa đang khóa: lỗi điền không mang theo tên đang điền")
    fun fillErrorsHideTheName() = withMarkup(
        "<main><div><div><h1>FaceID Access Control</h1></div></div><input type='text' disabled>" +
            "<div role='dialog'><div><label>Full Name</label><input disabled></div></div></main>",
    ) { page ->
        page.setDefaultTimeout(500.0)
        val profiles = FaceProfilesPage(page)
        listOf({ profiles.searchFor(OTHER) }, { profiles.typeEdit(EditField.FULL_NAME, OTHER) }).forEach { fill ->
            val problem = assertThrows(IllegalStateException::class.java) { fill() }
            assertFalse(generateSequence<Throwable>(problem) { it.cause }.any { OTHER in it.toString() })
        }
    }

    /** Phần khóa cuối ca chạy trên [page]; trả lỗi của nó, null khi đã khóa xong. [locked] chạy sau khi bấm khóa. */
    private fun lockCreated(page: Page, locked: () -> Unit = {}): Throwable? = runCatching {
        LeftoverProfiles(CODE, ::listing) { name ->
            val profiles = FaceProfilesPage(page)
            val found = profiles.searchExactly(name, listOf(name), WAIT)
            assertNotNull(found, "bảng còn đúng hồ sơ của ca")
            assertTrue(profiles.pressAction(found.single(), LOCK))
            locked()
        }.lockAll(listOf(MINE))
    }.exceptionOrNull()

    @Test
    @DisplayName("API trả 2 hồ sơ mỗi lần, không có trường tổng: đọc tiếp tới hết nên hồ sơ của ca vẫn được khóa")
    fun shortPagesAreReadToTheEnd() {
        api[OTHER_RUN] = "Active"
        api.remove(MINE)
        api[MINE] = "Active"
        val pages = { readProfiles { from -> rows().drop(from).take(2) to null } }
        assertEquals(emptyList<String>(), LeftoverProfiles(CODE, pages) { api[it] = "Disabled" }.lockAll(listOf(MINE)))
        assertAll({ assertEquals("Disabled", api[MINE]) }, { assertEquals("Active", api[OTHER_RUN]) }, { assertTrue(pages().complete) })
    }

    @Test
    @DisplayName("Không thấy hồ sơ của ca mà API không cho biết đã trả đủ thì báo lỗi nêu tên; API trả đủ thì chỉ trả tên để ghi log")
    fun absentNameNeedsAProof() {
        val hidden = { readProfiles { rows().filterNot { it.holds(MINE) } to null } }
        val problem = assertThrows(AssertionError::class.java) { LeftoverProfiles(CODE, hidden) {}.lockAll(listOf(MINE)) }
        assertAll({ assertFalse(hidden().complete, "API bỏ qua vị trí bắt đầu") }, { assertTrue(MINE in problem.message.orEmpty()) })
        api.remove(MINE)
        assertEquals(listOf(MINE), LeftoverProfiles(CODE, ::listing) {}.lockAll(listOf(MINE)))
        assertFalse(readProfiles { from -> rows().drop(from) to api.size + 1 }.complete, "ít hơn trường tổng")
        assertFalse(readProfiles { from -> check(from == 0) { "API lỗi" }; rows() to null }.complete, "trang sau lỗi")
    }

    @Test
    @DisplayName("Tên cũ của hồ sơ đã đổi tên không bị báo thiếu; web còn giữ hồ sơ tên cũ thì vẫn khóa")
    fun renamedProfileIsNotMissing() {
        val old = "TC Cu $CODE"
        val shortened = { ProfileListing(rows(), complete = false) }
        fun lockBoth() = LeftoverProfiles(CODE, shortened) { api[it] = "Disabled" }.lockAll(listOf(old, MINE), renamed = setOf(old))
        assertEquals(emptyList<String>(), lockBoth())
        api[old] = "Active"
        lockBoth()
        assertEquals("Disabled", api[old])
    }

    @Test
    @DisplayName("Hồ sơ được ghi chậm sau khi ca dừng: chờ thấy trên API rồi khóa")
    fun lateProfileIsLocked() {
        api.remove(MINE)
        var reads = 0
        val late = { if (++reads == 3) api[MINE] = "Active"; listing() }
        LeftoverProfiles(CODE, late, { done -> (1..5).any { done() } }) { api[it] = "Disabled" }.lockAll(listOf(MINE))
        assertEquals("Disabled", api[MINE])
    }

    private fun listing() = ProfileListing(rows(), complete = true)

    private fun rows(): List<JsonObject> = api.map { (name, status) ->
        JsonObject().apply { addProperty("fullName", name); addProperty("status", status) }
    }

    /** Bảng có các hồ sơ [shown]; [search] là đoạn script chạy khi gõ vào ô tìm. Tiêu đề trang ghi tên hồ sơ đã bị bấm khóa. */
    private fun list(search: String, shown: Collection<String> = api.keys, check: (Page) -> Unit) {
        val body = shown.withIndex().joinToString("") { (index, name) ->
            val cells = listOf("AUTO-$index", name) + List(6) { "—" } + listOf("Active", "26/12/2026 08:00:00", "<button title='$LOCK' onclick=\"document.title='$name'\"><svg width='9' height='9'></svg></button>")
            "<tr>${cells.joinToString("") { "<td>$it</td>" }}</tr>"
        }
        withMarkup(
            "<main><div><div><h1>FaceID Access Control</h1></div></div>" +
                "<input type='text' oninput=\"const rows = [...document.querySelectorAll('tbody tr')]; const text = this.value; $search\">" +
                "<table><thead><tr><th>USER ID</th></tr></thead><tbody>$body</tbody></table></main>",
            check,
        )
    }

    private companion object {
        const val CODE = "20261227080000"
        const val MINE = "TC Goc $CODE"
        const val OTHER = "Người khác 1"
        const val SECOND_OTHER = "Người khác 2"
        const val OTHER_RUN = "TC Goc 20261226080000"
        const val LOCK = "Lock profile"
        const val FILTER = "rows.forEach(row => row.hidden = !row.innerText.includes(text))"
        const val WAIT = 1_000
    }
}
