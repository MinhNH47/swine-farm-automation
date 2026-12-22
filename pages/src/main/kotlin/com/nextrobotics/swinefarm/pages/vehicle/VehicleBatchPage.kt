package com.nextrobotics.swinefarm.pages.vehicle

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.options.AriaRole
import com.nextrobotics.swinefarm.core.utils.CssColor
import com.nextrobotics.swinefarm.pages.common.readMetricValue
import com.nextrobotics.swinefarm.pages.common.visibleLines
import java.nio.file.Path
import java.util.regex.Pattern

/** Tab con Batch Upload: chip bước, tải file lên, kiểm tra file, đăng ký dòng hợp lệ, file mẫu. */
class VehicleBatchPage(tab: Page? = null) : VehiclePanelPage(tab) {

    enum class Action(internal val pattern: Pattern) {
        VALIDATE(exactly("Validate File", "Kiểm tra file")),
        REGISTER(Pattern.compile("^\\s*(Register Valid Records|Đăng ký hồ sơ hợp lệ) \\(\\d+\\)\\s*$", Pattern.CASE_INSENSITIVE)),
        ERROR_REPORT(exactly("Download Error Report", "Tải báo cáo lỗi")),
        CLEAR(exactly("Clear Upload", "Xoá file đã tải", "Xóa file đã tải")),
    }

    data class Chip(val text: String, val paint: Paint)
    data class PreviewRow(val cells: List<String>, val background: CssColor.Rgba, val errorColor: CssColor.Rgba)

    fun waitForPanel(timeoutMs: Number): Boolean = appears(actionButton(Action.VALIDATE), timeoutMs)

    fun chips(texts: List<String>): List<Chip> = texts.mapNotNull { text ->
        val chip = content().locator("span:visible, div:visible, li:visible").getByText(text, Locator.GetByTextOptions().setExact(true)).first()
        val shape = chip.locator("xpath=ancestor-or-self::*[contains(@class,'border')][1]")
        chip.takeIf { it.isVisible }?.let { Chip(it.innerText().trim(), paintOf(shape)) }
    }

    fun shows(text: String): Boolean = content().getByText(text, Locator.GetByTextOptions().setExact(true)).first().isVisible

    fun action(action: Action): ControlState? = stateOf(actionButton(action))

    fun press(action: Action) = press(actionButton(action))

    // ── Tải lên ───────────────────────────────────────────────────────────────

    fun dropZoneLines(): List<String> = dropZone().visibleLines()

    fun dropZoneBorder(): Pair<String, CssColor.Rgba> =
        dropZone().evaluate("e => getComputedStyle(e).borderTopStyle").toString() to colorOf(dropZone(), "border-top-color")

    fun attach(file: Path) = chooseFile(fileInput(), file)

    fun drop(file: Path, mimeType: String) = dropFile(dropZone(), file, mimeType)

    /** Khung hiện tên file đã nhận; null khi trang không hiện [name]. */
    fun fileFrame(name: String): Paint? {
        val shown = content().getByText(name).filter(visible()).first()
        if (!shown.isVisible) return null
        val color = colorOf(shown, "color")
        return paintOf(shown.locator("xpath=ancestor-or-self::*[contains(@class,'border')][1]")).copy(color = color)
    }

    fun waitForFile(name: String): Boolean = appears(content().getByText(name).filter(visible()).first())

    // ── File mẫu ──────────────────────────────────────────────────────────────

    fun templateIconColor(): CssColor.Rgba? =
        templateCard().locator("svg").first().takeIf { it.isVisible }?.let { colorOf(it, "color") }

    fun downloadTemplate(timeoutMs: Number): List<DownloadedFile> = collectDownloads(timeoutMs) { templateCard().click() }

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

    fun downloadErrorReport(timeoutMs: Number): List<DownloadedFile> =
        collectDownloads(timeoutMs) { press(actionButton(Action.ERROR_REPORT)) }

    // ── Locator ───────────────────────────────────────────────────────────────

    private fun actionButton(action: Action): Locator = content().button(action.pattern).first()

    private fun dropZone(): Locator = content().locator("[class*='border-dashed']:visible").first()

    private fun fileInput(): Locator = content().locator("input[type=file]").first()

    private fun templateCard(): Locator =
        content().getByText(exactly("Download CSV Template", "Tải mẫu CSV")).first()
            .locator("xpath=ancestor-or-self::*[self::button or self::a or contains(@class,'border')][1]")

    /** Bảng ví dụ có cột viết như tên cột trong file (`VEHICLE_TYPE`). */
    private fun exampleTable(): Locator = tableWith("VEHICLE_TYPE")

    /** Bảng xem trước có thêm cột trạng thái kiểm tra và lỗi, nằm ngoài bảng ví dụ. */
    private fun previewTable(): Locator = content().getByRole(AriaRole.TABLE)
        .filter(Locator.FilterOptions().setHasNotText(Pattern.compile("VEHICLE_TYPE", Pattern.CASE_INSENSITIVE))).first()

    private fun tableWith(header: String): Locator = content().getByRole(AriaRole.TABLE)
        .filter(Locator.FilterOptions().setHasText(Pattern.compile(header, Pattern.CASE_INSENSITIVE))).first()

    private fun readRows(table: Locator): List<List<String>> = (table.locator("tbody tr:visible").evaluateAll(
        "rows => rows.map(row => [...row.querySelectorAll('td')].map(cell => cell.innerText.trim()))",
    ) as List<*>).map { row -> (row as List<*>).map(Any?::toString) }

    companion object {
        val CHIPS_EN = listOf(
            "Download Template", "Prepare CSV + photos", "Upload File", "Validate File", "Review Errors", "Register Valid Records",
        )
        val CHIPS_VI = listOf("Tải mẫu", "Chuẩn bị CSV", "Tải file lên", "Kiểm tra file", "Xem lỗi", "Đăng ký hồ sơ hợp lệ")
        const val TEMPLATE_NAME = "vehicles_whitelist_template.csv"
        val COLUMNS = listOf(
            "plate", "vehicle_type", "vendor", "driver", "driver_phone", "gate", "access_policy", "valid_from", "valid_to", "note",
        )
    }
}
