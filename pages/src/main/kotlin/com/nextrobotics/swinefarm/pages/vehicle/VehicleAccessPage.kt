package com.nextrobotics.swinefarm.pages.vehicle

import com.microsoft.playwright.Page
import com.nextrobotics.swinefarm.pages.common.AccessModulePage

/** Đầu trang, 5 box và 3 tab của Vehicle Access Control. */
class VehicleAccessPage(tab: Page? = null) : AccessModulePage(tab) {

    enum class Tab(val en: String, val vi: String) {
        VERIFICATION("Vehicle Verification", "Xác minh xe"),
        LOG("Access Log", "Nhật ký truy cập"),
        REGISTRATION("Vehicle Registration", "Đăng ký phương tiện"),
    }

    enum class Box(val label: String) {
        TODAY("Vehicles Today (in the loaded log)"),
        APPROVED("Approved Entries"),
        DENIED("Denied Entries"),
        VIOLATIONS("Disinfection Violations"),
        UNKNOWN("Unknown Plates"),
    }

    fun openTab(tab: Tab) = openTab(exactly(tab.en, tab.vi))

    /** Chờ cả 5 box có số; false khi hết giờ. */
    fun waitForBoxes(timeoutMs: Number): Boolean = waitUntil(timeoutMs) { boxValues().values.all { it != null } }

    /** Số của 5 box, null khi box chưa có số. */
    fun boxValues(): Map<Box, Int?> = Box.entries.associateWith { box ->
        boxValue(box.label)
    }

    fun box(box: Box): BoxState? = boxState(box.label)

    /** Thanh bước dạng danh sách đánh số hoặc có bước hiện tại. */
    fun hasStepBar(): Boolean = content().locator("ol:visible, [aria-current=step]:visible, [class*='stepper']:visible").first().isVisible

    companion object {
        const val PATH = "/applications/vehicle-access-control"
        const val TITLE_EN = "Vehicle Access Control"
        const val TITLE_VI = "Kiểm soát xe vào/ra"
        const val SUBTITLE_EN = "License plate recognition and vehicle disinfection compliance"
        const val SUBTITLE_VI = "Nhận dạng biển số xe và giám sát tuân thủ khử trùng"
    }
}
