package com.nextrobotics.swinefarm.pages.common

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.options.AriaRole
import com.nextrobotics.swinefarm.core.base.BasePage

class PigCountingHistoryPage : BasePage() {
    data class Session(val id: String, val direction: String, val aiCount: Int)

    fun openHistory() {
        page.getByRole(AriaRole.BUTTON, Page.GetByRoleOptions().setName(HISTORY).setExact(true)).click()
    }

    fun rows(): List<Session> {
        val headers = table().getByRole(AriaRole.COLUMNHEADER).allInnerTexts().map { it.trim().uppercase() }
        val indexes = COLUMNS.map(headers::indexOf)
        if (indexes.any { it < 0 }) return emptyList()
        val (id, direction, count) = indexes
        return table().getByRole(AriaRole.ROW).all().mapNotNull { row ->
            val fields = row.getByRole(AriaRole.CELL).allInnerTexts().map(String::trim)
            val aiCount = fields.getOrNull(count)?.replace(",", "")?.toIntOrNull() ?: return@mapNotNull null
            Session(fields[id], fields[direction].lowercase(), aiCount)
        }
    }

    fun waitForTable(): Boolean = appears(table())

    private fun table(): Locator = page.getByRole(AriaRole.TABLE)

    companion object {
        private const val HISTORY = "Counting History"
        private val COLUMNS = listOf("SESSION ID", "DIRECTION", "AI COUNT")
    }
}
