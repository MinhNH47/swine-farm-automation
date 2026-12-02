package com.nextrobotics.swinefarm.pages.events

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.options.AriaRole
import com.nextrobotics.swinefarm.core.base.BasePage
import com.nextrobotics.swinefarm.core.config.EnvConfig
import java.util.regex.Pattern

/** Trang chi tiết event `/events/<id>`: nút ← (link về /events), tiêu đề "Event <id>". */
class EventDetailPage(tab: Page? = null) : BasePage(tab) {

    data class Details(val severity: String, val status: String, val camera: String, val detectedAt: String)

    fun isEventHeadingVisible(): Boolean =
        page.getByRole(AriaRole.HEADING, Page.GetByRoleOptions().setName(EVENT_HEADING)).isVisible

    fun isEventHeadingVisible(code: String): Boolean =
        page.getByRole(AriaRole.HEADING, Page.GetByRoleOptions().setName("Event $code").setExact(true)).isVisible

    fun details(): Details? {
        val section = page.getByRole(AriaRole.HEADING, Page.GetByRoleOptions().setName(INFORMATION).setExact(true))
            .locator("xpath=..")
        val fields = DETAIL_LABELS.map { label ->
            val value = section.getByText(label, Locator.GetByTextOptions().setExact(true))
                .locator("xpath=following-sibling::*[1]")
            if (!value.isVisible) return null
            value.innerText().trim().takeIf { it.isNotEmpty() } ?: return null
        }
        return Details(fields[0], fields[1], fields[2], fields[3])
    }

    fun copyLink(): String = page.url()

    fun openCopiedLink(link: String) {
        page.navigate(link)
    }

    fun back() {
        backButton().click()
    }

    /** Chờ path có dạng `/events/<id>`; trả id, null khi hết giờ. */
    fun waitForDetail(timeoutMs: Number = EnvConfig.defaultTimeoutMs): String? {
        waitUntil(timeoutMs) { DETAIL_PATH.matcher(currentPath()).matches() }
        return idFromPath()
    }

    fun idFromPath(): String? = DETAIL_PATH.matcher(currentPath()).let { if (it.matches()) it.group(1) else null }

    /** true khi nút ← (link về /events có icon, nằm trước tiêu đề) hiện trong [timeoutMs]. */
    fun hasBackButton(timeoutMs: Number = EnvConfig.defaultTimeoutMs): Boolean = appears(backButton(), timeoutMs)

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
        private val EVENT_HEADING = Pattern.compile("^Event EVT-[A-Za-z0-9-]+$")
        private const val INFORMATION = "Event information"
        private val DETAIL_LABELS = listOf("Severity", "Status", "Camera", "Detected at")
        private val DETAIL_PATH: Pattern = Pattern.compile("^/events/([^/]+)$")
    }
}
