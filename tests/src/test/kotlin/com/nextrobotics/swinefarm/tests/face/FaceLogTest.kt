package com.nextrobotics.swinefarm.tests.face

import com.nextrobotics.swinefarm.api.client.ApiCall
import com.nextrobotics.swinefarm.api.client.ConfiguredApiClient
import com.nextrobotics.swinefarm.api.spec.FaceSpec.LogField
import com.nextrobotics.swinefarm.api.spec.FaceSpec.ProfileField
import com.nextrobotics.swinefarm.api.spec.FaceSpec.Record
import com.nextrobotics.swinefarm.api.spec.ResponseSpec
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.core.utils.TimeText
import com.nextrobotics.swinefarm.pages.common.AccessLogPage.Row
import com.nextrobotics.swinefarm.pages.common.PanelPage.PageMove
import com.nextrobotics.swinefarm.pages.common.RowCount
import com.nextrobotics.swinefarm.pages.face.FaceAccessPage.Tab
import com.nextrobotics.swinefarm.pages.face.FaceLogPage
import com.nextrobotics.swinefarm.pages.face.FaceVerificationPage
import com.nextrobotics.swinefarm.tests.support.below
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import org.junit.jupiter.api.function.Executable
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/** Tab Access Log: bố cục, dữ liệu, nhãn, phân trang, bằng chứng, hạn lưu và quyền Operator. */
@Tag("TCFACE")
class FaceLogTest : FaceTestSupport() {

    @Test
    @Tag("TCFACE_014") @Tag("HappyCase")
    @DisplayName("TCFACE_014 Bố cục Access Log EN: tab con, thứ tự cột có mã người dùng, chân bảng khớp API; không có Export, Farm, Watchlist")
    fun TCFACE_014() {
        openModule()
        openLog()
        assertTrue(face.tabs().first { it.text == Tab.LOG.en }.color.matches(BLUE), "Bước 1: tab Access Log đang chọn")
        val subTabs = accessLog.subTabs()
        assertEquals(listOf(Tab.LOG.en), subTabs.map { it.first }, "Bước 2: 1 tab con Access Log")
        val subTab = subTabs.single().second
        assertAll(
            { assertColor("#DBEAFE", subTab.background, "Bước 2: nền tab con") },
            { assertColor("#1447E6", subTab.color, "Bước 2: chữ tab con") },
            { assertFalse(accessLog.hasTabNamed("watchlist"), "Bước 2: không có tab Watchlist") },
            { assertEquals(null, accessLog.export(), "Bước 3: không có nút Export") },
            { assertFalse(accessLog.hasBadgeCount(), "Bước 3: không có badge số dòng") },
            { assertFalse(FARM.containsMatchIn(face.shownText()), "Bước 3: không có ô Farm") },
        )
        val headers = accessLog.headers()
        assertAll(
            { assertEquals(FaceLogPage.COLUMNS, headers.filter { it in FaceLogPage.COLUMNS }, "Bước 4: các cột đã có chữ đúng thứ tự") },
            { assertEquals(FaceLogPage.COLUMNS.size + 1, headers.size, "Bước 4: chỉ thêm một cột mã người dùng, đang có $headers") },
            { assertDevText("SF_TCFACE_EN_LOG_HEADERS", headers, 4, "9 cột theo thứ tự, gồm cột mã người dùng và chữ cột cuối") },
            { assertTrue(accessLog.timeHeaderHasIcon(), "Bước 4: TIME có icon đồng hồ") },
            { assertTrue(headers.none(REMOVED_COLUMNS::containsMatchIn), "Bước 4: không có cột độ tin cậy, ACTIONS, Farm") },
            { accessLog.headerStyles().forEachIndexed { index, style ->
                assertColor(HEADER_BACKGROUND, style.background, "Bước 4: nền tiêu đề ${headers[index]}")
                assertColor(GRAY_TEXT, style.color, "Bước 4: chữ tiêu đề ${headers[index]}")
            } },
        )
        val count = footer(5)
        val table = accessLog.tableBox()
        val foot = accessLog.footerBox()
        assertAll(
            { assertEquals(accessLog.rows().size, count.shown, "Bước 5: số dòng đang hiện") },
            { assertColor(PALE_TEXT, accessLog.footerColor(), "Bước 5: chữ chân bảng") },
            { assertTrue(below(foot, table), "Bước 5: chân bảng dưới bảng") },
            { assertTrue(foot != null && table != null && foot.x > table.x + table.width / 2, "Bước 5: chân bảng ở bên phải") },
        )
        assertTotal(6)
        finishWithBlockers()
    }

    private fun footer(step: Int): RowCount {
        assertTrue(face.waitUntil { accessLog.count() != null }, "Bước $step: chân bảng ghi Showing … of … records")
        return accessLog.count() ?: blocked(step, "chân bảng vừa tải lại")
    }

    /** Tổng số lượt trên API bằng chân bảng. */
    private fun assertTotal(step: Int) {
        val list = api { accessLog(LOG_LIMIT) }
        rowsOf(list, step, "API nhật ký")
        val total = ResponseSpec.total(list.json) ?: blocked(step, "response nhật ký không có trường tổng")
        assertEquals(footer(step).total, total, "Bước $step: tổng số lượt trên API bằng chân bảng")
    }

    @Test
    @Tag("TCFACE_015") @Tag("HappyCase")
    @DisplayName("TCFACE_015 Dữ liệu từng cột nhật ký: ngày giờ mới nhất ở trên, vai trò theo hồ sơ, người lạ và Unknown không ghi hồ sơ")
    fun TCFACE_015() {
        val personA = requireConfig(PERSON_A)
        openModule()
        openLog()
        val rows = accessLog.rows()
        assertNewestFirst(rows, 2)
        assertStyle(rows.first(), FaceLogPage.TIME, "#101828", 2)
        val userColumn = userColumn()

        val known = findLogRow(3, "lượt của người A") { it.text(FaceLogPage.PERSON) == personA } ?: blocked(3, "cần lượt của người trong $PERSON_A")
        assertEquals(EMPLOYEE, known.text(FaceLogPage.ROLE), "Bước 3: ROLE TYPE của người A")
        assertNotNull(userColumn, "Bước 4: bảng có một cột mã người dùng")
        assertTrue(known.text(userColumn).any(Char::isLetterOrDigit), "Bước 4: lượt của người A có mã người dùng để đối chứng")
        assertWithoutProfile(strangerRow(4), userColumn, "lượt người lạ")
        val unknown = findLogRow(4, "lượt Unknown") { it.text(FaceLogPage.STATUS) == FaceVerificationPage.UNKNOWN } ?: blocked(4, "cần lượt Unknown")
        assertWithoutProfile(unknown, userColumn, "lượt Unknown")

        val row = accessLog.rows().first()
        val camera = faceCameras(5).singleOrNull { it.identity == row.text(FaceLogPage.CAMERA) }
        assertNotNull(camera, "Bước 5: CAMERA là mã của một camera FaceID")
        assertEquals(camera.zone, row.text(FaceLogPage.GATE), "Bước 5: GATE là khu vực của camera")
        accessLog.styles(row, FaceLogPage.GATE).forEach { assertColor(PLAIN_TEXT, it?.color, "Bước 5: chữ GATE") }
        assertStyle(row, FaceLogPage.CAMERA, PLAIN_TEXT, 5)
        // Tìm người A, Unknown đã lật trang và mất thời gian, có thể có lượt mới: đọc lại 3 dòng đầu ngay trước khi gọi API.
        assertFirstRows(logWalk().rows().take(3).toList(), 3, 6)
        finishWithBlockers()
    }

    private fun assertNewestFirst(rows: List<Row>, step: Int): List<LocalDateTime> {
        val moments = rows.mapNotNull(FaceLogPage::moment)
        assertEquals(rows.size, moments.size, "Bước $step: mọi dòng có ngày dd/mm/yyyy và giờ hh:mm:ss")
        assertEquals(moments.sortedDescending(), moments, "Bước $step: lượt mới nhất ở trên")
        return moments
    }

    private fun assertStyle(row: Row, column: String, color: String, step: Int) {
        val styles = accessLog.styles(row, column)
        assertTrue(styles.isNotEmpty(), "Bước $step: có chữ ở cột $column")
        assertAll(styles.map { style -> Executable {
            assertNotNull(style, "Bước $step: đọc được kiểu chữ $column")
            assertColor(color, style.color, "Bước $step: chữ $column")
            assertTrue(style.monospace, "Bước $step: $column là chữ đơn cách")
        } })
    }

    /** Lượt Denied do chưa đăng ký. Chưa có chữ lý do của dev thì nhận theo lượt Denied không ghi tên hồ sơ. */
    private fun strangerRow(step: Int): Row {
        val reason = EnvConfig.optional(UNREGISTERED_KEY)
        if (reason == null) block("Bước $step cần dev xác nhận $UNREGISTERED_KEY để biết lượt Denied nào của người chưa đăng ký")
        return findLogRow(step, "lượt người lạ") {
            it.text(FaceLogPage.STATUS) == FaceVerificationPage.DENIED &&
                if (reason != null) it.text(FaceLogPage.REASON) == reason else isNobody(it.text(FaceLogPage.PERSON))
        } ?: blocked(step, "cần lượt Denied của người chưa đăng ký")
    }

    private fun assertWithoutProfile(row: Row, userColumn: String, what: String) {
        assertTrue(row.text(userColumn) in setOf("", DASH), "Bước 4: $what không ghi mã người dùng (không in dữ liệu)")
        assertNobody(row.text(FaceLogPage.PERSON), 4, what)
        assertEquals(DASH, row.text(FaceLogPage.ROLE), "Bước 4: ROLE TYPE của $what")
    }

    private fun assertFirstRows(rows: List<Row>, count: Int, step: Int) {
        if (rows.size < count) blocked(step, "cần ít nhất $count lượt")
        val entries = logEntries(api { accessLog(LOG_LIMIT) }, step)?.take(count) ?: return
        assertEquals(count, entries.size, "Bước $step: API có đủ $count lượt đầu")
        assertAll(rows.zip(entries).flatMapIndexed { index, (row, entry) ->
            val place = "dòng ${index + 1}"
            val unknown = isNobody(row.text(FaceLogPage.PERSON))
            listOf(
                Executable { assertEquals(entry.time(LogField.TIME)?.let(::momentOf), FaceLogPage.moment(row), "Bước $step: ngày giờ $place") },
                Executable { assertTrue(isStatus(entry.text(LogField.STATUS), row.text(FaceLogPage.STATUS)), "Bước $step: trạng thái $place") },
                Executable { assertEquals(entry.text(LogField.GATE), row.text(FaceLogPage.GATE), "Bước $step: cổng $place") },
                Executable { assertEquals(entry.text(LogField.CAMERA), row.text(FaceLogPage.CAMERA), "Bước $step: camera $place") },
                Executable { assertSame(personOf(entry), if (unknown) "" else row.text(FaceLogPage.PERSON), "Bước $step: người $place") },
                // Vai trò của lượt không gắn hồ sơ trên trang là dấu "—", API có thể để trống.
                Executable { if (!unknown) assertTrue(isStatus(entry.text(LogField.ROLE), row.text(FaceLogPage.ROLE)), "Bước $step: vai trò $place") },
            )
        })
    }

    private fun momentOf(time: Instant): LocalDateTime = time.atZone(TimeText.VN_ZONE).toLocalDateTime().withNano(0)

    @Test
    @Tag("TCFACE_016") @Tag("HappyCase")
    @DisplayName("TCFACE_016 Xác minh nhãn trạng thái ở Access Log: chỉ có 3 loại \"Approved\", \"Denied\", \"Unknown\", đúng chữ, đúng màu và khớp API.")
    fun TCFACE_016() {
        openModule()
        openLog()
        val rows = accessLog.rows()
        val statuses = rows.map { it.text(FaceLogPage.STATUS) }
        assertEquals(emptySet<String>(), statuses.toSet() - RESULT_TAGS.keys, "Bước 2: không có nhãn ngoài 3 loại")
        RESULT_TAGS.forEach { (status, colors) ->
            val row = rows.firstOrNull { it.text(FaceLogPage.STATUS) == status } ?: return@forEach block("Bước 3 cần lượt $status trong 50 lượt mới nhất")
            val paint = accessLog.paint(row, FaceLogPage.STATUS, status)
            if (colors != null) assertPaint(colors.take(2), paint, "Bước 3: nhãn $status")
            else assertTrue(paint != null && visibleUnknownTag(paint.background.a, paint.border.a),
                "Bước 3: Unknown có nền và viền nhìn thấy")
            assertTrue(accessLog.statusLabelIsOutlined(row), "Bước 3: nhãn $status bo góc, viền 1 px")
        }
        if (rows.size < COMPARED_ROWS) blocked(4, "cần ít nhất $COMPARED_ROWS lượt")
        logEntries(api { accessLog(LOG_LIMIT) }, 4)?.take(COMPARED_ROWS)?.let { entries ->
            assertEquals(
                entries.map { it.time(LogField.TIME)?.let(::momentOf) to it.text(LogField.STATUS)?.lowercase() },
                rows.take(COMPARED_ROWS).map { FaceLogPage.moment(it) to it.text(FaceLogPage.STATUS).lowercase() },
                "Bước 4: thời điểm, trạng thái của 5 lượt mới nhất",
            )
        }
        finishWithBlockers()
    }

    @Test
    @Tag("TCFACE_017") @Tag("HappyCase")
    @DisplayName("TCFACE_017 Phân trang Access Log 50 dòng, nút đầu, trước, sau, cuối đúng trạng thái; tổng khớp API")
    fun TCFACE_017() {
        openModule()
        openLog()
        val total = footer(1).total
        if (total <= 2 * FaceLogPage.PAGE_SIZE) blocked(1, "cần hơn 100 lượt, đang có $total")
        val first = accessLog.rows()
        val firstTimes = assertNewestFirst(first, 1)
        assertEquals(FaceLogPage.PAGE_SIZE, first.size, "Bước 2: số dòng trang đầu")
        assertMoves(2, locked = setOf(PageMove.FIRST, PageMove.PREVIOUS))

        settleLog { accessLog.turnPage(PageMove.NEXT) }
        requireSameTotal(total, 3)
        val second = accessLog.rows()
        val secondTimes = assertNewestFirst(second, 3)
        assertEquals(FaceLogPage.PAGE_SIZE, second.size, "Bước 3: số dòng trang 2")
        assertTrue(secondTimes.first() <= firstTimes.last(), "Bước 3: trang 2 là các lượt cũ hơn trang đầu")
        assertEquals(0, second.count { row -> first.any { it.cells == row.cells } }, "Bước 3: số dòng trùng trang đầu")

        settleLog { accessLog.turnPage(PageMove.LAST) }
        requireSameTotal(total, 4)
        val last = accessLog.rows()
        val lastTimes = assertNewestFirst(last, 4)
        assertEquals((total - 1) % FaceLogPage.PAGE_SIZE + 1, last.size, "Bước 4: số dòng trang cuối theo tổng $total")
        assertTrue(lastTimes.first() <= secondTimes.last(), "Bước 4: trang cuối là các lượt cũ nhất")
        assertMoves(4, locked = setOf(PageMove.NEXT, PageMove.LAST))
        settleLog { accessLog.turnPage(PageMove.FIRST) }
        requireSameTotal(total, 4)
        assertTrue(accessLog.rows().map(Row::cells) == first.map(Row::cells), "Bước 4: bảng về đúng các dòng trang đầu (không in dữ liệu)")
        assertTotal(5)
    }

    /** 4 nút chuyển trang đều hiện; nút trong [locked] mờ, nút còn lại bấm được. */
    private fun assertMoves(step: Int, locked: Set<PageMove>) = assertAll(PageMove.entries.map { move ->
        Executable {
            val button = accessLog.pageButton(move)
            assertNotNull(button, "Bước $step: có nút ${move.name}")
            if (move in locked) assertTrue(!button.enabled && button.dimmed, "Bước $step: nút ${move.name} mờ, không bấm được")
            else assertTrue(button.enabled, "Bước $step: nút ${move.name} bấm được")
        }
    })

    /** Có lượt mới giữa chừng thì các trang dịch đi, không so được. */
    private fun requireSameTotal(total: Int, step: Int) {
        if (footer(step).total != total) blocked(step, "có lượt mới trong lúc chuyển trang, cần chạy lại khi không có người qua cổng")
    }

    @Test
    @Tag("TCFACE_018") @Tag("HappyCase")
    @DisplayName("TCFACE_018 Icon mắt mở hộp ảnh bằng chứng đúng lượt, không có nút tải, X giữ trang đang xem; lượt không ảnh không mở")
    fun TCFACE_018() {
        val personA = requireConfig(PERSON_A)
        openModule()
        openLog()
        val row = findLogRow(1, "lượt Approved có ảnh của người A") {
            it.text(FaceLogPage.PERSON) == personA && it.text(FaceLogPage.STATUS) == FaceVerificationPage.APPROVED && it.text(FaceLogPage.EVIDENCE) != DASH
        } ?: blocked(1, "cần lượt Approved có ảnh của người trong $PERSON_A")
        assertAll(
            { assertEquals(FaceLogPage.PHOTO, row.text(FaceLogPage.EVIDENCE), "Bước 2: chữ cột bằng chứng") },
            { assertTrue(hasEye(row), "Bước 2: có icon mắt") },
            { assertColor(GRAY_TEXT, accessLog.iconColor(row, FaceLogPage.EVIDENCE), "Bước 2: icon mắt") },
            { assertColor(GRAY_TEXT, accessLog.textColor(row, FaceLogPage.EVIDENCE, FaceLogPage.PHOTO), "Bước 2: chữ Photo") },
        )
        val before = accessLog.rows()
        val total = footer(2).total
        assertTrue(accessLog.openEvidence(row), "Bước 3: hộp ảnh bằng chứng mở")
        assertTrue(accessLog.waitForEvidenceContent(), "Bước 4: ảnh tải được")
        val shown = accessLog.evidence()
        val box = accessLog.evidenceBox()
        val camera = row.text(FaceLogPage.CAMERA)
        assertAll(
            { assertTrue(box.centered, "Bước 3: hộp ở giữa màn hình") },
            { assertSame("$personA · ${FaceVerificationPage.APPROVED}", shown.title, "Bước 4: tiêu đề hộp") },
            { assertTrue(box.titleBold, "Bước 4: tiêu đề đậm") },
            { assertTrue("$camera · ${FaceLogPage.clock(row)}" in shown.lines, "Bước 4: dòng phụ ghi mã camera, giờ của lượt") },
            { assertColor(PALE_TEXT, box.closeColor, "Bước 4: icon X") },
            { assertOnlyClose(box, 4) },
            { assertTrue(shown.hasImage, "Bước 4: hộp hiện ảnh") },
            { assertColor("#0F172B", shown.imageBorder, "Bước 4: viền khung ảnh") },
            { assertPath(box.path, row, personA, 4) },
            { assertColor(PALE_TEXT, box.pathStyle.color, "Bước 4: chữ đường dẫn") },
            { assertTrue(box.pathStyle.monospace, "Bước 4: đường dẫn chữ đơn cách") },
        )
        assertTrue(accessLog.closeEvidence(), "Bước 5: X đóng hộp")
        requireSameTotal(total, 5)
        assertTrue(accessLog.rows() == before, "Bước 5: bảng giữ nguyên trang đang xem (không in dữ liệu)")
        val empty = findLogRow(6, "lượt không có ảnh") { it.text(FaceLogPage.EVIDENCE) == DASH } ?: blocked(6, "cần lượt không có ảnh")
        assertTrue(hasEye(empty), "Bước 6: dòng không có ảnh vẫn có icon mắt")
        accessLog.pressEye(empty)
        assertFalse(face.waitUntil(NO_OPEN_WINDOW) { accessLog.evidenceIsOpen() || dialog.isOpen() }, "Bước 6: bấm không mở hộp")
        finishWithBlockers()
    }

    private fun hasEye(row: Row): Boolean = accessLog.iconNames(row, FaceLogPage.EVIDENCE).any { it == "lucide-eye" }

    /** Hộp ảnh chỉ có nút X, không có icon tải. */
    private fun assertOnlyClose(box: FaceLogPage.EvidenceBox, step: Int) = assertAll(
        { assertEquals(null, accessLog.evidenceDownload(), "Bước $step: không có icon tải") },
        { assertTrue(box.closeColor != null && box.buttons == 1, "Bước $step: hộp chỉ có nút X, đang có ${box.buttons} nút") },
    )

    /** Đường dẫn theo mẫu của Testcases: ngày của lượt, mã camera, mã người dùng của hồ sơ [person]. */
    private fun assertPath(path: String, row: Row, person: String, step: Int) {
        val day = FaceLogPage.moment(row)?.let(FILE_DATE::format)
        val pattern = Regex("""faceid/captures_sightings_${day}_\d{6}_${Regex.escape(row.text(FaceLogPage.CAMERA))}_t\d+_([^/\s]+)\.jpg""")
        val user = pattern.matchEntire(path)?.groupValues?.get(1)
        assertNotNull(user, "Bước $step: đường dẫn theo mẫu, đúng ngày và mã camera (không in đường dẫn)")
        val names = profileNames(step) ?: return
        val ids = profileRows(step).map { Record(it, names) }.filter { it.text(ProfileField.FULL_NAME) == person }.map { it.text(ProfileField.USER_ID) }
        assertTrue(user in ids, "Bước $step: tên file ghi mã người dùng của hồ sơ (không in dữ liệu)")
    }

    /** Chỉ đọc dữ liệu dev đã dựng và đã chạy tác vụ dọn; test không đổi giờ máy, không chạy tác vụ dọn. */
    @Test
    @Tag("TCFACE_020") @Tag("EdgeCase")
    @DisplayName("TCFACE_020 Ảnh bằng chứng giữ 180 ngày rồi bị loại; dòng nhật ký 181 ngày vẫn còn trên bảng và API")
    fun TCFACE_020() {
        qaOrigin()
        val camera = faceCamera(running = null)
        val kept = retained("SF_TCFACE_LOG_L179", 179)
        val expired = retained("SF_TCFACE_LOG_L181", 181)
        openModule()
        openLog()
        val keptRow = rowAt(kept, camera, 2)
        assertNotNull(keptRow, "Bước 2: bảng có lượt L179")
        assertEquals(FaceLogPage.PHOTO, keptRow.text(FaceLogPage.EVIDENCE), "Bước 2: lượt L179 có ảnh")
        assertTrue(hasEye(keptRow), "Bước 2: lượt L179 có icon mắt")
        val oldRow = rowAt(expired, camera, 3)
        assertNotNull(oldRow, "Bước 3: bảng vẫn có lượt L181")
        assertAll(
            { assertTrue(oldRow.text(FaceLogPage.PERSON).isNotEmpty(), "Bước 3: lượt L181 còn ghi người") },
            { assertTrue(oldRow.text(FaceLogPage.STATUS) in RESULT_TAGS, "Bước 3: lượt L181 còn ghi kết quả") },
            { assertFalse(FaceLogPage.PHOTO in oldRow.lines(FaceLogPage.EVIDENCE), "Bước 3: lượt L181 không còn ghi có ảnh") },
            { assertDevText("SF_TCFACE_EN_PHOTO_GONE", listOf(oldRow.text(FaceLogPage.EVIDENCE)), 3, "chữ cột EVIDENCE khi không còn ảnh") },
        )
        assertStored(kept, camera, 4)
        assertStored(expired, camera, 5)
        photo("SF_TCFACE_PHOTO_P179", 6)?.let { result ->
            assertOk(result, 6, "API đọc ảnh P179")
            assertTrue(IMAGE_MARK.containsMatchIn(result.body), "Bước 6: nội dung P179 là ảnh")
        }
        photo("SF_TCFACE_PHOTO_P181", 7)?.let { result ->
            assertEquals(404, result.status, "Bước 7: API đọc ảnh P181 trả 404")
            assertFalse(IMAGE_MARK.containsMatchIn(result.body), "Bước 7: không trả ảnh P181")
            devTexts("SF_TCFACE_PHOTO_GONE_CODE", 7, "mã báo không còn file")?.let { (code) -> assertTrue(code in result.body, "Bước 7: response có mã $code") }
        }
        finishWithBlockers()
    }

    /** Dòng của lượt [time] ở [camera]; bảng xếp mới nhất trước nên dừng khi gặp lượt cũ hơn. */
    private fun rowAt(time: Instant, camera: FaceCamera, step: Int): Row? {
        val moment = momentOf(time)
        return findLogRow(step, "lượt dev đã dựng", passed = { row -> FaceLogPage.moment(row)?.isBefore(moment) == true }) {
            FaceLogPage.moment(it) == moment && it.text(FaceLogPage.CAMERA) == camera.code
        }
    }

    /** Thời điểm lượt do dev dựng, phải cách hôm nay đúng [days] ngày theo giờ Việt Nam. */
    private fun retained(key: String, days: Long): Instant {
        val time = TimeText.parseInstant(requireConfig(key)) ?: blocked(1, "$key cần là thời điểm có múi giờ")
        if (dayOf(time) != today.minusDays(days)) blocked(1, "$key cần cách hôm nay $days ngày")
        return time
    }

    private fun dayOf(time: Instant): LocalDate = momentOf(time).toLocalDate()

    /** API lọc theo ngày của lượt vẫn trả lượt đó. */
    private fun assertStored(time: Instant, camera: FaceCamera, step: Int) {
        val call = devCall("SF_TCFACE_API_LOG_DAY", step, mapOf("date" to dayOf(time).toString())) ?: return
        val result = assertOk(send(call), step, "API nhật ký theo ngày")
        val entries: List<Record<LogField>> = logEntries(result, step) ?: return
        val found = entries.any { it.text(LogField.CAMERA) == camera.code && it.time(LogField.TIME)?.let(::momentOf) == momentOf(time) }
        val total = ResponseSpec.total(result.json)
        // Không thấy lượt chỉ có nghĩa khi đã nhận đủ lượt của ngày.
        if (!found && entries.isNotEmpty() && (total == null || total > entries.size)) {
            return block("Bước $step cần API trả đủ lượt của ngày: nhận ${entries.size}, trường tổng ${total ?: "không có"}")
        }
        assertTrue(found, "Bước $step: API có lượt của ngày ${dayOf(time)}")
    }

    private fun photo(key: String, step: Int): ApiResult? {
        val path = devTexts(key, step, "đường dẫn ảnh bằng chứng")?.first() ?: return null
        return devCall("SF_TCFACE_API_EVIDENCE", step, mapOf("path" to path))?.let(::send)
    }

    private fun send(call: ApiCall): ApiResult = ConfiguredApiClient(tokenOf()).use { it.send(call) }

    @Test
    @Tag("TCFACE_021") @Tag("SecurityPermissionCase")
    @DisplayName("TCFACE_021 Operator xem nhật ký và mở ảnh bằng chứng được; không có nút xuất, tải; API danh sách lượt trả 200")
    fun TCFACE_021() {
        requireDefaultOperator()
        openModule(Role.OPERATOR)
        openLog()
        assertEquals(null, accessLog.export(), "Bước 2: không có nút Export")
        val row = findLogRow(3, "lượt có ảnh") { it.text(FaceLogPage.EVIDENCE) == FaceLogPage.PHOTO } ?: blocked(3, "cần lượt có ảnh bằng chứng")
        assertTrue(accessLog.openEvidence(row), "Bước 3: hộp ảnh bằng chứng mở")
        assertTrue(accessLog.waitForEvidenceContent(), "Bước 3: xem được ảnh")
        assertOnlyClose(accessLog.evidenceBox(), 4)
        assertTrue(rowsOf(api(Role.OPERATOR) { accessLog(LOG_LIMIT) }, 5, "API nhật ký bằng token Operator").isNotEmpty(), "Bước 5: API trả danh sách lượt")
        finishWithBlockers()
    }

    private companion object {
        const val EMPLOYEE = "Employee"
        const val COMPARED_ROWS = 5
        val REMOVED_COLUMNS = Regex("confidence|score|actions?\\b|farm|độ tin cậy", RegexOption.IGNORE_CASE)
        val IMAGE_MARK = Regex("JFIF|Exif|PNG")
        val FILE_DATE: DateTimeFormatter = DateTimeFormatter.ofPattern("uuuuMMdd")
    }
}

internal fun visibleUnknownTag(background: Number, border: Number) = background.toDouble() > 0 && border.toDouble() > 0
