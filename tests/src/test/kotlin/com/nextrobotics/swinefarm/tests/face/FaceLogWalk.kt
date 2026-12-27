package com.nextrobotics.swinefarm.tests.face

import com.nextrobotics.swinefarm.pages.common.AccessLogPage.Row
import com.nextrobotics.swinefarm.pages.common.PanelPage.PageMove
import com.nextrobotics.swinefarm.pages.face.FaceLogPage

/**
 * Đọc Access Log từ lượt mới nhất, tự sang trang khi cần. Bảng không có tìm, lọc nên dòng cần tìm có thể ở trang bất kỳ.
 * [turn] chạy thao tác chuyển trang và chờ bảng tải xong.
 */
internal class FaceLogWalk(private val log: FaceLogPage, private val turn: (() -> Unit) -> Unit) {

    /**
     * [match] là dòng tìm thấy, bảng đang ở trang có dòng đó. [before] là số dòng đã đọc trước dòng này, hoặc tổng số dòng đã đọc
     * khi không thấy. [complete] là đã đọc đủ để kết luận "không có".
     */
    class Reading(val match: Row?, val before: Int, val total: Int?, passed: Boolean) {
        val complete: Boolean = match != null || passed || total != null && before >= total
    }

    /** Dòng đầu tiên thỏa [matches]; dừng khi gặp dòng đã qua phạm vi cần tìm theo [passed]. */
    fun find(passed: (Row) -> Boolean = { false }, matches: (Row) -> Boolean): Reading {
        var before = 0
        for (row in rows()) {
            if (matches(row)) return Reading(row, before, total(), passed = false)
            if (passed(row)) return Reading(null, before, total(), passed = true)
            before++
        }
        return Reading(null, before, total(), passed = false)
    }

    /** Các dòng từ trang đầu; chỉ sang trang sau khi còn cần đọc tiếp. Bấm sang trang mà bảng không đổi thì dừng. */
    fun rows(): Sequence<Row> = sequence {
        if (log.pageButton(PageMove.FIRST)?.enabled == true) turn { log.turnPage(PageMove.FIRST) }
        var shown = log.rows()
        while (true) {
            yieldAll(shown)
            if (log.pageButton(PageMove.NEXT)?.enabled != true) break
            turn { log.turnPage(PageMove.NEXT) }
            val next = log.rows()
            if (next == shown) break
            shown = next
        }
    }

    private fun total(): Int? = log.count()?.total
}
