package com.nextrobotics.swinefarm.pages.performance

import com.nextrobotics.swinefarm.core.base.BasePage

class PerformancePage : BasePage() {
    fun click(selector: String) = page.locator(selector).click()
    fun shown(selector: String) = page.locator(selector).isVisible
    fun enabled(selector: String) = page.locator(selector).isEnabled
    fun texts(selector: String) = page.locator(selector).allInnerTexts().map(String::trim)
    fun loadedMs() = (page.evaluate("Math.round(performance.getEntriesByType('navigation')[0].loadEventEnd)") as Number).toLong()
    fun elapsedMs() = (page.evaluate("performance.now()") as Number).toDouble()
    fun playing(selector: String) = page.locator(selector).evaluate(
        "v => !v.paused && !v.ended && v.readyState >= 2 && v.currentTime > 0"
    ) == true
}
