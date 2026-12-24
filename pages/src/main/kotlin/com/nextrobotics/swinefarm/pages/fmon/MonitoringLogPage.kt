package com.nextrobotics.swinefarm.pages.fmon

import com.microsoft.playwright.options.SelectOption
import com.nextrobotics.swinefarm.pages.common.AccessLogPage

class MonitoringLogPage : AccessLogPage(null) {
    override val evidenceColumn = "EVIDENCE"
    private fun header() = table().locator("xpath=ancestor::*[.//button[contains(.,'Export')]][1]")
    private fun title() = header().getByText(exactly(MonitoringPage.LOG)).first()
    private fun badgeNode() = title().locator("xpath=..").getByText(Regex("^[0-9,]+$").toPattern()).first()
    fun badge() = badgeNode().takeIf { it.isVisible }?.innerText()?.replace(",", "")?.toIntOrNull()
    fun bold() = title().evaluate("e=>+getComputedStyle(e).fontWeight>=600") == true
    fun icon() = colorOf(title().locator("xpath=..").locator("svg").first(), "color")
    fun dot() = colorOf(header().getByText(exactly("Receiving")).locator("xpath=..").locator("span.rounded-full").first(), "background-color")
    fun exportOnRight() = exportButton().boundingBox().let { it.x + it.width > header().boundingBox().x + header().boundingBox().width * .8 }
    fun badgePaint() = paintOf(badgeNode())
    fun receiving() = colorOf(header().getByText(exactly("Receiving")), "color")
    fun noSubtitle() = header().locator("p:visible").all().none { it.boundingBox().y < table().boundingBox().y }
    fun outlined() = isOutlined(exportButton())
    private fun date() = header().locator("input[type=date]")
    fun day() = date().inputValue()
    fun changeDate(day: String) = typeDate(date(), day)
    private fun select(name: String) = fieldControl(header(), label(name))
    fun choose(name: String, text: String) = select(name).selectOption(SelectOption().setLabel(text))
    fun selected(name: String) = shownValue(select(name))
    fun style(row: Row, column: String) = cellStyle(cell(row, column))
    fun hasEye(row: Row) = eye(row).isVisible
    fun lockedEye(row: Row) = eye(row).isVisible && eye(row).evaluate(
        """e=>{let b=e.closest('button'); return !!b && (b.disabled||b.ariaDisabled=='true') && +getComputedStyle(b).opacity<1}"""
    ) == true
    fun tryEye(row: Row) = press(eye(row).locator("xpath=ancestor::button[1]"))
    fun viewerVisible() = viewer().isVisible
    fun fits() = viewer().evaluate("""e=>{let b=e.getBoundingClientRect();return b.left>=0&&b.top>=0&&b.right<=innerWidth&&b.bottom<=innerHeight}""") == true
    fun scrollOffset() = table().evaluate(
        """t=>{for(let p=t.parentElement;p&&p!==document.body;p=p.parentElement)
            if(/auto|scroll/.test(getComputedStyle(p).overflowX))return p.scrollLeft;return 0}"""
    ) as Number

    companion object {
        val COLUMNS = "TIME PERSON TYPE CAMERA GATE RESULT REASON EVIDENCE".split(" ")
    }
}
