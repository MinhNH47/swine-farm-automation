package com.nextrobotics.swinefarm.pages.common

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.options.AriaRole
import com.nextrobotics.swinefarm.core.base.BasePage

class PigCountingHistoryPage : BasePage() {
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

    fun waitForTable(): Boolean = appears(table())

    private fun headers() = table().getByRole(AriaRole.COLUMNHEADER)
    private fun bodyRows() = table().locator("tbody tr:has(td:nth-child(2))")
    private fun cell(row: Int, column: Int) = bodyRows().nth(row).getByRole(AriaRole.CELL).nth(column)
    private fun badge(row: Int, column: Int) = cell(row, column).locator("span").first()
    private fun exportButton() = page.getByRole(AriaRole.BUTTON, Page.GetByRoleOptions().setName("Export").setExact(true))
    private fun eye(row: Int) = cell(row, 10).getByRole(AriaRole.BUTTON)
    private fun evidence() = page.getByRole(AriaRole.DIALOG)
    private fun video() = evidence().locator("video")
    private fun total() = page.getByRole(AriaRole.HEADING, Page.GetByRoleOptions().setName(HISTORY))
        .locator("..").locator("span").last()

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
    fun statusIcon(row: Int) = badge(row, 9).locator("svg").isVisible
    fun style(row: Int, col: Int, prop: String) = cell(row, col).evaluate("(e,p) => getComputedStyle(e)[p]", prop) as String
    fun diffColor(row: Int) = colorOf(cell(row, 8), "color")
    fun eyeLocked(row: Int) = eye(row).isVisible && eye(row).isDisabled
    fun eyeColor(row: Int) = colorOf(eye(row), "color")
    fun openEvidence(row: Int) = eye(row).click()
    fun evidenceText() = evidence().innerText()
    fun play() {
        video().evaluate("v => v.play()")
    }
    fun playback() = video().evaluate("v => v.currentTime") as Number
    fun duration() = video().evaluate("v => v.duration") as Number
    fun downloadVideo(name: String) = collectDownloads {
        evidence().getByRole(AriaRole.BUTTON, Locator.GetByRoleOptions().setName(name).setExact(true)).click()
    }
    fun scrollTable() = table().evaluate("""e => {
        for(let p=e.parentElement; p && p!==document.body; p=p.parentElement) {
            if(/auto|scroll/.test(getComputedStyle(p).overflowX) && p.scrollWidth>p.clientWidth) {
                p.scrollLeft=p.scrollWidth
                return p.scrollLeft>0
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
