package com.nextrobotics.swinefarm.core.config

import java.nio.file.Path

data class BrowserTarget(
    val engine: DeviceProfile.Engine,
    val channel: String? = null,
    val executable: Path? = null,
) {
    init {
        require(channel == null || executable == null)
        require(engine == DeviceProfile.Engine.CHROMIUM || channel == null && executable == null)
    }
}
