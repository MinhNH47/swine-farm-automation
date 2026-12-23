package com.nextrobotics.swinefarm.pages.events

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.options.AriaRole
import com.microsoft.playwright.options.SelectOption
import com.nextrobotics.swinefarm.core.base.BasePage
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.utils.CssColor
import com.nextrobotics.swinefarm.core.utils.TextMatch
import com.nextrobotics.swinefarm.pages.common.readMetricValue
import com.nextrobotics.swinefarm.pages.common.visibleLines
import java.util.regex.Pattern

/**
 * Trang AI Events (`/events`): bảng event, mỗi dòng có mã event (link), các ô thông tin và
 * 3 nút thao tác "View Evidence" (link), "Resolved", "Mark as False Positive".
 */
class EventsPage(tab: Page? = null) : BasePage(tab) {

    data class FirstEvent(val detection: String, val severity: String, val time: List<String>)
    data class TimePosition(val page: Int, val row: Int, val lines: List<String>)

    fun timeLines(detection: String): List<String> = columnLines(rowForDetection(detection), TIME)

    fun firstEvent(): FirstEvent? {
        val row = dataRows().first()
        val detection = columnLines(row, DETECTION).joinToString(" ")
        val severity = columnLines(row, SEVERITY).joinToString(" ")
        val time = columnLines(row, TIME)
        return if (detection.isEmpty() || severity.isEmpty() || time.isEmpty()) null else FirstEvent(detection, severity, time)
    }

    fun timeTextFits(detection: String): Boolean {
        val cell = column(rowForDetection(detection), TIME) ?: return false
        if (!cell.isVisible) return false
        cell.scrollIntoViewIfNeeded()
        return cell.evaluate(
            """el => {
                const b = el.getBoundingClientRect();
                const range = document.createRange(); range.selectNodeContents(el);
                return [...range.getClientRects()].every(r => r.width > 0 && r.left >= b.left - 1 && r.right <= b.right + 1)
                    && el.scrollWidth <= el.clientWidth + 1;
            }""",
        ) == true
    }

    fun usesUnfilteredDefaults(): Boolean {
        val selected = page.locator("select option:checked").allTextContents().map(String::trim)
        return "All Severity" in selected && "All Status" in selected &&
            ALL_TIME in selected
    }

    fun hasSelectedFilter(label: String): Boolean {
        val select = selectWithOption(label)
        return select.isVisible && select.locator("option:checked").innerText().trim() == label
    }

    data class Labels(val severity: String, val status: String, val severityColors: List<CssColor.Rgba>,
        val statusColors: List<CssColor.Rgba>)

    fun labels(detection: String): Labels? {
        val row = rowForDetection(detection)
        val severity = column(row, SEVERITY)?.locator("span").firstVisible() ?: return null
        val status = column(row, STATUS)?.locator("span").firstVisible() ?: return null
        return Labels(severity.innerText().trim(), status.innerText().trim(), labelColors(severity), labelColors(status))
    }

    fun rowSeverities(): List<String> = dataRows().all().map { columnLines(it, SEVERITY).joinToString(" ") }

    fun type(detection: String): String? = columnLines(rowForDetection(detection), EVENT_TYPE).singleOrNull()

    fun zone(detection: String): String? = columnLines(rowForDetection(detection), ZONE).singleOrNull()

    fun hasTypeColumn(heading: String): Boolean =
        page.getByRole(AriaRole.COLUMNHEADER, Page.GetByRoleOptions().setName(heading).setExact(true)).isVisible

    fun filterOptions(label: String): List<String> {
        val select = selectWithOption(label, equivalent = true)
        select.click()
        return try {
            select.locator("option").allTextContents().map(String::trim)
        } finally {
            select.press("Escape")
        }
    }

    /** Khoanh đúng dropdown và thao tác theo ý nghĩa của nhãn. Các kiểm chữ vẫn đọc nhãn gốc. */
    fun selectFilter(placeholder: String, label: String) {
        val select = selectWithOption(placeholder, equivalent = true)
        check(appears(select)) { "Không thấy dropdown có nhãn $placeholder" }
        val option = select.locator("option").allTextContents().map(String::trim)
            .singleOrNull { optionPattern(label).matcher(it).matches() }
            ?: throw IllegalStateException("Không tìm thấy đúng một lựa chọn $label trong $placeholder")
        select.selectOption(SelectOption().setLabel(option))
    }

    fun hasSelectedEquivalentFilter(label: String): Boolean {
        val select = selectWithOption(label, equivalent = true)
        return select.isVisible && optionPattern(label).matcher(select.locator("option:checked").innerText().trim()).matches()
    }

    fun toggleFilters(label: String) = filterButton(label).click()

    fun resetFilters(label: String) = filterButton(label).click()

    fun countLine(): String? = countLocator().takeIf { it.isVisible }?.innerText()?.trim()

    private fun countLocator(): Locator = page.getByText(COUNT_LINE).filter(Locator.FilterOptions().setVisible(true)).first()

    fun falsePositiveRate(vietnamese: Boolean): String? =
        readMetricValue(page.getByText(if (vietnamese) RATE_VI else RATE_EN, Page.GetByTextOptions().setExact(true)).first())

    fun summaryValues(): List<String> = summaryHeadings().allInnerTexts().map(String::trim)

    fun summaryLabelsFit(): Boolean = summaryHeadings().evaluateAll(
        """headings => headings.length === 4 && headings.every(value => {
            const box = value.closest('[class*=rounded]') || value.parentElement;
            const label = [...box.querySelectorAll('p,span')].find(e => e !== value && !e.children.length && /[A-Za-zÀ-ỹ]/.test(e.innerText));
            if (!label) return false;
            const b = box.getBoundingClientRect(), v = value.getBoundingClientRect();
            const range = document.createRange(); range.selectNodeContents(label);
            const rects = [...range.getClientRects()].filter(r => r.width && r.height);
            return rects.length > 0 && rects.every(r => r.left >= b.left - 1 && r.right <= b.right + 1 &&
                r.top >= b.top - 1 && r.bottom <= b.bottom + 1 &&
                (r.bottom <= v.top + 1 || r.top >= v.bottom - 1 || r.right <= v.left + 1 || r.left >= v.right - 1));
        })""",
    ) == true

    private fun summaryHeadings(): Locator = page.getByRole(AriaRole.HEADING)
        .filter(Locator.FilterOptions().setHasText(SUMMARY_VALUE)).filter(Locator.FilterOptions().setVisible(true))

    private fun labelColors(label: Locator): List<CssColor.Rgba> =
        listOf(effectiveBackground(label), colorOf(label, "color"))

    private fun filterButton(label: String): Locator =
        page.getByRole(AriaRole.BUTTON, Page.GetByRoleOptions().setName(label).setExact(true))

    private fun Locator?.firstVisible(): Locator? = this?.filter(Locator.FilterOptions().setVisible(true))
        ?.first()?.takeIf { it.isVisible }

    fun chooseAllTime(): Boolean {
        val range = selectWithOption(ALL_TIME)
        if (!range.isVisible) return false
        range.selectOption(SelectOption().setLabel(ALL_TIME))
        return range.locator("option:checked").innerText().trim() == ALL_TIME
    }

    fun chooseMostRecent(): Boolean {
        selectWithOption(RECENT).selectOption(SelectOption().setLabel(RECENT))
        return hasSelectedFilter(RECENT)
    }

    /** Tìm theo mô tả của lượt chạy trong bảng phân trang, giữ thứ tự trang/dòng đang hiển thị. */
    fun findTimes(detections: Set<String>): Map<String, TimePosition> {
        val found = mutableMapOf<String, TimePosition>()
        val first = page.getByRole(AriaRole.BUTTON, Page.GetByRoleOptions().setName(FIRST_PAGE).setExact(true))
        if (first.isVisible && first.isEnabled) changePage(first)
        var pageIndex = 0
        val next = page.getByRole(AriaRole.BUTTON, Page.GetByRoleOptions().setName(NEXT_PAGE).setExact(true))
        do {
            for (detection in detections - found.keys) {
                val row = rowForDetection(detection)
                if (row.isVisible) {
                    val code = codeLink(row).innerText().trim()
                    val index = dataRows().all().indexOfFirst { codeLink(it).visibleLines().singleOrNull() == code }
                    if (index >= 0) found[detection] = TimePosition(pageIndex, index, columnLines(row, TIME))
                }
            }
            pageIndex++
        } while (found.size != detections.size && next.isVisible && next.isEnabled && changePage(next))
        return found
    }

    fun changeStatus(detection: String, status: String) {
        val label = if (status == RESOLVED) RESOLVED else MARK_FALSE_POSITIVE
        rowForDetection(detection).getByRole(
            AriaRole.BUTTON, Locator.GetByRoleOptions().setName(label).setExact(true),
        ).click()
    }

    fun status(detection: String): String? = columnLines(rowForDetection(detection), STATUS).singleOrNull()

    private fun selectWithOption(label: String, equivalent: Boolean = false): Locator {
        val options = Page.GetByRoleOptions().setIncludeHidden(true)
        if (equivalent) options.setName(optionPattern(label)) else options.setName(label).setExact(true)
        return page.locator("select:visible")
            .filter(Locator.FilterOptions().setHas(page.getByRole(AriaRole.OPTION, options))).first()
    }

    private fun optionPattern(label: String): Pattern = Pattern.compile(
        "^" + label.split('-', '–').joinToString("[-–]") { TextMatch.escape(it) } + "$",
        Pattern.CASE_INSENSITIVE,
    )

    /** null means the list did not finish loading or pagination failed. */
    fun scanNewestRows(matches: (List<String>, Row) -> Boolean): Boolean? {
        val next = filterButton(NEXT_PAGE)
        if (!waitUntil { count() != null }) return null
        val seen = mutableSetOf<String>()
        while (true) {
            val rows = rows()
            val count = count() ?: return null
            if (rows.isEmpty()) return if (count.total == 0) false else null
            if (!seen.add(rows.first().id)) return null
            val headers = columns()
            if (rows.any { matches(headers, it) }) return true
            if (count.to >= count.total) return false
            if (!next.isVisible || !next.isEnabled || !changePage(next)) return null
        }
    }

    private fun changePage(button: Locator): Boolean {
        val before = codeLink(dataRows().first()).visibleLines().singleOrNull()
        button.click()
        return waitUntil {
            val current = codeLink(dataRows().first()).visibleLines().singleOrNull()
            current != null && current != before
        }
    }

    private fun column(row: Locator, labels: Set<String>): Locator? {
        val index = page.getByRole(AriaRole.COLUMNHEADER).allInnerTexts().indexOfFirst { it.trim().uppercase() in labels }
        return index.takeIf { it >= 0 }?.let { row.getByRole(AriaRole.CELL).nth(it) }
    }

    private fun columnLines(row: Locator, labels: Set<String>): List<String> =
        column(row, labels)?.visibleLines().orEmpty()

    fun open(): EventsPage {
        navigate(PATH)
        return this
    }

    fun isTableVisible(): Boolean = page.getByRole(AriaRole.TABLE).first().isVisible

    /** Chờ bảng có ít nhất 1 dòng dữ liệu; false khi hết giờ. */
    fun waitForRows(timeoutMs: Number = 15_000): Boolean = appears(dataRows().first(), timeoutMs)

    /** Bấm icon mắt ("View Evidence") ở dòng đầu bảng. */
    fun clickViewFirstRow() {
        viewLink(dataRows().first()).click()
    }

    fun rowHasDetection(index: Int, detectedObject: String): Boolean =
        dataRows().nth(index).getByRole(
            AriaRole.CELL, Locator.GetByRoleOptions().setName(detectedObject).setExact(true),
        ).isVisible

    fun clickViewEvidence(detectedObject: String) {
        viewLink(rowForDetection(detectedObject)).click()
    }

    fun eventCode(detectedObject: String): String = codeLink(rowForDetection(detectedObject)).innerText().trim()

    fun clickEventCode(detectedObject: String) {
        codeLink(rowForDetection(detectedObject)).click()
    }

    fun hasDetection(detectedObject: String): Boolean = rowForDetection(detectedObject).isVisible

    private fun rowForDetection(detectedObject: String): Locator =
        dataRows().filter(Locator.FilterOptions().setHas(page.getByRole(
            AriaRole.CELL, Page.GetByRoleOptions().setName(detectedObject).setExact(true),
        )))

    private fun codeLink(row: Locator): Locator =
        row.getByRole(AriaRole.LINK, Locator.GetByRoleOptions().setName(EVENT_CODE))


    data class RowFields(val severity: String, val type: String, val zone: String, val status: String)

    data class Colors(val background: CssColor.Rgba, val text: CssColor.Rgba)

    data class ButtonState(val disabled: Boolean, val opacity: Double, val colors: Colors)

    data class TableColors(
        val renderedHeader: String,
        val header: Colors,
        val rowBackground: CssColor.Rgba,
        val rowBorder: CssColor.Rgba,
        val rowBorderWidth: Double,
    )

    fun waitForEvent(marker: String, timeoutMs: Number = EnvConfig.defaultTimeoutMs): Boolean =
        appears(rowForDetection(marker), timeoutMs)

    fun fields(marker: String): RowFields {
        val cells = rowForDetection(marker).getByRole(AriaRole.CELL).allInnerTexts()
        return RowFields(cells[2], cells[3], cells[4], cells[8])
    }

    fun setResolved(marker: String) = button(rowForDetection(marker), RESOLVED).click()

    fun setFalsePositive(marker: String) = button(rowForDetection(marker), MARK_FALSE_POSITIVE).click()

    fun waitForStatus(marker: String, status: String): Boolean =
        appears(rowForDetection(marker).getByRole(AriaRole.CELL, Locator.GetByRoleOptions().setName(status).setExact(true)))

    /** PoC: đọc nhãn lọc đang chọn, gồm 2 dropdown mức và trạng thái. */
    fun selectedFilters(): List<String> =
        page.locator("select").evaluateAll("els => els.slice(0, 2).map(e => e.selectedOptions[0]?.textContent.trim())")
            .let { it as List<*> }.map { it.toString() }

    fun noSelection(): Boolean = page.getByRole(AriaRole.TABLE).locator("input[type=checkbox]:checked").count() == 0

    fun resolvedButtonState(marker: String): ButtonState = stateOf(button(rowForDetection(marker), RESOLVED))

    fun bulkActionsStayDisabled(): Boolean = listOf(RESOLVE_SELECTED, MARK_FALSE_POSITIVE).all { name ->
        val action = bulkButton(name)
        val before = stateOf(action)
        if (!before.disabled) return@all false
        action.scrollIntoViewIfNeeded()
        val box = boxOf(action) ?: return@all false
        val x = box.x + box.width / 2
        val y = box.y + box.height / 2
        page.mouse().move(x, y)
        val hovered = stateOf(action)
        page.mouse().click(x, y)
        val unchanged = noSelection() && !page.getByRole(AriaRole.DIALOG).first().isVisible
        kotlin.math.abs(before.opacity - DISABLED_OPACITY) <= 0.01 && before == hovered && unchanged
    }

    fun badgeColors(marker: String, label: String): Colors =
        colors(rowForDetection(marker).getByText(label, Locator.GetByTextOptions().setExact(true)))

    fun tableColors(): TableColors {
        val header = page.getByRole(AriaRole.COLUMNHEADER, Page.GetByRoleOptions().setName(EVENT_ID))
        val row = dataRows().first()
        val firstCell = row.getByRole(AriaRole.CELL).first()
        val line = if (borderWidth(firstCell) > 0) firstCell else row
        val text = header.innerText().let {
            if (header.evaluate("e => getComputedStyle(e).textTransform") == "uppercase") it.uppercase() else it
        }
        return TableColors(
            text,
            Colors(effectiveBackground(header), colorOf(header, "color")),
            effectiveBackground(firstCell),
            colorOf(line, "border-bottom-color"),
            borderWidth(line),
        )
    }

    private fun borderWidth(locator: Locator): Double =
        (locator.evaluate("e => parseFloat(getComputedStyle(e).borderBottomWidth) || 0") as Number).toDouble()

    private fun stateOf(locator: Locator): ButtonState =
        ButtonState(locator.isDisabled, (locator.evaluate("e => Number(getComputedStyle(e).opacity)") as Number).toDouble(), colors(locator))

    private fun colors(locator: Locator): Colors = Colors(colorOf(locator, "background-color"), colorOf(locator, "color"))

    private fun button(row: Locator, name: String): Locator =
        row.getByRole(AriaRole.BUTTON, Locator.GetByRoleOptions().setName(name).setExact(true))

    // ── Locator (theo aria snapshot) ──────────────────────────────────────────

    /** Dòng dữ liệu: row có cell (bỏ dòng tiêu đề). */
    private fun dataRows(): Locator =
        page.getByRole(AriaRole.ROW).filter(Locator.FilterOptions().setHas(page.getByRole(AriaRole.CELL)))

    private fun viewLink(row: Locator): Locator =
        row.getByRole(AriaRole.LINK, Locator.GetByRoleOptions().setName(VIEW_NAME)).first()

    data class Count(val from: Int, val to: Int, val total: Int)
    data class Metric(val label: String, val value: String, val icon: Boolean, val color: CssColor.Rgba)
    data class Row(val id: String, val code: String, val values: List<String>)
    data class ListResponse(
        val query: Map<String, List<String>>,
        val result: com.nextrobotics.swinefarm.core.base.ApiResult,
        val summary: com.nextrobotics.swinefarm.core.base.ApiResult? = null,
    )

    fun heading(vietnamese: Boolean = false): Boolean = appears(
        page.getByRole(AriaRole.HEADING, Page.GetByRoleOptions().setName(
            if (vietnamese) "Hộp thư sự kiện AI" else "AI Event Inbox",
        ).setExact(true)), 10_000,
    )

    fun textVisible(text: String): Boolean =
        page.getByText(text, Page.GetByTextOptions().setExact(true))
            .filter(Locator.FilterOptions().setVisible(true)).first().isVisible

    fun hasButton(name: String): Boolean =
        filterButton(name).filter(Locator.FilterOptions().setVisible(true)).first().isVisible

    fun filterLabels(): List<String> =
        page.locator("label").allInnerTexts().map(String::trim)

    fun filterButtonColors(name: String): Colors = colors(filterButton(name))
    fun filterIconClasses(name: String): Set<String> {
        val icon = filterButton(name).locator("svg").first()
        return if (icon.isVisible) icon.getAttribute("class").orEmpty().split(' ').toSet() else emptySet()
    }

    data class ColumnStyle(val background: CssColor.Rgba, val color: CssColor.Rgba, val uppercase: Boolean)

    fun columnStyles(): List<ColumnStyle> = page.getByRole(AriaRole.COLUMNHEADER).all().map { header ->
        ColumnStyle(effectiveBackground(header), colorOf(header, "color"),
            header.innerText().trim().let { it == it.uppercase(java.util.Locale.ROOT) })
    }

    fun advancedFilterCount(): Int {
        val first = selectWithOption("All Types")
        if (!first.isVisible) return 0
        return first.evaluate(
            """e => {
                const row = e.getBoundingClientRect();
                return [...document.querySelectorAll('select')].filter(s => {
                    const box = s.getBoundingClientRect();
                    return box.width > 0 && box.height > 0 && box.top < row.bottom && box.bottom > row.top;
                }).length;
            }""",
        ).let { (it as Number).toInt() }
    }

    fun primaryFilterBoxes(filter: String, reset: String) = listOf(
        boxOf(selectWithOption("All Severity")), boxOf(selectWithOption("All Status")),
        boxOf(filterButton(filter)), boxOf(filterButton(reset)),
    )

    fun advancedFilterBoxes(options: List<String>) = options.map { boxOf(selectWithOption(it)) }

    fun countAndSortBoxes(sort: String) = boxOf(countLocator()) to boxOf(selectWithOption(sort))

    fun footerBoxes(bulk: String, firstPage: String) = boxOf(bulkButton(bulk)) to boxOf(filterButton(firstPage))

    fun metrics(): List<Metric> = summaryHeadings().all().map { value ->
        val card = value.locator("xpath=ancestor::*[contains(@class,'rounded')][1]")
        Metric(
            card.locator("p").first().visibleLines().singleOrNull().orEmpty(),
            value.innerText().trim(),
            card.locator("svg").first().isVisible,
            colorOf(value, "color"),
        )
    }

    fun metricBoxes() = summaryHeadings().all().map { boxOf(it.locator("xpath=ancestor::*[contains(@class,'rounded')][1]")) }

    fun count(): Count? {
        val match = COUNT_LINE.matcher(countLine() ?: return null)
        if (!match.matches()) return null
        fun number(group: Int) = match.group(group).filter(Char::isDigit).toInt()
        return Count(number(1), number(2), number(3))
    }

    fun selectedCount(): Int = dataRows().locator("input[type=checkbox]:checked").count()

    fun selectedIds(): Set<String> = dataRows().filter(Locator.FilterOptions().setHas(page.locator("input[type=checkbox]:checked")))
        .all().mapNotNull { codeLink(it).getAttribute("href")?.substringAfterLast('/') }.toSet()

    fun rowId(marker: String): String? = codeLink(rowForDetection(marker)).getAttribute("href")?.substringAfterLast('/')

    fun confirmOnlyFixturePage(markers: Set<String>): Boolean = rows().let { rows ->
        rows.size == markers.size && rows.map { it.values[6] }.toSet() == markers
    }

    fun selectionCounter(): Pair<Int, CssColor.Rgba>? {
        val counter = page.getByText(SELECTION_COUNTER).filter(Locator.FilterOptions().setVisible(true)).first()
        if (!counter.isVisible) return null
        val amount = SELECTION_COUNTER.matcher(counter.innerText())
        return if (amount.find()) amount.group(1).toInt() to colorOf(counter, "color") else null
    }

    fun columns(): List<String> = page.getByRole(AriaRole.COLUMNHEADER).allInnerTexts().map(String::trim)

    fun rows(): List<Row> {
        val records = dataRows().evaluateAll(
            """rows => rows.filter(row => row.getClientRects().length).flatMap(row => {
                const link = row.querySelector('a[href^="/events/"]');
                return link ? [[link.getAttribute('href').split('/').at(-1), link.innerText.trim(),
                    [...row.querySelectorAll('td')].map(cell => cell.innerText.trim())]] : [];
            })""",
        ) as List<*>
        return records.map { record ->
            val columns = record as List<*>
            Row(columns[0].toString(), columns[1].toString(), (columns[2] as List<*>).map(Any?::toString))
        }
    }

    fun movePointerOffFilters() = page.mouse().move(0.0, 0.0)

    fun captureList(
        expected: Map<String, String>, absent: Set<String>, requireSummary: Boolean = false, action: () -> Unit,
    ): ListResponse? {
        var response: com.microsoft.playwright.Response? = null
        val requested = mutableSetOf<com.microsoft.playwright.Request>()
        val summaryRequests = mutableSetOf<com.microsoft.playwright.Request>()
        val summaryResponses = mutableListOf<com.microsoft.playwright.Response>()
        val start = java.util.function.Consumer<com.microsoft.playwright.Request> { request ->
            if (requireSummary && request.method() == "GET" && apiPath(request.url()) == "/api/events/summary") {
                summaryRequests.add(request)
            }
            if (request.method() == "GET" && apiPath(request.url()) == "/api/events") {
                val query = listQuery(request.url())
                if (expected.all { (key, value) -> query[key] == listOf(value) } && absent.none(query::containsKey)) {
                    requested.add(request)
                }
            }
        }
        val finished = java.util.function.Consumer<com.microsoft.playwright.Response> {
            if (it.request() in requested && response == null) response = it
            if (it.request() in summaryRequests) summaryResponses.add(it)
        }
        page.onRequest(start)
        page.onResponse(finished)
        try {
            action()
            if (!waitUntil(5_000) { response != null }) return null
            val received = response ?: return null
            val query = listQuery(received.url())
            var summary: com.microsoft.playwright.Response? = null
            if (requireSummary) {
                val filters = query - LIST_CONTROLS
                waitUntil(5_000) {
                    summary = summaryResponses.firstOrNull { listQuery(it.url()) == filters }
                    summary != null
                }
            }
            return ListResponse(query, com.nextrobotics.swinefarm.core.base.ApiResult(received.status(), received.text()),
                summary?.let { com.nextrobotics.swinefarm.core.base.ApiResult(it.status(), it.text()) })
        } finally {
            page.offRequest(start)
            page.offResponse(finished)
        }
    }

    private fun listQuery(url: String): Map<String, List<String>> =
        java.net.URI(url).rawQuery.orEmpty().split('&').mapNotNull { parameter ->
            val key = parameter.substringBefore('=')
            if (key !in LIST_QUERY) return@mapNotNull null
            key to java.net.URLDecoder.decode(parameter.substringAfter('=', ""), Charsets.UTF_8)
        }.groupBy({ it.first }, { it.second })

    fun paging(name: String): ButtonState = stateOf(filterButton(name))
    fun pageNumbers(): List<String> = page.getByRole(
        AriaRole.BUTTON, Page.GetByRoleOptions().setName(PAGE_NUMBER),
    ).allInnerTexts()

    fun clickPage(name: String) = filterButton(name).click()

    fun rowSelectionColors(marker: String): Pair<CssColor.Rgba, CssColor.Rgba> {
        val row = rowForDetection(marker)
        return colorOf(row, "background-color") to colorOf(row.locator("input[type=checkbox]"), "accent-color")
    }

    private fun rowCheckbox(marker: String) = rowForDetection(marker).getByRole(AriaRole.CHECKBOX)
    fun selectRow(marker: String) = rowCheckbox(marker).check()
    fun selectPageRows() = page.getByRole(AriaRole.COLUMNHEADER)
        .getByRole(AriaRole.CHECKBOX).check()

    fun bulkLabelVisible(): Boolean = page.getByText(BULK_LABEL)
        .filter(Locator.FilterOptions().setVisible(true)).first().isVisible

    fun bulkActionVisible(name: String): Boolean = bulkButton(name).first().isVisible

    fun bulkState(name: String): ButtonState = stateOf(bulkButton(name))
    fun bulkChange(name: String) = bulkButton(name).click()

    fun timeUsesSecondaryStyle(marker: String): Boolean = column(rowForDetection(marker), TIME)?.evaluate(
        """cell => {
            const labels = [...cell.querySelectorAll('*')].filter(e => e.children.length === 0 && e.getClientRects().length);
            const date = labels.find(e => /^\d{2}\/\d{2}\/\d{4}$/.test(e.innerText.trim()));
            const time = labels.find(e => /^\d{2}:\d{2}:\d{2}$/.test(e.innerText.trim()));
            if (!date || !time || time.getBoundingClientRect().top <= date.getBoundingClientRect().top) return false;
            const dateStyle = getComputedStyle(date), timeStyle = getComputedStyle(time);
            return parseFloat(timeStyle.fontSize) < parseFloat(dateStyle.fontSize) ||
                (parseFloat(timeStyle.fontSize) <= parseFloat(dateStyle.fontSize) && timeStyle.color !== dateStyle.color);
        }""",
    ) == true

    fun actionIconClasses(marker: String): List<String> =
        column(rowForDetection(marker), setOf("ACTIONS"))?.locator("button:visible svg, a:visible svg")
            ?.evaluateAll("els => els.map(e => e.getAttribute('class') || '')")
            .let { it as? List<*> }.orEmpty().map { it.toString() }

    fun rowActionNames(marker: String): List<String> =
        column(rowForDetection(marker), setOf("ACTIONS"))?.locator("button,a")?.evaluateAll(
            "els => els.map(e => e.title || e.getAttribute('aria-label') || e.innerText.trim())",
        ).let { it as? List<*> }.orEmpty().map { it.toString() }

    fun falsePositiveButtonState(marker: String): ButtonState = stateOf(button(rowForDetection(marker), MARK_FALSE_POSITIVE))

    fun attemptDisabledRowAction(marker: String, name: String) = clickPointer(button(rowForDetection(marker), name))
    fun rowSelectionVisible(marker: String): Boolean = rowCheckbox(marker).isVisible

    fun rowTooltip(marker: String, name: String): String? {
        val action = button(rowForDetection(marker), name)
        action.hover()
        return action.getAttribute("title") ?: page.getByRole(AriaRole.TOOLTIP).first().visibleLines().singleOrNull()
    }

    fun rowContextHasReset(marker: String): Boolean {
        rowForDetection(marker).click(Locator.ClickOptions().setButton(com.microsoft.playwright.options.MouseButton.RIGHT))
        return page.getByRole(AriaRole.MENUITEM).filter(Locator.FilterOptions().setHasText("Reset to New")).first().isVisible
    }

    fun dialogVisible(): Boolean = page.getByRole(AriaRole.DIALOG).first().isVisible

    fun viewAt(index: Int) = viewLink(dataRows().nth(index)).click()

    fun viewById(id: String): Boolean {
        val row = dataRows().all().singleOrNull { codeLink(it).getAttribute("href")?.substringAfterLast('/') == id }
            ?: return false
        viewLink(row).click()
        return true
    }
    fun codeAt(index: Int) = codeLink(dataRows().nth(index)).click()
    fun browserBack() { page.goBack() }

    fun noteLines(marker: String): List<String> =
        column(rowForDetection(marker), setOf("NOTE"))?.evaluate(
            """el => {
                const walker = document.createTreeWalker(el, NodeFilter.SHOW_TEXT);
                const lines = new Map();
                const visible = [...el.querySelectorAll('*'), el].filter(e => {
                    const s = getComputedStyle(e); return s.overflowY === 'hidden' || s.overflowY === 'clip';
                }).map(e => e.getBoundingClientRect());
                while (walker.nextNode()) {
                    const node = walker.currentNode;
                    for (let i = 0; i < node.length; i++) {
                        const range = document.createRange();
                        range.setStart(node, i); range.setEnd(node, i + 1);
                        const r = range.getBoundingClientRect();
                        if (!r.width || visible.some(v => r.top >= v.bottom - 1 || r.bottom <= v.top + 1)) continue;
                        lines.set(r.top, (lines.get(r.top) || '') + node.data[i]);
                    }
                }
                return [...lines.values()].map(s => s.trim()).filter(Boolean);
            }""",
        ).let { it as? List<*> }.orEmpty().map { it.toString() }

    fun codeFont(marker: String): String =
        codeLink(rowForDetection(marker)).evaluate("e => getComputedStyle(e).fontFamily").toString()

    fun codeColor(marker: String): CssColor.Rgba = colorOf(codeLink(rowForDetection(marker)), "color")

    fun cameraHasIcon(marker: String): Boolean =
        column(rowForDetection(marker), setOf("CAMERA"))?.locator("svg")?.first()?.isVisible == true

    fun scrollTableToActions(): Boolean = table().evaluate(
        """e => {
            for (let box = e.parentElement; box && box !== document.body; box = box.parentElement) {
                if (!/auto|scroll/.test(getComputedStyle(box).overflowX) || box.scrollWidth <= box.clientWidth) continue;
                box.scrollLeft = box.scrollWidth;
                const actions = e.querySelector('thead th:last-child').getBoundingClientRect();
                return box.scrollLeft > 0 && actions.right <= box.getBoundingClientRect().right + 1;
            }
            return false;
        }""",
    ) == true

    fun tapResolved(marker: String) = button(rowForDetection(marker), RESOLVED).tap()
    fun tapEventCode(marker: String) = codeLink(rowForDetection(marker)).tap()

    private fun table(): Locator = page.getByRole(AriaRole.TABLE).first()

    private fun bulkButton(name: String): Locator = filterButton(name)
        .filter(Locator.FilterOptions().setHasText(name))

    private fun clickPointer(action: Locator) {
        action.scrollIntoViewIfNeeded()
        val box = requireNotNull(boxOf(action)) { "Không tìm được vị trí nút cần kiểm tra" }
        page.mouse().click(box.x + box.width / 2, box.y + box.height / 2)
    }

    private fun apiPath(url: String): String = com.nextrobotics.swinefarm.core.utils.NetworkRecorder.pathOf(url)

    companion object {
        private val BULK_LABEL = Pattern.compile("^Bulk(?: actions?)?:?$", Pattern.CASE_INSENSITIVE)
        private val SELECTION_COUNTER = Pattern.compile("""·\s*(\d+)\s+(?:selected|đã chọn)""", Pattern.CASE_INSENSITIVE)
        private val PAGE_NUMBER = Pattern.compile("^\\d+$")
        private val LIST_CONTROLS = setOf("limit", "offset", "sort", "sortBy", "sortOrder")
        private val LIST_QUERY = setOf("limit", "offset", "severity", "status", "eventType", "zone", "camera", "cameraId",
            "sort", "sortBy", "sortOrder", "from", "to", "startTime", "endTime", "timeRange")

        const val PATH = "/events"
        const val RESOLVED = "Resolved"
        const val FALSE_POSITIVE = "False Positive"
        private const val MARK_FALSE_POSITIVE = "Mark as False Positive"
        private const val RATE_EN = "False Positive Rate"
        private const val RATE_VI = "Tỷ lệ báo động giả"
        private const val ALL_TIME = "All time"
        private const val RECENT = "Most recent"
        private const val FIRST_PAGE = "First page"
        private const val NEXT_PAGE = "Next"
        private val TIME = setOf("TIME", "THỜI GIAN")
        private val COUNT_LINE = Pattern.compile("""^\s*(\d+)\s*[–-]\s*(\d+)\s*/\s*(\d[\d,. ]*)(?:\s+\p{L}.*)?$""")
        private val SUMMARY_VALUE = Pattern.compile("""^\s*(?:—|\d[\d,. ]*%?)\s*$""")
        private val EVENT_TYPE = setOf("EVENT TYPE", "LOẠI SỰ KIỆN")
        private val ZONE = setOf("ZONE", "KHU VỰC")
        private val STATUS = setOf("STATUS", "TRẠNG THÁI")
        private val DETECTION = setOf("DETECTED", "PHÁT HIỆN")
        private val SEVERITY = setOf("SEVERITY", "MỨC ĐỘ")
        private val EVENT_CODE = Pattern.compile("^EVT-[A-Za-z0-9-]+$")
        const val NEW_EVENTS = "New Events"
        const val DISABLED_OPACITY = 0.4
        private const val EVENT_ID = "Event ID"
        private const val RESOLVE_SELECTED = "Resolve Selected"
        private val VIEW_NAME = Pattern.compile("^(View Evidence|Xem bằng chứng)$", Pattern.CASE_INSENSITIVE)

        /** Thời gian chờ mặc định khi mở trang chi tiết (TC: tối đa 5 giây). */
        val DETAIL_TIMEOUT_MS: Int get() = minOf(5_000, EnvConfig.defaultTimeoutMs)
    }
}
