package com.nextrobotics.swinefarm.tests.fmon

/**
 * Trả dữ liệu dùng chung về [wanted] và chờ API xác nhận; null khi đã về, ngược lại là lý do.
 * Lệnh đang xử lý vẫn trả trạng thái cũ (PB-062) nên trước hết chờ lệnh cuối của ca có kết quả ([settled]), sau đó mới so và gọi [send].
 * [read] trả null khi chưa đọc được; chưa biết trạng thái thì không ghi đè. [poll] gọi điều kiện tới khi đúng hoặc hết số mili giây.
 */
internal fun <T : Any> putBack(
    wanted: T, limitMs: Long, settled: (T) -> Boolean, same: (T, T) -> Boolean, read: () -> T?, poll: (Long, () -> Boolean) -> Boolean, send: () -> Unit,
): String? {
    fun now(check: (T) -> Boolean): Boolean = read()?.let(check) == true
    val finished = poll(limitMs) { now(settled) }
    if (!poll(READ_LIMIT) { now { true } }) return "chưa đọc được trạng thái"
    if (now { same(wanted, it) }) return if (finished) null else "đang đúng trạng thái đầu nhưng lệnh cuối chưa có kết quả, còn có thể đổi"
    send()
    return if (poll(limitMs) { now { same(wanted, it) } }) null else "chưa về trạng thái đầu sau ${limitMs / 1000} giây"
}

private const val READ_LIMIT = 10_000L
