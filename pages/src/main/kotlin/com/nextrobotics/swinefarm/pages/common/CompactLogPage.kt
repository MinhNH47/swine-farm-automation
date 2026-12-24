package com.nextrobotics.swinefarm.pages.common

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.options.SelectOption
import com.nextrobotics.swinefarm.core.utils.CssColor

/** Nhật ký có icon, tiêu đề "Access Log", ô tổng dòng và nút Export trên cùng một đầu bảng. */
abstract class CompactLogPage(tab: Page?) : AccessLogPage(tab) {

    /** Số ở ô tổng dòng; null khi chưa hiện. */
    fun badge(): Int? = badgeNode().takeIf { it.isVisible }?.innerText()?.replace(",", "")?.toIntOrNull()

    fun badgePaint(): Paint = paintOf(badgeNode())

    fun icon(): CssColor.Rgba = colorOf(titleIcon(), "color")

    fun exportOnRight(): Boolean =
        exportButton().boundingBox().let { it.x + it.width > header().boundingBox().x + header().boundingBox().width * .8 }

    fun outlined(): Boolean = isOutlined(exportButton())

    fun choose(name: String, text: String) = select(name).selectOption(SelectOption().setLabel(text))

    fun selected(name: String): String = shownValue(select(name))

    fun style(row: Row, column: String): CellStyle? = cellStyle(cell(row, column))

    fun hasEye(row: Row): Boolean = eye(row).isVisible

    fun lockedEye(row: Row): Boolean = eye(row).isVisible && eye(row).evaluate(
        """e=>{let b=e.closest('button'); return !!b && (b.disabled||b.ariaDisabled=='true') && +getComputedStyle(b).opacity<1}""",
    ) == true

    fun viewerVisible(): Boolean = viewer().isVisible

    /** Hộp bằng chứng nằm trọn trong màn hình. */
    fun fits(): Boolean = viewer().evaluate(
        """e=>{let b=e.getBoundingClientRect();return b.left>=0&&b.top>=0&&b.right<=innerWidth&&b.bottom<=innerHeight}""",
    ) == true

    fun scrollOffset(): Number = table().evaluate(
        """t=>{for(let p=t.parentElement;p&&p!==document.body;p=p.parentElement)
            if(/auto|scroll/.test(getComputedStyle(p).overflowX))return p.scrollLeft;return 0}""",
    ) as Number

    protected fun header(): Locator = table().locator("xpath=ancestor::*[.//button[contains(.,'Export')]][1]")

    protected fun title(): Locator = header().getByText(exactly(LOG)).first()

    protected fun titleIcon(): Locator = title().locator("xpath=..").locator("svg").first()

    private fun badgeNode(): Locator = title().locator("xpath=..").getByText(Regex("^[0-9,]+$").toPattern()).first()

    private fun select(name: String): Locator = fieldControl(header(), label(name))

    companion object {
        const val LOG = "Access Log"
    }
}
