package com.nextrobotics.swinefarm.tests.pig

import com.nextrobotics.swinefarm.api.client.CameraApiClient
import com.nextrobotics.swinefarm.api.client.PigCountingApiClient
import com.nextrobotics.swinefarm.api.spec.PigCountingSpec
import com.nextrobotics.swinefarm.api.spec.ResponseSpec
import com.nextrobotics.swinefarm.pages.camera.CameraManagementPage
import com.nextrobotics.swinefarm.pages.camera.CameraWallPage
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage.Companion.LIVE
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage.Companion.RUNNING
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage.Companion.START
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage.Companion.ZONE
import com.nextrobotics.swinefarm.tests.support.ActionTime
import com.nextrobotics.swinefarm.tests.support.CameraOutage
import com.nextrobotics.swinefarm.tests.support.CameraRecovery
import com.nextrobotics.swinefarm.tests.support.WallRecovery
import com.nextrobotics.swinefarm.tests.support.cameraCheckpoints
import com.nextrobotics.swinefarm.tests.support.cameraReached
import java.time.Duration
import java.time.Instant
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull

class PigFieldSessionTest : PigSessionSupport() {
    @Test
    @Tag("TCPIG_026") @Tag("EdgeCase") @Tag("manual")
    @DisplayName("TCPIG_026 Phiên tự dừng sau mốc 2 phút rút gọn, giữ số và chỉ lưu khi xác nhận")
    fun TCPIG_026() {
        val countExpected = fixture("026_SAMPLE", 2).toIntOrNull()?.takeIf { it > 0 }
            ?: blocked(2, "Cần số heo mẫu lớn hơn 0")
        val finalize = fixture("026_FINALIZE", 4)
        val camera = fixture("CAMERA")
        open()
        withRecovery("Bước 7: Trả ngưỡng tự dừng về 60 phút", restore = {
            signal("restore-idle", 7, listOf(camera, "Trả thời gian tự dừng về 60 phút và đối chiếu giá trị đã lưu"))
        }) {
            signal("set-idle", 1, listOf(camera, "Dev đặt thời gian tự dừng đúng 120 giây trên môi trường thử"))
            val initial = boxes(1)
            val run = start(camera = camera)
            val lastPig = signal("feed-pigs", 2, listOf(camera, batch, "Phát 30 giây; ghi giờ con heo cuối cùng đi qua"))
            val counted = ui.count()
            assertNotNull(counted, "Bước 2: Có số AI Count")
            assertTrue(counted > 0, "Bước 2: AI Count tăng khi phát $countExpected heo mẫu")
            val untilOneMinute = remaining(lastPig.plusSeconds(60))
            if (untilOneMinute <= 0) blocked(3, "Xác nhận quá muộn, không đo được phút đầu")
            assertFalse(ui.waitUntil(untilOneMinute) { !ui.visible(RUNNING) || ui.count() != counted }, "Bước 3: Vẫn RUNNING và giữ số")
            val early = remaining(lastPig.plusSeconds(120))
            assertTrue(early > 0, "Bước 4: Chưa đến mốc 120 giây khi kết thúc quan sát phút đầu")
            assertFalse(ui.waitUntil(early) { !ui.visible(RUNNING) }, "Bước 4: Không tự dừng trước 120 giây")
            assertTrue(ui.waitUntil(10_000) { ui.visible("STOPPED") && ui.enabled(finalize) && !ui.visible(RUNNING) },
                "Bước 4: Tự STOPPED và chờ chốt sau mốc 120 giây")
            assertEquals(counted, ui.count(), "Bước 4: AI Count giữ số đã đếm")
            assertEquals(initial, boxes(5), "Bước 5: Ba box giữ nguyên")
            val stopped = owned(run, 5)
            assertTrue(stopped.session.stop != null && !stopped.session.saved && stopped.session.count == counted,
                "Bước 5: API báo phiên đã dừng, chưa chốt, giữ số")
            ui.press(finalize)
            assertTrue(ui.waitUntil { ui.dialogOpen() }, "Bước 6: Hộp xác nhận chốt phiên")
            ui.typeCode(batch)
            assertTrue(ui.canConfirm(), "Bước 6: Xác nhận bằng mã lô đúng")
            run.submitted = true
            ui.accept()
            val saved = awaitSaved(run, 6, counted)
            openHistory()
            verifyHistory(saved.id, counted, 6)
        }
    }

    @Test
    @Tag("TCPIG_030") @Tag("EdgeCase") @Tag("manual")
    @DisplayName("TCPIG_030 Camera chưa vẽ vùng vẫn đếm trên toàn khung và hủy được phiên")
    fun TCPIG_030() {
        val camera = fixture("030_CAMERA")
        val field = fixture("030_REGION_FIELD", 3)
        val path = fixture("030_REGION_PATH", 3)
        val whole = fixture("030_FULL_REGION_VALUE", 3)
        open()
        PigCountingApiClient(tokenOf()).use { api ->
            val roi = api.roi(camera)
            assertEquals(200, roi.status, "Bước 1: GET ROI trả 200")
            val zone = roi.json?.takeIf { it.isJsonObject }?.asJsonObject?.get("zone")
            assertTrue(zone?.isJsonArray == true && zone.asJsonArray.isEmpty, "Bước 1: zone là danh sách trống")
            val run = start(2, camera)
            assertTrue(ui.visible(LIVE) && !ui.hasRegionOutline() && ui.videoFrame() != null, "Bước 2: LIVE, không có vùng viền đứt")
            val region = api.countEvidence(path, camera, batch)
            assertEquals(200, region.status, "Bước 3: API vùng đang xét")
            assertEquals(whole, ResponseSpec.stringField(region.json, field), "Bước 3: Dịch vụ đếm toàn khung")
            val count = ui.count()
            assertNotNull(count, "Bước 4: AI Count trước")
            val document = ui.documentIdentity()
            signal("feed-no-region", 4, listOf(camera, batch, "Phát luồng heo đi qua toàn khung"))
            assertTrue(ui.waitUntil { (ui.count() ?: -1) > count }, "Bước 4: AI Count tăng")
            assertEquals(document, ui.documentIdentity(), "Bước 4: Trang giữ nguyên")
            cancelChecked(run, api, 5)
        }
    }

    @Test
    @Tag("TCPIG_031") @Tag("HappyCase")
    @DisplayName("TCPIG_031 Hai camera phát trực tiếp trước Start và không sinh phiên")
    fun TCPIG_031() {
        val camera = fixture("CAMERA")
        val next = fixture("031_CAMERA_2")
        if (camera == next) blocked(1, "Cần hai camera khác nhau")
        open()
        val targets = cameras(1).filter { it.cameraId in listOf(camera, next) }
        if (targets.size != 2 || targets.map { it.zone }.distinct().size != 1) blocked(1, "Cần hai camera Online cùng khu vực")
        val before = sessions(1)
        if (before.any { it.camera in listOf(camera, next) && it.session.stop == null }) blocked(1, "Camera đã có phiên")
        ui.choose(ZONE, requireNotNull(targets.first().zone))
        assertNull(ui.videoFrame(), "Bước 2: Chưa chọn camera thì chưa có hình")
        clearNetwork()
        select(camera, 3)
        val first = livePreview(camera, 3)
        val count = ui.count()
        assertNotNull(count, "Bước 4: AI Count")
        val started = Instant.now()
        var frame = first
        var progress = started
        val invalid = ui.waitUntil(10_000) {
            val instant = Instant.now()
            val nextFrame = ui.videoFrame()
            if (nextFrame != null && nextFrame > frame) {
                progress = instant
                frame = nextFrame
            }
            nextFrame == null || Duration.between(progress, instant) > Duration.ofSeconds(1) ||
                ui.visible(RUNNING) || ui.count() != count
        }
        assertFalse(invalid, "Bước 4: Hình tiến liên tục trong 10 giây, không RUNNING và AI Count giữ nguyên")
        select(next, 5)
        livePreview(next, 5)
        assertFalse(startedRequests().any { it.method == "POST" && it.path == SESSIONS }, "Bước 6: Không POST tạo phiên")
        assertEquals(before.map { it.id }.toSet(), sessions(7).map { it.id }.toSet(), "Bước 7: Danh sách phiên như trước")
    }

    @Test
    @Tag("TCPIG_032") @Tag("NegativeCase") @Tag("manual")
    @DisplayName("TCPIG_032 Camera Offline chặn Start và API, Online lại chạy và hủy được phiên")
    fun TCPIG_032() {
        val camera = fixture("CAMERA")
        val mode = fixture("032_OUTAGE", 2)
        if (mode !in setOf("network", "power")) blocked(2, "SF_TCPIG_032_OUTAGE cần network hoặc power")
        val limit = Duration.ofMinutes(if (mode == "power") 5 else 2)
        val outage = CameraOutage.pig(limit, mode == "power")
        val checkpoints = cameraCheckpoints(testId, 2)
        val fields = fixture("032_START_FIELDS", 4).split(',').map(String::trim)
        if (fields.size != 4 || fields.distinct().size != fields.size || fields.any(String::isBlank)) blocked(4, "Cần khóa camera,batch,count,direction")
        val apiDirection = fixture("032_START_DIRECTION", 4)
        val error = fixture("032_ERROR", 4)
        val errorField = fixture("032_ERROR_FIELD", 4)
        val status = fixture("032_ERROR_STATUS", 4).toIntOrNull()?.takeIf { it in 400..499 }
            ?: blocked(4, "Cần mã lỗi 4xx của POST")
        open()
        select(camera)
        prepare()
        livePreview(camera, 1)
        assertTrue(ui.enabled(START), "Bước 1: Start bấm được")
        val offlineAttempt = guard(camera, batch, 2).also { it.mayBeRejected = true }
        val target = cameras(1).single { it.cameraId == camera }
        val management = CameraManagementPage(openNewTab())
        management.navigate(CameraManagementPage.PATH)
        val wallView = CameraWallPage(openNewTab())
        wallView.navigate(CameraWallPage.PATH)
        val wall = WallRecovery(wallView, setOf(requireNotNull(target.name) to requireNotNull(target.zone)), limit)
        wall.requireLive(1)
        switchToTab(0)
        val document = ui.documentIdentity()
        PigCountingApiClient(tokenOf()).use { pig ->
            CameraApiClient(tokenOf()).use { cams ->
                CameraRecovery(management, checkpoints, listOf(camera), log, outage = outage).verify(
                    apiMatches = { cameraReached(it, camera, if (it) 6 else 2, cams.list()) },
                    uiMatches = { management.statusText(camera).equals(if (it) "Online" else "Offline", true) },
                    observePicture = wall::observe,
                    verifyPicture = { wall.verify(6, ActionTime(it, it)) },
                    onChange = { online ->
                        if (!online) {
                            switchToTab(0)
                            val before = ui.documentIdentity()
                            assertEquals(document, before, "Bước 3: Giữ tab gốc và không F5")
                            if (ui.enabled(START)) {
                                ui.press(START)
                                assertTrue(ui.waitUntil { ui.showsNotice(error) }, "Bước 3: Web báo camera mất kết nối")
                            } else assertTrue(ui.locked(START), "Bước 3: Start bị khóa")
                            assertFalse(ui.visible(RUNNING), "Bước 3: Không có phiên chạy")
                            val body = fields.zip(listOf(camera, batch, 50, apiDirection)).toMap()
                            val response = pig.startSession(body)
                            assertEquals(status, response.status, "Bước 4: API từ chối tạo phiên")
                            assertEquals(error, ResponseSpec.stringField(response.json, errorField), "Bước 4: Lý do camera mất kết nối")
                            assertFalse(sessions(5).any { it.batch == batch }, "Bước 5: Không có phiên mã lô thử")
                            offlineAttempt.finished = true
                        }
                    },
                )
                switchToTab(0)
                ui.reload()
                ready()
                val run = start(7, camera)
                assertTrue(ui.visible(RUNNING) && ui.visible(LIVE), "Bước 7: RUNNING và LIVE")
                cancelChecked(run, pig, 8)
            }
        }
    }

    private fun livePreview(camera: String, step: Int): Double {
        var previous: Double? = null
        assertTrue(ui.waitUntil(10_000) {
            val now = ui.videoFrame()
            val old = previous
            previous = now
            now != null && old != null && now > old && ui.cameraInCorner(camera)
        }, "Bước $step: Hình trực tiếp đang tiến và mã camera trong 10 giây")
        val frame = ui.videoFrame()
        assertNotNull(frame, "Bước $step: Đọc được thời điểm phát")
        return frame
    }

    private fun cancelChecked(a: Attempt, api: PigCountingApiClient, step: Int) {
        val path = fixture("ACTIVE_PATH", step)
        val cancelledField = fixture("CANCEL_STATUS_FIELD", step)
        confirmation(a, step, reset = true)
        a.submitted = true
        ui.accept()
        assertTrue(ui.waitUntil { !ui.visible(RUNNING) }, "Bước $step: Không còn phiên đang chạy")
        val active = api.activeSession(path, a.camera)
        assertEquals(200, active.status, "Bước $step: API phiên hiện tại")
        val state = PigCountingSpec.activeSessionState(active)
        assertNotNull(state, "Bước $step: Đọc được trạng thái phiên hiện tại")
        assertNull(state.session, "Bước $step: Camera không còn phiên")
        val cancelled = api.sessions(0)
        assertEquals(200, cancelled.status, "Bước $step: Đọc trạng thái đã hủy")
        assertEquals("Cancelled", PigCountingSpec.status(cancelled, a.code, cancelledField), "Bước $step: Phiên chuyển Cancelled")
        a.finished = true
    }

    private fun verifyHistory(id: String, count: Int, step: Int) {
        assertTrue(history.waitUntil { history.rows().any { it.id == id } }, "Bước $step: Phiên xuất hiện trong Counting History")
        assertEquals(count, history.rows().single { it.id == id }.aiCount, "Bước $step: AI COUNT trong History")
    }

    private fun remaining(deadline: Instant): Long = Duration.between(Instant.now(), deadline).toMillis()

    private companion object {
        const val SESSIONS = "/api/pig-counting/sessions"
    }
}
