package com.nextrobotics.swinefarm.tests.dashboard

import com.microsoft.playwright.options.BoundingBox
import com.nextrobotics.swinefarm.api.client.CameraApiClient
import com.nextrobotics.swinefarm.api.client.DashboardApiClient
import com.nextrobotics.swinefarm.api.spec.DashboardSpec
import com.nextrobotics.swinefarm.api.spec.ResponseSpec
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.data.model.EventPayload
import com.nextrobotics.swinefarm.pages.camera.CameraSummaryPage
import com.nextrobotics.swinefarm.pages.common.DashboardPage
import com.nextrobotics.swinefarm.pages.common.DashboardPage.Panel
import com.nextrobotics.swinefarm.pages.common.LayoutPage
import com.nextrobotics.swinefarm.pages.events.EventDetailPage
import com.nextrobotics.swinefarm.pages.events.EventsPage
import com.nextrobotics.swinefarm.tests.support.below
import com.nextrobotics.swinefarm.tests.support.leftOf
import com.nextrobotics.swinefarm.tests.support.near
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import java.util.Locale

@Tag("TCDASH")
class DashboardOverviewTest : DashboardTestSupport() {
    private val camera = CameraSummaryPage()

    @Test
    @Tag("TCDASH_001")
    @Tag("HappyCase")
    @DisplayName("TCDASH_001 Bố cục Dashboard: bộ lọc 3 lựa chọn, 8 ô số liệu, khối Live, Bảng Sự kiện High, 6 biểu đồ và request Dashboard")
    fun TCDASH_001() {
        openDashboard()
        navBar.clickMenu(DASH_MENU)
        val header = present(layout.headerContent(), "Bước 2: Thiếu header")
        metrics(4)
        assertTrue(dashboard.waitUntil { dashboard.panelBoxes().all { it != null } }, "Bước 5–6: Các khối chưa hiện")
        val filter = present(dashboard.periodBox(), "Bước 3: Thiếu bộ lọc thời gian")
        val labels = boxLabels(4)
        val cards = labels.keys.zip(dashboard.metricBoxes(labels.values.toList())).toMap()
        val firstRow = cards.filterKeys { it !in MOVABLE_BOXES }.values.sortedBy { it?.x }
        val panels = dashboard.panelBoxes()
        val high = highTitle(5)?.let { title -> title to dashboard.highBox(title) }
        assertAll(
            { assertEquals("/", dashboard.currentPath(), "Bước 1: Đường dẫn") },
            { assertEquals(DashboardPage.TITLE, layout.titleText(), "Bước 1: Tiêu đề") },
            { assertTrue(dashboard.subtitle(), "Bước 1: Thiếu phụ đề") },
            { assertTrue(header.inputCount == 0 && header.buttonNames.size == 1 &&
                LayoutPage.BELL_NAME.matcher(header.buttonNames.single()).matches(), "Bước 2: Header chỉ có chuông") },
            { assertPeriodOptions(3) },
            { assertTrue(cards.values.all { below(it, filter) }, "Bước 3: Bộ lọc phải nằm phía trên các ô số liệu") },
            { assertTrue(cards.values.all { it != null }, "Bước 4: Thiếu ô ${cards.filterValues { it == null }.keys}") },
            { assertTrue(firstRow.zipWithNext().all { (left, right) -> aligned(left, right) }, "Bước 4: Các ô ở hàng 1 phải thẳng hàng") },
            { assertApart("Bước 4: Các ô số liệu", cards.values.toList()) },
            { assertTrue(aligned(panels[0], panels[1]) && panels.take(2).all { panel -> firstRow.all { below(panel, it) } },
                "Bước 5: Event Violations bên trái, Live bên phải, cùng hàng và dưới hàng 1") },
            {
                if (high != null) {
                    assertNotNull(high.second, "Bước 5: Thiếu Bảng Sự kiện High \"${high.first}\"")
                    assertApart("Bước 5: Bảng Sự kiện High và các khối khác", panels + cards.values + high.second)
                } else {
                    assertApart("Bước 5–6: Các khối", panels + cards.values)
                }
            },
            {
                layout.scrollContentToBottom()
                assertTrue(!layout.hasHorizontalOverflow() && !dashboard.contentText().contains("Total Farms"),
                    "Bước 6: Trang có thanh cuộn ngang hoặc khối tổng số trại")
            },
            { assertTrue(dashboard.hasStackedTrend() && dashboard.hasHealthArea() && dashboard.remainingChartsVisible(), "Bước 7: Sai kiểu biểu đồ") },
            { assertTitles(7, CHARTS) },
            { assertTrue(consoleErrors().isEmpty() && pageErrors().isEmpty(), "Bước 8: Console có lỗi đỏ") },
            { assertDashboardReload() },
        )
        finishWithBlockers()
    }

    @Test
    @Tag("TCDASH_002")
    @Tag("HappyCase")
    @DisplayName("TCDASH_002 Xác minh ở chế độ EN, mọi chữ của Dashboard (tiêu đề, bộ lọc thời gian, nhãn 8 ô hàng 1, tiêu đề 6 biểu đồ, khối Live, Bảng Sự kiện High, chú thích) hiện tiếng Anh, tiêu đề biểu đồ không có đuôi khoảng thời gian và 2 box thời gian dùng dạng \"0.82 s\".")
    fun TCDASH_002() {
        mqtt(5)
        openWeekDashboard()
        val critical = event("chu seed 1")
        val high = event("chu seed 2", HIGH)
        publish(5, high, critical)
        assertSeedRows(5, critical)
        val values = boxValues(3, assertCopy(EN_STEPS, critical, high))
        TIME_BOXES.mapNotNull(values::get).forEach { assertTrue(SECONDS_EN.matches(it), "Bước 3: Ô thời gian $it, cần dạng 0.82 s hoặc dấu gạch") }
        val content = dashboard.contentText()
        assertEquals(emptyList<String>(), VI_COPY.filter { content.contains(it, ignoreCase = true) }, "Bước 10: Còn chữ giao diện tiếng Việt")
        finishWithBlockers()
    }

    @Test
    @Tag("TCDASH_003")
    @Tag("HappyCase")
    @DisplayName("TCDASH_003 Xác minh ở chế độ VI, mọi chữ của Dashboard hiện đúng chữ tiếng Việt đã chốt (bộ lọc, 8 ô hàng 1, 6 biểu đồ, khối Live, Bảng Sự kiện High), nhãn mức là \"Nghiêm trọng\", \"Cao\", \"Trung bình\" và số liệu giữ nguyên như ở chế độ EN, riêng 2 box thời gian dùng dấu thập phân \",\".")
    fun TCDASH_003() {
        mqtt(6, isolated = true)
        openWeekDashboard()
        val critical = event("chu seed VI 1")
        val high = event("chu seed VI 2", HIGH)
        publish(6, high, critical)
        assertSeedRows(6, critical)
        clearNetwork()
        dashboard.waitUntil(IDLE_NETWORK_MS) { false }
        val periodic = startedRequests().filter { it.method == "GET" && it.path.startsWith("/api/") }
            .groupingBy { it }.eachCount().filterValues { it >= 2 }.keys
        val enLabels = boxLabels(1)
        val reading = comparable(LANGUAGE_ROUNDS) {
            val source = sourceData(1)
            val en = steady(1) { figures(1, enLabels, false) }
            clearNetwork()
            AutoCloseable { navBar.switchLanguage("EN") }.use {
                navBar.switchLanguage("VI")
                dashboard.waitUntil(LANGUAGE_NETWORK_MS) { false }
                val stray = startedRequests().filter { it.path.startsWith("/api/") }.groupingBy { it }.eachCount()
                    .filter { (request, count) -> request !in periodic || count > 1 }.keys.map { "${it.method} ${it.path}" }
                val vi = figures(9, assertCopy(VI_STEPS, critical, high), true)
                val expected = en.boxes.filterKeys(vi.boxes::containsKey)
                    .mapValues { (box, value) -> if (box in TIME_BOXES) value.replace('.', ',') else value }
                Reading(en.copy(boxes = expected), vi.copy(boxes = vi.boxes.filterKeys(en.boxes::containsKey)), sourceData(9) != source, stray)
            }
        } ?: blocked(9, "số liệu đổi ở cả $LANGUAGE_ROUNDS lượt đọc, cần lượt chạy không có nguồn event khác")
        val (en, vi) = reading
        assertAll(
            { assertEquals(en.boxes, vi.boxes, "Bước 9: Giá trị các ô") },
            { assertEquals(en.live, vi.live, "Bước 9: Số đếm Live") },
            { assertEquals(en.charts, vi.charts, "Bước 9: Các số trên biểu đồ") },
            { assertEquals(en.dates, vi.dates, "Bước 9: Ngày trục hoành") },
            { assertEquals(emptyList<String>(), reading.strayRequests, "Bước 10: Đổi ngôn ngữ gọi API ngoài nhịp định kỳ đã quan sát") },
        )
        assertTrue(dashboard.waitUntil { dashboard.subtitle() && dashboard.metrics()[0] != null }, "Bước 11: Dashboard phải trở về EN")
        finishWithBlockers()
    }

    @Test
    @Tag("TCDASH_004")
    @Tag("HappyCase")
    @DisplayName("TCDASH_004 Active Cameras khớp Camera Management, Wall và API")
    fun TCDASH_004() {
        openDashboard()
        val (active, total) = pair(metrics(1)[0], 1)
        if (total < 2 || active < 1) blocked(1, "Cần ít nhất hai camera và một camera Online")
        assertTrue(active <= total, "Bước 1: Active không vượt Total")
        navBar.clickMenu(CAMERA_MENU)
        assertCameraSummary(2, total, active)
        navBar.clickMenu(WALL_MENU)
        assertCameraSummary(3, total, active)
        val apiTotals = totals(response(4), 4)
        assertEquals(active to total, apiTotals.active to apiTotals.active + apiTotals.offline, "Bước 4: Số API dashboard")
        val cameras = cameras(5)
        assertEquals(active to total, cameras.count { it.equals("online", true) } to cameras.size, "Bước 5: Số API cameras")
    }

    @Test
    @Tag("TCDASH_005")
    @Tag("HappyCase")
    @DisplayName("TCDASH_005 Offline Cameras khớp Camera Management và API")
    fun TCDASH_005() {
        openDashboard()
        val values = metrics(1)
        val (active, total) = pair(values[0], 1)
        val offline = present(values[1].replace(",", "").toIntOrNull(), "Bước 1: Offline phải là số nguyên")
        if (offline < 1 || active < 1) blocked(1, "Dev hoặc kỹ thuật chuẩn bị một camera Offline và một camera Online")
        navBar.clickMenu(CAMERA_MENU)
        assertCameraSummary(2, total, active)
        assertEquals(offline, camera.counts()[2], "Bước 2: Box Offline")
        assertEquals(offline, camera.offlineRows(), "Bước 3: Số dòng Offline")
        assertEquals(offline, totals(response(4), 4).offline, "Bước 4: offlineCameras")
        assertEquals(offline, cameras(5).count { it.equals("offline", true) }, "Bước 5: cameraStatus offline")
    }

    @Test
    @Tag("TCDASH_026")
    @Tag("HappyCase")
    @Tag("partial")
    @DisplayName("TCDASH_026 Camera Health theo ngày, theo tháng: tỉ lệ trực tuyến và số camera ngoại tuyến ở tooltip, chú thích khớp box và API")
    fun TCDASH_026() {
        val day = duringDay(1)
        openDashboard()
        val labels = monthLabels(day)
        restoreWeekAfter {
            dashboard.selectPeriod(DashboardPage.MONTHS)
            assertTrue(dashboard.waitUntil { dashboard.selectedPeriod() == DashboardPage.MONTHS && dashboard.chartDates(Panel.HEALTH) == labels },
                "Bước 1: Chọn ${DashboardPage.MONTHS} phải có 6 nhãn tháng")
            assertTrue(dashboard.lineChart(Panel.HEALTH) && dashboard.healthAxis().let { it.firstOrNull() == "0" && it.lastOrNull() == "100" },
                "Bước 1: Biểu đồ đường với trục 0–100%")
            val monthly = dashboard.chartTooltip(Panel.HEALTH, labels.lastIndex).joinToString(" ")
            assertTrue(monthly.contains(labels.last()) && UPTIME.containsMatchIn(monthly) && !monthly.contains("NaN"),
                "Bước 2: Tooltip tháng và uptime")
            offlineCameras(2, labels.last(), monthly)
            val values = metrics(3)
            val (active, total) = pair(values[0], 3)
            val legend = dashboard.cameraLegend()
            val colors = legend.map { it.label }.zip(dashboard.cameraLegendColors()).toMap()
            val online = present(colors["Online"], "Bước 3: Thiếu màu Online")
            assertTrue(online.g > maxOf(online.r, online.b) && colors["Offline"]?.isRed == true, "Bước 3: Online xanh, Offline đỏ")
            assertEquals(mapOf("Online" to active, "Offline" to values[1].replace(",", "").toInt()),
                legend.associate { it.label to it.count }, "Bước 3: Số camera từng nhóm")
            assertEquals(total, legend.sumOf { it.count }, "Bước 3: Tổng camera")
            assertTrue(dashboard.panelText(Panel.HEALTH).none { it.contains("Warning") || it.contains("Alert") },
                "Bước 3: Có nhóm camera ngoài yêu cầu")
            val days = (29L downTo 0L).map { day.minusDays(it).format(DAY_LABEL) }
            clearNetwork()
            dashboard.selectPeriod(fixture(4, "SF_DASH_30_DAYS_EN", "Cần nhãn 30 ngày"))
            assertTrue(dashboard.waitUntil { dashboard.chartDates(Panel.HEALTH) == days }, "Bước 4: Sai trục 30 ngày")
            assertNoReload(4)
            val date = fixture(5, "SF_DASH_OFFLINE_DATE", "Dev cung cấp ngày dd/MM có camera offline")
            val index = days.indexOf(date)
            if (index < 0 || index == days.lastIndex) blocked(5, "Cần một ngày đã kết thúc trong 30 ngày")
            val tooltip = dashboard.chartTooltip(Panel.HEALTH, index).joinToString(" ")
            val pct = present(UPTIME.find(tooltip)?.groupValues?.get(1), "Bước 5: Thiếu uptime x.x%")
            assertTrue(date in tooltip && pct.toDouble() < 100, "Bước 5: Sai ngày hoặc uptime")
            val offline = offlineCameras(5, date, tooltip)
            if (offline.size == 1) assertTrue(offline.single() >= 1, "Bước 5: Số camera có lúc ngoại tuyến phải từ 1 trở lên")
            val times = fixture(6, "SF_DASH_ONLINE_SECONDS", "Số giây online mỗi camera trong ngày, cách nhau dấu phẩy")
                .split(',').map { it.trim().toInt() }
            if (times.size != total || times.any { it !in 0..86400 }) blocked(6, "Dữ liệu online không hợp lệ")
            assertEquals(String.format(Locale.US, "%.1f", times.average() / 864.0), pct, "Bước 6: Uptime")
            val result = response(7, range = DashboardApiClient.Range.MONTH)
            val counts = present(DashboardSpec.cameraTotals(result), "Bước 7: Thiếu số camera")
            assertEquals(total, counts.active + counts.offline, "Bước 7: Tổng API")
        }
        blocked(7, "Chờ schema mốc uptimePct và nhãn số camera từng offline")
    }

    @Test
    @Tag("TCDASH_034")
    @Tag("EdgeCase")
    @DisplayName("TCDASH_034 Dashboard khi chưa có dữ liệu: ô đếm 0, ô thời gian dấu gạch, biểu đồ đủ mốc, Live và Bảng Sự kiện High không có dòng")
    fun TCDASH_034() {
        gated(1, "SF_DASH_EMPTY", "Cần môi trường riêng chưa có camera, event và phiên đếm heo")
        val day = duringDay(1)
        openDashboard()
        independently(
            {
                assertTrue(dashboard.waitUntil { dashboard.panelBoxes().all { it != null } }, "Bước 1: Dashboard thiếu khối")
                assertTrue(consoleErrors().isEmpty() && pageErrors().isEmpty(), "Bước 1: Console có lỗi đỏ")
            },
            {
                val values = boxValues(2, boxLabels(2))
                assertEquals(EMPTY_VALUES.filterKeys(values::containsKey), values.filterKeys { it !in TIME_BOXES }, "Bước 2: Các ô đếm")
                assertTrue(values.filterKeys { it in TIME_BOXES }.values.all { it in DASHES }, "Bước 2: Hai ô thời gian phải là dấu gạch")
            },
            {
                dashboard.selectPeriod(DashboardPage.WEEK)
                assertTrue(dashboard.waitUntil { dashboard.chartDates() == dayLabels(day) }, "Bước 3: Trục 7 ngày")
                assertTrue((0..6).all { index -> dashboard.trendPoint(index)?.total == 0 }, "Bước 3: Bảy cột phải có tổng 0")
            },
            {
                assertTrue(dashboard.liveCount() == 0 && dashboard.liveRows().isEmpty() &&
                    dashboard.sectionHas(Panel.LIVE, DashboardPage.LIVE_EMPTY), "Bước 4: Khối Live rỗng")
                highTitle(4)?.let { title ->
                    assertTrue(dashboard.highBox(title) != null && dashboard.highRows(title).isEmpty(), "Bước 4: Bảng Sự kiện High phải hiện và không có dòng")
                }
            },
            { assertEmptyCharts(5, dayLabels(day)) },
            {
                restoreWeekAfter {
                    dashboard.selectPeriod(DashboardPage.MONTHS)
                    assertEmptyCharts(6, monthLabels(day))
                }
            },
            { verifyEmptyApi(day.format(DAY_LABEL)) },
            {
                navBar.switchLanguage("VI")
                assertTrue(dashboard.waitUntil { dashboard.liveSubtitle(true) != null }, "Bước 8: Khối Live chưa đổi sang VI")
                assertEquals("0 sự kiện trong 24 giờ qua", dashboard.liveSubtitle(true), "Bước 8: Dòng đếm VI")
                assertTrue(dashboard.sectionHas(Panel.LIVE, DashboardPage.LIVE_EMPTY_VI, true), "Bước 8: Trạng thái rỗng VI")
            },
        )
        finishWithBlockers()
    }

    @Test
    @Tag("TCDASH_035")
    @Tag("NegativeCase")
    @DisplayName("TCDASH_035 Chặn GET Dashboard: báo lỗi kèm thời điểm cập nhật, không hiện số 0, bấm Thử lại thì tải lại được")
    fun TCDASH_035() {
        openDashboard()
        val labels = boxLabels(1)
        val names = labels.values.toList()
        val source = sourceData(1)
        val initial = boxValues(1, labels)
        if (initial.any { (box, value) -> box in FIRST_BOXES && value.any(Char::isDigit) && value.none { it in '1'..'9' } }) {
            blocked(1, "Cần 4 ô đầu khác 0: có camera, event Critical trong ngày và phiên đếm heo trong 7 ngày")
        }
        val message = devText(4, "SF_DASH_LOAD_ERROR_EN", "thông báo không tải được dữ liệu")
        val retry = devText(4, "SF_DASH_RETRY_EN", "chữ EN của nút Thử lại")
        fun errorShown(): Boolean = (message == null || layout.contentHasText(message)) && (retry == null || dashboard.canRetry(retry))
        dashboard.setDashboardRequestBlocked(true)
        AutoCloseable { dashboard.setDashboardRequestBlocked(false) }.use {
            clearNetwork()
            dashboard.reload()
            assertTrue(dashboard.waitUntil { apiCalls().any { it.path == DashboardApiClient.PATH && it.status == -1 } },
                "Bước 4: Network phải ghi request Dashboard bị chặn")
            assertTrue(apiCalls().none { it.path == DashboardApiClient.PATH && it.status >= 100 }, "Bước 4: Request bị chặn có response HTTP")
            assertTrue(dashboard.waitUntil { dashboard.updatedAt() != null && errorShown() },
                "Bước 4: Thiếu thông báo không tải được dữ liệu, thời điểm cập nhật gần nhất dd/mm/yyyy hh:mm:ss hoặc nút Thử lại")
            assertTrue(dashboard.metrics(names).none { it?.replace(" ", "") in INVALID_METRICS }, "Bước 5: Ô số hiện 0, NaN hoặc undefined thay cho lỗi")
            assertTrue(!dashboard.sectionHas(Panel.LIVE, DashboardPage.LIVE_EMPTY) && !dashboard.showsEmptyData(),
                "Bước 5: Khối Live hoặc biểu đồ hiện trạng thái chưa có dữ liệu thay cho lỗi")
            navBar.clickMenu(EVENTS_MENU)
            assertTrue(events.waitForPath(EventsPage.PATH) && layout.isBellVisible() && navBar.waitForSidebar(), "Bước 6: AI Events, sidebar và chuông phải dùng được")
            backToDashboard(7)
            assertTrue(dashboard.waitUntil { dashboard.updatedAt() != null && errorShown() }, "Bước 7: Thiếu thông báo lỗi khi quay lại Dashboard")
        }
        if (retry != null) {
            clearNetwork()
            dashboard.retry(retry)
            assertTrue(dashboard.waitUntil { apiCalls().any { it.path == DashboardApiClient.PATH && it.method == "GET" && it.status == 200 } },
                "Bước 9: Chưa có GET Dashboard 200 sau khi bấm Thử lại")
            assertTrue(dashboard.waitUntil {
                !dashboard.canRetry(retry) && (message == null || !layout.contentHasText(message)) && dashboard.metrics(names).none { it == null }
            }, "Bước 9: Lỗi chưa biến mất hoặc các ô chưa hiện lại giá trị")
            fun shown() = labels.keys.zip(dashboard.metrics(names)).toMap()
            dashboard.waitUntil { shown() == initial }
            val restored = comparable(1) { Reading<Map<Box, String?>>(initial, shown(), sourceData(9) != source) }
            if (restored == null) block("Bước 9 cần lượt chạy không có nguồn event khác: dữ liệu ở API đã đổi so với lúc ghi giá trị các ô")
            else assertEquals(restored.expected, restored.actual, "Bước 9: Các ô chưa về giá trị đã ghi")
            assertTrue(dashboard.remainingChartsVisible() && dashboard.hasStackedTrend() && dashboard.panelBoxes().all { it != null } &&
                !dashboard.showsEmptyData() && dashboard.liveRows().isNotEmpty(), "Bước 9: Biểu đồ hoặc khối Live chưa hiện lại dữ liệu")
            assertNoReload(9)
        }
        finishWithBlockers()
    }

    @Test
    @Tag("TCDASH_036")
    @Tag("SecurityPermissionCase")
    @DisplayName("TCDASH_036 Operator xem đủ Dashboard; API trả 200 với token hợp lệ, 401 khi thiếu hoặc sai token")
    fun TCDASH_036() {
        mqtt(3)
        val seed = event("quyen seed")
        publish(3, seed)
        openDashboard(Role.OPERATOR)
        assertEquals("Operator", navBar.accountCard().role, "Bước 1: Nhóm quyền")
        boxValues(2, boxLabels(2))
        restoreWeekAfter {
            for ((period, dates) in listOf(DashboardPage.MONTHS to monthLabels(today), DashboardPage.WEEK to dayLabels(today))) {
                dashboard.selectPeriod(period)
                assertTrue(dashboard.waitUntil { dashboard.selectedPeriod() == period && dashboard.chartDates() == dates },
                    "Bước 2: Operator không đổi được bộ lọc $period")
            }
        }
        assertTrue(dashboard.panelBoxes().all { it != null }, "Bước 2: Operator thiếu biểu đồ hoặc Live")
        assertEquals(emptyList<String>(), dashboard.dimmedPanels(), "Bước 2: Khối bị làm mờ")
        assertFalse(layout.showsAccessDenied(), "Bước 2: Trang báo không có quyền")
        highTitle(2)?.let { assertTrue(dashboard.highBox(it) != null, "Bước 2: Operator thiếu Bảng Sự kiện High") }
        assertSeedRows(3, seed)
        val token = present(dashboard.localStorageItem("cpf_token")?.takeIf { it.isNotBlank() }, "Bước 4: cpf_token phải có giá trị")
        val (values, result) = steady(5, { (boxes, api) -> Triple(boxes, totals(api, 5), live(api, 5).size) }) { metrics(5) to response(5, token) }
        dashboard.clickLiveRow(seed.detectedObject)
        val id = present(EventDetailPage().waitForDetail(), "Bước 3: Chưa mở chi tiết event")
        assertTrue(live(result, 5).any { ResponseSpec.hasValue(it, id) && ResponseSpec.hasValue(it, seed.detectedObject) }, "Bước 3: Chi tiết mở sai event")
        val counts = totals(result, 5)
        val (active, total) = pair(values[0], 5)
        assertEquals(active to total, counts.active to counts.active + counts.offline, "Bước 5: Active Cameras qua API")
        assertEquals(values[1].replace(",", "").toInt(), counts.offline, "Bước 5: Offline Cameras qua API")
        assertCriticalToday(5, values[2].replace(",", "").toInt(), result)
        assertUnauthorized(6, null)
        assertUnauthorized(7, INVALID_TOKEN)
        finishWithBlockers()
    }

    /** Mọi số của Dashboard ở một ngôn ngữ. */
    private data class Figures(val boxes: Map<Box, String>, val live: Int, val charts: List<List<String>>, val dates: List<String>)

    private fun figures(step: Int, labels: Map<Box, String>, vi: Boolean) = Figures(
        boxValues(step, labels), present(dashboard.liveCount(vi), "Bước $step: Thiếu dòng đếm Live"), chartNumbers(vi), dashboard.chartDates(languageVi = vi),
    )

    /** Dữ liệu ở API để biết có nguồn khác làm đổi số trong lúc chạy hay không. */
    private fun sourceData(step: Int): List<Any?> = response(step).let {
        listOf(DashboardSpec.cameraTotals(it), DashboardSpec.live(it)?.size, DashboardSpec.trend(it), DashboardSpec.pigCounts(it))
    }

    private fun aligned(left: BoundingBox?, right: BoundingBox?): Boolean = left != null && right != null && leftOf(left, right) && near(left.y, right.y)

    /** Các số còn lại trong tooltip sau khi bỏ mốc và tỉ lệ. Nhiều hơn một số thì cần nhãn EN để biết số nào là camera ngoại tuyến. */
    private fun offlineCameras(step: Int, mark: String, tooltip: String): List<Int> {
        val rest = tooltip.replace(Regex(Regex.escape(mark) + """(/\d{4})?"""), "").replace(UPTIME, "")
        val counts = Regex("""\d+""").findAll(rest).map { it.value.toInt() }.toList()
        assertTrue(counts.isNotEmpty(), "Bước $step: Tooltip thiếu số camera có lúc ngoại tuyến")
        return counts
    }

    /** Không cặp khung nào trong [boxes] chồng lên nhau. */
    private fun assertApart(what: String, boxes: List<BoundingBox?>) {
        val overlapping = boxes.filterNotNull().let { shown ->
            shown.indices.flatMap { i -> (i + 1 until shown.size).map { shown[i] to shown[it] } }.filter { (a, b) ->
                a.x + a.width > b.x + 1 && b.x + b.width > a.x + 1 && a.y + a.height > b.y + 1 && b.y + b.height > a.y + 1
            }
        }
        assertTrue(overlapping.isEmpty(), "$what chồng lên nhau")
    }

    private fun assertDashboardReload() {
        val range = when (dashboard.selectedPeriod()) {
            DashboardPage.WEEK -> DashboardApiClient.Range.WEEK
            DashboardPage.MONTHS -> DashboardApiClient.Range.SIX_MONTHS
            else -> DashboardApiClient.Range.MONTH
        }
        clearNetwork()
        dashboard.reload()
        expectRange(9, range)
        waitForQuietNetwork(dashboard)
        assertEquals(emptyList<String>(), apiCalls().filter { it.status in 400..599 }.map { "${it.method} ${it.path} ${it.status}" }, "Bước 9: API lỗi")
    }

    private fun assertUnauthorized(step: Int, token: String?) {
        val result = DashboardApiClient(token).use { it.overview() }
        assertEquals(401, result.status, "Bước $step: GET /api/dashboard")
        assertFalse(DashboardSpec.includesDashboardData(result), "Bước $step: Body lỗi chứa dữ liệu Dashboard")
    }

    /** Biểu đồ đếm vẽ đủ mốc ở mức 0; Camera Health và Biosecurity để trống mốc, các tỉ lệ không hiện 0% hay NaN. */
    private fun assertEmptyCharts(step: Int, labels: List<String>) {
        CHARTS.forEach { item ->
            assertTrue(dashboard.waitUntil { dashboard.chartDates(item) == labels }, "Bước $step: Sai mốc ${item.en}")
            if (item in RATE_CHARTS) assertTrue(dashboard.chartIsBlank(item), "Bước $step: ${item.en} phải để trống mốc chưa có dữ liệu")
            else assertTrue(dashboard.chartIsEmpty(item), "Bước $step: ${item.en} phải ở mức 0 và không tràn khối")
        }
        listOf(Panel.BIO, Panel.PPE).forEach { item ->
            val texts = dashboard.textOutsideChart(item) + dashboard.chartTooltip(item, labels.lastIndex)
            assertTrue(texts.none { ZERO_RATE.containsMatchIn(it) }, "Bước $step: Tỉ lệ của ${item.en} hiện 0% hoặc NaN: $texts")
        }
    }

    private fun verifyEmptyApi(day: String) {
        val result = response(7)
        assertEquals(DashboardSpec.CameraTotals(0, 0), totals(result, 7), "Bước 7: activeCameras và offlineCameras")
        assertEquals(0 to 0, DashboardSpec.pigCounts(result), "Bước 7: pigInOut")
        assertTrue(live(result, 7).isEmpty(), "Bước 7: criticalEvents rỗng")
        assertTrue(trend(result, 7).size == 7 && trend(result, 7).all { it.total == 0 }, "Bước 7: Mốc của Event Violations")
        assertCriticalToday(7, 0, result)
        assertDevNull(7, "SF_DASH_ALERT_TIME_FIELD", "thời gian hiển thị cảnh báo trung bình", result)
        assertDevNull(7, "SF_DASH_PROCESS_TIME_FIELD", "thời gian xử lý trung bình", result)
        assertDevNull(7, "SF_DASH_BIO_RATE_FIELDS", "tỉ lệ đạt rửa xe, khử trùng, cách ly", result)
        assertDevNull(7, "SF_DASH_PPE_RATE_FIELD", "tỉ lệ đạt PPE", result)
        assertSeriesPoint(7, "SF_DASH_HEALTH_SERIES", "Camera Health", day, listOf(null), result)
        assertSeriesPoint(7, "SF_DASH_PIG_SERIES", "Pig In / Out", day, listOf(0, 0), result)
        assertSeriesPoint(7, "SF_DASH_PPE_SERIES", "PPE Compliance", day, listOf(0, 0), result)
        assertSeriesPoint(7, "SF_DASH_FACE_SERIES", "Face Monitoring", day, listOf(0, 0, 0), result)
    }

    /** Số thứ tự bước của từng phần chữ, vì TCDASH_002 và 003 kiểm cùng nội dung ở các bước khác nhau. */
    private class CopySteps(
        val vi: Boolean, val title: Int, val options: Int, val boxes: Int, val trend: Int, val live: Int,
        val rows: Int, val camera: Int, val pig: Int, val others: Int,
    )

    /** Kiểm chữ của trang theo ngôn ngữ của [at]; trả nhãn của các ô đã biết chữ. */
    private fun assertCopy(at: CopySteps, critical: EventPayload, high: EventPayload): Map<Box, String> {
        val vi = at.vi
        assertEquals(DashboardPage.TITLE, layout.titleText(), "Bước ${at.title}: Tiêu đề")
        assertTrue(dashboard.subtitle(vi), "Bước ${at.title}: Phụ đề")

        assertPeriodOptions(at.options, vi)
        assertEquals(if (vi) "7 ngày" else DashboardPage.WEEK, dashboard.selectedPeriod(), "Bước ${at.options}: Lựa chọn đang chọn")

        val boxes = boxLabels(at.boxes, vi)
        val missing = boxes.values.zip(dashboard.metricBoxes(boxes.values.toList())).filter { it.second == null }.map { it.first }
        assertEquals(emptyList<String>(), missing, "Bước ${at.boxes}: Thiếu ô số liệu")
        assertTodayNote(at.boxes, vi)
        assertBoxNote(at.boxes, boxes[Box.PIG], if (vi) "Nhập / Xuất" else "In / Out")
        if (vi) {
            assertBoxNote(at.boxes, boxes[Box.DIFFERENCE], devText(at.boxes, "SF_DASH_DIFFERENCE_NOTE_VI", "dòng phụ ô chênh lệch đếm heo"))
            assertBoxNote(at.boxes, boxes[Box.BIOSECURITY], devText(at.boxes, "SF_DASH_BIOSECURITY_NOTE_VI", "dòng phụ ô vi phạm an toàn sinh học"))
        }

        assertTitles(at.trend, listOf(Panel.TREND), vi)
        val levels = if (vi) listOf("Nghiêm trọng", "Cao", "Trung bình") else listOf(CRITICAL, HIGH, MEDIUM)
        assertSectionTexts(at.trend, Panel.TREND, levels, vi)

        assertTrue(dashboard.liveCount(vi) != null, "Bước ${at.live}: Tiêu đề hoặc dòng đếm của khối Live")
        assertSectionTexts(at.live, Panel.LIVE, listOf(if (vi) DashboardPage.DETAILS_VI else DashboardPage.DETAILS), vi)
        if (!vi) assertTrue(dashboard.liveDotColor().isRed, "Bước ${at.live}: Thiếu chấm đỏ trước tiêu đề Live")
        highTitle(at.live, vi)?.let { title ->
            assertTrue(dashboard.highBox(title) != null, "Bước ${at.live}: Thiếu Bảng Sự kiện High \"$title\"")
            devText(at.live, if (vi) "SF_DASH_HIGH_LABELS_VI" else "SF_DASH_HIGH_LABELS_EN", "các nhãn của Bảng Sự kiện High")?.let { labels ->
                val absent = labels.split('|').map(String::trim).filterNot { dashboard.highHas(title, it) }
                assertEquals(emptyList<String>(), absent, "Bước ${at.live}: Nhãn của Bảng Sự kiện High")
            }
        }

        val (level, status) = if (vi) "Nghiêm trọng" to "Mới" else CRITICAL to NEW
        assertTrue(dashboard.liveRow(critical.detectedObject, vi) != null, "Bước ${at.rows}: Tên event bị đổi hoặc biến mất")
        assertTrue(dashboard.liveRows(vi).all { level in it && status in it }, "Bước ${at.rows}: Mọi dòng Live phải có nhãn $level và $status")
        assertTrue(dashboard.liveRow(high.detectedObject, vi) == null, "Bước ${at.rows}: Khối Live có dòng của event High")

        assertTitles(at.camera, listOf(Panel.HEALTH), vi)
        assertTitles(at.pig, listOf(Panel.PIG), vi)
        val directions = if (vi) listOf("Nhập", "Xuất") else listOf("In", "Out")
        if (dashboard.pigBarCount() == 0 && directions.none { dashboard.sectionHas(Panel.PIG, it, vi) }) {
            block("Bước ${at.pig} cần ít nhất một phiên đếm heo đã lưu để kiểm chú thích biểu đồ heo")
        } else {
            assertSectionTexts(at.pig, Panel.PIG, directions, vi)
        }

        assertTitles(at.others, listOf(Panel.BIO, Panel.PPE, Panel.FACE), vi)
        assertSectionTexts(at.others, Panel.FACE, if (vi) listOf("Đã chấp thuận", "Bị từ chối", "Không xác định") else FACE_LABELS, vi)
        if (vi) {
            assertSectionTexts(at.others, Panel.BIO, listOf("Khử trùng", "Cách ly"), true)
            assertSectionTexts(at.others, Panel.PPE, listOf("Đạt", "Vi phạm"), true)
        } else {
            devTexts(at.others, "SF_DASH_BIO_LABELS", "chú thích 2 đường của Biosecurity", 2)?.let { assertSectionTexts(at.others, Panel.BIO, it, false) }
            devTexts(at.others, "SF_DASH_PPE_LABELS", "chú thích Đạt, Vi phạm của PPE Compliance", 2)?.let { assertSectionTexts(at.others, Panel.PPE, it, false) }
        }
        devTexts(at.others, if (vi) "SF_DASH_BIO_RATE_LABELS_VI" else "SF_DASH_BIO_RATE_LABELS_EN", "nhãn tỉ lệ rửa xe, khử trùng, cách ly", 3)
            ?.let { assertSectionTexts(at.others, Panel.BIO, it, vi) }
        return boxes
    }

    private fun assertBoxNote(step: Int, label: String?, note: String?) {
        if (label != null && note != null) assertTrue(dashboard.metricHasNote(label, note), "Bước $step: Ô $label thiếu dòng phụ \"$note\"")
    }

    private fun assertSectionTexts(step: Int, panel: Panel, texts: List<String>, vi: Boolean) =
        assertEquals(emptyList<String>(), texts.filterNot { dashboard.sectionHas(panel, it, vi) }, "Bước $step: ${panel.en} thiếu chữ")

    /** Mọi số đang hiện trong 6 biểu đồ, theo thứ tự đọc. */
    private fun chartNumbers(vi: Boolean): List<List<String>> =
        CHARTS.map { item -> NUMBER.findAll(dashboard.panelText(item, vi).joinToString(" ")).map { it.value }.toList() }

    private fun assertCameraSummary(step: Int, total: Int, active: Int) {
        assertTrue(camera.waitUntil { camera.counts().take(2) == listOf(total, active) }, "Bước $step: Box Online và Total Cameras")
    }

    private fun cameras(step: Int): List<String> {
        val result = CameraApiClient(tokenOf()).use { it.list() }
        assertEquals(200, result.status, "Bước $step: GET /api/cameras")
        return ResponseSpec.items(result.json).map {
            val status = it.get("cameraStatus")?.takeIf { field -> field.isJsonPrimitive }
            present(status, "Bước $step: Thiếu cameraStatus").asString
        }
    }

    companion object {
        private val CHARTS = Panel.entries.filter { it != Panel.LIVE }
        private val RATE_CHARTS = setOf(Panel.HEALTH, Panel.BIO)
        private val FIRST_BOXES = setOf(Box.ACTIVE, Box.OFFLINE, Box.CRITICAL_TODAY, Box.PIG)
        private val TIME_BOXES = setOf(Box.ALERT_TIME, Box.PROCESS_TIME)
        /** Vị trí 2 ô này do dev chốt nên không buộc thẳng hàng với các ô còn lại. */
        private val MOVABLE_BOXES = setOf(Box.DIFFERENCE, Box.BIOSECURITY)
        private val EMPTY_VALUES = mapOf(Box.ACTIVE to "0 / 0", Box.OFFLINE to "0", Box.CRITICAL_TODAY to "0",
            Box.PIG to "0 / 0", Box.DIFFERENCE to "0", Box.BIOSECURITY to "0")
        private val DASHES = setOf("-", "—", "–")
        private val SECONDS_EN = Regex("""\d+\.\d{2} s|[-—–]""")
        private val EN_STEPS = CopySteps(false, title = 1, options = 2, boxes = 3, trend = 4, live = 5, rows = 6, camera = 7, pig = 8, others = 9)
        private val VI_STEPS = CopySteps(true, title = 3, options = 5, boxes = 4, trend = 5, live = 5, rows = 6, camera = 7, pig = 7, others = 8)
        private val ZERO_RATE = Regex("""(?<![\d.,])0(?:[.,]0+)?\s*%|NaN""")
        private val NUMBER = Regex("""\d[\d.,/]*""")
        private val UPTIME = Regex("""(?<![\d.,])(\d{1,3}\.\d)%""")
        private const val CAMERA_MENU = "Camera Management"
        private const val WALL_MENU = "Camera Wall"
        private const val IDLE_NETWORK_MS = 10_000
        private const val LANGUAGE_NETWORK_MS = 1_500
        private const val LANGUAGE_ROUNDS = 3
        private const val INVALID_TOKEN = "abc.invalid.token"
        private val INVALID_METRICS = setOf("0", "0/0", "NaN", "undefined")
        private val VI_COPY = listOf(
            "Toàn cảnh giám sát trại", "Camera hoạt động", "Camera ngoại tuyến", "Tổng sự kiện nghiêm trọng", "7 ngày qua",
            "Heo nhập / xuất", "Sự kiện vi phạm", "Trực tiếp", "Xem chi tiết sự kiện", "Tình trạng camera", "An toàn sinh học",
            "Tuân thủ PPE", "Giám sát khuôn mặt", "Thời gian phản hồi cảnh báo", "Thời gian xử lý sự kiện", "Hôm nay", "30 ngày", "6 tháng",
        )
    }
}
