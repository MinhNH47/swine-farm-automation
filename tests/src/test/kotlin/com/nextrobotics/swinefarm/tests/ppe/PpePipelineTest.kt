package com.nextrobotics.swinefarm.tests.ppe

import com.nextrobotics.swinefarm.api.client.PpeApiClient
import com.nextrobotics.swinefarm.api.spec.PpeSpec.Item
import com.nextrobotics.swinefarm.api.spec.PpeSpec.Status
import com.nextrobotics.swinefarm.api.spec.VehicleGateSpec.PipelineState
import com.nextrobotics.swinefarm.pages.common.NavBarPage
import com.nextrobotics.swinefarm.pages.ppe.PpePage
import com.nextrobotics.swinefarm.pages.ppe.PpePage.Companion.CAMERA
import com.nextrobotics.swinefarm.pages.ppe.PpePage.Companion.START
import com.nextrobotics.swinefarm.pages.ppe.PpePage.Companion.STOP
import com.nextrobotics.swinefarm.pages.ppe.PpePage.Companion.ZONE
import com.nextrobotics.swinefarm.pages.ppe.PpeVideoPage
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

class PpePipelineTest : PpeLiveSupport() {

    @Test
    @Tag("TCPPE_005") @Tag("E2ECase")
    @DisplayName("TCPPE_005 Start Pipeline: khung xanh, khóa Zone và Camera, khung camera LIVE có vùng theo dõi; Stop Pipeline mở khóa, không ghi lượt mới")
    fun TCPPE_005() {
        val camera = sampledCamera()
        openAndStart(camera)
        val texts = devTexts("SF_TCPPE_EN_RUNNING", 2, "dòng chính, dòng batch, tag lớp vẽ AI")?.map { it.replace("{camera}", camera.code) }
        assertRunningPanel(texts, camera)
        assertCameraPanel(texts, camera)
        assertEquals(PipelineState.RUNNING, pipeline(camera.code, 4), "Bước 4: API ghi pipeline đang chạy")

        val stopped = stop(camera, 5)
        assertAll(
            { assertTrue(ppe.shows(PpePage.STOPPED), "Bước 5: dòng báo pipeline đã dừng") },
            { assertTrue(ppe.canChoose(ZONE) && ppe.canChoose(CAMERA), "Bước 5: Zone và Camera mở khóa") },
        )
        val before = recent(camera, 6)
        assertTrue(ppe.waitUntil(OPEN_LIMIT) { showsRecent(before, 7) }, "Bước 7: khối khớp API sau khi tắt")
        confirm(6, "after-stop", listOf(camera.code, "Phát video mẫu 30 giây khi pipeline đã tắt, ghi mốc lúc phát xong"))
        assertFalse(ppe.waitUntil(LIVE_LIMIT) { recent(camera, 6).any { it.at > stopped } }, "Bước 6: không có lượt sau giờ bấm Stop Pipeline")
        assertTrue(showsRecent(before, 7), "Bước 7: khối không có dòng mới")
        finishWithBlockers()
    }

    private fun assertRunningPanel(texts: List<String>?, camera: Camera) {
        val frame = ppe.runningFrame()
        val start = ppe.buttonState(START)
        val stop = ppe.buttonState(STOP)
        assertAll(
            { assertColor("#F0FDF4", frame?.paint?.background, "Bước 2: nền khung xanh") },
            { assertColor("#B9F8CF", frame?.paint?.border, "Bước 2: viền khung xanh") },
            { assertTrue(frame?.lines.orEmpty().drop(1).any { camera.code in it }, "Bước 2: dòng phụ có ${camera.code}") },
            { assertEquals(false, start?.enabled, "Bước 2: Start Pipeline khóa") },
            { assertColor("#8EC5FF", start?.paint?.background, "Bước 2: nền Start Pipeline") },
            { assertEquals(true, stop?.enabled, "Bước 2: Stop Pipeline bấm được") },
            { assertColor("#4A5565", stop?.paint?.background, "Bước 2: nền Stop Pipeline") },
            { assertColor(WHITE, stop?.paint?.color, "Bước 2: chữ Stop Pipeline") },
            { assertColor("#016630", frame?.lines?.firstOrNull()?.let(ppe::lineColor), "Bước 2: chữ dòng chính") },
        )
        if (texts != null) assertEquals(texts.take(2), frame?.lines, "Bước 2: dòng chính và dòng batch")
    }

    private fun assertCameraPanel(texts: List<String>?, camera: Camera) {
        assertTrue(video.waitForLiveVideo(OPEN_LIMIT), "Bước 3: video đang phát")
        val live = video.livePaint()
        assertAll(
            { assertColor(ORANGE, video.shieldColor(), "Bước 3: icon khiên") },
            { assertTrue(video.cardShows(camera.name), "Bước 3: tên camera ở đầu khung") },
            { assertColor(ORANGE, live.background, "Bước 3: nền LIVE") },
            { assertColor(WHITE, live.color, "Bước 3: chữ LIVE") },
            { assertColor("#111827", video.screenBackground(), "Bước 3: nền khung hình") },
            { assertColor("#22D3EE", video.dashedRegion(), "Bước 3: viền đứt của vùng") },
            { assertTrue(video.cardShows(PpeVideoPage.MONITORING_ZONE), "Bước 3: nhãn vùng theo dõi") },
            { assertTrue(video.codeAtBottomLeft(camera.code), "Bước 3: mã camera góc dưới trái") },
            { assertFalse(OLD_LINES.containsMatchIn(ppe.shownText()), "Bước 3: không có các dòng số liệu cũ") },
        )
        if (texts != null) assertTrue(video.cardShows(texts.last()), "Bước 3: tag lớp vẽ AI")
    }

    @Test
    @Tag("TCPPE_006") @Tag("RecoveryCase")
    @DisplayName("TCPPE_006 Pipeline đang chạy giữ đúng camera sau F5, chuyển trang, đăng nhập lại và vẫn Stop được")
    fun TCPPE_006() {
        val camera = dedicatedCamera()
        openAndStart(camera)
        ppe.reload()
        assertRunning(camera, 2)

        navBar.clickMenu(NavBarPage.MENU_EN.first())
        navBar.clickMenu(PpePage.TITLE)
        assertRunning(camera, 3)

        navBar.logout()
        open(step = 4)
        assertRunning(camera, 4)
        assertEquals(true, ppe.buttonState(STOP)?.enabled, "Bước 4: Stop Pipeline bấm được")
        assertEquals(PipelineState.RUNNING, pipeline(camera.code, 5), "Bước 5: API ghi pipeline đang chạy")
        stop(camera, 6)
    }

    @Test
    @Tag("TCPPE_007") @Tag("HappyCase")
    @DisplayName("TCPPE_007 Recent PPE results: lượt thiếu ủng và lượt đủ bộ vào đầu khối trong 5 giây, đúng nội dung, màu, khớp API")
    fun TCPPE_007() {
        val camera = sampledCamera()
        val set = requireConfig("SF_TCPPE_SET_NAME")
        openAndStart(camera)
        assertAll(
            { assertTrue(video.recentShown(), "Bước 2: tiêu đề ${PpeVideoPage.RECENT}") },
            { assertColor(BLUE, video.pulse(), "Bước 2: icon nhịp tim") },
            { assertTrue(video.refreshHasIcon() && video.refreshOnRight(), "Bước 2: icon tải lại bên phải") },
        )
        assertScored(pass(camera, 3, "no-boots", NO_BOOTS), 4, Status.NON_COMPLIANT, listOf(Item.BOOTS))
        val missing = shownRecent().first()
        assertRow(missing, 4, NON_COMPLIANT, RED_TAG)
        assertAll(
            { assertEquals("${MISSING}Boots", missing.detail, "Bước 4: nội dung lượt thiếu ủng") },
            { assertColor("#C10007", missing.detailColor, "Bước 4: chữ món thiếu") },
        )
        assertScored(pass(camera, 3, "full-set", FULL_SET), 5, Status.COMPLIANT, emptyList())
        val passed = shownRecent().first()
        assertRow(passed, 5, COMPLIANT, GREEN_TAG)
        assertSetNamed(passed.detail, set, 5)

        val latest = recent(camera, 6)
        assertAll(
            { assertTrue(latest.zipWithNext().all { (a, b) -> a.at >= b.at }, "Bước 6: API trả mới nhất trước") },
            { assertTrue(showsRecent(latest, 6), "Bước 6: khối khớp thứ tự và trạng thái của API") },
        )
        val request = video.refresh(PpeApiClient.LOG)
        assertEquals(200, request?.status, "Bước 7: icon tải lại gọi API lượt gần đây")
        assertTrue(ppe.waitUntil { showsRecent(latest, 7) }, "Bước 7: giữ thứ tự mới nhất ở trên")
        stop(camera, 8)
        finishWithBlockers()
    }

    /** Màu nền, chữ của nhãn; TC không nêu màu viền ở khối này. */
    private fun assertRow(row: PpeVideoPage.Recent, step: Int, status: String, colors: List<String>) {
        assertAll(
            { assertTrue(row.photo, "Bước $step: có ảnh nhỏ") },
            { assertEquals(status, row.status, "Bước $step: nhãn trạng thái") },
            { assertPaint(colors.take(2), row.badge, "Bước $step: nhãn $status") },
            { assertColor(GRAY_TEXT, row.clockStyle?.color, "Bước $step: màu giờ") },
            { assertEquals(true, row.clockStyle?.monospace, "Bước $step: giờ chữ đơn cách") },
        )
    }

    private companion object {
        const val ORANGE = "#FF6900"
        val OLD_LINES = Regex("""(?im)^\s*(PPE Status|Persons Detected|PPE Violations|Missing Items|Evidence)\b""")
    }
}
