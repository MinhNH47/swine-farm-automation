package com.nextrobotics.swinefarm.tests.support

import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.pages.common.DeleteControlsPage
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow
import org.junit.jupiter.api.io.TempDir
import org.opentest4j.TestAbortedException
import org.slf4j.LoggerFactory
import java.nio.file.Files
import java.nio.file.Path
import java.time.Duration
import java.time.Instant
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/** Camera và người thao tác giả, trang tự viết. Điều phải giữ: chỉ tính thời gian từ giờ thao tác khi API còn ở trạng thái cũ tới đúng giờ đó. */
class CameraRecoveryOfflineTest {
    /** Người thao tác làm việc ở luồng riêng: [writes] nhận tên việc và số giây từ lúc có tệp ready, trả nội dung tệp confirmed hoặc null khi chưa ghi. */
    private class Operator(private val root: Path, private val writes: (String, Double) -> String?) {
        fun during(action: () -> Unit) {
            val worker = Executors.newSingleThreadScheduledExecutor()
            try {
                worker.scheduleWithFixedDelay(::work, 0, 50, TimeUnit.MILLISECONDS)
                action()
            } finally {
                worker.shutdownNow()
            }
        }

        private fun work() = REQUESTS.forEach { label ->
            val ready = ready(label) ?: return@forEach
            val confirmed = ready.resolveSibling("$label.confirmed")
            if (!Files.exists(confirmed)) writes(label, secondsSince(ready))?.let { Files.writeString(confirmed, it) }
        }

        fun ready(label: String): Path? = Files.walk(root).use { files -> files.filter { it.fileName.toString() == "$label.ready" }.findFirst().orElse(null) }

        fun secondsSince(ready: Path): Double =
            Duration.between(Instant.parse(Files.readAllLines(ready).first()), Instant.now()).toMillis() / 1000.0
    }

    @TempDir
    lateinit var root: Path
    private val config = OfflineConfig()

    @BeforeEach
    fun configure() = config.set(RECONNECT to "2")

    @AfterEach
    fun restore() = config.restore()

    @Test
    fun measuresFromTheWrittenTime() {
        val operator = Operator(root) { _, waited -> if (waited > 0.3) now() else null }
        assertPasses { verify(operator) { online, waited -> waited > if (online) 1.0 else 0.8 } }
        assertTrue(Files.readAllLines(operator.ready(REPLUGGED) ?: root).any { it.startsWith("Ghi giờ đúng lúc") })
    }

    /** Tệp xác nhận tới sau khi API đã đổi nhưng ghi đúng giờ thao tác. */
    @Test
    fun acceptsALateFileWithTheRealTime() {
        val acted = mutableMapOf<String, String>()
        val operator = Operator(root) { label, waited ->
            if (waited > 0.3) acted.getOrPut(label, ::now)
            acted[label]?.takeIf { waited > 1.5 }
        }
        assertPasses { verify(operator) { _, waited -> waited > 0.8 } }
    }

    /** API trả Online ngay từ lúc yêu cầu cắm lại, người thao tác ghi giờ sau đó: thời gian đo ra gần 0 giây là sai. */
    @Test
    fun timeWrittenAfterTheChangeIsNotMeasured() {
        val operator = Operator(root) { label, waited -> if (waited > if (label == REPLUGGED) 1.0 else 0.2) now() else null }
        assertBlocked("Bước 6", "ghi muộn hơn") { verify(operator) { online, waited -> online || waited > 0.6 } }
    }

    @Test
    fun replugIsRequestedEvenWithoutUnplugConfirmation() {
        val operator = Operator(root) { label, waited -> if (label == REPLUGGED && waited > 0.2) now() else "đã rút".takeIf { label == UNPLUGGED } }
        assertBlocked("Bước 2", "chưa có xác nhận đã rút") { verify(operator, Duration.ofSeconds(1)) { online, waited -> online && waited > 0.6 } }
        assertTrue(operator.ready(REPLUGGED) != null, "đã yêu cầu cắm lại")
    }

    @Test
    fun slowRecoveryFails() {
        val operator = Operator(root) { _, waited -> if (waited > 0.2) now() else null }
        val failure = assertThrows(AssertionError::class.java) { verify(operator) { online, waited -> waited > if (online) 3.0 else 0.6 } }
        assertTrue(failure.message.orEmpty().startsWith("Bước 6: API chưa trả Online trong 2 giây"), failure.message)
    }

    /** API trả Offline lúc 0,3 giây, người thao tác ghi giờ 0,6 giây, lần đọc kế tiếp ở 1 giây mới thấy: thời gian 0,4 giây là sai. */
    @Test
    fun changeBetweenTwoReadsIsNotMeasured() {
        val operator = Operator(root) { label, waited -> if (waited > if (label == UNPLUGGED) 0.6 else 0.2) now() else null }
        assertBlocked("Bước 3", "ghi muộn hơn") { verify(operator, pollMs = 1_000) { online, waited -> waited > if (online) 1.3 else 0.3 } }
    }

    /** Hạn 2 giây kết thúc ở khoảng 2,2 giây, camera về lúc 1,8 giây, nhịp đọc kế tiếp là 3 giây: vẫn đúng hạn. */
    @Test
    fun readsOnceMoreWhenTheLimitEnds() {
        val operator = Operator(root) { _, waited -> if (waited > 0.2) now() else null }
        assertPasses { verify(operator, pollMs = 1_500) { _, waited -> waited > 1.8 } }
    }

    @Test
    fun lateFileDoesNotHideASlowRecovery() {
        val failure = assertThrows(AssertionError::class.java) { verify(lateOperator()) { online, waited -> waited > if (online) 3.0 else 0.6 } }
        assertTrue(failure.message.orEmpty().startsWith("Bước 6: API chưa trả Online trong 2 giây"), failure.message)
    }

    /** Hai lần đọc lúc 1,5 và 3 giây nằm hai bên hạn 2,2 giây: không biết camera về trước hay sau hạn. */
    @Test
    fun changeAroundTheLimitIsNotConcluded() {
        assertBlocked("Bước 6", "quanh lúc hết hạn") { verify(lateOperator(), pollMs = 1_500) { _, waited -> waited > 1.8 } }
    }

    /** Lần đọc ngay trước hạn 2,2 giây mất 2,5 giây, camera về lúc 3,5 giây: lần đọc kế tiếp thấy Online nhưng bắt đầu sau hạn hơn 1 giây. */
    @Test
    fun slowReadAcrossTheLimitIsNotCountedAsOnTime() {
        val operator = Operator(root) { _, waited -> if (waited > 0.2) now() else null }
        assertBlocked("Bước 6", "quanh lúc hết hạn") {
            verify(operator) { online, waited ->
                if (online && waited in 1.9..2.15) TimeUnit.MILLISECONDS.sleep(2_500)
                waited > if (online) 3.5 else 0.6
            }
        }
    }

    /** Lần đọc chậm như trên nhưng camera vẫn Offline: đã quá hạn thì là lỗi, không phải Blocked. */
    @Test
    fun slowReadAcrossTheLimitStillFindsASlowRecovery() {
        val operator = Operator(root) { _, waited -> if (waited > 0.2) now() else null }
        val failure = assertThrows(AssertionError::class.java) {
            verify(operator) { online, waited ->
                if (online && waited in 1.9..2.15) TimeUnit.MILLISECONDS.sleep(2_500)
                waited > if (online) 9.0 else 0.6
            }
        }
        assertTrue(failure.message.orEmpty().startsWith("Bước 6: API chưa trả Online trong 2 giây"), failure.message)
    }

    /** Chỉ camera đọc được và còn trạng thái cũ mới là false. */
    @Test
    fun unreadableCameraIsAnErrorNotTheOldState() {
        fun reached(online: Boolean, status: Int, items: String) = cameraReached(online, "CAM-01", 3, ApiResult(status, """{"items":[$items]}"""))
        val offline = """{"cameraId":"CAM-01","cameraStatus":"offline"}"""
        assertEquals(listOf(false, true), listOf(reached(true, 200, offline), reached(false, 200, offline)))
        listOf(500 to offline, 200 to """{"cameraId":"CAM-02","cameraStatus":"offline"}""", 200 to """{"cameraId":"CAM-01"}""",
            200 to """{"cameraId":"CAM-01","cameraStatus":"starting"}""").forEach { (status, items) ->
            val failure = assertThrows(AssertionError::class.java) { reached(true, status, items) }
            assertTrue(failure.message.orEmpty().startsWith("Bước 3"), failure.message)
        }
    }

    /** Lỗi ở phần kiểm thêm lúc Offline không chặn yêu cầu cắm lại và phần kiểm lúc Online. */
    @Test
    fun failureOfTheExtraCheckKeepsTheRestoreRequest() {
        val operator = Operator(root) { _, waited -> if (waited > 0.2) now() else null }
        val seen = mutableListOf<Boolean>()
        val failure = assertThrows(AssertionError::class.java) {
            verify(operator, onChange = { online -> seen += online; if (!online) throw AssertionError("thiếu event") }) { _, waited -> waited > 0.6 }
        }
        assertEquals("thiếu event" to listOf(false, true), failure.message to seen)
        assertTrue(operator.ready(REPLUGGED) != null, "đã yêu cầu cắm lại")
    }

    /** API chưa đổi trạng thái thì không kiểm thêm. Thiếu xác nhận không che lỗi thật của phần kiểm thêm. */
    @Test
    fun extraCheckRunsOnlyAfterTheApiChanged() {
        val seen = mutableListOf<Boolean>()
        val operator = Operator(root) { label, waited -> if (label == REPLUGGED && waited > 0.2) now() else null }
        val failure = assertThrows(AssertionError::class.java) {
            verify(operator, Duration.ofSeconds(1), onChange = { seen += it; throw AssertionError("sai Alert") }) { online, waited -> online && waited > 0.6 }
        }
        assertEquals("sai Alert" to listOf(true), failure.message to seen)
    }

    /** Mất hình có hạn và số bước riêng, tính từ giờ đổi luồng. */
    @Test
    fun pictureLossHasItsOwnLimitAndSteps() {
        config.set(SIGNAL_LOSS to "1")
        val operator = Operator(root) { _, waited -> if (waited > 0.2) now() else null }
        val late = assertThrows(AssertionError::class.java) {
            verify(operator, outage = CameraOutage.blackPicture()) { online, waited -> waited > if (online) 0.6 else 3.0 }
        }
        assertTrue(late.message.orEmpty().startsWith("Bước 3: API chưa trả Offline trong 1 giây"), late.message)
        assertEquals(listOf(true, true, false), listOf(PICTURE_LOST, PICTURE_BACK, UNPLUGGED).map { operator.ready(it) != null })
        assertTrue(Files.readAllLines(operator.ready(PICTURE_LOST) ?: root).any { "giữ kết nối RTSP" in it }, "tệp ready nhắc giữ kết nối RTSP")
    }

    @Test
    fun pictureThatDoesNotComeBackIsReportedAtItsOwnStep() {
        config.set(SIGNAL_LOSS to "2")
        val operator = Operator(root) { label, waited -> if (label == PICTURE_LOST && waited > 0.2) now() else null }
        assertBlocked("Bước 6", "chưa có xác nhận luồng đã có hình") {
            verify(operator, Duration.ofSeconds(1), outage = CameraOutage.blackPicture()) { online, waited -> !online && waited > 0.6 }
        }
    }

    @Test
    fun pictureRecoveryUsesSameDeadlineForApiAndPage() {
        config.set(SIGNAL_LOSS to "2", RECONNECT to "1")
        val operator = Operator(root) { _, waited -> if (waited > 0.2) now() else null }
        val failure = assertThrows(AssertionError::class.java) {
            verify(operator, outage = CameraOutage.blackPicture(), uiMatches = { online ->
                val ready = operator.ready(PICTURE_BACK)
                !online || ready != null && operator.secondsSince(ready) > 1.35
            }) { _, waited -> waited > 0.55 }
        }
        assertTrue(failure.message.orEmpty().startsWith("Bước 7: giao diện chưa chuyển Online"), failure.message)
    }

    @Test
    fun unusableTimeKeyStopsBeforeAnyRequest() {
        config.set(SIGNAL_LOSS to "0", RECONNECT to "2")
        assertBlocked("Bước 3", SIGNAL_LOSS) { CameraOutage.blackPicture() }
        config.set(SIGNAL_LOSS to "2", RECONNECT to "0")
        assertBlocked("Bước 7", RECONNECT) { CameraOutage.blackPicture() }
        assertBlocked("Bước 6", RECONNECT) { CameraOutage.cable() }
    }

    /** Thao tác lúc 0,2 giây, ghi đúng giờ đó nhưng tệp tới sau hạn. */
    private fun lateOperator(): Operator {
        val acted = mutableMapOf<String, String>()
        return Operator(root) { label, waited ->
            if (waited > 0.2) acted.getOrPut(label, ::now)
            acted[label]?.takeIf { waited > 3.3 }
        }
    }

    @Test
    fun oneFailedReadIsIgnored() {
        val operator = Operator(root) { _, waited -> if (waited > 0.2) now() else null }
        val reads = mutableMapOf<Boolean, Int>()
        assertPasses {
            verify(operator) { online, waited ->
                if (reads.merge(online, 1, Int::plus) == 3) throw AssertionError("API trả 500")
                waited > 1.2
            }
        }
        assertTrue(reads.values.all { it > 5 }, "đọc tiếp đúng nhịp sau lần lỗi: $reads")
    }

    /** API hỏng tới hết hạn thì báo đúng lỗi đó, sau khi đã chờ người thao tác xong. */
    @Test
    fun lastingApiErrorIsReported() {
        val operator = Operator(root) { _, waited -> if (waited > 0.2) now() else null }
        val failure = assertThrows(AssertionError::class.java) {
            verify(operator) { online, waited ->
                if (online && waited > 0.4) throw AssertionError("API trả 500")
                !online && waited > 0.6
            }
        }
        assertEquals("API trả 500", failure.message)
    }

    /** [reached] cho biết API đã trả trạng thái chờ hay chưa, theo số giây từ lúc gửi yêu cầu của phần đó. */
    private fun verify(
        operator: Operator, confirmLimit: Duration = Duration.ofSeconds(5), pollMs: Long = 50, onChange: (Boolean) -> Unit = {},
        outage: CameraOutage = CameraOutage.cable(), uiMatches: (Boolean) -> Boolean = { true }, reached: (Boolean, Double) -> Boolean,
    ) = withMarkup("<main>Camera</main>") {
        val recovery = CameraRecovery(DeleteControlsPage(it), InstallationCheckpoints(root, "OFFLINE"), listOf("CAM-01"), LOG, pollMs, confirmLimit, outage)
        operator.during {
            recovery.verify({ online ->
                val ready = operator.ready((if (online) outage.restore else outage.lose).label)
                ready != null && reached(online, operator.secondsSince(ready))
            }, uiMatches, onChange = onChange)
        }
    }

    /** Blocked trong bài offline chỉ hiện là Skipped nên phải đổi thành Fail. */
    private fun assertPasses(action: () -> Unit) = assertDoesNotThrow { action() }

    private fun assertBlocked(vararg parts: String, action: () -> Unit) {
        val stopped = assertThrows(TestAbortedException::class.java) { action() }
        assertTrue(parts.all { it in stopped.message.orEmpty() }, stopped.message)
    }

    private fun now(): String = Instant.now().toString()

    private companion object {
        const val UNPLUGGED = "camera-disconnected"
        const val REPLUGGED = "camera-reconnected"
        const val PICTURE_LOST = "picture-lost"
        const val PICTURE_BACK = "picture-restored"
        const val RECONNECT = "SF_CAMERA_RECONNECT_SECONDS"
        const val SIGNAL_LOSS = "SF_CAMERA_SIGNAL_LOSS_SECONDS"
        val REQUESTS = listOf(UNPLUGGED, REPLUGGED, PICTURE_LOST, PICTURE_BACK)
        val LOG = LoggerFactory.getLogger(CameraRecoveryOfflineTest::class.java)
    }
}
