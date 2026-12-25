package com.nextrobotics.swinefarm.tests.dashboard

import com.nextrobotics.swinefarm.api.client.CameraApiClient
import com.nextrobotics.swinefarm.api.client.DashboardApiClient
import com.nextrobotics.swinefarm.api.spec.CameraListSpec
import com.nextrobotics.swinefarm.api.spec.DashboardSpec
import com.nextrobotics.swinefarm.api.spec.ResponseSpec
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.pages.camera.CameraSummaryPage
import com.nextrobotics.swinefarm.pages.common.DashboardPage
import com.nextrobotics.swinefarm.pages.common.DashboardPage.Panel
import com.nextrobotics.swinefarm.pages.common.LayoutPage
import com.nextrobotics.swinefarm.pages.events.EventDetailPage
import com.nextrobotics.swinefarm.pages.events.EventsPage
import com.nextrobotics.swinefarm.tests.support.InstallationCheckpoints
import com.nextrobotics.swinefarm.tests.support.below
import com.nextrobotics.swinefarm.tests.support.leftOf
import com.nextrobotics.swinefarm.tests.support.near
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import java.nio.file.Path
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import java.util.Locale

@Tag("TCDASH")
class DashboardOverviewTest : DashboardTestSupport() {
    private val camera = CameraSummaryPage()

    @Test
    @Tag("TCDASH_001")
    @Tag("HappyCase")
    @DisplayName("TCDASH_001 Bố cục ba hàng và request Dashboard")
    fun TCDASH_001() {
        openDashboard()
        navBar.clickMenu(DASH_MENU)
        val header = present(layout.headerContent(), "Bước 2: Thiếu header")
        metrics(3)
        assertTrue(dashboard.waitUntil { dashboard.panelBoxes().all { it != null } }, "Bước 4–5: Các khối chưa hiện")
        val options = dashboard.periodOptions()
        assertTrue(options.distinct().size == 5 && DashboardPage.WEEK in options && DashboardPage.MONTHS in options,
            "Bước 3: Năm lựa chọn thời gian")
        val cards = dashboard.metricBoxes(allLabels(false)).sortedBy { it?.x }
        val panels = dashboard.panelBoxes()
        layout.scrollContentToBottom()
        assertAll(
            { assertEquals("/", dashboard.currentPath(), "Bước 1: Đường dẫn") },
            { assertEquals(DashboardPage.TITLE, layout.titleText(), "Bước 1: Tiêu đề") },
            { assertTrue(dashboard.subtitle(), "Bước 1: Thiếu phụ đề") },
            { assertTrue(header.inputCount == 0 && header.buttonNames.size == 1 &&
                LayoutPage.BELL_NAME.matcher(header.buttonNames.single()).matches(), "Bước 2: Header chỉ có chuông") },
            { assertTrue(cards.zipWithNext().all { (left, right) -> aligned(left, right) }, "Bước 4: Tám ô thẳng hàng, không chồng nhau") },
            { assertTrue(aligned(panels[0], panels[1]) && panels.take(2).all { panel -> cards.all { below(panel, it) } },
                "Bước 5: Trend và Live ở hàng 2") },
            { assertTrue(aligned(panels[2], panels[3]) && panels.drop(2).all { panel -> panels.take(2).all { below(panel, it) } },
                "Bước 5: Camera và heo ở hàng 3") },
            { assertTrue(!layout.hasHorizontalOverflow() && !dashboard.contentText().contains("Total Farms"), "Bước 6: Cuộn ngang hoặc có tổng số trại") },
            { assertTrue(dashboard.hasStackedTrend() && dashboard.hasHealthArea() && dashboard.remainingChartsVisible(), "Bước 7: Sai kiểu biểu đồ") },
            { assertTrue(consoleErrors().isEmpty() && pageErrors().isEmpty(), "Bước 8: Console có lỗi đỏ") },
            { assertDashboardReload() },
        )
    }

    @Test
    @Tag("TCDASH_002")
    @Tag("HappyCase")
    @DisplayName("TCDASH_002 Toàn bộ nhãn Dashboard EN")
    fun TCDASH_002() {
        mqtt(5)
        openDashboard()
        val seeds = wordSeeds("chu seed")
        publish(5, *seeds)
        assertSeedRows(5, *seeds)
        labels(false, seeds.toList())
        assertTrue(VI_COPY.none { dashboard.contentText().contains(it) }, "Bước 8: Còn chữ giao diện VI")
    }

    @Test
    @Tag("TCDASH_003")
    @Tag("HappyCase")
    @DisplayName("TCDASH_003 Nhãn Dashboard VI và giữ nguyên số")
    fun TCDASH_003() {
        mqtt(6)
        openDashboard()
        val seeds = wordSeeds("chu seed VI")
        publish(6, *seeds)
        assertSeedRows(6, *seeds)
        clearNetwork()
        dashboard.waitUntil(IDLE_NETWORK_MS) { false }
        val periodic = startedRequests().filter { it.method == "GET" && it.path.startsWith("/api/") }
            .groupingBy { it }.eachCount().filterValues { it >= 2 }.keys
        val enMetrics = metrics(1)
        val enCount = liveCount(1)
        val enLegend = dashboard.cameraLegend().map { it.count to it.percent }
        val enDates = dashboard.chartDates()
        clearNetwork()
        navBar.switchLanguage("VI")
        val languageRequests = startedRequests().filter { it.path.startsWith("/api/") }
        try {
            labels(true, seeds.toList())
            assertAll(
                { assertEquals(enMetrics, metrics(9, true), "Bước 9: Bốn box thay đổi số hoặc định dạng") },
                { assertEquals(enCount, dashboard.liveCount(true), "Bước 9: Số đếm Live") },
                { assertEquals(enLegend, dashboard.cameraLegend(true).map { it.count to it.percent }, "Bước 9: Chú thích camera") },
                { assertEquals(enDates, dashboard.chartDates(languageVi = true), "Bước 9: Ngày trục hoành") },
                { assertTrue(languageRequests.all { it in periodic } && languageRequests.distinct().size == languageRequests.size,
                    "Bước 10: Đổi ngôn ngữ gọi API ngoài nhịp định kỳ đã quan sát") },
            )
        } finally {
            navBar.switchLanguage("EN")
        }
        assertTrue(dashboard.subtitle() && dashboard.metrics()[0] != null, "Bước 11: Dashboard phải trở về EN")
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
    @Tag("TCDASH_006")
    @Tag("RecoveryCase")
    @DisplayName("TCDASH_006 Tự cập nhật khi ngắt và nối lại camera test")
    fun TCDASH_006() {
        openDashboard()
        val values = metrics(1)
        val (active, total) = pair(values[0], 1)
        val offline = present(values[1].replace(",", "").toIntOrNull(), "Bước 1: Thiếu số Offline")
        assertEquals(total, active + offline, "Bước 1: tổng camera")
        val cameraId = fixture(1, "SF_TEST_CAMERA_ID", "Cần mã camera test đang Online")
        val directory = fixture(2, "SF_DASH_CHECKPOINTS", "Dev ngắt và nối camera theo tín hiệu")
        val checkpoints = InstallationCheckpoints(Path.of(directory), testId)
        val token = tokenOf()
        fun online(step: Int): Boolean {
            val result = CameraApiClient(token).use { it.list() }
            assertEquals(200, result.status, "Bước $step: GET /api/cameras")
            val target = CameraListSpec.managementCameras(result).singleOrNull { it.cameraId == cameraId }
            return present(target?.cameraStatus, "Bước $step: thiếu camera test hoặc cameraStatus").equals("online", true)
        }
        if (!online(1)) blocked(1, "Camera test chưa Online")
        fun boxes(a: Int, c: Int): Boolean {
            val current = dashboard.metrics().take(2).map { it?.replace(",", "")?.replace(" ", "") }
            return current == listOf("$a/$total", c.toString())
        }
        clearNetwork()
        val unplugged = signal(checkpoints, "camera-offline", 2)
        val restored: Long
        try {
            assertTrue(observedWithin(unplugged) { boxes(active - 1, offline + 1) }, "Bước 3: hai ô chưa đổi trong 5 giây")
            assertNoReload(3)
            assertTrue(dashboard.waitUntil {
                val legend = dashboard.cameraLegend().associate { it.label to it.count }
                legend["Online"] == active - 1 && legend["Offline"] == offline + 1
            }, "Bước 4: chú thích Online và Offline không khớp")
            assertNoReload(4)
            val counts = totals(response(5), 5)
            assertEquals(active - 1 to offline + 1, counts.active to counts.offline, "Bước 5: số liệu API")
        } finally {
            restored = signal(checkpoints, "camera-online", 6)
        }
        var nextPoll = restored
        assertTrue(observedWithin(restored, 120_000) {
            val now = System.nanoTime()
            if (now < nextPoll) false else {
                nextPoll = now + 10_000_000_000L
                online(7)
            }
        }, "Bước 7: camera chưa Online trong hai phút")
        assertTrue(observedWithin(System.nanoTime()) { boxes(active, offline) }, "Bước 8: hai ô chưa về giá trị ban đầu trong 5 giây")
        assertNoReload(8)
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
    @DisplayName("TCDASH_034 Dashboard trong môi trường dữ liệu rỗng")
    fun TCDASH_034() {
        gated(1, "SF_DASH_EMPTY", "Dev cấp môi trường riêng rỗng camera, event và phiên đếm")
        val labels = allLabels(false)
        openDashboard()
        assertAll(
            { assertTrue(dashboard.panelBoxes().all { it != null } && consoleErrors().isEmpty(), "Bước 1: Dashboard và Console") },
            {
                val values = dashboard.metrics(labels)
                assertEquals(listOf("0 / 0", "0", "0", "0 / 0", "0", "0"), values.take(6), "Bước 2: sáu giá trị đếm")
                assertTrue(values.takeLast(2).all { it in setOf("-", "—", "–") }, "Bước 2: hai ô thời gian phải là dấu gạch")
            },
            { dashboard.selectPeriod(DashboardPage.WEEK) },
            {
                assertEquals(dayLabels(today()), dashboard.chartDates(), "Bước 3: Trục 7 ngày")
                assertTrue((0..6).all { index -> dashboard.trendPoint(index)?.total == 0 }, "Bước 3: Bảy điểm phải có tổng 0")
            },
            { assertTrue(dashboard.liveCount() == 0 && dashboard.liveRows().isEmpty() &&
                dashboard.sectionHas(Panel.LIVE, DashboardPage.LIVE_EMPTY), "Bước 4: Khối Live rỗng") },
            { assertEmptyCharts(5, dayLabels(today())) },
            {
                restoreWeekAfter {
                    dashboard.selectPeriod(DashboardPage.MONTHS)
                    assertEmptyCharts(6, monthLabels(today()))
                }
            },
            { verifyEmptyApi() },
        )
        navBar.switchLanguage("VI")
        assertEquals("0 sự kiện trong 24 giờ qua", dashboard.liveSubtitle(true), "Bước 8: Dòng đếm VI")
        assertTrue(dashboard.sectionHas(Panel.LIVE, DashboardPage.LIVE_EMPTY_VI, true), "Bước 8: Trạng thái rỗng VI")
    }

    @Test
    @Tag("TCDASH_035")
    @Tag("NegativeCase")
    @DisplayName("TCDASH_035 Chặn GET Dashboard rồi bấm thử lại sau khi bỏ chặn")
    fun TCDASH_035() {
        openDashboard()
        val timeLabels = allLabels(false).takeLast(2)
        assertTrue(dashboard.metricBoxes(timeLabels).all { it != null }, "Bước 1: thiếu hai ô thời gian")
        val prior = metrics(1)
        if (critical(1) == 0 || pair(prior[0], 1).second == 0) blocked(1, "Cần camera và event hợp lệ trong 7 ngày")
        val retry = fixture(4, "SF_DASH_RETRY_EN", "Dev xác nhận nhãn EN của nút Thử lại")
        dashboard.setDashboardRequestBlocked(true)
        try {
            clearNetwork()
            dashboard.reload()
            assertTrue(dashboard.waitUntil { startedRequests().any { it.method == "GET" && it.path == DashboardApiClient.PATH } },
                "Bước 4: Không quan sát được request bị chặn")
            assertTrue(dashboard.waitUntil { dashboard.hasLoadError() && dashboard.canRetry(retry) }, "Bước 4: Thiếu thông báo tải dữ liệu lỗi")
            assertTrue(dashboard.waitUntil { apiCalls().any { it.path == DashboardApiClient.PATH && it.status == -1 } },
                "Bước 4: Network phải ghi request lỗi trước khi có response HTTP")
            assertTrue(apiCalls().none { it.path == DashboardApiClient.PATH && it.status >= 100 },
                "Bước 4: Request bị chặn có response HTTP")
            assertTrue(dashboard.metrics().none { it in INVALID_METRICS } &&
                !dashboard.sectionHas(Panel.LIVE, DashboardPage.LIVE_EMPTY) && !dashboard.showsEmptyData(),
                "Bước 5: Hiện giá trị hoặc trạng thái rỗng thay cho lỗi")
            navBar.clickMenu(EVENTS_MENU)
            assertTrue(events.waitForPath(EventsPage.PATH) && layout.isBellVisible(), "Bước 6: AI Events và chuông phải dùng được")
            backToDashboard(7)
            assertTrue(dashboard.waitUntil { dashboard.hasLoadError() && dashboard.canRetry(retry) }, "Bước 7: Thiếu trạng thái lỗi khi quay lại")
        } finally {
            dashboard.setDashboardRequestBlocked(false)
        }
        clearNetwork()
        dashboard.retry(retry)
        assertTrue(dashboard.waitUntil {
            startedRequests().any { it.path == DashboardApiClient.PATH && it.method == "GET" } &&
                apiCalls().any { it.path == DashboardApiClient.PATH && it.method == "GET" && it.status == 200 }
        }, "Bước 9: Chưa có GET Dashboard 200 sau khi bấm thử lại")
        assertTrue(dashboard.waitUntil {
            !dashboard.hasLoadError() && !dashboard.canRetry(retry) && dashboard.metrics() == prior &&
                dashboard.metricBoxes(timeLabels).all { it != null } && dashboard.remainingChartsVisible() &&
                dashboard.hasStackedTrend() && dashboard.panelBoxes().all { it != null } &&
                !dashboard.showsEmptyData() && dashboard.liveRows().isNotEmpty()
        }, "Bước 9: Lỗi chưa biến mất hoặc các ô, biểu đồ, Live chưa phục hồi")
        assertNoReload(9)
    }

    @Test
    @Tag("TCDASH_036")
    @Tag("SecurityPermissionCase")
    @DisplayName("TCDASH_036 Operator xem Dashboard và kiểm phản hồi 401")
    fun TCDASH_036() {
        mqtt(3)
        val seed = event("quyen seed")
        publish(3, seed)
        openDashboard(Role.OPERATOR)
        assertEquals("Operator", navBar.accountCard().role, "Bước 1: Nhóm quyền")
        assertTrue(dashboard.metricBoxes(allLabels(false).takeLast(2)).all { it != null }, "Bước 2: thiếu ô thời gian")
        restoreWeekAfter {
            for ((period, dates) in listOf(DashboardPage.MONTHS to monthLabels(today()), DashboardPage.WEEK to dayLabels(today()))) {
                dashboard.selectPeriod(period)
                assertTrue(dashboard.waitUntil { dashboard.selectedPeriod() == period && dashboard.chartDates() == dates },
                    "Bước 2: Operator không đổi được bộ lọc $period")
            }
        }

        val values = metrics(2)
        assertTrue(dashboard.panelBoxes().all { it != null }, "Bước 2: Operator thiếu biểu đồ hoặc Live")
        assertSeedRows(3, seed)
        dashboard.clickLiveRow(seed.detectedObject)
        val details = EventDetailPage()
        val id = present(details.waitForDetail(), "Bước 3: Chưa mở chi tiết event")
        val token = dashboard.localStorageItem("cpf_token")?.takeIf { it.isNotBlank() }
        present(token, "Bước 4: cpf_token phải có giá trị")
        val result = response(5, token)
        val counts = totals(result, 5)
        val (active, total) = pair(values[0], 5)
        assertEquals(active to total, counts.active to counts.active + counts.offline, "Bước 5: Active Cameras qua API")
        assertEquals(listOf(values[1], values[2]).map { it.replace(",", "").toInt() }, listOf(counts.offline, counts.critical),
            "Bước 5: Offline và Critical qua API")
        val match = live(result, 5).any { ResponseSpec.hasValue(it, id) && ResponseSpec.hasValue(it, seed.detectedObject) }
        assertTrue(match, "Bước 3: Chi tiết mở sai event")
        assertUnauthorized(6, null)
        assertUnauthorized(7, INVALID_TOKEN)
    }

    private fun aligned(
        left: com.microsoft.playwright.options.BoundingBox?,
        right: com.microsoft.playwright.options.BoundingBox?,
    ): Boolean = left != null && right != null && leftOf(left, right) && near(left.y, right.y)

    /** Các số còn lại trong tooltip sau khi bỏ mốc và tỉ lệ. Nhiều hơn một số thì cần nhãn EN để biết số nào là camera ngoại tuyến. */
    private fun offlineCameras(step: Int, mark: String, tooltip: String): List<Int> {
        val rest = tooltip.replace(Regex(Regex.escape(mark) + """(/\d{4})?"""), "").replace(UPTIME, "")
        val counts = Regex("""\d+""").findAll(rest).map { it.value.toInt() }.toList()
        assertTrue(counts.isNotEmpty(), "Bước $step: Tooltip thiếu số camera có lúc ngoại tuyến")
        return counts
    }

    private fun assertDashboardReload() {
        val selected = dashboard.selectedPeriod()
        val range = when (selected) {
            DashboardPage.WEEK -> DashboardApiClient.Range.WEEK
            DashboardPage.MONTHS -> DashboardApiClient.Range.SIX_MONTHS
            fixture(9, "SF_DASH_30_DAYS_EN", "Cần nhãn 30 ngày") -> DashboardApiClient.Range.MONTH
            else -> blocked(9, "Chưa chốt API cho khoảng đang chọn")
        }
        clearNetwork()
        val result = dashboard.reloadOverview(DashboardApiClient.PATH)
        expectRange(9, range)
        assertEquals(200, result.status, "Bước 9: F5 phải gọi GET /api/dashboard 200")
        assertTrue(apiCalls().none { it.status in 400..599 }, "Bước 9: API lỗi")
    }

    private fun assertUnauthorized(step: Int, token: String?) {
        val result = DashboardApiClient(token).use { it.overview() }
        assertEquals(401, result.status, "Bước $step: GET /api/dashboard")
        assertFalse(DashboardSpec.includesDashboardData(result), "Bước $step: Body lỗi chứa dữ liệu Dashboard")
    }

    private fun assertEmptyCharts(step: Int, labels: List<String>) {
        Panel.entries.filter { it != Panel.LIVE }.forEach { item ->
            assertTrue(dashboard.waitUntil { dashboard.chartDates(item) == labels }, "Bước $step: sai mốc ${item.en}")
            assertTrue(dashboard.chartIsEmpty(item), "Bước $step: dữ liệu giả hoặc tràn khối ${item.en}")
        }
    }

    private fun verifyEmptyApi() {
        val result = response(7)
        assertEquals(DashboardSpec.Totals(0, 0, 0), totals(result, 7), "Bước 7: KPI rỗng")
        assertEquals(0 to 0, DashboardSpec.pigCounts(result), "Bước 7: Không có số heo")
        assertEquals(emptyList<Any>(), DashboardSpec.pigHistory(result), "Bước 7: Không có phiên heo")
        assertTrue(live(result, 7).isEmpty() && trend(result, 7).size == 7 && trend(result, 7).all { it.total == 0 },
            "Bước 7: Live và xu thế rỗng")
        assertEquals(mapOf("online" to 0, "offline" to 0), DashboardSpec.cameraHealth(result), "Bước 7: Số camera rỗng")
    }

    private fun wordSeeds(prefix: String) = arrayOf(event("$prefix 1"), event("$prefix 2", HIGH))

    private fun labels(vi: Boolean, seeds: List<com.nextrobotics.swinefarm.data.model.EventPayload>) {
        val boxLabels = if (vi) DashboardPage.LABELS_VI else DashboardPage.LABELS
        val shift = if (vi) 1 else 0
        assertEquals(DashboardPage.TITLE, layout.titleText(), "Bước ${1 + 2 * shift}: Tiêu đề")
        assertTrue(dashboard.subtitle(vi), "Bước ${1 + 2 * shift}: Phụ đề")
        assertTrue(dashboard.metricBoxes(allLabels(vi)).all { it != null }, "Bước 4: Thiếu ô số liệu")
        assertEquals(if (vi) "7 ngày" else DashboardPage.WEEK, dashboard.selectedPeriod(), "Bước 5: Mặc định")
        assertTrue(dashboard.metricHasNote(boxLabels[2], if (vi) "7 ngày qua" else "last 7 days") &&
            dashboard.metricHasNote(boxLabels[3], if (vi) "Nhập / Xuất" else "In / Out"), "Bước ${2 + 2 * shift}: Dòng phụ box")
        assertTrue(dashboard.panelBoxes(vi).all { it != null }, "Bước ${3 + 2 * shift}: Tiêu đề các khối")
        val liveStep = if (vi) 5 else 4
        assertTrue(dashboard.liveCount(vi) != null && dashboard.sectionHas(
            Panel.LIVE, if (vi) DashboardPage.DETAILS_VI else DashboardPage.DETAILS, vi,
        ), "Bước $liveStep: Tiêu đề, dòng đếm và link Live")
        if (!vi) assertTrue(dashboard.liveDotColor().isRed, "Bước 4: Thiếu chấm đỏ")
        seeds.forEach { seed ->
            val line = present(dashboard.liveRow(seed.detectedObject, vi), "Bước ${5 + shift}: Tên event bị đổi hoặc biến mất")
            val severity = if (vi) {
                if (seed.severity == CRITICAL) "Nghiêm trọng" else "Cao"
            } else seed.severity
            assertTrue(severity in line.lines && (if (vi) "Mới" else NEW) in line.lines, "Bước ${5 + shift}: Nhãn mức và trạng thái")
        }
        val cameraLabels = if (vi) setOf("Trực tuyến", "Ngoại tuyến") else setOf("Online", "Offline")
        assertEquals(cameraLabels, dashboard.cameraLegend(vi).map { it.label }.toSet(), "Bước ${6 + shift}: Chú thích biểu đồ camera")

        val pigLabels = if (vi) listOf("Nhập", "Xuất") else listOf("In", "Out")
        if (dashboard.pigBarCount() == 0 && !vi) blocked(7, "Dev chuẩn bị ít nhất một phiên đếm đã lưu")
        assertTrue(pigLabels.all { dashboard.sectionHas(Panel.PIG, it, vi) }, "Bước ${7 + shift}: Chú thích biểu đồ heo")
    }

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
        private val UPTIME = Regex("""(?<![\d.,])(\d{1,3}\.\d)%""")
        private const val CAMERA_MENU = "Camera Management"
        private const val WALL_MENU = "Camera Wall"
        private const val IDLE_NETWORK_MS = 10_000
        private const val INVALID_TOKEN = "abc.invalid.token"
        private val INVALID_METRICS = setOf("0", "0 / 0", "NaN", "undefined")
        private val VI_COPY = DashboardPage.LABELS_VI + DashboardPage.SUBTITLE_VI + DashboardPage.DETAILS_VI +
            Panel.entries.map { it.vi } + listOf("7 ngày qua", "Sự kiện vi phạm", "Trực tiếp", "Trực tuyến", "Ngoại tuyến", "10 lần gần nhất")
    }
}
