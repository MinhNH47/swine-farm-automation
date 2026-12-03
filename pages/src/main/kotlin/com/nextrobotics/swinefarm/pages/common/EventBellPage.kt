package com.nextrobotics.swinefarm.pages.common

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.options.AriaRole
import com.nextrobotics.swinefarm.core.base.BasePage
import java.util.regex.Pattern

class EventBellPage(private val tab: Page? = null) : BasePage(tab) {
    data class Snapshot(val total: String?, val rows: List<String>)

    fun open(touch: Boolean = false): Boolean {
        toggle(touch)
        return appears(panel())
    }

    fun toggle(touch: Boolean = false) = LayoutPage(tab).clickBell(touch)

    fun hasLocalizedControls(title: String, footer: String): Boolean =
        panel().getByText(title, Locator.GetByTextOptions().setExact(true)).isVisible &&
            panel().getByText(footer, Locator.GetByTextOptions().setExact(true)).isVisible

    fun snapshot(): Snapshot {
        val total = panel().getByText(LayoutPage.BELL_NAME).first().evaluate(
            """(title, pattern) => {
                const total = new RegExp(pattern, 'i');
                for (let box = title.parentElement; box && !box.querySelector("a[href^='/events/']"); box = box.parentElement) {
                    const value = box.innerText.split('\n').map(s => s.trim()).find(s => total.test(s));
                    if (value) return value;
                }
                return null;
            }""",
            TOTAL.pattern,
        ) as String?
        val rows = eventLinks().evaluateAll(
            """links => links.map(link => new URL(link.href).pathname)""",
        ) as List<*>
        return Snapshot(total?.let { NUMBER.find(it)?.value }, rows.filterIsInstance<String>())
    }

    fun timestampRows(): List<List<String>> {
        val rows = eventLinks().evaluateAll(
            """links => links.map(link => (link.lastElementChild?.innerText || '').split('\n').map(s => s.trim()))""",
        ) as List<*>
        return rows.map { (it as List<*>).filterIsInstance<String>() }
    }

    private fun eventLinks(): Locator = panel().locator("a[href^='/events/']")

    fun hasDetection(detection: String): Boolean =
        panel().getByText(detection, Locator.GetByTextOptions().setExact(true)).first().isVisible

    fun fitsHorizontally(): Boolean = panel().isVisible && panel().evaluate(
        "e => { const r = e.getBoundingClientRect(); return r.left >= -1 && r.right <= innerWidth + 1; }",
    ) == true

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
        private val NUMBER = Regex("""\d[\d,]*\+?""")
        private val TOTAL = Regex("""^(?:total\s*:?\s*)?\d[\d,]*\+?(?:\s+(?:events?|sự kiện))?$""")
        private val VIEW_ALL = Pattern.compile("^(View All Events|Xem tất cả sự kiện)$", Pattern.CASE_INSENSITIVE)
    }
}
