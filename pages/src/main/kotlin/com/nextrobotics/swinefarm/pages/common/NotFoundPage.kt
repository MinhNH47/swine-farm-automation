package com.nextrobotics.swinefarm.pages.common

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.options.AriaRole
import com.nextrobotics.swinefarm.core.base.BasePage
import java.util.regex.Pattern

class NotFoundPage : BasePage() {

    fun hasEnglishMessage(): Boolean =
        page.getByText(NOT_FOUND_MESSAGE).filter(Locator.FilterOptions().setVisible(true)).first().isVisible

    fun hasTechnicalError(): Boolean = TECHNICAL_ERROR.containsMatchIn(page.locator("body").innerText())

    fun isDashboardControlInViewport(): Boolean {
        val control = dashboardControl()
        if (!control.isVisible) return false
        return control.evaluate(
            """e => { const r = e.getBoundingClientRect();
                return r.top >= 0 && r.left >= 0 && r.right <= innerWidth && r.bottom <= innerHeight; }""",
        ) == true
    }

    fun backToDashboard() {
        dashboardControl().click()
    }

    private fun dashboardControl(): Locator =
        page.getByRole(AriaRole.BUTTON, Page.GetByRoleOptions().setName(DASHBOARD_CONTROL))
            .or(page.getByRole(AriaRole.LINK, Page.GetByRoleOptions().setName(DASHBOARD_CONTROL)))

    companion object {
        private val NOT_FOUND_MESSAGE = Pattern.compile("(?:page not found|404\\s+not found)", Pattern.CASE_INSENSITIVE)
        private val DASHBOARD_CONTROL = Pattern.compile("^(?:back to |go to |return to )?dashboard$", Pattern.CASE_INSENSITIVE)
        private val TECHNICAL_ERROR = Regex(
            """Unexpected Application Error|Hey developer|stack trace|\b(?:Type|Reference|Syntax)Error\b|^\s+at\s+[^\n]+:\d+:\d+""",
            setOf(RegexOption.IGNORE_CASE, RegexOption.MULTILINE),
        )
    }
}
