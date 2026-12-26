package com.nextrobotics.swinefarm.tests.vehicle

import com.nextrobotics.swinefarm.api.spec.VehicleLogSpec
import com.nextrobotics.swinefarm.api.spec.VehicleWhitelistSpec
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.pages.vehicle.VehicleLogPage
import com.nextrobotics.swinefarm.pages.common.AccessLogPage.Row
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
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
    @DisplayName("TCVEH_025 Bố cục Access Log EN: đầu khối, 13 cột và cột cách ly, icon mắt, không có Export; badge khớp API")
    fun TCVEH_025() {
        openModule()
        val before = boxes(1)
        val tabs = vehicle.tabs().map { it.text }
        openLog()
        assertPageSettled(vehicle, 2)
        val headers = accessLog.headers()
        val badge = accessLog.badgeText()
        assertNotNull(badge, "Bước 2: có badge số lượt")
        assertAll(
            { assertEquals(before.keys, vehicle.boxValues().filterValues { it != null }.keys, "Bước 1: 5 box giữ nguyên") },
            { assertEquals(tabs, vehicle.tabs().map { it.text }, "Bước 1: 3 tab giữ nguyên") },
            { assertTrue(accessLog.hasTitle(), "Bước 2: tiêu đề Vehicle Access Log") },
            { assertColor(BLUE, accessLog.titleIconColor(), "Bước 2: icon khiên") },
            { assertTrue(badge.matches(Regex("""\d[\d,]* entries""")), "Bước 2: badge ghi số lượt, đang là \"$badge\"") },
            { assertColor("#DBEAFE", accessLog.badgePaint().background, "Bước 2: nền badge") },
            { assertColor("#1447E6", accessLog.badgePaint().color, "Bước 2: chữ badge") },
            { assertNull(accessLog.export(), "Bước 2: không có nút Export") },
            { assertEquals(VehicleLogPage.COLUMNS, headers.filter { it in VehicleLogPage.COLUMNS }, "Bước 3: 13 cột đúng thứ tự") },
            { accessLog.headerStyles().forEachIndexed { index, style ->
                assertColor("#F9FAFB", style.background, "Bước 3: nền tiêu đề ${headers[index]}")
                assertColor(GRAY_TEXT, style.color, "Bước 3: chữ tiêu đề ${headers[index]}")
            } },
            { assertEquals(accessLog.rows().size, accessLog.rowsWithEye(), "Bước 3: mỗi dòng có icon mắt ở cột ACTION") },
            { assertTrue(headers.none { it.uppercase() in REMOVED_COLUMNS }, "Bước 3: không có cột Camera, Confidence, Farm") },
            { extraColumns(3)?.let { extra -> assertTrue(headers.containsAll(extra), "Bước 3: cột kết quả xịt rửa, kết quả và thời gian cách ly") } },
        )
        assertTrue(vehicle.waitUntil { logTotal(4) == accessLog.badgeCount() }, "Bước 4: tổng lượt trên API bằng số ở badge")
        finishWithBlockers()
    }

    @Test
    @Tag("TCVEH_026") @Tag("HappyCase")
    @DisplayName("TCVEH_026 Dữ liệu từng cột nhật ký: ngày giờ, biển OCR hoặc Unknown, đăng ký, nhãn và màu")
    fun TCVEH_026() {
        val registered = VehicleWhitelistSpec.vehicles(whitelist(1))
        openModule()
        openLog()
        val rows = accessLog.rows()
        val times = rows.map { it.lines(VehicleLogPage.TIME) }
        assertTrue(times.all { it.size == 2 && it[0].matches(DATE_TEXT) && it[1].matches(CLOCK_TEXT) }, "Bước 2: TIME có ngày dòng trên, giờ hh:mm:ss dòng dưới")
        val moments = times.map { LocalDateTime.parse(it.joinToString(" "), LOG_TIME) }
        assertEquals(moments.sortedDescending(), moments, "Bước 2: lượt mới nhất ở trên")

        val (unread, read) = rows.partition { it.first(VehicleLogPage.PLATE) == UNREAD_PLATE }
        if (unread.isEmpty()) block("Bước 3 cần lượt không đọc được biển ở trang đầu nhật ký")
        if (read.isEmpty()) blocked(3, "cần lượt có biển đọc từ camera ở trang đầu nhật ký")
        assertAll(
            { read.forEach { row ->
                val style = accessLog.plateStyle(row)
                assertNotNull(style, "Bước 3: dòng ${row.index + 1} có biển số")
                assertColor("#F3F4F6", style.background, "Bước 3: nền biển số dòng ${row.index + 1}")
                assertTrue(style.fontWeight >= 600 && "mono" in style.fontFamily.lowercase(), "Bước 3: biển số chữ đậm, đơn cách")
            } },
            { read.forEach { assertEquals(listOf("OCR"), it.lines(VehicleLogPage.PLATE).drop(1), "Bước 3: huy hiệu nguồn dòng ${it.index + 1}") } },
            { assertTrue(rows.none { REMOVED_PLATE_LABELS.containsMatchIn(it.text(VehicleLogPage.PLATE)) }, "Bước 3: không có nhãn biển giả lập, chưa xác minh") },
        )

        val known = read.mapNotNull { row -> registered.firstOrNull { VehicleWhitelistSpec.samePlate(it.plate, row.first(VehicleLogPage.PLATE)) }?.let { row to it } }
        val unknown = read - known.map { it.first }.toSet()
        if (unknown.isEmpty()) block("Bước 4 cần lượt chưa đăng ký ở trang đầu nhật ký")
        // Xe đăng ký sau khi qua cổng vẫn giữ lượt cũ là chưa đăng ký.
        val checked = known.filterNot { (row, _) -> row.first(VehicleLogPage.VENDOR) == DASH && row.first(VehicleLogPage.COMPLIANCE) == "Not Performed" }
        if (checked.isEmpty()) block("Bước 4 cần lượt của xe đã đăng ký ở trang đầu nhật ký")
        assertAll(
            { checked.forEach { (row, registration) ->
                assertTrue(row.text(VehicleLogPage.VENDOR) == (registration.vendor ?: DASH), "Bước 4: VENDOR dòng ${row.index + 1} đúng hồ sơ xe")
                assertTrue(row.text(VehicleLogPage.DRIVER) == (registration.driver ?: DASH), "Bước 4: DRIVER dòng ${row.index + 1} đúng hồ sơ xe")
                assertTrue(row.text(VehicleLogPage.VEHICLE).equals(registration.vehicleType?.replace('_', ' '), ignoreCase = true), "Bước 4: VEHICLE dòng ${row.index + 1}")
                assertTrue(accessLog.iconColor(row, VehicleLogPage.VEHICLE) != null, "Bước 4: icon xe dòng ${row.index + 1}")
                assertTrue(row.text(VehicleLogPage.GATE).equals(registration.gate?.replace('_', ' '), ignoreCase = true), "Bước 4: GATE dòng ${row.index + 1}")
            } },
            { unknown.forEach { row ->
                assertTrue(listOf(VehicleLogPage.VENDOR, VehicleLogPage.DRIVER).all { row.text(it) == DASH }, "Bước 4: VENDOR, DRIVER dòng ${row.index + 1} của xe chưa đăng ký là $DASH")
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
            {
                val reason = decision.drop(1).firstOrNull()
                assertNotNull(reason, "Bước 5: DECISION $line có lý do")
                assertColor(GRAY_TEXT, accessLog.textColor(row, VehicleLogPage.DECISION, reason), "Bước 5: chữ lý do $line")
            },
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
    @DisplayName("TCVEH_027 EVIDENCE ghi Video hoặc Photo, icon mắt ở cột ACTION mở khung xem, khung chỉ có nút X")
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
        assertViewOnly(5)
    }

    /** Khung bằng chứng chỉ có nút X, bấm thì đóng. */
    private fun assertViewOnly(step: Int) {
        assertAll(
            { assertNull(accessLog.evidenceDownload(), "Bước $step: không có icon tải") },
            { assertEquals(1, accessLog.evidenceButtons(), "Bước $step: chỉ có nút X") },
        )
        assertTrue(accessLog.closeEvidence(), "Bước $step: X đóng hộp")
    }

    @Test
    @Tag("TCVEH_030") @Tag("SecurityPermissionCase")
    @DisplayName("TCVEH_030 Operator xem được nhật ký và bằng chứng, API trả 200; không có nút xuất, tải")
    fun TCVEH_030() {
        requireDefaultOperator()
        openModule(Role.OPERATOR)
        openLog()
        assertPageSettled(vehicle, 1)
        val row = accessLog.rows().firstOrNull { it.text(VehicleLogPage.EVIDENCE) in listOf("Video", "Photo") } ?: blocked(1, "cần lượt có bằng chứng ở trang đầu nhật ký")
        assertTrue(accessLog.openEvidence(row), "Bước 2: hộp bằng chứng mở")
        assertTrue(accessLog.waitForEvidenceContent(), "Bước 2: xem được ảnh hoặc video")
        assertViewOnly(3)
        assertNull(accessLog.export(), "Bước 4: không có nút Export")
        val list = assertOk(api(Role.OPERATOR) { log(5) }, 5, "API nhật ký bằng token Operator")
        assertTrue(VehicleLogSpec.entries(list).isNotEmpty(), "Bước 5: API trả danh sách lượt")
    }

    private companion object {
        const val DETECTED = "Detected"
        const val NOT_APPLICABLE = "N/A"
        val REMOVED_COLUMNS = setOf("CAMERA", "CONFIDENCE", "FARM")
        val REMOVED_PLATE_LABELS = Regex("simulated|unverified|giả lập|chưa xác minh", RegexOption.IGNORE_CASE)
        val SCHEDULES = listOf("Scheduled", "Not Scheduled")
        val COMPLIANCES = listOf("Passed", "Failed", "Not Performed")
        val DECISIONS = listOf("Approved", "Denied", UNREAD_PLATE)
        val SPRAY_TIME = Regex("""(\d+m )?\d{1,2}s""")
        val EVIDENCE_SUBTITLE = Regex(""".+ · .*\d{2}:\d{2}""")
        val FILE_PATH = Regex("""\S*/\S+\.(jpe?g|png|mp4|webm)""", RegexOption.IGNORE_CASE)
        val LOG_TIME: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm:ss")
    }
}
