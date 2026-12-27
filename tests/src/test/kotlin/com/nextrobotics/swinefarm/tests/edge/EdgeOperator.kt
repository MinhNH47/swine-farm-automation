package com.nextrobotics.swinefarm.tests.edge

import com.nextrobotics.swinefarm.core.utils.TimeText
import com.nextrobotics.swinefarm.tests.support.InstallationCheckpoints
import org.slf4j.LoggerFactory
import java.time.Duration
import java.time.Instant
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit

/** Ghi lúc đầu tiên thấy [sign], để vẫn đo được khi tệp xác nhận của người thao tác tới sau. */
internal class FirstSeen(private val sign: () -> Boolean) {
    var at: Instant? = null
        private set

    fun check() {
        if (at == null && sign()) at = Instant.now()
    }
}

/** Ghi lúc đầu tiên [read] trả giá trị khác [before]. Lượt đọc không được (null) không tính là đổi. */
internal class StateWatch(private val before: Any, private val read: () -> Any?) {
    private val pace = Pace()
    var changedAt: Instant? = null
        private set

    fun check() {
        if (changedAt == null && pace.due() && read().let { it != null && it != before }) changedAt = Instant.now()
    }
}

/** Giãn các lượt đọc cách nhau ít nhất [everyMs], vì vòng chờ của trang hỏi lại liên tục. */
internal class Pace(everyMs: Long = 1_000) {
    private val gap = TimeUnit.MILLISECONDS.toNanos(everyMs)
    private var last: Long? = null

    fun due(): Boolean {
        val now = System.nanoTime()
        if (last?.let { now - it < gap } == true) return false
        last = now
        return true
    }
}

internal enum class Timing { IN_TIME, TOO_LATE, UNMEASURED }

/**
 * Một thao tác trên máy Edge: [state] theo dõi trạng thái từ trước lúc nhờ, [shown] là dấu hiệu cần thấy trên web sau đó.
 * [written] là giờ người thao tác ghi, đã đổi sang đồng hồ máy test bằng [clock].
 */
internal class OperatorStep(private val written: Instant, private val clock: ClockOffset, private val state: StateWatch, private val shown: FirstSeen?) {
    private val note = OperatorNote(written) { state.changedAt }

    val shownAt: Instant? get() = shown?.at
    val start: Instant get() = note.start
    val isLate: Boolean get() = note.isLate

    /** Theo đồng hồ máy Edge, để so với giờ máy Edge ghi trên web, trong API và docker. */
    val startOnEdge: Instant get() = clock.toEdge(start)
    val writtenOnEdge: Instant get() = clock.toEdge(written)

    fun check() {
        state.check()
        shown?.check()
    }

    fun timing(limit: Duration): Timing = note.timing(shownAt, limit)

    /** [edgeTime] theo đồng hồ máy Edge không sớm hơn thao tác, tính cả sai số khi đo độ lệch giờ. */
    fun precedes(edgeTime: Instant): Boolean = note.precedes(clock.toLocal(edgeTime))

    /** Các mốc giờ của thao tác, đọc khi bước đo thời gian lỗi. */
    fun marks(): String =
        "giờ ghi ${mark(written)}, API đổi ${mark(state.changedAt)}, web đổi ${mark(shownAt)}, theo đồng hồ máy test, $clock"

    /** [edgeTime] của máy Edge đổi sang đồng hồ máy test, cùng cách ghi với [marks]. */
    fun edgeMark(edgeTime: Instant?): String = mark(edgeTime?.let(clock::toLocal))

    private fun mark(time: Instant?): String = time?.let(CLOCK_MILLIS::format) ?: "chưa thấy"

    private companion object {
        val CLOCK_MILLIS: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss.SSS").withZone(TimeText.VN_ZONE)
    }
}

/** Giờ người thao tác ghi ([written]), đối chiếu với lúc trạng thái bắt đầu đổi ([changed], null khi chưa thấy đổi). */
internal class OperatorNote(private val written: Instant, private val changed: () -> Instant?) {
    /** Mốc tính thời gian. Trạng thái đổi trước giờ ghi thì thao tác đã xảy ra trước đó, nên lấy lúc trạng thái đổi. */
    val start: Instant get() = changed()?.takeIf { it < written } ?: written

    val isLate: Boolean get() = written > start + CLOCK_ERROR

    /** Giờ ghi muộn mà vẫn quá [limit] thì là lỗi thật; còn trong hạn thì chưa kết luận được. [shown] null là chưa thấy kết quả. */
    fun timing(shown: Instant?, limit: Duration): Timing = when {
        shown == null || shown > start + limit -> Timing.TOO_LATE
        isLate -> Timing.UNMEASURED
        else -> Timing.IN_TIME
    }

    fun precedes(time: Instant): Boolean = time >= start - CLOCK_ERROR

    private companion object {
        /** Sai số còn lại sau khi đã trừ độ lệch giữa hai đồng hồ, gồm cả giờ chỉ ghi tới giây. */
        val CLOCK_ERROR: Duration = Duration.ofSeconds(1)
    }
}

/**
 * Chờ [done] cho đủ [limit]. [wait] là vòng chờ của trang: nó dừng sớm và trả false khi một lượt đọc web bên trong
 * hết giờ chờ phần tử, lúc đó tính là chưa thấy và chờ tiếp phần còn lại.
 */
internal fun waitThrough(limit: Duration, wait: (Duration, () -> Boolean) -> Boolean, done: () -> Boolean): Boolean {
    val deadline = System.nanoTime() + limit.toNanos()
    var left = limit
    while (left > Duration.ZERO) {
        if (wait(left, done)) return true
        left = Duration.ofNanos(deadline - System.nanoTime())
    }
    return false
}

/**
 * Nhờ người thao tác trên máy Edge qua tệp ready và confirmed, không tự gửi lệnh nào tới máy.
 * [wait] chờ tối đa một khoảng thời gian trong lúc trang web vẫn chạy.
 */
internal class EdgeOperator(
    private val checkpoints: InstallationCheckpoints, private val wait: (Duration, () -> Boolean) -> Boolean,
    private val limit: Duration = LIMIT, private val restoredLimit: Duration = RESTORED_LIMIT,
) {
    private val log = LoggerFactory.getLogger(EdgeOperator::class.java)
    private var clock = ClockOffset.NONE

    /** Có yêu cầu đã gửi mà chưa ai xác nhận. Người thao tác vẫn có thể làm yêu cầu đó sau khi TC đã dừng. */
    var unanswered = false
        private set

    /** Giờ người thao tác ghi theo [edgeClock], đã đổi sang đồng hồ máy test; null khi hết giờ chờ. [watch] chạy suốt lúc chờ. */
    fun ask(label: String, details: List<String>, edgeClock: ClockOffset = ClockOffset.NONE, watch: () -> Unit = {}): Instant? {
        clock = edgeClock
        val request = checkpoints.request(label, details + CONFIRM_NOTE)
        log.info("Chờ xác nhận thao tác {}", request.label)
        // Bật trước khi chờ, vì vòng chờ có thể dừng do mất kết nối hoặc trang đóng
        unanswered = true
        var written: Instant? = null
        waitThrough(limit, wait) {
            // Đọc tệp trước [watch], để web không hiện phần tử cần đọc thì vẫn nhận được xác nhận
            written = confirmation(request)
            if (written == null) watch()
            written != null
        }
        unanswered = written == null
        return written
    }

    /**
     * Nhờ trả máy Edge về trạng thái đầu khi [needed]; true khi [restored] sau đó.
     * Máy chưa bị đổi nhưng còn yêu cầu chưa ai trả lời thì chỉ để lại tệp ready báo hủy, không chờ.
     */
    fun restore(label: String, instruction: String, needed: () -> Boolean, restored: () -> Boolean): Boolean {
        // Không đọc được trạng thái vì trang đã đóng thì vẫn nhờ trả lại
        val changed = runCatching(needed).getOrDefault(true)
        if (!changed && !unanswered) return true
        val request = checkpoints.request(label, listOf(CANCEL_NOTE, instruction, CONFIRM_NOTE))
        log.warn("Cần trả lại máy Edge: {}", request.label)
        if (!changed) return true
        val pace = Pace()
        return waitThrough(limit, wait) { confirmation(request) != null } && waitThrough(restoredLimit, wait) { pace.due() && restored() }
    }

    private fun confirmation(request: InstallationCheckpoints.Request): Instant? = checkpoints.confirmation(request, clock::toLocal)

    companion object {
        private val LIMIT = Duration.ofMinutes(10)
        private val RESTORED_LIMIT = Duration.ofMinutes(1)
        const val CONFIRM_NOTE = "Làm xong thì ghi tệp .confirmed cùng tên, chỉ có một dòng giờ thao tác, ví dụ 2026-12-26T14:05:10.250+07:00. " +
            "Giờ lấy theo đồng hồ máy Edge, lúc thao tác xảy ra, không ghi giờ lúc tạo tệp. Lệnh in giờ trên máy đó: date +%Y-%m-%dT%H:%M:%S.%3N%:z"
        private const val CANCEL_NOTE = "TC đã dừng, không làm các yêu cầu trước nữa. Máy đã ở trạng thái đầu thì ghi giờ lúc kiểm lại."
    }
}
