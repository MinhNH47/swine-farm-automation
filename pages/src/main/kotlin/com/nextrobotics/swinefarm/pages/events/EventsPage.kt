package com.nextrobotics.swinefarm.pages.events

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.options.AriaRole
import com.nextrobotics.swinefarm.core.base.BasePage
import com.nextrobotics.swinefarm.core.config.EnvConfig
import java.util.regex.Pattern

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

    /** Bấm icon mắt ("View Evidence") ở dòng đầu bảng. */
    fun clickViewFirstRow() {
        viewLink(dataRows().first()).click()
    }

    fun rowHasDetection(index: Int, detectedObject: String): Boolean =
        dataRows().nth(index).getByRole(
            AriaRole.CELL, Locator.GetByRoleOptions().setName(detectedObject).setExact(true),
        ).isVisible

    fun clickViewEvidence(detectedObject: String) {
        viewLink(rowForDetection(detectedObject)).click()
    }

    fun eventCode(detectedObject: String): String = codeLink(rowForDetection(detectedObject)).innerText().trim()

    fun clickEventCode(detectedObject: String) {
        codeLink(rowForDetection(detectedObject)).click()
    }

    fun hasDetection(detectedObject: String): Boolean = rowForDetection(detectedObject).isVisible

    private fun rowForDetection(detectedObject: String): Locator =
        dataRows().filter(Locator.FilterOptions().setHas(page.getByRole(
            AriaRole.CELL, Page.GetByRoleOptions().setName(detectedObject).setExact(true),
        )))

    private fun codeLink(row: Locator): Locator =
        row.getByRole(AriaRole.LINK, Locator.GetByRoleOptions().setName(EVENT_CODE))

    // ── Locator (theo aria snapshot) ──────────────────────────────────────────

    /** Dòng dữ liệu: row có cell (bỏ dòng tiêu đề). */
    private fun dataRows(): Locator =
        page.getByRole(AriaRole.ROW).filter(Locator.FilterOptions().setHas(page.getByRole(AriaRole.CELL)))

    private fun viewLink(row: Locator): Locator =
        row.getByRole(AriaRole.LINK, Locator.GetByRoleOptions().setName(VIEW_NAME)).first()

    companion object {
        const val PATH = "/events"
        private val EVENT_CODE = Pattern.compile("^EVT-[A-Za-z0-9-]+$")
        private val VIEW_NAME = Pattern.compile("^(View Evidence|Xem bằng chứng)$", Pattern.CASE_INSENSITIVE)

        /** Thời gian chờ mặc định khi mở trang chi tiết (TC: tối đa 5 giây). */
        val DETAIL_TIMEOUT_MS: Int get() = minOf(5_000, EnvConfig.defaultTimeoutMs)
    }
}
