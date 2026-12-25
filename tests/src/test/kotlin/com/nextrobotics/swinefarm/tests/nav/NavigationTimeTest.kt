package com.nextrobotics.swinefarm.tests.nav

import com.nextrobotics.swinefarm.api.spec.NavEventSpec
import com.nextrobotics.swinefarm.core.utils.TimeText
import com.nextrobotics.swinefarm.data.factory.TestDataFactory
import com.nextrobotics.swinefarm.data.model.EventPayload
import com.nextrobotics.swinefarm.pages.common.DashboardPage
import com.nextrobotics.swinefarm.pages.common.EventBellPage
import com.nextrobotics.swinefarm.pages.events.EventDetailPage
import com.nextrobotics.swinefarm.pages.events.EventsPage
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import java.time.LocalDate
import java.time.OffsetDateTime

@Tag("Windows")
class NavigationTimeTest : NavScenarioTest() {
    private val detail = EventDetailPage()
    private val bell = EventBellPage()

    @Test
    @Tag("TCNAV_009")
    @Tag("HappyCase")
    @DisplayName("TCNAV_009 Hiển thị ngày dd/mm/yyyy và giờ hh:mm:ss Việt Nam ở khối Live, bảng, chi tiết và chuông")
    fun TCNAV_009() {
        val yesterday = LocalDate.now(TimeText.VN_ZONE).minusDays(1).atTime(15, 7, 9)
        val afternoon = fixture("TCNAV gio 24h", ts = TestDataFactory.vnIso(yesterday.atZone(TimeText.VN_ZONE).toOffsetDateTime()))
        val live = fixture("TCNAV gio live", severity = "High")
        val expected = timestamp(afternoon)

        loginAs()
        publishFixtures(1, afternoon, live)
        val dashboard = DashboardPage()
        dashboard.navigate(DashboardPage.PATH)
        assertTrue(dashboard.waitUntil(ROUTE_TIMEOUT_MS) { dashboard.liveTime(live.detectedObject).isNotEmpty() },
            "Bước 2: khối Critical Events — Live có event vừa publish")
        assertEquals(timestamp(live), dashboard.liveTime(live.detectedObject),
            "Bước 2: Live hiển thị dd/mm/yyyy ở dòng trên và hh:mm:ss ở dòng dưới theo giờ Việt Nam")

        events.open()
        awaitFixture(3, afternoon)
        assertEquals(expected, events.timeLines(afternoon.detectedObject),
            "Bước 3: cột Time hiển thị ngày D−1 và 15:07:09 trên hai dòng")

        events.clickViewEvidence(afternoon.detectedObject)
        assertNotNull(detail.waitForDetail(), "Bước 4: mở trang chi tiết event")
        checkDetailTime(4, expected)

        assertBellTime(5, afternoon, expected, rightColumn = true)

        navBar.switchLanguage("VI")
        assertTrue(bell.waitUntil(ROUTE_TIMEOUT_MS) { !bell.isOpen() }, "Bước 6: hộp chuông đóng khi đổi ngôn ngữ")
        assertTrue(detail.isInformationVisible(vietnamese = true), "Bước 6: mục thông tin hiển thị tiếng Việt")
        checkDetailTime(6, expected)

        navBar.switchLanguage("EN")
        assertTrue(detail.isInformationVisible(vietnamese = false), "Bước 7: mục thông tin trở lại tiếng Anh")
        checkDetailTime(7, expected)
        checkApiTimes(8, afternoon)
    }

    @Test
    @Tag("TCNAV_010")
    @Tag("EdgeCase")
    @DisplayName("TCNAV_010 Đổi UTC sang ngày tiếp theo và giữ số 0 ở đầu")
    fun TCNAV_010() {
        val utc = fixture("TCNAV gio UTC", ts = "2026-03-04T18:30:15Z")
        val leadingZero = fixture("TCNAV gio so 0", ts = "2026-03-05T02:04:06+07:00")
        val detections = setOf(utc.detectedObject, leadingZero.detectedObject)

        loginAs()
        publishFixtures(1, utc, leadingZero)
        events.open()
        assertTrue(events.chooseAllTime(), "Bước 2: bộ lọc thời gian trên UI có và đang chọn All time")
        assertTrue(events.waitForRows(), "Bước 2: dữ liệu bảng đã tải")
        val times = events.findTimes(detections)
        assertEquals(listOf("05/03/2026", "01:30:15"), times[utc.detectedObject]?.lines,
            "Bước 2: event UTC hiển thị giờ Việt Nam của ngày kế tiếp")
        assertEquals(listOf("05/03/2026", "02:04:06"), times[leadingZero.detectedObject]?.lines,
            "Bước 3: ngày, tháng, giờ, phút, giây đủ chữ số và đúng thứ tự")

        events.chooseMostRecent()
        val sorted = events.findTimes(detections)
        val earlier = sorted[utc.detectedObject]
        val later = sorted[leadingZero.detectedObject]
        assertNotNull(earlier, "Bước 4: tìm được event mốc 01:30:15 sau sắp xếp")
        assertNotNull(later, "Bước 4: tìm được event mốc 02:04:06 sau sắp xếp")
        assertTrue(compareValuesBy(later, earlier, EventsPage.TimePosition::page, EventsPage.TimePosition::row) < 0,
            "Bước 4: dòng mới hơn đứng trên dòng cũ hơn")
        checkApiTimes(5, utc, leadingZero)
    }

    @Test
    @Tag("TCNAV_011")
    @Tag("EdgeCase")
    @DisplayName("TCNAV_011 Ngày giờ sự kiện giữ nguyên khi đổi múi giờ sang Tokyo")
    fun TCNAV_011() {
        val fixture = fixture("TCNAV mui gio seed")
        seedFixture(fixture)
        loginAs()
        events.open()
        if (events.browserUtcOffsetMinutes() != VIETNAM_OFFSET) events.reopenWithTimezone(TimeText.VN_ZONE.id)
        awaitFixture(1, fixture)
        val initial = events.timeLines(fixture.detectedObject)
        val eventCode = events.eventCode(fixture.detectedObject)
        assertTrue(eventCode.isNotBlank(), "Bước 1: ghi mã của event seed")
        assertEquals(timestamp(fixture), initial, "Bước 1: ngày giờ có định dạng và giá trị của giờ Việt Nam")

        events.reopenWithTimezone(TOKYO)
        assertEquals(TOKYO_OFFSET, events.browserUtcOffsetMinutes(), "Bước 2: trình duyệt đang ở UTC+09:00")
        events.reload()
        awaitFixture(3, fixture)
        assertAll(
            { assertEquals(eventCode, events.eventCode(fixture.detectedObject), "Bước 3: cùng mã sự kiện sau F5") },
            { assertEquals(initial, events.timeLines(fixture.detectedObject), "Bước 3: ngày giờ giữ nguyên tại Tokyo") },
        )
        assertBellTime(4, fixture, initial)
        checkApiTimes(5, fixture)

        events.reopenWithTimezone(TimeText.VN_ZONE.id)
        events.reload()
        awaitFixture(6, fixture)
        assertAll(
            { assertEquals(VIETNAM_OFFSET, events.browserUtcOffsetMinutes(), "Bước 6: trình duyệt trở về UTC+07:00") },
            { assertEquals(initial, events.timeLines(fixture.detectedObject), "Bước 6: ngày giờ của event giữ nguyên") },
        )
    }

    private fun checkDetailTime(step: Int, expected: List<String>) {
        assertTrue(detail.waitUntil(ROUTE_TIMEOUT_MS) { detail.detectedAtText() != null && detail.videoTimestamp() != null },
            "Bước $step: thời gian phát hiện và góc khung video đều hiển thị")
        assertAll(
            { assertEquals(expected, detail.detectedAtText()?.split(WHITESPACE), "Bước $step: thời gian phát hiện đúng định dạng") },
            { assertEquals(expected, detail.videoTimestamp()?.split(WHITESPACE), "Bước $step: thời gian góc video đúng định dạng") },
        )
    }

    private fun assertBellTime(step: Int, fixture: EventPayload, expected: List<String>, rightColumn: Boolean = false) {
        assertTrue(bell.open(), "Bước $step: hộp chuông mở")
        assertTrue(bell.waitUntil(ROUTE_TIMEOUT_MS) { bell.eventTime(fixture.detectedObject) != null },
            "Bước $step: hộp chuông hiển thị đúng dòng event seed và thời gian")
        val observed = bell.eventTime(fixture.detectedObject)
        assertNotNull(observed, "Bước $step: đọc được hai dòng ngày giờ của event trong hộp chuông")
        assertEquals(expected, observed.lines, "Bước $step: ngày giờ trong hộp chuông khớp với bảng")
        if (rightColumn) assertTrue(observed.rightOfLabel, "Bước $step: ngày và giờ đều nằm ở cột bên phải mô tả event")
    }

    private fun checkApiTimes(step: Int, vararg fixtures: EventPayload) {
        val response = readEventList(step)
        fixtures.forEach { seed ->
            val event = NavEventSpec.find(response, seed.detectedObject)
            assertNotNull(event, "Bước $step: items chứa event theo mô tả của lượt chạy")
            assertEquals(OffsetDateTime.parse(seed.ts).toInstant(), event.time,
                "Bước $step: trường time của API cùng thời điểm với dữ liệu publish và giờ Việt Nam trên UI")
        }
    }

    private fun timestamp(fixture: EventPayload): List<String> =
        TimeText.vietnamLines(OffsetDateTime.parse(fixture.ts).toInstant())

    companion object {
        private const val TOKYO = "Asia/Tokyo"
        private const val TOKYO_OFFSET = 540
        private const val VIETNAM_OFFSET = 420
        private val WHITESPACE = Regex("""\s+""")
    }
}
