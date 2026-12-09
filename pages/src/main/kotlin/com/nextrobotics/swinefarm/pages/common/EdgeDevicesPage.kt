package com.nextrobotics.swinefarm.pages.common

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.options.AriaRole
import com.microsoft.playwright.options.BoundingBox
import com.nextrobotics.swinefarm.core.base.BasePage
import com.nextrobotics.swinefarm.core.utils.CssColor
import java.net.URI
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.regex.Pattern

class EdgeDevicesPage : BasePage() {
    enum class Tab(val query: String?, val en: String, val vi: String) {
        OVERVIEW(null, "Overview", "Tổng quan"),
        SERVICES("services", "Services", "Dịch vụ"),
        RESOURCES("resources", "Resources", "Tài nguyên"),
    }

    enum class Metric(val en: String, val vi: String) {
        SERVICES("Services running", "Dịch vụ đang chạy"),
        CPU("CPU", "CPU"),
        RAM("RAM", "RAM"),
        GPU("GPU", "GPU"),
        DEPLOYMENT("Deployment disk", "Ổ triển khai"),
        RAID("RAID disk", "Ổ RAID"),
    }

    data class Header(val subtitle: String, val updated: String, val hasRefreshBorder: Boolean)
    data class TabStyle(val text: CssColor.Rgba, val underline: CssColor.Rgba)
    data class Gauge(val value: String, val details: String, val hasBar: Boolean)
    data class GaugeColors(
        val value: CssColor.Rgba,
        val bar: CssColor.Rgba,
        val track: CssColor.Rgba,
        val border: CssColor.Rgba,
    )

    fun select(tab: Tab, touch: Boolean = false) {
        val button = tabButton(tab)
        if (touch) button.tap() else button.click()
    }

    fun waitForTab(tab: Tab): Boolean = waitUntil(10_000) {
        val address = URI(page.url())
        address.path == PATH && address.rawQuery == tab.query?.let { "tab=$it" } &&
            heading().isVisible && ready(tab)
    }

    fun tabLabels(): List<String> = tabs().locator("button").allInnerTexts().map(String::trim)
    fun tabsHaveIcons(): Boolean = tabs().locator("button").all().all { it.locator("svg").isVisible }
    fun tabStyle(tab: Tab): TabStyle {
        val button = tabButton(tab)
        return TabStyle(colorOf(button, "color"), colorOf(button, "border-bottom-color"))
    }

    fun header(): Header {
        val refresh = refreshButton()
        return Header(
            heading().locator("xpath=following-sibling::p").innerText().trim(),
            refresh.locator("xpath=preceding-sibling::span").innerText().trim(),
            refresh.evaluate("""e => {
                const s = getComputedStyle(e);
                return parseFloat(s.borderTopWidth) > 0 && s.borderTopStyle !== "none";
            }""") == true,
        )
    }

    fun headerBoxes(): List<BoundingBox?> = listOf(heading(), refreshButton()).map(::boxOf)

    fun overviewAvailability(): String =
        "pathOk=${currentPath() == PATH}, query=${URI(page.url()).rawQuery == null}, heading=${heading().isVisible}, " +
            "info=${info().isVisible}, metrics=${overviewMetrics().isVisible}, stopped=${stopped().isVisible}"

    fun updatedTime(): LocalTime? {
        val button = refreshButton()
        val text = button.locator("xpath=preceding-sibling::span")
        if (!text.isVisible) return null
        val value = CLOCK.find(text.innerText().replace('\u00A0', ' ').replace('\u202F', ' '))?.value ?: return null
        return if (' ' in value) LocalTime.parse(value.uppercase(Locale.ROOT), CLOCK_12_HOUR)
        else LocalTime.parse(value.padStart(8, '0'))
    }

    fun refresh() = refreshButton().click()

    fun browserClock(): LocalTime = LocalTime.parse(page.evaluate("""() => {
        const now = new Date();
        return [now.getHours(), now.getMinutes(), now.getSeconds()].map(n => String(n).padStart(2, '0')).join(':');
    }""") as String)

    fun infoTitle(): String = info().locator("h2").innerText().trim()
    fun infoLabels(): List<String> = info().locator("dt").allInnerTexts().map(String::trim)
    fun infoValues(): List<String> = info().locator("dd").allInnerTexts().map(String::trim)
    fun infoBoxes(): List<BoundingBox?> = info().locator("dl > div").all().map(::boxOf)
    fun infoFits(): Boolean = info().locator("dd").evaluateAll("nodes => nodes.every(e => e.scrollWidth <= e.clientWidth + 1)") == true

    fun metricLabels(): List<String> = overviewMetrics().locator("button > p:first-of-type").allInnerTexts().map(String::trim)
    fun metricBoxes(): List<BoundingBox?> = overviewMetrics().locator("button").all().map(::boxOf)

    fun metric(metric: Metric): Gauge {
        val card = metricCard(metric)
        return Gauge(card.locator("p").nth(1).innerText().trim(), card.locator("p").last().innerText().trim(), bar(card).isVisible)
    }

    fun metricColor(metric: Metric): CssColor.Rgba = colorOf(metricCard(metric).locator("p").nth(1), "color")

    fun gaugeColors(metric: Metric): GaugeColors = gaugeColors(metricCard(metric), metricCard(metric).locator("p").nth(1))

    fun followMetric(metric: Metric) = metricCard(metric).click()

    fun stoppedTitle(): String = stopped().locator("h2").innerText().removeSuffix(stoppedCount()).trim()
    fun stoppedCount(): String = stopped().locator("h2 > span").innerText().trim()
    fun stoppedMessage(): String = stopped().locator(":scope > p").innerText().trim()
    fun viewAllServicesVisible(): Boolean = stopped().getByRole(AriaRole.BUTTON, Locator.GetByRoleOptions()
        .setName(Pattern.compile("^(View all services|Xem tất cả dịch vụ)$"))).isVisible

    fun warningCount(): Int = warnings().locator("li:visible").count()
    fun warningMentions(text: String): Boolean = warnings().locator("li").allInnerTexts().any { it.contains(text, ignoreCase = true) }

    fun resourceCards(): List<BoundingBox?> = RESOURCE_TITLES.map { boxOf(resourceCard(it)) }
    fun resourceText(name: String): String = resourceCard(name).innerText().trim()
    fun resourcePrimaryColor(name: String): CssColor.Rgba {
        val summary = resourceCard(name).locator("h2 + p").first()
        val primaryValue = summary.locator("span, strong, b").first()
        return colorOf(if (primaryValue.isVisible) primaryValue else summary, "color")
    }

    fun resourceChartColor(name: String): CssColor.Rgba? {
        val line = resourceCard(name).locator(".recharts-line-curve")
        return if (line.isVisible) colorOf(line, "stroke") else null
    }

    fun yAxisLabels(name: String): List<String> =
        resourceCard(name).locator(".recharts-yAxis .recharts-cartesian-axis-tick-value").allTextContents()

    fun xAxisLabels(name: String): List<String> =
        resourceCard(name).locator(".recharts-xAxis .recharts-cartesian-axis-tick-value").allTextContents()

    fun chartFits(name: String): Boolean {
        val chart = resourceCard(name).locator("svg.recharts-surface").first()
        if (!chart.isVisible) return false
        return chart.evaluate(
            """svg => {
                const chart = svg.getBoundingClientRect(), card = svg.closest('section').getBoundingClientRect();
                const labels = Array.from(svg.querySelectorAll('.recharts-xAxis text'), t => t.getBoundingClientRect());
                return chart.left >= card.left - 1 && chart.right <= card.right + 1 && labels.length > 0 &&
                    labels.every((r, i) => i === 0 || labels[i - 1].right <= r.left + 1);
            }""",
        ) == true
    }

    fun diskText(metric: Metric): String = disk(metric).innerText().trim()
    fun diskColors(metric: Metric): GaugeColors {
        val disk = disk(metric)
        return gaugeColors(disk, disk.locator("span").filter(Locator.FilterOptions().setHasText(PERCENT)).first())
    }

    fun exportVisible(): Boolean = root().getByRole(AriaRole.BUTTON, Locator.GetByRoleOptions()
        .setName(Pattern.compile("export|xuất số liệu", Pattern.CASE_INSENSITIVE))).all().any { it.isVisible }

    fun scrollTabsHorizontally(): Boolean = scrollHorizontally(tabs().locator("xpath=.."))

    private fun ready(tab: Tab): Boolean = when (tab) {
        Tab.OVERVIEW -> info().isVisible && overviewMetrics().isVisible && stopped().isVisible
        Tab.SERVICES -> root().locator("table tbody tr:has(td)").first().isVisible
        Tab.RESOURCES -> resourceCard("Disks").isVisible
    }

    private fun heading(): Locator = page.getByRole(AriaRole.HEADING, Page.GetByRoleOptions()
        .setLevel(1).setName(Pattern.compile("^(Edge Devices|Thiết bị Edge)$")))
    private fun root(): Locator = heading().locator("xpath=../..").locator("xpath=..")
    private fun tabs(): Locator = root().locator("nav").filter(Locator.FilterOptions().setHas(page.locator("button")))
    private fun tabButton(tab: Tab): Locator = tabs().getByRole(AriaRole.BUTTON, Locator.GetByRoleOptions()
        .setName(Pattern.compile("^(${tab.en}|${tab.vi})$")))
    private fun refreshButton(): Locator = root().getByRole(AriaRole.BUTTON, Locator.GetByRoleOptions()
        .setName(Pattern.compile("^(Refresh|Làm mới)$")))
    private fun info(): Locator = root().locator("section:has(dl)")
    private fun stopped(): Locator = root().locator("section").filter(Locator.FilterOptions()
        .setHas(page.locator("h2").filter(Locator.FilterOptions().setHasText(STOPPED))))
    private fun overviewMetrics(): Locator = root().locator("div.grid:has(> button p.text-2xl)")
    private fun metricCard(metric: Metric): Locator = overviewMetrics().locator("button").filter(Locator.FilterOptions()
        .setHas(page.locator("p:first-of-type").filter(Locator.FilterOptions().setHasText(label(metric)))))
    private fun warnings(): Locator = root().locator("div:has(> svg.lucide-triangle-alert)").filter(Locator.FilterOptions()
        .setHas(page.getByText("Resource warnings", Page.GetByTextOptions().setExact(true))))
    private fun resourceCard(name: String): Locator = root().locator("section").filter(Locator.FilterOptions()
        .setHas(page.locator("h2").filter(Locator.FilterOptions().setHasText(Pattern.compile("^$name")))))
    private fun disk(metric: Metric): Locator = resourceCard("Disks").getByText(metric.en, Locator.GetByTextOptions().setExact(true))
        .locator("xpath=ancestor::div[.//div[contains(@class,'rounded-full')]][1]")
    private fun label(metric: Metric): Pattern = Pattern.compile("^(${metric.en}|${metric.vi})$")
    private fun bar(scope: Locator): Locator = track(scope).locator(":scope > div")
    private fun track(scope: Locator): Locator = scope.locator("div.rounded-full:has(> div.rounded-full)")
    private fun gaugeColors(scope: Locator, value: Locator): GaugeColors = GaugeColors(
        colorOf(value, "color"), colorOf(bar(scope), "background-color"), colorOf(track(scope), "background-color"),
        colorOf(scope, "border-top-color"),
    )

    companion object {
        const val PATH = "/edge-devices"
        const val MENU_EN = "Edge Devices"
        private val CLOCK = Regex("""\b(?:[01]?\d|2[0-3]):[0-5]\d:[0-5]\d(?:\s+[AP]M)?\b""", RegexOption.IGNORE_CASE)
        private val CLOCK_12_HOUR = DateTimeFormatter.ofPattern("h:mm:ss a", Locale.US)
        private val PERCENT = Pattern.compile("^\\d+(?:[.,]\\d+)?%$")
        private val STOPPED = Pattern.compile("^(Services not running|Dịch vụ không chạy)")
        private val RESOURCE_TITLES = listOf("CPU", "RAM", "GPU", "Disks")

        internal fun scrollHorizontally(locator: Locator): Boolean = locator.evaluate("""e => {
            for (let n = e; n && n !== document.body; n = n.parentElement) {
                if (['auto','scroll'].includes(getComputedStyle(n).overflowX)) {
                    n.scrollLeft = n.scrollWidth - n.clientWidth;
                    return n.scrollLeft > 0;
                }
                if (n.tagName === 'SECTION' || n.tagName === 'MAIN') return false;
            }
            return false;
        }""") == true
    }
}
