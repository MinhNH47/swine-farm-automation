package com.nextrobotics.swinefarm.tests.edge

import com.nextrobotics.swinefarm.api.client.EdgeSystemApiClient
import com.nextrobotics.swinefarm.api.spec.EdgeSystemSpec
import com.nextrobotics.swinefarm.core.base.UiLanguage
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.pages.common.LoginPage
import com.nextrobotics.swinefarm.pages.common.EdgeDevicesPage
import com.nextrobotics.swinefarm.pages.common.EdgeDevicesPage.Metric
import com.nextrobotics.swinefarm.pages.common.EdgeDevicesPage.Tab
import com.nextrobotics.swinefarm.pages.common.EdgeServicesPage
import com.nextrobotics.swinefarm.tests.support.below
import com.nextrobotics.swinefarm.tests.support.leftOf
import com.nextrobotics.swinefarm.tests.support.near
import com.nextrobotics.swinefarm.tests.support.sameBox
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import java.math.BigDecimal
import java.math.RoundingMode

class EdgeOverviewTest : EdgeScenario() {
    @Test
    @Tag("TCEDG_001")
    @Tag("HappyCase")
    @DisplayName("TCEDG_001 — Bố cục và nội dung Overview tiếng Anh")
    fun TCEDG_001() {
        openOverview()
        assertAdminMenu(1)
        val header = edge.header()
        assertEquals(EdgeDevicesPage.MENU_EN, header.title, "Bước 2: tiêu đề EN")
        assertEquals(REFRESH_EN, header.refresh, "Bước 2: nút Refresh")
        assertTrue(header.subtitle.matches(SUBTITLE_EN), "Bước 2: phụ đề EN kèm tên máy Edge")
        assertTrue(header.updated.startsWith(UPDATED_EN) && edge.updatedTime() != null && header.hasRefreshBorder,
            "Bước 2: nhãn giờ cập nhật và nút Refresh có viền")
        verifyHeaderPosition()
        assertEquals(Tab.entries.map { it.en }, edge.tabLabels(), "Bước 3: đúng ba tab theo thứ tự")
        assertTrue(edge.tabsHaveIcons(), "Bước 3: ba tab có icon")

        assertEquals(INFO_EN, edge.infoTitle(), "Bước 4: tiêu đề Edge information")
        assertEquals(INFO_LABELS_EN, edge.infoLabels(), "Bước 4: đủ bảy mục và đúng thứ tự")
        val (first, second) = edge.infoBoxes().chunked(4)
        assertTrue(first.zipWithNext().all { (a, b) -> leftOf(a, b) } &&
            second.zipWithNext().all { (a, b) -> leftOf(a, b) } &&
            second.zip(first).all { (a, b) -> below(a, b) }, "Bước 4: thông tin xếp bốn cột, hai hàng")
        assertEquals(Metric.entries.map { it.en }, edge.metricLabels(), "Bước 5: đúng sáu ô theo thứ tự")
        assertTrue(edge.metricBoxes().zipWithNext().all { (a, b) -> leftOf(a, b) }, "Bước 5: sáu ô cùng hàng")
        assertEquals(STOPPED_EN, edge.stoppedTitle(), "Bước 6: tiêu đề khối dịch vụ không chạy")
        assertTrue(edge.viewAllServicesVisible(vi = false), "Bước 6: có View all services")
        verifyAllRunning(6)
    }

    @Test
    @UiLanguage("vi")
    @Tag("TCEDG_002")
    @Tag("HappyCase")
    @DisplayName("TCEDG_002 — Nội dung và màu Tổng quan tiếng Việt")
    fun TCEDG_002() {
        openOverview(vi = true)
        assertTrue(EdgeServicesPage.MENU_VI in navBar.activeMenuNames(), "Bước 1: menu Thiết bị Edge được chọn")
        val header = edge.header()
        assertEquals(EdgeServicesPage.MENU_VI, header.title, "Bước 2: tiêu đề VI")
        verifyHeaderPosition()
        assertEquals(REFRESH_VI, header.refresh, "Bước 2: nút Làm mới")
        assertTrue(header.subtitle.matches(SUBTITLE_VI), "Bước 2: phụ đề VI kèm tên máy Edge")
        assertTrue(header.updated.matches(UPDATED_VI_FORMAT) && edge.updatedTime() != null && header.hasRefreshBorder,
            "Bước 2: Cập nhật lúc hh:mm:ss và nút Làm mới có viền")
        assertEquals(Tab.entries.map { it.vi }, edge.tabLabels(), "Bước 3: nhãn ba tab tiếng Việt")
        val overview = edge.tabStyle(Tab.OVERVIEW)
        assertColor(ACTIVE_BLUE, overview.text, "Bước 3: màu chữ tab Tổng quan")
        assertColor(ACTIVE_BLUE, overview.underline, "Bước 3: màu gạch dưới Tổng quan")
        assertTrue(overview.thickness > 0 && overview.lineStyle == "solid", "Bước 3: gạch dưới Tổng quan có nét liền với độ dày dương")
        assertTrue(listOf(Tab.SERVICES, Tab.RESOURCES).all {
            val style = edge.tabStyle(it)
            style.underline.a == 0 || style.thickness == 0.0 || style.lineStyle == "none"
        },
            "Bước 3: hai tab còn lại có gạch dưới trong suốt")
        assertEquals(INFO_VI, edge.infoTitle(), "Bước 4: tiêu đề Thông tin Edge")
        assertEquals(INFO_LABELS_VI, edge.infoLabels(), "Bước 4: bảy nhãn tiếng Việt")
        assertTrue(edge.infoValues().last().matches(UPTIME_VI), "Bước 4: uptime dạng ngày, giờ, phút")
        assertEquals(Metric.entries.map { it.vi }, edge.metricLabels(), "Bước 5: sáu nhãn tiếng Việt")
        assertEquals("0 không chạy", edge.metric(Metric.SERVICES).details, "Bước 5: dòng số dịch vụ không chạy")
        val deployment = edge.metric(Metric.DEPLOYMENT).details
        assertTrue(deployment.startsWith("Còn trống ") && storageValues(deployment).size == 2,
            "Bước 5: dòng Còn trống có dung lượng trống và tổng")
        assertEquals(STOPPED_VI, edge.stoppedTitle(), "Bước 5: tiêu đề Dịch vụ không chạy")
        assertTrue(edge.viewAllServicesVisible(vi = true), "Bước 5: có Xem tất cả dịch vụ")
        assertEquals("Tất cả 13 dịch vụ đang chạy", edge.stoppedMessage(), "Bước 5: thông báo toàn bộ dịch vụ đang chạy")

        val document = edge.documentIdentity()
        clearNetwork()
        navBar.clickLanguage("EN")
        verifyLanguage(vi = false)
        navBar.clickLanguage("VI")
        verifyLanguage(vi = true)
        apiCallsWithin()
        assertTrue(startedRequests().none { it.path.startsWith("/api") }, "Bước 6: đổi ngôn ngữ không gửi request API")
        assertTrue(documentRequests().isEmpty() && edge.documentIdentity() == document, "Bước 6: giữ nguyên tài liệu")
    }

    @Test
    @Tag("TCEDG_003")
    @Tag("HappyCase")
    @DisplayName("TCEDG_003 — Refresh cập nhật dữ liệu từng tab và thời điểm")
    fun TCEDG_003() {
        openOverview()
        val initial = updated(1)
        val subtitle = edge.header().subtitle
        val headerBoxes = edge.headerBoxes()
        waitSeconds(5)
        val refreshed = refreshTab(Tab.OVERVIEW, 2)
        assertTrue(elapsedClock(initial, refreshed) >= 5, "Bước 2: giờ tải mới sau G0 ít nhất 5 giây")
        assertTrue(clockDifference(refreshed, edge.browserClock()) <= 5, "Bước 2: giờ tải lệch đồng hồ máy test tối đa 5 giây")
        selectTab(Tab.SERVICES, 3)
        verifyCommonHeader(3, subtitle, headerBoxes)
        refreshTab(Tab.SERVICES, 4)
        selectTab(Tab.RESOURCES, 5)
        verifyCommonHeader(5, subtitle, headerBoxes)
        refreshTab(Tab.RESOURCES, 5)
    }

    @Test
    @Tag("TCEDG_004")
    @Tag("AccuracyAcceptanceCase")
    @DisplayName("TCEDG_004 — Thông tin máy Edge khớp dữ liệu máy thật")
    fun TCEDG_004() {
        openOverview()
        assertEquals(INFO_LABELS_EN, edge.infoLabels(), "Bước 1: có đúng bảy mục thông tin")
        val values = edge.infoValues()
        assertTrue(values.none { it in EMPTY_VALUES }, "Bước 1: cả bảy mục có dữ liệu")
        val (hostname, ip, hardware, gpu, software) = values
        val os = values[5]
        val uptime = values[6]
        assertTrue(hardware.matches(HARDWARE) && gpu.matches(GPU_DETAIL) && os.matches(OS_DETAIL) && uptime.matches(UPTIME_EN),
            "Bước 2: định dạng Hardware, GPU, Operating system và Host uptime")

        val reference = reference(3)
        val expectedHostname = referenceText(reference, "hostname", 3)
        val expectedIp = referenceText(reference, "lanIp", 3)
        assertTrue(hostname == expectedHostname && ip == expectedIp,
            "Bước 3: hostname và IPv4 LAN khớp lệnh trên máy Edge")
        val cpu = referenceText(reference, "cpu", 4)
        assertTrue(hardware.substringBefore(" · ") == cpu, "Bước 4: Hardware khớp tên CPU")
        val ram = HARDWARE.find(hardware)?.groupValues?.get(1)?.toDoubleOrNull()
        assertNotNull(ram, "Bước 4: có tổng GB RAM")
        assertEquals(referenceNumber(reference, "ramGb", 4), ram, 1.0, "Bước 4: tổng RAM lệch không quá 1 GB")
        val expectedGpu = referenceText(reference, "gpu", 4)
        val driver = referenceText(reference, "driver", 4)
        assertTrue(gpu == "$expectedGpu · driver $driver", "Bước 4: tên GPU và driver khớp nvidia-smi")
        val expectedOs = referenceText(reference, "os", 5)
        val docker = referenceText(reference, "docker", 5)
        assertTrue(os == "$expectedOs · Docker $docker", "Bước 5: hệ điều hành và Docker khớp máy Edge")
        val days = UPTIME_EN.find(uptime)?.groupValues?.get(1)?.toDoubleOrNull()
        assertNotNull(days, "Bước 5: có số ngày uptime")
        assertEquals(referenceNumber(reference, "uptimeDays", 5), days, "Bước 5: số ngày khớp uptime -p")
        val version = referenceText(reference, "version", 6)
        val commit = referenceText(reference, "commit", 6)
        assertTrue(software.contains(version) && software.contains(commit),
            "Bước 6: phiên bản và mã commit khớp bản bàn giao")
    }

    @Test
    @Tag("TCEDG_005")
    @Tag("AccuracyAcceptanceCase")
    @DisplayName("TCEDG_005 — Sáu ô Overview khớp số đo trên máy Edge")
    fun TCEDG_005() {
        openOverview()
        refreshTab(Tab.OVERVIEW, 1)
        val gauges = Metric.entries.associateWith(edge::metric)
        assertTrue(gauges.values.all { it.value !in EMPTY_VALUES && it.details !in EMPTY_VALUES },
            "Bước 1: sáu ô có số và dòng phụ")
        Metric.entries.drop(1).forEach {
            val gauge = gauges.getValue(it)
            percent(gauge.value, 1)
            assertTrue(gauge.hasBar, "Bước 1: ${it.en} có thanh")
        }
        val reference = reference(2)
        val running = referenceNumber(reference, "running", 2).toInt()
        val count = gauges.getValue(Metric.SERVICES)
        assertEquals("$running/13", count.value, "Bước 2: số dịch vụ khớp docker ps")
        assertEquals("${13 - running} not running", count.details, "Bước 2: số dịch vụ không chạy")
        assertTrue(gauges.getValue(Metric.CPU).details == referenceText(reference, "cpu", 3), "Bước 3: CPU khớp lscpu")
        val ram = gauges.getValue(Metric.RAM)
        verifyStoragePair(ram.details, reference, "ramUsedGb", "ramTotalGb", 1.0, 3)
        val (ramUsed, ramTotal) = storageValues(ram.details)
        assertTrue(ramTotal > 0, "Bước 3: tổng dung lượng RAM dương")
        val ramPercent = percent(ram.value, 3)
        val roundedRamPercent = BigDecimal.valueOf(ramUsed).multiply(BigDecimal.valueOf(100))
            .divide(BigDecimal.valueOf(ramTotal), 1, RoundingMode.HALF_UP).toDouble()
        assertEquals(roundedRamPercent, ramPercent, "Bước 3: tỉ lệ RAM làm tròn một chữ số thập phân")
        val gpu = gauges.getValue(Metric.GPU)
        assertTrue(gpu.details.startsWith("VRAM "), "Bước 4: dòng VRAM")
        verifyStoragePair(gpu.details, reference, "vramUsedGb", "vramTotalGb", 1.0, 4)
        for ((metric, prefix) in listOf(Metric.DEPLOYMENT to "deployment", Metric.RAID to "raid")) {
            val disk = gauges.getValue(metric)
            assertTrue(disk.details.startsWith("Free "), "Bước 5: dòng Free của ${metric.en}")
            verifyStoragePair(disk.details, reference, "${prefix}FreeGb", "${prefix}TotalGb", 1.0, 5)
            assertEquals(referenceNumber(reference, "${prefix}Percent", 5), percent(disk.value, 5), 1.0,
                "Bước 5: phần trăm dùng của ${metric.en} khớp df")
        }
        repeat(2) {
            waitSeconds(10)
            refreshTab(Tab.OVERVIEW, 6)
            percent(edge.metric(Metric.CPU).value, 6)
        }
    }

    @Test
    @Tag("TCEDG_009")
    @Tag("E2ECase")
    @DisplayName("TCEDG_009 — Dịch vụ dừng trên Overview và quy trình bật lại")
    fun TCEDG_009() {
        openOverview()
        verifyAllRunning(1)
        assertTrue(edge.stoppedListIsEmpty(), "Bước 1: khối không có dòng dịch vụ")
        val start = requireConfig("SF_EDGE_START_EN")
        val stopped = requireConfig("SF_EDGE_STOPPED_EN")
        val exit = exitCode()
        val stop = stopPpe(2, FINISHED_AT)
        refreshTab(Tab.OVERVIEW, 3)
        val shown = edge.stoppedText()
        assertTrue(edge.stoppedCount() == "1" && listOf(PPE, PPE_ID, stopped, start).all { it in shown },
            "Bước 3: nhãn số 1, trạng thái đã dừng, tên và mã container PPE, nút khởi động")
        val detail = shown.lines().firstOrNull { STOP_CLOCK.containsMatchIn(it) }.orEmpty()
        assertTrue(exit.containsMatchIn(detail), "Bước 3: dòng chi tiết có giờ dừng và mã thoát")
        if (stop.isLate) block("Bước 3 giờ dừng được ghi muộn nên chưa đối chiếu được với giờ trên web")
        else assertTrue(CLOCK_MINUTES.format(stop.writtenOnEdge) in detail, "Bước 3: giờ dừng khớp giờ đã ghi")
        assertColor("#FEF3C6", edge.stoppedBadgeColor(), "Bước 4: nền nhãn số")
        assertColor("#155DFC", edge.stoppedActionColor(start), "Bước 4: nền nút khởi động")
        openWithin(Tab.SERVICES, 5) { edge.viewServices() }
        selectTab(Tab.OVERVIEW, 6)
        edge.clickStoppedAction(start)
        confirmPpe(6, start, typed = 7)
        assertTrue(waitForState(RESTART_LIMIT, ppe::restored), "Bước 8: PPE chạy lại trong 60 giây")
        refreshTab(Tab.OVERVIEW, 8)
        verifyAllRunning(8)
        finishWithBlockers()
    }

    private fun verifyHeaderPosition() {
        val (titleGroup, updateGroup) = edge.headerGroupBoxes()
        assertTrue(leftOf(titleGroup, updateGroup), "Bước 2: thời điểm và nút làm mới ở bên phải tiêu đề")
    }

    private fun verifyLanguage(vi: Boolean) {
        assertTrue(edge.waitUntil { edge.viewAllServicesVisible(vi) }, "Bước 6: liên kết xem tất cả dịch vụ đổi ngôn ngữ")
        val title = if (vi) EdgeServicesPage.MENU_VI else EdgeDevicesPage.MENU_EN
        assertTrue(edge.waitUntil { edge.header().title == title }, "Bước 6: tiêu đề đổi theo ngôn ngữ")
        val header = edge.header()
        assertTrue(
            header.subtitle.matches(if (vi) SUBTITLE_VI else SUBTITLE_EN) &&
                header.updated.startsWith(if (vi) UPDATED_VI else UPDATED_EN) &&
                header.refresh == if (vi) REFRESH_VI else REFRESH_EN,
            "Bước 6: phụ đề, thời điểm và nhãn nút Refresh đổi theo ngôn ngữ",
        )
        assertEquals(Tab.entries.map { if (vi) it.vi else it.en }, edge.tabLabels(), "Bước 6: nhãn ba tab đổi")
        assertEquals(if (vi) INFO_VI else INFO_EN, edge.infoTitle(), "Bước 6: tiêu đề khối thông tin đổi")
        assertEquals(if (vi) INFO_LABELS_VI else INFO_LABELS_EN, edge.infoLabels(), "Bước 6: nhãn thông tin Edge đổi")
        assertEquals(Metric.entries.map { if (vi) it.vi else it.en }, edge.metricLabels(), "Bước 6: nhãn sáu ô số liệu đổi")
        assertEquals(if (vi) STOPPED_VI else STOPPED_EN, edge.stoppedTitle(), "Bước 6: tiêu đề khối dịch vụ không chạy đổi")
        assertEquals(if (vi) "Tất cả 13 dịch vụ đang chạy" else "All 13 services are running", edge.stoppedMessage(),
            "Bước 6: dòng thông báo trạng thái dịch vụ đổi")
    }

    private fun verifyCommonHeader(step: Int, expectedSubtitle: String, boxes: List<com.microsoft.playwright.options.BoundingBox?>) {
        val header = edge.header()
        assertTrue(expectedSubtitle == header.subtitle, "Bước $step: phụ đề giữ nguyên")
        assertTrue(header.updated.startsWith(UPDATED_EN) && edge.updatedTime() != null && header.hasRefreshBorder,
            "Bước $step: giữ cấu trúc đầu trang")
        assertTrue(boxes.zip(edge.headerBoxes()).withIndex().all { (index, pair) ->
            val (first, second) = pair
            if (index == 2) first != null && second != null &&
                near(first.x + first.width, second.x + second.width) && near(first.y, second.y)
            else sameBox(first, second)
        },
            "Bước $step: bố cục đầu trang giữ vị trí")
    }

    private fun verifyStoragePair(text: String, reference: EdgeReference, usedField: String, totalField: String, tolerance: Double, step: Int) {
        val sizes = storageValues(text)
        assertEquals(2, sizes.size, "Bước $step: có hai giá trị dung lượng")
        assertEquals(referenceNumber(reference, usedField, step), sizes[0], tolerance, "Bước $step: giá trị thứ nhất khớp máy Edge")
        assertEquals(referenceNumber(reference, totalField, step), sizes[1], tolerance, "Bước $step: tổng dung lượng khớp máy Edge")
    }

    private data class OverviewSnapshot(val time: String, val values: List<String>, val info: List<String>, val stopped: String)

    private fun loaded(step: Int, checkHost: Boolean = true): OverviewSnapshot {
        assertTrue(edge.overviewDataVisible(), "Bước $step: đủ ba khối dữ liệu")
        val header = edge.header()
        if (checkHost) assertTrue(header.subtitle.matches(SUBTITLE_VI), "Bước $step: phụ đề có tên máy")
        assertTrue(header.updated.matches(UPDATED_VI_FORMAT) && edge.updatedTime() != null, "Bước $step: giờ tải")
        val values = Metric.entries.map { edge.metric(it).value }
        assertTrue(edge.metricLabels().size == 6 && values.all { it.isNotBlank() && "NaN" !in it },
            "Bước $step: sáu ô số liệu")
        assertTrue(edge.infoTitle() == INFO_VI && edge.infoValues().size == 7 &&
            edge.stoppedTitle() == STOPPED_VI && edge.stoppedCount() == "0", "Bước $step: thông tin máy và dịch vụ")
        return OverviewSnapshot(header.updated, values, edge.infoValues(), edge.stoppedText())
    }

    private fun emptyHeader(step: Int) {
        val header = edge.header()
        assertEquals("Giám sát và bảo trì máy Edge — dịch vụ, tài nguyên", header.subtitle, "Bước $step: chưa có tên máy")
        assertEquals("Cập nhật lúc —", header.updated, "Bước $step: chưa có giờ")
        assertTrue(edge.noOverviewValues(), "Bước $step: không có số liệu giả")
    }

    private fun responseSeen(status: Int) = apiCalls().any {
        it.method == "GET" && it.path == EdgeSystemApiClient.OVERVIEW && it.status == status
    }

    private fun recovered(step: Int, timeout: Int, prior: String? = null): OverviewSnapshot {
        assertTrue(edge.waitUntil(timeout) {
            responseSeen(200) && !edge.overviewError() && edge.overviewDataVisible() &&
                edge.updatedTime() != null && edge.header().updated != prior
        }, "Bước $step: GET 200 và dữ liệu mới trong $timeout ms")
        return loaded(step)
    }

    @Test
    @UiLanguage("vi")
    @Tag("TCEDG_006")
    @Tag("EdgeCase")
    @DisplayName("TCEDG_006 — Khung chờ lần tải đầu của Tổng quan và chữ dành cho trình đọc màn hình")
    fun TCEDG_006() {
        openOverview(vi = true)
        clearNetwork()
        edge.duringSlowReload {
            assertTrue(startedRequests().any { it.path == EdgeSystemApiClient.OVERVIEW && it.method == "GET" } &&
                !responseSeen(200), "Bước 2: request Tổng quan đang chờ")
            assertTrue(edge.waitUntil { edge.graySkeletons() }, "Bước 3: khung xám chờ tải")
            emptyHeader(4)
            assertTrue(edge.loadingTextHidden(), "Bước 5: chữ đang tải chỉ dành cho trình đọc màn hình")
        }
        val result = recovered(6, 10_000)
        assertTrue(edge.skeletonsGone(), "Bước 6: khung chờ biến mất")
        assertTrue(result == loaded(7), "Bước 7: bỏ độ trễ giữ nguyên dữ liệu")
    }

    private fun errorCard(step: Int, status: Int, prior: OverviewSnapshot? = null): String {
        assertTrue(edge.waitUntil(10_000) { responseSeen(status) && edge.overviewError() },
            "Bước $step: GET Tổng quan gặp lỗi và có hộp lỗi")
        assertTrue(edge.redErrorCard(), "Bước $step: hộp đỏ có icon, tiêu đề và Thử lại")
        if (prior != null) assertTrue(prior == loaded(step, checkHost = false), "Bước $step: giữ dữ liệu và giờ tải")
        val detail = edge.overviewErrorDetail()
        assertNotNull(detail, "Bước $step: có dòng chi tiết lỗi")
        if (status == -1) assertTrue(detail.startsWith("Lỗi mạng hoặc kết nối · ") &&
            detail.substringAfter("·").isNotBlank(), "Bước $step: chi tiết lỗi mạng")
        return detail
    }

    @Test
    @UiLanguage("vi")
    @Tag("TCEDG_007")
    @Tag("RecoveryCase")
    @DisplayName("TCEDG_007 — Giữ dữ liệu cũ khi mất mạng, tự phục hồi trong 10 giây khi có mạng lại")
    fun TCEDG_007() {
        openOverview(vi = true)
        val prior = loaded(1)
        clearNetwork()
        edge.blockOverview()
        try {
            errorCard(3, -1, prior)
            clearNetwork()
            edge.retryOverview()
            errorCard(6, -1, prior)
        } finally {
            edge.unblockOverview()
        }
        recovered(7, 10_000, prior.time)
        edge.blockOverview()
        try {
            assertTrue(edge.clearOverviewSession(), "Bước 8: xóa Session Storage")
            clearNetwork()
            edge.reload()
            errorCard(9, -1)
            emptyHeader(9)
        } finally {
            edge.unblockOverview()
        }
        clearNetwork()
        edge.retryOverview()
        val result = recovered(10, 5_000)
        assertTrue(result == loaded(11), "Bước 11: dữ liệu vẫn hiện")
    }

    @Test
    @UiLanguage("vi")
    @Tag("TCEDG_008")
    @Tag("NegativeCase")
    @DisplayName("TCEDG_008 — Chi tiết lỗi 500, 403 và đăng nhập lại từ Tổng quan khi phiên sai")
    fun TCEDG_008() {
        openOverview(vi = true)
        val before = loaded(1)
        val token = loginPage.storedSessionToken()
        assertNotNull(token, "Bước 1: đã đăng nhập")
        requireIsolated(2)
        if (overviewStatus() != 200) blocked(2, "cần $OVERVIEW_API trả 200 trước khi giả lập lỗi")
        // Đã xác nhận đổi thì phải nhờ trả lại, vì API có thể đổi chậm hơn giờ ghi
        var mocked = false
        restoreByOperator("OVERVIEW_RESTORED", "Bảo đảm $OVERVIEW_API trả dữ liệu bình thường.",
            { mocked || overviewStatus() != 200 }) { overviewStatus() == 200 }
        clearNetwork()
        val broken = operate(2, "OVERVIEW_500", listOf("Cho $OVERVIEW_API trả 500.", MOCK_TIME), ::overviewStatus, FirstSeen { edge.overviewError() }) { mocked = true }
        assertShown(2, broken, 10, "tab hiện hộp lỗi")
        val detail = errorCard(2, 500, before)
        val response = EdgeSystemApiClient(token).use { it.overview() }
        assertEquals(500, response.status, "Bước 3: API mô phỏng lỗi 500")
        val message = EdgeSystemSpec.errorMessage(response)
        assertTrue(!message.isNullOrBlank() && detail == "HTTP 500 · $message", "Bước 3: dòng lỗi khớp API")
        clearNetwork()
        val refused = operate(4, "OVERVIEW_403", listOf("Cho $OVERVIEW_API trả 403.", MOCK_TIME), ::overviewStatus,
            FirstSeen { edge.overviewErrorDetail() == FORBIDDEN_DETAIL })
        assertShown(4, refused, 10, "dòng chi tiết đúng nội dung lỗi 403")
        errorCard(4, 403, before)
        clearNetwork()
        val normal = operate(5, "OVERVIEW_NORMAL", listOf("Cho $OVERVIEW_API trả dữ liệu bình thường.", MOCK_TIME), ::overviewStatus,
            FirstSeen { !edge.overviewError() && edge.overviewDataVisible() })
        assertShown(5, normal, 10, "hộp lỗi tự mất, tab hiện lại dữ liệu")
        recovered(5, 10_000, before.time)
        mocked = false
        clearNetwork()
        edge.setLocalStorageItem("cpf_token", INVALID_TOKEN)
        var errorShown = false
        assertTrue(edge.waitUntil(10_000) {
            if (edge.overviewError()) errorShown = true
            responseSeen(401) && edge.currentPath() == LoginPage.PATH
        } && !errorShown && loginPage.waitForForm(), "Bước 6: 401 về đăng nhập, không có hộp lỗi")
        clearNetwork()
        assertTrue(loginPage.loginAndWait(credentialsOf(Role.SYSTEM_ADMIN), 10_000), "Bước 7: rời biểu mẫu đăng nhập")
        assertTrue(edge.waitForTab(Tab.OVERVIEW), "Bước 7: đăng nhập lại về Tổng quan")
        assertTrue(loginPage.hasNonBlankStoredToken() && loginPage.storedSessionToken() != token &&
            loginPage.storedSessionToken() != INVALID_TOKEN, "Bước 7: token mới")
        recovered(7, 10_000)
        finishWithBlockers()
    }

    companion object {
        private const val INFO_EN = "Edge information"
        private const val INFO_VI = "Thông tin Edge"
        private const val STOPPED_EN = "Services not running"
        private const val STOPPED_VI = "Dịch vụ không chạy"
        private const val REFRESH_EN = "Refresh"
        private const val REFRESH_VI = "Làm mới"
        private const val INVALID_TOKEN = "token-sai"
        private const val UPDATED_EN = "Updated at "
        private const val UPDATED_VI = "Cập nhật lúc "
        private val UPDATED_VI_FORMAT = Regex("""Cập nhật lúc \d{2}:\d{2}:\d{2}""")
        private const val ACTIVE_BLUE = "#155DFC"
        private val INFO_LABELS_EN = listOf("Hostname", "LAN IP", "Hardware", "GPU", "Software version", "Operating system", "Host uptime")
        private val INFO_LABELS_VI = listOf("Tên máy", "IP LAN", "Phần cứng", "GPU", "Phiên bản phần mềm", "Hệ điều hành", "Máy hoạt động")
        private val SUBTITLE_EN = Regex("Monitor and maintain Edge .+ — services, resources")
        private val SUBTITLE_VI = Regex("Giám sát và bảo trì máy Edge .+ — dịch vụ, tài nguyên")
        private val UPTIME_VI = Regex("""\d+ ngày \d+ giờ \d+ phút""")
        private val UPTIME_EN = Regex("""(\d+)d \d+h \d+m""")
        private val HARDWARE = Regex(""".+ · (\d+(?:\.\d+)?) GB RAM""")
        private val GPU_DETAIL = Regex(".+ · driver .+")
        private val OS_DETAIL = Regex(".+ · Docker .+")
        private const val OVERVIEW_API = "GET ${EdgeSystemApiClient.OVERVIEW}"
        private const val MOCK_TIME = "Giờ cần ghi: lúc bắt đầu áp dụng."
        private const val FORBIDDEN_DETAIL = "HTTP 403 · Bạn không có quyền thực hiện thao tác này."
        private val STOP_CLOCK = Regex("""\b\d{2}:\d{2}\b""")
    }
}

internal fun storageValues(text: String): List<Double> =
    STORAGE.findAll(text).map { match ->
        val amount = match.groupValues[1].replace(',', '.').toDouble()
        if (match.groupValues[2] == "TB") amount * 1024 else amount
    }.toList()

private val STORAGE = Regex("""(\d+(?:[.,]\d+)?)\s+(GB|TB)\b""")
