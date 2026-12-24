package com.nextrobotics.swinefarm.pages.pig

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.options.AriaRole
import com.nextrobotics.swinefarm.core.base.BasePage
import com.nextrobotics.swinefarm.core.utils.TextMatch
import java.util.regex.Pattern

class PigCountingPage : BasePage() {
    private fun label(name: String) = page.getByText(name, Page.GetByTextOptions().setExact(true)).first()
    private fun button(name: String) = page.getByRole(AriaRole.BUTTON, Page.GetByRoleOptions().setName(name).setExact(true))
    private fun field(name: String) = page.getByLabel(Pattern.compile("^" + TextMatch.escape(name) + "$"))
    private fun icon(item: Locator) = item.locator("svg").first()
    private fun parent(item: Locator) = item.locator("..")
    private fun card(name: String) = label(name).locator("xpath=ancestor::*[.//svg][1]")
    private fun metric(name: String) = card(name).getByText(Pattern.compile("^[0-9,]+$")).first()
    private fun dialog() = page.getByRole(AriaRole.DIALOG)
    private fun confirm() = dialog().getByRole(AriaRole.BUTTON).last()

    fun origin() = page.evaluate("location.origin") as String
    fun visible(name: String) = label(name).isVisible
    fun position(name: String) = boxOf(label(name))
    fun iconPosition(name: String) = boxOf(icon(card(name)))
    fun iconColor(name: String) = colorOf(icon(card(name)), "color")
    fun tileColor(name: String) = effectiveBackground(parent(icon(card(name))))
    fun numberColor(name: String) = colorOf(metric(name), "color")
    fun values() = BOXES.map { metric(it).innerText().trim() }
    fun textStyle(name: String, prop: String) = colorOf(label(name), prop)
    fun buttonColor(name: String) = colorOf(button(name), "background-color")
    fun buttonIcon(name: String) = icon(button(name)).isVisible
    fun press(name: String) = button(name).click()
    fun enabled(name: String) = button(name).isVisible && button(name).isEnabled
    fun locked(name: String) = button(name).isVisible && button(name).isDisabled
    fun touchChip(name: String) = label(name).click()
    fun headerText() = parent(parent(label(TITLE))).innerText()
    fun fieldLocked(name: String) = field(name).isVisible && field(name).isDisabled
    fun attribute(name: String, attribute: String) = field(name).getAttribute(attribute)
    fun fill(name: String, value: String) = field(name).fill(value)
    fun typeNumber(raw: String) {
        field(EXPECTED).fill("")
        field(EXPECTED).pressSequentially(raw)
    }
    fun invalid(name: String) = field(name).evaluate("""e => e.matches(':invalid,[aria-invalid=true]') ||
        null != e.parentElement.querySelector('[role=alert]')""") as Boolean

    fun choose(name: String, value: String) = field(name).selectOption(com.microsoft.playwright.options.SelectOption().setLabel(value))
    fun options(name: String) = field(name).locator("option").allTextContents().map(String::trim).filter(String::isNotBlank)
    fun selected(name: String) = field(name).locator("option:checked").innerText().trim()
    fun value(name: String) = field(name).inputValue()
    fun count() = parent(label("AI Count")).getByText(Pattern.compile("^[0-9,]+$")).first()
        .innerText().trim().takeIf { COUNT.matches(it) }?.replace(",", "")?.toIntOrNull()
    fun dialogOpen() = dialog().isVisible
    fun dialogText() = dialog().innerText()
    fun typeCode(code: String) = dialog().getByRole(AriaRole.TEXTBOX).fill(code)
    fun canConfirm() = confirm().isEnabled
    fun confirmColor() = colorOf(confirm(), "background-color")
    fun confirmLabel() = confirm().innerText().trim()
    fun accept() = confirm().click()
    fun dialogFits() = dialog().evaluate("""e => {
        const r=e.getBoundingClientRect()
        return r.left>=0 && r.top>=0 && r.right<=innerWidth && r.bottom<=innerHeight
    }""") as Boolean
    fun roiColors() = listOf(colorOf(dialog().locator("polygon").first(), "stroke"),
        colorOf(dialog().locator("circle").first(), "fill"))
    fun vertices() = dialog().locator("polygon").first().getAttribute("points")
    fun dragVertex() {
        val b = boxOf(dialog().locator("circle").first()) ?: return
        page.mouse().move(b.x + b.width / 2, b.y + b.height / 2)
        page.mouse().down()
        try {
            page.mouse().move(b.x + b.width / 2 + 12, b.y + b.height / 2 + 8)
        } finally {
            page.mouse().up()
        }
    }

    companion object {
        private val COUNT = Regex("""(?:0|[1-9][0-9]*|[1-9][0-9]{0,2}(?:,[0-9]{3})+)""")
        const val PATH = "/applications/pig-counting"
        const val TITLE = "Pig Counting Application"
        const val SECTION = "Counting Section"
        const val ZONE = "Zone"
        const val CAMERA = "Camera"
        const val BATCH = "Batch ID"
        const val EXPECTED = "Expected Count"
        const val DIRECTION = "Direction"
        const val INBOUND = "Inbound"
        const val OUTBOUND = "Outbound"
        const val START = "Start"
        const val STOP = "Stop"
        const val RESET = "Reset"
        const val RUNNING = "RUNNING"
        const val LIVE = "● LIVE"
        val BOXES = listOf("Sessions Today", "Total Pigs Counted", "Discrepancy Sessions")
        val CHIPS = listOf("Select Camera", "Start Counting", "Stop Counting", "Review Results", "Save Session")
    }
}
