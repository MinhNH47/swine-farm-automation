package com.nextrobotics.swinefarm.pages.ppe

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.options.AriaRole
import com.nextrobotics.swinefarm.core.utils.CssColor
import com.nextrobotics.swinefarm.pages.common.CellStyle
import com.nextrobotics.swinefarm.pages.common.CompactLogPage

/** Tab Access Log của PPE. Tên cột đọc theo chữ hoa vì CSS có thể đổi hoa thường (PB-072). */
class PpeLogPage(tab: Page? = null) : CompactLogPage(tab) {

    /** Cột cuối chứa icon mắt; TC giao dev chốt tên cột này. */
    override val evidenceColumn: String get() = headers().last()

    override fun headers(): List<String> = super.headers().map(String::uppercase)

    fun titleShown(): Boolean = title().isVisible

    /** Màu icon khiên ở đầu bảng; null khi không có khiên. */
    fun shield(): CssColor.Rgba? =
        title().locator("xpath=..").locator("svg[class*='lucide-shield']").first().takeIf { it.isVisible }?.let { colorOf(it, "color") }

    /** Có ô nhập chữ tự do phía trên bảng; ô ngày không tính. */
    fun hasSearch(): Boolean = header().locator(SEARCH).first().isVisible

    fun clickHeader(name: String) = table().getByRole(AriaRole.COLUMNHEADER).filter(Locator.FilterOptions().setHasText(exactly(name))).click()

    /** Kiểu chữ của dòng [text] trong ô [column]. */
    fun lineStyle(row: Row, column: String, text: String): CellStyle? = cellStyle(cell(row, column).getByText(exactly(text)).first())

    /** Mỗi dòng đủ ô và từng ô thẳng cột với tiêu đề. */
    fun cellsAligned(): Boolean = table().evaluate(ALIGNED) == true

    /** Kiểu chữ của dòng [text] trong hộp bằng chứng. */
    fun evidenceLineStyle(text: String): CellStyle? = cellStyle(viewer().getByText(exactly(text)).first())

    /** Chỉ có X nằm bên phải tiêu đề, cùng hàng đầu hộp. */
    fun evidenceControlsOnRight(): Boolean {
        val title = shownBox(viewer().getByRole(AriaRole.HEADING).first()) ?: return false
        val x = shownBox(viewer().locator("svg.lucide-x").first()) ?: return false
        return evidenceDownload() == null && viewer().locator("svg.lucide-download:visible, a[download]:visible").count() == 0 &&
            x.x >= title.x + title.width && x.y <= title.y + 2 * title.height
    }

    companion object {
        const val TIME = "TIME"
        const val CAMERA = "CAMERA"
        const val STATUS = "PPE STATUS"
        const val MISSING = "MISSING ITEM"
        private const val SEARCH = "input[type=search]:visible, input[type=text]:visible, input:not([type]):visible"
        private const val ALIGNED = """table => {
            const heads = [...table.querySelectorAll('thead th')].map(h => h.getBoundingClientRect());
            const rows = [...table.querySelectorAll('tbody tr')];
            return rows.length > 0 && rows.every(row => row.children.length === heads.length &&
                [...row.children].every((cell, i) => {
                    const box = cell.getBoundingClientRect();
                    return Math.abs(box.left - heads[i].left) <= 1 && Math.abs(box.right - heads[i].right) <= 1;
                }));
        }"""
    }
}
