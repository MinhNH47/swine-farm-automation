package com.nextrobotics.swinefarm.pages.common

import com.microsoft.playwright.Download
import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.PlaywrightException
import com.microsoft.playwright.options.AriaRole
import com.microsoft.playwright.options.BoundingBox
import com.nextrobotics.swinefarm.core.base.BasePage
import com.nextrobotics.swinefarm.core.utils.CssColor
import java.nio.file.Files
import java.util.function.Consumer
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
    private fun statusBadge(service: String) = row(service).locator("td").nth(1).locator(":scope > span")
    fun statusBorder(service: String): CssColor.Rgba = colorOf(statusBadge(service), "border-top-color")
    fun stoppedDotIsRed(service: String): Boolean = statusBadge(service).locator("span:visible, i:visible")
        .all().any { colorOf(it, "background-color").isRed }

    fun spinnerRunning(service: String): Boolean = statusBadge(service).evaluate(
        """e => [...e.querySelectorAll('svg, [class*="spin"]')].some(icon =>
            icon.getBoundingClientRect().width > 0 && icon.getAnimations().some(a => a.playState === 'running'))"""
    ) == true

    fun logsEnabled(service: String): Boolean = serviceAction(service, LOGS_LABEL).isEnabled
    fun restartDimmed(service: String): Boolean = serviceAction(service, RESTART_LABEL)
        .evaluate("e => Number(getComputedStyle(e).opacity) < 1") == true

    fun statusColors(service: String): Pair<CssColor.Rgba, CssColor.Rgba> {
        val status = statusBadge(service)
        return colorOf(status, "background-color") to colorOf(status, "color")
    }

    private fun startButton(service: String, label: String) = row(service).getByRole(
        AriaRole.BUTTON, Locator.GetByRoleOptions().setName(label).setExact(true),
    )
    fun startColor(service: String, label: String): CssColor.Rgba = colorOf(startButton(service, label), "color")
    fun clickStart(service: String, label: String) = startButton(service, label).click()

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
    fun logsMonospaced(): Boolean = usesMonospace(logRegion())
    fun drawerAnchoredRight(): Boolean = drawer().evaluate("""e => {
        const b = e.getBoundingClientRect(), s = getComputedStyle(e);
        return s.position === 'fixed' && Math.abs(b.right - innerWidth) <= 2 && b.height >= innerHeight - 2;
    }""") == true
    fun drawerSlidesFromRight(): Boolean = drawer().evaluate("e => e.className.includes('slide-in-from-right')") == true
    fun drawerBox(): BoundingBox? = boxOf(drawer())

    // Read individual rendered rows. A timestamp inside a message belongs to that row.
    fun logLines(): List<String> {
        val region = logRegion()
        if (!region.isVisible) return emptyList()
        val rows = region.locator(":scope > div, :scope > li")
        if (rows.count() > 0) return rows.allInnerTexts().map(String::trim)
        return region.innerText().trimEnd('\r', '\n').takeIf(String::isNotEmpty)?.lines().orEmpty()
    }

    fun scrollLogToBottom(): Boolean = logRegion().evaluate("""e => {
        for (let n = e; n && n.getAttribute('role') !== 'dialog'; n = n.parentElement) {
            if (n.scrollHeight > n.clientHeight && ['auto','scroll'].includes(getComputedStyle(n).overflowY)) {
                n.scrollTop = n.scrollHeight;
                return Math.abs(n.scrollHeight - n.scrollTop - n.clientHeight) <= 1;
            }
        }
        return true;
    }""") == true
    fun downloadVisible(): Boolean = downloadButton().isVisible
    fun downloadEnabled(): Boolean = downloadButton().isEnabled
    fun logRefreshVisible(): Boolean = logRefreshButton().isVisible
    fun refreshLogs() = logRefreshButton().click()
    fun closeVisible(): Boolean = closeButton().isVisible
    fun closeLogs(touch: Boolean = false) {
        if (touch) closeButton().tap() else closeButton().click()
    }

    fun inspectLogDownload(inspect: (Int, Boolean, String) -> Unit) {
        val downloads = mutableSetOf<Download>()
        val listener = Consumer<Download> { downloads += it }
        page.onDownload(listener)
        try {
            val download = try {
                page.waitForDownload { downloadButton().click() }
            } catch (_: PlaywrightException) {
                error("Không nhận được tệp nhật ký")
            }
            downloads += download
            val content = runCatching { Files.readString(download.path(), Charsets.UTF_8) }
                .getOrElse { error("Không đọc được tệp nhật ký") }
            waitUntil(700) { downloads.size > 1 }
            inspect(downloads.size, download.suggestedFilename().endsWith(".log", ignoreCase = true), content)
        } finally {
            page.offDownload(listener)
            val deleted = downloads.map { download -> runCatching { download.delete() }.isSuccess }
            check(deleted.all { it }) { "Không xóa được một hoặc nhiều tệp nhật ký tạm" }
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
    fun confirmationInputVisible(): Boolean = confirmationInput().isVisible
    fun confirmationInputBox(): BoundingBox? = boxOf(confirmationInput())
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
    private fun confirmationInput(): Locator = confirmation().getByRole(AriaRole.TEXTBOX)
    private fun drawer(): Locator = page.getByRole(AriaRole.DIALOG, Page.GetByRoleOptions().setName(LOG_TITLE))
    private fun logRegion(): Locator = drawer().locator("div.overflow-auto.font-mono")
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
    }
}
