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
        val header = "timeStamp,allThreads,elapsed,success,responseCode,disconnects"
        fun sample(ms: Int = 2000, code: Int = 200, n: Int = 600) =
            data(header, List(n) { "${it * 1000},10,$ms,true,$code,0" })
        sample().jmeter(10, 0)
        val results = mutableListOf<Pair<Double, Long>>()
        sample(2001, 429).jmeter(10, 0) { error, ms -> results += error to ms }
        assertEquals(listOf(100.0 to 2001L), results)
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
        val header = "timeStamp,allThreads,elapsed,success,responseCode,disconnects,failureMessage"
        val records = List(120) { "${it * 5000},10,50,true,200,0,\"note, \"\"quoted\"\"\"" }
        data(header, records).jmeter(10, 0)
        assertThrows(IllegalArgumentException::class.java) {
            data(header, records.filterIndexed { i, _ -> i !in 10..20 }).jmeter(10, 0)
        }
        val failed = records.toMutableList()
        failed[0] = "0,10,20,false,Non HTTP response code,0,\"retry, later\""
        val results = mutableListOf<Pair<Double, Long>>()
        data(header, failed).jmeter(10, 0) { error, ms -> results += error to ms }
        assertEquals(listOf(100.0 / 120 to 50L), results)
        failed[1] = "bad"
        assertThrows(IllegalArgumentException::class.java) { data(header, failed).jmeter(10, 0) }
        failed[2] = "10000,9,20,true,200,1,"
        assertThrows(AssertionError::class.java) { data(header, failed).jmeter(10, 0) }
    }

    @Test
    fun sessionEvidence() {
        val header = "timeStamp,allThreads,elapsed,success,responseCode"
        val records = List(120) { (it * 5000).toString() + ",10,3000,false,429" }
        assertThrows(IllegalArgumentException::class.java) { data(header, records).jmeter(10, 0) }
        fun sample(value: String) = data("$header,disconnects", records.map { "$it,$value" })
        for (value in listOf("", "-1", "unknown")) {
            assertThrows(IllegalArgumentException::class.java) { sample(value).jmeter(10, 0) }
        }
        val results = mutableListOf<Pair<Double, Long>>()
        assertThrows(AssertionError::class.java) {
            sample("1").jmeter(10, 0) { error, ms -> results += error to ms }
        }
        assertEquals(listOf(100.0 to 3000L), results)
    }

    @Test
    fun simultaneousVideo() {
        val header = "id,mode,start,end,firstMs,disconnects"
        fun sample(first: Int = 15000, dropped: Int = 0, end: Int = 1800000) =
            List(30) { "$it," + (if (it < 2) "wall" else "single") + ",0,$end,$first,$dropped" }
        data(header, sample()).simulation(0)
        data("$header,freezes", sample().map { "$it,3" }).simulation(0)
        for (rows in listOf(sample(-1), sample(dropped = 1), sample(end = 1799999))) {
            assertThrows(AssertionError::class.java) { data(header, rows).simulation(0) }
        }
        assertThrows(IllegalArgumentException::class.java) { data(header, sample().drop(1)).simulation(0) }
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
