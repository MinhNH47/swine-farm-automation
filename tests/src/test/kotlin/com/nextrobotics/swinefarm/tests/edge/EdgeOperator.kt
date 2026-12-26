package com.nextrobotics.swinefarm.tests.edge

import com.nextrobotics.swinefarm.tests.support.InstallationCheckpoints
import org.slf4j.LoggerFactory
import java.time.Duration
import java.time.Instant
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

/** Một thao tác trên máy Edge: [state] theo dõi trạng thái từ trước lúc nhờ, [shown] là dấu hiệu cần thấy trên web sau đó. */
internal class OperatorStep(written: Instant, private val state: StateWatch, private val shown: FirstSeen?) {
    private val note = OperatorNote(written) { state.changedAt }

    val shownAt: Instant? get() = shown?.at
    val start: Instant get() = note.start
    val isLate: Boolean get() = note.isLate

    fun check() {
        state.check()
        shown?.check()
    }

    fun timing(limit: Duration): Timing = note.timing(shownAt, limit)

    /** [time] không sớm hơn thao tác, tính cả độ lệch đồng hồ. */
    fun precedes(time: Instant): Boolean = note.precedes(time)
}

/** Giờ người thao tác ghi ([written]), đối chiếu với lúc trạng thái bắt đầu đổi ([changed], null khi chưa thấy đổi). */
internal class OperatorNote(private val written: Instant, private val changed: () -> Instant?) {
    /** Mốc tính thời gian. Trạng thái đổi trước giờ ghi thì thao tác đã xảy ra trước đó, nên lấy lúc trạng thái đổi. */
    val start: Instant get() = changed()?.takeIf { it < written } ?: written

    val isLate: Boolean get() = written > start + CLOCK_SKEW

    /** Giờ ghi muộn mà vẫn quá [limit] thì là lỗi thật; còn trong hạn thì chưa kết luận được. [shown] null là chưa thấy kết quả. */
    fun timing(shown: Instant?, limit: Duration): Timing = when {
        shown == null || shown > start + limit -> Timing.TOO_LATE
        isLate -> Timing.UNMEASURED
        else -> Timing.IN_TIME
    }

    fun precedes(time: Instant): Boolean = time >= start - CLOCK_SKEW

    private companion object {
        /** Giờ ghi lấy từ đồng hồ máy Edge, lúc trạng thái đổi theo đồng hồ máy test. */
        val CLOCK_SKEW: Duration = Duration.ofSeconds(1)
    }
}

/**
 * Nhờ người thao tác trên máy Edge qua tệp ready và confirmed, không tự gửi lệnh nào tới máy.
 * [wait] chờ tối đa một khoảng thời gian trong lúc trang web vẫn chạy.
 */
internal class EdgeOperator(
    private val checkpoints: InstallationCheckpoints, private val wait: (Duration, () -> Boolean) -> Boolean, private val limit: Duration = LIMIT,
) {
    private val log = LoggerFactory.getLogger(EdgeOperator::class.java)

    /** Có yêu cầu hết giờ mà chưa ai xác nhận. Người thao tác vẫn có thể làm yêu cầu đó sau khi TC đã dừng. */
    var unanswered = false
        private set

    /** Giờ người thao tác ghi, null khi hết giờ chờ. [watch] chạy suốt lúc chờ. */
    fun ask(label: String, details: List<String>, watch: () -> Unit = {}): Instant? {
        val request = checkpoints.request(label, details + CONFIRM_NOTE)
        log.info("Chờ xác nhận thao tác {}", request.label)
        var written: Instant? = null
        wait(limit) {
            watch()
            written = checkpoints.confirmation(request)
            written != null
        }
        if (written == null) unanswered = true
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
        return wait(limit) { checkpoints.confirmation(request) != null } && wait(RESTORED_LIMIT) { pace.due() && restored() }
    }

    companion object {
        private val LIMIT = Duration.ofMinutes(10)
        private val RESTORED_LIMIT = Duration.ofMinutes(1)
        const val CONFIRM_NOTE = "Làm xong thì ghi tệp .confirmed cùng tên, chỉ có một dòng giờ thao tác, ví dụ 2026-12-26T14:05:10.250+07:00. " +
            "Ghi giờ lúc thao tác xảy ra, không ghi giờ lúc tạo tệp."
        private const val CANCEL_NOTE = "TC đã dừng, không làm các yêu cầu trước nữa. Máy đã ở trạng thái đầu thì ghi giờ lúc kiểm lại."
    }
}
