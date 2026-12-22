package com.nextrobotics.swinefarm.pages.vehicle

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.options.AriaRole
import com.microsoft.playwright.options.BoundingBox
import com.microsoft.playwright.options.SelectOption
import com.nextrobotics.swinefarm.core.utils.CssColor
import com.nextrobotics.swinefarm.pages.common.visibleLines
import java.util.regex.Pattern

/** Tab con Registered Vehicles: thanh lọc, bảng xe và hộp Edit. */
class RegisteredVehiclesPage(tab: Page? = null) : VehiclePanelPage(tab) {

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

    data class Vehicle(val index: Int, val cells: List<String>) {
        fun text(column: Column): String = cells.getOrElse(column.ordinal) { "" }
    }
    data class Count(val shown: Int, val total: Int)

    fun waitForRows(timeoutMs: Number): Boolean = appears(rowLocators().first(), timeoutMs)

    // ── Thanh công cụ ─────────────────────────────────────────────────────────

    fun searchPlaceholder(): String? = search().getAttribute("placeholder")

    fun search(text: String) = search().fill(text)

    fun filterOptions(filter: Filter): List<String> = dropdown(filter).locator("option").allTextContents().map(String::trim)

    fun selectFilter(filter: Filter, label: String) {
        dropdown(filter).selectOption(SelectOption().setLabel(label))
    }

    fun toolbarBoxes(): List<BoundingBox?> =
        listOf(search(), dropdown(Filter.POLICY), dropdown(Filter.STATUS), exportButton()).map(::boxOf)

    fun export(): ControlState? = stateOf(exportButton())

    fun pressExport(timeoutMs: Number): List<DownloadedFile> = collectDownloads(timeoutMs) { press(exportButton()) }

    // ── Bảng ──────────────────────────────────────────────────────────────────

    fun headers(): List<String> = table().getByRole(AriaRole.COLUMNHEADER).allInnerTexts().map(String::trim)

    fun rows(): List<Vehicle> = (rowLocators().evaluateAll(
        "rows => rows.map(row => [...row.querySelectorAll('td')].map(cell => cell.innerText.replace(/\\s+/g, ' ').trim()))",
    ) as List<*>).mapIndexed { index, cells -> Vehicle(index, (cells as List<*>).map(Any?::toString)) }

    fun paint(vehicle: Vehicle, column: Column): Paint? {
        val label = cell(vehicle, column).getByText(vehicle.text(column), Locator.GetByTextOptions().setExact(true)).last()
        return if (label.isVisible) paintOf(label) else null
    }

    /** Độ mờ nhìn thấy của dòng, tính cả độ mờ đặt ở từng ô. */
    fun opacity(vehicle: Vehicle): Double = (cell(vehicle, Column.PLATE).evaluate(
        "e => { let value = 1; for (let n = e; n && n.tagName !== 'TABLE'; n = n.parentElement) value *= Number(getComputedStyle(n).opacity); return value; }",
    ) as Number).toDouble()

    /** null khi dòng không có icon. */
    fun action(vehicle: Vehicle, action: Action): ControlState? = stateOf(actionButton(vehicle, action))

    fun openAction(vehicle: Vehicle, action: Action) = actionButton(vehicle, action).first().click()

    /** Số nút trong ô thao tác. */
    fun actionCount(vehicle: Vehicle): Int = cell(vehicle, Column.ACTIONS).locator("button:visible, a:visible").count()

    fun offersDelete(vehicle: Vehicle): Boolean {
        val actions = cell(vehicle, Column.ACTIONS)
        return actions.locator("svg[class*='trash']").first().isVisible || actions.button(DELETE).first().isVisible ||
            actions.locator("[title='Delete'], [title='Xóa'], [aria-label='Delete'], [aria-label='Xóa']").first().isVisible
    }

    fun lockText(vehicle: Vehicle): String {
        val button = cell(vehicle, Column.ACTIONS).locator("button:visible").last()
        return button.innerText().trim().ifEmpty { button.getAttribute("title") ?: button.getAttribute("aria-label").orEmpty() }
    }

    fun count(): Count? {
        val text = content().getByText(COUNT).filter(visible()).last().takeIf { it.isVisible }?.innerText() ?: return null
        val (shown, total) = COUNT_NUMBERS.find(text)?.destructured ?: return null
        return Count(shown.toInt(), total.toInt())
    }

    fun countText(): String = content().getByText(COUNT).filter(visible()).last().innerText().trim()

    // ── Hộp Edit ──────────────────────────────────────────────────────────────

    fun editTitle(): String = dialog().getByRole(AriaRole.HEADING).first().innerText().trim()

    fun editPlateIsMonospace(plate: String): Boolean = dialog().getByText(plate).last()
        .evaluate("e => /mono/i.test(getComputedStyle(e).fontFamily)") == true

    fun editLines(): List<String> = dialog().visibleLines()

    fun hasEditField(field: EditField): Boolean = editControl(field).isVisible

    fun editFieldCount(): Int = dialog().locator("input:visible, select:visible, textarea:visible").count()

    fun hasCheckbox(): Boolean = dialog().locator("input[type=checkbox], [role=checkbox], [role=switch]").first().isVisible

    fun editValue(field: EditField): String = editControl(field).let {
        if (it.evaluate("e => e.tagName === 'SELECT'") == true) it.locator("option:checked").innerText().trim() else it.inputValue()
    }

    fun editOptions(field: EditField): List<String> = editControl(field).locator("option").allTextContents().map(String::trim)

    fun typeEdit(field: EditField, value: String) {
        if (field == EditField.VALID_FROM || field == EditField.VALID_TO) typeDate(editControl(field), value)
        else typeInto(editControl(field), value)
    }

    fun editError(field: EditField): FieldError? = errorOf(editControl(field))

    fun editTextColor(text: String): CssColor.Rgba? =
        dialog().getByText(text, Locator.GetByTextOptions().setExact(true)).first().takeIf { it.isVisible }?.let { colorOf(it, "color") }

    fun saveEdit() = saveButton().click()

    fun saveState(): ControlState? = stateOf(saveButton())

    fun closeEdit() = dialog().locator("button:has(svg.lucide-x)").first().click()

    fun editFitsScreen(): Boolean = dialog().evaluate(
        "e => { const b = e.getBoundingClientRect(); return b.left >= -1 && b.right <= innerWidth + 1 && b.top >= -1 && b.bottom <= innerHeight + 1; }",
    ) == true

    // ── Locator ───────────────────────────────────────────────────────────────

    private fun search(): Locator = content().locator("input[type=text]:visible, input[type=search]:visible").first()

    private fun dropdown(filter: Filter): Locator = content().locator("select:visible").nth(filter.ordinal)

    private fun exportButton(): Locator = content().button(exactly("Export", "Xuất"))

    private fun table(): Locator = content().getByRole(AriaRole.TABLE).first()

    private fun rowLocators(): Locator = table().locator("tbody tr:has(td:nth-child(5)):visible")

    private fun cell(vehicle: Vehicle, column: Column): Locator = rowLocators().nth(vehicle.index).locator("td").nth(column.ordinal)

    private fun actionButton(vehicle: Vehicle, action: Action): Locator =
        cell(vehicle, Column.ACTIONS).locator("button:visible").filter(having(action.icon))

    private fun dialog(): Locator = page.locator("[role=dialog]:visible, [role=alertdialog]:visible").first()

    private fun editControl(field: EditField): Locator = dialog().locator("label:visible")
        .filter(Locator.FilterOptions().setHasText(label(field.en, field.vi))).first()
        .locator("xpath=ancestor-or-self::*[.//input or .//select or .//textarea][1]").locator("input, select, textarea").first()

    private fun saveButton(): Locator = dialog().button(exactly("Save", "Lưu")).first()

    companion object {
        const val ACTIVE = "Active"
        const val EXPIRED = "Expired"
        const val DISABLED = "Disabled"
        const val ALL_STATUSES = "All statuses"
        private val DELETE = exactly("Delete", "Xóa", "Xoá")
        private val COUNT = Pattern.compile("\\d+\\s*/\\s*\\d+")
        private val COUNT_NUMBERS = Regex("""(\d+)\s*/\s*(\d+)""")
    }
}
