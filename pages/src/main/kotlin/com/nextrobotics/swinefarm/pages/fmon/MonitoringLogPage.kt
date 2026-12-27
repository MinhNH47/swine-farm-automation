package com.nextrobotics.swinefarm.pages.fmon

import com.microsoft.playwright.Page
import com.microsoft.playwright.options.AriaRole
import com.nextrobotics.swinefarm.core.utils.CssColor
import com.nextrobotics.swinefarm.pages.common.AccessLogPage
import com.nextrobotics.swinefarm.pages.common.CellStyle
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle
import java.util.regex.Pattern

class MonitoringLogPage(tab: Page? = null) : AccessLogPage(tab) {
    override val evidenceColumn = EVIDENCE

    /** [buttons] là số nút và liên kết đang hiện trong hộp. */
    data class EvidenceBox(
        val titleBold: Boolean, val path: String, val pathStyle: CellStyle?, val closeColor: CssColor.Rgba?, val buttons: Int,
    )

    // ── Đầu khối ──────────────────────────────────────────────────────────────

    /** Khối nhỏ nhất chứa cả bảng và chữ "Receiving". */
    private fun header() = table().locator("xpath=ancestor::*[.//*[normalize-space(text())='$RECEIVING']][1]")
    private fun title() = header().getByText(exactly(MonitoringPage.LOG)).first()
    private fun receivingText() = header().getByText(exactly(RECEIVING)).first()
    private fun badgeNode() = title().locator("xpath=..").getByText(Regex("^[0-9,]+$").toPattern()).first()
    fun badge() = badgeNode().takeIf { it.isVisible }?.innerText()?.replace(",", "")?.toIntOrNull()
    fun bold() = title().evaluate("e=>+getComputedStyle(e).fontWeight>=600") == true
    fun icon() = colorOf(title().locator("xpath=..").locator("svg").first(), "color")
    fun dot() = colorOf(receivingText().locator("xpath=..").locator("span.rounded-full").first(), "background-color")
    fun badgePaint() = paintOf(badgeNode())
    fun receiving() = colorOf(receivingText(), "color")
    fun noSubtitle() = header().isVisible && header().locator("p:visible").all().none { it.boundingBox().y < table().boundingBox().y }

    // ── Bảng ──────────────────────────────────────────────────────────────────

    /**
     * Các dòng của trang đang hiện, ô đặt tên theo [COLUMNS] vì chữ của cột kết quả và cột bằng chứng còn chờ dev.
     * Số cột khác 8 thì giữ tên đang hiện, để test báo lỗi ở cột.
     */
    fun passes(): List<Row> = rows().map { row ->
        if (row.cells.size != COLUMNS.size) row else row.copy(cells = COLUMNS.zip(row.cells.values).toMap())
    }

    /** Kiểu chữ từng dòng của ô, đo ở phần tử nhỏ nhất chứa dòng đó. */
    fun styles(row: Row, column: String): List<CellStyle?> = row.lines(column).map { line ->
        val text = cell(row, column).getByText(exactly(line)).last()
        cellStyle(if (text.isVisible) text else cell(row, column))
    }

    /** Nút xuất hoặc tải đang hiện trên trang, kể cả nút chỉ có icon. */
    fun hasDownload() = export() != null || content().locator("svg.lucide-download:visible, a[download]:visible").count() > 0

    fun hasEye(row: Row) = eye(row).isVisible

    /** Icon mắt mờ: độ mờ dưới 1 ở icon hoặc nút của nó, hay màu nhạt của icon bị khóa. */
    fun eyeIsDim(row: Row): Boolean {
        val icon = eye(row)
        if (!icon.isVisible) return false
        val faded = icon.evaluate("e => { for (let n = e; n && n.tagName !== 'TD'; n = n.parentElement) if (+getComputedStyle(n).opacity < 1) return true; return false; }")
        return faded == true || PALE_ICONS.any(colorOf(icon, "color")::matches)
    }

    /** Dòng có ảnh bằng chứng: có icon mắt, không mờ. */
    fun hasPhoto(row: Row) = hasEye(row) && !eyeIsDim(row)

    fun pressEye(row: Row) = press(eye(row))

    // ── Hộp ảnh bằng chứng ────────────────────────────────────────────────────

    fun viewerVisible() = viewer().isVisible

    fun evidenceBox(): EvidenceBox {
        val title = viewer().getByRole(AriaRole.HEADING).first()
        val path = viewer().getByText(FILE_PATH).last()
        return EvidenceBox(
            title.isVisible && title.evaluate("e => +getComputedStyle(e).fontWeight >= 600") == true,
            if (path.isVisible) path.innerText().trim() else "", cellStyle(path),
            viewer().locator("svg.lucide-x").first().takeIf { it.isVisible }?.let { colorOf(it, "color") },
            viewer().locator("button:visible, a[href]:visible, a[download]:visible").count(),
        )
    }

    companion object {
        const val TIME = "TIME"
        const val PERSON = "PERSON"
        const val TYPE = "TYPE"
        const val CAMERA = "CAMERA"
        const val GATE = "GATE"
        const val RESULT = "RESULT"
        const val REASON = "REASON"
        const val EVIDENCE = "EVIDENCE"
        val COLUMNS = listOf(TIME, PERSON, TYPE, CAMERA, GATE, RESULT, REASON, EVIDENCE)
        const val PAGE_SIZE = 50
        private const val RECEIVING = "Receiving"
        private val PALE_ICONS = listOf("#99A1AF", "#D1D5DC")
        private val FILE_PATH = Pattern.compile("^\\s*\\S+/\\S+\\.jpe?g\\s*$", Pattern.CASE_INSENSITIVE)
        private val DATE = Regex("""\d{2}/\d{2}/\d{4}""")
        private val CLOCK = Regex("""\d{2}:\d{2}:\d{2}""")
        private val MOMENT = DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm:ss").withResolverStyle(ResolverStyle.STRICT)

        /** Ngày và giờ của lượt; null khi ô TIME không ghi đúng một ngày dd/mm/yyyy và một giờ hh:mm:ss. */
        fun moment(row: Row): LocalDateTime? {
            val parts = row.text(TIME).split(' ').filter(String::isNotEmpty)
            if (parts.size != 2) return null
            val date = parts.singleOrNull(DATE::matches) ?: return null
            val clock = parts.singleOrNull(CLOCK::matches) ?: return null
            return runCatching { LocalDateTime.parse("$date $clock", MOMENT) }.getOrNull()
        }

        /** Phần giờ của lượt, để ghép với khối nhận dạng gần đây chỉ ghi giờ. */
        fun clock(row: Row): String = CLOCK.find(row.text(TIME))?.value.orEmpty()
    }
}
