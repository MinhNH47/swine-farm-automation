package com.nextrobotics.swinefarm.tests.vehicle

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.Instant
import java.time.LocalDate

class EventBoardTest {
    private val day = LocalDate.of(2026, 12, 25)
    private val before = EventBoard(day, listOf(event("1", "High")), mapOf("1" to "EVT-1", "0" to "EVT-0 $PLATE"), listOf(5, 2, 3), 20.0, listOf(8, 2))

    private fun event(id: String, severity: String, title: String = "PPE", camera: String = "OTHER", time: String = "09:00:00") =
        JsonParser.parseString("""{"id":"$id","severity":"$severity","title":"$title","cameraId":"$camera","ts":"2026-12-25T$time+07:00"}""").asJsonObject

    private fun later(vararg events: JsonObject, counts: List<Int> = before.counts) =
        before.copy(events = events.toList() + before.events, counts = counts)

    private fun scope(doubt: (JsonObject) -> String? = { null }) =
        PassScope(PLATE, Instant.parse("2026-12-25T01:30:00Z"), setOf("GATE"), "Gate zone", doubt)

    private fun change(later: EventBoard, scope: PassScope = scope()) =
        before.changeTo(later, scope).let { it.failures.size to it.unclear.size }

    @Test
    fun lowEventOfThePassIsAllowed() = assertEquals(0 to 0, change(later(event("2", "Low", "Xe $PLATE", "GATE"))))

    @Test
    fun boxCountingThePassFails() {
        assertEquals(1 to 0, change(later(event("2", "Low", "Xe $PLATE"), counts = listOf(6, 2, 3))))
        // Có event khác cùng lúc: box tăng 2 mà event khác chỉ có 1
        assertEquals(1 to 0, change(later(event("2", "Medium"), counts = listOf(7, 2, 4))))
        assertEquals(1 to 0, change(later().copy(rate = 25.0)))
    }

    @Test
    fun listedEventOfThePassFails() {
        assertEquals(3 to 0, change(later(event("2", "Medium", "Xe 59X11234"), counts = listOf(6, 2, 4))))
        assertEquals(1 to 0, change(later().copy(rows = before.rows + ("2" to "EVT-2 $PLATE"))))
    }

    @Test
    fun otherEventsExplainTheBoxes() {
        assertEquals(0 to 0, change(later(event("2", "High"), event("3", "Medium"), counts = listOf(7, 3, 4))))
        assertEquals(0 to 1, change(later().copy(rate = 25.0, closed = listOf(8, 3))))
    }

    @Test
    fun unclearIsNotAPass() {
        assertEquals(0 to 2, change(later(event("2", "Medium"))))
        assertEquals(0 to 1, change(later(counts = listOf(0, 0, 0)).copy(day = day.plusDays(1))))
        assertEquals(0 to 1, change(before.copy(events = listOf(event("2", "Medium")), counts = listOf(60, 2, 58))))
    }

    @Test
    fun areaEventWithoutPlateBelongsToThePass() {
        val atCamera = event("2", "Medium", camera = "GATE")
        val inZone = event("3", "High").apply { addProperty("zone", "Gate zone") }
        val elsewhere = event("4", "Critical")
        listOf(atCamera, inZone).forEach { assertTrue(scope().owns(it)) }
        assertFalse(scope().owns(elsewhere))
        assertEquals(null, scope().doubtOf(elsewhere))
        assertEquals(3 to 0, change(later(atCamera, counts = listOf(6, 2, 4))))
        // Mức Low không hiện trên web nên không tính là event của lượt
        assertEquals(0 to 0, change(later(event("2", "Low", camera = "GATE"))))
    }

    @Test
    fun areaEventThatMayBelongToAnotherPassIsUnclear() {
        val atCamera = event("2", "Medium", camera = "GATE")
        assertEquals(0 to 1, change(later(atCamera, counts = listOf(6, 2, 4)), scope { "chưa rõ" }))
        assertEquals(0 to 1, change(later(event("2", "Medium", camera = "GATE", time = "08:00:00"), counts = listOf(6, 2, 4))))
        assertFalse(scope { "chưa rõ" }.owns(atCamera))
        assertTrue(scope { "chưa rõ" }.owns(event("2", "Medium", "Xe $PLATE")))
    }

    @Test
    fun eventWithoutPlateNeedsTypeAndSinglePass() {
        val event = event("2", "Medium", camera = "GATE").apply { addProperty("eventType", "TYPE_A") }
        fun sure(types: List<String>?, vararg passes: String?, source: JsonObject = event) =
            PassScope.doubtWithoutPlate(source, types, passes.toList(), PLATE) == null
        assertTrue(sure(listOf("type_a", "TYPE_B"), "59X11234"))
        assertFalse(sure(null, PLATE))
        assertFalse(sure(listOf("TYPE_B"), PLATE))
        assertFalse(sure(listOf("TYPE_A"), PLATE, "60C-50001"))
        assertFalse(sure(listOf("TYPE_A"), "60C-50001"))
        assertFalse(sure(listOf("TYPE_A"), PLATE, source = event("2", "Medium")))
    }

    @Test
    fun arrivalsSkipLowAndKnownEvents() {
        val found = before.arrivals(listOf(event("1", "High"), event("2", "Low"), event("3", "Critical")))
        assertTrue(found.map { it.get("id").asString } == listOf("3"))
    }

    private companion object {
        const val PLATE = "59X1-1234"
    }
}
