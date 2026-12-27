package com.nextrobotics.swinefarm.tests.fmon

import com.nextrobotics.swinefarm.api.spec.ResponseSpec
import com.nextrobotics.swinefarm.pages.common.AccessLogPage.Row
import com.nextrobotics.swinefarm.pages.common.PanelPage.PageMove
import com.nextrobotics.swinefarm.pages.fmon.MonitoringLogPage
import com.nextrobotics.swinefarm.pages.fmon.MonitoringLogPage.Companion.PAGE_SIZE
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import java.time.LocalDate

/** Phân trang và số lượt của Access Log. */
class LogPagingTest : LogSupport() {

    @Test
    @Tag("TCFMON_018") @Tag("HappyCase")
    @DisplayName("TCFMON_018 Access Log xem được quá 100 lượt, mỗi trang 50 dòng; trang 3 từ lượt thứ 101, đóng ảnh bằng chứng vẫn ở trang 3; badge khớp API")
    fun TCFMON_018() {
        open()
        openLog()
        independently(
            {
                whileSteady(1) { _, _ -> assertThreePages() }
                assertEvidenceKeepsPage(4)
            },
            {
                whileSteady(5) { _, _ ->
                    val total = logTotal(5)
                    if (total <= MANY) blocked(5, "cần nhật ký có hơn $MANY lượt, đang có $total")
                    assertEquals(total, table.badge(), "Bước 5: badge bằng tổng số lượt của API")
                }
            },
        )
    }

    /** Dừng ở trang 3. Hai trang đầu là đúng 100 lượt mới nhất của API nên trang 3 bắt đầu sau lượt thứ 100. */
    private fun assertThreePages() {
        val badge = table.badge() ?: 0
        if (badge <= MANY && logTotal(1) <= MANY) blocked(1, "cần nhật ký có hơn $MANY lượt")
        assertTrue(badge > MANY, "Bước 1: badge $badge lớn hơn $MANY")
        val pages = walk().pages().onEach { page ->
            assertTrue(page.size <= PAGE_SIZE, "Bước 2: mỗi trang tối đa $PAGE_SIZE dòng, đang có ${page.size}")
            PageMove.entries.forEach { assertTrue(table.pageButton(it) != null, "Bước 2: có nút trang $it") }
        }.take(3).toList()
        assertNewestFirst(pages.first(), 1)
        assertEquals(PAGE_SIZE, pages.first().size, "Bước 2: số dòng trang đầu")
        assertEquals(3, pages.size, "Bước 3: bấm trang sau 2 lần tới trang 3")
        assertNewestFirst(pages.flatten(), 3)
        assertNoRepeats(pages.flatten(), 3)
        assertTrue(tally(pages.take(2).flatten()) == tally(newest(3), 3), "Bước 3: hai trang đầu là $MANY lượt mới nhất của API, trang 3 từ lượt thứ ${MANY + 1} (không in dữ liệu)")
    }

    private fun assertEvidenceKeepsPage(step: Int) {
        val page = table.passes()
        val total = table.badge()
        val row = page.firstOrNull(table::hasPhoto) ?: blocked(step, "cần lượt có ảnh bằng chứng ở trang 3")
        assertTrue(table.openEvidence(row) && table.waitForEvidenceContent(), "Bước $step: ảnh bằng chứng mở được")
        assertTrue(table.closeEvidence(), "Bước $step: X đóng hộp")
        assertTableKept(page, total, step)
    }

    @Test
    @Tag("TCFMON_021") @Tag("EdgeCase")
    @DisplayName("TCFMON_021 Access Log phân trang 50 dòng, tổng các trang bằng badge, không lặp, không sót; trang cuối tới lượt đầu tiên trong ngày; từng trang khớp API")
    fun TCFMON_021() {
        open()
        openLog()
        independently(
            { whileSteady(1) { _, day -> assertBadge(day, 1) } },
            { whileSteady(2) { _, day -> assertEveryPage(day) } },
            ::finishWithBlockers,
        )
    }

    /** Badge là số lượt của ngày theo TC này, là tổng của mọi ngày theo TCFMON_016 và 018. Hai số khác nhau thì cần chốt phạm vi. */
    private fun assertBadge(day: LocalDate, step: Int) {
        val badge = table.badge()
        val ofDay = entriesOf(day, step)
        if (ofDay.size <= MANY) blocked(step, "cần hơn $MANY lượt trong ngày chạy, đang có ${ofDay.size}")
        if (ofDay.none { entry -> entry.person.any { it.code > ASCII } }) block("Bước $step cần lượt của người có tên tiếng Việt có dấu trong ngày")
        if (badge == ofDay.size) return
        assertEquals(logTotal(step), badge, "Bước $step: badge bằng số lượt trong ngày (${ofDay.size}) hoặc tổng số lượt")
        block("Bước $step cần chốt phạm vi badge: web ghi tổng số lượt của mọi ngày, TC ghi số lượt trong ngày")
    }

    private fun entriesOf(day: LocalDate, step: Int) = entries(step, filters = dayFilter(day, step)).also { rows ->
        if (rows.any { it.day != day }) blocked(step, "SF_TCFMON_DATE_PARAM: API trả cả lượt ngày khác")
    }

    private fun assertEveryPage(day: LocalDate) {
        val badge = table.badge()
        val pages = walk().pages().toList()
        if (pages.sumOf(List<Row>::size) < (badge ?: 0) && table.pageButton(PageMove.NEXT)?.enabled == true && pages.size >= MonitoringLogWalk.MAX_PAGES) {
            blocked(2, "nhật ký dài hơn ${pages.size} trang, chưa đọc hết")
        }
        assertEquals(emptyList<Int>(), pages.map(List<Row>::size).filter { it > PAGE_SIZE }, "Bước 2: trang có quá $PAGE_SIZE dòng")
        assertEquals(badge, pages.sumOf(List<Row>::size), "Bước 2: tổng số dòng các trang bằng badge")
        assertNewestFirst(pages.flatten(), 2)
        assertNoRepeats(pages.flatten(), 2)
        assertEnds(pages, 4)

        val ofDay = entriesOf(day, 3)
        val isDay = badge == ofDay.size
        if (isDay) assertEquals(momentOf(ofDay.minOf { it.at }), pages.last().lastOrNull()?.let(MonitoringLogPage::moment), "Bước 3: dòng cuối là lượt đầu tiên trong ngày")
        assertPagesOnApi(pages, badge, if (isDay) dayFilter(day, 5) else emptyMap(), 5)
    }

    /** Đang ở trang cuối: về trang đầu rồi tới trang cuối; ở mỗi đầu, 2 nút không chuyển được thì mờ. */
    private fun assertEnds(pages: List<List<Row>>, step: Int) {
        assertLocked(step, PageMove.NEXT, PageMove.LAST)
        settleLog { table.turnPage(PageMove.FIRST) }
        assertTrue(table.passes() == pages.first(), "Bước $step: nút trang đầu về trang 1 (không in dữ liệu)")
        assertLocked(step, PageMove.PREVIOUS, PageMove.FIRST)
        settleLog { table.turnPage(PageMove.LAST) }
        assertTrue(table.passes() == pages.last(), "Bước $step: nút trang cuối tới trang cuối (không in dữ liệu)")
        assertLocked(step, PageMove.NEXT, PageMove.LAST)
    }

    private fun assertLocked(step: Int, vararg locked: PageMove) = PageMove.entries.forEach { move ->
        val state = table.pageButton(move)
        if (move in locked) assertTrue(state?.enabled == false && state.dimmed, "Bước $step: nút trang $move mờ khi không chuyển được")
        else assertTrue(state?.enabled == true && !state.dimmed, "Bước $step: nút trang $move bấm được")
    }

    private fun assertPagesOnApi(pages: List<List<Row>>, total: Int?, filters: Map<String, String>, step: Int) {
        val offset = offsetKey(filters.keys, step)
        val names = requireConfig("SF_TCFMON_LOG_FIELDS")
        pages.forEachIndexed { index, rows ->
            val place = "Bước $step: trang ${index + 1}"
            val response = assertOk(api { logPage(filters = filters + (offset to "${index * PAGE_SIZE}"), limit = PAGE_SIZE) }, step, "access-log trang ${index + 1}")
            val entries = read(response, names, step)
            assertEquals(total, ResponseSpec.total(response.json), "$place, tổng số lượt của API")
            assertEquals(rows.size, entries.size, "$place, số lượt")
            assertTrue(tally(rows) == tally(entries, step), "$place, các lượt khớp bảng (không in dữ liệu)")
        }
    }

    private companion object {
        /** API trả tối đa 100 lượt một lần; nhật ký phải xem được quá số này. */
        const val MANY = 100
        const val ASCII = 127
    }
}
