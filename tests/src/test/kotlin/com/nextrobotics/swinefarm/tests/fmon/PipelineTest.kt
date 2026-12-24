package com.nextrobotics.swinefarm.tests.fmon

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.pages.fmon.ActiveZonePage
import com.nextrobotics.swinefarm.pages.fmon.MonitoringPage.Companion.DRAW
import com.nextrobotics.swinefarm.pages.fmon.MonitoringPage.Companion.START
import com.nextrobotics.swinefarm.pages.fmon.MonitoringPage.Companion.STOP

class PipelineTest : MonitoringSupport() {
    @Test
    @Tag("TCFMON_005") @Tag("E2ECase")
    @DisplayName("TCFMON_005 Điều kiện bật, duy trì pipeline qua tab mới và dừng")
    fun TCFMON_005() {
        open()
        select()
        val start = view.buttonState(START)
        assertTrue(start?.enabled == true && view.buttonState(STOP)?.dimmed == true, "Bước 2: Start mở, Stop mờ")
        assertColor(BLUE, start?.paint?.background, "Bước 2: nền Start")
        startLimit()
        blocked(3, "chưa có hợp đồng Stop độc lập với tab gốc và camera QA tách batch")
    }

    @Test
    @Tag("TCFMON_006") @Tag("HappyCase")
    @DisplayName("TCFMON_006 Video trực tiếp và nét đứt vùng đã lưu")
    fun TCFMON_006() {
        open()
        val cam = camera()
        select(camera = cam)
        assertTrue(view.shows(cam.name), "Bước 2: tên camera")
        assertColor("#2B7FFF", video.liveIcon(), "Bước 3: icon")
        assertPaint(listOf("#2B7FFF", "#FFFFFF"), video.livePaint(), "Bước 3: LIVE")
        assertColor("#111827", video.screenBackground(), "Bước 3: nền video")
        assertTrue(video.dashed(), "Bước 4: nét đứt cyan và nền 12%")
        blocked(2, "chờ chữ nhãn góc trái và đối chiếu vị trí thẻ")
    }

    @Test
    @Tag("TCFMON_015") @Tag("SecurityPermissionCase")
    @DisplayName("TCFMON_015 Quyền Operator xem trực tiếp và khóa điều khiển")
    fun TCFMON_015() {
        open(Role.OPERATOR)
        select(2)
        listOf(START, STOP, DRAW).forEach { name ->
            val control = view.buttonState(name)
            assertTrue(control != null && !control.enabled && control.dimmed, "Bước 3: $name hiện nhưng khóa")
        }
        assertTrue(!ActiveZonePage().photo.visibleDialog(), "Bước 5: hộp chưa mở")
        assertTrue(!running(code, 8), "Bước 8: Operator đọc được trạng thái dừng")
        blocked(4, "chưa thử click hay hai request 403 trước khi có payload hợp lệ và phục hồi bằng Admin")
    }
}
