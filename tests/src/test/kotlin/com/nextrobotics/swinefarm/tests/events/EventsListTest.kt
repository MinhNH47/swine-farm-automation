package com.nextrobotics.swinefarm.tests.events

import com.nextrobotics.swinefarm.tests.support.EventFixtures.Seed
import com.google.gson.JsonObject
import com.nextrobotics.swinefarm.api.client.CameraApiClient
import com.nextrobotics.swinefarm.api.spec.CameraListSpec
import com.nextrobotics.swinefarm.api.spec.EventResponseSpec
import com.nextrobotics.swinefarm.core.utils.TimeText
import com.nextrobotics.swinefarm.pages.events.EventsPage
import com.nextrobotics.swinefarm.tests.support.below
import com.nextrobotics.swinefarm.tests.support.leftOf
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.Locale

class EventsListTest : EventsTestSupport() {

    @Test
    @Tag("TCEVT_001")
    @Tag("HappyCase")
    @DisplayName("TCEVT_001 Xác minh bố cục trang AI Events ở chế độ EN: đầu trang, 4 box, khung bộ lọc, dòng đếm, sắp xếp, 11 cột, thanh thao tác hàng loạt và phân trang.")
    fun TCEVT_001() {
        val seed = publish(1, "bo cuc", camera(1))
        loginAs()
        assertAdminMenu(2)
        val started = System.nanoTime()
        navBar.clickMenu(EVENTS_MENU, settleMs = 0, timeoutMs = 10_000)
        assertTrue(events.waitForPath(EventsPage.PATH, 10_000) && System.nanoTime() - started <= 10_000_000_000L,
            "Bước 2: đường dẫn danh sách trong 10 giây từ lúc bấm")
        assertColor(BLUE, navBar.menuBackground(EVENTS_MENU), "Bước 2: nền mục sidebar")
        assertColor(WHITE, navBar.menuTextColor(EVENTS_MENU), "Bước 2: chữ mục sidebar")
        assertColor(WHITE, navBar.menuIconColor(EVENTS_MENU), "Bước 2: icon mục sidebar")
        val badge = requiredValue(navBar.menuItemBadgeText(EVENTS_MENU), "Bước 2: số sự kiện chưa đọc")
        assertColor("#FB2C36", navBar.menuItemBadgeColors(EVENTS_MENU, badge)?.first, "Bước 2: nền ô số đỏ")
        expectRows(6, seed)
        assertTrue(events.heading() && events.textVisible(SUBTITLE_EN) && !events.hasButton("Export"), "Bước 3: đầu trang EN")
        val metrics = events.metrics()
        assertEquals(BOXES_EN, metrics.map { it.label }, "Bước 3: nhãn bốn box và thứ tự")
        assertTrue(metrics.all { it.icon && it.value.isNotBlank() }, "Bước 3: mỗi box có icon và giá trị")
        assertTrue(events.metricBoxes().zipWithNext().all { (a, b) -> leftOf(a, b) }, "Bước 3: bốn box trên cùng hàng")
        listOf(RED, ORANGE, "#D08700", GREEN).zip(metrics).forEach { (color, metric) ->
            assertColor(color, metric.color, "Bước 3: màu số của ${metric.label}")
        }
        assertTrue(events.hasSelectedFilter(ALL_SEVERITY) && events.hasSelectedFilter(ALL_STATUS) &&
            events.filterIconClasses(FILTER).any { it in FILTER_ICONS } &&
            events.filterIconClasses(RESET).any { it in RESET_ICONS } && !events.hasSelectedFilter(ALL_TYPES),
            "Bước 4: bộ lọc mặc định và hàng nâng cao thu gọn")
        val firstFilters = events.primaryFilterBoxes(FILTER, RESET)
        assertTrue(firstFilters.zipWithNext().all { (a, b) -> leftOf(a, b) } &&
            below(firstFilters.first(), events.metricBoxes().last()), "Bước 4: bộ lọc ở dưới box, theo thứ tự trái sang phải")
        assertTrue(count(5).from == 1 && events.textVisible("Sort by:") && events.hasSelectedFilter(MOST_RECENT),
            "Bước 5: dòng đếm và sắp xếp")
        assertTrue(COUNT_UNIT_EN.containsMatchIn(events.countLine().orEmpty()), "Bước 5: dòng đếm có đơn vị sự kiện EN")
        val (counter, sort) = events.countAndSortBoxes(MOST_RECENT)
        assertTrue(leftOf(counter, sort), "Bước 5: đếm bên trái, sắp xếp bên phải")
        assertEquals(COLUMNS_EN, events.columns(), "Bước 6: 11 cột theo thứ tự")
        val styles = events.columnStyles()
        assertEquals(COLUMNS_EN.size, styles.size, "Bước 6: đo tất cả tiêu đề")
        styles.drop(1).forEachIndexed { index, style ->
            assertTrue(style.uppercase, "Bước 6: tiêu đề ${COLUMNS_EN[index + 1]} in hoa")
            assertColor("#6A7282", style.color, "Bước 6: chữ tiêu đề ${COLUMNS_EN[index + 1]}")
            assertColor("#F9FAFB", style.background, "Bước 6: nền tiêu đề ${COLUMNS_EN[index + 1]}")
        }
        assertTrue(events.rowHasDetection(0, seed.marker), "Bước 6: fixture ở dòng đầu")
        assertTrue(events.bulkLabelVisible() && events.bulkActionsStayDisabled(), "Bước 7: thanh thao tác hàng loạt mờ")
        assertActivePage(7, 1)
        assertTrue(listOf("First page", "Previous").map(events::paging).all { it.disabled && it.opacity < 1 } &&
            events.hasButton("Next") && events.hasButton("Last page"), "Bước 7: nút đầu và trước mờ, có nút tiếp và cuối")
        val (bulk, pagination) = events.footerBoxes(RESOLVE_SELECTED, "First page")
        assertTrue(leftOf(bulk, pagination), "Bước 7: thao tác hàng loạt ở trái, phân trang ở phải")
        val list = firstPage(8)
        assertEquals(50 to 0, list.limit to list.offset, "Bước 8: limit và offset")
        assertEquals(seed.marker, list.items.firstOrNull()?.let(EventResponseSpec::title), "Bước 8: items[0] là fixture")
        compareTable(8, list)
        val stats = summary(9)
        assertEquals(metricNumbers(9), listOf(stats.newEvents, stats.criticalEvents, stats.warningEvents), "Bước 9: API khớp ba box")
        val displayed = events.summaryValues().last()
        if (stats.falsePositiveRate == null) {
            assertEquals("—", displayed, "Bước 9: API null phải hiển thị dấu gạch dài")
        } else {
            assertEquals(String.format(Locale.ROOT, "%.1f%%", stats.falsePositiveRate), displayed, "Bước 9: tỷ lệ báo động giả")
        }
    }

    @Test
    @Tag("TCEVT_002")
    @Tag("HappyCase")
    @DisplayName("TCEVT_002 Xác minh chữ tiếng Việt của trang AI Events khi chọn VI: tiêu đề, phụ đề, box, bộ lọc, Khoảng thời gian, Sắp xếp, tên cột, thao tác hàng loạt.")
    fun TCEVT_002() {
        openList(1)
        assertTrue(events.waitForRows(), "Bước 1: danh sách có dữ liệu")
        val document = events.documentIdentity()
        navBar.clickLanguage("VI")
        assertTrue(events.heading(vietnamese = true), "Bước 2: trang chuyển tiếng Việt")
        assertEquals(document, events.documentIdentity(), "Bước 2: không tải lại trang")
        assertEquals(BOXES_VI, events.metrics().map { it.label }, "Bước 3: bốn box VI")
        val hasSubtitle = events.textVisible(SUBTITLE_VI)
        assertTrue(events.hasSelectedFilter(ALL_SEVERITY_VI) && events.hasSelectedFilter(ALL_STATUS_VI) &&
            events.hasButton(FILTER_VI) && events.hasButton(RESET_VI), "Bước 4: bộ lọc và đặt lại bằng tiếng Việt")
        events.toggleFilters(FILTER_VI)
        assertTrue(events.filterLabels().containsAll(FILTER_LABELS_VI), "Bước 5: bốn nhãn nâng cao")
        assertTrue(listOf("Tất cả loại", "Tất cả khu vực", "Tất cả camera").all(events::hasSelectedFilter),
            "Bước 5: các giá trị mặc định")
        val times = events.filterOptions("1 giờ qua")
        assertTrue(events.textVisible("Sắp xếp theo:"), "Bước 7: nhãn sắp xếp")
        assertEquals(SORTS_VI, events.filterOptions("Gần nhất"), "Bước 7: năm lựa chọn sắp xếp")
        assertEquals(COLUMNS_VI, events.columns(), "Bước 8: tên cột VI")
        val bulkVietnameseMissing = listOf("Thao tác hàng loạt:", "Đánh dấu đã xử lý", "Đánh dấu báo động giả").filterNot(events::textVisible)
        val countVietnamese = events.countLine()
        val idleBefore = visibleRequestsDuringLanguageCheck()
        val network = observeCurrentTab()
        navBar.clickLanguage("EN")
        assertTrue(events.heading(), "Bước 9: tiêu đề trở lại EN")
        val restoredEnglish = events.columns() == COLUMNS_EN && events.hasButton(FILTER) && events.hasButton(RESET) &&
            events.hasSelectedFilter(ALL_SEVERITY) && events.hasSelectedFilter(ALL_STATUS) &&
            events.hasSelectedFilter(MOST_RECENT) && events.bulkActionVisible(RESOLVE_SELECTED) &&
            events.bulkActionVisible(MARK_FALSE_POSITIVE)
        navBar.clickLanguage("VI")
        assertTrue(events.heading(vietnamese = true), "Bước 9: tiêu đề trở lại VI")
        val restoredVietnamese = events.columns() == COLUMNS_VI &&
            events.hasSelectedFilter(ALL_SEVERITY_VI) && events.hasSelectedFilter(ALL_STATUS_VI) &&
            events.hasSelectedFilter("Gần nhất") && events.hasButton(FILTER_VI) && events.hasButton(RESET_VI)
        val englishControls = listOf(FILTER, RESET, "Export").filter(events::hasButton) +
            listOf(RESOLVE_SELECTED, MARK_FALSE_POSITIVE).filter(events::bulkActionVisible)
        val englishLabels = listOf("Sort by:", "Event Type", "Time Range", SUBTITLE_EN).filter(events::textVisible) +
            listOfNotNull("Bulk actions".takeIf { events.bulkLabelVisible() })
        events.waitUntil(1_000) { false }
        val afterToggle = apiRequestCounts(network)
        val idleAfter = visibleRequestsDuringLanguageCheck()
        val caused = afterToggle.filter { (route, requests) ->
            requests > minOf(idleBefore[route] ?: 0, idleAfter[route] ?: 0)
        }
        assertTrue(caused.isEmpty(), "Bước 9: đổi ngôn ngữ không phát sinh thêm request API: $caused")
        assertAll(
            { assertTrue(hasSubtitle, "Bước 3: phụ đề tiếng Việt") },
            { assertEquals(TIMES_VI, times, "Bước 6: năm lựa chọn khoảng thời gian") },
            { assertTrue(bulkVietnameseMissing.isEmpty(), "Bước 8: thiếu chữ VI ở thanh hàng loạt $bulkVietnameseMissing") },
            { assertTrue(countVietnamese?.endsWith(" sự kiện") == true, "Bước 8: dòng đếm VI, hiện $countVietnamese") },
            { assertTrue(restoredEnglish && restoredVietnamese, "Bước 9: bảng và bộ lọc đổi qua lại EN/VI") },
            { assertTrue(englishControls.isEmpty() && englishLabels.isEmpty(), "Bước 9: không còn nhãn hoặc nút EN: ${englishControls + englishLabels}") },
            { assertEquals(document, events.documentIdentity(), "Bước 9: tài liệu không tải lại") },
        )
    }

    @Test
    @Tag("TCEVT_003")
    @Tag("HappyCase")
    @DisplayName("TCEVT_003 Xác minh cách đếm 4 box theo bộ lọc đang chọn: \"New Events\" gồm Critical, High, Medium còn New; box \"Critical\" đếm Critical và High mọi Status; \"Medium\" đếm mọi Status; event Low không hiện trong danh sách và không vào box; đổi bộ lọc thì box đổi theo.")
    fun TCEVT_003() {
        isolatedFeed(2)
        val camera = camera(2)
        broker(2)
        openList(1)
        assertTrue(events.waitForRows(), "Bước 1: dữ liệu tải xong")
        val (n, c, mediumCount) = metricNumbers(1)
        val rate = events.falsePositiveRate(false)
        val original = events.documentIdentity()
        val visible = SEVERITIES.dropLast(1).map { publish(2, "box ${it.lowercase()}", camera, it) }
        val started = System.nanoTime()
        val seeds = visible + publish(2, "box low", camera, LOW)
        awaitMetrics(3, started) { values ->
            values.take(3).map { it.filter(Char::isDigit).toIntOrNull() } == listOf(n + 3, c + 2, mediumCount + 1) &&
                values.lastOrNull() == rate && visible.all { events.hasDetection(it.marker) }
        }
        confirmMatches(3, seeds, visible)
        assertEquals(original, events.documentIdentity(), "Bước 3: cập nhật không F5")
        changeRow(4, seeds.first(), RESOLVED)
        awaitMetrics(5) { values ->
            values.take(3).map { it.filter(Char::isDigit).toIntOrNull() } == listOf(n + 2, c + 2, mediumCount + 1)
        }
        events.toggleFilters(FILTER)
        serverList(6) { events.selectFilter(ALL_TIME, LAST_HOUR) }
        val filterAt = Instant.now()
        val captured = requiredValue(events.captureList(mapOf("camera" to camera.id), emptySet(), requireSummary = true) {
            events.selectFilter(ALL_CAMERAS, camera.id)
        }, "Bước 6: thiếu GET danh sách theo camera")
        val filters = captured.query.filterKeys { it in ACTIVE_FILTER_QUERY }
            .mapValues { (key, values) -> requiredValue(values.singleOrNull(), "Bước 6: tham số $key có đúng một giá trị") }
        assertTrue(filters.keys.any { it in TIME_KEYS } && events.hasSelectedEquivalentFilter(LAST_HOUR) &&
            events.hasSelectedFilter(camera.id), "Bước 6: chọn Last hour và camera, request có cả hai bộ lọc")
        val page = readList(6, captured.result)
        assertTrue(events.waitUntil { events.rows().map { it.id } == page.items.map(EventResponseSpec::id) },
            "Bước 6: bảng khớp danh sách đã lọc")
        confirmMatches(6, seeds, visible)
        val rows = allServerItems(7, *filters.toList().toTypedArray())
        val now = Instant.now()
        assertTrue(rows.isNotEmpty() && rows.all {
            EventResponseSpec.camera(it) == camera.id && EventResponseSpec.severity(it) in SEVERITIES.dropLast(1) &&
                EventResponseSpec.time(it)?.let { time -> time in filterAt.minusSeconds(3602)..now.plusSeconds(2) } == true
        }, "Bước 6: camera đã chọn trong một giờ, không có Low")
        val expected = listOf(rows.count { EventResponseSpec.status(it) == NEW },
            rows.count { EventResponseSpec.severity(it) in setOf(CRITICAL, HIGH) },
            rows.count { EventResponseSpec.severity(it) == MEDIUM })
        assertEquals(expected, metricNumbers(7), "Bước 7: box theo toàn bộ kết quả lọc")
        val statuses = rows.map { requiredValue(EventResponseSpec.status(it), "Bước 7: trạng thái event trong kết quả") }
        val closed = statuses.count { it == RESOLVED || it == FALSE_POSITIVE }
        val expectedRate = if (closed == 0) "—" else String.format(
            Locale.ROOT, "%.1f%%", 100.0 * statuses.count { it == FALSE_POSITIVE } / closed,
        )
        assertEquals(expectedRate, events.falsePositiveRate(false), "Bước 7: tỷ lệ báo động giả theo kết quả lọc")
        val browserResponse = requiredValue(captured.summary, "Bước 7: GET summary từ UI có cùng điều kiện lọc")
        assertEquals(200, browserResponse.status, "Bước 7: GET summary theo bộ lọc")
        val stats = summary(8, filters)
        assertEquals(stats, EventResponseSpec.summary(browserResponse), "Bước 8: summary từ UI và GET đối chứng")
        assertEquals(expected, listOf(stats.newEvents, stats.criticalEvents, stats.warningEvents), "Bước 8: tổng API")
    }

    @Test
    @Tag("TCEVT_004")
    @Tag("EdgeCase")
    @DisplayName("TCEVT_004 Xác minh \"False Positive Rate\" = số False Positive / (Resolved + False Positive), tính trên khoảng thời gian đang lọc, 1 chữ số thập phân, cập nhật khi đổi Status.")
    fun TCEVT_004() {
        isolatedFeed(1)
        val camera = camera(1)
        val seeds = (1..3).map { publish(1, "fp $it", camera, type = DISINFECTION) }
        openList(2)
        expectRows(2, *seeds.toTypedArray())
        events.toggleFilters(FILTER)
        assertTrue(events.hasSelectedEquivalentFilter(ALL_TIME), "Bước 2: giữ khoảng thời gian All time")
        assertTrue(seeds.all { events.status(it.marker) == NEW }, "Bước 2: ba fixture ở trạng thái New")
        val resolved = list(3, "status" to RESOLVED, "limit" to 1).total
        val falsePositive = list(3, "status" to FALSE_POSITIVE, "limit" to 1).total
        changeRow(4, seeds.first(), RESOLVED)
        changeRow(5, seeds[1], FALSE_POSITIVE)
        val beforeLast = events.falsePositiveRate(false)
        val percent = 100.0 * (falsePositive + 2) / (resolved + falsePositive + 3)
        val text = String.format(Locale.ROOT, "%.1f%%", percent)
        val changeStarted = System.nanoTime()
        changeRow(5, seeds[2], FALSE_POSITIVE)
        val updatedInTime = events.waitUntil(5_000) { events.falsePositiveRate(false) == text } &&
            System.nanoTime() - changeStarted <= 5_000_000_000L
        val resolvedAfter = list(6, "status" to RESOLVED, "limit" to 1).total
        val falseAfter = list(6, "status" to FALSE_POSITIVE, "limit" to 1).total
        assertEquals(resolved + 1 to falsePositive + 2, resolvedAfter to falseAfter, "Bước 6: delta theo trạng thái")
        assertTrue(updatedInTime && text != beforeLast, "Bước 7: tỷ lệ thay đổi đúng trong 5 giây từ lần bấm X cuối")
        assertEquals(text.removeSuffix("%").toDouble(), EventResponseSpec.falsePositiveRate(summaryResponse(8)), "Bước 8: tỷ lệ trong API khớp box")
    }

    @Test
    @Tag("TCEVT_005")
    @Tag("HappyCase")
    @DisplayName("TCEVT_005 Xác minh dropdown Severity (All Severity + 4 mức) và Status (All Status + 3 trạng thái) lọc đúng ở server.")
    fun TCEVT_005() {
        val camera = camera(1)
        val seeds = SEVERITIES.map { publish(1, "loc muc ${it.lowercase()}", camera, it) }
        openList(2)
        expectRows(2, *seeds.dropLast(1).toTypedArray())
        assertFalse(events.hasDetection(seeds.last().marker), "Bước 2: Low không hiện")
        changeRow(2, seeds[1], FALSE_POSITIVE)
        assertEquals(listOf(ALL_SEVERITY) + SEVERITIES, events.filterOptions(ALL_SEVERITY), "Bước 3: lựa chọn mức")
        serverList(4, "severity" to CRITICAL, "offset" to "0") { events.selectFilter(ALL_SEVERITY, CRITICAL) }
        confirmMatches(4, seeds, seeds.take(1))
        assertTrue(events.rowSeverities().all { it == CRITICAL } && count(4).from == 1, "Bước 4: mức Critical ở trang 1")
        val critical = list(5, "severity" to CRITICAL, "limit" to 50)
        assertTrue(critical.items.isNotEmpty() && critical.items.all { EventResponseSpec.severity(it) == CRITICAL }, "Bước 5: API chỉ trả Critical")
        compareTable(5, critical)
        serverList(6, "offset" to "0") { events.selectFilter(ALL_SEVERITY, ALL_SEVERITY) }
        assertEquals(listOf(ALL_STATUS, NEW, RESOLVED, FALSE_POSITIVE), events.filterOptions(ALL_STATUS), "Bước 6: lựa chọn trạng thái")
        serverList(7, "status" to FALSE_POSITIVE) { events.selectFilter(ALL_STATUS, FALSE_POSITIVE) }
        confirmMatches(7, seeds, listOf(seeds[1]))
        assertTrue(events.rows().all { it.values[8] == FALSE_POSITIVE }, "Bước 7: bảng chỉ có False Positive")
        val falsePositive = list(8, "status" to FALSE_POSITIVE, "limit" to 50)
        assertTrue(falsePositive.items.isNotEmpty() && falsePositive.items.all { EventResponseSpec.status(it) == FALSE_POSITIVE }, "Bước 8: API chỉ trả False Positive")
        compareTable(8, falsePositive)
        serverList(9, "status" to NEW) { events.selectFilter(ALL_STATUS, NEW) }
        confirmMatches(9, seeds, listOf(seeds.first(), seeds[2]))
        assertTrue(events.rows().all { it.values[8] == NEW && it.values[2] in SEVERITIES.dropLast(1) },
            "Bước 9: bảng chỉ có New và không có dòng Low")
    }

    @Test
    @Tag("TCEVT_006")
    @Tag("HappyCase")
    @DisplayName("TCEVT_006 Xác minh nút lọc mở và thu gọn hàng 4 dropdown thêm; Event Type có All + 6 loại; Zone, Camera đủ theo Camera Management.")
    fun TCEVT_006() {
        openList(1)
        assertTrue(events.waitForRows(), "Bước 1: bảng tải xong")
        assertFalse(events.hasSelectedFilter(ALL_TYPES), "Bước 1: hàng nâng cao đang ẩn")
        val normal = events.filterButtonColors(FILTER)
        events.toggleFilters(FILTER)
        assertTrue(events.filterLabels().containsAll(FILTER_LABELS_EN) &&
            listOf(ALL_TYPES, ALL_ZONES, ALL_CAMERAS, ALL_TIME).all(events::hasSelectedFilter), "Bước 2: nhãn và giá trị mặc định")
        assertEquals(4, events.advancedFilterCount(), "Bước 2: đúng bốn dropdown nâng cao")
        val advanced = events.advancedFilterBoxes(listOf(ALL_TYPES, ALL_ZONES, ALL_CAMERAS, ALL_TIME))
        assertTrue(advanced.zipWithNext().all { (a, b) -> leftOf(a, b) } &&
            below(advanced.first(), events.primaryFilterBoxes(FILTER, RESET).first()),
            "Bước 2: bốn dropdown nâng cao ở hàng thứ hai")
        val open = events.filterButtonColors(FILTER)
        assertColor(PALE_BLUE, open.background, "Bước 3: nền nút Lọc")
        assertColor("#1447E6", open.text, "Bước 3: chữ nút Lọc")
        assertEquals(EVENT_TYPES, events.filterOptions(ALL_TYPES), "Bước 4: danh mục Event Type theo sheet")
        val response = CameraApiClient(tokenOf()).use { it.list() }
        assertEquals(200, response.status, "Bước 5: GET /api/cameras")
        val cameras = CameraListSpec.cameras(response).filter { it.identity != null }
        assertTrue(cameras.isNotEmpty(), "Bước 5: có danh sách camera")
        val zones = events.filterOptions(ALL_ZONES)
        val cameraOptions = events.filterOptions(ALL_CAMERAS)
        assertEquals(ALL_ZONES, zones.firstOrNull(), "Bước 6: mục Tất cả")
        assertEquals((cameras.mapNotNull { it.zone }.distinct()).sorted(), zones.drop(1).sorted(), "Bước 6: đúng các khu vực, không trùng")
        assertEquals(ALL_CAMERAS, cameraOptions.firstOrNull(), "Bước 7: mục Tất cả")
        assertEquals(cameras.mapNotNull { it.identity }.distinct().sorted(), cameraOptions.drop(1).sorted(),
            "Bước 7: đúng các mã camera, không trùng")
        events.toggleFilters(FILTER)
        assertFalse(events.hasSelectedFilter(ALL_TIME), "Bước 8: khung nâng cao thu gọn")
        events.movePointerOffFilters()
        assertTrue(events.waitUntil(2_000) { events.filterButtonColors(FILTER) == normal }, "Bước 8: màu mặc định")
    }

    @Test
    @Tag("TCEVT_007")
    @Tag("HappyCase")
    @DisplayName("TCEVT_007 Xác minh lọc Event Type, Zone, Camera kết hợp với Severity, Status cho đúng dòng.")
    fun TCEVT_007() {
        val a = camera(1)
        val b = camera(1, secondary = true)
        needs(1, a.zone != b.zone && a.id != b.id, "Cần 2 camera ở 2 khu vực")
        val seeds = listOf(
            publish(1, "ket hop 1", a), publish(1, "ket hop 2", a, type = DISINFECTION),
            publish(1, "ket hop 3", b, CRITICAL), publish(1, "ket hop 4", b),
        )
        openList(2)
        expectRows(2, *seeds.toTypedArray())
        events.toggleFilters(FILTER)
        assertTrue(events.hasSelectedFilter(ALL_TYPES), "Bước 2: hàng nâng cao mở")
        serverList(3, "eventType" to PPE) { events.selectFilter(ALL_TYPES, PPE) }
        confirmMatches(3, seeds, seeds - seeds[1])
        assertTrue(events.rows().all { it.values[3] == PPE }, "Bước 3: chỉ hiện PPE")
        serverList(4, "eventType" to PPE, "severity" to MEDIUM) { events.selectFilter(ALL_SEVERITY, MEDIUM) }
        confirmMatches(4, seeds, listOf(seeds[0], seeds[3]))
        assertTrue(events.rows().all { it.values[2] == MEDIUM && it.values[3] == PPE }, "Bước 4: PPE và Medium")
        val zone = b.zone
        serverList(5, "zone" to zone) { events.selectFilter(ALL_ZONES, zone) }
        confirmMatches(5, seeds, listOf(seeds[3]))
        assertTrue(events.rows().all { it.values[4] == zone }, "Bước 5: đúng khu vực đã chọn")
        serverList(6) { events.selectFilter(ALL_ZONES, ALL_ZONES) }
        serverList(6, "camera" to a.id) { events.selectFilter(ALL_CAMERAS, a.id) }
        confirmMatches(6, seeds, seeds.take(1))
        assertTrue(events.rows().all { it.values[5] == a.id && it.values[3] == PPE && it.values[2] == MEDIUM }, "Bước 6: đúng camera, loại và mức")
        val api = list(7, "eventType" to PPE, "severity" to MEDIUM, "limit" to 50)
        assertEquals(setOf(seeds[0].marker, seeds[3].marker), api.items.mapNotNull(EventResponseSpec::title)
            .intersect(seeds.map { it.marker }.toSet()), "Bước 7: đúng fixture trong API")
        assertTrue(api.items.all { EventResponseSpec.type(it) == PPE && EventResponseSpec.severity(it) == MEDIUM }, "Bước 7: đúng loại và mức trong API")
    }

    @Test
    @Tag("TCEVT_008")
    @Tag("EdgeCase")
    @DisplayName("TCEVT_008 Xác minh Time Range mặc định \"All time\"; \"Last hour\", \"Last 24 hours\", \"Last 7 days\", 30 ngày tính theo giờ Việt Nam ở 2 phía biên.")
    fun TCEVT_008() {
        val camera = camera(1)
        val now = Instant.now().truncatedTo(ChronoUnit.SECONDS)
        val seeds = listOf("50p" to 50L, "70p" to 70L, "23g50" to 1430L, "24g10" to 1450L,
            "6n23g" to 10020L, "29n23g" to 43140L, "31n" to 44640L).map { (label, minutes) ->
            publish(1, "gio $label", camera, time = now.minus(minutes, ChronoUnit.MINUTES))
        }
        openList(2)
        assertEquals(420, events.browserUtcOffsetMinutes(), "Bước 2: trình duyệt dùng giờ Việt Nam")
        events.toggleFilters(FILTER)
        assertTrue(events.hasSelectedFilter(ALL_TIME), "Bước 2: mặc định All time")
        verifyTimeRange(2, seeds, seeds)
        listOf(LAST_HOUR to 1, "Last 24 hours" to 3, LAST_WEEK to 5,
            "Last 30 Days" to 6, ALL_TIME to 7).forEachIndexed { index, (range, count) ->
            val step = index + 3
            serverList(step) { events.selectFilter(ALL_TIME, range) }
            verifyTimeRange(step, seeds, seeds.take(count))
        }
    }

    @Test
    @Tag("TCEVT_009")
    @Tag("HappyCase")
    @DisplayName("TCEVT_009 Xác minh nút đặt lại đưa 6 bộ lọc về mục Tất cả, Time Range về \"All time\" và bảng về trang 1.")
    fun TCEVT_009() {
        val camera = camera(3)
        openList(1)
        countWithFixture(1, 51)
        serverList(1, "offset" to "50") { events.clickPage("2") }
        assertActivePage(1, 2)
        serverList(2, "severity" to MEDIUM, "offset" to "0") { events.selectFilter(ALL_SEVERITY, MEDIUM) }
        serverList(2, "status" to NEW, "offset" to "0") { events.selectFilter(ALL_STATUS, NEW) }
        events.toggleFilters(FILTER)
        serverList(3, "eventType" to PPE) { events.selectFilter(ALL_TYPES, PPE) }
        val zone = camera.zone
        serverList(3, "zone" to zone) { events.selectFilter(ALL_ZONES, zone) }
        serverList(3, "camera" to camera.id) { events.selectFilter(ALL_CAMERAS, camera.id) }
        serverList(3) { events.selectFilter(ALL_TIME, LAST_WEEK) }
        assertTrue(listOf(MEDIUM, NEW, PPE, zone, camera.id, LAST_WEEK).all(events::hasSelectedEquivalentFilter),
            "Bước 3: đủ sáu bộ lọc")
        serverList(4, "offset" to "0", absent = ACTIVE_FILTER_QUERY) { events.resetFilters(RESET) }
        assertTrue(listOf(ALL_SEVERITY, ALL_STATUS, ALL_TYPES, ALL_ZONES, ALL_CAMERAS, ALL_TIME, MOST_RECENT)
            .all(events::hasSelectedEquivalentFilter), "Bước 5: tất cả điều kiện mặc định")
        assertActivePage(5, 1)
        val api = firstPage(6)
        assertEquals(50, api.items.size, "Bước 6: 50 phần tử trang 1")
        compareTable(6, api)
    }

    @Test
    @Tag("TCEVT_010")
    @Tag("EdgeCase")
    @DisplayName("TCEVT_010 Xác minh đổi bộ lọc khi đang ở trang 2 thì bảng về trang 1; trang 1 và trang 2 không lặp, không sót dòng.")
    fun TCEVT_010() {
        openList(1)
        val total = countWithFixture(1, 120).total
        val first = events.rows().map { it.id }
        assertEquals(50, first.size, "Bước 1: số dòng trang 1")
        assertEquals(EventsPage.Count(1, 50, total), count(1), "Bước 1: dòng đếm")
        serverList(2, "offset" to "50") { events.clickPage("2") }
        val second = events.rows().map { it.id }
        assertEquals(50, second.size, "Bước 2: số dòng trang 2")
        assertTrue(first.intersect(second.toSet()).isEmpty(), "Bước 2: hai trang không trùng mã")
        assertEquals(EventsPage.Count(51, 100, total), count(2), "Bước 2: dòng đếm")
        val a = firstPage(3).items.map(EventResponseSpec::id)
        val b = list(3, "limit" to 50, "offset" to 50).items.map(EventResponseSpec::id)
        assertEquals(first to second, a to b, "Bước 3: API khớp thứ tự cả hai trang")
        assertTrue(a.intersect(b.toSet()).isEmpty(), "Bước 3: API không trùng mã")
        serverList(4, "severity" to MEDIUM, "offset" to "0") { events.selectFilter(ALL_SEVERITY, MEDIUM) }
        assertEquals(1, count(4).from, "Bước 4: về trang 1")
        assertTrue(events.rowSeverities().isNotEmpty() && events.rowSeverities().all { it == MEDIUM }, "Bước 4: chỉ còn Medium")
        serverList(5, "offset" to "0") { events.selectFilter(ALL_SEVERITY, ALL_SEVERITY) }
        serverList(5, "offset" to "50") { events.clickPage("2") }
        val sorted = serverList(5, "sort" to "severity", "offset" to "0", absent = ACTIVE_FILTER_QUERY) {
            events.selectFilter(MOST_RECENT, SORT_SEVERITY)
        }
        assertSeverityOrder(5, events.rowSeverities())
        val after = count(6)
        assertEquals(1 to sorted.total, after.from to after.total, "Bước 6: về trang 1, tổng UI khớp API")
        if (sorted.total != total && firstPage(6).total == sorted.total) {
            blocked(6, "Tổng không lọc đã đổi trong lượt chạy ($total → ${sorted.total}); cần dữ liệu ổn định")
        }
        assertEquals(total, after.total, "Bước 6: tổng không lọc ở đầu và cuối ca bằng nhau")
    }

    @Test
    @Tag("TCEVT_011")
    @Tag("HappyCase")
    @DisplayName("TCEVT_011 Xác minh dòng đếm theo kết quả lọc và 5 lựa chọn sắp xếp chạy ở server trên toàn kết quả.")
    fun TCEVT_011() {
        val a = camera(1)
        val b = camera(1, secondary = true)
        needs(1, a.zone != b.zone && a.id != b.id, "Cần 2 camera ở 2 khu vực")
        val now = Instant.now().truncatedTo(ChronoUnit.SECONDS)
        val seeds = listOf(
            publish(1, "sap xep 1", a, MEDIUM, time = now.minusSeconds(2)),
            publish(1, "sap xep 2", b, CRITICAL, DISINFECTION, now.minusSeconds(1)),
            publish(1, "sap xep 3", a, HIGH, FACE_RECOGNITION, now),
        )
        openList(2)
        expectRows(3, *seeds.toTypedArray())
        assertEquals(SORTS, events.filterOptions(MOST_RECENT), "Bước 2: năm lựa chọn sắp xếp")
        assertTrue(events.hasSelectedFilter(MOST_RECENT), "Bước 2: mặc định Most recent")
        seeds.reversed().forEachIndexed { i, seed ->
            assertTrue(events.rowHasDetection(i, seed.marker), "Bước 3: ba bản ghi mới theo đúng thứ tự")
        }
        val recent = list(3, "limit" to 50, "offset" to 0, "sort" to "recent")
        compareTable(3, recent)
        val times = allServerItems(3, "sort" to "recent").map {
            requiredValue(EventResponseSpec.time(it), "Bước 3: thời điểm phát hiện để kiểm Most recent")
        }
        assertEquals(times.sortedDescending(), times, "Bước 3: toàn bộ kết quả mới nhất đứng trước")
        serverList(4, "sort" to "severity", "offset" to "0") { events.selectFilter(MOST_RECENT, SORT_SEVERITY) }
        assertSeverityOrder(4, events.rowSeverities())
        assertSeverityOrder(4, allServerItems(4, "sort" to "severity").map { requiredValue(EventResponseSpec.severity(it), "Bước 4: item có severity") })
        val api = list(5, "limit" to 50, "sort" to "severity")
        compareTable(5, api)
        listOf(Triple(SORT_ZONE, "zone", 4), Triple(SORT_TYPE, "eventType", 3), Triple(SORT_CAMERA, "camera", 5))
            .forEachIndexed { i, (label, value, column) ->
                val step = i + 6
                serverList(step, "sort" to value) { events.selectFilter(MOST_RECENT, label) }
                val values = events.rows().map { it.values[column] }
                assertEquals(values.sortedWith(String.CASE_INSENSITIVE_ORDER), values, "Bước $step: thứ tự A–Z")
                val field = when (value) {
                    "zone" -> EventResponseSpec::zone
                    "eventType" -> EventResponseSpec::type
                    else -> EventResponseSpec::camera
                }
                val all = allServerItems(step, "sort" to value).map { requiredValue(field(it), "Bước $step: item có $value") }
                assertTrue(all.isNotEmpty(), "Bước $step: API có dữ liệu sắp xếp")
                assertEquals(all.sortedWith(String.CASE_INSENSITIVE_ORDER), all, "Bước $step: thứ tự A–Z trên toàn kết quả API")
            }
        val critical = serverList(9, "severity" to CRITICAL, "offset" to "0") { events.selectFilter(ALL_SEVERITY, CRITICAL) }
        assertTrue(critical.items.isNotEmpty() && critical.items.all { EventResponseSpec.severity(it) == CRITICAL },
            "Bước 9: API chỉ trả event Critical")
        val allCritical = allServerItems(9, "severity" to CRITICAL, "sort" to "camera")
        assertTrue(allCritical.all { EventResponseSpec.severity(it) == CRITICAL }, "Bước 9: toàn kết quả chỉ có Critical")
        assertEquals(EventsPage.Count(1, minOf(50, allCritical.size), allCritical.size), count(9), "Bước 9: đếm theo lọc")
    }

    @Test
    @Tag("TCEVT_012")
    @Tag("HappyCase")
    @DisplayName("TCEVT_012 Xác minh ô dữ liệu trên bảng: mã sự kiện, mức, loại, camera, phát hiện, thời gian 2 dòng, ghi chú tối đa 2 dòng hoặc \"—\".")
    fun TCEVT_012() {
        val camera = camera(1)
        val first = publish(1, "o du lieu 1", camera, HIGH, note = LONG_NOTE)
        val second = publish(1, "o du lieu 2", camera)
        openList(2)
        expectRows(2, first, second)
        val code = events.eventCode(first.marker)
        assertTrue(EVENT_CODE.matches(code), "Bước 2: mã EVT có 12 ký tự")
        assertEquals(EventsPage.RowFields(HIGH, PPE, camera.zone, NEW), events.fields(first.marker),
            "Bước 2: mức, loại, khu vực và trạng thái")
        assertTrue("mono" in events.codeFont(first.marker).lowercase(), "Bước 3: mã dùng font đơn cách")
        assertColor(BLUE, events.codeColor(first.marker), "Bước 3: màu mã")
        assertTrue(events.cameraHasIcon(first.marker) && events.rows().single { it.code == code }.values[5] == camera.id &&
            events.hasDetection(first.marker), "Bước 4: icon camera, mã camera và mô tả")
        assertEquals(TimeText.vietnamLines(first.time), events.timeLines(first.marker), "Bước 4: ngày và giờ Việt Nam đúng hai dòng")
        assertTrue(events.timeUsesSecondaryStyle(first.marker), "Bước 4: giờ ở dòng dưới có kiểu chữ phụ")
        assertEquals(LONG_NOTE.lines().take(2), events.noteLines(first.marker), "Bước 5: hiển thị tối đa hai dòng ghi chú")
        assertEquals(listOf("—"), events.noteLines(second.marker), "Bước 5: ghi chú trống")
        val data = byId(6, seededId(first, 6))
        assertEquals(code, EventResponseSpec.code(data), "Bước 6: mã")
        assertEquals(HIGH, EventResponseSpec.severity(data), "Bước 6: mức")
        assertEquals(PPE, EventResponseSpec.type(data), "Bước 6: loại")
        assertEquals(camera.id, EventResponseSpec.camera(data), "Bước 6: camera")
        assertEquals(first.time, EventResponseSpec.time(data), "Bước 6: thời gian")
        assertEquals(LONG_NOTE, EventResponseSpec.note(data), "Bước 6: toàn bộ nội dung ghi chú")
    }

    private fun visibleRequestsDuringLanguageCheck(): Map<String, Int> {
        val idle = observeCurrentTab()
        events.waitUntil(1_000) { false }
        return apiRequestCounts(idle)
    }

    private fun apiRequestCounts(observations: TabObservations): Map<String, Int> =
        observations.network.startedRequests().filter { it.path.startsWith("/api/") }
            .groupingBy { "${it.method} ${it.path}" }.eachCount()

    private fun allServerItems(step: Int, vararg filter: Pair<String, Any>): List<JsonObject> {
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

    private fun verifyTimeRange(step: Int, seeds: List<Seed>, expected: List<Seed>) {
        val detections = seeds.map { it.marker }.toSet()
        val actual = events.findTimes(detections)
        assertEquals(expected.map { it.marker }.toSet(), actual.keys, "Bước $step: đúng fixture hai phía biên")
    }

    private fun assertSeverityOrder(step: Int, severities: List<String>) {
        assertTrue(severities.isNotEmpty() && severities.all { it in SEVERITIES.dropLast(1) }, "Bước $step: các mức có trong danh mục")
        val ranks = severities.map(SEVERITIES::indexOf)
        assertEquals(ranks.sorted(), ranks, "Bước $step: thứ tự Critical, High, Medium")
    }

    companion object {
        private val COUNT_UNIT_EN = Regex("""\d[\d,. ]*\s+[A-Za-z]+(?:\s+[A-Za-z]+)*$""")
        private const val LAST_WEEK = "Last 7 days"
        private val TIME_KEYS = setOf("timeRange", "from", "startTime")
        private const val SUBTITLE_EN = "Review, assign, and manage AI-detected incidents"
        private const val SUBTITLE_VI = "Xem xét, phân công và quản lý các sự cố AI trên tất cả các trang trại"
        private const val ALL_SEVERITY_VI = "Tất cả mức độ"
        private const val ALL_STATUS_VI = "Tất cả trạng thái"
        private const val FILTER_VI = "Lọc"
        private const val RESET_VI = "Đặt lại"
        private const val LONG_NOTE = "Dong 1\nDong 2\nDong 3\nDong 4"
        private val EVENT_CODE = Regex("^EVT-[A-Za-z0-9]{12}$")
        private val BOXES_VI = listOf("Sự kiện mới", "Nghiêm trọng", "Trung bình", "Tỷ lệ báo động giả")
        private val FILTER_LABELS_EN = listOf("Event Type", "Zone", "Camera", "Time Range")
        private val FILTER_LABELS_VI = listOf("Loại sự kiện", "Khu vực", "Camera", "Khoảng thời gian")
        private val TIMES_VI = listOf("Tất cả thời gian", "1 giờ qua", "24 giờ qua", "7 ngày qua", "30 ngày qua")
        private val SORTS = listOf(MOST_RECENT, SORT_SEVERITY, SORT_ZONE, SORT_TYPE, SORT_CAMERA)
        private val SORTS_VI = listOf("Gần nhất", "Mức độ (cao → thấp)", "Khu vực (A–Z)", "Loại sự kiện (A–Z)", "Camera (A–Z)")
        private val COLUMNS_EN = listOf("", "EVENT ID", "SEVERITY", "EVENT TYPE", "ZONE", "CAMERA", "DETECTED", "TIME", "STATUS", "NOTE", "ACTIONS")
        private val COLUMNS_VI = listOf("", "MÃ SỰ KIỆN", "MỨC ĐỘ", "LOẠI SỰ KIỆN", "KHU VỰC", "CAMERA", "PHÁT HIỆN", "THỜI GIAN", "TRẠNG THÁI", "GHI CHÚ", "THAO TÁC")
        private val FILTER_ICONS = setOf("lucide-filter", "lucide-funnel", "icon-filter", "icon-funnel")
        private val RESET_ICONS = setOf("lucide-x", "lucide-circle-x", "lucide-x-circle", "icon-x")
        private val ACTIVE_FILTER_QUERY = setOf("severity", "status", "eventType", "zone", "camera", "cameraId",
            "timeRange", "from", "to", "startTime", "endTime")
        private val EVENT_TYPES = listOf(ALL_TYPES, FACE_RECOGNITION, PPE, "LPR", DISINFECTION, PIG_COUNTING, "Camera Offline")
    }
}
