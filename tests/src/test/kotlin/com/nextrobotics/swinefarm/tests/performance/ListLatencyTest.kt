package com.nextrobotics.swinefarm.tests.performance

import com.nextrobotics.swinefarm.api.client.*
import com.nextrobotics.swinefarm.api.spec.ResponseSpec
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.utils.TimeText.VN_ZONE
import com.nextrobotics.swinefarm.pages.events.EventsPage
import com.nextrobotics.swinefarm.pages.common.PigCountingHistoryPage
import com.nextrobotics.swinefarm.pages.common.PpeResultsPage
import com.nextrobotics.swinefarm.pages.face.FaceAccessPage
import com.nextrobotics.swinefarm.pages.face.FaceLogPage
import com.nextrobotics.swinefarm.pages.fmon.MonitoringPage
import com.nextrobotics.swinefarm.pages.fmon.MonitoringLogPage
import com.nextrobotics.swinefarm.pages.vehicle.VehicleAccessPage
import com.nextrobotics.swinefarm.pages.vehicle.VehicleLogPage
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

@Tag("TCPERF")
class ListLatencyTest : PerformanceSupport() {
    private val maxima = LongArray(6)
    private val tables = listOf(1, 7, 8, 9, 11, 10)

    private fun request(index: Int, call: () -> ApiResult) {
        repeat(5) { round ->
            val start = System.nanoTime()
            val response = call()
            val ns = System.nanoTime() - start
            log.info("Bước 2 request {} lần {} mất {} ms", index + 1, round + 1, ns / 1e6)
            verify(response.status == 200 && ns <= 5_000_000_000L &&
                ResponseSpec.items(response.json).size == 50, 2, "request ${index + 1} cần 200, 50 dòng trong 5 giây")
        }
    }

    private val events = EventsPage()
    private val history = PigCountingHistoryPage()
    private val ppe = PpeResultsPage()
    private val logs = listOf(FaceLogPage(), MonitoringLogPage(), VehicleLogPage(), ppe)
    private val openTabs = listOf<() -> Unit>(
        { FaceAccessPage().openTab(FaceAccessPage.Tab.LOG) },
        { MonitoringPage().openLog() },
        { VehicleAccessPage().openTab(VehicleAccessPage.Tab.LOG) },
        { ppe.openLog() },
        { history.openHistory() }
    )

    private fun rows(index: Int): List<String> = when (index) {
        0 -> events.rows().map { it.id }
        5 -> history.rows().map { it.id }
        else -> logs[index - 1].rows().map { row -> row.cells.values.flatten().joinToString("").trim() }
    }

    private fun lastEventsPage(): Boolean = events.count()?.let {
        it.to == it.total && it.to > 0 && events.hasButton(LAST) && events.paging(LAST).disabled
    } == true

    private fun page(index: Int, target: String, step: Int, ready: () -> Boolean, action: () -> Unit) {
        val sizes = if (target == LAST) 1..50 else 50..50
        val previous = if (index > 0 && target == FIRST) emptyList() else rows(index)
        val start = System.nanoTime()
        action()
        verify(observeWithin(view, start, 5000) {
            view.currentPath() == routes[tables[index]] && ready() && rows(index).let { data ->
                data.size in sizes && previous != data && data.none(String::isBlank)
            }
        }, step, "bảng ${index + 1} $target cần $sizes dòng trong 5 giây")
        val elapsed = System.nanoTime() - start
        log.info("Bảng {} {} mất {} ms", index + 1, target, elapsed / 1e6)
        maxima[index] = maxOf(maxima[index], elapsed)
    }

    private companion object {
        const val FIRST = "First page"
        const val LAST = "Last page"
        const val SORT = "Severity (High to low)"
        const val CAMERAS = "All Cameras"
    }

    @Test
    @Tag("TCPERF_009")
    @Tag("PerformanceCase")
    @Tag("Windows")
    @DisplayName("TCPERF_009 Xác minh bảng danh sách 50 dòng trả kết quả trong tối đa 5 giây khi hệ thống đã có dữ liệu tích lũy 180 ngày.")
    fun TCPERF_009() {
        // Bước 1
        login()
        events.open()
        verify(events.waitUntil { events.isTableVisible() } && events.chooseAllTime() && events.chooseMostRecent(), 1, "lọc và sắp xếp AI Events")
        assertPageSettled(events, 1)
        if (!events.waitForRows()) blocked(1, "chưa có sự kiện để kiểm 180 ngày")
        if (events.count()?.total?.let { it <= 50 } == true) blocked(1, "không đủ dữ liệu phân trang")
        events.clickPage(LAST)
        verify(view.waitUntil { lastEventsPage() && events.rows().isNotEmpty() }, 1, "không tới trang cuối")
        assertPageSettled(events, 1)
        val timeColumn = events.columns().indexOfFirst { it.equals("Time", true) }
        val date = events.rows().lastOrNull()?.values?.getOrNull(timeColumn)?.lines()
            ?.map(String::trim)?.firstOrNull { it.matches(Regex("""\d{1,2}/\d{1,2}/\d{4}""")) }
            ?: blocked(1, "không đọc được ngày cuối bảng")
        val oldest = runCatching { LocalDate.parse(date, DateTimeFormatter.ofPattern("d/M/uuuu")) }.getOrNull()
            ?: blocked(1, "ngày cuối bảng sai định dạng")
        val days = ChronoUnit.DAYS.between(oldest, LocalDate.now(VN_ZONE))
        log.info("Bước 1 sự kiện cũ nhất cách ngày chạy {} ngày", days)
        // Tính cả ngày chạy và ngày đầu tiên có dữ liệu.
        if (days < 179) blocked(1, "chưa đủ khoảng 180 ngày dữ liệu")
        // Bước 2
        val token = tokenOf()
        EventApiClient(token).use { request(0) { it.list(50) } }
        FaceApiClient(token).use { request(1) { it.accessLog(50) } }
        PerformanceApiClient(token).use { api ->
            request(2, api::monitoring)
            VehicleApiClient(token).use { request(3) { it.log(50) } }
            request(4, api::ppe)
            request(5) { api.sessions(50) }
        }
        // Bước 3
        page(0, FIRST, 3, { events.count()?.from == 1 }) { events.clickPage(FIRST) }
        page(0, "2", 3, { events.count()?.from == 51 }) { events.clickPage("2") }
        page(0, LAST, 3, ::lastEventsPage) { events.clickPage(LAST) }
        // Bước 4
        page(0, SORT, 4, { events.hasSelectedFilter(SORT) }) { events.selectFilter("Most recent", SORT) }
        if (events.advancedFilterCount() == 0) events.toggleFilters("Filter")
        val camera = config("FILTER_LABEL", 4)
        page(0, CAMERAS, 4, { events.hasSelectedFilter(camera) }) { events.selectFilter(CAMERAS, camera) }
        // Bước 5
        for (index in 1..5) {
            val logPage = logs.getOrNull(index - 1)
            val last = config("TABLE_${index + 1}_LAST", 5)
            val next = if (index == 5) config("HISTORY_NEXT", 5) else null
            page(index, FIRST, 5, { logPage?.nextPageEnabled() ?: history.hasNext() }) {
                view.navigate(routes[tables[index]])
                openTabs[index - 1]()
            }
            page(index, "2", 5, { true }) {
                if (logPage != null) verify(logPage.openNextPage(), 5, "không sang được trang 2")
                else view.turn(requireNotNull(next))
            }
            page(index, LAST, 5, { view.atEnd(last) && !(logPage?.nextPageEnabled() ?: history.hasNext()) }) {
                view.turn(last)
            }
        }
        // Bước 6
        log.info("Bước 6 cực đại sáu bảng (ms) {}", maxima.map { it / 1e6 })
        verify(maxima.all { it in 1..5_000_000_000L }, 6, "thiếu kết quả hoặc vượt 5000 ms")
    }
}
