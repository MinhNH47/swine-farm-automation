package com.nextrobotics.swinefarm.pages.face

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.nextrobotics.swinefarm.core.utils.TextMatch
import com.nextrobotics.swinefarm.pages.common.BatchUploadPage
import com.nextrobotics.swinefarm.pages.common.ControlState
import com.nextrobotics.swinefarm.pages.common.Frame
import com.nextrobotics.swinefarm.pages.common.visibleLines
import java.nio.file.Path
import java.util.regex.Pattern

/** Tab con Batch Upload: 2 ô file, kiểm tra, đăng ký hàng loạt và file mẫu. */
class FaceBatchPage(tab: Page? = null) : BatchUploadPage(tab) {

    /** Chữ của nút báo cáo lỗi do dev chốt nên nhận theo từ "error" hoặc "report". */
    enum class Action(internal val pattern: Pattern) {
        VALIDATE(exactly("Validate File")),
        UPLOAD(exactly("Upload")),
        ERROR_REPORT(Pattern.compile("error|report", Pattern.CASE_INSENSITIVE)),
        CLEAR(exactly("Clear Upload")),
    }

    enum class Template(internal val title: String, val fileName: String) {
        CSV("Download CSV Template", "users_faceid_template.csv"),
        EXCEL("Download Excel Template", "users_faceid_template.xlsx"),
    }

    fun waitForPanel(timeoutMs: Number): Boolean = appears(actionButton(Action.VALIDATE), timeoutMs)

    fun action(action: Action): ControlState? = stateOf(actionButton(action))

    fun hasFingerprint(action: Action): Boolean = actionButton(action).locator("svg[class*='lucide-fingerprint']").isVisible

    fun press(action: Action) = press(actionButton(action))

    // ── Tải lên ───────────────────────────────────────────────────────────────

    /** Chọn [file] ở ô nhận đúng đuôi của nó. */
    fun attach(file: Path) {
        val extension = file.fileName.toString().substringAfterLast('.')
        chooseFile(content().locator("input[type=file][accept*='$extension']").last(), file)
    }

    fun fieldLabels(): List<String> = content().getByText(label(*FILE_LABELS.toTypedArray())).filter(visible()).allInnerTexts().map(String::trim)

    /** Ô file đang giữ [name]. */
    fun holdsFile(name: String): Boolean = fileName(name).isVisible

    fun fileFrameHasIcon(name: String): Boolean =
        fileName(name).locator("xpath=ancestor::*[contains(@class,'border')][1]").locator("svg").first().isVisible

    // ── File mẫu ──────────────────────────────────────────────────────────────

    fun templateLines(template: Template): List<String> = templateCard(template).visibleLines()

    fun downloadTemplate(template: Template, timeoutMs: Number): List<DownloadedFile> =
        collectDownloads(timeoutMs) { templateCard(template).click() }

    /** Mọi tên cột ghi dưới tiêu đề nhóm [title], kể cả tên lạ. */
    fun columnsUnder(title: String): List<String> {
        val lines = content().visibleLines()
        return lines.drop(lines.indexOfFirst { it.equals(title, ignoreCase = true) } + 1)
            .takeWhile { line -> SECTION_TITLES.none { it.equals(line, ignoreCase = true) } }
            .dropWhile { !it.matches(COLUMN_LIST) }.takeWhile { it.matches(COLUMN_LIST) }.flatMap { it.split(Regex("""\W+""")) }
    }

    // ── Kết quả kiểm tra ──────────────────────────────────────────────────────

    /** Banner đỏ có số hồ sơ lỗi trên tổng dạng `3/10`. */
    fun errorBanner(): Frame? = content().locator("[class*='bg-red-50']:visible")
        .filter(Locator.FilterOptions().setHasText(Pattern.compile("\\d+\\s*/\\s*\\d+"))).last().takeIf { it.isVisible }?.let(::frame)

    // ── Locator ───────────────────────────────────────────────────────────────

    /** Chỉ tìm trong ô nhận đuôi của [name]; đuôi khác thì tìm cả 2 ô. Sau tên chỉ được có dung lượng, câu báo lỗi nhắc tên file không tính. */
    override fun fileName(name: String): Locator {
        val slots = when (name.substringAfterLast('.')) {
            "csv", "xlsx" -> fileSlot(TABLE_LABEL, ZIP_LABEL)
            "zip" -> fileSlot(ZIP_LABEL, TABLE_LABEL)
            else -> fileSlot(TABLE_LABEL, ZIP_LABEL).or(fileSlot(ZIP_LABEL, TABLE_LABEL))
        }
        return slots.getByText(Pattern.compile("^\\s*${TextMatch.escape(name)}$FILE_SIZE\\s*$")).filter(visible()).first()
    }

    /**
     * Khối lớn nhất quanh nhãn [own] mà không chứa ô [other] và vùng thả, vì vùng thả ghi sẵn tên file mẫu.
     * Nhận vùng thả theo cả dòng, bỏ khoảng trắng, để ô có dòng "Accepts:" riêng không bị loại.
     */
    private fun fileSlot(own: String, other: String): Locator = content().getByText(label(own)).filter(visible()).first()
        .locator("xpath=ancestor-or-self::*[not(contains(., '$other')) and not(contains(translate(., ' \t\r\n\u00A0', ''), '$DROP_ZONE_FILES'))][last()]")

    private fun actionButton(action: Action): Locator = content().button(action.pattern).first()

    private fun templateCard(template: Template): Locator = content().getByText(exactly(template.title)).first()
        .locator("xpath=ancestor-or-self::*[self::button or self::a or contains(@class,'border')][1]")

    /** Cột viết như tên cột trong file. */
    override val exampleColumn = "imageFile"

    companion object {
        val CHIPS = listOf("Download Template", "Prepare CSV / Excel + Images", "Select Files", "Validate", "Review Errors", "Upload")
        const val UPLOAD_TITLE = "Batch FaceID Registration"
        const val TEMPLATE_TITLE = "Download Templates"
        const val REQUIRED_TITLE = "REQUIRED CSV/EXCEL COLUMNS"
        const val OPTIONAL_TITLE = "OPTIONAL CSV/EXCEL COLUMNS"
        const val EXAMPLE_TITLE = "TEMPLATE EXAMPLE ROWS"
        private const val TABLE_LABEL = "CSV / Excel File"
        private const val ZIP_LABEL = "Face Images ZIP"
        private const val ACCEPTS = "Accepts: face_images.zip, users_faceid.csv, users_faceid.xlsx"
        private val DROP_ZONE_FILES = ACCEPTS.replace(" ", "")
        /** Dung lượng ghi sau tên file, ví dụ `(1.2 KB)`, `· 25 MB`. */
        private const val FILE_SIZE = """(\s*[(·•|-]?\s*\d[\d.,]*\s*([KMGkmg]?i?[Bb]|[Bb]ytes)\s*\)?)?"""
        val FILE_LABELS = listOf(TABLE_LABEL, ZIP_LABEL)
        val TEXTS = listOf(
            UPLOAD_TITLE, "Upload multiple face images and user information to register FaceID profiles in bulk.",
        )
        /** Ví dụ đường dẫn ảnh trong khung quy tắc; câu đầy đủ do dev chốt. */
        val NAMING_RULE = listOf("imageFile", "face_images/EMP001.jpg")
        val DROP_ZONE = listOf("Drag & drop files here, or browse", ACCEPTS)
        val TEMPLATE_TEXTS = listOf(TEMPLATE_TITLE, "Download the template files to prepare your data correctly before uploading.")
        const val ZIP_NOTE = "Put all face images in one folder → compress the folder into a ZIP → upload the ZIP with your CSV/Excel file."
        val REQUIRED_COLUMNS = listOf("fullName", "roleType", "imageFile")
        val OPTIONAL_COLUMNS = listOf("gate", "description", "validFrom", "validTo", "department", "phone")
        /** Thứ tự cột trong file mẫu và bảng dòng mẫu. */
        val COLUMNS = listOf("fullName", "roleType", "gate", "imageFile", "description", "validFrom", "validTo", "department", "phone")
        val REMOVED_COLUMNS = listOf("userId", "address", "idNumber")
        const val EXAMPLE_ROWS = 3
        /** Dòng chỉ gồm tên cột, một tên hoặc nhiều tên cách nhau bằng dấu phẩy, khoảng trắng. */
        private val COLUMN_LIST = Regex("""[A-Za-z]\w*([,·|\s]+[A-Za-z]\w*)*""")
        private val SECTION_TITLES = listOf(REQUIRED_TITLE, OPTIONAL_TITLE, EXAMPLE_TITLE, UPLOAD_TITLE, TEMPLATE_TITLE)
    }
}
