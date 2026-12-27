package com.nextrobotics.swinefarm.tests.fmon

import com.nextrobotics.swinefarm.api.client.ConfiguredApiClient
import com.nextrobotics.swinefarm.api.spec.FaceSpec
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.core.utils.TimeText
import com.nextrobotics.swinefarm.pages.common.AccessLogPage.Row
import com.nextrobotics.swinefarm.pages.fmon.MonitoringLogPage
import com.nextrobotics.swinefarm.pages.fmon.MonitoringLogPage.Companion.CAMERA
import com.nextrobotics.swinefarm.pages.fmon.MonitoringLogPage.Companion.COLUMNS
import com.nextrobotics.swinefarm.pages.fmon.MonitoringLogPage.Companion.EVIDENCE
import com.nextrobotics.swinefarm.pages.fmon.MonitoringLogPage.Companion.GATE
import com.nextrobotics.swinefarm.pages.fmon.MonitoringLogPage.Companion.PERSON
import com.nextrobotics.swinefarm.pages.fmon.MonitoringLogPage.Companion.REASON
import com.nextrobotics.swinefarm.pages.fmon.MonitoringLogPage.Companion.RESULT
import com.nextrobotics.swinefarm.pages.fmon.MonitoringLogPage.Companion.TIME
import com.nextrobotics.swinefarm.pages.fmon.MonitoringLogPage.Companion.TYPE
import com.nextrobotics.swinefarm.pages.fmon.MonitoringLogPage.Companion.moment
import com.nextrobotics.swinefarm.pages.fmon.MonitoringLogPage.Eye
import com.nextrobotics.swinefarm.pages.fmon.MonitoringLogPage.Labels
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assertions.fail
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import org.junit.jupiter.api.function.Executable
import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

class AccessLogTest : LogSupport() {
    private val unclearColors by lazy { devTexts("SF_TCFMON_UNCLEAR_LOG_COLORS", 5, "màu nền, chữ, viền của Loại không xác định ở Access Log") }
    private val zones by lazy { cameras(3).associate { it.identity to it.zone } }

    @Test
    @Tag("TCFMON_016") @Tag("HappyCase")
    @DisplayName("TCFMON_016 Bố cục Access Log: icon, tiêu đề, badge số dòng, Receiving, 8 cột đúng thứ tự; không có Export, Confidence, ACTIONS, Farm")
    fun TCFMON_016() {
        open()
        openLog(rows = false)
        assertLogLoaded(1)
        independently(
            {
                assertTrue(table.bold(), "Bước 2: tiêu đề đậm")
                assertColor("#2B7FFF", table.icon(), "Bước 2: icon")
                assertPaint(listOf("#F3F4F6", "#4A5565"), table.badgePaint(), "Bước 2: badge")
                assertColor("#00C950", table.dot(), "Bước 2: chấm")
                assertColor("#008236", table.receiving(), "Bước 2: Receiving")
            },
            { assertFalse(table.hasDownload(), "Bước 3: không có nút Export") },
            {
                assertColumns(4)
                table.headerStyles().forEach {
                    assertColor(GRAY_TEXT, it.color, "Bước 4: chữ")
                    assertColor("#F9FAFB", it.background, "Bước 4: nền")
                }
            },
            { whileSteady(5) { boxes, _ -> assertBadge(boxes, 5) } },
            ::finishWithBlockers,
        )
    }

    /** 8 cột đúng thứ tự; chữ của cột kết quả và cột bằng chứng còn chờ dev. */
    private fun assertColumns(step: Int) {
        val headers = table.headers()
        assertEquals(emptyList<String>(), headers.filter(REMOVED_COLUMNS::containsMatchIn), "Bước $step: cột không còn dùng")
        assertEquals(COLUMNS.size, headers.size, "Bước $step: số cột")
        val pending = listOf(RESULT, EVIDENCE)
        val named = COLUMNS.zip(headers).groupBy({ it.first in pending }, { it.second })
        assertEquals(COLUMNS - pending.toSet(), named[false], "Bước $step: tên 6 cột đúng thứ tự")
        assertPendingText("SF_TCFMON_COLUMNS", pending, named[true].orEmpty(), step, "tên cột kết quả, cột bằng chứng")
    }

    @Test
    @Tag("TCFMON_017") @Tag("HappyCase")
    @DisplayName("TCFMON_017 Dữ liệu từng cột: ngày giờ mới nhất ở trên, người từ hồ sơ FaceID, 3 Loại và 3 Kết quả đúng màu, đúng cặp, khớp API")
    fun TCFMON_017() {
        open()
        openLog()
        independently(
            { whileRowsSteady(2) { assertTimes(table.passes(), 2) } },
            { table.labels().forEach { assertTypeAndResult(it, 5) } },
            { whileRowsSteady(3) { assertRegistered(registeredRow(3), 3) } },
            { whileRowsSteady(4) { assertStranger(4) } },
            { whileRowsSteady(4) { assertUnclear(4) } },
            { whileSteady(6) { _, _ -> assertFirstRows(3, 6) } },
            ::finishWithBlockers,
        )
    }

    private fun assertTimes(rows: List<Row>, step: Int) {
        assertNewestFirst(rows, step)
        assertMono(rows.first(), TIME, "#101828", step)
    }

    private fun assertMono(row: Row, column: String, color: String, step: Int) {
        val styles = table.styles(row, column)
        assertTrue(styles.isNotEmpty(), "Bước $step: có chữ ở cột $column")
        styles.forEach {
            assertTrue(it?.monospace == true, "Bước $step: $column là chữ đơn cách")
            assertColor(color, it?.color, "Bước $step: chữ $column")
        }
    }

    /** Dòng Approved của người A. Bảng đã đọc hết mà không có, trong khi API có, là web ghi sai người hoặc kết quả. */
    private fun registeredRow(step: Int): Row {
        fun isApproved(name: String, result: String) = name == person && result == Kind.REGISTERED.result
        val reading = walk().find { isApproved(it.text(PERSON), it.text(RESULT)) }
        reading.match?.let { return it }
        if (reading.complete && newest(step).any { isApproved(it.person, it.result) }) fail<Unit>("Bước $step: API có lượt Approved của người A nhưng bảng không có")
        blocked(step, "đã đọc ${reading.read} dòng, cần lượt Approved của người A")
    }

    private fun assertRegistered(row: Row, step: Int) {
        assertTypeAndResult(row, step)
        assertEquals("Recognised by FaceID", row.text(REASON), "Bước $step: lý do")
        assertTrue(row.text(CAMERA) in zones, "Bước $step: CAMERA là mã của một camera Face Monitoring")
        assertEquals(zones[row.text(CAMERA)], row.text(GATE), "Bước $step: cổng là khu vực của camera")
        assertMono(row, CAMERA, "#4A5565", step)
    }

    private fun assertStranger(step: Int) {
        val reason = EnvConfig.optional(STRANGER_REASON)
        val row = findRow(step, "lượt người lạ") { it.text(TYPE) == label(Kind.STRANGER) && (reason == null || it.text(REASON) == reason) }
        assertTypeAndResult(row, step)
        // Hồ sơ hết hạn, bị khóa cũng ra Denied nên chỉ kết luận về tên khi biết chữ lý do của người chưa đăng ký.
        if (reason == null) block("Bước $step cần dev xác nhận $STRANGER_REASON để biết lượt Denied nào của người chưa đăng ký")
        else assertNobody(row.text(PERSON), step, "dòng người lạ")
    }

    private fun assertUnclear(step: Int) {
        val row = findRow(step, "lượt không thấy rõ mặt") { it.text(TYPE) == label(Kind.UNCLEAR) || it.text(RESULT) == Kind.UNCLEAR.result }
        assertTypeAndResult(row, step)
        assertNobody(row.text(PERSON), step, "dòng không xác định")
        devTexts(UNCLEAR_REASONS, step, "các lý do không thấy rõ mặt")?.let {
            assertTrue(row.text(REASON) in it, "Bước $step: lý do nêu không thấy rõ mặt")
        }
    }

    /** Kết quả là một trong 3 giá trị, Loại đi đúng cặp, cả hai đúng màu. */
    private fun assertTypeAndResult(labels: Labels, step: Int) {
        val kind = Kind.entries.firstOrNull { it.result == labels.result.text }
        assertNotNull(kind, "Bước $step: Kết quả chỉ có 3 giá trị")
        assertEquals(label(kind), labels.type.text, "Bước $step: Loại của lượt ${kind.result}")
        assertPaint(RESULT_COLORS.getValue(kind), labels.result.paint, "Bước $step: nhãn ${kind.result}")
        (TYPE_COLORS[kind] ?: unclearColors)?.let { assertPaint(it, labels.type.paint, "Bước $step: Loại của lượt ${kind.result}") }
    }

    /** Dòng tìm thấy có đúng Loại, Kết quả đã đọc, đúng cặp, đúng màu. */
    private fun assertTypeAndResult(row: Row, step: Int) {
        val labels = table.labels().getOrNull(row.index)
        assertEquals(listOf(row.text(TYPE), row.text(RESULT)), listOf(labels?.type?.text, labels?.result?.text), "Bước $step: dòng còn ở chỗ cũ")
        labels?.let { assertTypeAndResult(it, step) }
    }

    private fun assertFirstRows(count: Int, step: Int) {
        val rows = walk().pages().first().take(count)
        val entries = newest(step).take(count)
        if (entries.size < count) blocked(step, "cần $count lượt")
        assertEquals(count, rows.size, "Bước $step: số dòng trên bảng")
        assertAll(rows.zip(entries).mapIndexed { index, (row, entry) -> Executable {
            val line = "Bước $step: dòng ${index + 1}"
            assertEquals(momentOf(entry.at), moment(row), "$line, thời điểm")
            assertTrue(row.key() == entry.key(step), "$line, người và Loại (không in dữ liệu)")
            assertEquals(listOf(entry.camera, entry.result), listOf(row.text(CAMERA), row.text(RESULT)), "$line, camera và kết quả")
        } })
    }

    @Test
    @Tag("TCFMON_020") @Tag("HappyCase")
    @DisplayName("TCFMON_020 Icon mắt mở hộp ảnh bằng chứng đúng tiêu đề, dòng phụ, ảnh, đường dẫn; không có nút tải, X đóng hộp; lượt không ảnh icon mờ")
    fun TCFMON_020() {
        open()
        openLog()
        independently({ whileRowsSteady(2) { assertUnclearEvidence() } }, { whileRowsSteady(5) { assertNoEvidence(5) } }, ::finishWithBlockers)
    }

    private fun assertUnclearEvidence() {
        val row = findByEye(2, "lượt Unknown có ảnh") { row, eye -> row.text(RESULT) == Kind.UNCLEAR.result && eye == Eye.OPEN }
        assertColor(GRAY_TEXT, table.iconColor(row, EVIDENCE), "Bước 2: icon mắt")
        val before = table.passes()
        val total = table.badge()
        assertTrue(table.openEvidence(row), "Bước 2: hộp ảnh bằng chứng mở")
        assertTrue(table.waitForEvidenceContent(), "Bước 3: ảnh tải được")
        val shown = table.evidence()
        val box = table.evidenceBox()
        assertAll(
            { assertTrue(box.titleBold, "Bước 3: tiêu đề đậm") },
            { assertPendingText("SF_TCFMON_EVIDENCE_TITLE", listOf("$UNKNOWN · ${Kind.UNCLEAR.result}"), listOf(shown.title), 3, "tiêu đề hộp của lượt Unknown") },
            { assertTrue("${row.text(CAMERA)} · ${MonitoringLogPage.clock(row)}" in shown.lines, "Bước 3: dòng phụ ghi mã camera, giờ của lượt") },
            { assertOnlyClose(box, 3) },
            { assertColor(PALE_TEXT, box.closeColor, "Bước 3: icon X") },
            { assertTrue(shown.hasImage, "Bước 3: hộp hiện ảnh") },
            { assertColor("#0F172B", shown.imageBorder, "Bước 3: viền khung ảnh") },
            { assertPath(box.path, row, 3) },
            { assertColor(PALE_TEXT, box.pathStyle?.color, "Bước 3: chữ đường dẫn") },
            { assertTrue(box.pathStyle?.monospace == true, "Bước 3: đường dẫn chữ đơn cách") },
        )
        assertTrue(table.closeEvidence(), "Bước 4: X đóng hộp")
        assertTableKept(before, total, 4)
    }

    private fun assertOnlyClose(box: MonitoringLogPage.EvidenceBox, step: Int) {
        assertNull(table.evidenceDownload(), "Bước $step: không có icon tải")
        assertEquals(1, box.buttons, "Bước $step: hộp chỉ có nút X")
    }

    /** Tên file theo mẫu của TC, đúng camera và thời điểm của lượt; ảnh có thể chụp trước lúc ghi lượt vài giây. */
    private fun assertPath(path: String, row: Row, step: Int) {
        val (day, time) = Regex("""faceid/captures_sightings_(\d{8})_(\d{6})_${Regex.escape(row.text(CAMERA))}_t\d+_unknown\.jpg""")
            .matchEntire(path)?.destructured ?: fail("Bước $step: đường dẫn file theo mẫu của lượt không gắn hồ sơ")
        val taken = LocalDateTime.parse(day + time, FILE_TIME)
        val away = Duration.between(taken, moment(row) ?: fail("Bước $step: dòng có ngày và giờ")).abs()
        assertTrue(away <= FILE_TIME_GAP, "Bước $step: thời điểm trong tên file cách lượt ${away.toSeconds()} giây")
    }

    /** Lượt quá hạn lưu ảnh có thể hiện chữ thay cho icon (TCFMON_022) nên chỉ xét lượt còn hạn. */
    private fun assertNoEvidence(step: Int) {
        val oldest = today.minusDays(PHOTO_DAYS)
        val row = findByEye(step, "lượt không có ảnh") { row, eye -> eye != Eye.OPEN && moment(row)?.toLocalDate()?.isAfter(oldest) == true }
        assertEquals(Eye.DIM, table.eyes().getOrNull(row.index), "Bước $step: lượt không có ảnh vẫn có icon mắt, icon mờ")
        table.pressEye(row)
        assertFalse(table.waitUntil(NO_OPEN_WINDOW) { table.viewerVisible() }, "Bước $step: bấm icon mờ không mở hộp")
    }

    @Test
    @Tag("TCFMON_022") @Tag("EdgeCase")
    @DisplayName("TCFMON_022 Ảnh bằng chứng giữ 180 ngày rồi bị loại bỏ; dòng nhật ký quá 180 ngày vẫn tra cứu được trên bảng và API")
    fun TCFMON_022() {
        val runDay = today
        if (requireConfig("SF_TCFMON_RETENTION_CONFIRMED") != "$runDay|$code") {
            blocked(1, "cần dev xác nhận trong ngày chạy đã dựng L179, L181, P179, P181 của camera và đã chạy tác vụ dọn")
        }
        val kept = retained("SF_TCFMON_L179_TIME", 179)
        val expired = retained("SF_TCFMON_L181_TIME", 181)
        open()
        openLog()
        independently(
            {
                whileRowsSteady(2) {
                    val row = rowAt(kept, 2)
                    assertTrue(table.hasPhoto(row), "Bước 2: icon mắt của lượt L179 bấm được")
                    assertTrue(table.openEvidence(row) && table.waitForEvidenceContent(), "Bước 2: xem được ảnh P179")
                    assertTrue(table.closeEvidence(), "Bước 2: đóng hộp ảnh")
                }
            },
            {
                whileRowsSteady(3) {
                    val row = rowAt(expired, 3)
                    assertTrue(row.text(TYPE) in types, "Bước 3: lượt L181 còn Loại")
                    assertTrue(Kind.entries.any { it.result == row.text(RESULT) }, "Bước 3: lượt L181 còn kết quả")
                    assertFalse(table.hasPhoto(row), "Bước 3: lượt L181 không còn icon mắt bấm được")
                    assertDevText("SF_TCFMON_PHOTO_GONE", listOf(row.text(EVIDENCE)), 3, "chữ cột bằng chứng khi không còn ảnh")
                }
            },
            { assertStored(kept, 4, "L179") },
            { assertStored(expired, 5, "L181") },
            { assertTrue(IMAGE_MARK.containsMatchIn(assertOk(photo("SF_TCFMON_PHOTO_P179", 6), 6, "API đọc ảnh P179").body), "Bước 6: nội dung P179 là ảnh") },
            {
                val gone = photo("SF_TCFMON_PHOTO_P181", 7)
                assertEquals(404, gone.status, "Bước 7: API đọc ảnh P181")
                assertFalse(IMAGE_MARK.containsMatchIn(gone.body), "Bước 7: không trả ảnh P181")
                devTexts("SF_TCFMON_PHOTO_GONE_CODE", 7, "mã báo không còn file")?.let { (mark) -> assertTrue(mark in gone.body, "Bước 7: response có mã $mark") }
            },
            ::finishWithBlockers,
        )
    }

    /** Thời điểm lượt do dev dựng, phải cách hôm nay đúng [days] ngày theo giờ Việt Nam. */
    private fun retained(key: String, days: Long): Instant {
        val time = TimeText.parseInstant(requireConfig(key)) ?: blocked(1, "$key cần là thời điểm có múi giờ")
        if (momentOf(time).toLocalDate() != today.minusDays(days)) blocked(1, "$key cần cách hôm nay $days ngày")
        return time
    }

    /** Dòng của lượt [time]; lượt gần hạn lưu trữ nằm cuối nhật ký nên đọc từ trang cuối. */
    private fun rowAt(time: Instant, step: Int): Row {
        val wanted = momentOf(time)
        val reading = walk().find(oldestFirst = true, passed = { moment(it)?.isAfter(wanted) == true }) { moment(it) == wanted && it.text(CAMERA) == code }
        return reading.match ?: if (reading.complete) fail("Bước $step: bảng có lượt dev đã dựng của $code") else blocked(step, "đã đọc ${reading.read} dòng từ trang cuối, chưa thấy lượt")
    }

    private fun assertStored(time: Instant, step: Int, name: String) {
        val day = momentOf(time).toLocalDate()
        val rows = entries(step, filters = dayFilter(day, step))
        assertTrue(rows.any { it.camera == code && momentOf(it.at) == momentOf(time) }, "Bước $step: API có lượt $name")
        if (rows.any { it.day != day }) block("Bước $step cần dev xác nhận SF_TCFMON_DATE_PARAM: API trả cả lượt ngày khác")
    }

    private fun photo(key: String, step: Int): ApiResult {
        val call = confirmedCall("SF_TCFMON_API_EVIDENCE", step, mapOf("path" to requireConfig(key)), "path")
        if (call.method != "GET") blocked(step, "SF_TCFMON_API_EVIDENCE phải là request GET")
        return ConfiguredApiClient(tokenOf()).use { it.send(call) }
    }

    @Test
    @Tag("TCFMON_023") @Tag("SecurityPermissionCase")
    @DisplayName("TCFMON_023 Operator xem được nhật ký và bằng chứng; bảng và hộp bằng chứng không có nút xuất, tải; API danh sách trả 200")
    fun TCFMON_023() {
        open(Role.OPERATOR)
        openLog()
        independently(
            {
                whileRowsSteady(2) {
                    val row = findByEye(2, "lượt có ảnh bằng chứng") { _, eye -> eye == Eye.OPEN }
                    assertTrue(table.openEvidence(row) && table.waitForEvidenceContent(), "Bước 2: xem được bằng chứng")
                    assertOnlyClose(table.evidenceBox(), 3)
                    assertTrue(table.closeEvidence(), "Bước 3: X đóng hộp")
                }
            },
            {
                assertLogLoaded(4)
                assertFalse(table.hasDownload(), "Bước 4: không có nút Export")
            },
            {
                val rows = FaceSpec.rows(assertOk(api { logPage() }, 5, "API nhật ký bằng token Operator"))
                assertTrue(rows?.isNotEmpty() == true, "Bước 5: API trả danh sách lượt")
            },
        )
    }

    private companion object {
        const val PALE_TEXT = "#99A1AF"
        const val STRANGER_REASON = "SF_TCFMON_STRANGER_REASON"
        const val UNCLEAR_REASONS = "SF_TCFMON_UNKNOWN_REASONS"
        const val NO_OPEN_WINDOW = 1_000L
        const val PHOTO_DAYS = 180L
        val REMOVED_COLUMNS = Regex("confidence|actions?|farm", RegexOption.IGNORE_CASE)
        val IMAGE_MARK = Regex("JFIF|Exif|PNG")
        val FILE_TIME: DateTimeFormatter = DateTimeFormatter.ofPattern("uuuuMMddHHmmss")
        val FILE_TIME_GAP: Duration = Duration.ofMinutes(1)
        val RESULT_COLORS = mapOf(
            Kind.REGISTERED to listOf("#DCFCE7", "#016630"),
            Kind.STRANGER to listOf("#FFE2E2", "#9F0712"),
            Kind.UNCLEAR to listOf("#FFEDD4", "#9F2D00"),
        )
        val TYPE_COLORS = mapOf(
            Kind.REGISTERED to listOf("#EFF6FF", "#1447E6", "#BEDBFF"),
            Kind.STRANGER to listOf("#F3F4F6", "#4A5565", "#E5E7EB"),
        )
    }
}
