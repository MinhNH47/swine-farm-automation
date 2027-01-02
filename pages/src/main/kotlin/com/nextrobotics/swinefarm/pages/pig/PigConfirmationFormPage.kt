package com.nextrobotics.swinefarm.pages.pig

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.options.AriaRole
import com.nextrobotics.swinefarm.core.base.BasePage

/** Hộp biểu mẫu xác nhận, theo nhãn và trường do dev cung cấp cho phiên bản nghiệm thu. */
class PigConfirmationFormPage(tab: Page? = null) : BasePage(tab) {
    fun isOpen() = dialog().isVisible

    fun value(selector: String): String? {
        val control = field(selector)
        if (control.count() != 1 || !control.isVisible) return null
        return control.evaluate("e => 'value' in e ? String(e.value).trim() : e.innerText.trim()") as String?
    }

    fun tryReplaceNumber(selector: String, replacement: String): Boolean {
        val control = field(selector)
        val previous = value(selector) ?: return false
        if (previous == replacement) return false
        val writable = control.evaluate("""e => e.isContentEditable || e.matches('input:not([readonly]):enabled, textarea:not([readonly]):enabled')""") == true
        control.click(Locator.ClickOptions().setForce(true))
        if (control.evaluate("e => e === document.activeElement") == true) {
            control.press("ControlOrMeta+A")
            page.keyboard().type(replacement)
        }
        return !writable && value(selector) == previous
    }

    fun fill(selector: String, text: String) = field(selector).fill(text)

    fun click(name: String) = dialog().getByRole(AriaRole.BUTTON,
        Locator.GetByRoleOptions().setName(name).setExact(true)).click()

    fun layout(selector: String) = dialog().locator(selector).all()
        .filter { it.isVisible }.map { it.innerText().trim() }.filter(String::isNotBlank)

    private fun field(selector: String) = dialog().locator(selector)

    private fun dialog() = page.getByRole(AriaRole.DIALOG)
}
