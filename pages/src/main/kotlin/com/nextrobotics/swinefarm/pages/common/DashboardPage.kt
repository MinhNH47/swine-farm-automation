package com.nextrobotics.swinefarm.pages.common

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.nextrobotics.swinefarm.core.base.BasePage
import com.nextrobotics.swinefarm.core.config.EnvConfig

/** Trang Dashboard (`/`). */
class DashboardPage(tab: Page? = null) : BasePage(tab) {

    fun open(): DashboardPage {
        navigate(PATH)
        return this
    }

    /** true khi đang ở `/` và tiêu đề "CP Swine Farm System" hiện trong vùng nội dung trong [timeoutMs]. */
    fun isAt(timeoutMs: Number = EnvConfig.defaultTimeoutMs): Boolean =
        waitForPath(PATH, timeoutMs) && appears(title(), timeoutMs)

    fun isSubtitleVisible(): Boolean = subtitle().let { it.count() > 0 && it.isVisible }

    /** Chữ của dòng chứa [text] ở khối hoạt động gần đây; null khi không có. */
    fun liveRowText(text: String): String? {
        val hit = page.locator("main").getByText(text).first()
        return if (hit.count() > 0 && hit.isVisible) rowTextNear(hit) else null
    }

    // Locator giả định theo TC, kiểm lại khi chạy lần đầu.
    private fun title(): Locator = page.locator("main").getByText(TITLE, Locator.GetByTextOptions().setExact(true)).first()

    private fun subtitle(): Locator = page.locator("main").getByText(SUBTITLE, Locator.GetByTextOptions().setExact(true)).first()

    companion object {
        const val PATH = "/"
        const val TITLE = "CP Swine Farm System"
        const val SUBTITLE = "Farm Monitoring Overview"
    }
}
