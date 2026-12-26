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
 */
internal class CameraRecovery(
    private val view: BasePage, private val checkpoints: InstallationCheckpoints, private val details: List<String>, private val log: Logger,
) {
    private val reconnectLimit = cameraReconnectLimit(6)

    /** [apiMatches], [uiMatches] nhận true khi chờ Online, false khi chờ Offline. Đã rút dây thì luôn yêu cầu cắm lại, kể cả khi phần Offline lỗi. */
    fun verify(apiMatches: (Boolean) -> Boolean, uiMatches: (Boolean) -> Boolean) {
        val document = view.documentIdentity()
        fun phase(online: Boolean, since: Instant, limit: Duration) {
            val step = if (online) 6 else 3
            val state = if (online) "Online" else "Offline"
            awaitApi(step, state, since, limit) { apiMatches(online) }
            assertTrue(view.waitUntil(UI_LIMIT_MS) { uiMatches(online) }, "Bước ${step + 1}: giao diện chưa chuyển $state trong 5 giây từ khi API đổi")
            assertEquals(document, view.documentIdentity(), "Bước ${step + 1}: trang không tải lại")
        }
        val unplugged = confirmed("camera-disconnected", 2) ?: blockedAt(2, "chưa có xác nhận đã rút dây mạng của camera")
        throwFailureFirst(listOfNotNull(
            runCatching { phase(online = false, unplugged, CAMERA_OFFLINE_LIMIT) }.exceptionOrNull(),
            runCatching {
                val plugged = confirmed("camera-reconnected", 5) ?: blockedAt(5, "chưa có xác nhận đã cắm lại dây mạng, camera có thể còn mất kết nối")
                phase(online = true, plugged, reconnectLimit)
            }.exceptionOrNull(),
        ))
    }

    private fun confirmed(label: String, step: Int): Instant? {
        val request = checkpoints.request(label, details)
        log.info("Bước {}: chờ xác nhận thao tác {}", step, request.label)
        return checkpoints.await(request)
    }

    /** Hỏi API mỗi 5 giây như Data input; thời gian thực tế ghi vào log để điền Actual result. */
    private fun awaitApi(step: Int, state: String, since: Instant, limit: Duration, matches: () -> Boolean) {
        val budget = Duration.between(Instant.now(), since.plus(limit)).toMillis()
        if (budget <= 0) blockedAt(step, "xác nhận thao tác tới sau ${limit.seconds} giây nên không đo được thời gian camera chuyển $state")
        var nextPoll = System.nanoTime()
        val reached = view.waitUntil(budget) {
            if (System.nanoTime() < nextPoll) return@waitUntil false
            nextPoll = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(POLL_MS)
            matches()
        }
        val took = Duration.between(since, Instant.now())
        assertTrue(reached && took <= limit, "Bước $step: API chưa trả $state trong ${limit.seconds} giây")
        log.info("Bước {}: API trả {} sau {} giây, giới hạn {} giây", step, state, took.seconds, limit.seconds)
    }

    private companion object {
        const val POLL_MS = 5_000L
        const val UI_LIMIT_MS = 5_000L
    }
}
