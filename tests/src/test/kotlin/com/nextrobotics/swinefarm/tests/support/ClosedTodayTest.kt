package com.nextrobotics.swinefarm.tests.support

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.LocalDate

class ClosedTodayTest {
    private val day = LocalDate.of(2026, 12, 26)

    private fun event(severity: String, time: String): JsonObject =
        JsonParser.parseString("""{"severity":"$severity","ts":"$time"}""").asJsonObject

    @Test
    fun lowEventsAreLeftOut() {
        val events = listOf("Critical", "High", "Medium", "Low", "low").map { event(it, "2026-12-26T08:00:00+07:00") }
        assertEquals(events.take(3), ClosedToday.shown(events))
    }

    @Test
    fun onlyEventsOfTheVietnamDayAreCounted() {
        val events = listOf("2026-12-25T23:59:59+07:00", "2026-12-26T00:00:00+07:00", "2026-12-26T16:59:59Z")
            .map { event("High", it) }
        // Theo UTC thì chỉ có 1
        assertEquals(2, ClosedToday.count(events, day))
        assertNull(ClosedToday.count(events + event("High", ""), day))
    }

    @Test
    fun rateHasOneDecimalAndADashWithoutClosedEvents() {
        assertEquals(listOf("—", "0.0%", "33.3%", "66.7%", "100.0%"),
            listOf(ClosedToday(0, 0), ClosedToday(3, 0), ClosedToday(2, 1), ClosedToday(1, 2), ClosedToday(0, 1)).map { it.rate })
        assertEquals(ClosedToday(3, 3), ClosedToday(1, 2).plus(resolved = 2, falsePositive = 1))
    }

    @Test
    fun boxMustMoveFromTheRateBeforeTheLastChange() {
        fun problem(shown: (ClosedToday) -> String): String? {
            var closed = ClosedToday(2, 1)
            return rateProblem(closed, ClosedToday(2, 2), { shown(closed) }, { _, condition -> condition() }) { closed = ClosedToday(2, 2) }
        }
        assertNull(problem { it.rate })
        // Box đứng yên ở số trùng sẵn với tỷ lệ cuối
        assertEquals("trước lần đổi Status cuối đang là 50.0%, cần 33.3%", problem { "50.0%" })
        assertEquals("sau 5 giây đang là 33.3%, cần 50.0%", problem { "33.3%" })
    }

    @Test
    fun boxIsTimedFromTheLastChange() {
        val limits = mutableListOf<Long>()
        val changedAt = mutableListOf<Long>()
        rateProblem(ClosedToday(1, 0), ClosedToday(1, 1), { "0.0%" }, { started, _ -> limits.add(started) }) { changedAt.add(System.nanoTime()) }
        assertEquals(2, limits.size)
        assertTrue(limits[0] <= limits[1] && limits[1] <= changedAt.single())
    }
}
