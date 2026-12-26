package com.nextrobotics.swinefarm.tests.support

/** Lệnh đổi trạng thái: [state] là trạng thái sau lệnh, [limitMs] là thời gian tối đa để API đổi sang trạng thái đó. */
internal class SentCommand(val state: String, val limitMs: Long)

private const val READ_LIMIT_MS = 10_000L

/**
 * Trả một đối tượng dùng chung về trạng thái của [wanted] và chờ API xác nhận; null khi đã về, ngược lại là lý do.
 * Lệnh đang xử lý vẫn trả trạng thái cũ (PB-062) nên trước hết chờ lệnh cuối của ca ([last]) có kết quả, sau đó mới so và gọi [send].
 * [read] trả null khi chưa đọc được API. [poll] gọi điều kiện nhiều lần, trả false khi hết số mili giây mà điều kiện chưa đúng.
 */
internal fun restoreState(
    wanted: SentCommand, last: SentCommand?, read: () -> String?, poll: (Long, () -> Boolean) -> Boolean, send: () -> Unit,
): String? {
    val settled = last == null || poll(last.limitMs) { read() == last.state }
    var current: String? = null
    if (!poll(READ_LIMIT_MS) { read().also { current = it } != null }) return "chưa đọc được trạng thái từ API"
    if (current == wanted.state) {
        return if (settled) null else "đang là ${wanted.state} nhưng lệnh cuối (${last.state}) chưa có kết quả, trạng thái có thể còn đổi"
    }
    send()
    return if (poll(wanted.limitMs) { read() == wanted.state }) null else "API chưa về ${wanted.state} sau ${wanted.limitMs / 1000} giây"
}
