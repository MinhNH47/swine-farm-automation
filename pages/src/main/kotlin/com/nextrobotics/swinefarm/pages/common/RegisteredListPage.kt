package com.nextrobotics.swinefarm.pages.common

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.options.AriaRole

/** Thanh tìm, bảng hồ sơ và hộp sửa của các tab hồ sơ đã đăng ký. */
abstract class RegisteredListPage(tab: Page?) : PanelPage(tab) {

    interface ListRow {
        val index: Int
        val cells: List<String>
    }

    protected abstract val actionsColumn: Int

    fun waitForRows(timeoutMs: Number): Boolean = appears(rowLocators().first(), timeoutMs)

    // ── Thanh công cụ ─────────────────────────────────────────────────────────

    fun searchPlaceholder(): String? = search().getAttribute("placeholder")

    fun search(text: String) = search().fill(text)

    fun export(): ControlState? = stateOf(exportButton())

    fun pressExport(timeoutMs: Number): List<DownloadedFile> = collectDownloads(timeoutMs) { press(exportButton()) }

    fun headers(): List<String> = table().getByRole(AriaRole.COLUMNHEADER).allInnerTexts().map(String::trim)

    protected fun readRows(): List<List<String>> = (rowLocators().evaluateAll(
        "rows => rows.map(row => [...row.querySelectorAll('td')].map(cell => cell.innerText.replace(/\\s+/g, ' ').trim()))",
    ) as List<*>).map { cells -> (cells as List<*>).map(Any?::toString) }

    protected fun paint(row: ListRow, column: Int): Paint? {
        val label = cell(row, column).getByText(row.cells.getOrElse(column) { "" }, Locator.GetByTextOptions().setExact(true)).last()
        return if (label.isVisible) paintOf(label) else null
    }

    fun offersDelete(row: ListRow): Boolean {
        val actions = cell(row, actionsColumn)
        return actions.locator("svg[class*='trash']").first().isVisible || actions.button(DELETE).first().isVisible ||
            actions.locator("[title='Delete'], [title='Xóa'], [aria-label='Delete'], [aria-label='Xóa']").first().isVisible
    }

    fun lockText(row: ListRow): String {
        val button = cell(row, actionsColumn).locator("button:visible").last()
        return button.innerText().trim().ifEmpty { button.getAttribute("title") ?: button.getAttribute("aria-label").orEmpty() }
    }

    // ── Hộp sửa ───────────────────────────────────────────────────────────────

    fun editTitle(): String = dialog().getByRole(AriaRole.HEADING).first().innerText().trim()

    fun editLines(): List<String> = dialog().visibleLines()

    fun saveEdit() = saveButton().click()

    fun saveState(): ControlState? = stateOf(saveButton())

    fun closeEdit() = dialog().locator("button:has(svg.lucide-x)").first().click()

    fun editFitsScreen(): Boolean = dialog().evaluate(
        "e => { const b = e.getBoundingClientRect(); return b.left >= -1 && b.right <= innerWidth + 1 && b.top >= -1 && b.bottom <= innerHeight + 1; }",
    ) == true

    // ── Locator ───────────────────────────────────────────────────────────────

    protected fun search(): Locator = content().locator("input[type=text]:visible, input[type=search]:visible").first()

    protected fun exportButton(): Locator = content().button(exactly("Export", "Xuất"))

    protected fun table(): Locator = content().getByRole(AriaRole.TABLE).first()

    protected fun rowLocators(): Locator = table().locator("tbody tr:has(td:nth-child(5)):visible")

    protected fun cell(row: ListRow, column: Int): Locator = rowLocators().nth(row.index).locator("td").nth(column)

    protected fun dialog(): Locator = page.locator("[role=dialog]:visible, [role=alertdialog]:visible").first()

    protected fun saveButton(): Locator = dialog().button(exactly("Save", "Lưu")).first()

    private companion object {
        val DELETE = exactly("Delete", "Xóa", "Xoá")
    }
}
