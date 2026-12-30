package com.nextrobotics.swinefarm.tests.fmon

import com.nextrobotics.swinefarm.api.spec.MonitoringSpec.Entry
import com.nextrobotics.swinefarm.pages.common.AccessLogPage.Row
import com.nextrobotics.swinefarm.pages.fmon.MonitoringLogPage
import com.nextrobotics.swinefarm.pages.fmon.MonitoringPage
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.assertNotNull
import java.time.Duration
import java.time.Instant
import java.time.LocalDate

/** Kết luận về hạn 5 giây khi mốc vào vùng do người thao tác ghi. */
internal enum class Timing { ON_TIME, LATE, UNSURE }

/** Đồng hồ và tay ghi của người thao tác có thể lệch máy test. */
internal val CLOCK_SKEW: Duration = Duration.ofSeconds(2)
internal val PASS_LIMIT: Duration = Duration.ofSeconds(5)

/** Chỉ kết luận khi phần lệch của mốc [entered] không đổi được kết quả. */
internal fun timingOf(entered: Instant, seen: Instant): Timing {
    val delay = Duration.between(entered, seen)
    return when {
        delay > PASS_LIMIT + CLOCK_SKEW -> Timing.LATE
        delay in CLOCK_SKEW.negated()..(PASS_LIMIT - CLOCK_SKEW) -> Timing.ON_TIME
        else -> Timing.UNSURE
    }
}

/** Các dòng đứng trên phần còn lại của danh sách cũ; danh sách chỉ giữ số dòng cố định nên dòng cũ có thể đã bị đẩy ra. */
internal fun newRows(before: List<List<String>>, now: List<List<String>>): List<List<String>> =
    now.take((0..now.size).first { added -> now.drop(added) == before.take(now.size - added) })

internal fun arrivals(before: List<Entry>, after: List<Entry>) = after.filter { row -> before.none { it.id == row.id } }

/**
 * Lượt do người thật đi qua camera. Test ghi tệp `ready` kèm hướng dẫn, vừa chờ tệp `confirmed` vừa đọc trang.
 * Tệp `confirmed` ghi mốc người bước vào vùng hoạt động, tạo sau khi người đó rời đi.
 */
abstract class PassSupport : MonitoringSupport() {

    /** Người đi qua camera: Loại được phép của lượt và cách kiểm tên đang hiện. */
    internal class Visitor(val kinds: Set<Kind>, val checkName: (String, Int) -> Unit)

    /** Danh sách lượt đang hiện ở một màn hình; mỗi lượt là tên, giờ, Loại. [counted] là số đếm trên màn hình đã tăng đủ. */
    internal class Screen(val name: String, val rows: () -> List<List<String>>, val counted: (Int) -> Boolean = { true })

    /** [entered] là lúc người bước vào vùng, [entries] là các lượt mới trên API, mới nhất trước. */
    internal class Pass(val entered: Instant, val entries: List<Entry>, val timing: Timing)

    internal fun registered(name: String) = Visitor(setOf(Kind.REGISTERED)) { shown, step -> assertTrue(shown == name, "Bước $step: tên hồ sơ của lượt đã đăng ký (không in dữ liệu)") }

    /** Người không có hồ sơ hoặc không thấy rõ mặt: lượt không ghi tên hồ sơ nào. */
    internal fun nobody(kind: Kind) = Visitor(setOf(kind)) { shown, step -> assertNobody(shown, step, "dòng nhận dạng gần đây") }

    /** Ca cần người đứng trước camera, phối hợp qua tệp ready/confirmed. */
    protected fun requirePeople() {
        requireConfig(checkpointKey)
    }

    /** Khối nhận dạng gần đây của camera đang chọn. Chờ danh sách khớp API trước, để lượt cũ hiện muộn không bị tính là lượt mới. */
    internal fun recentScreen(step: Int): Screen {
        val known = entries(step, recent = true).map { it.key(step).comparable() }.toSet()
        if (!view.waitUntil(OPEN_LIMIT) { recentKeys().map { it.comparable() }.toSet() == known }) blocked(step, "danh sách nhận dạng gần đây chưa khớp API trước khi người vào vùng")
        return Screen("Recent recognitions", ::recentKeys)
    }

    /** Nhờ người thao tác theo [instruction], gọi [observe] liên tục tới khi có tệp xác nhận; trả về mốc người bước vào vùng. */
    private fun awaitPerson(step: Int, label: String, instruction: String, observe: () -> Unit): Instant {
        val request = requestAction(label, listOf(instruction, CONFIRM_NOTE))
        val deadline = System.nanoTime() + WAIT_FOR_PERSON.toNanos()
        while (System.nanoTime() < deadline) {
            observe()
            checkpoints().await(request, OBSERVE_EVERY)?.let { return it }
        }
        blocked(step, "hết hạn chờ người thao tác $label")
    }

    private fun watchUntil(moment: Instant, stop: () -> Boolean) {
        val left = Duration.between(Instant.now(), moment).toMillis()
        if (left > 0) view.waitUntil(left, stop)
    }

    /**
     * Mỗi người trong [visitors] sinh đúng một lượt trên API và trên [screen] trong 5 giây, không tải lại trang.
     * [stay] là thời gian người đó phải đứng trong vùng; vào trước [earliest] là thao tác sai kịch bản nên không kết luận.
     */
    internal fun observePass(
        step: Int, label: String, instruction: String, visitors: List<Visitor>, screen: Screen = recentScreen(step),
        stay: Duration = Duration.ZERO, earliest: Instant = Instant.MIN,
    ): Pass {
        val day = today
        val base = entries(step, recent = true)
        val document = view.documentIdentity()
        val before = screen.rows()
        var seen: Instant? = null
        var most = 0
        fun sample() {
            val added = newRows(before, screen.rows()).size
            most = maxOf(most, added)
            if (seen == null && added >= visitors.size && screen.counted(visitors.size)) seen = Instant.now()
        }
        val entered = awaitPerson(step, label, instruction, ::sample)
        val confirmed = Instant.now()
        if (entered < earliest) blocked(step, "người thao tác vào vùng sớm hơn kịch bản, cần chạy lại")
        watchUntil(entered + PASS_LIMIT + CLOCK_SKEW) { sample(); seen != null }
        // Người đã rời đi: xem thêm để thấy lượt ghi lặp nếu có.
        view.waitUntil(REPEAT_WINDOW) { sample(); most > visitors.size }

        val entries = arrivals(base, entries(step, recent = true)).sortedByDescending { it.at }
        assertEquals(visitors.size, entries.size, "Bước $step: số lượt mới của camera trên API")
        assertEquals(visitors.size, most, "Bước $step: số dòng mới ở ${screen.name}")
        val rows = newRows(before, screen.rows())
        assertEquals(entries.map { it.key(step).drop(1) }.toSet(), rows.map { it.subList(1, KEY_SIZE) }.toSet(), "Bước $step: giờ, Loại của dòng mới ở ${screen.name} khớp lượt trên API")
        assertTrue(rows.all { it.drop(KEY_SIZE) in listOf(emptyList(), listOf(code)) }, "Bước $step: dòng mới ghi đúng camera")
        assertVisitors(rows, visitors, step)
        assertEquals(document, view.documentIdentity(), "Bước $step: không tải lại trang")
        val shown = seen
        if (shown == null) requireSameDay(day, step)
        assertNotNull(shown, "Bước $step: box và badge tăng theo lượt mới mà không cần F5")
        val timing = timingOf(entered, shown)
        val delay = Duration.between(entered, shown).toMillis()
        assertFalse(timing == Timing.LATE, "Bước $step: ${screen.name} có lượt mới sau $delay ms, quá 5 giây")
        // Đặt sau các so sánh trên: lượt ghi thừa vẫn là lỗi dù người thao tác rời đi sớm.
        if (confirmed < entered + stay) blocked(step, "người thao tác xác nhận khi chưa đứng đủ ${stay.toSeconds()} giây")
        if (timing == Timing.UNSURE) block("Bước $step không kết luận được hạn 5 giây: lệch $delay ms so với mốc người thao tác ghi")
        return Pass(entered, entries, timing)
    }

    private fun assertVisitors(rows: List<List<String>>, visitors: List<Visitor>, step: Int) {
        val left = rows.toMutableList()
        visitors.forEach { visitor ->
            val row = left.firstOrNull { row -> visitor.kinds.any { label(it) == row[TYPE_AT] } }
            assertNotNull(row, "Bước $step: có dòng mới với Loại ${visitor.kinds.map(::label)}, đang có ${rows.map { it[TYPE_AT] }}")
            left -= row
            visitor.checkName(row.first(), step)
        }
    }

    /** [instruction] là việc người thao tác làm mà không được sinh lượt; theo dõi thêm [quietMs] sau khi người đó rời đi. */
    protected fun assertNoPass(
        step: Int, label: String, instruction: String, quietMs: Long = REPEAT_WINDOW, validateInput: () -> Unit = {},
    ) {
        val base = entries(step, recent = true)
        val screen = recentScreen(step)
        val before = screen.rows()
        var most = 0
        fun sample() { most = maxOf(most, newRows(before, screen.rows()).size) }
        val entered = awaitPerson(step, label, instruction, ::sample)
        validateInput()
        watchUntil(entered + PASS_LIMIT + CLOCK_SKEW) { sample(); most > 0 }
        view.waitUntil(quietMs) { sample(); most > 0 }
        assertEquals(0, most, "Bước $step: số dòng mới, không được có lượt nào")
        assertEquals(0, arrivals(base, entries(step, recent = true)).size, "Bước $step: số lượt mới trên API, không được có lượt nào")
    }

    /** Lượt của người đã đăng ký; hạn 5 giây không kết luận được thì Blocked ngay. */
    protected fun pass(step: Int, instruction: String, names: List<String>, logTab: Boolean = false): List<Entry> {
        val total = numbers(step).first()
        val badge = if (logTab) table.badge() ?: blocked(step, "thiếu badge") else null
        fun counted(added: Int) = view.values().firstOrNull() == total + added && (badge == null || table.badge() == badge + added)
        val rows = if (logTab) logRows(step) else recentScreen(step).rows
        val pass = observePass(step, "pass-$step", instruction, names.map(::registered), Screen(if (logTab) "Access Log" else "Recent recognitions", rows, ::counted))
        if (pass.timing != Timing.ON_TIME) finishWithBlockers()
        return pass.entries
    }

    /** Các dòng đầu của Access Log, kèm mã camera. */
    private fun logRows(step: Int): () -> List<List<String>> {
        assertLogLoaded(step)
        return { table.passes().take(LOG_ROWS).map { it.key() + it.text(MonitoringLogPage.CAMERA) } }
    }

    /** Box đếm theo ngày Việt Nam: ca chạy qua 0 giờ thì box về 0, không so được với mốc ghi từ [day]. */
    private fun requireSameDay(day: LocalDate, step: Int) {
        if (today != day) blocked(step, "ca chạy qua 0 giờ nên các box đã đếm lại, cần chạy lại")
    }

    /** Số các box ở bước đầu của ca. */
    internal inner class Boxes(step: Int) {
        private val day = today
        private val before = numbers(step)

        /** Mức tăng theo vị trí box (Sightings Today, Registered, Strangers) đúng [expected] mà không cần F5. */
        fun assertGrown(expected: Map<Int, Int>, step: Int) {
            fun growth() = numbers(step).let { now -> expected.mapValues { (box, _) -> now[box] - before[box] } }
            if (view.waitUntil(LIVE_LIMIT) { growth() == expected }) return
            requireSameDay(day, step)
            assertEquals(expected.mapKeys { MonitoringPage.LABELS[it.key] }, growth().mapKeys { MonitoringPage.LABELS[it.key] }, "Bước $step: mức tăng của các box")
        }
    }

    /** Dòng của [entry] trên trang đang hiện của Access Log, nhận theo thời điểm, camera, Loại. */
    protected fun rowOf(entry: Entry, step: Int): Row {
        fun row() = table.passes().firstOrNull {
            MonitoringLogPage.moment(it) == momentOf(entry.at) && it.text(MonitoringLogPage.CAMERA) == entry.camera && it.text(MonitoringLogPage.TYPE) == typeOf(entry, step)
        }
        table.waitUntil { row() != null }
        val row = row()
        assertNotNull(row, "Bước $step: Access Log có dòng của lượt lúc ${CLOCK.format(entry.at)}")
        return row
    }

    /** Dòng của lượt mới: đúng kết quả, có ảnh bằng chứng mở được. */
    protected fun assertEvidence(row: Row, result: String, step: Int) {
        assertEquals(result, row.text(MonitoringLogPage.RESULT), "Bước $step: kết quả của lượt lúc ${MonitoringLogPage.clock(row)}")
        assertTrue(table.hasPhoto(row), "Bước $step: lượt $result có icon mắt bấm được")
        assertTrue(table.openEvidence(row) && table.waitForEvidenceContent(), "Bước $step: mở được ảnh bằng chứng của lượt $result")
        assertTrue(table.closeEvidence(), "Bước $step: đóng hộp ảnh")
    }

    protected companion object {
        /** Vị trí 3 box đếm lượt trong ngày. */
        const val SIGHTINGS = 0
        const val REGISTERED = 1
        const val STRANGERS = 2
        private const val KEY_SIZE = 3
        private const val TYPE_AT = 2
        private const val LOG_ROWS = 10
        private const val REPEAT_WINDOW = 5_000L
        private const val CONFIRM_NOTE = "Đặt đồng hồ người thao tác theo máy test. Tệp confirmed ghi mốc giờ người bước vào khung hình, tạo sau khi người đó rời đi."
        private val OBSERVE_EVERY: Duration = Duration.ofMillis(100)
        private val WAIT_FOR_PERSON: Duration = Duration.ofMinutes(10)
    }
}
