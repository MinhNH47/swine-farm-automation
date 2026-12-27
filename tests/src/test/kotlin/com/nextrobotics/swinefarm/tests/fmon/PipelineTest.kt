package com.nextrobotics.swinefarm.tests.fmon

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.pages.common.NavBarPage
import com.nextrobotics.swinefarm.pages.fmon.ActiveZonePage
import com.nextrobotics.swinefarm.pages.fmon.MonitoringPage
import com.nextrobotics.swinefarm.pages.fmon.MonitoringPage.Companion.CAMERA
import com.nextrobotics.swinefarm.pages.fmon.MonitoringPage.Companion.DRAW
import com.nextrobotics.swinefarm.pages.fmon.MonitoringPage.Companion.START
import com.nextrobotics.swinefarm.pages.fmon.MonitoringPage.Companion.STOP
import com.nextrobotics.swinefarm.pages.fmon.MonitoringPage.Companion.ZONE
import com.nextrobotics.swinefarm.tests.support.below

class PipelineTest : PipelineSupport() {
    @Test
    @Tag("TCFMON_005") @Tag("E2ECase")
    @DisplayName("TCFMON_005 Bật pipeline: khung xanh ghi đúng camera, Zone và Camera khóa, Start mờ; F5, rời trang, đóng tab vẫn chạy; tắt thì mở khóa")
    fun TCFMON_005() {
        open()
        val camera = camera()
        select(camera = camera)
        assertPageSettled(view, 2)
        val start = view.buttonState(START)
        assertTrue(start?.enabled == true && !start.dimmed, "Bước 2: Start Pipeline bấm được")
        assertColor(BLUE, start?.paint?.background, "Bước 2: nền Start Pipeline")
        assertTrue(view.buttonState(STOP)?.let { !it.enabled && it.dimmed } == true, "Bước 2: Stop Pipeline mờ")

        requireDedicatedPipeline()
        keepStopped(camera)
        val before = view.setupNotices().toSet()
        val notices = mutableSetOf<String>()
        startPipeline(3) { notices += view.setupNotices() }
        val frame = view.runningFrame()?.lines.orEmpty()
        assertEquals(emptyList<String>(), (notices - before).filter { notice -> frame.none { notice in it } }, "Bước 3: không có khung chờ")
        assertRunningFrame(4)
        assertRunningControls(4)

        view.reload()
        assertStillRunning(5, "sau F5")
        navBar.clickMenu(NavBarPage.EVENTS_MENU_EN)
        assertTrue(view.waitUntil(OPEN_LIMIT) { navBar.currentPath() != MonitoringPage.PATH }, "Bước 5: rời trang Face Monitoring")
        navBar.clickMenu(MonitoringPage.TITLE)
        assertStillRunning(5, "sau khi rời trang")
        view.closeTab()
        openNewTab()
        clearNetwork()
        view.navigate(MonitoringPage.PATH)
        assertStillRunning(5, "ở tab mới")
        assertTrue(running(code, 6), "Bước 6: API báo camera đang chạy")

        stopPipeline(7)
        assertTrue(view.waitUntil { listOf(ZONE, CAMERA).all(view::canChoose) }, "Bước 7: 2 dropdown chọn lại được")
    }

    private fun assertRunningFrame(step: Int) {
        val frame = view.runningFrame()
        assertNotNull(frame, "Bước $step: khung đang chạy còn hiện")
        assertColor("#F0FDF4", frame.paint.background, "Bước $step: nền khung đang chạy")
        assertColor("#B9F8CF", frame.paint.border, "Bước $step: viền khung đang chạy")
        assertColor("#016630", frame.textColor, "Bước $step: chữ khung đang chạy")
        val codes = frame.lines.filter { it != MonitoringPage.WATCHING }.flatMap { it.split(NOT_CODE) }
        assertTrue(code in codes, "Bước $step: dòng phụ ghi mã camera vừa bật")
        assertTrue(below(view.runningBox(), view.drawBox()), "Bước $step: khung nằm dưới nút Draw active zone")
    }

    private fun assertRunningControls(step: Int) {
        listOf(ZONE, CAMERA).forEach { assertFalse(view.canChoose(it), "Bước $step: dropdown $it khóa") }
        val start = view.buttonState(START)
        assertTrue(start?.enabled == false, "Bước $step: Start Pipeline không bấm được")
        assertColor("#8EC5FF", start?.paint?.background, "Bước $step: nền Start Pipeline mờ")
        val stop = view.buttonState(STOP)
        assertTrue(stop?.enabled == true, "Bước $step: Stop Pipeline bấm được")
        assertColor("#4A5565", stop?.paint?.background, "Bước $step: nền Stop Pipeline")
    }

    private fun assertStillRunning(step: Int, moment: String) {
        assertTrue(view.waitForTitle(MonitoringPage.TITLE, OPEN_LIMIT), "Bước $step: trang mở lại $moment")
        assertTrue(view.waitUntil(OPEN_LIMIT) { view.runningFrame() != null }, "Bước $step: khung xanh vẫn hiện $moment")
        assertTrue(running(code, step), "Bước $step: pipeline vẫn chạy $moment")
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

    private companion object {
        val NOT_CODE = Regex("[^A-Za-z0-9_-]+")
    }
}
