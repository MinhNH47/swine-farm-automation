package com.nextrobotics.swinefarm.pages.common

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.Request
import com.microsoft.playwright.Response
import com.microsoft.playwright.options.AriaRole
import com.microsoft.playwright.options.BoundingBox
import com.nextrobotics.swinefarm.core.base.BasePage
import com.nextrobotics.swinefarm.core.utils.CssColor
import com.nextrobotics.swinefarm.core.utils.NetworkRecorder
import com.nextrobotics.swinefarm.core.utils.TextMatch
import java.net.URI
import java.time.Instant
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.TimeUnit
import java.util.function.Consumer
import java.util.regex.Pattern

class EdgeDevicesPage(tab: Page? = null) : BasePage(tab) {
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

    data class RefreshLoad(val status: Int, val clickedAt: Instant, val receivedAt: Instant)
    data class Header(val title: String, val subtitle: String, val updated: String, val refresh: String, val hasRefreshBorder: Boolean)
    data class TabStyle(val text: CssColor.Rgba, val underline: CssColor.Rgba, val thickness: Double, val lineStyle: String)
    data class Gauge(val value: String, val details: String, val hasBar: Boolean)
    data class DiskMetadata(val label: String, val device: String, val mount: String, val purpose: String)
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

    fun waitForTab(tab: Tab, timeoutMs: Number = 10_000): Boolean = waitUntil(timeoutMs) {
        val address = URI(page.url())
        address.path == PATH && address.rawQuery == tab.query?.let { "tab=$it" } &&
            heading().isVisible && ready(tab)
    }

    /** Tiêu đề dùng để nhận biết [tab] đã mở mà còn ở ngôn ngữ kia; null khi đúng ngôn ngữ hoặc tab không có tiêu đề đó. */
    fun titleInOtherLanguage(tab: Tab, vi: Boolean): String? {
        val title = when (tab) {
            Tab.OVERVIEW -> STOPPED_TITLE
            Tab.SERVICES -> return null
            Tab.RESOURCES -> DISKS_TITLE
        }
        val other = if (vi) title.first else title.second
        return other.takeIf { titledSection(Pattern.compile("^$other")).isVisible }
    }

    fun tabLabels(): List<String> = tabs().locator("button").allInnerTexts().map(String::trim)
    fun tabsHaveIcons(): Boolean = tabs().locator("button").all().all { it.locator("svg").isVisible }
    fun tabStyle(tab: Tab): TabStyle {
        val button = tabButton(tab)
        return TabStyle(
            colorOf(button, "color"), colorOf(button, "border-bottom-color"),
            (button.evaluate("e => parseFloat(getComputedStyle(e).borderBottomWidth)") as Number).toDouble(),
            button.evaluate("e => getComputedStyle(e).borderBottomStyle") as String,
        )
    }

    fun header(): Header {
        val refresh = refreshButton()
        return Header(
            heading().innerText().trim(),
            heading().locator("xpath=following-sibling::p").innerText().trim(),
            updatedLabel().innerText().trim(),
            refresh.innerText().trim(),
            refresh.evaluate("""e => {
                const s = getComputedStyle(e);
                return parseFloat(s.borderTopWidth) > 0 && s.borderTopStyle !== "none";
            }""") == true,
        )
    }

    fun headerBoxes(): List<BoundingBox?> = listOf(
        heading(), heading().locator("xpath=following-sibling::p"), updatedLabel(), refreshButton(),
    ).map(::boxOf)

    fun headerGroupBoxes(): Pair<BoundingBox?, BoundingBox?> =
        boxOf(heading().locator("xpath=..")) to boxOf(refreshButton().locator("xpath=.."))

    fun updatedTime(): LocalTime? {
        val text = updatedLabel()
        if (!text.isVisible) return null
        val value = CLOCK.find(text.innerText().replace('\u00A0', ' ').replace('\u202F', ' '))?.value ?: return null
        return if (' ' in value) LocalTime.parse(value.uppercase(Locale.ROOT), CLOCK_12_HOUR)
        else LocalTime.parse(value.padStart(8, '0'))
    }

    /** A request must start near the click and before the next expected Services poll. */
    fun refresh(path: String, requestStartDeadline: Long = Long.MAX_VALUE): RefreshLoad? {
        val actionStart = System.nanoTime()
        val responseDeadline = actionStart + TimeUnit.MILLISECONDS.toNanos(REFRESH_TIMEOUT_MS)
        val button = refreshButton()
        button.evaluate("""e => {
            delete window.__swineFarmRefreshClick;
            e.addEventListener('click', () => {
                window.__swineFarmRefreshClick = performance.timeOrigin + performance.now();
            }, {capture:true, once:true});
        }""")
        val candidates = mutableMapOf<Request, Pair<Int, Instant>>()
        val started = mutableSetOf<Request>()
        val onRequest = Consumer<Request> { request ->
            if (System.nanoTime() < requestStartDeadline && request.method() == "GET" &&
                NetworkRecorder.pathOf(request.url()) == path) started += request
        }
        val onResponse = Consumer<Response> { response ->
            val request = response.request()
            if (request in started && System.nanoTime() <= responseDeadline) {
                candidates[request] = response.status() to Instant.now()
            }
        }
        page.onRequest(onRequest)
        page.onResponse(onResponse)
        try {
            val clickDeadline = minOf(actionStart + TimeUnit.SECONDS.toNanos(10), requestStartDeadline)
            val clickTimeBudget = clickDeadline - System.nanoTime()
            if (clickTimeBudget <= 0) return null
            button.click(Locator.ClickOptions().setTimeout(remainingMillis(clickTimeBudget).toDouble()))
            val clickTime = page.evaluate("() => window.__swineFarmRefreshClick ?? null") as? Number ?: return null
            val clickMs = clickTime.toDouble()
            val dispatchWindow = clickMs..(clickMs + REFRESH_DISPATCH_MS)
            fun triggered() = candidates.entries.firstOrNull { (request) ->
                request.timing()?.startTime?.let { it in dispatchWindow } == true
            }
            val remaining = responseDeadline - System.nanoTime()
            if (triggered() == null && (remaining <= 0 || !waitUntil(remainingMillis(remaining)) { triggered() != null })) {
                return null
            }
            val (_, response) = triggered() ?: return null
            return RefreshLoad(response.first, Instant.ofEpochMilli(clickMs.toLong()), response.second)
        } finally {
            page.offRequest(onRequest)
            page.offResponse(onResponse)
            page.evaluate("() => { delete window.__swineFarmRefreshClick; }")
        }
    }

    private fun remainingMillis(nanos: Long): Long = TimeUnit.NANOSECONDS.toMillis(nanos).coerceAtLeast(1)

    fun browserClock(): LocalTime = LocalTime.parse(page.evaluate("""() => {
        const now = new Date();
        return [now.getHours(), now.getMinutes(), now.getSeconds()].map(n => String(n).padStart(2, '0')).join(':');
    }""") as String)

    fun infoTitle(): String = info().locator("h2").innerText().trim()
    private fun serviceRowsVisible() = root().locator("table tbody tr:has(td)").first().isVisible

    fun edgeDataVisible(): Boolean = info().isVisible || overviewMetrics().isVisible ||
        serviceRowsVisible() || RESOURCE_TITLES.any { resourceCard(it).isVisible }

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

    fun stoppedTitle(): String = stopped().locator("h2").innerText().removeSuffix(stoppedCount()).trim()
    private fun stoppedBadge() = stopped().locator("h2 > span")
    fun stoppedCount(): String = stoppedBadge().innerText().trim()
    fun stoppedText(): String = stopped().innerText()
    fun stoppedBadgeColor(): CssColor.Rgba = colorOf(stoppedBadge(), "background-color")
    private fun stoppedButton(label: String) = stopped().getByRole(AriaRole.BUTTON,
        Locator.GetByRoleOptions().setName(label).setExact(true))
    fun stoppedActionColor(label: String): CssColor.Rgba = colorOf(stoppedButton(label), "background-color")
    fun clickStoppedAction(label: String) = stoppedButton(label).click()
    fun viewServices() = stopped().getByText("View all services").click()
    fun stoppedMessage(): String = stopped().locator(":scope > p").innerText().trim()
    fun stoppedListIsEmpty(): Boolean = stopped().locator(":scope > :not(:first-child):not(p)").all().none { it.isVisible }
    fun viewAllServicesVisible(vi: Boolean): Boolean = stoppedButton(if (vi) "Xem tất cả dịch vụ" else "View all services").isVisible

    fun clickMetric(metric: Metric) = metricCard(metric).click()
    fun warningLines(): List<String> = warnings().locator("li:visible").allInnerTexts()
    fun warningsVisible(): Boolean = warnings().isVisible
    private fun resourceLink() = warnings().getByText(VIEW_RESOURCES)
    fun viewResources() = resourceLink().click()
    fun warningHasLink(): Boolean = resourceLink().isVisible
    fun warningColors(line: String): List<CssColor.Rgba> = listOf(
        colorOf(warnings(), "background-color"), colorOf(warnings(), "border-top-color"),
        colorOf(warnings().getByText(WARNING_TITLE), "color"),
        colorOf(warnings().locator("li").filter(Locator.FilterOptions().setHasText(line)), "color"),
    )

    fun warningCount(): Int = warnings().locator("li:visible").count()

    fun resourceCards(): List<BoundingBox?> = RESOURCE_TITLES.map { boxOf(resourceCard(it)) }
    fun resourceText(name: String): String = resourceCard(name).innerText().trim()
    /** Keep the DOM boundaries between the inline figures, independently of chart tick text. */
    fun ramSummaryText(): String {
        val heading = resourceCard("RAM").locator("h2")
        val figures = resourceSummary("RAM")
        return listOf(heading, figures).joinToString(" ") { part ->
            part.evaluate("""e => {
                const walker = document.createTreeWalker(e, NodeFilter.SHOW_TEXT);
                const tokens = [];
                for (let node = walker.nextNode(); node; node = walker.nextNode()) {
                    if (node.textContent.trim()) tokens.push(node.textContent.trim());
                }
                return tokens.join(' ');
            }""") as String
        }
    }

    fun resourcePrimaryColor(name: String): CssColor.Rgba {
        val summary = resourceSummary(name)
        val primaryValue = summary.locator("span, strong, b").first()
        return colorOf(if (primaryValue.isVisible) primaryValue else summary, "color")
    }

    fun resourceChartColor(name: String): CssColor.Rgba? {
        val line = chartLine(name)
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

    /** Hover the endpoints of the rendered data path, independently of the text on the axes. */
    fun chartBoundaryLabels(name: String): Pair<String?, String?> {
        val line = chartLine(name)
        if (!line.isVisible) return null to null
        line.scrollIntoViewIfNeeded()
        val pixels = line.evaluate("""path => {
            const matrix = path.getScreenCTM();
            if (!matrix) return null;
            const first = path.getPointAtLength(0).matrixTransform(matrix);
            const last = path.getPointAtLength(path.getTotalLength()).matrixTransform(matrix);
            return [[first.x + 0.5, first.y], [last.x - 0.5, last.y]];
        }""") as? List<*> ?: return null to null
        val tooltip = resourceCard(name).locator(".recharts-tooltip-wrapper .recharts-tooltip-label")
        fun read(pixel: Any?): String? {
            val coordinate = pixel as? List<*> ?: return null
            page.mouse().move(0.0, 0.0)
            if (!waitUntil(1_000) { !tooltip.isVisible }) return null
            page.mouse().move((coordinate[0] as Number).toDouble(), (coordinate[1] as Number).toDouble())
            return if (appears(tooltip, 2_000)) tooltip.innerText().trim() else null
        }
        return read(pixels[0]) to read(pixels[1])
    }

    fun resourceCardsFitViewport(): Boolean = RESOURCE_TITLES.all { name ->
        val card = resourceCard(name)
        card.isVisible && card.evaluate("""e => {
            const b = e.getBoundingClientRect();
            return b.left >= -1 && b.right <= innerWidth + 1 && e.scrollWidth <= e.clientWidth + 1;
        }""") == true
    }

    fun diskMetadata(metric: Metric): DiskMetadata? {
        val item = disk(metric)
        if (!item.isVisible) return null
        val lines = item.locator("p")
        val label = lines.first()
        val name = label.evaluate("""p => Array.from(p.childNodes)
            .filter(node => node.nodeType === Node.TEXT_NODE)
            .map(node => node.textContent).join("").trim()""") as String
        return DiskMetadata(
            name,
            label.locator("span.font-mono").allInnerTexts().singleOrNull().orEmpty().trim(),
            lines.nth(1).allInnerTexts().singleOrNull().orEmpty().trim(),
            lines.nth(2).allInnerTexts().singleOrNull().orEmpty().trim(),
        )
    }

    fun diskText(metric: Metric): String = disk(metric).allInnerTexts().singleOrNull().orEmpty().trim()
    fun diskColors(metric: Metric): GaugeColors {
        val disk = disk(metric)
        return gaugeColors(disk, disk.locator("span").filter(Locator.FilterOptions().setHasText(PERCENT)).first())
    }

    fun exportVisible(): Boolean = root().getByRole(AriaRole.BUTTON, Locator.GetByRoleOptions()
        .setName(Pattern.compile("export|xuất số liệu", Pattern.CASE_INSENSITIVE))).all().any { it.isVisible }

    fun scrollTabsHorizontally(): Boolean = scrollHorizontally(tabs().locator("xpath=.."))

    private fun loadingText() = root().getByText("Đang tải…", Locator.GetByTextOptions().setExact(true))
    private fun skeletons() = root().locator("[class*='animate-pulse']:visible, [data-slot='skeleton']:visible")
    fun graySkeletons(): Boolean = skeletons().evaluateAll("""nodes => nodes.some(n =>
        [n, ...n.querySelectorAll('*')].some(e => {
            const [r,g,b,a=1] = getComputedStyle(e).backgroundColor.match(/[\d.]+/g)?.map(Number) || []
            return e.offsetWidth > 0 && e.offsetHeight > 0 && a > 0 && r > 50 && r < 255 &&
                Math.max(r,g,b)-Math.min(r,g,b) < 24
        }))""") == true

    fun skeletonsGone(): Boolean = skeletons().count() == 0
    fun loadingTextHidden(): Boolean = loadingText().count() == 1 && loadingText().evaluate("""e => {
        const s = getComputedStyle(e), b = e.getBoundingClientRect()
        return (b.width <= 2 && b.height <= 2 && s.overflow === 'hidden') ||
            s.clipPath === 'inset(50%)' || s.clip.replaceAll(' ', '') === 'rect(0px,0px,0px,0px)'
    }""") == true

    fun noOverviewValues(): Boolean = !info().isVisible && !overviewMetrics().isVisible && !stopped().isVisible &&
        root().visibleLines().none { it == "0" || "NaN" in it }

    fun overviewDataVisible(): Boolean = ready(Tab.OVERVIEW)
    fun clearOverviewSession(): Boolean = page.evaluate("() => {sessionStorage.clear(); return sessionStorage.length === 0}") == true

    private fun retryButton() = root().getByRole(AriaRole.BUTTON,
        Locator.GetByRoleOptions().setName("Thử lại").setExact(true))
    private fun errorTitle() = root().getByText("Không tải được dữ liệu", Locator.GetByTextOptions().setExact(true))
    fun retryOverview() = retryButton().click()
    fun overviewError(): Boolean = errorTitle().isVisible || retryButton().isVisible
    fun redErrorCard(): Boolean = errorTitle().isVisible && retryButton().isVisible &&
        errorTitle().evaluate("""e => {
            for(let p=e.parentElement;p && p.tagName!=='BODY';p=p.parentElement) {
                if(!p.innerText.includes('Thử lại')) continue
                const s=getComputedStyle(p)
                return [s.color,s.backgroundColor,s.borderTopColor,getComputedStyle(e).color].some(c=>{
                    const [r,g,b,a=1]=c.match(/[\d.]+/g)?.map(Number)||[]
                    return a>0 && r>g+5 && r>b+5
                }) && (p.innerText.includes('⚠') || !!p.querySelector('svg'))
            }
            return false
        }""") == true

    fun overviewErrorDetail(): String? = root().visibleLines().firstOrNull {
        it.startsWith("HTTP ") || it.startsWith("Lỗi mạng hoặc kết nối · ")
    }

    private val overviewPattern = Pattern.compile(".*/api/system/overview(?:\\?.*)?$")
    private val abortOverview = Consumer<com.microsoft.playwright.Route> { it.abort() }
    fun blockOverview() = page.route(overviewPattern, abortOverview)
    fun unblockOverview() = page.unroute(overviewPattern, abortOverview)

    fun duringSlowReload(observe: () -> Unit) {
        var pending: com.microsoft.playwright.Route? = null
        var received = 0L
        val hold = Consumer<com.microsoft.playwright.Route> {
            if (pending == null) {
                pending = it
                received = System.nanoTime()
            } else it.resume()
        }
        page.route(overviewPattern, hold)
        try {
            page.reload(Page.ReloadOptions().setWaitUntil(com.microsoft.playwright.options.WaitUntilState.DOMCONTENTLOADED))
            if (!waitUntil(10_000) { pending != null }) error("GET Overview chưa bắt đầu")
            observe()
            waitUntil(9_000) { System.nanoTime() - received >= TimeUnit.SECONDS.toNanos(8) }
        } finally {
            page.unroute(overviewPattern, hold)
            pending?.resume()
        }
    }

    private fun ready(tab: Tab): Boolean = when (tab) {
        Tab.OVERVIEW -> info().isVisible && overviewMetrics().isVisible && stopped().isVisible
        Tab.SERVICES -> serviceRowsVisible()
        Tab.RESOURCES -> titledSection(eitherLanguage(DISKS_TITLE)).isVisible
    }

    private fun heading(): Locator = page.getByRole(AriaRole.HEADING, Page.GetByRoleOptions()
        .setLevel(1).setName(Pattern.compile("^(Edge Devices|Thiết bị Edge)$")))
    private fun root(): Locator = heading().locator("xpath=../..").locator("xpath=..")
    private fun tabs(): Locator = root().locator("nav").filter(Locator.FilterOptions().setHas(page.locator("button")))
    private fun tabButton(tab: Tab): Locator = tabs().getByRole(AriaRole.BUTTON, Locator.GetByRoleOptions()
        .setName(Pattern.compile("^(${tab.en}|${tab.vi})$")))
    private fun refreshButton(): Locator = root().getByRole(AriaRole.BUTTON, Locator.GetByRoleOptions()
        .setName(Pattern.compile("^(Refresh|Làm mới)$")))
    private fun updatedLabel(): Locator = refreshButton().locator("xpath=preceding-sibling::span")
    private fun info(): Locator = root().locator("section:has(dl)")
    private fun stopped(): Locator = titledSection(eitherLanguage(STOPPED_TITLE))
    private fun titledSection(title: Pattern): Locator = root().locator("section").filter(Locator.FilterOptions()
        .setHas(page.locator("h2").filter(Locator.FilterOptions().setHasText(title))))
    private fun eitherLanguage(title: Pair<String, String>): Pattern = Pattern.compile("^(${title.first}|${title.second})")
    private fun overviewMetrics(): Locator = root().locator("div.grid:has(> button p.text-2xl)")
    private fun metricCard(metric: Metric): Locator = overviewMetrics().locator("button").filter(Locator.FilterOptions()
        .setHas(page.locator("p:first-of-type").filter(Locator.FilterOptions().setHasText(label(metric)))))
    private fun warnings(): Locator = root().locator("div:has(> svg.lucide-triangle-alert)").filter(Locator.FilterOptions()
        .setHas(page.getByText(WARNING_TITLE, Page.GetByTextOptions().setExact(true))))
    private fun resourceSummary(name: String): Locator = resourceCard(name).locator("h2 + p").first()
    private fun chartLine(name: String): Locator = resourceCard(name).locator(".recharts-area-curve, .recharts-line-curve")
    private fun resourceCard(name: String): Locator = titledSection(Pattern.compile("^$name"))
    private fun disk(metric: Metric): Locator = resourceCard("Disks").locator(":scope > div")
        .filter(Locator.FilterOptions().setHas(page.locator("p.text-sm.font-medium").filter(
            Locator.FilterOptions().setHasText(Pattern.compile("^${TextMatch.escape(metric.en)}(?:\\s|\\(|$)")),
        )))
    private fun label(metric: Metric): Pattern = Pattern.compile("^(${metric.en}|${metric.vi})$")
    private fun bar(scope: Locator): Locator = track(scope).locator(":scope > div")
    private fun track(scope: Locator): Locator = scope.locator("div.rounded-full:has(> div.rounded-full)")
    private fun gaugeColors(scope: Locator, value: Locator): GaugeColors = GaugeColors(
        colorOf(value, "color"), colorOf(bar(scope), "background-color"), colorOf(track(scope), "background-color"),
        colorOf(scope, "border-top-color"),
    )

    companion object {
        private const val VIEW_RESOURCES = "View Resources"
        private const val WARNING_TITLE = "Resource warnings"
        const val PATH = "/edge-devices"
        const val MENU_EN = "Edge Devices"
        private const val REFRESH_TIMEOUT_MS = 20_000L
        private const val REFRESH_DISPATCH_MS = 1_500L
        private val CLOCK = Regex("""\b(?:[01]?\d|2[0-3]):[0-5]\d:[0-5]\d(?:\s+[AP]M)?\b""", RegexOption.IGNORE_CASE)
        private val CLOCK_12_HOUR = DateTimeFormatter.ofPattern("h:mm:ss a", Locale.US)
        private val PERCENT = Pattern.compile("^\\d+(?:[.,]\\d+)?%$")
        /** Tiêu đề EN, VI. */
        private val STOPPED_TITLE = "Services not running" to "Dịch vụ không chạy"
        private val DISKS_TITLE = "Disks" to "Ổ đĩa"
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
