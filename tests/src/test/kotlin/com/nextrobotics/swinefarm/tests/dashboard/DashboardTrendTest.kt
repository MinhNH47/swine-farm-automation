package com.nextrobotics.swinefarm.tests.dashboard

import com.nextrobotics.swinefarm.api.spec.DashboardSpec
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.data.factory.TestDataFactory
import com.nextrobotics.swinefarm.pages.events.EventsPage
import com.nextrobotics.swinefarm.tests.support.near
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.time.LocalTime

@Tag("TCDASH")
class DashboardTrendTest : DashboardTestSupport() {
    @Test
    @Tag("TCDASH_013")
    @Tag("HappyCase")
    @DisplayName("TCDASH_013 Line chart có một đường và đủ bảy ngày")
    fun TCDASH_013() {
        val end = duringDay(1)
        openDashboard()
        assertLabels(1, end)
        assertEquals(1, dashboard.trendLineCount(), "Bước 2: Chỉ có đường tổng")
        val expected = series(response(6), 6, end)
        if (expected.none { it.total == 0 } || expected.none { it.total > 0 }) {
            blocked(3, "Cần 1 ngày có event Critical/High/Warning và 1 ngày rỗng")
        }
        val totals = (0..6).map { point(it, 5) }
        totals.forEachIndexed { index, tool ->
            assertEquals(dayLabels(end)[index], tool.date, "Bước 3–5: Ngày của điểm")
            assertEquals(tool.total, tool.breakdown.values.sum(), "Bước 3–5: Tổng của tooltip")
        }
        val zeroY = present(dashboard.trendZeroY(), "Bước 4: Thiếu mức 0 trên trục tung")
        val emptyDays = expected.indices.filter { expected[it].total == 0 }
        assertTrue(dashboard.trendContinuous() && emptyDays.all { near(dashboard.trendPointY(it), zeroY, 2.0) },
            "Bước 4: Đường SVG liên tục và đi qua mức 0 ở ngày rỗng")
        assertEquals(expected.map { it.total }, totals.map { it.total }, "Bước 6: Tổng mỗi ngày theo API")
    }

    @Test
    @Tag("TCDASH_014")
    @Tag("EdgeCase")
    @DisplayName("TCDASH_014 Tooltip phân loại severity và Event Type")
    fun TCDASH_014() {
        mqtt(2, isolated = true)
        val type = fixture(2, "SF_DASH_SECOND_EVENT_TYPE", "Dev cấp eventType khác PPE được broker nhận")
        assertTrue(!type.equals(TestDataFactory.DEFAULT_EVENT_TYPE, true), "Bước 2: Loại event thứ hai phải khác PPE")
        val day = duringDay(1)
        openDashboard()
        val original = point(6, 1)
        val originalY = present(dashboard.trendPointY(6), "Bước 1: Thiếu vị trí điểm")
        val ppe = TestDataFactory.DEFAULT_EVENT_TYPE
        val warning = event("trend Warning", WARNING)
        val high = event("trend High", HIGH)
        val critical = event("trend Critical", type = type)
        publish(2, event("trend Info", INFO))
        dashboard.reload()
        assertEquals(original, point(6, 3), "Bước 3: Info không được tính")
        publish(4, warning, high, critical)
        dashboard.reload()
        var after = point(6, 5)
        assertEquals(original.total + 3, after.total, "Bước 5: Tổng tăng 3")
        assertTrue(present(dashboard.trendPointY(6), "Bước 5: Thiếu vị trí điểm") < originalY, "Bước 5: Điểm phải cao lên")
        assertEquals(original.count(ppe) + 2, after.count(ppe), "Bước 5: PPE tăng 2")
        assertEquals(original.count(type) + 1, after.count(type), "Bước 5: Loại thứ hai tăng 1")
        status(6, warning, EventsPage.FALSE_POSITIVE)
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
    @Tag("TCDASH_015")
    @Tag("EdgeCase")
    @DisplayName("TCDASH_015 Line chart xếp đúng ngày ở các mốc UTC và UTC+7")
    fun TCDASH_015() {
        mqtt(2, isolated = true)
        val day = duringDay(1)
        openDashboard()
        val baseline = (0..6).map { point(it, 1).total }
        val p1 = event("ngay P1", WARNING, stamp(day.minusDays(1), LocalTime.of(23, 59, 30)))
        val p2 = event("ngay P2", WARNING, stamp(day, LocalTime.of(0, 0, 30)))
        val p3 = event("ngay P3", WARNING, "${day.minusDays(1)}T17:00:30Z")
        val p4 = event("ngay P4", WARNING, stamp(day.minusDays(6), LocalTime.of(0, 0, 30)))
        val p5 = event("ngay P5", WARNING, stamp(day.minusDays(7), LocalTime.of(23, 59, 30)))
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
    @Tag("TCDASH_016")
    @Tag("EdgeCase")
    @DisplayName("TCDASH_016 Tự dịch cửa sổ 7 ngày qua 00:00")
    fun TCDASH_016() {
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
            dashboard.chartDates() == dayLabels(next) && critical() == current + 1
        }, "Bước 11: F5 giữ đúng nhãn và số")
    }

    @Test
    @Tag("TCDASH_027")
    @Tag("PerformanceCase")
    @DisplayName("TCDASH_027 Dashboard tự cập nhật event trong 5 giây")
    fun TCDASH_027() {
        mqtt(2, isolated = true)
        val day = duringDay(1)
        openDashboard()
        val m = critical(1)
        val n = liveCount(1)
        val t = point(6, 1).total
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
        val priorY = present(dashboard.trendPointY(6), "Bước 7: Thiếu vị trí điểm trước khi publish Warning")
        val third = event("realtime 3", WARNING)
        assertTrue(observedWithin(publishTimed(6, third)) {
            val newY = dashboard.trendPointY(6)
            newY != null && newY < priorY && readPoint(6)?.total == t + 3
        }, "Bước 7: Trend chưa tăng cả tọa độ và tổng trong 5 giây")
        assertEquals(m + 2, critical(7), "Bước 7: Warning không tăng box")
        assertTrue(dashboard.liveRow(third.detectedObject) == null, "Bước 7: Warning không nằm trong Live")
        assertNoReload(7)
        val api = response(8)
        assertEquals(m + 2, totals(api, 8).critical, "Bước 8: Box API")
        assertEquals(n + 2, live(api, 8).size, "Bước 8: Live API")
        assertEquals(t + 3, series(api, 8, day).last().total, "Bước 8: Tổng ngày API")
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
