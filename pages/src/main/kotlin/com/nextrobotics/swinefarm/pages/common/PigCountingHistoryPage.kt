package com.nextrobotics.swinefarm.pages.common

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.options.AriaRole
import com.nextrobotics.swinefarm.core.base.BasePage

class PigCountingHistoryPage : BasePage() {
    fun openHistory() {
        page.getByRole(AriaRole.BUTTON, Page.GetByRoleOptions().setName(HISTORY).setExact(true)).click()
    }

    fun rows(): List<List<String>> =
        table().getByRole(AriaRole.ROW).all().mapNotNull { row ->
            row.getByRole(AriaRole.CELL).allInnerTexts().map(String::trim).takeIf(List<String>::isNotEmpty)
        }

    fun waitForTable(): Boolean = appears(table())

    private fun table(): Locator = page.getByRole(AriaRole.TABLE)

    companion object {
        private const val HISTORY = "Counting History"
    }
}
