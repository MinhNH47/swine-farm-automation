package com.nextrobotics.swinefarm.tests.pig

import com.nextrobotics.swinefarm.api.spec.PigHistorySpec.Entry
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage.Companion.BOXES
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage.Companion.PATH
import com.nextrobotics.swinefarm.tests.support.*
import java.util.concurrent.TimeUnit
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
        openNewTab()
        ui.navigate(PATH)
        ready()
        openHistory()
        val total = history.totalRows() ?: fail<Int>("Bước 1: Thiếu tổng")
        val doc = history.documentIdentity()
        switchToTab(0)
        val a = start(2)
        switchToTab(1)
        observe(a.started, doc, total, a, null, 3)
        switchToTab(0)
        val saved = save(a, 4)
        switchToTab(1)
        observe(a.saving, doc, total, a, saved, 4)
    }

    private fun observe(from: Long, doc: Double, total: Int, a: Attempt, saved: Entry?, step: Int) {
        val deadline = from + TimeUnit.SECONDS.toNanos(5)
        val remaining = TimeUnit.NANOSECONDS.toMillis(deadline - System.nanoTime())
        if (remaining <= 0) blocked(step, "Hết thời gian khi kiểm API, chưa đo được giao diện")
        assertTrue(history.waitUntil(remaining) {
            val rows = history.records()
            val row = rows.firstOrNull()
            row != null && row.first() == a.id && rows.count { it.first() == a.id } == 1 &&
                history.totalRows() == total + 1 && history.documentIdentity() == doc &&
                (if (saved == null) row[5] == "–" else row[5] != "–" && row[8].toIntOrNull() == saved.diff &&
                    row[9] == saved.status) && System.nanoTime() <= deadline
        }, "Bước $step: Dòng, tổng hoặc document thay đổi sai trong 5 giây")
        if (history.records().size != total + 1) blocked(step, "Chưa kiểm dòng trùng ngoài trang hiện tại")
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
        assertTrue(history.scrollTable() && !ui.hasHorizontalScroll(), "Bước 6: Chỉ cuộn bảng")
        val index = history.records().indexOfFirst { it.first() == saved.id }
        assertTrue(index >= 0, "Bước 7: Phiên đã lưu")
        evidence(index, saved, 7)
        ui.setViewport(844, 390)
        assertTrue(ui.waitUntil { !ui.hasHorizontalScroll() && history.columns() == COLUMNS }, "Bước 9: Xoay ngang")
        blocked(9, "Cần kiểm vuốt và xoay thiết bị thật")
    }
}
