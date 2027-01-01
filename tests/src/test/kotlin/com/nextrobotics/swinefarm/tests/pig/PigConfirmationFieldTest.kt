package com.nextrobotics.swinefarm.tests.pig

import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.tests.compat.ConfirmationPdf
import com.nextrobotics.swinefarm.tests.support.FieldEvidence
import com.nextrobotics.swinefarm.tests.support.ObservedFields
import com.nextrobotics.swinefarm.tests.support.blockedAt
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

@Tag("TCPIG")
@Tag("manual")
@Tag("E2ECase")
class PigConfirmationFieldTest {
    @Test
    @Tag("TCPIG_027")
    @DisplayName("TCPIG_027 Lập biểu mẫu chỉ cho phiên đã chốt, đúng dữ liệu, số AI và chênh lệch khóa")
    fun TCPIG_027() {
        val labels = FormLabels.read()
        val run = PigForms("TCPIG_027")
        val code = formRunCode()
        val open = run.read(1, "p2-open", "Mở Counting History, mở biểu mẫu mới phiên P2 Discrepancy; ghi dòng phiên và các ô biểu mẫu", "fromHistory", "form")
        val history = open.rows("fromHistory").single()
        val form = open.rows("form").single()
        assertEquals(labels.pending, form.text("status"), "Bước 1: Biểu mẫu chờ xác nhận")
        assertEquals("Discrepancy", history.text("status"), "Bước 1: Phiên P2 có chênh lệch")
        assertEquals("Outbound", history.text("direction"), "Bước 1: Phiên P2 chiều xuất")
        val expected = sessionFields.map(history::text)
        assertTrue(expected.none(String::isBlank) && code in history.text("batch"), "Bước 2: P2 thuộc lượt hiện tại, có đủ dữ liệu chênh lệch")
        assertEquals(expected, sessionFields.map(form::text), "Bước 2: Tất cả trường khớp phiên P2")
        val readOnly = run.read(3, "p2-attempt-edit", "Thử gõ số khác vào AI Count và Difference rồi ghi giá trị thực tế", "aiCount", "difference")
        assertEquals(listOf(form.text("aiCount"), form.text("difference")),
            listOf(readOnly.text("aiCount"), readOnly.text("difference")), "Bước 3: Hai ô không sửa được")
        val saved = run.read(4, "p2-save", "Nhập $driver và $plate, lưu biểu mẫu P2", "id", "status")
        assertEquals(labels.pending, saved.text("status"), "Bước 4: Đã lưu, chờ xác nhận")
        assertTrue(saved.text("id").isNotBlank(), "Bước 4: Có mã biểu mẫu sau lưu")
        val reopened = run.read(5, "p2-reopen", "Đóng và mở lại biểu mẫu. Ghi bố cục theo thứ tự nhóm và trường của mẫu CP", "id", "driver", "plate", "layout", "form")
        assertEquals(saved.text("id"), reopened.text("id"), "Bước 5: Mở lại đúng biểu mẫu")
        assertEquals(listOf(driver, plate), listOf(reopened.text("driver"), reopened.text("plate")), "Bước 5: Giữ tài xế và biển số")
        assertEquals(required("SF_TCPIG_027_CP_LAYOUT", 5), reopened.text("layout"), "Bước 5: Bố cục theo mẫu CP")
        assertEquals(expected, sessionFields.map(reopened.rows("form").single()::text), "Bước 5: Giữ toàn bộ trường phiên sau lưu")
        val matched = run.read(6, "p1-matched", "Mở và lưu biểu mẫu của P1 Matched", "id", "direction", "difference", "reason", "status")
        assertTrue(matched.text("id").isNotBlank() && matched.text("id") != saved.text("id"), "Bước 6: Lưu P1 thành mã riêng")
        assertEquals(listOf("Inbound", "0", "", labels.pending),
            listOf("direction", "difference", "reason", "status").map(matched::text), "Bước 6: Chiều nhập, chênh lệch 0 và lý do trống")
        val locked = run.read(7, "p3-p4", "Đọc trạng thái và khả năng tạo biểu mẫu của P3 tự dừng chưa chốt và P4 đã hủy", "p3Status", "p4Status", "p3CanCreate", "p4CanCreate", "p4Id")
        assertEquals(listOf("STOPPED", "Cancelled"), listOf(locked.text("p3Status"), locked.text("p4Status")), "Bước 7: Hai fixture đúng trạng thái")
        assertFalse(locked.flag("p3CanCreate") || locked.flag("p4CanCreate"), "Bước 7: Không tạo được biểu mẫu")
        val reject = run.read(8, "p4-rejection", "Dùng endpoint dev cấp để lập biểu mẫu cho P4; ghi mã HTTP và kiểm lại danh sách", "target", "status", "forms")
        assertEquals(locked.text("p4Id"), reject.text("target"), "Bước 8: Request gửi tới P4")
        assertEquals(rejection("SF_TCPIG_027_CREATE_ERROR", 8), reject.int("status"), "Bước 8: API từ chối")
        assertEquals(0, reject.int("forms"), "Bước 8: P4 không có biểu mẫu")
    }

    @Test
    @Tag("TCPIG_028")
    @DisplayName("TCPIG_028 Hai chữ ký khóa biểu mẫu, lưu ý kiến và đính chính tạo phiên bản mới")
    fun TCPIG_028() {
        val labels = FormLabels.read()
        val run = PigForms("TCPIG_028")
        val first = run.read(1, "bm1-farm", "Mở BM1 Matched chưa ký. Người trại $farmSigner ký và xác nhận. Ghi phiên bản, chữ ký và mốc giờ", "id", "status", "farmName", "farmSignature", "farmTime", "driverSignature")
        checkFarm(first, labels, 1)
        val confirmed = run.read(2, "bm1-driver", "Tài xế $driver ký và xác nhận trên cùng màn hình mà không đăng nhập", "id", "status", "driverName", "driverSignature", "driverTime", "loginRequired", "version", "plate", "farmSignature", "farmTime")
        sameForm(first, confirmed, 2)
        assertEquals(labels.confirmed, confirmed.text("status"), "Bước 2: Đã xác nhận")
        assertEquals(driver, confirmed.text("driverName"), "Bước 2: Tên tài xế")
        assertFalse(confirmed.flag("loginRequired"), "Bước 2: Tài xế không phải đăng nhập")
        assertTrue(confirmed.text("driverSignature").isNotBlank() && validFormTime(confirmed.text("driverTime")), "Bước 2: Có chữ ký và giờ tài xế")
        assertEquals(1, confirmed.int("version"), "Bước 2: Phiên bản đầu")
        val frozen = listOf("driverName", "plate", "farmSignature", "farmTime", "driverSignature", "driverTime")
        val originalFields = run.read(2, "bm1-original-fields", "Ghi trọn dữ liệu phiên của BM1 đã xác nhận", "id", *sessionFields.toTypedArray())
        sameForm(first, originalFields, 2)
        assertTrue(formRunCode() in originalFields.text("batch"), "Bước 2: BM1 thuộc mã chạy hiện tại")
        val edited = run.read(3, "bm1-locked", "Thử sửa tên tài xế và biển số BM1; ghi những giá trị còn lại", "driverName", "plate")
        assertEquals(frozen.take(2).map(confirmed::text), frozen.take(2).map(edited::text), "Bước 3: Các ô bị khóa")
        val rejected = run.read(4, "bm1-api", "Gửi request sửa biển số của BM1 theo endpoint dev và mở lại BM1, ghi toàn bộ trường và chữ ký", "id", "status", "version", *(frozen + sessionFields).toTypedArray())
        sameForm(first, rejected, 4)
        assertEquals(rejection("SF_TCPIG_028_EDIT_ERROR", 4), rejected.int("status"), "Bước 4: API từ chối")
        assertEquals(frozen.map(confirmed::text), frozen.map(rejected::text), "Bước 4: Dữ liệu và chữ ký không đổi")
        assertEquals(sessionFields.map(originalFields::text), sessionFields.map(rejected::text), "Bước 4: API không đổi dữ liệu phiên")
        assertEquals(1, rejected.int("version"), "Bước 4: Phiên bản không đổi")
        val second = run.read(5, "bm2-farm", "Mở BM2 Discrepancy chưa ký. Người trại ký và xác nhận", "id", "status", "farmName", "farmSignature", "farmTime", "driverSignature")
        checkFarm(second, labels, 5)
        assertNotEquals(first.text("id"), second.text("id"), "Bước 5: BM2 là biểu mẫu khác")
        val opinion = run.read(6, "bm2-driver", "Tài xế không đồng ý, ghi $opinionText, ký và xác nhận", "id", "status", "badge", "opinion", "driverSignature")
        sameForm(second, opinion, 6)
        assertEquals(listOf(labels.confirmed, labels.opinion, opinionText), listOf("status", "badge", "opinion").map(opinion::text), "Bước 6: Đã xác nhận, có ý kiến đúng")
        assertTrue(opinion.text("driverSignature").isNotBlank(), "Bước 6: Ý kiến đi cùng chữ ký tài xế")
        val blank = run.read(7, "bm1-amend-missing", "Tạo đính chính BM1, để trống lý do và bấm lưu", "id", "version", "reasonError", "errorAtField")
        sameForm(first, blank, 7)
        assertEquals(1, blank.int("version"), "Bước 7: Chưa tạo bản mới")
        assertTrue(blank.flag("errorAtField") && blank.text("reasonError").isNotBlank(), "Bước 7: Lý do bắt buộc và báo tại ô")
        val revision = run.read(8, "bm1-amend", "Nhập lý do $revisionReason, đổi biển số rồi lưu", "id", "version", "plate", "reason", "status", "farmSignature", "driverSignature")
        sameForm(first, revision, 8)
        assertEquals(2, revision.int("version"), "Bước 8: Tạo phiên bản 2")
        assertEquals(listOf(revisionReason, labels.pending, "", ""), listOf("reason", "status", "farmSignature", "driverSignature").map(revision::text), "Bước 8: Giữ lý do, chờ xác nhận, không mang chữ ký cũ")
        assertTrue(revision.text("plate").isNotBlank() && revision.text("plate") != confirmed.text("plate"), "Bước 8: Phiên bản mới đổi biển số")
        val original = run.read(9, "bm1-version-one", "Mở lại phiên bản 1 và ghi dữ liệu, chữ ký, thời điểm", "id", "version", *(frozen + sessionFields).toTypedArray())
        sameForm(first, original, 9)
        assertEquals(1, original.int("version"), "Bước 9: Mở được phiên bản 1")
        assertEquals(frozen.map(confirmed::text), frozen.map(original::text), "Bước 9: Dữ liệu và chữ ký bản gốc giữ nguyên")
        assertEquals(sessionFields.map(originalFields::text), sessionFields.map(original::text), "Bước 9: Bản gốc giữ tất cả dữ liệu phiên")
        val current = run.read(10, "bm1-current", "Mở biểu mẫu từ phiên của BM1", "id", "version")
        sameForm(first, current, 10)
        assertEquals(2, current.int("version"), "Bước 10: Phiên bản có hiệu lực là 2")
    }

    @Test
    @Tag("TCPIG_029")
    @DisplayName("TCPIG_029 Tra cứu và xuất PDF có hai chữ ký, không xóa được, kể cả khi mất Internet")
    fun TCPIG_029() {
        val labels = FormLabels.read()
        val run = PigForms("TCPIG_029")
        val list = run.read(1, "form-list", "Mở danh sách biểu mẫu và ghi BM1, BM2 kèm tài xế, trạng thái, mã phiên, mã lô", "forms")
        val today = LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh")).toString()
        val code = formRunCode()
        val forms = list.rows("forms").filter { it.text("day") == today && code in it.text("batch") }
        val first = forms.singleOrNull { it.text("driver") == driver } ?: blockedAt(1, "cần đúng một BM1")
        val second = forms.singleOrNull { it.text("driver") == otherDriver } ?: blockedAt(1, "cần đúng một BM2")
        val originalId = first.text("id")
        val pendingId = second.text("id")
        assertTrue(originalId.isNotBlank() && pendingId.isNotBlank() && originalId != pendingId, "Bước 1: BM1 và BM2 khác nhau")
        assertEquals(listOf(labels.confirmed, labels.pending), listOf(first.text("status"), second.text("status")), "Bước 1: Hai trạng thái xác nhận")
        for ((index, key) in listOf("session", "batch", "driver").withIndex()) {
            val filtered = run.read(2, "search-$index", "Tìm theo $key của BM1: ${first.text(key)}", "query", "ids")
            assertEquals(first.text(key), filtered.text("query"), "Bước 2: Tìm đúng giá trị")
            checkFilter(filtered, originalId, pendingId, 2)
        }
        val filtered = run.read(3, "filter-day", "Xóa tìm kiếm, lọc hôm nay và trạng thái đã xác nhận", "day", "status", "ids")
        assertEquals(today, filtered.text("day"), "Bước 3: Lọc ngày hiện tại")
        assertEquals(labels.confirmed, filtered.text("status"), "Bước 3: Lọc trạng thái đã xác nhận")
        checkFilter(filtered, originalId, pendingId, 3)
        val zones = ConfirmationPdf.regions(required("SF_TCPIG_029_PDF_SIGNATURE_ZONES", 5))
        val pdfDetails = listOf("id", "versionText", "farmName", "driverName", "farmTime", "driverTime", "plate", "status") + sessionFields
        val bm = run.read(4, "bm1-web", "Mở BM1, ghi toàn bộ ô đang hiện, lưu ảnh cắt hai chữ ký màn hình thành bm1-web-farm.png và bm1-web-driver.png", *pdfDetails.toTypedArray())
        assertEquals(originalId, bm.text("id"), "Bước 4: Mở đúng BM1")
        val pdfFields = pdfDetails.filter { it != "id" }.associateWith(bm::text)
        val regions = FormPdfFields.parse(required("SF_TCPIG_029_PDF_FIELDS", 5), pdfFields.keys)
            ?: blockedAt(5, "cần vùng PDF riêng cho từng trường trong mẫu CP")
        assertTrue(validFormTime(bm.text("farmTime")) && validFormTime(bm.text("driverTime")), "Bước 5: Hai thời điểm ký ở web đúng định dạng")
        val signatures = listOf(run.field.attachment("bm1-web", "-farm.png", 5), run.field.attachment("bm1-web", "-driver.png", 5))
        fun readPdf(step: Int, label: String, instruction: String) {
            val download = run.read(step, label, "$instruction. Chép đúng tệp tải về thành $label.pdf", "downloadCount", "downloadName", "id")
            assertEquals(originalId, download.text("id"), "Bước $step: PDF của BM1")
            assertTrue(download.int("downloadCount") == 1 && download.text("downloadName").endsWith(".pdf", true), "Bước $step: Tải đúng một PDF")
            val bytes = run.field.attachment(label, ".pdf", step)
            assertTrue(FormPdfFields.match(bytes, pdfFields, regions), "Bước ${if (step == 4) 5 else step}: PDF khớp từng trường đúng vùng, cả ô trống và tiếng Việt")
            assertTrue(ConfirmationPdf.matches(bytes, listOf(bm.text("versionText")), signatures, zones),
                "Bước ${if (step == 4) 5 else step}: PDF có đúng phiên bản và hình hai chữ ký")
        }
        readPdf(4, "bm1-pdf", "Bấm Export PDF trên BM1")
        val actions = run.read(6, "bm1-actions", "Ghi số nút hoặc icon xóa trên danh sách và trong BM1", "listDelete", "formDelete")
        assertEquals(listOf(0, 0), listOf(actions.int("listDelete"), actions.int("formDelete")), "Bước 6: Không có thao tác xóa")
        val deletion = run.read(7, "bm1-delete", "Gửi request xóa theo endpoint dev chỉ trên BM1 test và tải lại danh sách", "id", "status", "remainingIds")
        val status = rejection("SF_TCPIG_029_DELETE_ERROR", 7)
        assertTrue(status in setOf(403, 404, 405), "Bước 7: Mã từ chối theo Testcases")
        assertEquals(originalId, deletion.text("id"), "Bước 7: Request gửi đúng BM1")
        assertEquals(status, deletion.int("status"), "Bước 7: API từ chối xóa")
        assertTrue(deletion.rows("remainingIds").any { it.text("id") == originalId }, "Bước 7: BM1 vẫn còn")
        withRecovery("Bước 9: Khôi phục Internet cho máy chủ", restore = {
            val restored = run.read(9, "internet-restored", "Nối lại Internet, kiểm máy chủ truy cập WAN", "wan")
            assertTrue(restored.flag("wan"), "Bước 9: Máy chủ có Internet trở lại")
        }) {
            val offline = run.read(8, "internet-disconnected", "Ngắt Internet máy chủ, giữ LAN; kiểm tra khả năng kết nối từ máy chủ", "wan", "lan")
            assertTrue(!offline.flag("wan") && offline.flag("lan"), "Bước 8: Mất Internet, LAN còn hoạt động")
            readPdf(8, "bm1-pdf-offline", "Xuất lại PDF khi WAN đang ngắt")
        }
    }

    private fun checkFarm(fields: ObservedFields, labels: FormLabels, step: Int) {
        assertEquals(listOf(farmSigner, labels.pending, ""), listOf("farmName", "status", "driverSignature").map(fields::text), "Bước $step: Chỉ trại ký, vẫn chờ xác nhận")
        assertTrue(fields.text("farmSignature").isNotBlank() && validFormTime(fields.text("farmTime")), "Bước $step: Có chữ ký trại và giờ xác nhận đúng định dạng")
    }

    private fun sameForm(a: ObservedFields, b: ObservedFields, step: Int) =
        assertTrue(a.text("id").isNotBlank() && a.text("id") == b.text("id"), "Bước $step: Đúng cùng biểu mẫu")

    private fun checkFilter(fields: ObservedFields, expected: String, excluded: String, step: Int) {
        val ids = fields.rows("ids").map { it.text("id") }
        assertTrue(expected in ids && excluded !in ids, "Bước $step: Có BM1 và không có BM2")
    }

    private companion object {
        const val driver = "Trần Văn Bình"
        const val otherDriver = "Lê Văn Cường"
        const val farmSigner = "Nguyễn Văn An"
        const val plate = "51D-67890"
        const val opinionText = "So thuc te it hon 1 con"
        const val revisionReason = "Sai bien so xe"
        val sessionFields = listOf("session", "batch", "document", "farm", "gate", "direction", "start", "end", "expected", "aiCount", "difference", "reason")
    }
}

private class PigForms(id: String) {
    val field = FieldEvidence(id, "SF_TCPIG_CHECKPOINTS")
    fun read(step: Int, label: String, instruction: String, vararg fields: String) =
        ObservedFields(field.read(step, label, instruction, *fields), step)
}

private data class FormLabels(val pending: String, val confirmed: String, val opinion: String) {
    companion object {
        fun read() = FormLabels(required("SF_TCPIG_FORM_PENDING", 1), required("SF_TCPIG_FORM_CONFIRMED", 1), required("SF_TCPIG_FORM_OPINION", 6))
    }
}

private fun required(key: String, step: Int): String =
    EnvConfig.optional(key)?.takeIf(String::isNotBlank) ?: blockedAt(step, "cần dev cung cấp $key")

private fun formRunCode(): String = required("SF_TCPIG_FORM_RUN", 1).takeIf { it.matches(Regex("[0-9]{14}")) }
    ?: blockedAt(1, "SF_TCPIG_FORM_RUN cần mã yyyymmddhhmmss")

private fun rejection(key: String, step: Int): Int =
    required(key, step).toIntOrNull()?.takeIf { it in 400..499 } ?: blockedAt(step, "cần mã lỗi API 4xx từ dev")

internal fun validFormTime(text: String): Boolean =
    runCatching { LocalDateTime.parse(text, DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm:ss").withResolverStyle(ResolverStyle.STRICT)) }.isSuccess
