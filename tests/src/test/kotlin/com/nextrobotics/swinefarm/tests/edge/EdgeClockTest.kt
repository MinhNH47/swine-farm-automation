package com.nextrobotics.swinefarm.tests.edge

import com.nextrobotics.swinefarm.tests.support.InstallationCheckpoints
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import org.junit.jupiter.api.io.TempDir
import java.io.StringWriter
import java.nio.file.Files
import java.nio.file.Path
import java.time.Duration
import java.time.Instant

/** Kiểm việc đổi giờ giữa máy Edge và máy test bằng luồng giả, không mở SSH, không mở web. */
class EdgeClockTest {
    @TempDir
    lateinit var root: Path

    @Test
    @DisplayName("Độ lệch đồng hồ đo từ giữa lúc hỏi và lúc nhận trả lời")
    fun measuresOffset() {
        val sent = StringWriter()
        val clock = asked("edge-1\n${(START.plusMillis(2_100)).toEpochMilli()}\n", sent, START, START.plusMillis(200))
        assertNotNull(clock, "đo được độ lệch")
        assertAll(
            { assertEquals("\n", sent.toString(), "chỉ gửi một dòng trống") },
            { assertEquals(START, clock.toLocal(START.plusSeconds(2)), "đổi giờ máy Edge về máy test") },
            { assertEquals(START.plusSeconds(2), clock.toEdge(START), "đổi giờ máy test sang máy Edge") },
            { assertEquals("máy Edge lệch +2.0 giây", clock.toString()) },
        )
    }

    @Test
    @DisplayName("Sai máy, thiếu giờ hoặc trả lời chậm thì không có độ lệch")
    fun rejectsUnusableAnswers() {
        val time = START.toEpochMilli()
        val sent = StringWriter()
        assertAll(
            { assertNull(asked("edge-2\n$time\n", sent, START, START), "sai máy") },
            { assertEquals("", sent.toString(), "sai máy thì không hỏi giờ") },
            { assertNull(asked("edge-1\n", StringWriter(), START, START), "mất kết nối trước khi có giờ") },
            { assertNull(asked("edge-1\n17664000003N\n", StringWriter(), START, START), "máy không in được mili giây") },
            { assertNull(asked("edge-1\n$time\n", StringWriter(), START, START.plusMillis(1_001)), "trả lời chậm") },
        )
    }

    @Test
    @DisplayName("Đồng hồ máy Edge nhanh hay chậm không làm đổi kết quả đo thời gian")
    fun offsetDoesNotChangeTheResult() {
        fun timing(aheadSeconds: Long, shownAfter: Long): Timing {
            val clock = ClockOffset(Duration.ofSeconds(aheadSeconds))
            val written = clock.toLocal(START.plusSeconds(aheadSeconds))
            return OperatorNote(written) { START.plusMillis(300) }.timing(START.plusSeconds(shownAfter), LIMIT)
        }
        assertAll(
            { assertEquals(Timing.IN_TIME, timing(-3, 8), "Edge chậm 3 giây, web đổi sau 8 giây") },
            { assertEquals(Timing.IN_TIME, timing(2, 8), "Edge nhanh 2 giây, web đổi sau 8 giây") },
            { assertEquals(Timing.TOO_LATE, timing(-3, 11), "Edge chậm 3 giây, web đổi sau 11 giây") },
            { assertEquals(Timing.TOO_LATE, timing(3, 11), "Edge nhanh 3 giây, web đổi sau 11 giây") },
        )
    }

    @Test
    @DisplayName("Giờ ghi theo đồng hồ máy Edge lệch nhiều vẫn dùng được và được đổi về đồng hồ máy test")
    fun acceptsNotesFromAnotherClock() {
        listOf(Duration.ofHours(1), Duration.ofHours(-1)).forEach { ahead ->
            val clock = ClockOffset(ahead)
            val directory = Files.createTempDirectory(root, "clock")
            val operator = EdgeOperator(InstallationCheckpoints(directory, "TCEDG"), { _, done -> done() }, Duration.ofSeconds(2))
            val written = operator.ask("PPE_STOPPED", emptyList(), clock) {
                val folder = Files.list(directory).use { it.findFirst().orElseThrow() }
                Files.writeString(folder.resolve("PPE_STOPPED.confirmed"), clock.toEdge(Instant.now()).toString())
            }
            assertNotNull(written, "máy Edge lệch $ahead")
            assertTrue(Duration.between(written, Instant.now()) in Duration.ZERO..Duration.ofSeconds(5), "đã đổi về đồng hồ máy test")
        }
    }

    @Test
    @DisplayName("Giờ so với web lấy đúng giờ đã ghi, các mốc giờ có trong thông báo lỗi")
    fun keepsTheWrittenTimeAndNamesEveryMark() {
        val written = Instant.parse("2026-12-26T07:05:00.300Z")
        val clock = ClockOffset(Duration.ofSeconds(2))
        val state = StateWatch("running") { "exited" }.also(StateWatch::check)
        val step = OperatorStep(clock.toLocal(written), clock, state, null)
        val early = OperatorStep(Instant.now().plusSeconds(60), clock, state, null)
        val marks = step.marks()
        assertAll(
            { assertEquals(written, step.writtenOnEdge, "giờ đã ghi, theo đồng hồ máy Edge") },
            { assertTrue(early.isLate && early.writtenOnEdge > early.startOnEdge, "mốc bắt đầu đổi không làm đổi giờ đã ghi") },
            { assertTrue("giờ ghi 14:04:58.300" in marks && "web đổi chưa thấy" in marks && "máy Edge lệch +2.0 giây" in marks, marks) },
            { assertFalse("API đổi chưa thấy" in marks, marks) },
            { assertEquals("14:05:08.300", step.edgeMark(written.plusSeconds(10)), "giờ dừng hẳn của dịch vụ") },
            { assertTrue(step.precedes(written) && !step.precedes(written.minusSeconds(2)), "so giờ của máy Edge với thao tác") },
        )
    }

    private fun asked(answer: String, sent: StringWriter, vararg times: Instant): ClockOffset? {
        val clock = times.iterator()
        return ClockOffset.ask(answer.reader().buffered(), sent, "edge-1", clock::next)
    }

    private companion object {
        val START: Instant = Instant.parse("2026-12-26T07:00:00Z")
        val LIMIT: Duration = Duration.ofSeconds(10)
    }
}
