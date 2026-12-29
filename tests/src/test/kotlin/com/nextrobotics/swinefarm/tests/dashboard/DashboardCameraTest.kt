package com.nextrobotics.swinefarm.tests.dashboard

import com.google.gson.JsonObject
import com.nextrobotics.swinefarm.api.client.CameraApiClient
import com.nextrobotics.swinefarm.api.client.EventApiClient
import com.nextrobotics.swinefarm.api.spec.CameraListSpec
import com.nextrobotics.swinefarm.api.spec.EventResponseSpec
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.pages.camera.CameraWizardPage
import com.nextrobotics.swinefarm.pages.common.LayoutPage
import com.nextrobotics.swinefarm.pages.common.NavBarPage
import com.nextrobotics.swinefarm.pages.events.EventsPage
import com.nextrobotics.swinefarm.tests.support.ActionTime
import com.nextrobotics.swinefarm.tests.support.InstallationCheckpoints
import com.nextrobotics.swinefarm.tests.support.NETWORK_RECOVERY_LIMIT
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import java.nio.file.Path
import java.time.Instant
import java.util.concurrent.TimeUnit

@Tag("TCDASH")
class DashboardCameraTest : DashboardTestSupport() {
    @Test
    @Tag("TCDASH_006")
    @Tag("RecoveryCase")
    @DisplayName("TCDASH_006 Hai ô camera tự cập nhật trong 60 giây khi camera test mất kết nối, có event Camera Offline, và tự về khi nối lại")
    fun TCDASH_006() {
        val cameraId = fixture(1, "SF_TEST_CAMERA_ID", "Cần mã camera test đang Online")
        verifyOutage(listOf(cameraId), OutageSteps(events = 6, restore = 7, poll = 8, back = 9)) { active, offline ->
            assertTrue(dashboard.waitUntil {
                dashboard.cameraLegend().associate { it.label to it.count } == mapOf("Online" to active, "Offline" to offline)
            }, "Bước 4: Chú thích Online và Offline không khớp hai ô")
            val counts = totals(response(5), 5)
            assertEquals(active to offline, counts.active to counts.offline, "Bước 5: activeCameras và offlineCameras")
        }
        finishWithBlockers()
    }

    @Test
    @Tag("TCDASH_042")
    @Tag("RecoveryCase")
    @DisplayName("TCDASH_042 Xác minh khi ngắt cùng lúc luồng của 1 camera IP và 1 camera analog từ phòng máy chủ thì cả 2 chuyển sang ngoại tuyến trên Dashboard trong tối đa 60 giây, mỗi camera có 1 event \"Camera Offline\"; nối lại thì cả 2 tự về Online.")
    fun TCDASH_042() {
        val keys = com.nextrobotics.swinefarm.tests.support.SharedCameras.acceptanceKeys("SF_DASH_OUTAGE")
        val ids = listOf(
            fixture(1, keys.first, "Cần mã camera IP đang Online"),
            fixture(1, keys.second, "Cần mã camera analog đang Online, lấy hình qua đầu ghi"),
        )
        if (ids.distinct().size != ids.size) blocked(1, "cần hai camera khác nhau")
        verifyOutage(ids, OutageSteps(events = 4, restore = 5, poll = 6, back = 7, checkWall = true))
        finishWithBlockers()
    }

    /** Số thứ tự bước của phần kiểm event, nối lại, hỏi API và hai ô trở về; các bước trước đó trùng nhau ở TCDASH_006 và 042. */
    private class OutageSteps(val events: Int, val restore: Int, val poll: Int, val back: Int, val checkWall: Boolean = false)

    /** Kỹ thuật viên ngắt rồi nối lại [ids] theo tệp checkpoint. [whileOffline] nhận số Active và Offline mong đợi khi đang ngắt. */
    private fun verifyOutage(ids: List<String>, at: OutageSteps, whileOffline: (Int, Int) -> Unit = { _, _ -> }) {
        val checkpoints = cameraCheckpoints(2)
        val limitSeconds = if (at.checkWall) NETWORK_RECOVERY_LIMIT.seconds else devText(at.poll, "SF_CAMERA_RECONNECT_SECONDS", "số giây tối đa để camera tự kết nối lại")?.let { text ->
            text.toLongOrNull()?.takeIf { it > 0 } ?: blocked(at.poll, "SF_CAMERA_RECONNECT_SECONDS phải là số giây")
        }
        openDashboard()
        val values = metrics(1)
        val (active, total) = pair(values[0], 1)
        val offline = present(values[1].replace(",", "").toIntOrNull(), "Bước 1: Thiếu số Offline Cameras")
        assertEquals(total, active + offline, "Bước 1: Tổng camera")
        val token = tokenOf()
        if (!online(token, ids, 1)) blocked(1, "cần camera test đang Online")
        val wall = if (at.checkWall) {
            val cameras = cameraResponse(token, 1)
            watchWall(ids.map { id ->
                val row = CameraListSpec.managementCamera(cameras, id)
                present(row?.name, "Bước 1: thiếu tên camera") to present(row?.zone, "Bước 1: thiếu khu vực camera")
            }, 1)
        } else null
        val eventsBefore = offlineEvents(token, ids, 1).mapNotNull(EventResponseSpec::id).toSet()
        val document = dashboard.documentIdentity()
        fun boxes(a: Int, c: Int): Boolean =
            dashboard.metrics().take(2).map { it?.filterNot { char -> char == ',' || char == ' ' } } == listOf("$a/$total", "$c")

        var restoredAt = 0L
        AutoCloseable {
            restoredAt = signal(checkpoints, "camera-reconnected", at.restore, ids) { wall?.observe() }
        }.use {
            val cutAt = signal(checkpoints, "camera-disconnected", 2, ids)
            assertConfirmedWithin(3, cutAt, UPDATE_LIMIT, "Hai ô camera chưa đổi trong 60 giây kể từ lúc mất kết nối") {
                boxes(active - ids.size, offline + ids.size)
            }
            assertEquals(document, dashboard.documentIdentity(), "Bước 3: Trang tự tải lại")
            whileOffline(active - ids.size, offline + ids.size)
            assertOfflineEvents(at.events, token, ids, eventsBefore)
        }

        if (limitSeconds == null) return
        val restored = Instant.now().minusNanos(System.nanoTime() - restoredAt)
        var nextPoll = restoredAt
        var back = false
        assertConfirmedWithin(at.poll, restoredAt, TimeUnit.SECONDS.toMillis(limitSeconds), "Camera chưa Online lại trong $limitSeconds giây") {
            wall?.observe()
            val now = System.nanoTime()
            if (now >= nextPoll) {
                nextPoll = now + POLL_NANOS
                back = online(token, ids, at.poll)
            }
            back
        }
        val onlineAt = System.nanoTime()
        log.info("Bước {}: camera Online lại sau {} giây", at.poll, TimeUnit.NANOSECONDS.toSeconds(onlineAt - restoredAt))
        assertTrue(observedWithin(onlineAt) {
            wall?.observe()
            boxes(active, offline)
        }, "Bước ${at.back}: Hai ô chưa về giá trị ban đầu trong 5 giây")
        wall?.verify(at.poll, ActionTime(restored, restored))
        assertEquals(document, dashboard.documentIdentity(), "Bước ${at.back}: Trang tự tải lại")
    }

    private fun online(token: String, ids: List<String>, step: Int): Boolean {
        val cameras = cameraResponse(token, step)
        return ids.all { id ->
            present(CameraListSpec.managementCamera(cameras, id)?.cameraStatus, "Bước $step: Thiếu camera test hoặc cameraStatus trong API")
                .equals("online", true)
        }
    }

    /** Mỗi camera của [ids] có đúng 1 event Camera Offline mới, mức Critical, Status New, ở API và ở trang AI Events mở trong tab khác. */
    private fun assertOfflineEvents(step: Int, token: String, ids: List<String>, before: Set<String>) {
        var fresh = emptyList<JsonObject>()
        dashboard.waitUntil {
            fresh = offlineEvents(token, ids, step).filter { EventResponseSpec.id(it) !in before }
            fresh.mapNotNull(EventResponseSpec::camera).toSet() == ids.toSet()
        }
        assertEquals(ids.sorted(), fresh.mapNotNull(EventResponseSpec::camera).sorted(), "Bước $step: Mỗi camera có 1 event Camera Offline mới")
        assertTrue(fresh.all { EventResponseSpec.severity(it) == CRITICAL && EventResponseSpec.status(it) == NEW },
            "Bước $step: Event Camera Offline phải có mức Critical, Status New")
        val list = EventsPage(openNewTab())
        try {
            list.open()
            assertTrue(list.waitForRows(), "Bước $step: AI Events chưa có dữ liệu")
            fresh.mapNotNull(EventResponseSpec::id).forEach { id ->
                var labels = emptyList<String>()
                val found = list.scanNewestRows { _, row -> (row.id == id).also { if (it) labels = row.values.flatMap(String::lines).map(String::trim) } }
                assertTrue(found == true && listOf(CAMERA_OFFLINE, CRITICAL, NEW).all { it in labels },
                    "Bước $step: AI Events thiếu dòng Camera Offline, Critical, New của camera test")
            }
        } finally {
            switchToTab(0)
        }
    }

    private fun offlineEvents(token: String, ids: List<String>, step: Int): List<JsonObject> {
        val result = EventApiClient(token).use { it.list(EVENT_WINDOW) }
        assertEquals(200, result.status, "Bước $step: GET /api/events")
        return EventResponseSpec.items(result).filter {
            EventResponseSpec.type(it) == CAMERA_OFFLINE && EventResponseSpec.camera(it) in ids
        }
    }

    @Test
    @Tag("TCDASH_033")
    @Tag("PerformanceCase")
    @DisplayName("TCDASH_033 Box Active Cameras tự cập nhật tổng camera trong 5 giây sau khi thêm camera test")
    fun TCDASH_033() {
        gated(2, "SF_DASH_CAMERA_SLOT", "Cần lượt riêng để thêm camera test, có dev gỡ camera sau khi chạy")
        val setup = cameraFixture()
        val checkpoints = cameraCheckpoints(9)
        val token = tokenOf()
        assertFalse(cameraExists(token, setup.id, 2), "Bước 2: Mã camera test đã tồn tại, dừng để giữ dữ liệu")
        openDashboard()
        val initial = metrics(1)
        val (active, total) = pair(initial[0], 1)
        val offline = initial[1].replace(",", "").toInt()

        val tab = openNewTab()
        val wizard = CameraWizardPage(tab)
        try {
            wizard.navigate("/")
            NavBarPage(tab).clickMenu("Camera Management")
        } finally {
            switchToTab(0)
        }
        val document = dashboard.documentIdentity()
        wizard.open()
        assertTrue(wizard.isOpen(), "Bước 2: Hộp Add New Camera")
        wizard.fillBasics(setup)
        wizard.next()
        wizard.fillConnection(setup)
        wizard.next()
        wizard.fillAuthentication(setup)
        wizard.next()
        assertTrue(wizard.hasAiStep(), "Bước 3: Hộp phải tới bước chọn mô hình AI")
        wizard.next()
        assertTrue(wizard.showsReview(setup.id, setup.name), "Bước 4: Màn xác nhận phải hiện đúng camera test")
        assertFalse(cameraExists(token, setup.id, 4), "Bước 4: Camera chưa được lưu")
        assertEquals(total, pair(metrics(4)[0], 4).second, "Bước 4: Tổng camera chưa đổi")

        AutoCloseable { awaitRemoval(checkpoints, token, setup) }.use {
            val savedAt = System.nanoTime()
            assertTrue(wizard.submit(), "Bước 5: API chưa xác nhận yêu cầu thêm camera")
            assertTrue(observedWithin(savedAt, page = wizard) { !wizard.isOpen() && wizard.containsCamera(setup.id) },
                "Bước 5: Hộp đóng và Camera Management có camera test")
            assertTrue(observedWithin(savedAt) { shownTotal() == total + 1 }, "Bước 6: Dashboard chưa tăng tổng trong 5 giây")
            assertEquals(document, dashboard.documentIdentity(), "Bước 6: Trang tự tải lại")
            val status = present(wizard.cameraStatus(setup.id), "Bước 7: Thiếu trạng thái camera test")
            val expected = when (status.lowercase()) {
                "online" -> active + 1 to offline
                "offline" -> active to offline + 1
                else -> org.junit.jupiter.api.fail("Bước 7: Camera test phải Online hoặc Offline")
            }
            val after = metrics(7)
            assertEquals(expected, pair(after[0], 7).first to after[1].replace(",", "").toInt(),
                "Bước 7: Hai ô phải theo trạng thái camera test ở Camera Management")
            val api = totals(response(8), 8)
            assertEquals(total + 1, api.active + api.offline, "Bước 8: activeCameras + offlineCameras")
        }
        val table = LayoutPage(tab)
        wizard.reload()
        assertTrue(wizard.waitUntil { table.dataRowCount() >= minOf(total, 1) && !wizard.containsCamera(setup.id) },
            "Bước 9: Camera Management vẫn còn dòng camera test")
        dashboard.reload()
        assertTrue(dashboard.waitUntil { shownTotal() == total }, "Bước 10: Số sau dấu / chưa trở về giá trị ban đầu")
    }

    private fun shownTotal(): Int? = dashboard.metrics()[0]?.substringAfter("/")?.trim()?.replace(",", "")?.toIntOrNull()

    /**
     * Web không có thao tác xóa camera nên dev gỡ camera test; chạy cả khi TC lỗi giữa chừng để không để lại dữ liệu.
     * Web có thể ghi camera sau khi hộp thêm camera đã hết giờ chờ, nên theo dõi thêm rồi mới kết luận không có gì để gỡ (PB-082).
     */
    private fun awaitRemoval(checkpoints: InstallationCheckpoints, token: String, setup: CameraWizardPage.CameraFixture) {
        if (!dashboard.waitUntil(LATE_SAVE_WINDOW) { cameraExists(token, setup.id, 9) }) return
        signal(checkpoints, "camera-removed", 9, listOf(setup.id, setup.name))
        assertFalse(cameraExists(token, setup.id, 9), "Bước 9: Dev báo đã gỡ nhưng API vẫn còn camera test")
    }

    private fun cameraFixture() = CameraWizardPage.CameraFixture(
        "TCDASH cam 01", "CAM-TCDASH-01", "Văn phòng",
        fixture(3, "SF_DASH_CAMERA_VENDOR", "Cần nhà cung cấp của camera test"),
        fixture(3, "SF_TEST_CAMERA_IP", "Cần IP camera test"),
        fixture(3, "SF_DASH_CAMERA_PORT", "Cần cổng camera test"),
        fixture(3, "SF_DASH_CAMERA_USER", "Cần tài khoản camera test"),
        fixture(3, "SF_DASH_CAMERA_PASS", "Cần mật khẩu camera test"),
    )

    private fun cameraCheckpoints(step: Int) = InstallationCheckpoints(
        Path.of(fixture(step, "SF_CAMERA_CHECKPOINTS", "Cần thư mục nhận xác nhận thao tác camera của dev hoặc kỹ thuật")), testId,
    )

    private fun cameraExists(token: String, id: String, step: Int): Boolean =
        CameraListSpec.containsCamera(cameraResponse(token, step), id)

    private fun cameraResponse(token: String, step: Int): ApiResult = CameraApiClient(token).use { it.list() }.also {
        assertEquals(200, it.status, "Bước $step: GET /api/cameras")
    }

    companion object {
        private const val CAMERA_OFFLINE = "Camera Offline"
        private const val LATE_SAVE_WINDOW = 5_000L
        private const val EVENT_WINDOW = 200
        private val POLL_NANOS = TimeUnit.SECONDS.toNanos(5)
    }
}
