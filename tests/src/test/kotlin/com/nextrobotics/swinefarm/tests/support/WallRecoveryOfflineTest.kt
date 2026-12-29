package com.nextrobotics.swinefarm.tests.support

import com.nextrobotics.swinefarm.pages.camera.CameraWallPage.Status
import com.nextrobotics.swinefarm.pages.camera.CameraWallPage.Tile
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.Duration
import java.time.Instant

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
    private val plugged = ActionTime(Instant.EPOCH, Instant.EPOCH)
    private val history = WallHistory(setOf("IP" to "A"))

    private fun sample(seconds: Long, tile: Tile) {
        history.add(plugged.latest.plusSeconds(seconds), listOf(tile))
    }

    @Test
    fun lateConfirmationIgnoresBufferedVideoBeforePlugAndKeepsFirstRealMotion() {
        sample(-590, ip)
        sample(-589, ip.copy(playbackPosition = 5.0))
        sample(-12, ip.copy(status = Status.OFFLINE))
        sample(116, ip)
        sample(120, ip.copy(playbackPosition = 4.0))
        sample(130, ip.copy(status = Status.OFFLINE))
        assertEquals(true, history.result(plugged))
    }

    @Test
    fun lateReadingsWithoutEarlierEvidenceAreInconclusive() {
        sample(-1, ip)
        sample(121, ip.copy(playbackPosition = 5.0))
        sample(122, ip.copy(playbackPosition = 5.0))
        assertNull(history.result(plugged))
        sample(123, ip.copy(playbackPosition = 6.0))
        assertNull(history.result(plugged))
    }

    @Test
    fun offlineBeyondDeadlineFailsEvenIfVideoThenRestarts() {
        sample(121, ip.copy(status = Status.OFFLINE))
        sample(122, ip)
        sample(123, ip.copy(playbackPosition = 5.0))
        assertEquals(false, history.result(plugged))
    }
}
