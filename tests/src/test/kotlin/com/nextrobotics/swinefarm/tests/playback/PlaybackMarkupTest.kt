package com.nextrobotics.swinefarm.tests.playback

import com.microsoft.playwright.Page
import com.microsoft.playwright.Route
import com.nextrobotics.swinefarm.pages.camera.CameraPlaybackPage
import com.nextrobotics.swinefarm.pages.camera.RecordingControlsPage
import com.nextrobotics.swinefarm.pages.camera.RecordingControlsPage.Companion.BUTTON
import com.nextrobotics.swinefarm.pages.camera.RecordingControlsPage.Companion.FIELD
import com.nextrobotics.swinefarm.pages.camera.RecordingControlsPage.Companion.SWITCH
import com.nextrobotics.swinefarm.tests.support.withMarkup
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.function.Executable
import java.net.URI
import java.util.Base64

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

    @Test
    fun findsEveryKindOfRecordingControl() {
        val controls = mapOf(
            """<label>Recording <input type="checkbox"></label>""" to SWITCH,
            """<div><span>Save recordings</span><div><button role="switch" aria-checked="true"></button></div></div>""" to SWITCH,
            """<label for="r">Ghi hình</label><input id="r" type="checkbox" style="display:none">""" to SWITCH,
            """<div><p>Lưu bản ghi</p><select><option>On</option><option>Off</option></select></div>""" to FIELD,
            """<label>Recording mode <select><option>Continuous</option></select></label>""" to FIELD,
            """<button>Stop recording</button>""" to BUTTON,
            """<button title="Record">x</button>""" to BUTTON,
            """<a href="#" aria-label="Tắt ghi hình">x</a>""" to BUTTON,
            """<div role="menuitem">Recording: Off</div>""" to BUTTON,
        )
        assertAll(controls.map { (html, kind) ->
            Executable { withMarkup("<main>$html</main>") { assertEquals(listOf(kind), RecordingControlsPage(it).onPage(), html) } }
        })
    }

    @Test
    fun ignoresTimelineSlotsAndOtherControls() {
        withMarkup(
            """
            <main>
              <button aria-label="06:30–07:00 · Recorded"></button><button aria-label="07:00–07:30 · Save recording off">x</button>
              <span>Recorded</span><p>Turn recording on is not allowed</p><a href="#">View recordings</a>
              <button style="display:none">Stop recording</button><label style="display:none">Recording <input type="checkbox"></label>
              <label>Pig Counting <input type="checkbox"></label><label>Camera <select><option>Recorder room</option></select></label>
              <button>Start</button><button>Next Step</button>
            </main>
            """,
        ) { assertEquals(emptyList<String>(), RecordingControlsPage(it).onPage()) }
    }

    @Test
    fun readsTheNoticeWithoutClockSpeedAndLoadingText() {
        withPlayer("""<span class="absolute">26/12/2026 06:30:05</span><span class="absolute">1×</span><p>Loading video…</p>$SPINNER""") {
            assertAll({ assertNull(it.playerNotice()) }, { assertTrue(it.loadingVisible()) })
        }
        withPlayer("""<span class="absolute">06:30:05</span><p>Video file is damaged</p><p>Choose another segment</p><div hidden>$SPINNER</div>""") {
            assertAll(
                { assertEquals("Video file is damaged\nChoose another segment", it.playerNotice()) },
                { assertFalse(it.loadingVisible()) },
            )
        }
    }

    @Test
    fun readsTheNoticeWhenThePlayerIsRemoved() {
        withPlayback("""<div><p>Recording has expired</p></div><section><h3>Timeline</h3></section>""") {
            assertEquals("Recording has expired", it.playerNotice())
        }
    }

    @Test
    fun dragsTheProgressThumbToTheRequestedPart() {
        withPlayer("", """<input type="range" min="0" max="1800" value="60" style="width:900px" oninput="window.moves = (window.moves || 0) + 1">""") { page, view ->
            view.dragProgress(0.5)
            val value = (page.evaluate("() => Number(document.querySelector('input').value)") as Number).toInt()
            assertAll(
                { assertTrue(value in 895..905, "đang ở giây $value") },
                { assertTrue((page.evaluate("() => window.moves") as Number).toInt() > 1, "nút trượt đi qua các vị trí giữa") },
            )
        }
    }

    @Test
    fun opensOnlyFilesThatDecodeAsVideo() {
        withMarkup("<canvas width=64 height=64></canvas>") { page ->
            val clip = Base64.getDecoder().decode(page.evaluate(RECORD_CLIP) as String)
            page.route("**/*") { route ->
                when (URI(route.request().url()).path) {
                    "/" -> route.answer(200, "text/html", "<title>farm</title>".toByteArray())
                    "/api/files/clip" -> route.answer(200, "video/webm", clip)
                    "/api/files/damaged" -> route.answer(200, "video/webm", "not a video".toByteArray())
                    else -> route.answer(404, "text/plain", ByteArray(0))
                }
            }
            page.navigate(URI("https", "farm.test", "/", null).toString())
            val view = CameraPlaybackPage(page)
            assertAll(
                { assertTrue(view.opensVideoFile("/api/files/clip", 10_000)) },
                { assertFalse(view.opensVideoFile("/api/files/damaged", 10_000)) },
                { assertFalse(view.opensVideoFile("/api/files/missing", 10_000)) },
            )
        }
    }

    private fun Route.answer(status: Int, type: String, body: ByteArray) =
        fulfill(Route.FulfillOptions().setStatus(status).setContentType(type).setBodyBytes(body))

    private fun withPlayer(screen: String, controls: String = "", check: (Page, CameraPlaybackPage) -> Unit) = withMarkup(
        """<style>[hidden]{display:none}.absolute{position:absolute}.overflow-hidden{overflow:hidden}</style>
           <main><header><div><h1>Camera Playback</h1></div></header>
           <div class="overflow-hidden"><div><video width="320" height="180"></video>$screen</div><div>$controls</div></div></main>""",
    ) { check(it, CameraPlaybackPage(it)) }

    private fun withPlayer(screen: String, check: (CameraPlaybackPage) -> Unit) = withPlayer(screen) { _, view -> check(view) }

    private fun withPlayback(html: String, check: (CameraPlaybackPage) -> Unit) = withMarkup(
        """<button>Download outside the page</button><main><header><div><h1>Camera Playback</h1></div></header>$html</main>""",
    ) { check(CameraPlaybackPage(it)) }

    private companion object {
        const val SPINNER = """<svg class="lucide lucide-loader-circle animate-spin" width="16" height="16"></svg>"""

        /** Quay canvas nửa giây để có một tệp video thật mà không cần chép tệp vào repo. */
        const val RECORD_CLIP = """async () => {
            const canvas = document.querySelector('canvas'), brush = canvas.getContext('2d');
            const recorder = new MediaRecorder(canvas.captureStream(25), {mimeType: 'video/webm'});
            const parts = [];
            recorder.ondataavailable = e => parts.push(e.data);
            const done = new Promise(resolve => { recorder.onstop = resolve; });
            recorder.start();
            for (let i = 0; i < 12; i++) {
                brush.fillStyle = i % 2 ? 'red' : 'blue';
                brush.fillRect(0, 0, 64, 64);
                await new Promise(resolve => setTimeout(resolve, 40));
            }
            recorder.stop();
            await done;
            const bytes = new Uint8Array(await new Blob(parts).arrayBuffer());
            return btoa(bytes.reduce((text, byte) => text + String.fromCharCode(byte), ''));
        }"""
    }
}
