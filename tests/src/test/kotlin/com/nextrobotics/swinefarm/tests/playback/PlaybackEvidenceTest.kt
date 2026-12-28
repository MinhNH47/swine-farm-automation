package com.nextrobotics.swinefarm.tests.playback

import com.nextrobotics.swinefarm.api.spec.CameraRecordingSpec
import com.nextrobotics.swinefarm.api.spec.CameraRecordingSpec.Coverage
import com.nextrobotics.swinefarm.api.spec.CameraRecordingSpec.Interval
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.utils.TimeText.VN_ZONE
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

/** Kiểm cách đọc nhãn ô, trạng thái camera và giờ đồng hồ của TCCPB_014, 016 trên dữ liệu tự viết. */
class PlaybackEvidenceTest {
    private val day = LocalDate.of(2026, 12, 26)

    @Test
    fun readsRecordedPartsFromTheTooltip() {
        assertAll(
            { assertEquals(listOf(part("11:10", "11:30")), read("11:00–11:30\nRecorded 11:10–11:30", recorded = true)) },
            { assertEquals(listOf(part("11:00", "11:08"), part("11:19", "11:30")), read("11:00–11:30 · Recorded 11:00 – 11:08, 11:19-11:30", recorded = true)) },
            { assertEquals(listOf(part("11:00", "11:30")), read("11:00–11:30 · Recorded", recorded = true)) },
            { assertEquals(listOf(part("11:00", "11:30")), read("11:00–11:30 · Recorded 11:00–11:30", recorded = true)) },
            { assertEquals(emptyList<Interval>(), read("11:00–11:30", recorded = false)) },
            { assertNull(read("10:30–11:00 · Recorded", recorded = true)) },
            { assertNull(read(null, recorded = true)) },
            { assertEquals(at("00:00").plus(Duration.ofDays(1)), RecordedParts.read(day, "23:30–24:00", "23:30–24:00", true)?.single()?.end) },
        )
    }

    @Test
    fun acceptsAGapThatMatchesTheOutageToTheMinute() {
        assertEquals(emptyList<String>(), problems(part("10:30", "11:00"), part("11:00", "11:07"), part("11:18", "11:30")))
        assertEquals(emptyList<String>(), problems(part("10:30", "11:00"), part("11:00", "11:08"), part("11:19", "11:30")))
    }

    @Test
    fun acceptsRecoveryBetweenPlugAndOnlineAndAllowsForEarlyClock() {
        fun errors(restart: String) = RecordedParts.gapProblems(
            Coverage(listOf(part("10:30", "11:06"), part(restart, "11:30"))),
            at("11:07:20"), at("11:16"), at("11:30"), Duration.ofMinutes(10), at("11:20"),
        )
        assertEquals(emptyList<String>(), errors("11:18"))
        assertEquals(listOf(GAP), errors("11:14"))
        assertEquals(listOf(AFTER), errors("11:22"))
    }

    @Test
    fun reportsEachWrongPartOfTheTimeline() {
        assertAll(
            { assertEquals(listOf(GAP), problems(part("10:30", "11:30"))) },
            { assertEquals(listOf(GAP), problems(part("10:30", "11:07"), part("11:12", "11:13"), part("11:18", "11:30"))) },
            { assertEquals(listOf(BEFORE), problems(part("10:30", "11:02"), part("11:18", "11:30"))) },
            { assertEquals(emptyList<String>(), problems(part("11:18", "11:30"), before = null)) },
            { assertEquals(listOf(AFTER), problems(part("10:30", "11:07"), part("11:18", "11:25"))) },
            { assertEquals(listOf(AFTER), problems(part("10:30", "11:07"), part("11:22", "11:30"))) },
        )
    }

    /** Web mở lại 11:12, hạn 10 phút. Giờ khởi động lại ghi 11:05 chỉ hợp lệ khi bản ghi còn tới lúc đó. */
    @Test
    fun restartTimeIsDoubtedWhenRecordingStoppedEarlier() {
        fun doubted(vararg shown: Interval, reopened: String = "11:12") =
            RecordedParts.dependsOnWrittenTime(shown.toList(), at("11:05"), at(reopened), Duration.ofMinutes(10))
        assertAll(
            { assertTrue(doubted(part("10:30", "11:00"), part("11:00", "11:01"), part("11:13", "11:30"))) },
            { assertFalse(doubted(part("10:30", "11:00"), part("11:00", "11:04"), part("11:13", "11:30"))) },
            { assertFalse(doubted(part("10:30", "11:01"), part("11:13", "11:30"), reopened = "11:10")) },
            { assertTrue(doubted(part("11:13", "11:30")), "không có bản ghi nào trước giờ khởi động lại") },
        )
    }

    @Test
    fun findsTheStartOfTheSegmentThatOwnsTheFile() {
        val result = ApiResult(200, """{"segments":[{"id":"a.mp4","start":"2026-12-26T06:00:00+07:00"},{"id":"b.mp4","start":"2026-12-26T06:30:00+07:00","previous":"a.mp4"}]}""")
        assertAll(
            { assertEquals("2026-12-26T06:30:00+07:00", CameraRecordingSpec.startOf(result, "b.mp4")) },
            { assertNull(CameraRecordingSpec.startOf(result, "a.mp4"), "hai đoạn cùng nhắc một tệp thì không biết đoạn nào") },
            { assertNull(CameraRecordingSpec.startOf(result, "c.mp4")) },
            { assertNull(CameraRecordingSpec.startOf(ApiResult(200, "not json"), "a.mp4")) },
        )
    }

    @Test
    fun remembersTheLastTimeTheCameraCameBack() {
        val states = ArrayDeque(listOf("Online", "offline", null, "Online", "Offline", "ONLINE", "online"))
        val watch = CameraStatusWatch { states.removeFirst() }
        val start = at("11:00")
        fun step(second: Long) = watch.observe(start.plusSeconds(second))
        step(0)
        assertNull(watch.lostAt, "chưa mất kết nối thì Online không phải là Online lại")
        (1L..3L).forEach(::step)
        assertEquals(start.plusSeconds(3), watch.backAt)
        (4L..6L).forEach(::step)
        assertAll(
            { assertEquals(start.plusSeconds(1), watch.lostAt) },
            { assertEquals(start.plusSeconds(4), watch.lostUntil, "lần đọc cuối còn mất kết nối") },
            { assertEquals(start.plusSeconds(3), watch.firstBackAt) },
            { assertEquals(start.plusSeconds(5), watch.backAt) },
        )
    }

    @Test
    fun readsTheClockOrTheMissingClock() {
        assertAll(
            { assertEquals(LocalTime.of(10, 5, 12), ClockReading.parse("\uFEFF10:05:12\n")?.time) },
            { listOf("không thấy", "Khong thay", "KHÔNG-THẤY").forEach { text -> assertEquals(true, ClockReading.parse(text)?.let { it.time == null }, text) } },
            { listOf("", "10:05", "25:05:12", "10:05:12 11:05:12", "thấy").forEach { assertNull(ClockReading.parse(it), it) } },
        )
    }

    @Test
    fun measuresTheOffsetAcrossMidnight() {
        fun offset(shown: String, actual: String) = ClockReading.offsetSeconds(LocalTime.parse(shown), LocalTime.parse(actual))
        assertAll(
            { assertEquals(6, offset("10:05:18", "10:05:12")) },
            { assertEquals(-5, offset("10:05:07", "10:05:12")) },
            { assertEquals(4, offset("00:00:02", "23:59:58")) },
            { assertEquals(-4, offset("23:59:58", "00:00:02")) },
        )
    }

    /** Mất kết nối 11:07:20, Online lại 11:18:40, xét tới 11:30. */
    private fun problems(vararg shown: Interval, before: Duration? = Duration.ofMinutes(10)): List<String> =
        RecordedParts.gapProblems(Coverage(shown.toList()), at("11:07:20"), at("11:18:40"), at("11:30"), before)

    private fun read(tooltip: String?, recorded: Boolean) = RecordedParts.read(day, "11:00–11:30", tooltip, recorded)
    private fun part(start: String, end: String) = Interval(at(start), at(end))
    private fun at(time: String): Instant = day.atTime(LocalTime.parse(time)).atZone(VN_ZONE).toInstant()

    private companion object {
        const val GAP = "khoảng mất ghi vẫn nằm trong phần có bản ghi"
        const val BEFORE = "phần trước lúc mất ghi không có bản ghi"
        const val AFTER = "phần sau khi camera Online không có bản ghi"
    }
}
