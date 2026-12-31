package com.nextrobotics.swinefarm.pages.performance

import com.microsoft.playwright.Page
import com.microsoft.playwright.options.AriaRole
import com.nextrobotics.swinefarm.core.base.BasePage
import com.nextrobotics.swinefarm.pages.camera.CameraManagementPage
import com.nextrobotics.swinefarm.pages.camera.CameraPlaybackPage
import com.nextrobotics.swinefarm.pages.camera.CameraWallPage
import com.nextrobotics.swinefarm.pages.common.DashboardPage
import com.nextrobotics.swinefarm.pages.common.EdgeDevicesPage
import com.nextrobotics.swinefarm.pages.events.EventsPage
import com.nextrobotics.swinefarm.pages.face.FaceAccessPage
import com.nextrobotics.swinefarm.pages.fmon.MonitoringPage
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage
import com.nextrobotics.swinefarm.pages.user.UserManagementPage
import com.nextrobotics.swinefarm.pages.vehicle.VehicleAccessPage

class PerformancePage : BasePage() {
    fun click(selector: String) = page.locator(selector).click()
    fun shown(selector: String) = page.locator(selector).isVisible
    fun texts(selector: String) = page.locator(selector).allInnerTexts().map(String::trim)
    fun available(path: String): Boolean = try {
        navigate(path)
        true
    } catch (_: com.microsoft.playwright.PlaywrightException) {
        false
    }

    fun mediaReady(selector: String) = page.locator(selector).evaluate(
        "e => e.tagName === 'IMG' ? e.complete && e.naturalWidth > 0 : e.readyState >= 2"
    ) == true

    fun loadedMs() = (page.evaluate("Math.round(performance.getEntriesByType('navigation')[0].loadEventEnd)") as Number).toLong()
    fun elapsedMs() = (page.evaluate("performance.now()") as Number).toDouble()

    private fun pagingButton(name: String) =
        page.getByRole(AriaRole.BUTTON, Page.GetByRoleOptions().setName(name).setExact(true))

    fun turn(name: String) = pagingButton(name).click()
    fun atEnd(name: String) = pagingButton(name).let { it.isVisible && !it.isEnabled }

    fun ready(index: Int): Boolean = when (index) {
        0 -> DashboardPage().run { metrics().all { !it.isNullOrBlank() } && chartsReady() }
        1 -> EventsPage().run { count()?.let { it.to > 0 && rows().size == it.to - it.from + 1 } == true }
        2 -> CameraWallPage().tiles().let { tiles -> tiles.isNotEmpty() && tiles.all {
            it.status == CameraWallPage.Status.STREAMING || it.status == CameraWallPage.Status.OFFLINE
        } }
        3 -> CameraPlaybackPage().cameraChoicesLoaded()
        4 -> CameraManagementPage().run { tableCount() != null && visibleRowIds().filterNotNull().isNotEmpty() }
        5 -> EdgeDevicesPage().infoValues().let { it.size == 7 && it.none(String::isBlank) }
        6 -> UserManagementPage().run { userTabCount() != null && showsUserData() && metrics().isNotEmpty() }
        7 -> FaceAccessPage().boxValues().values.all { it != null }
        8 -> MonitoringPage().values().size == MonitoringPage.LABELS.size
        9 -> VehicleAccessPage().boxValues().values.all { it != null }
        10 -> PigCountingPage().run { PigCountingPage.BOXES.all(::visible) && values().all(String::isNotBlank) }
        else -> error("Trang chưa có phép đọc dữ liệu")
    }
}
