package com.nextrobotics.swinefarm.pages.vehicle

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.options.AriaRole
import com.microsoft.playwright.options.BoundingBox
import com.nextrobotics.swinefarm.core.utils.CssColor
import com.nextrobotics.swinefarm.pages.common.readMetricValue

/** Đầu trang, 5 box và 3 tab của Vehicle Access Control. */
class VehicleAccessPage(tab: Page? = null) : VehiclePanelPage(tab) {

    enum class Tab(val en: String, val vi: String) {
        VERIFICATION("Vehicle Verification", "Xác minh xe"),
        LOG("Access Log", "Nhật ký truy cập"),
        REGISTRATION("Vehicle Registration", "Đăng ký phương tiện"),
    }

    enum class Box(val label: String) {
        TODAY("Vehicles Today (in the loaded log)"),
        APPROVED("Approved Entries"),
        DENIED("Denied Entries"),
        VIOLATIONS("Disinfection Violations"),
        UNKNOWN("Unknown Plates"),
    }

    data class TabState(val text: String, val color: CssColor.Rgba, val underline: CssColor.Rgba)
    data class BoxState(
        val value: Int?, val color: CssColor.Rgba, val iconColor: CssColor.Rgba, val iconBackground: CssColor.Rgba,
        val iconOnRight: Boolean, val position: BoundingBox?,
    )

    fun waitForTitle(title: String, timeoutMs: Number): Boolean =
        appears(page.getByRole(AriaRole.HEADING, Page.GetByRoleOptions().setLevel(1).setName(title).setExact(true)), timeoutMs)

    fun titleHasIcon(): Boolean = heading().locator("xpath=..").locator("svg, img").first().isVisible

    fun subtitle(): String = heading().locator("xpath=following-sibling::p[1]").innerText().trim()

    fun tabs(): List<TabState> = tabButtons().all().map {
        TabState(it.innerText().trim(), colorOf(it, "color"), colorOf(it, "border-bottom-color"))
    }

    fun openTab(tab: Tab) = tabButtons().filter(Locator.FilterOptions().setHasText(exactly(tab.en, tab.vi))).click()

    /** Chờ cả 5 box có số; false khi hết giờ. */
    fun waitForBoxes(timeoutMs: Number): Boolean = waitUntil(timeoutMs) { boxValues().values.all { it != null } }

    /** Số của 5 box, null khi box chưa có số. */
    fun boxValues(): Map<Box, Int?> = Box.entries.associateWith { box ->
        readMetricValue(boxLabel(box))?.filter(Char::isDigit)?.toIntOrNull()
    }

    fun box(box: Box): BoxState? {
        val label = boxLabel(box)
        if (!label.isVisible) return null
        val card = label.locator("xpath=ancestor::*[contains(@class,'rounded')][1]")
        val shown = readMetricValue(label) ?: return null
        val value = card.getByText(shown, Locator.GetByTextOptions().setExact(true)).first()
        val icon = card.locator("svg").first()
        if (!icon.isVisible) return null
        val iconBox = boxOf(icon)
        val labelBox = boxOf(label)
        return BoxState(
            shown.filter(Char::isDigit).toIntOrNull(), colorOf(value, "color"), colorOf(icon, "color"), effectiveBackground(icon),
            iconBox != null && labelBox != null && iconBox.x > labelBox.x, boxOf(card),
        )
    }

    /** Chữ đang hiện trong trang, không gồm sidebar. */
    fun shownText(): String = content().innerText()

    /** Tìm trên cả trang vì thông báo và hộp thoại có thể nằm ngoài khối nội dung. */
    fun shows(text: String): Boolean = page.getByText(exactly(text)).filter(visible()).first().isVisible

    fun hasButtonNamed(name: String): Boolean = content().button(exactly(name)).first().isVisible

    /** Thanh bước dạng danh sách đánh số hoặc có bước hiện tại. */
    fun hasStepBar(): Boolean = content().locator("ol:visible, [aria-current=step]:visible, [class*='stepper']:visible").first().isVisible

    /** Nhãn của các ô nhập đang hiện. */
    fun fieldLabels(): List<String> = content().locator("label:visible").allInnerTexts().map { it.trim().trimEnd('*').trim() }

    private fun heading(): Locator = page.getByRole(AriaRole.HEADING, Page.GetByRoleOptions().setLevel(1)).first()

    private fun tabButtons(): Locator = content().locator("button.border-b-2:visible")

    private fun boxLabel(box: Box): Locator = content().getByText(exactly(box.label)).first()

    companion object {
        const val PATH = "/applications/vehicle-access-control"
        const val TITLE_EN = "Vehicle Access Control"
        const val TITLE_VI = "Kiểm soát xe vào/ra"
        const val SUBTITLE_EN = "License plate recognition and vehicle disinfection compliance"
        const val SUBTITLE_VI = "Nhận dạng biển số xe và giám sát tuân thủ khử trùng"
    }
}
