package com.nextrobotics.swinefarm.pages.fmon

import com.microsoft.playwright.Locator
import com.nextrobotics.swinefarm.pages.common.visibleLines
import com.nextrobotics.swinefarm.pages.common.AccessModulePage
import com.nextrobotics.swinefarm.pages.face.FaceScreenPage

class MonitoringPage : AccessModulePage(null) {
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
    fun options(name: String) = field(name).locator("option:not([disabled]):not([value=''])").allTextContents().map(String::trim)
    fun selected(name: String) = shownValue(field(name))
    fun choose(name: String, value: String) {
        if (selected(name) != value) field(name).selectOption(com.microsoft.playwright.options.SelectOption().setLabel(value))
    }
    fun buttonState(text: String) = stateOf(setup().button(exactly(text)))
    fun draw() = setup().button(exactly(DRAW)).click()
    fun setupLayout() = setup().locator("select:visible").count() == 2 &&
        setup().locator("svg.lucide-pentagon").isVisible && isOutlined(setup().button(exactly(DRAW))) &&
        !setup().innerText().contains(Regex("""(?im)^\s*(step\s*)?\d+\b"""))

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
        val LABELS = listOf("Sightings Today", "Registered", "Strangers", "Cameras Watching")
    }
}

class MonitoringVideoPage : FaceScreenPage(null) {
    override fun area(): Locator = content().locator("video:visible").first().locator("xpath=ancestor::*[contains(@class,'rounded')][1]")
    private fun recentTitle() = content().getByText(exactly(RECENT)).first()
    private fun refreshButton() = content().button(exactly("Refresh"))
    fun recentBelow() = recentTitle().isVisible && recentTitle().boundingBox().y >= area().boundingBox().y + area().boundingBox().height
    fun refresh(path: String) = sentRequest(path) { refreshButton().click() }
    fun pulse() = colorOf(recentTitle().locator("xpath=..").locator("svg.lucide-activity"), "color")
    fun refreshColor() = colorOf(refreshButton().locator("svg"), "color")
    fun livePaint() = paintOf(content().getByText(Regex("^(● )?LIVE$").toPattern()).first())
    fun liveIcon() = colorOf(content().locator("svg.lucide-scan-face").last(), "color")
    fun dashed() = area().locator("polygon, path[stroke-dasharray]").first().takeIf { it.isVisible }?.evaluate(
        """e=>{const s=getComputedStyle(e);return s.strokeDasharray!='none' && s.stroke=='rgb(34, 211, 238)' &&
            ((s.fill=='rgb(34, 211, 238)' && +s.fillOpacity==0.12)||s.fill=='rgba(34, 211, 238, 0.12)')}"""
    ) == true

    class Recent(val key: List<String>, val photo: Boolean, val style: com.nextrobotics.swinefarm.pages.common.Paint,
                 val clock: com.nextrobotics.swinefarm.pages.common.CellStyle?)

    fun recent(types: List<String>): List<Recent> = panel(exactly(RECENT)).getByText(CLOCK).filter(visible()).all().map { time ->
        val row = time.locator("xpath=ancestor::*[.//img or .//span[following-sibling::span]][1]")
        val badge = row.getByText(exactly(*types.toTypedArray())).first()
        val clock = time.innerText().trim()
        val type = badge.innerText().trim()
        val name = row.visibleLines().firstOrNull { it != type && it != clock }.orEmpty()
        Recent(listOf(name, clock, type), row.locator("img").first().isVisible, paintOf(badge), cellStyle(time))
    }

    companion object {
        const val RECENT = "Recent recognitions"
        private val CLOCK = Regex("""^\d{2}:\d{2}:\d{2}$""").toPattern()
    }
}
