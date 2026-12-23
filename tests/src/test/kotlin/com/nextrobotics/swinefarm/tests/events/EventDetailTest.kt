package com.nextrobotics.swinefarm.tests.events

import com.nextrobotics.swinefarm.tests.support.EventFixtures.Seed
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.nextrobotics.swinefarm.api.client.EventApiClient
import com.nextrobotics.swinefarm.api.client.EventEvidenceClient
import com.nextrobotics.swinefarm.api.spec.EventResponseSpec
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.core.utils.TimeText
import com.nextrobotics.swinefarm.pages.events.EventDetailPage
import com.nextrobotics.swinefarm.pages.events.EventsPage
import com.nextrobotics.swinefarm.tests.support.below
import com.nextrobotics.swinefarm.tests.support.leftOf
import com.nextrobotics.swinefarm.tests.support.near
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.opentest4j.TestAbortedException
import java.nio.file.Files
import java.nio.file.Path
import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime

class EventDetailTest : EventsTestSupport() {

    @Test
    @Tag("TCEVT_023")
    @Tag("HappyCase")
    @DisplayName("TCEVT_023 Xác minh bố cục trang chi tiết của event New ở EN: đầu trang, khung bằng chứng, khối thông tin, phần phân tích AI, Event Timeline, khối thao tác, ghi chú trống.")
    fun TCEVT_023() {
        val seed = publish(1, "chi tiet", camera(1), CRITICAL)
        val id = seededId(seed, 1)
        loginAs()
        openDetail(2, id)
        val positions = detail.layout()
        assertTrue(leftOf(positions.video, positions.information) && below(positions.timeline, positions.video) &&
            below(positions.actions, positions.information), "Bước 2: video và Timeline bên trái, thông tin và thao tác bên phải")
        assertTrue(detail.hasBackButton() && detail.isEventHeadingVisible(id) && detail.hasText("Evidence Overview"),
            "Bước 3: nút quay lại, mã và phụ đề")
        assertColor("#111827", detail.evidenceBackground(), "Bước 4: nền khung video")
        val recording = detail.recordingColors()
        assertColor(RED, recording.background, "Bước 4: nền nhãn RECORDING")
        assertColor(WHITE, recording.text, "Bước 4: chữ RECORDING")
        assertEquals(TimeText.vietnamLines(seed.time).joinToString(" "), detail.videoTimestamp(), "Bước 4: ngày giờ overlay")
        assertTrue(detail.playAvailable() && detail.hasText("Click to play video evidence") &&
            !detail.durationText().isNullOrBlank(), "Bước 4: nút phát, chỉ dẫn và thời lượng")
        val cover = detail.videoCover()
        val frame = requiredValue(cover.frame, "Bước 4: khung video có kích thước")
        val record = requiredValue(cover.recording, "Bước 4: vị trí nhãn ghi")
        val time = requiredValue(cover.time, "Bước 4: vị trí thời gian")
        val play = requiredValue(cover.play, "Bước 4: vị trí nút phát")
        assertTrue(record.x - frame.x in 0.0..32.0 && record.y - frame.y in 0.0..32.0 &&
            frame.x + frame.width - time.x - time.width in 0.0..32.0 && time.y - frame.y in 0.0..32.0,
            "Bước 4: nhãn ở góc trên trái, ngày giờ ở góc trên phải")
        assertTrue(cover.roundPlay && near(play.x + play.width / 2.0, frame.x + frame.width / 2.0, 2.0) &&
            near(play.y + play.height / 2.0, frame.y + frame.height / 2.0, frame.height * 0.2),
            "Bước 4: nút tròn nằm giữa khung")
        val details = assertDetails(5, seed, CRITICAL)
        assertEquals(listOf("Severity", "Status", "Camera", "Detected At"),
            detail.informationLabels().take(4), "Bước 5: thứ tự bốn mục thông tin")
        assertTrue(detail.informationHasIcon("Camera") && detail.informationHasIcon("Detected At"),
            "Bước 5: icon camera và đồng hồ")
        assertTimeline(6)
        assertEquals(listOf(RESOLVE, FALSE_POSITIVE, NOTE), detail.actionNames(), "Bước 7: ba nút theo thứ tự")
        val boxes = detail.actionBoxes()
        assertTrue(below(boxes[1], boxes[0]) && below(boxes[2], boxes[1]) && detail.actionHasIcon(RESOLVE) &&
            detail.actionHasIcon(FALSE_POSITIVE) && detail.actionBordered(FALSE_POSITIVE) && detail.actionBordered(NOTE),
            "Bước 7: ba nút dọc, icon và đường viền")
        val primary = detail.actionColors(RESOLVE)
        assertTrue(primary.background.a > 0 && primary.background != detail.actionColors(FALSE_POSITIVE).background &&
            primary.background != detail.actionColors(NOTE).background, "Bước 7: Resolve là nút chính có nền riêng")
        assertFalse(detail.resetToNewVisible(), "Bước 7: không có Reset to New")
        assertTrue(detail.placeholderVisible(), "Bước 7: chưa có ghi chú")
        assertColor(GRAY, detail.placeholderColor(), "Bước 7: chữ mờ")
        val data = assertDetailApi(8, id, details, seed)
        assertAiAnalysis(seed, data)
    }

    @Test
    @Tag("TCEVT_024")
    @Tag("HappyCase")
    @DisplayName("TCEVT_024 Xác minh chữ tiếng Việt của trang chi tiết sự kiện khi chọn VI.")
    fun TCEVT_024() {
        val seed = publish(1, "chi tiet VI", camera(1), CRITICAL)
        loginAs()
        openDetail(2, seededId(seed, 1))
        val document = detail.documentIdentity()
        navBar.clickLanguage("VI")
        assertTrue(detail.waitUntil { detail.isInformationVisible(true) }, "Bước 2: nội dung đổi sang VI")
        assertEquals(document, detail.documentIdentity(), "Bước 2: không tải lại trang")
        assertTrue(listOf("Chi tiết bằng chứng", "Bấm để phát video bằng chứng", "Thời lượng").all(detail::hasText) &&
            detail.hasText("ĐANG GHI"), "Bước 3: phụ đề, nhãn, chỉ dẫn và thời lượng VI")
        assertTrue(listOf("Thông tin sự kiện", "Mức độ", "Nghiêm trọng", "Trạng thái", "Mới", "Camera",
            "Thời điểm phát hiện").all(detail::hasText), "Bước 4: khối thông tin VI")
        assertTrue(detail.hasText("Diễn biến sự kiện"), "Bước 5: tiêu đề Timeline")
        assertEquals(listOf("Phát hiện sự kiện", "Đã gửi cảnh báo", "Chờ xử lý"),
            detail.timelineMoments().map { it.title }, "Bước 5: ba mốc Timeline VI")
        assertEquals(listOf("Xử lý", "Báo động giả", "Ghi chú"), detail.actionNames(), "Bước 6: các nút VI")
        assertTrue(detail.hasText("Thao tác") && detail.hasText("Chưa có ghi chú"), "Bước 6: nội dung ghi chú VI")
        assertColor(GRAY, detail.placeholderColor(), "Bước 6: chữ chưa có ghi chú mờ")
        detail.clickAction("Ghi chú")
        assertTrue(detail.noteEditorVisible() && detail.actionNames().containsAll(listOf("Hủy", "Lưu ghi chú")),
            "Bước 7: ô nhập, Hủy và Lưu ghi chú")
    }

    @Test
    @Tag("TCEVT_025")
    @Tag("HappyCase")
    @DisplayName("TCEVT_025 Xác minh khối thông tin khớp dòng danh sách và API, mục không áp dụng hiện \"—\", có 2 mục thời gian xử lý và thời gian phản hồi cảnh báo (giây).")
    fun TCEVT_025() {
        val seed = publish(1, "thong tin", camera(1), HIGH, FACE_RECOGNITION)
        openList(2)
        expectRows(2, seed)
        val row = events.rows().single { it.values[6] == seed.marker }
        assertEquals(listOf(HIGH, NEW, seed.camera.id), listOf(row.values[2], row.values[8], row.values[5]), "Bước 2: thông tin trên dòng")
        assertEquals(TimeText.vietnamLines(seed.time), events.timeLines(seed.marker), "Bước 2: thời điểm VN")
        events.clickViewEvidence(seed.marker)
        assertTrue(detail.waitForDetail(10_000) == row.id && detail.waitForContent(10_000), "Bước 3: mở đúng chi tiết")
        val fields = assertDetails(4, seed, HIGH)
        assertEquals(listOf(row.values[2], row.values[8], row.values[5]), listOf(fields.severity, fields.status, fields.camera), "Bước 4: chi tiết khớp bảng")
        val placeholderId = config(4, "SF_TCEVT_PLACEHOLDER_ID", "Cần event chỉ đọc có một mục thông tin không áp dụng")
        val placeholderLabel = config(4, "SF_TCEVT_PLACEHOLDER_LABEL", "Cần nhãn mục thông tin không áp dụng")
        val placeholderField = config(4, "SF_TCEVT_PLACEHOLDER_FIELD", "Cần trường API tương ứng mục không áp dụng")
        val optionalFixture = byId(4, placeholderId)
        needs(4, EventResponseSpec.isMissingValue(optionalFixture, placeholderField), "Fixture chỉ đọc phải có giá trị không áp dụng")
        openDetail(4, placeholderId)
        assertEquals("—", detail.informationValue(placeholderLabel), "Bước 4: mục không áp dụng hiển thị —")
        openDetail(5, row.id)
        val process = config(5, PROCESS_LABEL, "Cần nhãn mục thời gian xử lý từ dev")
        val alert = config(5, ALERT_LABEL, "Cần nhãn mục thời gian phản hồi từ dev")
        val values = timingValues(5, process, alert)
        val processKey = config(6, PROCESS_FIELD, "Cần tên trường API thời gian xử lý")
        val alertKey = config(6, ALERT_FIELD, "Cần tên trường API thời gian phản hồi")
        val api = byId(6, row.id)
        assertEquals(values.first, EventResponseSpec.decimal(api, processKey), "Bước 6: thời gian xử lý khớp API")
        assertEquals(values.second, EventResponseSpec.decimal(api, alertKey), "Bước 6: thời gian phản hồi khớp API")
    }

    @Test
    @Tag("TCEVT_026")
    @Tag("PerformanceCase")
    @DisplayName("TCEVT_026 Xác minh P95 thời gian xử lý tối đa 3 giây và P95 thời gian phản hồi cảnh báo tối đa 5 giây trên 100 event do pipeline AI thật sinh.")
    fun TCEVT_026() {
        val file = Path.of(config(1, "SF_TCEVT_AI_SAMPLE", "Cần file 100 event từ pipeline AI thật theo cửa sổ Last hour"))
        needs(1, Files.isRegularFile(file), "Chưa có file mẫu AI thật")
        val data = readTimingSample(file)
        val process = config(2, PROCESS_LABEL, "Cần nhãn mục thời gian xử lý từ dev")
        val alert = config(2, ALERT_LABEL, "Cần nhãn mục thời gian phản hồi từ dev")
        openList(1)
        events.toggleFilters(FILTER)
        val until = Instant.now()
        val from = until.minusSeconds(3600)
        val lastHour = serverList(1) { events.selectFilter(ALL_TIME, LAST_HOUR) }
        assertTrue(lastHour.total >= 100, "Bước 1: có tối thiểu 100 event trong Last hour")
        val sources = lastHour.items.toMutableList()
        var offset = lastHour.items.size
        val lastHourIds = sources.mapNotNull(EventResponseSpec::id).toMutableSet()
        while (!lastHourIds.containsAll(data.keys) && offset < lastHour.total) {
            val page = serverList(1, "offset" to offset.toString()) { events.clickPage("Next") }
            assertTrue(page.items.isNotEmpty(), "Bước 1: phân trang Last hour có dữ liệu")
            sources.addAll(page.items)
            lastHourIds.addAll(page.items.mapNotNull(EventResponseSpec::id))
            offset += page.items.size
        }
        assertTrue(lastHourIds.containsAll(data.keys), "Bước 1: 100 mã trong file đều nằm trong kết quả Last hour")
        val sample = sources.filter { EventResponseSpec.id(it) in data.keys }
        assertEquals(100, sample.size, "Bước 1: mỗi mã mẫu phải xuất hiện đúng một lần")
        assertTrue(sample.all { event ->
            val timestamp = EventResponseSpec.time(event)
            timestamp != null && !timestamp.isBefore(from) && !timestamp.isAfter(until)
        }, "Bước 1: cả 100 event mẫu đều nằm trong giờ trước khi lọc")
        val observed = sample.take(3).associate { event ->
            val id = requiredValue(EventResponseSpec.id(event), "Bước 2: mã event mẫu")
            openDetail(2, id)
            id to timingValues(2, process, alert)
        }
        assertEquals(100, data.size, "Bước 3: đủ 100 cặp, 100 ID khác nhau")
        assertEquals(observed, data.filterKeys { it in observed }, "Bước 3: ba cặp đối chiếu trùng với dữ liệu xuất")
        assertTrue(data.values.map { it.first }.sorted()[94] <= 3.0, "Bước 4: P95 xử lý tối đa 3 giây")
        assertTrue(data.values.map { it.second }.sorted()[94] <= 5.0, "Bước 5: P95 phản hồi tối đa 5 giây")
    }

    @Test
    @Tag("TCEVT_027")
    @Tag("HappyCase")
    @DisplayName("TCEVT_027 Xác minh nút phát phát clip bằng chứng ngay trong khung, clip dài tối đa 15 giây, thời lượng hiển thị bằng độ dài clip và clip khớp thời điểm phát hiện.")
    fun TCEVT_027() {
        val id = config(1, "SF_TCEVT_EVIDENCE_ID", "Cần ID event AI thật PPE hoặc Disinfection có clip và giờ ghi hình")
        loginAs()
        val input = try {
            Result.success(videoClockInput())
        } catch (unavailable: TestAbortedException) {
            Result.failure(unavailable)
        }
        val clock = input.getOrNull()
        var frameClock: EventDetailPage.VideoClockFrame? = null
        val playback = detail.observeEvidence {
            openDetail(1, id)
            assertTrue(detail.playAvailable(), "Bước 1: có nút phát trong khung")
            val rendered = requiredValue(DURATION.find(detail.durationText().orEmpty()), "Bước 2: thời lượng dạng m:ss")
            val seconds = rendered.groupValues[1].toInt() * 60 + rendered.groupValues[2].toInt()
            assertTrue(seconds in 1..15, "Bước 2: clip từ 0:01 đến 0:15")
            playInFrame(3)
            if (clock != null && detail.playback()?.let { clock.position < it.duration } == true &&
                detail.waitUntil(15_000) { detail.playback()?.let { it.current >= clock.position || it.ended } == true }) {
                frameClock = detail.videoClockFrame(clock.crop)
            }
            assertTrue(detail.waitUntil((seconds + 10L) * 1_000) { detail.playback()?.ended == true }, "Bước 4: video phát đến hết")
            val ended = requiredValue(detail.playback(), "Bước 4: trạng thái trình phát")
            assertTrue(ended.duration > 0 && ended.duration <= 15, "Bước 4: clip không quá 15 giây")
            assertEquals(seconds.toDouble(), ended.duration, 1.0, "Bước 4: tổng thời lượng clip")
            assertEquals(seconds.toDouble(), ended.current, 1.0, "Bước 4: thời lượng đã phát")
        }
        assertFalse(playback.openedTab, "Bước 3: không mở tab mới trong lúc phát")
        assertFalse(playback.downloaded, "Bước 3: không tải file trong lúc phát")
        val data = byId(5, id)
        val timestamp = requiredValue(EventResponseSpec.time(data), "Bước 5: API có giờ phát hiện")
        assertTrue(EventResponseSpec.type(data) in setOf(DISINFECTION, PPE), "Bước 5: loại event của fixture")
        val field = config(5, "SF_TCEVT_EVIDENCE_FIELD", "Cần xác nhận trường API link video", "videoClipUrl")
        val source = requiredValue(EventResponseSpec.string(data, field), "Bước 5: API có link video bằng chứng")
        assertTrue(detail.evidenceSourceLoaded(playback, source), "Bước 5: trình phát đã mở và phát hết link trong API")
        val available = input.getOrThrow()
        needs(4, detail.playback()?.let { available.position < it.duration } == true,
            "Mốc phát hiện phải nằm trong clip đã cấp")
        val frame = frameClock ?: blocked(4, "Cần đọc được pixel video đã giải mã, kiểm CORS và clip fixture")
        needs(4, frame.second in available.position..(available.position + 0.5),
            "Cần lấy khung hình tại mốc phát hiện với sai số lấy mẫu tối đa 0,5 giây")
        val burned = runCatching { BurnedVideoClock.read(available.ocrPath, frame.png) }.getOrNull()
            ?: blocked(4, "OCR chưa đọc được giờ ghi HH:mm:ss từ khung hình, cần xác nhận crop và bản ghi")
        assertTrue((-2L..2L).any { timestamp.plusSeconds(it).atZone(TimeText.VN_ZONE).toLocalTime().withNano(0) == burned },
            "Bước 4: giờ ghi trong pixel video khớp thời điểm phát hiện từ GET chi tiết trong hai giây")
    }

    @Test
    @Tag("TCEVT_028")
    @Tag("HappyCase")
    @DisplayName("TCEVT_028 Xác minh Event Timeline: 3 mốc nối vạch #D1D5DC, chấm màu theo mốc, giờ mốc phát hiện bằng thời điểm phát hiện, mốc cuối đổi theo thao tác Resolve hoặc False Positive.")
    fun TCEVT_028() {
        val camera = camera(1)
        val first = publish(1, "timeline 1", camera, CRITICAL)
        val second = publish(1, "timeline 2", camera, CRITICAL)
        loginAs()
        openDetail(2, seededId(first, 2))
        assertTimeline(2)
        val moments = detail.timelineMoments()
        assertTrue(moments.all { it.text.lineSequence().count() >= 3 }, "Bước 2: mỗi mốc có tên, giờ và mô tả")
        assertTrue(TimeText.vietnamLines(first.time).last() in moments.first().text &&
            detail.detectedAtText()?.endsWith(TimeText.vietnamLines(first.time).last()) == true, "Bước 2: giờ mốc phát hiện khớp Detected At")
        assertTrue(detail.timelineLastIsMuted(), "Bước 2: mốc cuối chữ mờ")
        assertColor("#D1D5DC", detail.timelineConnectorColor(), "Bước 3: màu vạch nối")
        listOf(RED, ORANGE, GRAY).zip(moments).forEachIndexed { i, (color, item) ->
            assertColor(color, item.dot, "Bước 3: màu chấm ${i + 1}")
        }
        changeDetail(4, RESOLVE, RESOLVED)
        assertLastStatus(5, RESOLVED)
        openDetail(6, seededId(second, 6))
        changeDetail(6, FALSE_POSITIVE, FALSE_POSITIVE)
        assertLastStatus(7, FALSE_POSITIVE)
    }

    @Test
    @Tag("TCEVT_029")
    @Tag("HappyCase")
    @DisplayName("TCEVT_029 Xác minh đổi Status ở trang chi tiết: \"Resolve\" → \"Resolved\" nền #00A63E; \"False Positive\" → False Positive; bấm lại \"Resolve\"; không có \"Reset to New\"; danh sách và box ở tab khác cập nhật không cần F5.")
    fun TCEVT_029() {
        isolatedFeed(1)
        val seed = publish(1, "doi o chi tiet", camera(1), HIGH, DISINFECTION)
        openList(2)
        expectRows(2, seed)
        val n = metricNumbers(2).first()
        val originalDocument = events.documentIdentity()
        val id = requiredValue(events.rowId(seed.marker), "Bước 2: mã fixture")
        val second = EventDetailPage(openNewTab())
        openDetail(2, id, second)
        assertTrue(second.statusIs(NEW), "Bước 2: chi tiết hiện New")
        changeDetail(3, RESOLVE, RESOLVED, second)
        assertTrue(second.actionNames().firstOrNull() == RESOLVED && FALSE_POSITIVE in second.actionNames() &&
            second.actionNames().any { it == NOTE || it == EDIT_NOTE } && !second.resetToNewVisible(), "Bước 3: các nút sau Resolve")
        val resolved = second.actionColors(RESOLVED)
        assertColor(GREEN, resolved.background, "Bước 4: nền Resolved")
        assertColor(WHITE, resolved.text, "Bước 4: chữ trắng")
        changeDetail(5, FALSE_POSITIVE, FALSE_POSITIVE, second)
        assertTrue(second.actionColors(FALSE_POSITIVE).background.a > 0 && !second.actionDisabled(RESOLVE) &&
            !second.resetToNewVisible(), "Bước 5: màu trạng thái hiện tại và Resolve được")
        changeDetail(6, RESOLVE, RESOLVED, second)
        switchToTab(0)
        assertTrue(events.waitUntil(5_000) {
            events.status(seed.marker) == RESOLVED && newCountIs(events.summaryValues(), n - 1)
        }, "Bước 7: tab danh sách cập nhật Status và box trong 5 giây")
        assertEquals(originalDocument, events.documentIdentity(), "Bước 7: không tải lại tab")
        assertEquals(RESOLVED, EventResponseSpec.status(byId(8, id)), "Bước 8: trạng thái trong API")
    }

    @Test
    @Tag("TCEVT_030")
    @Tag("HappyCase")
    @DisplayName("TCEVT_030 Xác minh ghi chú: ô nhập viền #2B7FFF, nút hủy giữ ghi chú cũ, lưu ghi chú hiện ở trang chi tiết và cột \"Note\" của danh sách, sửa được ở Resolved và False Positive.")
    fun TCEVT_030() {
        val seed = publish(1, "ghi chu", camera(1))
        val id = seededId(seed, 1)
        loginAs()
        openDetail(2, id)
        val first = "Xe quay lai phun bo sung\nDa cho vao trai\nTCEVT $runId"
        val second = "Sua ghi chu TCEVT $runId"
        detail.clickAction(NOTE)
        detail.fillNote(first)
        assertTrue(detail.noteEditorVisible() && detail.actionNames().containsAll(listOf(CANCEL, SAVE_NOTE)) &&
            detail.actionBordered(CANCEL) && detail.noteControlsBelowEditor(CANCEL, SAVE_NOTE),
            "Bước 2: ô ghi chú nhiều dòng, Hủy có viền và hai nút nằm dưới ô")
        val save = detail.actionColors(SAVE_NOTE)
        assertTrue(save.background.a > 0 && save.background != detail.actionColors(CANCEL).background,
            "Bước 2: Lưu ghi chú là nút chính")
        assertColor("#2B7FFF", detail.noteBorderColor(), "Bước 3: viền khi nhập")
        detail.clickAction(CANCEL)
        assertTrue(!detail.noteEditorVisible() && detail.placeholderVisible(), "Bước 4: Hủy giữ ghi chú trống")
        saveNote(5, NOTE, first)
        assertTrue(EDIT_NOTE in detail.actionNames(), "Bước 5: đổi sang nút sửa ghi chú")
        events.open()
        expectRows(6, seed)
        assertEquals(first.lines().take(2), events.noteLines(seed.marker), "Bước 6: cột Note hiện hai dòng đầu")
        openDetail(7, id)
        changeDetail(7, RESOLVE, RESOLVED)
        saveNote(7, EDIT_NOTE, second)
        assertTrue(detail.statusIs(RESOLVED), "Bước 7: ghi chú lưu ở Resolved")
        changeDetail(8, FALSE_POSITIVE, FALSE_POSITIVE)
        saveNote(8, EDIT_NOTE, first)
        assertTrue(detail.statusIs(FALSE_POSITIVE), "Bước 8: ghi chú lưu ở False Positive")
        val api = byId(9, id)
        assertEquals(first, EventResponseSpec.note(api), "Bước 9: API giữ đủ ba dòng")
        assertEquals(FALSE_POSITIVE, EventResponseSpec.status(api), "Bước 9: trạng thái API")
    }

    @Test
    @Tag("TCEVT_031")
    @Tag("NegativeCase")
    @DisplayName("TCEVT_031 Xác minh mở chi tiết event không tồn tại hiện thông báo không tìm thấy sự kiện, không trang trắng; API trả 404.")
    fun TCEVT_031() {
        val id = "EVT-000000000000"
        checkRole(1, Role.SYSTEM_ADMIN)
        loginAs()
        detail.open(id)
        assertTrue(detail.waitForDetail(10_000) == id && navBar.waitForSidebar() && layout.waitForBell(10_000),
            "Bước 1: trang lỗi vẫn có sidebar và header")
        val messageVisible = detail.waitUntil(10_000) { detail.missingEvent() }
        val brokenContent = detail.technicalErrorVisible() || detail.evidenceVisible() || detail.actionsVisible()
        val errorCount = pageErrors().size
        val response = EventApiClient(tokenOf()).use { it.byId(id) }
        navBar.clickMenu(EVENTS_MENU)
        assertAll(
            { assertTrue(messageVisible, "Bước 2: có thông báo event không tồn tại") },
            { assertFalse(brokenContent, "Bước 2: không hiện lỗi kỹ thuật, video hoặc thao tác") },
            { assertEquals(0, errorCount, "Bước 2: không có lỗi JavaScript") },
            { assertEquals(404, response.status, "Bước 3: GET trả 404") },
            { assertTrue(events.waitForPath(EventsPage.PATH, 10_000) && events.waitForRows(), "Bước 4: quay về danh sách") },
        )
    }

    @Test
    @Tag("TCEVT_034")
    @Tag("EdgeCase")
    @Tag("Windows")
    @DisplayName("TCEVT_034 Xác minh event và bằng chứng được lưu 180 ngày: event 179 ngày trước còn xem, phát, tải được bằng chứng; event 181 ngày trước cùng bằng chứng tự bị loại bỏ.")
    fun TCEVT_034() {
        val today = LocalDate.now(TimeText.VN_ZONE)
        val witness = retentionWitness(today)
        val expired = requiredValue(EventResponseSpec.id(witness.expired), "Bước 1: mã E181 trước dọn")
        val oldImage = requiredValue(EventResponseSpec.string(witness.expired, "image"), "Bước 1: đường dẫn ảnh E181 trước dọn")
        val oldVideo = requiredValue(EventResponseSpec.string(witness.expired, "video"), "Bước 1: đường dẫn video E181 trước dọn")
        val kept = config(1, "SF_TCEVT_179_ID", "Cần event cách ngày dọn 179 ngày")
        val image = config(1, "SF_TCEVT_179_IMAGE", "Cần đường dẫn ảnh E179")
        val video = config(1, "SF_TCEVT_179_VIDEO", "Cần đường dẫn video E179")
        val imageField = config(1, "SF_TCEVT_IMAGE_FIELD", "Cần tên trường ảnh")
        val videoField = config(1, "SF_TCEVT_EVIDENCE_FIELD", "Cần tên trường video")
        checkRole(1, Role.SYSTEM_ADMIN)
        val files = EventEvidenceClient(tokenOf())
        needs(1, kept != expired, "Cần E179 và E181 riêng biệt")
        requireDistinctMedia(files, listOf(image, video, oldImage, oldVideo), 1)
        loginAs()
        val playback = detail.observeEvidence {
            openDetail(1, kept)
            assertTrue(detail.playAvailable(), "Bước 1: có nút phát")
            playInFrame(2)
        }
        assertFalse(playback.openedTab || playback.downloaded, "Bước 2: phát ngay trong khung")
        val data = byId(3, kept)
        needs(3, EventResponseSpec.time(data)?.atZone(TimeText.VN_ZONE)?.toLocalDate() == today.minusDays(179),
            "Cần E179 có ngày phát hiện cách ngày dọn 179 ngày")
        val imageLink = requiredValue(EventResponseSpec.string(data, imageField), "Bước 3: thiếu link ảnh")
        val videoLink = requiredValue(EventResponseSpec.string(data, videoField), "Bước 3: thiếu link video")
        assertTrue(files.sameFile(imageLink, image) && files.sameFile(videoLink, video),
            "Bước 3: link ảnh và video trùng với fixture E179")
        assertTrue(detail.evidenceSourceLoaded(playback, videoLink), "Bước 3: phát đúng video trong API")
        verifyEvidence(files, 4, image, "image/", 200)
        verifyEvidence(files, 5, video, "video/", 200)
        verifyEvidence(files, 6, oldImage, "image/", 404)
        verifyEvidence(files, 7, oldVideo, "video/", 404)
        val removed = EventApiClient(tokenOf()).use { it.byId(expired) }
        assertEquals(404, removed.status, "Bước 8: GET chi tiết E181 trả 404 sau tác vụ dọn")

        val oldNew = witness.unclosed ?: blocked(8, "Cần bản chụp event New quá hạn trước tác vụ dọn")
        val overdueNew = config(8, "SF_TCEVT_181_NEW_ID", "Cần ID đối chứng New theo EVT-DETAIL-05")
        val newBeforeTime = EventResponseSpec.time(oldNew)
        needs(8, overdueNew !in setOf(kept, expired) && EventResponseSpec.id(oldNew) == overdueNew &&
            EventResponseSpec.status(oldNew) == NEW && newBeforeTime != null && newBeforeTime < witness.capturedAt &&
            newBeforeTime.atZone(TimeText.VN_ZONE).toLocalDate() == today.minusDays(181),
            "Event đối chứng phải New, đúng ngày và có trong bản chụp trước dọn")
        val newEvent = byId(8, overdueNew)
        assertEquals(newBeforeTime, EventResponseSpec.time(newEvent), "EVT-DETAIL-05: mốc phát hiện New sau dọn vẫn khớp")
        assertEquals(NEW, EventResponseSpec.status(newEvent), "EVT-DETAIL-05: event quá hạn chưa xử lý vẫn New")
        val newImage = requiredValue(EventResponseSpec.string(newEvent, imageField), "EVT-DETAIL-05: link ảnh của New")
        val newVideo = requiredValue(EventResponseSpec.string(newEvent, videoField), "EVT-DETAIL-05: link clip của New")
        val oldNewImage = EventResponseSpec.string(oldNew, "image") ?: blocked(8, "Thiếu đường dẫn ảnh New trước dọn")
        val oldNewVideo = EventResponseSpec.string(oldNew, "video") ?: blocked(8, "Thiếu đường dẫn clip New trước dọn")
        assertTrue(files.sameFile(newImage, oldNewImage) && files.sameFile(newVideo, oldNewVideo),
            "EVT-DETAIL-05: đúng ảnh và clip trước dọn của event New")
        requireDistinctMedia(files, listOf(image, video, oldImage, oldVideo, newImage, newVideo), 8)
        verifyEvidence(files, 8, newImage, "image/", 200)
        verifyEvidence(files, 8, newVideo, "video/", 200)
    }

    private data class RetentionWitness(val capturedAt: Instant, val expired: JsonObject, val unclosed: JsonObject?)

    private fun retentionWitness(today: LocalDate): RetentionWitness {
        val path = Path.of(config(1, "SF_TCEVT_RETENTION_WITNESS", "Cần xác nhận QA trước và sau tác vụ dọn"))
        needs(1, Files.isRegularFile(path), "Thiếu JSON xác nhận lần dọn và dữ liệu E181 trước dọn")
        val root = runCatching { JsonParser.parseString(Files.readString(path)).asJsonObject }.getOrNull()
            ?: blocked(1, "JSON xác nhận dọn dữ liệu không hợp lệ")
        fun instant(field: String): Instant? = EventResponseSpec.string(root, field)?.let {
            runCatching { OffsetDateTime.parse(it).toInstant() }.getOrNull()
        }
        val captured = instant("capturedAt") ?: blocked(1, "Thiếu mốc chụp GET E181 trước dọn")
        val cleaned = instant("cleanedAt") ?: blocked(1, "Thiếu mốc hoàn tất tác vụ dọn")
        needs(1, captured < cleaned && cleaned <= Instant.now() && cleaned.atZone(TimeText.VN_ZONE).toLocalDate() == today,
            "Cần xác nhận chụp trước dọn và lần dọn hoàn tất trong ngày chạy theo giờ Việt Nam")
        val expired = root.get("expired")?.takeIf { it.isJsonObject }?.asJsonObject
            ?: blocked(1, "Thiếu bản chụp E181 trước dọn")
        val timestamp = EventResponseSpec.time(expired)
        needs(1, EventResponseSpec.status(expired) == RESOLVED && timestamp != null && timestamp < captured &&
            timestamp.atZone(TimeText.VN_ZONE).toLocalDate() == today.minusDays(181),
            "E181 trước dọn phải Resolved, đúng ngày phát hiện và tồn tại trước tác vụ dọn")
        return RetentionWitness(captured, expired, root.get("unclosed")?.takeIf { it.isJsonObject }?.asJsonObject)
    }

    private fun requireDistinctMedia(files: EventEvidenceClient, links: List<String>, step: Int) {
        needs(step, links.withIndex().all { (index, link) -> links.take(index).none { files.sameFile(it, link) } },
            "Cần đường dẫn bằng chứng riêng cho từng ảnh và clip")
    }

    private fun verifyEvidence(files: EventEvidenceClient, step: Int, path: String, kind: String, status: Int) {
        val file = files.download(path)
        assertEquals(status, file.status, "Bước $step: mã HTTP bằng chứng")
        if (status == 200) {
            assertTrue(file.type.startsWith(kind) && file.bytes > 0, "Bước $step: tải được tệp bằng chứng có dữ liệu")
        } else {
            assertFalse((file.type.startsWith("image/") || file.type.startsWith("video/")) && file.bytes > 0,
                "Bước $step: không còn dữ liệu bằng chứng")
        }
    }

    private fun playInFrame(step: Int) {
        val start = System.nanoTime()
        detail.play()
        var initial: Double? = null
        assertTrue(detail.waitUntil(10_000) {
            val position = detail.evidencePlaybackPosition() ?: return@waitUntil false
            val reference = initial
            if (reference == null) initial = position
            reference != null && position > reference
        } && System.nanoTime() - start <= 10_000_000_000L, "Bước $step: khung hình giải mã và thời gian phát tăng trong 10 giây")
    }

    private fun assertDetails(step: Int, seed: Seed, severity: String): EventDetailPage.Details {
        val details = requiredValue(detail.details(), "Bước $step: bốn mục thông tin")
        assertEquals(EventDetailPage.Details(severity, NEW, seed.camera.id, TimeText.vietnamLines(seed.time).joinToString(" ")),
            details, "Bước $step: mức, trạng thái, camera và ngày giờ khớp fixture")
        return details
    }

    private fun assertDetailApi(step: Int, id: String, details: EventDetailPage.Details, seed: Seed): JsonObject {
        val response = byId(step, id)
        assertEquals(details.severity, EventResponseSpec.severity(response), "Bước $step: mức trong API")
        assertEquals(details.status, EventResponseSpec.status(response), "Bước $step: trạng thái trong API")
        assertEquals(details.camera, EventResponseSpec.camera(response), "Bước $step: camera trong API")
        assertEquals(seed.time, EventResponseSpec.time(response), "Bước $step: thời điểm trong API")
        return response
    }

    private fun assertAiAnalysis(seed: Seed, data: JsonObject) {
        val selector = config(5, "SF_TCEVT_AI_SECTION_SELECTOR", "Cần selector của riêng khối phân tích AI từ DOM QA")
        val analysis = config(5, "SF_TCEVT_AI_SECTION_LABEL", "Cần nhãn khối phân tích AI đã xác nhận trên QA")
        val type = config(5, "SF_TCEVT_AI_TYPE_LABEL", "Cần nhãn loại vi phạm trong phần phân tích AI")
        val confidence = config(5, "SF_TCEVT_AI_CONFIDENCE_LABEL", "Cần nhãn độ tin cậy trong phần phân tích AI")
        val detected = config(5, "SF_TCEVT_AI_OBJECT_LABEL", "Cần nhãn đối tượng phát hiện trong phần phân tích AI")
        needs(5, setOf(analysis, type, confidence, detected).size == 4, "Nhãn khối và ba nhãn trường phải phân biệt")
        val fields = requiredValue(detail.analysisFields(selector, analysis, listOf(type, confidence, detected)),
            "Bước 5: khối Phân tích AI có ba cặp nhãn và giá trị nhìn thấy")
        assertEquals(PPE, fields[type], "Bước 5: loại vi phạm")
        assertEquals(seed.marker, fields[detected], "Bước 5: đối tượng phát hiện")
        val displayed = requiredValue(PERCENT.matchEntire(fields[confidence].orEmpty()), "Bước 5: độ tin cậy hiện bằng phần trăm")
        val number = displayed.groupValues[1].replace(',', '.')
        assertTrue(number.toDouble() in 0.0..100.0, "Bước 5: độ tin cậy hiển thị từ 0 đến 100%")
        val field = config(5, "SF_TCEVT_AI_CONFIDENCE_FIELD", "Cần trường API độ tin cậy", "aiConfidence")
        val unit = config(5, "SF_TCEVT_AI_CONFIDENCE_UNIT", "Cần đơn vị độ tin cậy fraction hoặc percent")
        needs(5, unit in setOf("fraction", "percent"), "Đơn vị độ tin cậy cần là fraction hoặc percent")
        val score = EventResponseSpec.decimal(data, field)
            ?: blocked(5, "Cần QA ingest trả độ tin cậy cho đúng event PPE vừa publish theo G215")
        val expectedPercent = if (unit == "fraction") score * 100 else score
        needs(5, expectedPercent in 0.0..100.0, "Điểm độ tin cậy fixture ngoài miền đã xác nhận")
        val precision = number.substringAfter('.', "").length
        assertEquals(expectedPercent, number.toDouble(), 0.5 * Math.pow(10.0, -precision.toDouble()),
            "Bước 5: độ tin cậy khớp API theo độ chính xác hiển thị")
    }

    private data class VideoClockInput(val ocrPath: Path, val crop: List<Double>, val position: Double)

    private fun videoClockInput(): VideoClockInput {
        val ocrPath = Path.of(config(4, "SF_TCEVT_TESSERACT", "Cần trình OCR Tesseract cục bộ"))
        needs(4, Files.isRegularFile(ocrPath), "Chưa tìm thấy trình OCR cục bộ")
        val crop = BurnedVideoClock.crop(config(4, "SF_TCEVT_FRAME_CLOCK_CROP", "Cần vùng chứa giờ ghi trên khung hình"))
            ?: blocked(4, "Vùng giờ ghi cần x,y,w,h theo tỷ lệ từ 0 đến 1")
        val detectionPosition = config(4, "SF_TCEVT_FRAME_DETECTION_SECONDS", "Cần vị trí trong clip tương ứng lúc phát hiện")
            .toDoubleOrNull()?.takeIf { it >= 0 && it < 15 }
            ?: blocked(4, "Vị trí phát hiện phải từ 0 đến dưới 15 giây")
        return VideoClockInput(ocrPath, crop, detectionPosition)
    }

    private fun assertTimeline(step: Int) {
        assertTrue(detail.hasText("Event timeline"), "Bước $step: tiêu đề Timeline")
        assertEquals(listOf("Event Detected", "Alert Sent", "Awaiting Response"),
            detail.timelineMoments().map { it.title }, "Bước $step: thứ tự ba mốc")
        assertTrue(detail.timelineBoxes().zipWithNext().all { (above, lower) -> below(lower, above) },
            "Bước $step: ba mốc xếp dọc")
    }

    private fun changeDetail(step: Int, button: String, status: String, target: EventDetailPage = detail) {
        target.clickAction(button)
        assertTrue(target.waitForStatus(status), "Bước $step: trạng thái đổi thành $status")
        assertFalse(target.dialogVisible(), "Bước $step: không có hộp xác nhận")
    }

    private fun assertLastStatus(step: Int, status: String) {
        assertTrue(detail.waitUntil { detail.timelineMoments().lastOrNull()?.title?.contains(status, ignoreCase = true) == true },
            "Bước $step: mốc cuối đổi theo trạng thái")
        assertTrue(detail.timelineMoments().none { it.title == "Awaiting Response" }, "Bước $step: không còn mốc chờ")
    }

    private fun saveNote(step: Int, openButton: String, note: String) {
        detail.clickAction(openButton)
        detail.fillNote(note)
        detail.clickAction(SAVE_NOTE)
        assertTrue(detail.waitUntil { !detail.noteEditorVisible() && detail.noteVisible(note) }, "Bước $step: ghi chú hiển thị đủ dòng")
    }

    private fun timingValues(step: Int, process: String, alert: String): Pair<Double, Double> {
        fun value(label: String): Double {
            val text = detail.informationValue(label).orEmpty()
            val input = requiredValue(SECONDS.matchEntire(text), "Bước $step: $label có giá trị theo giây")
            return input.groupValues[1].toDouble()
        }
        return value(process) to value(alert)
    }

    private fun readTimingSample(file: Path): Map<String, Pair<Double, Double>> {
        val lines = Files.readAllLines(file).filter(String::isNotBlank)
        assertEquals(SAMPLE_HEADER, lines.firstOrNull(), "Bước 3: header của file mẫu")
        val entries = lines.drop(1).map { line ->
            val columns = line.split(',').map(String::trim)
            assertEquals(3, columns.size, "Bước 3: mỗi dòng có ID và hai thời gian")
            val process = requiredValue(columns[1].toDoubleOrNull(), "Bước 3: thời gian xử lý là số")
            val alert = requiredValue(columns[2].toDoubleOrNull(), "Bước 3: thời gian phản hồi là số")
            assertTrue(columns[0].isNotBlank() && process.isFinite() && alert.isFinite() && process >= 0 && alert >= 0,
                "Bước 3: ID và hai thời gian hợp lệ")
            columns[0] to (process to alert)
        }
        assertEquals(100, entries.size, "Bước 3: file có chính xác 100 dòng dữ liệu")
        return entries.toMap().also { assertEquals(100, it.size, "Bước 3: không lặp mã event") }
    }

    companion object {
        private const val RESOLVE = "Resolve"
        private const val NOTE = "Note"
        private const val EDIT_NOTE = "Edit Note"
        private const val CANCEL = "Cancel"
        private const val SAVE_NOTE = "Save Note"
        private const val PROCESS_LABEL = "SF_TCEVT_PROCESS_LABEL"
        private const val ALERT_LABEL = "SF_TCEVT_ALERT_LABEL"
        private const val PROCESS_FIELD = "SF_TCEVT_PROCESS_FIELD"
        private const val ALERT_FIELD = "SF_TCEVT_ALERT_FIELD"
        private const val SAMPLE_HEADER = "eventId,processingSeconds,alertResponseSeconds"
        private val PERCENT = Regex("""(\d+(?:[.,]\d+)?)\s*%""")
        private val DURATION = Regex("""(?<!\d)(\d+):([0-5]\d)(?!\d)""")
        private val SECONDS = Regex("""\s*(\d+(?:\.\d+)?)\s*(?:s|sec|seconds?)?\s*""", RegexOption.IGNORE_CASE)
    }
}
