package com.nextrobotics.swinefarm.tests.camera

import com.nextrobotics.swinefarm.api.spec.CameraListSpec
import com.nextrobotics.swinefarm.api.spec.CameraListSpec.ManagementCamera
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.pages.camera.CameraManagementPage.Column
import com.nextrobotics.swinefarm.tests.support.DeleteRequest
import com.nextrobotics.swinefarm.tests.support.RefusedDeletes
import com.nextrobotics.swinefarm.tests.support.SharedCameras
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull

/** Không nhóm quyền nào xóa được camera đã đăng ký, trên giao diện và qua API. */
@Tag("TCCAM")
class CameraDeleteTest : CameraFlowSupport() {

    @Test
    @Tag("TCCAM_013") @Tag("SecurityPermissionCase")
    @DisplayName("TCCAM_013 Không nhóm quyền nào thấy nút xóa camera và API từ chối lệnh xóa của cả 4 nhóm")
    fun TCCAM_013() {
        openManagement()
        needFixture(records(1).isNotEmpty(), "web cần có camera")
        assertTrue(management.waitUntil { management.visibleRowIds().isNotEmpty() }, "Bước 1: bảng hiện các camera có trong API")
        val offline = offlineRow()
        val others = ROLES.filterKeys { it != Role.SYSTEM_ADMIN }.map { (role, name) -> { checkTable(role, name, offline) } }
        independently(
            { assertNoDelete(management, 1, ROLES.getValue(Role.SYSTEM_ADMIN)) },
            *others.toTypedArray(),
            { checkDialogs(offline ?: blocked(2, "cần camera Offline ở trang đầu của bảng")) },
            ::checkDeleteRequests,
            ::finishWithBlockers,
        )
    }

    /** Camera Offline ở trang đầu của bảng, ưu tiên camera dev cung cấp cho lệnh xóa; null khi trang đầu không có. */
    private fun offlineRow(): String? {
        val offline = management.visibleRowIds().zip(management.columnText(Column.STATUS)).filter { it.second == OFFLINE }.mapNotNull { it.first }
        return offline.firstOrNull { it == EnvConfig.optional(CAMERA_ID) } ?: offline.firstOrNull()
    }

    private fun checkTable(role: Role, name: String, offline: String?) {
        val (view, _) = roleTab(role)
        if (offline != null) assertTrue(view.waitUntil { view.hasCamera(offline) }, "Bước 1: $name thấy dòng camera Offline")
        assertNoDelete(view, 1, name)
    }

    private fun checkDialogs(offline: String) = independently(
        {
            management.openDetails(offline)
            AutoCloseable {
                management.closeDetails()
                assertTrue(management.waitUntil { !management.dialogOpen() }, "Bước 2: hộp chi tiết đóng")
            }.use {
                assertTrue(management.waitUntil { management.dialogOpen() && management.detailLabels().isNotEmpty() }, "Bước 2: hộp chi tiết mở")
                assertNoDeleteControls(management, 2, "không có nút xóa khi mở hộp chi tiết")
            }
        },
        {
            openEdit(offline, 2)
            AutoCloseable { closeEditor(step = 2) }.use { assertNoDeleteControls(management, 2, "không có nút xóa khi mở hộp sửa") }
        },
    )

    /** Mọi điều kiện, kể cả token của 4 nhóm và mã từ chối, phải đủ trước lệnh đầu tiên. */
    private fun checkDeleteRequests() {
        val codes = RefusedDeletes.expectedCodes(3, STATUS_KEY, ROLES.size)
        val cameras = cameraResult(3)
        val target = SharedCameras.deleteTarget(3, CAMERA_ID, DELETE_PATH, cameras)
        val before = CameraListSpec.managementCameras(cameras).single { it.identity == target.id }
        if (!before.reportedStatus.equals(OFFLINE, true)) blocked(3, "$CAMERA_ID cần là camera đang Offline trên web")
        val requests = ROLES.map { (role, name) -> DeleteRequest(name, tokenOf(role), target) }
        val deletes = RefusedDeletes.prepare(3, qaOrigin(), DELETE_DISPOSABLE, tokenOf(), requests, codes)
        independently(deletes::sendAll, { assertKept(before) })
    }

    private fun assertKept(before: ManagementCamera) {
        val after = records(4).singleOrNull { it.identity == before.identity }
        assertNotNull(after, "Bước 4: danh sách vẫn có camera đã dùng ở Request 1")
        assertTrue(before.settings == after.settings, "Bước 4: thông tin camera không đổi")
    }

    private companion object {
        const val CAMERA_ID = "SF_CAM_DELETE_CAMERA_ID"
        const val STATUS_KEY = "SF_CAM_DELETE_STATUS"
        val ROLES = linkedMapOf(
            Role.SYSTEM_ADMIN to "System Admin", Role.FARM_MANAGER to "Farm Manager", Role.PIGPRO to "Pigpro", Role.OPERATOR to "Operator",
        )
    }
}
