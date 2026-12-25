package com.nextrobotics.swinefarm.tests.dashboard

import com.nextrobotics.swinefarm.api.client.AuthApiClient
import com.nextrobotics.swinefarm.api.client.DashboardApiClient
import com.nextrobotics.swinefarm.api.client.EventApiClient
import com.nextrobotics.swinefarm.api.spec.DashboardSpec
import com.nextrobotics.swinefarm.api.spec.NavEventSpec
import com.nextrobotics.swinefarm.api.spec.ResponseSpec
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.data.factory.TestDataFactory
import com.nextrobotics.swinefarm.data.model.EventPayload
import com.nextrobotics.swinefarm.pages.common.DashboardPage
import com.nextrobotics.swinefarm.pages.common.DashboardPage.Panel
import com.nextrobotics.swinefarm.pages.common.NavBarPage
import com.nextrobotics.swinefarm.pages.events.EventDetailPage
import com.nextrobotics.swinefarm.pages.events.EventsPage
import com.nextrobotics.swinefarm.tests.support.near
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.ChronoUnit

@Tag("TCDASH")
class DashboardEventsTest : DashboardTestSupport() {
    @Test
    @Tag("TCDASH_007")
    @Tag("HappyCase")
    @DisplayName("TCDASH_007 Box chỉ đếm Critical và High")
    fun TCDASH_007() {
        mqtt(2, isolated = true)
        openDashboard()
        val baseline = critical(1)
        assertTrue(dashboard.metricHasNote(DashboardPage.LABELS[2], "last 7 days"), "Bước 1: Thiếu dòng phụ last 7 days")
        clearNetwork()
        publish(2, event("box Medium", MEDIUM), event("box Low", LOW))
        assertStableCritical(3, baseline)
        verifyCritical(5, baseline + 1, publishTimed(4, event("box Critical")))
        verifyCritical(7, baseline + 2, publishTimed(6, event("box High", HIGH)))
        assertNoReload(7)
        assertEquals(baseline + 2, totals(response(8), 8).critical, "Bước 8: criticalEvents7d")
    }

    @Test
    @Tag("TCDASH_008")
    @Tag("EdgeCase")
    @DisplayName("TCDASH_008 Box đếm Resolved và loại False Positive")
    fun TCDASH_008() {
        mqtt(2, isolated = true)
        openDashboard()
        val baseline = critical(1)
        val a = event("status A")
        val b = event("status B", HIGH)
        clearNetwork()
        verifyCritical(3, baseline + 2, publishTimed(2, a, b))
        assertNoReload(3)
        status(4, a, EventsPage.RESOLVED)
        backToDashboard(5)
        verifyCritical(5, baseline + 2)
        status(6, b, EventsPage.FALSE_POSITIVE)
        backToDashboard(7)
        verifyCritical(7, baseline + 1)
        assertNoReload(7)
        assertEquals(baseline + 1, totals(response(8), 8).critical, "Bước 8: criticalEvents7d")
    }

    @Test
    @Tag("TCDASH_009")
    @Tag("EdgeCase")
    @DisplayName("TCDASH_009 Biên cửa sổ 7 ngày theo giờ Việt Nam")
    fun TCDASH_009() {
        mqtt(2, isolated = true)
        val day = duringDay(1)
        openDashboard()
        val baseline = critical(1)
        val older = day.minusDays(7)
        val b = event("7 ngay B", timestamp = stamp(older, LocalTime.of(23, 59, 30)))
        val a = event("7 ngay A", timestamp = stamp(older.plusDays(1), LocalTime.of(0, 0, 30)))
        val c = event("7 ngay C", HIGH, "${older}T17:00:30Z")
        clearNetwork()
        publish(2, b)
        assertStableCritical(3, baseline)
        verifyCritical(5, baseline + 1, publishTimed(4, a))
        verifyCritical(7, baseline + 2, publishTimed(6, c))
        assertNoReload(7)
        assertEquals(baseline + 2, totals(response(8), 8).critical, "Bước 8: criticalEvents7d")
        navBar.clickMenu(EVENTS_MENU)
        assertTrue(events.chooseAllTime(), "Bước 9: Thiếu bộ lọc All time")
        val detections = setOf(a.detectedObject, b.detectedObject, c.detectedObject)
        assertEquals(detections, events.findTimes(detections).keys, "Bước 9: Cả ba event phải tồn tại")
    }

    @Test
    @Tag("TCDASH_019")
    @Tag("HappyCase")
    @DisplayName("TCDASH_019 Dòng đếm Live và link AI Events không lọc")
    fun TCDASH_019() {
        mqtt(1)
        val seeds = arrayOf(event("head 1"), event("head 2", HIGH))
        publish(1, *seeds)
        openDashboard()
        assertSeedRows(2, *seeds)
        val n = liveCount(2)
        assertTrue(dashboard.liveDotColor().isRed && dashboard.sectionHas(Panel.LIVE, DashboardPage.DETAILS), "Bước 2: Chấm đỏ và link chi tiết")
        if (dashboard.liveScrollable()) assertTrue(dashboard.scrollLiveToBottom(), "Bước 3: Cuộn tới dòng cuối")
        assertEquals(n, dashboard.liveRows().size, "Bước 3: Số dòng Live")
        assertLiveApi(4, n, present = seeds.toList())
        dashboard.clickLiveDetails()
        assertTrue(events.waitForPath(EventsPage.PATH) && navBar.menuBackground(EVENTS_MENU).matches(NavBarPage.ACTIVE_BG),
            "Bước 5: AI Events mở và menu có nền xanh")
        assertTrue(events.usesUnfilteredDefaults(), "Bước 6: Danh sách phải giữ All Severity, All Status và All time")
        val all = EventApiClient(tokenOf()).use { it.list(500) }
        assertEquals(200, all.status, "Bước 6: GET /api/events")
        val samples = present(NavEventSpec.list(all), "Bước 6: API thiếu danh sách event")
        val yesterday = now().toInstant().minus(24, ChronoUnit.HOURS)
        val expected = listOfNotNull(
            samples.firstOrNull { it.severity.equals(MEDIUM, true) },
            samples.firstOrNull { it.severity.equals(LOW, true) },
            samples.firstOrNull { it.time?.isBefore(yesterday) == true },
        ).map { it.detection }.toSet()
        if (expected.isNotEmpty()) {
            assertEquals(expected, events.findTimes(expected).keys, "Bước 6: Event sẵn có bị lọc khỏi bảng")
        }
    }

    @Test
    @Tag("TCDASH_020")
    @Tag("HappyCase")
    @DisplayName("TCDASH_020 Live lọc mức, trạng thái và xếp mới nhất trước")
    fun TCDASH_020() {
        mqtt(2, isolated = true)
        openDashboard()
        val n = liveCount(1)
        val low = event("live Low", LOW)
        val medium = event("live Medium", MEDIUM)
        clearNetwork()
        publish(2, low, medium)
        assertFalse(dashboard.waitUntil(10_000) {
            dashboard.liveCount() != n || listOf(low, medium).any { dashboard.liveRow(it.detectedObject) != null }
        }, "Bước 3: Live đổi bởi Low hoặc Medium")
        val high = event("live High", HIGH)
        publish(4, high)
        val nextPublish = System.nanoTime() + 5_000_000_000
        dashboard.waitUntil(5_000) { System.nanoTime() >= nextPublish }
        val critical = event("live Critical")
        val startedAt = publishTimed(4, critical)
        assertTrue(observedWithin(startedAt) {
            dashboard.liveCount() == n + 2 && hasTopRows(listOf(critical, high))
        }, "Bước 5: Critical và High phải đứng đầu Live theo thứ tự mới nhất")
        assertLiveOrderAndLabels(6)
        assertNoReload(6)
        assertLiveApi(7, n + 2, listOf(critical, high), listOf(low, medium), first = listOf(critical, high))
    }

    @Test
    @Tag("TCDASH_021")
    @Tag("EdgeCase")
    @DisplayName("TCDASH_021 Live lọc biên 24 giờ, box vẫn đếm 7 ngày")
    fun TCDASH_021() {
        mqtt(2, isolated = true)
        openDashboard()
        val n = liveCount(1)
        val m = critical(1)
        val now = now()
        val b = event("24h B", timestamp = TestDataFactory.vnIso(now.minusHours(24).minusMinutes(5)))
        val a = event("24h A", timestamp = TestDataFactory.vnIso(now.minusHours(23).minusMinutes(55)))
        clearNetwork()
        assertLiveChange(3, n, m + 1, publishTimed(2, b), absent = b)
        assertLiveChange(5, n + 1, m + 2, publishTimed(4, a), present = a)
        assertEquals(eventDisplayTime(a), dashboard.liveTime(a.detectedObject), "Bước 6: Ngày giờ của dòng Live")
        assertLiveOrderAndLabels(6)
        assertNoReload(6)
        val api = assertLiveApi(7, n + 1, listOf(a), listOf(b))
        assertEquals(m + 2, totals(api, 7).critical, "Bước 7: criticalEvents7d")
    }

    @Test
    @Tag("TCDASH_022")
    @Tag("EdgeCase")
    @DisplayName("TCDASH_022 Event tự rời Live khi đủ 24 giờ")
    fun TCDASH_022() {
        mqtt(2, isolated = true)
        openDashboard()
        val n = liveCount(1)
        val m = critical(1)
        val seed = event("24h roi khoi", timestamp = TestDataFactory.vnIso(now().minusHours(23).minusMinutes(58)))
        clearNetwork()
        val publishedAt = System.nanoTime()
        assertLiveChange(3, n + 1, m + 1, publishTimed(2, seed), present = seed)
        assertTrue(observedWithin(publishedAt, budgetMs = 180_000) {
            dashboard.liveCount() == n && dashboard.liveRow(seed.detectedObject) == null
        }, "Bước 4: Event chưa rời Live trong 3 phút")
        assertNoReload(4)
        assertEquals(m + 1, critical(5), "Bước 5: Event còn trong 7 ngày")
        val api = assertLiveApi(6, n, absent = listOf(seed))
        assertEquals(m + 1, totals(api, 6).critical, "Bước 6: criticalEvents7d")
        navBar.clickMenu(EVENTS_MENU)
        assertTrue(events.chooseAllTime(), "Bước 7: Chọn All time")
        assertEquals(NEW, events.status(seed.detectedObject), "Bước 7: Event vẫn New")
    }

    @Test
    @Tag("TCDASH_023")
    @Tag("EdgeCase")
    @DisplayName("TCDASH_023 Resolved và False Positive rời Live")
    fun TCDASH_023() {
        mqtt(1, isolated = true)
        val x = event("live X")
        val y = event("live Y", HIGH)
        publish(1, x, y)
        openDashboard()
        assertSeedRows(2, x, y)
        val n = liveCount(2)
        val m = critical(2)
        clearNetwork()
        status(3, x, EventsPage.RESOLVED)
        backToDashboard(4)
        assertLiveChange(4, n - 1, m, budgetMs = 10_000, absent = x, present = y)
        status(5, y, EventsPage.FALSE_POSITIVE)
        backToDashboard(6)
        assertLiveChange(6, n - 2, m - 1, budgetMs = 10_000, absent = y)
        assertTrue(dashboard.liveRow(x.detectedObject) == null, "Bước 6: Event Resolved không được quay lại")
        assertNoReload(6)
        val api = assertLiveApi(7, n - 2, absent = listOf(x, y))
        assertEquals(m - 1, totals(api, 7).critical, "Bước 7: criticalEvents7d")
    }

    @Test
    @Tag("TCDASH_024")
    @Tag("EdgeCase")
    @DisplayName("TCDASH_024 Danh sách Live cuộn trong khối và không phân trang")
    fun TCDASH_024() {
        mqtt(2, isolated = true)
        openDashboard()
        val before = dashboard.panelBoxes()
        val liveHeight = present(before[1], "Bước 1: Thiếu khối Live").height
        val reference = now().minusSeconds(15)
        val seeds = (1..15).map { number ->
            event("cuon " + number.toString().padStart(2, '0'), timestamp = TestDataFactory.vnIso(reference.plusSeconds(number.toLong())))
        }
        assertTrue(observedWithin(publishTimed(2, *seeds.toTypedArray())) { hasTopRows(seeds.asReversed().take(1)) },
            "Bước 3: Event thứ 15 chưa lên đầu")
        val after = dashboard.panelBoxes()
        assertTrue(near(after[1]?.height, liveHeight) && near(after[2]?.y, present(before[2], "Bước 3: Thiếu Camera Health").y) &&
            dashboard.liveScrollable(), "Bước 3: Chiều cao, vị trí hàng 3 hoặc cuộn nội bộ")
        val outerBefore = layout.contentScrollTop()
        assertTrue(dashboard.scrollLiveToBottom() && !dashboard.liveHasPagination(), "Bước 4: Cuộn tới cuối, không phân trang")
        val rows = dashboard.liveRows()
        val fixtureOrder = rows.flatten().filter { name -> seeds.any { it.detectedObject == name } }
        assertEquals(seeds.asReversed().map { it.detectedObject }, fixtureOrder, "Bước 4: Thứ tự 15 dòng")
        val n = liveCount(5)
        assertEquals(n, rows.size, "Bước 5: Số dòng Live")
        assertTrue(near(layout.contentScrollTop(), outerBefore) && layout.scrollContentToBottom() > outerBefore,
            "Bước 6: Cuộn nội bộ không làm trang nhảy và trang có thể cuộn")
        assertLiveApi(7, n, present = seeds)
        assertTrue(n in seeds.size..LIVE_CAP, "Bước 7: N vượt giới hạn Live")
        val oldest = rows.last()
        val extra = (1..LIVE_CAP + 1 - n).map { number ->
            event("max " + number.toString().padStart(2, '0'))
        }
        val started = publishTimed(8, *extra.toTypedArray())
        assertTrue(observedWithin(started) {
            dashboard.liveCount() == LIVE_CAP && hasTopRows(extra.asReversed())
        }, "Bước 9: Thiếu 50 event hoặc sai thứ tự các dòng mới")
        val capped = dashboard.liveRows()
        assertEquals(LIVE_CAP, capped.size, "Bước 9: Giới hạn 50 dòng")
        assertTrue(oldest !in capped && !dashboard.liveHasPagination(), "Bước 9: Dòng cũ nhất phải rời Live, không phân trang")
        assertEquals("50 events in the last 24 hours", dashboard.liveSubtitle(), "Bước 9: Dòng đếm")
        val latest = live(response(10), 10)
        assertEquals(LIVE_CAP, latest.size, "Bước 10: API giới hạn 50 event")
        assertTrue(DashboardSpec.containsEvent(latest.take(1), extra.last().detectedObject), "Bước 10: Event mới nhất trên đầu")
    }

    @Test
    @Tag("TCDASH_025")
    @Tag("HappyCase")
    @DisplayName("TCDASH_025 Nội dung, màu và đích điều hướng của dòng Live")
    fun TCDASH_025() {
        mqtt(1)
        val high = event("dong High", HIGH)
        val critical = event("dong Critical")
        publish(1, high, critical)
        openDashboard()
        assertSeedRows(2, high, critical)
        val row = present(dashboard.liveRow(critical.detectedObject), "Bước 2: Thiếu dòng Critical")
        assertTrue(row.hasIcon && listOf(critical.detectedObject, TestDataFactory.DEFAULT_ZONE, CRITICAL, NEW).all { it in row.lines } &&
            row.lines.none { it.startsWith("Farm") || it.contains("Confidence") || it.endsWith("%") }, "Bước 2: Nội dung của dòng")
        assertEquals(eventDisplayTime(critical), row.time, "Bước 3: Ngày giờ của dòng")
        assertBadge(critical, CRITICAL, COLORS[0])
        assertBadge(high, HIGH, COLORS[1])
        assertBadge(critical, NEW, COLORS[2])
        dashboard.clickLiveRow(critical.detectedObject)
        val detail = EventDetailPage()
        val id = present(detail.waitForDetail(), "Bước 5: Không mở chi tiết")
        val fields = present(detail.details(), "Bước 5: Thiếu nội dung chi tiết")
        assertEquals(CRITICAL to NEW, fields.severity to fields.status, "Bước 5: Mức và trạng thái")
        assertTrue(eventDisplayTime(critical).all { it in fields.detectedAt }, "Bước 5: Ngày giờ chi tiết")
        val api = live(response(6), 6)
        assertTrue(api.any { rowJson ->
            listOf(id, critical.detectedObject, CRITICAL, TestDataFactory.DEFAULT_ZONE).all {
                ResponseSpec.hasValue(rowJson, it, ignoreCase = true)
            }
        }, "Bước 6: API không có đủ mã, tên, mức và khu vực của dòng đã mở")
    }

    @Test
    @Tag("TCDASH_037")
    @Tag("EdgeCase")
    @DisplayName("TCDASH_037 Dòng đếm Live khi có đúng một event")
    fun TCDASH_037() {
        gated(1, "SF_DASH_EMPTY_EVENTS", "Dev dựng môi trường riêng chưa có event, có ít nhất một camera rồi đặt lịch reset bước 7")
        mqtt(2, isolated = true)
        openDashboard()
        val token = tokenOf()
        val initial = response(1, token)
        assertTrue(totals(initial, 1).let { it.active + it.offline > 0 && it.critical == 0 } &&
            live(initial, 1).isEmpty() && eventsApiIsEmpty(token),
            "Bước 1: Fixture chưa ở trạng thái rỗng event có camera")
        assertEquals("0 events in the last 24 hours", dashboard.liveSubtitle(), "Bước 1: Dòng đếm rỗng")
        assertTrue(dashboard.liveRows().isEmpty() && dashboard.sectionHas(Panel.LIVE, DashboardPage.LIVE_EMPTY), "Bước 1: Thân khối rỗng")
        val seed = event("live 1 event")
        clearNetwork()
        var assertionsCompleted = false
        var sawSeed = false
        try {
            assertLiveChange(3, 1, 1, publishTimed(2, seed), present = seed)
            sawSeed = true
            assertEquals("1 events in the last 24 hours", dashboard.liveSubtitle(), "Bước 3: Dòng đếm EN")
            assertEquals(1, dashboard.liveRows().size, "Bước 3: Chính xác một dòng")
            assertFalse(dashboard.sectionHas(Panel.LIVE, DashboardPage.LIVE_EMPTY), "Bước 3: Trạng thái rỗng phải biến mất")
            assertNoReload(3)
            assertEquals(1, totals(assertLiveApi(4, 1, listOf(seed)), 4).critical, "Bước 4: criticalEvents7d")
            navBar.switchLanguage("VI")
            assertEquals("1 sự kiện trong 24 giờ qua", dashboard.liveSubtitle(true), "Bước 5: Dòng đếm VI")
            assertEquals(1, dashboard.liveRows(true).size, "Bước 5: Chính xác một dòng")
            navBar.switchLanguage("EN")
            assertEquals("1 events in the last 24 hours", dashboard.liveSubtitle(), "Bước 6: Dòng đếm EN")
            assertionsCompleted = true
        } finally {
            val reset = awaitEmptyEventFixture(token, seed.detectedObject, sawSeed)
            if (!reset && assertionsCompleted) blocked(7, "Chưa xác nhận dev đã reset fixture về 0 event")
            if (!reset) log.warn("TCDASH_037 bước 7: Dev cần tiếp tục reset fixture về 0 event")
        }
    }

    private fun eventsApiIsEmpty(token: String): Boolean {
        val result = EventApiClient(token).use { it.list(1) }
        val body = result.json?.takeIf { it.isJsonObject }?.asJsonObject
        val events = body?.get("items")?.takeIf { it.isJsonArray }?.asJsonArray
        return result.status == 200 && events?.isEmpty == true
    }

    private fun awaitEmptyEventFixture(initialToken: String, detection: String, seedAlreadySeen: Boolean): Boolean {
        log.info("TCDASH_037 bước 7: Dev có thể reset fixture rỗng event")
        var sawSeed = seedAlreadySeen
        var token = initialToken
        var nextPoll = 0L
        return dashboard.waitUntil(RESET_TIMEOUT_MS) {
            val now = System.nanoTime()
            if (now < nextPoll) return@waitUntil false
            nextPoll = now + 5_000_000_000
            val result = DashboardApiClient(token).use { it.overview(DashboardApiClient.Range.WEEK) }
            if (result.status == 401) {
                token = AuthApiClient().use { it.systemAdminToken(credentialsOf(Role.SYSTEM_ADMIN)) } ?: token
                return@waitUntil false
            }
            if (result.status != 200) return@waitUntil false
            val rows = DashboardSpec.live(result) ?: return@waitUntil false
            sawSeed = sawSeed || DashboardSpec.containsEvent(rows, detection)
            sawSeed && DashboardSpec.totals(result)?.critical == 0 && rows.isEmpty() && eventsApiIsEmpty(token)
        }
    }

    private fun assertLiveChange(
        step: Int, live: Int, critical: Int, startedAt: Long = System.nanoTime(), budgetMs: Long = LIVE_LIMIT,
        present: EventPayload? = null, absent: EventPayload? = null,
    ) {
        assertTrue(observedWithin(startedAt, budgetMs) {
            dashboard.liveCount() == live && critical() == critical &&
                (present == null || dashboard.liveRow(present.detectedObject) != null) &&
                (absent == null || dashboard.liveRow(absent.detectedObject) == null)
        }, "Bước $step: Số Live, số Critical hoặc dòng event chưa cập nhật")
    }

    private fun assertLiveApi(
        step: Int, count: Int, present: List<EventPayload> = emptyList(), absent: List<EventPayload> = emptyList(),
        first: List<EventPayload> = emptyList(),
    ): com.nextrobotics.swinefarm.core.base.ApiResult {
        val result = response(step)
        val rows = live(result, step)
        assertEquals(count, rows.size, "Bước $step: Số phần tử criticalEvents")
        assertTrue(present.all { DashboardSpec.containsEvent(rows, it.detectedObject) } &&
            absent.none { DashboardSpec.containsEvent(rows, it.detectedObject) }, "Bước $step: API lọc sai event")
        assertTrue(first.withIndex().all { (index, seed) -> ResponseSpec.hasValue(rows[index], seed.detectedObject) }, "Bước $step: Thứ tự API")
        return result
    }

    private fun assertLiveOrderAndLabels(step: Int) {
        val rows = dashboard.liveRows()
        assertEquals(liveCount(step), rows.size, "Bước $step: Số dòng Live")
        assertTrue(rows.all { NEW in it && (CRITICAL in it || HIGH in it) }, "Bước $step: Sai nhãn mức hoặc trạng thái")
        val times = rows.map { lines ->
            val position = lines.indexOfFirst { DATE_SHAPE.matches(it) }
            assertTrue(position >= 0 && position + 1 < lines.size, "Bước $step: Thiếu ngày giờ")
            LocalDateTime.parse("${lines[position]} ${lines[position + 1]}", LIVE_TIME)
        }
        assertTrue(times.zipWithNext().all { (a, b) -> a >= b }, "Bước $step: Thời gian phải giảm dần")
    }

    private fun hasTopRows(events: List<EventPayload>): Boolean {
        val rows = dashboard.liveRows()
        return rows.size >= events.size && events.withIndex().all { (index, event) -> event.detectedObject in rows[index] }
    }

    private fun assertBadge(event: EventPayload, badge: String, colors: Pair<String, String>) {
        val (background, text) = dashboard.badgeColors(event.detectedObject, badge)
        assertColor(colors.first, background, "Bước 4: Nền badge $badge")
        assertColor(colors.second, text, "Bước 4: Chữ badge $badge")
    }


    companion object {
        private const val LIVE_CAP = 50
        private const val RESET_TIMEOUT_MS = 600_000
        private val DATE_SHAPE = Regex("""\d{2}/\d{2}/\d{4}""")
        private val LIVE_TIME = java.time.format.DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm")
        private val COLORS = listOf("#FFE2E2" to "#9F0712", "#FFEDD4" to "#9F2D00", "#FEF2F2" to "#C10007")
    }
}
