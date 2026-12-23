package com.nextrobotics.swinefarm.tests.wall

import com.microsoft.playwright.options.BoundingBox
import com.nextrobotics.swinefarm.api.client.CameraApiClient
import com.nextrobotics.swinefarm.api.client.DashboardApiClient
import com.nextrobotics.swinefarm.api.spec.CameraListSpec
import com.nextrobotics.swinefarm.api.spec.CameraListSpec.Camera
import com.nextrobotics.swinefarm.api.spec.CameraListSpec.WallCamera
import com.nextrobotics.swinefarm.api.spec.DashboardSpec
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.utils.CssColor.Rgba
import com.nextrobotics.swinefarm.core.utils.NetworkRecorder.RequestStart
import com.nextrobotics.swinefarm.core.utils.TimeText
import com.nextrobotics.swinefarm.pages.camera.CameraManagementPage
import com.nextrobotics.swinefarm.pages.camera.CameraWallPage
import com.nextrobotics.swinefarm.pages.camera.CameraWallPage.Mode
import com.nextrobotics.swinefarm.pages.common.DashboardPage
import com.nextrobotics.swinefarm.tests.support.AppTest
import com.nextrobotics.swinefarm.tests.support.below
import com.nextrobotics.swinefarm.tests.support.leftOf
import com.nextrobotics.swinefarm.tests.support.near
import com.nextrobotics.swinefarm.tests.support.sameRow
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assumptions.abort
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import java.time.Instant
import java.time.LocalTime
import kotlin.math.abs

@Tag("TCWALL")
@Execution(ExecutionMode.SAME_THREAD)
class CameraWallTest : AppTest() {
    override val captureSessionArtifacts = false

    private val wall = CameraWallPage()
    private val management = CameraManagementPage()
    private val dashboard = DashboardPage()

    private data class Fixture(val online: Camera, val offline: Camera, val cameras: List<WallCamera>)
    private data class Counts(val total: Int, val online: Int, val alerts: Int, val offline: Int)

    @Test
    @Tag("TCWALL_001") @Tag("HappyCase")
    @DisplayName("TCWALL_001 — Kiểm bố cục và số ô Camera Wall dạng lưới")
    fun TCWALL_001() {
        val fixture = prepare()
        assertAdminMenu(1)
        val openedAt = System.nanoTime()
        navBar.clickMenu(CameraWallPage.TITLE_EN, settleMs = LIMIT_MS)
        assertTrue(within(openedAt) {
            wall.currentPath() == CameraWallPage.PATH &&
                navBar.menuBackground(CameraWallPage.TITLE_EN).matches(SIDEBAR_BLUE)
        }, "Bước 1: Trong 10 giây phải mở /camera-wall và mục sidebar có nền #155DFC")

        val subtitle = config(2, EN_SUBTITLE, "Dev xác nhận nguyên văn phụ đề EN")
        assertTrue(wall.waitUntil { wall.headingVisible() }, "Bước 2: Có tiêu đề Camera Wall")
        assertEquals(subtitle, wall.subtitle(), "Bước 2: Phụ đề EN")
        assertEquals(ALL, wall.selectedFilter(), "Bước 2: Bộ lọc mặc định")
        assertEquals(1, wall.filterCount(), "Bước 2: Chỉ có bộ lọc camera")
        assertEquals(2, wall.modeControlCount(), "Bước 2: Nhóm có hai nút Grid và List")
        assertColor(WHITE, wall.modeStyle(Mode.GRID).selected, "Bước 2: Grid đang chọn")
        assertTrue(below(wall.subtitleBox(), wall.titleBox()) && leftOf(wall.titleBox(), wall.filterBox()) &&
            sameRow(wall.filterBox(), wall.modeGroupBox()) && leftOf(wall.filterBox(), wall.modeGroupBox()),
            "Bước 2: Tiêu đề và phụ đề ở trái, dropdown và nhóm nút ở phải cùng hàng")

        waitForGridData(3)
        val boxes = metrics(3)
        val boxBounds = wall.metrics().map { it.bounds }
        assertTrue(boxBounds.zipWithNext().all { (a, b) -> leftOf(a, b) }, "Bước 3: Bốn box cùng hàng, theo thứ tự trái sang phải")
        wall.metricColors().zip(METRIC_COLORS).forEachIndexed { index, (actual, expected) ->
            assertColor(expected, actual, "Bước 4: Màu số box ${METRICS_EN[index]}")
        }

        assertTrue(wall.waitUntil { wall.gridVisible() && wall.tileCount() > 0 }, "Bước 5: Lưới có ô camera")
        assertEquals(GRID_COLUMNS, wall.gridColumns(), "Bước 5: Lưới 1440×900 có bốn cột")
        assertGridGeometry(wall.gridBounds())
        wall.imageColors().forEachIndexed { index, color ->
            assertColor(IMAGE_BG, color, "Bước 5: Màu nền vùng hình ô ${index + 1}")
        }
        val expectedFooters = fixture.cameras.map { record ->
            listOfNotNull(record.camera.name, record.camera.zone)
        }.groupingBy { it }.eachCount()
        val footers = wall.gridFooters()
        assertEquals(expectedFooters, footers.map { it.lines }.groupingBy { it }.eachCount(),
            "Bước 5: Chân ô chỉ có tên camera và khu vực")
        assertTrue(footers.all { it.locationIcon }, "Bước 5: Mọi ô có icon vị trí")

        assertOnlineLayout(fixture.online, 6)
        assertTrue(CLOCK.matches(wall.tileClock(name(fixture.online), fixture.online.zone).orEmpty()),
            "Bước 6: Giờ của camera Online có dạng hh:mm:ss")
        assertColor(LOCATION_GRAY, wall.tileFooter(name(fixture.online), fixture.online.zone).locationColor,
            "Bước 6: Màu dòng khu vực")

        val statusField = config(7, STATUS_FIELD, "Dev xác nhận tên trường trạng thái từ GET /api/cameras")
        val result = cameraResponse(7)
        val records = cameras(result, 7, statusField)
        assertEquals(records.size, wall.tileCount(), "Bước 8: Số ô bằng số camera từ API")
        assertEquals(records.size, boxes.total, "Bước 8: Total Cameras bằng số camera từ API")
    }

    @Test
    @Tag("TCWALL_002") @Tag("HappyCase")
    @DisplayName("TCWALL_002 — Kiểm chữ tiếng Việt và đổi ngôn ngữ tại Camera Wall")
    fun TCWALL_002() {
        val fixture = prepare()
        openWall()
        val englishGrid = wall.visibleUiText()
        val observations = observeCurrentTab()
        switchLanguage(1, vi = true, observations)
        val viStrings = wall.visibleUiText().toMutableList()
        assertEquals(VI_SUBTITLE, wall.subtitle(), "Bước 2: Phụ đề tiếng Việt")
        metrics(2, vi = true)

        wall.openFilter()
        val filters = wall.filterLabels()
        viStrings += filters
        assertEquals(FILTERS_VI, filters, "Bước 3: Ba lựa chọn tiếng Việt đúng thứ tự")
        wall.closeFilter()

        val (online, offline) = fixture
        assertTile(online, 4)
        assertTile(offline, 4)
        assertEquals(LIVE_VI, wall.tileBadge(name(online), online.zone), "Bước 4: Nhãn ô Online")
        assertTrue(wall.tileBadgeDotVisible(name(online), online.zone), "Bước 4: Nhãn Trực tiếp có chấm")
        assertEquals(OFFLINE_VI, wall.tileBadge(name(offline), offline.zone), "Bước 4: Nhãn ô Offline")
        assertEquals(NO_SIGNAL_VI, wall.tileSignal(name(offline), offline.zone), "Bước 4: Ô Offline có thông báo tiếng Việt")

        wall.expandTile(name(online), online.zone)
        assertTrue(wall.waitUntil { wall.modalVisible() }, "Bước 5: Mở được khung xem lớn")
        val modalText = wall.modalText()
        viStrings += modalText + wall.modalControlLabels()
        assertTrue(modalText.containsAll(listOf(LIVE_VI, "${online.identity} • $LIVE_VI", CLOSE_HINT_VI)),
            "Bước 5: Khung xem lớn có nhãn trực tiếp, mã camera và hướng dẫn đóng")
        assertTrue(wall.modalBadgeDotVisible(LIVE_VI), "Bước 5: Nhãn Trực tiếp trong khung lớn có chấm")

        wall.closeModal()
        assertTrue(wall.waitUntil { !wall.modalVisible() }, "Bước 6: Esc đóng khung xem lớn")
        wall.selectMode(Mode.LIST)
        assertTrue(wall.tableVisible(), "Bước 6: Hiện bảng dạng danh sách")
        viStrings += wall.visibleUiText()

        assertEquals(HEADERS_VI, wall.tableHeaders(), "Bước 7: Tên và thứ tự cột")
        assertEquals(ONLINE_ROW_VI, rowStatus(online, 7), "Bước 7: Trạng thái camera Online")
        assertEquals(OFFLINE_ROW_VI, rowStatus(offline, 7), "Bước 7: Trạng thái camera Offline")

        switchLanguage(8, vi = false, observations)
        val englishTable = wall.tableHeaders()
        assertEquals(HEADERS_EN, englishTable, "Bước 8: Tên cột đổi sang EN")
        val englishList = wall.visibleUiText()
        switchLanguage(8, vi = true, observations)
        assertEquals(HEADERS_VI, wall.tableHeaders(), "Bước 8: Tên cột đổi lại sang VI")
        val allowedData = fixture.cameras.flatMap { listOfNotNull(it.camera.name, it.camera.identity) }.toSet()
        val leaked = englishLeftovers(viStrings + wall.visibleUiText(), englishGrid + englishList, allowedData)
        assertTrue(leaked.isEmpty(), "Bước 8: Nội dung VI còn ${leaked.size} chuỗi tiếng Anh ngoài tên, mã camera và thuật ngữ")
    }

    @Test
    @Tag("TCWALL_003") @Tag("HappyCase")
    @DisplayName("TCWALL_003 — Đối chiếu số camera giữa Camera Wall, Camera Management, Dashboard và API")
    fun TCWALL_003() {
        val fixture = prepare(statusStep = 2)
        openWall()
        val counts = metrics(1)
        assertEquals(counts.total, counts.online + counts.offline, "Bước 1: Total = Online + Offline")
        assertTrue(counts.alerts <= counts.online, "Bước 1: With Alerts không lớn hơn Online")

        val records = cameras(cameraResponse(2), 2)
        assertEquals(counts.total, records.size, "Bước 2: Tổng camera từ API")
        assertEquals(counts.online, records.count { it.camera.status == ONLINE }, "Bước 2: Số Online từ API")
        assertEquals(counts.offline, records.count { it.camera.status == OFFLINE }, "Bước 2: Số Offline từ API")
        assertTrue(records.all { it.alert != null }, "Bước 2: Trường alert của camera là boolean")
        assertEquals(counts.alerts, records.count { it.alert == true }, "Bước 2: Số With Alerts từ API")

        val response = DashboardApiClient(tokenOf()).use { it.overview() }
        assertEquals(200, response.status, "Bước 3: GET /api/dashboard trả 200")
        val apiTotals = DashboardSpec.cameraTotals(response)
        assertNotNull(apiTotals, "Bước 3: Thiếu activeCameras/offlineCameras dạng số. Trường camera thực tế: ${DashboardSpec.cameraTotalFields(response)}")
        assertEquals(counts.online, apiTotals.active, "Bước 3: Dashboard API activeCameras")
        assertEquals(counts.offline, apiTotals.offline, "Bước 3: Dashboard API offlineCameras")

        management.navigate(CameraManagementPage.PATH)
        val managedCamera = fixture.online.identity.orEmpty()
        assertTrue(management.waitUntil { management.hasCamera(managedCamera) && management.summary().size == 4 },
            "Bước 4: Camera Management có bảng và bốn box")
        val managed = management.summary().toMap()
        assertEquals(counts.total, managed[METRICS_EN[0]], "Bước 4: Box Total Cameras")
        assertEquals(counts.online, managed[ONLINE], "Bước 4: Box Online")
        assertEquals(counts.offline, managed[OFFLINE], "Bước 4: Box Offline")

        val dashboardNetwork = observeCurrentTab().network
        dashboardNetwork.clear()
        dashboard.navigate(DashboardPage.PATH)
        val labels = DashboardPage.LABELS.take(2)
        assertTrue(dashboard.waitUntil {
            dashboardNetwork.apiCalls().any { it.method == "GET" && it.path == DashboardApiClient.PATH && it.status == 200 } &&
                dashboard.metrics(labels).all { it != null }
        },
            "Bước 5: Dashboard có số tại Active Cameras và Offline Cameras")
        val numbers = dashboard.metrics(labels).map { it.orEmpty().replace(",", "").replace(WHITESPACE, "") }
        assertEquals("${counts.online}/${counts.total}", numbers[0], "Bước 5: Active Cameras có dạng Online / Total")
        assertEquals(counts.offline, numbers[1].toIntOrNull(), "Bước 5: Offline Cameras")

        assertTrue(records.all { it.camera.status in STATUSES }, "Bước 6: Toàn bộ camera chỉ có hai trạng thái Online, Offline")
    }

    @Test
    @Tag("TCWALL_004") @Tag("HappyCase")
    @DisplayName("TCWALL_004 — Lọc Offline Only, With Alerts và All Cameras qua hai chế độ")
    fun TCWALL_004() {
        val fixture = prepare(statusStep = 6)
        openWall()
        val counts = metrics(1)
        assertFilterChoices(1)

        wall.selectFilter(OFFLINE_ONLY)
        assertEquals(OFFLINE_ONLY, wall.selectedFilter(), "Bước 2: Đã chọn Offline Only")
        assertTrue(wall.gridVisible(), "Bước 2: Đang ở dạng lưới")
        assertEquals(counts.offline, wall.tileCount(), "Bước 2: Số ô bằng box Offline")
        assertTile(fixture.offline, 2)
        assertTrue(wall.gridStatusLabels().all { it == OFFLINE_BADGE }, "Bước 2: Mọi ô còn lại có nhãn OFFLINE")
        assertEquals(counts, metrics(2), "Bước 2: Bốn box giữ nguyên")

        wall.selectMode(Mode.LIST)
        assertTrue(wall.tableVisible(), "Bước 3: Hiện bảng")
        assertEquals(OFFLINE_ONLY, wall.selectedFilter(), "Bước 3: Giữ lọc Offline Only")
        val offlineRows = wall.tableRows()
        assertEquals(counts.offline, offlineRows.size, "Bước 3: Số dòng bằng box Offline")
        assertTrue(offlineRows.all { it.status == OFFLINE }, "Bước 3: Tất cả dòng đều Offline")

        wall.selectFilter(WITH_ALERTS)
        assertEquals(WITH_ALERTS, wall.selectedFilter(), "Bước 4: Đã chọn With Alerts")
        assertColor(WHITE, wall.modeStyle(Mode.LIST).selected, "Bước 4: Duy trì chế độ List")
        assertFalse(wall.gridVisible(), "Bước 4: Không trở về Grid khi đổi bộ lọc")
        if (counts.alerts > 0) assertTrue(wall.tableVisible(), "Bước 4: Hiện bảng camera có cảnh báo")
        val alertRows = wall.tableRows()
        assertEquals(counts.alerts, alertRows.size, "Bước 4: Số dòng bằng box With Alerts")
        assertTrue(alertRows.all { it.alertIcon && it.alertText == ACTIVE_ALERT },
            "Bước 4: Mỗi dòng hiển thị dấu hiệu có cảnh báo")

        wall.selectFilter(ALL)
        assertEquals(ALL, wall.selectedFilter(), "Bước 5: Đã chọn All Cameras")
        assertTrue(wall.tableVisible(), "Bước 5: Duy trì dạng bảng")
        val allRows = wall.tableRows()
        assertEquals(counts.total, allRows.size, "Bước 5: Số dòng bằng box Total Cameras")

        val records = cameras(cameraResponse(6), 6)
        assertTrue(records.all { it.alert != null }, "Bước 6: Trường alert của camera là boolean")
        assertRowIds(6, records.filter { it.camera.status == OFFLINE }, offlineRows)
        assertRowIds(6, records.filter { it.alert == true }, alertRows)
        assertRowIds(6, records, allRows)
    }

    @Test
    @Tag("TCWALL_005") @Tag("HappyCase")
    @DisplayName("TCWALL_005 — Kiểm màu Grid/List và giữ bộ lọc khi đổi chế độ")
    fun TCWALL_005() {
        val fixture = prepare()
        openWall()
        assertTrue(wall.gridVisible() && !wall.tableVisible(), "Bước 1: Mặc định hiển thị lưới")
        assertColor(WHITE, wall.modeStyle(Mode.GRID).selected, "Bước 1: Grid đang chọn")
        assertModeStyle(2, Mode.GRID)

        wall.selectFilter(OFFLINE_ONLY)
        assertOfflineGrid(fixture.offline, 3)
        val document = wall.documentIdentity()
        val observations = observeCurrentTab()

        wall.selectMode(Mode.LIST)
        assertTrue(wall.tableVisible() && !wall.gridVisible(), "Bước 4: Đổi sang bảng")
        assertSameDocument(4, document, observations)
        assertEquals(OFFLINE_ONLY, wall.selectedFilter(), "Bước 4: Giữ bộ lọc Offline Only")
        assertEquals(OFFLINE, rowStatus(fixture.offline, 4), "Bước 4: Bảng có camera Offline fixture")
        assertTrue(wall.tableRows().all { it.status == OFFLINE }, "Bước 4: Bảng chỉ có camera Offline")
        assertModeStyle(5, Mode.LIST)

        wall.selectMode(Mode.GRID)
        assertOfflineGrid(fixture.offline, 6)
        assertSameDocument(6, document, observations)
        assertEquals(OFFLINE_ONLY, wall.selectedFilter(), "Bước 6: Bộ lọc vẫn là Offline Only")
    }

    @Test
    @Tag("TCWALL_006") @Tag("HappyCase")
    @DisplayName("TCWALL_006 — Kiểm phát hình và đồng hồ Việt Nam của camera Online")
    fun TCWALL_006() {
        val fixture = prepare(statusStep = 6).online
        val name = name(fixture)
        val zone = fixture.zone
        openWall()
        assertOnlineLayout(fixture, 1)
        val badge = wall.badgeStyle(name, zone)
        assertColor(BLACK, badge.background, "Bước 2: Nhãn LIVE nền đen")
        assertAlpha(2, badge.background, 0.6)
        assertColor(LIVE_RED, badge.dot, "Bước 2: Màu chấm của nhãn LIVE")
        assertColor(WHITE, badge.text, "Bước 2: Chữ LIVE trắng")
        assertColor(ONLINE_GREEN, wall.stateColor(name, zone), "Bước 2: Chấm trạng thái Online xanh")

        val newTabs = wall.observeNewTabs()
        assertTrue(wall.playbackPosition(name, zone) == null, "Bước 3: Video chưa phát trước khi bấm Play")
        val started = System.nanoTime()
        wall.clickPlay(name, zone, LIMIT_MS)
        var firstFrame: Double? = null
        assertTrue(within(started) {
            val position = wall.playbackPosition(name, zone) ?: return@within false
            val baseline = firstFrame
            if (baseline == null) firstFrame = position
            baseline != null && position > baseline
        }, "Bước 3: Trong 10 giây sau khi bấm Play, video có khung hình và thời gian phát tiến")
        assertEquals(0, newTabs(), "Bước 3: Không mở tab mới")

        val samples = wall.sampleClock(name, zone, CLOCK_OBSERVATION_MS)
        assertClock(samples)
        assertEquals(0, newTabs(), "Bước 3: Không mở tab mới trong thời gian xác minh video và đồng hồ")

        val footer = wall.tileFooter(name, zone)
        assertEquals(listOf(name, zone), footer.lines, "Bước 5: Chân ô chỉ có tên camera và khu vực")
        assertTrue(footer.locationIcon, "Bước 5: Có icon vị trí")
        assertColor(LOCATION_GRAY, footer.locationColor, "Bước 5: Chữ khu vực màu #99A1AF")

        val records = cameras(cameraResponse(6), 6)
        assertEquals(ONLINE, records.singleOrNull { it.camera.identity == fixture.identity }?.camera?.status,
            "Bước 6: Mã fixture có trạng thái Online")
    }

    @Test
    @Tag("TCWALL_007") @Tag("HappyCase")
    @DisplayName("TCWALL_007 — Kiểm ô camera Offline, không phát hình hoặc mở khung lớn")
    fun TCWALL_007() {
        val fixture = prepare(statusStep = 5).offline
        val name = name(fixture)
        val zone = fixture.zone
        openWall()
        assertTile(fixture, 1)
        assertEquals(OFFLINE_BADGE, wall.tileBadge(name, zone), "Bước 1: Nhãn OFFLINE")
        assertTrue(wall.stateColor(name, zone)?.isRed == true, "Bước 1: Chấm trạng thái đỏ")
        assertEquals(NO_SIGNAL, wall.tileSignal(name, zone), "Bước 1: Chữ No Signal")
        val icon = wall.noSignalIconBox(name, zone)
        val signal = wall.noSignalTextBox(name, zone)
        val image = wall.tileLayout(name, zone).image
        assertNotNull(icon, "Bước 1: Có icon mất sóng")
        assertNotNull(signal, "Bước 1: Có chữ No Signal")
        assertNotNull(image, "Bước 1: Có vùng hình của ô Offline")
        assertTrue(below(signal, icon) && near(icon.x + icon.width / 2, image.x + image.width / 2, 12.0) &&
            near(signal.x + signal.width / 2, image.x + image.width / 2, 12.0) &&
            near((icon.y + signal.y + signal.height) / 2, image.y + image.height / 2, 12.0),
            "Bước 1: Icon mất sóng và chữ No Signal nằm giữa vùng hình")
        assertEquals(NO_CLOCK, wall.tileClock(name, zone), "Bước 1: Giờ là dấu –")
        assertFalse(wall.hasPlay(name, zone), "Bước 1: Không có nút Play")

        val badge = wall.badgeStyle(name, zone)
        assertColor(OFFLINE_BG, badge.background, "Bước 2: Màu nền nhãn OFFLINE")
        assertAlpha(2, badge.background, 0.8)
        assertColor(OFFLINE_TEXT, badge.text, "Bước 2: Màu chữ OFFLINE")
        assertColor(SIGNAL_GRAY, wall.noSignalColor(name, zone), "Bước 2: Màu chữ No Signal")

        val observations = observeCurrentTab()
        wall.clickImage(name, zone)
        assertFalse(wall.waitUntil(NEGATIVE_OBSERVATION_MS) {
            wall.modalVisible() || wall.playbackPosition(name, zone) != null ||
                observations.console.consoleErrors().isNotEmpty() || observations.console.pageErrors().isNotEmpty()
        }, "Bước 3: Bấm giữa ô Offline không phát hình, mở khung lớn hoặc gây lỗi Console")

        assertTrue(wall.gridStatusLabels().all { it in setOf(LIVE, OFFLINE_BADGE) }, "Bước 4: Lưới chỉ hiện LIVE hoặc OFFLINE")
        assertFalse(wall.gridText().contains(MEDIA_SERVER, ignoreCase = true), "Bước 4: Không có chữ media server trên lưới")
        assertFilterChoices(4)

        val records = cameras(cameraResponse(5), 5)
        assertEquals(OFFLINE, records.singleOrNull { it.camera.identity == fixture.identity }?.camera?.status,
            "Bước 5: Mã fixture có trạng thái Offline")
    }

    @Test
    @Tag("TCWALL_011") @Tag("HappyCase")
    @DisplayName("TCWALL_011 Xem lớn camera Online từ lưới và danh sách")
    fun TCWALL_011() {
        val camera = prepare().online
        openWall()
        assertTile(camera, 1)
        openLarge(camera, 1, fromList = false, video = true)
        checkLarge(camera, 2)
        assertColor("#05DF72", wall.modalLabelColor(LIVE), "Bước 3: màu LIVE")
        wall.closeWithX()
        checkClosed(5, Mode.GRID)
        wall.selectMode(Mode.LIST)
        openLarge(camera, 5, fromList = true, video = true)
        checkLarge(camera, 6)
        wall.closeModal()
        checkClosed(6, Mode.LIST)
    }

    @Test
    @Tag("TCWALL_012") @Tag("EdgeCase")
    @DisplayName("TCWALL_012 Đóng khung bằng X, nền tối và Esc giữ chế độ xem")
    fun TCWALL_012() {
        val camera = prepare().online
        val console = observeCurrentTab().console
        openWall()
        assertTile(camera, 1)
        wall.selectFilter(ALL)
        openLarge(camera, 1, fromList = false)
        wall.closeWithX()
        checkClosed(2, Mode.GRID)
        openLarge(camera, 3, fromList = false)
        assertTrue(wall.clickOutside(), "Bước 3: bấm vào nền tối bên ngoài khung")
        checkClosed(3, Mode.GRID)
        openLarge(camera, 4, fromList = false)
        wall.closeModal()
        checkClosed(4, Mode.GRID)
        wall.selectMode(Mode.LIST)
        openLarge(camera, 5, fromList = true)
        wall.closeModal()
        checkClosed(6, Mode.LIST)
        assertTrue(console.consoleErrors().isEmpty() && console.pageErrors().isEmpty(), "Bước 7: Console không có lỗi")
    }

    @Test
    @Tag("TCWALL_013") @Tag("HappyCase")
    @DisplayName("TCWALL_013 Đối chiếu từng dòng danh sách, trạng thái và cột cảnh báo")
    fun TCWALL_013() {
        val labels = config(1, LIST_HEADERS, "Dev xác nhận EN của ba cột mã, trạng thái và thao tác")
            .split('|').map(String::trim)
        if (labels.size != 3 || labels.any(String::isBlank) || labels.distinct().size != 3) {
            blocked(1, "Cần ba nhãn cột khác nhau theo thứ tự mã|trạng thái|thao tác")
        }
        val headers = listOf(labels[0], ZONE_HEADER, labels[1], ALERTS_HEADER, labels[2]).map(String::uppercase)
        val fixture = prepare()
        openWall()
        wall.selectMode(Mode.LIST)
        assertTrue(wall.waitUntil { wall.tableRows().size == fixture.cameras.size }, "Bước 1: đủ dòng camera")
        assertEquals(headers, wall.tableHeaders(), "Bước 1: năm tiêu đề in hoa đúng thứ tự")
        wall.headerColors().forEach { assertColor(SIGNAL_GRAY, it, "Bước 2: chữ tiêu đề") }
        val online = fixture.online.identity.orEmpty()
        val offline = fixture.offline.identity.orEmpty()
        assertTrue(wall.tableRows().all { wall.fixedWidthId(it.cameraId) }, "Bước 2: mã camera đơn cách")
        assertEquals(listOf(name(fixture.online), fixture.online.zone), wall.zoneLines(online), "Bước 3: tên và khu vực")
        assertTrue(wall.zoneIsSecondary(online, name(fixture.online), fixture.online.zone.orEmpty()),
            "Bước 3: khu vực nằm ở dòng dưới với chữ phụ")
        assertEquals(ONLINE, rowStatus(fixture.online, 3), "Bước 3: trạng thái")
        assertTrue(wall.hasEye(online) && wall.statusDot(online).let { it.g > maxOf(it.r, it.b) }, "Bước 3: mắt và chấm xanh")
        assertEquals(OFFLINE, rowStatus(fixture.offline, 4), "Bước 4: trạng thái")
        assertTrue(wall.statusDot(offline).isRed, "Bước 4: chấm đỏ")
        val records = cameras(cameraResponse(5), 5)
        val rows = wall.tableRows()
        assertRowIds(5, records, rows)
        val byId = records.associateBy { it.camera.identity }
        for (row in rows) {
            val record = byId.getValue(row.cameraId)
            assertEquals(record.camera.status, row.status, "Bước 5: trạng thái theo mã camera")
            assertNotNull(record.alert, "Bước 5: API có cờ cảnh báo")
            assertEquals(if (record.alert == true) ACTIVE_ALERT else "", row.alertText, "Bước 3–5: nhãn Active hoặc trống")
            assertEquals(record.alert, row.alertIcon, "Bước 3–5: tam giác chỉ có trên dòng đang cảnh báo")
        }
    }

    @Test
    @Tag("TCWALL_016") @Tag("HappyCase") @Tag("Android")
    @DisplayName("TCWALL_016 Xem lớn và xoay Camera Wall trên Android")
    fun TCWALL_016() = mobileWall()

    @Test
    @Tag("TCWALL_017") @Tag("HappyCase") @Tag("iOS")
    @DisplayName("TCWALL_017 Xem lớn và xoay Camera Wall trên iOS")
    fun TCWALL_017() = mobileWall()

    @Test
    @Tag("TCWALL_014") @Tag("RecoveryCase")
    @DisplayName("TCWALL_014 Mất mạng 30 giây, phục hồi 60 giây và đồng bộ Camera Wall")
    fun TCWALL_014() {
        qaOrigin()
        val id = config(2, RECOVERY_ID, "Cần camera QA riêng được phép tháo/cắm dây")
        if (SHARED_CAMERA_KEYS.mapNotNull(EnvConfig::optional).contains(id)) {
            blocked(2, "Camera tháo/cắm dây phải khác các fixture dùng chung")
        }
        val fixture = prepare(statusStep = 3)
        val camera = verifyFixture(fixture.cameras, id, ONLINE, RECOVERY_ID)
        openWall()
        assertTile(camera, 1)
        val initial = metrics(1)
        val name = name(camera)
        assertEquals(LIVE, wall.tileBadge(name, camera.zone), "Bước 1: camera đang LIVE")
        val token = loginPage.storedSessionToken()
        assertNotNull(token, "Bước 1: thiếu phiên UI")
        var observedOnline: Boolean? = null
        var readingList = false
        var firstFrame: Double? = null
        CameraApiClient(token).use { api ->
            verifyCameraRecovery(wall, apiMatches = { online ->
                val step = if (online) 6 else 3
                val response = api.list()
                assertEquals(200, response.status, "Bước $step: GET camera")
                val row = cameras(response, step).singleOrNull { it.camera.identity == id }
                row?.camera?.status == (if (online) ONLINE else OFFLINE)
            }, uiMatches = { online ->
                if (observedOnline != online) {
                    observedOnline = online
                    if (wall.tableVisible()) wall.selectMode(Mode.GRID)
                    readingList = false
                    firstFrame = null
                }
                if (!readingList) {
                    val difference = if (online) 0 else 1
                    val counts = wall.metrics().associate { it.label to it.number }
                    val status = wall.tileBadge(name, camera.zone)
                    val matchesTile = if (online) {
                        val current = wall.playbackPosition(name, camera.zone)
                        val previous = firstFrame
                        if (previous == null) firstFrame = current
                        status == LIVE && previous != null && current != null && current > previous
                    } else status == OFFLINE_BADGE && wall.tileSignal(name, camera.zone) == NO_SIGNAL
                    if (!matchesTile || counts[ONLINE] != initial.online - difference ||
                        counts[OFFLINE] != initial.offline + difference) return@verifyCameraRecovery false
                    wall.selectMode(Mode.LIST)
                    readingList = true
                }
                wall.tableRows().singleOrNull { it.cameraId == id }?.status == if (online) ONLINE else OFFLINE
            }, apiPollMs = 5_000, checkpointDetails = listOf("Camera QA: $id"))
        }
    }

    private fun mobileWall() {
        val camera = prepare(mobile = true).online
        wall.setViewport(NARROW, TALL)
        val start = System.nanoTime()
        openWall()
        assertTrue(within(start) { navBar.mobileMenuVisible() && !navBar.mobileSidebarVisible() },
            "Bước 1: mở trong 10 giây với sidebar thu gọn")
        assertTile(camera, 2)
        val columns = wall.gridColumns() ?: 0
        assertTrue(columns in 1 until GRID_COLUMNS && !wall.hasHorizontalScroll() &&
            mobilePanelsFit(NARROW),
            "Bước 2: lưới ít hơn bốn cột, box vừa chiều ngang")
        wall.selectMode(Mode.LIST)
        assertTrue(wall.waitUntil { wall.tableVisible() && wall.tableScrollable() && !wall.hasHorizontalScroll() },
            "Bước 3: chỉ cuộn ngang bảng")
        openLarge(camera, 4, fromList = true, video = true)
        wall.closeWithX()
        checkClosed(5, Mode.LIST)
        wall.setViewport(TALL, NARROW)
        wall.selectMode(Mode.GRID)
        assertTile(camera, 6)
        assertTrue(mobilePanelsFit(TALL), "Bước 6: lưới đã trở lại và các ô, box vừa nội dung màn ngang")
        assertFalse(wall.hasHorizontalScroll(), "Bước 7: màn ngang không tràn")
        openLarge(camera, 7, fromList = false)
        assertTrue(wall.clickOutside(), "Bước 8: bấm vào nền tối bên ngoài khung")
        checkClosed(8, Mode.GRID)
    }

    private fun mobilePanelsFit(width: Int): Boolean {
        val tiles = wall.gridBounds()
        val metrics = wall.metrics()
        return tiles.isNotEmpty() && metrics.size == 4 && (tiles + metrics.map { it.bounds }).all {
            it != null && it.x >= -1 && it.x + it.width <= width + 1
        }
    }

    private fun openLarge(camera: Camera, step: Int, fromList: Boolean, video: Boolean = false) {
        val start = System.nanoTime()
        if (fromList) wall.openListCamera(camera.identity.orEmpty()) else wall.expandTile(name(camera), camera.zone)
        assertTrue(within(start) { wall.modalVisible() && wall.modalFits() }, "Bước $step: khung mở vừa màn hình")
        if (video) {
            var first: Double? = null
            assertTrue(within(start) {
                val time = wall.modalPosition()
                if (first == null) first = time
                time != null && time > (first ?: time)
            }, "Bước $step: hình chạy trong mười giây")
        }
    }

    private fun checkLarge(camera: Camera, step: Int) {
        val id = "${camera.identity} • $LIVE"
        val lines = wall.modalText()
        val video = wall.modalVideoBox()
        assertNotNull(video, "Bước $step: vùng phát")
        assertTrue(wall.darkBackdrop() && wall.modalBadgeDotVisible(LIVE) &&
            lines.containsAll(listOf(name(camera), camera.zone.orEmpty(), LIVE, id, CLOSE_HINT)),
            "Bước $step: nền tối, tên camera, khu vực, LIVE và hướng dẫn đóng")
        assertEquals(listOf(name(camera), camera.zone.orEmpty()), wall.modalTopLeftText(),
            "Bước $step: góc trên trái chỉ có tên camera và khu vực")
        val center = video.x + video.width / 2
        fun atCorner(box: BoundingBox?, left: Boolean, top: Boolean): Boolean = box != null &&
            (box.x + box.width / 2 < center) == left && (box.y + box.height / 2 < video.y + video.height / 2) == top
        assertTrue(atCorner(wall.modalLabelBox(name(camera)), true, true) &&
            atCorner(wall.modalLabelBox(camera.zone.orEmpty()), true, true) &&
            atCorner(wall.modalLabelBox(LIVE), false, true) && atCorner(wall.modalCloseBox(), false, true) &&
            atCorner(wall.modalLabelBox(id), true, false) && below(wall.modalLabelBox(CLOSE_HINT), video),
            "Bước $step: đúng vị trí thông tin và nút đóng")
    }

    private fun checkClosed(step: Int, mode: Mode) {
        assertTrue(wall.waitUntil { !wall.modalVisible() && wall.selectedFilter() == ALL &&
            (if (mode == Mode.GRID) wall.gridVisible() else wall.tableVisible()) },
            "Bước $step: đóng khung, giữ chế độ và bộ lọc")
    }

    private fun prepare(statusStep: Int? = null, mobile: Boolean = false): Fixture {
        val onlineId = config(1, ONLINE_ID, "Cần mã camera Online có hình và đã gán Edge")
        val offlineId = config(1, OFFLINE_ID, "Cần mã camera Offline ổn định và đã gán Edge")
        if (onlineId == offlineId) blocked(1, "Cần hai mã camera khác nhau")
        if (!mobile) wall.setViewport(1440, 900)
        loginAs(waitForSidebar = !mobile)
        val response = cameraResponse(1)
        val expectedField = EnvConfig.optional(STATUS_FIELD)
        val expectedRecords = readCameras(response, expectedField)
        val fixtureIds = setOf(onlineId, offlineId)
        val selected = expectedRecords.filter { it.camera.identity in fixtureIds }
        val records = if (selected.size == fixtureIds.size && selected.any { it.camera.status !in STATUSES }) {
            val actual = readCameras(response, null)
            val stream = readCameras(response, STREAM_STATUS_FIELD)
            listOf(actual, stream).firstOrNull { rows ->
                rows.any { it.camera.identity == onlineId && it.camera.status == ONLINE } &&
                    rows.any { it.camera.identity == offlineId && it.camera.status == OFFLINE }
            } ?: expectedRecords
        } else expectedRecords
        if (statusStep != null && selected.size == fixtureIds.size) {
            assertTrue(records !== expectedRecords || selected.none { it.camera.status == null },
                statusContractMessage(response, statusStep, expectedField))
        }
        val online = verifyFixture(records, onlineId, ONLINE, ONLINE_ID)
        val offline = verifyFixture(records, offlineId, OFFLINE, OFFLINE_ID)
        if (records.any { !it.edgeAssigned }) blocked(1, "Pre-condition yêu cầu mọi camera đã gán Edge")
        return Fixture(online, offline, records)
    }

    private fun verifyFixture(records: List<WallCamera>, id: String, status: String, key: String): Camera {
        val record = records.singleOrNull { it.camera.identity == id }
            ?: blocked(1, "Chưa tìm thấy đúng một camera theo $key trên API")
        if (record.camera.status != status || !record.edgeAssigned) {
            blocked(1, "Dev cần xác nhận $key đang $status và đã gán Edge")
        }
        if (record.camera.name == null || record.camera.zone == null) {
            blocked(1, "Cần camera $key có tên và khu vực để đối chiếu trong lưới")
        }
        return record.camera
    }

    private fun cameraResponse(step: Int): ApiResult {
        val result = CameraApiClient(tokenOf()).use { it.list() }
        assertEquals(200, result.status, "Bước $step: GET /api/cameras trả 200")
        return result
    }

    private fun cameras(result: ApiResult, step: Int, statusField: String? = EnvConfig.optional(STATUS_FIELD)): List<WallCamera> {
        val records = readCameras(result, statusField)
        assertTrue(records.isNotEmpty() && records.all { it.camera.status in STATUSES },
            statusContractMessage(result, step, statusField))
        return records
    }

    private fun readCameras(result: ApiResult, field: String?): List<WallCamera> =
        if (field == null) CameraListSpec.wallCameras(result) else CameraListSpec.wallCameras(result, field)

    private fun statusContractMessage(result: ApiResult, step: Int, field: String?): String =
        "Bước $step: Mỗi camera cần một trạng thái Online/Offline trong ${field ?: "status"}. " +
            "Các trường trạng thái thực tế: ${CameraListSpec.statusFields(result)}"

    private fun openWall() {
        wall.navigate(CameraWallPage.PATH)
        assertTrue(wall.waitUntil { wall.currentPath() == CameraWallPage.PATH && wall.headingVisible() },
            "Bước 1: Mở trang Camera Wall ở EN")
        waitForGridData(1)
    }

    private fun waitForGridData(step: Int) = assertTrue(wall.waitUntil { wall.tileCount() > 0 },
        "Bước $step: Camera Wall đã hiển thị dữ liệu camera trong lưới")

    private fun metrics(step: Int, vi: Boolean = false): Counts {
        val labels = if (vi) METRICS_VI else METRICS_EN
        assertTrue(wall.waitUntil { wall.metrics().size == labels.size }, "Bước $step: Hiện đủ bốn box")
        val metrics = wall.metrics()
        assertEquals(labels, metrics.map { it.label }, "Bước $step: Nhãn của bốn box")
        val numbers = metrics.map { metric ->
            val number = metric.number
            assertNotNull(number, "Bước $step: Box ${metric.label} có số")
            number
        }
        return Counts(numbers[0], numbers[1], numbers[2], numbers[3])
    }

    private fun assertFilterChoices(step: Int) {
        assertEquals(1, wall.filterCount(), "Bước $step: Camera Wall chỉ có bộ lọc trạng thái")
        wall.openFilter()
        assertEquals(FILTERS_EN, wall.filterLabels(), "Bước $step: Đúng ba lựa chọn trạng thái")
        wall.closeFilter()
    }

    private fun assertGridGeometry(bounds: List<BoundingBox?>) {
        val rows = bounds.chunked(GRID_COLUMNS)
        assertTrue(rows.isNotEmpty() && rows.flatten().none { it == null } &&
            rows.all { row -> row.zipWithNext().all { (a, b) -> leftOf(a, b) && near(a?.y, b?.y ?: Double.NaN) } } &&
            rows.zipWithNext().all { (above, lower) -> lower.zip(above).all { (a, b) ->
                below(a, b) && near(a?.x, b?.x ?: Double.NaN)
            } }, "Bước 5: Tối đa bốn ô mỗi hàng, căn cùng cột và không chồng hàng")
    }

    private fun assertOnlineLayout(camera: Camera, step: Int) {
        assertTile(camera, step)
        val name = name(camera)
        assertEquals(LIVE, wall.tileBadge(name, camera.zone), "Bước $step: Có nhãn LIVE")
        assertTrue(wall.tileBadgeDotVisible(name, camera.zone), "Bước $step: Nhãn LIVE có chấm")
        val layout = wall.tileLayout(name, camera.zone)
        val image = layout.image
        assertNotNull(image, "Bước $step: Có vùng hình của ô Online")
        assertQuadrant(image, layout.badge, left = true, top = true, "Bước $step: Nhãn LIVE ở trên trái")
        assertQuadrant(image, layout.state, left = false, top = true, "Bước $step: Chấm trạng thái ở trên phải")
        assertQuadrant(image, layout.clock, left = true, top = false, "Bước $step: Đồng hồ ở dưới trái")
        assertQuadrant(image, layout.expand, left = false, top = false, "Bước $step: Nút phóng to ở dưới phải")
        val play = layout.play
        assertTrue(near(play?.let { it.x + it.width / 2 }, image.x + image.width / 2, 12.0) &&
            near(play?.let { it.y + it.height / 2 }, image.y + image.height / 2, 12.0),
            "Bước $step: Nút Play ở giữa vùng hình")
    }

    private fun assertQuadrant(image: BoundingBox, item: BoundingBox?, left: Boolean, top: Boolean, message: String) {
        assertNotNull(item, message)
        val horizontal = if (left) item.x - image.x else image.x + image.width - item.x - item.width
        val vertical = if (top) item.y - image.y else image.y + image.height - item.y - item.height
        assertTrue(horizontal in -1.0..image.width / 4 && vertical in -1.0..image.height / 4, message)
    }

    private fun assertTile(camera: Camera, step: Int) =
        assertTrue(wall.waitUntil { wall.tileVisible(name(camera), camera.zone) }, "Bước $step: Có đúng ô camera fixture")

    private fun name(camera: Camera): String {
        val name = camera.name
        assertNotNull(name, "Bước 1: Camera fixture cần có tên hiển thị")
        return name
    }

    private fun rowStatus(camera: Camera, step: Int): String {
        val row = wall.tableRows().singleOrNull { it.cameraId == camera.identity }
        assertNotNull(row, "Bước $step: Bảng có đúng một dòng theo mã camera fixture")
        return row.status
    }

    private fun assertRowIds(step: Int, records: List<WallCamera>, rows: List<CameraWallPage.Row>) {
        val expected = records.map { it.camera.identity }.groupingBy { it }.eachCount()
        val actual = rows.map { it.cameraId }.groupingBy { it }.eachCount()
        assertTrue(expected == actual, "Bước $step: Số dòng và mã camera phải khớp tập camera tương ứng từ API")
    }

    private fun switchLanguage(step: Int, vi: Boolean, observations: TabObservations) {
        val document = wall.documentIdentity()
        observations.network.clear()
        val idleBefore = observeRequests(observations, IDLE_OBSERVATION_MS)
        val switchAt = System.nanoTime()
        navBar.clickLanguage(if (vi) VI else EN)
        assertTrue(wall.waitUntil { wall.headingVisible(vi) }, "Bước $step: Tiêu đề đổi sang ${if (vi) VI else EN}")
        val actionRequests = observeRequests(observations, NEGATIVE_OBSERVATION_MS).filter { it.observedAtNanos >= switchAt }
        assertSameDocument(step, document, observations)
        if (actionRequests.isNotEmpty()) {
            val actionEnded = System.nanoTime()
            val idleAfter = observeRequests(observations, IDLE_OBSERVATION_MS).filter { it.observedAtNanos >= actionEnded }
            val unexpected = actionRequests.groupBy(::signature).filter { (identity, action) ->
                !followsIdleCadence(idleBefore.filter { signature(it) == identity }, action,
                    idleAfter.filter { signature(it) == identity })
            }
            assertTrue(unexpected.isEmpty(), "Bước $step: Đổi ngôn ngữ phát sinh ${unexpected.values.sumOf { it.size }} request /api ngoài nhịp nền")
        }
    }

    private fun observeRequests(observations: TabObservations, durationMs: Long): List<RequestStart> {
        wall.waitUntil(durationMs) { false }
        return observations.network.startedRequests().filter { it.path.startsWith(API_PATH) }
    }

    private fun signature(request: RequestStart) = Triple(request.method, request.path, request.type)

    private fun followsIdleCadence(before: List<RequestStart>, action: List<RequestStart>, after: List<RequestStart>): Boolean {
        val idleIntervals = listOf(before, after).flatMap { requests ->
            requests.zipWithNext { a, b -> b.observedAtNanos - a.observedAtNanos }
        }
        if (before.isEmpty() || after.isEmpty() || idleIntervals.isEmpty()) return false
        val period = idleIntervals.average()
        val tolerance = period * 0.20
        return idleIntervals.all { near(it.toDouble(), period, tolerance) } &&
            (listOf(before.last()) + action + after.first()).zipWithNext().all { (a, b) ->
            near((b.observedAtNanos - a.observedAtNanos).toDouble(), period, tolerance)
        }
    }

    private fun englishLeftovers(vi: List<String>, en: List<String>, cameraData: Set<String>): List<String> {
        val knownEnglish = (ENGLISH_UI + en.filter(::hasOnlyAsciiLetters)).map(String::lowercase).toSet()
        return vi.distinct().filterNot { it in cameraData || it.lowercase() in ALLOWED_TERMS }.filter { text ->
            hasOnlyAsciiLetters(text) || text.lowercase() in knownEnglish || ENGLISH_COMMAND.containsMatchIn(text)
        }
    }

    private fun hasOnlyAsciiLetters(text: String): Boolean {
        val letters = text.filter(Char::isLetter)
        return letters.isNotEmpty() && letters.all { it in 'A'..'Z' || it in 'a'..'z' }
    }

    private fun assertSameDocument(step: Int, document: Double, observations: TabObservations) {
        assertEquals(document, wall.documentIdentity(), "Bước $step: Giữ nguyên document")
        assertTrue(observations.network.startedRequests().none { it.type == "document" },
            "Bước $step: Không có request tải document")
    }

    private fun assertModeStyle(step: Int, mode: Mode) {
        val style = wall.modeStyle(mode)
        assertColor(GROUP_BG, style.group, "Bước $step: Nền nhóm nút")
        assertColor(WHITE, style.selected, "Bước $step: Nền nút đang chọn")
        assertColor(METRIC_COLORS[0], style.icon, "Bước $step: Icon nút đang chọn")
        assertColor(METRIC_COLORS[3], style.otherIcon, "Bước $step: Icon nút còn lại")
    }

    private fun assertOfflineGrid(fixture: Camera, step: Int) {
        assertTrue(wall.gridVisible() && !wall.tableVisible(), "Bước $step: Hiện lưới")
        assertEquals(OFFLINE_ONLY, wall.selectedFilter(), "Bước $step: Đang lọc Offline Only")
        assertTile(fixture, step)
        assertTrue(wall.gridStatusLabels().all { it == OFFLINE_BADGE }, "Bước $step: Lưới chỉ còn ô Offline")
    }

    private fun assertClock(samples: List<CameraWallPage.ClockSample>) {
        assertTrue(samples.size >= 5, "Bước 4: Đồng hồ phải chuyển ít nhất 4 lần trong 5 giây")
        val clockTimes = samples.map { sample ->
            assertTrue(CLOCK.matches(sample.text), "Bước 4: Giờ hiển thị dạng hh:mm:ss, không kèm ngày")
            val shown = LocalTime.parse(sample.text).toSecondOfDay()
            val actual = Instant.ofEpochMilli(sample.epochMs).atZone(TimeText.VN_ZONE).toLocalTime().toSecondOfDay()
            val delta = abs(shown - actual)
            assertTrue(minOf(delta, DAY_SECONDS - delta) <= 2, "Bước 4: Giờ hiển thị lệch quá 2 giây so với giờ Việt Nam")
            shown
        }
        assertTrue(clockTimes.zipWithNext().all { (a, b) -> (b - a).mod(DAY_SECONDS) == 1 },
            "Bước 4: Đồng hồ tăng mỗi lần đúng một giây")
        assertTrue(samples.drop(1).zipWithNext().all { (a, b) -> b.epochMs - a.epochMs in 750L..1_250L },
            "Bước 4: Các lần đổi giờ cách nhau khoảng một giây")
    }

    private fun assertAlpha(step: Int, color: Rgba, expected: Double) =
        assertTrue(near(color.a.toDouble() / 255, expected, 0.01), "Bước $step: Nền nhãn có độ mờ $expected")

    private fun within(started: Long, condition: () -> Boolean): Boolean {
        val budget = LIMIT_MS * 1_000_000
        val remaining = (budget - (System.nanoTime() - started)) / 1_000_000
        return remaining > 0 && wall.waitUntil(remaining) { condition() && System.nanoTime() - started <= budget }
    }

    private fun config(step: Int, key: String, message: String): String =
        EnvConfig.optional(key) ?: blocked(step, "$message ($key)")

    private fun blocked(step: Int, reason: String): Nothing = abort("Blocked bước $step. $reason")

    companion object {
        private const val ONLINE_ID = "SF_TCWALL_ONLINE_CAMERA_ID"
        private const val OFFLINE_ID = "SF_TCWALL_OFFLINE_CAMERA_ID"
        private val SHARED_CAMERA_KEYS = listOf(
            ONLINE_ID, OFFLINE_ID, "SF_CAMERA_ID", "SF_TEST_CAMERA_ID",
            "SF_TCWALL_PPE_CAMERA_ID", "SF_TCWALL_FACE_CAMERA_ID", "SF_TCWALL_VEHICLE_CAMERA_ID", "SF_TCWALL_PIG_CAMERA_ID",
            "SF_CAM_ONLINE_ID", "SF_CAM_OFFLINE_ID", "SF_CAM_NO_AUTH_ID", "SF_CAM_UNASSIGNED_ID", "SF_CAM_NO_AI_ID",
            "SF_CAM_NVR_ID", "SF_CAM_EDIT_ID", "SF_CAM_STOPPED_ID", "SF_CAM_CONFIGURED_ID",
            "SF_CAM_PIPELINE_STOPPED_ID", "SF_CAM_PIPELINE_RUNNING_ID",
            "SF_CPB_CONTINUOUS_CAMERA_ID", "SF_CPB_SPARSE_CAMERA_ID", "SF_CPB_PARTIAL_CAMERA_ID", "SF_TCEVT_CAMERA_2_ID",
            "SF_TCINS_TC1_EVENT_CAMERA_ID", "SF_TCINS_TC2_EVENT_CAMERA_ID",
        )
        private const val EN_SUBTITLE = "SF_TCWALL_EN_SUBTITLE"
        private const val STATUS_FIELD = "SF_TCWALL_STATUS_FIELD"
        private const val LIST_HEADERS = "SF_TCWALL_EN_LIST_HEADERS"
        private const val RECOVERY_ID = "SF_TCWALL_RECOVERY_CAMERA_ID"
        private const val NARROW = 390
        private const val TALL = 844
        private const val ZONE_HEADER = "ZONE"
        private const val ALERTS_HEADER = "WITH ALERTS"
        private const val STREAM_STATUS_FIELD = "streamStatus"
        private const val EN = "EN"
        private const val VI = "VI"
        private const val ONLINE = "Online"
        private const val OFFLINE = "Offline"
        private const val OFFLINE_BADGE = "OFFLINE"
        private const val LIVE = "LIVE"
        private const val NO_SIGNAL = "No Signal"
        private const val NO_CLOCK = "–"
        private const val LIVE_VI = "TRỰC TIẾP"
        private const val OFFLINE_VI = "NGOẠI TUYẾN"
        private const val NO_SIGNAL_VI = "Không có tín hiệu"
        private const val ONLINE_ROW_VI = "Trực tuyến"
        private const val OFFLINE_ROW_VI = "Ngoại tuyến"
        private const val CLOSE_HINT = "Click outside or press Esc to close"
        private const val CLOSE_HINT_VI = "Bấm ra ngoài hoặc nhấn Esc để đóng"
        private const val VI_SUBTITLE = "Xem trực tiếp tất cả camera trên các trang trại"
        private const val ALL = "All Cameras"
        private const val WITH_ALERTS = "With Alerts"
        private const val OFFLINE_ONLY = "Offline Only"
        private const val MEDIA_SERVER = "media server"
        private const val API_PATH = "/api"
        private const val SIDEBAR_BLUE = "#155DFC"
        private const val WHITE = "#FFFFFF"
        private const val BLACK = "#000000"
        private const val GROUP_BG = "#F3F4F6"
        private const val IMAGE_BG = "#111827"
        private const val LOCATION_GRAY = "#99A1AF"
        private const val LIVE_RED = "#FB2C36"
        private const val ONLINE_GREEN = "#00C950"
        private const val OFFLINE_BG = "#82181A"
        private const val OFFLINE_TEXT = "#FFC9C9"
        private const val SIGNAL_GRAY = "#6A7282"
        private const val GRID_COLUMNS = 4
        private const val LIMIT_MS = 10_000L
        private const val NEGATIVE_OBSERVATION_MS = 1_500L
        private const val IDLE_OBSERVATION_MS = 12_000L
        private const val CLOCK_OBSERVATION_MS = 5_000L
        private const val DAY_SECONDS = 86_400
        private val CLOCK = Regex("(?:[01]\\d|2[0-3]):[0-5]\\d:[0-5]\\d")
        private val WHITESPACE = Regex("\\s+")
        private val STATUSES = setOf(ONLINE, OFFLINE)
        private val METRICS_EN = listOf("Total Cameras", ONLINE, WITH_ALERTS, OFFLINE)
        private val METRICS_VI = listOf("Tổng camera", ONLINE_ROW_VI, "Có cảnh báo", OFFLINE_ROW_VI)
        private val METRIC_COLORS = listOf("#101828", "#00A63E", "#E7000B", "#4A5565")
        private val FILTERS_EN = listOf(ALL, WITH_ALERTS, OFFLINE_ONLY)
        private val FILTERS_VI = listOf("Tất cả camera", "Có cảnh báo", "Ngoại tuyến")
        private val HEADERS_EN = listOf("CAMERA ID", "ZONE", "STATUS", "WITH ALERTS", "ACTIONS")
        private val HEADERS_VI = listOf("MÃ CAMERA", "KHU VỰC", "TRẠNG THÁI", "CÓ CẢNH BÁO", "THAO TÁC")
        private const val ACTIVE_ALERT = "Active"
        private val ALLOWED_TERMS = setOf("ai", "camera", "esc", "n/a", "ppe", "roi", "rtsp")
        private val ENGLISH_UI = METRICS_EN + FILTERS_EN + HEADERS_EN +
            listOf(CameraWallPage.TITLE_EN, LIVE, NO_SIGNAL, "Expand", "Play", "Grid", "List", "Close",
                CLOSE_HINT, "Media server error")
        private val ENGLISH_COMMAND = Regex("""\b(?:expand|retry|close|loading|play|offline|online)\b""", RegexOption.IGNORE_CASE)
    }
}
