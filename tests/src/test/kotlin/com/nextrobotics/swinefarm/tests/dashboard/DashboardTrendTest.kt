package com.nextrobotics.swinefarm.tests.dashboard

import com.nextrobotics.swinefarm.api.client.DashboardApiClient.Range
import com.nextrobotics.swinefarm.api.spec.DashboardSpec
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.data.factory.TestDataFactory
import com.nextrobotics.swinefarm.pages.events.EventsPage
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import com.nextrobotics.swinefarm.pages.common.DashboardPage
import com.nextrobotics.swinefarm.core.config.Role
import java.time.LocalDate
import java.time.LocalTime

@Tag("TCDASH")
class DashboardTrendTest : DashboardTestSupport() {
    @Test
    @Tag("TCDASH_013")
    @Tag("HappyCase")
    @DisplayName("TCDASH_013 Giữ khoảng thời gian khi tải lại và đăng nhập lại")
    fun TCDASH_013() {
        val end = duringDay(1)
        openDashboard()
        val months = monthLabels(end)
        restoreWeekAfter {
            choose(1, DashboardPage.MONTHS, months)
            val started = System.nanoTime()
            dashboard.reload()
            expectPeriod(2, DashboardPage.MONTHS, months)
            assertTrue(System.nanoTime() - started <= 10_000_000_000L, "Bước 2: Quá 10 giây")
            signInAgain(3)
            expectPeriod(5, DashboardPage.MONTHS, months)
            choose(6, DashboardPage.WEEK, dayLabels(end))
        }
        signInAgain(7)
        expectPeriod(9, DashboardPage.WEEK, dayLabels(end))
    }

    private fun signInAgain(step: Int) {
        navBar.logout()
        assertTrue(loginPage.waitForForm() && loginPage.currentPath() == com.nextrobotics.swinefarm.pages.common.LoginPage.PATH,
            "Bước $step: Chưa trở về trang đăng nhập")
        val started = System.nanoTime()
        assertTrue(loginPage.loginAndWait(credentialsOf(Role.SYSTEM_ADMIN), 10_000) &&
            dashboard.currentPath() == DashboardPage.PATH && System.nanoTime() - started <= 10_000_000_000L,
            "Bước ${step + 1}: Không về Dashboard trong 10 giây")
    }

    private fun choose(step: Int, range: String, labels: List<String>) {
        clearNetwork()
        dashboard.selectPeriod(range)
        expectPeriod(step, range, labels)
        expectRange(step, when (range) {
            DashboardPage.WEEK -> Range.WEEK
            DashboardPage.MONTHS -> Range.SIX_MONTHS
            else -> Range.MONTH
        })
        assertNoReload(step)
    }

    private fun expectPeriod(step: Int, range: String, labels: List<String>) {
        assertTrue(dashboard.waitUntil(10_000) {
            dashboard.selectedPeriod() == range && dashboard.chartDates() == labels
        }, "Bước $step: Bộ lọc và nhãn trục chưa khớp $range")
    }

    @Test
    @Tag("TCDASH_014")
    @Tag("HappyCase")
    @Tag("partial")
    @DisplayName("TCDASH_014 Đổi khoảng và kiểm trục của sáu biểu đồ")
    fun TCDASH_014() {
        val end = duringDay(1)
        openDashboard()
        val labels = allLabels(false)
        fun snapshot(step: Int): List<String> {
            assertTrue(dashboard.waitUntil { dashboard.cardValues(labels).all { !it.isNullOrBlank() } },
                "Bước $step: Chưa có đủ 8 ô")
            return dashboard.cardValues(labels).map { present(it, "Bước $step: Thiếu giá trị ô") }
        }
        val initial = snapshot(1)
        val live = liveCount(1)
        expectPeriod(1, DashboardPage.WEEK, dayLabels(end))
        val options = dashboard.periodOptions()
        assertTrue(options.distinct().size == 5 && DashboardPage.MONTHS in options && DashboardPage.WEEK in options,
            "Bước 2: Bộ lọc phải có đủ năm lựa chọn")
        fun charts(step: Int, labels: List<String>) {
            DashboardPage.Panel.entries.filterNot { it == DashboardPage.Panel.LIVE }.forEach { item ->
                assertTrue(dashboard.waitUntil { dashboard.chartDates(item) == labels }, "Bước $step: Sai trục ${item.en}")
            }
        }
        charts(3, dayLabels(end))
        restoreWeekAfter {
            choose(5, DashboardPage.MONTHS, monthLabels(end))
            charts(6, monthLabels(end))
            val monthly = snapshot(7)
            for (index in listOf(0, 1, 4, 6, 7)) {
                assertEquals(initial[index], monthly[index], "Bước 7: ${labels[index]} đổi theo bộ lọc")
            }
            assertEquals(live, liveCount(7), "Bước 7: Số Live đổi")
            for (index in listOf(2, 5)) {
                assertTrue(monthly[index].replace(",", "").toInt() >= initial[index].replace(",", "").toInt(),
                    "Bước 7: ${labels[index]} giảm")
            }
            val weekPigs = pair(initial[3], 1)
            val monthPigs = pair(monthly[3], 7)
            assertTrue(monthPigs.first >= weekPigs.first && monthPigs.second >= weekPigs.second, "Bước 7: Số heo giảm")
            val note = fixture(7, "SF_DASH_CRITICAL_6M_EN", "Dev xác nhận dòng phụ 6 tháng")
            assertTrue(dashboard.metricHasNote(labels[2], note), "Bước 7: Sai dòng phụ Critical")

            val thirty = fixture(8, "SF_DASH_30_DAYS_EN", "Cần nhãn 30 ngày EN")
            val dates = (29L downTo 0L).map { end.minusDays(it).format(DAY_LABEL) }
            choose(8, thirty, dates)
            clearNetwork()
            val reloaded = System.nanoTime()
            dashboard.reload()
            expectPeriod(9, thirty, dates)
            expectRange(9, Range.MONTH)
            assertTrue(System.nanoTime() - reloaded <= 10_000_000_000L, "Bước 9: F5 quá 10 giây")
            choose(11, DashboardPage.WEEK, dayLabels(end))
        }
        charts(11, dayLabels(end))
        assertEquals(initial, snapshot(11), "Bước 11: Số liệu chưa trở lại")
        blocked(10, "Chờ tên trường và nút áp dụng khoảng tùy chỉnh để kiểm 422")
    }

    @Test
    @Tag("TCDASH_015")
    @Tag("HappyCase")
    @Tag("partial")
    @DisplayName("TCDASH_015 Sáu cột chồng theo tháng và tooltip các mức")
    fun TCDASH_015() {
        val months = monthLabels(duringDay(1))
        openDashboard()
        restoreWeekAfter {
            choose(1, DashboardPage.MONTHS, months)
            assertTrue(dashboard.hasStackedTrend(), "Bước 2: Biểu đồ không phải cột chồng")
            val points = months.mapIndexed { index, label ->
                val value = present(dashboard.trendPoint(index), "Bước 3: Thiếu tooltip $label")
                assertEquals(label, value.date, "Bước 3: Sai tháng")
                assertEquals(setOf(CRITICAL, HIGH, MEDIUM), value.severity.keys, "Bước 3: Sai mức")
                assertEquals(value.total, value.severity.values.sum(), "Bước 3: Tổng theo mức")
                assertEquals(value.total, value.breakdown.values.sum(), "Bước 3: Tổng theo loại")
                assertTrue(value.total >= 0, "Bước 5: Tổng âm")
                value
            }
            if (points.none { it.total == 0 }) blocked(4, "Cần một tháng trống")
            response(6, range = Range.SIX_MONTHS)
            blocked(6, "Chờ schema API tổng từng mức theo tháng")
        }
    }


    @Test
    @Tag("TCDASH_016")
    @Tag("EdgeCase")
    @DisplayName("TCDASH_016 Tooltip phân loại severity và Event Type")
    fun TCDASH_016() {
        mqtt(2, isolated = true)
        val type = fixture(2, "SF_DASH_SECOND_EVENT_TYPE", "Dev cấp eventType khác PPE được broker nhận")
        assertTrue(!type.equals(TestDataFactory.DEFAULT_EVENT_TYPE, true), "Bước 2: Loại event thứ hai phải khác PPE")
        val day = duringDay(1)
        openDashboard()
        val original = point(6, 1)
        val ppe = TestDataFactory.DEFAULT_EVENT_TYPE
        val medium = event("trend Medium", MEDIUM)
        val high = event("trend High", HIGH)
        val critical = event("trend Critical", type = type)
        publish(2, event("trend Low", LOW))
        dashboard.reload()
        assertEquals(original, point(6, 3), "Bước 3: Low không được tính")
        publish(4, medium, high, critical)
        dashboard.reload()
        var after = point(6, 5)
        assertEquals(original.total + 3, after.total, "Bước 5: Tổng tăng 3")
        assertTrue(dashboard.waitUntil(2_000) { dashboard.trendAtCount(6, original.total + 3) },
            "Bước 5: Điểm phải khớp tổng mới trên trục tung")
        assertEquals(original.count(ppe) + 2, after.count(ppe), "Bước 5: PPE tăng 2")
        assertEquals(original.count(type) + 1, after.count(type), "Bước 5: Loại thứ hai tăng 1")
        status(6, medium, EventsPage.FALSE_POSITIVE)
        backToDashboard(7)
        dashboard.reload()
        after = point(6, 7)
        assertEquals(original.total + 2 to original.count(ppe) + 1, after.total to after.count(ppe), "Bước 7: Bỏ False Positive")
        status(8, high, EventsPage.RESOLVED)
        backToDashboard(8)
        dashboard.reload()
        assertEquals(after, point(6, 8), "Bước 8: Vẫn tính event Resolved")
        val api = series(response(9), 9, day).last()
        assertEquals(after.total, api.total, "Bước 9: Tổng API")
        assertEquals(after.breakdown.mapKeys { it.key.lowercase() }, api.breakdown.mapKeys { it.key.lowercase() }, "Bước 9: Breakdown API")
    }

    @Test
    @Tag("TCDASH_017")
    @Tag("EdgeCase")
    @DisplayName("TCDASH_017 Biểu đồ cột chồng xếp đúng ngày ở các mốc UTC và UTC+7")
    fun TCDASH_017() {
        mqtt(2, isolated = true)
        val day = duringDay(1)
        openDashboard()
        val baseline = (0..6).map { point(it, 1).total }
        val p1 = event("ngay P1", MEDIUM, stamp(day.minusDays(1), LocalTime.of(23, 59, 30)))
        val p2 = event("ngay P2", MEDIUM, stamp(day, LocalTime.of(0, 0, 30)))
        val p3 = event("ngay P3", MEDIUM, "${day.minusDays(1)}T17:00:30Z")
        val p4 = event("ngay P4", MEDIUM, stamp(day.minusDays(6), LocalTime.of(0, 0, 30)))
        val p5 = event("ngay P5", MEDIUM, stamp(day.minusDays(7), LocalTime.of(23, 59, 30)))
        publish(2, p1, p2, p3, p4, p5)
        dashboard.reload()
        assertEquals(baseline[5] + 1, point(5, 3).total, "Bước 3: Điểm hôm qua")
        assertEquals(baseline[6] + 2, point(6, 4).total, "Bước 4: Điểm hôm nay")
        assertEquals(baseline[0] + 1, point(0, 5).total, "Bước 5: Điểm ngày cũ nhất")
        assertLabels(6, day)
        for (index in 1..4) {
            assertEquals(baseline[index], point(index, 6).total, "Bước 6: Điểm ngoài các ngày bị tác động")
        }
        val expected = baseline.toMutableList().apply { this[0] += 1; this[5] += 1; this[6] += 2 }
        assertEquals(expected, series(response(7), 7, day).map { it.total }, "Bước 7: Cửa sổ và tổng theo API")
    }

    @Test
    @Tag("TCDASH_018")
    @Tag("EdgeCase")
    @DisplayName("TCDASH_018 Tự dịch cửa sổ 7 ngày qua 00:00")
    fun TCDASH_018() {
        val start = now()
        if (start.toLocalTime() !in LocalTime.of(23, 55)..LocalTime.of(23, 58, 59)) {
            blocked(1, "Xếp lượt riêng 23:55–00:05 giờ Việt Nam theo giờ server")
        }
        mqtt(2, isolated = true)
        val end = start.toLocalDate()
        val next = end.plusDays(1)
        openDashboard()
        assertLabels(1, end)
        val before = critical(1)
        val oldestRemaining = point(1, 1).total
        clearNetwork()
        verifyCritical(3, before + 1, publishTimed(2, event("qua dem cu", timestamp = stamp(end.minusDays(6), LocalTime.of(10, 0)))))
        val observeAt = next.atTime(0, 1).atZone(VN).toOffsetDateTime()
        val untilObservation = java.time.Duration.between(now(), observeAt).toMillis().coerceAtLeast(1)
        assertTrue(dashboard.waitUntil(untilObservation + 2_000) { !now().isBefore(observeAt) }, "Bước 4: Chưa quan sát sau 00:01")
        assertNoReload(4)
        assertTrue(dashboard.waitForPath("/"), "Bước 4: Dashboard vẫn đăng nhập")
        assertLabels(5, next)
        assertEquals(oldestRemaining to 0, point(0, 6).total to point(6, 6).total, "Bước 6: Ngày giữ lại và ngày mới")
        val current = critical(7)
        assertTrue(current < before + 1, "Bước 7: Box phải bỏ số ngày rời cửa sổ")
        verifyCritical(9, current + 1, publishTimed(8, event("qua dem moi")))
        val api = response(10)
        assertEquals(current + 1, totals(api, 10).critical, "Bước 10: criticalEvents7d")
        series(api, 10, next)
        assertNoReload(10)
        dashboard.reload()
        assertTrue(dashboard.waitUntil(10_000) {
            dashboard.selectedPeriod() == DashboardPage.WEEK && dashboard.chartDates() == dayLabels(next) && critical() == current + 1
        }, "Bước 11: F5 giữ đúng nhãn và số")
    }

    @Test
    @Tag("TCDASH_032")
    @Tag("PerformanceCase")
    @DisplayName("TCDASH_032 Dashboard tự cập nhật event trong 5 giây")
    fun TCDASH_032() {
        mqtt(2, isolated = true)
        val day = duringDay(1)
        openDashboard()
        val m = critical(1)
        val n = liveCount(1)
        val t = point(6, 1).total
        val mediumBefore = present(dashboard.trendPoint(6)?.severity?.get(MEDIUM), "Bước 1: Thiếu số Medium")
        clearNetwork()
        val seedTime = now().minusSeconds(2)
        val first = event("realtime 1", timestamp = TestDataFactory.vnIso(seedTime))
        verifyCritical(3, m + 1, publishTimed(2, first))
        assertNoReload(3)
        val second = event("realtime 2", HIGH, TestDataFactory.vnIso(seedTime.plusSeconds(1)))
        assertTrue(observedWithin(publishTimed(4, second)) {
            dashboard.liveCount() == n + 2 && dashboard.liveRows().take(2).let { rows ->
                rows.size == 2 && second.detectedObject in rows[0] && first.detectedObject in rows[1]
            }
        }, "Bước 5: Hai dòng Live mới và số đếm")
        val third = event("realtime 3", MEDIUM)
        assertTrue(observedWithin(publishTimed(6, third)) {
            readPoint(6)?.total == t + 3 && dashboard.trendAtCount(6, t + 3)
        }, "Bước 7: Trend chưa tăng cả tọa độ và tổng trong 5 giây")
        assertEquals(m + 2, critical(7), "Bước 7: Medium không tăng box")
        assertTrue(dashboard.liveRow(third.detectedObject) == null, "Bước 7: Medium không nằm trong Live")
        assertNoReload(7)
        assertEquals(mediumBefore + 1, dashboard.trendPoint(6)?.severity?.get(MEDIUM), "Bước 7: Số Medium")
        val originalTab = dashboard.onSameTab(::DashboardPage)
        val origin = dashboard.documentStart()
        openNewTab()
        switchToTab(1)
        try {
            if (!originalTab.waitUntil(2_000) { originalTab.tabHidden() }) blocked(8, "Trình duyệt không đưa tab Dashboard về nền")
            assertTrue(startedRequests().count { it.type == "eventsource" } <= 1, "Bước 8: Nhiều kết nối SSE")
            val mark = startedRequests().size
            val hiddenAt = System.nanoTime()
            publish(9, event("realtime 4"))
            assertTrue(originalTab.waitUntil(62_000) {
                System.nanoTime() - hiddenAt >= 60_000_000_000L || !originalTab.tabHidden()
            } && originalTab.tabHidden(), "Bước 10: Dashboard phải ẩn đủ 60 giây")
            assertTrue(startedRequests().drop(mark).none { it.path.startsWith("/api/") },
                "Bước 10: Gọi API khi tab ẩn")
        } finally {
            switchToTab(0)
        }
        verifyCritical(10, m + 3)
        assertEquals(origin, dashboard.documentStart(), "Bước 10: Dashboard tự tải lại")
        assertEquals(t + 4, point(6, 11).total, "Bước 11: Tổng ngày trên UI")
        val api = response(11)
        assertEquals(m + 3, totals(api, 11).critical, "Bước 11: Box API")
        assertEquals(n + 3, live(api, 11).size, "Bước 11: Live API")
        assertEquals(t + 4, series(api, 11, day).last().total, "Bước 11: Tổng ngày API")
    }

    private fun assertLabels(step: Int, end: LocalDate) {
        assertTrue(dashboard.waitUntil { dashboard.chartDates().size == 7 }, "Bước $step: Trục chưa có bảy ngày")
        assertEquals(dayLabels(end), dashboard.chartDates(), "Bước $step: Trục dd/mm liên tiếp theo giờ Việt Nam")
    }

    private fun series(result: ApiResult, step: Int, end: LocalDate): List<DashboardSpec.Trend> {
        val series = trend(result, step)
        val actual = series.map { point ->
            runCatching { LocalDate.parse(point.date).format(DAY_LABEL) }.getOrDefault(point.date)
        }
        assertEquals(dayLabels(end), actual, "Bước $step: Ngày của eventTrend7d")
        return series
    }

    private fun point(index: Int, step: Int): Point =
        present(readPoint(index), "Bước $step: Tooltip thiếu ngày, tổng hoặc dữ liệu theo loại")

    private fun readPoint(index: Int): Point? {
        val tooltip = dashboard.trendPoint(index) ?: return null
        val date = DAY.find(tooltip.date)?.value ?: return null
        return Point(date, tooltip.total, tooltip.breakdown)
    }

    private data class Point(val date: String, val total: Int, val breakdown: Map<String, Int>) {
        fun count(type: String): Int = breakdown.entries.singleOrNull { it.key.equals(type, true) }?.value ?: 0
    }

    companion object {
        private val DAY = Regex("""\b\d{2}/\d{2}\b""")
    }
}
