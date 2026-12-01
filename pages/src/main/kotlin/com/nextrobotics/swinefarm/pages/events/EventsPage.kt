package com.nextrobotics.swinefarm.pages.events

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.options.AriaRole
import com.nextrobotics.swinefarm.core.base.BasePage
import com.nextrobotics.swinefarm.core.config.EnvConfig

/**
 * Trang AI Events (`/events`): bảng event, mỗi dòng có mã event (link), các ô thông tin và
 * 3 nút thao tác "View Evidence" (link), "Resolved", "Mark as False Positive".
 */
class EventsPage(tab: Page? = null) : BasePage(tab) {

    fun open(): EventsPage {
        navigate(PATH)
        return this
    }

    /** Chờ bảng có ít nhất 1 dòng dữ liệu; false khi hết giờ. */
    fun waitForRows(timeoutMs: Number = 15_000): Boolean = appears(dataRows().first(), timeoutMs)

    fun dataRowCount(): Int = dataRows().count()

    /** Mã event ở dòng đầu (chữ của link mã event). */
    fun firstRowEventCode(): String? = dataRows().first().getByRole(AriaRole.LINK).first().innerText().trim().ifEmpty { null }

    /** Bấm icon mắt ("View Evidence") ở dòng đầu bảng. */
    fun clickViewFirstRow() {
        viewLink(dataRows().first()).click()
    }

    // ── Locator (theo aria snapshot) ──────────────────────────────────────────

    /** Dòng dữ liệu: row có cell (bỏ dòng tiêu đề). */
    private fun dataRows(): Locator =
        page.getByRole(AriaRole.ROW).filter(Locator.FilterOptions().setHas(page.getByRole(AriaRole.CELL)))

    private fun viewLink(row: Locator): Locator =
        row.getByRole(AriaRole.LINK, Locator.GetByRoleOptions().setName(VIEW_NAME)).first()

    companion object {
        const val PATH = "/events"
        private val VIEW_NAME = java.util.regex.Pattern.compile("^(View Evidence|Xem bằng chứng)$", java.util.regex.Pattern.CASE_INSENSITIVE)

        /** Thời gian chờ mặc định khi mở trang chi tiết (TC: tối đa 5 giây). */
        val DETAIL_TIMEOUT_MS: Int get() = minOf(5_000, EnvConfig.defaultTimeoutMs)
    }
}
