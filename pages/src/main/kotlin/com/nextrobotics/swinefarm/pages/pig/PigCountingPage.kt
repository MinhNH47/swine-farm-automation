package com.nextrobotics.swinefarm.pages.pig

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.options.AriaRole
import com.nextrobotics.swinefarm.core.base.BasePage
import com.nextrobotics.swinefarm.core.utils.TextMatch
import com.nextrobotics.swinefarm.pages.face.DrawnZone
import com.nextrobotics.swinefarm.pages.face.drawnZone
import java.util.regex.Pattern

class PigCountingPage(tab: Page? = null) : BasePage(tab) {
    private fun label(name: String) = page.getByText(name, Page.GetByTextOptions().setExact(true)).first()
    private fun button(name: String) = page.getByRole(AriaRole.BUTTON, Page.GetByRoleOptions().setName(name).setExact(true))
    private fun field(name: String) = page.getByLabel(Pattern.compile("^" + TextMatch.escape(name) + "$"))
    private fun icon(item: Locator) = item.locator("svg").first()
    private fun parent(item: Locator) = item.locator("..")
    private fun card(name: String) = label(name).locator("xpath=ancestor::*[.//*[local-name()='svg']][1]")
    private fun metric(name: String) = card(name).getByText(Pattern.compile("^[0-9,]+$")).first()
    private fun dialog() = page.getByRole(AriaRole.DIALOG)
    private fun confirm() = dialog().getByRole(AriaRole.BUTTON).last()

    private fun stream() = page.locator("video:visible").first()
    private fun overlay() = page.locator("svg polygon:visible").first()
    fun videoFrame(): Double? = stream().takeIf { it.isVisible }?.evaluate(
        "video => video.readyState >= 2 && video.videoWidth > 0 && !video.paused ? video.currentTime : null",
    )?.let { (it as Number).toDouble() }

    fun hasRegionOutline(): Boolean = overlay().isVisible

    fun showsNotice(text: String): Boolean = page.locator("[role=alert], [role=status]")
        .getByText(text, Locator.GetByTextOptions().setExact(true)).first().isVisible

    fun streamColor() = effectiveBackground(stream())
    fun regionStroke() = colorOf(overlay(), "stroke")
    fun dashed() = overlay().evaluate("""e => {
        const s = getComputedStyle(e)
        return parseFloat(s.strokeWidth)>0 && s.strokeDasharray.split(/[ ,]+/).some(v => parseFloat(v)>0)
    }""") as Boolean
    fun tagOpacity(name: String) = (label(name).evaluate("e => Number(getComputedStyle(e).opacity)") as Number).toDouble()
    fun cameraInCorner(camera: String): Boolean {
        val frame = boxOf(stream()) ?: return false
        val code = boxOf(label(camera)) ?: return false
        return code.x >= frame.x && code.x + code.width <= frame.x + frame.width / 2 &&
            code.y >= frame.y + frame.height / 2 && code.y + code.height <= frame.y + frame.height
    }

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
    fun buttonIcon(name: String, css: String) = button(name).locator(css).first().isVisible
    fun cardIcon(name: String, css: String) = card(name).locator(css).first().isVisible
    fun outlined(name: String) = button(name).evaluate("""e => ['Top','Bottom','Left','Right'].every(side =>
        parseFloat(getComputedStyle(e)['border'+side+'Width']) > 0)""") as Boolean
    fun underline() = label(SECTION).evaluate("e => parseFloat(getComputedStyle(e).borderBottomWidth)>0") as Boolean
    fun boxCount() = parent(card(BOXES.first())).locator("xpath=./*").all().count { it.isVisible }
    fun tabNames() = parent(button(SECTION)).locator("button:visible").allInnerTexts().map(String::trim)
    fun chipNames() = parent(label(CHIPS.first())).locator("xpath=./*[local-name()!='svg']").all()
        .filter { it.isVisible }.map { it.innerText().trim() }.filterNot { it.isEmpty() || it == "→" }
    fun fieldVisible(name: String) = field(name).isVisible
    fun requiredMark(name: String) = field(name).evaluate("""e => Array.from(e.labels || []).some(l =>
        l.innerText.includes('*') || getComputedStyle(l,'::after').content.includes('*'))""") as Boolean
    fun setupSelects() = field(ZONE).locator("xpath=ancestor::*[.//button[normalize-space()='Start']][1]")
        .locator("select:visible,[role=combobox]:visible").count()
    fun fieldMessage(name: String, expected: String) = field(name).evaluate("""(e,message) => {
        const links = ['aria-errormessage','aria-describedby'].flatMap(a =>
            (e.getAttribute(a)||'').split(' ').map(id=>document.getElementById(id)))
        return e.validationMessage===message || [...links,...e.parentElement.children].some(n =>
            n && n.getClientRects().length && n.innerText.trim()===message)
    }""", expected) as Boolean
    fun tryDisabled(name: String) {
        val target = button(name)
        target.scrollIntoViewIfNeeded()
        val box = requireNotNull(boxOf(target))
        page.mouse().click(box.x + box.width / 2, box.y + box.height / 2)
    }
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

    fun choose(name: String, value: String) = field(name).selectOption(com.microsoft.playwright.options.SelectOption().setLabel(value))
    fun options(name: String) = field(name).locator("option").allTextContents().map(String::trim).filter(String::isNotBlank)
    fun selected(name: String) = field(name).locator("option:checked").innerText().trim()
    fun value(name: String) = field(name).inputValue()
    fun count() = parent(label("AI Count")).getByText(Pattern.compile("^[0-9,]+$")).first()
        .innerText().trim().takeIf { COUNT.matches(it) }?.replace(",", "")?.toIntOrNull()

    private fun resultPanel() = label("Difference").locator(
        "xpath=ancestor::*[.//*[normalize-space()='Duration'] and .//*[normalize-space()='AI Count']][1]")

    private fun resultCell(key: String) = resultPanel().getByText(key, Locator.GetByTextOptions().setExact(true))
        .locator("xpath=following-sibling::*[1]")

    fun resultValue(key: String) = resultCell(key).innerText().trim()
    fun resultX(key: String) = resultCell(key).boundingBox()?.x
    fun differenceColor() = colorOf(resultCell("Difference"), "color")
    fun resultTickColor() = colorOf(resultPanel().locator("svg.lucide-circle-check, svg.lucide-circle-check-big").first(), "color")
    fun showsConfidence() = resultPanel().innerText().contains("confidence", ignoreCase = true)

    fun countStaysReadOnly(): Boolean {
        val number = resultCell("AI Count")
        val before = number.innerText()
        number.click()
        return number.isVisible && number.innerText() == before &&
            !parent(number).locator("input:enabled:not([readonly]):visible, [contenteditable=true]:visible, [role=spinbutton]:visible").first().isVisible &&
            !dialogOpen()
    }

    private fun dialogIcon() = icon(dialog())
    private fun summary(camera: String) = dialog().getByText(camera).first()
        .locator("xpath=ancestor-or-self::*[contains(@class,'border')][1]")
    fun centered() = dialog().evaluate("""e => {
        const b=e.getBoundingClientRect()
        return Math.abs(b.x+b.width/2-innerWidth/2)<=2 && Math.abs(b.y+b.height/2-innerHeight/2)<=2
    }""") as Boolean
    fun dialogTitle() = dialog().getByRole(AriaRole.HEADING).first().innerText().trim()
    fun dialogIconColors() = colorOf(dialogIcon(), "color") to effectiveBackground(parent(dialogIcon()))
    fun dialogIconRound() = parent(dialogIcon()).evaluate("""e => {
        const r = getComputedStyle(e).borderTopLeftRadius
        return e.clientHeight===e.clientWidth && parseFloat(r)>=(r.endsWith('%')?50:e.clientWidth/2)
    }""") as Boolean
    fun warningIcon() = dialog().locator("svg.lucide-triangle-alert, svg.lucide-alert-triangle").first().isVisible
    fun summaryText(camera: String) = summary(camera).innerText().trim()
    fun summaryColor(camera: String, prop: String) = colorOf(summary(camera), prop)
    fun boldCode(code: String) = dialog().getByText(code, Locator.GetByTextOptions().setExact(true)).all().any {
        it.evaluate("""e => Number(getComputedStyle(e).fontWeight)>=600 &&
            /mono/i.test(getComputedStyle(e).fontFamily)""") as Boolean
    }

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
    private fun polygon() = dialog().locator("polygon").first()
    private fun vertex() = polygon().locator("..").locator("circle").first()
    fun regionSize() = (polygon().evaluate("p => p.points.numberOfItems") as Number).toInt()
    fun selectedText(name: String) = field(name).evaluate("e => e.selectedOptions?.[0]?.textContent?.trim() ?? e.value") as String
    fun roiColors() = listOf(colorOf(polygon(), "stroke"),
        colorOf(vertex(), "fill"))
    fun vertices() = polygon().getAttribute("points")
    fun drawnZone(): DrawnZone? = polygon().takeIf { it.isVisible }?.drawnZone()

    /** true khi hộp có khung hình (ảnh, video hoặc canvas) và khung hình đã tải xong. */
    fun dialogPhotoLoaded() = dialog().evaluate("""e => {
        const media = [...e.querySelectorAll('img, video, canvas')];
        return media.length > 0 && media.every(m => m.tagName === 'IMG' ? m.complete && m.naturalWidth > 0 : m.tagName !== 'VIDEO' || m.readyState >= 2);
    }""") as Boolean
    fun dragVertex() {
        val b = boxOf(vertex()) ?: return
        page.mouse().move(b.x + b.width / 2, b.y + b.height / 2)
        page.mouse().down()
        try {
            page.mouse().move(b.x + b.width / 2 + 12, b.y + b.height / 2 + 8)
        } finally {
            page.mouse().up()
        }
    }

    companion object {
        val COUNT = Regex("""(?:0|[1-9][0-9]*|[1-9][0-9]{0,2}(?:,[0-9]{3})+)""")
        const val PIG_ICON = "svg.lucide-piggy-bank, svg[data-icon=pig], svg[aria-label=Pig]"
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
