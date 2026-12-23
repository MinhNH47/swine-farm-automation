package com.nextrobotics.swinefarm.pages.vehicle

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.options.AriaRole
import com.nextrobotics.swinefarm.core.utils.CssColor
import com.nextrobotics.swinefarm.pages.common.visibleLines
import java.util.regex.Pattern

/** Tab Access Log: đầu khối, bộ lọc, bảng và khung xem bằng chứng. */
class VehicleLogPage(tab: Page? = null) : VehiclePanelPage(tab) {

    /** Một dòng nhật ký; [cells] là các dòng chữ của từng ô theo tên cột. */
    data class Row(val index: Int, val cells: Map<String, List<String>>) {
        fun lines(column: String): List<String> = cells[column].orEmpty()
        fun text(column: String): String = lines(column).joinToString(" ")
        fun first(column: String): String = lines(column).firstOrNull().orEmpty()
    }

    data class HeaderStyle(val background: CssColor.Rgba, val color: CssColor.Rgba)
    data class PlateStyle(val background: CssColor.Rgba, val fontFamily: String, val fontWeight: Int)
    data class Evidence(
        val title: String, val lines: List<String>, val hasVideo: Boolean, val hasPlayButton: Boolean, val hasImage: Boolean,
        val mediaBackground: CssColor.Rgba?, val imageBorder: CssColor.Rgba?,
    )

    fun waitForTable(timeoutMs: Number): Boolean = appears(table(), timeoutMs)

    fun waitForRows(timeoutMs: Number): Boolean = appears(rowLocators().first(), timeoutMs)

    // ── Đầu khối, bộ lọc ──────────────────────────────────────────────────────

    fun hasTitle(): Boolean = title().isVisible

    fun titleIconColor(): CssColor.Rgba? =
        header().locator("svg[class*='lucide-shield']").first().takeIf { it.isVisible }?.let { colorOf(it, "color") }

    fun badgeText(): String? = badge().takeIf { it.isVisible }?.innerText()?.trim()

    fun badgeCount(): Int? = badgeText()?.filter(Char::isDigit)?.toIntOrNull()

    fun badgePaint(): Paint = paintOf(badge())

    fun export(): ControlState? = stateOf(exportButton())

    fun exportHasDownloadIcon(): Boolean = exportButton().locator("svg.lucide-download").isVisible

    fun exportIsRightOfTitle(): Boolean {
        val button = boxOf(exportButton()) ?: return false
        val heading = boxOf(title()) ?: return false
        return button.x > heading.x + heading.width
    }

    fun pressExport(timeoutMs: Number): List<DownloadedFile> = collectDownloads(timeoutMs) { press(exportButton()) }

    /** Số ô nhập, ô chọn nằm phía trên bảng trong khối nhật ký. */
    fun filterCount(): Int {
        val top = boxOf(table())?.y ?: return 0
        return logPanel().locator("input:visible, select:visible").all().count { (boxOf(it)?.y ?: top) < top }
    }

    /** Nhãn, placeholder hoặc lựa chọn đầu của từng bộ lọc theo thứ tự. */
    fun filterTexts(): List<String> = (logPanel().locator("input:visible, select:visible").evaluateAll(
        "els => els.map(e => e.labels?.[0]?.innerText.trim() || e.placeholder || e.options?.[0]?.text.trim() || e.ariaLabel || '')",
    ) as List<*>).map(Any?::toString)

    // ── Bảng ──────────────────────────────────────────────────────────────────

    fun headers(): List<String> = headerCells().allInnerTexts().map(String::trim)

    fun headerStyles(): List<HeaderStyle> = headerCells().all().map { HeaderStyle(effectiveBackground(it), colorOf(it, "color")) }

    fun rows(): List<Row> {
        val names = headers()
        val rows = rowLocators().evaluateAll(
            """rows => rows.map(row => [...row.querySelectorAll('td')].map(cell =>
                cell.innerText.split('\n').map(line => line.trim()).filter(Boolean)))""",
        ) as List<*>
        return rows.mapIndexed { index, cells ->
            Row(index, names.zip((cells as List<*>).map { lines -> (lines as List<*>).map(Any?::toString) }).toMap())
        }
    }

    fun firstRow(): Row? = rows().firstOrNull()

    /** Màu của nhãn có chữ [text] trong ô [column]. */
    fun paint(row: Row, column: String, text: String): Paint? =
        cell(row, column).getByText(exactly(text)).first().takeIf { it.isVisible }?.let(::paintOf)

    fun textColor(row: Row, column: String, text: String): CssColor.Rgba? =
        cell(row, column).getByText(text, Locator.GetByTextOptions().setExact(true)).first()
            .takeIf { it.isVisible }?.let { colorOf(it, "color") }

    fun plateStyle(row: Row): PlateStyle? {
        val plate = cell(row, PLATE).getByText(row.first(PLATE), Locator.GetByTextOptions().setExact(true)).first()
        if (!plate.isVisible) return null
        fun css(name: String) = plate.evaluate("(e, name) => getComputedStyle(e).getPropertyValue(name)", name).toString()
        return PlateStyle(colorOf(plate, "background-color"), css("font-family"), css("font-weight").toInt())
    }

    /** Tên lớp icon trong ô, ví dụ `lucide-video`. */
    fun iconNames(row: Row, column: String): List<String> = (cell(row, column).locator("svg").evaluateAll(
        "icons => icons.map(i => [...i.classList].filter(c => c.startsWith('lucide-')).at(-1) || '')",
    ) as List<*>).map(Any?::toString)

    fun iconColor(row: Row, column: String): CssColor.Rgba? =
        cell(row, column).locator("svg").first().takeIf { it.isVisible }?.let { colorOf(it, "color") }

    /** Số dòng có icon mắt ở cột ACTION. */
    fun rowsWithEye(): Int = rows().count { row -> eye(row).isVisible }

    fun nextPageEnabled(): Boolean = nextPage().let { it.isVisible && it.isEnabled }

    fun openNextPage(): Boolean {
        val before = firstRow()?.cells
        nextPage().click()
        return waitUntil { rows().firstOrNull()?.cells.let { it != null && it != before } }
    }

    /** Khung chứa bảng cuộn ngang được tới cột cuối. */
    fun scrollTableToEnd(): Boolean = table().evaluate(
        """table => {
            let box = table.parentElement;
            while (box && !/auto|scroll/.test(getComputedStyle(box).overflowX)) box = box.parentElement;
            if (!box) return false;
            box.scrollLeft = box.scrollWidth;
            const last = table.querySelector('thead th:last-child').getBoundingClientRect(), frame = box.getBoundingClientRect();
            return last.right <= frame.right + 1 && last.left >= frame.left - 1;
        }""",
    ) == true

    // ── Bằng chứng ────────────────────────────────────────────────────────────

    fun openEvidence(row: Row): Boolean {
        eye(row).click()
        return appears(viewer())
    }

    fun evidence(): Evidence {
        val video = viewer().locator("video").first()
        val image = viewer().locator("img").first()
        val media = if (video.isVisible) video else image
        return Evidence(
            viewer().getByRole(AriaRole.HEADING).first().innerText().trim(), viewer().visibleLines(), video.isVisible,
            viewer().locator("button:has(svg.lucide-play), video[controls]").first().isVisible, image.isVisible,
            if (media.isVisible) effectiveBackground(media) else null,
            if (image.isVisible) colorOf(image.locator("xpath=ancestor-or-self::*[contains(@class,'border')][1]"), "border-top-color") else null,
        )
    }

    /** Ảnh hoặc video đã tải được nội dung. */
    fun waitForEvidenceContent(): Boolean = waitUntil {
        viewer().locator("video, img").evaluateAll(
            "els => els.some(e => e.tagName === 'IMG' ? e.complete && e.naturalWidth > 0 : e.readyState >= 1)",
        ) == true
    }

    fun evidenceDownload(): ControlState? = stateOf(downloadButton())

    fun pressEvidenceDownload(timeoutMs: Number): List<DownloadedFile> =
        collectDownloads(timeoutMs) { press(downloadButton()) }

    fun closeEvidence(): Boolean {
        viewer().locator("button:has(svg.lucide-x)").first().click()
        return waitUntil { !viewer().isVisible }
    }

    // ── Locator ───────────────────────────────────────────────────────────────

    private fun title(): Locator = content().getByText(exactly("Vehicle Access Log", "Nhật ký ra/vào của xe")).first()

    private fun header(): Locator = title().locator("xpath=ancestor::*[.//button][1]")

    private fun logPanel(): Locator = table().locator("xpath=ancestor::*[.//button[contains(., 'Export') or contains(., 'Xuất')]][1]")

    private fun badge(): Locator = content().getByText(ENTRIES).first()

    private fun exportButton(): Locator = content().button(exactly("Export", "Xuất"))

    private fun table(): Locator = content().getByRole(AriaRole.TABLE).first()

    private fun headerCells(): Locator = table().getByRole(AriaRole.COLUMNHEADER)

    private fun rowLocators(): Locator = table().locator("tbody tr:has(td:nth-child(5)):visible")

    private fun cell(row: Row, column: String): Locator =
        rowLocators().nth(row.index).locator("td").nth(row.cells.keys.indexOf(column))

    private fun eye(row: Row): Locator = cell(row, ACTION).locator("svg.lucide-eye").first()

    private fun nextPage(): Locator = content().button(exactly("Next", "Trang sau", "Sau")).first()

    private fun viewer(): Locator = page.locator("[role=dialog]:visible, div.fixed.inset-0:visible").last()

    private fun downloadButton(): Locator = viewer().locator("button:has(svg.lucide-download), a:has(svg.lucide-download)")

    companion object {
        const val TIME = "TIME"
        const val PLATE = "PLATE"
        const val VEHICLE = "VEHICLE"
        const val GATE = "GATE"
        const val VENDOR = "VENDOR"
        const val DRIVER = "DRIVER"
        const val SCHEDULE = "SCHEDULE"
        const val DISINFECTION = "DISINFECTION"
        const val SPRAYING = "SPRAYING"
        const val COMPLIANCE = "COMPLIANCE"
        const val DECISION = "DECISION"
        const val EVIDENCE = "EVIDENCE"
        const val ACTION = "ACTION"
        val COLUMNS = listOf(
            TIME, PLATE, VEHICLE, GATE, VENDOR, DRIVER, SCHEDULE, DISINFECTION, SPRAYING, COMPLIANCE, DECISION, EVIDENCE, ACTION,
        )
        private val ENTRIES = Pattern.compile("^\\s*\\d[\\d,.]*\\s+(entries|entry|lượt)\\s*$", Pattern.CASE_INSENSITIVE)
    }
}
