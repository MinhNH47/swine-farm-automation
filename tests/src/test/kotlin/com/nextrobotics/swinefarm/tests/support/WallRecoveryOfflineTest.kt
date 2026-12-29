package com.nextrobotics.swinefarm.tests.support

import com.nextrobotics.swinefarm.pages.camera.CameraWallPage.Status
import com.nextrobotics.swinefarm.pages.camera.CameraWallPage.Tile
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.Duration

class WallRecoveryOfflineTest {
    private val motion = WallMotion(setOf("IP" to "A", "Analog" to "B"))
    private val ip = Tile("IP", "A", Status.STREAMING, 3.0)
    private val analog = Tile("Analog", "B", Status.STREAMING, 4.0)

    @Test
    fun bothTargetStreamsMustAdvance() {
        assertEquals(Duration.ofMinutes(2), NETWORK_RECOVERY_LIMIT)
        assertFalse(motion.observe(listOf(ip, analog)))
        assertFalse(motion.observe(listOf(ip.copy(playbackPosition = 3.5), analog)))
        assertTrue(motion.observe(listOf(ip.copy(playbackPosition = 3.6), analog.copy(playbackPosition = 4.5))))
    }

    @Test
    fun missingDuplicateOrWrongZoneIsNotAnImage() {
        assertFalse(motion.observe(listOf(ip, analog)))
        val moved = ip.copy(playbackPosition = 5.0)
        assertFalse(motion.observe(listOf(moved, analog.copy(location = "A", playbackPosition = 5.0))))
        assertFalse(motion.observe(listOf(moved, analog, analog)))
        assertFalse(motion.observe(listOf(moved, analog.copy(status = Status.OFFLINE))))
        assertFalse(motion.observe(listOf(moved, analog.copy(playbackPosition = 5.5))))
    }
}
