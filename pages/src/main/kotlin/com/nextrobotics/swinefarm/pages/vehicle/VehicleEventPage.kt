package com.nextrobotics.swinefarm.pages.vehicle

import com.microsoft.playwright.Page
import com.nextrobotics.swinefarm.pages.common.PanelPage

/** Nội dung chi tiết event dùng khi đối chiếu nội dung lượt xe. */
class VehicleEventPage(tab: Page? = null) : PanelPage(tab) {

    fun shownText(): String = page.locator("body").innerText()

}
