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
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.assertAll
import org.junit.jupiter.api.assertNotNull
import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Số chưa đọc trước khi publish: [count] của API, [shown] là chữ trên chuông đã bỏ dấu phẩy. */
data class UnreadBadge(val count: Int, val shown: String) {
    /**
     * Các chữ đúng trên chuông sau khi có thêm một event. Chưa biết mức rút gọn nên suy từ [shown]:
     * số n có thể thành n + 1, hoặc thành "n+", "(n + 1)+" khi vừa chạm mức. Giữ nguyên n là lỗi.
     */
    fun afterOneMore(): Set<String> {
        if (isAbbreviated(shown)) return setOf(shown)
        val number = shown.toInt()
        return setOf("${number + 1}", "$number+", "${number + 1}+") - "0+"
    }

    companion object {
        fun isAbbreviated(text: String): Boolean = text.endsWith('+')

        /** true khi [shown] là cách hiện của [count], kể cả dạng rút gọn "n+" với n không lớn hơn [count]. */
        fun fits(shown: String?, count: Int): Boolean = shown == count.toString() ||
            shown != null && isAbbreviated(shown) && (shown.trimEnd('+').toIntOrNull() ?: Int.MAX_VALUE) <= count
    }
}

abstract class EventUxUiSupport : AppTest() {
    protected val layout = LayoutPage()
    protected val bell = BellPanel()
    protected val events = EventsPage()

    protected fun fixture(name: String, severity: String = MEDIUM, ts: String = TestDataFactory.nowVnIso()): EventPayload =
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

    protected fun assertBadge(step: Int, expected: Int) = assertBadge(step, setOf(expected.toString()))

    protected fun assertBadge(step: Int, expected: Set<String>) {
        assertTrue(layout.waitUntil(LIVE_MS) { shownUnread() in expected }, "Bước $step: chuông chưa hiện số trong $expected")
        val badge = bell.badge()
        assertNotNull(badge, "Bước $step: thiếu badge")
        assertAll("Bước $step",
            { assertColor(BellPanel.BADGE_BACKGROUND, badge.background, "Nền badge") },
            { assertColor(BellPanel.BADGE_COLOR, badge.color, "Chữ badge") },
            { assertTrue(badge.rounded && badge.textFits, "Badge bo tròn và chứa trọn số") },
        )
    }

    /**
     * Số trên chuông trước khi publish. Chờ tối đa [LIVE_MS] tới khi khớp count của API, vì ngay sau khi mở trang
     * chuông trống có thể chỉ là web chưa tải xong số.
     */
    protected fun unreadBeforePublish(step: Int, api: EventApiClient): UnreadBadge {
        assertTrue(layout.waitForBell(), "Bước $step: không thấy chuông")
        val response = api.unreadCount()
        assertEquals(200, response.status, "Bước $step: GET /api/events/unread-count")
        val count = EventResponseSpec.count(response)
        assertNotNull(count, "Bước $step: API thiếu count")
        layout.waitUntil(LIVE_MS) { UnreadBadge.fits(shownUnread(), count) }
        val shown = shownUnread()
        assertNotNull(shown, "Bước $step: không đọc được số chưa đọc trên chuông")
        return UnreadBadge(count, shown)
    }

    /**
     * Sau khi publish một event: true khi chuông đang rút gọn bằng dấu "+". Chữ rút gọn không cho biết số đã tăng,
     * nên lúc đó đòi count của API tăng đúng 1 và chữ trên chuông khớp count.
     */
    protected fun abbreviatedAfterOneMore(step: Int, before: UnreadBadge, api: EventApiClient): Boolean {
        val shown = shownUnread()
        if (shown == null || !UnreadBadge.isAbbreviated(shown)) return false
        val expected = before.count + 1
        assertTrue(layout.waitUntil(LIVE_MS) { EventResponseSpec.count(api.unreadCount()) == expected },
            "Bước $step: API unread-count chưa tăng từ ${before.count} lên $expected")
        assertTrue(UnreadBadge.fits(shown, expected), "Bước $step: chuông hiện $shown không khớp $expected của API")
        return true
    }

    /** Chữ số trên chuông đã bỏ dấu phẩy; "0" khi không có ô số, null khi có ô nhưng không đọc được số. */
    protected fun shownUnread(): String? = layout.bellBadgeText()?.replace(",", "") ?: if (bell.hasBadge()) null else "0"

    protected fun assertNoBadge(step: Int, panelOpen: Boolean? = null) {
        assertTrue(layout.waitUntil(LIVE_MS) { layout.isBellVisible() && !bell.hasBadge() &&
            (panelOpen == null || panelOpen == bell.isOpen()) }, "Bước $step: còn badge hoặc trạng thái hộp chuông sai")
    }

    /** Theo dõi hết [WATCH_MS] để bắt cả ô số hiện muộn, khi web tải xong số chưa đọc. */
    protected fun assertStaysWithoutBadge(step: Int, otherBadge: () -> Boolean = { false }) {
        assertTrue(layout.waitForBell(), "Bước $step: không thấy chuông")
        assertFalse(layout.waitUntil(WATCH_MS) { !layout.isBellVisible() || bell.hasBadge() || otherBadge() },
            "Bước $step: chuông mất hoặc xuất hiện ô số trong 10 giây")
    }

    protected fun resetUnread(api: EventApiClient) {
        api.markRead().let { assertTrue(it.isSuccess, "Bước 1: POST /api/events/mark-read trả HTTP " + it.status) }
        layout.reload()
        assertNoBadge(2, panelOpen = false)
        assertStaysWithoutBadge(2)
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
        const val MEDIUM = "Medium"
        const val HIGH = "High"
        const val CRITICAL = "Critical"
        const val LOW = "Low"
        const val ABBREVIATED = "cần số chưa đọc đủ nhỏ để chuông không rút gọn bằng dấu +"
        const val LIVE_MS = 5_000
        const val WATCH_MS = 10_000
        val VN: ZoneId = ZoneId.of("Asia/Ho_Chi_Minh")
        val DATE: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/uuuu")
        val TIME: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss")
        val NOTIFICATION_SEVERITIES = setOf(MEDIUM, HIGH, CRITICAL)
    }
}
