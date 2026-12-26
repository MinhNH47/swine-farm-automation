package com.nextrobotics.swinefarm.tests.playback

import com.nextrobotics.swinefarm.api.client.CameraApiClient
import com.nextrobotics.swinefarm.api.spec.CameraListSpec
import com.nextrobotics.swinefarm.api.spec.CameraRecordingSpec
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.utils.TimeText.VN_ZONE
import com.nextrobotics.swinefarm.pages.camera.CameraPlaybackPage
import com.nextrobotics.swinefarm.pages.common.InstallationPage
import com.nextrobotics.swinefarm.tests.support.InstallationCheckpoints
import com.nextrobotics.swinefarm.tests.support.cameraReconnectLimit
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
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
    @DisplayName("TCCPB_014 Xác minh camera có mạng lại hoặc máy Edge khởi động lại thì tự ghi hình tiếp, khoảng mất ghi hiện là không có bản ghi")
    fun TCCPB_014() {
        requireTime(LocalTime.of(1, 30), end = LocalTime.of(22, 0))
        val reconnect = cameraReconnectLimit(1)
        val restart = restartLimit()
        val checkpoints = checkpoints(1)
        val camera = configuredCamera("SF_CPB_RECOVERY_CAMERA_ID", 1)
        val recorded = recordedThrough(camera, today, 1)
        requireFixture(recorded.covers(finishedSlots - RECORDED_BEFORE, finishedSlots), 1, "camera cần ghi hình liên tục ít nhất 1 giờ trước khi chạy")
        login()
        openPlayback()
        independently(
            { checkCableOutage(camera, checkpoints, reconnect) },
            { checkEdgeRestart(camera, checkpoints, restart, reconnect) },
        )
    }

    private fun checkCableOutage(camera: CameraFixture, checkpoints: InstallationCheckpoints, reconnect: Duration) {
        val unplugged = checkpoints.answer(ask(checkpoints, "camera-unplugged", 1, "Rút dây mạng của camera ${camera.id}, ghi giờ rút."))
        // Yêu cầu cắm lại luôn được gửi, kể cả khi chưa có xác nhận đã rút.
        val replug = ask(checkpoints, "camera-replugged", 1, "Cắm lại dây mạng của camera ${camera.id} sau khi rút khoảng 10 phút, ghi giờ cắm. Không thao tác gì trên web.")
        val t1 = unplugged ?: blocked(1, "chưa có xác nhận đã rút dây mạng; nếu đã rút thì cần cắm lại")
        val (plugged, watch) = CameraApiClient(tokenOf()).use { api ->
            val watch = CameraStatusWatch { statusOf(api, camera) }
            follow(checkpoints, replug, REPLUG_LIMIT, reconnect, { watch.backAt != null }) { watch.observe() } to watch
        }
        val pluggedAt = plugged ?: blocked(1, "chưa có xác nhận đã cắm lại dây mạng, camera có thể còn mất kết nối")
        assertTrue(watch.lostAt != null, "Bước 1: API không báo camera mất kết nối trong lúc rút dây")
        val t2 = watch.backAt
        assertTrue(t2 != null && t2 <= pluggedAt + reconnect, "Bước 1: camera chưa về Online trong ${reconnect.toSeconds()} giây từ lúc cắm dây")
        assertNotNull(t2)
        log.info("{} bước 1: t1 {}, cắm dây {}, t2 {}", testId, clock(t1), clock(pluggedAt), clock(t2))
        requireGap(t1, t2, 1)
        reopenAfter(camera, t2, 2)
        checkGap(t1, t2, 3, BEFORE)
        playAfter(t2, 4)
    }

    private fun checkEdgeRestart(camera: CameraFixture, checkpoints: InstallationCheckpoints, restart: Duration, reconnect: Duration) {
        signInAgain()
        val online = CameraApiClient(currentToken()).use { statusOf(it, camera) }.equals(ONLINE, ignoreCase = true)
        requireFixture(online, 5, "camera cần Online trước khi khởi động lại máy Edge")
        val latest = Instant.now() + ACTION_LIMIT + restart + reconnect + Duration.ofSeconds(SLOT_SECONDS.toLong()) + FINISH_MARGIN
        requireFixture(latest < today.plusDays(1).atStartOfDay(VN_ZONE).toInstant(), 5, "không đủ thời gian trước 0 giờ để chờ đoạn chứa t4 ghi xong")
        val request = ask(checkpoints, "edge-restarted", 5, "Khởi động lại máy Edge, ghi giờ bắt đầu khởi động lại. Sau đó không thao tác gì trên máy Edge.")
        var misses = 0
        var reopened: Instant? = null
        val started = follow(checkpoints, request, ACTION_LIMIT, restart, { reopened != null }) {
            // Hai lần liên tiếp không trả lời mới tính là máy đã dừng, một lần có thể do mạng chập chờn.
            if (misses < STOPPED_MISSES) misses = if (apiAnswers()) 0 else misses + 1
            else if (reopened == null && apiAnswers() && pageOpens()) reopened = Instant.now()
        }
        val t3 = started ?: blocked(5, "chưa có xác nhận đã khởi động lại máy Edge")
        requireFixture(misses >= STOPPED_MISSES, 5, "không thấy web ngừng trả lời nên chưa có bằng chứng máy Edge đã khởi động lại")
        assertTrue(reopened?.let { it <= t3 + restart } == true, "Bước 5: web chưa mở lại trong ${restart.toSeconds()} giây từ lúc khởi động lại")

        signInAgain()
        val limit = Duration.between(Instant.now(), t3 + restart + reconnect)
        val t4 = CameraApiClient(currentToken()).use { api ->
            poll(maxOf(limit, Duration.ofSeconds(1))) { Instant.now().takeIf { statusOf(api, camera).equals(ONLINE, ignoreCase = true) } }
        }
        assertNotNull(t4, "Bước 6: GET /api/cameras?limit=500 trả 200 và camera tự về Online")
        log.info("{} bước 6: t3 {}, web mở lại {}, t4 {}", testId, clock(t3), reopened?.let(::clock), clock(t4))
        requireGap(t3, t4, 7)
        reopenAfter(camera, t4, 7)
        checkGap(t3, t4, 7, before = null)
        playAfter(t4, 8)
    }

    /**
     * Chờ giờ thao tác của [request] tối đa [limit], rồi theo dõi tiếp tới khi [done] hoặc quá [after] kể từ giờ đó.
     * [watch] chạy ở mỗi lần hỏi, kể cả trước khi có xác nhận, vì xác nhận có thể tới sau khi trạng thái đã đổi.
     */
    private fun follow(
        checkpoints: InstallationCheckpoints, request: InstallationCheckpoints.Request, limit: Duration, after: Duration,
        done: () -> Boolean, watch: () -> Unit,
    ): Instant? {
        val giveUp = Instant.now() + limit
        var answered: Instant? = null
        poll(limit + after + FINISH_MARGIN) {
            watch()
            answered = answered ?: checkpoints.confirmation(request)
            Unit.takeIf { answered?.let { done() || Instant.now() > it + after } ?: (Instant.now() > giveUp) }
        }
        return answered
    }

    /** Phiên có thể hết hạn trong lúc chờ hoặc sau khi máy Edge chạy lại. */
    private fun signInAgain() {
        if (loginPage.isFormVisible()) loginAs()
    }

    /** Khoảng quá ngắn thì nhãn theo phút không đủ để thấy phần mất ghi. */
    private fun requireGap(lost: Instant, back: Instant, step: Int) =
        requireFixture(Duration.between(lost, back) >= MIN_GAP, step, "khoảng mất ghi chưa tới ${MIN_GAP.toMinutes()} phút nên không kết luận được từ nhãn của ô")

    /** Chờ đoạn dùng để kiểm phần sau [back] ghi xong rồi mở lại Playback. */
    private fun reopenAfter(camera: CameraFixture, back: Instant, step: Int) {
        waitTill(slotAfter(back).end + FINISH_MARGIN)
        playback.open()
        assertTrue(poll(PAGE_LIMIT, QUICK_MS) { pageShown() } != null, "Bước $step: mở lại Camera Playback")
        signInAgain()
        showRecordings(camera, today, step)
    }

    private fun checkGap(lost: Instant, back: Instant, step: Int, before: Duration?) {
        val until = slotAfter(back).end
        val from = if (before == null) lost else lost - before
        val first = local(from).toLocalTime().toSecondOfDay() / SLOT_SECONDS
        val last = local(until.minusSeconds(1)).toLocalTime().toSecondOfDay() / SLOT_SECONDS
        val intervals = (first..last).map(::slotRange).flatMap { range ->
            val recorded = playback.slot(range).style.background.matches(RECORDED)
            var tooltip: String? = null
            // Nhãn của ô vừa rê trước đó có thể còn hiện.
            playback.waitUntil(TOOLTIP_LIMIT_MS) { playback.hoverSlot(range).also { tooltip = it }?.contains(range) == true }
            log.info("{} bước {}: nhãn ô {} \"{}\"", testId, step, range, tooltip)
            val parts = RecordedParts.read(today, range, tooltip, recorded)
            assertNotNull(parts, "Bước $step: rê chuột lên ô $range hiện khung giờ của ô")
            parts
        }
        val problems = RecordedParts.gapProblems(CameraRecordingSpec.Coverage(intervals.sortedBy { it.start }), lost, back, until, before)
        assertEquals(emptyList<String>(), problems, "Bước $step: Dòng thời gian quanh khoảng ${clock(lost)}–${clock(back)}")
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

    private fun currentToken(): String = browserToken(loginPage)

    /** Trạng thái camera theo API; null khi API chưa trả 200, vì máy chủ có thể đang khởi động lại. */
    private fun statusOf(api: CameraApiClient, camera: CameraFixture): String? = try {
        api.list().takeIf { it.status == 200 }?.let(CameraListSpec::managementCameras)?.singleOrNull { it.identity == camera.id }?.reportedStatus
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
            poll(PAGE_LIMIT, QUICK_MS) { pageShown() } != null

    private fun pageShown(): Unit? = Unit.takeIf { playback.headingText() != null || loginPage.isFormVisible() }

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
        private const val STOPPED_MISSES = 2
        private val PAGE_LIMIT = Duration.ofSeconds(10)
        private val RECORDED_BEFORE = Duration.ofHours(1)
        private val BEFORE = Duration.ofMinutes(10)
        private val MIN_GAP = Duration.ofMinutes(3)
        private val REPLUG_LIMIT = Duration.ofMinutes(30)

        /** Thời gian để đoạn vừa hết giờ được ghi xong thành tệp. */
        private val FINISH_MARGIN = Duration.ofMinutes(2)
    }
}
