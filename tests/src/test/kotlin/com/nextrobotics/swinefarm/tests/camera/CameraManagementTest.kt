package com.nextrobotics.swinefarm.tests.camera

import com.nextrobotics.swinefarm.api.client.CameraApiClient
import com.nextrobotics.swinefarm.api.client.DashboardApiClient
import com.nextrobotics.swinefarm.api.spec.CameraListSpec
import com.nextrobotics.swinefarm.api.spec.CameraListSpec.ManagementCamera
import com.nextrobotics.swinefarm.api.spec.DashboardSpec
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.pages.camera.CameraManagementPage
import com.nextrobotics.swinefarm.pages.camera.CameraManagementPage.Badge
import com.nextrobotics.swinefarm.pages.camera.CameraManagementPage.Column
import com.nextrobotics.swinefarm.pages.camera.CameraManagementPage.Control
import com.nextrobotics.swinefarm.pages.camera.CameraManagementPage.Filter
import com.nextrobotics.swinefarm.pages.camera.CameraManagementPage.PipelineAction
import com.nextrobotics.swinefarm.pages.camera.CameraManagementPage.PipelineTarget
import com.nextrobotics.swinefarm.pages.camera.CameraManagementPage.TableCount
import com.nextrobotics.swinefarm.pages.camera.CameraWizardPage
import com.nextrobotics.swinefarm.pages.common.DashboardPage
import com.nextrobotics.swinefarm.pages.common.NavBarPage
import com.nextrobotics.swinefarm.tests.support.AppTest
import com.nextrobotics.swinefarm.tests.support.below
import com.nextrobotics.swinefarm.tests.support.leftOf
import com.nextrobotics.swinefarm.tests.support.sameRow
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assumptions.abort
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import java.util.Locale
import java.util.concurrent.TimeUnit

@Tag("TCCAM")
class CameraManagementTest : AppTest() {
    private val camera = CameraManagementPage()
    private val dashboard = DashboardPage()

    override val captureSessionArtifacts = false

    @Test
    @Tag("TCCAM_001") @Tag("HappyCase")
    @DisplayName("TCCAM_001 Bố cục Camera Management ở chế độ EN")
    fun TCCAM_001() {
        openCamera()
        assertAdminMenu(1)
        val controls = camera.headerControls()
        val refresh = controls.getOrNull(0)
        val add = controls.getOrNull(1)
        val metrics = camera.metrics()
        val headers = camera.tableHeaders()
        val reset = camera.resetControl()
        val addLabel = EnvConfig.optional(EN_ADD)
        val resetLabel = EnvConfig.optional(EN_RESET)
        val blockers = listOfNotNull(
            "Bước 2 cần dev xác nhận $EN_ADD".takeIf { addLabel == null },
            "Bước 5 cần dev xác nhận $EN_RESET".takeIf { resetLabel == null },
        )
        recordBlockers(blockers)
        assertAll(
            { assertColor(NavBarPage.ACTIVE_BG, navBar.menuBackground(TITLE_EN), "Bước 1: nền sidebar active") },
            { assertEquals(SUBTITLE_EN, camera.subtitle(TITLE_EN), "Bước 2: phụ đề EN") },
            { assertEquals(2, controls.size, "Bước 2: đúng hai nút đầu trang") },
            { assertEquals(REFRESH_EN, refresh?.text, "Bước 2: tên nút làm mới") },
            { assertOutlined(refresh, "Bước 2: nút Refresh All") },
            { assertEquals(PLUS_ICON, add?.icon, "Bước 2: icon thêm camera") },
            { assertColor(NavBarPage.ACTIVE_BG, add?.style?.background, "Bước 2: nền nút thêm") },
            { if (addLabel != null) assertEquals(addLabel, add?.text, "Bước 2: nhãn thêm camera") },
            { assertTrue(leftOf(camera.headingBox(TITLE_EN), refresh?.box) && leftOf(refresh?.box, add?.box), "Bước 2: thứ tự đầu trang") },
            { assertEquals(METRICS_EN, metrics.map { it.label }, "Bước 3: thứ tự nhãn bốn box") },
            { assertTrue(metrics.all { it.icon != null && it.value != null }, "Bước 3: mỗi box có icon và số") },
            { assertTrue(metrics.zipWithNext().all { (left, right) -> leftOf(left.box, right.box) } &&
                metrics.drop(1).all { sameRow(metrics.first().box, it.box) }, "Bước 3: bốn box cùng hàng từ trái sang phải") },
            { metrics.zip(METRIC_COLORS).forEach { (metric, hex) -> assertColor(hex, metric.color, "Bước 4: màu số box " + metric.label) } },
            { assertEquals(3, camera.filterCount(), "Bước 5: ba dropdown") },
            { assertEquals(ALL_TYPES, camera.filterValue(Filter.TYPE), "Bước 5: mặc định loại") },
            { assertOutlined(reset, "Bước 5: nút đặt lại") },
            { if (resetLabel != null) assertEquals(resetLabel, reset?.text, "Bước 5: nhãn đặt lại") },
            { assertFalse(camera.hasSearchControl() || camera.hasExportControl(), "Bước 5: có ô tìm kiếm hoặc nút xuất") },
            { count(5) },
            { assertEquals(HEADERS_EN, headers.map { it.text }, "Bước 6: đúng mười cột và thứ tự") },
            { assertTrue(headers.size == 10 && headers.all { it.uppercase }, "Bước 7: heading in hoa") },
            { headers.forEach { assertColor(HEADER_GRAY, it.color, "Bước 7: màu tiêu đề cột " + it.text) } },
        )
        finishWithBlockers(blockers)
    }

    @Test
    @Tag("TCCAM_002") @Tag("HappyCase")
    @DisplayName("TCCAM_002 Bản VI của trang, bảng và hộp thoại")
    fun TCCAM_002() {
        openCamera()
        val records = readCameras(4)
        waitForCameraRows(records, 1)
        val online = fixture(records, ONLINE_ID) { it.isAssignedOnline() }
        val offline = fixture(records, OFFLINE_ID) { it.isStatus(OFFLINE) }
        val noAuth = fixture(records, NO_AUTH_ID) { it.isNoAuth() }
        val unassigned = fixture(records, UNASSIGNED_ID) { it.hasNullEdge && it.aiModels?.size == 1 }
        val noAi = fixture(records, NO_AI_ID) { it.reportedEdge != null && it.aiModels?.isEmpty() == true }
        val blockers = listOfNotNull(
            "Bước 4–5 cần camera Online Basic Auth có Edge, Pig Counting, mô hình thứ hai và pipeline Running".takeIf { online == null },
            "Bước 4, 6–7 cần camera Offline".takeIf { offline == null },
            "Bước 4 cần camera No Auth đã gán Edge".takeIf { noAuth == null },
            "Bước 4 cần camera chưa gán Edge có đúng một mô hình AI".takeIf { unassigned == null },
            "Bước 4 cần camera đã gán Edge và không có AI".takeIf { noAi == null },
        )
        recordBlockers(blockers)
        assertAll(
            { changeLanguage(VI, TITLE_VI, 1) },
            { assertEquals(SUBTITLE_VI, camera.subtitle(TITLE_VI), "Bước 2: phụ đề VI") },
            { assertEquals(listOf(REFRESH_VI, ADD_VI), camera.headerControls().map { it.text }, "Bước 2: hai nút VI") },
            { assertEquals(METRICS_VI, camera.metrics().map { it.label }, "Bước 2: bốn nhãn VI") },
            { assertEquals(FILTERS_VI, Filter.entries.map(camera::filterValue), "Bước 3: nhãn dropdown VI") },
            { assertEquals(RESET_VI, camera.resetControl()?.text, "Bước 3: nút đặt lại VI") },
            { count(3) },
            { assertEquals(HEADERS_VI, camera.tableHeaders().map { it.text }, "Bước 3: thứ tự tiêu đề VI") },
            {
                online?.let { id ->
                    assertAll(
                        { assertCell(id, Column.AUTH, AUTH_VI, 4) },
                        { assertCell(id, Column.STATUS, ONLINE_VI, 4) },
                        { assertTrue(RUNNING_VI in camera.cameraCell(id, Column.PIPELINE).orEmpty(), "Bước 4: pipeline Đang chạy") },
                    )
                }
            },
            { offline?.let { assertCell(it, Column.STATUS, OFFLINE_VI, 4) } },
            { noAuth?.let { assertCell(it, Column.AUTH, NO_AUTH_VI, 4) } },
            {
                unassigned?.let {
                    assertAll(
                        { assertCell(it, Column.AUTH, UNASSIGNED_VI, 4) },
                        { assertCell(it, Column.EDGE, UNASSIGNED_VI, 4) },
                        { assertPipelineLabel(it, NO_SERVICE_VI) },
                    )
                }
            },
            {
                noAi?.let {
                    assertAll(
                        { assertCell(it, Column.AI, NO_AI_VI, 4) },
                        { assertPipelineLabel(it, NO_AI_SERVICE_VI) },
                    )
                }
            },
            {
                online?.let {
                    camera.openDetails(it)
                    try {
                        assertEquals(DETAILS_VI, camera.detailLabels(), "Bước 5: nhãn hộp chi tiết và thứ tự")
                    } finally {
                        camera.closeDetails()
                    }
                }
            },
            {
                offline?.let { id ->
                    val name = records.first { it.identity == id }.name
                    assertNotNull(name, "Bước 6: tên camera Offline")
                    val before = camera.visibleCameraRow(id)
                    assertTrue(before.isNotEmpty(), "Bước 6: dòng camera Offline hiện trước khi mở hộp")
                    camera.openDelete(id)
                    try {
                        assertAll(
                            { assertEquals(CameraManagementPage.DELETE_TITLE, camera.dialogTitle(), "Bước 6: tiêu đề xác nhận") },
                            { assertDeleteMessage(name, id) },
                            { assertEquals(DELETE_BUTTONS_VI, camera.dialogButtons(), "Bước 6: nút Hủy và Xóa") },
                        )
                    } finally {
                        camera.cancelDelete()
                    }
                    assertAll(
                        { assertTrue(camera.waitUntil { !camera.dialogOpen() }, "Bước 7: hộp xác nhận đóng") },
                        { assertTrue(camera.visibleCameraRow(id) == before, "Bước 7: dòng camera giữ nguyên sau Hủy") },
                    )
                }
            },
            { changeLanguage(EN, TITLE_EN, 8) },
            { changeLanguage(VI, TITLE_VI, 8) },
            {
                val edgeNames = records.mapNotNull { it.reportedEdge }.toSet()
                val models = records.flatMap { it.aiModels.orEmpty() }.toSet()
                val untranslated = camera.translatableLabels(edgeNames, models).count { EN_LEAK.matches(it.trim()) }
                assertEquals(0, untranslated, "Bước 8: số nhãn giao diện còn tiếng Anh")
            },
        )
        finishWithBlockers(blockers)
    }

    @Test
    @Tag("TCCAM_003") @Tag("HappyCase")
    @DisplayName("TCCAM_003 Đối chiếu bốn box với camera API và Dashboard")
    fun TCCAM_003() {
        openCamera()
        val records = readCameras(2)
        waitForCameraRows(records, 1)
        val metrics = camera.metrics()
        assertEquals(METRICS_EN, metrics.map { it.label }, "Bước 1: đọc bốn box đúng thứ tự")
        val (total, online, offline, ai) = metrics.map { metric ->
            val value = metric.value
            assertNotNull(value, "Bước 1: số box " + metric.label)
            value
        }
        val overview = DashboardApiClient(browserToken(3)).use { it.overview() }
        val unassigned = fixture(records, UNASSIGNED_ID) { it.hasNullEdge && it.aiModels?.size == 1 }
        val blockers = listOfNotNull("Bước 5 cần camera chưa gán Edge có một mô hình AI".takeIf { unassigned == null })
        recordBlockers(blockers)

        val shownIds = if (unassigned == null) emptyList() else readCameraPages(total, 5)
        clearNetwork()
        dashboard.navigate(DashboardPage.PATH)
        val active = listOf(DashboardPage.LABELS.first())
        assertTrue(dashboard.waitUntil {
            apiCalls().any { it.method == "GET" && it.path == DashboardApiClient.PATH && it.status == 200 } &&
                dashboard.metrics(active).single()?.replace(SPACE, "")?.replace(",", "") == "$online/$total"
        }, "Bước 4: Dashboard chưa tải Active Cameras khớp Camera Management")
        val displayed = dashboard.metrics(active).single()?.replace(SPACE, "")?.replace(",", "")
        assertAll(
            { assertEquals(total, online + offline, "Bước 1: Total = Online + Offline") },
            { assertEquals(total, records.size, "Bước 2: Total gồm cả camera chưa gán Edge") },
            { assertStatusContract(records, 2) },
            { assertEquals(online, records.count { it.isStatus(ONLINE) }, "Bước 2: tổng Online theo API") },
            { assertEquals(offline, records.count { it.isStatus(OFFLINE) }, "Bước 2: tổng Offline theo API") },
            { assertTrue(records.all { it.aiModels != null }, "Bước 2: aiModels là mảng cho mọi camera") },
            { assertEquals(ai, records.count { it.aiModels?.isNotEmpty() == true }, "Bước 2: AI Enabled đếm camera có mô hình") },
            {
                assertEquals(200, overview.status, "Bước 3: GET /api/dashboard")
                val totals = DashboardSpec.cameraTotals(overview)
                assertNotNull(totals, "Bước 3: activeCameras, offlineCameras trong $.kpi")
                assertAll(
                    { assertEquals(online, totals.active, "Bước 3: activeCameras bằng Online") },
                    { assertEquals(offline, totals.offline, "Bước 3: offlineCameras bằng Offline") },
                )
            },
            { assertEquals("$online/$total", displayed, "Bước 4–5: Active Cameras khớp Online / Total") },
            {
                if (unassigned != null) {
                    assertTrue(shownIds.count { it == unassigned } == 1 && records.count { it.identity == unassigned && it.hasNullEdge } == 1,
                        "Bước 5: bảng và API cùng tính đúng một camera chưa gán Edge")
                }
            },
        )
        finishWithBlockers(blockers)
    }


    @Test
    @Tag("TCCAM_004") @Tag("HappyCase")
    @DisplayName("TCCAM_004 Lọc kết hợp khu vực, RTSP, Online và đặt lại")
    fun TCCAM_004() {
        openCamera()
        val initialRecords = readCameras(6)
        waitForCameraRows(initialRecords, 1)
        val defaults = Filter.entries.map { camera.filterOptions(it).firstOrNull() }
        val total = count(1).total
        assertAll(
            { assertEquals(TableCount(total, total), count(1), "Bước 1: dòng đếm ban đầu T / T") },
            { assertEquals(minOf(total, PAGE_SIZE), camera.visibleRowIds().size, "Bước 1: số hàng trang đầu") },
            { assertEquals(ALL_TYPES, defaults[Filter.TYPE.ordinal], "Bước 1: mặc định All Types") },
            { assertTrue(defaults.all { it?.startsWith(ALL_FILTER_PREFIX) == true }, "Bước 1: ba lựa chọn đầu đều là Tất cả") },
            { assertEquals(defaults, Filter.entries.map(camera::filterValue), "Bước 1: ba bộ lọc đang ở lựa chọn Tất cả") },
        )
        val zones = initialRecords.mapNotNull { it.zone }.toSet()
        val zone = EnvConfig.optional(ZONE_ONE) ?: initialRecords.firstOrNull { it.protocol == RTSP && it.isStatus(ONLINE) }?.zone
        val otherZone = EnvConfig.optional(ZONE_TWO)
        if (zone == null || zone !in zones || zones.size < 2 || (otherZone != null && (otherZone == zone || otherZone !in zones)) ||
            initialRecords.none { it.zone == zone && it.protocol == RTSP && it.isStatus(ONLINE) }
        ) abort<Nothing>("Blocked: Bước 2 cần ít nhất hai khu vực và khu vực 1 có camera RTSP Online")

        val inZone = initialRecords.filter { it.zone == zone }
        camera.selectFilter(Filter.ZONE, zone)
        awaitFiltered(inZone, total)
        val n1 = count(2).filtered
        assertAll(
            { assertEquals(total, count(2).total, "Bước 2: tổng sau chọn khu vực") },
            { assertTrue(camera.columnText(Column.ZONE).all { it.lineSequence().firstOrNull() == zone }, "Bước 2: khu vực của tất cả hàng khớp") },
            { assertEquals(minOf(n1, PAGE_SIZE), camera.visibleRowIds().size, "Bước 2: số dòng khớp dòng đếm") },
        )
        val types = camera.filterOptions(Filter.TYPE)
        assertAll(
            {
                assertEquals(TYPE_OPTIONS.toSet(), types.toSet(), "Bước 3: chỉ All Types, RTSP, ONVIF, NVR")
                assertEquals(TYPE_OPTIONS.size, types.size, "Bước 3: không có lựa chọn trùng")
            },
            {
                if (RTSP in types) {
                    val rtspInZone = inZone.filter { it.protocol == RTSP }
                    camera.selectFilter(Filter.TYPE, RTSP)
                    awaitFiltered(rtspInZone, total)
                    val n2 = count(3).filtered
                    assertAll(
                        { assertEquals(total, count(3).total, "Bước 3: tổng sau chọn RTSP") },
                        { assertTrue(n2 <= n1, "Bước 3: n2 không lớn hơn n1") },
                    )
                    assertStatusOptions(4)
                    camera.selectFilter(Filter.STATUS, ONLINE)
                    awaitFiltered(rtspInZone.filter { it.isStatus(ONLINE) }, total)
                    val n3 = count(4).filtered
                    val ids = readCameraPages(n3, 5) {
                        assertTrue(camera.columnText(Column.STATUS).all { it == ONLINE }, "Bước 4: các trang lọc chỉ có Online")
                    }
                    assertAll(
                        { assertEquals(total, count(4).total, "Bước 4: tổng sau chọn Online") },
                        { assertTrue(n3 <= n2, "Bước 4: n3 không lớn hơn n2") },
                            { assertEquals(n3, ids.size, "Bước 5: ghi đủ mã camera đang hiện") },
                        { assertTrue(ids.all { !it.isNullOrBlank() } && ids.toSet().size == ids.size, "Bước 5: mã có giá trị và không trùng") },
                        {
                            val records = readCameras(6)
                            val matching = records.filter { it.zone == zone && it.protocol == RTSP && it.isStatus(ONLINE) }
                            assertAll(
                                { assertStatusContract(records, 6) },
                                { assertEquals(n3, matching.size, "Bước 6: số camera khớp ba bộ lọc theo API") },
                                { assertTrue(ids.toSet() == matching.map { it.identity }.toSet(), "Bước 6: tập mã sau lọc khớp API") },
                            )
                        },
                    )
                }
            },
            {
                camera.resetFilters()
                awaitFiltered(initialRecords, total)
                assertAll(
                    { assertEquals(defaults, Filter.entries.map(camera::filterValue), "Bước 7: cả ba dropdown về mặc định") },
                    { assertEquals(TableCount(total, total), count(7), "Bước 7: dòng đếm T / T") },
                )
            },
        )
    }

    @Test
    @Tag("TCCAM_005") @Tag("HappyCase")
    @DisplayName("TCCAM_005 Định danh, vị trí, IP, kênh NVR, vendor và trường password")
    fun TCCAM_005() {
        openCamera()
        val records = readCameras(1)
        val location = EnvConfig.optional(LOCATION)
        val online = fixture(records, ONLINE_ID) {
            it.isAssignedOnline() && (it.location != null || (it.identity == EnvConfig.optional(ONLINE_ID) && location != null))
        }
        val configuredNvrAddress = EnvConfig.optional(NVR_ADDRESS)?.takeIf(ADDRESS_FORMAT::matches)
        val configuredNvrChannel = EnvConfig.optional(NVR_CHANNEL)?.takeIf(::validChannel)
        val nvr = fixture(records, NVR_ID) {
            it.protocol == NVR && nvrAddress(it, configuredNvrAddress) != null && nvrChannel(it, configuredNvrChannel) != null
        }
        val channelFormat = EnvConfig.optional(EN_CHANNEL)?.takeIf { CHANNEL_PLACEHOLDER in it }
        val blockers = listOfNotNull(
            "Bước 1–4, 7 cần camera Online đúng pre-condition có Vị trí lắp đặt".takeIf { online == null },
            "Bước 5, 7 cần camera NVR đã lưu IP:cổng và kênh".takeIf { nvr == null },
            "Bước 5 cần dev xác nhận mẫu $EN_CHANNEL với ký hiệu {channel}".takeIf { channelFormat == null },
        )
        recordBlockers(blockers)
        val onlineRow = online?.let(camera::rowDetails)
        val nvrRow = nvr?.let(camera::rowDetails)
        assertAll(
            {
                online?.let { id ->
                    val record = records.first { it.identity == id }
                    assertNotNull(onlineRow, "Bước 1: dòng camera Online")
                    val nameStyle = onlineRow.nameStyle
                    val idStyle = onlineRow.idStyle
                    assertNotNull(nameStyle, "Bước 2: kiểu chữ tên")
                    assertNotNull(idStyle, "Bước 2: kiểu chữ mã")
                    val nameSize = nameStyle.size
                    val idSize = idStyle.size
                    assertNotNull(nameSize, "Bước 2: kích thước chữ tên")
                    assertNotNull(idSize, "Bước 2: kích thước chữ mã")
                    val expectedLocation = record.location ?: location
                    assertAll(
                        { assertEquals(CAMERA_ICON, onlineRow.cameraIcon, "Bước 1: icon camera") },
                        { assertTrue(below(onlineRow.idBox, onlineRow.nameBox), "Bước 1: mã nằm dưới tên") },
                        { assertTrue(idStyle.font.contains(MONOSPACE) && idSize < nameSize && idStyle.color.isGray && idStyle.color.hex != nameStyle.color.hex, "Bước 2: mã monospace, nhỏ hơn và xám") },
                        { assertTrue(below(onlineRow.locationBox, onlineRow.zoneBox) && onlineRow.location == expectedLocation, "Bước 3: vị trí lắp đặt dưới tên khu vực") },
                        {
                            val ip = onlineRow.ipColor
                            val port = onlineRow.portColor
                            assertNotNull(ip, "Bước 4: màu IP")
                            assertNotNull(port, "Bước 4: màu cổng")
                            assertTrue(ADDRESS_FORMAT.matches(onlineRow.address.orEmpty()) && port.luminance > ip.luminance, "Bước 4: IP:cổng, cổng nhạt hơn IP")
                        },
                    )
                }
            },
            {
                nvr?.let { id ->
                    val record = records.first { it.identity == id }
                    assertNotNull(nvrRow, "Bước 5: dòng camera NVR")
                    assertAll(
                        { assertTrue(nvrRow.address == nvrAddress(record, configuredNvrAddress), "Bước 5: IP:cổng của NVR khớp fixture") },
                        {
                            if (channelFormat != null) {
                                val channel = nvrChannel(record, configuredNvrChannel).orEmpty()
                                assertTrue(nvrRow.channel == channelFormat.replace(CHANNEL_PLACEHOLDER, channel), "Bước 5: nhãn và số kênh NVR khớp fixture")
                            }
                        },
                    )
                }
            },
            {
                val result = cameraResult(6)
                val exposesPassword = CameraListSpec.exposesPassword(result)
                log.info("Bước 6: kiểm trường password trên GET /api/cameras, phát hiện={}", exposesPassword)
                val current = CameraListSpec.managementCameras(result).associateBy { it.identity }
                assertAll(
                    { assertFalse(exposesPassword, "Bước 6: response GET /api/cameras có trường password") },
                    {
                        if (online != null && onlineRow != null) {
                            compareDetail(current[online], onlineRow, locationRequired = true)
                        }
                    },
                    {
                        if (nvr != null && nvrRow != null) {
                            val record = current[nvr]
                            val expectedChannel = nvrChannel(records.first { it.identity == nvr }, configuredNvrChannel)
                            assertAll(
                                { compareDetail(record, nvrRow, locationRequired = false) },
                                {
                                    val channel = record?.reportedChannel
                                    val path = channel?.path ?: FIELD_UNKNOWN
                                    log.info("Bước 7: đường dẫn kênh NVR trong GET /api/cameras {}", path)
                                    assertTrue(expectedChannel != null && channel?.value == expectedChannel,
                                        "Bước 7: số kênh NVR trong API khớp fixture, trường $path")
                                    if (channelFormat != null && channel != null) {
                                        val expectedLabel = channelFormat.replace(CHANNEL_PLACEHOLDER, channel.value)
                                        assertTrue(nvrRow.channel == expectedLabel,
                                            "Bước 7: nhãn kênh NVR trong bảng khớp giá trị API tại $path")
                                    }
                                },
                            )
                        }
                    },
                )
            },
        )
        finishWithBlockers(blockers)
    }

    @Test
    @Tag("TCCAM_006") @Tag("HappyCase")
    @DisplayName("TCCAM_006 Nhãn, màu và API của ba trạng thái Authenticated")
    fun TCCAM_006() {
        openCamera()
        val records = readCameras(6)
        val auth = fixture(records, ONLINE_ID) { it.isAssignedOnline() }
        val noAuth = fixture(records, NO_AUTH_ID) { it.isNoAuth() }
        val unassigned = fixture(records, UNASSIGNED_ID) { it.hasNullEdge && it.aiModels?.size == 1 }
        val unassignedValue = EnvConfig.optional(AUTH_UNASSIGNED)
        val blockers = listOfNotNull(
            "Bước 1–2, 6 cần camera Online Basic Auth đúng pre-condition".takeIf { auth == null },
            "Bước 3, 6 cần camera No Auth đã gán Edge".takeIf { noAuth == null },
            "Bước 4, 6 cần camera chưa gán Edge có một mô hình AI".takeIf { unassigned == null },
            "Bước 6 cần dev xác nhận $AUTH_UNASSIGNED".takeIf { unassignedValue == null },
        )
        recordBlockers(blockers)
        assertAll(
            { auth?.let { checkAuth(it, AUTHENTICATED, AUTH_COLORS, 2) } },
            { noAuth?.let { checkAuth(it, NO_AUTH, NO_AUTH_COLORS, 3) } },
            { unassigned?.let { checkAuth(it, UNASSIGNED, UNASSIGNED_COLORS, 4) } },
            {
                val labels = camera.columnText(Column.AUTH)
                assertTrue(labels.isNotEmpty() && labels.all { it in AUTH_LABELS }, "Bước 5: mỗi dòng có đúng một trong ba nhãn xác thực")
            },
            {
                val current = readCameras(6).associateBy { it.identity }
                assertAll(
                    { auth?.let { assertAuthContract(current[it], AUTH_API, AUTHENTICATED) } },
                    { noAuth?.let { assertAuthContract(current[it], NO_AUTH_API, NO_AUTH) } },
                    {
                        if (unassigned != null && unassignedValue != null) {
                            assertAuthContract(current[unassigned], unassignedValue, UNASSIGNED)
                        }
                    },
                )
            },
        )
        finishWithBlockers(blockers)
    }

    @Test
    @Tag("TCCAM_007") @Tag("HappyCase")
    @DisplayName("TCCAM_007 Icon, màu, bộ lọc và API của Online và Offline")
    fun TCCAM_007() {
        openCamera()
        val records = readCameras(1)
        val online = fixture(records, ONLINE_ID) { it.isAssignedOnline() }
        val offline = fixture(records, OFFLINE_ID) { it.isStatus(OFFLINE) }
        val blockers = listOfNotNull(
            "Bước 1–2 cần camera Online Basic Auth, gán Edge, có Pig Counting, mô hình thứ hai và pipeline Running".takeIf { online == null },
            "Bước 3 cần giữ một camera Offline suốt lượt chạy".takeIf { offline == null },
        ).toMutableList()
        val onlineRow = online?.let(camera::rowStatus)
        val offlineRow = offline?.let(camera::rowStatus)
        val ids = camera.visibleRowIds()
        val statusOptions = camera.filterOptions(Filter.STATUS)
        val defaultStatus = camera.filterValue(Filter.STATUS)
        val rowStatuses = camera.columnText(Column.STATUS)
        val pageText = camera.pageText()
        val current = readCameras(6)
        val currentById = current.associateBy { it.identity }
        val originalById = records.associateBy { it.identity }
        val onlineStable = online != null && currentById[online]?.isAssignedOnline() == true
        val offlineStable = offline != null && currentById[offline]?.isStatus(OFFLINE) == true
        if (online != null && !onlineStable) blockers += "Bước 1–2 cần fixture Online giữ đủ điều kiện trong lượt"
        if (offline != null && !offlineStable) blockers += "Bước 3 camera từng Offline đã đổi trạng thái trước khi đối chiếu API"
        val changingIds = ids.filter { originalById[it]?.reportedStatus != currentById[it]?.reportedStatus }.toSet()
        if (changingIds.isNotEmpty()) blockers += "Bước 6 cần trạng thái API ổn định để đối chiếu các dòng vừa đổi trạng thái"
        recordBlockers(blockers)
        assertAll(
            { if (onlineStable) checkStatus(onlineRow, ONLINE, ONLINE_ICONS, STATUS_ONLINE_COLORS, "Bước 1–2") },
            { if (offlineStable) checkStatus(offlineRow, OFFLINE, OFFLINE_ICONS, STATUS_OFFLINE_COLORS, "Bước 3") },
            { assertStatusOptions(4, statusOptions, defaultStatus) },
            {
                assertAll(
                    { assertTrue(rowStatuses.isNotEmpty() && rowStatuses.all { it in STATUS_LABELS }, "Bước 5: mỗi dòng chỉ Online hoặc Offline") },
                    { assertFalse(pageText.contains(MEDIA_SERVER, ignoreCase = true), "Bước 5: toàn trang có chữ media server") },
                )
            },
            { assertStatusContract(current, 6) },
            {
                assertTrue(ids.isNotEmpty() && ids.size == rowStatuses.size &&
                    ids.zip(rowStatuses).filterNot { (id, _) -> id in changingIds }.all { (id, status) ->
                        id != null && currentById[id]?.isStatus(status) == true
                    }, "Bước 6: trạng thái từng dòng ổn định khớp API")
            },
        )
        finishWithBlockers(blockers)
    }

    @Test
    @Tag("TCCAM_008") @Tag("HappyCase")
    @DisplayName("TCCAM_008 Edge Device và nhãn AI Models")
    fun TCCAM_008() {
        openCamera()
        val records = readCameras(1)
        val online = fixture(records, ONLINE_ID) { it.isAssignedOnline() }
        val unassigned = fixture(records, UNASSIGNED_ID) { it.hasNullEdge && it.aiModels?.size == 1 }
        val noAi = fixture(records, NO_AI_ID) { it.reportedEdge != null && it.aiModels?.isEmpty() == true }
        val unassignedLabel = EnvConfig.optional(EN_UNASSIGNED)
        val blockers = listOfNotNull(
            "Bước 1, 3–4, 6 cần camera Online có Edge, Pig Counting, mô hình thứ hai và pipeline Running".takeIf { online == null },
            "Bước 1–2, 6 cần camera chưa gán Edge với một mô hình AI".takeIf { unassigned == null },
            "Bước 5–6 cần camera được gán Edge và không AI".takeIf { noAi == null },
            "Bước 1 cần dev xác nhận $EN_UNASSIGNED".takeIf { unassignedLabel == null },
        )
        recordBlockers(blockers)
        val edgeLabel = online?.let { camera.cameraCell(it, Column.EDGE) }
        val modelBadges = online?.let(camera::aiBadges).orEmpty()
        assertAll(
            {
                online?.let { id ->
                    val record = records.first { it.identity == id }
                    val badges = modelBadges
                    assertAll(
                        { assertTrue(edgeLabel == record.reportedEdge, "Bước 1: tên Edge trên bảng khớp fixture") },
                        { assertTrue(badges.any { it.label == PIG_COUNTING } && badges.none { it.label == UNIT_COUNTING }, "Bước 3: có Pig Counting, không có Unit Counting") },
                        { assertTrue(badges.isNotEmpty() && badges.map { it.label }.distinct().size == badges.size, "Bước 3: mỗi mô hình là một nhãn") },
                        { badges.forEach { assertBadgeColors(it, AI_COLORS, "Bước 4: nhãn mô hình") } },
                    )
                }
            },
            {
                unassigned?.let { id ->
                    assertAll(
                        { if (unassignedLabel != null) assertCell(id, Column.EDGE, unassignedLabel, 1) },
                        { assertColor(EDGE_GRAY, camera.cameraCellColor(id, Column.EDGE), "Bước 2: màu chữ chưa gán") },
                    )
                }
            },
            {
                noAi?.let { id ->
                    assertAll(
                        { assertCell(id, Column.AI, NO_AI, 5) },
                        { assertTrue(camera.cameraCellColor(id, Column.AI)?.isGray == true, "Bước 5: chữ No AI màu xám") },
                        { assertTrue(camera.aiBadges(id).isEmpty(), "Bước 5: không có nhãn tím") },
                    )
                }
            },
            {
                val current = readCameras(6).associateBy { it.identity }
                assertAll(
                    {
                        online?.let { id ->
                            val record = current[id]
                            assertNotNull(record, "Bước 6: còn bản ghi camera Online")
                            val models = record.aiModels
                            assertNotNull(models, "Bước 6: $.items[].aiModels là mảng mô hình")
                            val actualNames = modelBadges.map { it.label.normalizedLabel() }.sorted()
                            val expectedNames = models.map { it.normalizedLabel() }.sorted()
                            val edgePath = record.edgePath ?: FIELD_UNKNOWN
                            assertAll(
                                {
                                    assertTrue(record.edgeDevice != null && edgeLabel == record.edgeDevice,
                                        "Bước 6: $.items[].edgeDevice phải là chuỗi tên Edge, đường dẫn đọc được $edgePath")
                                },
                                { assertEquals(models.size, modelBadges.size, "Bước 6: số nhãn bằng số phần tử $.items[].aiModels") },
                                { assertTrue(expectedNames == actualNames, "Bước 6: từng nhãn mô hình khớp $.items[].aiModels") },
                            )
                        }
                    },
                    { unassigned?.let { assertTrue(current[it]?.hasNullEdge == true, "Bước 6: $.items[].edgeDevice có giá trị JSON null") } },
                    { noAi?.let { assertTrue(current[it]?.aiModels?.isEmpty() == true, "Bước 6: $.items[].aiModels rỗng ở camera không AI") } },
                )
            },
        )
        finishWithBlockers(blockers)
    }


    @Test
    @Tag("TCCAM_011") @Tag("HappyCase")
    @DisplayName("TCCAM_011 Kiểm ba thao tác, đóng xem và sửa, hủy xóa camera")
    fun TCCAM_011() {
        openCamera()
        val id = onlineFixture()
        val name = camera.rowDetails(id)?.name
        assertNotNull(name, "Bước 1: tên camera")
        val before = camera.metrics().map { it.value }
        assertTrue(before.size == 4 && before.none { it == null }, "Bước 1: đủ số ở bốn box")
        val actions = camera.actions(id)
        assertEquals(3, actions.size, "Bước 1: ba nút thao tác")
        assertTrue(actions[0].icon == "lucide-eye" && actions[1].icon?.startsWith("lucide-settings") == true &&
            actions[2].icon?.startsWith("lucide-trash") == true && actions.zipWithNext().all { (a,b) -> leftOf(a.box,b.box) },
            "Bước 1: mắt, bánh răng, thùng rác từ trái qua phải")
        actions.forEachIndexed { i, action ->
            val color = action.style.icon
            assertNotNull(color, "Bước 2: màu icon")
            assertColor(if (i == 2) "#E7000B" else "#4A5565", color, "Bước 2: màu thao tác")
        }
        camera.openDetails(id)
        assertTrue(camera.waitUntil { camera.dialogOpen() && camera.dialogTitle() == name }, "Bước 3: tên camera ở tiêu đề")
        val box = camera.dialogBox()
        assertNotNull(box, "Bước 3: kích thước hộp")
        assertTrue(kotlin.math.abs(box.x + box.width / 2 - 720) <= 2 && kotlin.math.abs(box.y + box.height / 2 - 450) <= 2,
            "Bước 3: hộp giữa màn hình")
        closeCameraDialog(4)
        camera.openEdit(id)
        assertTrue(camera.waitUntil { camera.dialogOpen() && INFO in camera.dialogText() && camera.editorId() == id },
            "Bước 5: Camera Info hiện đúng Camera ID")
        closeCameraDialog(6)
        camera.openDelete(id)
        assertTrue(camera.waitUntil { camera.deleteDialogMessage()?.let { name in it && id in it } == true },
            "Bước 7: hộp xóa nêu tên và mã")
        camera.cancelDelete()
        assertTrue(camera.waitUntil { !camera.dialogOpen() && camera.hasCamera(id) }, "Bước 8: hủy giữ camera")
        assertEquals(before, camera.metrics().map { it.value }, "Bước 8: bốn box không đổi")
        assertTrue(readCameras(9).singleOrNull { it.identity == id }?.name == name, "Bước 9: API còn mã và tên")
    }

    @Test
    @Tag("TCCAM_014") @Tag("EdgeCase")
    @DisplayName("TCCAM_014 Phân trang 50 camera và đối chiếu tổng với API")
    fun TCCAM_014() {
        openCamera()
        val total = readCameras(1).size
        val size = CameraManagementPage.PAGE_SIZE
        if (total <= size) abort<Nothing>("Blocked: cần ít nhất 51 camera")
        val label = requireConfig("SF_CAM_NEXT_PAGE_EN")
        assertTrue(camera.waitUntil { camera.visibleRowIds().size == size }, "Bước 1: trang đầu 50 dòng")
        val first = camera.visibleRowIds()
        assertEquals(TableCount(total, total), camera.tableCount(), "Bước 2: T / T")
        assertTrue(camera.nextCameraPage(label), "Bước 3: mở trang sau")
        val second = camera.visibleRowIds()
        assertEquals(minOf(size, total - size), second.size, "Bước 3: số dòng trang hai")
        val ids = first + second
        assertTrue(ids.none { it.isNullOrBlank() } && ids.distinct().size == ids.size, "Bước 3: mã không trùng")
        assertEquals(total, readCameras(4).size, "Bước 4: tổng camera API")
    }

    @Test
    @Tag("TCCAM_035") @Tag("HappyCase") @Tag("Android")
    @DisplayName("TCCAM_035 Bảng và hộp camera khi xoay màn hình Android")
    fun TCCAM_035() = mobileCamera()

    @Test
    @Tag("TCCAM_036") @Tag("HappyCase") @Tag("iOS")
    @DisplayName("TCCAM_036 Bảng và hộp camera khi xoay màn hình iOS")
    fun TCCAM_036() = mobileCamera()

    @Test
    @Tag("TCCAM_009") @Tag("HappyCase")
    @DisplayName("TCCAM_009 Trạng thái pipeline, màu và nút điều khiển theo API")
    fun TCCAM_009() {
        openCamera()
        val running = onlineFixture()
        val stopped = requireConfig("SF_CAM_STOPPED_ID")
        val configured = requireConfig("SF_CAM_CONFIGURED_ID")
        val unassigned = requireConfig(UNASSIGNED_ID)
        val empty = requireConfig(NO_AI_ID)
        val expected = mapOf(running to RUNNING, stopped to "stopped", configured to "configured", unassigned to UNREACHABLE)
        if (expected.size != 4 || empty in expected) abort<Nothing>("Blocked: cần năm camera riêng biệt")
        val inventory = readCameras(1)
        val matching = expected.mapValues { (id, state) ->
            val pipelines = inventory.singleOrNull { it.identity == id }?.pipelines
            assertNotNull(pipelines, "Bước 1: cần pipelines[].service và pipelines[].state")
            pipelines.filter { it.state == state }.ifEmpty {
                abort<List<CameraListSpec.Pipeline>>("Blocked: fixture cần ít nhất một service ở trạng thái $state")
            }
        }
        fun check(step: Int, id: String, label: String, colors: List<String>, buttons: Set<PipelineAction>) {
            val badges = camera.pipelineBadges(id, label)
            val services = matching.getValue(id)
            val count = services.size
            assertEquals(count, badges.size, "Bước $step: số nhãn theo service")
            badges.forEach {
                if (colors.size == 3) assertBadgeColors(it, colors, "Bước $step:")
                else {
                    assertColor(colors[0], it.style.background, "Bước $step: nền")
                    assertColor(colors[1], it.style.text, "Bước $step: chữ")
                }
            }
            val inventoryNames = inventory.single { it.identity == id }.pipelines.orEmpty().map { it.service }.toSet()
            services.forEach { service ->
                val target = PipelineTarget(id, service.service, inventoryNames)
                assertAll(
                    { assertTrue(camera.serviceHasStatus(target, label), "Bước $step: tên và nhãn của đúng service") },
                    { assertEquals(buttons, camera.serviceActions(target, label), "Bước $step: nút của đúng service") },
                )
            }
        }
        check(2, running, "Running", AUTH_COLORS.take(2), setOf(PipelineAction.RESTART, PipelineAction.STOP))
        check(3, stopped, requireConfig("SF_CAM_EN_STOPPED"), listOf("#FEF2F2", "#C10007", "#FFC9C9"), setOf(PipelineAction.START))
        check(4, configured, "Configured, not running", listOf("#FFF7ED", "#CA3500", "#FFD6A7"), setOf(PipelineAction.START, PipelineAction.STOP))
        check(5, unassigned, requireConfig(EN_UNREACHABLE), UNASSIGNED_COLORS, emptySet())
        assertCell(empty, Column.PIPELINE, requireConfig("SF_CAM_EN_NO_AI_SERVICE"), 6)
        assertTrue(camera.pipelineControls(empty).isEmpty(), "Bước 6: không có nút")
        val after = readCameras(7).associateBy { it.identity }
        expected.forEach { (id, state) ->
            assertTrue(after[id]?.pipelines?.filter { it.state == state }?.toSet() == matching.getValue(id).toSet(),
                "Bước 7: đúng service và state trong pipelines")
        }
        assertEquals(emptyList<String>(), after[empty]?.pipelineStates, "Bước 7: camera không AI có pipelines rỗng")
    }

    @Test
    @Tag("TCCAM_012") @Tag("HappyCase")
    @DisplayName("TCCAM_012 Chi tiết camera Online và Offline khớp bảng và API")
    fun TCCAM_012() {
        openCamera()
        val labels = requireConfig("SF_CAM_DETAIL_LABELS_EN").split('|').map(String::trim)
        if (labels.size != 12 || labels.any(String::isBlank)) abort<Nothing>("Blocked: cần 12 nhãn EN theo I268")
        val online = onlineFixture()
        val offline = fixture(readCameras(1), OFFLINE_ID) { it.isStatus(OFFLINE) }
            ?: abort<String>("Blocked: cần camera Offline")
        fun details(id: String, step: Int): List<String> {
            val name = camera.rowDetails(id)?.name
            assertNotNull(name, "Bước $step: tên camera")
            camera.openDetails(id)
            assertTrue(camera.waitUntil { camera.dialogOpen() && camera.dialogTitle() == name }, "Bước $step: tiêu đề camera")
            val box = camera.dialogBox()
            val close = camera.closeBox()
            assertNotNull(box, "Bước $step: hộp chi tiết")
            assertNotNull(close, "Bước $step: nút X")
            assertTrue(kotlin.math.abs(box.x + box.width / 2 - 720) <= 2 && kotlin.math.abs(box.y + box.height / 2 - 450) <= 2 &&
                close.x > 720 && close.y < 450, "Bước $step: hộp ở giữa, X trên phải")
            assertEquals(labels, camera.detailLabels(), "Bước $step: thứ tự 12 nhãn")
            val values = camera.detailValues()
            assertTrue(values.size == 12 && values.first() == id && values.none(String::isBlank), "Bước $step: mã và 12 giá trị")
            return values
        }
        val models = camera.aiBadges(online).map { it.label }
        val pipeline = camera.cameraCell(online, Column.PIPELINE).orEmpty().lines().filter(String::isNotBlank)
        val first = details(online, 1)
        assertTrue(first[8] == ONLINE && models.isNotEmpty() && models.all { it in first[10] } &&
            pipeline.isNotEmpty() && pipeline.all { it in first[11] }, "Bước 3: Online, mô hình và pipeline khớp bảng")
        closeCameraDialog(4)
        val second = details(offline, 5)
        assertTrue(second[8] == OFFLINE && second.none { it.contains("media server", true) ||
            Regex("""\b[A-Z]+_[A-Z_]+\b|Exception|Traceback""").containsMatchIn(it) }, "Bước 6: Offline, không lộ lỗi kỹ thuật")
        closeCameraDialog(6)
        val records = readCameras(7)
        for (values in listOf(first, second)) {
            val record = records.singleOrNull { it.identity == values.first() }
            assertNotNull(record, "Bước 7: API còn camera")
            assertTrue(listOf("physicalLocation", "protocol", "model").all(record::hasField) &&
                values[2] == (record.location ?: "—") && values[4] == (record.protocol ?: "—") &&
                values[6] == (record.model ?: "—"), "Bước 7: vị trí, giao thức, model và giá trị null")
        }
    }

    @Test
    @Tag("TCCAM_034") @Tag("EdgeCase")
    @DisplayName("TCCAM_034 Camera chưa gán Edge có pipeline không kết nối và không có nút")
    fun TCCAM_034() {
        openCamera()
        val records = readCameras(1)
        val id = fixture(records, UNASSIGNED_ID) { it.hasNullEdge && it.aiModels?.size == 1 }
            ?: abort<String>("Blocked: cần một camera chưa gán Edge có một mô hình")
        val total = camera.metrics().first().value
        val label = requireConfig(EN_UNREACHABLE)
        val unassigned = requireConfig(EN_UNASSIGNED)
        checkAuth(id, UNASSIGNED, UNASSIGNED_COLORS, 2)
        assertCell(id, Column.EDGE, unassigned, 2)
        assertColor("#99A1AF", camera.cameraCellColor(id, Column.EDGE), "Bước 2: chữ chưa gán")
        assertCell(id, Column.PIPELINE, label, 2)
        assertTrue(camera.pipelineControls(id).isEmpty(), "Bước 2: không có nút điều khiển")
        camera.openEdit(id)
        assertTrue(camera.waitUntil { camera.dialogOpen() && camera.edgeReadOnly(UNASSIGNED) }, "Bước 3: Edge chỉ đọc")
        closeCameraDialog(4)
        camera.openDetails(id)
        assertTrue(camera.waitUntil { camera.detailValues().let { it.size == 12 && it[9] == unassigned && label in it[11] } },
            "Bước 4: Edge và pipeline trong hộp chi tiết")
        closeCameraDialog(4)
        val current = readCameras(5)
        val row = current.singleOrNull { it.identity == id }
        assertNotNull(row, "Bước 5: có camera")
        assertTrue(row.hasNullEdge && row.pipelineStates == listOf(UNREACHABLE) && current.size == total && id in readCameraPages(current.size, 5),
            "Bước 5: edgeDevice null, pipeline unreachable, tổng gồm camera")
    }

    private val wizard by lazy { camera.onSameTab(::CameraWizardPage) }

    private fun addForm(): CameraWizardPage.Basics {
        val data = CameraWizardPage.Basics(requireConfig("SF_CAM_TEST_NAME"), "TCCAM-$runId",
            requireConfig(ZONE_ONE), requireConfig("SF_CAM_TEST_VENDOR"))
        camera.openAdd()
        assertTrue(wizard.waitUntil { wizard.infoVisible() }, "Bước 1: mở Camera Info")
        wizard.fillBasics(data)
        assertEquals(data, wizard.basics(), "Bước 1: giữ dữ liệu bước đầu")
        return data
    }

    private fun toConnections(step: Int) {
        wizard.next()
        assertTrue(wizard.waitUntil { wizard.connectionsVisible() }, "Bước $step: mở Connections")
    }

    private fun closeWithoutAdding(step: Int, id: String) {
        closeCameraDialog(step)
        assertFalse(camera.hasCamera(id) || readCameras(step).any { it.identity == id }, "Bước $step: chưa tạo camera")
    }

    @Test
    @Tag("TCCAM_019") @Tag("NegativeCase")
    @DisplayName("TCCAM_019 Bước đầu chặn mã trùng nhưng cho phép trùng tên")
    fun TCCAM_019() {
        openCamera()
        val id = onlineFixture()
        val name = camera.rowDetails(id)?.name
        assertNotNull(name, "Bước 1: tên camera đang có")
        val duplicate = CameraWizardPage.Basics(name, id, requireConfig(ZONE_ONE), "Hikvision")
        val error = requireConfig("SF_CAM_EN_VALIDATION")
        camera.openAdd()
        assertTrue(wizard.waitUntil { wizard.infoVisible() }, "Bước 1: Camera Info")
        wizard.next()
        assertTrue(wizard.waitUntil { wizard.infoVisible() && wizard.idBorder().isRed }, "Bước 2: chặn để trống")
        wizard.fillBasics(duplicate)
        assertEquals(duplicate, wizard.basics(), "Bước 3: dữ liệu camera")
        wizard.next()
        assertTrue(wizard.waitUntil { wizard.infoVisible() && wizard.idBorder().isRed &&
            !wizard.nameBorder().isRed && wizard.validationVisible(error) }, "Bước 4: lỗi mã, không lỗi tên")
        assertEquals(duplicate, wizard.basics(), "Bước 4: giữ dữ liệu sau lỗi")
        val unique = "TCCAM-$runId"
        wizard.changeId(unique)
        assertEquals(duplicate.copy(id = unique), wizard.basics(), "Bước 5: chỉ đổi mã")
        toConnections(6)
        assertColor("#00A63E", wizard.completedStepColor(), "Bước 6: tick xanh lá")
        closeWithoutAdding(7, unique)
    }

    @Test
    @Tag("TCCAM_020") @Tag("HappyCase")
    @DisplayName("TCCAM_020 Quay lại giữ dữ liệu, hủy xóa dữ liệu nháp")
    fun TCCAM_020() {
        openCamera()
        val total = count(1).total
        val previous = requireConfig("SF_CAM_EN_PREVIOUS")
        val ip = requireConfig(TEST_IP)
        val data = addForm()
        val actions = listOf("Cancel", "Next Step")
        assertEquals(actions, wizard.footerButtons(), "Bước 2: hủy và tiếp theo")
        toConnections(2)
        assertEquals(listOf(previous) + actions, wizard.footerButtons(), "Bước 3: thứ tự nút")
        assertColor("#155DFC", wizard.nextColor(), "Bước 3: màu nút tiếp theo")
        wizard.enterIp(ip)
        wizard.previous(previous)
        assertTrue(wizard.waitUntil { wizard.infoVisible() && wizard.basics() == data }, "Bước 4: giữ dữ liệu")
        toConnections(5)
        assertTrue(wizard.ipValue() == ip, "Bước 5: giữ IP")
        wizard.cancel()
        assertTrue(camera.waitUntil { !camera.dialogOpen() && !camera.hasCamera(data.id) }, "Bước 6: hủy không thêm camera")
        assertEquals(total, count(6).total, "Bước 6: tổng không đổi")
        camera.openAdd()
        assertTrue(wizard.waitUntil { wizard.infoVisible() && wizard.infoFieldsEmpty() },
            "Bước 7: các ô nhập của form mới không giữ dữ liệu nháp")
        closeWithoutAdding(7, data.id)
    }

    @Test
    @Tag("TCCAM_021") @Tag("HappyCase")
    @DisplayName("TCCAM_021 Giao thức, cổng và kênh NVR trong bước kết nối")
    fun TCCAM_021() {
        openCamera()
        val data = addForm()
        toConnections(1)
        val labels = listOf("Protocol", "Camera IP Address", "Port", "Main Stream URL", requireConfig("SF_CAM_EN_SUB_STREAM"))
        assertEquals(labels, wizard.connectionLabels(), "Bước 2: thứ tự và không có dấu bắt buộc")
        assertEquals(RTSP, wizard.protocol(), "Bước 2: giao thức mặc định")
        assertEquals("554", wizard.portValue(), "Bước 2: cổng mặc định")
        val placeholder = requireConfig("SF_CAM_STREAM_PLACEHOLDER")
        assertTrue(labels.takeLast(2).all { wizard.placeholder(it) == placeholder }, "Bước 2: placeholder hai luồng")
        assertEquals(listOf(RTSP, "ONVIF", NVR), wizard.protocols(), "Bước 3: ba giao thức")
        wizard.selectProtocol(NVR)
        val nvr = requireConfig(NVR_IP_LABEL)
        val channel = requireConfig(NVR_CHANNEL_FIELD)
        assertEquals(labels + listOf(nvr, channel), wizard.connectionLabels(), "Bước 4: thêm IP NVR và kênh")
        assertEquals("", wizard.typeChannel(channel, "abc"), "Bước 5: không nhận chữ")
        assertEquals("4", wizard.typeChannel(channel, "4"), "Bước 6: nhận kênh 4")
        wizard.selectProtocol(RTSP)
        assertFalse(wizard.visibleField(nvr) || wizard.visibleField(channel), "Bước 7: ẩn cả hai ô")
        closeWithoutAdding(8, data.id)
    }

    private fun invalidAddress(value: String, step: Int) {
        val message = requireConfig("SF_CAM_EN_IPV4_ERROR")
        val port = wizard.portValue()
        wizard.enterIp(value)
        wizard.next()
        assertTrue(wizard.waitUntil { wizard.connectionsVisible() && wizard.ipErrorVisible(message) &&
            wizard.ipValue() == value && wizard.portValue() == port }, "Bước $step: sai định dạng, giữ IP và cổng")
    }

    private fun duplicateAddress(existing: ManagementCamera) {
        val ip = existing.ip ?: abort<String>("Blocked: thiếu IP đối chứng")
        val port = existing.port ?: abort<String>("Blocked: thiếu cổng đối chứng")
        wizard.enterIp(ip)
        wizard.enterPort(port)
        wizard.next()
        assertTrue(wizard.waitUntil { wizard.connectionsVisible() && wizard.ipValue() == ip &&
            wizard.portValue() == port && listOfNotNull(existing.name, existing.identity).any(wizard::ipErrorVisible) },
            "Bước 5: báo trùng IP và cổng với đúng camera")
    }

    @Test
    @Tag("TCCAM_022") @Tag("NegativeCase")
    @DisplayName("TCCAM_022 Kiểm tra địa chỉ sai định dạng và trùng kết nối camera")
    fun TCCAM_022() {
        openCamera()
        val online = onlineFixture()
        val existing = readCameras(1).single { it.identity == online }
        val data = addForm()
        toConnections(1)
        val values = requireConfig(INVALID_IPS).split('|')
        if (values.size != 3) abort<Nothing>("Blocked: cần ba chuỗi sai theo G278")
        values.forEachIndexed { index, ip -> invalidAddress(ip, index + 2) }
        duplicateAddress(existing)
        wizard.selectProtocol(NVR)
        wizard.enterIp(requireConfig(TEST_IP))
        wizard.enterPort("554")
        wizard.enterField(requireConfig(NVR_IP_LABEL), requireConfig(NVR_ADDRESS).substringBefore(':'))
        wizard.enterField(requireConfig(NVR_CHANNEL_FIELD), requireConfig(NVR_CHANNEL))
        val id = requireConfig(NVR_ID)
        wizard.next()
        assertTrue(wizard.waitUntil { wizard.connectionsVisible() && camera.dialogText().any { id in it } },
            "Bước 6: nêu đúng camera trùng kênh NVR")
        closeWithoutAdding(7, data.id)
    }

    @Test
    @Tag("TCCAM_032") @Tag("NegativeCase")
    @DisplayName("TCCAM_032 Chặn tên trống, IP sai và trùng khi sửa, đóng không lưu")
    fun TCCAM_032() {
        openCamera()
        val edit = requireConfig("SF_CAM_EDIT_ID")
        val online = onlineFixture()
        val records = readCameras(1)
        val original = records.singleOrNull { it.identity == edit && it.identity != online }
            ?: abort<ManagementCamera>("Blocked: cần camera sửa khác camera online")
        val existing = records.single { it.identity == online }
        camera.openEdit(edit)
        wizard.changeName("")
        assertEquals("", wizard.basics().name, "Bước 1: tên trống")
        wizard.next()
        assertTrue(wizard.waitUntil { wizard.infoVisible() && wizard.nameBorder().isRed }, "Bước 2: giữ bước 1")
        wizard.changeName(existing.name ?: abort<String>("Blocked: thiếu tên camera đối chứng"))
        toConnections(3)
        invalidAddress(requireConfig(INVALID_IPS).split('|').last(), 4)
        duplicateAddress(existing)
        closeCameraDialog(6)
        val current = readCameras(7).singleOrNull { it.identity == edit }
        assertNotNull(current, "Bước 7: API còn camera sửa")
        assertTrue(current.name == original.name && current.ip == original.ip && current.port == original.port,
            "Bước 7: giữ tên, IP và cổng cũ")
    }

    private fun onlineFixture(): String {
        val id = fixture(readCameras(1), ONLINE_ID) { it.isAssignedOnline() }
            ?: abort<String>("Blocked: cần camera Online đúng fixture")
        assertTrue(camera.waitUntil { camera.hasCamera(id) }, "Bước 1: bảng có camera Online")
        return id
    }

    private fun closeCameraDialog(step: Int) {
        camera.closeDetails()
        assertTrue(camera.waitUntil { !camera.dialogOpen() }, "Bước $step: đóng hộp bằng X")
    }

    @Test
    @Tag("TCCAM_015") @Tag("RecoveryCase")
    @DisplayName("TCCAM_015 Đồng bộ trạng thái mất mạng, nối lại và làm mới bảng camera")
    fun TCCAM_015() {
        openCamera()
        val id = onlineFixture()
        val initial = camera.metrics().map { it.value }
        val active = initial[1]
        val inactive = initial[2]
        assertNotNull(active, "Bước 1: Online")
        assertNotNull(inactive, "Bước 1: Offline")
        assertEquals(ONLINE, camera.rowStatus(id)?.label, "Bước 1: camera Online")
        CameraApiClient(browserToken(2)).use { api ->
            verifyCameraRecovery(camera, { online ->
                val result = api.list()
                result.status == 200 && CameraListSpec.managementCameras(result)
                    .singleOrNull { it.identity == id }?.cameraStatus == (if (online) "online" else "offline")
            }, { online ->
                val difference = if (online) 0 else 1
                val values = camera.metrics().map { it.value }
                values.getOrNull(1) == active - difference && values.getOrNull(2) == inactive + difference &&
                    camera.rowStatus(id)?.label == (if (online) ONLINE else OFFLINE)
            })
        }
        val document = camera.documentIdentity()
        clearNetwork()
        camera.refreshAll()
        assertTrue(camera.waitUntil {
            apiCalls().any { it.method == "GET" && it.path == "$API/cameras" && it.status == 200 } &&
                camera.metrics().map { it.value } == initial && camera.hasCamera(id)
        }, "Bước 8: Refresh All tải lại bảng và bốn box")
        assertEquals(document, camera.documentIdentity(), "Bước 8: không tải lại trang")
        val records = readCameras(8)
        assertEquals(TableCount(records.size, records.size), count(8), "Bước 8: tổng sau làm mới")
        val rows = camera.visibleRowIds()
        assertEquals(minOf(PAGE_SIZE, records.size), rows.size, "Bước 8: số dòng")
        for (key in rows) {
            assertNotNull(key, "Bước 8: mã camera")
            val item = records.singleOrNull { it.identity == key }
            assertNotNull(item, "Bước 8: API có mã camera")
            assertTrue(camera.rowStatus(key)?.label.equals(item.cameraStatus, true), "Bước 8: trạng thái camera")
            val auth = when (item.authStatus) {
                AUTH_API -> AUTHENTICATED
                NO_AUTH_API -> NO_AUTH
                requireConfig(AUTH_UNASSIGNED) -> UNASSIGNED
                else -> throw AssertionError("Bước 8: trạng thái xác thực không hợp lệ")
            }
            assertEquals(auth, camera.authBadge(key)?.label, "Bước 8: nhãn xác thực")
            val pipelines = item.pipelines
            assertNotNull(pipelines, "Bước 8: cần tên và trạng thái của pipelines")
            if (pipelines.isEmpty()) assertCell(key, Column.PIPELINE, requireConfig("SF_CAM_EN_NO_AI_SERVICE"), 8)
            val names = pipelines.map { it.service }.toSet()
            for ((service, state) in pipelines) {
                val label = when (state) {
                    RUNNING -> "Running"
                    UNREACHABLE -> requireConfig(EN_UNREACHABLE)
                    "stopped" -> requireConfig("SF_CAM_EN_STOPPED")
                    "configured" -> "Configured, not running"
                    else -> throw AssertionError("Bước 8: trạng thái pipeline không hợp lệ")
                }
                assertTrue(camera.serviceHasStatus(PipelineTarget(key, service, names), label), "Bước 8: nhãn đúng với service trong API")
            }
        }
    }

    private fun mobileCamera() {
        loginAs(waitForSidebar = false)
        val started = System.nanoTime()
        camera.navigate(CameraManagementPage.PATH)
        assertTrue(camera.waitUntil(OPEN_LIMIT) { camera.isCameraTableVisible() && navBar.mobileMenuVisible() &&
            !navBar.mobileSidebarVisible() } && TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - started) <= OPEN_LIMIT,
            "Bước 1: trang mở trong 10 giây và sidebar thu gọn")
        val id = onlineFixture()
        val boxes = camera.metrics().map { it.box }
        assertTrue(boxes.size == 4 && sameRow(boxes[0], boxes[1]) && sameRow(boxes[2], boxes[3]) &&
            below(boxes[2], boxes[0]) && leftOf(boxes[0], boxes[1]) && leftOf(boxes[2], boxes[3]) &&
            !camera.hasHorizontalScroll(), "Bước 2: bốn box xếp hai cột")
        assertTrue(camera.tableScrollsWithinContainer(exercise = true) && !camera.hasHorizontalScroll(), "Bước 3: chỉ bảng cuộn ngang")
        camera.openDetails(id)
        assertTrue(camera.waitUntil { camera.dialogOpen() && camera.dialogFits() }, "Bước 4: hộp chi tiết vừa màn hình")
        closeCameraDialog(5)
        camera.openDelete(id, touch = true)
        assertTrue(camera.waitUntil { camera.dialogOpen() && camera.dialogFits() }, "Bước 5: hộp xóa vừa màn hình")
        camera.cancelDelete()
        assertTrue(camera.waitUntil { !camera.dialogOpen() && camera.hasCamera(id) }, "Bước 6: hủy giữ camera")
        camera.openAdd()
        checkEditor(7)
        closeCameraDialog(8)
        camera.openEdit(id)
        checkEditor(8)
        assertEquals(id, camera.editorId(), "Bước 8: đúng camera cần sửa")
        camera.setViewport(844, 390)
        assertTrue(camera.waitUntil { camera.dialogFits() && !camera.hasHorizontalScroll() }, "Bước 9: hộp vừa màn ngang")
        closeCameraDialog(10)
        assertTrue(camera.hasCamera(id) && readCameras(10).any { it.identity == id }, "Bước 10: camera còn sau khi đóng")
    }

    private fun checkEditor(step: Int) {
        assertTrue(camera.waitUntil { camera.dialogOpen() && INFO in camera.dialogText() &&
            camera.dialogFits() && camera.singleColumnEditor() && wizard.stepsFit() && !camera.hasHorizontalScroll() },
            "Bước $step: Camera Info một cột, nút dưới hộp không bị che")
    }

    private fun openCamera() {
        if (!EnvConfig.hasCredentials(Role.SYSTEM_ADMIN)) {
            abort<Nothing>("Blocked: trước bước 1 cần tài khoản System Admin qua EnvConfig")
        }
        loginAs()
        camera.setViewport(1440, 900)
        val start = System.nanoTime()
        fun elapsedMs() = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start)
        fun remainingMs() = (OPEN_LIMIT - elapsedMs()).coerceAtLeast(1)
        navBar.clickMenu(TITLE_EN, settleMs = 1, timeoutMs = remainingMs())
        assertTrue(camera.waitForPath(CameraManagementPage.PATH, remainingMs()), "Bước 1: URL /camera-management trong 10 giây")
        assertTrue(camera.waitForTitle(TITLE_EN, remainingMs()), "Bước 1: hiện trang Camera Management trong 10 giây")
        assertTrue(camera.waitUntil(remainingMs()) {
            camera.isCameraTableVisible() && navBar.menuBackground(TITLE_EN).matches(NavBarPage.ACTIVE_BG)
        } && elapsedMs() <= OPEN_LIMIT, "Bước 1: bảng camera và sidebar active trong 10 giây")
    }

    private fun waitForCameraRows(records: List<ManagementCamera>, step: Int) {
        if (records.isNotEmpty()) assertTrue(camera.waitUntil { camera.visibleRowIds().isNotEmpty() }, "Bước $step: bảng đã tải các dòng camera")
    }

    private fun browserToken(step: Int): String {
        val token = loginPage.storedSessionToken()
        assertNotNull(token, "Bước $step: thiếu cpf_token của phiên UI")
        return token
    }

    private fun cameraResult(step: Int): ApiResult {
        val result = CameraApiClient(browserToken(step)).use { it.list() }
        assertEquals(200, result.status, "Bước $step: GET /api/cameras")
        return result
    }

    private fun readCameras(step: Int): List<ManagementCamera> = CameraListSpec.managementCameras(cameraResult(step))

    private fun changeLanguage(code: String, title: String, step: Int) {
        fun matchingRequests() = startedRequests().filter {
            it.path == API || it.path.startsWith("$API/") || it.type == DOCUMENT
        }
        camera.waitUntil {
            val previous = matchingRequests().lastOrNull()
            previous == null || TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - previous.observedAtNanos) >= NETWORK_IDLE
        }
        val originalDocument = camera.documentIdentity()
        clearNetwork()
        navBar.clickLanguage(code)
        assertTrue(camera.waitForTitle(title, OPEN_LIMIT), "Bước $step: trang đổi sang $code")
        camera.waitUntil(NETWORK_WINDOW) { matchingRequests().isNotEmpty() }
        val requests = matchingRequests()
        assertAll(
            { assertEquals(originalDocument, camera.documentIdentity(), "Bước $step: giữ document khi chuyển $code") },
            {
                assertTrue(requests.isEmpty()) {
                    val routes = requests.joinToString { "$step: " + it.method + " " + it.path + " (" + it.type + ")" }
                    "Bước $step: phát sinh request khi chuyển $code. $routes"
                }
            },
        )
    }

    private fun awaitFiltered(expected: List<ManagementCamera>, total: Int) {
        val expectedCount = TableCount(expected.size, total)
        val expectedIds = expected.mapNotNull { it.identity }.toSet()
        camera.waitUntil {
            camera.tableCount() == expectedCount && camera.visibleRowIds().let { ids ->
                ids.size == minOf(expected.size, PAGE_SIZE) && ids.all { it in expectedIds }
            }
        }
    }

    private fun readCameraPages(total: Int, step: Int, observePage: () -> Unit = {}): List<String?> = buildList {
        val pages = (total - 1).coerceAtLeast(0) / PAGE_SIZE + 1
        val next = if (pages > 1) requireConfig("SF_CAM_NEXT_PAGE_EN") else null
        repeat(pages) { index ->
            if (index > 0 && next != null) assertTrue(camera.nextCameraPage(next), "Bước $step: sang trang camera tiếp theo")
            observePage()
            addAll(camera.visibleRowIds())
        }
    }

    private fun count(step: Int): TableCount {
        val count = camera.tableCount()
        assertNotNull(count, "Bước $step: dòng đếm n / tổng Camera")
        return count
    }

    private fun fixture(records: List<ManagementCamera>, key: String, matches: (ManagementCamera) -> Boolean): String? {
        val id = EnvConfig.optional(key)
        return records.firstOrNull { (id == null || it.identity == id) && it.identity != null && matches(it) }?.identity
    }

    private fun ManagementCamera.isStatus(status: String) = reportedStatus.equals(status, ignoreCase = true)

    private fun ManagementCamera.isNoAuth(): Boolean = reportedEdge != null &&
        (authType?.normalizedLabel() ?: if (identity == EnvConfig.optional(NO_AUTH_ID)) null else authStatus?.normalizedLabel())
            .let { it == NO_AUTH_CANONICAL || (it == null && identity == EnvConfig.optional(NO_AUTH_ID)) }

    private fun ManagementCamera.isAssignedOnline(): Boolean = isStatus(ONLINE) && isBasicAuth() &&
        reportedEdge != null && (if (hasField("pipelines")) pipelineStates?.contains("running") == true
            else pipelineStatus.equals(RUNNING, ignoreCase = true)) &&
        aiModels?.map { it.normalizedLabel() }?.toSet()?.let { it.size >= 2 && PIG_COUNTING.normalizedLabel() in it } == true

    private fun ManagementCamera.isBasicAuth(): Boolean {
        val mode = authType ?: EnvConfig.optional(ONLINE_AUTH_MODE).takeIf { identity == EnvConfig.optional(ONLINE_ID) }
        return mode?.normalizedLabel() in BASIC_AUTH_TYPES
    }

    private fun String.normalizedLabel(): String = trim().lowercase(Locale.ROOT).replace(LABEL_SEPARATOR, "")

    private fun assertStatusContract(records: List<ManagementCamera>, step: Int) {
        val actualPath = if (records.any { it.hasField("status") }) "$.items[].status" else "chưa xác định"
        assertTrue(records.isNotEmpty() && records.all { it.cameraStatus in STATUS_API },
            "Bước $step: yêu cầu $.items[].cameraStatus có giá trị online/offline, trường thực tế $actualPath")
    }

    private fun assertStatusOptions(
        step: Int,
        options: List<String> = camera.filterOptions(Filter.STATUS),
        default: String? = camera.filterValue(Filter.STATUS),
    ) {
        assertEquals(listOf(default, ONLINE, OFFLINE).toSet(), options.toSet(), "Bước $step: mặc định và đúng hai lựa chọn Online/Offline")
        assertTrue(default != null && default !in STATUS_LABELS && options.size == 3 && options.firstOrNull() == default,
            "Bước $step: lựa chọn mặc định và không có lựa chọn trùng")
    }

    private fun validChannel(value: String): Boolean = value.toIntOrNull()?.let { it >= 0 } == true

    private fun nvrChannel(record: ManagementCamera, configured: String?): String? =
        record.reportedChannel?.value ?: configured.takeIf { record.identity == EnvConfig.optional(NVR_ID) }

    private fun nvrAddress(record: ManagementCamera, configured: String?): String? {
        val ip = record.reportedIp
        val port = record.port
        val reported = if (ip != null && port != null) "$ip:$port" else ip
        return reported?.takeIf(ADDRESS_FORMAT::matches) ?: configured.takeIf { record.identity == EnvConfig.optional(NVR_ID) }
    }

    private fun compareDetail(record: ManagementCamera?, row: CameraManagementPage.RowDetails, locationRequired: Boolean) {
        assertNotNull(record, "Bước 7: còn bản ghi camera trong GET /api/cameras")
        assertAll(
            { assertTrue(record.name != null && row.name == record.name, "Bước 7: tên camera khớp API") },
            { assertTrue(record.cameraId != null && row.id == record.cameraId, "Bước 7: yêu cầu $.items[].cameraId, mã thực tế có thể ở $.items[].id") },
            { assertTrue(record.zone != null && row.zone == record.zone, "Bước 7: khu vực khớp API") },
            {
                val displayedLocation = row.location?.takeUnless { it in EMPTY_CELL_LABELS }
                assertTrue((!locationRequired || record.location != null) && displayedLocation == record.location,
                    "Bước 7: $.items[].physicalLocation khớp bảng")
            },
            { assertTrue(record.ip != null && record.port != null && row.address == (record.ip + ":" + record.port), "Bước 7: $.items[].ip và $.items[].port khớp bảng") },
            { assertTrue(record.vendor != null && row.vendor == record.vendor, "Bước 7: vendor khớp API") },
        )
    }

    private fun assertDeleteMessage(name: String, id: String) {
        val message = camera.deleteDialogMessage().orEmpty()
        val prefix = "$name ($id)"
        val suffix = " sẽ bị xoá. Không thể hoàn tác."
        assertAll(
            { assertTrue(message.startsWith(prefix), "Bước 6: câu xác nhận có đúng tên và mã camera ở đầu") },
            { assertTrue(message.removePrefix(prefix) == suffix, "Bước 6: nội dung sau tên và mã camera") },
        )
    }

    private fun assertPipelineLabel(id: String, expected: String) {
        val labels = camera.cameraCell(id, Column.PIPELINE).orEmpty().lineSequence().map(String::trim)
        assertTrue(labels.any { it == expected }, "Bước 4: thiếu nhãn pipeline " + expected)
    }

    private fun assertCell(id: String, column: Column, value: String, step: Int) =
        assertEquals(value, camera.cameraCell(id, column), "Bước $step: nhãn cột $column")

    private fun assertOutlined(control: Control?, step: String) {
        val actual = control
        assertNotNull(actual, "$step hiện")
        assertAll(
            { assertEquals(REFRESH_ICON, actual.icon, "$step có icon xoay") },
            { assertTrue(actual.style.border.a > 0 && actual.style.border.isGray, "$step có viền xám") },
        )
    }

    private fun assertAuthContract(record: ManagementCamera?, value: String, label: String) =
        assertTrue(record?.authStatus == value, "Bước 6: $.items[].authStatus sai giá trị contract $label")

    private fun checkAuth(id: String, label: String, colors: List<String>, step: Int) {
        val badge = camera.authBadge(id)
        assertNotNull(badge, "Bước $step: nhãn xác thực xuất hiện")
        assertAll(
            { assertEquals(label, badge.label, "Bước $step: nhãn xác thực") },
            { assertBadgeColors(badge, colors, "Bước $step: màu nhãn xác thực") },
        )
    }

    private fun assertBadgeColors(badge: Badge, colors: List<String>, step: String) {
        assertAll(
            { assertColor(colors[0], badge.style.background, "$step nền") },
            { assertColor(colors[1], badge.style.text, "$step chữ") },
            { assertColor(colors[2], badge.style.border, "$step viền") },
        )
    }

    private fun checkStatus(status: CameraManagementPage.RowStatus?, label: String, icons: Set<String>, colors: List<String>, step: String) {
        assertNotNull(status, "$step: cột Camera Status của fixture")
        assertAll(
            { assertEquals(label, status.label, "$step: nhãn Camera Status") },
            { assertTrue(status.icon in icons, "$step: hình icon Camera Status") },
            { assertColor(colors[0], status.iconColor, "$step: màu icon") },
            { assertColor(colors[1], status.textColor, "$step: màu chữ") },
        )
    }

    private fun recordBlockers(reasons: List<String>) {
        reasons.forEach { log.info("Blocked: {}", it) }
    }

    private fun finishWithBlockers(reasons: List<String>) {
        if (reasons.isNotEmpty()) abort<Nothing>("Blocked: " + reasons.joinToString(" | "))
    }

    companion object {
        private const val UNREACHABLE = "unreachable"
        private const val EN_UNREACHABLE = "SF_CAM_EN_UNREACHABLE"
        private const val INVALID_IPS = "SF_CAM_INVALID_IPS"
        private const val TEST_IP = "SF_CAM_TEST_IP"
        private const val NVR_CHANNEL_FIELD = "SF_CAM_EN_NVR_CHANNEL_FIELD"
        private const val NVR_IP_LABEL = "SF_CAM_EN_NVR_IP"
        private const val INFO = "Camera Info"
        private const val TITLE_EN = CameraManagementPage.TITLE_EN
        private const val TITLE_VI = CameraManagementPage.TITLE_VI
        private const val OPEN_LIMIT = 10_000
        private const val NETWORK_IDLE = 350
        private const val NETWORK_WINDOW = 1_500
        private const val PAGE_SIZE = CameraManagementPage.PAGE_SIZE
        private const val API = "/api"
        private const val DOCUMENT = "document"
        private const val EN = "EN"
        private const val VI = "VI"
        private const val SUBTITLE_EN = "Manage cameras, monitor status, and configure AI profiles"
        private const val SUBTITLE_VI = "Quản lý camera, theo dõi trạng thái và cấu hình AI"
        private const val REFRESH_EN = "Refresh All"
        private const val REFRESH_VI = "Làm mới tất cả"
        private const val ADD_VI = "Thêm camera"
        private const val RESET_VI = "Đặt lại"
        private const val REFRESH_ICON = "lucide-refresh-cw"
        private const val PLUS_ICON = "lucide-plus"
        private const val CAMERA_ICON = "lucide-camera"
        private const val ALL_FILTER_PREFIX = "All "
        private const val ALL_TYPES = "All Types"
        private const val RTSP = "RTSP"
        private const val NVR = "NVR"
        private const val ONLINE = "Online"
        private const val OFFLINE = "Offline"
        private const val ONLINE_VI = "Trực tuyến"
        private const val OFFLINE_VI = "Ngoại tuyến"
        private const val AUTHENTICATED = "Authenticated"
        private const val NO_AUTH = "No Auth"
        private const val UNASSIGNED = "Unassigned"
        private const val AUTH_VI = "Đã xác thực"
        private const val NO_AUTH_VI = "Không xác thực"
        private const val UNASSIGNED_VI = "Chưa gán"
        private const val AUTH_API = "authenticated"
        private const val NO_AUTH_API = "noAuth"
        private const val NO_AUTH_CANONICAL = "noauth"
        private const val RUNNING = "running"
        private const val RUNNING_VI = "Đang chạy"
        private const val NO_SERVICE_VI = "Không kết nối được dịch vụ"
        private const val NO_AI = "No AI"
        private const val NO_AI_VI = "Không dùng AI"
        private const val NO_AI_SERVICE_VI = "Không có dịch vụ AI"
        private const val PIG_COUNTING = "Pig Counting"
        private const val UNIT_COUNTING = "Unit Counting"
        private const val MONOSPACE = "monospace"
        private const val MEDIA_SERVER = "media server"
        private const val CHANNEL_PLACEHOLDER = "{channel}"
        private const val HEADER_GRAY = "#6A7282"
        private const val EDGE_GRAY = "#99A1AF"
        private const val ONLINE_AUTH_MODE = "SF_CAM_ONLINE_AUTH_MODE"
        private const val ONLINE_ID = "SF_CAM_ONLINE_ID"
        private const val OFFLINE_ID = "SF_CAM_OFFLINE_ID"
        private const val NO_AUTH_ID = "SF_CAM_NO_AUTH_ID"
        private const val UNASSIGNED_ID = "SF_CAM_UNASSIGNED_ID"
        private const val NO_AI_ID = "SF_CAM_NO_AI_ID"
        private const val NVR_ADDRESS = "SF_CAM_NVR_ADDRESS"
        private const val NVR_CHANNEL = "SF_CAM_NVR_CHANNEL"
        private const val FIELD_UNKNOWN = "chưa xác định"
        private const val NVR_ID = "SF_CAM_NVR_ID"
        private const val ZONE_ONE = "SF_CAM_ZONE_1"
        private const val ZONE_TWO = "SF_CAM_ZONE_2"
        private const val LOCATION = "SF_CAM_INSTALLATION_LOCATION"
        private const val EN_ADD = "SF_CAM_EN_ADD"
        private const val EN_RESET = "SF_CAM_EN_RESET"
        private const val EN_CHANNEL = "SF_CAM_EN_NVR_CHANNEL"
        private const val EN_UNASSIGNED = "SF_CAM_EN_UNASSIGNED"
        private const val AUTH_UNASSIGNED = "SF_CAM_AUTH_UNASSIGNED"
        private val METRICS_EN = listOf("Total Cameras", ONLINE, OFFLINE, "AI Enabled")
        private val METRICS_VI = listOf("Tổng camera", ONLINE_VI, OFFLINE_VI, "Bật AI")
        private val METRIC_COLORS = listOf("#155DFC", "#00A63E", "#E7000B", "#9810FA")
        private val HEADERS_EN = listOf("Camera", "Zone", "Camera IP", "Vendor", AUTHENTICATED, "Camera Status", "Edge Device", "AI Models", "Pipeline", "Actions")
            .map { it.uppercase(Locale.ROOT) }
        private val HEADERS_VI = listOf("CAMERA", "KHU VỰC", "IP CAMERA", "NHÀ CUNG CẤP", "XÁC THỰC", "TRẠNG THÁI CAMERA", "THIẾT BỊ EDGE", "MÔ HÌNH AI", "PIPELINE", "THAO TÁC")
        private val DETAILS_VI = listOf("Camera", "Khu vực", "Vị trí lắp đặt", "IP camera", "Giao thức", "Nhà cung cấp", "Mẫu thiết bị", "Xác thực", "Trạng thái camera", "Thiết bị Edge", "Mô hình AI", "Pipeline")
        private val FILTERS_VI = listOf("Tất cả khu vực", "Tất cả loại", "Tất cả trạng thái")
        private val DELETE_BUTTONS_VI = listOf("Hủy", "Xóa")
        private val EMPTY_CELL_LABELS = setOf("", "-", "—")
        private val TYPE_OPTIONS = listOf(ALL_TYPES, RTSP, "ONVIF", NVR)
        private val AUTH_LABELS = setOf(AUTHENTICATED, NO_AUTH, UNASSIGNED)
        private val STATUS_LABELS = setOf(ONLINE, OFFLINE)
        private val STATUS_API = STATUS_LABELS.map { it.lowercase(Locale.ROOT) }.toSet()
        private val AUTH_COLORS = listOf("#F0FDF4", "#008236", "#B9F8CF")
        private val NO_AUTH_COLORS = listOf("#FEFCE8", "#A65F00", "#FFF085")
        private val UNASSIGNED_COLORS = listOf("#F9FAFB", "#4A5565", "#E5E7EB")
        private val AI_COLORS = listOf("#FAF5FF", "#8200DB", "#E9D4FF")
        private val STATUS_ONLINE_COLORS = listOf("#00A63E", "#008236")
        private val STATUS_OFFLINE_COLORS = listOf("#E7000B", "#C10007")
        private val ONLINE_ICONS = setOf("lucide-check", "lucide-check-circle", "lucide-circle-check", "lucide-circle-check-big")
        private val OFFLINE_ICONS = setOf("lucide-x", "lucide-x-circle", "lucide-circle-x")
        private val BASIC_AUTH_TYPES = setOf("basic", "basicauth")
        private val LABEL_SEPARATOR = Regex("""[\s_-]+""")
        private val SPACE = Regex("""\s+""")
        private val ADDRESS_FORMAT = Regex("""(?:[^:\s]+|\[[^\]]+]):\d+""")
        private val EN_LEAK = Regex(
            """(?im)^\s*(?:Camera Management|Manage cameras.+|Refresh All|Add(?: Camera)?|Total Cameras|Online(?: only)?|Offline(?: only)?|AI Enabled|All (?:Zones|Types|Status)|Reset|Zone|Camera IP|Vendor|Auth(?:enticated)?|Camera Status|Edge Device|AI Models|Actions|No Auth|Unassigned|No AI|Running|Stopped|Configured|(?:No|Cannot connect to) (?:AI )?services?|Show (?:more|less)|View(?: Camera)? Details?|Edit(?: Camera)?|Delete(?: Camera)?|Remove(?: Camera)?|Not assigned|No Edge(?: Device)?|No AI Models?|No cameras(?: found)?|Next(?: page)?|Previous(?: page)?|Export|Close)\s*$""",
        )
    }
}
