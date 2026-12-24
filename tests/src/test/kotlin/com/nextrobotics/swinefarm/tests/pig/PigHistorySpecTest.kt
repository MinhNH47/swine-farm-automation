package com.nextrobotics.swinefarm.tests.pig

import com.nextrobotics.swinefarm.api.spec.PigHistorySpec
import com.nextrobotics.swinefarm.api.spec.PigHistorySpec.Entry
import com.nextrobotics.swinefarm.core.base.ApiResult
import java.time.LocalDate
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.opentest4j.TestAbortedException

class PigHistorySpecTest {
    private val fields = PigHistorySpec.Fields("saved", "expected", "camera", "batch")
    private val day = LocalDate.of(2026, 12, 24)
    private val sample = """{"sessionId":"CNT-1","batch":"A","camera":"C","direction":"in","expected":5,
        "aiCount":3,"startTime":"2026-12-23T16:00:00Z","stopTime":"2026-12-23T17:00:00Z","saved":true}"""

    private fun parse(vararg rows: String) = PigHistorySpec.entries(
        ApiResult(200, """{"items":[${rows.joinToString()}]}"""), fields)

    @Test
    fun midnightAndSameBatch() {
        val other = sample.replace("CNT-1", "CNT-2").replace("\"in\"", "\"out\"").replace(":3,", ":7,")
        val matched = sample.replace("CNT-1", "CNT-3").replace(":3,", ":5,")
        val rows = requireNotNull(parse(sample, other, matched))
        assertEquals(listOf(-2, 2, 0), rows.map { it.diff })
        assertEquals(listOf(3L, 15L, 2L), PigHistorySpec.totals(rows, day))
        assertEquals(listOf(0L, 0L, 0L), PigHistorySpec.totals(rows, day.minusDays(1)))
    }

    @Test
    fun excludesUnsaved() {
        val stopped = sample.replace("true", "false")
        val running = stopped.replace("CNT-1", "CNT-2").replace("\"2026-12-23T17:00:00Z\"", "null")
        assertEquals(listOf(0L, 0L, 0L), PigHistorySpec.totals(requireNotNull(parse(stopped, running)), day))
    }

    @Test
    fun missingDataIsNotZero() {
        for (field in listOf("saved", "aiCount", "expected", "sessionId", "direction", "startTime", "stopTime", "camera", "batch"))
            assertNull(parse(sample.replace(field, "missing")))
        val stopped = sample.replace("true", "false")
        for (bad in listOf("0", "{}", "\"\"", "false"))
            assertNull(parse(stopped.replace("\"2026-12-23T17:00:00Z\"", bad)))
        assertNull(parse(sample, sample))
        assertNull(parse(sample.replace("true", "1")))
        assertNull(PigHistorySpec.entries(ApiResult(200, "{}"), fields))
        assertEquals(emptyList<Entry>(), parse())
    }

    @Test
    fun regionRequiresAllFields() {
        val fields = listOf("points", "anchor", "frames")
        val json = """{"points":[[0,0],[1,0],[1,1]],"anchor":"bottom","frames":3}"""
        fun region(body: String) = PigHistorySpec.region(ApiResult(200, body), fields)
        assertEquals(PigHistorySpec.Region(3, "bottom", 3), region(json))
        fields.forEach { assertNull(region(json.replace(it, "absent"))) }
        assertNull(region(json.replace("[1,0]", "null")))
        assertNull(region(json.replace(":3", ":2.5")))
    }

    @Test
    fun cleanupRetainsOriginalFailure() {
        val error = AssertionError("initial")
        val caught = assertThrows(AssertionError::class.java) {
            withRecovery("restore", { throw TestAbortedException("late") }) { throw error }
        }
        assertSame(error, caught)
        assertEquals("restore", caught.suppressed.single().message)
    }

    @Test
    fun missingRestoreFailsEvenAfterAbort() {
        val caught = assertThrows(AssertionError::class.java) {
            withRecovery("restore", { throw TestAbortedException("late") }) { throw TestAbortedException("missing") }
        }
        assertEquals("restore", caught.message)
        assertEquals("missing", caught.suppressed.single().message)
    }

    @Test
    fun exactTolerance() {
        assertTrue(PigHistorySpec.withinTolerance(49, 50))
        assertTrue(PigHistorySpec.withinTolerance(51, 50))
        assertFalse(PigHistorySpec.withinTolerance(48, 49))
        assertFalse(PigHistorySpec.withinTolerance(50, 49))
        assertFalse(PigHistorySpec.withinTolerance(0, 0))
        assertFalse(PigHistorySpec.withinTolerance(0, Int.MAX_VALUE))
        assertTrue(PigHistorySpec.withinTolerance(Int.MAX_VALUE, Int.MAX_VALUE))
    }
}
