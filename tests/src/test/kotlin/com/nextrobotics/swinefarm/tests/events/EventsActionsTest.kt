package com.nextrobotics.swinefarm.tests.events

import com.nextrobotics.swinefarm.api.client.EventApiClient
import com.nextrobotics.swinefarm.api.spec.EventResponseSpec
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.pages.events.EventsPage
import com.nextrobotics.swinefarm.tests.support.EventFixtures.CameraFixture
import com.nextrobotics.swinefarm.tests.support.EventFixtures.Seed
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

class EventsActionsTest : EventsTestSupport() {

    @Test
    @Tag("TCEVT_013")
    @Tag("HappyCase")
    @DisplayName("TCEVT_013 Xác minh icon tick và X ở bảng đổi Status tức thì, không có hộp xác nhận; cột Status, box, dòng đếm cập nhật không cần F5.")
    fun TCEVT_013() {
        isolatedFeed(1)
        val camera = camera(1)
        val a = publish(1, "doi trang thai 1", camera)
        val b = publish(1, "doi trang thai 2", camera)
        openList(2)
        expectRows(2, a, b)
        val n = metricNumbers(2).first()
        val total = count(2).total
        assertTrue(listOf(a, b).all { events.status(it.marker) == NEW }, "Bước 2: hai fixture ở trạng thái New")
        assertEquals(listOf("View Evidence", RESOLVED, MARK_FALSE_POSITIVE), events.rowActionNames(a.marker), "Bước 3: chỉ có mắt, tick, X")
        val icons = events.actionIconClasses(a.marker)
        assertTrue(icons.size == ROW_ICONS.size && ROW_ICONS.zip(icons).all { (names, classes) -> classes.split(' ').any(names::contains) },
            "Bước 3: 3 icon mắt, tick, X tròn, đang là $icons")
        assertEquals(RESOLVED, events.rowTooltip(a.marker, RESOLVED), "Bước 4: tooltip trên tick")
        val unhandled = requiredValue(EventResponseSpec.newEvents(summaryResponse(5)), "Bước 5: newEvents trước khi đổi Status")
        val resolveStarted = System.nanoTime()
        changeRow(5, a, RESOLVED)
        assertHolds(5, "box 1", n, resolveStarted) { boxNumbers()?.first() }
        val closed = closedToday(6)
        val expected = closed.plus(resolved = 0, falsePositive = 1)
        val falseStarted = System.nanoTime()
        changeRow(6, b, FALSE_POSITIVE)
        val updated = observeWithin(events, falseStarted, BOX_LIMIT) { events.falsePositiveRate(false) == expected.rate }
        requireSameDay(6)
        assertTrue(updated, "Bước 6: box là ${expected.rate} trong 5 giây, đang là ${events.falsePositiveRate(false)}")
        rateMoves(6, closed, expected)
        assertHolds(6, "box 1", n, falseStarted) { boxNumbers()?.first() }
        assertEquals(total, count(6).total, "Bước 6: tổng danh sách không đổi")
        assertEventStatus(7, a, RESOLVED)
        assertEventStatus(7, b, FALSE_POSITIVE)
        assertEquals(unhandled - 2, EventResponseSpec.newEvents(summaryResponse(8)), "Bước 8: newEvents giảm 2 so với trước bước 5")
        finishWithBlockers()
    }

    @Test
    @Tag("TCEVT_014")
    @Tag("EdgeCase")
    @DisplayName("TCEVT_014 Xác minh nút theo trạng thái: dòng Resolved thì tick mờ, dòng False Positive thì X mờ; bấm nút còn lại đổi qua lại; không có thao tác trả event về New.")
    fun TCEVT_014() {
        val seed = publish(1, "nut theo trang thai", camera(1), type = DISINFECTION)
        openList(2)
        expectRows(2, seed)
        changeRow(2, seed, RESOLVED)
        val network = observeCurrentTab()
        assertDisabledRow(3, seed, RESOLVED, events.resolvedButtonState(seed.marker))
        events.waitUntil(800) { network.network.startedRequests().any { it.method == "PATCH" } }
        assertTrue(network.network.startedRequests().none { it.method == "PATCH" }, "Bước 3: không gửi PATCH")
        changeRow(4, seed, FALSE_POSITIVE)
        assertFalse(events.resolvedButtonState(seed.marker).disabled, "Bước 4: tick dùng được")
        assertDisabledRow(5, seed, MARK_FALSE_POSITIVE, events.falsePositiveButtonState(seed.marker), FALSE_POSITIVE)
        changeRow(6, seed, RESOLVED)
        assertTrue(events.rowActionNames(seed.marker).none { it.contains("Reset", ignoreCase = true) } &&
            !events.rowContextHasReset(seed.marker), "Bước 7: không có điều khiển trả về New")
        assertEventStatus(8, seed, RESOLVED)
    }

    @Test
    @Tag("TCEVT_015")
    @Tag("HappyCase")
    @DisplayName("TCEVT_015 Xác minh chọn dòng: ô từng dòng, ô tiêu đề chọn mọi dòng của trang, màu dòng chọn, dòng đếm \"đã chọn\"; icon mắt vẫn bấm được, mở chi tiết thì bỏ chọn.")
    fun TCEVT_015() {
        val camera = camera(2)
        isolatedFeed(2)
        val seeds = (1..50).map { publish(2, "lua chon $it", camera) }
        val markers = seeds.map { it.marker }.toSet()
        openList(1)
        countWithFixture(1, 51)
        assertEquals(50, events.rows().size, "Bước 1: 50 dòng")
        assertTrue(events.noSelection(), "Bước 1: chưa chọn dòng")
        needs(2, events.waitUntil(10_000) { events.confirmOnlyFixturePage(markers) }, "Cần cả 50 dòng trang đầu thuộc fixture của lượt chạy")
        val first = events.rows().take(3)
        selectOwned(2, first.take(2).map { row -> seeds.single { it.marker == row.values[6] } })
        assertEquals(2, events.selectedCount(), "Bước 2: hai dòng được chọn")
        assertBulkEnabled(2)
        val (rowColor, checkboxColor) = events.rowSelectionColors(first[0].values[6])
        assertColor(PALE_BLUE, rowColor, "Bước 3: nền hàng đã chọn")
        assertEquals(0.5, rowColor.a / 255.0, 0.02, "Bước 3: alpha nền hàng")
        assertColor("#2563EB", checkboxColor, "Bước 3: màu checkbox")
        val (count, color) = requiredValue(events.selectionCounter(), "Bước 4: dòng đếm có số đã chọn")
        assertEquals(2, count, "Bước 4: số đã chọn")
        assertColor(BLUE, color, "Bước 4: màu số đếm đã chọn")
        needs(5, events.confirmOnlyFixturePage(markers), "Trang đầu thay đổi, cần cả 50 dòng thuộc lượt chạy")
        events.selectPageRows()
        assertEquals(50, events.selectedCount(), "Bước 5: ô tiêu đề chọn 50 dòng")
        assertEquals(50, events.selectionCounter()?.first, "Bước 5: hiện 50 đã chọn")
        serverList(6, "offset" to "50") { events.clickPage("2") }
        assertTrue(events.noSelection(), "Bước 6: trang 2 chưa chọn")
        serverList(7, "offset" to "0") { events.clickPage("1") }
        assertEquals(first.map { it.id }, events.rows().take(3).map { it.id }, "Bước 7: về đúng đầu trang 1")
        selectOwned(7, first.take(2).map { row -> seeds.single { it.marker == row.values[6] } })
        events.viewAt(2)
        assertEquals(first[2].id, detail.waitForDetail(10_000), "Bước 7: mở đúng dòng thứ ba")
        events.browserBack()
        assertTrue(events.waitForPath(EventsPage.PATH, 10_000) && events.waitForRows() && events.noSelection(),
            "Bước 8: quay lại và bỏ chọn")
    }

    @Test
    @Tag("TCEVT_016")
    @Tag("HappyCase")
    @DisplayName("TCEVT_016 Xác minh thanh thao tác hàng loạt: chưa chọn thì 2 nút mờ; \"Resolve Selected\", \"Mark as False Positive\" đổi Status mọi dòng đã chọn, box cập nhật.")
    fun TCEVT_016() {
        isolatedFeed(1)
        val camera = camera(1)
        val seeds = (1..4).map { publish(1, "hang loat $it", camera) }
        openList(2)
        expectRows(2, *seeds.toTypedArray())
        val rate = events.falsePositiveRate(false)
        val before = closedToday(2)
        val expected = before.plus(resolved = 2, falsePositive = 2)
        val network = observeCurrentTab()
        assertTrue(events.bulkActionsStayDisabled(), "Bước 2: hai nút mờ và không có tác dụng")
        assertTrue(network.network.startedRequests().none { it.method == "PATCH" }, "Bước 2: không gửi thao tác đổi trạng thái")
        selectOwned(3, seeds.take(2))
        assertBulkEnabled(3)
        events.bulkChange(RESOLVE_SELECTED)
        assertTrue(seeds.take(2).all { events.waitForStatus(it.marker, RESOLVED) } && events.noSelection() && !events.dialogVisible(),
            "Bước 4: hai fixture đã xử lý, bỏ chọn, không hộp thoại")
        selectOwned(5, seeds.drop(2))
        assertBulkEnabled(5)
        val originalDocument = events.documentIdentity()
        val changeStarted = System.nanoTime()
        events.bulkChange(MARK_FALSE_POSITIVE)
        assertTrue(seeds.drop(2).all { events.waitForStatus(it.marker, FALSE_POSITIVE) }, "Bước 6: hai fixture thành False Positive")
        val updated = observeWithin(events, changeStarted, BOX_LIMIT) { events.falsePositiveRate(false) == expected.rate }
        assertEquals(expected, closedToday(7), "Bước 7: số Resolved, False Positive hôm nay")
        assertTrue(updated, "Bước 7: box là ${expected.rate} trong 5 giây, đang là ${events.falsePositiveRate(false)}")
        if (rateMoves(7, before, expected)) assertNotEquals(rate, expected.rate, "Bước 7: box đổi khác lúc đầu")
        assertEquals(originalDocument, events.documentIdentity(), "Bước 7: box cập nhật không tải lại trang")
        val api = firstPage(8)
        seeds.forEachIndexed { i, seed ->
            val entry = api.items.singleOrNull { EventResponseSpec.title(it) == seed.marker }
            assertEquals(if (i < 2) RESOLVED else FALSE_POSITIVE, EventResponseSpec.status(entry), "Bước 8: trạng thái qua API")
        }
        finishWithBlockers()
    }

    @Test
    @Tag("TCEVT_017")
    @Tag("HappyCase")
    @DisplayName("TCEVT_017 Xác minh phân trang: 50 dòng mỗi trang, tối đa 5 số trang, trang hiện tại nền #155DFC, «‹ mờ ở trang đầu, ›» mờ ở trang cuối.")
    fun TCEVT_017() {
        openList(1)
        val total = countWithFixture(1, 301).total
        assertEquals(50, events.rows().size, "Bước 1: 50 dòng")
        assertEquals(EventsPage.Count(1, 50, total), count(1), "Bước 1: dòng đếm")
        assertEquals(listOf("1", "2", "3", "4", "5"), events.pageNumbers(), "Bước 2: đúng 5 số trang")
        assertActivePage(2, 1)
        assertDisabledPaging(2, "First page", "Previous")
        assertTrue(events.hasButton("Next") && events.hasButton("Last page"), "Bước 2: có nút tiến và cuối")
        serverList(3, "offset" to "50") { events.clickPage("Next") }
        assertEquals(EventsPage.Count(51, 100, total), count(3), "Bước 3: dòng đếm trang 2")
        val last = (total + 49) / 50
        val offset = (last - 1) * 50
        serverList(4, "offset" to offset.toString()) { events.clickPage("Last page") }
        assertActivePage(4, last)
        assertDisabledPaging(4, "Next", "Last page")
        val size = total - offset
        assertEquals(size, events.rows().size, "Bước 5: số dòng trang cuối")
        assertEquals(EventsPage.Count(offset + 1, total, total), count(5), "Bước 5: dòng đếm trang cuối")
        serverList(6, "offset" to "0") { events.clickPage("First page") }
        assertActivePage(6, 1)
        assertDisabledPaging(6, "First page", "Previous")
        val api = list(7, "limit" to 50, "offset" to offset)
        assertEquals(size to total, api.items.size to api.total, "Bước 7: API trang cuối")
    }

    @Test
    @Tag("TCEVT_018")
    @Tag("NegativeCase")
    @DisplayName("TCEVT_018 Xác minh API danh sách event trả 422 với tham số sai và POST /api/events trả 405.")
    fun TCEVT_018() {
        checkRole(1, Role.SYSTEM_ADMIN)
        EventApiClient(tokenOf()).use { api ->
            val zero = api.list(0)
            assertAll(
                { assertEquals(422, zero.status, "Bước 1: limit=0") },
                { assertTrue(EventResponseSpec.noStackTrace(zero), "Bước 1: không có stack trace") },
                { assertEquals(422, api.list(501).status, "Bước 2: limit=501") },
                { assertEquals(422, api.list(mapOf("severity" to "Extreme")).status, "Bước 3: mức Extreme không hợp lệ") },
                {
                    val valid = readList(4, api.list(500))
                    assertEquals(500, valid.limit, "Bước 4: limit bằng 500")
                    assertTrue(valid.items.size <= 500, "Bước 4: tối đa 500 phần tử")
                },
                {
                    val before = readList(5, api.list(1)).total
                    val rejected = api.create(mapOf("eventType" to PPE, "severity" to MEDIUM))
                    assertEquals(405, rejected.status, "Bước 5: POST không được hỗ trợ")
                    assertEquals(before, readList(5, api.list(1)).total, "Bước 5: POST không tạo event")
                },
            )
        }
    }

    @Test
    @Tag("TCEVT_019")
    @Tag("HappyCase")
    @DisplayName("TCEVT_019 Xác minh mở chi tiết bằng icon mắt và bằng mã sự kiện; quay lại bằng ← và nút Back giữ bộ lọc, sắp xếp, trang đang xem.")
    fun TCEVT_019() {
        openList(1)
        val medium = serverList(1, "severity" to MEDIUM, "offset" to "0") { events.selectFilter(ALL_SEVERITY, MEDIUM) }
        needs(1, medium.total >= 51, "Cần tối thiểu 51 event Medium")
        serverList(1, "sort" to "zone") { events.selectFilter(MOST_RECENT, SORT_ZONE) }
        serverList(1, "offset" to "50") { events.clickPage("2") }
        assertRestored(1)
        val rows = events.rows()
        assertTrue(rows.isNotEmpty(), "Bước 1: trang 2 có dữ liệu")
        events.viewAt(0)
        assertEquals(rows[0].id, detail.waitForDetail(10_000), "Bước 2: nút mắt mở đúng event")
        assertColor(BLUE, navBar.menuBackground(EVENTS_MENU), "Bước 2: sidebar vẫn tô AI Events")
        detail.back()
        assertRestored(3)
        needs(4, rows.size >= 2, "Cần thêm event Medium để trang 2 có dòng thứ hai")
        assertEquals(rows[1].id, events.rows()[1].id, "Bước 4: giữ dòng thứ hai của trang 2")
        events.codeAt(1)
        assertEquals(rows[1].id, detail.waitForDetail(10_000), "Bước 4: mã mở đúng event")
        events.browserBack()
        assertRestored(5)
    }

    @Test
    @Tag("TCEVT_020")
    @Tag("PerformanceCase")
    @DisplayName("TCEVT_020 Xác minh event mới vào danh sách, box, dòng đếm trong tối đa 5 giây, không cần F5.")
    fun TCEVT_020() {
        isolatedFeed(2)
        val camera = camera(2)
        broker(2)
        openList(1)
        assertTrue(events.waitForRows(), "Bước 1: tải dữ liệu")
        val baseline = metricNumbers(1)
        val total = count(1).total
        val document = events.documentIdentity()
        realtimeEvent(2, 3, "tu cap nhat 1", camera, CRITICAL, PPE, total + 1, listOf(baseline[0] + 1, baseline[1] + 1, baseline[2]))
        realtimeEvent(4, 5, "tu cap nhat 2", camera, MEDIUM, PIG_COUNTING, total + 2, listOf(baseline[0] + 2, baseline[1] + 1, baseline[2] + 1))
        assertEquals(document, events.documentIdentity(), "Bước 5: cập nhật không tải lại")
    }

    @Test
    @Tag("TCEVT_021")
    @Tag("SecurityPermissionCase")
    @DisplayName("TCEVT_021 Xác minh Operator xem được danh sách và chi tiết nhưng không thấy các nút đổi Status (icon tick, icon X, 2 nút hàng loạt, nút ở trang chi tiết), không ghi chú được; API PATCH bằng token Operator trả 403, token Farm Manager trả 200.")
    fun TCEVT_021() {
        checkRole(1, Role.OPERATOR)
        checkRole(1, Role.FARM_MANAGER)
        val seed = publish(1, "quyen", camera(1))
        val id = seededId(seed, 1)
        openList(2, Role.OPERATOR)
        expectRows(2, seed)
        events.waitUntil(SETTLE) { events.rowActionNames(seed.marker) != listOf("View Evidence") }
        assertEquals(listOf("View Evidence"), events.rowActionNames(seed.marker), "Bước 2: chỉ có icon mắt")
        assertEquals(NEW, events.status(seed.marker), "Bước 2: trạng thái New")
        if (events.rowSelectionVisible(seed.marker)) {
            events.selectRow(seed.marker)
            assertEquals(setOf(id), events.selectedIds(), "Bước 3: chỉ chọn fixture")
        }
        assertFalse(events.bulkActionVisible(RESOLVE_SELECTED) || events.bulkActionVisible(MARK_FALSE_POSITIVE),
            "Bước 3: không hiện nút đổi trạng thái hàng loạt")
        events.clickViewEvidence(seed.marker)
        assertTrue(detail.waitForDetail(10_000) == id && detail.waitForContent(10_000) &&
            detail.evidenceVisible() && detail.timelineMoments().isNotEmpty(), "Bước 4: đủ nội dung chi tiết")
        detail.waitUntil(SETTLE) { detail.actionNames().any(DETAIL_STATUS_BUTTONS::contains) }
        val actions = detail.actionNames()
        assertTrue(actions.none(DETAIL_STATUS_BUTTONS::contains), "Bước 5: không có nút đổi Status, đang có $actions")
        NOTE_BUTTONS.firstOrNull { it in actions && !detail.actionDisabled(it) }?.let(detail::clickAction)
        assertFalse(detail.waitUntil(SETTLE) { detail.noteEditorVisible() }, "Bước 5: không mở được ô nhập ghi chú")
        assertTrue(detail.statusIs(NEW), "Bước 5: trạng thái New")
        val rejected = EventApiClient(tokenOf(Role.OPERATOR)).use { it.updateStatus(id, RESOLVED) }
        assertEquals(403, rejected.status, "Bước 6: Operator PATCH bị từ chối")
        assertEquals(NEW, EventResponseSpec.status(byId(6, id)), "Bước 6: dữ liệu không đổi")
        val accepted = EventApiClient(tokenOf(Role.FARM_MANAGER)).use { it.updateStatus(id, RESOLVED) }
        assertEquals(200, accepted.status, "Bước 7: Farm Manager PATCH thành công")
        assertEquals(RESOLVED, EventResponseSpec.status(EventResponseSpec.event(accepted)), "Bước 7: response trả Resolved")
        detail.reload()
        assertTrue(detail.waitForStatus(RESOLVED), "Bước 8: chi tiết tải lại hiện Resolved")
    }

    @Test
    @Tag("TCEVT_022")
    @Tag("EdgeCase")
    @DisplayName("TCEVT_022 Xác minh khi chưa có event: 3 box là 0, \"False Positive Rate\" hiện \"—\", dòng đếm 0, bảng trống.")
    fun TCEVT_022() {
        needs(1, EnvConfig.boolean("SF_TCEVT_EMPTY_ENV", false), "Cần môi trường riêng rỗng do dev dựng (SF_TCEVT_EMPTY_ENV)")
        openList(1)
        assertEquals(0, consoleErrors().size + pageErrors().size, "Bước 1: không lỗi Console")
        assertBoxLabels(2, BOXES_EN_KEY, EventsPage.RATE_EN)
        assertEquals(listOf("0", "0", "0", DASH), events.summaryValues(), "Bước 2: ba box 0 và tỷ lệ —")
        assertEquals(0, count(3).total, "Bước 3: tổng 0")
        assertTrue(events.isTableVisible() && events.rows().isEmpty(), "Bước 3: bảng rỗng")
        assertTrue(events.bulkActionsStayDisabled(), "Bước 3: hai nút hàng loạt mờ")
        val stats = summaryResponse(4)
        assertEquals(DASH, apiRate(4, stats), "Bước 4: falsePositiveRate null")
        todayFields(4, stats)?.let { assertEquals(listOf(0, 0, 0), it, "Bước 4: số liệu hôm nay của ba box") }
        val api = firstPage(5)
        assertTrue(api.items.isEmpty() && api.total == 0, "Bước 5: API danh sách rỗng")
        finishWithBlockers()
    }

    private fun assertEventStatus(step: Int, seed: Seed, expected: String) {
        val id = requiredValue(events.rowId(seed.marker), "Bước $step: event fixture")
        assertEquals(expected, EventResponseSpec.status(byId(step, id)), "Bước $step: status chi tiết trong API")
    }

    private fun assertDisabledRow(step: Int, seed: Seed, button: String, state: EventsPage.ButtonState,
        status: String = RESOLVED) {
        assertTrue(state.disabled, "Bước $step: nút bị vô hiệu")
        assertEquals(EventsPage.DISABLED_OPACITY, state.opacity, 0.01, "Bước $step: nút mờ")
        events.attemptDisabledRowAction(seed.marker, button)
        assertEquals(status, events.status(seed.marker), "Bước $step: trạng thái giữ nguyên")
    }

    private fun selectOwned(step: Int, seeds: List<Seed>) {
        val ids = seeds.map { seed -> requiredValue(events.rowId(seed.marker), "Bước $step: ID fixture") }.toSet()
        seeds.forEach { events.selectRow(it.marker) }
        assertEquals(ids, events.selectedIds(), "Bước $step: chỉ chọn bản ghi fixture của lượt chạy")
    }

    private fun assertBulkEnabled(step: Int) {
        assertTrue(listOf(RESOLVE_SELECTED, MARK_FALSE_POSITIVE).none { events.bulkState(it).disabled },
            "Bước $step: hai nút thao tác hàng loạt dùng được")
    }

    private fun assertDisabledPaging(step: Int, vararg buttons: String) {
        assertTrue(buttons.map(events::paging).all { it.disabled && it.opacity < 1 },
            "Bước $step: nút phân trang biên mờ và vô hiệu")
    }

    private fun assertRestored(step: Int) {
        assertTrue(events.waitForPath(EventsPage.PATH, 10_000) && events.waitUntil {
            events.hasSelectedFilter(MEDIUM) && events.hasSelectedFilter(SORT_ZONE) && events.count()?.from == 51
        }, "Bước $step: giữ Medium, Zone (A–Z) và trang 2")
    }

    private fun realtimeEvent(publishStep: Int, observeStep: Int, description: String, camera: CameraFixture,
        severity: String, type: String, total: Int, expectedBoxes: List<Int>) {
        val seed = publish(publishStep, description, camera, severity, type)
        val updated = events.waitUntil(BOX_LIMIT) {
            events.rowHasDetection(0, seed.marker) && events.count()?.total == total && boxNumbers() == expectedBoxes
        }
        requireSameDay(observeStep)
        assertTrue(updated, "Bước $observeStep: fixture đầu bảng, box hôm nay và dòng đếm cập nhật trong 5 giây")
    }

    private companion object {
        const val SETTLE = 1_500L
        val ROW_ICONS = listOf(setOf("lucide-eye", "icon-eye"),
            setOf("lucide-check", "lucide-circle-check", "lucide-check-circle", "icon-check"),
            setOf("lucide-circle-x", "lucide-x-circle", "icon-circle-x"))
        val DETAIL_STATUS_BUTTONS = setOf("Resolve", FALSE_POSITIVE)
        val NOTE_BUTTONS = listOf("Note", "Add Note", "Edit Note")
    }
}
