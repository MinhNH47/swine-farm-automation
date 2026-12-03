package com.nextrobotics.swinefarm.pages.common

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.options.AriaRole
import com.nextrobotics.swinefarm.core.base.BasePage

class DashboardPage : BasePage() {
    fun metricValues(labels: List<String>): List<String?> = labels.map { label ->
        val text = page.getByText(label, Page.GetByTextOptions().setExact(true)).first()
        if (!text.isVisible) null else text.evaluate(
            """e => {
                for (let p = e.parentElement, i = 0; p && i < 3; p = p.parentElement, i++) {
                    const number = p.innerText.split(/\n/).map(s => s.trim()).find(s => /^\d[\d,.%]*(?:\s*\/\s*\d[\d,.]*)?$/.test(s));
                    if (number) return number;
                }
                return null;
            }""",
        ) as String?
    }

    fun metricLayoutFits(labels: List<String>): Boolean = labels.all { label ->
        val text = page.getByText(label, Page.GetByTextOptions().setExact(true)).first()
        text.isVisible && text.evaluate(METRIC_TEXT_FITS) == true
    }

    fun chartDates(title: String): List<String> =
        chart(title).locator(".recharts-xAxis text").allTextContents().filter(DATE_TICK::matches)

    fun chartPercentages(title: String): List<String> =
        PERCENT.findAll(chart(title).innerText()).map { it.value }.toList()

    private fun chart(title: String): Locator =
        page.getByText(title, Page.GetByTextOptions().setExact(true)).first().locator("xpath=../..")
    fun liveTime(detection: String): List<String> {
        val section = page.getByRole(AriaRole.HEADING, Page.GetByRoleOptions().setName(LIVE_TITLE).setExact(true))
            .locator("xpath=../..")
        return readEventTime(section.getByText(detection, Locator.GetByTextOptions().setExact(true)).first())?.lines.orEmpty()
    }

    companion object {
        const val PATH = "/"
        const val LIVE_TITLE = "Critical Events — Live"
        private val DATE_TICK = Regex("""\d{2}/\d{2}""")
        private val PERCENT = Regex("""\d+(?:[.,]\d+)?\s*%""")
        private const val METRIC_TEXT_FITS = """e => {
            const card = e.closest('[class*=rounded]') || e.parentElement;
            const bounds = card.getBoundingClientRect();
            const range = document.createRange(); range.selectNodeContents(e);
            const label = [...range.getClientRects()].filter(r => r.width && r.height);
            const value = [...card.querySelectorAll('p, span, div')].find(x => x !== e && !x.children.length && /^\d/.test(x.innerText.trim()));
            const v = value?.getBoundingClientRect();
            return label.length > 0 && label.every(r => r.left >= bounds.left - 1 && r.right <= bounds.right + 1 &&
                r.top >= bounds.top - 1 && r.bottom <= bounds.bottom + 1 &&
                (!v || r.bottom <= v.top + 1 || r.top >= v.bottom - 1 || r.right <= v.left + 1 || r.left >= v.right - 1));
        }"""
    }
}
