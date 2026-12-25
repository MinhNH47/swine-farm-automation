package com.nextrobotics.swinefarm.pages.vehicle

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.nextrobotics.swinefarm.core.utils.CssColor
import com.nextrobotics.swinefarm.pages.common.AccessLogPage
import com.nextrobotics.swinefarm.pages.common.Paint
import java.util.regex.Pattern

/** Tab Access Log: đầu khối, bộ lọc, bảng và khung xem bằng chứng. */
class VehicleLogPage(tab: Page? = null) : AccessLogPage(tab) {

    data class PlateStyle(val background: CssColor.Rgba, val fontFamily: String, val fontWeight: Int)
    // ── Đầu khối, bộ lọc ──────────────────────────────────────────────────────

    fun hasTitle(): Boolean = title().isVisible

    fun titleIconColor(): CssColor.Rgba? =
        header().locator("svg[class*='lucide-shield']").first().takeIf { it.isVisible }?.let { colorOf(it, "color") }

    fun badgeText(): String? = badge().takeIf { it.isVisible }?.innerText()?.trim()

    fun badgeCount(): Int? = badgeText()?.filter(Char::isDigit)?.toIntOrNull()

    fun badgePaint(): Paint = paintOf(badge())

    fun plateStyle(row: Row): PlateStyle? {
        val plate = cell(row, PLATE).getByText(row.first(PLATE), Locator.GetByTextOptions().setExact(true)).first()
        if (!plate.isVisible) return null
        fun css(name: String) = plate.evaluate("(e, name) => getComputedStyle(e).getPropertyValue(name)", name).toString()
        return PlateStyle(colorOf(plate, "background-color"), css("font-family"), css("font-weight").toInt())
    }

    /** Số dòng có icon mắt ở cột ACTION. */
    fun rowsWithEye(): Int = rows().count { row -> eye(row).isVisible }

    /** Số nút trong khung xem bằng chứng, không tính nút phát video. */
    fun evidenceButtons(): Int = viewer().locator("button:visible, a:has(svg):visible")
        .filter(Locator.FilterOptions().setHasNot(page.locator("svg.lucide-play"))).count()

    // ── Locator ───────────────────────────────────────────────────────────────

    private fun title(): Locator = content().getByText(exactly("Vehicle Access Log", "Nhật ký ra/vào của xe")).first()

    private fun header(): Locator = title().locator("xpath=ancestor::*[.//*[name()='svg']][1]")

    private fun badge(): Locator = content().getByText(ENTRIES).first()

    override val evidenceColumn = ACTION

    companion object {
        const val TIME = "TIME"
        const val PLATE = "PLATE"
        const val VEHICLE = "VEHICLE"
        const val GATE = "GATE"
        const val VENDOR = "VENDOR"
        const val DRIVER = "DRIVER"
        const val SCHEDULE = "SCHEDULE"
        const val DISINFECTION = "DISINFECTION"
        const val SPRAYING = "SPRAYING"
        const val COMPLIANCE = "COMPLIANCE"
        const val DECISION = "DECISION"
        const val EVIDENCE = "EVIDENCE"
        const val ACTION = "ACTION"
        val COLUMNS = listOf(
            TIME, PLATE, VEHICLE, GATE, VENDOR, DRIVER, SCHEDULE, DISINFECTION, SPRAYING, COMPLIANCE, DECISION, EVIDENCE, ACTION,
        )
        private val ENTRIES = Pattern.compile("^\\s*\\d[\\d,.]*\\s+(entries|entry|lượt)\\s*$", Pattern.CASE_INSENSITIVE)
    }
}
