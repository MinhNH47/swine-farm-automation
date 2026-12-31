package com.nextrobotics.swinefarm.tests.wall

import com.nextrobotics.swinefarm.api.client.DashboardApiClient
import com.nextrobotics.swinefarm.api.spec.CameraListSpec
import com.nextrobotics.swinefarm.api.spec.DashboardSpec
import com.nextrobotics.swinefarm.pages.camera.CameraWallPage
import com.nextrobotics.swinefarm.pages.camera.CameraWizardPage.Step
import com.nextrobotics.swinefarm.tests.camera.CameraFlowSupport
import com.nextrobotics.swinefarm.tests.support.cameraCheckpoints
import java.time.Duration
import java.time.Instant
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import java.net.URI

@Tag("TCWALL")
class CameraWallLifecycleTest : CameraFlowSupport() {
    @Test
    @Tag("TCWALL_015") @Tag("EdgeCase") @Tag("manual")
    @DisplayName("TCWALL_015 Camera mới thêm hiện trên Camera Wall không cần F5, có hình trong 10 giây, không có Alert, Total Cameras tăng 1 khớp Dashboard")
    fun TCWALL_015() {
        qaOrigin()
        openManagement()
        val configured = addFixture()
        val port = configured.mainStream?.let { URI(it).port }?.takeIf { it > 0 }?.toString() ?: configured.port
        val fixture = configured.copy(port = port)
        val wall = wallTab()
        val before = completeCameraList(1)
        assertTrue(wall.waitUntil { wall.headingVisible() && total(wall) == before.size },
            "Bước 1: box Total Cameras đã tải đủ để ghi T0")
        val document = wall.documentIdentity()

        val signalCheckpoints = cameraCheckpoints(testId, 4)
        withOwnedCamera(fixture) {
            switchToTab(0)
            openAdd(fixture)
            enterBasic(wizard, fixture)
            checkSuccess(wizard, 2)
            next(wizard, Step.AI, 2)
            val models = wizard.modelNames()
            assertTrue(models.isNotEmpty(), "Bước 2: có danh sách mô hình AI để kiểm trạng thái mặc định")
            models.filter { wizard.modelSelected(it) }.forEach { wizard.setModel(it, false) }
            assertTrue(models.none { wizard.modelSelected(it) }, "Bước 2: không chọn mô hình AI")
            next(wizard, Step.CONFIRM, 2)
            assertTrue(wizard.submitEnabled(), "Bước 2: nút thêm bật khi xác thực và luồng đã đạt")
            val signal = signalCheckpoints.request("camera-send-signal", listOf(
                fixture.id, "Ghi giờ camera bắt đầu gửi tín hiệu về Edge sau Deploy, theo đồng hồ UTC của máy chạy test.",
            ))
            log.info("Bước 4: chờ ghi mốc camera gửi tín hiệu tại {}", signal.label)
            val submitted = Instant.now()
            assertTrue(wizard.submit(ADD_AND_DEPLOY), "Bước 2: tạo camera fixture qua wizard thành công")
            var listed = false
            var totalAt: Instant? = null
            var liveAt: Instant? = null
            var previous: Double? = null
            fun sample() {
                if (!listed) listed = management.hasCamera(fixture.id)
                if (totalAt == null && total(wall) == before.size + 1) totalAt = Instant.now()
                if (liveAt == null) {
                    val position = wall.playbackPosition(fixture.name, fixture.zone)
                    val last = previous
                    previous = position
                    if (last != null && position != null && position > last &&
                        wall.tileBadge(fixture.name, fixture.zone) == LIVE && wall.alertMatches(fixture.name, fixture.zone, false)) {
                        liveAt = Instant.now()
                    }
                }
            }
            switchToTab(1)
            val initialBudget = Duration.between(Instant.now(), submitted.plusMillis(APPEAR_MS)).toMillis()
            if (initialBudget > 0) wall.waitUntil(initialBudget) { sample(); listed && totalAt != null && liveAt != null }
            sample()
            assertTrue(listed, "Bước 2: Camera Management hiện mã fixture")
            val counted = totalAt
            assertNotNull(counted, "Bước 3: Total Cameras tăng 1, không cần F5")
            assertEquals(document, wall.documentIdentity(), "Bước 3: Camera Wall giữ nguyên document")
            log.info("Bước 3: Total Cameras tăng sau {} ms kể từ lúc bấm Deploy", Duration.between(submitted, counted).toMillis())

            val signalAt = signalCheckpoints.confirmation(signal)
                ?: if (liveAt?.let { it <= submitted.plusMillis(APPEAR_MS) } == true) submitted
                else signalCheckpoints.await(signal, observe = ::sample)
                ?: blocked(4, "cần giờ camera thực sự gửi tín hiệu để kết luận hạn 10 giây")
            val budget = Duration.between(Instant.now(), signalAt.plusMillis(APPEAR_MS)).toMillis()
            if (liveAt == null && budget > 0) wall.waitUntil(budget) { sample(); liveAt != null }
            val live = liveAt
            assertNotNull(live, "Bước 4: ô đúng camera và khu vực, LIVE có hình chạy và không có Alert")
            val elapsed = Duration.between(signalAt, live).toMillis()
            assertTrue(elapsed in 0..APPEAR_MS, "Bước 4: hình chạy trong 10 giây từ lúc camera gửi tín hiệu")
            log.info("Bước 4: thấy video {} ms từ mốc đo, {} ms từ lúc bấm Deploy", elapsed, Duration.between(submitted, live).toMillis())

            val after = completeCameraList(5)
            val owned = after.singleOrNull { it.identity == fixture.id }
            assertNotNull(owned, "Bước 5: GET /api/cameras có camera fixture")
            assertTrue(owned.name == fixture.name && owned.reportedIp == fixture.ip && owned.zone == fixture.zone &&
                owned.aiModels?.isEmpty() == true, "Bước 5: xác nhận ID, tên, IP, khu vực và không có mô hình AI")
            assertEquals(before.size + 1, after.size, "Bước 5: /api/cameras tăng đúng một camera")
            val dashboard = DashboardApiClient(tokenOf()).use { it.overview() }
            assertEquals(200, dashboard.status, "Bước 5: GET /api/dashboard")
            val totals = DashboardSpec.cameraTotals(dashboard)
            assertNotNull(totals, "Bước 5: Dashboard API có activeCameras và offlineCameras")
            assertEquals(before.size + 1, totals.active + totals.offline, "Bước 5: tổng số camera khớp Dashboard")

            if (!cameraRemoved(fixture)) blocked(6, "cần dev gỡ camera ${fixture.id} khỏi dữ liệu test rồi xác nhận")
            switchToTab(0)
            management.reload()
            assertTrue(management.waitUntil {
                management.isCameraTableVisible() && management.visibleRowIds().isNotEmpty() && !management.hasCamera(fixture.id)
            }, "Bước 6: sau F5 Camera Management không còn camera test")

            switchToTab(1)
            wall.reload()
            assertTrue(wall.waitUntil(APPEAR_MS) { total(wall) == before.size && !wall.tileVisible(fixture.name, fixture.zone) },
                "Bước 7: sau F5 ô của camera test không còn, Total Cameras về T0")
            val remaining = completeCameraList(8)
            assertFalse(remaining.any { it.identity == fixture.id }, "Bước 8: API không còn đúng camera của lượt")
            assertEquals(before.map { it.identity }.toSet(), remaining.map { it.identity }.toSet(),
                "Bước 8: tập mã camera trở về ban đầu")
        }
    }

    private fun total(wall: CameraWallPage): Int? = wall.metrics().singleOrNull { it.label == TOTAL }?.number

    private fun completeCameraList(step: Int): List<CameraListSpec.ManagementCamera> {
        val records = CameraListSpec.completeManagementList(cameraResult(step))
        assertNotNull(records, "Bước $step: cần danh sách items và total đầy đủ từ GET /api/cameras")
        return records
    }

    private companion object {
        const val TOTAL = "Total Cameras"
        const val LIVE = "LIVE"
        const val ADD_AND_DEPLOY = "Add Camera & Deploy to Edge"
        const val APPEAR_MS = 10_000L
    }
}
