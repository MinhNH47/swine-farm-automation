package com.nextrobotics.swinefarm.pages.face

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.PlaywrightException
import com.microsoft.playwright.options.SelectOption
import com.nextrobotics.swinefarm.core.utils.CssColor
import com.nextrobotics.swinefarm.core.utils.TextMatch
import com.nextrobotics.swinefarm.pages.common.CellStyle
import com.nextrobotics.swinefarm.pages.common.ControlState
import com.nextrobotics.swinefarm.pages.common.FieldError
import com.nextrobotics.swinefarm.pages.common.HeaderStyle
import com.nextrobotics.swinefarm.pages.common.Paint
import com.nextrobotics.swinefarm.pages.common.RegisteredListPage
import com.nextrobotics.swinefarm.pages.common.RowCount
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

    // ── Thanh công cụ ─────────────────────────────────────────────────────────

    /** Chữ tìm có thể là tên người thật. */
    fun searchFor(text: String) = withoutValue("ô tìm hồ sơ") { search(text) }

    fun searchHasIcon(): Boolean = hasSearchIcon(search())

    /** Ô tìm rộng hơn dropdown cùng hàng. */
    fun searchIsWidest(): Boolean = isWidest(search(), statusFilter())

    /** Số dropdown phía trên bảng. */
    fun filterCount(): Int = content().locator("select:visible").count()

    fun statusOptions(): List<String> = optionTexts(statusFilter())

    fun selectedStatus(): String = shownValue(statusFilter())

    fun selectStatus(label: String) {
        statusFilter().selectOption(SelectOption().setLabel(label))
    }

    // ── Bảng ──────────────────────────────────────────────────────────────────

    fun headerStyles(): List<HeaderStyle> =
        table().locator("thead th:visible").all().map { HeaderStyle(effectiveBackground(it), colorOf(it, "color")) }

    fun rows(): List<Profile> = readRows().mapIndexed(::Profile)

    fun statusPaint(profile: Profile): Paint? = paint(profile, Column.STATUS.ordinal)

    /** Nhãn trạng thái bo góc, viền 1 px. */
    fun statusIsOutlined(profile: Profile): Boolean = isOutlined(
        cell(profile, Column.STATUS.ordinal).getByText(profile.text(Column.STATUS), Locator.GetByTextOptions().setExact(true)).last(),
    )

    fun style(profile: Profile, column: Column): CellStyle? = cellStyle(cell(profile, column.ordinal).getByText(Pattern.compile("\\S")).last())

    /** Ô ảnh có ảnh đã tải được, không phải khung trống hay ảnh hỏng. */
    fun hasFaceImage(profile: Profile): Boolean = cell(profile, Column.FACE_IMAGE.ordinal).locator("img:visible").all()
        .any { it.evaluate("e => e.complete && e.naturalWidth > 0") == true }

    fun editIcon(profile: Profile): ControlState? = stateOf(editButton(cell(profile, actionsColumn)))

    fun editIconColor(profile: Profile): CssColor.Rgba? =
        editButton(cell(profile, actionsColumn)).locator("svg").first().takeIf { it.isVisible }?.let { colorOf(it, "color") }

    fun pressEdit(profile: Profile) = onOwnRow(profile, "icon bút") { press(editButton(it)) }

    /** Bấm nút có chữ hoặc gợi ý [name] trong cột thao tác; false khi không có đúng nút đó. */
    fun pressAction(profile: Profile, name: String): Boolean = onOwnRow(profile, "nút $name") {
        val button = it.button(exactly(name))
        (button.count() == 1).also { single -> if (single) button.click() }
    }

    /**
     * Bấm trong cột thao tác của dòng còn ghi đúng User ID và Full Name của [profile]: bảng tải lại giữa lúc tìm và lúc bấm thì không bấm
     * sang hồ sơ khác. Lỗi Playwright mang theo tên đang tìm nên thay bằng câu chỉ nêu [what].
     */
    private fun <T> onOwnRow(profile: Profile, what: String, press: (Locator) -> T): T {
        fun holds(column: Column, text: Pattern) = Locator.FilterOptions()
            .setHas(page.locator("td:nth-child(${column.ordinal + 1})", Page.LocatorOptions().setHasText(text)))
        // Bộ lọc so chữ gốc trong DOM, có thể khác chữ đang hiện về khoảng trắng, chữ hoa.
        val name = profile.text(Column.FULL_NAME).split(' ').joinToString("\\s*") { TextMatch.escape(it) }
        val row = rowLocators().filter(holds(Column.USER_ID, word(profile.text(Column.USER_ID))))
            .filter(holds(Column.FULL_NAME, Pattern.compile(name, Pattern.CASE_INSENSITIVE)))
        return try {
            press(row.locator("td").nth(actionsColumn))
        } catch (_: PlaywrightException) {
            throw IllegalStateException("Không bấm được $what của hồ sơ đang chọn")
        }
    }

    /** Chữ gợi ý hiện khi di chuột lên từng nút trong cột thao tác. */
    fun actionHints(profile: Profile): List<String> = cell(profile, actionsColumn).locator("button:visible, a:visible").all().map { button ->
        button.hover()
        val tooltip = page.locator("[role=tooltip]:visible").first()
        val named = button.getAttribute("title") ?: button.getAttribute("aria-label")
        named ?: if (appears(tooltip, TOOLTIP_WINDOW)) tooltip.innerText().trim() else ""
    }

    fun count(): RowCount? = countIn(footer())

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

    fun typeEdit(field: EditField, value: String) = withoutValue("ô ${field.name}") {
        val control = editControl(field)
        when (field) {
            EditField.GATE -> control.selectOption(SelectOption().setLabel(value))
            EditField.VALID_FROM, EditField.VALID_TO -> typeDate(control, value)
            else -> typeInto(control, value)
        }
    }

    fun gateOptions(): List<String> = optionTexts(editControl(EditField.GATE))
    fun gateIsEmpty(): Boolean = editControl(EditField.GATE).inputValue().isEmpty()
    fun editError(field: EditField): FieldError? = errorOf(editControl(field))

    fun photoOptions(): List<String> = optionTexts(photoSelect())

    fun photoChoice(): String = shownValue(photoSelect())

    fun choosePhoto(label: String) {
        photoSelect().selectOption(SelectOption().setLabel(label))
    }

    // ── Locator ───────────────────────────────────────────────────────────────

    private fun statusFilter(): Locator = content().locator("select:visible").filter(Locator.FilterOptions().setHasText(ALL_STATUS)).first()

    private fun editButton(actions: Locator): Locator =
        actions.locator("button:visible").filter(having("svg[class*='lucide-pen'], svg.lucide-square-pen")).first()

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
        private val PAGE = Pattern.compile("^\\s*Page\\s+\\d+\\s+of\\s+\\d+\\s*$")
        private val PAGE_NUMBERS = Regex("""(\d+)\s+of\s+(\d+)""")
    }
}
