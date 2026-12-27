package com.nextrobotics.swinefarm.pages.vehicle

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.options.BoundingBox
import com.microsoft.playwright.options.SelectOption
import com.nextrobotics.swinefarm.core.utils.CssColor
import com.nextrobotics.swinefarm.pages.common.ControlState
import com.nextrobotics.swinefarm.pages.common.FieldError
import com.nextrobotics.swinefarm.pages.common.Paint
import com.nextrobotics.swinefarm.pages.common.RegisteredListPage
import java.util.regex.Pattern

/** Tab con Registered Vehicles: thanh lọc, bảng xe và hộp Edit. */
class RegisteredVehiclesPage(tab: Page? = null) : RegisteredListPage(tab) {

    /** Thứ tự 11 cột của bảng. */
    enum class Column { PLATE, TYPE, VENDOR, DRIVER, GATE, METHOD, VALID_FROM, VALID_TO, STATUS, UPDATED, ACTIONS }
    enum class Action(internal val icon: String) { VIEW("svg.lucide-eye"), EDIT("svg[class*='lucide-pen'], svg.lucide-square-pen") }

    enum class EditField(val en: String, val vi: String) {
        VENDOR("Vendor", "Nhà cung cấp"),
        DRIVER("Driver", "Lái xe"),
        TYPE("Vehicle Type", "Loại xe"),
        VALID_FROM("Valid from", "Hiệu lực từ"),
        VALID_TO("Valid to", "Hiệu lực đến"),
        PLATE("License Plate", "Biển số xe"),
    }

    data class Vehicle(override val index: Int, override val cells: List<String>) : ListRow {
        fun text(column: Column): String = cells.getOrElse(column.ordinal) { "" }
    }
    data class Count(val shown: Int, val total: Int)

    fun searchFor(text: String) = withoutValue("ô tìm xe") { search(text) }

    /** Lựa chọn của từng ô lọc trên thanh công cụ. */
    fun filters(): List<List<String>> = dropdowns().all().map(::optionTexts)

    fun selectStatus(label: String) {
        dropdowns().first().selectOption(SelectOption().setLabel(label))
    }

    /** Ô tìm rồi ô lọc trạng thái. */
    fun toolbarBoxes(): List<BoundingBox?> = listOf(search(), dropdowns().first()).map(::boxOf)

    // ── Bảng ──────────────────────────────────────────────────────────────────

    fun rows(): List<Vehicle> = readRows().mapIndexed(::Vehicle)

    fun paint(vehicle: Vehicle, column: Column): Paint? = paint(vehicle, column.ordinal)

    /** Độ mờ nhìn thấy của dòng, tính cả độ mờ đặt ở từng ô. */
    fun opacity(vehicle: Vehicle): Double = (cell(vehicle, Column.PLATE).evaluate(
        "e => { let value = 1; for (let n = e; n && n.tagName !== 'TABLE'; n = n.parentElement) value *= Number(getComputedStyle(n).opacity); return value; }",
    ) as Number).toDouble()

    /** null khi dòng không có icon. */
    fun action(vehicle: Vehicle, action: Action): ControlState? = stateOf(actionButton(vehicle, action))

    fun openAction(vehicle: Vehicle, action: Action) = actionButton(vehicle, action).first().click()

    /** Bấm vào icon kể cả khi icon đang khóa. */
    fun forceAction(vehicle: Vehicle, action: Action) = press(actionButton(vehicle, action))

    /** Nút khóa hoặc mở khóa hồ sơ; null khi dòng không có nút này. */
    fun lock(vehicle: Vehicle): ControlState? = stateOf(lockButton(vehicle))

    fun pressLock(vehicle: Vehicle) = press(lockButton(vehicle))

    /** Số nút trong ô thao tác. */
    fun actionCount(vehicle: Vehicle): Int = cell(vehicle, Column.ACTIONS).locator("button:visible, a:visible").count()

    fun count(): Count? {
        val text = textOf(content().getByText(COUNT).filter(visible()).last()) ?: return null
        val (shown, total) = COUNT_NUMBERS.find(text)?.destructured ?: return null
        return Count(shown.toInt(), total.toInt())
    }

    fun countText(): String = content().getByText(COUNT).filter(visible()).last().innerText().trim()

    // ── Hộp Edit ──────────────────────────────────────────────────────────────

    fun editPlateIsMonospace(plate: String): Boolean =
        dialog().getByText(plate).last().let { it.isVisible && isMonospace(it) }

    fun hasEditField(field: EditField): Boolean = editControl(field).isVisible

    fun hasCheckbox(): Boolean = dialog().locator("input[type=checkbox], [role=checkbox], [role=switch]").first().isVisible

    fun editValue(field: EditField): String = shownValue(editControl(field))

    fun editOptions(field: EditField): List<String> = optionTexts(editControl(field))

    fun typeEdit(field: EditField, value: String) = withoutValue("ô ${field.en}") {
        if (field == EditField.VALID_FROM || field == EditField.VALID_TO) typeDate(editControl(field), value)
        else typeInto(editControl(field), value)
    }

    fun editError(field: EditField): FieldError? = errorOf(editControl(field))

    fun hasEditError(field: EditField): Boolean = hasError(editControl(field))

    fun editTextColor(text: String): CssColor.Rgba? =
        dialog().getByText(text, Locator.GetByTextOptions().setExact(true)).first().takeIf { it.isVisible }?.let { colorOf(it, "color") }

    // ── Locator ───────────────────────────────────────────────────────────────

    private fun dropdowns(): Locator = content().locator("select:visible")

    private fun cell(vehicle: Vehicle, column: Column): Locator = cell(vehicle, column.ordinal)

    private fun actionButton(vehicle: Vehicle, action: Action): Locator =
        cell(vehicle, Column.ACTIONS).locator("button:visible").filter(having(action.icon))

    /** Nút còn lại trong ô thao tác, sau khi bỏ mắt, bút và mọi nút xóa. Nút xóa có thể chỉ có chữ hoặc tooltip, bấm nhầm là mất hồ sơ xe. */
    private fun lockButton(vehicle: Vehicle): Locator = cell(vehicle, Column.ACTIONS)
        .locator("button:visible" + DELETE_MARKS.joinToString("") { ":not($it)" })
        .filter(Locator.FilterOptions().setHasNotText(DELETE_TEXT))
        .filter(Locator.FilterOptions().setHasNot(page.locator((DELETE_MARKS + Action.entries.map { it.icon } + "svg[class*='trash']").joinToString())))

    private fun editControl(field: EditField): Locator = fieldControl(dialog(), label(field.en, field.vi))

    override val actionsColumn = Column.ACTIONS.ordinal

    companion object {
        const val ACTIVE = "Active"
        const val EXPIRED = "Expired"
        const val DISABLED = "Disabled"
        const val ALL_STATUSES = "All statuses"
        private val DELETE_TEXT = Pattern.compile("delete|remove|xóa|xoá", Pattern.CASE_INSENSITIVE)
        private val DELETE_MARKS = listOf("title", "aria-label").flatMap { name -> listOf("delete", "remove", "xóa", "xoá").map { "[$name*='$it' i]" } }
        private val COUNT = Pattern.compile("\\d+\\s*/\\s*\\d+")
        private val COUNT_NUMBERS = Regex("""(\d+)\s*/\s*(\d+)""")
    }
}
