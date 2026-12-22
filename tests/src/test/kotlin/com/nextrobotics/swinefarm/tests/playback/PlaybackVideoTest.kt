package com.nextrobotics.swinefarm.tests.playback

import com.nextrobotics.swinefarm.core.utils.NetworkRecorder
import com.nextrobotics.swinefarm.pages.camera.CameraPlaybackPage
import com.nextrobotics.swinefarm.pages.camera.CameraPlaybackPage.Control
import com.nextrobotics.swinefarm.tests.support.below
import com.nextrobotics.swinefarm.tests.support.leftOf
import com.nextrobotics.swinefarm.tests.support.near
import com.nextrobotics.swinefarm.tests.support.sameRow
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import kotlin.math.abs

@Tag("TCCPB")
class PlaybackVideoTest : PlaybackTestSupport() {
    @Test
    @Tag("TCCPB_005")
    @Tag("HappyCase")
    @DisplayName("TCCPB_005 Xác minh phát đoạn 06:30, giờ UTC+7 và thanh tiến độ")
    fun TCCPB_005() {
        prepareMorning()
        assertEquals(420, playback.browserUtcOffsetMinutes(), "Bước 1: trình duyệt ở UTC+7")
        assertColor(RECORDED, playback.slot(PRIMARY_SLOT).style.background, "Bước 1: nền ô 06:30–07:00")
        playSlot(PRIMARY_SLOT, 2)
        val expectedStart = today.atTime(6, 30)
        val playingHeading = playback.playerHeading()
        assertTrue(playingHeading?.contains("${dateLabel(today)} · $PRIMARY_SLOT") == true, "Bước 3: đầu khung ghi ngày và đoạn phát")
        val timestamp = overlayTime()
        val timestampText = playback.overlayClock()?.text
        val clockFormatCorrect = timestampText != null && FULL_CLOCK.matches(timestampText) && timestamp != null
        assertOverlayPositions()
        assertClockTicks(5, 5, expectedStart)
        assertEquals((0L..30L step 5).map { SHORT_CLOCK.format(LocalTime.of(6, 30).plusMinutes(it)) },
            playback.progressLabels(), "Bước 6: thanh 30 phút và mốc mỗi 5 phút")
        assertTrue(playback.progressClock()?.endsWith(" / 07:00:00") == true, "Bước 6: giờ đã phát và giờ cuối")
        val colors = playback.progressColors()
        assertAll(
            { assertTrue(clockFormatCorrect, "Bước 4: overlay dạng dd/mm/yyyy hh:mm:ss") },
            { assertTrue(timestamp != null && timestamp in expectedStart..expectedStart.plusSeconds(15),
                "Bước 4: ngày hôm nay và giờ bắt đầu 06:30:00–06:30:15") },
            { assertEquals(3, colors.size, "Bước 7: có đúng ba phần thanh tiến độ") },
            { assertColor(BLUE, colors.getOrNull(0), "Bước 7: phần đã phát") },
            { assertColor(BUFFERED, colors.getOrNull(1), "Bước 7: phần đã tải") },
            { assertColor(REMAINING, colors.getOrNull(2), "Bước 7: phần còn lại") },
            { assertColor(PLAYING, playback.slot(PRIMARY_SLOT).style.background, "Bước 8: ô đang phát") },
        )
        val prefix = englishLabel("PLAYING_HEADING", 3)
        assertTrue(playingHeading?.startsWith(prefix) == true, "Bước 3: nhãn trạng thái EN")
    }

    @Test
    @Tag("TCCPB_006")
    @Tag("HappyCase")
    @DisplayName("TCCPB_006 Xác minh pause, resume, tốc độ, chuyển đoạn và toàn màn hình")
    fun TCCPB_006() {
        prepareMorning()
        playSlot(PRIMARY_SLOT, 1)
        val controls = playback.controlRowBoxes()
        val progress = playback.progressBox()
        val speedLabel = playback.speedLabel()
        assertAll(
            { assertTrue(controls.zipWithNext(::leftOf).all { it } &&
                controls.all { sameRow(it, controls.first()) && below(it, progress) },
                "Bước 2: nút tua/phát, đồng hồ, nhãn và nút tốc độ, nút toàn màn hình cùng hàng dưới thanh tiến độ và theo đúng thứ tự") },
            { assertTrue(playback.progressClock()?.endsWith(" / 07:00:00") == true, "Bước 2: giờ của thanh tiến độ") },
            { assertEquals(SPEEDS.keys.toList(), playback.speedStyles().keys.toList(), "Bước 2: bốn mức tốc độ") },
            { assertTrue(playback.downloadVisible(), "Bước 2: System Admin có nút tải clip") },
            { assertColor(BLUE, playback.pauseStyle().background, "Bước 3: nền nút pause") },
            { assertTrue(playback.pauseIsRound(), "Bước 3: nút pause tròn") },
        )

        pauseAndObserve(4, withProgress = true)
        val paused = playback.video()
        assertNotNull(paused, "Bước 5: ghi vị trí video khi dừng")
        playback.clickControl(Control.PLAY)
        assertTrue(playback.waitForProgress(paused, 10_000), "Bước 5: vị trí video tăng sau resume")
        assertTrue(playback.video()?.position?.let { it in paused.position..paused.position + 3.0 } == true,
            "Bước 5: phát tiếp từ vị trí đã dừng")
        for ((rate, expected) in SPEEDS) {
            playback.chooseSpeed(rate)
            assertTrue(playback.waitUntil(2_000) {
                playback.overlaySpeed()?.text == rate && playback.video()?.speed == expected
            }, "Bước 6: overlay và tốc độ thực bằng $rate")
            val styles = playback.speedStyles()
            assertEquals(listOf(rate), styles.filterValues { it.background.matches(BLUE) }.keys.toList(),
                "Bước 6: chỉ tốc độ $rate có nền xanh")
            assertColor(WHITE, styles[rate]?.text, "Bước 6: chữ trắng ở tốc độ $rate")
        }
        val fastest = playback.speedStyles()["2×"]
        assertColor(BLUE, fastest?.background, "Bước 7: màu nền 2×")
        assertColor(WHITE, fastest?.text, "Bước 7: màu chữ 2×")

        startsWithinTenSeconds(8, NEXT_SLOT) { playback.clickControl(Control.NEXT) }
        assertSegment(8, today, NEXT_SLOT, LocalTime.of(7, 0))
        startsWithinTenSeconds(9, PRIMARY_SLOT) { playback.clickControl(Control.PREVIOUS) }
        assertSegment(9, today, PRIMARY_SLOT, LocalTime.of(6, 30))
        startsWithinTenSeconds(9, PREVIOUS_SLOT) { playback.clickControl(Control.PREVIOUS) }
        assertSegment(9, today, PREVIOUS_SLOT, LocalTime.of(6, 0))

        val clip = playback.inspectDownloadedClip()
        assertEquals(1, clip.downloads, "Bước 10: đúng một tệp tải về")
        assertTrue(clip.decoded, "Bước 10: mở và giải mã được video")
        val normal = playback.videoBox()
        assertNotNull(normal, "Bước 11: lưu hình học khung phát")
        playback.clickControl(Control.FULLSCREEN)
        assertTrue(playback.waitUntil { playback.videoIsFullscreen() }, "Bước 11: video phủ toàn màn hình")
        playback.escapeFullscreen()
        assertTrue(playback.waitUntil {
            !playback.videoIsFullscreen() && playback.videoBox()?.let {
                near(it.width, normal.width) && near(it.height, normal.height)
            } == true
        }, "Bước 12: nhấn Esc, video về kích thước khung phát")
        assertNoConsoleErrors(12)
        requireFixture(clip.sameFrame == true, 10,
            "Cần xác minh hình đoạn 06:00–06:30 vì chưa đối chiếu được chính xác khung hình đã tải")
        assertEquals(englishLabel("SPEED", 2), speedLabel, "Bước 2: nhãn tốc độ EN")
    }

    @Test
    @Tag("TCCPB_007")
    @Tag("EdgeCase")
    @DisplayName("TCCPB_007 Xác minh chuỗi tua 4 tới, 2 lùi và thời điểm request media")
    fun TCCPB_007() {
        prepareMorning()
        playSlot(PRIMARY_SLOT, 1)
        val focus = today.atTime(6, 40)
        playback.clickProgress(1.0 / 3.0)
        assertTrue(playback.waitUntil(10_000) {
            overlayTime()?.let { abs(Duration.between(focus, it).seconds) <= 10 } == true
        } && playback.waitForProgress(null, 10_000), "Bước 2: video phát từ quanh 06:40")
        playback.clickControl(Control.PAUSE)
        assertTrue(playback.waitUntil { playback.video()?.paused == true }, "Bước 3: video dừng")
        val p0 = overlayTime()
        assertNotNull(p0, "Bước 3: ghi được P0")
        log.info("{} P0 {} UTC+7", testId, p0.format(CLOCK))
        val network = observeCurrentTab().network
        assertTrue(network.startedRequests().isEmpty(), "Bước 4: bắt đầu ghi request media trước thao tác")
        val forwardTarget = p0.plusSeconds(90)
        val forward = seekBurst(network, Control.FORWARD, p0, listOf(10, 20, 30, 30), 5..8)
        assertEquals(forwardTarget, overlayTime(), "Bước 8: dừng ở P0 + 90 giây")
        val backward = seekBurst(network, Control.BACK, forwardTarget, listOf(-10, -20), 9..10)
        assertEquals(p0.plusSeconds(60), overlayTime(), "Bước 10: vị trí cuối P0 + 60 giây")
        val overlayLabel = englishLabel("SEEKING", 5)
        assertTrue((forward + backward).all { it.ui.message?.contains(overlayLabel) == true },
            "Bước 5–9: nhãn EN của dòng báo tua")
    }

    @Test
    @Tag("TCCPB_008")
    @Tag("EdgeCase")
    @DisplayName("TCCPB_008 Xác minh đoạn ghi thiếu và hai ô không được phát")
    fun TCCPB_008() {
        requireTime(LocalTime.of(11, 30), end = LocalTime.of(23, 30))
        val camera = partialCamera(1)
        login()
        openPlayback()
        chooseCamera(camera, 1)
        assertDate(1, today)
        awaitSlots(1)
        assertAll(
            { assertColor(RECORDED, playback.slot(PARTIAL).style.background, "Bước 1: màu ô có bản ghi thiếu") },
            { assertColor(EMPTY, playback.slot(BLANK).style.background, "Bước 1: màu ô rỗng") },
            { assertTrue(playback.slot(UPCOMING).style.dashed, "Bước 1: ô chưa tới có viền đứt") },
        )

        val partialTooltip = playback.hoverSlot(PARTIAL)
        assertTrue(partialTooltip?.contains(PARTIAL) == true && partialTooltip.contains(RECORDED_PART),
            "Bước 2: tooltip ghi cả khung 11:00–11:30 và phần có bản ghi 11:10–11:30")
        playSlot(PARTIAL, 3)
        assertColor(PLAYING, playback.slot(PARTIAL).style.background, "Bước 3: ô đổi sang màu Đang phát")
        val first = overlayTime()
        val start = today.atTime(11, 10)
        assertNotNull(first, "Bước 4: đọc giờ góc video")
        assertTrue(first in start..start.plusSeconds(15), "Bước 4: không phát giờ 11:00–11:09:59")
        assertClockTicks(4, 10, start)

        pauseAndObserve(5, withProgress = true)
        val emptyTooltip = playback.hoverSlot(BLANK)
        assertInactiveClick(BLANK, 6)
        assertColor(EMPTY, playback.slot(BLANK).style.background, "Bước 6: ô rỗng giữ nền xám")
        val futureTooltip = playback.hoverSlot(UPCOMING)
        assertInactiveClick(UPCOMING, 8)
        assertTrue(playback.slot(UPCOMING).style.dashed, "Bước 8: ô chưa tới giữ viền đứt")
        assertNoConsoleErrors(8)

        val recordingLabel = englishLabel("TOOLTIP_RECORDED", 2)
        assertTrue(partialTooltip?.contains(recordingLabel) == true, "Bước 2: tooltip có nhãn EN của phần có bản ghi")
        assertTrue(emptyTooltip?.contains(BLANK) == true && TOOLTIP_RANGE.findAll(emptyTooltip).count() == 1 &&
            !emptyTooltip.contains(recordingLabel),
            "Bước 5: tooltip ô rỗng chỉ có khung giờ")
        assertTrue(futureTooltip?.contains(UPCOMING) == true && TOOLTIP_RANGE.findAll(futureTooltip).count() == 1 &&
            !futureTooltip.contains(recordingLabel),
            "Bước 7: tooltip ô chưa tới chỉ có khung giờ")
    }

    private fun prepareMorning() {
        requireTime(AFTER_MORNING_RECORDINGS)
        val camera = continuousCamera()
        login()
        openPlayback()
        chooseCamera(camera, 1)
        assertDate(1, today)
        awaitSlots(1)
    }

    private fun assertOverlayPositions() {
        val clock = playback.overlayClock()?.box
        val speed = playback.overlaySpeed()
        val speedBox = speed?.box
        val screen = playback.videoBox()
        assertNotNull(clock, "Bước 4: có overlay đồng hồ")
        assertNotNull(speedBox, "Bước 4: có overlay tốc độ")
        assertNotNull(screen, "Bước 4: có khung video")
        assertTrue(clock.x >= screen.x && clock.x + clock.width < screen.x + screen.width / 2 &&
            clock.y >= screen.y && clock.y < screen.y + screen.height / 3, "Bước 4: đồng hồ ở góc trên trái")
        assertTrue(speedBox.x > screen.x + screen.width / 2 && speedBox.x + speedBox.width <= screen.x + screen.width &&
            speedBox.y >= screen.y && speedBox.y < screen.y + screen.height / 3, "Bước 4: tốc độ ở góc trên phải")
        assertTrue(speed.text in SPEEDS.keys, "Bước 4: tốc độ ở dạng số×")
    }

    private fun assertInactiveClick(range: String, step: Int) {
        val mark = startedRequests().size
        playback.clickSlot(range, attemptDisabled = true)
        assertPausedStable(step, withProgress = true, observeMs = 2_000)
        assertTrue(playback.playerHeading()?.contains(PARTIAL) == true, "Bước $step: đầu khung còn ghi đoạn 11:00–11:30")
        assertTrue(startedRequests().drop(mark).none { it.type == MEDIA }, "Bước $step: không tải media cho ô không phát được")
    }

    private data class SeekClick(val step: Int, val delta: Int, val total: Int, val clickedAtMs: Double,
        val ui: CameraPlaybackPage.Seek)

    private fun seekBurst(
        network: NetworkRecorder,
        control: Control,
        from: LocalDateTime,
        deltas: List<Int>,
        steps: IntRange,
    ): List<SeekClick> {
        val mark = network.startedRequests().size
        fun mediaRequests() = network.startedRequests().drop(mark).filter { it.type == MEDIA }
        var total = 0
        val clicks = deltas.mapIndexed { index, delta ->
            total += delta
            val step = if (deltas.size == 4) listOf(5, 6, 6, 7)[index] else steps.first
            val clickedAt = playback.clickSeekControl(control)
            assertNotNull(clickedAt, "Bước $step: ghi mốc DOM click")
            SeekClick(step, delta, total, clickedAt, playback.seekState(control))
        }
        val last = clicks.last().clickedAtMs
        val finalTime = from.plusSeconds(total.toLong())
        val seen = playback.waitUntil(10_000) {
            val media = mediaRequests()
            media.isNotEmpty() && media.all { it.mediaStartedAtEpochMs != null } &&
                overlayTime() == finalTime && playback.video()?.let { it.ready && it.paused } == true
        }
        val media = mediaRequests()
        val firstClick = clicks.first().clickedAtMs
        val order = (clicks.map { it.clickedAtMs to "click ${it.delta}s" } +
            media.mapNotNull { request -> request.mediaStartedAtEpochMs?.let { it to "media ${request.method}" } })
            .sortedBy { it.first }
        log.info("{} bước {} thứ tự sau mốc bấm đầu (ms): {}", testId, steps,
            order.map { (instant, event) -> "${(instant - firstClick).toLong()} ms $event" })
        val untimed = media.count { it.mediaStartedAtEpochMs == null }
        log.info("{} bước {} bắt {} request Media, {} chưa có thời điểm gửi từ trình duyệt", testId, steps, media.size, untimed)
        assertAll(
            { assertTrue(clicks.zipWithNext().all { (a, b) -> b.clickedAtMs - a.clickedAtMs in 0.0..<1_000.0 },
                "Bước ${steps.first}: từng lần bấm cách nhau dưới 1 giây") },
            { assertTrue(seen && media.isNotEmpty(), "Bước ${steps.last}: Media có request mới, video đứng ở giờ đích") },
            { assertEquals(0, untimed, "Bước ${steps.last}: ghi thời điểm gửi của mọi Media đã bắt, kể cả lượt còn chờ hoặc bị hủy") },
            { assertTrue(media.mapNotNull { it.mediaStartedAtEpochMs }.all { it >= last + 3_000.0 },
                "Bước ${steps.last}: request Media chỉ bắt đầu sau ít nhất 3 giây ngừng bấm") },
            { for (click in clicks) assertSeekLabels(click, from) },
        )
        return clicks
    }

    private fun assertSeekLabels(click: SeekClick, from: LocalDateTime) {
        val target = from.plusSeconds(click.total.toLong()).format(CLOCK)
        val step = click.step
        assertAll(
            { assertTrue(hasSignedSeconds(click.ui.button, click.delta), "Bước $step: nhãn mức tăng của riêng lần bấm") },
            { assertTrue(hasSignedSeconds(click.ui.target, click.total) && click.ui.target?.contains(target) == true,
                "Bước $step: nhãn tổng số giây và giờ đích $target") },
            { assertTrue(click.ui.message?.contains(target) == true, "Bước $step: video báo đang tua tới $target") },
            { assertTrue(click.ui.orange && click.ui.round, "Bước $step: vòng tròn và nhãn tua màu cam") },
            { assertTrue(near(click.ui.markerFraction,
                (from.toLocalTime().toSecondOfDay() + click.total - LocalTime.of(6, 30).toSecondOfDay()) / 1_800.0,
                3.0 / 1_800), "Bước $step: vòng tròn nằm tại mốc giờ đích") },
        )
    }

    private fun hasSignedSeconds(label: String?, seconds: Int): Boolean {
        val value = label?.let { SECONDS.find(it.replace('−', '-')) } ?: return false
        val sign = value.groupValues[1]
        return value.groupValues[2].toIntOrNull() == abs(seconds) &&
            if (seconds < 0) sign == "-" else sign != "-"
    }

    companion object {
        private val SHORT_CLOCK = java.time.format.DateTimeFormatter.ofPattern("HH:mm")
        private val FULL_CLOCK = Regex("""\d{2}/\d{2}/\d{4}\s+\d{2}:\d{2}:\d{2}""")
        private val TOOLTIP_RANGE = Regex("""\d{2}:\d{2}–\d{2}:\d{2}""")
        private val SPEEDS = linkedMapOf("0.5×" to 0.5, "1×" to 1.0, "1.5×" to 1.5, "2×" to 2.0)
        private const val NEXT_SLOT = "07:00–07:30"
        private const val PREVIOUS_SLOT = "06:00–06:30"
        private const val BUFFERED = "#8EC5FF"
        private const val REMAINING = "#BEDBFF"
        private const val MEDIA = "media"
        private const val PARTIAL = "11:00–11:30"
        private const val RECORDED_PART = "11:10–11:30"
        private const val BLANK = "10:00–10:30"
        private const val UPCOMING = "23:30–24:00"
        private val SECONDS = Regex("""([+-]?)\s*(\d{1,3})\s*(?:s|sec|seconds?|giây)\b""", RegexOption.IGNORE_CASE)
    }
}
