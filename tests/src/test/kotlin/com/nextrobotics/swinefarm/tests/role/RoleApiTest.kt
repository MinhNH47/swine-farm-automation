package com.nextrobotics.swinefarm.tests.role

import com.nextrobotics.swinefarm.api.client.CameraApiClient
import com.nextrobotics.swinefarm.api.client.EventApiClient
import com.nextrobotics.swinefarm.api.client.UserApiClient
import com.nextrobotics.swinefarm.api.spec.CameraListSpec
import com.nextrobotics.swinefarm.api.spec.EventResponseSpec
import com.nextrobotics.swinefarm.api.spec.ResponseSpec
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.tests.support.DeleteRequest
import com.nextrobotics.swinefarm.tests.support.RefusedDeletes
import com.nextrobotics.swinefarm.tests.support.SharedCameras
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull

/** Đợt 1: quyền mặc định của 4 nhóm, kiểm qua API. */
class RoleApiTest : RoleTestSupport() {

    @Test
    @Tag("TCROLE_001") @Tag("SecurityPermissionCase")
    @DisplayName("TCROLE_001 Quyền Xử lý sự kiện mặc định ở API: 3 nhóm đổi được Status, Operator bị từ chối")
    fun TCROLE_001() {
        requireDefaultPermissions()
        val seeds = publishEvents(1, "E1", "E2", "E3", "E4")
        val ids = seeds.map { fixtures.seededId(it, 2) }
        assertEquals(List(4) { NEW }, eventStatuses(2, seeds), "Bước 2: status 4 event")
        ALLOWED.forEachIndexed { index, role ->
            assertEquals(200, changeStatus(ids[index], RESOLVED, tokenOf(role)).status, "Bước ${index + 3}: ${role.name} đổi Status")
        }
        val operator = tokenOf(Role.OPERATOR)
        assertAll(
            { assertDenied(changeStatus(ids.last(), RESOLVED, operator), 6, "Operator đổi sang Resolved") },
            { assertDenied(changeStatus(ids.last(), FALSE_POSITIVE, operator), 7, "Operator đổi sang False Positive") },
            { assertEquals(listOf(RESOLVED, RESOLVED, RESOLVED, NEW), eventStatuses(8, seeds), "Bước 8: status 4 event") },
        )
    }

    @Test
    @Tag("TCROLE_002") @Tag("SecurityPermissionCase")
    @DisplayName("TCROLE_002 Quyền Quản lý camera mặc định ở API: 3 nhóm trên sửa được tên, Operator bị từ chối; cả 4 nhóm đều không xóa được camera")
    fun TCROLE_002() {
        requireDefaultPermissions()
        val response = CameraApiClient(tokenOf(), qaOrigin()).use { it.list() }
        val target = SharedCameras.deleteTarget(1, DELETE_CAMERA, DELETE_PATH, response)
        val name = originalName(onlineCamera(cameras(1), target.id))
        val operator = tokenOf(Role.OPERATOR)
        var deletes: RefusedDeletes? = null
        independently(
            {
                // Tên camera là dấu nhận biết khi kiểm đường dẫn xóa nên phần này chạy xong trước lần sửa tên đầu tiên.
                val requests = Role.entries.map { DeleteRequest(it.name, tokenOf(it), target) }
                deletes = RefusedDeletes.prepare(6, qaOrigin(), DELETE_DISPOSABLE, tokenOf(), requests, RefusedDeletes.expectedCodes(6, DELETE_STATUS, requests.size))
            },
            {
                val listing = CameraApiClient(operator, qaOrigin()).use { it.list() }
                assertEquals(200, listing.status, "Bước 1: Operator đọc danh sách camera")
                assertFalse(CameraListSpec.exposesPassword(listing), "Bước 1: response không có trường password")
                assertEquals(name, cameraName(target.id, 1, operator), "Bước 1: tên cũ của camera")
                keepCameraName(target.id, name)
                ALLOWED.zip(listOf("sa", "fm", "pp")).forEachIndexed { index, (role, code) ->
                    assertEquals(200, renameByApi(target.id, "$TEST_NAME $code $runId", tokenOf(role)).status, "Bước ${index + 2}: ${role.name} sửa tên camera")
                }
                independently(
                    { assertDenied(renameByApi(target.id, "$TEST_NAME op $runId", operator), 5, "Operator sửa tên camera") },
                    { deletes?.sendAll() },
                    { assertEquals("$TEST_NAME pp $runId", cameraName(target.id, 7, operator), "Bước 7: camera còn và giữ tên do Pigpro đặt; mất camera thì dev cần tạo lại") },
                    {
                        assertEquals(200, renameByApi(target.id, name, tokenOf()).status, "Bước 8: System Admin trả tên cũ")
                        assertEquals(name, cameraName(target.id, 8), "Bước 8: tên về như ban đầu")
                    },
                )
            },
        )
    }

    @Test
    @Tag("TCROLE_003") @Tag("SecurityPermissionCase")
    @DisplayName("TCROLE_003 Dừng, bật service của camera theo quyền bật, tắt pipeline AI ở API: 3 nhóm trên làm được, Operator bị từ chối, trả service về đang chạy")
    fun TCROLE_003() {
        requireDefaultPermissions()
        val camera = serviceCamera()
        val operator = tokenOf(Role.OPERATOR)
        keepServiceRunning(camera)
        assertEquals(200, stopByApi(camera, tokenOf()).status, "Bước 1: System Admin dừng service")
        assertState(camera, STOPPED, 1)
        assertEquals(200, startByApi(camera, tokenOf(Role.FARM_MANAGER), 2).status, "Bước 2: Farm Manager bật service")
        assertState(camera, RUNNING, 2)
        assertEquals(200, stopByApi(camera, tokenOf(Role.PIGPRO)).status, "Bước 3: Pigpro dừng service")
        assertState(camera, STOPPED, 3)
        assertDenied(startByApi(camera, operator, 4), 4, "Operator bật service")
        assertEquals(STOPPED, serviceState(camera, 5, operator), "Bước 5: service vẫn dừng")
        assertEquals(200, startByApi(camera, tokenOf(), 6).status, "Bước 6: System Admin bật service")
        assertState(camera, RUNNING, 6)
        assertEquals(RUNNING, serviceState(camera, 7, operator), "Bước 7: service về đang chạy")
    }

    @Test
    @Tag("TCROLE_013") @Tag("SecurityPermissionCase")
    @DisplayName("TCROLE_013 Operator đọc được event, camera qua API; tài khoản, nhóm quyền trả 403; không token trả 401")
    fun TCROLE_013() {
        independently(
            {
                // Lấy token một lần cho cả năm bước. Thiếu tài khoản thì chỉ các bước này Blocked.
                val operator = tokenOf(Role.OPERATOR)
                independently(
                    {
                        val events = EventApiClient(operator).use { it.list(50) }
                        assertEquals(200, events.status, "Bước 1: GET /api/events")
                        assertNotNull(EventResponseSpec.list(events), "Bước 1: body có items, total, limit, offset")
                    },
                    {
                        val result = EventApiClient(operator).use { it.summary() }
                        assertEquals(200, result.status, "Bước 2: GET /api/events/summary")
                        independently(
                            { assertNotNull(EventResponseSpec.integers(result, devList(SUMMARY_FIELDS, 2, BOXES)), "Bước 2: body có số nguyên của $BOXES box đầu") },
                            {
                                val rate = EventResponseSpec.event(result)?.get(RATE_FIELD)
                                assertNotNull(rate, "Bước 2: body có tỷ lệ False Positive")
                                if (rate.isJsonNull) blocked(2, "tỷ lệ False Positive đang null vì hôm nay chưa có event nào được đóng, chạy lại sau khi có")
                                assertNotNull(EventResponseSpec.falsePositiveRate(result), "Bước 2: tỷ lệ False Positive là số")
                            },
                        )
                    },
                    {
                        val result = CameraApiClient(operator).use { it.list() }
                        assertEquals(200, result.status, "Bước 3: GET /api/cameras")
                        assertTrue(CameraListSpec.managementCameras(result).isNotEmpty(), "Bước 3: có danh sách camera")
                        assertFalse(CameraListSpec.exposesPassword(result), "Bước 3: response không có trường password")
                    },
                    {
                        val result = UserApiClient(operator).use { it.list() }
                        assertDenied(result, 4, "Operator đọc danh sách tài khoản")
                        assertTrue(ResponseSpec.items(result.json).isEmpty(), "Bước 4: response không có danh sách tài khoản")
                    },
                    {
                        val result = UserApiClient(operator).use { it.permissionGroups() }
                        assertDenied(result, 5, "Operator đọc nhóm quyền")
                        assertTrue(ResponseSpec.items(result.json).isEmpty(), "Bước 5: response không có danh sách nhóm quyền")
                    },
                )
            },
            { assertEquals(401, CameraApiClient(null).use { it.list() }.status, "Bước 6: GET /api/cameras không có token") },
        )
    }

    private companion object {
        val ALLOWED = listOf(Role.SYSTEM_ADMIN, Role.FARM_MANAGER, Role.PIGPRO)
        const val RATE_FIELD = "falsePositiveRate"

        /** Tên trường của các box đầu trong `GET /api/events/summary`, chưa tính box tỷ lệ. */
        const val SUMMARY_FIELDS = "SF_TCEVT_SUMMARY_FIELDS"
        const val BOXES = 3
        const val DELETE_CAMERA = "SF_TCROLE_DELETE_CAMERA_ID"
        const val DELETE_DISPOSABLE = "SF_TCROLE_DELETE_DISPOSABLE"
        const val DELETE_PATH = "SF_CAM_API_DELETE"
        const val DELETE_STATUS = "SF_CAM_DELETE_STATUS"
    }
}
