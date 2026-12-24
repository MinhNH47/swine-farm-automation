package com.nextrobotics.swinefarm.tests.fmon

import com.nextrobotics.swinefarm.api.spec.MonitoringSpec
import com.nextrobotics.swinefarm.core.base.ApiResult
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.time.Instant
import java.time.LocalDate

class MonitoringOfflineTest {
    private fun parse(ids: IntRange, service: String = "face-monitoring") = MonitoringSpec.entries(
        ApiResult(200, ids.joinToString(",", "[", "]") { id ->
            val time = if (id == 0) "16:59:59" else "17:00:00"
            val result = if (id == 1) "Denied" else "Unknown"
            """{"s":"$service","id":$id,"t":"2026-12-23T${time}Z","cam":"X","p":"QA","type":"test","r":"$result"}"""
        }), "s|id|t|cam|p|type|r"
    )

    @Test
    fun midnightAndSameSecond() {
        assertEquals(listOf(101, 1, 100), MonitoringSpec.counts(requireNotNull(parse(0..101)), LocalDate.of(2026, 12, 24)))
    }

    @Test
    fun fullWindow() {
        assertEquals(listOf("6", "7"), arrivals(requireNotNull(parse(1..5)), requireNotNull(parse(3..7))).map { it.id })
    }

    @Test
    fun staleOrLateRowsDoNotProveArrival() {
        val start = Instant.EPOCH
        val expected = listOf(listOf("A", "12:00:01", "R", "X"))
        val stale = listOf(listOf("A", "12:00:00", "R", "X"))
        val other = listOf(listOf("A", "12:00:01", "R", "Y"))
        val samples = listOf(start to stale, start.plusSeconds(1) to other, start.plusMillis(5001) to expected)
        assertEquals(false, observedOnTime(samples, expected, start))
        assertEquals(true, observedOnTime(samples + (start.plusSeconds(5) to expected), expected, start))
    }

    @Test
    fun serviceAndMissingFields() {
        assertNull(parse(1..5, "faceid"))
        assertNull(MonitoringSpec.summary(ApiResult(200, "{}"), "a|b|c|d"))
        assertNull(MonitoringSpec.vertices(ApiResult(200, "{}"), "points"))
        assertEquals(0, MonitoringSpec.vertices(ApiResult(200, """{"points":[]}"""), "points"))
    }
}
