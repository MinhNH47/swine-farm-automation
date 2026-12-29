package com.nextrobotics.swinefarm.tests.playback

import com.nextrobotics.swinefarm.pages.camera.CameraPlaybackPage
import com.nextrobotics.swinefarm.tests.support.InstallationCheckpoints
import com.nextrobotics.swinefarm.tests.support.OfflineConfig
import com.nextrobotics.swinefarm.tests.support.withMarkup
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.opentest4j.TestAbortedException
import java.nio.file.Files
import java.nio.file.Path
import java.time.Duration
import java.time.Instant
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * Camera, máy Edge và người thao tác giả của TCCPB_014, trang tự viết.
 * Điều phải giữ: giờ người thao tác ghi muộn không làm phép đo đạt, và đã yêu cầu rút dây thì luôn yêu cầu cắm lại.
 */
class PlaybackOperatorOfflineTest {
    @TempDir
    lateinit var root: Path
    private val config = OfflineConfig()
    private val warnings = CopyOnWriteArrayList<String>()

    @AfterEach
    fun restore() = config.restore()

    @Test
    fun measuresFromTheWrittenTimes() {
        val times = outage(writes = { _, waited -> if (waited > 0.3) now() else null }, offline = after(0.8), online = after(1.0))
        assertAll(
            { assertTrue(times.unplugged < times.plugged && times.plugged <= times.back) },
            { assertTrue(Duration.between(times.plugged, times.back) <= RECONNECT) },
        )
    }

    /** Camera Online lâu hơn hạn, người thao tác ghi giờ sau khi đã Online: thời gian đo ra số âm nên bản cũ cho đạt. */
    @Test
    fun plugTimeWrittenAfterTheCameraIsBackIsBlocked() = assertBlocked("Bước 1", "giờ cắm dây được ghi muộn hơn") {
        outage(writes = { label, waited -> if (waited > if (label == PLUGGED) 1.2 else 0.2) now() else null }, offline = after(0.6), online = after(0.5))
    }

    @Test
    fun unplugTimeWrittenAfterTheLossIsBlocked() = assertBlocked("Bước 1", "trước giờ rút dây") {
        outage(writes = { label, waited -> if (waited > if (label == UNPLUGGED) 1.2 else 0.2) now() else null }, offline = after(0.4), online = after(0.6))
    }

    /** Đồng hồ của người thao tác nhanh dưới một giây: dùng được, và mốc rút dây lấy lúc API báo mất kết nối. */
    @Test
    fun unplugTimeFromASlightlyFastClockIsAccepted() {
        val times = outage(writes = fastClock, offline = after(0.4), online = after(0.5), clockLead = SECOND)
        val written = Instant.parse(Files.readString(checkNotNull(ready(UNPLUGGED)).resolveSibling("$UNPLUGGED.confirmed")))
        assertTrue(times.unplugged < written, "${times.unplugged} phải trước giờ được ghi $written")
    }

    /** Giờ rút dây đã lộ đồng hồ nhanh thì giờ cắm dây cũng có thể muộn: 1,4 giây đo được có thể là 2,4 giây thật. */
    @Test
    fun aFastClockMakesTheReconnectTimeStricter() = assertBlocked("Bước 1", "sai số của giờ ghi") {
        outage(writes = fastClock, offline = after(0.4), online = after(1.6), clockLead = SECOND)
    }

    /** API không đọc được từ trước tới sau giờ cắm dây, nên camera có thể đã Online trước giờ đó. */
    @Test
    fun changeBetweenTwoReadsAroundThePlugTimeIsBlocked() = assertBlocked("Bước 1", "giờ cắm dây được ghi muộn hơn") {
        outage(writes = { label, waited -> if (waited > if (label == PLUGGED) 0.6 else 0.2) now() else null },
            offline = after(0.5), online = after(1.0), unread = { it in 0.2..1.0 })
    }

    /** Tệp tới muộn nhưng ghi đúng giờ thao tác thì vẫn dùng được. */
    @Test
    fun lateFileWithTheRealTimeIsAccepted() {
        val acted = mutableMapOf<String, String>()
        outage(writes = { label, waited ->
            if (waited > 0.2) acted.getOrPut(label, ::now)
            acted[label]?.takeIf { waited > 1.2 }
        }, offline = after(0.6), online = after(0.6))
    }

    @Test
    fun missingApiSamplesDoNotProveLateRecovery() {
        val failure = assertThrows(AssertionError::class.java) {
            outage(writes = { _, waited -> if (waited > 0.2) now() else null }, offline = after(0.5),
                online = after(0.7), unread = after(0.4))
        }
        assertTrue("lỗi API" in failure.message.orEmpty())
    }

    @Test
    fun slowCameraFails() {
        val failure = assertThrows(AssertionError::class.java) {
            outage(writes = { _, waited -> if (waited > 0.2) now() else null }, offline = after(0.5), online = after(4.0))
        }
        assertTrue(failure.message.orEmpty().startsWith("Bước 1: camera chưa về Online trong 2 giây"), failure.message)
    }

    @Test
    fun replugIsRequestedWithoutUnplugConfirmation() {
        assertBlocked("Bước 1", "chưa có xác nhận đã rút") {
            outage(writes = { label, waited -> now().takeIf { label == PLUGGED && waited > 0.2 } }, offline = after(0.4), online = after(0.4), unplugLimit = Duration.ofSeconds(1))
        }
        assertNotNull(ready(PLUGGED), "đã yêu cầu cắm lại")
    }

    /** Lỗi trong lúc chờ rút dây vẫn phải được báo, sau khi đã yêu cầu cắm lại. */
    @Test
    fun replugIsRequestedWhenTheFirstWaitBreaks() {
        var reads = 0
        val failure = assertThrows(AssertionError::class.java) {
            outage(writes = { _, waited -> if (waited > 0.2) now() else null }, online = after(0.4), offline = {
                if (++reads == 3) throw AssertionError("trình duyệt đã đóng")
                it > 0.4
            })
        }
        assertAll({ assertEquals("trình duyệt đã đóng", failure.message) }, { assertNotNull(ready(PLUGGED), "đã yêu cầu cắm lại") })
    }

    /** API không báo mất kết nối: rút quá ngắn thì chưa kết luận được, rút đủ lâu thì là lỗi. */
    @Test
    fun missingLossIsBlockedOnlyForAShortOutage() {
        val writes = { _: String, waited: Double -> if (waited > 0.3) now() else null }
        assertBlocked("Bước 1", "chưa kịp báo mất kết nối") { outage(writes, offline = { false }, online = { true }, offlineLimit = Duration.ofSeconds(60)) }
        val failure = assertThrows(AssertionError::class.java) { outage(writes, offline = { false }, online = { true }, offlineLimit = Duration.ofMillis(100)) }
        assertTrue(failure.message.orEmpty().contains("API không báo camera mất kết nối"), failure.message)
    }

    @Test
    fun measuresTheRestartFromTheWrittenTime() {
        val times = restart(writes = after(0.2), stops = 0.6, answersAgain = 1.4)
        assertAll(
            { assertEquals(times.started.earliest, times.started.latest, "giờ ghi trước lúc web ngừng thì dùng nguyên") },
            { assertTrue(times.reopened > times.started.latest && times.reopened <= times.started.latest + RECONNECT) },
        )
    }

    @Test
    fun restartTimeFromASlightlyFastClockIsAccepted() {
        val times = restart(writes = after(0.8), stops = 0.4, answersAgain = 1.2, clockLead = SECOND)
        assertTrue(times.started.earliest < times.started.latest && times.started.latest < times.reopened)
    }

    /** Web ngừng 2,3 giây, hạn 2 giây: tính từ giờ ghi nhanh 0,7 giây thì chỉ còn 1,6 giây, nhưng tính từ lúc web ngừng thì đã quá hạn. */
    @Test
    fun aFastClockDoesNotHideASlowRestart() {
        val failure = assertThrows(AssertionError::class.java) { restart(writes = after(1.0), stops = 0.3, answersAgain = 2.6, clockLead = SECOND) }
        assertTrue(failure.message.orEmpty().startsWith("Bước 5: web chưa mở lại trong 2 giây"), failure.message)
    }

    /** Web ngừng lâu hơn hạn, giờ khởi động lại được ghi khi web sắp mở lại: bản cũ cho đạt. */
    @Test
    fun restartTimeWrittenAfterTheStopIsBlocked() = assertBlocked("Bước 5", "ghi muộn hơn lúc web ngừng trả lời") {
        restart(writes = after(2.6), stops = 0.3, answersAgain = 3.0)
    }

    @Test
    fun slowRestartFails() {
        val failure = assertThrows(AssertionError::class.java) { restart(writes = after(0.2), stops = 0.5, answersAgain = 9.0) }
        assertTrue(failure.message.orEmpty().startsWith("Bước 5: web chưa mở lại trong 2 giây"), failure.message)
    }

    @Test
    fun restartWithoutAnyStopIsBlocked() = assertBlocked("Bước 5", "không thấy web ngừng trả lời") {
        restart(writes = after(0.2), stops = 99.0, answersAgain = 99.0)
    }

    /** Một lần không trả lời là mạng chập chờn; hai lần liên tiếp thì tính từ lần đầu. */
    @Test
    fun stopIsCountedFromTheFirstOfTwoMisses() {
        val answers = ArrayDeque(listOf(true, false, true, false, false, false, true, true))
        val opens = ArrayDeque(listOf(false, true))
        val start = Instant.parse("2026-12-26T07:00:00Z")
        var second = 0L
        val watch = ServerWatch({ answers.removeFirst() }, { opens.removeFirst() }, { start.plusSeconds(second) })
        repeat(8) {
            second = it.toLong()
            watch.observe()
        }
        assertAll(
            { assertEquals(start.plusSeconds(3), watch.stoppedAt) },
            { assertEquals(start.plusSeconds(7), watch.reopenedAt, "API trả lời mà trang chưa mở được thì chưa tính") },
        )
    }

    @Test
    fun unusableConfirmationIsLoggedOnceForEachContent() {
        val written = operate({ _, waited -> if (waited > 1.4) now() else if (waited > 0.8) "9h06" else if (waited > 0.2) "9h05" else null }) { watch ->
            watch.follow(watch.ask(UNPLUGGED, 1, "Rút dây"), Duration.ofSeconds(5))
        }
        assertAll(
            { assertNotNull(written) },
            { assertEquals(2, warnings.size, warnings.toString()) },
            { assertTrue(warnings.all { it.contains("camera-unplugged") && !it.contains("9h0") }, "nêu tên tệp, không chép nội dung") },
        )
    }

    @Test
    fun missingDirectoryNamesWhatMustBeReturned() {
        config.set("SF_CAMERA_CHECKPOINTS" to root.resolve("missing").toString())
        assertBlocked("Bước 4", "SF_CAMERA_CHECKPOINTS", "camera CAM-09: trả lại tệp") { OperatorWatch.directory("TCCPB_015", 4, "camera CAM-09: trả lại tệp") }
    }

    private fun after(seconds: Double) = { waited: Double -> waited > seconds }

    /** Giờ rút dây được ghi sau lúc API báo mất kết nối, giờ cắm dây được ghi trước lúc Online. */
    private val fastClock = { label: String, waited: Double -> if (waited > if (label == UNPLUGGED) 0.8 else 0.2) now() else null }

    /** [offline], [online] nhận số giây từ lúc có yêu cầu rút hoặc cắm dây, trả true khi API đã đổi sang trạng thái đó. */
    private fun outage(
        writes: (String, Double) -> String?, offline: (Double) -> Boolean, online: (Double) -> Boolean,
        unplugLimit: Duration = Duration.ofSeconds(5), offlineLimit: Duration = Duration.ofMillis(100), clockLead: Duration = NO_LEAD,
        unread: (Double) -> Boolean = { false },
    ): CableOutage.Times {
        Files.list(root).use { runs -> runs.forEach { it.toFile().deleteRecursively() } }
        val status = CameraStatusWatch {
            val plugged = ready(PLUGGED)
            if (plugged != null && unread(waited(plugged))) return@CameraStatusWatch null
            val isOnline = if (plugged != null) online(waited(plugged)) else ready(UNPLUGGED)?.let { !offline(waited(it)) } ?: true
            if (isOnline) "Online" else "Offline"
        }
        return operate(writes) { CableOutage(it, status, RECONNECT, unplugLimit, Duration.ofSeconds(5), offlineLimit, clockLead).measure("CAM-01") }
    }

    /** Web ngừng trả lời từ giây [stops] tới giây [answersAgain] kể từ lúc có yêu cầu khởi động lại. */
    private fun restart(writes: (Double) -> Boolean, stops: Double, answersAgain: Double, clockLead: Duration = NO_LEAD): EdgeRestart.Times =
        operate({ _, waited -> if (writes(waited)) now() else null }) { operator ->
            val server = ServerWatch({ ready(RESTARTED)?.let { waited(it) !in stops..answersAgain } ?: true }, { true })
            EdgeRestart(operator, server, RECONNECT, Duration.ofSeconds(5), clockLead).measure()
        }

    /** Người thao tác làm việc ở luồng riêng: [writes] nhận tên việc và số giây từ lúc có yêu cầu, trả nội dung tệp xác nhận hoặc null. */
    private fun <T> operate(writes: (String, Double) -> String?, action: (OperatorWatch) -> T): T {
        val worker = Executors.newSingleThreadScheduledExecutor()
        try {
            worker.scheduleWithFixedDelay({
                listOf(UNPLUGGED, PLUGGED, RESTARTED).forEach { label ->
                    val request = ready(label) ?: return@forEach
                    writes(label, waited(request))?.let { Files.writeString(request.resolveSibling("$label.confirmed"), it) }
                }
            }, 0, 50, TimeUnit.MILLISECONDS)
            var result: Result<T>? = null
            withMarkup("<main>Camera Playback</main>") { page ->
                result = runCatching { action(OperatorWatch(CameraPlaybackPage(page), InstallationCheckpoints(root, "OFFLINE"), capturedLog(warnings, "warn"), pollMs = 50)) }
            }
            return checkNotNull(result).getOrThrow()
        } finally {
            worker.shutdownNow()
        }
    }

    private fun ready(label: String): Path? =
        Files.walk(root).use { files -> files.filter { it.fileName.toString() == "$label.ready" }.findFirst().orElse(null) }

    private fun waited(ready: Path): Double =
        runCatching { Instant.parse(Files.readAllLines(ready).first()) }.map { Duration.between(it, Instant.now()).toMillis() / 1000.0 }.getOrDefault(0.0)

    private fun now(): String = Instant.now().toString()

    private fun assertBlocked(vararg parts: String, action: () -> Unit) {
        val stopped = assertThrows(TestAbortedException::class.java) { action() }
        assertTrue(parts.all { it in stopped.message.orEmpty() }, stopped.message)
    }

    private companion object {
        const val UNPLUGGED = "camera-unplugged"
        const val PLUGGED = "camera-replugged"
        const val RESTARTED = "edge-restarted"
        val RECONNECT: Duration = Duration.ofSeconds(2)
        val SECOND: Duration = Duration.ofSeconds(1)

        /** Dưới mức muộn của các bài giờ ghi muộn. */
        val NO_LEAD: Duration = Duration.ofMillis(100)
    }
}
