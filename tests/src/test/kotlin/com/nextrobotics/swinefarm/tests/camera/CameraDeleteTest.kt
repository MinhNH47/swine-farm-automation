package com.nextrobotics.swinefarm.tests.camera

import com.nextrobotics.swinefarm.api.spec.CameraListSpec.ManagementCamera
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.pages.camera.CameraManagementPage.Column
import com.nextrobotics.swinefarm.pages.common.DeleteControlsPage
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import org.junit.jupiter.api.function.Executable

/** Không nhóm quyền nào xóa được camera đã đăng ký, trên giao diện và qua API. */
@Tag("TCCAM")
class CameraDeleteTest : CameraFlowSupport() {

    @Test
    @Tag("TCCAM_013") @Tag("SecurityPermissionCase")
    @DisplayName("TCCAM_013 Không nhóm quyền nào thấy nút xóa camera và API từ chối lệnh xóa của cả 4 nhóm")
    fun TCCAM_013() {
        openManagement()
        val offline = offlineRow()
        val others = ROLES.filterKeys { it != Role.SYSTEM_ADMIN }.map { (role, name) -> { checkTable(role, name, offline) } }
        independently(
            { assertNoDelete(management, 1, ROLES.getValue(Role.SYSTEM_ADMIN)) },
            *others.toTypedArray(),
            { checkDialogs(offline) },
            ::checkDeleteRequests,
            ::finishWithBlockers,
        )
    }

    /** Camera Offline ở trang đầu của bảng, ưu tiên camera dev cung cấp cho lệnh xóa. */
    private fun offlineRow(): String {
        needFixture(records(1).isNotEmpty(), "web cần có camera")
        assertTrue(management.waitUntil { management.visibleRowIds().isNotEmpty() }, "Bước 1: bảng hiện các camera có trong API")
        val offline = management.visibleRowIds().zip(management.columnText(Column.STATUS)).filter { it.second == OFFLINE }.mapNotNull { it.first }
        return offline.firstOrNull { it == EnvConfig.optional(CAMERA_ID) } ?: offline.firstOrNull()
            ?: blocked(1, "cần camera Offline ở trang đầu của bảng")
    }

    private fun checkTable(role: Role, name: String, offline: String) {
        val (view, _) = roleTab(role)
        assertTrue(view.waitUntil { view.hasCamera(offline) }, "Bước 1: $name thấy dòng camera Offline")
        assertNoDelete(view, 1, name)
    }

    private fun checkDialogs(offline: String) {
        val controls = management.onSameTab(::DeleteControlsPage)
        management.openDetails(offline)
        assertTrue(management.waitUntil { management.dialogOpen() && management.detailLabels().isNotEmpty() }, "Bước 2: hộp chi tiết mở")
        val inDetails = controls.onPage()
        management.closeDetails()
        assertTrue(management.waitUntil { !management.dialogOpen() }, "Bước 2: hộp chi tiết đóng")
        openEdit(offline, 2)
        val inEditor = controls.onPage()
        closeEditor(step = 2)
        assertAll(
            { assertEquals(emptyList<String>(), inDetails, "Bước 2: không có nút xóa khi mở hộp chi tiết") },
            { assertEquals(emptyList<String>(), inEditor, "Bước 2: không có nút xóa khi mở hộp sửa") },
        )
    }

    /** Chỉ gửi khi đủ camera thử, đường dẫn và token của cả 4 nhóm. Mã 404 chỉ có nghĩa khi camera đang tồn tại nên phải đọc API trước. */
    private fun checkDeleteRequests() {
        val id = EnvConfig.optional(CAMERA_ID) ?: blocked(3, "cần dev cung cấp $CAMERA_ID")
        confirmedDeletePath(3, id)
        val before = records(3).singleOrNull { it.identity == id && it.reportedStatus.equals(OFFLINE, true) }
            ?: blocked(3, "$CAMERA_ID cần là camera đang Offline trên web")
        val tokens = ROLES.keys.associateWith { tokenOf(it) }
        independently({ sendDeletes(id, tokens) }, { assertKept(before) })
    }

    /** Gửi lần lượt; API nhận một lệnh xóa thì dừng. */
    private fun sendDeletes(id: String, tokens: Map<Role, String>) {
        val answers = linkedMapOf<String, Int>()
        for ((role, token) in tokens) {
            val result = sendDelete(3, id, token)
            answers[ROLES.getValue(role)] = result.status
            if (result.isSuccess) break
        }
        assertAll(answers.map { (name, status) ->
            Executable { assertTrue(status in REFUSED, "Bước 3: API phải từ chối lệnh xóa của $name, đang trả $status") }
        })
        assertDevText(STATUS_KEY, answers.values.map(Int::toString), 3, "mã từ chối theo thứ tự ${ROLES.values.joinToString()}")
    }

    private fun assertKept(before: ManagementCamera) {
        val after = records(4).singleOrNull { it.identity == before.identity }
        assertNotNull(after, "Bước 4: danh sách vẫn có camera đã dùng ở Request 1")
        assertTrue(before.settings == after.settings, "Bước 4: thông tin camera không đổi")
    }

    private companion object {
        const val CAMERA_ID = "SF_CAM_DELETE_CAMERA_ID"
        const val STATUS_KEY = "SF_CAM_DELETE_STATUS"
        val REFUSED = setOf(403, 404, 405)
        val ROLES = linkedMapOf(
            Role.SYSTEM_ADMIN to "System Admin", Role.FARM_MANAGER to "Farm Manager", Role.PIGPRO to "Pigpro", Role.OPERATOR to "Operator",
        )
    }
}
