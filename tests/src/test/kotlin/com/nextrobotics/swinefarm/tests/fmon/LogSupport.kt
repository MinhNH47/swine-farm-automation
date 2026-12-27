package com.nextrobotics.swinefarm.tests.fmon

import com.nextrobotics.swinefarm.api.spec.MonitoringSpec.Entry
import com.nextrobotics.swinefarm.pages.common.AccessLogPage.Row
import com.nextrobotics.swinefarm.pages.fmon.MonitoringLogPage
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assertions.fail
import java.time.LocalDate

/** Phần chung của các ca đọc bảng Access Log. */
abstract class LogSupport : MonitoringSupport() {

    /** 100 lượt mới nhất của mọi camera trên API. */
    protected fun newest(step: Int) = read(assertOk(api { logPage() }, step, "access-log"), requireConfig("SF_TCFMON_LOG_FIELDS"), step)

    /** Tham số lấy nhật ký của ngày [day]; nơi gọi phải kiểm mọi lượt trả về đúng ngày. */
    protected fun dayFilter(day: LocalDate, step: Int): Map<String, String> {
        val key = requireConfig("SF_TCFMON_DATE_PARAM")
        if (key in setOf("service", "limit", "cameraId")) blocked(step, "tham số ngày không hợp lệ")
        return mapOf(key to day.toString())
    }

    /** Số lần xuất hiện của từng lượt, để so hai danh sách mà không phụ thuộc thứ tự các lượt cùng giây. */
    protected fun tally(rows: List<Row>): Map<List<Any?>, Int> =
        rows.groupingBy { it.key() + MonitoringLogPage.moment(it) + it.text(MonitoringLogPage.CAMERA) + it.text(MonitoringLogPage.RESULT) }.eachCount()

    protected fun tally(entries: List<Entry>, step: Int): Map<List<Any?>, Int> =
        entries.groupingBy { it.key(step) + momentOf(it.at) + it.camera + it.result }.eachCount()

    /** Không lượt nào lặp. Hai người cùng qua một giây có thể cho hai dòng giống hệt, nên chỉ là lặp khi nhiều hơn số lượt đó trên API. */
    protected fun assertNoRepeats(rows: List<Row>, step: Int) {
        if (rows.distinctBy(Row::cells).size == rows.size) return
        val oldest = rows.mapNotNull(MonitoringLogPage::moment).minOrNull() ?: fail("Bước $step: các dòng có ngày và giờ")
        val stored = tally(entries(step, from = oldest.toLocalDate()), step)
        val repeated = tally(rows).count { (row, times) -> times > (stored[row] ?: 0) }
        assertEquals(0, repeated, "Bước $step: số lượt lặp giữa các trang (không in dữ liệu)")
    }

    protected fun assertNewestFirst(rows: List<Row>, step: Int) {
        val moments = rows.mapNotNull(MonitoringLogPage::moment)
        assertEquals(rows.size, moments.size, "Bước $step: mọi dòng có ngày dd/mm/yyyy và giờ hh:mm:ss")
        assertEquals(moments.sortedDescending(), moments, "Bước $step: lượt mới nhất ở trên")
    }

    /** Bảng giữ nguyên trang đang xem, tính cả lượt mới đến trong lúc mở hộp. */
    protected fun assertTableKept(before: List<Row>, total: Int?, step: Int) {
        val after = table.passes()
        val added = (table.badge() ?: 0) - (total ?: 0)
        assertTrue(isKept(before.map(Row::cells), after.map(Row::cells), added), "Bước $step: bảng giữ nguyên (không in dữ liệu)")
    }

    /**
     * Badge phải bằng tổng số lượt của API; trả về tổng này. Web ghi đúng số lượt trong ngày thì chưa kết luận,
     * vì phạm vi của badge đang chờ chốt (Q134). [boxes] là số 4 box đang hiện.
     */
    protected fun assertBadge(boxes: List<Int>, step: Int): Int {
        val total = logTotal(step)
        val badge = table.badge()
        if (badge != total && badge == boxes.first()) block("Bước $step chờ chốt Q134: badge ghi $badge lượt trong ngày, tổng của API là $total")
        else assertEquals(total, badge, "Bước $step: badge bằng tổng số lượt của API")
        return total
    }
}

/** Trang [after] vẫn là trang [before]: giữ nguyên dòng, hoặc các dòng dời xuống đúng [added] lượt mới. */
internal fun <T> isKept(before: List<T>, after: List<T>, added: Int): Boolean =
    after == before || added in 1..after.size && after.drop(added) == before.take(after.size - added)
