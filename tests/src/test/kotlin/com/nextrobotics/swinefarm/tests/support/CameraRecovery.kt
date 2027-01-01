package com.nextrobotics.swinefarm.tests.support

import com.nextrobotics.swinefarm.api.spec.CameraListSpec
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.base.BasePage
import com.nextrobotics.swinefarm.core.config.EnvConfig
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.assertNotNull
import org.opentest4j.TestAbortedException
import org.slf4j.Logger
import java.nio.file.Files
import java.nio.file.Path
import java.time.Duration
import java.time.Instant
import java.util.concurrent.TimeUnit

private const val CHECKPOINTS_KEY = "SF_CAMERA_CHECKPOINTS"
private const val RECONNECT_KEY = "SF_CAMERA_RECONNECT_SECONDS"
private const val SIGNAL_LOSS_KEY = "SF_CAMERA_SIGNAL_LOSS_SECONDS"
private const val API_ONLINE = "online"
private const val API_OFFLINE = "offline"

/** Camera mất kết nối phải chuyển Offline trong thời gian này. */
internal val CAMERA_OFFLINE_LIMIT: Duration = Duration.ofSeconds(60)

/** Thời gian tối đa để camera có mạng lại tự kết nối, dev cung cấp theo giây. Gọi trước khi ngắt camera; thiếu thì Blocked tại [step]. */
internal fun cameraReconnectLimit(step: Int): Duration = secondsOf(RECONNECT_KEY, step)

private fun secondsOf(key: String, step: Int): Duration {
    val seconds = EnvConfig.optional(key) ?: blockedAt(step, "cần dev cung cấp $key")
    return Duration.ofSeconds(seconds.toLongOrNull()?.takeIf { it > 0 } ?: blockedAt(step, "$key cần là số giây lớn hơn 0"))
}

/** Thư mục trao đổi với người thao tác camera; thiếu hoặc không phải thư mục thì Blocked tại [step]. */
internal fun cameraCheckpoints(testId: String, step: Int): InstallationCheckpoints {
    val root = EnvConfig.optional(CHECKPOINTS_KEY)?.let(Path::of)?.takeIf { Files.isDirectory(it) }
    return InstallationCheckpoints(root ?: blockedAt(step, "cần $CHECKPOINTS_KEY là thư mục có sẵn để nhận xác nhận thao tác"), testId)
}

/**
 * API cho biết camera [id] đã Online (hoặc Offline khi [online] là false) hay chưa, ở bước [step]. Không đọc được, thiếu camera hoặc
 * trạng thái lạ thì ném lỗi: trả false trong các trường hợp đó sẽ bị tính là camera còn trạng thái cũ và thành Fail sai.
 */
internal fun cameraReached(online: Boolean, id: String, step: Int, result: ApiResult): Boolean {
    assertEquals(200, result.status, "Bước $step: GET /api/cameras")
    val camera = CameraListSpec.managementCamera(result, id)
    assertNotNull(camera, "Bước $step: API cần có đúng một camera $id")
    val status = camera.cameraStatus?.lowercase()
    assertTrue(status == API_ONLINE || status == API_OFFLINE, "Bước $step: cameraStatus phải là online hoặc offline, đang là $status")
    return (status == API_ONLINE) == online
}

/** Ném lỗi thật trước, Blocked sau, để việc thiếu xác nhận không che lỗi đã thấy ở phần khác. */
internal fun throwFailureFirst(problems: List<Throwable>) {
    val first = problems.firstOrNull { it !is TestAbortedException } ?: problems.firstOrNull() ?: return
    problems.filter { it !== first }.forEach(first::addSuppressed)
    throw first
}

/**
 * Một việc nhờ người thao tác camera ở bước [step]: tệp [label], nội dung [instructions]. API phải đổi trạng thái ở bước [apiStep] trong [limit],
 * giao diện theo kịp ở bước [pageStep] trong [pageLimit]. [missing] là lý do Blocked khi không có xác nhận.
 */
internal class CameraAct(
    val label: String, val step: Int, val apiStep: Int, val pageStep: Int, val limit: Duration, val pageLimit: Duration,
    val missing: String, val instructions: List<String>, val pageFromAction: Boolean = false,
)

/** Cách làm camera mất rồi trở lại. Thiếu khóa thời gian thì Blocked ngay lúc tạo, trước khi nhờ thao tác. */
internal class CameraOutage private constructor(val lose: CameraAct, val restore: CameraAct) {
    companion object {
        private const val WRITE_TIME = "không ghi giờ lúc tạo tệp confirmed."
        private val PAGE_LIMIT = Duration.ofSeconds(5)

        /** Rút rồi cắm lại dây mạng. Số bước theo TCCAM_015 và TCWALL_014. */
        fun cable(): CameraOutage {
            val note = listOf("Ghi giờ đúng lúc rút hoặc cắm dây, $WRITE_TIME")
            return CameraOutage(
                CameraAct("camera-disconnected", 2, 3, 4, CAMERA_OFFLINE_LIMIT, PAGE_LIMIT, "chưa có xác nhận đã rút dây mạng của camera", note),
                CameraAct("camera-reconnected", 5, 6, 7, cameraReconnectLimit(6), PAGE_LIMIT,
                    "chưa có xác nhận đã cắm lại dây mạng, camera có thể còn mất kết nối", note),
            )
        }

        /**
         * Luồng chuyển sang hình đen rồi có hình lại, kết nối RTSP vẫn giữ. Số bước theo TCWALL_016.
         * Bước 7 áp cùng hạn kết nối lại cho API và Camera Wall, tính từ lúc trả luồng.
         */
        fun pig(reconnect: Duration, power: Boolean): CameraOutage {
            val action = if (power) "Tắt hoặc bật nguồn" else "Rút hoặc cắm lại dây mạng"
            val note = listOf("$action, ghi giờ đúng lúc thao tác, $WRITE_TIME")
            return CameraOutage(
                CameraAct("pig-camera-offline", 2, 2, 2, CAMERA_OFFLINE_LIMIT, CAMERA_OFFLINE_LIMIT, "cần xác nhận đã ngắt camera", note, pageFromAction = true),
                CameraAct("pig-camera-online", 6, 6, 6, reconnect, reconnect, "cần xác nhận đã nối lại camera", note, pageFromAction = true),
            )
        }

        fun blackPicture(): CameraOutage {
            val note = "Ghi giờ đúng lúc đổi luồng, $WRITE_TIME"
            val reconnect = cameraReconnectLimit(7)
            return CameraOutage(
                CameraAct("picture-lost", 2, 3, 4, secondsOf(SIGNAL_LOSS_KEY, 3), PAGE_LIMIT, "chưa có xác nhận đã chuyển sang hình đen và kết nối RTSP vẫn giữ",
                    listOf("Chuyển luồng sang hình đen, giữ kết nối RTSP. Chỉ tạo tệp confirmed khi đã kiểm kết nối RTSP vẫn giữ.", note)),
                CameraAct("picture-restored", 6, 7, 7, reconnect, reconnect,
                    "chưa có xác nhận luồng đã có hình, camera có thể còn hình đen", listOf("Trả lại hình. Chỉ tạo tệp confirmed khi luồng đã có hình.", note), pageFromAction = true),
            )
        }
    }
}

/**
 * Người thao tác làm camera [details] mất rồi trở lại theo [outage]. API phải đổi trạng thái đúng hạn tính từ lúc thao tác,
 * giao diện theo kịp trong hạn riêng và không tải lại trang.
 * API được đọc mỗi [pollMs] ngay từ lúc gửi yêu cầu, không đợi xác nhận, để biết camera đổi trạng thái trước hay sau giờ được ghi.
 * Camera đổi trạng thái trong khoảng giữa hai lần đọc liền nhau. Khoảng đó chứa giờ thao tác hoặc chứa lúc hết hạn thì không đo được, Blocked.
 */
internal class CameraRecovery(
    private val view: BasePage, private val checkpoints: InstallationCheckpoints, private val details: List<String>, private val log: Logger,
    private val pollMs: Long = 500, private val confirmLimit: Duration = Duration.ofMinutes(10), private val outage: CameraOutage = CameraOutage.cable(),
) {
    /**
     * [apiMatches], [uiMatches] nhận true khi chờ Online, false khi chờ Offline. Đã yêu cầu ngắt thì luôn yêu cầu trả lại, kể cả khi chưa có xác nhận ngắt.
     * [onChange] kiểm phần còn lại của ca ở mỗi lần API đổi trạng thái: chạy sau khi đo xong giao diện nên không làm sai mốc đó,
     * và vẫn chạy khi giao diện chưa đạt. API không đổi trạng thái thì không gọi.
     */
    fun verify(
        apiMatches: (Boolean) -> Boolean,
        uiMatches: (Boolean) -> Boolean,
        observePicture: () -> Unit = {},
        verifyPicture: (Instant) -> Unit = {},
        onChange: (Boolean) -> Unit = {},
    ) {
        val document = view.documentIdentity()
        fun follow(act: CameraAct, online: Boolean) = runCatching {
            var pageUpdatedAt: Instant? = null
            follow(act, stateName(online), { apiMatches(online) }, if (online) observePicture else ({}), { since ->
                val observed = pageUpdatedAt
                if (act.pageFromAction && observed != null) {
                    assertTrue(observed <= since + act.pageLimit,
                        "Bước ${act.pageStep}: giao diện chưa chuyển ${stateName(online)} trong ${act.pageLimit.seconds} giây từ thao tác")
                }
                if (online) verifyPicture(since)
            }, {
                val observedAt = System.nanoTime()
                val updated = view.waitUntil(act.pageLimit.toMillis()) {
                    if (online) observePicture()
                    uiMatches(online)
                }
                if (updated) pageUpdatedAt = Instant.now()
                log.info("Bước {}: giao diện theo API sau {} ms, đạt {}", act.pageStep,
                    TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - observedAt), updated)
                val reference = if (act.pageFromAction) "từ thao tác" else "từ khi API đổi"
                assertTrue(updated,
                    "Bước ${act.pageStep}: giao diện chưa chuyển ${stateName(online)} trong ${act.pageLimit.seconds} giây $reference")
                assertEquals(document, view.documentIdentity(), "Bước ${act.pageStep}: trang không tải lại")
            }, { onChange(online) })
        }.exceptionOrNull()
        throwFailureFirst(listOfNotNull(follow(outage.lose, false), follow(outage.restore, true)))
    }

    private fun stateName(online: Boolean) = if (online) "Online" else "Offline"

    private fun follow(
        act: CameraAct, state: String, matches: () -> Boolean, observePicture: () -> Unit, verifyPicture: (Instant) -> Unit,
        vararg checks: () -> Unit,
    ) {
        val request = checkpoints.request(act.label, details + act.instructions +
            "Đồng bộ đồng hồ thao tác với máy chạy test theo mốc giờ UTC ở dòng đầu tệp ready trước khi thực hiện.")
        log.info("Bước {}: chờ xác nhận thao tác {}", act.step, request.label)
        val giveUp = System.nanoTime() + confirmLimit.toNanos()
        val watch = ApiWatch(matches)
        var confirmed: Instant? = null
        fun hasConfirmation(): Boolean {
            confirmed = confirmed ?: checkpoints.confirmation(request)
            return confirmed != null
        }
        view.waitUntil(confirmLimit.toMillis()) {
            observePicture()
            watch.observe() || hasConfirmation()
        }
        var pageProblems = emptyList<Throwable>()
        fun checkPageOnce() {
            // Đo thời gian của giao diện ngay khi API đổi, dù xác nhận tới sau.
            if (watch.changedAt != null) pageProblems = checks.mapNotNull { runCatching(it).exceptionOrNull() }
        }
        checkPageOnce()
        if (!hasConfirmation()) view.waitUntil(millisUntil(giveUp)) {
            observePicture()
            hasConfirmation()
        }
        val since = confirmed
        if (since != null && watch.changedAt == null) {
            watchUntil(since + act.limit, watch, observePicture)
            checkPageOnce()
        }
        val timing = runCatching { checkTime(act, state, since, watch) }.exceptionOrNull()
        val picture = if (since == null) null else runCatching { verifyPicture(since) }.exceptionOrNull()
        throwFailureFirst(listOfNotNull(timing, picture) + pageProblems)
    }

    private fun watchUntil(deadline: Instant, watch: ApiWatch, observePicture: () -> Unit) {
        fun observe(): Boolean {
            observePicture()
            return watch.observe()
        }
        val budget = Duration.between(Instant.now(), deadline).toMillis()
        if (budget > 0 && !view.waitUntil(budget, ::observe)) watch.read(deadline)
        // Lần đọc lúc hết hạn gặp lỗi, hoặc xác nhận tới sau hạn: đọc thêm vài nhịp để biết API đang trả gì.
        view.waitUntil(pollMs * EXTRA_READS) { observe() || watch.isOldAt(deadline) }
    }

    /** Thời gian thực tế ghi vào log để điền Actual result. */
    private fun checkTime(act: CameraAct, state: String, since: Instant?, watch: ApiWatch) {
        val changed = watch.changedAt
        val old = watch.oldAt
        if (since == null) {
            if (changed == null && old == null) watch.failure?.let { throw it }
            blockedAt(act.step, act.missing)
        }
        if (changed == null) watch.failure?.let { throw it }
        val deadline = since + act.limit
        if (changed != null && (old == null || since > old)) {
            blockedAt(act.apiStep, "giờ thao tác được ghi muộn hơn lần cuối API còn trạng thái cũ, hoặc camera đổi trạng thái ngay sau thao tác. " +
                "Không đo được thời gian chuyển $state, hãy chạy lại")
        }
        assertTrue(changed != null && !watch.isOldAt(deadline), "Bước ${act.apiStep}: API chưa trả $state trong ${act.limit.seconds} giây")
        if (changed == null || changed > deadline) {
            blockedAt(act.apiStep, "API trả $state quanh lúc hết hạn ${act.limit.seconds} giây, không có lần đọc nào đúng lúc đó để kết luận")
        }
        log.info("Bước {}: API trả {} sau {} giây, giới hạn {} giây", act.apiStep, state, Duration.between(since, changed).seconds, act.limit.seconds)
    }

    /**
     * API đổi trạng thái trong khoảng từ [oldAt] tới [changedAt]. Một lần đọc lỗi thì bỏ qua và đọc tiếp;
     * [failure] là lỗi của lần đọc gần nhất, null khi lần đó đọc được.
     */
    private inner class ApiWatch(private val matches: () -> Boolean) {
        /** Lúc bắt đầu lần đọc cuối còn thấy trạng thái cũ. */
        var oldAt: Instant? = null
            private set

        /** Lúc có kết quả của lần đọc đầu tiên thấy trạng thái mới. */
        var changedAt: Instant? = null
            private set
        var failure: Throwable? = null
            private set
        private var next = System.nanoTime()

        /** Đọc khi tới nhịp, trả true khi API đã trả trạng thái mới. */
        fun observe(): Boolean {
            if (changedAt == null && System.nanoTime() >= next) read()
            return changedAt != null
        }

        /**
         * [deadline] là mốc hết hạn của lần đọc lúc hết hạn. Lần đọc đó luôn trễ hơn hạn một chút nên trễ dưới [LATE_READ] thì tính đúng mốc hạn.
         * Bắt đầu hoặc có kết quả trễ hơn thế, ví dụ vì API chậm, thì dùng giờ thật: camera có thể đã đổi trạng thái sau hạn.
         */
        fun read(deadline: Instant? = null) {
            fun counted(time: Instant): Instant = deadline?.takeIf { time < it + LATE_READ } ?: time
            val started = counted(Instant.now())
            runCatching(matches).onSuccess { reached ->
                failure = null
                if (reached) changedAt = counted(Instant.now()) else oldAt = started
            }.onFailure {
                if (failure == null) log.warn("Chưa đọc được trạng thái camera, sẽ đọc lại: {}", it.message)
                failure = it
            }
            next = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(pollMs)
        }

        fun isOldAt(time: Instant): Boolean = oldAt?.let { it >= time } == true
    }

    /** Tối thiểu 1 vì 0 là chờ không giới hạn. */
    private fun millisUntil(deadline: Long): Long = TimeUnit.NANOSECONDS.toMillis(deadline - System.nanoTime()).coerceAtLeast(1)

    private companion object {
        const val EXTRA_READS = 3
        val LATE_READ: Duration = Duration.ofSeconds(1)
    }
}
