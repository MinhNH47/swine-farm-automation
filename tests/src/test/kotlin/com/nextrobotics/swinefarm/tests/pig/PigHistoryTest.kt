package com.nextrobotics.swinefarm.tests.pig

import com.nextrobotics.swinefarm.api.spec.PigHistorySpec.Entry
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage.Companion.BATCH
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage.Companion.CAMERA
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage.Companion.COUNT
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage.Companion.DIRECTION
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage.Companion.INBOUND
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage.Companion.OUTBOUND
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage.Companion.TITLE
import com.nextrobotics.swinefarm.tests.support.TableFile
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

class PigHistoryTest : PigSupport() {
    @Test
    @Tag("TCPIG_017")
    @Tag("HappyCase")
    @DisplayName("TCPIG_017 Bố cục và thứ tự lịch sử đếm")
    fun TCPIG_017() {
        open()
        val values = boxes(1)
        openHistory()
        assertEquals(values, boxes(1), "Bước 1: Giữ tổng")
        assertTrue(ui.visible(TITLE), "Bước 1: Tiêu đề")
        assertTrue(history.historyHeading() && history.headingClock(), "Bước 2: Tiêu đề và đồng hồ")
        assertTrue(history.exportIcon() && !history.exportLocked(), "Bước 2: Nút xuất có icon tải")
        val (text, bg) = history.totalColors()
        assertColor("#4A5565", text, "Bước 2: Tổng")
        assertColor("#F3F4F6", bg, "Bước 2: Nền tổng")
        val (ink, fill) = history.exportColors()
        assertColor("#FFFFFF", ink, "Bước 2: Export")
        assertColor("#155DFC", fill, "Bước 2: Nền Export")
        assertTrue(listOf(DATE, BATCH, CAMERA, DIRECTION, STATUS).all(ui::fieldVisible), "Bước 3: Năm bộ lọc")
        checkDate()
        assertEquals(COLUMNS, history.columns(), "Bước 4: 11 cột")
        history.headerColors().forEach { (fg, background) ->
            assertColor("#6A7282", fg, "Bước 4: Chữ")
            assertColor("#F9FAFB", background, "Bước 4: Nền")
        }
        val rows = history.records()
        if (history.hasNext()) blocked(5, "Chưa kiểm thứ tự các trang sau")
        if (rows.size < 2) blocked(5, "Cần hai dòng")
        assertTrue(rows.map { time(it[4]) }.zipWithNext().all { (a,b) -> a >= b }, "Bước 5: Mới nhất trước")
        history.clickIdHeader()
        assertEquals(rows.map { it.first() }, history.records().map { it.first() }, "Bước 5: Không đổi thứ tự")
        assertEquals(sessions(6).count { it.day == today }, history.totalRows(), "Bước 6: Tổng")
    }

    @Test
    @Tag("TCPIG_018")
    @Tag("HappyCase")
    @DisplayName("TCPIG_018 Định dạng dòng và chênh lệch có dấu")
    fun TCPIG_018() {
        open()
        openHistory()
        val signs = mutableSetOf<Int>()
        val directions = mutableSetOf<String>()
        val rows = history.records()
        if (rows.isEmpty() || history.hasNext()) blocked(1, "Cần đủ các mẫu trên một trang")
        rows.forEachIndexed { i, row ->
            assertEquals(11, row.size, "Bước 1: Số ô")
            assertTrue(ID.matches(row[0]), "Bước 2: Mã phiên")
            assertTrue(history.style(i, 2, "fontFamily").contains("mono", true), "Bước 2: Camera đơn cách")
            assertTrue(row[3] == INBOUND || row[3] == OUTBOUND, "Bước 2: Hướng không hợp lệ")
            directions.add(row[3])
            badge(i, 3, row[3], 2)
            for (col in 4..5) {
                if (col == 5 && row[col] == "–") continue
                time(row[col])
                assertTrue(history.style(i, col, "fontFamily").contains("mono", true), "Bước 3: Giờ đơn cách")
            }
            assertFalse(row.contains("Need Review"), "Bước 5: Trạng thái thừa")
            if (row[5] == "–") return@forEachIndexed
            for (col in 6..8) assertEquals("right", history.style(i, col, "textAlign"), "Bước 4: Căn phải")
            assertTrue(history.style(i, 7, "fontWeight").toInt() >= 600, "Bước 4: AI Count đậm")
            val diff = number(row[7]) - number(row[6])
            signs.add(diff.compareTo(0))
            assertTrue(COUNT.matches(row[8].removePrefix("+").removePrefix("-")), "Bước 4: Định dạng Diff")
            assertEquals(if (diff > 0) "+$diff" else "$diff", row[8].replace(",", ""), "Bước 4: Diff")
            assertColor(listOf("#E7000B", "#00A63E", "#FF6900")[diff.compareTo(0)+1], history.diffColor(i), "Bước 4: Màu")
            assertEquals(if (diff == 0L) MATCH else MISMATCH, row[9], "Bước 5: Trạng thái")
            assertTrue(history.statusIcon(i, diff == 0L), "Bước 5: Icon")
            badge(i, 9, row[9], 5)
        }
        if (signs.size < 3 || directions.size < 2) blocked(4, "Cần đủ ba dấu và hai chiều")
    }

    @Test
    @Tag("TCPIG_019")
    @Tag("HappyCase")
    @DisplayName("TCPIG_019 Kết hợp ngày, lô, camera, chiều và trạng thái")
    fun TCPIG_019() {
        open()
        openHistory()
        checkDate()
        val rows = sessions(2)
        val current = rows.filter { it.day == today }
        val previous = rows.filter { it.day == today.minusDays(1) }
        if (previous.none { it.session.saved } || current.isEmpty()) blocked(3, "Thiếu phiên hai ngày")
        val first = fixture("CAMERA")
        val second = fixture("CAMERA2")
        val lot1 = fixture("LOT")
        val other = current.filter { it.camera == second }
        if (first == second || current.none { it.session.saved && it.camera == first && it.batch == lot1 &&
                it.session.direction == "in" && it.diff == 0 } || other.isEmpty() ||
            other.map { it.batch }.distinct().size != 1 || other.any {
                !it.session.saved || it.session.direction != "out" || it.diff == 0 || it.batch == lot1
            }) blocked(1, "Cần hai lô riêng Inbound Matched và Outbound Discrepancy")
        verifyRows(current, 2)
        ui.fill(DATE, today.minusDays(1).format(DAY))
        verifyRows(previous, 3)
        ui.fill(DATE, today.format(DAY))
        ui.fill(BATCH, lot1)
        verifyRows(current.filter { it.batch == lot1 }, 4)
        ui.fill(BATCH, "")
        ui.choose(CAMERA, fixture("FILTER_CAMERA", 5))
        verifyRows(other, 5)
        ui.choose(DIRECTION, OUTBOUND)
        verifyRows(other, 6)
        ui.choose(STATUS, MATCH)
        verifyRows(emptyList(), 7)
        ui.press(fixture("CLEAR", 8))
        checkDate()
        verifyRows(current, 8)
    }

    @Test
    @Tag("TCPIG_020")
    @Tag("HappyCase")
    @DisplayName("TCPIG_020 Xem và tải bằng chứng theo phiên")
    fun TCPIG_020() {
        open()
        openHistory()
        val id = fixture("SAVED_ID")
        val digest = fixture("VIDEO_SHA256")
        if (!digest.matches(Regex("[a-fA-F0-9]{64}"))) blocked(1, "Thiếu SHA-256 bản gốc")
        val entries = sessions(1)
        val rows = history.records()
        fun index(saved: Boolean) = rows.indexOfFirst { row ->
            entries.any { it.id == row.first() && if (saved) it.id == id && it.session.saved else it.session.stop == null }
        }.takeIf { it >= 0 } ?: blocked(1, "Cần phiên đã lưu và đang chạy")
        val active = index(false)
        val saved = index(true)
        assertTrue(history.eyeLocked(active), "Bước 2: Khóa mắt phiên chạy")
        assertColor("#D1D5DC", history.eyeColor(active), "Bước 2: Mắt mờ")
        assertColor("#6A7282", history.eyeColor(saved), "Bước 2: Mắt")
        assertTrue(history.chipIcon(saved) && history.chipBorder(saved).isGray && rows[saved][10].contains("Pig"), "Bước 2: Chip")
        history.tryEye(active)
        assertFalse(ui.waitUntil(1000) { ui.dialogOpen() }, "Bước 2: Mắt mờ vẫn mở video")
        evidence(saved, entries.single { it.id == id }, 3, digest)
    }

    @Test
    @Tag("TCPIG_021")
    @Tag("HappyCase")
    @DisplayName("TCPIG_021 Xuất dữ liệu phiên và bảng rỗng")
    fun TCPIG_021() {
        open()
        openHistory()
        val rows = history.records()
        val total = history.totalRows() ?: fail<Int>("Bước 1: Thiếu tổng")
        if (history.hasNext()) blocked(1, "Cần đọc hết trang UI")
        assertEquals(total, rows.size, "Bước 1: Tổng phải khớp bảng")
        if (rows.isEmpty()) blocked(1, "Cần phiên trước khi xuất")
        val names = fixture("EXPORT_COLUMNS", 2).split("|")
        if (names.size != 10 || names.distinct().size != 10 || names.any(String::isBlank))
            blocked(2, "Cần 10 tên cột phân biệt theo thứ tự sheet")
        fun export(step: Int): List<List<String>> {
            val files = history.exportFiles()
            assertEquals(1, files.size, "Bước $step: Một file")
            val data = TableFile.rows(files.single()) ?: blocked(step, "Chờ định dạng file")
            assertTrue(data.firstOrNull() == names, "Bước $step: Sai tên hoặc thứ tự cột")
            return data.drop(1)
        }
        val expected = rows.map { row ->
            assertEquals(11, row.size, "Bước 2: Cấu trúc dòng giao diện")
            row.take(10).mapIndexed { i, v -> if (i in 4..5 && v != "–") time(v).format(STAMP) else v }
        }
        assertTrue(export(2) == expected, "Bước 2: Nội dung và thứ tự file")
        emptySnapshot(3, historyOnly = true) {
            openHistory()
            assertTrue(history.waitUntil { history.totalRows() == 0 && history.records().isEmpty() }, "Bước 3: Bảng rỗng")
            assertTrue(export(3).isEmpty(), "Bước 3: Chỉ header")
        }
    }

    @Test
    @Tag("TCPIG_023")
    @Tag("SecurityPermissionCase")
    @Tag("partial")
    @DisplayName("TCPIG_023 Giới hạn bằng chứng và xuất của Operator")
    fun TCPIG_023() {
        open(Role.OPERATOR)
        openHistory()
        val id = fixture("SAVED_ID")
        val row = history.records().indexOfFirst { it.first() == id }
        assertTrue(row >= 0, "Bước 1: Không thấy phiên QA")
        assertTrue(history.eyeLocked(row) && !ui.dialogOpen(), "Bước 2: Khóa bằng chứng")
        history.tryEye(row)
        assertFalse(ui.waitUntil(1000) { ui.dialogOpen() }, "Bước 2: Mở video ngoài quyền")
        assertTrue(history.exportLocked(), "Bước 3: Khóa Export")
        assertEquals(0, history.tryExport(), "Bước 3: Tải file ngoài quyền")
        assertTrue(sessions(4, Role.OPERATOR).any { it.id == id && it.session.saved }, "Bước 4: Operator đọc phiên")
        blocked(5, "Cần endpoint video và Export")
    }

    private fun checkDate() = assertEquals(today.format(DAY), ui.value(DATE), "Bước 1: Ngày Việt Nam")

    private fun number(raw: String) = raw.takeIf(COUNT::matches)?.replace(",", "")?.toLongOrNull()?.takeIf { it >= 0 }
        ?: fail<Long>("Bước 4: Số không hợp lệ")

    private fun time(raw: String): LocalDateTime {
        assertTrue(raw.matches(Regex("""\d{2}/\d{2}/\d{4}\n\d{2}:\d{2}:\d{2}""")), "Bước 3: Ngày giờ hai dòng")
        return LocalDateTime.parse(raw.replace('\n', ' '), STAMP)
    }

    private fun badge(row: Int, column: Int, label: String, step: Int) {
        val expected = COLORS[label] ?: fail<List<String>>("Bước $step: Nhãn không hợp lệ")
        history.badgeColors(row, column).forEachIndexed { i, c -> assertColor(expected[i], c, "Bước $step: Màu nhãn") }
    }

    private fun verifyRows(entries: List<Entry>, step: Int) {
        if (step in 4..6 && entries.isEmpty()) blocked(step, "Thiếu mẫu cho bộ lọc")
        val ids = entries.map { it.id }.sorted()
        assertTrue(history.waitUntil { history.totalRows() == ids.size }, "Bước $step: Tổng sai")
        if (history.records().size < ids.size && history.hasNext()) blocked(step, "Chưa đọc trang tiếp theo")
        assertTrue(history.waitUntil {
            history.totalRows() == ids.size && history.records().map { it.first() }.sorted() == ids
        }, "Bước $step: Tổng hoặc tập mã phiên sai")
    }

    companion object {
        private const val DATE = "Date"
        private const val STATUS = "Status"
        private const val MATCH = "Matched"
        private const val MISMATCH = "Discrepancy"
        private val DAY = DateTimeFormatter.ofPattern("dd/MM/uuuu")
        private val STAMP = DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm:ss").withResolverStyle(ResolverStyle.STRICT)
        private val ID = Regex("CNT-[0-9]+")
        private val COLORS = mapOf(
            INBOUND to listOf("#EFF6FF", "#1447E6", "#BEDBFF"),
            OUTBOUND to listOf("#FFFBEB", "#BB4D00", "#FEE685"),
            MATCH to listOf("#DCFCE7", "#016630", "#B9F8CF"),
            MISMATCH to listOf("#FFE2E2", "#9F0712", "#FFC9C9"),
        )
    }
}
