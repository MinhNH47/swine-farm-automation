package com.nextrobotics.swinefarm.pages.camera

import com.nextrobotics.swinefarm.core.base.BasePage

class CameraWallPage : BasePage() {

    fun cameraTileCount(): Int = feeds().count()

    fun feedsHaveErrors(): Boolean = feeds().evaluateAll("els => els.some(video => video.error !== null)") == true

    private fun feeds() = page.locator("video")
}
