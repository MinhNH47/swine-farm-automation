package com.nextrobotics.swinefarm.tests.support

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import java.time.Duration
import java.time.Instant
import java.time.LocalDate

class AlarmLogTest {
    @TempDir
    private lateinit var files: Path

    private val day = LocalDate.of(2026, 12, 20)
    private val now = at("21:30:00")
    private val published = at("21:14:30").plusMillis(700)

    private fun at(clock: String): Instant = Instant.parse("${day}T$clock+07:00")

    private fun log(siren: String, light: String): AlarmLog {
        val log = AlarmLog.parse("loa = $siren\nden = $light\n", day, now)
        assertNotNull(log)
        return log
    }

    @Test
    fun turnThatFollowsTheRulePasses() {
        val log = log("21:14:32.0 -> 21:14:36.0", "21:14:33 -> 21:15:50")
        assertNull(log.sirenStart(published))
        assertNull(log.lightStart(published))
        assertNull(log.sirenOnce())
        assertNull(log.lightUntil(at("21:15:48")))
        assertEquals(emptyList<String>(), log.early(published))
    }

    @Test
    fun deviceThatStaysOffIsReported() {
        val log = log("khong-bat", "khong-bat")
        assertEquals(listOf("không bật", "không bật"), listOf(log.sirenStart(published), log.lightStart(published)))
        assertEquals("phát 0 lần", log.sirenOnce())
        assertEquals("sáng 0 lượt", log.lightUntil(at("21:15:48")))
        assertEquals(0, log.siren.size + log.light.size)
    }

    @Test
    fun limitsAreMeasuredFromThePublishedSecond() {
        assertNull(log("21:14:35.0 -> 21:14:38.0", "khong-bat").sirenStart(published))
        assertEquals("bật sau 6 giây", log("21:14:36.0 -> 21:14:39.0", "khong-bat").sirenStart(published))
        assertNull(log("khong-bat", "21:15:40 -> van-bat").lightStart(published, Duration.ofSeconds(70)))
        assertEquals("bật sau 71 giây", log("khong-bat", "21:15:41 -> van-bat").lightStart(published, Duration.ofSeconds(70)))
    }

    @Test
    fun sirenLengthAndRepeatAreChecked() {
        fun once(siren: String) = log(siren, "khong-bat").sirenOnce()
        assertNull(once("21:14:32.0 -> 21:14:35.0"))
        assertNull(once("21:14:32.0 -> 21:14:37.0"))
        assertEquals("phát 2 giây", once("21:14:32.0 -> 21:14:34.0"))
        assertEquals("phát 5.5 giây", once("21:14:32.0 -> 21:14:37.5"))
        assertEquals("phát 2 lần", once("21:14:32.0 -> 21:14:36.0, 21:14:50.0 -> 21:14:54.0"))
        assertEquals("chưa tự tắt", once("21:14:32.0 -> van-bat"))
    }

    @Test
    fun lightMustStayOnUntilTheEventIsHandled() {
        val handled = at("21:15:48").plusMillis(900)
        fun until(light: String) = log("khong-bat", light).lightUntil(handled)
        assertNull(until("21:14:33 -> 21:15:48"))
        assertEquals("tắt trước đó 8 giây", until("21:14:33 -> 21:15:40"))
        assertEquals("tắt trước đó 1 giây", until("21:14:33 -> 21:15:47"))
        assertEquals("vẫn sáng", until("21:14:33 -> van-bat"))
        assertEquals("sáng 2 lượt", until("21:14:33 -> 21:15:00, 21:15:10 -> 21:15:50"))
    }

    @Test
    fun lightThatGoesOffTooLateIsReported() {
        val handled = at("21:15:40")
        fun until(off: String) = log("khong-bat", "21:14:33 -> $off").lightUntil(handled)
        assertNull(until("21:15:50"))
        assertEquals("tắt sau 11 giây", until("21:15:51"))
        assertEquals("tắt sau 500 giây", until("21:24:00"))
    }

    @Test
    fun tenthsCountForTheSirenLengthOnly() {
        fun turn(siren: String) = log(siren, "khong-bat")
        assertEquals("phát 5.9 giây", turn("21:14:32.0 -> 21:14:37.9").sirenOnce())
        assertEquals("phát 2.1 giây", turn("21:14:32.9 -> 21:14:35.0").sirenOnce())
        assertNull(turn("21:14:32.4 -> 21:14:37.4").sirenOnce())
        // Giờ publish chỉ có tới giây nên loa phát ở 35.4 vẫn trong 5 giây
        val late = turn("21:14:35.4 -> 21:14:39.0")
        assertNull(late.sirenStart(published))
        assertEquals("bật sau 6 giây", turn("21:14:36.1 -> 21:14:39.5").sirenStart(published))
        assertTrue(late.siren.single().covers(at("21:14:35")))
        assertNull(AlarmLog.parse("loa = 21:14:32,4 -> 21:14:36,5\nden = khong-bat", day, now))
    }

    @Test
    fun secondEventIsPublishedWhileTheSirenSounds() {
        val tenths = (0L..900L step 100).toList()
        // Lượt đo và lượt này publish ở phần lẻ khác nhau của giây, test chỉ giữ giờ đã bỏ phần lẻ
        for (measuredAt in tenths) for (publishedAt in tenths) for (delay in listOf(0L, 700L, 4_000L)) {
            val measured = Duration.ofMillis(measuredAt + delay)
            val siren = at("21:14:30").plusMillis(publishedAt + delay)
            val second = AlarmLog.whileSirenSounds(at("21:14:30"), measured)
            assertTrue(second >= siren && second < siren.plusSeconds(3), "$measuredAt, $publishedAt, $delay")
        }
        assertEquals("1.4", log("21:14:31.4 -> 21:14:35.0", "khong-bat").sirenDelay(at("21:14:30")))
        assertNull(log("khong-bat", "khong-bat").sirenDelay(at("21:14:30")))
    }

    @Test
    fun deviceThatWasAlreadyOnIsEarly() {
        assertEquals(listOf("den"), log("21:14:30.0 -> 21:14:34.0", "21:14:29 -> 21:15:50").early(published))
        assertEquals(listOf("loa", "den"), log("21:14:20.0 -> 21:14:24.0", "21:14:20 -> van-bat").early(published))
    }

    @Test
    fun deviceIsCountedOnlyWhenItSwitchesOnInsideTheWindow() {
        val log = log("21:14:32.4 -> 21:14:36.0", "21:14:20 -> van-bat")
        assertEquals(listOf("loa"), log.switchedOn(published), "đèn đã sáng từ trước")
        assertEquals(listOf("loa", "den"), log.switchedOn(at("21:14:20")))
        assertEquals(emptyList<String>(), log.switchedOn(published, at("21:14:32")), "đúng mốc cuối là ngoài khoảng")
        assertEquals(listOf("loa"), log.switchedOn(published, at("21:14:33")))
        val sharp = log("21:14:32.0 -> 21:14:36.0", "21:14:32 -> van-bat")
        assertEquals(emptyList<String>(), sharp.switchedOn(published, at("21:14:32")), "bật đúng giây của mốc cuối là ngoài khoảng")
        assertEquals(listOf("loa", "den"), sharp.switchedOn(at("21:14:32")), "bật đúng giây của mốc đầu là trong khoảng")
        assertEquals(emptyList<String>(), log("khong-bat", "khong-bat").switchedOn(published))
    }

    @Test
    fun deviceStillOnAtTheEndIsLeftOn() {
        assertTrue(log("khong-bat", "21:14:33 -> van-bat").leftOn && log("21:14:32.0 -> van-bat", "khong-bat").leftOn)
        assertFalse(log("21:14:32.0 -> 21:14:36.0", "21:14:33 -> 21:15:50").leftOn || log("khong-bat", "khong-bat").leftOn)
    }

    @Test
    fun lightMustStayOnWithoutABreak() {
        assertTrue(log("khong-bat", "21:14:33 -> van-bat").litThrough(at("21:15:30")))
        assertTrue(log("khong-bat", "21:14:33 -> 21:15:30").litThrough(at("21:15:30")))
        assertFalse(log("khong-bat", "21:14:33 -> 21:15:00, 21:15:10 -> van-bat").litThrough(at("21:15:30")))
        assertFalse(log("khong-bat", "khong-bat").litThrough(at("21:15:30")))
    }

    @Test
    fun periodCoversItsOwnEnds() {
        val period = log("21:14:32.0 -> 21:14:36.0", "khong-bat").siren.single()
        assertTrue(period.covers(at("21:14:32")) && period.covers(at("21:14:36")))
        assertFalse(period.covers(at("21:14:31")) || period.covers(at("21:14:37")))
    }

    @Test
    fun wordsAreReadWithOrWithoutMarks() {
        val log = AlarmLog.parse("\uFEFFĐèn = 21:14:33 -> Vẫn bật\n\nLOA = Không bật", day, now)
        assertNotNull(log)
        assertEquals(0, log.siren.size)
        assertEquals(listOf(AlarmLog.Period(at("21:14:33"), null)), log.light)
    }

    @Test
    fun unusableTextIsRejected() {
        listOf(
            "loa = khong-bat",
            "loa = khong-bat\nloa = khong-bat",
            "loa = khong-bat\nden = khong-bat\ncoi = khong-bat",
            "loa = 21:14:32.0\nden = khong-bat",
            "loa = 21:14 -> 21:15\nden = khong-bat",
            "loa = 21:14:32 -> 21:14:36\nden = khong-bat",
            "loa = 21:14:32.4 -> 21:14:36\nden = khong-bat",
            "loa = 21:14:36.0 -> 21:14:32.0\nden = khong-bat",
            "loa = 21:14:32.0 -> van-bat, 21:14:50.0 -> 21:14:54.0\nden = khong-bat",
            "loa = khong-bat\nden = 21:14:33 -> 21:30:01",
            "loa = co\nden = khong",
            "loa =\nden =",
        ).forEach { assertNull(AlarmLog.parse(it, day, now), it) }
    }

    @Test
    fun malformedFileIsReportedAtOnce() {
        val request = InstallationCheckpoints(files, "TC").request("quan-sat", AlarmLog.NOTE)
        val rejected = mutableListOf<String>()
        assertNull(AlarmLog.read(request, day, rejected::add))
        Files.writeString(request.confirmed, "")
        assertNull(AlarmLog.read(request, day, rejected::add))
        assertEquals(0, rejected.size)
        Files.write(request.confirmed, "loa = không bật".toByteArray(Charsets.UTF_16))
        assertNull(AlarmLog.read(request, day, rejected::add))
        assertEquals(1, rejected.size)
        Files.writeString(request.confirmed, "loa = khong-bat\nden = khong-bat")
        assertNotNull(AlarmLog.read(request, day, rejected::add))
        assertEquals(1, rejected.size)
    }
}
