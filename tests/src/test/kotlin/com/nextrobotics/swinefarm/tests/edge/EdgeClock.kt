package com.nextrobotics.swinefarm.tests.edge

import java.io.BufferedReader
import java.io.Writer
import java.time.Duration
import java.time.Instant
import java.util.Locale

/** Đồng hồ máy Edge so với máy test; [ahead] dương là máy Edge chạy nhanh hơn. */
internal class ClockOffset(private val ahead: Duration) {
    fun toLocal(edge: Instant): Instant = edge - ahead
    fun toEdge(local: Instant): Instant = local + ahead

    override fun toString(): String = "máy Edge lệch %+.1f giây".format(Locale.ROOT, ahead.toMillis() / 1_000.0)

    companion object {
        val NONE = ClockOffset(Duration.ZERO)

        /** Máy Edge đọc giờ ở giữa lúc hỏi và lúc nhận, nên trả lời trong 1 giây thì sai số tối đa nửa giây. */
        private val MAX_DELAY = Duration.ofSeconds(1)

        /** [edge] là giờ máy Edge đọc trong khoảng từ [asked] tới [answered]; null khi khoảng đó quá dài. */
        fun between(asked: Instant, edge: Instant, answered: Instant): ClockOffset? {
            val delay = Duration.between(asked, answered)
            return if (delay > MAX_DELAY) null else ClockOffset(Duration.between(asked + delay.dividedBy(2), edge))
        }

        /**
         * Hỏi giờ qua kết nối đã mở: máy kia gửi tên máy, chờ một dòng trống rồi mới gửi giờ (mili giây từ 1970).
         * Nhờ vậy thời gian mở kết nối không tính vào phép đo. null khi sai [host] hoặc không đọc được giờ.
         */
        fun ask(lines: BufferedReader, send: Writer, host: String, now: () -> Instant = Instant::now): ClockOffset? {
            if (host.isEmpty() || lines.readLine()?.trim() != host) return null
            val asked = now()
            send.write("\n")
            send.flush()
            val edge = lines.readLine()?.trim()?.toLongOrNull() ?: return null
            return between(asked, Instant.ofEpochMilli(edge), now())
        }
    }
}
