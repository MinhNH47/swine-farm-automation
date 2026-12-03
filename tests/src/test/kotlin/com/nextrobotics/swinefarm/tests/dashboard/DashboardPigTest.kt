package com.nextrobotics.swinefarm.tests.dashboard

import com.nextrobotics.swinefarm.api.client.PigCountingApiClient
import com.nextrobotics.swinefarm.api.spec.DashboardSpec
import com.nextrobotics.swinefarm.api.spec.PigCountingSpec
import com.nextrobotics.swinefarm.api.spec.ResponseSpec
import com.nextrobotics.swinefarm.pages.common.DashboardPage
import com.nextrobotics.swinefarm.pages.common.DashboardPage.Panel
import com.nextrobotics.swinefarm.pages.common.PigCountingHistoryPage
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.time.format.DateTimeFormatter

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
        assertHistoryRows(rows, week, 4)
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
            s4.saved || s4.direction != OUT || (s4.stop != null && vietnamDay(s4) != day) ||
            seeds.any { it.count == 0 } || seeds.map { it.count }.distinct().size != 4) {
            blocked(2, "Dev chuẩn bị S1, S2, S3, S4 đúng ngày kết thúc, chiều, trạng thái lưu và AI Count theo sheet")
        }
        assertHistoryRows(rows, seeds, 2)
        val week = savedInWeek(api, day)
        assertTrue(s1 in week && s2 !in week && s3 in week && s4 !in week, "Bước 3–4: Phân loại cửa sổ và trạng thái phiên")
        assertEquals(value, sumDirections(week), "Bước 3–4: Tổng theo chiều")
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
    @Tag("TCDASH_025")
    @Tag("HappyCase")
    @DisplayName("TCDASH_025 Biểu đồ 10 phiên, tooltip và Counting History")
    fun TCDASH_025() {
        val savedField = savedField(1)
        val sessions = latest(sessions(1, savedField))
        if (sessions.size < 3 || DIRECTIONS.any { direction -> sessions.none { it.direction == direction } }) {
            blocked(1, "Dev chuẩn bị từ ba phiên đã lưu có cả hai chiều trong biểu đồ")
        }
        openDashboard()
        assertTrue(dashboard.sectionHas(Panel.PIG, "In") && dashboard.sectionHas(Panel.PIG, "Out"), "Bước 2: Chú thích In và Out")
        assertEquals(sessions.size, dashboard.pigBarCount(), "Bước 3: Số cột")
        assertEquals(sessions.map { it.stop?.atZoneSameInstant(VN)?.format(BAR_DATE) }, dashboard.chartDates(Panel.PIG),
            "Bước 4: Nhãn ngày giờ theo stopTime")
        assertTrue(dashboard.pigYTicks().isNotEmpty() && dashboard.pigYTicks().all { it.toIntOrNull()?.let { n -> n >= 0 } == true },
            "Bước 4: Vạch trục tung")
        val inIndex = sessions.indexOfFirst { it.direction == IN }
        val outIndex = sessions.indexOfFirst { it.direction == OUT }
        assertTooltip(dashboard.pigTooltip(inIndex), sessions[inIndex], 5)
        val rows = openHistory(6, 7)
        assertHistoryRows(rows, listOf(sessions[inIndex]), 8)
        backToDashboard(9)
        assertTooltip(dashboard.pigTooltip(outIndex), sessions[outIndex], 10)
        assertHistoryRows(rows, listOf(sessions[outIndex]), 10)
        assertBarHistory(sessions, 11)
    }

    @Test
    @Tag("TCDASH_026")
    @Tag("EdgeCase")
    @DisplayName("TCDASH_026 Lưu phiên thứ 11 và thay phiên cũ nhất trên biểu đồ")
    fun TCDASH_026() {
        val savedField = savedField(1)
        val before = sessions(1, savedField)
        val prior = latest(before)
        if (before.count { it.saved } != 10) blocked(1, "Dev chuẩn bị đúng 10 phiên đã lưu và một phiên mới chưa lưu")
        openDashboard()
        assertEquals(10, dashboard.pigBarCount(), "Bước 1: Có đúng 10 cột trước khi lưu")
        assertTooltip(dashboard.pigTooltip(0), prior.first(), 2)
        val baseline = pair(metrics(2)[3], 2)
        val nextId = fixture(3, "SF_DASH_PIG_NEXT_ID", "Dev xác nhận mã phiên thứ 11 và bố trí thao tác lưu trong tối đa 10 phút")
        gated(3, "SF_DASH_PIG_SAVE_SLOT", "Dev sẵn sàng lưu phiên thứ 11 trong lượt này")
        log.info("TCDASH_026 bước 3: lượt lưu phiên thứ 11 đã bắt đầu")
        var saved: PigCountingSpec.Session? = null
        var nextPoll = 0L
        val seen = dashboard.waitUntil(600_000) {
            val now = System.nanoTime()
            if (now >= nextPoll) {
                nextPoll = now + 5_000_000_000
                saved = sessions(3, savedField).firstOrNull { it.id == nextId && it.saved }
            }
            saved != null
        }
        if (!seen) blocked(3, "Dev chưa lưu phiên thứ 11 trong 10 phút")
        val new = present(saved, "Bước 3: Phiên đã lưu phải xuất hiện trong API")
        dashboard.reload()
        assertTrue(dashboard.waitUntil { dashboard.pigBarCount() == 10 }, "Bước 4: Vẫn đúng 10 cột")
        assertTooltip(dashboard.pigTooltip(9), new, 5)
        assertTooltip(dashboard.pigTooltip(0), prior[1], 5)
        val expected = if (new.direction == IN) baseline.first + new.count to baseline.second
            else baseline.first to baseline.second + new.count
        assertEquals(expected, pair(metrics(6)[3], 6), "Bước 6: Tổng tăng đúng theo chiều phiên mới")
        val newest = prior.drop(1) + new
        assertBarHistory(newest, 7)
        assertEquals(newest, latest(sessions(8, savedField)), "Bước 8: Mười phiên mới nhất qua API")
    }

    private fun savedField(step: Int): String =
        fixture(step, "SF_DASH_PIG_SAVED_FIELD", "Dev cung cấp tên trường boolean cho phiên đã lưu và danh sách fixture")

    private fun historyAndSessions(
        step: Int, savedField: String, apiStep: Int,
    ): Pair<List<List<String>>, List<PigCountingSpec.Session>> = openHistory(step, step + 1) to sessions(apiStep, savedField)

    private fun openHistory(step: Int, tabStep: Int): List<List<String>> {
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

    private fun latest(sessions: List<PigCountingSpec.Session>): List<PigCountingSpec.Session> =
        sessions.filter { it.saved }.sortedBy { it.stop?.toInstant() }.takeLast(10)

    private fun assertHistoryRows(rows: List<List<String>>, sessions: List<PigCountingSpec.Session>, step: Int) {
        assertTrue(sessions.all { session ->
            rows.any { columns -> session.id in columns && columns.any { it.equals(session.direction, true) } &&
                columns.any { it.replace(",", "") == session.count.toString() } }
        }, "Bước $step: ID, chiều và AI Count của phiên phải khớp Counting History")
    }

    private fun assertTooltip(tooltip: List<String>, session: PigCountingSpec.Session, step: Int) {
        val text = tooltip.joinToString(" ")
        assertTrue(listOf("Session ID", "Direction", "AI Count", "Gate", session.id).all { text.contains(it, true) } &&
            DIRECTION.find(text)?.groupValues?.get(1)?.equals(session.direction, true) == true &&
            COUNT.find(text)?.groupValues?.get(1)?.replace(",", "") == session.count.toString(),
            "Bước $step: Tooltip thiếu ID, chiều, AI Count hoặc cổng")
    }

    private fun assertBarHistory(expected: List<PigCountingSpec.Session>, step: Int) {
        val result = response(step)
        val history = present(DashboardSpec.pigHistory(result), "Bước $step: Thiếu pigInOutHistory")
        assertEquals(expected.size, history.size, "Bước $step: Số phần tử pigInOutHistory")
        assertTrue(history.zip(expected).all { (point, session) ->
            listOf(session.id, session.direction, session.count.toString()).all { ResponseSpec.hasValue(point, it, ignoreCase = true) }
        }, "Bước $step: Mã, chiều và số đếm theo thứ tự cột")
    }

    companion object {
        private const val IN = "in"
        private const val OUT = "out"
        private const val PIG_MENU = "Pig Counting"
        private const val PIG_TITLE = "Pig Counting Application"
        private val DIRECTIONS = listOf(IN, OUT)
        private val GROUPED_IN = Regex("""\d{1,3}(?:,\d{3})+ / \d{1,3}""")
        private val BAR_DATE = DateTimeFormatter.ofPattern("dd/MM HH:mm")
        private val DIRECTION = Regex("""Direction\s*:?\s*(In|Out)\b""", RegexOption.IGNORE_CASE)
        private val COUNT = Regex("""AI Count\s*:?\s*([\d,]+)""", RegexOption.IGNORE_CASE)
    }
}
