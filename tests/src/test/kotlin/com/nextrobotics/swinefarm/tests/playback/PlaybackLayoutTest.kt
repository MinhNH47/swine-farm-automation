package com.nextrobotics.swinefarm.tests.playback

import com.nextrobotics.swinefarm.api.client.CameraApiClient
import com.nextrobotics.swinefarm.api.spec.CameraListSpec
import com.nextrobotics.swinefarm.api.spec.ResponseSpec
import com.nextrobotics.swinefarm.pages.camera.CameraManagementPage
import com.nextrobotics.swinefarm.pages.camera.CameraPlaybackPage
import com.nextrobotics.swinefarm.tests.support.below
import com.nextrobotics.swinefarm.tests.support.leftOf
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.DisplayName
import java.time.Duration
import java.time.LocalDate

@Tag("TCCPB")
class PlaybackLayoutTest : PlaybackTestSupport() {
    private var originalCamera: String? = null
    private var originalDate: LocalDate? = null
    private var selectionPrepared = false

    @AfterEach
    fun restoreWorkspaceSelection() {
        if (!selectionPrepared) return
        val mark = apiCalls().size
        val changedDate = originalDate?.takeIf { playback.dateHeading()?.endsWith(dateLabel(it)) == false }
        val changedCamera = playback.selectedCamera()?.value != originalCamera
        if (changedDate != null) {
            navigateCalendarTo(changedDate)
            playback.selectDay(changedDate)
        }
        if (changedCamera) {
            playback.showAllZones()
            playback.chooseCamera(originalCamera.orEmpty())
        }
        if (!changedCamera && changedDate == null) return
        playback.waitUntil(2_000) {
            apiCalls().drop(mark).any { it.path == WORKSPACE_PLAYBACK && it.method != "GET" }
        }
    }

    @Test
    @Tag("TCCPB_001")
    @Tag("HappyCase")
    @DisplayName("TCCPB_001 Xác minh bố cục Camera Playback EN khi chưa chọn camera")
    fun TCCPB_001() {
        login()
        val openedAt = System.nanoTime()
        navBar.clickMenu(CameraPlaybackPage.TITLE_EN)
        val remaining = 10_000 - Duration.ofNanos(System.nanoTime() - openedAt).toMillis()
        assertTrue(remaining > 0 && playback.waitForPath(CameraPlaybackPage.PATH, remaining) &&
            playback.waitForHeading(remaining) && Duration.ofNanos(System.nanoTime() - openedAt) <= Duration.ofSeconds(10),
            "Bước 1: mở /playback trong 10 giây")
        assertColor(BLUE, navBar.menuBackground(CameraPlaybackPage.TITLE_EN), "Bước 1: mục đang mở")
        prepareUnselectedCamera()
        val blocks = playback.blocks()
        val selectors = playback.selectors()
        assertAll(
            { assertEquals(CameraPlaybackPage.TITLE_EN, playback.headingText(), "Bước 2: tiêu đề") },
            { assertEquals(EN_SUBTITLE, playback.subtitle(), "Bước 2: phụ đề") },
            { assertColor(BLUE, playback.filmIconColor(), "Bước 3: icon phim") },
            { assertTrue(playback.leftSectionCount() == 2 && below(blocks.date, blocks.camera) &&
                selectors.size == 2 && (leftOf(selectors[0], selectors[1]) || below(selectors[1], selectors[0])) &&
                playback.calendarVisible() && !playback.hasFarmField(),
                "Bước 4: hai khối bên trái, dropdown khu vực rồi camera, lịch tháng, không có trang trại") },
            { assertTrue(leftOf(blocks.camera, blocks.player) && below(blocks.timeline, blocks.player),
                "Bước 5: khung phát trên Dòng thời gian ở cột phải") },
            { assertEquals(EN_NO_CAMERA, playback.playerMessage(), "Bước 5: thông báo trong khung phát khi chưa chọn camera") },
            { assertFalse(playback.progressVisible() || playback.controlsVisible(), "Bước 5: chưa có thanh tiến độ hoặc nút điều khiển") },
            { assertFalse(playback.hasRecordingControl(), "Bước 6: không có công tắc hoặc khối lưu bản ghi") },
            { assertNoConsoleErrors(7) },
        )
        assertEquals(englishLabel("CAMERA_TITLE", 4), playback.cameraTitle(), "Bước 4: tên khối Camera EN")
        assertEquals(listOf(englishLabel("ZONE_LABEL", 4), englishLabel("CAMERA_LABEL", 4)),
            playback.cameraLabels(), "Bước 4: tên dropdown EN")
        assertEquals(englishLabel("DATE_TITLE", 4) + ": " + dateLabel(today), playback.dateHeading(), "Bước 4: tên khối Ngày EN")
    }

    @Test
    @Tag("TCCPB_002")
    @Tag("HappyCase")
    @DisplayName("TCCPB_002 Xác minh tiếng Việt và đổi EN ↔ VI tại Camera Playback")
    fun TCCPB_002() {
        login()
        openPlayback()
        prepareUnselectedCamera()
        val document = playback.documentIdentity()
        switchLanguage("VI", CameraPlaybackPage.TITLE_VI, document, 1)
        assertAll(
            { assertEquals(VI_SUBTITLE, playback.subtitle(), "Bước 2: phụ đề tiếng Việt") },
            { assertEquals(VI_NO_CAMERA, playback.playerMessage(), "Bước 2: thông báo trong khung phát khi chưa chọn camera") },
            { assertEquals("CAMERA", playback.cameraTitle()?.uppercase(), "Bước 3: tên khối CAMERA") },
            { assertEquals(listOf("Khu vực", "Camera"), playback.cameraLabels(), "Bước 3: nhãn hai dropdown") },
            { assertEquals("NGÀY: ${dateLabel(today)}", playback.dateHeading()?.uppercase(), "Bước 4: nhãn và ngày mặc định") },
            { assertEquals("Tháng ${today.monthValue} ${today.year}", playback.monthHeading(), "Bước 4: tiêu đề lịch") },
            { assertEquals(listOf("CN", "T2", "T3", "T4", "T5", "T6", "T7"), playback.weekdays(), "Bước 4: thứ tự hàng thứ") },
            { assertEquals(VI_RETENTION, playback.retentionNote(), "Bước 4: ghi chú lưu trữ và UTC+7") },
        )

        chooseCamera(continuousCamera(5), 5, assertLabel = true)
        awaitSlots(7)
        assertAll(
            { assertEquals(VI_PLAYER_HEADING, playback.playerHeading(), "Bước 6: hướng dẫn đầu khung") },
            { assertEquals(VI_PLAYER_MESSAGE, playback.playerMessage(), "Bước 6: hướng dẫn giữa khung") },
            { assertTrue(playback.playIconVisible(), "Bước 6: icon phát") },
            { assertEquals(viTimelineTitle(), playback.timelineHeading()?.uppercase(), "Bước 7: tiêu đề tiếng Việt kèm hôm nay") },
            { assertEquals(VI_LEGEND, playback.legendLabels(), "Bước 7: bốn chú thích tiếng Việt") },
            { assertTrue(VI_TIMELINE_NOTE in playback.timelineFootnotes(), "Bước 7: hướng dẫn dưới Dòng thời gian") },
            { assertTrue(playback.timelineFootnotes().any(VI_COUNT::matches), "Bước 7: số đoạn có bản ghi") },
        )

        val sparse = sparseCamera(8)
        chooseCamera(sparse.camera, 8, assertLabel = true)
        navigateCalendarTo(sparse.emptyDay)
        selectDate(9, sparse.emptyDay)
        assertEquals(NO_RECORDINGS_VI, playback.playerMessage(), "Bước 9: thông báo camera không có bản ghi trong khung phát")
        assertEquals(viTimelineTitle(sparse.emptyDay), playback.timelineHeading()?.uppercase(), "Bước 9: tiêu đề Dòng thời gian")
        switchLanguage("EN", CameraPlaybackPage.TITLE_EN, document, 10)
        assertEquals(NO_RECORDINGS_EN, playback.playerMessage(), "Bước 10: thông báo đổi sang EN")
        val englishLines = playback.contentText().lines().map(String::trim).toSet()
        switchLanguage("VI", CameraPlaybackPage.TITLE_VI, document, 10)
        assertEquals(NO_RECORDINGS_VI, playback.playerMessage(), "Bước 10: thông báo đổi lại sang VI")
        assertEquals(VI_LEGEND, playback.legendLabels(), "Bước 10: chú thích đổi lại sang VI")
        val backendText = playback.zones().map { it.label } + playback.cameras().map { it.label } +
            listOf(sparse.camera.zone, sparse.camera.id, sparse.camera.name, "Camera")
        val lingering = playback.contentText().lines().map(String::trim).filter { line ->
            line in englishLines && line !in backendText && ENGLISH_WORD.containsMatchIn(line)
        }
        assertEquals(0, lingering.size, "Bước 10: số dòng chữ EN còn lại trong nội dung")
    }

    @Test
    @Tag("TCCPB_003")
    @Tag("HappyCase")
    @DisplayName("TCCPB_003 Đối chiếu camera theo khu vực giữa dropdown, quản lý và API")
    fun TCCPB_003() {
        val zones = listOf(fixtureConfig("SF_CPB_ZONE_1", 1), fixtureConfig("SF_CPB_ZONE_2", 1))
        requireFixture(zones.distinct().size == 2, 1, "cần hai khu vực khác nhau")
        login()
        val token = tokenOf()
        openPlayback()
        prepareUnselectedCamera()
        val zonesPresent = playback.waitUntil { playback.zones().map { it.label }.containsAll(zones) }
        val farmField = playback.hasFarmField()
        val first = cameraOptions(zones[0])
        val initialInstruction = playback.playerHeading() to playback.playerMessage()
        first.firstOrNull()?.let { playback.chooseCamera(it.value) }
        if (first.isNotEmpty()) playback.waitUntil { playback.slotCount() == 48 }
        val selection = playback.selectedCamera()
        val playerInstruction = playback.playerHeading()
        val instructionChanged = initialInstruction != (playerInstruction to playback.playerMessage())
        val second = cameraOptions(zones[1])
        val reset = playback.selectedCamera() == null

        val (managementCameras, managementTotal) = try {
            val management = CameraManagementPage(openNewTab())
            management.navigate(CameraManagementPage.PATH)
            management.listedCameras() to (management.listedCount() ?: management.total())
        } finally {
            switchToTab(0)
        }
        val response = CameraApiClient(token).use { it.list() }
        val apiCameras = CameraListSpec.cameras(response)
        val apiTotal = ResponseSpec.integerField(response.json, "total")
        val invalidContract = apiCameras.count { it.cameraId == null || it.name == null || it.zone == null }
        val fallbackIds = apiCameras.count { it.cameraId == null && it.id != null }
        log.info("{} GET /api/cameras HTTP {}, items/total {}/{}, bảng quản lý {}/{}, {} thiếu cameraId/name/zone, {} chỉ có id",
            testId, response.status, apiCameras.size, apiTotal, managementCameras.size, managementTotal,
            invalidContract, fallbackIds)
        val fixtureConfirmed = zones.all { zone -> managementCameras.any { it.zone == zone } || apiCameras.any { it.zone == zone } }
        if (response.status == 200 && apiCameras.isNotEmpty() && invalidContract == 0) {
            requireFixture(fixtureConfirmed, 1, "Camera Management và backend chưa xác nhận hai khu vực có camera")
        }

        assertAll(
            { assertTrue(zonesPresent, "Bước 1: dropdown hiển thị hai khu vực fixture") },
            { assertFalse(farmField, "Bước 1: không có ô trang trại") },
            { assertTrue(first.isNotEmpty() && first.all(::correctOptionFormat), "Bước 2: mỗi dòng khu vực 1 có dạng mã · tên") },
            { assertEquals(first.firstOrNull()?.value, selection?.value, "Bước 3: camera đầu danh sách đã chọn") },
            { assertTrue(selection != null && correctOptionFormat(selection), "Bước 3: nhãn đã chọn theo dạng mã · tên") },
            { assertTrue(!playerInstruction.isNullOrBlank() && instructionChanged,
                "Bước 3: khung phát đổi sang hướng dẫn chọn đoạn") },
            { assertTrue(reset, "Bước 4: bỏ camera khu vực cũ") },
            { assertTrue(second.isNotEmpty() && second.all(::correctOptionFormat) && first.none { old -> second.any { it.value == old.value } },
                "Bước 5: khu vực 2 chỉ có camera khu vực 2 và đúng dạng mã · tên") },
            { assertTrue(zones.all { zone -> managementCameras.any { it.zone == zone } }, "Bước 6: đọc danh sách quản lý ở hai khu vực") },
            { assertEquals(200, response.status, "Bước 7: GET /api/cameras trả 200") },
            { assertTrue(apiCameras.isNotEmpty() && invalidContract == 0,
                "Bước 7: $invalidContract camera thiếu cameraId/name/zone, $fallbackIds camera chỉ có id theo contract đang chạy") },
            { assertTrue((apiTotal == null || apiTotal == apiCameras.size) &&
                (managementTotal == null || managementTotal == managementCameras.size),
                "Bước 8: số camera đã đọc khớp tổng được công bố ở nguồn có tổng") },
            { compareZone(zones[0], first, managementCameras, apiCameras) },
            { compareZone(zones[1], second, managementCameras, apiCameras) },
        )
        assertEquals(englishLabel("PICK_HEADING", 3), playerInstruction, "Bước 3: hướng dẫn chọn đoạn EN")
    }

    private fun cameraOptions(zone: String): List<CameraPlaybackPage.Option> {
        if (playback.zones().none { it.label == zone }) return emptyList()
        playback.chooseZone(zone)
        playback.waitUntil { playback.cameras().isNotEmpty() }
        return playback.cameras()
    }

    private fun prepareUnselectedCamera() {
        playback.waitUntil(2_000) {
            apiCalls().any { it.path == WORKSPACE_PLAYBACK } && playback.cameraChoicesLoaded()
        }
        originalCamera = playback.selectedCamera()?.value
        originalDate = playback.dateHeading()?.let { DATE_VALUE.find(it)?.value }?.let { LocalDate.parse(it, DATE) }
        selectionPrepared = true
        if (originalCamera != null) playback.chooseCamera("")
        assertNull(playback.selectedCamera(), "Bước 1: trạng thái ban đầu chưa chọn camera")
    }

    private fun compareZone(
        zone: String,
        options: List<CameraPlaybackPage.Option>,
        management: List<CameraManagementPage.ListedCamera>,
        api: List<CameraListSpec.Camera>,
    ) {
        val observed = options.map { it.value to optionName(it) }.groupingBy { it }.eachCount()
        val rows = management.filter { it.zone == zone }.map { it.id to it.name }.groupingBy { it }.eachCount()
        val records = api.filter { it.zone == zone }.map { it.identity to it.name }.groupingBy { it }.eachCount()
        val observedIds = options.map { it.value }.groupingBy { it }.eachCount()
        val managementIds = management.filter { it.zone == zone }.map { it.id }.groupingBy { it }.eachCount()
        val apiIds = api.filter { it.zone == zone }.map { it.identity }.groupingBy { it }.eachCount()
        log.info("{} khu vực {}: dropdown {}, Camera Management {}, API {}, khớp mã quản lý/API {}/{}, khớp mã và tên {}/{}",
            testId, zone, observed.values.sum(), rows.values.sum(), records.values.sum(),
            observedIds == managementIds, observedIds == apiIds, observed == rows, observed == records)
        assertAll(
            { assertTrue(rows.isNotEmpty() && observed == rows, "Bước 8: số lượng, mã và tên của khu vực khớp Camera Management") },
            { assertTrue(records.isNotEmpty() && observed == records, "Bước 8: số lượng, mã, tên và zone của khu vực khớp GET /api/cameras") },
        )
    }

    private fun correctOptionFormat(option: CameraPlaybackPage.Option) =
        option.label.startsWith("${option.value} · ") && option.label.substringAfter(" · ").isNotBlank()

    private fun optionName(option: CameraPlaybackPage.Option): String =
        if (correctOptionFormat(option)) option.label.substringAfter(" · ")
        else option.label.removeSuffix(" (${option.value})")

    private fun switchLanguage(code: String, heading: String, document: Double, step: Int) {
        val baseline = startedRequests().size
        playback.waitUntil(12_000) { false }
        val periodic = startedRequests().drop(baseline)
            .filter { it.method == "GET" && it.path.startsWith("/api/") }
            .groupBy { it }.filterValues { it.size >= 2 }
        val start = startedRequests().size
        navBar.switchLanguage(code)
        assertTrue(playback.waitUntil { playback.headingText() == heading }, "Bước $step: tiêu đề đổi sang $code")
        playback.waitUntil(1_500) { false }
        assertEquals(document, playback.documentIdentity(), "Bước $step: không tải lại document")
        val requests = startedRequests().drop(start)
        val api = requests.filter { it.path.startsWith("/api/") }
        val unexpected = api.groupBy { it }.any { (request, calls) ->
            val observed = periodic[request].orEmpty()
            if (observed.size < 2 || calls.size != 1) return@any true
            val latest = observed.last().observedAtNanos
            val interval = latest - observed[observed.lastIndex - 1].observedAtNanos
            kotlin.math.abs(calls.single().observedAtNanos - latest - interval) > 500_000_000L
        }
        assertFalse(unexpected || requests.any { it.type == "document" },
            "Bước $step: đổi $code không phát sinh API ngoài nhịp nền đã quan sát hoặc request document")
    }

    private fun viTimelineTitle(day: java.time.LocalDate = today): String = "DÒNG THỜI GIAN · ${dateLabel(day)}"

    companion object {
        private const val EN_SUBTITLE = "Review recorded footage in 30-minute segments"
        private const val WORKSPACE_PLAYBACK = "/api/workspace/playback"
        private val DATE_VALUE = Regex("""\d{2}/\d{2}/\d{4}""")
        private const val EN_NO_CAMERA = "Select a camera to see its recordings"
        private const val VI_SUBTITLE = "Xem lại hình đã ghi theo dòng thời gian 24 giờ, mỗi đoạn 30 phút theo khung giờ"
        private const val VI_NO_CAMERA = "Chọn camera để xem bản ghi."
        private const val VI_RETENTION = "Bản ghi được giữ 72 giờ. Giờ hiển thị theo giờ Việt Nam (UTC+7)."
        private const val VI_PLAYER_HEADING = "Bấm một đoạn trên dòng thời gian để phát"
        private const val VI_PLAYER_MESSAGE = "Chọn một đoạn 30 phút để phát"
        private const val VI_TIMELINE_NOTE = "Mỗi ô là một đoạn 30 phút theo khung giờ (06:00–06:30, 06:30–07:00...). Bấm một ô để phát từ đầu đoạn."
        private val VI_LEGEND = listOf("Có bản ghi", "Không có bản ghi", "Đang phát", "Chưa tới")
        private val VI_COUNT = Regex("""\d+ đoạn có bản ghi""")
        private val ENGLISH_WORD = Regex("""(?:^|\s)[A-Za-z]{3,}(?=\s|[.,:]|$)""")
    }
}
