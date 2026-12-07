package com.nextrobotics.swinefarm.tests.playback

import com.nextrobotics.swinefarm.api.client.CameraApiClient
import com.nextrobotics.swinefarm.api.spec.CameraListSpec
import com.nextrobotics.swinefarm.api.spec.CameraRecordingSpec
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.pages.camera.CameraPlaybackPage
import com.nextrobotics.swinefarm.pages.camera.CameraPlaybackPage.Control
import com.nextrobotics.swinefarm.pages.common.LayoutPage
import com.nextrobotics.swinefarm.tests.support.AppTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assumptions
import org.junit.jupiter.api.assertNotNull
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

abstract class PlaybackTestSupport : AppTest() {
    protected val playback = CameraPlaybackPage()
    protected val layout = LayoutPage()
    protected val runTime: ZonedDateTime by lazy { ZonedDateTime.now(VIETNAM) }
    protected val today: LocalDate get() = runTime.toLocalDate()
    override val captureSessionArtifacts = false

    protected data class CameraFixture(val id: String, val name: String, val zone: String) {
        val label: String get() = "$id · $name"
    }

    protected data class SparseFixture(val camera: CameraFixture, val emptyDay: LocalDate, val recordedDay: LocalDate)

    protected fun login(mobile: Boolean = false) {
        val role = Role.SYSTEM_ADMIN
        fixtureConfig("SF_URL", 1)
        requireFixture(EnvConfig.hasCredentials(role), 1, "cần thông tin System Admin")
        if (!mobile) requireFixture(EnvConfig.viewport == (1440 to 900), 1, "đặt SF_VIEWPORT=1440x900")
        loginAs(waitForSidebar = !mobile)
        if (mobile) assertTrue(layout.waitForMobileMenu(), "Bước 1: header có nút mở sidebar")
        clearNetwork()
    }

    protected fun openPlayback() {
        playback.open()
        assertTrue(playback.waitForPath(CameraPlaybackPage.PATH) && playback.waitForHeading(), "Bước 1: mở Camera Playback")
    }

    protected fun fixtureConfig(key: String, step: Int): String =
        EnvConfig.optional(key) ?: Assumptions.abort("Blocked · Bước $step: dev cung cấp $key")

    protected fun englishLabel(key: String, step: Int): String = fixtureConfig("SF_CPB_EN_$key", step)

    protected fun requireFixture(condition: Boolean, step: Int, reason: String) {
        Assumptions.assumeTrue(condition, "Blocked · Bước $step: $reason")
    }

    protected fun requireTime(start: LocalTime, step: Int = 1, end: LocalTime = LocalTime.MAX) {
        requireFixture(runTime.toLocalTime() > start && runTime.toLocalTime() < end, step,
            "giờ Việt Nam ${runTime.toLocalTime().withNano(0)} ngoài cửa sổ $start–$end")
    }

    protected fun continuousCamera(step: Int = 1): CameraFixture {
        val id = fixtureConfig("SF_CPB_CONTINUOUS_CAMERA_ID", step)
        return CameraApiClient(tokenOf()).use { api ->
            val camera = cameraFixture(api, id, step, online = true)
            val finished = runTime.withMinute(runTime.minute / 30 * 30).withSecond(0).withNano(0).toInstant()
            for (date in listOf(today.minusDays(2), today.minusDays(1), today)) {
                val start = dayStart(date)
                val end = minOf(dayStart(date.plusDays(1)), finished)
                val coverage = recordings(api, camera, date, step)
                requireFixture(end > start && coverage.covers(start, end), step,
                    "backend chưa xác nhận ghi liên tục đến hết các ô đã qua trong ba ngày, thiếu dữ liệu ngày ${dateLabel(date)}")
            }
            camera
        }
    }

    protected fun sparseCamera(step: Int): SparseFixture {
        val id = fixtureConfig("SF_CPB_SPARSE_CAMERA_ID", step)
        val empty = fixtureDate("SF_CPB_EMPTY_DAY", step)
        val recorded = fixtureDate("SF_CPB_RECORDED_DAY", step)
        requireFixture(empty in today.minusDays(2)..today.minusDays(1) &&
            recorded in today.minusDays(2)..today && empty != recorded, step, "cần hai ngày khác nhau còn trong ba ngày theo giờ Việt Nam")
        return CameraApiClient(tokenOf()).use { api ->
            val camera = cameraFixture(api, id, step)
            requireFixture(recordings(api, camera, empty, step).isEmpty(), step, "backend có bản ghi ngày dự kiến rỗng")
            requireFixture(!recordings(api, camera, recorded, step).isEmpty(), step, "backend thiếu bản ghi ngày đối chứng")
            SparseFixture(camera, empty, recorded)
        }
    }

    protected fun partialCamera(step: Int): CameraFixture {
        val id = fixtureConfig("SF_CPB_PARTIAL_CAMERA_ID", step)
        return CameraApiClient(tokenOf()).use { api ->
            val camera = cameraFixture(api, id, step)
            val coverage = recordings(api, camera, today, step)
            val absentStart = at(today, 10, 0)
            val partialStart = at(today, 11, 0)
            val activeStart = at(today, 11, 10)
            val activeEnd = at(today, 11, 30)
            val finished = runTime.withMinute(runTime.minute / 30 * 30).withSecond(0).withNano(0).toInstant()
            val required = listOf(
                dayStart(today) to absentStart,
                at(today, 10, 30) to partialStart,
                activeStart to activeEnd,
            ) + if (finished > activeEnd) listOf(activeEnd to finished) else emptyList()
            requireFixture(!coverage.intersects(absentStart, at(today, 10, 30)) &&
                !coverage.intersects(partialStart, activeStart) &&
                required.all { (start, end) -> coverage.covers(start, end) }, step,
                "backend chưa xác nhận ô 10:00–10:30 rỗng, ô 11:00–11:30 chỉ có 11:10–11:30 và các ô đã qua còn lại có bản ghi")
            camera
        }
    }

    protected fun chooseCamera(camera: CameraFixture, step: Int, assertLabel: Boolean = false) {
        assertTrue(playback.waitUntil { playback.zones().any { it.label == camera.zone } }, "Bước $step: dropdown có khu vực fixture")
        playback.chooseZone(camera.zone)
        assertTrue(playback.waitUntil { playback.cameras().any { it.value == camera.id } }, "Bước $step: dropdown có mã camera fixture")
        playback.chooseCamera(camera.id)
        assertEquals(camera.id, playback.selectedCamera()?.value, "Bước $step: camera đã chọn")
        if (assertLabel) assertEquals(camera.label, playback.selectedCamera()?.label, "Bước $step: nhãn camera mã · tên")
    }

    protected fun navigateCalendarTo(day: LocalDate) {
        val caption = playback.monthHeading()
        val english = day.format(MONTH_EN)
        val vietnamese = "tháng ${day.monthValue} ${day.year}"
        if (!caption.equals(english, ignoreCase = true) && !caption.equals(vietnamese, ignoreCase = true)) {
            playback.changeMonth(next = day.month == today.month)
        }
    }

    protected fun assertDate(step: Int, day: LocalDate) {
        assertTrue(playback.waitUntil {
            playback.dateHeading()?.endsWith(dateLabel(day)) == true &&
                playback.timelineHeading()?.endsWith(dateLabel(day)) == true
        }, "Bước $step: ngày ở khối Ngày và Dòng thời gian là ${dateLabel(day)}")
    }

    protected fun selectDate(step: Int, day: LocalDate) {
        playback.selectDay(day)
        assertDate(step, day)
    }

    protected fun assertSelected(day: LocalDate, step: Int) {
        val button = playback.day(day)
        assertTrue(button.selected && !button.disabled, "Bước $step: ô đã chọn và tương tác được")
        assertColor(BLUE, button.style.background, "Bước $step: nền ngày được chọn")
        assertColor(WHITE, button.style.text, "Bước $step: chữ ngày được chọn")
    }

    protected fun awaitSlots(step: Int) =
        assertTrue(playback.waitUntil { playback.slotCount() == 48 }, "Bước $step: hiện 48 ô nửa giờ")

    protected fun recordedCount(): Int? =
        playback.timelineFootnotes().firstNotNullOfOrNull { RECORDING_COUNT.matchEntire(it)?.groupValues?.get(1)?.toIntOrNull() }

    protected fun assertSelectedInstructions(step: Int) {
        assertEquals(englishLabel("PICK_HEADING", step), playback.playerHeading(), "Bước $step: hướng dẫn đầu khung")
        assertEquals(englishLabel("PICK_MESSAGE", step), playback.playerMessage(), "Bước $step: hướng dẫn chọn đoạn")
        assertTrue(playback.playIconVisible(), "Bước $step: icon phát")
        assertFalse(playback.controlsVisible() || playback.progressVisible(), "Bước $step: chưa có điều khiển và thanh tiến độ")
    }

    protected fun playSlot(range: String, step: Int, touch: Boolean = false) {
        assertTrue(playback.slot(range).enabled, "Bước $step: ô $range bấm được")
        startsWithinTenSeconds(step) { playback.clickSlot(range, touch) }
    }

    protected fun startsWithinTenSeconds(step: Int, range: String? = null, click: () -> Unit) {
        val startNanos = System.nanoTime()
        click()
        fun remainingMs() = 10_000L - Duration.ofNanos(System.nanoTime() - startNanos).toMillis()
        val segmentReady = range == null || (remainingMs() > 0 && playback.waitUntil(remainingMs()) {
            val firstClock = LocalTime.parse(range.substringBefore('–'))
            playback.playerHeading()?.contains(range) == true &&
                overlayTime()?.toLocalTime()?.let { it in firstClock..<firstClock.plusMinutes(30) } == true
        })
        val running = segmentReady && remainingMs() > 0 && playback.waitForProgress(null, remainingMs())
        val elapsed = Duration.ofNanos(System.nanoTime() - startNanos)
        assertTrue(running && elapsed <= Duration.ofSeconds(10), "Bước $step: video hiện khung hình và chạy trong tối đa 10 giây")
        log.info("{} bước {} video chạy sau {} ms", testId, step, elapsed.toMillis())
    }

    protected fun overlayTime(): LocalDateTime? = playback.overlayClock()?.text?.let { clock ->
        runCatching {
            if (clock.contains('/')) LocalDateTime.parse(clock, CLOCK_DATE)
            else today.atTime(LocalTime.parse(clock, CLOCK))
        }.getOrNull()
    }

    protected fun assertSegment(step: Int, day: LocalDate, range: String, firstSecond: LocalTime) {
        assertTrue(playback.playerHeading()?.contains(range) == true, "Bước $step: đầu khung ghi $range")
        val displayed = overlayTime()
        assertNotNull(displayed, "Bước $step: overlay ngày giờ")
        assertEquals(day, displayed.toLocalDate(), "Bước $step: ngày overlay theo UTC+7")
        assertTrue(displayed.toLocalTime() in firstSecond..firstSecond.plusSeconds(15), "Bước $step: phát từ đầu phần ghi")
        assertColor(PLAYING, playback.slot(range).style.background, "Bước $step: ô đang phát")
    }

    protected fun assertClockTicks(step: Int, seconds: Long, earliest: LocalDateTime) {
        val start = System.nanoTime()
        val first = overlayTime()
        assertNotNull(first, "Bước $step: giờ góc video")
        assertTrue(first >= earliest, "Bước $step: giờ đầu trong phần có bản ghi")
        var latest = first
        var consistent = true
        val completed = playback.waitUntil(seconds * 1_000 + 2_000) {
            val current = overlayTime()
            if (current == null || current < latest || current < earliest) {
                consistent = false
                return@waitUntil true
            }
            latest = current
            System.nanoTime() - start >= Duration.ofSeconds(seconds).toNanos()
        }
        val elapsed = Duration.ofNanos(System.nanoTime() - start).toMillis() / 1_000.0
        val clockSeconds = Duration.between(first, latest).seconds
        assertTrue(completed && consistent && abs(clockSeconds - elapsed) <= 1.2,
            "Bước $step: đồng hồ UTC+7 tiến một giây mỗi giây trong $seconds giây")
    }

    protected fun pauseAndObserve(step: Int, withProgress: Boolean = false, mobile: Boolean = false) {
        playback.clickControl(Control.PAUSE, touch = mobile)
        assertTrue(playback.waitUntil { playback.video()?.paused == true }, "Bước $step: video pause")
        assertPausedStable(step, withProgress)
    }

    protected fun assertPausedStable(step: Int, withProgress: Boolean = false, observeMs: Long = 5_000) {
        val paused = playback.video()
        assertNotNull(paused, "Bước $step: có video")
        val overlay = overlayTime()
        assertNotNull(overlay, "Bước $step: có đồng hồ video")
        val progress = playback.progressClock()
        if (withProgress) assertNotNull(progress, "Bước $step: có giờ dưới thanh tiến độ")
        val changed = playback.waitUntil(observeMs) {
            val current = playback.video()
            current == null || !current.paused || abs(current.position - paused.position) > 0.05 ||
                overlayTime() != overlay || (withProgress && playback.progressClock() != progress)
        }
        assertFalse(changed, "Bước $step: video dừng, vị trí và giờ đứng yên")
    }

    protected fun assertNoConsoleErrors(step: Int) {
        assertEquals(0, consoleErrors().size + pageErrors().size, "Bước $step: Console không lỗi")
    }

    protected fun dateLabel(date: LocalDate): String = date.format(DATE)

    private fun fixtureDate(key: String, step: Int): LocalDate {
        val value = fixtureConfig(key, step)
        return runCatching { LocalDate.parse(value) }.getOrNull()
            ?: Assumptions.abort("Blocked · Bước $step: $key cần ngày dạng yyyy-MM-dd")
    }

    private fun cameraFixture(api: CameraApiClient, id: String, step: Int, online: Boolean = false): CameraFixture {
        val response = api.list()
        requireFixture(response.status == 200, step, "GET /api/cameras không trả 200 cho bước xác minh fixture")
        val camera = CameraListSpec.cameras(response).singleOrNull { it.identity == id }
            ?: Assumptions.abort<Nothing>("Blocked · Bước $step: backend thiếu camera fixture")
        val name = camera.name ?: Assumptions.abort("Blocked · Bước $step: backend thiếu tên fixture")
        val zone = camera.zone ?: Assumptions.abort("Blocked · Bước $step: backend thiếu khu vực fixture")
        if (online) requireFixture(camera.status.equals("Online", ignoreCase = true), step, "fixture chưa Online theo GET /api/cameras")
        return CameraFixture(id, name, zone)
    }

    private fun recordings(api: CameraApiClient, camera: CameraFixture, date: LocalDate, step: Int): CameraRecordingSpec.Coverage {
        val response = api.recordings(camera.id, date)
        requireFixture(response.status == 200, step, "backend chưa xác minh được bản ghi ngày ${dateLabel(date)} (HTTP ${response.status})")
        return CameraRecordingSpec.coverage(response)
            ?: Assumptions.abort("Blocked · Bước $step: cần schema metadata bản ghi xác minh khoảng giờ backend")
    }

    private fun dayStart(day: LocalDate): Instant = day.atStartOfDay(VIETNAM).toInstant()
    private fun at(day: LocalDate, hour: Int, minute: Int) = day.atTime(hour, minute).atZone(VIETNAM).toInstant()

    companion object {
        val VIETNAM: ZoneId = ZoneId.of("Asia/Ho_Chi_Minh")
        val DATE: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/uuuu")
        val CLOCK_DATE: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm:ss")
        val CLOCK: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss")
        val MONTH_EN: DateTimeFormatter = DateTimeFormatter.ofPattern("MMMM uuuu", Locale.ENGLISH)
        private val RECORDING_COUNT = Regex("""(\d+)\s*(?:/\s*48\s*)?(?:recorded slots?|slots? recorded|đoạn có bản ghi)""", RegexOption.IGNORE_CASE)
        val AFTER_MORNING_RECORDINGS: LocalTime = LocalTime.of(7, 30)
        const val BLUE = "#155DFC"
        const val WHITE = "#FFFFFF"
        const val RECORDED = "#2B7FFF"
        const val EMPTY = "#E5E7EB"
        const val PLAYING = "#193CB8"
        const val DIM = "#D1D5DC"
        const val NOW_RED = "#FB2C36"
        const val PRIMARY_SLOT = "06:30–07:00"
        const val NO_RECORDINGS_EN = "No recordings for this camera on this day."
        const val NO_RECORDINGS_VI = "Camera này không có bản ghi trong ngày đã chọn."
    }
}
