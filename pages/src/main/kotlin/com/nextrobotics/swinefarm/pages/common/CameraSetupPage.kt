package com.nextrobotics.swinefarm.pages.common

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.options.BoundingBox
import com.microsoft.playwright.options.SelectOption
import com.nextrobotics.swinefarm.core.utils.CssColor

/** Khối thiết lập có dropdown Zone, Camera và các nút điều khiển, nhận theo nhãn [setupTitle]. */
abstract class CameraSetupPage(tab: Page?, private val setupTitle: String) : AccessModulePage(tab) {

    fun options(name: String): List<String> =
        field(name).locator("option:not([disabled]):not([value=''])").allTextContents().map(String::trim)

    fun selected(name: String): String = shownValue(field(name))

    fun choose(name: String, value: String) {
        if (selected(name) != value) field(name).selectOption(SelectOption().setLabel(value))
    }

    fun fieldBox(name: String): BoundingBox? = shownBox(field(name))

    /** false khi ô không hiện hoặc đang khóa. */
    fun canChoose(name: String): Boolean = field(name).let { it.isVisible && it.isEnabled }

    fun buttonState(text: String): ControlState? = stateOf(setup().button(exactly(text)))

    fun pressButton(text: String) = press(setup().button(exactly(text)))

    /** Khung xanh báo pipeline đang chạy; null khi không có. */
    fun runningFrame(): Frame? =
        running().takeIf { it.isVisible }?.let(::frame)

    fun showsRunning(): Boolean = running().isVisible

    private fun running(): Locator = setup().locator("div[class*='bg-green-50']:visible").first()

    /** Màu của dòng [text] trong khối thiết lập; null khi không hiện. */
    fun lineColor(text: String): CssColor.Rgba? =
        setup().getByText(exactly(text)).filter(visible()).first().takeIf { it.isVisible }?.let { colorOf(it, "color") }

    protected fun setup(): Locator = panel(exactly(setupTitle))

    private fun field(name: String): Locator = fieldControl(setup(), label(name))
}
