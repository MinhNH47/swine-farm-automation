package com.nextrobotics.swinefarm.tests.fmon

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import com.nextrobotics.swinefarm.api.spec.MonitoringSpec
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.pages.common.NavBarPage
import com.nextrobotics.swinefarm.pages.fmon.MonitoringPage
import com.nextrobotics.swinefarm.pages.fmon.MonitoringPage.Companion.CAMERA
import com.nextrobotics.swinefarm.pages.fmon.MonitoringPage.Companion.DRAW
import com.nextrobotics.swinefarm.pages.fmon.MonitoringPage.Companion.START
import com.nextrobotics.swinefarm.pages.fmon.MonitoringPage.Companion.STOP
import com.nextrobotics.swinefarm.pages.fmon.MonitoringPage.Companion.ZONE
import com.nextrobotics.swinefarm.tests.support.below
import com.nextrobotics.swinefarm.tests.support.leftOf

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
        assertTrue(view.waitUntil(OPEN_LIMIT) { view.isWatching() }, "Bước $step: khung xanh vẫn hiện $moment")
        assertTrue(running(code, step), "Bước $step: pipeline vẫn chạy $moment")
    }

    @Test
    @Tag("TCFMON_006") @Tag("HappyCase")
    @DisplayName("TCFMON_006 Khối trực tiếp: thẻ có icon, tên camera, nhãn LIVE góc phải; video phát trên nền tối, nhãn góc trên trái; vùng đã lưu vẽ nét đứt")
    fun TCFMON_006() {
        open()
        val cam = camera()
        select(camera = cam)
        independently(
            { assertCard(cam.name, 2) },
            { assertCornerLabel(2) },
            {
                assertColor("#2B7FFF", video.liveIcon(), "Bước 3: icon")
                assertPaint(listOf("#2B7FFF", "#FFFFFF"), video.livePaint(), "Bước 3: LIVE")
                assertColor("#111827", video.screenBackground(), "Bước 3: nền video")
            },
            { assertOutline(4, "vùng đã lưu, nền độ mờ 0.12") { true } },
            ::finishWithBlockers,
        )
    }

    /** Icon, tên camera rồi tới nhãn LIVE trên cùng một hàng; LIVE sát mép phải của video. */
    private fun assertCard(name: String, step: Int) {
        val title = video.cameraBox(name)
        assertNotNull(title, "Bước $step: thẻ ghi tên camera")
        assertTrue(leftOf(video.iconBox(), title), "Bước $step: icon quét khuôn mặt bên trái tên camera")
        val live = video.liveBox()
        val frame = video.videoBox()
        assertNotNull(live, "Bước $step: có nhãn LIVE")
        assertNotNull(frame, "Bước $step: có ô video")
        assertTrue(leftOf(title, live), "Bước $step: nhãn LIVE bên phải tên camera")
        assertTrue(live.x + live.width / 2 >= frame.x + frame.width * RIGHT_CORNER, "Bước $step: nhãn LIVE ở góc phải của thẻ")
    }

    private fun assertCornerLabel(step: Int) {
        val label = video.cornerLabel()
        assertNotNull(label, "Bước $step: video có nhãn ở góc trên trái")
        assertTrue(label.background.matches("#000000") && label.background.a in 1..254, "Bước $step: nền nhãn đen mờ, đang là ${label.background}")
        assertColor(WHITE, label.color, "Bước $step: chữ nhãn góc trên trái")
        assertDevText("SF_TCFMON_FRAME_LABEL", listOf(label.text), step, "chữ nhãn góc trên trái video")
    }

    @Test
    @Tag("TCFMON_015") @Tag("SecurityPermissionCase")
    @DisplayName("TCFMON_015 Operator xem trang, chọn camera được; Start, Stop, Draw active zone khóa, bấm không có tác dụng; API bật pipeline và lưu vùng trả 403")
    fun TCFMON_015() {
        open(Role.OPERATOR)
        val camera = camera(2)
        select(2, camera = camera)
        assertPageSettled(view, 3)
        listOf(START, STOP, DRAW).forEach { name ->
            val control = view.buttonState(name)
            assertTrue(control != null && !control.enabled && control.dimmed, "Bước 3: $name hiện nhưng khóa")
        }
        independently(
            {
                requireDedicatedPipeline()
                keepStopped(camera)
                assertNotStarted(4, "bấm Start Pipeline đang khóa") { view.pressLocked(START) }
                assertFalse(view.isWatching(), "Bước 4: không có khung xanh đang chạy")
            },
            {
                view.pressLocked(DRAW)
                assertFalse(zone.waitUntil(DIALOG_WINDOW) { zone.photo.visibleDialog() }, "Bước 5: hộp vùng không mở")
            },
            {
                requireDedicatedPipeline()
                val call = confirmedCall("SF_TCFMON_API_START", 6, mapOf("cameraId" to code), "cameraId")
                assertNotStarted(6, "Operator gửi request bật pipeline") { assertForbidden(call, 6, "API bật pipeline") }
            },
            { assertSaveDenied(7) },
            { assertFalse(running(code, 8), "Bước 8: Operator đọc được trạng thái chưa chạy") },
            ::finishWithBlockers,
        )
    }

    /** Gửi lại đúng các đỉnh đang lưu: lỡ web nhận thì vùng của camera vẫn như cũ. */
    private fun assertSaveDenied(step: Int) {
        requireDedicatedPipeline()
        val before = assertOk(api { zone(code) }, step, "vùng Monitoring")
        val corners = MonitoringSpec.rawCorners(before) ?: blocked(step, "không đọc được các đỉnh của vùng đang lưu")
        val call = confirmedCall("SF_TCFMON_API_SAVE_ZONE", step, mapOf("cameraId" to code, "zone" to corners), "cameraId", "zone")
        assertForbidden(call, step, "API lưu vùng hoạt động")
        assertTrue(assertOk(api { zone(code) }, step, "vùng Monitoring").json == before.json, "Bước $step: vùng của camera không đổi")
    }

    private companion object {
        /** Nhãn LIVE nằm trong phần tư bên phải của thẻ. */
        const val RIGHT_CORNER = 0.75
        const val DIALOG_WINDOW = 2_000L
        val NOT_CODE = Regex("[^A-Za-z0-9_-]+")
    }
}
