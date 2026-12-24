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

    /** Thứ tự 12 cột của bảng. */
    enum class Column { PLATE, TYPE, VENDOR, DRIVER, GATE, POLICY, METHOD, VALID_FROM, VALID_TO, STATUS, UPDATED, ACTIONS }
    enum class Filter { POLICY, STATUS }
    enum class Action(internal val icon: String) { VIEW("svg.lucide-eye"), EDIT("svg[class*='lucide-pen'], svg.lucide-square-pen") }

    enum class EditField(val en: String, val vi: String) {
        VENDOR("Vendor", "Nhà cung cấp"),
        DRIVER("Driver", "Lái xe"),
        TYPE("Vehicle Type", "Loại xe"),
        VALID_FROM("Valid from", "Hiệu lực từ"),
        VALID_TO("Valid to", "Hiệu lực đến"),
        NOTE("Note", "Ghi chú"),
        PLATE("License Plate", "Biển số xe"),
    }

    data class Vehicle(override val index: Int, override val cells: List<String>) : ListRow {
        fun text(column: Column): String = cells.getOrElse(column.ordinal) { "" }
    }
    data class Count(val shown: Int, val total: Int)

    fun filterOptions(filter: Filter): List<String> = dropdown(filter).locator("option").allTextContents().map(String::trim)

    fun selectFilter(filter: Filter, label: String) {
        dropdown(filter).selectOption(SelectOption().setLabel(label))
    }

    fun toolbarBoxes(): List<BoundingBox?> =
        listOf(search(), dropdown(Filter.POLICY), dropdown(Filter.STATUS), exportButton()).map(::boxOf)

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

    /** Số nút trong ô thao tác. */
    fun actionCount(vehicle: Vehicle): Int = cell(vehicle, Column.ACTIONS).locator("button:visible, a:visible").count()

    fun count(): Count? {
        val text = content().getByText(COUNT).filter(visible()).last().takeIf { it.isVisible }?.innerText() ?: return null
        val (shown, total) = COUNT_NUMBERS.find(text)?.destructured ?: return null
        return Count(shown.toInt(), total.toInt())
    }

    fun countText(): String = content().getByText(COUNT).filter(visible()).last().innerText().trim()

    // ── Hộp Edit ──────────────────────────────────────────────────────────────

    fun editPlateIsMonospace(plate: String): Boolean = dialog().getByText(plate).last()
        .evaluate("e => /mono/i.test(getComputedStyle(e).fontFamily)") == true

    fun hasEditField(field: EditField): Boolean = editControl(field).isVisible

    fun hasCheckbox(): Boolean = dialog().locator("input[type=checkbox], [role=checkbox], [role=switch]").first().isVisible

    fun editValue(field: EditField): String = shownValue(editControl(field))

    fun editOptions(field: EditField): List<String> = optionTexts(editControl(field))

    fun typeEdit(field: EditField, value: String) {
        if (field == EditField.VALID_FROM || field == EditField.VALID_TO) typeDate(editControl(field), value)
        else typeInto(editControl(field), value)
    }

    fun editError(field: EditField): FieldError? = errorOf(editControl(field))

    fun editTextColor(text: String): CssColor.Rgba? =
        dialog().getByText(text, Locator.GetByTextOptions().setExact(true)).first().takeIf { it.isVisible }?.let { colorOf(it, "color") }

    // ── Locator ───────────────────────────────────────────────────────────────

    private fun dropdown(filter: Filter): Locator = content().locator("select:visible").nth(filter.ordinal)

    private fun cell(vehicle: Vehicle, column: Column): Locator = cell(vehicle, column.ordinal)

    private fun actionButton(vehicle: Vehicle, action: Action): Locator =
        cell(vehicle, Column.ACTIONS).locator("button:visible").filter(having(action.icon))

    private fun editControl(field: EditField): Locator = fieldControl(dialog(), label(field.en, field.vi))

    override val actionsColumn = Column.ACTIONS.ordinal

    companion object {
        const val ACTIVE = "Active"
        const val EXPIRED = "Expired"
        const val DISABLED = "Disabled"
        const val ALL_STATUSES = "All statuses"
        private val COUNT = Pattern.compile("\\d+\\s*/\\s*\\d+")
        private val COUNT_NUMBERS = Regex("""(\d+)\s*/\s*(\d+)""")
    }
}
