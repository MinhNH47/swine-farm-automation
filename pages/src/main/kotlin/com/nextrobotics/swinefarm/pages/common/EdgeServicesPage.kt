package com.nextrobotics.swinefarm.pages.common

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.PlaywrightException
import com.microsoft.playwright.options.AriaRole
import com.microsoft.playwright.options.BoundingBox
import com.nextrobotics.swinefarm.core.base.BasePage
import com.nextrobotics.swinefarm.core.utils.CssColor
import java.nio.file.Files
import java.util.regex.Pattern

class EdgeServicesPage : BasePage() {
    data class Row(
        val identity: List<String>,
        val status: String,
        val uptime: List<String>,
        val restartCount: String,
        val cpu: String,
        val ram: String,
    )

    fun openServices() = EdgeDevicesPage().select(EdgeDevicesPage.Tab.SERVICES)

    fun hasRunningService(service: String): Boolean =
        row(service).getByText(RUNNING, Locator.GetByTextOptions().setExact(true)).isVisible

    fun openRestartConfirmation(service: String, touch: Boolean = false) {
        val control = serviceAction(service, RESTART_LABEL)
        if (touch) control.tap() else control.click()
    }

    fun servicesTitle(): String = page.getByText(DOCKER_SERVICES).allInnerTexts().singleOrNull().orEmpty()
    fun servicesSummary(): String = page.getByText(RUNNING_SUMMARY).allInnerTexts().singleOrNull().orEmpty()
    fun autoRefreshVisible(): Boolean = page.getByText(AUTO_REFRESH, Page.GetByTextOptions().setExact(true)).isVisible
    fun headers(): List<String> = table().locator("thead th").allInnerTexts().map(String::trim)
    fun groups(): List<List<Row>> {
        val groups = mutableListOf<MutableList<Row>>()
        for (line in table().locator("tbody tr").all()) {
            if (line.locator("th[colspan]").isVisible) groups.add(mutableListOf())
            else groups.lastOrNull()?.add(readRow(line))
        }
        return groups
    }

    fun groupLabels(): List<String> = table().locator("tbody th[colspan]").allInnerTexts().map { it.replace(WHITESPACE, " ").trim() }
    fun groupIconsVisible(): Boolean = table().locator("tbody th[colspan]").all().all { it.locator("svg").isVisible }
    fun rowCount(): Int = rows().count()
    fun rowData(service: String): Row = readRow(row(service))
    fun identityIsMonospaced(service: String): Boolean = usesMonospace(row(service).locator("td p.font-mono"))
    fun identityColor(service: String): CssColor.Rgba = colorOf(row(service).locator("td p.font-mono"), "color")
    fun statusColors(service: String): Pair<CssColor.Rgba, CssColor.Rgba> {
        val status = row(service).locator("td").nth(1).locator(":scope > span")
        return colorOf(status, "background-color") to colorOf(status, "color")
    }

    fun restartVisible(service: String): Boolean = serviceAction(service, RESTART_LABEL).isVisible
    fun restartEnabled(service: String): Boolean = serviceAction(service, RESTART_LABEL).isEnabled
    fun logsVisible(service: String): Boolean = serviceAction(service, LOGS_LABEL).isVisible
    fun openLogs(service: String, touch: Boolean = false) {
        val control = serviceAction(service, LOGS_LABEL)
        if (touch) control.tap() else control.click()
    }

    fun drawerVisible(): Boolean = drawer().isVisible
    fun waitForLogContent(): Boolean = waitUntil(10_000) { drawerVisible() && logLines().isNotEmpty() }
    fun logsTitle(): String = drawer().getByRole(AriaRole.HEADING).innerText().trim()
    fun logHintVisible(): Boolean = drawer().getByText(MASKING_NOTICE, Locator.GetByTextOptions().setExact(true)).isVisible
    fun logSubtitle(container: String): Boolean =
        drawer().getByText("$container · Latest 200 lines", Locator.GetByTextOptions().setExact(true)).isVisible
    fun logsMonospaced(): Boolean = usesMonospace(drawer().locator(".font-mono").filter(Locator.FilterOptions()
        .setHasText(LOG_START)).first())
    fun drawerAnchoredRight(): Boolean = drawer().evaluate("""e => {
        const b = e.getBoundingClientRect(), s = getComputedStyle(e);
        return s.position === 'fixed' && Math.abs(b.right - innerWidth) <= 2 && b.height >= innerHeight - 2;
    }""") == true
    fun drawerSlidesFromRight(): Boolean = drawer().evaluate("e => e.className.includes('slide-in-from-right')") == true
    fun drawerBox(): BoundingBox? = boxOf(drawer())

    // Log text stays in memory. Read lines by timestamp so UI controls do not enter the result.
    fun logLines(): List<String> {
        val content = drawer().textContent().orEmpty()
        val markers = LOG_PREFIX.findAll(content).toList()
        return markers.mapIndexed { index, marker ->
            val last = markers.getOrNull(index + 1)?.range?.first ?: content.indexOf(MASKING_NOTICE, marker.range.last)
                .takeIf { it >= 0 } ?: content.length
            content.substring(marker.range.first, last).trim()
        }
    }

    fun scrollLogToBottom(): Boolean = drawer().evaluate("""e => {
        const node = Array.from(e.querySelectorAll('div,pre')).find(n =>
            n.scrollHeight > n.clientHeight && ['auto','scroll'].includes(getComputedStyle(n).overflowY));
        if (!node) return false;
        node.scrollTop = node.scrollHeight;
        return Math.abs(node.scrollHeight - node.scrollTop - node.clientHeight) <= 1;
    }""") == true
    fun downloadVisible(): Boolean = downloadButton().isVisible
    fun downloadEnabled(): Boolean = downloadButton().isEnabled
    fun logRefreshVisible(): Boolean = logRefreshButton().isVisible
    fun refreshLogs() = logRefreshButton().click()
    fun closeVisible(): Boolean = closeButton().isVisible
    fun closeLogs(touch: Boolean = false) {
        if (touch) closeButton().tap() else closeButton().click()
    }

    fun inspectLogDownload(inspect: (Boolean, String) -> Unit) {
        val download = try {
            page.waitForDownload { downloadButton().click() }
        } catch (_: PlaywrightException) {
            error("Không nhận được tệp nhật ký")
        }
        try {
            val content = runCatching { Files.readString(download.path(), Charsets.UTF_8) }
                .getOrElse { error("Không đọc được tệp nhật ký") }
            inspect(download.suggestedFilename().endsWith(".log", ignoreCase = true), content)
        } finally {
            runCatching { download.delete() }.getOrElse { error("Không xóa được tệp nhật ký tạm") }
        }
    }

    fun dialogWarningColors(text: String): Triple<CssColor.Rgba, CssColor.Rgba, CssColor.Rgba> {
        val warning = confirmation().getByText(text, Locator.GetByTextOptions().setExact(true))
        val panel = warning.locator("xpath=ancestor-or-self::*[contains(@class,'border')][1]")
        return Triple(colorOf(panel, "background-color"), colorOf(panel, "border-top-color"), colorOf(warning, "color"))
    }

    fun dismissConfirmationWithEscape() = page.keyboard().press("Escape")
    fun hasCloseIconInConfirmation(): Boolean = confirmation()
        .getByRole(AriaRole.BUTTON, Locator.GetByRoleOptions().setName(Pattern.compile("^(X|Close|Đóng)$"))).isVisible
    fun confirmationInputVisible(): Boolean = confirmation().getByRole(AriaRole.TEXTBOX).isVisible
    fun confirmationBox(): BoundingBox? = boxOf(confirmation())

    fun scrollTableToActions(): Boolean =
        EdgeDevicesPage.scrollHorizontally(table())
    fun actionsInViewport(): Boolean = table().locator("thead th").last().evaluate("""e => {
        const b = e.getBoundingClientRect();
        return b.left >= -1 && b.right <= innerWidth + 1;
    }""") == true

    private fun usesMonospace(locator: Locator): Boolean =
        locator.evaluate("e => getComputedStyle(e).fontFamily.includes('monospace')") == true

    private fun readRow(row: Locator): Row {
        val cells = row.locator("td")
        fun lines(index: Int): List<String> = cells.nth(index).innerText().lineSequence().map(String::trim).filter(String::isNotEmpty).toList()
        return Row(lines(0), cells.nth(1).innerText().trim(), lines(2), cells.nth(3).innerText().trim(),
            cells.nth(4).innerText().trim(), cells.nth(5).innerText().trim())
    }

    private fun table(): Locator = page.locator("table:has(tbody th[colspan])")
    private fun rows(): Locator = table().locator("tbody tr:has(td)")
    private fun row(service: String): Locator = rows().filter(Locator.FilterOptions()
        .setHas(page.getByText(service, Page.GetByTextOptions().setExact(true))))
    private fun serviceAction(service: String, action: Pattern): Locator =
        row(service).getByRole(AriaRole.BUTTON, Locator.GetByRoleOptions().setName(action))
    private fun confirmation(): Locator = page.getByRole(AriaRole.ALERTDIALOG).or(page.getByRole(AriaRole.DIALOG)).filter(Locator.FilterOptions().setVisible(true))
    private fun drawer(): Locator = page.getByRole(AriaRole.DIALOG, Page.GetByRoleOptions().setName(LOG_TITLE))
    private fun downloadButton(): Locator = drawer().getByRole(AriaRole.BUTTON, Locator.GetByRoleOptions().setName(DOWNLOAD))
    private fun logRefreshButton(): Locator = drawer().getByRole(AriaRole.BUTTON, Locator.GetByRoleOptions().setName(REFRESH).setExact(true))
    private fun closeButton(): Locator = drawer().locator("button").filter(Locator.FilterOptions().setHasText(CLOSE))

    companion object {
        const val MENU_VI = "Thiết bị Edge"
        const val RESTART = "Khởi động lại"
        private const val RUNNING = "Đang chạy"
        private const val AUTO_REFRESH = "Auto-refreshes every 10 seconds"
        private const val MASKING_NOTICE = "Camera credentials are masked by the server."
        private const val REFRESH = "Refresh"
        private val DOCKER_SERVICES = Pattern.compile("^Docker services$", Pattern.CASE_INSENSITIVE)
        private val RUNNING_SUMMARY = Pattern.compile("^\\d+ running(?:\\s|$)")
        private val WHITESPACE = Regex("\\s+")
        private val RESTART_LABEL = Pattern.compile("^(Restart|Khởi động lại)(\\s|$)")
        private val LOGS_LABEL = Pattern.compile("^(View logs|Xem nhật ký)(\\s|$)")
        private val LOG_TITLE = Pattern.compile("^Logs · ")
        private val DOWNLOAD = Pattern.compile("^Download \\(\\.log\\)$")
        private val CLOSE = Pattern.compile("^Close$")
        private val LOG_START = Pattern.compile("\\d{4}-\\d{2}-\\d{2}T")
        private val LOG_PREFIX = Regex("""\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}(?:\.\d+)?Z""")
    }
}
