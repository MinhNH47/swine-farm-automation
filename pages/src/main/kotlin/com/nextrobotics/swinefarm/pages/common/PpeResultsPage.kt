package com.nextrobotics.swinefarm.pages.common

import com.microsoft.playwright.Page

/**
 * Bản tạm: phần của trang PPE Compliance dùng để đối chiếu với Dashboard. Khi có page của module PPE thì thay bằng page đó,
 * cách thay ghi ở `docs/automation/handoff/TCDASH_TC2138.md`. Locator theo mô tả của TC, chưa đối chiếu với DOM thật.
 */
class PpeResultsPage(tab: Page? = null) : AccessLogPage(tab) {
    override val evidenceColumn = "EVIDENCE"

    /** Lượt ở khối kết quả gần đây; [status] rỗng khi nhãn không thuộc các chữ cần tìm. */
    data class Recent(val clock: String, val status: String)

    fun waitForRecent(timeoutMs: Number): Boolean = appears(content().getByText(exactly(RECENT)).first(), timeoutMs)

    fun recent(statuses: List<String>): List<Recent> = panel(exactly(RECENT)).getByText(CLOCK).filter(visible()).all().map { time ->
        val row = time.locator("xpath=ancestor::*[.//img or .//span[following-sibling::span]][1]")
        val badge = row.getByText(exactly(*statuses.toTypedArray())).first()
        Recent(time.innerText().trim(), if (badge.isVisible) badge.innerText().trim() else "")
    }

    fun openLog() = content().button(exactly("Access Log")).click()

    companion object {
        const val PATH = "/applications/ppe-compliance"
        private const val RECENT = "Recent PPE results"
        private val CLOCK = Regex("""^\d{2}:\d{2}:\d{2}$""").toPattern()
    }
}
