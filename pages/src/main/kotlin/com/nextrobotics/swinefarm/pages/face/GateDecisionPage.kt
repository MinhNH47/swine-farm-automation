package com.nextrobotics.swinefarm.pages.face

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.nextrobotics.swinefarm.pages.common.ControlState
import com.nextrobotics.swinefarm.pages.common.PanelPage

/** Ô lý do và 2 nút Approve, Deny ở trang chi tiết event của lượt Unknown tại cổng. Vị trí chưa đối chiếu với DOM thật. */
class GateDecisionPage(tab: Page? = null) : PanelPage(tab) {
    enum class Choice(val en: String) { APPROVE("Approve"), DENY("Deny") }

    fun button(choice: Choice): ControlState? = stateOf(choiceButton(choice))

    fun hasReasonField(): Boolean = reason().isVisible

    fun typeReason(text: String) = reason().fill(text)

    fun press(choice: Choice) = choiceButton(choice).first().click()

    /** Giá trị ghi ngay sau nhãn [label] trên trang; null khi không có nhãn. */
    fun valueOf(label: String): String? = valueAfter(body(), label)

    /** Ảnh bằng chứng của event đã tải được nội dung. */
    fun waitForPhoto(): Boolean = waitUntil {
        body().locator(".aspect-video img:visible").evaluateAll("images => images.some(i => i.complete && i.naturalWidth > 0)") == true
    }

    fun contains(text: String): Boolean = body().getByText(text).filter(visible()).first().isVisible

    private fun body(): Locator = page.locator("body")

    private fun choiceButton(choice: Choice): Locator = body().button(exactly(choice.en))

    /** Ô nhập chữ trong khối nhỏ nhất chứa cả nút Approve. */
    private fun reason(): Locator = choiceButton(Choice.APPROVE).first()
        .locator("xpath=ancestor::*[.//textarea or .//input[not(@type) or @type='text']][1]").locator("textarea, input:not([type]), input[type=text]").first()
}
