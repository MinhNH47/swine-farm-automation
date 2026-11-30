package com.nextrobotics.swinefarm.core.config

/** Trình duyệt và thiết bị giả lập cho 1 test; chọn theo tag `Android` / `iOS`, còn lại là [DESKTOP]. */
enum class DeviceProfile(
    val engine: Engine,
    val isMobile: Boolean,
    val hasTouch: Boolean,
    val deviceScaleFactor: Double?,
    val userAgent: String?,
    private val fixedSize: Pair<Int, Int>?,
) {
    DESKTOP(Engine.CHROMIUM, false, false, null, null, null),
    ANDROID(
        Engine.CHROMIUM, true, true, 3.0,
        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) " +
            "Chrome/131.0.0.0 Mobile Safari/537.36",
        390 to 844,
    ),
    IOS(
        Engine.WEBKIT, true, true, 3.0,
        "Mozilla/5.0 (iPhone; CPU iPhone OS 17_5 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) " +
            "Version/17.5 Mobile/15E148 Safari/604.1",
        390 to 844,
    );

    enum class Engine { CHROMIUM, WEBKIT }

    /** Viewport dọc; desktop lấy từ `SF_VIEWPORT`. Xoay ngang bằng `BasePage.setViewport(844, 390)`. */
    val viewport: Pair<Int, Int> get() = fixedSize ?: EnvConfig.viewport

    companion object {
        fun fromTags(tags: Collection<String>): DeviceProfile {
            val lower = tags.map { it.lowercase() }
            return when {
                "android" in lower -> ANDROID
                "ios" in lower -> IOS
                else -> DESKTOP
            }
        }
    }
}
