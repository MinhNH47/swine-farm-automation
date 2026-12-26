package com.nextrobotics.swinefarm.tests.events

import com.google.gson.JsonObject
import com.nextrobotics.swinefarm.api.client.EventApiClient
import com.nextrobotics.swinefarm.api.client.EventEvidenceClient
import com.nextrobotics.swinefarm.api.spec.EventResponseSpec
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.core.utils.RunId
import com.nextrobotics.swinefarm.core.utils.TimeText
import com.nextrobotics.swinefarm.pages.events.EventDetailPage
import com.nextrobotics.swinefarm.pages.events.EventsPage
import com.nextrobotics.swinefarm.tests.support.below
import com.nextrobotics.swinefarm.tests.support.leftOf
import com.nextrobotics.swinefarm.tests.support.near
import com.nextrobotics.swinefarm.tests.support.EventFixtures.Seed
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import java.nio.file.Files
import java.nio.file.Path
import java.time.Instant
import java.time.temporal.ChronoUnit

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
        assertAnalysis(5, "SF_TCEVT_AI_TYPE_LABEL", "nhãn loại vi phạm trong phần phân tích AI", PPE)
        assertAnalysis(5, "SF_TCEVT_AI_OBJECT_LABEL", "nhãn đối tượng vi phạm trong phần phân tích AI", seed.marker)
        assertFalse(detail.confidenceVisible(), "Bước 5: không hiện độ tin cậy")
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
        assertDetailApi(8, id, details, seed)
        finishWithBlockers()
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
    @Tag("real-data")
    @DisplayName("TCEVT_026 Xác minh P95 thời gian xử lý tối đa 3 giây và P95 thời gian phản hồi cảnh báo tối đa 5 giây trên 100 event do pipeline AI thật sinh.")
    fun TCEVT_026() {
        val file = Path.of(config(1, "SF_TCEVT_AI_SAMPLE", "Cần file 100 event từ pipeline AI thật theo cửa sổ Last hour, đủ người lạ, vi phạm PPE, phun khử trùng thiếu thời gian, xe rời khu cách ly sớm"))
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
        assertSampleKinds(1, sample)
        val observed = sample.take(3).associate { event ->
            val id = requiredValue(EventResponseSpec.id(event), "Bước 2: mã event mẫu")
            openDetail(2, id)
            id to timingValues(2, process, alert)
        }
        assertEquals(100, data.size, "Bước 3: đủ 100 cặp, 100 ID khác nhau")
        assertEquals(observed, data.filterKeys { it in observed }, "Bước 3: ba cặp đối chiếu trùng với dữ liệu xuất")
        assertTrue(data.values.map { it.first }.sorted()[94] <= 3.0, "Bước 4: P95 xử lý tối đa 3 giây")
        assertTrue(data.values.map { it.second }.sorted()[94] <= 5.0, "Bước 5: P95 phản hồi tối đa 5 giây")
        finishWithBlockers()
    }

    @Test
    @Tag("TCEVT_027")
    @Tag("HappyCase")
    @Tag("partial")
    @Tag("real-data")
    @DisplayName("TCEVT_027 Xác minh nút phát phát clip bằng chứng ngay trong khung, clip dài từ 15 đến 30 giây, thời lượng hiển thị bằng độ dài clip và clip khớp thời điểm phát hiện; không có nút tải clip.")
    fun TCEVT_027() {
        val id = config(1, "SF_TCEVT_EVIDENCE_ID", "Cần ID event AI thật PPE hoặc Disinfection có clip và giờ ghi hình")
        loginAs()
        var overlay: String? = null
        val playback = detail.observeEvidence {
            openDetail(1, id)
            overlay = detail.videoTimestamp()
            assertTrue(detail.playAvailable(), "Bước 1: có nút phát trong khung")
            val rendered = requiredValue(DURATION.find(detail.durationText().orEmpty()), "Bước 2: thời lượng dạng m:ss")
            val seconds = rendered.groupValues[1].toInt() * 60 + rendered.groupValues[2].toInt()
            assertTrue(seconds in 15..30, "Bước 2: clip từ 0:15 đến 0:30, đang là ${rendered.value}")
            assertFalse(detail.downloadControlVisible(), "Bước 2: không có nút tải clip")
            playInFrame(3)
            assertTrue(detail.waitUntil((seconds + 10L) * 1_000) { detail.playback()?.ended == true }, "Bước 4: video phát đến hết")
            val ended = requiredValue(detail.playback(), "Bước 4: trạng thái trình phát")
            assertEquals(seconds.toDouble(), ended.duration, 1.0, "Bước 4: tổng thời lượng clip")
            assertEquals(seconds.toDouble(), ended.current, 1.0, "Bước 4: thời lượng đã phát")
            assertFalse(detail.downloadControlVisible(), "Bước 4: không có nút tải clip sau khi phát")
        }
        assertFalse(playback.openedTab, "Bước 3: không mở tab mới trong lúc phát")
        assertFalse(playback.downloaded, "Bước 3: không tải file trong lúc phát")
        val data = byId(5, id)
        val timestamp = requiredValue(EventResponseSpec.time(data), "Bước 5: API có giờ phát hiện")
        assertTrue((-5L..5L).any { TimeText.vietnamLines(timestamp.plusSeconds(it)).joinToString(" ") == overlay },
            "Bước 4: giờ trên lớp phủ khớp giờ phát hiện, lệch tối đa 5 giây")
        assertTrue(EventResponseSpec.type(data) in setOf(DISINFECTION, PPE), "Bước 5: loại event của fixture")
        val field = config(5, "SF_TCEVT_EVIDENCE_FIELD", "Cần xác nhận trường API link video", "videoClipUrl")
        val source = requiredValue(EventResponseSpec.string(data, field), "Bước 5: API có link video bằng chứng")
        assertTrue(detail.evidenceSourceLoaded(playback, source), "Bước 5: trình phát đã mở và phát hết link trong API")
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
        val before = closedToday(2)
        val middle = before.plus(resolved = 0, falsePositive = 1)
        val expected = before.plus(resolved = 1, falsePositive = 0)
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
        // Từ bước 3 tab 1 đã có thể hiện Resolved và đúng tỷ lệ cuối, nên phải thấy tab 1 theo kịp bước 5 trước khi bấm lại Resolve
        switchToTab(0)
        assertTrue(events.waitForStatus(seed.marker, FALSE_POSITIVE), "Bước 5: dòng ở tab 1 thành False Positive")
        val rateProblem = watchRate(middle, expected) {
            switchToTab(1)
            val resolvedAt = System.nanoTime()
            changeDetail(6, RESOLVE, RESOLVED, second)
            switchToTab(0)
            assertTrue(observeWithin(events, resolvedAt, BOX_LIMIT) { events.status(seed.marker) == RESOLVED },
                "Bước 7: dòng ở tab 1 thành Resolved trong 5 giây")
        }
        assertEquals(expected, closedToday(7), "Bước 7: số Resolved, False Positive hôm nay")
        assertNull(rateProblem, "Bước 7: box tỷ lệ ở tab 1")
        rateMoves(7, middle, expected)
        assertEquals(originalDocument, events.documentIdentity(), "Bước 7: không tải lại tab")
        assertEquals(RESOLVED, EventResponseSpec.status(byId(8, id)), "Bước 8: trạng thái trong API")
        finishWithBlockers()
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
            detail.actionBordered(CANCEL), "Bước 2: ô ghi chú nhiều dòng và hai nút")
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
    @DisplayName("TCEVT_034 Xác minh ảnh và video bằng chứng được lưu 180 ngày rồi tự bị loại bỏ, nội dung sự kiện vẫn được giữ lại: event 179 ngày trước còn xem được bằng chứng; event 181 ngày trước vẫn mở được nội dung nhưng không còn bằng chứng.")
    fun TCEVT_034() {
        needs(1, config(1, "SF_TCEVT_RETENTION_DATE", "Dev xác nhận đã chạy dọn dữ liệu hôm nay") == today.toString(),
            "Cần ngày dọn dữ liệu trùng ngày chạy theo giờ Việt Nam")
        val kept = config(1, "SF_TCEVT_179_ID", "Cần event cách đây 179 ngày")
        val expired = config(1, "SF_TCEVT_181_ID", "Cần event Resolved cách đây 181 ngày")
        val image = config(1, "SF_TCEVT_179_IMAGE", "Cần đường dẫn ảnh E179")
        val video = config(1, "SF_TCEVT_179_VIDEO", "Cần đường dẫn video E179")
        val oldImage = config(1, "SF_TCEVT_181_IMAGE", "Cần đường dẫn ảnh E181 trước dọn dữ liệu")
        val oldVideo = config(1, "SF_TCEVT_181_VIDEO", "Cần đường dẫn video E181 trước dọn dữ liệu")
        needs(1, kept != expired && setOf(image, video, oldImage, oldVideo).size == 4,
            "Cần hai event và bốn đường dẫn bằng chứng riêng")
        checkRole(1, Role.SYSTEM_ADMIN)
        val files = EventEvidenceClient(tokenOf())
        loginAs()
        independently(
            { assertKeptEvidence(kept, files, image, video) },
            { assertGone(6, files, oldImage) },
            { assertGone(7, files, oldVideo) },
            { assertExpiredContent(8, expired) },
        )
        finishWithBlockers()
    }

    @Test
    @Tag("TCEVT_038")
    @Tag("NegativeCase")
    @Tag("Windows")
    @DisplayName("TCEVT_038 Xác minh khi đổi Status hoặc lưu ghi chú không thành công vì mất kết nối tới máy chủ thì web báo lỗi, giữ nguyên Status và ghi chú cũ; có kết nối lại thì thao tác được.")
    fun TCEVT_038() {
        val oldNote = "Ghi chu cu ${RunId.value}"
        val newNote = "Ghi chu moi ${RunId.value}"
        val errors = saveErrors(4)
        checkRole(1, Role.SYSTEM_ADMIN)
        val id = seededId(publish(1, "luu loi", camera(1)), 1)
        loginAs()
        openDetail(2, id)
        saveNote(2, NOTE, oldNote)
        assertTrue(detail.statusIs(NEW), "Bước 2: Status New")

        detail.setSavesBlocked(true)
        failSave(4, errors?.first()) { detail.clickAction(RESOLVE) }
        assertTrue(detail.statusIs(NEW), "Bước 4: Status vẫn là New khi không lưu được")
        detail.clickAction(EDIT_NOTE)
        detail.fillNote(newNote)
        failSave(5, errors?.last()) { detail.clickAction(SAVE_NOTE) }
        assertFalse(!detail.noteEditorVisible() && detail.noteVisible(newNote), "Bước 5: không hiện Ghi chú 2 như đã lưu")

        detail.setSavesBlocked(false)
        detail.reload()
        assertTrue(detail.waitForContent(OPEN_LIMIT), "Bước 6: trang tải lại")
        assertTrue(detail.waitUntil { detail.noteVisible(oldNote) } && detail.statusIs(NEW), "Bước 6: Status New, ghi chú là Ghi chú 1")
        changeDetail(7, RESOLVE, RESOLVED)
        assertFalse(detail.technicalErrorVisible() || errors.orEmpty().any(detail::hasText), "Bước 7: web không báo lỗi")
        val saved = byId(8, id)
        assertEquals(RESOLVED to oldNote, EventResponseSpec.status(saved) to EventResponseSpec.note(saved), "Bước 8: Status và ghi chú trong API")
        finishWithBlockers()
    }

    /** Chữ web báo khi không đổi được Status và khi không lưu được ghi chú; chưa có thì ghi blocker, các phần khác vẫn kiểm. */
    private fun saveErrors(step: Int): List<String>? {
        val key = "SF_TCEVT_SAVE_ERRORS_EN"
        val texts = EnvConfig.optional(key)?.split('|')?.map(String::trim)
        if (texts == null) block("Bước $step cần dev xác nhận $key (chữ báo không đổi được Status | chữ báo không lưu được ghi chú)")
        else needs(step, texts.size == 2 && texts.none(String::isEmpty), "$key cần đủ 2 chữ cách nhau bằng |")
        return texts
    }

    /** Request lưu do [save] gửi phải bị chặn. Web báo [error] trong 5 giây và không báo thành công lần nào. */
    private fun failSave(step: Int, error: String?, save: () -> Unit) {
        val (succeeded, failed) = detail.observeSave(BOX_LIMIT, error) {
            clearNetwork()
            save()
        }
        assertTrue(apiCalls().any { it.status == -1 && it.method != "GET" && it.path.startsWith("/api/events/") },
            "Bước $step: web gửi request lưu và request bị chặn")
        if (succeeded == null) block("Bước $step chưa biết web có báo thành công không vì chữ báo thành công của lần lưu trước vẫn hiện")
        else assertFalse(succeeded, "Bước $step: web không báo thành công")
        if (failed == null) block("Bước $step chưa phân biệt được chữ báo lỗi vì chữ của lần lưu trước vẫn hiện")
        else if (error != null) assertTrue(failed, "Bước $step: web báo $error")
    }

    private fun assertKeptEvidence(id: String, files: EventEvidenceClient, image: String, video: String) {
        val playback = detail.observeEvidence {
            openDetail(1, id)
            assertTrue(detail.playAvailable(), "Bước 1: có nút phát")
            playInFrame(2)
        }
        assertFalse(playback.openedTab || playback.downloaded, "Bước 2: phát ngay trong khung")
        val data = byId(3, id)
        needs(3, detectedDaysAgo(data) == 179L, "Cần SF_TCEVT_179_ID là event cách ngày chạy 179 ngày")
        independently(
            {
                val imageField = config(3, "SF_TCEVT_IMAGE_FIELD", "Cần tên trường ảnh")
                val videoField = config(3, "SF_TCEVT_EVIDENCE_FIELD", "Cần tên trường video")
                val imageLink = requiredValue(EventResponseSpec.string(data, imageField), "Bước 3: thiếu link ảnh")
                val videoLink = requiredValue(EventResponseSpec.string(data, videoField), "Bước 3: thiếu link video")
                assertTrue(files.sameFile(imageLink, image) && files.sameFile(videoLink, video),
                    "Bước 3: link ảnh và video trùng với fixture E179")
                assertTrue(detail.evidenceSourceLoaded(playback, videoLink), "Bước 3: phát đúng video trong API")
            },
            { assertReadable(4, files, image, "image/") },
            { assertReadable(5, files, video, "video/") },
        )
    }

    private fun assertReadable(step: Int, files: EventEvidenceClient, path: String, kind: String) {
        val file = files.download(path)
        assertEquals(200, file.status, "Bước $step: mã HTTP khi đọc bằng chứng")
        assertTrue(file.type.startsWith(kind) && file.bytes > 0, "Bước $step: tải được tệp $kind có dữ liệu")
    }

    private fun assertGone(step: Int, files: EventEvidenceClient, path: String) {
        val file = files.download(path)
        assertEquals(404, file.status, "Bước $step: mã HTTP khi file đã bị loại bỏ")
        assertFalse(file.bytes > 0 && (file.type.startsWith("video/") || file.type.startsWith("image/")),
            "Bước $step: không còn dữ liệu ảnh hoặc video")
    }

    /** Event quá hạn giữ nội dung, chỉ mất ảnh và video. */
    private fun assertExpiredContent(step: Int, id: String) {
        val data = byId(step, id)
        needs(step, detectedDaysAgo(data) == 181L, "Cần SF_TCEVT_181_ID là event cách ngày chạy 181 ngày")
        val severity = requiredValue(EventResponseSpec.severity(data), "Bước $step: API giữ mức của event")
        val camera = requiredValue(EventResponseSpec.camera(data), "Bước $step: API giữ camera của event")
        val time = requiredValue(EventResponseSpec.time(data), "Bước $step: API giữ thời điểm phát hiện")
        assertEquals(RESOLVED, EventResponseSpec.status(data), "Bước $step: API giữ Status của event")
        clearNetwork()
        openDetail(step, id)
        assertEquals(EventDetailPage.Details(severity, RESOLVED, camera, TimeText.vietnamLines(time).joinToString(" ")),
            detail.details(), "Bước $step: trang giữ mức, Status, camera và thời điểm phát hiện")
        assertTrue(!detail.technicalErrorVisible() && pageErrors().isEmpty(), "Bước $step: trang không lỗi")
        val message = EnvConfig.optional("SF_TCEVT_EVIDENCE_GONE_TEXT")
        if (message == null) block("Bước $step cần dev xác nhận SF_TCEVT_EVIDENCE_GONE_TEXT (chữ báo không còn ảnh, video trong khung bằng chứng)")
        else assertTrue(detail.waitUntil(BOX_LIMIT) { detail.evidenceShows(message) }, "Bước $step: khung bằng chứng báo $message")
    }

    private fun detectedDaysAgo(event: JsonObject): Long? =
        EventResponseSpec.time(event)?.let { ChronoUnit.DAYS.between(it.atZone(TimeText.VN_ZONE).toLocalDate(), today) }

    /** Giá trị cạnh nhãn của phần phân tích AI; nhãn trong [key] do dev cung cấp, chưa có thì ghi blocker. */
    private fun assertAnalysis(step: Int, key: String, what: String, expected: String) {
        val label = EnvConfig.optional(key)
        if (label == null) block("Bước $step cần dev xác nhận $key ($what)")
        else assertEquals(expected, detail.analysisValue(label), "Bước $step: $label")
    }

    /** Mẫu phải có đủ 4 loại sự kiện nêu ở phần chuẩn bị; giá trị `eventType` của từng loại do dev cung cấp. */
    private fun assertSampleKinds(step: Int, sample: List<JsonObject>) {
        val key = "SF_TCEVT_AI_SAMPLE_TYPES"
        val kinds = EnvConfig.optional(key)?.split('|')?.map(String::trim)
        if (kinds == null) {
            block("Bước $step cần dev xác nhận $key (eventType của người lạ, vi phạm PPE, phun khử trùng thiếu thời gian, xe rời khu cách ly sớm)")
            return
        }
        needs(step, kinds.size == 4, "$key cần đủ 4 giá trị cách nhau bằng |")
        val missing = kinds - sample.mapNotNull(EventResponseSpec::type).toSet()
        needs(step, missing.isEmpty(), "Mẫu 100 event còn thiếu loại $missing")
    }

    private fun playInFrame(step: Int) {
        val start = System.nanoTime()
        detail.play()
        assertTrue(detail.waitUntil(10_000) {
            detail.playback()?.let { it.current > 0 && it.ready >= 2 } == true
        } && System.nanoTime() - start <= 10_000_000_000L, "Bước $step: video phát trong khung tối đa 10 giây")
    }

    private fun assertDetails(step: Int, seed: Seed, severity: String): EventDetailPage.Details {
        val details = requiredValue(detail.details(), "Bước $step: bốn mục thông tin")
        assertEquals(EventDetailPage.Details(severity, NEW, seed.camera.id, TimeText.vietnamLines(seed.time).joinToString(" ")),
            details, "Bước $step: mức, trạng thái, camera và ngày giờ khớp fixture")
        return details
    }

    private fun assertDetailApi(step: Int, id: String, details: EventDetailPage.Details, seed: Seed) {
        val response = byId(step, id)
        assertEquals(details.severity, EventResponseSpec.severity(response), "Bước $step: mức trong API")
        assertEquals(details.status, EventResponseSpec.status(response), "Bước $step: trạng thái trong API")
        assertEquals(details.camera, EventResponseSpec.camera(response), "Bước $step: camera trong API")
        assertEquals(seed.time, EventResponseSpec.time(response), "Bước $step: thời điểm trong API")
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
        private val DURATION = Regex("""(?<!\d)(\d+):([0-5]\d)(?!\d)""")
        private val SECONDS = Regex("""\s*(\d+(?:\.\d+)?)\s*(?:s|sec|seconds?)?\s*""", RegexOption.IGNORE_CASE)
    }
}
