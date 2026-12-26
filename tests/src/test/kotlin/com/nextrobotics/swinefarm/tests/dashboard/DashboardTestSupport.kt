package com.nextrobotics.swinefarm.tests.dashboard

import com.nextrobotics.swinefarm.api.client.DashboardApiClient
import com.nextrobotics.swinefarm.api.spec.DashboardSpec
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.base.BasePage
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.data.factory.TestDataFactory
import com.nextrobotics.swinefarm.data.model.EventPayload
import com.nextrobotics.swinefarm.pages.common.ConfirmDialogPage
import com.nextrobotics.swinefarm.pages.common.DashboardPage
import com.nextrobotics.swinefarm.pages.common.DashboardPage.Panel
import com.nextrobotics.swinefarm.pages.common.LayoutPage
import com.nextrobotics.swinefarm.pages.events.EventsPage
import com.nextrobotics.swinefarm.tests.support.BlockerTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.assertNotNull
import com.nextrobotics.swinefarm.tests.support.InstallationCheckpoints
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

abstract class DashboardTestSupport : BlockerTest() {
    /** Nhãn 8 ô ở hàng 1 theo thứ tự của TC. Chỗ ghi tên biến `SF_…` là chữ chờ dev chốt. */
    protected enum class Box(private val en: String, private val vi: String) {
        ACTIVE(DashboardPage.LABELS[0], DashboardPage.LABELS_VI[0]),
        OFFLINE(DashboardPage.LABELS[1], DashboardPage.LABELS_VI[1]),
        CRITICAL_TODAY(DashboardPage.LABELS[2], DashboardPage.LABELS_VI[2]),
        PIG(DashboardPage.LABELS[3], DashboardPage.LABELS_VI[3]),
        DIFFERENCE("SF_DASH_DIFFERENCE_EN", "SF_DASH_DIFFERENCE_VI"),
        BIOSECURITY("SF_DASH_BIOSECURITY_EN", "SF_DASH_BIOSECURITY_VI"),
        ALERT_TIME("SF_DASH_ALERT_TIME_EN", "Thời gian hiển thị cảnh báo"),
        PROCESS_TIME("SF_DASH_PROCESS_TIME_EN", "Thời gian xử lý sự kiện");

        fun textOrKey(languageVi: Boolean): String = if (languageVi) vi else en
    }

    override val captureSessionArtifacts = false
    protected val dashboard = DashboardPage()
    protected val layout = LayoutPage()
    protected val events = EventsPage()

    /** Dùng `streams.clear()` thay cho `clearNetwork()` khi TC có đếm kết nối SSE. */
    internal val streams = StreamCounter({ startedRequests().map { it.type } }, { clearNetwork() })

    protected fun monthLabels(end: LocalDate) = (5L downTo 0L).map { end.minusMonths(it).format(MONTH) }

    protected fun openDashboard(role: Role = Role.SYSTEM_ADMIN) {
        loginAs(role)
        assertTrue(dashboard.waitForPath(DashboardPage.PATH), "Bước 1: Đăng nhập phải mở Dashboard")
        assertTrue(layout.waitForTitle(), "Bước 1: Dashboard chưa có tiêu đề")
    }

    protected fun metrics(step: Int, vi: Boolean = false): List<String> {
        val labels = if (vi) DashboardPage.LABELS_VI else DashboardPage.LABELS
        assertTrue(dashboard.waitUntil { dashboard.metrics(labels).all { it != null } }, "Bước $step: Chưa có đủ 4 box")
        return dashboard.metrics(labels).map { present(it, "Bước $step: Thiếu số trong box") }
    }

    protected fun critical(): Int? = dashboard.metrics()[2]?.replace(",", "")?.toIntOrNull()

    protected fun critical(step: Int): Int = present(critical(), "Bước $step: Thiếu số Total Critical Events")

    protected fun liveCount(step: Int): Int =
        present(dashboard.liveCount(), "Bước $step: Thiếu dòng đếm Live")

    protected fun pair(value: String, step: Int): Pair<Int, Int> {
        val match = present(PAIR.matchEntire(value), "Bước $step: Cần hai số dạng X / Y")
        return match.groupValues[1].replace(",", "").toInt() to match.groupValues[2].replace(",", "").toInt()
    }

    protected fun response(
        step: Int, token: String? = tokenOf(), range: DashboardApiClient.Range = DashboardApiClient.Range.WEEK,
    ): ApiResult = DashboardApiClient(token).use { it.overview(range) }.also {
        assertEquals(200, it.status, "Bước $step: GET /api/dashboard?range=${range.code}")
    }

    /** use keeps the original assertion/abort when restoring the account preference also fails. */
    protected fun restoreWeekAfter(block: () -> Unit) {
        AutoCloseable(::selectWeek).use { block() }
    }

    /** Mở Dashboard với bộ lọc "7 days" theo điều kiện đầu của TC. Lựa chọn lưu theo tài khoản nên lượt trước có thể để lại khoảng khác. */
    protected fun openWeekDashboard(role: Role = Role.SYSTEM_ADMIN) {
        openDashboard(role)
        assertTrue(dashboard.waitUntil { dashboard.chartDates().isNotEmpty() }, "Bước 1: Biểu đồ Event Violations chưa tải")
        selectWeek()
    }

    private fun selectWeek() {
        if (dashboard.selectedPeriod() == DashboardPage.WEEK) return
        streams.clear()
        dashboard.selectPeriod(DashboardPage.WEEK)
        expectRange(0, DashboardApiClient.Range.WEEK)
        assertTrue(dashboard.waitUntil { dashboard.selectedPeriod() == DashboardPage.WEEK && dashboard.chartDates().size == 7 },
            "Đưa bộ lọc về 7 ngày trước hoặc sau TC")
    }

    /** Bộ lọc thời gian có đúng 3 lựa chọn: 7 ngày, 30 ngày, 6 tháng. */
    protected fun assertPeriodOptions(step: Int, vi: Boolean = false) {
        val options = dashboard.periodOptions()
        assertEquals(3, options.size, "Bước $step: Số lựa chọn của bộ lọc $options")
        val known = if (vi) listOf("7 ngày", "30 ngày", "6 tháng") else
            listOfNotNull(DashboardPage.WEEK, devText(step, "SF_DASH_30_DAYS_EN", "chữ EN của lựa chọn 30 ngày"), DashboardPage.MONTHS)
        assertTrue(options.containsAll(known), "Bước $step: Bộ lọc $options thiếu một trong các lựa chọn $known")
    }

    /** Chữ của lựa chọn 30 ngày do dev chốt, nên lấy lựa chọn còn lại của bộ lọc. */
    protected fun thirtyDays(step: Int): String = present(
        dashboard.periodOptions().singleOrNull { it != DashboardPage.WEEK && it != DashboardPage.MONTHS },
        "Bước $step: Bộ lọc thiếu lựa chọn 30 ngày",
    )

    /** Đổi bộ lọc sang [range]: đúng tham số request, trục của [panel] thành [labels], trang không tải lại. */
    protected fun choose(step: Int, range: String, labels: List<String>, panel: Panel = Panel.TREND) {
        clearNetwork()
        dashboard.selectPeriod(range)
        expectPeriod(step, range, labels, panel)
        expectRange(step, when (range) {
            DashboardPage.WEEK -> DashboardApiClient.Range.WEEK
            DashboardPage.MONTHS -> DashboardApiClient.Range.SIX_MONTHS
            else -> DashboardApiClient.Range.MONTH
        })
        assertNoReload(step)
    }

    protected fun expectPeriod(step: Int, range: String, labels: List<String>, panel: Panel = Panel.TREND) {
        assertTrue(dashboard.waitUntil(10_000) { dashboard.selectedPeriod() == range && dashboard.chartDates(panel) == labels },
            "Bước $step: Bộ lọc và nhãn trục chưa khớp $range")
    }

    /** Tiêu đề khối đúng chữ và không còn đuôi khoảng thời gian của bản cũ. */
    protected fun assertTitles(step: Int, items: List<Panel>, vi: Boolean = false) = items.forEach { item ->
        val lines = dashboard.panelTitleLines(item, vi)
        assertEquals(if (vi) item.vi else item.en, lines.firstOrNull(), "Bước $step: Tiêu đề biểu đồ")
        assertTrue(lines.none { line -> OLD_TAILS.any { line.contains(it, ignoreCase = true) } }, "Bước $step: Tiêu đề ${item.en} còn đuôi khoảng thời gian: $lines")
    }

    /** Chữ của tooltip tại mốc [label]; null khi tooltip chưa hiện hoặc đang ở mốc khác. */
    protected fun tooltip(panel: Panel, index: Int, label: String): String? =
        dashboard.chartTooltip(panel, index).joinToString(" ").takeIf { label in it }

    /** Số liệu đứng ngay sau nhãn [name] trong [text]; null khi không có. */
    protected fun figure(text: String, name: String): String? =
        Regex("""(?:^|\s)${Regex.escape(name)}\s*:?\s*([\d.,]+\s?%?|[—–-])(?=\s|$)""", RegexOption.IGNORE_CASE)
            .find(text)?.groupValues?.get(1)

    protected fun count(text: String, name: String): Int? = figure(text, name)?.replace(",", "")?.toIntOrNull()

    /** Các số hiện cạnh biểu đồ, ngoài vùng vẽ, có đủ [expected] đứng liền nhau theo thứ tự. */
    protected fun assertShownFigures(step: Int, panel: Panel, what: String, expected: List<String>) {
        fun shown() = dashboard.textOutsideChart(panel).flatMap { text -> FIGURE.findAll(text).map { it.value.replace(" ", "") } }
        assertTrue(dashboard.waitUntil { shown().windowed(expected.size).any { it == expected } },
            "Bước $step: $what kèm biểu đồ ${panel.en} là ${shown()}, cần $expected")
    }

    protected fun grouped(value: Int): String = String.format(Locale.US, "%,d", value)

    /** Dòng phụ của box Total Critical Events nêu số của hôm nay. */
    protected fun assertTodayNote(step: Int, vi: Boolean = false) {
        val note = devText(step, if (vi) "SF_DASH_TODAY_NOTE_VI" else "SF_DASH_TODAY_NOTE_EN", "dòng phụ nêu số của hôm nay") ?: return
        val label = (if (vi) DashboardPage.LABELS_VI else DashboardPage.LABELS)[2]
        assertTrue(dashboard.metricHasNote(label, note), "Bước $step: Ô $label thiếu dòng phụ \"$note\"")
    }

    protected fun expectRange(step: Int, range: DashboardApiClient.Range) {
        assertTrue(dashboard.waitUntil {
            apiCalls().any { it.path == DashboardApiClient.PATH && it.method == "GET" &&
                it.status == 200 && it.dashboardRange == range.code }
        }, "Bước $step: Thiếu GET /api/dashboard?range=${range.code} trả 200")
    }

    /** Chữ hoặc tên trường dev cung cấp trong [key]; còn trống thì ghi blocker và trả null để các phần khác vẫn được kiểm. */
    protected fun devText(step: Int, key: String, what: String): String? =
        EnvConfig.optional(key) ?: null.also { block("Bước $step cần dev xác nhận $key ($what)") }

    /** Đúng [count] chữ cách nhau bằng `|` trong [key]; còn trống thì ghi blocker và trả null. */
    protected fun devTexts(step: Int, key: String, what: String, count: Int): List<String>? {
        val texts = devText(step, key, what)?.split('|')?.map(String::trim) ?: return null
        if (texts.size != count || texts.distinct().size != count || texts.any(String::isEmpty)) blocked(step, "$key cần $count chữ khác nhau, cách nhau bằng |")
        return texts
    }

    /** Nhãn của các ô đã biết chữ; ô còn chờ dev thì không có trong kết quả và được ghi blocker. */
    protected fun boxLabels(step: Int, vi: Boolean = false, boxes: List<Box> = Box.entries): Map<Box, String> =
        boxes.mapNotNull { box ->
            val text = box.textOrKey(vi)
            val label = if (text.startsWith("SF_")) devText(step, text, "nhãn ô số liệu") else text
            label?.let { box to it }
        }.toMap()

    protected fun boxValues(step: Int, labels: Map<Box, String>): Map<Box, String> {
        val names = labels.values.toList()
        assertTrue(dashboard.waitUntil { dashboard.metrics(names).all { it != null } },
            "Bước $step: Chưa có đủ giá trị của các ô ${names.joinToString()}")
        return labels.keys.zip(dashboard.metrics(names)).associate { (box, value) ->
            box to present(value, "Bước $step: Thiếu giá trị ô ${labels[box]}")
        }
    }

    protected fun assertDevNumber(step: Int, key: String, what: String, expected: Number, result: ApiResult) =
        assertDevNumbers(step, key, what, listOf(expected), result)

    /**
     * Số tại các trường do dev đặt tên trong [key] phải bằng [expected]; chưa có tên trường thì ghi blocker.
     * [decimals]: số chữ số thập phân trang đang hiện, để so với API trả số chưa làm tròn.
     */
    protected fun assertDevNumbers(step: Int, key: String, what: String, expected: List<Number>, result: ApiResult, decimals: Int? = null) {
        val fields = devTexts(step, key, "tên trường $what", expected.size) ?: return
        val actual = fields.map { present(DashboardSpec.number(result, it), "Bước $step: API thiếu $what tại $it") }
        assertEquals(expected.map { plain(it) }, actual.map { plain(it, decimals) }, "Bước $step: $what qua API")
    }

    /** Trường do dev đặt tên trong [key] phải có mặt và là null; chưa có tên trường thì ghi blocker. */
    protected fun assertDevNull(step: Int, key: String, what: String, result: ApiResult) {
        val fields = devText(step, key, "tên trường $what")?.split('|')?.map(String::trim) ?: return
        assertTrue(fields.all { DashboardSpec.isNull(result, it) }, "Bước $step: $what phải là null (${fields.joinToString()})")
    }

    /** Số liệu mốc [label] của biểu đồ [what] ở API phải bằng [expected], null là chưa có dữ liệu; chưa có tên trường thì ghi blocker. */
    protected fun assertSeriesPoint(
        step: Int, key: String, what: String, label: String, expected: List<Number?>, result: ApiResult, decimals: Int? = null,
    ) {
        val text = devText(step, key, "mảng, mốc và ${expected.size} trường số liệu của $what, cách nhau bằng |") ?: return
        val fields = DashboardSpec.SeriesFields.parse(text, expected.size) ?: blocked(step, "$key cần ${expected.size + 2} tên cách nhau bằng |")
        val actual = present(DashboardSpec.valuesAt(result, fields, label), "Bước $step: API thiếu mốc $label của $what")
        assertEquals(expected.map { plain(it) }, actual.map { plain(it, decimals) }, "Bước $step: $what tại mốc $label qua API")
    }

    private fun plain(value: Number?, decimals: Int? = null): String? {
        val exact = BigDecimal((value ?: return null).toString())
        return (if (decimals == null) exact else exact.setScale(decimals, RoundingMode.HALF_UP)).stripTrailingZeros().toPlainString()
    }

    protected fun assertCriticalToday(step: Int, expected: Int, result: ApiResult = response(step)) =
        assertDevNumber(step, "SF_DASH_CRITICAL_TODAY_FIELD", "số event Critical trong ngày", expected, result)

    protected fun highTitle(step: Int, vi: Boolean = false): String? =
        devText(step, if (vi) "SF_DASH_HIGH_TITLE_VI" else "SF_DASH_HIGH_TITLE_EN", "tiêu đề Bảng Sự kiện High")

    protected fun totals(result: ApiResult, step: Int): DashboardSpec.CameraTotals =
        present(DashboardSpec.cameraTotals(result), "Bước $step: Thiếu số camera trong API")

    protected fun live(result: ApiResult, step: Int) =
        present(DashboardSpec.live(result), "Bước $step: Thiếu mảng criticalEvents")

    protected fun trend(result: ApiResult, step: Int) =
        present(DashboardSpec.trend(result), "Bước $step: Thiếu ngày, tổng hoặc breakdown của eventTrend7d")

    protected fun verifyCritical(step: Int, count: Int, startedAt: Long = System.nanoTime()) {
        assertTrue(observedWithin(startedAt) { critical() == count }, "Bước $step: Box phải thành $count")
    }

    protected fun assertStableCritical(step: Int, count: Int, noRows: List<EventPayload> = emptyList()) {
        assertFalse(dashboard.waitUntil(10_000) {
            critical() != count || noRows.any { dashboard.liveRow(it.detectedObject) != null }
        }, "Bước $step: Box hoặc khối Live đổi bởi event ngoài phạm vi")
    }

    protected fun assertNoReload(step: Int) {
        assertTrue(startedRequests().none { it.type == "document" }, "Bước $step: Trang tự tải lại")
    }

    protected fun mqtt(step: Int, isolated: Boolean = false) {
        fixture(step, "SF_CAMERA_ID", "Cần mã camera dùng để publish")
        fixture(step, "SF_MQTT_HOST", "Cần broker MQTT test")
        fixture(step, "SF_FARM_ID", "Cần farm MQTT test")
        if (isolated) gated(step, "SF_DASH_ISOLATED", "Cần lượt riêng và tạm dừng nguồn event ngoài TC")
    }

    protected fun event(
        title: String,
        severity: String = CRITICAL,
        timestamp: String = TestDataFactory.nowVnIso(),
        type: String = TestDataFactory.DEFAULT_EVENT_TYPE,
    ): EventPayload = TestDataFactory.eventPayload(
        "TCDASH $title $runId", severity, timestamp, eventType = type,
    )

    protected fun publish(step: Int, vararg payloads: EventPayload) {
        payloads.forEach { assertTrue(publishEvent(it), "Bước $step: Broker chưa xác nhận publish MQTT") }
    }

    protected fun publishTimed(step: Int, vararg payloads: EventPayload): Long {
        val beforeLast = payloads.dropLast(1)
        publish(step, *beforeLast.toTypedArray())
        val start = System.nanoTime()
        publish(step, payloads.last())
        val elapsed = (System.nanoTime() - start) / 1_000_000
        assertTrue(elapsed < LIVE_LIMIT, "Bước $step: Broker xác nhận sau thời hạn 5 giây")
        return start
    }

    protected fun observedWithin(
        startedAt: Long,
        budgetMs: Long = LIVE_LIMIT,
        page: BasePage = dashboard,
        condition: () -> Boolean,
    ): Boolean {
        val budgetNs = budgetMs * 1_000_000
        val remainingMs = (budgetNs - (System.nanoTime() - startedAt)) / 1_000_000
        if (remainingMs <= 0) return false
        return page.waitUntil(remainingMs) {
            condition() && System.nanoTime() - startedAt <= budgetNs
        }
    }

    /**
     * [condition] phải đúng trong [limitMs] kể từ [startedAt], là mốc do dev hoặc kỹ thuật xác nhận.
     * Xác nhận tới muộn mà trang đã đúng thì ghi blocker vì không đo được thời hạn; trang vẫn sai thì Fail.
     */
    protected fun assertConfirmedWithin(step: Int, startedAt: Long, limitMs: Long, message: String, condition: () -> Boolean) {
        val timing = timing(startedAt, limitMs, LIVE_LIMIT, { budget, check -> dashboard.waitUntil(budget, check) }, condition = condition)
        assertTrue(timing != Timing.MISSED, "Bước $step: $message")
        if (timing == Timing.UNMEASURED) block("Bước $step chưa đo được thời hạn ${limitMs / 1_000} giây vì xác nhận tới muộn, cần chạy lại")
    }

    /**
     * Số liệu đứng yên qua hai lần đọc liền nhau, để event của nguồn khác tới giữa hai lần đọc không làm TC Fail sai (PB-093).
     * Chỉ so `key` của hai lần đọc với nhau, không so với số mong đợi.
     */
    protected fun <T : Any> steady(step: Int, key: (T) -> Any? = { it }, read: () -> T): T =
        settled(STEADY_READS, { dashboard.waitUntil(LIVE_LIMIT) { false } }, key, read)
            ?: blocked(step, "số liệu vẫn đổi sau $STEADY_READS lần đọc, cần lượt chạy không có nguồn event khác")

    protected fun status(step: Int, event: EventPayload, expected: String) {
        navBar.clickMenu(EVENTS_MENU)
        assertTrue(events.waitForPath(EventsPage.PATH), "Bước $step: Chưa mở AI Events")
        assertTrue(events.chooseAllTime(), "Bước $step: Không chọn được All time")
        assertTrue(events.waitUntil { events.hasDetection(event.detectedObject) }, "Bước $step: Không tìm thấy event vừa tạo")
        assertEquals(NEW, events.status(event.detectedObject), "Bước $step: Fixture phải có trạng thái New")
        events.changeStatus(event.detectedObject, expected)
        if (expected == EventsPage.RESOLVED) {
            assertFalse(ConfirmDialogPage().isOpen(), "Bước $step: Resolve không hiện hộp xác nhận")
        }
        assertEquals(expected, events.status(event.detectedObject), "Bước $step: Status chưa đổi tức thì")
    }

    protected fun backToDashboard(step: Int) {
        navBar.clickMenu(DASH_MENU)
        assertTrue(dashboard.waitForPath(DashboardPage.PATH), "Bước $step: Chưa về Dashboard")
    }

    protected fun assertSeedRows(step: Int, vararg seeds: EventPayload) {
        assertTrue(dashboard.waitUntil(LIVE_LIMIT) {
            seeds.all { dashboard.liveRow(it.detectedObject) != null }
        }, "Bước $step: Thiếu dòng Live đã dựng")
    }

    /** Chờ dev hoặc kỹ thuật xác nhận thao tác [label]; [details] là nội dung gửi kèm. Trả mốc thời gian của xác nhận. */
    internal fun signal(checkpoints: InstallationCheckpoints, label: String, step: Int, details: List<String> = emptyList()): Long {
        val request = checkpoints.request(label, details)
        log.info("Bước {}: chờ xác nhận {}", step, request.label)
        val confirmed = checkpoints.await(request) ?: blocked(step, "Chưa nhận xác nhận $label")
        return System.nanoTime() - Duration.between(confirmed, Instant.now()).toNanos()
    }

    protected fun fixture(step: Int, key: String, condition: String): String =
        EnvConfig.optional(key) ?: blocked(step, "$condition ($key)")

    protected fun gated(step: Int, key: String, condition: String) {
        if (!EnvConfig.boolean(key, false)) blocked(step, "$condition ($key)")
    }

    protected fun <T : Any> present(value: T?, message: String): T {
        assertNotNull(value, message)
        return value
    }

    protected fun now(): OffsetDateTime = OffsetDateTime.now(VN)

    protected fun duringDay(step: Int): LocalDate {
        if (now().toLocalTime() !in LocalTime.of(0, 5)..LocalTime.of(23, 49, 59)) {
            blocked(step, "Xếp lịch 00:05–23:50 giờ Việt Nam")
        }
        return today
    }

    protected fun eventDisplayTime(event: EventPayload): List<String> {
        val time = OffsetDateTime.parse(event.ts).atZoneSameInstant(VN)
        return listOf(time.format(DATE_LABEL), time.format(TIME_LABEL))
    }

    protected fun dayLabels(end: LocalDate): List<String> =
        (6L downTo 0L).map { end.minusDays(it).format(DAY_LABEL) }

    protected fun stamp(day: LocalDate, time: LocalTime): String =
        TestDataFactory.vnIso(day.atTime(time).atZone(VN).toOffsetDateTime())

    companion object {
        private val MONTH = DateTimeFormatter.ofPattern("MM/yyyy")
        const val CRITICAL = "Critical"
        const val HIGH = "High"
        const val MEDIUM = "Medium"
        const val LOW = "Low"
        const val NEW = "New"
        val FACE_LABELS = listOf("Approved", "Denied", "Unknown")
        const val DASH_MENU = "Dashboard"
        const val EVENTS_MENU = "AI Events"
        const val LIVE_LIMIT = 5_000L
        const val UPDATE_LIMIT = 60_000L
        private const val STEADY_READS = 6
        val VN: ZoneId = ZoneId.of("Asia/Ho_Chi_Minh")
        val DAY_LABEL: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM")
        val DATE_LABEL: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")
        val TIME_LABEL: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss")
        private val OLD_TAILS = listOf("24h", "Last 7 Days", "Last 10 Sessions", "7 days", "7 ngày qua", "10 lần gần nhất")
        private val FIGURE = Regex("""\d+(?:[.,]\d+)*\s?%?""")
        private val PAIR = Regex("""([\d,]+) / ([\d,]+)""")
    }
}
