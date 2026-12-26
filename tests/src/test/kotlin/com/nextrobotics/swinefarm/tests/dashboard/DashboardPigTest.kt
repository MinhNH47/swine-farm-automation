package com.nextrobotics.swinefarm.tests.dashboard

import com.nextrobotics.swinefarm.api.client.DashboardApiClient.Range
import com.nextrobotics.swinefarm.api.client.PigCountingApiClient
import com.nextrobotics.swinefarm.api.spec.DashboardSpec
import com.nextrobotics.swinefarm.api.spec.PigCountingSpec
import com.nextrobotics.swinefarm.api.spec.ResponseSpec
import com.nextrobotics.swinefarm.pages.common.DashboardPage
import com.nextrobotics.swinefarm.pages.common.DashboardPage.Panel
import com.nextrobotics.swinefarm.pages.common.PigCountingHistoryPage
import com.nextrobotics.swinefarm.tests.support.InstallationCheckpoints
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import java.nio.file.Path
import java.time.LocalDate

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
    @DisplayName("TCDASH_011 Chỉ cộng phiên đã dừng và lưu theo ngày kết thúc, không cộng phiên đang chạy")
    fun TCDASH_011() {
        val day = duringDay(1)
        val savedField = savedField(2)
        val ids = fixture(2, "SF_DASH_PIG_BOUNDARY_IDS", "Dev cấp mã bốn phiên S1, S2, S3, S4 theo thứ tự")
            .split(',').map(String::trim)
        if (ids.size != 4 || ids.toSet().size != 4 || ids.any(String::isBlank)) {
            blocked(2, "Cần đúng bốn mã phiên S1–S4")
        }
        openWeekDashboard()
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
            s4.saved || s4.direction != OUT || s4.stop != null || s4.start.atZoneSameInstant(VN).toLocalDate() != day ||
            seeds.any { it.count == 0 } || seeds.map { it.count }.distinct().size != 4) {
            blocked(2, "Dev chuẩn bị S1, S2, S3 đã lưu đúng ngày kết thúc và chiều, S4 đang chạy, AI Count khác nhau và khác 0 theo sheet")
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
    @DisplayName("TCDASH_027 Biểu đồ heo và tổng nhập, xuất cộng AI Count của phiên đã lưu theo ngày, tháng kết thúc; không tính phiên Cancelled")
    fun TCDASH_027() {
        val day = duringDay(1)
        val all = allSessions(1, savedField(1), statusField(1))
        val saved = all.withoutCancelled().filter { it.saved }
        val days = (6L downTo 0L).map { day.minusDays(it) }
        val daily = saved.groupBy(::vietnamDay)
        val inWeek = savedInWeek(saved, day)
        val cancelledInWeek = all.any { it.cancelled && it.session.count != 0 && vietnamDay(it.session) in days }
        if (inWeek.size < 3 || !inWeek.map { it.direction }.containsAll(DIRECTIONS) || inWeek.distinctBy(::vietnamDay).size < 2 ||
            days.all { it in daily } || !cancelledInWeek) {
            blocked(1, "Dev chuẩn bị trong 7 ngày ít nhất 3 phiên đã lưu đủ 2 chiều ở 2 ngày, 1 ngày trống và 1 phiên Cancelled có AI Count khác 0")
        }
        val firstMonth = day.withDayOfMonth(1).minusMonths(5)
        val inHalfYear = saved.filter { session -> vietnamDay(session)?.let { it in firstMonth..day } == true }
        val inMonth = inHalfYear.filter { session -> vietnamDay(session)?.let { it >= day.withDayOfMonth(1) } == true }
        val sessionsLabel = devText(4, "SF_DASH_PIG_SESSIONS_EN", "chữ EN của số phiên trong tooltip biểu đồ heo")
        openWeekDashboard()

        assertTitles(2, listOf(Panel.PIG))
        val colors = dashboard.legendColors(Panel.PIG)
        val inColor = present(colors["In"], "Bước 2: Thiếu chú thích In")
        val outColor = present(colors["Out"], "Bước 2: Thiếu chú thích Out")
        assertTrue((inColor.isBlue || inColor.g > maxOf(inColor.r, inColor.b)) &&
            outColor.r > outColor.g && outColor.g > outColor.b, "Bước 2: Chú thích In xanh, Out cam")
        val months = monthLabels(day)
        val week = dayLabels(day)
        lateinit var monthPoint: Pair<Int, Int>
        restoreWeekAfter {
            choose(3, DashboardPage.MONTHS, months, Panel.PIG)
            assertTrue(dashboard.yTicks(Panel.PIG).let { ticks ->
                ticks.isNotEmpty() && ticks.all { it.replace(",", "").toIntOrNull()?.let { n -> n >= 0 } == true }
            }, "Bước 3: Vạch trục tung phải là số nguyên không âm")
            assertEquals(6, dashboard.pigPairs(), "Bước 3: Sáu cặp cột In, Out cạnh nhau")
            assertShownFigures(3, Panel.PIG, TOTALS, sumDirections(inHalfYear).toList().map(::grouped))
            monthPoint = pigPoint(4, 5, months.last())
            assertEquals(sumDirections(inMonth), monthPoint, "Bước 4: Tổng tháng")
            if (sessionsLabel != null) assertSessionCount(4, 5, months.last(), sessionsLabel, inMonth.size)
            choose(5, DashboardPage.WEEK, week, Panel.PIG)
        }
        assertShownFigures(5, Panel.PIG, TOTALS, sumDirections(inWeek).toList().map(::grouped))
        val withData = days.last { it in daily }
        val index = days.indexOf(withData)
        val sessions = daily.getValue(withData)
        val dayPoint = pigPoint(6, index, week[index])
        assertEquals(sumDirections(sessions), dayPoint, "Bước 6: Tổng ngày")
        if (sessionsLabel != null) assertSessionCount(6, index, week[index], sessionsLabel, sessions.size)
        val missing = days.indexOfFirst { it !in daily }
        assertEquals(0 to 0, pigPoint(7, missing, week[missing]), "Bước 7: Ngày không có phiên")
        val rows = openHistory(8, 8)
        val shown = history.records().filter { DATE_LABEL.format(withData) in it[STOP_COLUMN] && it[STATUS_COLUMN] != CANCELLED }.map { it.first() }
        assertHistoryRows(rows, sessions.filter { it.id in shown }, 8)
        if (history.hasNext() && !shown.containsAll(sessions.map { it.id })) {
            block("Bước 8 cần đọc trang sau của Counting History: trang đầu chưa có đủ phiên ngày ${week[index]}")
        } else {
            assertEquals(dayPoint, renderedTotals(rows.filter { it.id in shown }), "Bước 8: Tổng AI Count của ngày ở Counting History")
        }
        assertSeriesPoint(9, PIG_SERIES, Panel.PIG.en, week[index], dayPoint.toList(), response(9))
        assertSeriesPoint(9, PIG_SERIES, Panel.PIG.en, months.last(), monthPoint.toList(), response(9, range = Range.SIX_MONTHS))
        finishWithBlockers()
    }

    @Test
    @Tag("TCDASH_028")
    @Tag("EdgeCase")
    @DisplayName("TCDASH_028 Phiên vừa dừng được cộng vào cột hôm nay, tháng này và box trong 60 giây; phiên đang chạy không được cộng")
    fun TCDASH_028() {
        val day = duringDay(1)
        val savedField = savedField(1)
        val statusField = statusField(1)
        val nextId = fixture(1, "SF_DASH_PIG_NEXT_ID", "Dev cấp mã phiên đang chạy, AI Count khác 0")
        val checkpoints = InstallationCheckpoints(Path.of(fixture(3, "SF_DASH_CHECKPOINTS", "Dev xác nhận dừng phiên trong 10 phút")), testId)
        val before = allSessions(1, savedField, statusField).withoutCancelled()
        if (before.none { it.id == nextId && it.stop == null && !it.saved && it.count > 0 }) blocked(1, "Cần phiên đang chạy có AI Count khác 0")
        openWeekDashboard()
        val week = dayLabels(day)
        val daily = pigPoint(1, 6, week.last())
        assertEquals(sumDirections(before.filter { it.saved && vietnamDay(it) == day }), daily, "Bước 1: Tổng hôm nay không có phiên đang chạy")
        assertEquals(sumDirections(savedInWeek(before, day)), pair(metrics(1)[3], 1), "Bước 1: Tổng 7 ngày không có phiên đang chạy")
        val months = monthLabels(day)
        restoreWeekAfter {
            choose(2, DashboardPage.MONTHS, months, Panel.PIG)
            val monthly = pigPoint(2, 5, months.last())
            val box = pair(metrics(2)[3], 2)
            val started = signal(checkpoints, "pig-stop", 3, listOf(nextId))
            val after = allSessions(3, savedField, statusField).withoutCancelled()
            val stopped = present(after.singleOrNull { it.id == nextId && it.saved }, "Bước 3: Phiên đã dừng phải tự lưu")
            assertTrue(stopped.count > 0 && stopped.direction in DIRECTIONS, "Bước 3: Chiều và AI Count của phiên")
            fun plus(value: Pair<Int, Int>) =
                if (stopped.direction == IN) value.first + stopped.count to value.second else value.first to value.second + stopped.count
            assertConfirmedWithin(4, started, UPDATE_LIMIT, "Cột tháng này hoặc box chưa tăng đúng AI Count trong 60 giây") {
                dashboard.metrics()[3] == plus(box).let { "${grouped(it.first)} / ${grouped(it.second)}" } &&
                    pigCounts(5, months.last()) == plus(monthly)
            }
            assertNoReload(4)
            choose(5, DashboardPage.WEEK, week, Panel.PIG)
            val updated = pigPoint(5, 6, week.last())
            assertEquals(plus(daily), updated, "Bước 5: Tổng hôm nay")
            assertEquals(day, vietnamDay(stopped), "Bước 6: Giờ kết thúc của phiên thuộc ngày chạy")
            assertSeriesPoint(7, PIG_SERIES, Panel.PIG.en, week.last(), updated.toList(), response(7))
            assertSeriesPoint(7, PIG_SERIES, Panel.PIG.en, months.last(), plus(monthly).toList(), response(7, range = Range.SIX_MONTHS))
        }
        finishWithBlockers()
    }

    private fun pigPoint(step: Int, index: Int, label: String): Pair<Int, Int> {
        val text = present(tooltip(Panel.PIG, index, label), "Bước $step: Tooltip thiếu mốc $label")
        val (input, output) = listOf("In", "Out").map { name ->
            val value = present(count(text, name), "Bước $step: Tooltip thiếu $name")
            assertEquals(grouped(value), figure(text, name), "Bước $step: Dấu ngăn nghìn của $name")
            value
        }
        return input to output
    }

    private fun assertSessionCount(step: Int, index: Int, label: String, name: String, expected: Int) {
        val text = present(tooltip(Panel.PIG, index, label), "Bước $step: Tooltip thiếu mốc $label")
        assertEquals(grouped(expected), numberBeside(text, name), "Bước $step: Số phiên cạnh chữ $name trong tooltip")
    }

    /** Số In, Out đang hiện ở tooltip; null khi tooltip chưa sẵn sàng, dùng trong vòng chờ. */
    private fun pigCounts(index: Int, label: String): Pair<Int, Int>? {
        val text = tooltip(Panel.PIG, index, label) ?: return null
        return (count(text, "In") ?: return null) to (count(text, "Out") ?: return null)
    }

    /** Mọi phiên trên server kèm trạng thái, đọc theo trang 200 dòng. */
    private fun allSessions(step: Int, savedField: String, statusField: String): List<PigSession> {
        val found = PigCountingApiClient(tokenOf()).use { api ->
            readAll { known ->
                val result = api.sessions(known)
                assertEquals(200, result.status, "Bước $step: GET /api/pig-counting/sessions?limit=200")
                val page = present(PigCountingSpec.sessions(result, savedField), "Bước $step: Danh sách phiên không khớp schema xác nhận")
                page.map { PigSession(it, PigCountingSpec.status(result, it.id, statusField)) } to ResponseSpec.total(result.json)
            }
        } ?: blocked(step, "API sessions chưa trả đủ phiên theo offset")
        if (found.any { it.session.stop != null && it.status == null }) blocked(step, "phiên đã dừng không có trường $statusField ở SF_DASH_PIG_STATUS_FIELD")
        return found
    }

    private fun statusField(step: Int): String = fixture(step, "SF_DASH_PIG_STATUS_FIELD", "Cần tên trường trạng thái phiên đếm")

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
        private const val PIG_SERIES = "SF_DASH_PIG_SERIES"
        private const val STOP_COLUMN = 5
        private const val STATUS_COLUMN = 9
        private const val TOTALS = "Tổng nhập, tổng xuất"
        private const val PIG_MENU = "Pig Counting"
        private const val PIG_TITLE = "Pig Counting Application"
        private val DIRECTIONS = listOf(IN, OUT)
        private val GROUPED_IN = Regex("""\d{1,3}(?:,\d{3})+ / \d{1,3}""")
    }
}
