package com.nextrobotics.swinefarm.pages.common

import com.microsoft.playwright.Page
import com.microsoft.playwright.options.AriaRole
import com.nextrobotics.swinefarm.core.base.BasePage

/** Trang nhật ký theo điều hướng do dev cung cấp. Chỉ đọc bảng và điều khiển hiện có. */
class OperationLogPage(tab: Page? = null) : BasePage(tab) {
    fun headingVisible(title: String): Boolean =
        page.getByRole(AriaRole.HEADING, Page.GetByRoleOptions().setName(title).setExact(true)).first().isVisible

    fun rows(): List<List<String>> = table().locator("tbody tr:has(td:nth-child(2)):visible").all().map { row ->
        row.getByRole(AriaRole.CELL).allInnerTexts().map(String::trim)
    }

    fun tableVisible(): Boolean = table().isVisible

    fun bulkSelectionVisible(): Boolean = table().locator("input[type=checkbox]:visible, [role=checkbox]:visible").first().isVisible

    fun editOrDeleteControls(): List<String> =
        onSameTab(::DeleteControlsPage).onPage() + page.locator(EDIT_CONTROLS).all().map { "edit" }

    private fun table() = page.getByRole(AriaRole.TABLE).first()

    private companion object {
        const val EDIT_CONTROLS = "main button[title*=edit i]:visible, main button[aria-label*=edit i]:visible, main button:has(svg.lucide-pencil):visible, main button:has(svg.lucide-square-pen):visible"
    }
}
