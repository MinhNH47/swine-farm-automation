package com.nextrobotics.swinefarm.tests.playback

import com.nextrobotics.swinefarm.api.client.CameraApiClient
import com.nextrobotics.swinefarm.api.spec.CameraListSpec
import com.nextrobotics.swinefarm.api.spec.CameraRecordingSpec
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.utils.TimeText.VN_ZONE
import com.nextrobotics.swinefarm.pages.camera.CameraPlaybackPage
import com.nextrobotics.swinefarm.pages.common.InstallationPage
import com.nextrobotics.swinefarm.tests.support.NETWORK_RECOVERY_LIMIT
import com.nextrobotics.swinefarm.tests.support.cameraReconnectLimit
import com.nextrobotics.swinefarm.tests.support.settled
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import java.net.URI
import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime

/** Ca có người rút, cắm dây mạng của camera và khởi động lại máy Edge. */
@Tag("TCCPB")
class PlaybackRecoveryTest : PlaybackOperatorSupport() {
    private val installation = InstallationPage()

    @Test
    @Tag("TCCPB_014")
    @Tag("RecoveryCase")
    @Tag("manual")
    @Tag("real-data")
    @DisplayName("TCCPB_014 Xác minh camera mất kết nối rồi có lại, hoặc máy Edge khởi động lại, thì hệ thống tự ghi hình tiếp mà không cần thao tác tay; khoảng không ghi được hiện là không có bản ghi trên Dòng thời gian.")
    fun TCCPB_014() {
        requireTime(LocalTime.of(1, 30), end = LocalTime.of(22, 0))
        val restart = restartLimit()
        val operator = operator(1)
        val camera = ownCamera("SF_CPB_RECOVERY_CAMERA_ID", 1)
        val recorded = recordedThrough(camera, today, 1)
        requireFixture(recorded.covers(finishedSlots - RECORDED_BEFORE, finishedSlots), 1, "camera cần ghi hình liên tục ít nhất 1 giờ trước khi chạy")
        login()
        openPlayback()
        independently(
            { checkCableOutage(camera, operator) },
            { checkEdgeRestart(camera, operator, restart, cameraReconnectLimit(6)) },
        )
    }

    private fun checkCableOutage(camera: CameraFixture, operator: OperatorWatch) {
        val wall = watchWall(listOf(camera.name to camera.zone), 1)
        val times = CableOutage(operator, CameraStatusWatch { statusOf(camera, 1) }, NETWORK_RECOVERY_LIMIT)
            .measure(camera.id, wall::observe)
        wall.verify(1, times.plugTime)
        val t1 = times.unplugged
        val t2 = times.plugged
        log.info("{} bước 1: t1 {}, t2 {}, Online {}", testId, clock(t1), clock(t2), clock(times.back))
        requireGap(t1, t2, 1)
        reopenAfter(camera, times.back, 2)
        val shown = CameraRecordingSpec.Coverage(shownFrom(t1 - BEFORE, times.back, 3))
        val problems = RecordedParts.gapProblems(shown, t1, t2, slotAfter(times.back).end, BEFORE, times.back)
        assertEquals(emptyList<String>(), problems, "Bước 3: Dòng thời gian quanh khoảng ${clock(t1)}–${clock(t2)}")
        playAfter(t2, 4)
    }

    private fun checkEdgeRestart(camera: CameraFixture, operator: OperatorWatch, restart: Duration, reconnect: Duration) {
        playback.open()
        signInAgain(5)
        requireFixture(statusOf(camera, 5).equals(ONLINE, ignoreCase = true), 5, "camera cần Online trước khi khởi động lại máy Edge")
        val latest = Instant.now() + EdgeRestart.CONFIRM_LIMIT + restart + reconnect + Duration.ofSeconds(SLOT_SECONDS.toLong()) + FINISH_MARGIN
        requireFixture(latest < today.plusDays(1).atStartOfDay(VN_ZONE).toInstant(), 5, "không đủ thời gian trước 0 giờ để chờ đoạn chứa t4 ghi xong")
        val times = EdgeRestart(operator, ServerWatch(::apiAnswers, ::pageOpens), restart).measure()
        val t3 = times.started.latest

        signInAgain(6)
        val limit = Duration.between(Instant.now(), t3 + restart + reconnect)
        val t4 = playback.poll(maxOf(limit, Duration.ofSeconds(1))) { Instant.now().takeIf { statusOf(camera, 6).equals(ONLINE, ignoreCase = true) } }
        assertNotNull(t4, "Bước 6: GET /api/cameras?limit=500 trả 200 và camera tự về Online")
        log.info("{} bước 6: t3 {}, web mở lại {}, t4 {}", testId, clock(t3), clock(times.reopened), clock(t4))
        requireFixture(times.started.within(restart + reconnect, notYet = null, t4) == true, 6,
            "API trả Online gần lúc hết hạn, sai số của giờ khởi động lại được ghi và nhịp đọc không đủ để kết luận")
        requireGap(t3, times.reopened, 7)
        reopenAfter(camera, t4, 7)
        val shown = shownFrom(t3 - BEFORE, t4, 7)
        val problems = RecordedParts.gapProblems(CameraRecordingSpec.Coverage(shown), t3, times.reopened, slotAfter(t4).end, before = null, online = t4)
        assertEquals(emptyList<String>(), problems, "Bước 7: Dòng thời gian quanh khoảng ${clock(t3)}–${clock(t4)}")
        playAfter(t4, 8)
        requireFixture(!RecordedParts.dependsOnWrittenTime(shown, t3, times.reopened, restart), 5,
            "bản ghi đã dừng trước giờ khởi động lại được ghi, tính từ lúc đó thì web mở lại quá hạn nên cần xác nhận lại giờ khởi động lại")
    }

    /**
     * Đăng nhập lại khi phiên đã hết hạn trong lúc chờ hoặc sau khi máy Edge chạy lại.
     * Trang có thể hiện trong chốc lát rồi mới chuyển về /login, nên chờ màn hình đứng yên rồi mới xét.
     */
    private fun signInAgain(step: Int) {
        val loggedOut = playback.settled(STILL_MS, PAGE_LIMIT.toMillis(), { true }) {
            if (loginPage.isFormVisible()) true else false.takeIf { playback.headingText() != null }
        }
        assertNotNull(loggedOut, "Bước $step: mở được Camera Playback hoặc trang đăng nhập")
        if (loggedOut) loginAs()
    }

    /** Khoảng quá ngắn thì nhãn theo phút không đủ để thấy phần mất ghi. */
    private fun requireGap(lost: Instant, back: Instant, step: Int) =
        requireFixture(Duration.between(lost, back) >= MIN_GAP, step, "khoảng mất ghi chưa tới ${MIN_GAP.toMinutes()} phút nên không kết luận được từ nhãn của ô")

    /** Chờ đoạn dùng để kiểm phần sau [back] ghi xong rồi mở lại Playback. */
    private fun reopenAfter(camera: CameraFixture, back: Instant, step: Int) {
        waitTill(slotAfter(back).end + FINISH_MARGIN)
        playback.open()
        signInAgain(step)
        showRecordings(camera, today, step)
    }

    /** Phần có bản ghi mà các ô hiện, từ [from] tới hết ô dùng để kiểm phần sau [back]. */
    private fun shownFrom(from: Instant, back: Instant, step: Int): List<CameraRecordingSpec.Interval> {
        val first = local(from).toLocalTime().toSecondOfDay() / SLOT_SECONDS
        val last = local(slotAfter(back).end.minusSeconds(1)).toLocalTime().toSecondOfDay() / SLOT_SECONDS
        return (first..last).map(::slotRange).flatMap { range -> shownIn(range, step) }.sortedBy { it.start }
    }

    private fun shownIn(range: String, step: Int): List<CameraRecordingSpec.Interval> {
        val recorded = playback.slot(range).style.background.matches(RECORDED)
        var tooltip: String? = null
        // Nhãn của ô vừa rê trước đó có thể còn hiện.
        playback.waitUntil(TOOLTIP_LIMIT_MS) { playback.hoverSlot(range).also { tooltip = it }?.contains(range) == true }
        log.info("{} bước {}: nhãn ô {} \"{}\"", testId, step, range, tooltip)
        val parts = RecordedParts.read(today, range, tooltip, recorded)
        assertNotNull(parts, "Bước $step: rê chuột lên ô $range hiện khung giờ của ô")
        return parts
    }

    private fun playAfter(back: Instant, step: Int) {
        val slot = slotAfter(back)
        val range = slotOf(local(slot.start).toLocalTime())
        val target = local(maxOf(back.plusSeconds(60), slot.start.plusSeconds(10)))
        startsWithinTenSeconds(step, range) { playback.clickSlot(range) }
        dragTo(step, range, target, local(back).plusSeconds(1)..target.plusMinutes(2))
    }

    /** Ô 30 phút còn ít nhất 2 phút sau [back], đủ để kéo tới sau đó 1 phút và phát. */
    private fun slotAfter(back: Instant): CameraRecordingSpec.Interval {
        val inside = back.plusSeconds(120).epochSecond
        val start = Instant.ofEpochSecond(inside - inside % SLOT_SECONDS)
        return CameraRecordingSpec.Interval(start, start.plusSeconds(SLOT_SECONDS.toLong()))
    }

    /**
     * Trạng thái camera theo API; null khi API chưa trả 200, vì máy chủ có thể đang khởi động lại.
     * Chờ ở ca này có thể dài hơn thời hạn phiên: token hết hạn thì đăng nhập lại để lần đọc sau có trạng thái.
     */
    private fun statusOf(camera: CameraFixture, step: Int): String? = try {
        val result = CameraApiClient(loginPage.storedSessionToken()).use { it.list() }
        if (result.status == 401) {
            playback.open()
            signInAgain(step)
        }
        result.takeIf { it.status == 200 }?.let(CameraListSpec::managementCameras)?.singleOrNull { it.identity == camera.id }?.reportedStatus
    } catch (_: IllegalStateException) {
        null
    }

    /** 401 vẫn là API đang chạy; mất kết nối hoặc 5xx là máy chủ đang dừng. */
    private fun apiAnswers(): Boolean = try {
        CameraApiClient(null).use { it.list(limit = 1) }.status < 500
    } catch (_: IllegalStateException) {
        false
    }

    private fun pageOpens(): Boolean =
        installation.open(URI(EnvConfig.baseUrl).resolve(CameraPlaybackPage.PATH), PAGE_LIMIT.toMillis()).status == 200 &&
            playback.poll(PAGE_LIMIT, QUICK_MS) { Unit.takeIf { playback.headingText() != null || loginPage.isFormVisible() } } != null

    private fun restartLimit(): Duration {
        val seconds = fixtureConfig(RESTART_LIMIT, 5).toLongOrNull()
        requireFixture(seconds != null && seconds > 0, 5, "$RESTART_LIMIT cần là số giây lớn hơn 0")
        return Duration.ofSeconds(seconds ?: 0)
    }

    private fun local(moment: Instant): LocalDateTime = LocalDateTime.ofInstant(moment, VN_ZONE)

    private fun clock(moment: Instant): String = local(moment).format(CLOCK)

    companion object {
        private const val RESTART_LIMIT = "SF_EDGE_RESTART_SECONDS"
        private const val QUICK_MS = 250L
        private const val TOOLTIP_LIMIT_MS = 3_000L
        private const val STILL_MS = 1_000L
        private val PAGE_LIMIT = Duration.ofSeconds(10)
        private val RECORDED_BEFORE = Duration.ofHours(1)
        private val BEFORE = Duration.ofMinutes(10)
        private val MIN_GAP = Duration.ofMinutes(3)

        /** Thời gian để đoạn vừa hết giờ được ghi xong thành tệp. */
        private val FINISH_MARGIN = Duration.ofMinutes(2)
    }
}
