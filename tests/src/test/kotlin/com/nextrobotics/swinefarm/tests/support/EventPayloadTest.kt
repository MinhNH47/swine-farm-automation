package com.nextrobotics.swinefarm.tests.support

import com.google.gson.Gson
import com.nextrobotics.swinefarm.data.factory.TestDataFactory
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class EventPayloadTest {

    @Test
    fun fourSeveritiesReachTheJson() {
        listOf("Critical", "High", "Medium", "Low").forEach { level ->
            val json = Gson().toJsonTree(payload(level)).asJsonObject
            assertEquals(level, json["severity"].asString)
            assertEquals(setOf("eventType", "severity", "cameraId", "zone", "detectedObject", "ts"), json.keySet())
        }
    }

    @Test
    fun otherSeveritiesAreRejected() {
        listOf("Warning", "warning", "Info", "medium", "").forEach { level ->
            assertThrows<IllegalArgumentException>("Mức \"$level\"") { payload(level) }
        }
        assertThrows<IllegalArgumentException>("Đổi mức bằng copy") { payload("High").copy(severity = "Warning") }
    }

    private fun payload(level: String) = TestDataFactory.eventPayload("offline", level, cameraId = "CAM")
}
