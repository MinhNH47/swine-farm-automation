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

    fun displaysDenial(text: String): Boolean = page.getByText(text, Page.GetByTextOptions().setExact(true)).first().isVisible

    fun openFirstDetail(label: String) {
        val row = firstRecord()
        val matching = row.getByRole(AriaRole.BUTTON, com.microsoft.playwright.Locator.GetByRoleOptions().setName(label).setExact(true))
            .or(row.getByRole(AriaRole.LINK, com.microsoft.playwright.Locator.GetByRoleOptions().setName(label).setExact(true)))
        if (label == "row") row.click() else matching.click()
    }

    fun firstRowDetailActionVisible(): Boolean = firstRecord().evaluate("""row => row.matches('[onclick],[tabindex="0"]') ||
        [...row.querySelectorAll('button,a,[role=button]')].some(e => e.getClientRects().length &&
            (e.matches('a,[title*=view i],[aria-label*=view i],[title*=detail i],[aria-label*=detail i]') ||
                !!e.querySelector('svg.lucide-eye,svg.lucide-external-link')))""") == true

    private fun firstRecord() = table().locator("tbody tr:has(td:nth-child(2)):visible").first()


    fun hasNextPage(label: String): Boolean = next(label).let { it.isVisible && it.isEnabled }

    fun openNextPage(label: String): Boolean {
        val previous = rows()
        next(label).click()
        return waitUntil { rows().let { it.isNotEmpty() && it != previous } }
    }

    private fun next(label: String) = page.getByRole(AriaRole.BUTTON, Page.GetByRoleOptions().setName(label).setExact(true))

    fun detailVisible(): Boolean = page.getByRole(AriaRole.DIALOG).first().isVisible

    fun tableVisible(): Boolean = table().isVisible

    fun bulkSelectionVisible(): Boolean = table().locator("input[type=checkbox]:visible, [role=checkbox]:visible").first().isVisible

    fun editOrDeleteControls(): List<String> =
        onSameTab(::DeleteControlsPage).onPage() + page.locator(EDIT_CONTROLS).all().map { "edit" } +
            listOf(AriaRole.BUTTON, AriaRole.LINK).flatMap { role ->
                page.getByRole(role, Page.GetByRoleOptions().setName(MUTATION_LABEL)).all()
                    .filter { it.isVisible }.map { "edit/delete" }
            }

    private fun table() = page.getByRole(AriaRole.TABLE).first()

    private companion object {
        val MUTATION_LABEL = java.util.regex.Pattern.compile("^(Edit|Delete|Sửa|Xóa)(\\s+.*)?$", java.util.regex.Pattern.CASE_INSENSITIVE)
        const val EDIT_CONTROLS = "button[title*=edit i]:visible, button[aria-label*=edit i]:visible, " +
            "button:has(svg.lucide-pencil):visible, button:has(svg.lucide-square-pen):visible, button:has(svg.lucide-trash):visible, " +
            "button:has(svg.lucide-trash-2):visible"
    }
}
