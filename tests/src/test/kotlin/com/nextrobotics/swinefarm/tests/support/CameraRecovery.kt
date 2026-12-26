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
 */
internal class CameraRecovery(
    private val view: BasePage, private val checkpoints: InstallationCheckpoints, private val details: List<String>, private val log: Logger,
    private val pollMs: Long = 5_000, private val confirmLimit: Duration = Duration.ofMinutes(10),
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
            val budget = Duration.between(Instant.now(), since + phase.limit).toMillis()
            if (budget > 0) view.waitUntil(budget) { watch.observe() || watch.failure != null }
            checkPageOnce()
        }
        throwFailureFirst(listOfNotNull(runCatching { checkTime(phase, since, watch) }.exceptionOrNull(), pageProblem))
    }

    /** Thời gian thực tế ghi vào log để điền Actual result. */
    private fun checkTime(phase: Phase, since: Instant?, watch: ApiWatch) {
        watch.failure?.let { throw it }
        if (since == null) blockedAt(phase.step, phase.missing)
        val changed = watch.changedAt
        if (changed != null && changed < since) {
            blockedAt(phase.step + 1, "giờ thao tác được ghi muộn hơn lúc API đã trả ${phase.state} nên không đo được thời gian")
        }
        val took = changed?.let { Duration.between(since, it) }
        assertTrue(took != null && took <= phase.limit, "Bước ${phase.step + 1}: API chưa trả ${phase.state} trong ${phase.limit.seconds} giây")
        log.info("Bước {}: API trả {} sau {} giây, giới hạn {} giây", phase.step + 1, phase.state, took?.seconds, phase.limit.seconds)
    }

    /** Lần đầu API trả trạng thái mới. Lỗi khi đọc API được giữ lại để vẫn chờ người thao tác xong rồi mới báo. */
    private inner class ApiWatch(private val matches: () -> Boolean) {
        var changedAt: Instant? = null
            private set
        var failure: Throwable? = null
            private set
        private var next = System.nanoTime()

        /** true khi API đã trả trạng thái mới. */
        fun observe(): Boolean {
            if (changedAt == null && failure == null && System.nanoTime() >= next) {
                runCatching(matches).onSuccess { if (it) changedAt = Instant.now() }.onFailure { failure = it }
                next = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(pollMs)
            }
            return changedAt != null
        }
    }

    /** Tối thiểu 1 vì 0 là chờ không giới hạn. */
    private fun millisUntil(deadline: Long): Long = TimeUnit.NANOSECONDS.toMillis(deadline - System.nanoTime()).coerceAtLeast(1)

    private companion object {
        const val UI_LIMIT_MS = 5_000L
        const val WRITE_TIME = "Ghi giờ đúng lúc rút hoặc cắm dây, không ghi giờ lúc tạo tệp confirmed."
    }
}
