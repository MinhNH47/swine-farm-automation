package com.nextrobotics.swinefarm.tests.uxui

import com.google.gson.JsonObject
import com.nextrobotics.swinefarm.api.client.EventApiClient
import com.nextrobotics.swinefarm.api.spec.EventResponseSpec
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.data.factory.TestDataFactory
import com.nextrobotics.swinefarm.data.model.EventPayload
import com.nextrobotics.swinefarm.pages.common.BellPanel
import com.nextrobotics.swinefarm.pages.common.LayoutPage
import com.nextrobotics.swinefarm.pages.events.EventsPage
import com.nextrobotics.swinefarm.tests.support.AppTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.assertAll
import org.junit.jupiter.api.assertNotNull
import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

abstract class EventUxUiSupport : AppTest() {
    protected val layout = LayoutPage()
    protected val bell = BellPanel()
    protected val events = EventsPage()

    protected fun fixture(name: String, severity: String = WARNING, ts: String = TestDataFactory.nowVnIso()): EventPayload =
        TestDataFactory.eventPayload("TCUXUI $name $runId", severity, ts)

    protected fun publish(step: Int, event: EventPayload) {
        assertTrue(publishEvent(event), "Bước $step: broker MQTT chưa xác nhận event " + event.detectedObject)
    }

    protected fun requireIsolatedFeed() {
        assumeTrue(EnvConfig.boolean("SF_AI_PIPELINE_PAUSED", false),
            "Cần dev tạm dừng pipeline AI thật theo Pre-condition. Đặt SF_AI_PIPELINE_PAUSED=true khi đã cô lập.")
        requireConfig("SF_MQTT_HOST")
        requireConfig("SF_CAMERA_ID")
    }

    protected fun assertCount(step: Int, expected: Int, response: ApiResult) {
        assertAll("Bước $step",
            { assertEquals(200, response.status, "GET /api/events/unread-count") },
            { assertEquals(expected, EventResponseSpec.count(response), "Count trong API") },
        )
    }

    protected fun assertBadge(step: Int, expected: String? = null): String {
        val selector = { layout.bellBadgeText()?.takeIf { it.first().isDigit() && it.trimEnd('+').replace(",", "").toIntOrNull()?.let { n -> n > 0 } == true } }
        assertTrue(layout.waitUntil(LIVE_MS) { selector()?.let { expected == null || it == expected } == true },
            "Bước $step: badge chuông chưa hiện số mong đợi")
        val text = selector()
        assertNotNull(text, "Bước $step: thiếu số trên badge")
        val badge = bell.badge()
        assertNotNull(badge, "Bước $step: thiếu badge")
        assertAll("Bước $step",
            { assertColor(BellPanel.BADGE_BACKGROUND, badge.background, "Nền badge") },
            { assertColor(BellPanel.BADGE_COLOR, badge.color, "Chữ badge") },
            { assertTrue(badge.rounded && badge.textFits, "Badge bo tròn và chứa trọn số") },
        )
        return text
    }

    protected fun unreadDisplay(): Int? {
        val text = layout.bellBadgeText()
        return when {
            text == null && !bell.hasBadge() -> 0
            text == null -> null
            else -> text.replace(",", "").toIntOrNull()
        }
    }

    protected fun assertNoBadge(step: Int, panelOpen: Boolean? = null) {
        assertTrue(layout.waitUntil(LIVE_MS) { layout.isBellVisible() && unreadDisplay() == 0 &&
            (panelOpen == null || panelOpen == bell.isOpen()) }, "Bước $step: còn badge hoặc trạng thái hộp chuông sai")
    }

    protected fun resetUnread(api: EventApiClient) {
        api.markRead().let { assertTrue(it.isSuccess, "Bước 1: POST /api/events/mark-read trả HTTP " + it.status) }
        layout.reload()
        assertNoBadge(2, panelOpen = false)
    }

    protected fun openEvents(step: Int, vararg fixtures: EventPayload) {
        navBar.clickMenu(EVENTS_MENU)
        assertTrue(events.waitForPath(EventsPage.PATH), "Bước $step: chưa mở /events")
        for (event in fixtures) {
            assertTrue(events.waitForEvent(event.detectedObject), "Bước $step: không tìm thấy event " + event.detectedObject)
        }
    }

    protected fun recent(step: Int, api: EventApiClient): List<JsonObject> = api.recent().let {
        assertEquals(200, it.status, "Bước $step: GET /api/events/recent")
        EventResponseSpec.items(it)
    }

    protected fun assertStatuses(step: Int, api: EventApiClient, vararg expected: Pair<EventPayload, String>) {
        val response = api.list(limit = 50)
        assertEquals(200, response.status, "Bước $step: GET /api/events")
        expected.forEach { (event, status) ->
            assertEquals(status, EventResponseSpec.status(EventResponseSpec.find(response, event.detectedObject)),
                "Bước $step: status API của " + event.detectedObject)
        }
    }

    protected fun assertPanelRows(step: Int, vararg expected: EventPayload) {
        val titles = expected.map { it.detectedObject }
        assertTrue(bell.waitUntil(LIVE_MS) { bell.isOpen() && bell.rows().take(titles.size).map { it.title } == titles },
            "Bước $step: thứ tự các dòng đầu trong hộp chuông cần là $titles")
    }

    protected fun recentRowsAboveCutoff(items: List<JsonObject>, day: LocalDate): List<JsonObject> {
        val cutoff = day.minusDays(6).atStartOfDay(VN).toInstant()
        val end = day.plusDays(1).atStartOfDay(VN).toInstant()
        return items.filter {
            val time = EventResponseSpec.time(it)
            assertNotNull(time, "GET /api/events/recent: thiếu timestamp có offset")
            EventResponseSpec.severity(it) in NOTIFICATION_SEVERITIES && !time.isBefore(cutoff) && time.isBefore(end)
        }
    }

    protected fun displayedMoment(row: BellPanel.Row, instant: Instant?): Boolean =
        instant != null && row.dateAboveTime && row.date == DATE.format(instant.atZone(VN)) &&
            row.time == TIME.format(instant.atZone(VN))

    protected fun publishedMoment(event: EventPayload): Instant = OffsetDateTime.parse(event.ts).toInstant()

    protected companion object {
        const val EVENTS_MENU = "AI Events"
        const val DASHBOARD_MENU = "Dashboard"
        const val CAMERA_MENU = "Camera Management"
        const val NEW = "New"
        const val RESOLVED = "Resolved"
        const val FALSE_POSITIVE = "False Positive"
        const val WARNING = "Warning"
        const val HIGH = "High"
        const val CRITICAL = "Critical"
        const val INFO = "Info"
        const val LIVE_MS = 5_000
        val VN: ZoneId = ZoneId.of("Asia/Ho_Chi_Minh")
        val DATE: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/uuuu")
        val TIME: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss")
        val NOTIFICATION_SEVERITIES = setOf(WARNING, HIGH, CRITICAL)
    }
}
