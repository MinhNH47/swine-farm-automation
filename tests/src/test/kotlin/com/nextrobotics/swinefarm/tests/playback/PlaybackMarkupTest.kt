package com.nextrobotics.swinefarm.tests.playback

import com.microsoft.playwright.Page
import com.microsoft.playwright.Route
import com.nextrobotics.swinefarm.pages.camera.CameraPlaybackPage
import com.nextrobotics.swinefarm.pages.camera.DownloadControls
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
            icon("lucide lucide-download"), icon("lucide lucide-file-down"), icon("lucide lucide-cloud-download"), icon("lucide lucide-hard-drive-download"),
            icon("lucide lucide-arrow-down-to-line"),
            """<button aria-label="Download clip">x</button>""",
            """<a href="#" download>Clip</a>""",
            """<a href="#">Tải về</a>""",
            """<div role="button">Save clip</div>""",
            "<button>Save video</button>", "<button>Export clip</button>", "<button>Tải đoạn này</button>",
            """<ul><li role="menuitem">Download clip</li></ul>""",
        )
        assertAll(controls.flatMap { html ->
            listOf(
                Executable { withPlayback(html) { assertEquals(1 to 0, it.downloadControls(WATCH_MS).let { all -> all.found.size to all.unsure.size }, "ngoài khung phát: $html") } },
                Executable { withPlayer("", PLAYER_ROW + html) { _, it ->
                    assertEquals(1 to 0, it.downloadControls(WATCH_MS).let { all -> all.found.size to all.unsure.size }, "trong khung phát: $html")
                } },
            )
        })
    }

    /** Nút không rõ dùng làm gì thì không được bỏ sót, cũng không kết luận là nút tải. */
    @Test
    fun describesPlayerControlsOutsideTheKnownRow() {
        val extra = mapOf(
            icon("") to "icon không rõ",
            icon("lucide lucide-ellipsis-vertical") to "icon lucide-ellipsis-vertical",
            """<div style="cursor:pointer"><svg class="lucide lucide-share" width="16" height="16"></svg></div>""" to "icon lucide-share",
            """<button aria-label="More options">x</button>""" to "More options",
        )
        assertAll(extra.map { (html, description) ->
            Executable {
                withPlayer("", PLAYER_ROW + html) { _, view ->
                    val controls = view.downloadControls(WATCH_MS)
                    assertEquals(emptyList<String>(), controls.found, html)
                    assertTrue(controls.unsure.singleOrNull()?.contains(description) == true, "$html: ${controls.unsure}")
                }
            }
        })
        withPlayback(icon("")) { assertTrue(it.downloadControls(WATCH_MS).unsure.single().startsWith("ngoài khung phát: button"), "nút không tên ngoài khung phát") }
    }

    @Test
    fun knownControlsAndHiddenDownloadsAreNotReported() {
        val outside = """
            <div class="rdp"><button name="next-month"><svg width="16" height="16"></svg></button></div>
            <select><option>Export gate</option></select><div data-slot="tooltip-trigger"><button aria-label="06:30–07:00 · Recorded clip"></button></div>
            <button aria-label="Pick a date"><svg class="lucide lucide-calendar" width="16" height="16"></svg></button><button>Tải lại</button>
            <button style="display:none">Download</button><p>Loading video, download is not offered</p>"""
        withPlayer("""<span class="absolute">26/12/2026 06:30:05</span><svg class="lucide lucide-circle-play" width="16" height="16"></svg>""", PLAYER_ROW, outside) { _, view ->
            assertEquals(DownloadControls(emptyList(), emptyList()), view.downloadControls(WATCH_MS))
        }
    }

    /** Nút tốc độ có nhãn riêng và lớp phủ để bấm phát không phải nút thừa; lớp phủ có thuộc tính tải thì vẫn là nút tải. */
    @Test
    fun speedLabelsAndTheClickLayerOverTheVideoAreNotExtraControls() {
        val labelled = PLAYER_ROW.replace("<button>1.5×</button>", """<button aria-label="1.5×" title="Speed 1.5×">1.5×</button>""")
            .replace("<button>2×</button>", """<button aria-label="Playback speed 2×">2×</button>""")
        fun layer(tag: String, attributes: String = "", style: String = LAYER) =
            """<div style="position:relative;height:0;margin-top:-184px"><$tag $attributes style="$style"></$tag></div>"""
        fun controls(screen: String): DownloadControls {
            lateinit var seen: DownloadControls
            withPlayer(screen, labelled) { _, view -> seen = view.downloadControls(WATCH_MS) }
            return seen
        }
        assertAll(
            { assertEquals(DownloadControls(emptyList(), emptyList()), controls(layer("div"))) },
            { assertEquals(DownloadControls(emptyList(), emptyList()), controls(layer("button"))) },
            { assertEquals(1 to 0, controls(layer("a", "href='#' download")).let { it.found.size to it.unsure.size }, "liên kết tải phủ khung video") },
            { assertEquals(0 to 1, controls(layer("div", style = LAYER.replace("height:180px", "height:60px"))).let { it.found.size to it.unsure.size }, "chỉ phủ một phần") },
        )
    }

    /** Playwright chuyển regex sang JavaScript nên tên ô dựng bằng \Q…\E không khớp ô nào. */
    @Test
    fun readsHoversAndClicksTheSlotOfTheGivenRange() = withMarkup(
        """<main><header><div><h1>Camera Playback</h1></div></header><section><h3>Timeline</h3><div>${SLOTS.joinToString("")}</div></section></main>""",
    ) { page ->
        val view = CameraPlaybackPage(page)
        assertAll(
            { assertEquals("06:30–07:00 · Recorded", view.slot("06:30–07:00").label) },
            { assertTrue(view.slot("06:30–07:00").style.background.matches("#008000")) },
            { assertEquals("07:00–07:30", view.slot("07:00–07:30").label, "ô không có chữ sau khung giờ") },
            { assertEquals("Slot 07:00–07:30", view.hoverSlot("07:00–07:30")) },
        )
        view.clickSlot("06:30–07:00")
        assertEquals("06:30–07:00 · Recorded", page.evaluate("() => window.clicked"))
    }

    @Test
    fun waitsForADownloadButtonThatAppearsLate() = withPlayer("", PLAYER_ROW) { page, view ->
        page.evaluate("() => setTimeout(() => document.querySelector('main').insertAdjacentHTML('beforeend', '<button>Download</button>'), 600)")
        assertEquals(1, view.downloadControls(3_000).found.size)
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

    private fun icon(classes: String) = """<button><svg class="$classes" width="16" height="16"></svg></button>"""

    private fun withPlayer(screen: String, controls: String = "", outside: String = "", check: (Page, CameraPlaybackPage) -> Unit) = withMarkup(
        """<style>[hidden]{display:none}.absolute{position:absolute}.overflow-hidden{overflow:hidden}</style>
           <main><header><div><h1>Camera Playback</h1></div></header>$outside
           <div class="overflow-hidden"><div><video width="320" height="180"></video>$screen</div><div>$controls</div></div></main>""",
    ) { check(it, CameraPlaybackPage(it)) }

    private fun withPlayer(screen: String, check: (CameraPlaybackPage) -> Unit) = withPlayer(screen) { _, view -> check(view) }

    private fun withPlayback(html: String, check: (CameraPlaybackPage) -> Unit) = withMarkup(
        """<button>Download outside the page</button><main><header><div><h1>Camera Playback</h1></div></header>$html</main>""",
    ) { check(CameraPlaybackPage(it)) }

    private companion object {
        /** Playwright coi hạn 0 là không có hạn, nên lấy một khoảng ngắn. */
        const val WATCH_MS = 100L
        const val SPINNER = """<svg class="lucide lucide-loader-circle animate-spin" width="16" height="16"></svg>"""

        /** Đủ thanh tiến độ, 5 nút điều khiển, 4 tốc độ và nút toàn màn hình như TCCPB_006 liệt kê. */
        val PLAYER_ROW = """<div style="cursor:pointer"><input type="range"><span>06:30</span></div>""" +
            listOf("skip-back", "rotate-ccw", "pause", "rotate-cw", "skip-forward").joinToString("") {
                """<button><svg class="lucide lucide-$it" width="16" height="16"></svg></button>"""
            } + """<span>Speed</span><div role="group"><button>0.5×</button><button>1×</button><button>1.5×</button><button>2×</button></div>
            <button aria-label="Fullscreen"><svg class="lucide lucide-maximize" width="16" height="16"></svg></button>"""

        /** Khung video của trang tự viết rộng 320, cao 180. */
        const val LAYER = "position:absolute;top:0;left:0;width:320px;height:180px;padding:0;border:0;background:transparent;cursor:pointer"

        /** Ba ô 30 phút, rê chuột vào thì hiện nhãn như thư viện tooltip của web. */
        val SLOTS = listOf("06:30–07:00 · Recorded", "07:00–07:30", "16:30–17:00 · No recording").map { label ->
            """<span data-slot="tooltip-trigger" style="display:inline-block" onmouseenter="document.querySelectorAll('[data-slot=tooltip-content]').forEach(e => e.remove());
                document.body.insertAdjacentHTML('beforeend', '<div data-slot=tooltip-content>Slot ${label.substringBefore(' ')}</div>')">
                <button aria-label="$label" onclick="window.clicked = this.getAttribute('aria-label')" style="width:30px;height:30px;background:#008000"></button></span>"""
        }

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
