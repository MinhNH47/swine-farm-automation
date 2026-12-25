package com.nextrobotics.swinefarm.tests.uxui

import com.nextrobotics.swinefarm.api.client.EventApiClient
import com.nextrobotics.swinefarm.api.spec.EventResponseSpec
import com.nextrobotics.swinefarm.api.spec.ResponseSpec
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.data.factory.TestDataFactory
import com.nextrobotics.swinefarm.data.model.EventPayload
import com.nextrobotics.swinefarm.pages.camera.CameraManagementPage
import com.nextrobotics.swinefarm.pages.common.BellPanel
import com.nextrobotics.swinefarm.pages.common.LayoutPage
import com.nextrobotics.swinefarm.pages.events.EventDetailPage
import com.nextrobotics.swinefarm.pages.events.EventsPage
import com.nextrobotics.swinefarm.tests.support.blockedAt
import com.nextrobotics.swinefarm.tests.support.near
import com.nextrobotics.swinefarm.tests.support.sameBox
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertAll
import org.junit.jupiter.api.assertNotNull
import java.time.LocalDate
import java.time.LocalTime
import java.util.concurrent.TimeUnit

@Tag("TCUXUI")
@Tag("Windows")
class BellUxUiTest : EventUxUiSupport() {
    private val detail = EventDetailPage()

    @Test
    @Tag("TCUXUI_013") @Tag("HappyCase")
    @DisplayName("TCUXUI_013 Màu chuông, vị trí badge và số chưa đọc khớp API")
    fun TCUXUI_013() {
        requireIsolatedFeed()
        loginAs()
        EventApiClient(tokenOf()).use { api ->
            val before = unreadBeforePublish(1, api)
            publish(1, fixture("chuong"))
            assertBadge(2, before.afterOneMore())
            val abbreviated = abbreviatedAfterOneMore(2, before, api)
            val header = layout.headerBox()
            val button = layout.bellBox()
            val icon = bell.iconBox()
            val badge = bell.badge()?.box
            assertAll("Bước 2",
                { assertTrue(header != null && button != null && near(button.x + button.width, header.x + header.width, 32.0),
                    "Chuông ở góc phải header") },
                { assertTrue(icon != null && badge != null && badge.x + badge.width / 2 >= icon.x + icon.width / 2 &&
                    badge.y + badge.height / 2 <= icon.y + icon.height / 2, "Badge ở góc trên bên phải icon") },
            )
            assertColor(BellPanel.ICON_COLOR, bell.iconColor(), "Bước 3: màu icon chuông")
            if (abbreviated) blockedAt(5, ABBREVIATED)
            assertCount(5, before.shown.toInt() + 1, api.unreadCount())
        }
    }

    @Test
    @Tag("TCUXUI_014") @Tag("HappyCase")
    @DisplayName("TCUXUI_014 Chuông chỉ đếm Critical, High, Medium, về 0 khi mở và bảng không có event Low")
    fun TCUXUI_014() {
        requireIsolatedFeed()
        loginAs()
        EventApiClient(tokenOf()).use { api ->
            resetUnread(api)
            val low = fixture("dem Low", LOW)
            publish(3, low)
            assertStaysWithoutBadge(4)
            val counted = listOf(MEDIUM, HIGH, CRITICAL).map { fixture("dem $it", it) }
            counted.forEachIndexed { i, event -> publish(i + 5, event) }
            assertBadge(8, 3)
            assertCount(9, 3, api.unreadCount())
            openEvents(10, *counted.toTypedArray())
            counted.forEach { event ->
                val fields = events.fields(event.detectedObject)
                assertEquals(event.severity to NEW, fields.severity to fields.status, "Bước 10: mức và status " + event.detectedObject)
            }
            assertFalse(events.waitForEvent(low.detectedObject, 2_000), "Bước 10: bảng không được có event Low")
        }
    }

    @Test
    @Tag("TCUXUI_015") @Tag("EdgeCase")
    @DisplayName("TCUXUI_015 False Positive giảm số chưa đọc nhưng giữ dòng đã hiện trong hộp")
    fun TCUXUI_015() {
        requireIsolatedFeed()
        loginAs()
        EventApiClient(tokenOf()).use { api ->
            resetUnread(api)
            val event = fixture("FP")
            publish(3, event)
            assertBadge(4, 1)
            openEvents(5, event)
            events.setFalsePositive(event.detectedObject)
            assertAll("Bước 5",
                { assertTrue(events.waitForStatus(event.detectedObject, FALSE_POSITIVE), "Status đổi sang False Positive") },
                { assertFalse(layout.dialogVisible(), "Không mở hộp xác nhận") },
            )
            assertNoBadge(6)
            bell.toggle()
            assertPanelContains(7, event.detectedObject)
            assertCount(8, 0, api.unreadCount())
            assertAll("Bước 9",
                { assertFalse(recent(9, api).any { ResponseSpec.hasValue(it, event.detectedObject) }, "API recent loại False Positive") },
                { assertTrue(bell.rows().any { it.title == event.detectedObject }, "Hộp chuông vẫn giữ dòng") },
            )
        }
    }

    @Test
    @Tag("TCUXUI_016") @Tag("EdgeCase")
    @DisplayName("TCUXUI_016 Ranh giới 7 ngày theo giờ Việt Nam, mở chuông thì số chưa đọc về 0")
    fun TCUXUI_016() {
        requireIsolatedFeed()
        loginAs()
        EventApiClient(tokenOf()).use { api ->
            resetUnread(api)
            val day = LocalDate.now(VN)
            val included = fixture("7 ngay A", ts = TestDataFactory.vnIso(day.minusDays(6).atTime(0, 0, 30).atZone(VN).toOffsetDateTime()))
            val excluded = fixture("7 ngay B", ts = TestDataFactory.vnIso(day.minusDays(7).atTime(LocalTime.of(23, 59, 30)).atZone(VN).toOffsetDateTime()))

            publish(3, excluded)
            assertStaysWithoutBadge(4)
            publish(5, included)
            assertBadge(6, 1)
            bell.toggle()
            assertNoBadge(7, panelOpen = true)
            assertPanelContains(7, included.detectedObject)
            assertAll("Bước 7",
                { assertEquals(DATE.format(day.minusDays(6)), bell.rows().single { it.title == included.detectedObject }.date) },
                { assertFalse(bell.rows().any { it.title == excluded.detectedObject }, "Không hiện event ngoài 7 ngày") },
            )
            val recent = recent(8, api)
            val cutoff = day.minusDays(6).atStartOfDay(VN).toInstant()
            assertAll("Bước 8",
                { assertTrue(recent.any { ResponseSpec.hasValue(it, included.detectedObject) }, "Có event A") },
                { assertFalse(recent.any { ResponseSpec.hasValue(it, excluded.detectedObject) }, "Không có event B") },
                { assertTrue(recent.all { EventResponseSpec.time(it)?.isBefore(cutoff) == false }, "Không có event trước mốc 7 ngày") },
            )
            // Bước 7 đã mở chuông nên số chưa đọc về 0; bước 6 là bằng chứng chỉ event A được tính
            assertCount(9, 0, api.unreadCount())
        }
    }

    @Test
    @Tag("TCUXUI_017") @Tag("SecurityPermissionCase")
    @DisplayName("TCUXUI_017 Số chưa đọc độc lập giữa System Admin và Farm Manager")
    fun TCUXUI_017() {
        requireIsolatedFeed()
        loginAs()
        val farmTab = newSecondSession(Role.FARM_MANAGER)
        val farmLayout = LayoutPage(farmTab)
        val farmToken = tokenOf(Role.FARM_MANAGER)
        EventApiClient(tokenOf()).use { admin ->
            EventApiClient(farmToken).use { farm ->
                resetUnread(admin)
                val reset = farm.markRead()
                assertTrue(reset.isSuccess, "Pre-condition: không đặt được bộ đếm Farm Manager về 0")
                farmLayout.reload()
                val farmBell = BellPanel(farmTab)
                assertTrue(farmLayout.waitForBell() && farmLayout.waitUntil(LIVE_MS) { !farmBell.hasBadge() },
                    "Pre-condition: Farm Manager vẫn có số chưa đọc")
                publish(1, fixture("rieng tai khoan"))
                assertTrue(layout.waitUntil(LIVE_MS) { layout.bellBadgeText() == "1" && farmLayout.bellBadgeText() == "1" },
                    "Bước 2: cả hai tài khoản phải cùng thấy 1")
                bell.toggle()
                assertNoBadge(3, panelOpen = true)
                farmLayout.reload()
                assertTrue(farmLayout.waitForBell() && farmLayout.waitUntil(LIVE_MS) { farmLayout.bellBadgeText() == "1" },
                    "Bước 4: số của Farm Manager vẫn là 1 sau tải lại")
                assertCount(5, 0, admin.unreadCount())
                assertCount(6, 1, farm.unreadCount())
                val noAuth = EventApiClient(null).use { it.unreadCount() }
                assertAll("Bước 7",
                    { assertEquals(401, noAuth.status, "HTTP khi thiếu Authorization") },
                    { assertFalse(EventResponseSpec.hasCountField(noAuth), "Response chứa count") },
                )
            }
        }
    }

    @Test
    @Tag("TCUXUI_018") @Tag("EdgeCase")
    @DisplayName("TCUXUI_018 Đọc event từ chuông giữ nguyên status New")
    fun TCUXUI_018() {
        loginAs()
        val event = fixture("giu status", HIGH)
        publish(1, event)
        openEvents(2, event)
        val id = events.rowId(event.detectedObject)
        assertNotNull(id, "Bước 2: thiếu mã của event " + event.detectedObject)
        assertEquals(NEW, events.fields(event.detectedObject).status, "Bước 2: status trước khi đọc")
        bell.toggle()
        assertNoBadge(3, panelOpen = true)
        assertPanelContains(3, event.detectedObject)
        assertEquals(NEW, bell.rows().single { it.title == event.detectedObject }.subtitle.substringAfterLast(" · "),
            "Bước 3: trạng thái trong hộp chuông")
        openDetailFromBell(4, event, id)
        openEvents(5)
        layout.reload()
        assertTrue(layout.waitForPath(EventsPage.PATH) && events.waitForEvent(event.detectedObject),
            "Bước 5: AI Events chưa mở lại hoặc thiếu event sau F5")
        assertEquals(NEW, events.fields(event.detectedObject).status, "Bước 5: status sau F5")
        EventApiClient(tokenOf()).use { api ->
            assertStatuses(6, api, event to NEW)
            assertCount(7, 0, api.unreadCount())
        }
    }

    @Test
    @Tag("TCUXUI_019") @Tag("HappyCase")
    @DisplayName("TCUXUI_019 Thứ tự event, bấm dòng mở chi tiết và thao tác mở, đóng hộp chuông")
    fun TCUXUI_019() {
        loginAs()
        val fixtures = listOf(MEDIUM, HIGH, CRITICAL).mapIndexed { i, severity ->
            if (i > 0) waitBetweenEvents(1, 10_000)
            fixture("ds " + (i + 1), severity).also { publish(1, it) }
        }
        val (oldest, _, newest) = fixtures
        val ordered = fixtures.reversed().toTypedArray()
        openEvents(2, *ordered)
        val newestId = events.rowId(newest.detectedObject)
        assertNotNull(newestId, "Bước 2: thiếu mã của event " + newest.detectedObject)
        events.setResolved(oldest.detectedObject)
        assertTrue(events.waitForStatus(oldest.detectedObject, RESOLVED), "Bước 3: event đầu chưa thành Resolved")
        bell.toggle()
        assertPanelRows(4, *ordered)
        assertNoBadge(4, panelOpen = true)
        assertPanelBelowBell(4)
        assertEquals(RESOLVED, bell.rows()[2].subtitle.substringAfterLast(" · "), "Bước 4: event Resolved vẫn có trong hộp")
        openDetailFromBell(5, newest, newestId)
        assertEquals(CRITICAL, detail.details()?.severity, "Bước 5: mức của event trên trang chi tiết")
        openEvents(6)
        layout.reload()
        assertTrue(layout.waitForPath(EventsPage.PATH) && layout.waitForTitle(), "Bước 6: chưa mở lại AI Events sau F5")
        assertNoBadge(6, panelOpen = false)
        assertStaysWithoutBadge(6)
        bell.toggle()
        assertPanelRows(7, *ordered)
        assertNoBadge(7, panelOpen = true)
        bell.toggle()
        assertClosedOnEvents(8)
        bell.toggle()
        assertPanelRows(9, *ordered)
        assertPanelBelowBell(9)
        layout.clickTitle()
        assertClosedOnEvents(10)
        EventApiClient(tokenOf()).use { api ->
            val recent = recent(11, api)
            assertAll("Bước 11",
                { assertEquals(ordered.map { it.detectedObject }, recent.take(3).map(EventResponseSpec::title), "Ba event đầu") },
                { assertTrue(recent.all { EventResponseSpec.severity(it) in NOTIFICATION_SEVERITIES &&
                    EventResponseSpec.status(it)?.let { status -> status != FALSE_POSITIVE } == true },
                    "Chỉ có Critical, High, Medium, không gồm False Positive") },
                { assertTrue(recent.zipWithNext().all { (a, b) ->
                    val time = EventResponseSpec.time(b)
                    time != null && EventResponseSpec.time(a)?.isBefore(time) == false
                }, "API xếp mới nhất trước") },
            )
        }
    }

    @Test
    @Tag("TCUXUI_020") @Tag("HappyCase")
    @DisplayName("TCUXUI_020 Chấm mức độ, tiêu đề rút gọn, dòng phụ và giờ trong hộp chuông")
    fun TCUXUI_020() {
        loginAs()
        val medium = fixture("dong Medium", MEDIUM)
        publish(1, medium)
        waitBetweenEvents(1, DISTINCT_TS_MS)
        val high = fixture("dong High", HIGH)
        publish(1, high)
        waitBetweenEvents(1, DISTINCT_TS_MS)
        val digits = (0..9).joinToString("")
        val critical = fixture("$LONG_TITLE $digits $digits", CRITICAL)
        publish(1, critical)
        val ordered = arrayOf(critical, high, medium)
        bell.toggle()
        assertPanelRows(2, *ordered)
        val rows = bell.rows().take(3)
        assertAll("Bước 3",
            { assertTrue(bell.dotColor(critical.detectedObject)?.isRed == true, "Critical: chấm đỏ") },
            { assertTrue(bell.dotColor(high.detectedObject)?.isOrange == true, "High: chấm cam") },
            { assertTrue(bell.dotColor(medium.detectedObject)?.isYellow == true, "Medium: chấm vàng") },
        )
        assertTrue(bell.titleIsEllipsized(critical.detectedObject), "Bước 4: tiêu đề Critical phải hiện ellipsis trên một dòng")
        bell.toggle()
        openEvents(5, *ordered)
        ordered.zip(rows).forEach { (event, row) ->
            val fields = events.fields(event.detectedObject)
            assertEquals(listOf(fields.type, fields.zone, fields.status), row.subtitle.split(" · "), "Bước 5: ba phần dòng phụ")
            assertTrue(displayedMoment(row, publishedMoment(event)), "Bước 6: ngày trên, giờ dưới theo ts đã publish")
        }
        EventApiClient(tokenOf()).use { api ->
            val recent = recent(7, api).take(3)
            assertEquals(ordered.map { it.detectedObject }, recent.map(EventResponseSpec::title), "Bước 7: ba event đầu")
            recent.zip(ordered.zip(rows)).forEach { (item, pair) ->
                val (event, row) = pair
                assertAll("Bước 7",
                    { assertEquals(event.severity, EventResponseSpec.severity(item), "Mức") },
                    { assertEquals(event.eventType, EventResponseSpec.type(item), "Loại") },
                    { assertEquals(listOf(event.zone, NEW), listOf(EventResponseSpec.zone(item), EventResponseSpec.status(item)), "Khu vực, trạng thái") },
                    { assertTrue(displayedMoment(row, EventResponseSpec.time(item)), "Thời gian API khớp dòng trong hộp") },
                )
            }
        }
    }

    @Test
    @Tag("TCUXUI_021") @Tag("HappyCase")
    @DisplayName("TCUXUI_021 Tổng event, cuộn trong hộp EN và mở AI Events không lọc")
    fun TCUXUI_021() {
        loginAs()
        EventApiClient(tokenOf()).use { api ->
            val day = LocalDate.now(VN)
            val existing = recentRowsAboveCutoff(recent(1, api), day).size
            repeat((MINIMUM_EVENTS - existing).coerceAtLeast(0)) { publish(1, fixture("hop chuong " + (it + 1))) }
            assertTrue(bell.waitUntil(LIVE_MS) {
                val response = api.recent()
                response.status == 200 && recentRowsAboveCutoff(EventResponseSpec.items(response), day).size >= MINIMUM_EVENTS
            }, "Pre-condition: chưa có đủ 10 event trong 7 ngày")
            bell.toggle()
            assertTrue(bell.waitUntil(LIVE_MS) { bell.isOpen() && bell.rows().size >= MINIMUM_EVENTS },
                "Bước 1: hộp chưa mở hoặc thiếu dữ liệu")
            assertEquals(BellPanel.TITLE_EN, bell.headerTitle(), "Bước 1: tiêu đề hộp")
            val expected = recentRowsAboveCutoff(recent(2, api), day).size
            assertEquals(expected, bell.total(), "Bước 2: tổng event trong 7 ngày")
            val heading = bell.headingBox()
            val footer = bell.footerBox()
            val pageScroll = layout.contentScrollTop()
            assertAll("Bước 3",
                { assertTrue(bell.scrollList(), "Danh sách phải cuộn được") },
                { assertTrue(sameBox(heading, bell.headingBox()) && sameBox(footer, bell.footerBox()), "Đầu và cuối hộp đứng yên") },
                { assertTrue(near(layout.contentScrollTop(), pageScroll) && bell.withinViewport(), "Trang đứng yên và hộp trong viewport") },
            )
            assertAll("Bước 4",
                { assertEquals(BellPanel.FOOTER_EN, bell.footerText(), "Nút cuối hộp") },
                { assertTrue(bell.footerColor().isBlue, "Nút cuối hộp có chữ xanh") },
            )
            bell.openAllEvents()
            assertFilters(5, FILTERS_EN)
        }
    }

    @Test
    @Tag("TCUXUI_022") @Tag("HappyCase")
    @DisplayName("TCUXUI_022 Hộp chuông tiếng Việt và nhãn lọc Sự kiện AI")
    fun TCUXUI_022() {
        loginAs()
        EventApiClient(tokenOf()).use { api ->
            if (recent(1, api).isEmpty()) {
                val fallback = fixture("hop VI")
                publish(1, fallback)
                assertTrue(bell.waitUntil(LIVE_MS) { EventResponseSpec.find(api.recent(), fallback.detectedObject) != null },
                    "Pre-condition: API chưa có event để đối chiếu")
            }
            navBar.switchLanguage("VI")
            bell.toggle()
            assertTrue(bell.waitUntil(LIVE_MS) { bell.isOpen() && bell.rows().isNotEmpty() }, "Bước 1: hộp VI có dữ liệu")
            assertAll("Bước 1",
                { assertEquals(BellPanel.TITLE_VI, bell.headerTitle(), "Tiêu đề") },
                { assertTrue((bell.total() ?: -1) > 0, "Có số tổng") },
            )
            assertAll("Bước 2",
                { assertEquals(BellPanel.FOOTER_VI, bell.footerText(), "Nhãn nút") },
                { assertTrue(bell.footerColor().isBlue, "Chữ nút xanh") },
                { assertFalse(bell.panelText().contains(BellPanel.TITLE_EN) || bell.panelText().contains(BellPanel.FOOTER_EN),
                    "Hộp còn nhãn tiếng Anh") },
            )
            val rows = bell.rows()
            assertTrue(rows.all { it.dateAboveTime && DATE_PATTERN.matches(it.date.orEmpty()) && TIME_PATTERN.matches(it.time.orEmpty()) },
                "Bước 3: ngày trên, giờ dưới, đúng định dạng")
            assertTrue(rows.all { it.subtitle.substringAfterLast(" · ") in STATUSES_VI.values },
                "Bước 4: trạng thái của các dòng hiển thị tiếng Việt")
            val recent = recent(5, api)
            assertTrue(recent.size >= rows.size, "Bước 5: API recent thiếu các dòng đang hiển thị")
            rows.zip(recent).forEach { (row, item) ->
                assertAll("Bước 5",
                    { assertEquals(EventResponseSpec.title(item), row.title, "Tiêu đề dòng tương ứng") },
                    { assertTrue(displayedMoment(row, EventResponseSpec.time(item)), "Thời gian API và UI") },
                    { assertTrue(EventResponseSpec.severity(item) in NOTIFICATION_SEVERITIES, "API trả mức độ tiếng Anh") },
                    { assertEquals(STATUSES_VI[EventResponseSpec.status(item)], row.subtitle.substringAfterLast(" · "), "Trạng thái VI") },
                )
            }
            bell.openAllEvents()
            assertFilters(6, FILTERS_VI)
            val first = recent.first()
            val id = EventResponseSpec.id(first)
            assertNotNull(id, "Bước 4: thiếu mã event đầu danh sách để đối chiếu bảng")
            assertTrue(events.waitForEvent(id), "Bước 4: không thấy event đầu bảng theo mã API")
            val fields = events.fields(id)
            assertAll("Bước 4",
                { assertEquals(fields.status, rows.first().subtitle.substringAfterLast(" · "), "Trạng thái VI trong bảng và hộp") },
                { assertEquals(SEVERITY_VI[EventResponseSpec.severity(first)], fields.severity, "Mức độ VI của event trong bảng") },
            )
            navBar.switchLanguage("EN")
            assertFilters(7, FILTERS_EN)
        }
    }

    @Test
    @Tag("TCUXUI_023") @Tag("PerformanceCase")
    @DisplayName("TCUXUI_023 SSE cập nhật badge và hộp chuông trong 5 giây")
    fun TCUXUI_023() {
        requireIsolatedFeed()
        loginAs()
        EventApiClient(tokenOf()).use { api ->
            clearNetwork()
            layout.reload()
            assertTrue(layout.waitForBell(), "Bước 2: không thấy chuông sau tải lại")
            assertTrue(layout.waitUntil(LIVE_MS) {
                apiCalls().any { it.method == "GET" && it.path == BellPanel.STREAM_PATH && it.type == "eventsource" && it.status == 200 }
            }, "Bước 3: thiếu kết nối SSE thành công")
            val before = unreadBeforePublish(4, api)
            clearNetwork()
            val first = fixture("realtime 1")
            publishAndObserve(5, 6, first) { shownUnread() in before.afterOneMore() }
            val abbreviated = abbreviatedAfterOneMore(6, before, api)
            bell.toggle()
            assertPanelRows(7, first)
            waitBetweenEvents(8, DISTINCT_TS_MS)
            val second = fixture("realtime 2")
            publishAndObserve(8, 9, second) {
                bell.isOpen() && bell.rows().take(2).map { it.title } == listOf(second.detectedObject, first.detectedObject)
            }
            assertAll("Bước 9",
                { assertTrue(documentRequests().isEmpty(), "Trang đã tải lại") },
                { assertTrue(apiCalls().none { it.path == BellPanel.STREAM_PATH && it.status != 200 }, "SSE bị ngắt hoặc lỗi") },
            )
            assertEquals(listOf(second.detectedObject, first.detectedObject), recent(10, api).take(2).map(EventResponseSpec::title),
                "Bước 10: thứ tự event API")
            if (abbreviated) blockedAt(6, ABBREVIATED)
        }
    }

    @Test
    @Tag("TCUXUI_024") @Tag("EdgeCase")
    @DisplayName("TCUXUI_024 Ô số ở chuông và cạnh AI Events cùng hiện một số, cùng ẩn khi số chưa đọc về 0")
    fun TCUXUI_024() {
        requireIsolatedFeed()
        loginAs()
        EventApiClient(tokenOf()).use { api ->
            val before = unreadBeforePublish(1, api)
            publish(1, fixture("ve 0"))
            assertSameBadges(2, before.afterOneMore())
            assertBadge(2, before.afterOneMore())
            abbreviatedAfterOneMore(2, before, api)
            bell.toggle()
            assertNoBadge(3, panelOpen = true)
            assertNoSidebarBadge(3)
            layout.reload()
            assertNoBadge(4, panelOpen = false)
            assertTrue(navBar.waitForSidebar(), "Bước 4: thiếu sidebar sau F5")
            assertStaysWithoutBadge(4, ::hasSidebarBadge)
            assertColor(BellPanel.ICON_COLOR, bell.iconColor(), "Bước 4: icon xám")
            navBar.clickMenu(DASHBOARD_MENU)
            assertTrue(layout.waitForPath("/"), "Bước 5: chưa mở Dashboard")
            assertNoBadge(5)
            assertNoSidebarBadge(5)
            navBar.clickMenu(CAMERA_MENU)
            assertTrue(layout.waitForPath(CameraManagementPage.PATH), "Bước 6: chưa mở Camera Management")
            assertNoBadge(6)
            assertNoSidebarBadge(6)
            assertCount(7, 0, api.unreadCount())
        }
    }

    /** Đọc hai ô trong cùng một lần chờ để không so số cũ của ô này với số mới của ô kia. */
    private fun assertSameBadges(step: Int, expected: Set<String>) {
        assertTrue(navBar.waitUntil(LIVE_MS) {
            shownUnread() in expected && navBar.menuItemBadgeText(EVENTS_MENU) == layout.bellBadgeText()
        }, "Bước $step: chuông và ô số cạnh AI Events phải cùng hiện một số trong $expected")
        val colors = navBar.menuItemBadgeText(EVENTS_MENU)?.let { navBar.menuItemBadgeColors(EVENTS_MENU, it) }
        assertAll("Bước $step",
            { assertColor(BellPanel.BADGE_BACKGROUND, colors?.second, "Nền ô số cạnh AI Events") },
            { assertColor(BellPanel.BADGE_COLOR, colors?.first, "Chữ ô số cạnh AI Events") },
        )
    }

    /** Còn số (kể cả "0") hoặc còn ô đỏ rỗng cạnh mục AI Events. */
    private fun hasSidebarBadge(): Boolean = navBar.menuItemBadgeText(EVENTS_MENU) != null ||
        navBar.menuItemHasFill(EVENTS_MENU, BellPanel.BADGE_BACKGROUND)

    private fun assertNoSidebarBadge(step: Int) {
        assertTrue(navBar.waitUntil(LIVE_MS) { !hasSidebarBadge() }, "Bước $step: còn ô số cạnh mục AI Events")
    }

    private fun assertPanelContains(step: Int, marker: String) {
        assertTrue(bell.waitUntil(LIVE_MS) { bell.isOpen() && bell.rows().any { it.title == marker } },
            "Bước $step: không thấy dòng $marker trong hộp chuông")
    }

    /** Bấm dòng của [event] trong hộp chuông: mở /events/[id], Status New, hộp đóng. */
    private fun openDetailFromBell(step: Int, event: EventPayload, id: String) {
        bell.clickRow(event.detectedObject)
        assertTrue(detail.waitUntil(LIVE_MS) { detail.idFromPath() == id && detail.details() != null },
            "Bước $step: chưa mở chi tiết của đúng event vừa bấm")
        assertAll("Bước $step",
            { assertEquals(NEW, detail.details()?.status, "Status trên trang chi tiết") },
            { assertTrue(bell.waitUntil(LIVE_MS) { !bell.isOpen() }, "Hộp danh sách còn mở") },
        )
    }

    private fun assertPanelBelowBell(step: Int) {
        val panel = bell.box()
        val trigger = layout.bellBox()
        assertNotNull(panel, "Bước $step: thiếu hộp chuông")
        assertNotNull(trigger, "Bước $step: thiếu nút chuông")
        assertTrue(bell.withinViewport() && panel.y >= trigger.y + trigger.height - 1 &&
            near(panel.x + panel.width, trigger.x + trigger.width, 24.0), "Bước $step: hộp ngay dưới chuông và nằm trong viewport")
    }

    private fun assertClosedOnEvents(step: Int) {
        assertAll("Bước $step",
            { assertTrue(bell.waitUntil(LIVE_MS) { !bell.isOpen() }, "Hộp đóng") },
            { assertEquals(EventsPage.PATH, layout.currentPath(), "Vẫn ở AI Events") },
        )
    }

    private fun waitBetweenEvents(step: Int, millis: Long) {
        val start = System.nanoTime()
        check(bell.waitUntil(millis + 1_000) { TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start) >= millis }) {
            "Bước $step: không giữ được khoảng cách $millis ms giữa hai lần publish"
        }
    }

    private fun assertFilters(step: Int, expected: List<String>) {
        assertTrue(events.waitForPath(EventsPage.PATH) && events.waitUntil(LIVE_MS) { events.selectedFilters() == expected },
            "Bước $step: cần mở AI Events với hai bộ lọc mặc định $expected")
    }

    private fun publishAndObserve(publishStep: Int, observationStep: Int, event: EventPayload, updated: () -> Boolean) {
        val start = System.nanoTime()
        publish(publishStep, event)
        val remaining = LIVE_MS - TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start)
        assertTrue(remaining > 0 && bell.waitUntil(remaining, updated) &&
            System.nanoTime() - start <= TimeUnit.MILLISECONDS.toNanos(LIVE_MS.toLong()),
            "Bước $observationStep: giao diện chưa cập nhật trong 5 giây tính từ lúc publish")
    }

    companion object {
        private const val MINIMUM_EVENTS = 10
        /** ts của payload chỉ tới giây; cách hơn 1 giây thì hai event không trùng ts. */
        private const val DISTINCT_TS_MS = 1_100L
        private const val LONG_TITLE = "tieu de rat dai de kiem cat chu trong hop chuong"
        private val DATE_PATTERN = Regex("""\d{2}/\d{2}/\d{4}""")
        private val TIME_PATTERN = Regex("""\d{2}:\d{2}:\d{2}""")
        private val FILTERS_EN = listOf("All Severity", "All Status")
        private val FILTERS_VI = listOf("Tất cả mức độ", "Tất cả trạng thái")
        private val STATUSES_VI = mapOf(NEW to "Mới", RESOLVED to "Đã giải quyết", FALSE_POSITIVE to "Báo động giả")
        private val SEVERITY_VI = mapOf(CRITICAL to "Nghiêm trọng", HIGH to "Cao", MEDIUM to "Trung bình")
    }
}
