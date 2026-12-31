package com.nextrobotics.swinefarm.tests.face

import java.time.Duration
import java.time.Instant
import java.util.Locale

/** Một điều phải hiện trong [limitMs] từ lúc người bước vào; [shown] phải còn sai trước khi người thao tác bắt đầu. */
class Live(val what: String, val limitMs: Long, private val now: () -> Instant = Instant::now, val shown: () -> Boolean) {
    private var seenAt: Instant? = null

    val seen: Boolean get() = seenAt != null

    fun observe() {
        if (!seen && shown()) seenAt = now()
    }

    fun elapsed(entered: Instant): Long? = seenAt?.let { Duration.between(entered, it).toMillis() }

    fun inTime(entered: Instant): Boolean = seenAt?.isAfter(entered.plusMillis(limitMs)) == false

    /** Thời gian thực tế từ lúc người bước vào, ghi vào log để thấy web chậm cả khi ca không đặt hạn. */
    fun took(entered: Instant): String = secondsAfter(entered, seenAt)
}

private fun secondsAfter(entered: Instant, seen: Instant?): String =
    if (seen == null) "chưa thấy" else "%.1f giây".format(Locale.ROOT, Duration.between(entered, seen).toMillis() / 1000.0)

/**
 * Ghi lúc từng event mới có trên API, độc lập với lúc lượt hiện trên trang: TC đặt hạn cho event, lượt hiện chậm không làm event thành chậm.
 * [ids] đọc id các event đang có, hỏi lại cách nhau ít nhất [every].
 */
internal class EventWatch(private val every: Duration, private val now: () -> Instant = Instant::now, private val ids: () -> Set<String>) {
    private val seen = mutableMapOf<String, Instant>()
    private var next = Instant.MIN

    /** Các event có trước lượt đang chờ. */
    val old = ids()

    fun observe() {
        if (now() < next) return
        (ids() - old).forEach { seen.putIfAbsent(it, now()) }
        next = now() + every
    }

    fun inTime(id: String, entered: Instant, limitMs: Long): Boolean = seen[id]?.isAfter(entered.plusMillis(limitMs)) == false

    fun took(id: String, entered: Instant): String = secondsAfter(entered, seen[id])
}
