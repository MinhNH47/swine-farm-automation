package com.nextrobotics.swinefarm.tests.fmon

import com.nextrobotics.swinefarm.pages.face.Point
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

/** Camera chưa vẽ vùng hoạt động: pipeline vẫn bật được và giám sát toàn khung hình. */
class WithoutZoneTest : PipelineSupport() {

    @Test
    @Tag("TCFMON_013") @Tag("EdgeCase")
    @DisplayName("TCFMON_013 Chưa vẽ vùng hoạt động vẫn bật được pipeline và giám sát toàn khung hình; vẽ vùng xong thì chỉ giám sát trong vùng")
    fun TCFMON_013() {
        open()
        val camera = camera()
        select(camera = camera)
        openZone(1)
        val original = originalZone(1)
        requirePeople()
        requireDedicatedPipeline()
        startLimit()
        val visitor = listOf(registered(person))
        keepZone(original, camera)

        clearZone(2)
        assertTrue(view.waitUntil(OPEN_LIMIT) { video.outline() == null }, "Bước 3: khối trực tiếp không còn vùng nét đứt")
        // Khối chưa tải xong cũng không có vùng, nên phải thấy video phát rồi mới kết luận.
        assertTrue(video.waitForLiveVideo(OPEN_LIMIT), "Bước 3: khối trực tiếp phát sau khi lưu")
        assertNull(video.outline(), "Bước 3: khối trực tiếp đang phát không có vùng nét đứt")
        keepStopped(camera)
        startPipeline(3)

        observePass(4, "left-edge", "Người A đi qua sát mép trái khung hình rồi ra khỏi khung hình", visitor)
        observePass(4, "right-edge", "Người A đi qua sát mép phải khung hình rồi ra khỏi khung hình", visitor)

        openZone(5)
        saveZone(LEFT_HALF, 5)
        assertTrue(view.waitUntil(OPEN_LIMIT) { video.outline()?.let { it.dashed && it.box.corner.x <= HALF } == true }, "Bước 5: vùng nét đứt ở nửa trái khối trực tiếp")
        assertNoPass(5, "right-edge-outside-zone", "Người A đi qua sát mép phải khung hình, ngoài vùng vừa vẽ, rồi ra khỏi khung hình")
        // Lượt trong vùng chứng minh pipeline vẫn nhận diện, nên bước 5 không có lượt là do vùng.
        observePass(6, "left-half", "Người A đi qua giữa nửa trái khung hình rồi ra khỏi khung hình", visitor)

        stopPipeline(7)
        openZone(7)
        saveZone(original.corners, 7, original.saved)
        assertEquals(false, running(code, 7), "Bước 7: pipeline đã tắt")
        finishWithBlockers()
    }

    private companion object {
        /** 4 đỉnh trong nửa trái, theo tỉ lệ khung hình. */
        val LEFT_HALF = listOf(Point(.05, .1), Point(.45, .1), Point(.45, .9), Point(.05, .9))
        const val HALF = 0.5
    }
}
