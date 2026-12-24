package com.nextrobotics.swinefarm.pages.face

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.nextrobotics.swinefarm.core.utils.CssColor
import com.nextrobotics.swinefarm.pages.common.PanelPage

/** Ô video nền tối có hình bầu dục đặt mặt, dùng ở khối xác minh và khối chụp ảnh. */
abstract class FaceScreenPage(tab: Page?) : PanelPage(tab) {

    /** Khối chứa ô video. */
    protected abstract fun area(): Locator

    /** Vị trí hình bầu dục theo tỉ lệ khung video, từ 0 đến 1. */
    data class Guide(val stroke: CssColor.Rgba, val x: Double, val y: Double, val width: Double, val height: Double)

    /** Video đã giải mã khung hình và thời gian phát tăng; chỉ có thẻ video hoặc ảnh tĩnh là chưa đủ. */
    fun waitForLiveVideo(timeoutMs: Number): Boolean {
        var first: Double? = null
        return waitUntil(timeoutMs) {
            val video = area().locator("video").first()
            val position = if (video.isVisible) (video.evaluate(PLAYBACK_POSITION) as? Number)?.toDouble() else null
            val start = first
            when {
                position == null -> false
                start == null || position < start -> { first = position; false }
                else -> position - start >= PLAYED_SECONDS
            }
        }
    }

    fun showsCamera(code: String): Boolean = area().getByText(word(code)).filter(visible()).first().isVisible

    fun screenBackground(): CssColor.Rgba? = screen().takeIf { it.isVisible }?.let(::effectiveBackground)

    fun guide(): Guide? {
        val shape = screen().locator("ellipse:visible, [class*='rounded-[50%]']:visible, [class*='rounded-full'][class*='border']:visible").first()
        val box = shownBox(shape) ?: return null
        val frame = shownBox(screen()) ?: return null
        val isEllipse = shape.evaluate("e => e.tagName.toLowerCase() === 'ellipse'") == true
        return Guide(
            colorOf(shape, if (isEllipse) "stroke" else "border-top-color"),
            (box.x - frame.x) / frame.width, (box.y - frame.y) / frame.height, box.width / frame.width, box.height / frame.height,
        )
    }

    /** Khung nền tối chứa video, nhãn và hình bầu dục. */
    protected fun screen(): Locator = area().locator("[class*='bg-gray-900']:visible").first()

    private companion object {
        const val PLAYED_SECONDS = 0.3
        const val PLAYBACK_POSITION = """video =>
            video.readyState >= HTMLMediaElement.HAVE_CURRENT_DATA && video.videoWidth > 0 && !video.paused && !video.error &&
                video.getVideoPlaybackQuality().totalVideoFrames > 0 ? video.currentTime : null"""
    }
}
