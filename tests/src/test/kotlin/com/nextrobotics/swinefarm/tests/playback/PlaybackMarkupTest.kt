package com.nextrobotics.swinefarm.tests.playback

import com.nextrobotics.swinefarm.pages.camera.CameraPlaybackPage
import com.nextrobotics.swinefarm.tests.support.withMarkup
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.function.Executable

/** Kiểm hàm đọc trang Camera Playback trên HTML tự viết, không mở web, không gọi API. */
class PlaybackMarkupTest {

    @Test
    fun findsEveryKindOfDownloadControl() {
        val controls = listOf(
            """<button><svg class="lucide lucide-download" width="16" height="16"></svg></button>""",
            """<button aria-label="Download clip">x</button><button aria-label="Download clip">y</button>""",
            """<a href="#" download>Clip</a>""",
            """<a href="#">Tải về</a>""",
            """<div role="button">Save clip</div>""",
        )
        assertAll(controls.map { html -> Executable { withPlayback(html) { assertTrue(it.downloadVisible(), html) } } })
    }

    @Test
    fun ignoresOtherControlsAndHiddenDownloads() {
        withPlayback(
            """
            <button aria-label="Fullscreen"><svg class="lucide lucide-maximize" width="16" height="16"></svg></button>
            <button style="display:none">Download</button><p>Loading video, download is not offered</p>
            """,
        ) { assertFalse(it.downloadVisible()) }
    }

    private fun withPlayback(html: String, check: (CameraPlaybackPage) -> Unit) = withMarkup(
        """<button>Download outside the page</button><main><header><div><h1>Camera Playback</h1></div></header>$html</main>""",
    ) { check(CameraPlaybackPage(it)) }
}
