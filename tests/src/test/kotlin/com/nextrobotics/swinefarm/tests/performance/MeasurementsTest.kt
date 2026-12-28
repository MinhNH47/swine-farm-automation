package com.nextrobotics.swinefarm.tests.performance

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class MeasurementsTest {
    private fun data(header: String, records: List<String>) =
        Measurement("a", 4, listOf("run,$header") + records.map { "a,$it" })

    @Test
    fun nearestRank() {
        assertEquals(48, p95((50 downTo 1).toList()))
        assertEquals(19, p95((1..20).toList()))
        assertThrows(IllegalArgumentException::class.java) { p95(emptyList<Int>()) }
    }

    @Test
    fun hold() {
        val header = "timeStamp,allThreads,elapsed,success,responseCode"
        fun sample(ms: Int = 2000, code: Int = 200, n: Int = 600) =
            data(header, List(n) { "${it * 1000},10,$ms,true,$code" })
        sample().jmeter(10, 0)
        assertThrows(AssertionError::class.java) { sample(2001).jmeter(10, 0) }
        assertThrows(AssertionError::class.java) { sample(code = 429).jmeter(10, 0) }
        assertThrows(IllegalArgumentException::class.java) { sample(n = 550).jmeter(10, 0) }
        assertThrows(IllegalArgumentException::class.java) { sample().jmeter(20, 0) }
        assertThrows(IllegalArgumentException::class.java) { sample(-1).jmeter(10, 0) }
    }

    @Test
    fun usage() {
        fun sample(gpu: String = "60", n: Int = 600) =
            data("time,level,cpu,gpu,ram", List(n) { "${it * 1000},30,60,$gpu,60" })
        sample().resources(30, 0)
        assertThrows(AssertionError::class.java) { sample("60.1").resources(30, 0) }
        assertThrows(IllegalArgumentException::class.java) { sample(n = 599).resources(30, 0) }
        assertThrows(IllegalArgumentException::class.java) { sample("NaN").resources(30, 0) }
        assertThrows(IllegalArgumentException::class.java) { sample().resources(30, 1000) }
    }

    @Test
    fun pairs() {
        val ids = List(50) { it.toString() }
        fun sample(ms: Int = 3000, n: Int = 50) =
            data("id,frame,shown", List(n) { "$it,${it * 10000},${it * 10000 + ms}" })
        assertEquals(3000L, sample().pairs(ids))
        assertTrue(sample(3001).pairs(ids) > 3000)
        for (n in listOf(49, 51)) assertThrows(AssertionError::class.java) { sample(n = n).pairs(ids) }
        assertThrows(AssertionError::class.java) { sample().pairs(ids.drop(1) + "x") }
        assertThrows(IllegalArgumentException::class.java) { sample(-1).pairs(ids) }
        assertThrows(IllegalArgumentException::class.java) { Measurement("b", 4, sample().lines).pairs(ids) }
    }

    @Test
    fun spacedRequestsAndQuotedMessages() {
        val header = "timeStamp,allThreads,elapsed,success,responseCode,failureMessage"
        val records = List(120) { "${it * 5000},10,50,true,200,\"note, \"\"quoted\"\"\"" }
        data(header, records).jmeter(10, 0)
        assertThrows(IllegalArgumentException::class.java) {
            data(header, records.filterIndexed { i, _ -> i !in 10..20 }).jmeter(10, 0)
        }
        assertThrows(AssertionError::class.java) {
            data(header, listOf("0,9,20,true,200,", "bad", "5000,10,20,false,429,\"retry, later\"")).jmeter(10, 0)
        }
    }

    @Test
    fun malformedSamplesDoNotHideExcessUsage() {
        val header = "time,level,cpu,gpu,ram"
        val records = List(600) { "${it * 1000},10,60,61,60" }.toMutableList()
        records[0] = "bad"
        assertThrows(AssertionError::class.java) { data(header, records).resources(10, 0) }
        assertThrows(IllegalArgumentException::class.java) { data(header, records).resources(20, 0) }
    }
}
