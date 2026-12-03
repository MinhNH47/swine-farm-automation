package com.nextrobotics.swinefarm.pages.camera

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.options.AriaRole
import com.nextrobotics.swinefarm.core.base.BasePage

class CameraSummaryPage : BasePage() {
    fun counts(): List<Int?> = LABELS.map { label ->
        val value = page.getByText(label, Page.GetByTextOptions().setExact(true))
            .locator("xpath=parent::div[./h2 or ./h3]")
            .getByRole(AriaRole.HEADING)
        value.takeIf { it.isVisible }?.innerText()?.replace(",", "")?.toIntOrNull()
    }

    fun offlineRows(): Int = page.getByRole(AriaRole.ROW).filter(
        Locator.FilterOptions().setHas(page.getByRole(
            AriaRole.CELL, Page.GetByRoleOptions().setName("Offline").setExact(true),
        )),
    ).count()

    companion object {
        val LABELS = listOf("Total Cameras", "Online", "Offline")
    }
}
