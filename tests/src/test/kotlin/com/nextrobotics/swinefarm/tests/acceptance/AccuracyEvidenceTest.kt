package com.nextrobotics.swinefarm.tests.acceptance

import com.nextrobotics.swinefarm.tests.performance.Measurement
import java.time.Instant
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class AccuracyEvidenceTest {
    @Test
    fun rejectsMissingExtraAndRepeatedTurns() {
        val standard = listOf(standard("a"), standard("b"))
        assertThrows(IllegalArgumentException::class.java) { pairTurns(standard, listOf(actual("a", "1"))) }
        assertThrows(IllegalArgumentException::class.java) { pairTurns(standard, listOf(actual("a", "1"), actual("c", "2"))) }
        assertThrows(IllegalArgumentException::class.java) { pairTurns(standard, listOf(actual("a", "1"), actual("b", "1"))) }
        assertThrows(IllegalArgumentException::class.java) { pairTurns(listOf(standard.first(), standard.first()), listOf(actual("a", "1"))) }
    }

    @Test
    fun pairsByKeyEvenWhenTheExportSortsDifferently() {
        val standard = listOf(standard("a"), standard("b"))
        assertEquals(listOf("1", "2"), pairTurns(standard, listOf(actual("b", "2"), actual("a", "1"))).map { it.second.id })
    }

    @Test
    fun excludesTheInclusiveToleranceBand() {
        assertEquals("Failed", timedOutcome(53))
        assertNull(timedOutcome(54))
        assertNull(timedOutcome(66))
        assertEquals("Passed", timedOutcome(67))
        assertThrows(IllegalStateException::class.java) { timedOutcome(-1) }
    }

    @Test
    fun matchesOnlyThePunctuationThePlateRequirementAllows() {
        assertEquals("51D67890", plateOf("51D-678.90"))
        assertNotEquals(plateOf("51D-678.90"), plateOf("51D-678.9"))
        assertNotEquals(plateOf("51D-678.90"), plateOf("51D/678.90"))
    }

    @Test
    fun exportsExactlyFiftyDistinctRecentRowsForPerformance() {
        val csv = listOf("run,id,recentRows") + (1..50).map { "R1,T$it,1" }
        assertEquals((1..50).map { "T$it" }, Measurement("R1", 2, csv).exportedTurns())
        assertThrows(AssertionError::class.java) { Measurement("R1", 2, csv.dropLast(1) + "R1,T49,1").exportedTurns() }
        assertThrows(AssertionError::class.java) { Measurement("R1", 2, csv.dropLast(1) + "R1,T50,2").exportedTurns() }
    }

    @Test
    fun checksEveryReceivedStrangerEvenIfTheRecognitionWasWrong() {
        val correct = actual("a", "1").copy(eventId = "E1", severity = "Critical", image = "image-1")
        val mistaken = actual("b", "2").copy(result = "Approved", eventId = "E2", severity = "Critical", image = "image-2")
        val rows = listOf(
            standard("a") to correct,
            standard("b") to mistaken,
            standard("blurred").copy(eligible = false) to actual("blurred", "3"),
            standard("missed") to actual("missed", ""),
            standard("known").copy(expected = "Approved") to actual("known", "4"),
        )
        assertTrue(monitoringStrangerEvidenceIsValid(rows))
        for (invalid in listOf(mistaken.copy(eventId = ""), mistaken.copy(eventId = correct.eventId),
            mistaken.copy(severity = "High"), mistaken.copy(image = ""))) {
            assertFalse(monitoringStrangerEvidenceIsValid(rows.map { (plan, actual) ->
                plan to if (actual.id == mistaken.id) invalid else actual
            }))
        }
    }

    private fun standard(key: String) = StandardTurn(key, "farm", "point", "subject", true, "Denied", 50, 0, "", "")
    private fun actual(key: String, id: String) = ActualTurn(key, id, Instant.EPOCH, 1, "Denied",
        "Unknown Face", "", "", "", "", "", 0, 0)
}
