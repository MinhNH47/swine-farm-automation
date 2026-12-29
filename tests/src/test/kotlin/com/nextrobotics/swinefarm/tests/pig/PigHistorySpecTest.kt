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
    fun wrongBatchFailsEvenWhenCountWouldTriggerRetry() {
        var attempts = 0
        assertThrows(AssertionError::class.java) {
            measuredSessions(50) { attempt ->
                attempts++
                if (attempt == 1) 49 to { assertEquals("batch", "wrong") } else 50 to {}
            }
        }
        assertEquals(1, attempts)
        assertEquals(2, measuredSessions(50) { attempt -> (48 + attempt) to {} })
    }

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
    fun exactSampleOnlyAndAtMostThreeAttempts() {
        var attempts = 0
        assertThrows(AssertionError::class.java) {
            measuredCounts(50) { attempts++; 49 to 0 }
        }
        assertEquals(3, attempts)
        assertEquals(2, measuredCounts(50) { 50 to if (it == 1) 1 else 0 })
        assertEquals(1, measuredCounts(50) { 50 to 0 })
        var errors = 0
        assertThrows(IllegalStateException::class.java) { measuredCounts(50) { errors++; error("UI") } }
        assertEquals(1, errors)
    }

    @Test
    fun reasonAndStatusBelongToOneSession() {
        fun read(rows: String) = PigHistorySpec.resultFields(ApiResult(200, "[$rows]"), "a", "result", "reason")
        val row = """{"sessionId":"a","result":"Discrepancy","reason":"ok"}"""
        assertEquals("Discrepancy" to "ok", read(row))
        assertNull(read("$row,$row"))
        assertNull(read(row.replace("\"a\"", "\"b\"")))
    }

    @Test
    fun clickMustNotUnlockCount() {
        for (editable in listOf(true, false)) {
            val action = if (editable) "this.contentEditable='true'" else ""
            com.nextrobotics.swinefarm.tests.support.withMarkup("""<section>
                <div><span>Difference</span><b>-5</b></div><div><span>Duration</span><b>01:20</b></div>
                <div><span>AI Count</span><b onclick="$action">50</b></div></section>""") {
                val page = com.nextrobotics.swinefarm.pages.pig.PigCountingPage(it)
                assertEquals("-5", page.resultValue("Difference"))
                assertEquals(!editable, page.countStaysReadOnly())
            }
        }
    }
}
