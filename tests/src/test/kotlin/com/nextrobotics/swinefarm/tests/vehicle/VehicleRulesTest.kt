package com.nextrobotics.swinefarm.tests.vehicle

import com.nextrobotics.swinefarm.pages.vehicle.VehicleAccessPage.Box
import com.nextrobotics.swinefarm.tests.support.OfflineConfig
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertDoesNotThrow
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.opentest4j.TestAbortedException

/** Bài offline: cờ cho phép đăng ký xe, 5 box sang ngày mới, so ngày ở hồ sơ xe. */
class VehicleRulesTest {
    private val config = OfflineConfig()

    @AfterEach
    fun restore() = config.restore()

    @Test
    fun vehiclesAreRegisteredOnlyWhenAllowed() {
        config.set(CREATE to "false")
        val blocked = assertThrows(TestAbortedException::class.java) { requireVehicleCreation() }
        assertTrue(blocked.message.orEmpty().startsWith("Blocked: Bước 1 ") && CREATE in blocked.message.orEmpty())
        config.set(CREATE to "true")
        assertDoesNotThrow { requireVehicleCreation() }
    }

    /** Khóa không khai ở đâu, vì khóa thật có thể đang có giá trị trong `.env` của máy chạy. */
    @Test
    fun unsetFlagMeansNotAllowed() {
        val blocked = assertThrows(TestAbortedException::class.java) { requireVehicleCreation(key = "OFFLINE_CREATE_VEHICLES_UNSET") }
        assertTrue("OFFLINE_CREATE_VEHICLES_UNSET=true" in blocked.message.orEmpty())
    }

    @Test
    fun boxAboveTheNewDayCountWasNotReset() {
        fun wrong(passes: Int, today: Int?, approved: Int? = 0) = boxesNotReset(mapOf(Box.TODAY to today, Box.APPROVED to approved), passes).keys
        assertEquals(emptySet<Box>(), wrong(0, 0))
        assertEquals(setOf(Box.TODAY), wrong(0, 1))
        assertEquals(emptySet<Box>(), wrong(1, 1, 1), "một xe qua cổng sau 00:00")
        assertEquals(setOf(Box.TODAY, Box.APPROVED), wrong(1, 58, 40))
        assertEquals(setOf(Box.APPROVED), wrong(1, 1, null))
    }

    @Test
    fun laterDateIsStrictAndNeedsADate() {
        assertTrue(isLater("02/01/2026", "01/01/2026") && isLater("01/12/2026", "31/01/2026"))
        listOf("01/01/2026", "31/12/2025", "", "—").forEach { assertEquals(false, isLater(it, "01/01/2026"), it) }
    }

    private companion object {
        const val CREATE = "SF_TCVEH_CREATE_VEHICLES"
    }
}
