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
        val log = log("21:14:32 -> 21:14:36", "21:14:33 -> 21:15:50")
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
        assertNull(log("21:14:35 -> 21:14:38", "khong-bat").sirenStart(published))
        assertEquals("bật sau 6 giây", log("21:14:36 -> 21:14:39", "khong-bat").sirenStart(published))
        assertNull(log("khong-bat", "21:15:40 -> van-bat").lightStart(published, Duration.ofSeconds(70)))
        assertEquals("bật sau 71 giây", log("khong-bat", "21:15:41 -> van-bat").lightStart(published, Duration.ofSeconds(70)))
    }

    @Test
    fun sirenLengthAndRepeatAreChecked() {
        fun once(siren: String) = log(siren, "khong-bat").sirenOnce()
        assertNull(once("21:14:32 -> 21:14:35"))
        assertNull(once("21:14:32 -> 21:14:37"))
        assertEquals("phát 2 giây", once("21:14:32 -> 21:14:34"))
        assertEquals("phát 5.5 giây", once("21:14:32 -> 21:14:37.5"))
        assertEquals("phát 2 lần", once("21:14:32 -> 21:14:36, 21:14:50 -> 21:14:54"))
        assertEquals("chưa tự tắt", once("21:14:32 -> van-bat"))
    }

    @Test
    fun lightMustStayOnUntilTheEventIsHandled() {
        val handled = at("21:15:48").plusMillis(900)
        fun until(light: String) = log("khong-bat", light).lightUntil(handled)
        assertNull(until("21:14:33 -> 21:15:48"))
        assertEquals("tắt trước đó 8 giây", until("21:14:33 -> 21:15:40"))
        assertEquals("vẫn sáng", until("21:14:33 -> van-bat"))
        assertEquals("sáng 2 lượt", until("21:14:33 -> 21:15:00, 21:15:10 -> 21:15:50"))
    }

    @Test
    fun deviceThatWasAlreadyOnIsEarly() {
        assertEquals(listOf("den"), log("21:14:30 -> 21:14:34", "21:14:29 -> 21:15:50").early(published))
        assertEquals(listOf("loa", "den"), log("21:14:20 -> 21:14:24", "21:14:20 -> van-bat").early(published))
    }

    @Test
    fun periodCoversItsOwnEnds() {
        val period = log("21:14:32 -> 21:14:36", "khong-bat").siren.single()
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
            "loa = 21:14:32\nden = khong-bat",
            "loa = 21:14 -> 21:15\nden = khong-bat",
            "loa = 21:14:36 -> 21:14:32\nden = khong-bat",
            "loa = 21:14:32 -> van-bat, 21:14:50 -> 21:14:54\nden = khong-bat",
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
