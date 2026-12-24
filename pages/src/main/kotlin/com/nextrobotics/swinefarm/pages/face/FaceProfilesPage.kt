package com.nextrobotics.swinefarm.pages.face

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.options.SelectOption
import com.nextrobotics.swinefarm.core.utils.CssColor
import com.nextrobotics.swinefarm.pages.common.ControlState
import com.nextrobotics.swinefarm.pages.common.FieldError
import com.nextrobotics.swinefarm.pages.common.Paint
import com.nextrobotics.swinefarm.pages.common.RegisteredListPage
import java.util.regex.Pattern

/** Tab con Registered Profiles: thanh lọc, bảng hồ sơ, phân trang và hộp sửa. */
class FaceProfilesPage(tab: Page? = null) : RegisteredListPage(tab) {

    /** Thứ tự 11 cột; tiêu đề cột cổng do dev chốt. */
    enum class Column(val en: String?) {
        USER_ID("USER ID"), FULL_NAME("FULL NAME"), ROLE("ROLE TYPE"), GATE(null), DESCRIPTION("DESCRIPTION"), FACE_IMAGE("FACE IMAGE"),
        VALID_FROM("ACCESS VALID FROM"), VALID_TO("ACCESS VALID TO"), STATUS("STATUS"), UPDATED("LAST UPDATED"), ACTIONS("ACTIONS"),
    }

    enum class EditField(internal val label: String?) {
        USER_ID("User ID"), FULL_NAME("Full Name"), ROLE("Role Type"), GATE(null), VALID_FROM("Access Valid From"),
        VALID_TO("Access Valid To"), DEPARTMENT("Department"), PHONE("Phone Number"), DESCRIPTION("Description"),
    }

    data class Profile(override val index: Int, override val cells: List<String>) : ListRow {
        fun text(column: Column): String = cells.getOrElse(column.ordinal) { "" }
    }

    data class Count(val shown: Int, val total: Int)
    data class HeaderStyle(val background: CssColor.Rgba, val color: CssColor.Rgba)
    data class TextStyle(val color: CssColor.Rgba, val monospace: Boolean)

    // ── Thanh công cụ ─────────────────────────────────────────────────────────

    fun waitForTable(timeoutMs: Number): Boolean = appears(table(), timeoutMs)

    fun searchHasIcon(): Boolean = search().locator("xpath=..").locator("svg.lucide-search").first().isVisible

    /** Ô tìm rộng hơn dropdown và nút cùng hàng. */
    fun searchIsWidest(): Boolean {
        val width = shownBox(search())?.width ?: return false
        return listOf(statusFilter(), exportButton()).all { (shownBox(it)?.width ?: return false) < width }
    }

    fun exportHasDownloadIcon(): Boolean = exportButton().locator("svg.lucide-download").isVisible

    /** Số dropdown phía trên bảng. */
    fun filterCount(): Int = content().locator("select:visible").count()

    fun statusOptions(): List<String> = optionTexts(statusFilter())

    fun selectedStatus(): String = shownValue(statusFilter())

    fun selectStatus(label: String) {
        statusFilter().selectOption(SelectOption().setLabel(label))
    }

    /** Bấm nút [name] trong hộp báo số hồ sơ sẽ xuất. */
    fun confirmExport(name: String, timeoutMs: Number): List<DownloadedFile> =
        collectDownloads(timeoutMs) { press(dialog().button(exactly(name))) }

    // ── Bảng ──────────────────────────────────────────────────────────────────

    fun headerStyles(): List<HeaderStyle> =
        table().locator("thead th:visible").all().map { HeaderStyle(effectiveBackground(it), colorOf(it, "color")) }

    fun rows(): List<Profile> = readRows().mapIndexed(::Profile)

    fun statusPaint(profile: Profile): Paint? = paint(profile, Column.STATUS.ordinal)

    /** Nhãn trạng thái bo góc, viền 1 px. */
    fun statusIsOutlined(profile: Profile): Boolean = cell(profile, Column.STATUS.ordinal)
        .getByText(profile.text(Column.STATUS), Locator.GetByTextOptions().setExact(true)).last().evaluate(
            "e => { const s = getComputedStyle(e); return parseFloat(s.borderTopWidth) === 1 && parseFloat(s.borderTopLeftRadius) > 0; }",
        ) == true

    fun style(profile: Profile, column: Column): TextStyle? = cell(profile, column.ordinal)
        .getByText(Pattern.compile("\\S")).last().takeIf { it.isVisible }
        ?.let { TextStyle(colorOf(it, "color"), it.evaluate("e => /mono/i.test(getComputedStyle(e).fontFamily)") == true) }

    fun editIcon(profile: Profile): ControlState? = stateOf(editButton(profile))

    fun editIconColor(profile: Profile): CssColor.Rgba? =
        editButton(profile).locator("svg").first().takeIf { it.isVisible }?.let { colorOf(it, "color") }

    fun pressEdit(profile: Profile) = press(editButton(profile))

    /** Chữ gợi ý hiện khi di chuột lên từng nút trong cột thao tác. */
    fun actionHints(profile: Profile): List<String> = cell(profile, actionsColumn).locator("button:visible, a:visible").all().map { button ->
        button.hover()
        val tooltip = page.locator("[role=tooltip]:visible").first()
        val named = button.getAttribute("title") ?: button.getAttribute("aria-label")
        named ?: if (appears(tooltip, TOOLTIP_WINDOW)) tooltip.innerText().trim() else ""
    }

    fun count(): Count? {
        val text = footer().takeIf { it.isVisible }?.innerText() ?: return null
        val (shown, total) = COUNT_NUMBERS.find(text)?.destructured ?: return null
        return Count(shown.replace(",", "").toInt(), total.replace(",", "").toInt())
    }

    fun footerColor(): CssColor.Rgba = colorOf(footer(), "color")

    /** Trang đang xem và tổng số trang trong "Page x of y". */
    fun page(): Pair<Int, Int>? {
        val text = content().getByText(PAGE).filter(visible()).last().takeIf { it.isVisible }?.innerText() ?: return null
        val (current, last) = PAGE_NUMBERS.find(text)?.destructured ?: return null
        return current.toInt() to last.toInt()
    }

    // ── Hộp sửa ───────────────────────────────────────────────────────────────

    fun editValue(field: EditField): String = shownValue(editControl(field))

    fun editHas(field: EditField): Boolean = editControl(field).isVisible

    fun editIsDropdown(field: EditField): Boolean = editControl(field).evaluate("e => e.tagName === 'SELECT'") == true

    fun editIsLocked(field: EditField): Boolean = !editControl(field).isEditable

    fun typeEdit(field: EditField, value: String) {
        if (field == EditField.VALID_FROM || field == EditField.VALID_TO) typeDate(editControl(field), value) else typeInto(editControl(field), value)
    }

    fun editError(field: EditField): FieldError? = errorOf(editControl(field))

    fun photoOptions(): List<String> = optionTexts(photoSelect())

    fun photoChoice(): String = shownValue(photoSelect())

    fun choosePhoto(label: String) {
        photoSelect().selectOption(SelectOption().setLabel(label))
    }

    fun clippedEditTexts(): List<String> = clippedTexts(dialog())

    // ── Locator ───────────────────────────────────────────────────────────────

    private fun statusFilter(): Locator = content().locator("select:visible").filter(Locator.FilterOptions().setHasText(ALL_STATUS)).first()

    private fun editButton(profile: Profile): Locator =
        cell(profile, actionsColumn).locator("button:visible").filter(having("svg[class*='lucide-pen'], svg.lucide-square-pen")).first()

    private fun footer(): Locator = content().getByText(COUNT).filter(visible()).last()

    private fun editControl(field: EditField): Locator = when (val name = field.label) {
        null -> FaceRegistrationPage.gateSelect(dialog())
        "Description" -> fieldControl(dialog(), label(name, "Description (optional)"))
        else -> fieldControl(dialog(), label(name))
    }

    /** Dropdown thay ảnh nằm sau Role Type và cổng. */
    private fun photoSelect(): Locator = dialog().locator("select:visible").last()

    override val actionsColumn = Column.ACTIONS.ordinal

    companion object {
        const val ALL_STATUS = "All Status"
        const val ACTIVE = "Active"
        const val DISABLED = "Disabled"
        const val EXPIRED = "Expired"
        private const val TOOLTIP_WINDOW = 1_000
        private val COUNT = Pattern.compile("Showing\\s+[\\d,]+\\s+of\\s+[\\d,]+\\s+profiles", Pattern.CASE_INSENSITIVE)
        private val COUNT_NUMBERS = Regex("""([\d,]+)\s+of\s+([\d,]+)""")
        private val PAGE = Pattern.compile("^\\s*Page\\s+\\d+\\s+of\\s+\\d+\\s*$")
        private val PAGE_NUMBERS = Regex("""(\d+)\s+of\s+(\d+)""")
    }
}
