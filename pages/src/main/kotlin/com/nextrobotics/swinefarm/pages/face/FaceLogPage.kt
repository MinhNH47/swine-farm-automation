package com.nextrobotics.swinefarm.pages.face

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.options.AriaRole
import com.microsoft.playwright.options.BoundingBox
import com.microsoft.playwright.options.SelectOption
import com.nextrobotics.swinefarm.core.utils.CssColor
import com.nextrobotics.swinefarm.pages.common.AccessLogPage
import com.nextrobotics.swinefarm.pages.common.CellStyle
import com.nextrobotics.swinefarm.pages.common.Paint
import com.nextrobotics.swinefarm.pages.common.RowCount
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.regex.Pattern

/** Tab Access Log: thanh lọc, bảng lượt ra vào và hộp ảnh bằng chứng. */
class FaceLogPage(tab: Page? = null) : AccessLogPage(tab) {

    data class EvidenceBox(val centered: Boolean, val titleBold: Boolean, val path: String, val pathStyle: CellStyle, val iconColors: List<CssColor.Rgba>)

    override val evidenceColumn = EVIDENCE

    // ── Thanh lọc ─────────────────────────────────────────────────────────────

    fun subTabs(): List<Pair<String, Paint>> = subTabButtons().all().map { it.innerText().trim() to paintOf(it) }

    fun hasTabNamed(name: String): Boolean = content().button(Pattern.compile(name, Pattern.CASE_INSENSITIVE)).first().isVisible

    fun searchPlaceholder(): String? = search().getAttribute("placeholder")

    fun searchHasIcon(): Boolean = hasSearchIcon(search())

    fun searchText(): String = search().inputValue()

    fun search(text: String) = search().fill(text)

    /** Ô tìm rộng hơn tổng các bộ lọc và nút cùng hàng. */
    fun searchIsWidest(): Boolean = isWidest(search(), statusFilter(), exportButton())

    fun funnelColor(): CssColor.Rgba? =
        content().locator("svg.lucide-funnel:visible, svg.lucide-filter:visible").first().takeIf { it.isVisible }?.let { colorOf(it, "color") }

    fun statusOptions(): List<String> = optionTexts(statusFilter())

    fun selectedStatus(): String = shownValue(statusFilter())

    fun selectStatus(label: String) {
        statusFilter().selectOption(SelectOption().setLabel(label))
    }

    /** Ngày đang lọc; null khi không có ô lọc ngày hoặc ô chưa có ngày. */
    fun date(): LocalDate? {
        val input = dateFilter()
        if (!input.isVisible) return null
        val text = input.inputValue().trim()
        return listOf(DateTimeFormatter.ISO_LOCAL_DATE, VN_DATE).firstNotNullOfOrNull { runCatching { LocalDate.parse(text, it) }.getOrNull() }
    }

    fun chooseDate(date: LocalDate) {
        typeDate(dateFilter(), VN_DATE.format(date))
        dateFilter().press("Enter")
    }

    fun hasPlaceFilter(): Boolean = placeFilter().isVisible

    /** Chọn camera trong lọc camera / cổng theo mã camera; false khi không có lựa chọn chứa mã này. */
    fun choosePlace(code: String): Boolean {
        val option = optionTexts(placeFilter()).firstOrNull { word(code).matcher(it).find() } ?: return false
        placeFilter().selectOption(SelectOption().setLabel(option))
        return true
    }

    // ── Bảng ──────────────────────────────────────────────────────────────────

    fun timeHeaderHasIcon(): Boolean =
        table().getByRole(AriaRole.COLUMNHEADER).filter(having("svg[class*='lucide-clock']")).first().innerText().trim() == TIME

    fun style(row: Row, column: String): CellStyle? = cellStyle(cell(row, column).getByText(row.first(column), Locator.GetByTextOptions().setExact(true)).first())

    /** Độ dày viền và bo góc của nhãn trạng thái. */
    fun statusLabelIsOutlined(row: Row): Boolean = isOutlined(cell(row, STATUS).getByText(exactly(row.first(STATUS))).first())

    fun hasBadgeCount(): Boolean = content().getByText(ROW_BADGE).filter(visible()).first().isVisible

    fun count(): RowCount? = countIn(footer())

    fun footerColor(): CssColor.Rgba = colorOf(footer(), "color")

    fun footerBox(): BoundingBox? = shownBox(footer())

    fun tableBox(): BoundingBox? = shownBox(table())

    // ── Hộp ảnh bằng chứng ────────────────────────────────────────────────────

    fun pressEye(row: Row) = press(eye(row))

    fun evidenceIsOpen(): Boolean = viewer().locator("img").first().isVisible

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
            listOf("svg.lucide-download", "svg.lucide-x").map { colorOf(viewer().locator(it).first(), "color") },
        )
    }

    fun evidenceFitsScreen(): Boolean = viewer().evaluate(
        "e => { const b = e.getBoundingClientRect(); return b.left >= -1 && b.right <= innerWidth + 1 && e.scrollWidth <= e.clientWidth + 1; }",
    ) == true

    // ── Locator ───────────────────────────────────────────────────────────────

    /** Tab con nằm dưới thanh tab, khác tab chính có gạch dưới. */
    private fun subTabButtons(): Locator = content().locator("button:not(.border-b-2)").getByText(exactly("Access Log", "Watchlist"))
        .or(content().locator("button:not(.border-b-2)").filter(Locator.FilterOptions().setHasText(exactly("Access Log", "Watchlist"))))
        .filter(visible())

    private fun search(): Locator = content().locator("input[type=text]:visible, input[type=search]:visible").first()

    private fun statusFilter(): Locator = content().locator("select:visible").filter(Locator.FilterOptions().setHasText("Approved")).first()

    private fun placeFilter(): Locator = content().locator("select:visible").filter(Locator.FilterOptions().setHasNotText("Approved")).first()

    private fun dateFilter(): Locator = content().locator("input[type=date]:visible, input[placeholder*='dd/mm' i]:visible").first()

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
        const val ALL = "All"
        const val PHOTO = "Photo"
        const val PLACEHOLDER = "Search person, gate, camera…"
        private val VN_DATE = DateTimeFormatter.ofPattern("dd/MM/uuuu")
        private val COUNT = Pattern.compile("^\\s*Showing\\s+[\\d,]+\\s+of\\s+[\\d,]+\\s+records\\s*$")
        private val ROW_BADGE = Pattern.compile("^\\s*\\d[\\d,.]*\\s+(entries|entry|records|rows)\\s*$", Pattern.CASE_INSENSITIVE)
        private val FILE_PATH = Pattern.compile("^\\s*\\S+/\\S+\\.jpe?g\\s*$", Pattern.CASE_INSENSITIVE)
    }
}
