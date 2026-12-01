package com.nextrobotics.swinefarm.pages.events

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.options.AriaRole
import com.nextrobotics.swinefarm.core.base.BasePage
import com.nextrobotics.swinefarm.core.config.EnvConfig
import java.util.regex.Pattern

/** Trang chi tiết event `/events/<id>`: nút ← (link về /events), tiêu đề "Event <id>". */
class EventDetailPage(tab: Page? = null) : BasePage(tab) {

    /** Chờ path có dạng `/events/<id>`; trả id, null khi hết giờ. */
    fun waitForDetail(timeoutMs: Number = EnvConfig.defaultTimeoutMs): String? {
        waitUntil(timeoutMs) { DETAIL_PATH.matcher(currentPath()).matches() }
        return idFromPath()
    }

    fun idFromPath(): String? = DETAIL_PATH.matcher(currentPath()).let { if (it.matches()) it.group(1) else null }

    /** true khi nút ← (link về /events có icon, nằm trước tiêu đề) hiện trong [timeoutMs]. */
    fun hasBackButton(timeoutMs: Number = EnvConfig.defaultTimeoutMs): Boolean = appears(backButton(), timeoutMs)

    fun back() {
        backButton().click()
    }

    /**
     * Nút ←: link về /events có icon, không có chữ và không có title
     * (mục "AI Events" trên sidebar thu gọn có title, các link "View …" có chữ).
     */
    private fun backButton(): Locator =
        page.locator("a[href='/events']:not([title])")
            .filter(Locator.FilterOptions().setHas(page.locator("svg")))
            .filter(Locator.FilterOptions().setHasNot(page.getByText(Pattern.compile("\\S"))))
            .first()

    companion object {
        private val DETAIL_PATH: Pattern = Pattern.compile("^/events/([^/]+)$")
    }
}
