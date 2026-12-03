package com.nextrobotics.swinefarm.pages.common

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.options.AriaRole
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.base.BasePage
import com.nextrobotics.swinefarm.core.utils.NetworkRecorder
import com.nextrobotics.swinefarm.core.utils.CssColor

class DashboardPage : BasePage() {
    enum class Panel(val en: String, val vi: String) {
        TREND("Event Violations — Last 7 Days", "Sự kiện vi phạm — 7 ngày qua"),
        LIVE("Critical Events — Live", "Sự kiện nghiêm trọng — Trực tiếp"),
        HEALTH("Camera Health", "Tình trạng camera"),
        PIG("Pig In / Out — Last 10 Sessions", "Heo nhập / xuất — 10 lần gần nhất"),
    }

    data class Legend(val label: String, val count: Int, val percent: String)
    data class LiveRow(val lines: List<String>, val time: List<String>, val hasIcon: Boolean, val fits: Boolean)

    fun subtitle(languageVi: Boolean = false): Boolean = exact(if (languageVi) SUBTITLE_VI else SUBTITLE).isVisible

    fun metrics(labels: List<String> = LABELS): List<String?> = labels.map { label ->
        val card = metricValueArea(label)
        if (!card.isVisible) null else card.visibleLines().takeWhile {
            it !in METRIC_NOTES
        }.joinToString(" ").takeIf(String::isNotBlank)
    }

    fun metricHasNote(label: String, note: String): Boolean =
        metricValueArea(label).getByText(note, Locator.GetByTextOptions().setExact(true)).isVisible

    fun metricBoxes(labels: List<String> = LABELS) = labels.map { boxOf(metricCard(it)) }

    fun metricLayoutFits(labels: List<String>): Boolean = labels.all { label ->
        val card = metricCard(label)
        card.isVisible && card.evaluate(TEXT_FITS) == true
    }

    fun panelBoxes(languageVi: Boolean = false) = Panel.entries.map { boxOf(panel(it, languageVi)) }

    fun panelText(panel: Panel, languageVi: Boolean = false): List<String> = panel(panel, languageVi).visibleLines()

    fun sectionHas(panel: Panel, text: String, languageVi: Boolean = false): Boolean =
        panel(panel, languageVi).getByText(text, Locator.GetByTextOptions().setExact(true)).isVisible

    fun contentText(): String = heading(TITLE).locator("xpath=../..").innerText()

    fun contentEndsAtPanels(): Boolean = panel(Panel.PIG).evaluate(
        "e => !e.parentElement.nextElementSibling && !e.nextElementSibling",
    ) == true

    fun chartDates(panel: Panel = Panel.TREND, languageVi: Boolean = false): List<String> =
        panel(panel, languageVi).locator(X_TICKS).allTextContents()

    fun panelsFit(width: Int): Boolean = panelsOutsideViewport(width).isEmpty()

    fun panelsOutsideViewport(width: Int): List<String> = Panel.entries.filter { item ->
        val section = panel(item)
        val bounds = boxOf(section)
        bounds == null || bounds.x < -1 || bounds.x + bounds.width > width + 1 ||
            section.evaluate("e => e.scrollWidth > e.clientWidth + 1") == true
    }.map { it.en }

    fun pigYTicks(): List<String> =
        panel(Panel.PIG).locator(".recharts-yAxis .recharts-cartesian-axis-tick text").allTextContents()

    fun trendLineCount(): Int = panel(Panel.TREND).locator(".recharts-line-curve").count()

    fun pigBarCount(): Int = panel(Panel.PIG).locator(BARS).count()

    fun cameraSectorCount(): Int = panel(Panel.HEALTH).locator(".recharts-pie-sector path").count()

    fun cameraTotal(languageVi: Boolean = false): Int? =
        panel(Panel.HEALTH, languageVi).getByText(CAMERA, Locator.GetByTextOptions().setExact(true))
            .locator("..").visibleLines().firstOrNull()?.toIntOrNull()

    fun cameraLegend(languageVi: Boolean = false): List<Legend> =
        panel(Panel.HEALTH, languageVi).locator(HEALTH_LABELS).all().mapNotNull { label ->
            val lines = label.locator("xpath=../..").visibleLines()
            val count = lines.firstNotNullOfOrNull { line ->
                HEALTH_COUNT.find(line)?.value?.replace(",", "")?.toIntOrNull()
            } ?: return@mapNotNull null
            val percent = lines.firstNotNullOfOrNull { PERCENT.find(it)?.value } ?: return@mapNotNull null
            Legend(label.innerText().trim(), count, percent)
        }

    fun cameraLegendColors(): List<CssColor.Rgba> =
        panel(Panel.HEALTH).locator(HEALTH_LABELS).all().map { colorOf(it.locator("xpath=preceding-sibling::*[1]"), "background-color") }

    fun cameraSectorColors(): List<CssColor.Rgba> =
        panel(Panel.HEALTH).locator(".recharts-pie-sector path").all().map { colorOf(it, "fill") }

    fun liveSubtitle(languageVi: Boolean = false): String? =
        panel(Panel.LIVE, languageVi).visibleLines().firstOrNull { LIVE_COUNT.matches(it) }

    fun liveCount(languageVi: Boolean = false): Int? =
        liveSubtitle(languageVi)?.let { LIVE_COUNT.matchEntire(it)?.groupValues?.get(1)?.toIntOrNull() }

    fun liveDotColor(): CssColor.Rgba = colorOf(heading(LIVE_TITLE).locator("xpath=preceding-sibling::*[1]"), "background-color")

    fun clickLiveDetails(languageVi: Boolean = false, touch: Boolean = false) {
        val link = panel(Panel.LIVE, languageVi).getByText(
            if (languageVi) DETAILS_VI else DETAILS,
            Locator.GetByTextOptions().setExact(true),
        )
        if (touch) link.tap() else link.click()
    }

    fun liveRows(languageVi: Boolean = false): List<List<String>> =
        panel(Panel.LIVE, languageVi).locator(LIVE_ROWS).all().map { it.visibleLines() }

    fun liveScrollable(): Boolean = liveScroll().count() == 1 && liveScroll().evaluate(
        "e => e.scrollHeight > e.clientHeight",
    ) == true

    fun scrollLiveToBottom(): Boolean = liveScroll().evaluate(
        "e => { e.scrollTop = e.scrollHeight; return e.scrollTop > 0 && e.scrollTop + e.clientHeight >= e.scrollHeight - 1; }",
    ) == true

    fun liveHasPagination(): Boolean = panel(Panel.LIVE).getByText(PAGINATION).count() > 0

    fun liveTime(detection: String): List<String> = readEventTime(liveLabel(detection))?.lines.orEmpty()

    fun liveRow(detection: String, languageVi: Boolean = false): LiveRow? {
        val label = liveLabel(detection, languageVi)
        if (!label.isVisible) return null
        val row = label.locator("xpath=ancestor::*[self::a or self::button or contains(@class,'cursor-pointer')][1]")
        if (!row.isVisible) return null
        val icon = row.locator("svg").first()
        return LiveRow(
            row.visibleLines(),
            readEventTime(label)?.lines.orEmpty(),
            icon.isVisible && icon.evaluate("(e, label) => e.getBoundingClientRect().right <= label.getBoundingClientRect().left + 1",
                label.elementHandle()) == true,
            row.evaluate(TEXT_FITS) == true,
        )
    }

    fun badgeColors(detection: String, badge: String): Pair<CssColor.Rgba, CssColor.Rgba> {
        val label = liveLabel(detection).locator("xpath=ancestor::*[self::a or self::button or contains(@class,'cursor-pointer')][1]")
            .getByText(badge, Locator.GetByTextOptions().setExact(true))
        return colorOf(label, "background-color") to colorOf(label, "color")
    }

    fun clickLiveRow(detection: String, touch: Boolean = false) {
        val label = liveLabel(detection)
        if (touch) label.tap() else label.click()
    }

    fun trendTooltip(index: Int, touch: Boolean = false): List<String> {
        val section = panel(Panel.TREND)
        val tick = section.locator(X_TICKS).nth(index)
        val chart = section.locator(".recharts-wrapper")
        chart.scrollIntoViewIfNeeded()
        val tickBox = boxOf(tick) ?: return emptyList()
        val chartBox = boxOf(chart) ?: return emptyList()
        val x = tickBox.x + tickBox.width / 2
        val y = chartBox.y + chartBox.height / 2
        if (touch) page.touchscreen().tap(x, y) else page.mouse().move(x, y)
        val tooltip = section.locator(TOOLTIP)
        return if (appears(tooltip, 1_000)) tooltip.visibleLines() else emptyList()
    }

    fun pigTooltip(index: Int, touch: Boolean = false): List<String> {
        val section = panel(Panel.PIG)
        val bar = section.locator(BARS).nth(index)
        if (touch) bar.tap() else bar.hover()
        val tooltip = section.locator(TOOLTIP)
        return if (appears(tooltip, 1_000)) tooltip.visibleLines() else emptyList()
    }

    fun reloadOverview(path: String): ApiResult {
        val response = page.waitForResponse(
            { it.request().method() == "GET" && NetworkRecorder.pathOf(it.url()) == path },
            { page.reload() },
        )
        return ApiResult(response.status(), response.text())
    }

    fun setDashboardRequestBlocked(blocked: Boolean) {
        if (blocked) page.route(DASHBOARD_ROUTE) { it.abort("blockedbyclient") } else page.unroute(DASHBOARD_ROUTE)
    }

    fun hasLoadError(): Boolean = page.getByText(LOAD_ERROR).filter(Locator.FilterOptions().setVisible(true)).count() > 0

    private fun liveLabel(detection: String, languageVi: Boolean = false): Locator =
        panel(Panel.LIVE, languageVi).getByText(detection, Locator.GetByTextOptions().setExact(true))

    private fun liveScroll(): Locator = panel(Panel.LIVE).locator("[class*='overflow-y-auto']").first()

    private fun panel(panel: Panel, languageVi: Boolean = false): Locator {
        val name = if (languageVi) panel.vi else panel.en
        return heading(name).locator("xpath=ancestor::div[contains(@class,'rounded-lg') and contains(@class,'border')][1]")
    }

    private fun metricValueArea(label: String): Locator = exact(label).locator("xpath=../div[.//h2]")

    private fun metricCard(label: String): Locator =
        exact(label).locator("xpath=ancestor::div[contains(@class,'rounded-lg')][1]")

    private fun heading(name: String): Locator =
        page.getByRole(AriaRole.HEADING, Page.GetByRoleOptions().setName(name).setExact(true))

    private fun exact(text: String): Locator = page.getByText(text, Page.GetByTextOptions().setExact(true))

    companion object {
        const val PATH = "/"
        const val TITLE = "CP Swine Farm System"
        const val SUBTITLE = "Farm Monitoring Overview"
        const val SUBTITLE_VI = "Toàn cảnh giám sát trại"
        const val LIVE_TITLE = "Critical Events — Live"
        const val DETAILS = "View Event Details"
        const val DETAILS_VI = "Xem chi tiết sự kiện"
        const val LIVE_EMPTY = "No events in the last 24 hours"
        const val LIVE_EMPTY_VI = "Không có sự kiện trong 24 giờ qua"
        val LABELS = listOf("Active Cameras", "Offline Cameras", "Total Critical Events", "Pig In / Out")
        val LABELS_VI = listOf("Camera hoạt động", "Camera ngoại tuyến", "Tổng sự kiện nghiêm trọng", "Heo nhập / xuất")
        private val METRIC_NOTES = setOf("last 7 days", "In / Out", "7 ngày qua", "Nhập / Xuất")
        private val LIVE_COUNT = Regex("""(\d+) (?:events in the last 24 hours|sự kiện trong 24 giờ qua)""")
        private val HEALTH_COUNT = Regex("""^[\d,]+(?=\s+\(|$)""")
        private val PERCENT =Regex("""\d+(?:\.\d+)?%""")
        private val LOAD_ERROR = java.util.regex.Pattern.compile("^(?:Failed to load|Unable to load|Could not load|Error loading).*(?:dashboard|data)", java.util.regex.Pattern.CASE_INSENSITIVE)
        private val PAGINATION = java.util.regex.Pattern.compile("^(?:Next|Previous|Load more|Page \\d+)$", java.util.regex.Pattern.CASE_INSENSITIVE)
        private const val CAMERA = "Camera"
        private const val X_TICKS = ".recharts-xAxis .recharts-cartesian-axis-tick text"
        private const val HEALTH_LABELS = "span:text-is('Online'), span:text-is('Offline'), span:text-is('Trực tuyến'), span:text-is('Ngoại tuyến')"
        private const val LIVE_ROWS = "[class*='overflow-y-auto'] :is(a,button,[class*='cursor-pointer']):has(svg)"
        private const val BARS = ".recharts-bar-rectangle path.recharts-rectangle"
        private const val TOOLTIP = ".recharts-tooltip-wrapper:visible"
        private const val DASHBOARD_ROUTE = "**/api/dashboard*"
        private const val TEXT_FITS = """card => {
            const box = card.getBoundingClientRect();
            const walker = document.createTreeWalker(card, NodeFilter.SHOW_TEXT);
            for (let node=walker.nextNode(); node; node=walker.nextNode()) {
                if (!node.data.trim()) continue;
                const range = document.createRange(); range.selectNodeContents(node);
                if ([...range.getClientRects()].some(r => r.width > 0 &&
                    (r.left < box.left-1 || r.right > box.right+1 || r.top < box.top-1 || r.bottom > box.bottom+1))) return false;
            }
            return true;
        }"""
    }
}
