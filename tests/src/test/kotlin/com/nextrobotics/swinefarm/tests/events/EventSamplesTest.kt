package com.nextrobotics.swinefarm.tests.events

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class EventSamplesTest {
    @Test
    fun eachDistributionHasItsOwnBoundaryAndIds() {
        fun sample(n: Int, slow: Int) = "eventId,processingSeconds\n" +
            (1..n).joinToString("\n") { "E$it," + if (it <= slow) "3.1" else "3" }
        fun read(n: Int, slow: Int) = EventSamples.timings(sample(n, slow), "processingSeconds")
        assertEquals(3.0, EventSamples.p95(read(100, 5).values))
        assertEquals(3.1, EventSamples.p95(read(100, 6).values))
        for (n in listOf(99, 101)) assertThrows(IllegalArgumentException::class.java) { read(n, 0) }
        assertThrows(IllegalArgumentException::class.java) { EventSamples.timings(sample(100, 0), "alertResponseSeconds") }
        assertThrows(IllegalArgumentException::class.java) {
            EventSamples.timings(sample(100, 0).replace("E100,", "E1,"), "processingSeconds")
        }
    }

    @Test
    fun historyMustCoverTheSameRunAndEveryMinute() {
        val csv = "run,time,cpu,gpu,ram,web,manual,unrecovered\n" +
            (0 until 4320).joinToString("\n") { "r,${it * 60000},60,61,59,true,0,0" }
        assertEquals(mapOf("cpu" to 60.0, "gpu" to 61.0, "ram" to 59.0), EventSamples.history(csv, "r", 0))
        assertThrows(IllegalArgumentException::class.java) { EventSamples.history(csv, "other", 0) }
        assertThrows(IllegalArgumentException::class.java) { EventSamples.history(csv.replace(",60000,", ",0,"), "r", 0) }
    }

    @Test
    fun evidenceExcludesDisconnectedCamera() {
        assertEquals(listOf(1, 2, 4, 5, 6), EventSamples.evidenceIds((1..12).toList()))
    }
}
