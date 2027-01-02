package com.nextrobotics.swinefarm.pages.common

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.options.AriaRole
import com.nextrobotics.swinefarm.core.base.BasePage
import com.nextrobotics.swinefarm.core.utils.CssColor
import java.util.regex.Pattern

class EdgeServicesPage(tab: Page? = null) : BasePage(tab) {
    data class Row(
        val identity: List<String>,
        val status: String,
        val uptime: List<String>,
        val restartCount: String,
        val cpu: String,
        val ram: String,
    )

    fun openServices() = onSameTab(::EdgeDevicesPage).select(EdgeDevicesPage.Tab.SERVICES)

    fun hasRunningService(service: String): Boolean =
        row(service).getByText(RUNNING, Locator.GetByTextOptions().setExact(true)).isVisible

    fun openRestartConfirmation(service: String) = serviceAction(service, RESTART_LABEL).click()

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

    /** Dòng [service] ngay lúc gọi; null khi bảng không có dòng đó. Dùng trong vòng chờ, vì [rowData] chờ tới khi có dòng. */
    fun rowOrNull(service: String): Row? = row(service)
        .evaluateAll("rows => rows.map(row => [...row.querySelectorAll('td')].map(cell => cell.innerText))")
        .let { it as List<*> }.singleOrNull()?.let { cells -> rowOf((cells as List<*>).map(Any?::toString)) }
    fun identityIsMonospaced(service: String): Boolean = usesMonospace(row(service).locator("td p.font-mono"))
    fun identityColor(service: String): CssColor.Rgba = colorOf(row(service).locator("td p.font-mono"), "color")
    private fun statusBadge(service: String) = row(service).locator("td").nth(1).locator(":scope > span")
    fun statusBorder(service: String): CssColor.Rgba = colorOf(statusBadge(service), "border-top-color")
    fun stoppedDotIsRed(service: String): Boolean = dotColors(service).any { it.isRed }

    /** Màu nền các phần tử con đang hiện của nhãn trạng thái, gồm chấm tròn trước chữ. */
    fun dotColors(service: String): List<CssColor.Rgba> = statusBadge(service).locator("span:visible, i:visible")
        .all().map { colorOf(it, "background-color") }

    fun spinnerRunning(service: String): Boolean = statusBadge(service).evaluate(
        """e => [...e.querySelectorAll('svg, [class*="spin"]')].some(icon =>
            icon.getBoundingClientRect().width > 0 && icon.getAnimations().some(a => a.playState === 'running'))"""
    ) == true

    fun restartDimmed(service: String): Boolean = serviceAction(service, RESTART_LABEL)
        .evaluate("e => Number(getComputedStyle(e).opacity) < 1") == true

    fun statusColors(service: String): Pair<CssColor.Rgba, CssColor.Rgba> {
        val status = statusBadge(service)
        return colorOf(status, "background-color") to colorOf(status, "color")
    }

    private fun startButton(service: String, label: String) = row(service).getByRole(
        AriaRole.BUTTON, Locator.GetByRoleOptions().setName(label).setExact(true),
    )
    fun startVisible(service: String, label: String): Boolean = startButton(service, label).isVisible
    fun startColor(service: String, label: String): CssColor.Rgba = colorOf(startButton(service, label), "color")
    fun clickStart(service: String, label: String) = startButton(service, label).click()

    fun restartVisible(service: String): Boolean = serviceAction(service, RESTART_LABEL).isVisible
    fun restartEnabled(service: String): Boolean = serviceAction(service, RESTART_LABEL).isEnabled

    /**
     * Bấm chuột vào mọi nút, icon ở dòng [service], kể cả nút đang mờ; true khi hộp xác nhận mở ra.
     * Dùng cho tài khoản chỉ được xem: icon có thể bị ẩn, bị khóa hoặc chỉ mờ đi mà vẫn bấm được.
     */
    fun rowActionOpensConfirmation(service: String): Boolean = row(service).locator("button, a, [role=button], svg").all().any { control ->
        // Tọa độ chuột tính theo vùng đang nhìn thấy, nên đưa nút vào giữa màn hình trước khi bấm
        control.evaluate("e => e.scrollIntoView({block: 'center', inline: 'center', behavior: 'instant'})")
        val box = boxOf(control) ?: return@any false
        page.mouse().click(box.x + box.width / 2, box.y + box.height / 2)
        appears(confirmation(), CONFIRMATION_WAIT)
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

    fun confirmRestart(container: String, label: String) {
        confirmationInput().fill(container)
        confirmation().getByRole(AriaRole.BUTTON, Locator.GetByRoleOptions().setName(label).setExact(true)).click()
    }

    private fun usesMonospace(locator: Locator): Boolean =
        locator.evaluate("e => getComputedStyle(e).fontFamily.includes('monospace')") == true

    private fun readRow(row: Locator): Row = rowOf(List(ROW_CELLS) { row.locator("td").nth(it).innerText() })

    private fun rowOf(cells: List<String>): Row {
        fun lines(index: Int): List<String> = cells[index].lines().map(String::trim).filter(String::isNotEmpty)
        return Row(lines(0), cells[1].trim(), lines(2), cells[3].trim(), cells[4].trim(), cells[5].trim())
    }

    private fun table(): Locator = page.locator("table:has(tbody th[colspan])")
    private fun rows(): Locator = table().locator("tbody tr:has(td)")
    private fun row(service: String): Locator = rows().filter(Locator.FilterOptions()
        .setHas(page.getByText(service, Page.GetByTextOptions().setExact(true))))
    private fun serviceAction(service: String, action: Pattern): Locator =
        row(service).getByRole(AriaRole.BUTTON, Locator.GetByRoleOptions().setName(action))
    private fun confirmation(): Locator = page.getByRole(AriaRole.ALERTDIALOG).or(page.getByRole(AriaRole.DIALOG)).filter(Locator.FilterOptions().setVisible(true))
    private fun confirmationInput(): Locator = confirmation().getByRole(AriaRole.TEXTBOX)

    companion object {
        const val MENU_VI = "Thiết bị Edge"
        const val RESTART = "Khởi động lại"
        private const val RUNNING = "Đang chạy"
        private const val CONFIRMATION_WAIT = 2_000L

        /** Số ô có dữ liệu của một dòng, không tính ô chứa các nút. */
        private const val ROW_CELLS = 6
        private const val AUTO_REFRESH = "Auto-refreshes every 10 seconds"
        private val DOCKER_SERVICES = Pattern.compile("^Docker services$", Pattern.CASE_INSENSITIVE)
        private val RUNNING_SUMMARY = Pattern.compile("^\\d+ running(?:\\s|$)")
        private val WHITESPACE = Regex("\\s+")
        private val RESTART_LABEL = Pattern.compile("^(Restart|Khởi động lại)(\\s|$)")
    }
}
