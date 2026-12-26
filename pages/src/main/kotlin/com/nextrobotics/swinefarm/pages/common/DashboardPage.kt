package com.nextrobotics.swinefarm.pages.common

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.options.AriaRole
import com.nextrobotics.swinefarm.core.base.BasePage
import com.nextrobotics.swinefarm.core.utils.CssColor

class DashboardPage(tab: Page? = null) : BasePage(tab) {
    enum class Panel(val en: String, val vi: String) {
        TREND("Event Violations", "Sự kiện vi phạm"),
        LIVE("Critical Events — Live", "Sự kiện nghiêm trọng — Trực tiếp"),
        HEALTH("Camera Health", "Tình trạng camera"),
        PIG("Pig In / Out", "Heo nhập / xuất"),
        BIO("Biosecurity", "An toàn sinh học"),
        PPE("PPE Compliance", "Tuân thủ PPE"),
        FACE("Face Monitoring", "Giám sát khuôn mặt"),
    }

    fun metricValues(labels: List<String>): List<String?> = labels.map { label ->
        readMetricValue(page.getByText(label, Page.GetByTextOptions().setExact(true)).first())
    }

    data class TrendTooltip(val date: String, val total: Int, val breakdown: Map<String, Int>, val severity: Map<String, Int>)
    data class Legend(val label: String, val count: Int, val percent: String?)
    data class LiveRow(val lines: List<String>, val time: List<String>, val hasIcon: Boolean)

    fun subtitle(languageVi: Boolean = false): Boolean = exact(if (languageVi) SUBTITLE_VI else SUBTITLE).isVisible

    /** Giá trị của từng ô. Dòng phụ dưới số do dev chốt chữ, nên từ dòng thứ hai chỉ lấy phần còn là số, dấu hoặc đơn vị giây. */
    fun metrics(labels: List<String> = LABELS): List<String?> = labels.map { label ->
        val card = metricValueArea(label)
        if (!card.isVisible) null else card.visibleLines().filterIndexed { index, line -> index == 0 || VALUE_PART.matches(line) }
            .joinToString(" ").takeIf(String::isNotBlank)
    }

    fun metricHasNote(label: String, note: String): Boolean =
        metricValueArea(label).getByText(note, Locator.GetByTextOptions().setExact(true)).isVisible

    fun metricBoxes(labels: List<String> = LABELS) = labels.map { boxOf(metricCard(it)) }

    fun panelBoxes(languageVi: Boolean = false) = Panel.entries.map { boxOf(panel(it, languageVi)) }

    /** Chỉ kiểm trạng thái hiển thị. Mốc chưa có mẫu có thể để trống dù trục đã vẽ. */
    fun chartsReady(): Boolean = Panel.entries.filterNot { it == Panel.LIVE }.all { item ->
        val block = panel(item)
        if (!block.isVisible || block.locator("[aria-busy=true]:visible, [role=progressbar]:visible").count() > 0) {
            return@all false
        }
        val lines = block.allInnerTexts().flatMap(String::lines).map(String::trim)
        if (lines.any { INVALID_CHART.containsMatchIn(it) }) return@all false
        val values = block.locator(".recharts-yAxis text:visible, .recharts-label:visible").allTextContents()
        values.any { label -> label.any(Char::isDigit) } || lines.any { EMPTY_CHART.matches(it) } ||
            (item == Panel.HEALTH && block.locator("$X_TICKS:visible").count() > 0)
    }

    fun panelText(panel: Panel, languageVi: Boolean = false): List<String> = panel(panel, languageVi).visibleLines()

    /** Tiêu đề và dòng ngay dưới tiêu đề của khối, nơi bản cũ ghi đuôi khoảng thời gian. */
    fun panelTitleLines(panel: Panel, languageVi: Boolean = false): List<String> = panelText(panel, languageVi).take(2)

    /** Các khối đang bị làm mờ, tính cả độ mờ của phần tử cha. */
    fun dimmedPanels(): List<String> = Panel.entries.map { it.en }.filter { title ->
        section(title).evaluate("""e => {
            let opacity = 1;
            for (let node = e; node; node = node.parentElement) opacity *= Number(getComputedStyle(node).opacity);
            return opacity < 1;
        }""") == true
    }

    /** Thời điểm cập nhật gần nhất dạng dd/mm/yyyy hh:mm:ss trên một dòng; ngày và giờ của event nằm ở hai dòng nên không lẫn. */
    fun updatedAt(): String? = UPDATED_AT.find(contentText())?.value

    fun sectionHas(panel: Panel, text: String, languageVi: Boolean = false): Boolean =
        panel(panel, languageVi).getByText(text, Locator.GetByTextOptions().setExact(true))
            .filter(Locator.FilterOptions().setVisible(true)).count() > 0

    fun contentText(): String = heading(TITLE).locator("xpath=../..").innerText()

    private fun period() = page.getByRole(AriaRole.COMBOBOX).first()

    fun periodBox() = boxOf(period())

    fun selectedPeriod(): String = period().evaluate(
        "e => e.selectedOptions?.[0]?.textContent?.trim() ?? e.innerText.trim()"
    ).toString()

    fun periodOptions(): List<String> {
        val native = period().locator("option")
        if (native.count() > 0) return native.allTextContents().map(String::trim)
        period().click()
        return page.getByRole(AriaRole.OPTION).allInnerTexts().map(String::trim).also { page.keyboard().press("Escape") }
    }

    fun selectPeriod(label: String) {
        if (period().locator("option").count() > 0) {
            period().selectOption(com.microsoft.playwright.options.SelectOption().setLabel(label))
        } else {
            period().click()
            page.getByRole(AriaRole.OPTION, Page.GetByRoleOptions().setName(label).setExact(true)).click()
        }
    }

    fun tabHidden(): Boolean = page.evaluate("document.hidden") == true

    fun hasHealthArea(): Boolean = panel(Panel.HEALTH).locator(".recharts-area").count() > 0

    fun hasStackedTrend(): Boolean = panel(Panel.TREND).locator(".recharts-line-curve").count() == 0 && stacked(Panel.TREND)

    private fun stacked(item: Panel): Boolean = panel(item).evaluate(
        """e => {
            const series = [...e.querySelectorAll('.recharts-bar')];
            const groups = series.map(s => [...s.querySelectorAll('.recharts-bar-rectangle')]);
            return series.length > 1 && groups[0].length > 0 && groups.every(g =>
                g.length === groups[0].length && g.every((b,i) =>
                    Math.abs(b.getBoundingClientRect().x - groups[0][i].getBoundingClientRect().x) < 2));
        }"""
    ) == true

    fun remainingChartsVisible(): Boolean = panel(Panel.PIG).locator(".recharts-bar").count() == 2 &&
        panel(Panel.BIO).locator(".recharts-line-curve").count() > 0 && stacked(Panel.PPE) && stacked(Panel.FACE)

    fun chartDates(panel: Panel = Panel.TREND, languageVi: Boolean = false): List<String> =
        panel(panel, languageVi).locator(X_TICKS).allTextContents()

    fun yTicks(item: Panel): List<String> =
        panel(item).locator(".recharts-yAxis .recharts-cartesian-axis-tick text").allTextContents()

    /** Số mốc có đủ 2 cột In, Out đứng cạnh nhau, tính cả cột bằng 0; null khi thiếu cột hoặc 2 cột chồng lên nhau. */
    fun pigPairs(): Int? = (panel(Panel.PIG).evaluate(
        """e => {
            const series = [...e.querySelectorAll('.recharts-bar')]
                .map(s => [...s.querySelectorAll('.recharts-bar-rectangle')].map(b => b.getBoundingClientRect()));
            if (series.length !== 2 || series[0].length !== series[1].length) return null;
            const overlap = series[0].some((a, i) => {
                const b = series[1][i];
                return a.height > 0 && b.height > 0 && a.left < b.right - 1 && b.left < a.right - 1;
            });
            return overlap ? null : series[0].length;
        }"""
    ) as? Number)?.toInt()

    fun legendColors(item: Panel): Map<String, CssColor.Rgba> =
        panel(item).locator(".recharts-legend-item").all().associate { item ->
            item.innerText().trim() to colorOf(item.locator("svg path"), "fill")
        }

    fun trendAtCount(index: Int, count: Int): Boolean {
        val observed = trendPointY(index) ?: return false
        val expected = chartYAtCount(Panel.TREND, count) ?: return false
        return kotlin.math.abs(observed - expected) <= 2
    }

    private fun chartYAtCount(panel: Panel, count: Int): Double? =
        (panel(panel).locator(".recharts-wrapper").evaluate(
            """(chart, count) => {
                const ticks = [...chart.querySelectorAll(".recharts-yAxis .recharts-cartesian-axis-tick text")]
                    .map(t => ({ y: new DOMPoint(0, Number(t.getAttribute("y"))).matrixTransform(t.getScreenCTM()).y,
                        value: Number(t.textContent.trim().replaceAll(",", "")) }))
                    .filter(t => Number.isFinite(t.y) && Number.isFinite(t.value)).sort((a,b) => a.value-b.value);
                if (ticks.length < 2 || ticks[0].value === ticks.at(-1).value) return null;
                const low = ticks[0], high = ticks.at(-1);
                const y = low.y + (high.y - low.y) * (count - low.value) / (high.value - low.value);
                return y - chart.getBoundingClientRect().top;
            }""",
            count,
        ) as? Number)?.toDouble()

    private fun trendPointY(index: Int): Double? = (panel(Panel.TREND).locator(".recharts-wrapper").evaluate(
        """(chart, index) => {
            const tick = chart.querySelectorAll(".recharts-xAxis .recharts-cartesian-axis-tick text")[index];
            if (!tick) return null;
            const x = tick.getBoundingClientRect().left + tick.getBoundingClientRect().width / 2;
            const bars = [...chart.querySelectorAll('.recharts-bar-rectangle')]
                .map(b => b.getBoundingClientRect()).filter(b => b.left <= x && x <= b.right && b.height > 0);
            return bars.length ? Math.min(...bars.map(b => b.top)) - chart.getBoundingClientRect().top : null;
        }""",
        index,
    ) as? Number)?.toDouble()

    fun pigBarCount(): Int = panel(Panel.PIG).locator(BARS).count()

    fun healthAxis(): List<String> =
        panel(Panel.HEALTH).locator(".recharts-yAxis text").allTextContents().map { it.trim().removeSuffix("%") }

    fun lineChart(item: Panel): Boolean = panel(item).locator(".recharts-line-curve").first().isVisible &&
        panel(item).locator(".recharts-bar").count() == 0

    fun cameraLegend(languageVi: Boolean = false): List<Legend> =
        panel(Panel.HEALTH, languageVi).locator(HEALTH_LABELS).all().mapNotNull { label ->
            val lines = label.locator("xpath=../..").visibleLines()
            val count = lines.firstNotNullOfOrNull { line ->
                HEALTH_COUNT.find(line)?.value?.replace(",", "")?.toIntOrNull()
            } ?: return@mapNotNull null
            val percent = lines.firstNotNullOfOrNull { PERCENT.find(it)?.value }
            Legend(label.innerText().trim(), count, percent)
        }

    fun cameraLegendColors(): List<CssColor.Rgba> =
        panel(Panel.HEALTH).locator(HEALTH_LABELS).all().map { colorOf(it.locator("xpath=preceding-sibling::*[1]"), "background-color") }

    fun liveSubtitle(languageVi: Boolean = false): String? =
        panel(Panel.LIVE, languageVi).visibleLines().firstOrNull { LIVE_COUNT.matches(it) }

    fun liveCount(languageVi: Boolean = false): Int? =
        liveSubtitle(languageVi)?.let { LIVE_COUNT.matchEntire(it)?.groupValues?.get(1)?.toIntOrNull() }

    fun liveDotColor(): CssColor.Rgba = colorOf(heading(LIVE_TITLE).locator("xpath=preceding-sibling::*[1]"), "background-color")

    fun clickLiveDetails() =
        panel(Panel.LIVE).getByText(DETAILS, Locator.GetByTextOptions().setExact(true)).click()

    fun liveRows(languageVi: Boolean = false): List<List<String>> =
        panel(Panel.LIVE, languageVi).locator(LIVE_ROWS).all().map { it.visibleLines() }

    /** Bảng Sự kiện High tìm theo tiêu đề do dev chốt. Cấu trúc khối và dòng chưa đối chiếu với DOM thật. */
    fun highBox(title: String) = boxOf(section(title))

    fun highHas(title: String, text: String): Boolean = section(title).getByText(text, Locator.GetByTextOptions().setExact(true))
        .filter(Locator.FilterOptions().setVisible(true)).count() > 0

    fun highRows(title: String): List<List<String>> = highLocator(title).all().map { row ->
        row.visibleLines().flatMap { it.split('\t') }.map(String::trim).filter(String::isNotEmpty)
    }

    /** Đưa dòng cuối của bảng vào khung nhìn; false khi dòng cuối không cuộn tới được. */
    fun scrollHighToBottom(title: String): Boolean {
        val last = highLocator(title).last()
        last.scrollIntoViewIfNeeded()
        return last.evaluate("""e => {
            const row = e.getBoundingClientRect();
            const hit = document.elementFromPoint(row.left + row.width / 2, row.top + row.height / 2);
            return !!hit && e.contains(hit);
        }""") == true
    }

    fun highHasPagination(title: String): Boolean = section(title).getByText(PAGINATION).count() > 0

    fun clickHighRow(title: String, detection: String) =
        section(title).getByText(detection, Locator.GetByTextOptions().setExact(true)).click()

    private fun highLocator(title: String): Locator {
        val table = section(title).locator("tbody tr:has(td:nth-child(2))")
        return if (section(title).locator("table").count() > 0) table else section(title).locator(LIVE_ROWS)
    }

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
        )
    }

    fun badgeColors(detection: String, badge: String): Pair<CssColor.Rgba, CssColor.Rgba> {
        val label = liveLabel(detection).locator("xpath=ancestor::*[self::a or self::button or contains(@class,'cursor-pointer')][1]")
            .getByText(badge, Locator.GetByTextOptions().setExact(true))
        return colorOf(label, "background-color") to colorOf(label, "color")
    }

    fun clickLiveRow(detection: String) = liveLabel(detection).click()

    fun trendPoint(index: Int): TrendTooltip? {
        val lines = chartTooltip(Panel.TREND, index)
        if (lines.size < 3 || lines[1] != TOTAL_VIOLATIONS) return null
        val total = lines[2].replace(",", "").toIntOrNull() ?: return null
        val breakdown = lines.drop(3).chunked(2).associate { pair ->
            if (pair.size != 2) return null
            pair[0] to (pair[1].replace(",", "").toIntOrNull() ?: return null)
        }
        val severity = breakdown.filterKeys { it in LEVELS }
        return TrendTooltip(lines.first(), total, breakdown - LEVELS, severity)
    }

    fun chartTooltip(item: Panel, index: Int, languageVi: Boolean = false): List<String> {
        val section = panel(item, languageVi)
        val tick = section.locator(X_TICKS).nth(index)
        val chart = section.locator(".recharts-wrapper")
        chart.scrollIntoViewIfNeeded()
        val tickBox = boxOf(tick) ?: return emptyList()
        val chartBox = boxOf(chart) ?: return emptyList()
        val x = tickBox.x + tickBox.width / 2
        val y = chartBox.y + chartBox.height / 2
        page.mouse().move(x, y)
        val tooltip = section.locator(TOOLTIP)
        return if (appears(tooltip, 1_000)) tooltip.visibleLines() else emptyList()
    }

    fun setDashboardRequestBlocked(blocked: Boolean) {
        if (blocked) page.route(DASHBOARD_ROUTE) { it.abort("blockedbyclient") } else page.unroute(DASHBOARD_ROUTE)
    }

    fun chartIsEmpty(item: Panel): Boolean = panel(item).evaluate(
        """e => {
            const bars = [...e.querySelectorAll('.recharts-bar-rectangle')];
            if (e.scrollWidth > e.clientWidth + 1 || /NaN|Infinity|undefined/.test(e.innerText)) return false;
            if (bars.length) return bars.every(b => b.getBoundingClientRect().height <= 1);
            const dots = [...e.querySelectorAll('.recharts-line-dot')];
            if (dots.length) {
                const baseline = e.querySelector('.recharts-xAxis .recharts-cartesian-axis-line');
                return !!baseline && dots.every(d => Math.abs(Number(d.getAttribute('cy')) - Number(baseline.getAttribute('y1'))) <= 1);
            }
            return !e.querySelector('.recharts-area-area, .recharts-area-curve, .recharts-dot, .recharts-line-curve');
        }"""
    ) == true

    /** Biểu đồ đường không vẽ điểm hay đoạn nào; khác [chartIsEmpty] ở chỗ điểm nằm ở mức 0 không được tính là trống. */
    fun chartIsBlank(item: Panel): Boolean = panel(item).evaluate(
        """e => !/NaN|Infinity|undefined/.test(e.innerText) && e.scrollWidth <= e.clientWidth + 1 &&
            !e.querySelector('.recharts-dot, .recharts-line-dot, .recharts-area-dot') &&
            [...e.querySelectorAll('.recharts-line-curve, .recharts-area-curve')].every(c => !(c.getAttribute('d') || '').trim())"""
    ) == true

    /** Chữ trong khối, bỏ phần trục và chú thích nằm trong vùng vẽ của biểu đồ. */
    fun textOutsideChart(item: Panel, languageVi: Boolean = false): List<String> = (panel(item, languageVi).evaluate(
        """e => {
            const walker = document.createTreeWalker(e, NodeFilter.SHOW_TEXT);
            const lines = [];
            for (let node = walker.nextNode(); node; node = walker.nextNode()) {
                const text = node.data.trim();
                if (text && !node.parentElement.closest('.recharts-wrapper') && node.parentElement.getClientRects().length) lines.push(text);
            }
            return lines;
        }"""
    ) as List<*>).map(Any?::toString)

    fun showsEmptyData(): Boolean = Panel.entries.filter { it != Panel.HEALTH }.any { item ->
        val block = panel(item)
        block.isVisible && (block.getByText(EMPTY_MESSAGE).first().isVisible ||
            (item != Panel.LIVE && chartDates(item).isNotEmpty() && chartIsEmpty(item)))
    }

    private fun retryButton(label: String) =
        page.getByRole(AriaRole.BUTTON, Page.GetByRoleOptions().setName(label).setExact(true))

    fun canRetry(label: String): Boolean = retryButton(label).isVisible

    fun retry(label: String) = retryButton(label).click()

    fun hasLoadError(): Boolean = page.getByText(LOAD_ERROR).filter(Locator.FilterOptions().setVisible(true)).count() > 0

    private fun liveLabel(detection: String, languageVi: Boolean = false): Locator =
        panel(Panel.LIVE, languageVi).getByText(detection, Locator.GetByTextOptions().setExact(true))

    private fun liveScroll(): Locator = panel(Panel.LIVE).locator("[class*='overflow-y-auto']").first()

    private fun panel(panel: Panel, languageVi: Boolean = false): Locator = section(if (languageVi) panel.vi else panel.en)

    private fun section(title: String): Locator =
        heading(title).locator("xpath=ancestor::div[contains(@class,'rounded-lg') and contains(@class,'border')][1]")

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
        const val WEEK = "7 days"
        const val MONTHS = "6 months"
        private val LEVELS = setOf("Critical", "High", "Medium", "Low")
        val LABELS = listOf("Active Cameras", "Offline Cameras", "Total Critical Events", "Pig In / Out")
        val LABELS_VI = listOf("Camera hoạt động", "Camera ngoại tuyến", "Tổng sự kiện nghiêm trọng", "Heo nhập / xuất")
        private val VALUE_PART = Regex("""[\d.,/\s—–-]+s?|s""")
        private val LIVE_COUNT = Regex("""(\d+) (?:events in the last 24 hours|sự kiện trong 24 giờ qua)""")
        private val HEALTH_COUNT = Regex("""^[\d,]+(?=\s+\(|$)""")
        private val UPDATED_AT = Regex("""\d{2}/\d{2}/\d{4}[ ,]+\d{2}:\d{2}:\d{2}""")
        private val PERCENT = Regex("""\d+(?:\.\d+)?%""")
        private val EMPTY_MESSAGE = java.util.regex.Pattern.compile("^(No|There are no) .*", java.util.regex.Pattern.CASE_INSENSITIVE)
        private val EMPTY_CHART = Regex("""(?:No (?:data|samples|records|cameras)\b.*|[—–-])""", RegexOption.IGNORE_CASE)
        private val INVALID_CHART = Regex("""\b(?:NaN|Infinity|undefined|Loading)\b""", RegexOption.IGNORE_CASE)
        private val LOAD_ERROR = java.util.regex.Pattern.compile("^(?:Failed to load|Unable to load|Could not load|Error loading).*(?:dashboard|data)", java.util.regex.Pattern.CASE_INSENSITIVE)
        private val PAGINATION = java.util.regex.Pattern.compile("^(?:Next|Previous|Load more|Page \\d+)$", java.util.regex.Pattern.CASE_INSENSITIVE)
        private const val X_TICKS = ".recharts-xAxis .recharts-cartesian-axis-tick text"
        private const val HEALTH_LABELS = "span:text-is('Online'), span:text-is('Offline'), span:text-is('Trực tuyến'), span:text-is('Ngoại tuyến')"
        private const val LIVE_ROWS = "[class*='overflow-y-auto'] :is(a,button,[class*='cursor-pointer']):has(svg)"
        private const val TOTAL_VIOLATIONS = "Total violations"
        private const val BARS = ".recharts-bar-rectangle path.recharts-rectangle"
        private const val TOOLTIP = ".recharts-tooltip-wrapper:visible"
        private const val DASHBOARD_ROUTE = "**/api/dashboard*"
    }
}
