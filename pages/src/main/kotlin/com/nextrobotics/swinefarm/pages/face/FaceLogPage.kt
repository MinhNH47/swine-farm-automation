package com.nextrobotics.swinefarm.pages.face

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.options.AriaRole
import com.microsoft.playwright.options.BoundingBox
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.utils.CssColor
import com.nextrobotics.swinefarm.pages.common.AccessLogPage
import com.nextrobotics.swinefarm.pages.common.CellStyle
import com.nextrobotics.swinefarm.pages.common.Paint
import com.nextrobotics.swinefarm.pages.common.RowCount
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle
import java.util.regex.Pattern

/** Tab Access Log: tab con, bảng lượt ra vào và hộp ảnh bằng chứng. */
class FaceLogPage(tab: Page? = null) : AccessLogPage(tab) {

    /** [buttons] là số nút và liên kết đang hiện trong hộp. */
    data class EvidenceBox(
        val centered: Boolean, val titleBold: Boolean, val path: String, val pathStyle: CellStyle, val closeColor: CssColor.Rgba?, val buttons: Int,
    )

    override val evidenceColumn = EVIDENCE

    // ── Phía trên bảng ────────────────────────────────────────────────────────

    fun subTabs(): List<Pair<String, Paint>> = subTabButtons().all().map { it.innerText().trim() to paintOf(it) }

    fun hasTabNamed(name: String): Boolean = content().button(Pattern.compile(name, Pattern.CASE_INSENSITIVE)).first().isVisible

    // ── Bảng ──────────────────────────────────────────────────────────────────

    fun timeHeaderHasIcon(): Boolean =
        table().getByRole(AriaRole.COLUMNHEADER).filter(having("svg[class*='lucide-clock']")).first().innerText().trim() == TIME

    /** Kiểu chữ của từng dòng chữ trong ô. */
    fun styles(row: Row, column: String): List<CellStyle?> =
        row.lines(column).map { line -> cellStyle(cell(row, column).getByText(line, Locator.GetByTextOptions().setExact(true)).first()) }

    /** Độ dày viền và bo góc của nhãn trạng thái. */
    fun statusLabelIsOutlined(row: Row): Boolean = isOutlined(cell(row, STATUS).getByText(exactly(row.first(STATUS))).first())

    fun hasBadgeCount(): Boolean = content().getByText(ROW_BADGE).filter(visible()).first().isVisible

    fun count(): RowCount? = countIn(footer())

    fun footerColor(): CssColor.Rgba = colorOf(footer(), "color")

    fun footerBox(): BoundingBox? = shownBox(footer())

    fun tableBox(): BoundingBox? = shownBox(table())

    // ── Hộp ảnh bằng chứng ────────────────────────────────────────────────────

    fun pressEye(row: Row) = press(eye(row))

    fun evidenceIsOpen(): Boolean = evidenceImage().isVisible

    fun waitForEvidenceImage(timeoutMs: Number = EnvConfig.defaultTimeoutMs): Boolean = waitUntil(timeoutMs) {
        val image = evidenceImage()
        image.isVisible && image.evaluate("image => image.complete && image.naturalWidth > 0") == true
    }

    private fun evidenceImage() = viewer().locator("img").first()

    fun evidenceBox(): EvidenceBox {
        val title = viewer().getByRole(AriaRole.HEADING).first()
        val path = viewer().getByText(FILE_PATH).last()
        val centered = title.locator("xpath=ancestor::*[contains(@class,'rounded')][last()]").evaluate(
            """e => { const b = e.getBoundingClientRect();
                return Math.abs(b.left + b.width / 2 - innerWidth / 2) <= 2 && Math.abs(b.top + b.height / 2 - innerHeight / 2) <= 2; }""",
        ) == true
        return EvidenceBox(
            centered, (title.evaluate("e => Number(getComputedStyle(e).fontWeight)") as Number).toInt() >= 600,
            path.innerText().trim(), CellStyle(colorOf(path, "color"), isMonospace(path)),
            viewer().locator("svg.lucide-x").first().takeIf { it.isVisible }?.let { colorOf(it, "color") },
            viewer().locator("button:visible, a[href]:visible, a[download]:visible").count(),
        )
    }

    /** Dấu vân tay nội dung ảnh trong hộp, để so ảnh mà không lưu ảnh; null khi trang không đọc lại được tệp ảnh. */
    fun evidenceFingerprint(): String? = evidenceImage().evaluate(
        """async image => {
            try {
                const response = await fetch(image.currentSrc);
                if (!response.ok) return null;
                const bytes = new Uint8Array(await response.arrayBuffer());
                let hash = 2166136261;
                for (const byte of bytes) hash = Math.imul(hash ^ byte, 16777619);
                return bytes.length + ':' + (hash >>> 0);
            } catch {
                return null;
            }
        }""",
    ) as String?

    // ── Locator ───────────────────────────────────────────────────────────────

    /** Tab con nằm dưới thanh tab, khác tab chính có gạch dưới. */
    private fun subTabButtons(): Locator = content().locator("button:not(.border-b-2)").getByText(exactly("Access Log", "Watchlist"))
        .or(content().locator("button:not(.border-b-2)").filter(Locator.FilterOptions().setHasText(exactly("Access Log", "Watchlist"))))
        .filter(visible())

    private fun footer(): Locator = content().getByText(COUNT).filter(visible()).last()

    companion object {
        const val TIME = "TIME"
        const val PERSON = "PERSON"
        const val ROLE = "ROLE TYPE"
        const val GATE = "GATE"
        const val CAMERA = "CAMERA"
        const val STATUS = "ACCESS STATUS"
        const val REASON = "REASON"
        const val EVIDENCE = "EVIDENCE"
        val COLUMNS = listOf(TIME, PERSON, ROLE, GATE, CAMERA, STATUS, REASON, EVIDENCE)
        const val PHOTO = "Photo"
        const val PAGE_SIZE = 50
        private val COUNT = Pattern.compile("^\\s*Showing\\s+[\\d,]+\\s+of\\s+[\\d,]+\\s+records\\s*$")
        private val ROW_BADGE = Pattern.compile("^\\s*\\d[\\d,.]*\\s+(entries|entry|records|rows)\\s*$", Pattern.CASE_INSENSITIVE)
        private val FILE_PATH = Pattern.compile("^\\s*\\S+/\\S+\\.jpe?g\\s*$", Pattern.CASE_INSENSITIVE)
        private val CLOCK = Regex("""\d{2}:\d{2}:\d{2}""")
        private val DATE = Regex("""\d{2}/\d{2}/\d{4}""")
        private val MOMENT = DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm:ss").withResolverStyle(ResolverStyle.STRICT)

        /** Ngày và giờ của lượt; null khi ô TIME không ghi đúng một ngày dd/mm/yyyy và một giờ hh:mm:ss. */
        fun moment(row: Row): LocalDateTime? {
            val parts = row.text(TIME).split(' ').filter(String::isNotEmpty)
            if (parts.size != 2) return null
            val date = parts.singleOrNull(DATE::matches) ?: return null
            val clock = parts.singleOrNull(CLOCK::matches) ?: return null
            return runCatching { LocalDateTime.parse("$date $clock", MOMENT) }.getOrNull()
        }

        /** Phần giờ của lượt, để ghép với màn hình chỉ ghi giờ. */
        fun clock(row: Row): String = CLOCK.find(row.text(TIME))?.value.orEmpty()
    }
}
