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
import com.nextrobotics.swinefarm.pages.common.LayoutPage
import com.nextrobotics.swinefarm.pages.events.EventsPage
import com.nextrobotics.swinefarm.tests.support.AppTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assumptions.abort
import org.junit.jupiter.api.assertNotNull
import com.nextrobotics.swinefarm.tests.installation.InstallationCheckpoints
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

abstract class DashboardTestSupport : AppTest() {
    override val captureSessionArtifacts = false
    protected val dashboard = DashboardPage()
    protected val layout = LayoutPage()
    protected val events = EventsPage()

    protected fun monthLabels(end: LocalDate) = (5L downTo 0L).map { end.minusMonths(it).format(MONTH) }

    protected fun openDashboard(role: Role = Role.SYSTEM_ADMIN, mobile: Boolean = false) {
        loginAs(role, waitForSidebar = !mobile)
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
        AutoCloseable {
            if (dashboard.selectedPeriod() != DashboardPage.WEEK) {
                clearNetwork()
                dashboard.selectPeriod(DashboardPage.WEEK)
                expectRange(0, DashboardApiClient.Range.WEEK)
                assertTrue(dashboard.waitUntil { dashboard.selectedPeriod() == DashboardPage.WEEK },
                    "Khôi phục bộ lọc 7 ngày sau TC")
            }
        }.use { block() }
    }

    protected fun expectRange(step: Int, range: DashboardApiClient.Range) {
        assertTrue(dashboard.waitUntil {
            apiCalls().any { it.path == DashboardApiClient.PATH && it.method == "GET" &&
                it.status == 200 && it.dashboardRange == range.code }
        }, "Bước $step: Thiếu GET /api/dashboard?range=${range.code} trả 200")
    }

    protected fun allLabels(vi: Boolean): List<String> = if (vi) {
        DashboardPage.LABELS_VI + listOf(
            fixture(4, "SF_DASH_DIFFERENCE_VI", "Cần nhãn chênh lệch đếm heo"),
            "Vi phạm PPE", "Thời gian hiển thị cảnh báo", "Thời gian xử lý sự kiện",
        )
    } else {
        DashboardPage.LABELS + listOf(
            fixture(4, "SF_DASH_DIFFERENCE_EN", "Cần nhãn chênh lệch đếm heo"),
            fixture(4, "SF_DASH_PPE_EN", "Cần nhãn Vi phạm PPE"),
            fixture(4, "SF_DASH_ALERT_TIME_EN", "Cần nhãn thời gian hiển thị cảnh báo"),
            fixture(4, "SF_DASH_PROCESS_TIME_EN", "Cần nhãn thời gian xử lý"),
        )
    }

    protected fun totals(result: ApiResult, step: Int): DashboardSpec.Totals =
        present(DashboardSpec.totals(result), "Bước $step: Thiếu số camera hoặc sự kiện trong API")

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
        fixture(step, "SF_CAMERA_ID", "Dev cấp mã camera dùng để publish")
        fixture(step, "SF_MQTT_HOST", "Dev cấp broker MQTT test")
        fixture(step, "SF_FARM_ID", "Dev cấp farm MQTT test")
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

    internal fun signal(checkpoints: InstallationCheckpoints, label: String, step: Int): Long {
        val request = checkpoints.request(label)
        log.info("Bước {}: chờ xác nhận {}", step, request.label)
        val confirmed = checkpoints.await(request) ?: blocked(step, "Chưa nhận xác nhận $label")
        return System.nanoTime() - Duration.between(confirmed, Instant.now()).toNanos()
    }

    protected fun fixture(step: Int, key: String, condition: String): String =
        EnvConfig.optional(key) ?: blocked(step, "$condition ($key)")

    protected fun gated(step: Int, key: String, condition: String) {
        if (!EnvConfig.boolean(key, false)) blocked(step, "$condition ($key)")
    }

    protected fun blocked(step: Int, why: String): Nothing = abort("Blocked bước $step. $why")

    protected fun <T : Any> present(value: T?, message: String): T {
        assertNotNull(value, message)
        return value
    }

    protected fun now(): OffsetDateTime = OffsetDateTime.now(VN)
    protected fun today(): LocalDate = LocalDate.now(VN)

    protected fun duringDay(step: Int): LocalDate {
        if (now().toLocalTime() !in LocalTime.of(0, 5)..LocalTime.of(23, 49, 59)) {
            blocked(step, "Xếp lịch 00:05–23:50 giờ Việt Nam")
        }
        return today()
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
        const val DASH_MENU = "Dashboard"
        const val EVENTS_MENU = "AI Events"
        const val LIVE_LIMIT = 5_000L
        val VN: ZoneId = ZoneId.of("Asia/Ho_Chi_Minh")
        val DAY_LABEL: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM")
        val DATE_LABEL: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")
        val TIME_LABEL: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
        private val PAIR = Regex("""([\d,]+) / ([\d,]+)""")
    }
}
