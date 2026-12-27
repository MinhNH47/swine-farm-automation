package com.nextrobotics.swinefarm.tests.edge

internal data class PpeState(val startedAt: String, val status: String)

/**
 * Nhớ các lần chạy của dịch vụ đã bị thao tác của TC làm dừng. API có thể báo đang chạy chậm hơn thực tế,
 * nên sau khi đã đổi thì chỉ tính là trả lại xong khi API báo đang chạy ở một lần chạy khác.
 */
internal class ServiceKeeper(private val running: String, private val read: () -> PpeState?) {
    private val ended = mutableSetOf<String>()

    /** Gọi khi thao tác có thể đã làm dừng lần chạy [before]. */
    fun changed(before: PpeState) {
        ended += before.startedAt
    }

    fun restored(): Boolean = read()?.let { it.status == running && it.startedAt !in ended } == true

    /** [after] null khi không đọc được trạng thái sau request. */
    class Refusal(val status: Int, before: PpeState, val after: PpeState?) {
        val restarted: Boolean = after != null && after != before
    }

    /**
     * Gửi request khởi động lại mà API phải từ chối bằng 4xx, rồi theo dõi đủ lâu để thấy nếu dịch vụ vẫn khởi động lại.
     * Dịch vụ chưa chạy hoặc chưa đọc được trạng thái thì không gửi, trả null. [wait] chờ tối đa số mili giây đã cho.
     */
    fun sendRefused(wait: (Long, () -> Boolean) -> Boolean, send: () -> Int): Refusal? {
        if (!wait(START_LIMIT, ::restored)) return null
        val before = read() ?: return null
        var refusal: Refusal? = null
        try {
            val status = send()
            wait(NO_RESTART_WINDOW) { read().let { it != null && it != before } }
            var after: PpeState? = null
            wait(READ_LIMIT) { read().also { after = it } != null }
            return Refusal(status, before, after).also { refusal = it }
        } finally {
            // Request lỗi giữa chừng vẫn có thể đã được nhận
            if (refusal.let { it == null || it.status !in 400..499 || it.restarted }) changed(before)
        }
    }

    companion object {
        const val START_LIMIT = 60_000L

        /** docker restart chờ tiến trình cũ dừng tối đa 10 giây, nên theo dõi lâu hơn thế. */
        private const val NO_RESTART_WINDOW = 20_000L
        private const val READ_LIMIT = 5_000L
    }
}
