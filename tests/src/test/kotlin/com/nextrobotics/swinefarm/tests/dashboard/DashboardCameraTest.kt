package com.nextrobotics.swinefarm.tests.dashboard

import com.nextrobotics.swinefarm.api.client.CameraApiClient
import com.nextrobotics.swinefarm.api.spec.CameraListSpec
import com.nextrobotics.swinefarm.pages.camera.CameraWizardPage
import com.nextrobotics.swinefarm.pages.common.NavBarPage
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

@Tag("TCDASH")
class DashboardCameraTest : DashboardTestSupport() {
    @Test
    @Tag("TCDASH_028")
    @Tag("PerformanceCase")
    @DisplayName("TCDASH_028 Tự cập nhật Dashboard sau khi thêm và xóa camera test")
    fun TCDASH_028() {
        gated(2, "SF_DASH_CAMERA_SLOT", "Cần lượt riêng để thêm/xóa đúng camera test")
        val setup = cameraFixture()
        val token = tokenOf()
        assertFalse(cameraExists(token, setup.id, 2), "Bước 2: Mã camera test đã tồn tại, dừng để giữ dữ liệu")
        openDashboard()
        val initial = metrics(1)
        val (active, total) = pair(initial[0], 1)
        val offline = initial[1].replace(",", "").toInt()
        assertEquals(total, dashboard.cameraTotal(), "Bước 1: Tổng ở giữa vòng")

        val tab = openNewTab()
        val wizard = CameraWizardPage(tab)
        try {
            wizard.navigate("/")
            NavBarPage(tab).clickMenu("Camera Management")
        } finally {
            switchToTab(0)
        }
        val originalDocument = dashboard.documentStart()
        wizard.open()
        assertTrue(wizard.isOpen(), "Bước 2: Hộp Add New Camera")
        wizard.fillBasics(setup)
        wizard.next()
        wizard.fillConnection(setup)
        wizard.next()
        wizard.fillAuthentication(setup)
        wizard.next()
        assertTrue(wizard.hasAiStep(), "Bước 3: Wizard tới bước chọn AI model")
        wizard.next()
        assertTrue(wizard.showsReview(setup.id, setup.name), "Bước 4: Màn xác nhận phải hiện đúng camera test")
        assertFalse(cameraExists(token, setup.id, 4), "Bước 4: Camera chưa được lưu")
        assertEquals(total, pair(metrics(4)[0], 4).second, "Bước 4: Tổng camera chưa đổi")

        var verifiedCreation = false
        var reachedCleanup = false
        try {
            val savedAt = System.nanoTime()
            verifiedCreation = wizard.submit()
            assertTrue(verifiedCreation, "Bước 5: API chưa xác nhận yêu cầu thêm camera")
            assertTrue(observedWithin(savedAt, page = wizard) {
                !wizard.isOpen() && wizard.containsCamera(setup.id)
            }, "Bước 5: Wizard đóng và Camera Management có camera test")
            assertTrue(observedWithin(savedAt) {
                dashboard.metrics()[0]?.substringAfter(" / ")?.replace(",", "")?.toIntOrNull() == total + 1 &&
                    dashboard.cameraTotal() == total + 1
            }, "Bước 6: Dashboard chưa tăng tổng trong 5 giây")
            assertEquals(originalDocument, dashboard.documentStart(), "Bước 6: Dashboard không tải lại")
            val status = present(wizard.cameraStatus(setup.id), "Bước 7: Thiếu trạng thái camera test")
            val expected = when (status.lowercase()) {
                "online" -> active + 1 to offline
                "offline" -> active to offline + 1
                else -> org.junit.jupiter.api.fail("Bước 7: Camera test phải Online hoặc Offline")
            }
            val after = metrics(7)
            assertEquals(expected, pair(after[0], 7).first to after[1].replace(",", "").toInt(),
                "Bước 7: Box phải thay đổi theo trạng thái camera test")
            val api = totals(response(8), 8)
            assertEquals(total + 1, api.active + api.offline, "Bước 8: Tổng API")
            reachedCleanup = true
        } finally {
            val current = cameraResponse(token, 9)
            val exists = CameraListSpec.containsCamera(current, setup.id)
            val matchesFixture = CameraListSpec.containsFixture(current, setup.id, setup.name, setup.ip)
            if (exists && (verifiedCreation || matchesFixture)) {
                if (!wizard.containsCamera(setup.id)) wizard.reload()
                assertTrue(wizard.waitUntil { wizard.containsCamera(setup.id) }, "Bước 9: Không thấy camera test để dọn")
                val deletedAt = System.nanoTime()
                wizard.deleteCreatedCamera(setup.id)
                assertTrue(wizard.waitUntil { !wizard.containsCamera(setup.id) }, "Bước 9: Camera test vẫn còn trong bảng")
                assertFalse(cameraExists(token, setup.id, 9), "Bước 9: Camera test vẫn còn trong API")
                if (reachedCleanup) {
                    assertTrue(observedWithin(deletedAt) {
                        dashboard.metrics()[0]?.substringAfter(" / ")?.replace(",", "")?.toIntOrNull() == total
                    }, "Bước 10: Tổng không trở về baseline trong 5 giây")
                }
            } else {
                assertFalse(exists, "Bước 9: Không xác minh được camera cùng mã là fixture của lượt chạy để xóa")
                assertFalse(reachedCleanup, "Bước 9: Camera vừa tạo không còn để kiểm bước xóa")
            }
        }
        assertEquals(originalDocument, dashboard.documentStart(), "Bước 10: Dashboard không tải lại")
    }

    private fun cameraFixture(): CameraWizardPage.CameraFixture {
        val id = fixture(2, "SF_TEST_CAMERA_ID", "Dev cấp mã camera test dành riêng cho ca 028")
        if (id != TEST_ID) blocked(2, "Dev cấp camera có mã khớp dữ liệu TCDASH_028")
        val name = fixture(2, "SF_TEST_CAMERA_NAME", "Dev cấp tên camera test")
        if (name != TEST_NAME) blocked(2, "Dev cấp camera có tên khớp dữ liệu TCDASH_028")
        return CameraWizardPage.CameraFixture(
            name, id, "Văn phòng",
            fixture(3, "SF_DASH_CAMERA_VENDOR", "Dev cấp hãng camera, trường bắt buộc trong wizard"),
            fixture(3, "SF_TEST_CAMERA_IP", "Dev cấp IP camera test"),
            fixture(3, "SF_DASH_CAMERA_PORT", "Dev cấp cổng camera test"),
            fixture(3, "SF_DASH_CAMERA_USER", "Dev cấp tài khoản camera test"),
            fixture(3, "SF_DASH_CAMERA_PASS", "Dev cấp mật khẩu camera test"),
        )
    }

    private fun cameraExists(token: String, id: String, step: Int): Boolean =
        CameraListSpec.containsCamera(cameraResponse(token, step), id)

    private fun cameraResponse(token: String, step: Int): com.nextrobotics.swinefarm.core.base.ApiResult =
        CameraApiClient(token).use { it.list() }.also {
            assertEquals(200, it.status, "Bước $step: GET /api/cameras")
        }

    companion object {
        private const val TEST_ID = "CAM-TCDASH-01"
        private const val TEST_NAME = "TCDASH cam 01"
    }
}
