package com.nextrobotics.swinefarm.tests.events

import com.google.gson.JsonObject
import com.nextrobotics.swinefarm.api.client.CameraApiClient
import com.nextrobotics.swinefarm.api.client.EventApiClient
import com.nextrobotics.swinefarm.api.client.MqttEventPublisher
import com.nextrobotics.swinefarm.api.spec.CameraListSpec
import com.nextrobotics.swinefarm.api.spec.EventResponseSpec
import com.nextrobotics.swinefarm.api.spec.NavEventSpec
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.core.utils.TimeText
import com.nextrobotics.swinefarm.data.model.EventPayload
import com.nextrobotics.swinefarm.pages.common.LayoutPage
import com.nextrobotics.swinefarm.pages.events.EventDetailPage
import com.nextrobotics.swinefarm.pages.events.EventsPage
import com.nextrobotics.swinefarm.tests.support.AppTest
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.assertNotNull
import org.opentest4j.TestAbortedException
import java.time.Instant
import java.time.temporal.ChronoUnit

@Tag("TCEVT")
abstract class EventsTestSupport : AppTest() {

    protected val events = EventsPage()
    protected val detail = EventDetailPage()
    protected val layout = LayoutPage()
    override val captureSessionArtifacts = false
    private var publisher: MqttEventPublisher? = null

    protected data class CameraFixture(val id: String, val zone: String)
    protected data class Seed(val marker: String, val camera: CameraFixture, val time: Instant)

    @AfterEach
    fun disconnectEventsBroker() {
        publisher?.close()
    }

    protected fun openList(step: Int, role: Role = Role.SYSTEM_ADMIN, mobile: Boolean = false) {
        checkRole(step, role)
        loginAs(role, waitForSidebar = !mobile)
        events.open()
        assertTrue(events.waitForPath(EventsPage.PATH, 10_000) && events.heading(), "Bước $step: mở danh sách AI Events")
    }

    protected fun checkRole(step: Int, role: Role) {
        needs(step, EnvConfig.hasCredentials(role), "Thiếu ${role.userKey} hoặc ${role.passKey}")
    }

    protected fun config(step: Int, key: String, reason: String, default: String? = null): String =
        EnvConfig.optional(key) ?: default ?: blocked(step, "$reason ($key)")

    protected fun <T : Any> requiredValue(value: T?, message: String): T {
        assertNotNull(value, message)
        return value
    }

    protected fun needs(step: Int, ready: Boolean, reason: String) {
        if (!ready) blocked(step, reason)
    }

    protected fun blocked(step: Int, reason: String): Nothing =
        throw TestAbortedException("Blocked | Bước $step: $reason")

    protected fun isolatedFeed(step: Int) = needs(
        step, EnvConfig.boolean("SF_TCEVT_ISOLATED_FEED", false),
        "Cần dev xác nhận đã dừng pipeline AI thật và dành nguồn event cho lượt này (SF_TCEVT_ISOLATED_FEED)",
    )

    protected fun camera(step: Int, secondary: Boolean = false): CameraFixture {
        checkRole(step, Role.SYSTEM_ADMIN)
        val id = if (secondary) config(step, "SF_TCEVT_CAMERA_2_ID", "Cần camera thứ hai ở khu vực khác")
            else config(step, "SF_CAMERA_ID", "Cần mã camera đã xác minh", "FaceID")
        val list = CameraApiClient(tokenOf()).use { it.list() }
        assertEquals(200, list.status, "Bước $step: GET danh sách camera")
        val camera = CameraListSpec.cameras(list).singleOrNull { it.identity == id }
            ?: blocked(step, "Cần camera fixture tồn tại duy nhất trong GET /api/cameras")
        val zone = camera.zone?.takeIf(String::isNotBlank) ?: blocked(step, "Camera fixture phải có khu vực")
        if (!secondary && id == "FaceID") needs(step, zone == "Office Area", "Camera FaceID phải thuộc Office Area")
        return CameraFixture(id, zone)
    }

    protected fun broker(step: Int): MqttEventPublisher {
        publisher?.let { return it }
        config(step, "SF_MQTT_HOST", "Cần địa chỉ broker của môi trường test")
        val mqtt = MqttEventPublisher.fromEnv()
        if (!mqtt.probeConnection()) {
            mqtt.close()
            blocked(step, "MQTT CONNECT không thành công, cần broker đang nhận kết nối từ máy test")
        }
        publisher = mqtt
        return mqtt
    }

    protected fun publish(
        step: Int,
        description: String,
        camera: CameraFixture,
        severity: String = MEDIUM,
        type: String = PPE,
        time: Instant = Instant.now().truncatedTo(ChronoUnit.SECONDS),
        note: String? = null,
    ): Seed {
        val marker = "TCEVT $description $runId"
        val payload = EventPayload(type, severity, camera.id, camera.zone, marker, time.atZone(TimeText.VN_ZONE).toOffsetDateTime().toString(), note)
        assertTrue(broker(step).publish(payload), "Bước $step: broker xác nhận MQTT publish")
        return Seed(marker, camera, time)
    }

    protected fun seededId(seed: Seed, step: Int, limit: Int = 50): String =
        EventApiClient(tokenOf()).use { api ->
            var id: String? = null
            assertTrue(events.waitUntil(10_000) {
                val result = api.list(limit)
                id = NavEventSpec.find(result, seed.marker)?.id
                    ?: EventResponseSpec.find(result, seed.marker)?.let(EventResponseSpec::id)
                id != null
            }, "Bước $step: event của lượt chạy xuất hiện trong API")
            requiredValue(id, "Bước $step: mã event fixture")
        }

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

    protected fun summaryResponse(step: Int, filters: Map<String, String> = emptyMap()): ApiResult = EventApiClient(tokenOf()).use { client ->
        client.summary(filters).also { assertEquals(200, it.status, "Bước $step: GET /api/events/summary") }
    }

    protected fun summary(step: Int, filters: Map<String, String> = emptyMap()): EventResponseSpec.Summary = requiredValue(
        EventResponseSpec.summary(summaryResponse(step, filters)), "Bước $step: yêu cầu newEvents, criticalEvents, warningEvents, falsePositiveRate",
    )

    protected fun metricNumbers(step: Int): List<Int> =
        events.summaryValues().take(3).map { value ->
            requiredValue(value.filter(Char::isDigit).toIntOrNull(), "Bước $step: số nguyên ở box")
        }.also { assertEquals(3, it.size, "Bước $step: ba box đếm") }

    protected fun awaitMetrics(step: Int, started: Long = System.nanoTime(), predicate: (List<String>) -> Boolean) {
        val budget = 5_000L - (System.nanoTime() - started) / 1_000_000L
        assertTrue(budget > 0 && events.waitUntil(budget) { predicate(events.summaryValues()) } &&
            System.nanoTime() - started <= 5_000_000_000L, "Bước $step: số liệu box cập nhật trong 5 giây kể từ thao tác")
    }

    protected fun newCountIs(values: List<String>, expected: Int): Boolean =
        values.firstOrNull()?.filter(Char::isDigit)?.toIntOrNull() == expected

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
        val BOXES_EN = listOf("New Events", CRITICAL, MEDIUM, "False Positive Rate")
        const val NEW = "New"
        const val RESOLVED = EventsPage.RESOLVED
        const val FALSE_POSITIVE = EventsPage.FALSE_POSITIVE
        const val MARK_FALSE_POSITIVE = "Mark as False Positive"
        const val RESOLVE_SELECTED = "Resolve Selected"
        const val DISINFECTION = "Disinfection"
        const val FACE_RECOGNITION = "Face Recognition"
        const val PIG_COUNTING = "Pig Counting"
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
        val SEVERITIES = listOf(CRITICAL, HIGH, MEDIUM, LOW)
    }
}
