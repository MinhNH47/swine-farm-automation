package com.nextrobotics.swinefarm.pages.performance

import com.microsoft.playwright.Page
import com.microsoft.playwright.options.AriaRole
import com.nextrobotics.swinefarm.core.base.BasePage
import com.nextrobotics.swinefarm.pages.face.FaceVerificationPage
import com.nextrobotics.swinefarm.pages.face.FaceVerificationPage.Button
import com.nextrobotics.swinefarm.pages.face.FaceVerificationPage.Select
import com.nextrobotics.swinefarm.pages.fmon.MonitoringPage
import com.nextrobotics.swinefarm.pages.vehicle.VehicleGatePage

class PipelinePage(private val service: String, private val zone: String, private val camera: String) : BasePage() {
    val face = FaceVerificationPage()
    private val monitoring = MonitoringPage()
    private val gate = VehicleGatePage()

    fun select(): Boolean = when (service) {
        "FACE" -> {
            face.choose(Select.ZONE, zone)
            face.choose(Select.CAMERA, camera)
            face.selected(Select.ZONE) == zone && face.selected(Select.CAMERA) == camera
        }
        "FMON" -> {
            monitoring.choose(MonitoringPage.ZONE, zone)
            monitoring.choose(MonitoringPage.CAMERA, camera)
            monitoring.selected(MonitoringPage.ZONE) == zone && monitoring.selected(MonitoringPage.CAMERA) == camera
        }
        "VEH" -> {
            gate.chooseZone(zone)
            if (gate.camera(camera)?.checked != true) gate.setCamera(camera, true)
            gate.selectedZone() == zone && gate.camera(camera)?.checked == true
        }
        else -> error("Dịch vụ chưa hỗ trợ")
    }

    private fun label(start: Boolean) = if (start) MonitoringPage.START else MonitoringPage.STOP
    private fun button(start: Boolean) = if (start) Button.START else Button.STOP

    fun control(start: Boolean) = when (service) {
        "FACE" -> face.button(button(start))
        "FMON" -> monitoring.buttonState(label(start))
        else -> if (start) gate.startZone() else gate.stopZone()
    }

    fun press(start: Boolean) {
        when (service) {
            "FACE" -> face.press(button(start))
            "FMON" -> page.getByRole(AriaRole.BUTTON, Page.GetByRoleOptions().setName(label(start)).setExact(true)).click()
            else -> if (start) gate.pressStartZone() else gate.pressStopZone()
        }
    }

    fun matches(running: Boolean, monitoringFrame: String?): Boolean {
        val active = control(!running) ?: return false
        val locked = control(running) ?: return false
        val frame = when (service) {
            "FACE" -> face.runningFrame() != null
            "FMON" -> page.locator(requireNotNull(monitoringFrame)).isVisible
            else -> gate.runningFrame() != null
        }
        return active.enabled && !locked.enabled && locked.dimmed && frame == running
    }
}
