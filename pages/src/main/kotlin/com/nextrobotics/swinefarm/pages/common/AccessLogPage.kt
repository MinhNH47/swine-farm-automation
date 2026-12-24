package com.nextrobotics.swinefarm.pages.common

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.options.AriaRole
import com.nextrobotics.swinefarm.core.utils.CssColor

/** Bảng nhật ký, nút xuất và khung xem bằng chứng của các trang kiểm soát ra/vào. */
abstract class AccessLogPage(tab: Page?) : PanelPage(tab) {

    /** Cột có icon mắt mở bằng chứng. */
    protected abstract val evidenceColumn: String

    /** Một dòng nhật ký; [cells] là các dòng chữ của từng ô theo tên cột. */
    data class Row(val index: Int, val cells: Map<String, List<String>>) {
        fun lines(column: String): List<String> = cells[column].orEmpty()
        fun text(column: String): String = lines(column).joinToString(" ")
        fun first(column: String): String = lines(column).firstOrNull().orEmpty()
    }

    data class HeaderStyle(val background: CssColor.Rgba, val color: CssColor.Rgba)

    data class Evidence(
        val title: String, val lines: List<String>, val hasVideo: Boolean, val hasPlayButton: Boolean, val hasImage: Boolean,
        val mediaBackground: CssColor.Rgba?, val imageBorder: CssColor.Rgba?,
    )

    fun waitForTable(timeoutMs: Number): Boolean = appears(table(), timeoutMs)

    fun waitForRows(timeoutMs: Number): Boolean = appears(rowLocators().first(), timeoutMs)

    fun export(): ControlState? = stateOf(exportButton())

    fun exportHasDownloadIcon(): Boolean = exportButton().locator("svg.lucide-download").isVisible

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

    /** Tên lớp icon trong ô, ví dụ `lucide-video`. */
    fun iconNames(row: Row, column: String): List<String> = (cell(row, column).locator("svg").evaluateAll(
        "icons => icons.map(i => [...i.classList].filter(c => c.startsWith('lucide-')).at(-1) || '')",
    ) as List<*>).map(Any?::toString)

    fun iconColor(row: Row, column: String): CssColor.Rgba? =
        cell(row, column).locator("svg").first().takeIf { it.isVisible }?.let { colorOf(it, "color") }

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

    private fun logPanel(): Locator = table().locator("xpath=ancestor::*[.//button[contains(., 'Export') or contains(., 'Xuất')]][1]")

    protected fun exportButton(): Locator = content().button(exactly("Export", "Xuất"))

    protected fun table(): Locator = content().getByRole(AriaRole.TABLE).first()

    private fun headerCells(): Locator = table().getByRole(AriaRole.COLUMNHEADER)

    private fun rowLocators(): Locator = table().locator("tbody tr:has(td:nth-child(5)):visible")

    protected fun cell(row: Row, column: String): Locator =
        rowLocators().nth(row.index).locator("td").nth(row.cells.keys.indexOf(column))

    protected fun eye(row: Row): Locator = cell(row, evidenceColumn).locator("svg.lucide-eye").first()

    private fun nextPage(): Locator = content().button(exactly("Next", "Trang sau", "Sau")).first()

    protected fun viewer(): Locator = page.locator("[role=dialog]:visible, div.fixed.inset-0:visible").last()

    private fun downloadButton(): Locator = viewer().locator("button:has(svg.lucide-download), a:has(svg.lucide-download)")
}
