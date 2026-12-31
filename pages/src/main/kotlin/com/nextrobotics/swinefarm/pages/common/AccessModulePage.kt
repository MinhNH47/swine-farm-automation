package com.nextrobotics.swinefarm.pages.common

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.options.AriaRole
import com.microsoft.playwright.options.BoundingBox
import com.nextrobotics.swinefarm.core.utils.CssColor
import java.util.regex.Pattern

/** Đầu trang, hàng box và thanh tab của các trang kiểm soát ra/vào. */
abstract class AccessModulePage(tab: Page?) : PanelPage(tab) {

    data class TabState(val text: String, val color: CssColor.Rgba, val underline: CssColor.Rgba)
    data class BoxState(
        val value: Int?, val color: CssColor.Rgba, val iconColor: CssColor.Rgba, val iconBackground: CssColor.Rgba,
        val iconOnRight: Boolean, val iconOnTop: Boolean, val labelColor: CssColor.Rgba, val position: BoundingBox?,
    )

    /** Icon cạnh tiêu đề trang. */
    data class TitleIcon(val color: CssColor.Rgba, val beforeTitle: Boolean)

    fun waitForTitle(title: String, timeoutMs: Number): Boolean =
        appears(page.getByRole(AriaRole.HEADING, Page.GetByRoleOptions().setLevel(1).setName(title).setExact(true)), timeoutMs)

    fun titleHasIcon(): Boolean = heading().locator("xpath=..").locator("svg, img").first().isVisible

    fun subtitle(): String = heading().locator("xpath=following-sibling::p[1]").innerText().trim()

    fun tabs(): List<TabState> = tabButtons().all().map {
        TabState(it.innerText().trim(), colorOf(it, "color"), colorOf(it, "border-bottom-color"))
    }

    protected fun openTab(name: Pattern) = tabButtons().filter(Locator.FilterOptions().setHasText(name)).click()

    /** null khi box chưa có số. */
    protected fun boxValue(name: String): Int? = readMetricValue(boxLabel(name))?.filter(Char::isDigit)?.toIntOrNull()

    protected fun boxState(name: String): BoxState? {
        val label = boxLabel(name)
        if (!label.isVisible) return null
        val card = label.locator("xpath=ancestor::*[contains(@class,'rounded')][1]")
        val shown = readMetricValue(label) ?: return null
        val value = card.getByText(shown, Locator.GetByTextOptions().setExact(true)).first()
        val icon = card.locator("svg").first()
        if (!icon.isVisible) return null
        val iconBox = boxOf(icon)
        val labelBox = boxOf(label)
        return BoxState(
            shown.filter(Char::isDigit).toIntOrNull(), colorOf(value, "color"), colorOf(icon, "color"), effectiveBackground(icon),
            iconBox != null && labelBox != null && iconBox.x > labelBox.x,
            iconBox != null && labelBox != null && iconBox.y + iconBox.height <= labelBox.y + 1,
            colorOf(label, "color"), boxOf(card),
        )
    }

    /** Chữ đang hiện trong trang, không gồm sidebar. */
    fun shownText(): String = content().innerText()

    /** Tìm trên cả trang vì thông báo và hộp thoại có thể nằm ngoài khối nội dung. */
    fun shows(text: String): Boolean = page.getByText(exactly(text)).filter(visible()).first().isVisible

    fun hasButtonNamed(name: String): Boolean = content().button(exactly(name)).first().isVisible

    /** Nhãn của các ô nhập đang hiện. */
    fun fieldLabels(): List<String> = content().locator("label:visible").allInnerTexts().map { it.trim().trimEnd('*').trim() }

    /** Nhãn của mọi box theo thứ tự trên trang; box không có nhãn trong [known] trả chuỗi rỗng. */
    protected fun boxLabels(known: List<String>): List<String> = (boxLabel(known.first()).evaluate(
        "e => Array.from(e.closest('[class*=rounded]').parentElement.children).filter(c => c.offsetWidth).map(c => c.innerText.trim())",
    ) as List<*>).map { it.toString().lineSequence().firstOrNull { line -> line in known }.orEmpty() }

    /** Icon có lớp bắt đầu bằng [name] trong khối tiêu đề; null khi không hiện. */
    protected fun titleIcon(name: String): TitleIcon? {
        val icon = heading().locator("xpath=..").locator("svg[class*='$name']").first()
        val position = shownBox(icon) ?: return null
        return TitleIcon(colorOf(icon, "color"), position.x + position.width <= (shownBox(heading())?.x ?: 0.0) + 1)
    }

    protected fun heading(): Locator = page.getByRole(AriaRole.HEADING, Page.GetByRoleOptions().setLevel(1)).first()

    private fun tabButtons(): Locator = content().locator("button.border-b-2:visible")

    private fun boxLabel(name: String): Locator = content().getByText(exactly(name)).first()
}
