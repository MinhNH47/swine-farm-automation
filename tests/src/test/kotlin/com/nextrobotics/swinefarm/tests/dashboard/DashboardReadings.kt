package com.nextrobotics.swinefarm.tests.dashboard

import com.nextrobotics.swinefarm.api.spec.PigCountingSpec
import com.nextrobotics.swinefarm.core.utils.TimeText
import java.time.Instant
import java.math.BigDecimal
import java.math.RoundingMode

/** Kết quả đo một thời hạn tính từ mốc do dev hoặc kỹ thuật xác nhận. */
internal enum class Timing { MET, MISSED, UNMEASURED }

/**
 * Chờ [condition] trong [limitMs] kể từ [startedAt]. Xác nhận tới muộn nên chưa nhìn được trang lần nào trong hạn thì nhìn thêm [graceMs]:
 * trang đã đúng là UNMEASURED, vẫn sai là MISSED (PB-064).
 */
internal fun timing(
    startedAt: Long, limitMs: Long, graceMs: Long,
    wait: (Long, () -> Boolean) -> Boolean, clock: () -> Long = System::nanoTime, condition: () -> Boolean,
): Timing {
    val deadline = startedAt + limitMs * 1_000_000
    val remainingMs = (deadline - clock()) / 1_000_000
    var seen = false
    val met = remainingMs > 0 && wait(remainingMs) {
        val holds = condition()
        val inTime = clock() <= deadline
        if (inTime) seen = true
        holds && inTime
    }
    return when {
        met -> Timing.MET
        !seen && wait(graceMs, condition) -> Timing.UNMEASURED
        else -> Timing.MISSED
    }
}

/**
 * Đọc tới khi hai lần liền nhau cho cùng [key]; null khi sau [attempts] lần số liệu vẫn đổi.
 * Không so với số mong đợi, nên hai số đứng yên mà lệch nhau vẫn được trả về để bài test báo lỗi.
 */
internal fun <T : Any> settled(attempts: Int, pause: () -> Unit, key: (T) -> Any?, read: () -> T): T? {
    var last = read()
    repeat(attempts - 1) {
        pause()
        val next = read()
        if (key(next) == key(last)) return next
        last = next
    }
    return null
}

/** Hai lần đọc phải bằng nhau; [sourceChanged] là dữ liệu ở API đã đổi giữa hai lần đọc, [strayRequests] là request ngoài dự kiến của riêng lượt đọc này. */
internal data class Reading<T>(val expected: T, val actual: T, val sourceChanged: Boolean, val strayRequests: List<String> = emptyList())

/** Đọc lại, tối đa [rounds] lượt, chỉ khi hai số lệch và API cho biết dữ liệu đã đổi giữa chừng; null khi lượt nào cũng vậy. */
internal fun <T> comparable(rounds: Int, read: () -> Reading<T>): Reading<T>? {
    repeat(rounds) {
        val reading = read()
        if (reading.expected == reading.actual || !reading.sourceChanged) return reading
    }
    return null
}

/** Đọc hết danh sách theo trang. [read] nhận số phần tử đã có, trả trang kế và tổng của server; null khi server ngừng trả thêm trước khi đủ. */
internal fun <T> readAll(read: (Int) -> Pair<Collection<T>, Int?>): List<T>? {
    val found = linkedSetOf<T>()
    while (true) {
        val known = found.size
        val (page, total) = read(known)
        found += page
        if (total == null || found.size >= total) return found.toList()
        if (found.size == known) return null
    }
}

internal const val CANCELLED = "Cancelled"

/** Phiên đếm heo kèm trạng thái ở API. */
internal data class PigSession(val session: PigCountingSpec.Session, val status: String?) {
    val cancelled: Boolean get() = status.equals(CANCELLED, ignoreCase = true)
}

/** Phiên được tính vào số liệu heo: mọi phiên trừ phiên Cancelled. */
internal fun List<PigSession>.withoutCancelled(): List<PigCountingSpec.Session> = filterNot { it.cancelled }.map { it.session }

/** Số lượt Đạt và Không đạt của một bước. */
internal data class Tally(val passed: Int, val failed: Int) {
    val total get() = passed + failed

    operator fun plus(other: Tally) = Tally(passed + other.passed, failed + other.failed)

    /** Phần trăm lượt đạt; null khi chưa có lượt nào. */
    fun rate(decimals: Int): String? =
        if (total == 0) null else BigDecimal(passed * 100L).divide(BigDecimal(total), decimals, RoundingMode.HALF_UP).toPlainString()
}

/** Vị trí các tỉ lệ mong đợi trùng với tỉ lệ hiện có, tính từ [current] hoặc đang hiện ở [shown]; ở đó không biết được biểu đồ có cập nhật hay không. */
internal fun unchangedRates(current: List<Tally>, expected: List<Tally>, decimals: Int, shown: List<String?>?): List<Int> =
    expected.indices.filter { index ->
        val rate = expected[index].rate(decimals)
        current[index].rate(decimals) == rate || shown?.get(index) == "$rate%"
    }

private const val NUMBER = """\d+(?:[.,]\d+)*"""
private val NUMBERS = Regex(NUMBER)

/** Số đứng ngay sau [label], không có thì ngay trước: "Sessions: 3" hoặc "3 sessions". */
internal fun numberBeside(text: String, label: String): String? {
    val name = Regex.escape(label)
    return sequenceOf("""(?:^|\s)$name\s*:?\s*($NUMBER)(?=\s|$)""", """(?:^|\s)($NUMBER)\s+$name(?=\s|$)""")
        .firstNotNullOfOrNull { Regex(it, RegexOption.IGNORE_CASE).find(text) }?.groupValues?.get(1)
}

internal enum class ShownNumber { RIGHT, WRONG, UNCLEAR }

/** So số cạnh [label] trong các dòng chữ [lines] của một khối với [expected]. UNCLEAR: có số đúng nhưng chưa chắc là số của [label]. */
internal fun numberOfLabel(lines: List<String>, label: String, expected: String): ShownNumber {
    fun alone(index: Int) = lines.getOrNull(index)?.trim()?.takeIf(NUMBERS::matches)
    fun inside(line: String) = numberBeside(line, label)?.let(::listOf) ?: NUMBERS.findAll(line).map { it.value }.toList()
    val word = Regex("""\b${Regex.escape(label)}\b""", RegexOption.IGNORE_CASE)
    val beside = lines.indices.filter { word in lines[it] }
        .flatMap { index -> inside(lines[index]).ifEmpty { listOfNotNull(alone(index - 1), alone(index + 1)) } }
    return when {
        beside.isNotEmpty() && beside.all { it == expected } -> ShownNumber.RIGHT
        expected in beside || lines.any { it.trim() == expected } -> ShownNumber.UNCLEAR
        beside.isEmpty() && lines.any { expected in inside(it) } -> ShownNumber.UNCLEAR
        else -> ShownNumber.WRONG
    }
}

/** Các ô của [row] (tên cột viết hoa) khác với [expected]. */
internal fun cellMismatches(row: Map<String, String>, expected: Map<String, String>): List<String> =
    expected.filterNot { (column, text) -> text.equals(row[column.uppercase()], ignoreCase = true) }
        .map { (column, text) -> "$column là ${row[column.uppercase()]}, cần $text" }

/** dayRows đã lọc ngày Việt Nam. Đồng hồ UI chính xác tới giây. */
internal fun ppeLogCounts(rows: List<Map<String, String>>, since: Instant, until: Instant): Map<String, Int> {
    val window = TimeText.vietnamLines(since).last()..TimeText.vietnamLines(until).last()
    val clock = Regex("""\b\d{2}:\d{2}:\d{2}\b""")
    return rows.filter { clock.findAll(it.getValue("TIME")).single().value in window }
        .groupingBy { it.getValue("PPE STATUS") }.eachCount()
}
