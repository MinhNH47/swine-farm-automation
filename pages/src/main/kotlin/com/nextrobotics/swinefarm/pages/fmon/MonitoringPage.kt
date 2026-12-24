package com.nextrobotics.swinefarm.pages.fmon

import com.nextrobotics.swinefarm.pages.common.CameraSetupPage
import com.nextrobotics.swinefarm.pages.common.CellStyle
import com.nextrobotics.swinefarm.pages.common.CompactLogPage
import com.nextrobotics.swinefarm.pages.common.Paint
import com.nextrobotics.swinefarm.pages.common.visibleLines
import com.nextrobotics.swinefarm.pages.face.LivePanelPage

class MonitoringPage : CameraSetupPage(null, SETUP) {
    fun openLog() = openTab(exactly(LOG))
    fun boxes() = LABELS.mapNotNull(::boxState)
    fun values() = LABELS.mapNotNull(::boxValue)
    fun boxLabels(): List<String> = boxLabels(LABELS)
    fun subtitleColor() = colorOf(heading().locator("xpath=following-sibling::p[1]"), "color")
    fun iconColor() = titleIcon("lucide-scan-face")?.takeIf { it.beforeTitle }?.color
    fun draw() = setup().button(exactly(DRAW)).click()
    fun setupLayout() = setup().locator("select:visible").count() == 2 &&
        setup().locator("svg.lucide-pentagon").isVisible && isOutlined(setup().button(exactly(DRAW))) &&
        !setup().innerText().contains(Regex("""(?im)^\s*(step\s*)?\d+\b"""))

    companion object {
        const val TITLE = "Face Monitoring"
        const val PATH = "/applications/face-monitoring"
        const val LOG = CompactLogPage.LOG
        const val SETUP = "MONITORING CAMERA"
        const val CAMERA = "Camera"
        const val ZONE = "Zone"
        const val START = "Start Pipeline"
        const val STOP = "Stop Pipeline"
        const val DRAW = "Draw active zone"
        val LABELS = listOf("Sightings Today", "Registered", "Strangers", "Cameras Watching")
    }
}

class MonitoringVideoPage : LivePanelPage(null, RECENT) {
    override fun refreshButton() = content().button(exactly("Refresh"))
    fun refreshColor() = colorOf(refreshButton().locator("svg"), "color")
    fun liveIcon() = colorOf(content().locator("svg.lucide-scan-face").last(), "color")
    fun dashed() = region().takeIf { it.isVisible }?.evaluate(
        """e=>{const s=getComputedStyle(e);return s.strokeDasharray!='none' && s.stroke=='rgb(34, 211, 238)' &&
            ((s.fill=='rgb(34, 211, 238)' && +s.fillOpacity==0.12)||s.fill=='rgba(34, 211, 238, 0.12)')}"""
    ) == true

    class Recent(val key: List<String>, val photo: Boolean, val style: Paint, val clock: CellStyle?)

    fun recent(types: List<String>): List<Recent> = recentPanel().getByText(CLOCK).filter(visible()).all().map { time ->
        val row = time.locator("xpath=ancestor::*[.//img or .//span[following-sibling::span]][1]")
        val badge = row.getByText(exactly(*types.toTypedArray())).first()
        val clock = time.innerText().trim()
        val type = badge.innerText().trim()
        val name = row.visibleLines().firstOrNull { it != type && it != clock }.orEmpty()
        Recent(listOf(name, clock, type), row.locator("img").first().isVisible, paintOf(badge), cellStyle(time))
    }

    companion object {
        const val RECENT = "Recent recognitions"
    }
}
