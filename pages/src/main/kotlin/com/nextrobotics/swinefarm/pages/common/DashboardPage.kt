package com.nextrobotics.swinefarm.pages.common

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.options.AriaRole
import com.nextrobotics.swinefarm.core.base.BasePage

class DashboardPage : BasePage() {
    fun liveTime(detection: String): List<String> {
        val section = page.getByRole(AriaRole.HEADING, Page.GetByRoleOptions().setName(LIVE_TITLE).setExact(true))
            .locator("xpath=../..")
        return readEventTime(section.getByText(detection, Locator.GetByTextOptions().setExact(true)).first())?.lines.orEmpty()
    }

    companion object {
        const val PATH = "/"
        const val LIVE_TITLE = "Critical Events — Live"
    }
}
