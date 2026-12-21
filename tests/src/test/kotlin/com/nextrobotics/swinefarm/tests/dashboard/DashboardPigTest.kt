package com.nextrobotics.swinefarm.tests.dashboard

import com.nextrobotics.swinefarm.api.client.PigCountingApiClient
import com.nextrobotics.swinefarm.api.spec.DashboardSpec
import com.nextrobotics.swinefarm.api.spec.PigCountingSpec
import com.nextrobotics.swinefarm.api.client.DashboardApiClient.Range
import com.nextrobotics.swinefarm.pages.common.DashboardPage
import com.nextrobotics.swinefarm.pages.common.DashboardPage.Panel
import com.nextrobotics.swinefarm.pages.common.PigCountingHistoryPage
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import java.time.LocalDate
import com.nextrobotics.swinefarm.tests.installation.InstallationCheckpoints
import java.nio.file.Path
import java.util.Locale

@Tag("TCDASH")
class DashboardPigTest : DashboardTestSupport() {
    private val history = PigCountingHistoryPage()

    @Test
    @Tag("TCDASH_010")
    @Tag("HappyCase")
    @DisplayName("TCDASH_010 Tổng heo 7 ngày khớp Counting History và API")
    fun TCDASH_010() {
        val day = duringDay(1)
        val savedField = savedField(4)
        openDashboard()
        val value = pair(metrics(1)[3], 1)
        assertTrue(dashboard.metricHasNote(DashboardPage.LABELS[3], "In / Out"), "Bước 1: Thiếu dòng phụ In / Out")
        val (rows, api) = historyAndSessions(2, savedField, 5)
        val week = savedInWeek(api, day)
        if (DIRECTIONS.any { direction -> week.filter { it.direction == direction }.map { it.count }.distinct().size < 2 }) {
            blocked(4, "Dev lưu ít nhất hai phiên khác AI Count cho mỗi chiều trong 7 ngày và cung cấp danh sách")
        }
        val fromHistory = assertHistoryRows(rows, week, 4)
        assertEquals(value, renderedTotals(fromHistory), "Bước 4: Tổng từ cột AI Count trong Counting History")
        assertEquals(value, sumDirections(week), "Bước 4–5: Tổng từ lịch sử và API sessions")
        assertEquals(value, DashboardSpec.pigCounts(response(6)), "Bước 6: Tổng từ GET Dashboard")
    }

    @Test
    @Tag("TCDASH_011")
    @Tag("EdgeCase")
    @DisplayName("TCDASH_011 Chỉ cộng phiên đã lưu theo ngày kết thúc")
    fun TCDASH_011() {
        val day = duringDay(1)
        val savedField = savedField(2)
        val ids = fixture(2, "SF_DASH_PIG_BOUNDARY_IDS", "Dev cấp mã bốn phiên S1, S2, S3, S4 theo thứ tự")
            .split(',').map(String::trim)
        if (ids.size != 4 || ids.toSet().size != 4 || ids.any(String::isBlank)) {
            blocked(2, "Cần đúng bốn mã phiên S1–S4")
        }
        openDashboard()
        val value = pair(metrics(1)[3], 1)
        val (rows, api) = historyAndSessions(2, savedField, 6)
        val seeds = ids.map { id -> api.firstOrNull { it.id == id } ?: blocked(2, "Thiếu phiên S1–S4 đã giao trong API") }
        val (s1, s2, s3, s4) = seeds
        val old = day.minusDays(7)
        val first = day.minusDays(6)
        if (!s1.saved || s1.direction != IN || vietnamDay(s1) != first ||
            !s2.saved || s2.direction != IN || vietnamDay(s2) != old ||
            !s3.saved || s3.direction != OUT || vietnamDay(s3) != first ||
            s3.start.atZoneSameInstant(VN).toLocalDate() != old ||
            s4.saved || s4.direction != OUT || (s4.stop != null && vietnamDay(s4) != day) ||
            seeds.any { it.count == 0 } || seeds.map { it.count }.distinct().size != 4) {
            blocked(2, "Dev chuẩn bị S1, S2, S3, S4 đúng ngày kết thúc, chiều, trạng thái lưu và AI Count theo sheet")
        }
        assertHistoryRows(rows, seeds, 2)
        val week = savedInWeek(api, day)
        assertTrue(s1 in week && s2 !in week && s3 in week && s4 !in week, "Bước 3–4: Phân loại cửa sổ và trạng thái phiên")
        val fromHistory = assertHistoryRows(rows, week, 4)
        assertEquals(value, renderedTotals(fromHistory), "Bước 3–4: Tổng từ cột AI Count")
        assertEquals(value, sumDirections(week), "Bước 6: Tổng theo chiều từ API sessions")
        assertEquals(value, DashboardSpec.pigCounts(response(5)), "Bước 5: Tổng Dashboard qua API")
    }

    @Test
    @Tag("TCDASH_012")
    @Tag("EdgeCase")
    @DisplayName("TCDASH_012 Dấu phân cách hàng nghìn giữ nguyên EN và VI")
    fun TCDASH_012() {
        openDashboard()
        val api = present(DashboardSpec.pigCounts(response(3)), "Bước 3: Thiếu số nhập/xuất trong API")
        if (api.first < 1_000 || api.second >= 1_000) blocked(1, "Dev chuẩn bị tổng nhập từ 1.000 và tổng xuất dưới 1.000")
        val en = metrics(1)[3]
        assertTrue(GROUPED_IN.matches(en), "Bước 1: Dấu phẩy hàng nghìn ở số nhập")
        navBar.switchLanguage("VI")
        try {
            assertEquals(en, metrics(2, true)[3], "Bước 2: Chuỗi số EN/VI")
            assertEquals(pair(en, 3), DashboardSpec.pigCounts(response(3)), "Bước 3: API và số box")
        } finally {
            navBar.switchLanguage("EN")
        }
        assertEquals(en, metrics(4)[3], "Bước 4: Chuỗi số khi về EN")
    }

    @Test
    @Tag("TCDASH_027")
    @Tag("HappyCase")
    @Tag("partial")
    @DisplayName("TCDASH_027 Tổng AI Count theo chiều, ngày và tháng kết thúc")
    fun TCDASH_027() {
        val day = duringDay(1)
        val saved = sessions(1, savedField(1)).filter { it.saved }
        val daily = saved.groupBy { vietnamDay(it) }
        val monthly = saved.filter { vietnamDay(it)?.withDayOfMonth(1) == day.withDayOfMonth(1) }
        val days = (6L downTo 0L).map { day.minusDays(it) }
        val withData = days.firstOrNull { it in daily } ?: blocked(1, "Cần ngày có phiên đã lưu")
        val empty = days.firstOrNull { it !in daily } ?: blocked(1, "Cần ngày không có phiên")
        openDashboard()

        assertTrue(dashboard.sectionHas(Panel.PIG, "In") && dashboard.sectionHas(Panel.PIG, "Out"), "Bước 2: Chú thích In và Out")
        val colors = dashboard.legendColors(Panel.PIG)
        val inColor = present(colors["In"], "Bước 2: Thiếu màu In")
        val outColor = present(colors["Out"], "Bước 2: Thiếu màu Out")
        assertTrue((inColor.isBlue || inColor.g > maxOf(inColor.r, inColor.b)) &&
            outColor.r > outColor.g && outColor.g > outColor.b, "Bước 2: Chú thích In xanh, Out cam")
        val months = monthLabels(day)
        val week = dayLabels(day)
        restoreWeekAfter {
            selectPigPeriod(3, DashboardPage.MONTHS, months)
            assertTrue(dashboard.pigYTicks().isNotEmpty() && dashboard.pigYTicks().all {
                it.replace(",", "").toIntOrNull()?.let { n -> n >= 0 } == true
            }, "Bước 3: Vạch trục tung")
            assertEquals(12, dashboard.pigBarCount(), "Bước 3: Sáu cặp cột")
            assertEquals(sumDirections(monthly), pigPoint(4, 5, months.last(), monthly.size), "Bước 4: Tổng tháng")
            selectPigPeriod(5, DashboardPage.WEEK, week)
        }
        val index = days.indexOf(withData)
        val sessions = daily.getValue(withData)
        val expected = pigPoint(6, index, week[index], sessions.size)
        assertEquals(sumDirections(sessions), expected, "Bước 6: Tổng ngày")
        val missing = days.indexOf(empty)
        assertEquals(0 to 0, pigPoint(7, missing, week[missing]), "Bước 7: Ngày không có phiên")
        val rows = assertHistoryRows(openHistory(8, 8), sessions, 8)
        assertEquals(expected, renderedTotals(rows), "Bước 8: Tổng Counting History")
        response(9)
        blocked(9, "Chờ trường API theo mốc và bộ lọc ngày Counting History")
    }

    @Test
    @Tag("TCDASH_028")
    @Tag("EdgeCase")
    @Tag("partial")
    @DisplayName("TCDASH_028 Lưu phiên và cập nhật tổng ngày, tháng không tải lại")
    fun TCDASH_028() {
        val day = duringDay(1)
        val savedField = savedField(1)
        val before = sessions(1, savedField)
        val nextId = fixture(1, "SF_DASH_PIG_NEXT_ID", "Dev xác nhận mã phiên chưa lưu")
        if (before.none { it.id == nextId && !it.saved }) blocked(1, "Cần phiên chưa lưu trong baseline")
        openDashboard()
        val week = dayLabels(day)
        selectPigPeriod(1, DashboardPage.WEEK, week)
        val daily = pigPoint(1, 6, week.last())
        assertEquals(sumDirections(before.filter { it.saved && vietnamDay(it) == day }), daily, "Bước 1: Tổng hôm nay")
        assertEquals(sumDirections(savedInWeek(before, day)), pair(metrics(1)[3], 1), "Bước 1: Tổng 7 ngày")
        val months = monthLabels(day)
        restoreWeekAfter {
            selectPigPeriod(2, DashboardPage.MONTHS, months)
            val monthly = pigPoint(2, 5, months.last())
            val baseline = pair(metrics(2)[3], 2)
            val directory = fixture(3, "SF_DASH_CHECKPOINTS", "Dev xác nhận lưu phiên trong 10 phút")
            val checkpoints = InstallationCheckpoints(Path.of(directory), testId)
            clearNetwork()
            val started = signal(checkpoints, "pig-save", 3)
            val new = present(sessions(3, savedField).singleOrNull { it.id == nextId && it.saved },
                "Bước 3: Thiếu phiên đã lưu sau xác nhận")

            assertTrue(new.count > 0 && new.direction in DIRECTIONS && vietnamDay(new) == day, "Bước 3: Sai fixture phiên")
            fun increment(value: Pair<Int, Int>) = if (new.direction == IN) value.first + new.count to value.second
                else value.first to value.second + new.count
            assertTrue(observedWithin(started, 5_000) {
                dashboard.metrics()[3]?.let { pair(it, 4) } == increment(baseline) &&
                    pigPoint(4, 5, months.last()) == increment(monthly)
            }, "Bước 4: Tổng tháng hoặc ô heo chưa tăng đúng trong 5 giây")
            assertNoReload(4)
            selectPigPeriod(5, DashboardPage.WEEK, week)
            assertEquals(increment(daily), pigPoint(5, 6, week.last()), "Bước 5: Sai tổng hôm nay")
            assertTrue(sessions(6, savedField).any { it.id == nextId && it.saved && vietnamDay(it) == day },
                "Bước 6: Phiên đã lưu kết thúc hôm nay")
        }
        response(7)
        response(7, range = Range.SIX_MONTHS)
        blocked(7, "Chờ trường API đếm heo theo ngày và tháng")
    }

    private fun selectPigPeriod(step: Int, label: String, ticks: List<String>) {
        clearNetwork()
        if (dashboard.selectedPeriod() != label) dashboard.selectPeriod(label)
        assertTrue(dashboard.waitUntil { dashboard.selectedPeriod() == label && dashboard.chartDates(Panel.PIG) == ticks },
            "Bước $step: Sai khoảng hoặc mốc Pig In / Out")
        assertNoReload(step)
    }

    private fun pigPoint(step: Int, index: Int, label: String, sessions: Int? = null): Pair<Int, Int> {
        val text = dashboard.chartTooltip(Panel.PIG, index).joinToString(" ")
        assertTrue(text.contains(label), "Bước $step: Tooltip thiếu mốc $label")
        fun number(name: String): Int {
            val pattern = Regex("""\b$name\s*:?\s*([\d,]+)\b""", RegexOption.IGNORE_CASE)
            val raw = present(pattern.find(text)?.groupValues?.get(1), "Bước $step: Thiếu $name")
            val value = raw.replace(",", "").toInt()
            assertEquals(String.format(Locale.US, "%,d", value), raw, "Bước $step: Định dạng $name")
            return value
        }
        if (sessions != null) assertEquals(sessions, number("sessions?"), "Bước $step: Số phiên")
        return number(IN) to number(OUT)
    }

    private fun savedField(step: Int): String =
        fixture(step, "SF_DASH_PIG_SAVED_FIELD", "Dev cung cấp tên trường boolean cho phiên đã lưu và danh sách fixture")

    private fun historyAndSessions(
        step: Int, savedField: String, apiStep: Int,
    ): Pair<List<PigCountingHistoryPage.Session>, List<PigCountingSpec.Session>> = openHistory(step, step + 1) to sessions(apiStep, savedField)

    private fun openHistory(step: Int, tabStep: Int): List<PigCountingHistoryPage.Session> {
        navBar.clickMenu(PIG_MENU)
        assertTrue(layout.waitForTitle() && layout.titleText() == PIG_TITLE, "Bước $step: Trang Pig Counting")
        history.openHistory()
        assertTrue(history.waitForTable(), "Bước $tabStep: Bảng Counting History")
        return history.rows()
    }

    private fun sessions(step: Int, savedField: String): List<PigCountingSpec.Session> {
        val result = PigCountingApiClient(tokenOf()).use { it.sessions() }
        assertEquals(200, result.status, "Bước $step: GET /api/pig-counting/sessions")
        return present(PigCountingSpec.sessions(result, savedField), "Bước $step: Danh sách phiên không khớp schema xác nhận")
    }

    private fun vietnamDay(session: PigCountingSpec.Session): LocalDate? =
        session.stop?.atZoneSameInstant(VN)?.toLocalDate()

    private fun savedInWeek(sessions: List<PigCountingSpec.Session>, day: LocalDate) =
        sessions.filter { it.saved && vietnamDay(it)?.let { date -> date in day.minusDays(6)..day } == true }

    private fun sumDirections(sessions: List<PigCountingSpec.Session>): Pair<Int, Int> =
        sessions.filter { it.direction == IN }.sumOf { it.count } to sessions.filter { it.direction == OUT }.sumOf { it.count }

    private fun assertHistoryRows(
        rows: List<PigCountingHistoryPage.Session>,
        sessions: List<PigCountingSpec.Session>,
        step: Int,
    ): List<PigCountingHistoryPage.Session> = sessions.map { session ->
        val actual = present(rows.singleOrNull { it.id == session.id }, "Bước $step: Thiếu dòng cho phiên đếm")
        assertEquals(session.direction to session.count, actual.direction to actual.aiCount,
            "Bước $step: Direction và AI Count của phiên phải khớp Counting History")
        actual
    }

    private fun renderedTotals(rows: List<PigCountingHistoryPage.Session>): Pair<Int, Int> =
        rows.filter { it.direction == IN }.sumOf { it.aiCount } to rows.filter { it.direction == OUT }.sumOf { it.aiCount }

    companion object {
        private const val IN = "in"
        private const val OUT = "out"
        private const val PIG_MENU = "Pig Counting"
        private const val PIG_TITLE = "Pig Counting Application"
        private val DIRECTIONS = listOf(IN, OUT)
        private val GROUPED_IN = Regex("""\d{1,3}(?:,\d{3})+ / \d{1,3}""")
    }
}
