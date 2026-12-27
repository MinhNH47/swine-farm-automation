package com.nextrobotics.swinefarm.tests.fmon

import com.nextrobotics.swinefarm.pages.common.AccessLogPage.Row
import com.nextrobotics.swinefarm.pages.common.PanelPage.PageMove
import com.nextrobotics.swinefarm.pages.fmon.MonitoringLogPage

/**
 * Đọc Access Log qua nhiều trang, vì bảng không có tìm, lọc. [turn] chạy thao tác chuyển trang và chờ bảng tải xong.
 */
internal class MonitoringLogWalk(private val log: MonitoringLogPage, private val turn: (() -> Unit) -> Unit) {

    /**
     * [match] là dòng tìm thấy, bảng đang ở trang có dòng đó. [read] là số dòng đã đọc trước dòng này, hoặc tổng số dòng đã đọc khi không thấy.
     * [complete] là đã đọc đủ và không có lượt mới chen vào, mới được kết luận "không có".
     */
    class Reading(val match: Row?, val read: Int, val complete: Boolean)

    /** Dòng đầu tiên thỏa [matches]; dừng khi gặp dòng đã ra ngoài phạm vi cần tìm theo [passed]. */
    fun find(oldestFirst: Boolean = false, passed: (Row) -> Boolean = { false }, matches: (Row) -> Boolean): Reading {
        val total = log.badge()
        fun steady() = total != null && log.badge() == total
        var read = 0
        for (row in pages(oldestFirst).flatten()) {
            if (matches(row)) return Reading(row, read, complete = true)
            if (passed(row)) return Reading(null, read, steady())
            read++
        }
        return Reading(null, read, steady() && total != null && read >= total)
    }

    /** Các trang từ lượt mới nhất, hoặc từ lượt cũ nhất với dòng cũ đứng trước. Bấm chuyển trang mà bảng không đổi thì dừng. */
    fun pages(oldestFirst: Boolean = false): Sequence<List<Row>> = sequence {
        val first = if (oldestFirst) PageMove.LAST else PageMove.FIRST
        val next = if (oldestFirst) PageMove.PREVIOUS else PageMove.NEXT
        if (log.pageButton(first)?.enabled == true) turn { log.turnPage(first) }
        var shown = log.passes()
        repeat(MAX_PAGES) {
            yield(if (oldestFirst) shown.asReversed() else shown)
            if (log.pageButton(next)?.enabled != true) return@sequence
            turn { log.turnPage(next) }
            val turned = log.passes()
            if (turned == shown) return@sequence
            shown = turned
        }
    }

    private companion object {
        /** Mỗi trang 50 dòng; nhật ký dài hơn thì báo chưa đọc đủ. */
        const val MAX_PAGES = 40
    }
}
