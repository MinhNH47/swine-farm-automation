package com.nextrobotics.swinefarm.tests.playback

import com.nextrobotics.swinefarm.tests.support.below
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import java.time.Duration

@Tag("TCCPB")
class PlaybackMobileTest : PlaybackTestSupport() {
    @Test
    @Tag("TCCPB_012")
    @Tag("HappyCase")
    @Tag("Android")
    @DisplayName("TCCPB_012 Xác minh Camera Playback Android màn dọc và ngang")
    fun TCCPB_012() = verifyPlaybackOnMobile()

    @Test
    @Tag("TCCPB_013")
    @Tag("HappyCase")
    @Tag("iOS")
    @DisplayName("TCCPB_013 Xác minh Camera Playback iOS màn dọc và ngang")
    fun TCCPB_013() = verifyPlaybackOnMobile()

    private fun verifyPlaybackOnMobile() {
        login(mobile = true)
        val started = System.nanoTime()
        openPlayback()
        assertTrue(Duration.ofNanos(System.nanoTime() - started) <= Duration.ofSeconds(10), "Bước 1: trang mở trong 10 giây")
        assertTrue(layout.viewportMatches(PORTRAIT_WIDTH, PORTRAIT_HEIGHT), "Bước 1: viewport dọc 390×844")
        assertTrue(navBar.mobileMenuVisible(), "Bước 1: nút ≡ hiện")
        assertFalse(navBar.mobileSidebarVisible(), "Bước 1: sidebar ẩn mặc định")
        assertStacked(2)
        assertFalse(playback.hasHorizontalScroll(), "Bước 2: trang không cuộn ngang ở màn dọc")

        requireTime(AFTER_MORNING_RECORDINGS, 3)
        val camera = continuousCamera(3)
        chooseCamera(camera, 3, assertLabel = true)
        playback.tapToday(today)
        assertDate(4, today)
        assertTrue(playback.todaySelected(today), "Bước 4: ô hôm nay được chọn")
        assertColor(BLUE, playback.todayStyle(today).background, "Bước 4: nền ngày hôm nay")
        awaitSlots(4)
        playSlot(PRIMARY_SLOT, 5, touch = true)
        assertTrue(playback.horizontallyFits(), "Bước 6: khung phát, Dòng thời gian và trang vừa bề ngang màn dọc")
        val before = playback.video()
        val time = overlayTime()
        assertNotNull(before, "Bước 7: video đang phát trước khi xoay")
        assertNotNull(time, "Bước 7: ghi giờ góc video trước khi xoay")
        val document = playback.documentIdentity()

        playback.setViewport(LANDSCAPE_WIDTH, LANDSCAPE_HEIGHT)
        assertTrue(playback.waitUntil { layout.viewportMatches(LANDSCAPE_WIDTH, LANDSCAPE_HEIGHT) }, "Bước 7: viewport sang 844×390")
        assertEquals(document, playback.documentIdentity(), "Bước 7: màn ngang giữ document")
        assertEquals(camera.id, playback.selectedCamera()?.value, "Bước 7: giữ camera đã chọn")
        assertDate(7, today)
        assertTrue(playback.playerHeading()?.contains(PRIMARY_SLOT) == true, "Bước 7: giữ đoạn đang phát")
        assertStacked(7)
        assertTrue(playback.waitForProgress(before, 10_000) && playback.waitUntil(2_000) {
            overlayTime()?.isAfter(time) == true
        }, "Bước 7: video chạy tiếp từ vị trí trước khi xoay")
        assertTrue(playback.horizontallyFits(), "Bước 8: khung phát, Dòng thời gian và trang vừa bề ngang màn ngang")
        pauseAndObserve(9, mobile = true)
    }

    private fun assertStacked(step: Int) {
        val blocks = playback.blocks()
        assertTrue(below(blocks.date, blocks.camera) && below(blocks.player, blocks.date) &&
            below(blocks.timeline, blocks.player), "Bước $step: Camera, Ngày, khung phát, Dòng thời gian xếp dọc một cột")
    }

    companion object {
        private const val PORTRAIT_WIDTH = 390
        private const val PORTRAIT_HEIGHT = 844
        private const val LANDSCAPE_WIDTH = 844
        private const val LANDSCAPE_HEIGHT = 390
    }
}
