package com.nextrobotics.swinefarm.tests.events

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class EventSamplesTest {
    @Test
    fun allProcessingEventsBelongToTheRun() {
        val kinds = setOf("a", "b", "c", "d")
        val rows = (0..99).map { i -> com.google.gson.JsonObject().apply {
            addProperty("id", "E$i")
            addProperty("eventType", kinds.elementAt(i % 4))
            addProperty("ts", java.time.Instant.EPOCH.toString())
        } }
        assertTrue(EventSamples.belongsToRun(rows, kinds, 0))
        rows.last().addProperty("eventType", "other")
        assertFalse(EventSamples.belongsToRun(rows, kinds, 0))
        rows.last().addProperty("eventType", "a")
        for (ms in listOf(-1L, 72 * 3600000L)) {
            rows.last().addProperty("ts", java.time.Instant.ofEpochMilli(ms).toString())
            assertFalse(EventSamples.belongsToRun(rows, kinds, 0))
        }
    }

    @Test
    fun missingFileCannotHideSlowP95() {
        val missing = { throw org.opentest4j.TestAbortedException("CSV") }
        val slow = { (1..100).associate { "E$it" to if (it <= 6) 6.0 else 1.0 } }
        for (first in listOf(true, false)) {
            var checked = 0
            val error = assertThrows(AssertionError::class.java) {
                EventDetailTest().measureSamples(if (first) slow else missing, if (first) missing else slow,
                    { checked++ }, { a, b -> checked += a.size + b.size })
            }
            assertTrue(error.message.orEmpty().contains("P95"))
            assertEquals(101, checked)
        }
    }

    @Test
    fun evidenceRequiresFreshDecisionForThisId() {
        val now = java.time.Instant.parse("2026-12-29T01:00:00Z")
        fun read(line: String) = evidenceAnswer(line, "E1", now.minusSeconds(2), now)
        assertEquals(false, read("E1|$now|sai"))
        assertEquals(true, read("E1|$now|đúng"))
        assertNull(read(now.toString()))
        assertNull(read("E2|$now|đúng"))
        assertNull(read("E1|${now.minusSeconds(3)}|đúng"))
        assertNull(read("E1|${now.plusSeconds(1)}|đúng"))
    }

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
