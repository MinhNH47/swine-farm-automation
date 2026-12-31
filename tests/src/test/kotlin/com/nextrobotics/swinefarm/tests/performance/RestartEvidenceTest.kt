package com.nextrobotics.swinefarm.tests.performance

import com.nextrobotics.swinefarm.tests.playback.ServerWatch
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.opentest4j.TestAbortedException
import java.time.Duration
import java.time.Instant

class RestartEvidenceTest {
    @Test
    fun liveLoginAndOneMissAreNotRecovery() {
        var live = true
        val watch = ServerWatch({ live }, { true })
        watch.observe()
        live = false
        watch.observe()
        live = true
        watch.observe()
        assertThrows(TestAbortedException::class.java) { restartClock(Instant.EPOCH, watch) }
        assertNull(watch.reopenedAt)
    }

    @Test
    fun outageAndResetAreBothRequired() {
        var live = false
        val watch = ServerWatch({ live }, { true })
        repeat(2) { watch.observe() }
        live = true
        watch.observe()
        assertNotNull(watch.reopenedAt)
        assertThrows(TestAbortedException::class.java) { restartClock(Instant.MAX, watch) }
        val clock = restartClock(Instant.EPOCH, watch)
        val elapsed = Duration.between(clock.earliest, clock.earliest.plusSeconds(121))
        assertTrue(resetObserved(60, 2, elapsed))
        assertFalse(resetObserved(60, 62, elapsed))
        assertFalse(resetObserved(60, 3, elapsed))
    }
}
