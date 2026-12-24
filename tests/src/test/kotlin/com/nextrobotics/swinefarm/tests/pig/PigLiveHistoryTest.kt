package com.nextrobotics.swinefarm.tests.pig

import com.nextrobotics.swinefarm.pages.pig.PigCountingPage.Companion.BOXES
import com.nextrobotics.swinefarm.pages.common.PigCountingHistoryPage
import com.nextrobotics.swinefarm.tests.support.*
import java.time.format.DateTimeFormatter
import com.nextrobotics.swinefarm.api.spec.PigHistorySpec.vietnam
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

class PigLiveHistoryTest : PigSessionSupport() {
    @Test
    @Tag("TCPIG_022")
    @Tag("HappyCase")
    @DisplayName("TCPIG_022 Cập nhật lịch sử ở tab khác trong năm giây")
    fun TCPIG_022() {
        open()
        secondTab()
        openHistory()
        val monitor = history.onSameTab(::PigCountingHistoryPage)
        val total = monitor.totalRows() ?: fail<Int>("Bước 1: Thiếu tổng")
        val doc = monitor.documentIdentity()
        activate(0)
        val a = start(2, watch = monitor::watchUpdates)
        fun observe(step: Int, stop: String, diff: String, status: String) {
            val expected = listOf(requireNotNull(a.id), stop, diff, status, (total + 1).toString(), "1")
            assertTrue(monitor.waitUntil(5_000) { monitor.observedWithinFiveSeconds(expected) },
                "Bước $step: Thiếu cập nhật đúng trong 5 giây")
            assertEquals(doc, monitor.documentIdentity(), "Bước $step: Không tải lại History")
            val rows = monitor.records()
            if (rows.size != total + 1 && monitor.hasNext()) blocked(step, "Cần đọc trang tiếp")
            assertEquals(total + 1, monitor.totalRows(), "Bước $step: Tổng sau cập nhật")
            assertEquals(total + 1, rows.size, "Bước $step: Tổng dòng")
            assertTrue(rows.first().let { listOf(it[0], it[5], it[8], it[9]) } == expected.take(4), "Bước $step: Dòng đầu sau cập nhật")
            assertEquals(1, rows.count { it.first() == a.id }, "Bước $step: Phiên không trùng")
        }
        observe(3, "–", "—", "—")
        val saved = save(a, 4, watch = monitor::watchUpdates)
        val stop = requireNotNull(saved.session.stop).atZoneSameInstant(vietnam)
            .format(DateTimeFormatter.ofPattern("dd/MM/uuuu\nHH:mm:ss"))
        observe(4, stop, if (saved.diff > 0) "+${saved.diff}" else saved.diff.toString(), saved.status)
    }

    @Test
    @Tag("TCPIG_024")
    @Tag("HappyCase")
    @Tag("Android")
    @Tag("partial")
    @DisplayName("TCPIG_024 Đếm và tải video trên Android dọc và ngang")
    fun TCPIG_024() = mobile()

    @Test
    @Tag("TCPIG_025")
    @Tag("HappyCase")
    @Tag("iOS")
    @Tag("partial")
    @DisplayName("TCPIG_025 Đếm và tải video trên iOS dọc và ngang")
    fun TCPIG_025() = mobile()

    private fun mobile() {
        open(mobile = true)
        assertFalse(navBar.mobileSidebarVisible() || ui.hasHorizontalScroll(), "Bước 1: Sidebar hoặc tràn trang")
        boxes(1)
        assertTrue(BOXES.zipWithNext().any { (a,b) -> below(ui.position(b), ui.position(a)) }, "Bước 1: Box xếp lại")
        val a = start(2)
        cancel(a, 3)
        assertEquals(0, ui.count(), "Bước 3: Đếm về 0")
        prepare()
        val saved = save(start(4, prepared = true), 5)
        openHistory()
        assertTrue(history.tableInViewport() && history.scrollTable() && !ui.hasHorizontalScroll(), "Bước 6: Chỉ cuộn bảng")
        val index = history.records().indexOfFirst { it.first() == saved.id }
        assertTrue(index >= 0, "Bước 7: Phiên đã lưu")
        evidence(index, saved, 7)
        ui.setViewport(844, 390)
        assertTrue(ui.waitUntil { !ui.hasHorizontalScroll() && history.tableInViewport() && history.columns() == COLUMNS &&
            history.records().any { it.first() == saved.id } }, "Bước 9: Xoay ngang")
        blocked(9, "Cần kiểm vuốt và xoay thiết bị thật")
    }
}
