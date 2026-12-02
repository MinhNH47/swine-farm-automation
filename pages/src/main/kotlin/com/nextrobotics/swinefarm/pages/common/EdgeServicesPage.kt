package com.nextrobotics.swinefarm.pages.common

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.options.AriaRole
import com.nextrobotics.swinefarm.core.base.BasePage

class EdgeServicesPage : BasePage() {
    fun openServices() {
        page.getByRole(AriaRole.BUTTON, Page.GetByRoleOptions().setName(SERVICES).setExact(true)).click()
    }

    fun hasRunningService(service: String): Boolean =
        serviceCard(service).getByText(RUNNING, Locator.GetByTextOptions().setExact(true)).isVisible

    fun openRestartConfirmation(service: String) {
        serviceCard(service).getByRole(AriaRole.BUTTON, Locator.GetByRoleOptions().setName(RESTART).setExact(true)).click()
    }

    private fun serviceCard(service: String): Locator =
        page.locator("tr, article, div")
            .filter(Locator.FilterOptions().setHas(page.getByText(service, Page.GetByTextOptions().setExact(true))))
            .filter(Locator.FilterOptions().setHas(page.getByRole(AriaRole.BUTTON, Page.GetByRoleOptions().setName(RESTART).setExact(true))))
            .last()

    companion object {
        const val MENU_VI = "Thiết bị Edge"
        const val RESTART = "Khởi động lại"
        private const val SERVICES = "Dịch vụ"
        private const val RUNNING = "Đang chạy"
    }
}
