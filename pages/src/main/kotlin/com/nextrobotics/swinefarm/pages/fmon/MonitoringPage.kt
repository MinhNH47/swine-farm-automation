package com.nextrobotics.swinefarm.pages.fmon

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.nextrobotics.swinefarm.core.utils.CssColor
import com.nextrobotics.swinefarm.pages.common.AccessModulePage
import com.nextrobotics.swinefarm.pages.common.CellStyle
import com.nextrobotics.swinefarm.pages.common.Paint
import com.nextrobotics.swinefarm.pages.common.visibleLines
import com.nextrobotics.swinefarm.pages.face.FaceScreenPage
import com.nextrobotics.swinefarm.pages.face.Zone

class MonitoringPage(tab: Page? = null) : AccessModulePage(tab) {
    /** Khung xanh báo pipeline đang chạy; [textColor] là màu của câu [WATCHING]. */
    data class RunningFrame(val lines: List<String>, val paint: Paint, val textColor: CssColor.Rgba)

    fun openLog() = openTab(exactly(LOG))
    fun boxes() = LABELS.mapNotNull(::boxState)
    fun values() = LABELS.mapNotNull(::boxValue)
    fun boxLabels(): List<String> = content().getByText(exactly(LABELS.first())).first().evaluate(
        """e => Array.from(e.closest('[class*=rounded]').parentElement.children).filter(c=>c.offsetWidth).map(c=>c.innerText.trim())"""
    ).let { raw -> (raw as List<*>).map { it.toString().lineSequence().firstOrNull { line -> line in LABELS }.orEmpty() } }
    fun subtitleColor() = colorOf(heading().locator("xpath=following-sibling::p[1]"), "color")
    fun iconColor() = heading().locator("xpath=..").locator("svg.lucide-scan-face").first()
        .takeIf { it.isVisible && it.evaluate("e=>e.getBoundingClientRect().right<=e.parentElement.querySelector('h1').getBoundingClientRect().left") == true }
        ?.let { colorOf(it, "color") }

    private fun setup() = panel(exactly(SETUP))
    private fun field(name: String) = fieldControl(setup(), label(name))
    private fun button(text: String) = setup().button(exactly(text))
    fun options(name: String) = field(name).locator("option:not([disabled]):not([value=''])").allTextContents().map(String::trim)
    fun selected(name: String) = shownValue(field(name))
    fun canChoose(name: String) = field(name).isEnabled
    fun choose(name: String, value: String) {
        if (selected(name) != value) field(name).selectOption(com.microsoft.playwright.options.SelectOption().setLabel(value))
    }
    fun buttonState(text: String) = stateOf(button(text))
    fun press(text: String) = button(text).click()
    fun draw() = press(DRAW)
    fun setupLayout() = setup().locator("select:visible").count() == 2 &&
        setup().locator("svg.lucide-pentagon").isVisible && isOutlined(button(DRAW)) &&
        !setup().innerText().contains(Regex("""(?im)^\s*(step\s*)?\d+\b"""))

    /** Các dòng chữ của khối thiết lập, để thấy khung thông báo chỉ hiện thoáng qua. */
    fun setupLines(): List<String> = setup().visibleLines()

    private fun watchingText() = content().getByText(exactly(WATCHING)).filter(visible()).first()
    private fun runningBlock() = watchingText().locator("xpath=ancestor-or-self::*[contains(@class,'border')][1]")

    /** null khi không có khung xanh. */
    fun runningFrame(): RunningFrame? =
        if (!watchingText().isVisible) null
        else RunningFrame(runningBlock().visibleLines(), paintOf(runningBlock()), colorOf(watchingText(), "color"))

    fun runningBox() = shownBox(runningBlock())
    fun drawBox() = shownBox(button(DRAW).first())

    /** Đóng tab đang mở trang này. */
    fun closeTab() = page.close()

    companion object {
        const val TITLE = "Face Monitoring"
        const val PATH = "/applications/face-monitoring"
        const val LOG = "Access Log"
        const val SETUP = "MONITORING CAMERA"
        const val CAMERA = "Camera"
        const val ZONE = "Zone"
        const val START = "Start Pipeline"
        const val STOP = "Stop Pipeline"
        const val DRAW = "Draw active zone"
        const val WATCHING = "The pipeline is watching this camera. Every face that walks past is logged below."
        val LABELS = listOf("Sightings Today", "Registered", "Strangers", "Cameras Watching")
    }
}

class MonitoringVideoPage(tab: Page? = null) : FaceScreenPage(tab) {
    override fun area(): Locator = content().locator("video:visible").first().locator("xpath=ancestor::*[contains(@class,'rounded')][1]")
    private fun recentTitle() = content().getByText(exactly(RECENT)).first()
    private fun refreshButton() = content().button(exactly("Refresh"))
    fun refresh(path: String) = sentRequest(path) { refreshButton().click() }
    fun pulse() = colorOf(recentTitle().locator("xpath=..").locator("svg.lucide-activity"), "color")
    fun refreshColor() = colorOf(refreshButton().locator("svg"), "color")
    fun recentTitleBox() = shownBox(recentTitle())
    fun refreshBox() = shownBox(refreshButton().first())
    fun livePaint() = paintOf(content().getByText(Regex("^(● )?LIVE$").toPattern()).first())
    fun liveIcon() = colorOf(content().locator("svg.lucide-scan-face").last(), "color")

    private fun outline() = area().locator("polygon, path[stroke-dasharray]").first()
    fun dashed() = outline().takeIf { it.isVisible }?.evaluate(
        """e=>{const s=getComputedStyle(e);return s.strokeDasharray!='none' && s.stroke=='rgb(34, 211, 238)' &&
            ((s.fill=='rgb(34, 211, 238)' && +s.fillOpacity==0.12)||s.fill=='rgba(34, 211, 238, 0.12)')}"""
    ) == true

    /** Khung bao vùng nét đứt theo tỉ lệ 0–1 của ô video; null khi không có vùng. */
    fun outlineBox(): Zone? {
        val zone = shownBox(outline()) ?: return null
        val frame = shownBox(area().locator("video").first()) ?: return null
        return Zone((zone.x - frame.x) / frame.width, (zone.y - frame.y) / frame.height, zone.width / frame.width, zone.height / frame.height)
    }

    /** [key] là tên, giờ, nhãn Loại; nhãn rỗng và [style] null khi dòng không có nhãn nào trong các Loại đã khai. */
    class Recent(val key: List<String>, val photo: Boolean, val style: Paint?, val clock: CellStyle?)

    fun recent(types: List<String>): List<Recent> = panel(exactly(RECENT)).getByText(CLOCK).filter(visible()).all().map { time ->
        val row = time.locator("xpath=ancestor::*[.//img or .//span[following-sibling::span]][1]")
        val badge = row.getByText(exactly(*types.toTypedArray())).first().takeIf { it.isVisible }
        val clock = time.innerText().trim()
        val type = badge?.innerText()?.trim().orEmpty()
        val name = row.visibleLines().firstOrNull { it != type && it != clock }.orEmpty()
        Recent(listOf(name, clock, type), row.locator("img").first().isVisible, badge?.let(::paintOf), cellStyle(time))
    }

    companion object {
        const val RECENT = "Recent recognitions"
        private val CLOCK = Regex("""^\d{2}:\d{2}:\d{2}$""").toPattern()
    }
}
