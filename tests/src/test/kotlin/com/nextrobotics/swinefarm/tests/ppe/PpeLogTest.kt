package com.nextrobotics.swinefarm.tests.ppe

import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.core.utils.TimeText
import com.nextrobotics.swinefarm.pages.common.AccessLogPage.Row
import com.nextrobotics.swinefarm.pages.common.CompactLogPage
import com.nextrobotics.swinefarm.pages.ppe.PpeLogPage.Companion.CAMERA
import com.nextrobotics.swinefarm.pages.ppe.PpeLogPage.Companion.MISSING
import com.nextrobotics.swinefarm.pages.ppe.PpeLogPage.Companion.STATUS
import com.nextrobotics.swinefarm.pages.ppe.PpeLogPage.Companion.TIME
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull

class PpeLogTest : PpeSupport() {

    @Test
    @Tag("TCPPE_017") @Tag("HappyCase")
    @DisplayName("TCPPE_017 Bố cục Access Log EN: đầu bảng, 5 cột, không có Export, mới nhất ở trên, khớp API")
    fun TCPPE_017() {
        open()
        val before = numbers(1)
        openLog(1)
        assertEquals(before, numbers(1), "Bước 1: 3 box giữ nguyên")
        val export = accessLog.export()
        assertAll(
            { assertTrue(accessLog.titleShown(), "Bước 2: tiêu đề ${CompactLogPage.LOG}") },
            { assertColor("#FF6900", accessLog.shield(), "Bước 2: icon khiên") },
            { assertNotNull(accessLog.badge(), "Bước 2: có ô số tổng dòng") },
            { assertPaint(listOf("#F3F4F6", "#4A5565"), accessLog.badgePaint(), "Bước 2: ô tổng") },
            { assertEquals(null, export, "Bước 2: không có Export") },
        )
        val headers = accessLog.headers()
        assertEquals(emptyList<String>(), headers.filter { header -> OLD_COLUMNS.any { it in header } }, "Bước 3: cột cũ còn hiện")
        assertEquals(5, headers.size, "Bước 3: số cột")
        assertEquals(listOf(TIME, CAMERA, STATUS, MISSING), headers.dropLast(1), "Bước 3: thứ tự cột")
        assertDevText("SF_TCPPE_EN_EVIDENCE_COLUMN", headers.takeLast(1), 3, "tên cột bằng chứng, viết hoa")
        accessLog.headerStyles().forEach {
            assertColor(GRAY_TEXT, it.color, "Bước 3: chữ tiêu đề cột")
            assertColor("#F9FAFB", it.background, "Bước 3: nền tiêu đề cột")
        }
        val badge = accessLog.badge()
        val rows = accessLog.rows()
        accessLog.clickHeader(TIME)
        val reordered = accessLog.waitUntil(LIVE_LIMIT) { accessLog.rows() != rows }
        val all = entries(5)
        if (accessLog.badge() != badge || (all.size != badge && numbers(5) != before)) {
            blocked(4, "có lượt mới trong lúc đối chiếu, cần chạy lại khi nguồn lượt đứng yên")
        }
        assertAll(
            { assertFalse(reordered, "Bước 4: bấm TIME không đổi thứ tự") },
            { assertTrue(all.zipWithNext().all { (a, b) -> a.at >= b.at }, "Bước 5: API trả mới nhất trước") },
            { assertEquals(all.size, badge, "Bước 5: số lượt của API bằng ô tổng") },
        )
        val listed = rows.toMutableList()
        while (accessLog.nextPageEnabled()) {
            assertTrue(accessLog.openNextPage() && listed.size < all.size, "Bước 5: mở trang kế tiếp")
            listed.addAll(accessLog.rows().also { assertTrue(it.isNotEmpty(), "Bước 5: có dòng trên trang kế tiếp") })
        }
        assertTrue(listed.size == all.size && listed.zip(all).all { (row, entry) -> isRowOf(row, entry) && row.text(STATUS) == statusText(entry.status) }, "Bước 4, 5: từng dòng đúng thứ tự của API")
        finishWithBlockers()
    }

    @Test
    @Tag("TCPPE_018") @Tag("HappyCase")
    @DisplayName("TCPPE_018 Ô dữ liệu Access Log: ngày trên giờ dưới, mã camera đơn cách, màu trạng thái và món thiếu, ô thẳng cột")
    fun TCPPE_018() {
        open()
        openLog(1)
        val rows = accessLog.rows()
        val one = rows.firstOrNull { it.text(MISSING) == "Boots" } ?: blocked(1, "cần lượt chỉ thiếu ủng ở trang đầu")
        val two = rows.firstOrNull { it.text(MISSING) == "Trousers, Boots" } ?: blocked(1, "cần lượt thiếu quần và ủng ở trang đầu")
        val full = rows.firstOrNull { it.text(STATUS) == COMPLIANT } ?: blocked(1, "cần lượt Compliant ở trang đầu")
        rows.forEach(::assertTimeAndCamera)
        assertCameraCodes(rows)
        assertPaint(RED_TAG, accessLog.paint(one, STATUS, NON_COMPLIANT), "Bước 3: nhãn $NON_COMPLIANT")
        assertPaint(GREEN_TAG, accessLog.paint(full, STATUS, COMPLIANT), "Bước 3: nhãn $COMPLIANT")
        assertUndetermined(rows)
        listOf(one, two).forEach { row ->
            assertEquals(NON_COMPLIANT, row.text(STATUS), "Bước 4: lượt thiếu món")
            assertColor("#E7000B", accessLog.lineStyle(row, MISSING, row.text(MISSING))?.color, "Bước 4: chữ ${row.text(MISSING)}")
        }
        assertEquals("None", full.text(MISSING), "Bước 4: lượt đủ bộ")
        assertColor(GRAY_TEXT, accessLog.lineStyle(full, MISSING, "None")?.color, "Bước 4: chữ None")
        assertTrue(accessLog.cellsAligned(), "Bước 5: đủ ô và thẳng cột")
        finishWithBlockers()
    }

    private fun assertTimeAndCamera(row: Row) {
        val time = row.lines(TIME)
        assertTrue(time.size == 2 && DATE_TEXT.matches(time[0]) && DAY_CLOCK.matches(time[1]), "Bước 2: ngày trên, giờ dưới, đang là $time")
        val clock = accessLog.lineStyle(row, TIME, time[1])
        assertAll(
            { assertEquals(true, clock?.monospace, "Bước 2: giờ chữ đơn cách") },
            { assertColor("#101828", clock?.color, "Bước 2: màu giờ") },
            { assertEquals(true, accessLog.lineStyle(row, CAMERA, row.text(CAMERA))?.monospace, "Bước 2: mã camera chữ đơn cách") },
        )
    }

    /** Ô CAMERA phải là mã, không phải tên. Lượt của camera đã bỏ gán PPE không còn trong API nên không kết luận được. */
    private fun assertCameraCodes(rows: List<Row>) {
        val cameras = cameras(2)
        val unknown = rows.map { it.text(CAMERA) }.distinct() - cameras.mapNotNull { it.identity }.toSet()
        val names = cameras.mapNotNull { it.name }.filter(String::isNotBlank)
        assertEquals(emptyList<String>(), unknown.filter { text -> names.any { it in text } }, "Bước 2: ô hiện tên thay cho mã camera")
        if (unknown.isNotEmpty()) block("Bước 2 chưa đối chiếu được mã camera không còn gán PPE: $unknown")
    }

    /** Lượt không đủ điều kiện quan sát chỉ kiểm khi trang đang có, theo chữ và màu dev cung cấp. */
    private fun assertUndetermined(rows: List<Row>) {
        val other = rows.firstOrNull { it.text(STATUS) !in setOf(COMPLIANT, NON_COMPLIANT) } ?: return
        val text = UNKNOWN
        assertEquals(text, other.text(STATUS), "Bước 3: trạng thái không xác định")
        val colors = devParts("SF_TCPPE_UNDETERMINED_COLORS", 3, 3, "màu nhãn không xác định") ?: return
        assertPaint(colors, accessLog.paint(other, STATUS, text), "Bước 3: nhãn $text")
    }

    @Test
    @Tag("TCPPE_019") @Tag("HappyCase")
    @DisplayName("TCPPE_019 Mọi dòng có icon mắt; hộp bằng chứng có trạng thái, camera, giờ, ảnh, đường dẫn đúng mẫu, không có nút tải")
    fun TCPPE_019() {
        open()
        openLog(1)
        val rows = accessLog.rows()
        val missed = rows.firstOrNull { it.text(STATUS) == NON_COMPLIANT } ?: blocked(1, "cần lượt Non-compliant ở trang đầu")
        val passed = rows.firstOrNull { it.text(STATUS) == COMPLIANT } ?: blocked(1, "cần lượt Compliant ở trang đầu")
        rows.forEach { row ->
            assertEquals(listOf(EYE), accessLog.iconNames(row, accessLog.headers().last()), "Bước 2: đúng 1 icon mắt")
            assertTrue(accessLog.hasEye(row) && !accessLog.lockedEye(row), "Bước 2: icon mắt bấm được")
            assertColor(GRAY_TEXT, accessLog.iconColor(row, accessLog.headers().last()), "Bước 2: màu icon mắt")
            assertFalse(row.cells.values.flatten().any { it.equals("Confirm", ignoreCase = true) }, "Bước 2: dòng không có nút Confirm")
        }
        val path = openEvidence(missed, 3)
        val style = accessLog.evidenceLineStyle(path)
        assertAll(
            { assertTrue(accessLog.evidenceControlsOnRight(), "Bước 3: chỉ có X góc phải") },
            { assertColor("#0F172B", accessLog.evidence().imageBorder, "Bước 3: viền khung ảnh") },
            { assertEquals(true, style?.monospace, "Bước 3: đường dẫn chữ đơn cách") },
            { assertColor("#99A1AF", style?.color, "Bước 3: màu đường dẫn") },
        )
        assertTrue(accessLog.closeEvidence(), "Bước 4: X đóng hộp")
        openEvidence(passed, 5)
        assertTrue(accessLog.closeEvidence(), "Bước 5: X đóng hộp")
    }

    /** Mở hộp bằng chứng của [row], kiểm đúng lượt và trả đường dẫn ảnh. */
    private fun openEvidence(row: Row, step: Int): String {
        assertTrue(accessLog.openEvidence(row) && accessLog.waitForEvidenceContent(), "Bước $step: hộp mở và tải được ảnh")
        val evidence = accessLog.evidence()
        val (date, clock) = row.lines(TIME)
        val camera = row.text(CAMERA)
        val folder = date.split('/').reversed().joinToString("-")
        val name = Regex("""${Regex.escape("ppe/$camera/$folder/${clock.replace(":", "")}")}_worker-\d+\.jpg""")
        assertAll(
            { assertEquals(row.text(STATUS), evidence.title, "Bước $step: tiêu đề là trạng thái") },
            { assertTrue(evidence.lines.any { it.startsWith("$camera · ") && it.contains(clock) }, "Bước $step: dòng phụ có camera và giờ") },
            { assertTrue(evidence.hasImage, "Bước $step: có ảnh") },
            { assertEquals(1, evidence.lines.count(name::matches), "Bước $step: đường dẫn theo mẫu của lượt") },
        )
        return evidence.lines.first(name::matches)
    }

    @Test
    @Tag("TCPPE_022") @Tag("SecurityPermissionCase")
    @DisplayName("TCPPE_022 Operator xem được nhật ký và bằng chứng; không có tải hay Export, API đọc trả 200")
    fun TCPPE_022() {
        open(Role.OPERATOR)
        openLog(1)
        val entry = entries(1).firstOrNull { it.evidence != null } ?: blocked(1, "cần ít nhất 1 lượt có ảnh bằng chứng")
        assertTrue(accessLog.openEvidence(rowOf(entry, 2)) && accessLog.waitForEvidenceContent(), "Bước 2: hộp bằng chứng mở, xem được nội dung")
        assertTrue(accessLog.evidenceControlsOnRight(), "Bước 3: chỉ có X bên phải hộp")
        assertTrue(accessLog.closeEvidence(), "Bước 3: X đóng hộp")
        assertEquals(null, accessLog.export(), "Bước 4: không có Export")
        assertTrue(entries(5, Role.OPERATOR).isNotEmpty(), "Bước 5: API trả danh sách lượt")
        finishWithBlockers()
    }

    private companion object {
        const val EYE = "lucide-eye"
        val OLD_COLUMNS = listOf("ACTION", "GATE", "PERSON", "OPERATOR", "CONFIDENCE")
        val DAY_CLOCK = Regex("""([01]\d|2[0-3]):[0-5]\d:[0-5]\d""")
    }
}
