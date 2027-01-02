package com.nextrobotics.swinefarm.pages.common

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.options.AriaRole
import com.nextrobotics.swinefarm.core.base.BasePage

class PigCountingHistoryPage(tab: Page? = null) : BasePage(tab) {
    data class Session(val id: String, val direction: String, val aiCount: Int)

    fun openHistory() {
        page.getByRole(AriaRole.BUTTON, Page.GetByRoleOptions().setName(HISTORY).setExact(true)).click()
    }

    fun rows(): List<Session> {
        val headers = table().getByRole(AriaRole.COLUMNHEADER).allInnerTexts().map { it.trim().uppercase() }
        val indexes = COLUMNS.map(headers::indexOf)
        if (indexes.any { it < 0 }) return emptyList()
        val (id, direction, count) = indexes
        return table().getByRole(AriaRole.ROW).all().mapNotNull { row ->
            val fields = row.getByRole(AriaRole.CELL).allInnerTexts().map(String::trim)
            val aiCount = fields.getOrNull(count)?.replace(",", "")?.toIntOrNull() ?: return@mapNotNull null
            Session(fields[id], fields[direction].lowercase(), aiCount)
        }
    }

    fun hasNext() = page.getByRole(AriaRole.BUTTON, Page.GetByRoleOptions()
        .setName(java.util.regex.Pattern.compile("(?i)^next( page)?$"))).first().let { it.isVisible && it.isEnabled }

    /** Snapshot on changes only. The observer lives in the History document until the next measurement. */
    fun watchUpdates() {
        val counter = total().elementHandle()
        table().evaluate("""(table,counter) => {
            window.pigObserver?.disconnect()
            const data = window.pigChanges = []
            const t0 = performance.now()
            const sample = () => {
                const first = table.tBodies[0]?.rows[0]
                const cells = Array.from(first?.cells || [], c=>c.innerText.trim())
                if(cells.length !== 11) return
                const copies = Array.from(table.tBodies[0].rows).filter(r=>r.cells[0]?.innerText.trim()===cells[0]).length
                const state = [cells[0],cells[5],cells[8],cells[9],counter.innerText.trim().replaceAll(',',''),String(copies)]
                if (data.length===0 || JSON.stringify(data.at(-1).state)!==JSON.stringify(state))
                    data.push({elapsed:performance.now()-t0,state})
            }
            window.pigObserver = new MutationObserver(sample)
            window.pigObserver.observe(document.body,{childList:true,subtree:true,characterData:true})
            sample()
        }""", counter)
    }

    fun observedWithinFiveSeconds(state: List<String>) = page.evaluate("""s =>
        window.pigChanges?.some(c=>c.elapsed<=5000 && JSON.stringify(c.state)===JSON.stringify(s)) === true
    """, state) as Boolean

    fun isVisible() = table().isVisible

    fun waitForTable(): Boolean = appears(table())

    private fun headers() = table().getByRole(AriaRole.COLUMNHEADER)
    private fun bodyRows() = table().locator("tbody tr:has(td:nth-child(2))")
    private fun cell(row: Int, column: Int) = bodyRows().nth(row).getByRole(AriaRole.CELL).nth(column)
    private fun badge(row: Int, column: Int) = cell(row, column).locator("span").first()
    private fun exportButton() = page.getByRole(AriaRole.BUTTON, Page.GetByRoleOptions().setName("Export").setExact(true))
    private fun eye(row: Int) = cell(row, 10).getByRole(AriaRole.BUTTON)
    private fun evidence() = page.getByRole(AriaRole.DIALOG)
    private fun video() = evidence().locator("video")
    private fun heading() = page.getByRole(AriaRole.HEADING, Page.GetByRoleOptions().setName(HISTORY))
    private fun total() = heading().locator("..").locator("span").last()

    fun historyHeading() = heading().isVisible && heading().innerText().trim() == HISTORY
    fun headingClock() = heading().locator("..").locator("svg.lucide-clock, svg.lucide-history, svg.lucide-clock-3").first().isVisible
    fun exportIcon() = exportButton().locator("svg.lucide-download").isVisible

    private fun tapDisabled(target: Locator) {
        target.scrollIntoViewIfNeeded()
        val box = requireNotNull(boxOf(target))
        page.mouse().click(box.x + box.width / 2, box.y + box.height / 2)
    }

    fun tryEye(row: Int) = tapDisabled(eye(row))
    fun tryExport() = collectDownloads { tapDisabled(exportButton()) }.size
    fun chipIcon(row: Int) = cell(row, 10).locator("svg.lucide-video").isVisible
    fun chipBorder(row: Int) = colorOf(cell(row, 10).locator("svg.lucide-video").locator(".."), "border-top-color")
    fun videoBackground() = effectiveBackground(video())
    fun videoHeading() = evidence().getByRole(AriaRole.HEADING).innerText().trim()
    fun videoControls() = evidence().locator("button:has(svg.lucide-download)").isVisible &&
        evidence().locator("button:has(svg.lucide-x)").isVisible
    fun sourceMatches(path: String) = video().evaluate("""(v,path) => {
        if (!v.currentSrc || !/^https?:/.test(v.currentSrc)) return null
        return decodeURIComponent(new URL(v.currentSrc).pathname).endsWith('/'+path)
    }""", path) as Boolean?


    fun totalRows() = total().innerText().trim().replace(",", "").toIntOrNull()
    fun columns() = headers().allInnerTexts().map { it.trim().uppercase() }
    fun clickIdHeader() = headers().first().click()
    fun records() = bodyRows().all().map { it.getByRole(AriaRole.CELL).allInnerTexts().map(String::trim) }
    fun headerColors() = headers().all().map { colorOf(it, "color") to effectiveBackground(it) }
    fun totalColors() = colorOf(total(), "color") to effectiveBackground(total())
    fun exportColors() = colorOf(exportButton(), "color") to effectiveBackground(exportButton())
    fun exportLocked() = exportButton().isVisible && exportButton().isDisabled
    fun exportFiles() = collectDownloads { exportButton().click() }
    fun badgeColors(row: Int, col: Int) = listOf("background-color", "color", "border-top-color").map {
        colorOf(badge(row, col), it)
    }
    fun statusIcon(row: Int, matched: Boolean) = badge(row, 9).locator(
        if (matched) "svg.lucide-circle-check, svg.lucide-circle-check-big, svg.lucide-check-circle"
        else "svg.lucide-circle-x, svg.lucide-x-circle"
    ).isVisible
    fun style(row: Int, col: Int, prop: String) = cell(row, col).evaluate("(e,p) => getComputedStyle(e)[p]", prop) as String
    fun diffColor(row: Int) = colorOf(cell(row, 8), "color")
    fun eyeLocked(row: Int) = eye(row).isVisible && eye(row).isDisabled
    fun eyeColor(row: Int) = colorOf(eye(row), "color")
    fun openEvidence(row: Int) = eye(row).click()

    fun evidenceRows(sessionId: String): List<Int> = records().mapIndexedNotNull { index, row ->
        index.takeIf { row.firstOrNull() == sessionId }
    }

    fun sessionFields(sessionId: String): Map<String, String>? =
        rowForSession(sessionId).takeIf { it.count() == 1 }?.let { row ->
            columns().zip(row.getByRole(AriaRole.CELL).allInnerTexts().map(String::trim)).toMap()
        }

    fun sessionActionEnabled(sessionId: String, label: String): Boolean =
        sessionAction(sessionId, label).let { it.isVisible && it.isEnabled }

    fun openSessionAction(sessionId: String, label: String) = sessionAction(sessionId, label).click()

    private fun rowForSession(sessionId: String) = bodyRows().filter(Locator.FilterOptions().setHas(
        page.locator("td:first-child").getByText(sessionId, Locator.GetByTextOptions().setExact(true)),
    ))

    private fun sessionAction(sessionId: String, label: String) = rowForSession(sessionId)
        .getByRole(AriaRole.BUTTON, Locator.GetByRoleOptions().setName(label).setExact(true))

    fun hasEnabledAction(batch: String, label: String): Boolean = bodyRows().filter(
        Locator.FilterOptions().setHas(page.getByRole(AriaRole.CELL, Page.GetByRoleOptions().setName(batch).setExact(true))),
    ).getByRole(AriaRole.BUTTON, Locator.GetByRoleOptions().setName(label).setExact(true)).let { it.isVisible && it.isEnabled }
    fun evidenceText() = evidence().innerText()
    fun closeVideo() {
        val close = evidence().locator("button:has(svg.lucide-x)").first()
        close.click()
    }

    fun openPigVideo(): Boolean {
        val eye = page.locator("button:visible:enabled:has(svg.lucide-eye)").first()
        if (!appears(eye)) return false
        eye.click()
        return true
    }

    fun moviePosition() = video().evaluate("v=>v.videoWidth>0 && v.readyState>=2 && !v.error && !v.paused ? v.currentTime : null") as? Number
    fun seekMiddle(fraction: Double) {
        video().evaluate("""v=>{
            v.dataset.compatSeek='';
            v.addEventListener('seeked',()=>{v.dataset.compatSeek=String(v.currentTime)});
        }""")
        val slider = evidence().locator("input[type=range]:visible:not([aria-label*=volume i]), [role=slider]:visible:not([aria-label*=volume i])")
            .filter(Locator.FilterOptions().setHasNotText("Volume")).first()
        val native = !slider.isVisible
        val control = if (native) video() else slider
        control.hover()
        val box = requireNotNull(boxOf(control))
        val y = box.y + if (native) box.height - 12 else box.height / 2
        val inset = if (native) 16.0 else 0.0
        page.mouse().move(box.x + inset + fraction * (box.width - 2 * inset), y)
        page.mouse().down()
        try {
            page.mouse().move(box.x + box.width / 2, y, com.microsoft.playwright.Mouse.MoveOptions().setSteps(12))
        } finally {
            page.mouse().up()
        }
    }

    fun seekResult() = video().getAttribute("data-compat-seek")?.toDoubleOrNull()

    fun play() {
        val play = evidence().locator("button:has(svg.lucide-play), button:has(svg.lucide-circle-play)").first()
        val target = if (play.isVisible) play else video()
        target.click()
    }
    fun playback() = video().evaluate("v => v.currentTime") as Number
    fun duration() = video().evaluate("v => v.duration") as Number
    fun downloadVideo(name: String) = collectDownloads {
        evidence().getByRole(AriaRole.BUTTON, Locator.GetByRoleOptions().setName(name).setExact(true)).click()
    }
    fun scrollTable() = EdgeDevicesPage.scrollHorizontally(table())

    fun tableInViewport() = table().evaluate("""e => {
        for(let p=e.parentElement; p && p!==document.body; p=p.parentElement) {
            if(/auto|scroll/.test(getComputedStyle(p).overflowX)) {
                const r=p.getBoundingClientRect()
                return r.left>=0 && r.right<=innerWidth && p.clientWidth>0
            }
        }
        return false
    }""") as Boolean

    private fun table(): Locator = page.getByRole(AriaRole.TABLE)

    companion object {
        const val HISTORY = "Counting History"
        private val COLUMNS = listOf("SESSION ID", "DIRECTION", "AI COUNT")
    }
}
