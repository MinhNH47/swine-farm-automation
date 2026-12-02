package com.nextrobotics.swinefarm.pages.common

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.options.AriaRole
import com.nextrobotics.swinefarm.core.base.BasePage
import java.util.regex.Pattern

class EventBellPage : BasePage() {
    fun open(): Boolean {
        LayoutPage().clickBell()
        return appears(panel())
    }

    fun isOpen(): Boolean = panel().isVisible

    fun eventTime(detection: String): RenderedEventTime? =
        readEventTime(panel().getByText(detection, Locator.GetByTextOptions().setExact(true)).first())

    private fun panel(): Locator {
        val title = page.getByText(LayoutPage.BELL_NAME)
        val viewAll = page.getByRole(AriaRole.BUTTON, Page.GetByRoleOptions().setName(VIEW_ALL))
            .or(page.getByRole(AriaRole.LINK, Page.GetByRoleOptions().setName(VIEW_ALL)))
        return page.locator("div").filter(Locator.FilterOptions().setHas(title))
            .filter(Locator.FilterOptions().setHas(viewAll)).last()
    }

    companion object {
        private val VIEW_ALL = Pattern.compile("^(View All Events|Xem tất cả sự kiện)$", Pattern.CASE_INSENSITIVE)
    }
}
