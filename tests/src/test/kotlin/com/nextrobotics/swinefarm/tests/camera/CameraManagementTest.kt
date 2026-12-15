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
import com.nextrobotics.swinefarm.pages.camera.CameraManagementPage.TableCount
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
@Tag("HappyCase")
class CameraManagementTest : AppTest() {
    private val camera = CameraManagementPage()
    private val dashboard = DashboardPage()

    override val captureSessionArtifacts = false

    @Test
    @Tag("TCCAM_001")
    @DisplayName("TCCAM_001 Bố cục Camera Management ở chế độ EN")
    fun TCCAM_001() {
        openCamera()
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
    @Tag("TCCAM_002")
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
                            { assertEquals(CameraManagementPage.DELETE_TITLE, camera.deleteDialogTitle(), "Bước 6: tiêu đề xác nhận") },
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
    @Tag("TCCAM_003")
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

        val unassignedInUi = unassigned != null && unassigned in camera.visibleRowIds()
        clearNetwork()
        dashboard.navigate(DashboardPage.PATH)
        val active = listOf(DashboardPage.LABELS.first())
        dashboard.waitUntil { apiCalls().any { it.path == DashboardApiClient.PATH && it.status == 200 } }
        if (records.isNotEmpty()) dashboard.waitUntil {
            val value = dashboard.metrics(active).single()?.replace(SPACE, "")
            value != null && value != "0/0"
        }
        val displayed = dashboard.metrics(active).single()?.replace(SPACE, "")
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
                val totals = DashboardSpec.totals(overview)
                assertNotNull(totals, "Bước 3: activeCameras, offlineCameras trong $.kpi")
                assertAll(
                    { assertEquals(online, totals.active, "Bước 3: activeCameras bằng Online") },
                    { assertEquals(offline, totals.offline, "Bước 3: offlineCameras bằng Offline") },
                )
            },
            { assertEquals("$online/$total", displayed, "Bước 4–5: Active Cameras khớp Online / Total") },
            {
                if (unassigned != null) {
                    assertTrue(unassignedInUi, "Bước 5: mã camera chưa gán Edge có trong bảng Camera Management")
                }
            },
        )
        finishWithBlockers(blockers)
    }


    @Test
    @Tag("TCCAM_004")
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
                    val ids = camera.visibleRowIds()
                    assertAll(
                        { assertEquals(total, count(4).total, "Bước 4: tổng sau chọn Online") },
                        { assertTrue(n3 <= n2, "Bước 4: n3 không lớn hơn n2") },
                        { assertTrue(camera.columnText(Column.STATUS).all { it == ONLINE }, "Bước 4: cả bảng chỉ có Online") },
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
    @Tag("TCCAM_005")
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
    @Tag("TCCAM_006")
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
    @Tag("TCCAM_007")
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
    @Tag("TCCAM_008")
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
        reportedEdge != null && pipelineStatus.equals(RUNNING, ignoreCase = true) &&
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
        private const val TITLE_EN = CameraManagementPage.TITLE_EN
        private const val TITLE_VI = CameraManagementPage.TITLE_VI
        private const val OPEN_LIMIT = 10_000
        private const val NETWORK_IDLE = 350
        private const val NETWORK_WINDOW = 1_500
        private const val PAGE_SIZE = 50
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
