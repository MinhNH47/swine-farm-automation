package com.nextrobotics.swinefarm.pages.common

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.options.AriaRole
import com.nextrobotics.swinefarm.core.base.BasePage
import java.util.regex.Pattern

class NotFoundPage : BasePage() {

    fun hasNotFoundHeading(): Boolean = notFoundHeading().isVisible

    fun hasEnglishMessage(): Boolean =
        errorContent().getByText(ENGLISH_MESSAGE).filter(Locator.FilterOptions().setVisible(true)).first().isVisible

    fun hasTechnicalError(): Boolean = errorContent().allInnerTexts().any(TECHNICAL_ERROR::containsMatchIn)

    fun isDashboardControlInViewport(): Boolean {
        val control = dashboardControl()
        if (!control.isVisible) return false
        return control.evaluate(
            """e => { const r = e.getBoundingClientRect();
                return r.top >= 0 && r.left >= 0 && r.right <= innerWidth && r.bottom <= innerHeight; }""",
        ) == true
    }

    fun scrollToDashboardControl() {
        val control = dashboardControl()
        if (control.isVisible) control.scrollIntoViewIfNeeded()
    }

    fun isDashboardControlTappable(): Boolean = isDashboardControlInViewport() && dashboardControl().isEnabled &&
        dashboardControl().evaluate(
            """e => { const b=e.getBoundingClientRect(); const hit=document.elementFromPoint(b.left+b.width/2,b.top+b.height/2);
                return hit===e || e.contains(hit); }""",
        ) == true

    fun tapDashboard() {
        dashboardControl().tap()
    }

    fun layoutFitsHorizontally(): Boolean = errorContent().evaluate(
        """scope => {
            const nodes=[...scope.querySelectorAll("h1,h2,h3,h4,p,button,a")].filter(e=>e.getClientRects().length>0);
            const rects=nodes.map(e=>e.getBoundingClientRect());
            return rects.length>0 && rects.every((a,i)=>a.left>=-1 && a.right<=innerWidth+1 &&
                rects.slice(i+1).every(b=>Math.min(a.right,b.right)-Math.max(a.left,b.left)<=1 ||
                    Math.min(a.bottom,b.bottom)-Math.max(a.top,b.top)<=1));
        }""",
    ) == true

    fun backToDashboard() {
        dashboardControl().click()
    }

    private fun notFoundHeading(): Locator =
        page.getByRole(AriaRole.HEADING, Page.GetByRoleOptions().setName(NOT_FOUND_HEADING))
            .filter(Locator.FilterOptions().setVisible(true)).first()

    /** Khối bao quanh tiêu đề 404 và nằm bên ngoài navigation của ứng dụng. */
    private fun errorContent(): Locator =
        page.locator("body, main, [role=main], section, article, div")
            .filter(Locator.FilterOptions().setHas(notFoundHeading()))
            .filter(Locator.FilterOptions().setHasNot(page.getByRole(AriaRole.NAVIGATION)))
            .first()

    private fun dashboardControl(): Locator {
        val content = errorContent()
        return content.getByRole(AriaRole.BUTTON, Locator.GetByRoleOptions().setName(DASHBOARD_CONTROL))
            .or(content.getByRole(AriaRole.LINK, Locator.GetByRoleOptions().setName(DASHBOARD_CONTROL)))
            .filter(Locator.FilterOptions().setVisible(true)).first()
    }

    companion object {
        private val NOT_FOUND_HEADING = Pattern.compile(
            """^(?:404|(?:404\s*[-–:]?\s*)?(?:Page Not Found|Not Found|Không tìm thấy trang))$""",
            Pattern.CASE_INSENSITIVE,
        )
        private val ENGLISH_MESSAGE = Pattern.compile(
            """(?:404\s+not found|page not found|page (?:you (?:are|'re) looking for )?does not exist)""",
            Pattern.CASE_INSENSITIVE,
        )
        private val DASHBOARD_CONTROL = Pattern.compile(
            "^(?:(?:back|go|return) (?:to )?)?(?:dashboard|home)$",
            Pattern.CASE_INSENSITIVE,
        )
        private val TECHNICAL_ERROR = Regex(
            """Unexpected Application Error|Hey developer|stack trace|\b(?:Type|Reference|Syntax)Error\b|^\s+at\s+[^\n]+:\d+:\d+""",
            setOf(RegexOption.IGNORE_CASE, RegexOption.MULTILINE),
        )
    }
}
