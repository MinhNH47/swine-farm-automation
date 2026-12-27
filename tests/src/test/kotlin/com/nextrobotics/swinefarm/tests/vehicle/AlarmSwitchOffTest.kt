package com.nextrobotics.swinefarm.tests.vehicle

import com.nextrobotics.swinefarm.tests.support.InstallationCheckpoints
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import java.time.Duration
import java.time.Instant
import kotlin.concurrent.thread

/** Bài offline: nhờ tắt loa, đèn ở từng nơi. */
class AlarmSwitchOffTest {
    @TempDir
    private lateinit var files: Path

    private val checkpoints by lazy { InstallationCheckpoints(files, "TC") }

    private fun named(suffix: String): Path? = Files.walk(files).use { found -> found.filter { it.toString().endsWith(suffix) }.findFirst().orElse(null) }

    @Test
    fun everySpotIsAskedAndTheSilentOneIsReported() {
        val answers = thread {
            listOf(AlarmSpot.TST, AlarmSpot.GUARD).forEach { spot ->
                var ready = named("${spot.slug}.ready")
                while (ready == null) {
                    Thread.onSpinWait()
                    ready = named("${spot.slug}.ready")
                }
                Files.writeString(Path.of(ready.toString().removeSuffix("ready") + "confirmed"), Instant.now().toString())
            }
        }
        assertEquals(listOf(AlarmSpot.GATE), AlarmSwitchOff(checkpoints, Duration.ofSeconds(5)).ask("cuoi-ca", AlarmSpot.entries))
        answers.join()
        AlarmSpot.entries.forEach { spot ->
            val ready = named("tat-den-cuoi-ca-${spot.slug}.ready")
            assertTrue(ready != null && spot.title in Files.readString(ready), spot.title)
        }
    }

    /** Thời hạn tính chung: nhiều nơi không trả lời cũng chỉ chờ một lần. */
    @Test
    fun oneLimitCoversAllSpots() {
        val started = System.nanoTime()
        assertEquals(AlarmSpot.entries, AlarmSwitchOff(checkpoints, Duration.ofSeconds(1)).ask("luot-1", AlarmSpot.entries))
        assertTrue(Duration.ofNanos(System.nanoTime() - started) < Duration.ofMillis(2_500))
        assertEquals(emptyList<AlarmSpot>(), AlarmSwitchOff(checkpoints).ask("luot-2", emptyList()))
    }
}
