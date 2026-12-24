package com.nextrobotics.swinefarm.tests.wall

import com.nextrobotics.swinefarm.api.client.DashboardApiClient
import com.nextrobotics.swinefarm.api.spec.CameraListSpec
import com.nextrobotics.swinefarm.api.spec.DashboardSpec
import com.nextrobotics.swinefarm.pages.camera.CameraWallPage
import com.nextrobotics.swinefarm.pages.camera.CameraWizardPage.Step
import com.nextrobotics.swinefarm.tests.camera.CameraFlowSupport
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
    @Tag("TCWALL_015") @Tag("EdgeCase")
    @DisplayName("TCWALL_015 Camera mới có hình trực tiếp và biến mất sau khi xóa")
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
            val submitted = System.nanoTime()
            assertTrue(wizard.submit(ADD_AND_DEPLOY), "Bước 2: tạo camera fixture qua wizard thành công")
            assertTrue(observeWithin(management, submitted, APPEAR_MS) { management.hasCamera(fixture.id) },
                "Bước 2: Camera Management hiện đúng mã fixture")

            val openingWall = System.nanoTime()
            switchToTab(1)
            assertTrue(observeWithin(wall, openingWall, UPDATE_MS) { total(wall) == before.size + 1 },
                "Bước 3: Total Cameras tăng 1 trong 5 giây từ khi về tab Wall")
            assertEquals(document, wall.documentIdentity(), "Bước 3: Camera Wall giữ nguyên document")
            val viewingTile = System.nanoTime()
            var firstFrame: Double? = null
            assertTrue(observeWithin(wall, viewingTile, APPEAR_MS) {
                val position = wall.playbackPosition(fixture.name, fixture.zone)
                val previous = firstFrame
                if (previous == null) firstFrame = position
                previous != null && position != null && position > previous &&
                    wall.tileBadge(fixture.name, fixture.zone) == LIVE && wall.alertStyle(fixture.name, fixture.zone).label == null
            }, "Bước 4: đúng ô và khu vực, có LIVE và hình phát trong 10 giây, không có Alert")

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

            switchToTab(0)
            val current = completeCameraList(6).singleOrNull { it.identity == fixture.id }
            assertTrue(current?.name == fixture.name && current.reportedIp == fixture.ip,
                "Bước 6: xác nhận lại camera sở hữu bởi lượt ngay trước khi xóa")
            management.openDeleteById(fixture.id)
            assertTrue(management.dialogOpen(), "Bước 6: có hộp xác nhận xóa camera")
            assertTrue(management.deleteStyle().background.isRed, "Bước 6: nút xác nhận xóa màu đỏ")
            management.confirmDelete()
            assertTrue(management.waitUntil { !management.hasCamera(fixture.id) },
                "Bước 6: camera fixture biến mất khỏi Camera Management")

            switchToTab(1)
            assertTrue(wall.waitUntil(UPDATE_MS) { !wall.tileVisible(fixture.name, fixture.zone) && total(wall) == before.size },
                "Bước 7: ô fixture biến mất, Total Cameras về T0")
            assertEquals(document, wall.documentIdentity(), "Bước 7: Camera Wall giữ nguyên document")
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
        const val UPDATE_MS = 5_000L
        const val APPEAR_MS = 10_000L
    }
}
