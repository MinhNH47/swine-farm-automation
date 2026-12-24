package com.nextrobotics.swinefarm.pages.fmon

import com.nextrobotics.swinefarm.pages.common.CompactLogPage

class MonitoringLogPage : CompactLogPage(null) {
    override val evidenceColumn = "EVIDENCE"
    fun bold() = title().evaluate("e=>+getComputedStyle(e).fontWeight>=600") == true
    fun dot() = colorOf(header().getByText(exactly("Receiving")).locator("xpath=..").locator("span.rounded-full").first(), "background-color")
    fun receiving() = colorOf(header().getByText(exactly("Receiving")), "color")
    fun noSubtitle() = header().locator("p:visible").all().none { it.boundingBox().y < table().boundingBox().y }
    private fun date() = header().locator("input[type=date]")
    fun day() = date().inputValue()
    fun changeDate(day: String) = typeDate(date(), day)
    fun tryEye(row: Row) = press(eye(row).locator("xpath=ancestor::button[1]"))

    companion object {
        val COLUMNS = "TIME PERSON TYPE CAMERA GATE RESULT REASON EVIDENCE".split(" ")
    }
}
