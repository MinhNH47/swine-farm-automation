package com.nextrobotics.swinefarm.pages.common

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.options.AriaRole
import com.nextrobotics.swinefarm.core.utils.CssColor
import java.nio.file.Path
import java.util.regex.Pattern

/** Vùng thả file, bảng dòng mẫu và kết quả kiểm tra của các tab đăng ký hàng loạt. */
abstract class BatchUploadPage(tab: Page?) : PanelPage(tab) {

    /** Tên cột chỉ có ở bảng dòng mẫu, để phân biệt với bảng xem trước. */
    protected abstract val exampleColumn: String

    data class PreviewRow(val cells: List<String>, val background: CssColor.Rgba, val errorColor: CssColor.Rgba)

    fun shows(text: String): Boolean = content().getByText(text, Locator.GetByTextOptions().setExact(true)).first().isVisible

    // ── Tải lên ───────────────────────────────────────────────────────────────

    fun dropZoneLines(): List<String> = dropZone().visibleLines()

    fun dropZoneBorder(): Pair<String, CssColor.Rgba> =
        dropZone().evaluate("e => getComputedStyle(e).borderTopStyle").toString() to colorOf(dropZone(), "border-top-color")

    fun drop(file: Path, mimeType: String) = dropFile(dropZone(), file, mimeType)

    /** Khung hiện tên file đã nhận; null khi trang không hiện [name]. */
    fun fileFrame(name: String): Paint? {
        val shown = fileName(name)
        if (!shown.isVisible) return null
        val color = colorOf(shown, "color")
        return paintOf(fileBox(name)).copy(color = color)
    }

    /** Trang có hiện tên file không. Hỏi bằng một lệnh nên dùng được lúc chờ file mất, khi [fileFrame] có thể đọc dở. */
    fun showsFile(name: String): Boolean = fileName(name).isVisible

    /** Màu nền khung file, đọc bằng một lệnh; null khi trang không hiện [name]. */
    fun fileBackground(name: String): CssColor.Rgba? = CssColor.all(fileBox(name), "background-color").firstOrNull()

    fun waitForFile(name: String): Boolean = appears(fileName(name))

    /** Tên cột, dòng của bảng ví dụ. */
    fun exampleHeaders(): List<String> = exampleTable().getByRole(AriaRole.COLUMNHEADER).allInnerTexts().map(String::trim)

    fun exampleRows(): List<List<String>> = readRows(exampleTable())

    // ── Kết quả kiểm tra ──────────────────────────────────────────────────────

    fun waitForPreview(timeoutMs: Number): Boolean = appears(previewTable().locator("tbody tr").first(), timeoutMs)

    fun hasPreview(): Boolean = previewTable().isVisible

    /** Số trong box có nhãn [label]. */
    fun resultBox(label: String): Int? = readMetricValue(content().getByText(exactly(label)).first())?.toIntOrNull()

    fun previewHeaders(): List<String> = previewTable().getByRole(AriaRole.COLUMNHEADER).allInnerTexts().map(String::trim)

    fun previewRows(): List<PreviewRow> = previewTable().locator("tbody tr:visible").all().map { row ->
        val cells = row.locator("td")
        PreviewRow(cells.allInnerTexts().map(String::trim), effectiveBackground(row), colorOf(cells.last().locator("*").or(cells.last()).last(), "color"))
    }

    fun previewLabel(row: Int, text: String): Paint? =
        previewTable().locator("tbody tr:visible").nth(row).getByText(exactly(text)).first().takeIf { it.isVisible }?.let(::paintOf)

    // ── Locator ───────────────────────────────────────────────────────────────

    /** Tên file đã nhận. Trang nào ghi sẵn tên file mẫu ở vùng thả thì thu hẹp về ô file. */
    protected open fun fileName(name: String): Locator = content().getByText(name).filter(visible()).first()

    private fun fileBox(name: String): Locator = fileName(name).locator("xpath=ancestor-or-self::*[contains(@class,'border')][1]")

    private fun dropZone(): Locator = content().locator("[class*='border-dashed']:visible").first()

    /** Bảng ví dụ có cột [exampleColumn]. */
    private fun exampleTable(): Locator = tableWith(exampleColumn)

    /** Bảng xem trước có thêm cột trạng thái kiểm tra và lỗi, nằm ngoài bảng ví dụ. */
    private fun previewTable(): Locator = content().getByRole(AriaRole.TABLE)
        .filter(Locator.FilterOptions().setHasNotText(Pattern.compile(exampleColumn, Pattern.CASE_INSENSITIVE))).first()

    private fun tableWith(header: String): Locator = content().getByRole(AriaRole.TABLE)
        .filter(Locator.FilterOptions().setHasText(Pattern.compile(header, Pattern.CASE_INSENSITIVE))).first()

    private fun readRows(table: Locator): List<List<String>> = (table.locator("tbody tr:visible").evaluateAll(
        "rows => rows.map(row => [...row.querySelectorAll('td')].map(cell => cell.innerText.trim()))",
    ) as List<*>).map { row -> (row as List<*>).map(Any?::toString) }
}
