package com.nextrobotics.swinefarm.pages.vehicle

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.nextrobotics.swinefarm.pages.common.FieldError
import com.nextrobotics.swinefarm.pages.common.PanelPage

/** Khối nhập lý do và biển số ở chi tiết event của lượt không đọc được biển. Nhãn do dev cung cấp. */
class VehicleEventPage(tab: Page? = null) : PanelPage(tab) {

    fun hasField(label: String): Boolean = field(label).isVisible

    fun type(label: String, value: String) = withoutValue("ô $label") { typeInto(field(label), value) }

    fun error(label: String): FieldError? = errorOf(field(label))

    fun hasButton(text: String): Boolean = button(text).first().isVisible

    fun press(text: String) = press(button(text))

    /** Số lần [text] xuất hiện trong chữ của trang. */
    fun countOf(text: String): Int = shownText().split(text).size - 1

    fun shownText(): String = page.locator("body").innerText()

    /** [text] còn trên trang dạng chữ hoặc trong ô nhập. */
    fun keeps(text: String): Boolean = text in shownText() ||
        page.locator("input:visible, textarea:visible").evaluateAll("(es, text) => es.some(e => e.value === text)", text) == true

    private fun field(label: String): Locator = fieldControl(page.locator("body"), label(label))

    private fun button(text: String): Locator = page.locator("body").button(exactly(text))
}
