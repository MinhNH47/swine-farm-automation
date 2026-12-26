package com.nextrobotics.swinefarm.tests.face

import com.nextrobotics.swinefarm.api.client.ApiCall
import com.nextrobotics.swinefarm.api.client.ConfiguredApiClient
import com.nextrobotics.swinefarm.api.spec.FaceSpec.LogField
import com.nextrobotics.swinefarm.api.spec.FaceSpec.Record
import com.nextrobotics.swinefarm.api.spec.ResponseSpec
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.base.BasePage.DownloadedFile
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
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/** Tab Access Log: bố cục, dữ liệu, tìm lọc, bằng chứng, xuất file, hạn lưu và quyền Operator. */
@Tag("TCFACE")
class FaceLogTest : FaceTestSupport() {

    @Test
    @Tag("TCFACE_014") @Tag("HappyCase")
    @DisplayName("TCFACE_014 Bố cục Access Log EN: tab con, thanh công cụ, thứ tự cột, chân bảng khớp API")
    fun TCFACE_014() {
        openModule()
        openLog()
        assertTrue(face.tabs().first { it.text == Tab.LOG.en }.color.matches(BLUE), "Bước 1: tab Access Log đang chọn")
        val subTabs = accessLog.subTabs()
        assertEquals(listOf(Tab.LOG.en), subTabs.map { it.first }, "Bước 2: 1 tab con Access Log")
        val subTab = subTabs.single().second
        val export = accessLog.export()
        assertNotNull(export, "Bước 3: có nút Export")
        assertAll(
            { assertColor("#DBEAFE", subTab.background, "Bước 2: nền tab con") },
            { assertColor("#1447E6", subTab.color, "Bước 2: chữ tab con") },
            { assertFalse(accessLog.hasTabNamed("watchlist"), "Bước 2: không có tab Watchlist") },
            { assertTrue(accessLog.searchHasIcon(), "Bước 3: ô tìm có icon kính lúp") },
            { assertEquals(FaceLogPage.PLACEHOLDER, accessLog.searchPlaceholder(), "Bước 3: placeholder ô tìm") },
            { assertTrue(accessLog.searchIsWidest(), "Bước 3: ô tìm chiếm phần lớn chiều ngang") },
            { assertEquals(FaceLogPage.ALL, accessLog.selectedStatus(), "Bước 3: lọc trạng thái") },
            { assertFalse(accessLog.hasBadgeCount(), "Bước 3: không có badge số dòng") },
            { assertFalse(FARM.containsMatchIn(face.shownText()), "Bước 3: không có ô Farm") },
            { assertColor(BLUE, export.paint.background, "Bước 4: nền Export") },
            { assertColor(WHITE, export.paint.color, "Bước 4: chữ Export") },
            { assertTrue(accessLog.exportHasDownloadIcon(), "Bước 4: Export có icon tải") },
            { assertColor(PALE_TEXT, accessLog.funnelColor(), "Bước 4: icon phễu") },
        )
        val headers = accessLog.headers()
        assertAll(
            { assertEquals(FaceLogPage.COLUMNS, headers.filter { it in FaceLogPage.COLUMNS }, "Bước 5: 8 cột đúng thứ tự") },
            { assertDevText("SF_TCFACE_EN_LOG_HEADERS", headers, 5, "9 cột theo thứ tự, gồm cột độ tin cậy và chữ cột bằng chứng") },
            { assertTrue(accessLog.timeHeaderHasIcon(), "Bước 5: TIME có icon đồng hồ") },
            { assertTrue(headers.none { it.uppercase() in REMOVED_COLUMNS }, "Bước 5: không có cột ACTIONS, Farm") },
            { accessLog.headerStyles().forEachIndexed { index, style ->
                assertColor(HEADER_BACKGROUND, style.background, "Bước 5: nền tiêu đề ${headers[index]}")
                assertColor(GRAY_TEXT, style.color, "Bước 5: chữ tiêu đề ${headers[index]}")
            } },
        )
        val count = footer(6)
        val table = accessLog.tableBox()
        val foot = accessLog.footerBox()
        assertAll(
            { assertEquals(accessLog.rows().size, count.shown, "Bước 6: số dòng đang hiện") },
            { assertColor(PALE_TEXT, accessLog.footerColor(), "Bước 6: chữ chân bảng") },
            { assertTrue(below(foot, table), "Bước 6: chân bảng dưới bảng") },
            { assertTrue(foot != null && table != null && foot.x > table.x + table.width / 2, "Bước 6: chân bảng ở bên phải") },
        )
        val list = api { accessLog(LOG_LIMIT) }
        rowsOf(list, 7, "API nhật ký")
        val total = ResponseSpec.total(list.json) ?: blocked(7, "response nhật ký không có trường tổng")
        assertEquals(footer(7).total, total, "Bước 7: tổng số lượt trên API bằng chân bảng")
        finishWithBlockers()
    }

    private fun footer(step: Int): RowCount {
        assertTrue(face.waitUntil { accessLog.count() != null }, "Bước $step: chân bảng ghi Showing … of … records")
        return accessLog.count() ?: blocked(step, "chân bảng vừa tải lại")
    }

    @Test
    @Tag("TCFACE_015") @Tag("HappyCase")
    @DisplayName("TCFACE_015 Dữ liệu từng cột nhật ký: giờ mới nhất ở trên, vai trò theo hồ sơ, lượt Unknown, cổng, camera")
    fun TCFACE_015() {
        val personA = requireConfig(PERSON_A)
        openModule()
        openLog()
        val rows = accessLog.rows()
        val times = rows.map { it.text(FaceLogPage.TIME) }
        assertTrue(times.all { it.matches(CLOCK_TEXT) }, "Bước 2: giờ dạng hh:mm:ss")
        val moments = times.map(LocalTime::parse)
        assertEquals(moments.sortedDescending(), moments, "Bước 2: lượt mới nhất ở trên")
        assertStyle(rows.first(), FaceLogPage.TIME, "#101828", 2)

        val known = rows.firstOrNull { it.text(FaceLogPage.PERSON) == personA } ?: blocked(3, "cần lượt hôm nay của người trong $PERSON_A")
        assertEquals("Employee", known.text(FaceLogPage.ROLE), "Bước 3: ROLE TYPE của người A")
        val unknown = rows.firstOrNull { it.text(FaceLogPage.STATUS) == FaceVerificationPage.UNKNOWN } ?: blocked(4, "cần lượt Unknown của hôm nay")
        assertEquals(DASH, unknown.text(FaceLogPage.ROLE), "Bước 4: ROLE TYPE của lượt Unknown")
        unknownPerson(4)?.let { assertSame(it, unknown.text(FaceLogPage.PERSON), "Bước 4: PERSON của lượt Unknown") }

        val row = rows.first()
        val camera = faceCameras(5).singleOrNull { it.identity == row.text(FaceLogPage.CAMERA) }
        assertNotNull(camera, "Bước 5: CAMERA là mã của một camera FaceID")
        assertEquals(camera.zone, row.text(FaceLogPage.GATE), "Bước 5: GATE là khu vực của camera")
        assertColor(PLAIN_TEXT, accessLog.style(row, FaceLogPage.GATE)?.color, "Bước 5: chữ GATE")
        assertStyle(row, FaceLogPage.CAMERA, PLAIN_TEXT, 5)
        assertFirstRows(rows.take(3), 6)
        finishWithBlockers()
    }

    private fun assertStyle(row: Row, column: String, color: String, step: Int) {
        val style = accessLog.style(row, column)
        assertNotNull(style, "Bước $step: có chữ ở cột $column")
        assertColor(color, style.color, "Bước $step: chữ $column")
        assertTrue(style.monospace, "Bước $step: $column là chữ đơn cách")
    }

    private fun assertFirstRows(rows: List<Row>, step: Int) {
        if (rows.size < 3) blocked(step, "cần ít nhất 3 lượt hôm nay")
        val entries = logEntries(api { accessLog(LOG_LIMIT) }, step)?.take(3) ?: return
        assertEquals(3, entries.size, "Bước $step: API có đủ 3 lượt đầu")
        assertAll(rows.zip(entries).flatMapIndexed { index, (row, entry) ->
            val place = "dòng ${index + 1}"
            val unknown = row.text(FaceLogPage.STATUS) == FaceVerificationPage.UNKNOWN
            listOf(
                Executable { assertEquals(entry.time(LogField.TIME)?.let(TimeText::vietnamLines)?.last(), row.text(FaceLogPage.TIME), "Bước $step: giờ $place") },
                Executable { assertTrue(isStatus(entry.text(LogField.STATUS), row.text(FaceLogPage.STATUS)), "Bước $step: trạng thái $place") },
                Executable { assertEquals(entry.text(LogField.GATE), row.text(FaceLogPage.GATE), "Bước $step: cổng $place") },
                Executable { assertEquals(entry.text(LogField.CAMERA), row.text(FaceLogPage.CAMERA), "Bước $step: camera $place") },
                // Tên, vai trò của lượt Unknown trên trang là chữ cố định, API có thể để trống.
                Executable { if (!unknown) assertSame(entry.text(LogField.PERSON), row.text(FaceLogPage.PERSON), "Bước $step: người $place") },
                Executable { if (!unknown) assertTrue(isStatus(entry.text(LogField.ROLE), row.text(FaceLogPage.ROLE)), "Bước $step: vai trò $place") },
            )
        })
    }

    private fun searchLog(text: String) = reloadLog { accessLog.search(text) }

    private fun filterLog(status: String) = reloadLog { accessLog.selectStatus(status) }

    private fun reloadLog(action: () -> Unit) = settle({ accessLog.count() to accessLog.rows().map(Row::cells) }, action)

    private fun assertOnly(step: Int, what: String, matches: (Row) -> Boolean) {
        val rows = accessLog.rows()
        assertTrue(rows.isNotEmpty(), "Bước $step: có dòng $what")
        assertEquals(0, rows.count { !matches(it) }, "Bước $step: số dòng không phải $what")
    }

    private fun logOfDay(date: LocalDate, step: Int): ApiResult? =
        devCall("SF_TCFACE_API_LOG_DAY", step, mapOf("date" to date.toString()))?.let { assertOk(send(it), step, "API nhật ký theo ngày") }

    private fun send(call: ApiCall): ApiResult = ConfiguredApiClient(tokenOf()).use { it.send(call) }

    @Test
    @Tag("TCFACE_018") @Tag("HappyCase")
    @DisplayName("TCFACE_018 Icon mắt mở hộp ảnh bằng chứng đúng lượt, tải đúng file, X giữ tìm lọc; lượt không ảnh không mở")
    fun TCFACE_018() {
        val personA = requireConfig(PERSON_A)
        openModule()
        openLog()
        filterLog(FaceVerificationPage.APPROVED)
        searchLog(personA)
        assertOnly(1, "Approved của người A") {
            it.text(FaceLogPage.PERSON) == personA && it.text(FaceLogPage.STATUS) == FaceVerificationPage.APPROVED
        }
        val row = accessLog.rows().first()
        assertAll(
            { assertEquals(FaceLogPage.PHOTO, row.text(FaceLogPage.EVIDENCE), "Bước 2: chữ cột bằng chứng") },
            { assertTrue(accessLog.iconNames(row, FaceLogPage.EVIDENCE).any { it == "lucide-eye" }, "Bước 2: có icon mắt") },
            { assertColor(GRAY_TEXT, accessLog.iconColor(row, FaceLogPage.EVIDENCE), "Bước 2: icon mắt") },
            { assertColor(GRAY_TEXT, accessLog.textColor(row, FaceLogPage.EVIDENCE, FaceLogPage.PHOTO), "Bước 2: chữ Photo") },
        )
        assertTrue(accessLog.openEvidence(row), "Bước 3: hộp ảnh bằng chứng mở")
        assertTrue(accessLog.waitForEvidenceContent(), "Bước 4: ảnh tải được")
        val shown = accessLog.evidence()
        val box = accessLog.evidenceBox()
        val camera = row.text(FaceLogPage.CAMERA)
        assertAll(
            { assertTrue(box.centered, "Bước 3: hộp ở giữa màn hình") },
            { assertSame("$personA · ${FaceVerificationPage.APPROVED}", shown.title, "Bước 4: tiêu đề hộp") },
            { assertTrue(box.titleBold, "Bước 4: tiêu đề đậm") },
            { assertTrue("$camera · ${row.text(FaceLogPage.TIME)}" in shown.lines, "Bước 4: dòng phụ ghi mã camera, giờ của lượt") },
            { box.iconColors.zip(listOf("icon tải", "icon X")).forEach { (color, name) -> assertColor(PALE_TEXT, color, "Bước 4: $name") } },
            { assertTrue(shown.hasImage, "Bước 4: hộp hiện ảnh") },
            { assertColor("#0F172B", shown.imageBorder, "Bước 4: viền khung ảnh") },
            { assertTrue(evidencePath(camera).matches(box.path), "Bước 4: đường dẫn theo mẫu, đúng ngày và mã camera (không in đường dẫn)") },
            { assertColor(PALE_TEXT, box.pathStyle.color, "Bước 4: chữ đường dẫn") },
            { assertTrue(box.pathStyle.monospace, "Bước 4: đường dẫn chữ đơn cách") },
        )
        val files = accessLog.pressEvidenceDownload(DOWNLOAD_LIMIT)
        assertAll(
            { assertSame(listOf(box.path.substringAfterLast('/')), files.map(DownloadedFile::name), "Bước 5: tải đúng 1 file của hộp") },
            { assertTrue(files.singleOrNull()?.bytes?.let(::isImage) == true, "Bước 5: nội dung là ảnh") },
        )
        assertTrue(accessLog.closeEvidence(), "Bước 6: X đóng hộp")
        assertEquals(FaceVerificationPage.APPROVED, accessLog.selectedStatus(), "Bước 6: giữ lọc Approved")
        assertSame(personA, accessLog.searchText(), "Bước 6: giữ chữ tìm")
        searchLog("")
        filterLog(FaceLogPage.ALL)
        val empty = accessLog.rows().firstOrNull { it.text(FaceLogPage.EVIDENCE) == DASH } ?: blocked(7, "cần lượt không có ảnh ở trang đầu của hôm nay")
        assertTrue(accessLog.iconNames(empty, FaceLogPage.EVIDENCE).any { it == "lucide-eye" }, "Bước 7: dòng không có ảnh vẫn có icon mắt")
        accessLog.pressEye(empty)
        assertFalse(face.waitUntil(NO_OPEN_WINDOW) { accessLog.evidenceIsOpen() || dialog.isOpen() }, "Bước 7: bấm không mở hộp")
    }

    private fun evidencePath(camera: String): Regex =
        Regex("""faceid/captures_sightings_${FILE_DATE.format(today)}_\d{6}_${Regex.escape(camera)}_t\d+_[^/\s]+\.jpg""")

    /** Chỉ đọc dữ liệu dev đã dựng và đã chạy tác vụ dọn; test không đổi giờ máy, không chạy tác vụ dọn. */
    @Test
    @Tag("TCFACE_020") @Tag("EdgeCase")
    @DisplayName("TCFACE_020 Lượt và ảnh bằng chứng giữ 180 ngày: ngày 179 còn, ngày 181 không còn trên bảng, API, ảnh")
    fun TCFACE_020() {
        qaOrigin()
        val camera = faceCamera(running = null)
        val kept = retained("SF_TCFACE_LOG_L179", 179)
        val expired = retained("SF_TCFACE_LOG_L181", 181)
        openModule()
        openLog()
        reloadLog { accessLog.chooseDate(dayOf(kept)) }
        searchLog(camera.code)
        val row = findOnPages(clockOf(kept), 2)
        assertNotNull(row, "Bước 2: bảng có lượt L179")
        assertEquals(FaceLogPage.PHOTO, row.text(FaceLogPage.EVIDENCE), "Bước 2: lượt L179 có ảnh")
        assertTrue(accessLog.iconNames(row, FaceLogPage.EVIDENCE).any { it == "lucide-eye" }, "Bước 2: lượt L179 có icon mắt")
        reloadLog { accessLog.chooseDate(dayOf(expired)) }
        assertEquals(dayOf(expired), accessLog.date(), "Bước 3: lọc ngày của lượt L181")
        assertTrue(findOnPages(clockOf(expired), 3) == null, "Bước 3: bảng không có lượt L181")
        assertStored(kept, camera, 4, stored = true)
        assertStored(expired, camera, 5, stored = false)
        photo("SF_TCFACE_PHOTO_P179", 6)?.let { result ->
            assertOk(result, 6, "API tải ảnh P179")
            assertTrue(IMAGE_MARK.containsMatchIn(result.body), "Bước 6: nội dung P179 là ảnh")
        }
        photo("SF_TCFACE_PHOTO_P181", 7)?.let { result ->
            assertEquals(404, result.status, "Bước 7: API tải ảnh P181 trả 404")
            assertFalse(IMAGE_MARK.containsMatchIn(result.body), "Bước 7: không trả ảnh P181")
            devTexts("SF_TCFACE_PHOTO_GONE_CODE", 7, "mã báo không còn file")?.let { (code) -> assertTrue(code in result.body, "Bước 7: response có mã $code") }
        }
        finishWithBlockers()
    }

    /** Dòng có giờ [clock], tìm lần lượt từng trang; null khi đã xem đủ số dòng ghi ở chân bảng. */
    private fun findOnPages(clock: String, step: Int): Row? {
        var seen = 0
        var previous = emptyList<Row>()
        while (true) {
            val rows = accessLog.rows()
            // Bấm Next mà bảng không đổi thì dừng, vì nút có thể không khóa ở trang cuối.
            if (rows == previous) break
            rows.firstOrNull { it.text(FaceLogPage.TIME) == clock }?.let { return it }
            seen += rows.size
            previous = rows
            if (accessLog.pageButton(PageMove.NEXT)?.enabled != true) break
            reloadLog { accessLog.turnPage(PageMove.NEXT) }
        }
        val total = accessLog.count()?.total ?: if (seen == 0) 0 else blocked(step, "chân bảng ghi tổng số dòng")
        if (seen < total) blocked(step, "mới đọc được $seen/$total dòng của ngày, chưa đủ để kết luận")
        return null
    }

    /** Thời điểm lượt do dev dựng, phải cách hôm nay đúng [days] ngày theo giờ Việt Nam. */
    private fun retained(key: String, days: Long): Instant {
        val time = TimeText.parseInstant(requireConfig(key)) ?: blocked(1, "$key cần là thời điểm có múi giờ")
        if (dayOf(time) != today.minusDays(days)) blocked(1, "$key cần cách hôm nay $days ngày")
        return time
    }

    private fun dayOf(time: Instant): LocalDate = time.atZone(TimeText.VN_ZONE).toLocalDate()

    private fun clockOf(time: Instant): String = TimeText.vietnamLines(time).last()

    private fun assertStored(time: Instant, camera: FaceCamera, step: Int, stored: Boolean) {
        val result = logOfDay(dayOf(time), step) ?: return
        val entries: List<Record<LogField>> = logEntries(result, step) ?: return
        val found = entries.any { it.text(LogField.CAMERA) == camera.code && it.time(LogField.TIME)?.let(::clockOf) == clockOf(time) }
        val total = ResponseSpec.total(result.json)
        // Không thấy lượt chỉ có nghĩa khi đã nhận đủ lượt của ngày.
        if (!found && entries.isNotEmpty() && (total == null || total > entries.size)) {
            return block("Bước $step cần API trả đủ lượt của ngày: nhận ${entries.size}, trường tổng ${total ?: "không có"}")
        }
        assertEquals(stored, found, "Bước $step: API có lượt cách đây ${if (stored) 179 else 181} ngày")
    }

    private fun photo(key: String, step: Int): ApiResult? {
        val path = devTexts(key, step, "đường dẫn ảnh bằng chứng")?.first() ?: return null
        return devCall("SF_TCFACE_API_EVIDENCE", step, mapOf("path" to path))?.let(::send)
    }

    @Test
    @Tag("TCFACE_021") @Tag("SecurityPermissionCase")
    @DisplayName("TCFACE_021 Operator xem, tìm, lọc nhật ký được; Export và icon tải ảnh mờ, API trả 403")
    fun TCFACE_021() {
        requireDefaultOperator()
        openModule(Role.OPERATOR)
        openLog()
        val withPhoto = accessLog.rows().firstOrNull { it.text(FaceLogPage.EVIDENCE) == FaceLogPage.PHOTO }
        val camera = accessLog.rows().firstOrNull { it.text(FaceLogPage.STATUS) == FaceVerificationPage.UNKNOWN }?.text(FaceLogPage.CAMERA)
        if (camera == null) {
            block("Bước 2 cần lượt Unknown ở trang đầu của hôm nay")
        } else {
            searchLog(camera)
            filterLog(FaceVerificationPage.UNKNOWN)
            assertOnly(2, "Unknown của $camera") {
                it.text(FaceLogPage.CAMERA) == camera && it.text(FaceLogPage.STATUS) == FaceVerificationPage.UNKNOWN
            }
        }
        val export = accessLog.export()
        assertNotNull(export, "Bước 3: nút Export hiện")
        assertAll(
            { assertTrue(export.dimmed && !export.enabled, "Bước 3: Export mờ, không bấm được") },
            { assertNoDownload(3) { accessLog.pressExport(NO_DOWNLOAD_WINDOW) } },
        )
        assertTrue(rowsOf(api(Role.OPERATOR) { accessLog(LOG_LIMIT) }, 6, "API nhật ký bằng token Operator").isNotEmpty(), "Bước 6: API trả danh sách lượt")
        devCall("SF_TCFACE_API_LOG_EXPORT", 7)?.let { assertForbidden(it, 7, "API xuất nhật ký") }
        if (withPhoto == null) block("Bước 4, 5, 8 cần lượt có ảnh ở trang đầu của hôm nay") else assertPhotoLocked(withPhoto)
        finishWithBlockers()
    }

    /** Operator mở được ảnh của lượt [withPhoto] nhưng không tải được, trên trang và qua API. */
    private fun assertPhotoLocked(withPhoto: Row) {
        searchLog("")
        filterLog(FaceLogPage.ALL)
        val row = accessLog.rows().firstOrNull { it.cells == withPhoto.cells }
        assertNotNull(row, "Bước 4: lượt có ảnh hiện lại")
        assertTrue(accessLog.openEvidence(row), "Bước 4: hộp ảnh bằng chứng mở")
        assertTrue(accessLog.waitForEvidenceContent(), "Bước 4: xem được ảnh")
        val icon = accessLog.evidenceDownload()
        assertNotNull(icon, "Bước 5: icon tải hiện")
        val path = accessLog.evidenceBox().path
        assertAll(
            { assertTrue(icon.dimmed && !icon.enabled, "Bước 5: icon tải mờ, không bấm được") },
            { assertNoDownload(5) { accessLog.pressEvidenceDownload(NO_DOWNLOAD_WINDOW) } },
        )
        devCall("SF_TCFACE_API_EVIDENCE", 8, mapOf("path" to path))?.let { assertForbidden(it, 8, "API tải ảnh bằng chứng") }
    }

    private companion object {
        val REMOVED_COLUMNS = setOf("ACTIONS", "ACTION", "FARM")
        val IMAGE_MARK = Regex("JFIF|Exif|PNG")
        val FILE_DATE: DateTimeFormatter = DateTimeFormatter.ofPattern("uuuuMMdd")
    }
}
