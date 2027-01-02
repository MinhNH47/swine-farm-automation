package com.nextrobotics.swinefarm.tests.playback

import com.nextrobotics.swinefarm.api.client.CameraApiClient
import com.nextrobotics.swinefarm.api.spec.CameraListSpec
import com.nextrobotics.swinefarm.api.spec.CameraRecordingSpec
import com.nextrobotics.swinefarm.api.spec.PlaybackWorkspaceSpec
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.core.utils.TimeText.VN_ZONE
import com.nextrobotics.swinefarm.pages.camera.CameraPlaybackPage
import com.nextrobotics.swinefarm.pages.camera.CameraPlaybackPage.Control
import com.nextrobotics.swinefarm.pages.camera.CameraPlaybackPage.Companion.WORKSPACE_PATH
import com.nextrobotics.swinefarm.tests.support.CameraActionSupport
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assumptions
import org.junit.jupiter.api.assertNotNull
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

abstract class PlaybackTestSupport : CameraActionSupport() {
    protected val playback = CameraPlaybackPage()
    protected val runTime: ZonedDateTime by lazy { ZonedDateTime.now(VN_ZONE) }
    override val captureSessionArtifacts = false

    private data class WorkspaceSelection(val cameraId: String?, val date: LocalDate)
    private var originalWorkspace: WorkspaceSelection? = null

    protected data class CameraFixture(val id: String, val name: String, val zone: String) {
        val label: String get() = "$id · $name"
    }

    protected data class SparseFixture(val camera: CameraFixture, val emptyDay: LocalDate, val recordedDay: LocalDate)

    protected fun login() {
        val role = Role.SYSTEM_ADMIN
        fixtureConfig("SF_URL", 1)
        requireFixture(EnvConfig.hasCredentials(role), 1, "cần thông tin System Admin")
        requireFixture(EnvConfig.viewport == (1440 to 900), 1, "đặt SF_VIEWPORT=1440x900")
        loginAs()
        clearNetwork()
        playback.observeWorkspace()
    }

    protected fun openPlayback() {
        playback.open()
        assertTrue(playback.waitForPath(CameraPlaybackPage.PATH) && playback.waitForHeading(), "Bước 1: mở Camera Playback")
    }

    protected fun prepareUnselectedCamera() {
        rememberWorkspace(1)
        if (playback.selectedCamera() != null) playback.chooseCamera("")
        assertNull(playback.selectedCamera(), "Bước 1: trạng thái ban đầu chưa chọn camera")
    }

    @AfterEach
    fun restoreWorkspaceSelection() {
        val original = originalWorkspace ?: return
        restoreWorkspace(original)
        val reloaded = readPersistedWorkspace()
        if (reloaded != original && reloaded != null) {
            restoreWorkspace(original)
            assertTrue(readPersistedWorkspace() == original, "Phục hồi workspace: camera và ngày được giữ sau khi tải lại")
        } else {
            assertEquals(original, reloaded, "Phục hồi workspace: đọc lại được lựa chọn đã lưu")
        }
        log.info("{} xác minh lại camera và ngày workspace qua GET sau khi phục hồi", testId)
    }

    private fun rememberWorkspace(step: Int) {
        if (originalWorkspace != null) return
        originalWorkspace = awaitWorkspaceSelection()
            ?: Assumptions.abort("Blocked · Bước $step: chưa xác minh được camera và ngày workspace từ server trước khi thay đổi")
    }

    private fun restoreWorkspace(original: WorkspaceSelection) {
        val changedDate = playback.selectedDate() != original.date
        val changedCamera = playback.selectedCamera()?.value != original.cameraId
        if (!changedDate && !changedCamera) return
        val mark = apiCalls().size
        if (changedDate) {
            navigateCalendarTo(original.date)
            playback.selectDay(original.date)
        }
        if (changedCamera) {
            val id = original.cameraId
            if (id != null && playback.cameras().none { it.value == id }) {
                playback.showAllZones()
                assertTrue(playback.waitUntil { playback.cameras().any { it.value == id } }, "Phục hồi workspace: camera ban đầu có thể chọn")
            }
            playback.chooseCamera(id.orEmpty())
        }
        assertTrue(playback.waitUntil { workspaceMatchesUi(original) }, "Phục hồi workspace: ngày và camera trở về giá trị ban đầu")
        assertTrue(playback.waitUntil {
            apiCalls().drop(mark).any { it.path == WORKSPACE_PATH && it.method in WORKSPACE_WRITES && it.status in 200..299 }
        }, "Phục hồi workspace: server xác nhận cập nhật")
        log.info("{} workspace phục hồi qua response HTTP 2xx", testId)
    }

    private fun readPersistedWorkspace(): WorkspaceSelection? {
        playback.reloadWorkspace()
        return awaitWorkspaceSelection()
    }

    private fun awaitWorkspaceSelection(): WorkspaceSelection? {
        if (!playback.waitUntil { playback.workspaceResponseReceived() }) return null
        val response = playback.workspaceResult() ?: return null
        val saved = PlaybackWorkspaceSpec.selection(response) ?: return null
        val selection = WorkspaceSelection(saved.cameraId, saved.date ?: today)
        return selection.takeIf { playback.waitUntil { playback.cameraChoicesLoaded() && workspaceMatchesUi(it) } }
    }

    private fun workspaceMatchesUi(selection: WorkspaceSelection): Boolean =
        playback.selectedDate() == selection.date && playback.selectedCamera()?.value == selection.cameraId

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
        val id = fixtureConfig(CONTINUOUS_CAMERA, step)
        return CameraApiClient(tokenOf()).use { api ->
            val camera = cameraFixture(api, id, step, online = true)
            for (date in listOf(today.minusDays(2), today.minusDays(1), today)) {
                val start = dayStart(date)
                val end = minOf(dayStart(date.plusDays(1)), finishedSlots)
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
            val required = listOf(
                dayStart(today) to absentStart,
                at(today, 10, 30) to partialStart,
                activeStart to activeEnd,
            ) + if (finishedSlots > activeEnd) listOf(activeEnd to finishedSlots) else emptyList()
            requireFixture(!coverage.intersects(absentStart, at(today, 10, 30)) &&
                !coverage.intersects(partialStart, activeStart) &&
                required.all { (start, end) -> coverage.covers(start, end) }, step,
                "backend chưa xác nhận ô 10:00–10:30 rỗng, ô 11:00–11:30 chỉ có 11:10–11:30 và các ô đã qua còn lại có bản ghi")
            camera
        }
    }

    /** Giờ kết thúc của ô 30 phút gần nhất đã ghi xong, tính tại lúc bắt đầu chạy. */
    protected val finishedSlots: Instant
        get() = runTime.withMinute(runTime.minute / 30 * 30).withSecond(0).withNano(0).toInstant()

    /** Camera có mã ở khóa [key], đang Online theo API. */
    protected fun configuredCamera(key: String, step: Int): CameraFixture =
        CameraApiClient(tokenOf()).use { cameraFixture(it, fixtureConfig(key, step), step, online = true) }

    protected fun recordedThrough(
        camera: CameraFixture, date: LocalDate, step: Int, token: String = tokenOf(), origin: String? = null,
    ): CameraRecordingSpec.Coverage = CameraApiClient(token, origin).use { recordings(it, camera, date, step) }

    protected fun chooseCamera(camera: CameraFixture, step: Int, assertLabel: Boolean = false) {
        rememberWorkspace(step)
        assertTrue(playback.waitUntil { playback.zones().any { it.label == camera.zone } }, "Bước $step: dropdown có khu vực fixture")
        playback.chooseZone(camera.zone)
        assertTrue(playback.waitUntil { playback.cameras().any { it.value == camera.id } }, "Bước $step: dropdown có mã camera fixture")
        playback.chooseCamera(camera.id)
        assertEquals(camera.id, playback.selectedCamera()?.value, "Bước $step: camera đã chọn")
        if (assertLabel) assertEquals(camera.label, playback.selectedCamera()?.label, "Bước $step: nhãn camera mã · tên")
    }

    protected fun navigateCalendarTo(day: LocalDate) {
        fun offset(): Int? {
            val caption = playback.monthHeading()
            return (0..2).firstOrNull { delta ->
                val month = today.minusMonths(delta.toLong())
                caption.equals(month.format(MONTH_EN), true) ||
                    caption.equals("tháng ${month.monthValue} ${month.year}", true)
            }
        }
        val target = (today.year - day.year) * 12 + today.monthValue - day.monthValue
        val start = offset()
        assertNotNull(start, "Lịch phải hiển thị tháng thuộc khoảng kiểm tra")
        repeat(kotlin.math.abs(target - start)) { i ->
            val next = target < start
            playback.changeMonth(next = next)
            val expected = start + (i + 1) * (if (next) -1 else 1)
            assertTrue(playback.waitUntil { offset() == expected }, "Chuyển đúng tháng khi chọn ngày")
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

    /** Mở trang rồi chọn [camera] và [day]. */
    protected fun showRecordings(camera: CameraFixture, day: LocalDate, step: Int) {
        playback.open()
        selectRecordings(camera, day, step)
    }

    /** Chọn [camera] và [day] trên trang đang mở, chờ bản ghi của ngày đó tải xong. */
    protected fun selectRecordings(camera: CameraFixture, day: LocalDate, step: Int) {
        assertTrue(playback.waitForHeading(), "Bước $step: mở Camera Playback")
        settle(playback, RECORDINGS_API, { playback.slots() }) { chooseCamera(camera, step) }
        showDay(day, step)
    }

    /** Chuyển sang [day]. Chờ request bản ghi của ngày mới xong, vì ô của ngày cũ còn hiện trong lúc tải. */
    protected fun showDay(day: LocalDate, step: Int) {
        if (playback.selectedDate() != day) {
            navigateCalendarTo(day)
            settle(playback, RECORDINGS_API, { playback.slots() }) { playback.selectDay(day) }
        }
        assertDate(step, day)
        awaitSlots(step)
    }

    /** Khung giờ của các ô đang có màu [color]. */
    protected fun slotsColored(color: String): Set<String> =
        playback.slots().filter { it.style.background.matches(color) }.map { it.label.substringBefore(" · ") }.toSet()

    protected fun slotRange(index: Int): String {
        fun boundary(halfHours: Int) = "%02d:%02d".format(halfHours / 2, halfHours % 2 * 30)
        return boundary(index) + "–" + boundary(index + 1)
    }

    /** Ô nửa giờ chứa [time]. */
    protected fun slotOf(time: LocalTime): String = slotRange(time.toSecondOfDay() / SLOT_SECONDS)

    protected fun recordingCountPattern(step: Int): Regex {
        val label = englishLabel("RECORDING_COUNT", step).split("{count}")
        requireFixture(label.size == 2, step, "SF_CPB_EN_RECORDING_COUNT cần đúng một chỗ giữ số {count}")
        return Regex(Regex.escape(label[0]) + """(\d+)""" + Regex.escape(label[1]))
    }

    protected fun recordedCount(pattern: Regex): Int? =
        playback.timelineFootnotes().firstNotNullOfOrNull { pattern.matchEntire(it)?.groupValues?.get(1)?.toIntOrNull() }

    protected fun assertSelectedInstructions(step: Int) {
        assertEquals(englishLabel("PICK_HEADING", step), playback.playerHeading(), "Bước $step: hướng dẫn đầu khung")
        assertEquals(englishLabel("PICK_MESSAGE", step), playback.playerMessage(), "Bước $step: hướng dẫn chọn đoạn")
        assertTrue(playback.playIconVisible(), "Bước $step: icon phát")
        assertFalse(playback.controlsVisible() || playback.progressVisible(), "Bước $step: chưa có điều khiển và thanh tiến độ")
    }

    protected fun playSlot(range: String, step: Int) {
        assertTrue(playback.slot(range).enabled, "Bước $step: ô $range bấm được")
        startsWithinTenSeconds(step) { playback.clickSlot(range) }
    }

    protected fun startsWithinTenSeconds(step: Int, range: String? = null, click: () -> Unit) {
        val startNanos = System.nanoTime()
        click()
        fun remainingMs() = 10_000L - Duration.ofNanos(System.nanoTime() - startNanos).toMillis()
        val segmentReady = range == null || (remainingMs() > 0 && playback.waitUntil(remainingMs()) {
            val firstClock = LocalTime.parse(range.substringBefore('–'))
            playback.playerHeading()?.contains(range) == true &&
                overlayTime()?.toLocalTime()?.let { Duration.between(firstClock, it).seconds in 0..<SLOT_SECONDS.toLong() } == true
        })
        val running = segmentReady && remainingMs() > 0 && playback.waitForProgress(null, remainingMs())
        val elapsed = Duration.ofNanos(System.nanoTime() - startNanos)
        assertTrue(running && elapsed <= Duration.ofSeconds(10), "Bước $step: video hiện khung hình và chạy trong tối đa 10 giây")
        log.info("{} bước {} video chạy sau {} ms", testId, step, elapsed.toMillis())
    }

    /** Kéo thanh tiến độ của ô đang phát [range] tới [target]; giờ ở góc phải vào [accepted] và video chạy trong tối đa 10 giây. */
    protected fun dragTo(step: Int, range: String, target: LocalDateTime, accepted: ClosedRange<LocalDateTime>) {
        val slotStart = target.toLocalDate().atTime(LocalTime.parse(range.substringBefore('–')))
        val started = System.nanoTime()
        playback.dragProgress(Duration.between(slotStart, target).toSeconds() / SLOT_SECONDS.toDouble())
        val reached = observeWithin(playback, started, START_LIMIT_MS) { overlayTime()?.let { it in accepted } == true }
        val remaining = START_LIMIT_MS - Duration.ofNanos(System.nanoTime() - started).toMillis()
        assertTrue(reached && remaining > 0 && playback.waitForProgress(null, remaining),
            "Bước $step: kéo tới ${target.format(CLOCK_DATE)}, video phát trong tối đa 10 giây với giờ ở góc từ " +
                "${accepted.start.format(CLOCK)} tới ${accepted.endInclusive.format(CLOCK)}")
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

    protected fun pauseAndObserve(step: Int, withProgress: Boolean = false) {
        playback.clickControl(Control.PAUSE)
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

    private fun dayStart(day: LocalDate): Instant = day.atStartOfDay(VN_ZONE).toInstant()
    private fun at(day: LocalDate, hour: Int, minute: Int) = day.atTime(hour, minute).atZone(VN_ZONE).toInstant()

    companion object {
        val DATE: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/uuuu")
        val CLOCK_DATE: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm:ss")
        val CLOCK: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss")
        val MONTH_EN: DateTimeFormatter = DateTimeFormatter.ofPattern("MMMM uuuu", Locale.ENGLISH)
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
        const val CONTINUOUS_CAMERA = "SF_CPB_CONTINUOUS_CAMERA_ID"
        const val SLOT_SECONDS = 1_800

        /** Thời gian theo dõi thêm trước khi kết luận trang không có một nút, vì nút có thể hiện sau khi trang tải xong. */
        const val LATE_CONTROL_MS = 2_000L
        private const val RECORDINGS_API = "/api/cameras"
        private const val START_LIMIT_MS = 10_000L
        private val WORKSPACE_WRITES = setOf("PUT", "PATCH", "POST")
    }
}
