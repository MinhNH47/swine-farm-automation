package com.nextrobotics.swinefarm.pages.ppe

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.options.SelectOption
import com.nextrobotics.swinefarm.core.utils.CssColor
import com.nextrobotics.swinefarm.pages.common.CellStyle
import com.nextrobotics.swinefarm.pages.common.ControlState
import com.nextrobotics.swinefarm.pages.common.PanelPage
import com.nextrobotics.swinefarm.pages.common.visibleLines

/** Hộp "Uniform colours": thư viện màu và bộ đồng phục của camera. Locator theo mô tả của TC, chưa đối chiếu với DOM thật. */
class UniformColoursPage(tab: Page? = null) : PanelPage(tab) {

    /** Một màu trong thư viện; [sets] là số bộ đang dùng, null khi ô số bị ẩn. */
    data class Colour(val name: String, val range: String, val sets: Int?)

    data class ColourLook(val swatch: Boolean, val trash: Boolean, val range: CellStyle?)

    /** Một dòng của bảng bộ đồng phục; [colours] theo thứ tự SHIRT, TROUSERS, BOOTS. */
    data class SetRow(val name: String, val colours: List<String>, val hasTrash: Boolean)

    // ── Đầu và chân hộp ───────────────────────────────────────────────────────

    fun isOpen(): Boolean = title().isVisible

    fun waitForOpen(timeoutMs: Number): Boolean = appears(title(), timeoutMs)

    fun shows(text: String): Boolean = modal().getByText(exactly(text)).filter(visible()).first().isVisible

    fun shirtColor(): CssColor.Rgba? =
        modal().locator("svg[class*='lucide-shirt']").first().takeIf { it.isVisible }?.let { colorOf(it, "color") }

    fun hasCross(): Boolean = cross().isVisible

    fun pressCross() = cross().click()

    fun state(name: String): ControlState? = stateOf(button(name))

    fun press(name: String) = press(button(name))

    fun isOutlined(name: String): Boolean = isOutlined(button(name).first())

    fun hasSaveIcon(): Boolean = button(SAVE).locator("svg[class*='lucide-save']").first().isVisible

    /** Màu dòng [text]; null khi không hiện. */
    fun lineColor(text: String): CssColor.Rgba? =
        modal().getByText(exactly(text)).filter(visible()).first().takeIf { it.isVisible }?.let { colorOf(it, "color") }

    // ── Thư viện màu ──────────────────────────────────────────────────────────

    fun colours(): List<Colour> = colourRows().map { row ->
        val lines = row.visibleLines()
        val range = lines.first(RANGE::matches)
        val count = lines.firstOrNull { it.all(Char::isDigit) }
        Colour(lines.firstOrNull { it != range && it != count }.orEmpty(), range, count?.toInt())
    }

    fun colourLooks(): List<ColourLook> = colourRows().map { row ->
        ColourLook(
            row.locator("[style*='background']:visible").first().isVisible, isSingle(row),
            cellStyle(row.getByText(RANGE.toPattern()).first()),
        )
    }

    /** Bấm thùng rác của màu [name]; false và không bấm khi không xác định được đúng một nút, vì thư viện dùng chung. */
    fun trashColour(name: String): Boolean = trashOf(name)?.let(::press) != null

    fun colourTrash(name: String): ControlState? = trashOf(name)?.let(::stateOf)

    private fun trashOf(name: String): Locator? =
        colourRow().filter(Locator.FilterOptions().setHas(page.getByText(exactly(name)))).all().singleOrNull(::isSingle)?.locator(TRASH)

    /** Hàng có đúng 1 màu và 1 thùng rác. Màu thiếu nút thì khối nhỏ nhất có nút là cả danh sách, chứa nút của màu khác. */
    private fun isSingle(row: Locator): Boolean = row.getByText(RANGE.toPattern()).count() == 1 && row.locator(TRASH).count() == 1

    private fun colourRows(): List<Locator> = colourRow().all()

    /** Khối nhỏ nhất chứa cả khoảng màu và icon thùng rác. */
    private fun colourRow(): Locator = column(LIBRARY).getByText(RANGE.toPattern()).filter(visible()).locator("xpath=ancestor::*[.//button][1]")

    // ── Thêm màu ──────────────────────────────────────────────────────────────

    fun hasDashedForm(): Boolean = form().isVisible

    fun typeColourName(name: String) = typeInto(form().locator(TEXT_INPUT).first(), name)

    /** Tên các ô màu mẫu theo thứ tự trên trang. */
    fun samples(): List<String> = sampleButtons().map { it.innerText().trim() }

    fun chooseSample(index: Int) = sampleButtons()[index].click()

    fun clippedInForm(): List<String> = clippedTexts(form())

    private fun sampleButtons(): List<Locator> = form().locator("button:visible").all()
        .filter { it.innerText().trim() !in METHODS + ADD_COLOUR + "" }

    private fun form(): Locator = column(LIBRARY).locator("[class*='border-dashed']:visible")
        .filter(Locator.FilterOptions().setHas(page.getByText(exactly(ADD_COLOUR)))).last()

    /** Hộp xác nhận nằm trên hộp này đang hiện dòng [text]. */
    fun asks(text: String): Boolean = confirmation(text).isVisible

    fun answer(text: String, button: String) = confirmation(text).button(exactly(button)).click()

    private fun confirmation(text: String): Locator = page.locator(OVERLAY)
        .filter(Locator.FilterOptions().setHas(page.getByText(exactly(text)))).last()

    // ── Bộ đồng phục ──────────────────────────────────────────────────────────

    /** Tên cột theo chữ hoa vì CSS có thể đổi hoa thường (PB-072). */
    fun setHeaders(): List<String> = column(SETS).locator("th:visible, [role=columnheader]:visible").allInnerTexts()
        .map { it.trim().uppercase() }.filter(String::isNotEmpty)

    fun sets(): List<SetRow> = setRows().all().map { row ->
        SetRow(
            row.locator(TEXT_INPUT).first().inputValue(), row.locator("select").all().map(::shownValue),
            row.locator(TRASH).first().isVisible,
        )
    }

    fun nameLastSet(name: String) = typeInto(setRows().last().locator(TEXT_INPUT).first(), name)

    /** [column] tính từ 0: SHIRT, TROUSERS, BOOTS. */
    fun chooseInLastSet(column: Int, colour: String) {
        setRows().last().locator("select").nth(column).selectOption(SelectOption().setLabel(colour))
    }

    fun optionsInLastSet(column: Int): List<String> = optionTexts(setRows().last().locator("select").nth(column))

    fun trashSet(index: Int) = press(setRows().nth(index).locator(TRASH))

    fun setTrash(index: Int): ControlState? = stateOf(setRows().nth(index).locator(TRASH))

    private fun setRows(): Locator = column(SETS).locator("tr:visible, [role=row]:visible").filter(having("select"))

    // ── Khối chung ────────────────────────────────────────────────────────────

    private fun title(): Locator = page.locator(OVERLAY).getByText(exactly(TITLE)).filter(visible()).first()

    private fun modal(): Locator = page.locator(OVERLAY).filter(Locator.FilterOptions().setHas(page.getByText(exactly(TITLE)))).first()

    private fun cross(): Locator = modal().locator("button:has(svg.lucide-x):visible").first()

    private fun button(name: String): Locator = modal().button(exactly(name))

    /** Khối lớn nhất chứa tiêu đề cột [name] mà không chứa tiêu đề cột kia. */
    private fun column(name: String): Locator {
        val other = if (name == LIBRARY) SETS else LIBRARY
        return modal().getByText(exactly(name)).filter(visible()).first()
            .locator("xpath=ancestor::*[not(.//text()[normalize-space(.)='$other'])][last()]")
    }

    companion object {
        const val TITLE = "Uniform colours for this camera"
        const val LIBRARY = "Colour library"
        const val SETS = "Uniform sets"
        const val SAVE = "Save"
        const val CLOSE = "Close"
        const val ADD_COLOUR = "Add colour"
        const val ADD_SET = "Add a set"
        const val NOT_CHECKED = "— not checked —"
        const val NO_HUE = "no hue"
        val METHODS = listOf("From a gamut", "From a code", "From a photo")
        val HEADERS = listOf("SET", "SHIRT", "TROUSERS", "BOOTS")
        private val RANGE = Regex("""^\s*(\d{1,3}–\d{1,3}°|$NO_HUE)\s*$""")
        private const val TRASH = "button:has(svg[class*='lucide-trash'])"
        private const val TEXT_INPUT = "input:not([type]), input[type=text]"
        private const val OVERLAY = "[role=dialog]:visible, [role=alertdialog]:visible, div.fixed.inset-0:visible"
    }
}
