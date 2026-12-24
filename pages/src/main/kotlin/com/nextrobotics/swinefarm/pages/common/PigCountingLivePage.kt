package com.nextrobotics.swinefarm.pages.common

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.options.AriaRole
import com.microsoft.playwright.options.SelectOption
import com.nextrobotics.swinefarm.core.base.BasePage

class PigCountingLivePage(tab: Page) : BasePage(tab) {
    fun selectScope(zone: String, id: String, name: String): Boolean {
        val zoneControl = selectWithOption(OPTION_LABEL, zone)
        if (zoneControl == null || !zoneControl.isVisible) return false
        zoneControl.selectOption(SelectOption().setLabel(zone))
        if (!waitUntil { selectWithOption(OPTION_VALUE, id)?.isVisible == true || selectWithOption(OPTION_LABEL, name)?.isVisible == true }) return false
        val byId = selectWithOption(OPTION_VALUE, id)
        val cameraControl = byId ?: selectWithOption(OPTION_LABEL, name) ?: return false
        cameraControl.selectOption(if (byId != null) SelectOption().setValue(id) else SelectOption().setLabel(name))
        return zoneControl.evaluate(SELECTED_LABEL) == zone &&
            if (byId != null) cameraControl.evaluate("e => e.value") == id else cameraControl.evaluate(SELECTED_LABEL) == name
    }

    fun openReset(): Boolean {
        val button = page.getByRole(AriaRole.BUTTON, Page.GetByRoleOptions().setName(RESET).setExact(true))
        if (!button.isVisible) return false
        button.click()
        return appears(resetDialog())
    }

    fun confirmReset(batch: String, confirmLabel: String): Boolean {
        val dialog = resetDialog()
        val field = dialog.getByRole(AriaRole.TEXTBOX)
        val confirm = dialog.getByRole(AriaRole.BUTTON, Locator.GetByRoleOptions().setName(confirmLabel).setExact(true))
        if (!field.isVisible || !confirm.isVisible) return false
        field.fill(batch)
        if (!confirm.isEnabled) return false
        confirm.click()
        return waitUntil { !dialog.isVisible }
    }

    private fun resetDialog(): Locator = page.getByRole(AriaRole.DIALOG).or(page.getByRole(AriaRole.ALERTDIALOG))

    private fun selectWithOption(attribute: String, value: String): Locator? {
        val options = page.locator("select").all().filter { select ->
            select.evaluate(
                "(e, args) => [...e.options].some(o => (args[0] === 'value' ? o.value : o.textContent.trim()) === args[1])",
                listOf(attribute, value),
            ) == true
        }
        return options.singleOrNull()
    }

    companion object {
        const val PATH = "/applications/pig-counting"
        private const val RESET = "Reset"
        private const val OPTION_LABEL = "label"
        private const val OPTION_VALUE = "value"
        private const val SELECTED_LABEL = "e => e.selectedOptions[0]?.textContent.trim()"
    }
}
