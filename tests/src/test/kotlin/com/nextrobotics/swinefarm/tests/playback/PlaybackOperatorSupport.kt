package com.nextrobotics.swinefarm.tests.playback

import com.nextrobotics.swinefarm.tests.support.InstallationCheckpoints
import com.nextrobotics.swinefarm.tests.support.SharedCameras
import com.nextrobotics.swinefarm.tests.support.throwFailureFirst
import java.time.Duration
import java.time.Instant

/** Phần dùng chung của các ca có người thao tác camera, máy Edge hoặc tệp video: gửi yêu cầu, chờ xác nhận, trả lại môi trường. */
abstract class PlaybackOperatorSupport : PlaybackTestSupport() {

    internal fun operator(step: Int, leftover: String? = null): OperatorWatch =
        OperatorWatch(playback, OperatorWatch.directory(testId, step, leftover), log)

    internal fun OperatorWatch.answer(request: InstallationCheckpoints.Request): Instant? = follow(request, ACTION_LIMIT)

    /** Camera ở khóa [key] để rút dây, dọn hoặc làm hỏng video; trùng camera của ca khác thì Blocked. */
    protected fun ownCamera(key: String, step: Int): CameraFixture = configuredCamera(key, step).also { camera ->
        SharedCameras.keyOf(camera.id, camera.name, key)?.let { blocked(step, "$key không được trùng camera của $it") }
    }

    /** Giữ trang mở tới [moment], dùng khi chờ một đoạn 30 phút ghi xong. */
    protected fun waitTill(moment: Instant) {
        val remaining = Duration.between(Instant.now(), moment)
        if (remaining > Duration.ZERO) playback.poll(remaining) { null }
    }

    /** Chạy [steps] rồi luôn chạy [restore]. Lỗi thật được báo trước, thiếu xác nhận chỉ thành Blocked khi không còn lỗi nào. */
    protected fun runThenRestore(steps: () -> Unit, restore: () -> Unit) =
        throwFailureFirst(listOf(steps, restore).mapNotNull { runCatching(it).exceptionOrNull() })

    companion object {
        val ACTION_LIMIT: Duration = Duration.ofMinutes(15)
    }
}
