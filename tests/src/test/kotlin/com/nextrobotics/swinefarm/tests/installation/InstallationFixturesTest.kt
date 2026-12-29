package com.nextrobotics.swinefarm.tests.installation

import com.nextrobotics.swinefarm.tests.installation.InstallationFixtures.Service
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import java.time.Instant

class InstallationFixturesTest {
    @Test
    fun framesRequireMatchingCamerasAndCurrentSourceTimes() {
        val start = Instant.parse("2026-12-29T01:00:00Z")
        val a = "A|01|f1|$start|f1|" + start.plusSeconds(10)
        val b = "B|02|f2|" + start.plusSeconds(5) + "|f2|" + start.plusSeconds(16)
        fun delays(vararg rows: String) = InstallationFixtures.frameDelays(
            rows.toList(), mapOf("A" to "01", "B" to "02"), start, start.plusSeconds(17))
        val result = delays(b, a).orEmpty()
        assertTrue(InstallationFixtures.onTime(result["A"]))
        assertEquals(11_000_000_000L, result["B"])
        assertFalse(InstallationFixtures.onTime(result["B"]))
        for (invalid in listOf(a, b.replace("|02|", "|03|"), b.replaceFirst("f2", "f3"),
            b.replace(start.plusSeconds(5).toString(), start.minusSeconds(1).toString()),
            b.replace(start.plusSeconds(16).toString(), start.plusSeconds(18).toString()))) {
            assertNull(delays(a, invalid))
        }
        assertNull(delays(a))
    }

    @Test
    fun everyTileMustAdvanceWithinTenSeconds() {
        assertTrue(InstallationFixtures.onTime(10_000_000_000L))
        assertFalse(InstallationFixtures.onTime(10_000_000_001L))
        assertFalse(InstallationFixtures.onTime(null))
    }

    @TempDir
    private lateinit var files: Path

    private fun inventory(farm: String, codes: Collection<String>): Path = Files.writeString(
        files.resolve("$farm-${codes.size}.json"),
        codes.joinToString(",", """{"farm":"$farm","edgeDevice":"edge","cameras":[""", "]}") {
            """{"cpCode":"$it","webId":"$it","name":"$it","zone":"zone","ip":"ip","hardwareDown":false}"""
        },
    )

    @Test
    fun assignmentTables() {
        val expected = mapOf(
            "TC1" to mapOf(Service.LPR to 4, Service.WASH to 4, Service.ISOLATION to 2, Service.DISINFECTION to 2,
                Service.PIG to 2, Service.FACE to 1, Service.MONITORING to 8, Service.PPE to 20),
            "TC2" to mapOf(Service.LPR to 4, Service.WASH to 4, Service.ISOLATION to 2, Service.DISINFECTION to 2,
                Service.PIG to 2, Service.FACE to 1, Service.MONITORING to 12, Service.PPE to 28),
        )
        val sizes = mapOf("TC1" to listOf(22, 7, 1), "TC2" to listOf(30, 7, 1))
        for ((farm, counts) in expected) {
            val table = InstallationFixtures.assignments(farm)
            assertEquals(counts, table.values.flatten().groupingBy { it }.eachCount(), farm)
            assertEquals(sizes[farm], listOf("CA", "CI", "FA").map { kind -> table.keys.count { it.startsWith(kind) } }, farm)
        }
    }

    @Test
    fun serviceLabels() {
        val labels = InstallationFixtures.services("TC1", wash = "W", isolation = "I")
        assertEquals(listOf("LPR", "W", "I", "Face Monitoring"), labels["CA01"])
        assertEquals(listOf("I"), labels["CI07"])
    }

    @Test
    fun unknownNamesStillCheckTheRest() {
        val named = InstallationFixtures.services("TC1", wash = "W", isolation = "I").getValue("CA01")
        assertTrue(InstallationFixtures.sameServices(named, listOf("Face Monitoring", "I", "W", "LPR")))
        assertFalse(InstallationFixtures.sameServices(named, listOf("Face Monitoring", "I", "X", "LPR")))
        val unnamed = InstallationFixtures.services("TC1", wash = null, isolation = null).getValue("CA01")
        assertTrue(InstallationFixtures.sameServices(unnamed, listOf("LPR", "X", "Y", "Face Monitoring")))
        listOf(listOf("LPR", "X", "Face Monitoring"), listOf("X", "Y", "Z", "Face Monitoring"), listOf("LPR", "X", "X", "Face Monitoring"))
            .forEach { assertFalse(InstallationFixtures.sameServices(unnamed, it), it.toString()) }
    }

    @Test
    fun inventoryNeedsEveryCamera() {
        for ((farm, count) in listOf("TC1" to 30, "TC2" to 38)) {
            val codes = InstallationFixtures.assignments(farm).keys
            assertEquals(count, InstallationFixtures.readInventory(inventory(farm, codes), farm).cameras.size)
            assertThrows(IllegalArgumentException::class.java) {
                InstallationFixtures.readInventory(inventory(farm, codes.drop(1)), farm)
            }
        }
    }
}
