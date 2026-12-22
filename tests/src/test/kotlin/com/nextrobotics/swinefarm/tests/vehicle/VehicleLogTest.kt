package com.nextrobotics.swinefarm.tests.vehicle

import com.nextrobotics.swinefarm.api.spec.VehicleLogSpec
import com.nextrobotics.swinefarm.api.spec.VehicleWhitelistSpec
import com.nextrobotics.swinefarm.core.base.BasePage.DownloadedFile
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.pages.vehicle.VehicleAccessPage
import com.nextrobotics.swinefarm.pages.vehicle.VehicleAccessPage.Tab
import com.nextrobotics.swinefarm.pages.vehicle.VehicleLogPage
import com.nextrobotics.swinefarm.pages.vehicle.VehicleLogPage.Row
import com.nextrobotics.swinefarm.tests.support.SampleFiles
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/** Đợt 1b: tab Access Log. */
@Tag("TCVEH")
class VehicleLogTest : VehicleTestSupport() {

    @Test
    @Tag("TCVEH_025") @Tag("HappyCase")
    @DisplayName("TCVEH_025 Bố cục Access Log EN: đầu khối, 4 bộ lọc, 13 cột, icon mắt, badge khớp API")
    fun TCVEH_025() {
        openModule()
        val before = boxes(1)
        val tabs = vehicle.tabs().map { it.text }
        openLog()
        val headers = accessLog.headers()
        val badge = accessLog.badgeText()
        val export = accessLog.export()
        val filters = accessLog.filterTexts()
        assertNotNull(badge, "Bước 2: có badge số lượt")
        assertNotNull(export, "Bước 2: có nút Export")
        assertAll(
            { assertEquals(before.keys, vehicle.boxValues().filterValues { it != null }.keys, "Bước 1: 5 box giữ nguyên") },
            { assertEquals(tabs, vehicle.tabs().map { it.text }, "Bước 1: 3 tab giữ nguyên") },
            { assertTrue(accessLog.hasTitle(), "Bước 2: tiêu đề Vehicle Access Log") },
            { assertColor(BLUE, accessLog.titleIconColor(), "Bước 2: icon khiên") },
            { assertTrue(badge.matches(Regex("""\d[\d,]* entries""")), "Bước 2: badge ghi số lượt, đang là \"$badge\"") },
            { assertColor("#DBEAFE", accessLog.badgePaint().background, "Bước 2: nền badge") },
            { assertColor("#1447E6", accessLog.badgePaint().color, "Bước 2: chữ badge") },
            { assertTrue(export.paint.border.a > 0 && accessLog.exportHasDownloadIcon(), "Bước 2: Export có viền và icon tải") },
            { assertTrue(accessLog.exportIsRightOfTitle(), "Bước 2: Export bên phải đầu khối") },
            { assertEquals(4, accessLog.filterCount(), "Bước 3: 4 bộ lọc") },
            { assertDevText("SF_TCVEH_EN_LOG_FILTERS", filters, 3, "bộ lọc ngày, biển số, nhà cung cấp, quyết định") },
            { assertEquals(VehicleLogPage.COLUMNS, headers.filter { it in VehicleLogPage.COLUMNS }, "Bước 4: 13 cột đúng thứ tự") },
            { accessLog.headerStyles().forEachIndexed { index, style ->
                assertColor("#F9FAFB", style.background, "Bước 4: nền tiêu đề ${headers[index]}")
                assertColor(GRAY_TEXT, style.color, "Bước 4: chữ tiêu đề ${headers[index]}")
            } },
            { assertEquals(accessLog.rows().size, accessLog.rowsWithEye(), "Bước 4: mỗi dòng có icon mắt ở cột ACTION") },
            { assertTrue(headers.none { it.uppercase() in REMOVED_COLUMNS }, "Bước 4: không có cột Camera, Confidence, Farm") },
            { extraColumns(4)?.let { extra -> assertTrue(headers.containsAll(extra), "Bước 4: cột kết quả xịt rửa, cách ly, người quyết định") } },
        )
        assertTrue(vehicle.waitUntil { logTotal(5) == accessLog.badgeCount() }, "Bước 5: tổng lượt trên API bằng số ở badge")
        finishWithBlockers()
    }

    @Test
    @Tag("TCVEH_026") @Tag("HappyCase")
    @DisplayName("TCVEH_026 Dữ liệu từng cột nhật ký: ngày giờ, biển số, đăng ký, nhãn và màu")
    fun TCVEH_026() {
        val registered = VehicleWhitelistSpec.vehicles(whitelist(1))
        openModule()
        openLog()
        val rows = accessLog.rows()
        val times = rows.map { it.lines(VehicleLogPage.TIME) }
        assertTrue(times.all { it.size == 2 && it[0].matches(DATE_TEXT) && it[1].matches(CLOCK_TEXT) }, "Bước 2: TIME có ngày dòng trên, giờ hh:mm:ss dòng dưới")
        val moments = times.map { LocalDateTime.parse(it.joinToString(" "), LOG_TIME) }
        assertEquals(moments.sortedDescending(), moments, "Bước 2: lượt mới nhất ở trên")

        assertAll(
            { rows.forEach { row ->
                val style = accessLog.plateStyle(row)
                assertNotNull(style, "Bước 3: dòng ${row.index + 1} có biển số")
                assertColor("#F3F4F6", style.background, "Bước 3: nền biển số dòng ${row.index + 1}")
                assertTrue(style.fontWeight >= 600 && "mono" in style.fontFamily.lowercase(), "Bước 3: biển số chữ đậm, đơn cách")
            } },
            { assertTrue(rows.none { REMOVED_PLATE_LABELS.containsMatchIn(it.text(VehicleLogPage.PLATE)) }, "Bước 3: không có nhãn biển giả lập, chưa xác minh") },
        )
        val manual = devTexts("SF_TCVEH_EN_MANUAL_PLATE", 3, "huy hiệu biển nhập tay")?.first()
        val badges = rows.map { it.lines(VehicleLogPage.PLATE).drop(1).joinToString(" ") }
        assertTrue(badges.all { it == "OCR" || (it.isNotEmpty() && (manual == null || it == manual)) }, "Bước 3: mỗi biển có huy hiệu nguồn")
        if ("OCR" !in badges) block("Bước 3 cần lượt có biển đọc từ camera")
        if (manual != null && manual !in badges) block("Bước 3 cần lượt có biển đã sửa tay")

        val known = rows.mapNotNull { row -> registered.firstOrNull { VehicleWhitelistSpec.samePlate(it.plate, row.first(VehicleLogPage.PLATE)) }?.let { row to it } }
        val unknown = rows - known.map { it.first }.toSet()
        if (unknown.isEmpty()) block("Bước 4 cần lượt chưa đăng ký ở trang đầu nhật ký")
        // Xe đăng ký sau khi qua cổng vẫn giữ lượt cũ là chưa đăng ký.
        val checked = known.filterNot { (row, _) -> row.first(VehicleLogPage.VENDOR) == DASH && row.first(VehicleLogPage.COMPLIANCE) == "Not Performed" }
        if (checked.isEmpty()) block("Bước 4 cần lượt của xe đã đăng ký ở trang đầu nhật ký")
        assertAll(
            { checked.forEach { (row, registration) ->
                assertEquals(registration.vendor ?: DASH, row.text(VehicleLogPage.VENDOR), "Bước 4: VENDOR dòng ${row.index + 1}")
                assertEquals(registration.driver ?: DASH, row.text(VehicleLogPage.DRIVER), "Bước 4: DRIVER dòng ${row.index + 1}")
                assertTrue(row.text(VehicleLogPage.VEHICLE).equals(registration.vehicleType?.replace('_', ' '), ignoreCase = true), "Bước 4: VEHICLE dòng ${row.index + 1}")
                assertTrue(accessLog.iconColor(row, VehicleLogPage.VEHICLE) != null, "Bước 4: icon xe dòng ${row.index + 1}")
                assertTrue(row.text(VehicleLogPage.GATE).let { it.isNotEmpty() && it != DASH }, "Bước 4: GATE dòng ${row.index + 1}")
            } },
            { unknown.forEach { row ->
                assertEquals(listOf(DASH, DASH), listOf(row.text(VehicleLogPage.VENDOR), row.text(VehicleLogPage.DRIVER)), "Bước 4: VENDOR, DRIVER của xe chưa đăng ký")
            } },
        )
        assertAll(
            { rows.forEach(::assertLabels) },
            { paintOfFirst(rows, VehicleLogPage.SCHEDULE, "Not Scheduled", GRAY_TAG) },
            { paintOfFirst(rows, VehicleLogPage.COMPLIANCE, "Not Performed", ORANGE_TAG) },
        )
        finishWithBlockers()
    }

    private fun assertLabels(row: Row) {
        val line = "dòng ${row.index + 1}"
        val decision = row.lines(VehicleLogPage.DECISION)
        val sprayed = row.text(VehicleLogPage.DISINFECTION).matches(SPRAY_TIME)
        assertAll(
            { assertTrue(row.text(VehicleLogPage.SCHEDULE) in SCHEDULES, "Bước 5: SCHEDULE $line") },
            { assertTrue(sprayed || row.text(VehicleLogPage.DISINFECTION) == NO_SPRAY, "Bước 5: DISINFECTION $line") },
            { assertEquals(if (sprayed) DETECTED else NOT_APPLICABLE, row.text(VehicleLogPage.SPRAYING), "Bước 5: SPRAYING $line") },
            { assertTrue(row.text(VehicleLogPage.COMPLIANCE) in COMPLIANCES, "Bước 5: COMPLIANCE $line") },
            { assertTrue(decision.firstOrNull() in DECISIONS, "Bước 5: DECISION $line") },
            { if (decision.firstOrNull() != DASH) {
                val reason = decision.drop(1).firstOrNull()
                assertNotNull(reason, "Bước 5: DECISION $line có lý do")
                assertColor(GRAY_TEXT, accessLog.textColor(row, VehicleLogPage.DECISION, reason), "Bước 5: chữ lý do $line")
            } },
        )
    }

    /** Nhật ký không bắt buộc có đủ mọi giá trị: thiếu nhãn cần đo màu thì ghi Blocked. */
    private fun paintOfFirst(rows: List<Row>, column: String, label: String, colors: List<String>) {
        val row = rows.firstOrNull { it.first(column) == label }
        if (row == null) block("Bước 5 cần lượt có nhãn $label ở trang đầu nhật ký")
        else assertPaint(colors, accessLog.paint(row, column, label), "Bước 5: nhãn $label")
    }

    @Test
    @Tag("TCVEH_027") @Tag("HappyCase")
    @DisplayName("TCVEH_027 EVIDENCE ghi Video hoặc Photo, icon mắt mở khung xem, tải về đúng file")
    fun TCVEH_027() {
        openModule()
        openLog()
        val rows = accessLog.rows()
        val sprayed = rows.firstOrNull { it.text(VehicleLogPage.SPRAYING) == DETECTED } ?: blocked(1, "cần lượt có phun ở trang đầu nhật ký")
        val dry = rows.firstOrNull { it.text(VehicleLogPage.COMPLIANCE) == "Not Performed" } ?: blocked(1, "cần lượt chưa đăng ký ở trang đầu nhật ký")
        assertAll(
            { assertEquals("Video", sprayed.text(VehicleLogPage.EVIDENCE), "Bước 2: EVIDENCE lượt có phun") },
            { assertEquals("Photo", dry.text(VehicleLogPage.EVIDENCE), "Bước 2: EVIDENCE lượt không phun") },
            { assertTrue(accessLog.iconNames(sprayed, VehicleLogPage.EVIDENCE).singleOrNull()?.contains("video") == true, "Bước 2: icon máy quay") },
            { assertTrue(accessLog.iconNames(dry, VehicleLogPage.EVIDENCE).singleOrNull()?.contains("camera") == true, "Bước 2: icon máy ảnh, không có icon mắt") },
            { listOf(sprayed, dry).forEach { assertColor("#2B7FFF", accessLog.iconColor(it, VehicleLogPage.EVIDENCE), "Bước 2: màu icon EVIDENCE") } },
            { assertEquals(rows.size, accessLog.rowsWithEye(), "Bước 2: mỗi dòng có icon mắt ở cột ACTION") },
        )
        assertTrue(accessLog.openEvidence(sprayed), "Bước 3: khung xem video mở")
        assertTrue(accessLog.waitForEvidenceContent(), "Bước 3: video tải được")
        val video = accessLog.evidence()
        assertAll(
            { assertTrue(video.title.isNotEmpty(), "Bước 3: tiêu đề") },
            { assertTrue(video.lines.any(EVIDENCE_SUBTITLE::containsMatchIn), "Bước 3: dòng phụ mã camera và giờ") },
            { assertTrue(video.hasVideo && video.hasPlayButton, "Bước 3: video có nút phát") },
            { assertTrue(video.mediaBackground?.isDark == true, "Bước 3: nền video tối") },
            { assertTrue(video.lines.any(FILE_PATH::containsMatchIn), "Bước 3: chân khung là đường dẫn file") },
        )
        assertTrue(accessLog.closeEvidence(), "Bước 4: X đóng khung video")
        assertTrue(accessLog.openEvidence(dry), "Bước 4: khung xem ảnh mở")
        assertTrue(accessLog.waitForEvidenceContent(), "Bước 4: ảnh tải được")
        val photo = accessLog.evidence()
        assertAll(
            { assertTrue(photo.hasImage && !photo.hasVideo, "Bước 4: khung xem ảnh có ảnh") },
            { assertColor("#0F172B", photo.imageBorder, "Bước 4: viền khung ảnh") },
        )
        val downloads = accessLog.pressEvidenceDownload(DOWNLOAD_LIMIT)
        val path = photo.lines.firstNotNullOfOrNull { FILE_PATH.find(it)?.value }
        assertNotNull(path, "Bước 5: khung ảnh ghi đường dẫn file")
        assertAll(
            { assertEquals(listOf(path.substringAfterLast('/')), downloads.map(DownloadedFile::name), "Bước 5: tải đúng file của lượt") },
            { assertTrue(downloads.singleOrNull()?.bytes?.let(::isImage) == true, "Bước 5: nội dung là ảnh") },
            { assertTrue(accessLog.closeEvidence(), "Bước 5: hộp đóng") },
        )
    }

    /** Môi trường chỉ có dữ liệu hoặc chỉ rỗng nên mỗi lượt chạy kiểm một nửa, nửa còn lại ghi Blocked. */
    @Test
    @Tag("TCVEH_029") @Tag("HappyCase")
    @DisplayName("TCVEH_029 Export nhật ký đủ cột, đủ dòng, giữ tiếng Việt; nhật ký rỗng chỉ có dòng tiêu đề")
    fun TCVEH_029() {
        openModule()
        vehicle.openTab(Tab.LOG)
        assertTrue(accessLog.waitForTable(OPEN_LIMIT), "Bước 1: tab Access Log hiện bảng")
        if (EnvConfig.boolean("SF_TCVEH_EMPTY_ENV", false)) {
            assertEquals(0, accessLog.badgeCount(), "Bước 3: môi trường không có lượt nào")
            val rows = exportedRows(3)
            assertEquals(1, rows.size, "Bước 3: file chỉ có dòng tiêu đề")
            assertExportHeader(rows.first(), 3)
            block("Bước 2 cần chạy thêm ở môi trường có nhật ký")
        } else {
            assertTrue(accessLog.waitForRows(OPEN_LIMIT), "Bước 1: bảng hiện các lượt")
            val vendors = accessLog.rows().map { it.text(VehicleLogPage.VENDOR) }.filter { text -> text.any { it.code > 0x7F && it != '—' } }.distinct()
            if (vendors.isEmpty()) blocked(1, "cần lượt có vendor tiếng Việt ở trang đầu nhật ký")
            var badge = accessLog.badgeCount()
            val rows = exportedRows(2)
            // Lượt mới có thể đến trong lúc xuất file: số dòng phải bằng badge trước hoặc sau khi bấm.
            if (rows.size - 1 != badge) badge = accessLog.badgeCount()
            val header = rows.first()
            val time = header.indexOfFirst { columnName(it) == VehicleLogPage.TIME }
            val vendor = header.indexOfFirst { columnName(it) == VehicleLogPage.VENDOR }
            assertExportHeader(header, 2)
            assertAll(
                { assertEquals(badge, rows.size - 1, "Bước 2: số dòng dữ liệu bằng badge") },
                { assertTrue(rows.all { it.size == header.size }, "Bước 2: mọi dòng đủ số cột") },
                { assertTrue(rows.drop(1).all { it[time].matches(FILE_TIME) }, "Bước 2: ngày giờ dd/mm/yyyy hh:mm:ss") },
                { assertTrue(rows.drop(1).map { it[vendor] }.containsAll(vendors), "Bước 2: vendor giữ dấu tiếng Việt") },
            )
            block("Bước 3 cần chạy thêm ở môi trường nhật ký rỗng với SF_TCVEH_EMPTY_ENV=true")
        }
        finishWithBlockers()
    }

    private fun exportedRows(step: Int): List<List<String>> {
        val file = accessLog.pressExport(DOWNLOAD_LIMIT).singleOrNull()
        assertNotNull(file, "Bước $step: Export tải đúng một file")
        if (!file.name.endsWith(".csv", ignoreCase = true)) blocked(step, "file xuất không phải CSV, cần dev chốt định dạng")
        return SampleFiles.parseCsv(file.text()).also { assertTrue(it.isNotEmpty(), "Bước $step: file có dòng tiêu đề") }
    }

    private fun assertExportHeader(header: List<String>, step: Int) {
        val names = header.map(::columnName)
        assertEquals(VehicleLogPage.COLUMNS - VehicleLogPage.ACTION, names.filter { it in VehicleLogPage.COLUMNS && it != VehicleLogPage.ACTION },
            "Bước $step: file đủ cột từ TIME đến EVIDENCE")
        extraColumns(step)?.let { extra -> assertTrue(names.containsAll(extra.map(::columnName)), "Bước $step: file có kết quả xịt rửa, cách ly, người quyết định") }
    }

    private fun columnName(text: String): String = text.trim().replace('_', ' ').uppercase()

    private fun extraColumns(step: Int): List<String>? =
        devTexts("SF_TCVEH_EN_LOG_EXTRA", step, "tên cột kết quả xịt rửa, kết quả cách ly, người quyết định")

    @Test
    @Tag("TCVEH_030") @Tag("SecurityPermissionCase")
    @DisplayName("TCVEH_030 Operator xem được nhật ký và bằng chứng, không tải và không xuất được")
    fun TCVEH_030() {
        requireDefaultOperator()
        openModule(Role.OPERATOR)
        openLog()
        val row = accessLog.rows().firstOrNull { it.text(VehicleLogPage.EVIDENCE) in listOf("Video", "Photo") } ?: blocked(1, "cần lượt có bằng chứng ở trang đầu nhật ký")
        assertTrue(accessLog.openEvidence(row), "Bước 2: hộp bằng chứng mở")
        assertTrue(accessLog.waitForEvidenceContent(), "Bước 2: xem được ảnh hoặc video")
        val icon = accessLog.evidenceDownload()
        assertNotNull(icon, "Bước 3: icon tải hiện")
        assertAll(
            { assertTrue(icon.dimmed && !icon.enabled, "Bước 3: icon tải mờ, không bấm được") },
            { assertNoDownload(3) { accessLog.pressEvidenceDownload(NO_DOWNLOAD_WINDOW) } },
        )
        assertTrue(accessLog.closeEvidence(), "Bước 3: X đóng hộp")
        val export = accessLog.export()
        assertNotNull(export, "Bước 4: nút Export hiện")
        assertAll(
            { assertTrue(export.dimmed && !export.enabled, "Bước 4: Export mờ, không bấm được") },
            { assertNoDownload(4) { accessLog.pressExport(NO_DOWNLOAD_WINDOW) } },
        )
        val list = assertOk(api(Role.OPERATOR) { log(5) }, 5, "API nhật ký bằng token Operator")
        assertTrue(VehicleLogSpec.entries(list).isNotEmpty(), "Bước 5: API trả danh sách lượt")
        devCall("SF_TCVEH_API_EVIDENCE", 6)?.let { assertForbidden(it, 6, "API tải bằng chứng") }
        devCall("SF_TCVEH_API_LOG_EXPORT", 7)?.let { assertForbidden(it, 7, "API xuất nhật ký") }
        finishWithBlockers()
    }

    private fun assertNoDownload(step: Int, press: () -> List<DownloadedFile>) {
        clearNetwork()
        val downloads = press()
        val requests = startedRequests().filter { DOWNLOAD_REQUEST.containsMatchIn(it.path) }.map { it.path }
        assertAll(
            { assertEquals(0, downloads.size, "Bước $step: không có tệp tải về") },
            { assertEquals(emptyList<String>(), requests, "Bước $step: không gửi request tải") },
        )
        assertEquals(VehicleAccessPage.PATH, vehicle.currentPath(), "Bước $step: trang giữ nguyên")
    }

    private fun isImage(bytes: ByteArray): Boolean = bytes.size > 4 &&
        ((bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte()) || (bytes[0] == 0x89.toByte() && bytes[1] == 'P'.code.toByte()))

    private companion object {
        const val DETECTED = "Detected"
        const val NOT_APPLICABLE = "N/A"
        const val NO_SPRAY = "–"
        val REMOVED_COLUMNS = setOf("CAMERA", "CONFIDENCE", "FARM")
        val REMOVED_PLATE_LABELS = Regex("simulated|unverified|giả lập|chưa xác minh", RegexOption.IGNORE_CASE)
        val SCHEDULES = listOf("Scheduled", "Not Scheduled")
        val COMPLIANCES = listOf("Passed", "Failed", "Not Performed")
        val DECISIONS = listOf("Approved", "Denied", "Need Review", "AI Error", DASH)
        val SPRAY_TIME = Regex("""(\d+m )?\d{1,2}s""")
        val FILE_TIME = Regex("""\d{2}/\d{2}/\d{4} \d{2}:\d{2}:\d{2}""")
        val EVIDENCE_SUBTITLE = Regex(""".+ · .*\d{2}:\d{2}""")
        val FILE_PATH = Regex("""\S*/\S+\.(jpe?g|png|mp4|webm)""", RegexOption.IGNORE_CASE)
        val DOWNLOAD_REQUEST = Regex("export|download|evidence", RegexOption.IGNORE_CASE)
        val LOG_TIME: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm:ss")
    }
}
