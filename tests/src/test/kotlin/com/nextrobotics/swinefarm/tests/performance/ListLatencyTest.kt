package com.nextrobotics.swinefarm.tests.performance

import com.nextrobotics.swinefarm.api.client.*
import com.nextrobotics.swinefarm.api.spec.ResponseSpec
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.utils.TimeText.VN_ZONE
import com.nextrobotics.swinefarm.pages.events.EventsPage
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

    private fun page(index: Int, target: String, step: Int, action: () -> Unit) {
        val prefix = "TABLE_${index + 1}"
        val rows = config("${prefix}_ROWS", step)
        val ready = config("${prefix}_${target}_READY", step)
        val size = if (target == "LAST") config("${prefix}_LAST_SIZE", step).toIntOrNull()?.takeIf { it in 1..50 }
            ?: blocked(step, "SF_TCPERF_${prefix}_LAST_SIZE cần 1..50") else 50
        val previous = view.texts(rows)
        val start = System.nanoTime()
        action()
        verify(observeWithin(view, start, 5000) {
            view.currentPath() == routes[tables[index]] && view.shown(ready) && view.texts(rows).let { data ->
                data.size == size && previous != data && data.none(String::isBlank)
            }
        }, step, "bảng ${index + 1} $target cần $size dòng trong 5 giây")
        val elapsed = System.nanoTime() - start
        log.info("Bảng {} {} mất {} ms", index + 1, target, elapsed / 1e6)
        maxima[index] = maxOf(maxima[index], elapsed)
    }

    private fun turn(index: Int, target: String, step: Int) {
        val control = config("TABLE_${index + 1}_$target", step)
        page(index, target, step) { view.click(control) }
    }

    @Test
    @Tag("TCPERF_009")
    @Tag("PerformanceCase")
    @Tag("Windows")
    @DisplayName("TCPERF_009 Xác minh bảng danh sách 50 dòng trả kết quả trong tối đa 5 giây khi hệ thống đã có dữ liệu tích lũy 180 ngày.")
    fun TCPERF_009() {
        // Bước 1
        login()
        val events = EventsPage().open()
        verify(events.waitUntil { events.isTableVisible() } && events.chooseAllTime() && events.chooseMostRecent(), 1, "lọc và sắp xếp AI Events")
        assertPageSettled(events, 1)
        if (!events.waitForRows()) blocked(1, "chưa có sự kiện để kiểm 180 ngày")
        val last = config("TABLE_1_LAST", 1)
        val ready = config("TABLE_1_LAST_READY", 1)
        val date = config("LAST_DATE", 1)
        val format = config("DATE_FORMAT", 1)
        view.click(last)
        verify(view.waitUntil { view.shown(ready) && view.shown(date) }, 1, "không tới trang cuối")
        val oldest = runCatching {
            LocalDate.parse(view.texts(date).single(), DateTimeFormatter.ofPattern(format))
        }.getOrNull() ?: blocked(1, "kiểm SF_TCPERF_LAST_DATE và SF_TCPERF_DATE_FORMAT")
        if (ChronoUnit.DAYS.between(oldest, LocalDate.now(VN_ZONE)) < 180) blocked(1, "chưa đủ dữ liệu 180 ngày")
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
        for (target in listOf("FIRST", "SECOND", "LAST")) turn(0, target, 3)
        // Bước 4
        page(0, "SORT", 4) { events.selectFilter("Most recent", "Severity (High to low)") }
        page(0, "FILTER", 4) { actions("FILTER_ACTIONS", 4) }
        // Bước 5
        for (index in 1..5) {
            page(index, "FIRST", 5) {
                view.navigate(routes[tables[index]])
                actions("TABLE_${index + 1}_OPEN", 5)
            }
            turn(index, "SECOND", 5)
            turn(index, "LAST", 5)
        }
        // Bước 6
        log.info("Bước 6 cực đại sáu bảng (ms) {}", maxima.map { it / 1e6 })
        verify(maxima.all { it in 1..5_000_000_000L }, 6, "thiếu kết quả hoặc vượt 5000 ms")
    }
}
