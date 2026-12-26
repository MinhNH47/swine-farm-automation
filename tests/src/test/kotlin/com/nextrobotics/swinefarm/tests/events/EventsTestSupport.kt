package com.nextrobotics.swinefarm.tests.events

import com.google.gson.JsonObject
import com.nextrobotics.swinefarm.api.client.EventApiClient
import com.nextrobotics.swinefarm.api.client.MqttEventPublisher
import com.nextrobotics.swinefarm.api.spec.EventResponseSpec
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.core.utils.TimeText
import com.nextrobotics.swinefarm.pages.common.LayoutPage
import com.nextrobotics.swinefarm.pages.events.EventDetailPage
import com.nextrobotics.swinefarm.pages.events.EventsPage
import com.nextrobotics.swinefarm.tests.support.BlockerTest
import com.nextrobotics.swinefarm.tests.support.ClosedToday
import com.nextrobotics.swinefarm.tests.support.EventFixtures
import com.nextrobotics.swinefarm.tests.support.EventFixtures.CameraFixture
import com.nextrobotics.swinefarm.tests.support.EventFixtures.Seed
import com.nextrobotics.swinefarm.tests.support.InstallationCheckpoints
import com.nextrobotics.swinefarm.tests.support.eventConfig
import com.nextrobotics.swinefarm.tests.support.rateProblem
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.assertNotNull
import java.nio.file.Path
import java.time.Duration
import java.time.Instant
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

@Tag("TCEVT")
abstract class EventsTestSupport : BlockerTest() {

    protected val events = EventsPage()
    protected val detail = EventDetailPage()
    protected val layout = LayoutPage()
    override val captureSessionArtifacts = false
    private val fixtures = EventFixtures("TCEVT", events) { tokenOf() }

    /** Box đếm lại từ đầu lúc 00:00 nên số liệu trước và sau mốc này không so được. */
    private val startedOn = today

    private val checkpoints by lazy {
        InstallationCheckpoints(Path.of(config(1, "SF_TCEVT_CHECKPOINTS", "Cần thư mục tệp ready/confirmed để phối hợp thao tác")), testId)
    }

    @AfterEach
    fun disconnectEventsBroker() {
        fixtures.close()
    }

    protected fun openList(step: Int, role: Role = Role.SYSTEM_ADMIN) {
        checkRole(step, role)
        loginAs(role)
        events.open()
        assertTrue(events.waitForPath(EventsPage.PATH, 10_000) && events.heading(), "Bước $step: mở danh sách AI Events")
    }

    protected fun checkRole(step: Int, role: Role) {
        needs(step, EnvConfig.hasCredentials(role), "Thiếu ${role.userKey} hoặc ${role.passKey}")
    }

    protected fun config(step: Int, key: String, reason: String, default: String? = null): String =
        eventConfig(step, key, reason, default)

    protected fun <T : Any> requiredValue(value: T?, message: String): T {
        assertNotNull(value, message)
        return value
    }

    protected fun needs(step: Int, ready: Boolean, reason: String) {
        if (!ready) blocked(step, reason)
    }

    protected fun isolatedFeed(step: Int) = needs(
        step, EnvConfig.boolean("SF_TCEVT_ISOLATED_FEED", false),
        "Cần dev xác nhận đã dừng pipeline AI thật và dành nguồn event cho lượt này (SF_TCEVT_ISOLATED_FEED)",
    )

    // ── Bước do người thao tác ────────────────────────────────────────────────

    /** Ghi tệp `<label>.ready` kèm [details] cho người thao tác. */
    internal fun handOver(step: Int, label: String, details: List<String>): InstallationCheckpoints.Request =
        checkpoints.request(label, details).also { log.info("Bước {}: chờ người thao tác ở {}", step, it.label) }

    /** Giờ người thao tác xác nhận đã làm xong [label]; null khi quá 10 phút. */
    protected fun awaitOperator(step: Int, label: String, vararg details: String): Instant? =
        checkpoints.await(handOver(step, label, details.toList()))

    protected fun operatorDone(step: Int, label: String, vararg details: String): Instant =
        awaitOperator(step, label, *details) ?: blocked(step, "chưa có xác nhận $label")

    /** Để trôi tới [end], trang vẫn nhận sự kiện trong lúc chờ. */
    protected fun pauseUntil(end: Instant) {
        val left = Duration.between(Instant.now(), end).toMillis()
        if (left > 0) events.waitUntil(left + OPEN_LIMIT) { Instant.now() >= end }
    }

    protected fun camera(step: Int, secondary: Boolean = false): CameraFixture =
        if (secondary) fixtures.camera(step, config(step, "SF_TCEVT_CAMERA_2_ID", "Cần camera thứ hai ở khu vực khác"))
        else fixtures.camera(step)

    protected fun broker(step: Int): MqttEventPublisher = fixtures.broker(step)

    protected fun publish(
        step: Int,
        description: String,
        camera: CameraFixture,
        severity: String = MEDIUM,
        type: String = PPE,
        time: Instant = Instant.now().truncatedTo(ChronoUnit.SECONDS),
        note: String? = null,
    ): Seed = fixtures.publish(step, description, camera, severity, type, time, note)

    protected fun seededId(seed: Seed, step: Int, limit: Int = 50): String = fixtures.seededId(seed, step, limit)

    protected fun expectRows(step: Int, vararg seeds: Seed) {
        seeds.forEach { assertTrue(events.waitForEvent(it.marker), "Bước $step: bảng có dòng ${it.marker}") }
    }

    protected fun confirmMatches(step: Int, all: List<Seed>, expected: List<Seed>) {
        expected.forEach { assertTrue(events.hasDetection(it.marker), "Bước $step: thiếu dòng ${it.marker}") }
        (all - expected.toSet()).forEach { assertFalse(events.hasDetection(it.marker), "Bước $step: lọt dòng ${it.marker}") }
    }

    protected fun list(step: Int, vararg params: Pair<String, Any>): EventResponseSpec.EventList =
        EventApiClient(tokenOf()).use { client -> readList(step, client.list(params.toMap())) }

    protected fun firstPage(step: Int): EventResponseSpec.EventList = list(step, "limit" to 50, "offset" to 0)

    protected fun readList(step: Int, result: ApiResult): EventResponseSpec.EventList {
        assertEquals(200, result.status, "Bước $step: GET /api/events")
        return requiredValue(EventResponseSpec.list(result), "Bước $step: cấu trúc items, total, limit, offset")
    }

    protected fun serverList(
        step: Int, vararg query: Pair<String, String>, absent: Set<String> = emptySet(), action: () -> Unit,
    ): EventResponseSpec.EventList {
        val call = requiredValue(events.captureList(query.toMap(), absent, action),
            "Bước $step: GET /api/events phải có ${query.toMap()} và bỏ các tham số $absent")
        val response = readList(step, call.result)
        val ids = response.items.map { requiredValue(EventResponseSpec.id(it), "Bước $step: mỗi item có mã") }
        listOf(
            "severity" to EventResponseSpec::severity, "status" to EventResponseSpec::status,
            "eventType" to EventResponseSpec::type, "zone" to EventResponseSpec::zone,
            "camera" to EventResponseSpec::camera,
        ).forEach { (key, valueOf) ->
            val expected = call.query[key]?.singleOrNull()
            if (expected != null) {
                assertTrue(response.items.all { valueOf(it) == expected }, "Bước $step: items đúng bộ lọc $key")
            }
        }
        assertTrue(events.waitUntil(5_000) { events.rows().map { it.id } == ids }) {
            "Bước $step: bảng dùng đúng thứ tự items trả về (UI ${events.rows().size} dòng, response ${ids.size} dòng)"
        }
        return response
    }

    protected fun count(step: Int): EventsPage.Count {
        assertTrue(events.waitUntil { events.count() != null }, "Bước $step: hiện dòng đếm")
        return requiredValue(events.count(), "Bước $step: định dạng dòng đếm")
    }

    protected fun countWithFixture(step: Int, minimum: Int): EventsPage.Count {
        val total = list(step, "limit" to 1).total
        needs(step, total >= minimum, "Cần tối thiểu $minimum event")
        assertTrue(events.waitUntil { events.count()?.let { it.total >= minimum && it.from > 0 } == true },
            "Bước $step: chờ dòng đếm tải dữ liệu đã có trong API")
        return count(step)
    }

    protected fun compareTable(step: Int, api: EventResponseSpec.EventList) {
        assertEquals(api.items.map(EventResponseSpec::id), events.rows().map { it.id }, "Bước $step: thứ tự mã event")
        assertEquals(api.total, count(step).total, "Bước $step: tổng ở dòng đếm và API")
    }

    protected fun allServerItems(step: Int, vararg filter: Pair<String, Any>): List<JsonObject> {
        val batch = 500
        val first = list(step, *filter, "limit" to batch, "offset" to 0)
        val pages = listOf(first) + (batch until first.total step batch).map { offset ->
            list(step, *filter, "limit" to batch, "offset" to offset)
        }
        pages.forEachIndexed { index, page ->
            val offset = index * batch
            assertEquals(offset to batch, page.offset to page.limit, "Bước $step: offset và limit của trang API")
            assertEquals(first.total, page.total, "Bước $step: tổng ổn định trong lượt đọc API")
            assertEquals(minOf(batch, first.total - offset), page.items.size, "Bước $step: đủ phần tử tại offset $offset")
        }
        val all = pages.flatMap { it.items }
        val ids = all.map { requiredValue(EventResponseSpec.id(it), "Bước $step: ID item có giá trị") }
        assertEquals(first.total, ids.toSet().size, "Bước $step: bao phủ toàn bộ ID, không trùng")
        return all
    }

    // ── 4 box theo ngày hôm nay ───────────────────────────────────────────────

    /** Bốn box đúng thứ tự: nhãn 3 box đầu theo biến [key] do dev cung cấp, box cuối là [rate]. */
    protected fun assertBoxLabels(step: Int, key: String, rate: String) {
        val labels = events.metrics().map { it.label }
        assertEquals(4, labels.size, "Bước $step: đủ bốn box")
        assertEquals(rate, labels.last(), "Bước $step: nhãn box tỷ lệ báo động giả")
        assertDevText(key, labels.take(3), step, "nhãn 3 box đầu")
    }

    /** Số ở 3 box đầu; null khi box đang tải lại. */
    protected fun boxNumbers(values: List<String> = events.summaryValues()): List<Int>? =
        values.take(3).mapNotNull { it.filter(Char::isDigit).toIntOrNull() }.takeIf { values.size == 4 && it.size == 3 }

    protected fun metricNumbers(step: Int): List<Int> = requiredValue(boxNumbers(), "Bước $step: ba box đầu có số nguyên")

    protected fun awaitMetrics(step: Int, started: Long = System.nanoTime(), predicate: (List<String>) -> Boolean) {
        val updated = observeWithin(events, started, BOX_LIMIT) { predicate(events.summaryValues()) }
        requireSameDay(step)
        assertTrue(updated, "Bước $step: số liệu box cập nhật trong 5 giây kể từ thao tác")
    }

    /** [read] giữ [expected] suốt 5 giây từ [started]. [read] trả null lúc box đang tải lại, không tính là đổi. */
    protected fun <T : Any> assertHolds(step: Int, what: String, expected: T, started: Long = System.nanoTime(), read: () -> T?) {
        var shown = read()
        if (shown == null || shown == expected) {
            observeWithin(events, started, BOX_LIMIT) {
                shown = read() ?: shown
                shown != null && shown != expected
            }
        }
        requireSameDay(step)
        assertEquals(expected, shown, "Bước $step: $what giữ nguyên trong 5 giây")
    }

    protected fun requireSameDay(step: Int) = needs(step, today == startedOn, "Qua 00:00 trong lúc chạy nên box đã đếm lại, cần chạy lại")

    protected fun summaryResponse(step: Int): ApiResult = EventApiClient(tokenOf()).use { client ->
        client.summary().also { assertEquals(200, it.status, "Bước $step: GET /api/events/summary") }
    }

    /** Số liệu hôm nay của 3 box đầu trong [result]; chưa có tên trường thì ghi blocker và trả null. */
    protected fun todayFields(step: Int, result: ApiResult): List<Int>? {
        val names = EnvConfig.optional(SUMMARY_FIELDS_KEY)?.split('|')?.map(String::trim)
        if (names == null) {
            block("Bước $step cần dev xác nhận $SUMMARY_FIELDS_KEY (tên trường của 3 box đầu trong GET /api/events/summary)")
            return null
        }
        needs(step, names.size == 3, "$SUMMARY_FIELDS_KEY cần đúng 3 tên trường cách nhau bằng |")
        return requiredValue(EventResponseSpec.integers(result, names), "Bước $step: response có số nguyên ở các trường $names")
    }

    /** Chữ box tỷ lệ phải hiện theo `falsePositiveRate` trong [result]. */
    protected fun apiRate(step: Int, result: ApiResult): String {
        val body = requiredValue(EventResponseSpec.event(result), "Bước $step: body của GET /api/events/summary")
        val rate = requiredValue(body.get("falsePositiveRate"), "Bước $step: response có falsePositiveRate")
        if (rate.isJsonNull) return DASH
        return String.format(Locale.ROOT, "%.1f%%",
            requiredValue(EventResponseSpec.falsePositiveRate(result), "Bước $step: falsePositiveRate là số hoặc null"))
    }

    /** Đếm trên toàn danh sách của API, không dùng tham số lọc ngày. */
    protected fun closedToday(step: Int): ClosedToday {
        fun count(status: String) = ClosedToday.count(shownItems(step, status), startedOn)
            ?: blocked(step, "event $status trong API không có giờ đọc được")
        return ClosedToday(count(RESOLVED), count(FALSE_POSITIVE)).also { requireSameDay(step) }
    }

    /** Event có [status] mà web hiện. API trả thêm mức Low thì ghi log riêng, để số lệch không bị hiểu nhầm là sai công thức. */
    private fun shownItems(step: Int, status: String, vararg filter: Pair<String, Any>): List<JsonObject> {
        val items = allServerItems(step, "status" to status, *filter)
        val shown = ClosedToday.shown(items)
        if (shown.size < items.size) log.warn("Bước {}: GET /api/events trả {} event {} mức Low, không tính vào box", step, items.size - shown.size, status)
        return shown
    }

    /** Lỗi của box tỷ lệ quanh lần đổi Status cuối [change]: phải đang đúng [from] trước, thành [to] trong 5 giây sau. null khi đúng. */
    protected fun watchRate(from: ClosedToday, to: ClosedToday, change: () -> Unit): String? =
        rateProblem(from, to, { events.falsePositiveRate(false) }, { started, shown -> observeWithin(events, started, BOX_LIMIT, shown) }, change)

    /** false khi số event đã đóng hôm nay làm tỷ lệ [from] và [to] trùng nhau, lúc đó ghi blocker vì không thấy được box đổi. */
    protected fun rateMoves(step: Int, from: ClosedToday, to: ClosedToday): Boolean {
        if (from.rate != to.rate) return true
        block("Bước $step chưa thấy được box đổi: tỷ lệ hôm nay là ${from.rate} cả trước và sau khi đổi Status, cần chạy lại khi số event đã đóng khác đi")
        return false
    }

    /** Số event của 2 request theo Status, lọc từ 00:00 hôm nay bằng tham số dev cung cấp; chưa có thì ghi blocker và trả null. */
    protected fun filteredToday(step: Int): ClosedToday? {
        val template = EnvConfig.optional(TODAY_QUERY_KEY)
        if (template == null) {
            block("Bước $step cần dev xác nhận $TODAY_QUERY_KEY (tham số lọc từ 00:00 hôm nay của GET /api/events)")
            return null
        }
        val midnight = startedOn.atStartOfDay(TimeText.VN_ZONE).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)
        val filter = template.replace("{from}", midnight).split('&')
            .map { it.substringBefore('=').trim() to it.substringAfter('=', "").trim() }
        needs(step, filter.all { (name, value) -> name.isNotEmpty() && value.isNotEmpty() }, "$TODAY_QUERY_KEY sai dạng tham_số={from}")
        fun count(status: String) = shownItems(step, status, *filter.toTypedArray()).size
        return ClosedToday(count(RESOLVED), count(FALSE_POSITIVE))
    }

    // ── Chi tiết, đổi Status ──────────────────────────────────────────────────

    protected fun byId(step: Int, id: String): JsonObject = EventApiClient(tokenOf()).use { api ->
        val result = api.byId(id)
        assertEquals(200, result.status, "Bước $step: GET /api/events/{id}")
        requiredValue(EventResponseSpec.event(result), "Bước $step: body chi tiết event")
    }

    protected fun openDetail(step: Int, id: String, target: EventDetailPage = detail) {
        val started = System.nanoTime()
        target.open(id)
        assertTrue(target.waitForDetail(10_000) == id && target.waitForContent(10_000) &&
            System.nanoTime() - started <= 10_000_000_000L, "Bước $step: mở nội dung đúng event")
    }

    protected fun changeRow(step: Int, seed: Seed, status: String) {
        assertTrue(events.hasDetection(seed.marker), "Bước $step: tìm đúng fixture trước khi đổi")
        events.changeStatus(seed.marker, status)
        assertTrue(events.waitForStatus(seed.marker, status), "Bước $step: trạng thái dòng đổi thành $status")
        assertFalse(events.dialogVisible(), "Bước $step: thao tác không có hộp xác nhận")
    }

    protected fun assertActivePage(step: Int, page: Int) {
        assertColor(BLUE, events.paging(page.toString()).colors.background, "Bước $step: nền số trang đang chọn")
        assertColor(WHITE, events.paging(page.toString()).colors.text, "Bước $step: chữ số trang đang chọn")
    }

    protected companion object {
        const val PPE = "PPE"
        const val MEDIUM = "Medium"
        const val CRITICAL = "Critical"
        const val HIGH = "High"
        const val LOW = "Low"
        const val NEW = "New"
        const val RESOLVED = EventsPage.RESOLVED
        const val FALSE_POSITIVE = EventsPage.FALSE_POSITIVE
        const val MARK_FALSE_POSITIVE = "Mark as False Positive"
        const val RESOLVE_SELECTED = "Resolve Selected"
        const val DISINFECTION = "Disinfection"
        const val FACE_RECOGNITION = "Face Recognition"
        const val PIG_COUNTING = "Pig Counting"
        const val CAMERA_OFFLINE = "Camera Offline"
        const val ALL_SEVERITY = "All Severity"
        const val ALL_STATUS = "All Status"
        const val ALL_TYPES = "All Types"
        const val ALL_ZONES = "All Zones"
        const val ALL_CAMERAS = "All Cameras"
        const val ALL_TIME = "All time"
        const val LAST_HOUR = "Last hour"
        const val MOST_RECENT = "Most recent"
        const val SORT_SEVERITY = "Severity (High to low)"
        const val SORT_ZONE = "Zone (A-Z)"
        const val SORT_TYPE = "Event Type (A-Z)"
        const val SORT_CAMERA = "Camera (A-Z)"
        const val FILTER = "Filter"
        const val RESET = "Reset"
        const val EVENTS_MENU = "AI Events"
        const val BLUE = "#155DFC"
        const val WHITE = "#FFFFFF"
        const val PALE_BLUE = "#EFF6FF"
        const val RED = "#E7000B"
        const val ORANGE = "#F54900"
        const val GREEN = "#00A63E"
        const val GRAY = "#99A1AF"
        const val DASH = ClosedToday.NO_RATE
        const val BOX_LIMIT = 5_000L
        const val BOXES_EN_KEY = "SF_TCEVT_BOXES_EN"
        private const val SUMMARY_FIELDS_KEY = "SF_TCEVT_SUMMARY_FIELDS"
        private const val TODAY_QUERY_KEY = "SF_TCEVT_TODAY_QUERY"
        val SEVERITIES = listOf(CRITICAL, HIGH, MEDIUM, LOW)
    }
}
