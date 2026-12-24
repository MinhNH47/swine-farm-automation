package com.nextrobotics.swinefarm.pages.face

import com.microsoft.playwright.Page
import com.nextrobotics.swinefarm.core.utils.CssColor
import com.nextrobotics.swinefarm.pages.common.AccessModulePage

/** Đầu trang, 6 box và 3 tab của FaceID Access Control. */
class FaceAccessPage(tab: Page? = null) : AccessModulePage(tab) {

    enum class Tab(val en: String) {
        VERIFICATION("Face Verification"),
        LOG("Access Log"),
        REGISTRATION("FaceID Registration"),
    }

    enum class Box(val label: String, val color: String, val iconBackground: String) {
        REGISTERED("Registered Users", "#155DFC", "#EFF6FF"),
        ATTEMPTS("Access Attempts Today", "#155DFC", "#EFF6FF"),
        APPROVED("Approved Access", "#00A63E", "#F0FDF4"),
        DENIED("Denied Access", "#E7000B", "#FEF2F2"),
        UNKNOWN("Unknown Faces", "#F54900", "#FFF7ED"),
        GATES("Active Gates", "#00A63E", "#F0FDF4"),
    }

    data class TitleIcon(val color: CssColor.Rgba, val beforeTitle: Boolean)

    fun openTab(tab: Tab) = openTab(exactly(tab.en))

    /** Icon vân tay cạnh tiêu đề. */
    fun titleIcon(): TitleIcon? {
        val icon = heading().locator("xpath=..").locator("svg[class*='lucide-fingerprint']").first()
        val position = shownBox(icon) ?: return null
        return TitleIcon(colorOf(icon, "color"), position.x + position.width <= (shownBox(heading())?.x ?: 0.0) + 1)
    }

    fun title(): String = heading().innerText().trim()

    fun subtitleColor(): CssColor.Rgba = colorOf(heading().locator("xpath=following-sibling::p[1]"), "color")

    fun box(box: Box): BoxState? = boxState(box.label)

    /** Số của 6 box, null khi box chưa có số. */
    fun boxValues(): Map<Box, Int?> = Box.entries.associateWith { boxValue(it.label) }

    fun waitForBoxes(timeoutMs: Number): Boolean = waitUntil(timeoutMs) { boxValues().values.all { it != null } }

    companion object {
        const val PATH = "/applications/faceid-access-control"
        const val TITLE_EN = "FaceID Access Control"
        const val SUBTITLE_EN = "Register and verify access using FaceID"
    }
}
