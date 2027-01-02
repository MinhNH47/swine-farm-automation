package com.nextrobotics.swinefarm.tests.support

import org.slf4j.Logger
import com.nextrobotics.swinefarm.core.base.BasePage

/** Lệnh đổi trạng thái: [state] là trạng thái sau lệnh, [limitMs] là thời gian tối đa để API đổi sang trạng thái đó. */
internal class SentCommand(val state: String, val limitMs: Long)

private const val READ_LIMIT_MS = 10_000L

/**
 * Trả một đối tượng dùng chung về trạng thái của [wanted] và chờ API xác nhận; null khi đã về, ngược lại là lý do.
 * Lệnh đang xử lý vẫn trả trạng thái cũ (PB-062) nên trước hết chờ lệnh cuối của ca ([last]) có kết quả, sau đó mới so và gọi [send].
 * [read] trả null hoặc ném lỗi khi chưa đọc được, lần sau đọc lại: một lần đọc hỏng mà bỏ dở thì dữ liệu dùng chung không được trả về.
 * [poll] gọi điều kiện nhiều lần, trả false khi hết số mili giây mà điều kiện chưa đúng.
 */
internal fun restoreState(
    wanted: SentCommand, last: SentCommand?, read: () -> String?, poll: (Long, () -> Boolean) -> Boolean, send: () -> Unit,
): String? {
    var problem: Throwable? = null
    fun state(): String? = runCatching(read).onFailure { problem = it }.getOrNull()
    val settled = last == null || poll(last.limitMs) { state() == last.state }
    var current: String? = null
    if (!poll(READ_LIMIT_MS) { state().also { current = it } != null }) return listOfNotNull("chưa đọc được trạng thái", problem?.message).joinToString(": ")
    if (current == wanted.state) {
        return if (settled) null else "đang là ${wanted.state} nhưng lệnh cuối (${last.state}) chưa có kết quả, trạng thái có thể còn đổi"
    }
    send()
    return if (poll(wanted.limitMs) { state() == wanted.state }) null else "chưa về ${wanted.state} sau ${wanted.limitMs / 1000} giây"
}

/**
 * Chạy [restore] tối đa [times] lần, lần cuối ném lỗi. Chỉ dùng khi [restore] đọc lại trạng thái trước mỗi lần ghi,
 * nếu không thì lần sau có thể ghi đè lên kết quả của lần trước.
 */
internal fun retryRestore(times: Int, log: Logger, restore: () -> Unit) {
    repeat(times - 1) {
        val problem = runCatching(restore).exceptionOrNull() ?: return
        log.warn("Trả lại chưa xong, làm lại: {}", problem.message)
    }
    restore()
}

/** Xác nhận dữ liệu giữ nguyên suốt cửa sổ theo dõi, kể cả khi lần đọc đầu chưa rõ. */
internal fun restorationStays(view: BasePage, windowMs: Long, restored: () -> Boolean?): Boolean {
    var confirmed = false
    val changed = view.waitUntil(windowMs) {
        val state = restored()
        if (state == true) confirmed = true
        state == false
    }
    return confirmed && !changed
}
