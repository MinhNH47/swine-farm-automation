package com.nextrobotics.swinefarm.tests.support

import com.nextrobotics.swinefarm.core.base.BasePage
import com.nextrobotics.swinefarm.core.config.EnvConfig
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.opentest4j.TestAbortedException
import org.slf4j.Logger
import java.nio.file.Files
import java.nio.file.Path
import java.time.Duration
import java.time.Instant
import java.util.concurrent.TimeUnit

private const val CHECKPOINTS_KEY = "SF_CAMERA_CHECKPOINTS"
private const val RECONNECT_KEY = "SF_CAMERA_RECONNECT_SECONDS"

/** Camera mất kết nối phải chuyển Offline trong thời gian này. */
internal val CAMERA_OFFLINE_LIMIT: Duration = Duration.ofSeconds(60)

/** Thời gian tối đa để camera có mạng lại tự kết nối, dev cung cấp theo giây. Gọi trước khi ngắt camera; thiếu thì Blocked tại [step]. */
internal fun cameraReconnectLimit(step: Int): Duration {
    val seconds = EnvConfig.optional(RECONNECT_KEY) ?: blockedAt(step, "cần dev cung cấp $RECONNECT_KEY")
    return Duration.ofSeconds(seconds.toLongOrNull()?.takeIf { it > 0 } ?: blockedAt(step, "$RECONNECT_KEY cần là số giây lớn hơn 0"))
}

/** Thư mục trao đổi với người thao tác camera; thiếu hoặc không phải thư mục thì Blocked tại [step]. */
internal fun cameraCheckpoints(testId: String, step: Int): InstallationCheckpoints {
    val root = EnvConfig.optional(CHECKPOINTS_KEY)?.let(Path::of)?.takeIf { Files.isDirectory(it) }
    return InstallationCheckpoints(root ?: blockedAt(step, "cần $CHECKPOINTS_KEY là thư mục có sẵn để nhận xác nhận thao tác"), testId)
}

/** Ném lỗi thật trước, Blocked sau, để việc thiếu xác nhận không che lỗi đã thấy ở phần khác. */
internal fun throwFailureFirst(problems: List<Throwable>) {
    val first = problems.firstOrNull { it !is TestAbortedException } ?: problems.firstOrNull() ?: return
    problems.filter { it !== first }.forEach(first::addSuppressed)
    throw first
}

/**
 * Người thao tác rút rồi cắm lại dây mạng của camera [details]. API phải đổi trạng thái đúng hạn tính từ lúc thao tác,
 * giao diện theo kịp trong 5 giây và không tải lại trang. Số bước theo TCCAM_015, TCWALL_014: rút ở bước 2, cắm lại ở bước 5.
 * API được đọc mỗi [pollMs] ngay từ lúc gửi yêu cầu, không đợi xác nhận, để biết camera đổi trạng thái trước hay sau giờ được ghi.
 * Camera đổi trạng thái trong khoảng giữa hai lần đọc liền nhau. Khoảng đó chứa giờ thao tác hoặc chứa lúc hết hạn thì không đo được, Blocked.
 */
internal class CameraRecovery(
    private val view: BasePage, private val checkpoints: InstallationCheckpoints, private val details: List<String>, private val log: Logger,
    private val pollMs: Long = 2_000, private val confirmLimit: Duration = Duration.ofMinutes(10),
) {
    private val reconnectLimit = cameraReconnectLimit(6)

    /** Một lần rút hoặc cắm dây: thao tác ở bước [step], API đổi ở bước sau đó, giao diện đổi ở bước kế tiếp. */
    private class Phase(val online: Boolean, val label: String, val step: Int, val limit: Duration, val missing: String) {
        val state = if (online) "Online" else "Offline"
    }

    /** [apiMatches], [uiMatches] nhận true khi chờ Online, false khi chờ Offline. Đã yêu cầu rút dây thì luôn yêu cầu cắm lại, kể cả khi chưa có xác nhận rút. */
    fun verify(apiMatches: (Boolean) -> Boolean, uiMatches: (Boolean) -> Boolean) {
        val document = view.documentIdentity()
        fun follow(phase: Phase) = runCatching {
            follow(phase, { apiMatches(phase.online) }) {
                assertTrue(view.waitUntil(UI_LIMIT_MS) { uiMatches(phase.online) },
                    "Bước ${phase.step + 2}: giao diện chưa chuyển ${phase.state} trong 5 giây từ khi API đổi")
                assertEquals(document, view.documentIdentity(), "Bước ${phase.step + 2}: trang không tải lại")
            }
        }.exceptionOrNull()
        val unplugged = follow(Phase(false, "camera-disconnected", 2, CAMERA_OFFLINE_LIMIT, "chưa có xác nhận đã rút dây mạng của camera"))
        val plugged = follow(Phase(true, "camera-reconnected", 5, reconnectLimit, "chưa có xác nhận đã cắm lại dây mạng, camera có thể còn mất kết nối"))
        throwFailureFirst(listOfNotNull(unplugged, plugged))
    }

    private fun follow(phase: Phase, matches: () -> Boolean, checkPage: () -> Unit) {
        val request = checkpoints.request(phase.label, details + WRITE_TIME)
        log.info("Bước {}: chờ xác nhận thao tác {}", phase.step, request.label)
        val giveUp = System.nanoTime() + confirmLimit.toNanos()
        val watch = ApiWatch(matches)
        var confirmed: Instant? = null
        fun hasConfirmation(): Boolean {
            confirmed = confirmed ?: checkpoints.confirmation(request)
            return confirmed != null
        }
        view.waitUntil(confirmLimit.toMillis()) { watch.observe() || hasConfirmation() }
        var pageProblem: Throwable? = null
        fun checkPageOnce() {
            // Đo 5 giây của giao diện ngay khi API đổi, dù xác nhận tới sau.
            if (watch.changedAt != null) pageProblem = runCatching(checkPage).exceptionOrNull()
        }
        checkPageOnce()
        if (!hasConfirmation()) view.waitUntil(millisUntil(giveUp)) { hasConfirmation() }
        val since = confirmed
        if (since != null && watch.changedAt == null) {
            watchUntil(since + phase.limit, watch)
            checkPageOnce()
        }
        throwFailureFirst(listOfNotNull(runCatching { checkTime(phase, since, watch) }.exceptionOrNull(), pageProblem))
    }

    private fun watchUntil(deadline: Instant, watch: ApiWatch) {
        val budget = Duration.between(Instant.now(), deadline).toMillis()
        if (budget > 0 && !view.waitUntil(budget) { watch.observe() }) watch.read(deadline)
        // Lần đọc lúc hết hạn gặp lỗi, hoặc xác nhận tới sau hạn: đọc thêm vài nhịp để biết API đang trả gì.
        view.waitUntil(pollMs * EXTRA_READS) { watch.observe() || watch.isOldAt(deadline) }
    }

    /** Thời gian thực tế ghi vào log để điền Actual result. */
    private fun checkTime(phase: Phase, since: Instant?, watch: ApiWatch) {
        val changed = watch.changedAt
        val old = watch.oldAt
        if (since == null) {
            if (changed == null && old == null) watch.failure?.let { throw it }
            blockedAt(phase.step, phase.missing)
        }
        if (changed == null) watch.failure?.let { throw it }
        val deadline = since + phase.limit
        if (changed != null && (old == null || since > old)) {
            blockedAt(phase.step + 1, "giờ thao tác được ghi muộn hơn lần cuối API còn trạng thái cũ, không đo được thời gian chuyển ${phase.state}")
        }
        assertTrue(changed != null && !watch.isOldAt(deadline), "Bước ${phase.step + 1}: API chưa trả ${phase.state} trong ${phase.limit.seconds} giây")
        if (changed == null || changed > deadline) {
            blockedAt(phase.step + 1, "API trả ${phase.state} quanh lúc hết hạn ${phase.limit.seconds} giây, không có lần đọc nào đúng lúc đó để kết luận")
        }
        log.info("Bước {}: API trả {} sau {} giây, giới hạn {} giây", phase.step + 1, phase.state, Duration.between(since, changed).seconds, phase.limit.seconds)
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

        /** [countedAs] là mốc tính cho lần đọc lúc hết hạn, vì lần đọc đó luôn bắt đầu trễ hơn hạn một chút. */
        fun read(countedAs: Instant? = null) {
            val started = countedAs ?: Instant.now()
            runCatching(matches).onSuccess { reached ->
                failure = null
                if (reached) changedAt = countedAs ?: Instant.now() else oldAt = started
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
        const val UI_LIMIT_MS = 5_000L
        const val EXTRA_READS = 3
        const val WRITE_TIME = "Ghi giờ đúng lúc rút hoặc cắm dây, không ghi giờ lúc tạo tệp confirmed."
    }
}
