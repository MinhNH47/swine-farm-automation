package com.nextrobotics.swinefarm.pages.face

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.nextrobotics.swinefarm.core.utils.CssColor
import com.nextrobotics.swinefarm.pages.common.Paint

/** Khung camera trực tiếp và khối kết quả gần đây có tiêu đề [recentName]. */
abstract class LivePanelPage(tab: Page?, private val recentName: String) : FaceScreenPage(tab) {

    fun recentBelow(): Boolean =
        recentTitle().isVisible && recentTitle().boundingBox().y >= area().boundingBox().y + area().boundingBox().height

    fun pulse(): CssColor.Rgba = colorOf(recentTitle().locator("xpath=..").locator("svg.lucide-activity"), "color")

    fun livePaint(): Paint = paintOf(liveTag())

    /** Bấm tải lại rồi đọc request tới [path] gửi ngay sau đó. */
    fun refresh(path: String) = sentRequest(path) { refreshButton().click() }

    override fun area(): Locator =
        content().locator("video:visible").first().locator("xpath=ancestor::*[contains(@class,'rounded')][1]")

    protected abstract fun refreshButton(): Locator

    protected fun recentTitle(): Locator = content().getByText(exactly(recentName)).first()

    protected fun recentPanel(): Locator = panel(exactly(recentName))

    protected fun liveTag(): Locator = content().getByText(Regex("^(● )?LIVE$").toPattern()).first()

    /** Vùng đã lưu vẽ chồng lên video. */
    protected fun region(): Locator = area().locator("polygon, path[stroke-dasharray]").first()

    protected companion object {
        val CLOCK = Regex("""^\d{2}:\d{2}:\d{2}$""").toPattern()
    }
}
