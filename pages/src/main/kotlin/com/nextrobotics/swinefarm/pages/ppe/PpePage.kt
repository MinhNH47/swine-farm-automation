package com.nextrobotics.swinefarm.pages.ppe

import com.microsoft.playwright.Page
import com.nextrobotics.swinefarm.pages.common.CameraSetupPage

/** Đầu trang, 3 box, 2 tab và khối thiết lập camera của PPE Compliance. Locator theo nhãn trong TC, chưa đối chiếu với DOM thật. */
class PpePage(tab: Page? = null) : CameraSetupPage(tab, SETUP) {

    enum class Tab(val en: String) {
        VERIFICATION("PPE Verification"),
        LOG("Access Log"),
    }

    enum class Box(val label: String, val color: String, val iconBackground: String) {
        CHECKS("Total Checks Today", "#155DFC", "#EFF6FF"),
        VIOLATIONS("Violations Today", "#F54900", "#FFF7ED"),
        CAMERAS("Active Cameras", "#00A63E", "#F0FDF4"),
    }

    /** Hai nút mở hộp cấu hình, kèm icon. */
    enum class Tool(val label: String, internal val icon: String) {
        WORK_ZONE("Work zone", "svg[class*='lucide-crop']"),
        COLOURS("Uniform colours", "svg[class*='lucide-shirt']"),
    }

    fun openTab(tab: Tab) = openTab(exactly(tab.en))

    /** Icon khiên cạnh tiêu đề. */
    fun shield(): TitleIcon? = titleIcon("lucide-shield")

    fun boxLabels(): List<String> = boxLabels(Box.entries.map { it.label })

    fun box(box: Box): BoxState? = boxState(box.label)

    /** Số của 3 box theo thứ tự [Box]; box chưa có số thì không có trong danh sách. */
    fun numbers(): List<Int> = Box.entries.mapNotNull { boxValue(it.label) }

    fun hasToolIcon(tool: Tool): Boolean = toolButton(tool).locator(tool.icon).first().isVisible

    fun isToolOutlined(tool: Tool): Boolean = isOutlined(toolButton(tool))

    fun open(tool: Tool) = toolButton(tool).click()

    private fun toolButton(tool: Tool) = setup().button(exactly(tool.label)).first()

    companion object {
        const val PATH = "/applications/ppe-compliance"
        const val TITLE = "PPE Compliance"
        const val SUBTITLE = "Monitor PPE compliance across all zones"
        const val SETUP = "PPE CHECK SETUP"
        const val ZONE = "Zone"
        const val CAMERA = "Camera"
        const val START = "Start Pipeline"
        const val STOP = "Stop Pipeline"
        const val STOPPED = "The pipeline is stopped. Start it to watch this camera."
        val CHIPS = listOf("Select Camera", "Start PPE Check", "Review Results")
    }
}
