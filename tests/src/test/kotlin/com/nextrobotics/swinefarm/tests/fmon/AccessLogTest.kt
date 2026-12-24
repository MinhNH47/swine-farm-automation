package com.nextrobotics.swinefarm.tests.fmon

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import com.nextrobotics.swinefarm.api.spec.MonitoringSpec
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.pages.fmon.MonitoringLogPage.Companion.COLUMNS
import com.nextrobotics.swinefarm.pages.fmon.MonitoringPage.Companion.CAMERA
import com.nextrobotics.swinefarm.tests.support.TableFile
import java.time.LocalDate
import com.nextrobotics.swinefarm.core.utils.TimeText

class AccessLogTest : MonitoringSupport() {
    private fun logView(rows: Boolean = true) {
        open()
        openLog(rows = rows)
        assertEquals(COLUMNS, table.headers(), "Bước 1: tám cột đúng thứ tự")
    }

    @Test
    @Tag("TCFMON_016") @Tag("HappyCase")
    @DisplayName("TCFMON_016 Bố cục, bộ lọc, tiêu đề cột và tổng nhật ký")
    fun TCFMON_016() {
        logView(false)
        assertTrue(table.bold(), "Bước 2: tiêu đề đậm")
        assertColor("#2B7FFF", table.icon(), "Bước 2: icon")
        assertColor("#00C950", table.dot(), "Bước 2: chấm")
        assertPaint(listOf("#F3F4F6", "#4A5565"), table.badgePaint(), "Bước 2: badge")
        assertColor("#008236", table.receiving(), "Bước 2: Receiving")
        assertTrue(table.exportHasDownloadIcon() && table.outlined() && table.exportOnRight(), "Bước 3: nút Export có viền và icon")
        assertColor("#101828", table.export()?.paint?.color, "Bước 3: chữ Export")
        assertTrue(table.filterCount() == 4 && table.day() == today.toString(), "Bước 4: bốn lọc, ngày mặc định")
        assertDevText("SF_TCFMON_FILTERS", table.filterTexts(), 4, "ngày, camera, khu vực, Loại")
        table.headerStyles().forEach {
            assertColor("#6A7282", it.color, "Bước 5: chữ")
            assertColor("#F9FAFB", it.background, "Bước 5: nền")
        }
        val counts = MonitoringSpec.counts(entries(6), today) ?: blocked(6, "chưa nhận diện kết quả")
        assertEquals(counts.first(), table.badge(), "Bước 6: tổng theo ngày")
        finishWithBlockers()
    }

    @Test
    @Tag("TCFMON_017") @Tag("HappyCase")
    @DisplayName("TCFMON_017 Phân biệt Loại và Kết quả, so ba lượt đầu")
    fun TCFMON_017() {
        logView()
        val rows = table.rows()
        val times = rows.map { it.text("TIME") }
        assertTrue(times.all { TIME.matches(it) } && times.zipWithNext().all { it.first >= it.second }, "Bước 2: giờ giảm dần")
        val approved = rows.firstOrNull { it.text("PERSON") == person && it.text("RESULT") == "Approved" }
            ?: blocked(3, "cần lượt A hợp lệ")
        val cameras = cameras(3)
        assertTrue(approved.text("REASON") == "Recognised by FaceID" &&
            cameras.singleOrNull { it.identity == approved.text("CAMERA") }?.zone == approved.text("GATE"), "Bước 3: lý do và cổng")
        val strangers = rows.filter { it.text("RESULT") == "Unknown" }
        if (strangers.isEmpty()) blocked(4, "cần Unknown")
        val extra = devTexts("SF_TCFMON_UNKNOWN_REASONS", 4, "khẩu trang và kính")
        val reasons = setOf("Face not recognised", "Below recognition threshold") + extra.orEmpty()
        assertTrue(strangers.all { it.text("PERSON") == UNKNOWN && (it.text("REASON") in reasons || extra == null) }, "Bước 4: người lạ và lý do")
        rows.forEach { row ->
            val result = row.text("RESULT")
            val unknown = result == "Unknown"
            val type = types[if (unknown) 1 else 0]
            assertTrue(type == row.text("TYPE"), "Bước 5: Denied vẫn là đã đăng ký")
            for ((column, color) in listOf("TIME" to "#101828", "CAMERA" to "#4A5565")) {
                val style = table.style(row, column)
                assertTrue(style?.monospace == true, "Bước 2: chữ đơn cách")
                assertColor(color, style?.color, "Bước 3: $column")
            }
            assertPaint(if (unknown) listOf("#F3F4F6", "#4A5565", "#E5E7EB") else listOf("#EFF6FF", "#1447E6", "#BEDBFF"),
                table.paint(row, "TYPE", type), "Bước 5: Loại")
            val colors = when (result) {
                "Approved" -> listOf("#DCFCE7", "#016630")
                "Unknown" -> listOf("#FFEDD4", "#9F2D00")
                "Denied" -> listOf("#FFE2E2", "#9F0712")
                else -> org.junit.jupiter.api.Assertions.fail<List<String>>("Bước 5: kết quả ngoài ba giá trị")
            }
            assertPaint(colors, table.paint(row, "RESULT", result), "Bước 5: Kết quả")
        }
        val apiRows = entries(6)
        if (apiRows.size < 3) blocked(6, "cần ba lượt")
        assertTrue(rows.size >= 3 && rows.take(3).zip(apiRows).all { (row, entry) ->
            row.key() == entry.key() && row.text("CAMERA") == entry.camera && row.text("RESULT") == entry.result
        }, "Bước 6: ba lượt đầu khớp API")
        block("Bước 3 cần đối chiếu tên với hồ sơ Active độc lập")
        finishWithBlockers()
    }

    private fun change(day: LocalDate, step: Int = 3) {
        clearNetwork()
        table.changeDate(displayDate(day))
        table.waitUntil(1500) { startedRequests().isNotEmpty() }
        waitForQuietNetwork(view)
        assertEquals(day.toString(), table.day(), "Bước $step: ngày đã chọn")
    }

    private fun dayEntries(day: LocalDate, step: Int, camera: Boolean = false): List<MonitoringSpec.Entry> {
        val key = requireConfig("SF_TCFMON_DATE_PARAM")
        if (key in setOf("service", "limit", "cameraId")) blocked(step, "tham số ngày không hợp lệ")
        val filters = mutableMapOf(key to day.toString())
        if (camera) {
            val name = requireConfig("SF_TCFMON_CAMERA_PARAM")
            if (name in setOf("service", "limit", key)) blocked(step, "tham số camera không hợp lệ")
            filters[name] = code
        }
        val rows = entries(step, filters = filters)
        assertTrue(rows.all { it.at.atZone(TimeText.VN_ZONE).toLocalDate() == day && (!camera || it.camera == code) },
            "Bước $step: API lọc đúng ngày và camera")
        return rows
    }

    private fun compareVisible(expected: List<MonitoringSpec.Entry>, step: Int) {
        assertTrue(table.waitUntil {
            val visible = table.rows()
            table.badge() == expected.size && visible.size <= expected.size && (visible.isNotEmpty() || expected.isEmpty()) &&
                visible.zip(expected).all { (row, entry) -> row.key() == entry.key() && row.text("CAMERA") == entry.camera }
        }, "Bước $step: badge theo toàn bộ lượt và từng dòng hiện đúng thứ tự")
    }

    @Test
    @Tag("TCFMON_018") @Tag("HappyCase")
    @DisplayName("TCFMON_018 Giữ camera và Loại người lạ khi đổi sang hôm qua")
    fun TCFMON_018() {
        logView()
        assertEquals(today.toString(), table.day(), "Bước 2: hôm nay")
        assertEquals(numbers(2).first(), table.badge(), "Bước 2: badge")
        val current = dayEntries(today, 2)
        if (current.map { it.camera }.distinct().size < 2) blocked(2, "cần hai camera")
        compareVisible(current, 2)
        val chosen = current.filter { it.camera == code }
        if (chosen.none { it.type == types.last() }) blocked(3, "thiếu lượt người lạ tại camera hôm nay")
        filterCamera(3)
        compareVisible(chosen, 3)
        val camera = table.selected(CAMERA)
        table.choose(TYPE, types.last())
        fun filtered() = table.rows().let { rows ->
            rows.isNotEmpty() && rows.all { it.text("TYPE") == types.last() && it.text("CAMERA") == code }
        }
        assertTrue(table.waitUntil { filtered() }, "Bước 4: chỉ người lạ tại camera")
        compareVisible(chosen.filter { it.type == types.last() }, 4)
        change(today.minusDays(1), 5)
        assertTrue(table.selected(CAMERA) == camera && table.selected(TYPE) == types.last(), "Bước 5: giữ hai lọc")
        val yesterday = dayEntries(today.minusDays(1), 6, camera = true).filter { it.type == types.last() }
        if (yesterday.isEmpty()) blocked(6, "cần lượt người lạ cùng camera hôm qua để xác minh bộ lọc")
        compareVisible(yesterday, 6)
    }

    @Test
    @Tag("TCFMON_020") @Tag("HappyCase")
    @DisplayName("TCFMON_020 Xem và tải ảnh Unknown, kiểm lượt không có ảnh")
    fun TCFMON_020() {
        logView()
        val rows = table.rows()
        val row = rows.firstOrNull { it.text("RESULT") == "Unknown" && table.hasEye(it) && !table.lockedEye(it) }
            ?: blocked(2, "cần Unknown có ảnh")
        assertColor("#6A7282", table.iconColor(row, "EVIDENCE"), "Bước 2: mắt")
        assertTrue(table.openEvidence(row) && table.waitForEvidenceContent(), "Bước 2: tải ảnh")
        val evidence = table.evidence()
        assertTrue(evidence.hasImage && evidence.title == "$UNKNOWN · Unknown" &&
            "${row.text("CAMERA")} · ${row.text("TIME")}" in evidence.lines, "Bước 3: tiêu đề và phụ đề")
        assertColor("#0F172B", evidence.imageBorder, "Bước 3: viền")
        val path = evidence.lines.singleOrNull { it.startsWith("faceid/") }.orEmpty()
        val prefix = "faceid/captures_sightings_${today.toString().replace("-", "")}_${row.text("TIME").replace(":", "")}_${row.text("CAMERA")}_t"
        assertTrue(path.startsWith(prefix) && path.removePrefix(prefix).matches(Regex("""\d+_unknown\.jpg""")), "Bước 3: đường dẫn theo lượt")
        val download = table.pressEvidenceDownload(OPEN_LIMIT).singleOrNull()
        assertTrue(download != null && download.name == path.substringAfterLast('/') && isImage(download.bytes), "Bước 4: một ảnh đúng tên")
        assertTrue(table.closeEvidence() && rows == table.rows(), "Bước 5: bảng không đổi")
        val missing = rows.firstOrNull { table.hasEye(it) && table.lockedEye(it) } ?: blocked(6, "cần lượt thiếu ảnh")
        table.tryEye(missing)
        assertTrue(!table.waitUntil(1000) { table.viewerVisible() }, "Bước 6: không mở hộp")
        blocked(3, "chưa đo kiểu chữ và màu các icon hộp, cần xác nhận lượt thiếu ảnh qua API")
    }

    private fun exported(step: Int): List<List<String>> {
        val file = table.pressExport(OPEN_LIMIT).singleOrNull()
        assertTrue(file != null, "Bước $step: một tệp")
        val lines = file?.let { runCatching { TableFile.rows(it) }.getOrNull() }
        assertTrue(lines != null && lines.firstOrNull()?.map { it.trim().uppercase() } == COLUMNS, "Bước $step: header khớp")
        return lines.orEmpty().drop(1)
    }

    @Test
    @Tag("TCFMON_021") @Tag("HappyCase")
    @DisplayName("TCFMON_021 Xuất hơn một trăm lượt và ngày rỗng")
    fun TCFMON_021() {
        logView()
        val total = table.badge() ?: blocked(1, "thiếu badge")
        if (total <= 100) blocked(1, "cần hơn 100 lượt")
        val rows = exported(2)
        assertEquals(total, rows.size, "Bước 2: đủ số dòng")
        assertTrue(rows.all { it.size == COLUMNS.size && it.first().contains(displayDate(today)) &&
            TIME.matches(it.first().substringAfterLast(' ')) }, "Bước 2: ngày và giờ")
        if (person.none { it.code > 127 }) blocked(2, "cần tên có dấu")
        assertTrue(rows.any { it[1] == person }, "Bước 2: giữ dấu tiếng Việt")
        change(LocalDate.of(2026, 1, 1))
        assertTrue(table.badge() == 0 && exported(3).isEmpty(), "Bước 3: chỉ có header")
        val source = dayEntries(today, 2)
        val expected = source.map { listOf(CLOCK.format(it.at), it.person, it.type, it.camera, it.result) }
        val actual = rows.map { listOf(it[0].substringAfterLast(' '), it[1], it[2], it[3], it[5]) }
        assertTrue(expected.groupingBy { it }.eachCount() == actual.groupingBy { it }.eachCount(),
            "Bước 2: số lần từng lượt xuất hiện kể cả sau dòng 100")
    }

    @Test
    @Tag("TCFMON_022") @Tag("EdgeCase")
    @DisplayName("TCFMON_022 Đối chiếu lưu trữ tại mốc 179 và 181 ngày")
    fun TCFMON_022() {
        logView(false)
        requireConfig("SF_TCFMON_RETENTION_CONFIRMED").takeIf { it == "$today|$code" }
            ?: blocked(1, "cần biên bản đã có L179, L181, P179, P181 đúng camera trước khi chạy")
        change(today.minusDays(179), 2)
        filterCamera(2)
        val time = requireConfig("SF_TCFMON_L179_TIME")
        val row = table.rows().singleOrNull { it.text("TIME") == time }
            ?: org.junit.jupiter.api.Assertions.fail("Bước 2: thiếu lượt L179 duy nhất")
        assertTrue(table.hasEye(row) && !table.lockedEye(row) && table.openEvidence(row) &&
            table.waitForEvidenceContent() && table.closeEvidence(), "Bước 2: xem được P179")
        change(today.minusDays(181))
        assertTrue(table.badge() == 0 && table.rows().isEmpty(), "Bước 3: hết hạn 181 ngày")
        assertTrue(dayEntries(today.minusDays(179), 4).any { it.camera == code && CLOCK.format(it.at) == time }, "Bước 4: có L179")
        assertTrue(dayEntries(today.minusDays(181), 5).none { it.camera == code }, "Bước 5: hết hạn L181")
        blocked(6, "thiếu API P179 và P181, mã hết hạn")
    }

    @Test
    @Tag("TCFMON_023") @Tag("SecurityPermissionCase")
    @DisplayName("TCFMON_023 Operator xem bằng chứng nhưng không tải và xuất")
    fun TCFMON_023() {
        open(Role.OPERATOR)
        openLog()
        val row = table.rows().firstOrNull { table.hasEye(it) && !table.lockedEye(it) } ?: blocked(2, "cần ảnh")
        assertTrue(table.openEvidence(row) && table.waitForEvidenceContent(), "Bước 2: xem bằng chứng")
        val download = table.evidenceDownload()
        assertTrue(download != null && !download.enabled && download.dimmed, "Bước 3: khóa tải")
        assertNoDownload(3) { table.pressEvidenceDownload(1500) }
        assertTrue(table.closeEvidence(), "Bước 3: đóng")
        val export = table.export()
        assertTrue(export != null && !export.enabled && export.dimmed, "Bước 4: khóa Export")
        assertNoDownload(4) { table.pressExport(1500) }
        assertTrue(entries(5).isNotEmpty(), "Bước 5: trả danh sách")
        blocked(6, "chờ hợp đồng tải đúng bằng chứng và Export để thử hai mã 403")
    }

    private companion object {
        const val TYPE = "Type"
        val TIME = Regex("""(?:[01]\d|2[0-3]):[0-5]\d:[0-5]\d""")
    }
}
