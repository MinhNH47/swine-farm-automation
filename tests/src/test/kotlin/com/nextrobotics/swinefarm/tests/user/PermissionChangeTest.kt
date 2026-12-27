package com.nextrobotics.swinefarm.tests.user

import com.nextrobotics.swinefarm.api.client.ApiCall
import com.nextrobotics.swinefarm.api.client.ConfiguredApiClient
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.pages.camera.CameraManagementPage
import com.nextrobotics.swinefarm.pages.camera.CameraWizardPage
import com.nextrobotics.swinefarm.pages.common.LoginPage
import com.nextrobotics.swinefarm.pages.user.PermissionGroupsPage.Cell
import com.nextrobotics.swinefarm.pages.user.PermissionGroupsPage.Icon
import com.nextrobotics.swinefarm.pages.user.UserManagementPage
import com.nextrobotics.swinefarm.tests.support.Permission
import com.nextrobotics.swinefarm.tests.support.PermissionEditor
import com.nextrobotics.swinefarm.tests.support.PermissionMatrix
import com.nextrobotics.swinefarm.tests.support.assertAddCameraLocked
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

/**
 * Sửa quyền nhóm và các lần sửa phải bị từ chối. Quyền áp cho mọi tài khoản của nhóm nên phần có ghi chỉ chạy khi bật cờ,
 * khi 4 nhóm đang ở mặc định, và việc trả quyền được đăng ký trước lần ghi đầu tiên ([PermissionEditor]).
 */
@Tag("TCUSER")
class PermissionChangeTest : UserTestSupport() {

    /** Lớp phủ của hộp che sidebar nên đổi sang VI trước khi mở hộp, để đọc được chữ "Không" của TC. */
    @Test
    @Tag("TCUSER_026") @Tag("EdgeCase")
    @DisplayName("TCUSER_026 Hộp quyền của Operator khóa quản lý người dùng ở \"Không\"; nhóm System Admin không mở được hộp sửa, API sửa trả 403")
    fun TCUSER_026() {
        openUsers()
        openGroupsTab(1)
        changeLanguage(VI, UserManagementPage.TITLE_VI, 1)
        val before = permissionMatrices(1)
        independently(
            {
                groups.clickCardAction(OPERATOR_INDEX)
                assertTrue(dialog.waitForOpen(), "Bước 1: hộp chỉnh sửa quyền của Operator mở")
                val others = groups.userChoices().withIndex().filter { it.value.text != NONE_VI }
                val opened = selectedChoices()
                val pressed = others.associate { (index, choice) ->
                    groups.pressUserChoice(index)
                    groups.waitUntil(CHOICE_WINDOW) { selectedChoices() != listOf(NONE_VI) }
                    choice.text to selectedChoices()
                }
                cancelDialog(3)
                assertAll(
                    { assertEquals(listOf(NONE_VI), opened, "Bước 1: quyền quản lý người dùng của Operator") },
                    { assertTrue(others.isNotEmpty(), "Bước 2: hộp có lựa chọn thêm, sửa để bấm thử") },
                    { assertEquals(emptyMap<String, List<String>>(), pressed.filterValues { it != listOf(NONE_VI) }, "Bước 2: lựa chọn đổi được sau khi bấm") },
                )
            },
            {
                groups.pressColumnIcon(SYSTEM_ADMIN_INDEX)
                assertNoDialog(3, "icon khóa ở đầu cột System Admin")
            },
            { assertEditRefused(ADMIN_GROUP_CALL, SYSTEM_ADMIN_INDEX, 4, tokenOf(), allow = false) },
            {
                val after = permissionMatrices(5)
                val expected = PermissionMatrix.defaults(permissionList(PermissionMatrix.API_KEYS, 5), devList(PermissionMatrix.API_LEVELS, 5, GROUPS_EN.size))
                assertEquals(emptyList<String>(), PermissionMatrix.differences(expected.filterKeys(SYSTEM_ADMIN::equals), after), "Bước 5: System Admin có mọi quyền")
            },
            { assertEquals(before, permissionMatrices(5), "Bước 5: quyền 4 nhóm không đổi") },
        )
    }

    @Test
    @Tag("TCUSER_027") @Tag("E2ECase")
    @DisplayName("TCUSER_027 Lưu quyền nhóm thì hộp đóng, bảng cập nhật tức thì và khớp API; đóng bằng X không đổi gì; trả quyền về mặc định")
    fun TCUSER_027() {
        val editor = cameraEditor(1)
        openUsers()
        openGroupsTab(1)
        val before = editor.matrix()
        val document = users.documentIdentity()
        setCameras(editor, on = false, step = 2)
        groups.closeDialog()
        assertDialogClosed(2)
        waitForQuietNetwork(users)
        assertEquals(before, editor.matrix(), "Bước 2: bảng quyền không đổi khi đóng bằng X")
        saveCameras(editor, on = false, step = 3)
        independently(
            {
                editor.assertOnlyChanged(before, PIGPRO_INDEX, Permission.CAMERAS_AND_AI, allowed = false, step = 4)
                assertEquals(document, users.documentIdentity(), "Bước 4: trang không tải lại")
            },
            {
                val expected = editor.baselineWith(PIGPRO_INDEX, Permission.CAMERAS_AND_AI, "false")
                assertEquals(emptyList<String>(), PermissionMatrix.differences(expected, permissionMatrices(5)), "Bước 5: chỉ quyền camera, pipeline và vùng AI của Pigpro bị tắt")
            },
            { returnCameras(editor, before, 6) },
        )
    }

    @Test
    @Tag("TCUSER_028") @Tag("E2ECase")
    @DisplayName("TCUSER_028 Tắt quyền camera của Pigpro thì API trả 403 tức thì, nút thêm camera khóa sau F5 mà không cần đăng nhập lại; trả quyền về mặc định")
    fun TCUSER_028() {
        val editor = cameraEditor(1)
        val pigpro = LoginPage(newSecondSession(Role.PIGPRO))
        pigpro.setViewport(1440, 900)
        val token = browserToken(pigpro)
        val view = pigpro.onSameTab(::CameraManagementPage)
        view.navigate(CameraManagementPage.PATH)
        assertAddOpens(view, 1)
        openUsers(step = 2)
        openGroupsTab(2)
        val before = editor.matrix()
        saveCameras(editor, on = false, step = 2)
        independently(
            { editor.assertOnlyChanged(before, PIGPRO_INDEX, Permission.CAMERAS_AND_AI, allowed = false, step = 2) },
            {
                view.reload()
                assertAddLocked(view, 3)
                assertTrue(token == browserToken(pigpro), "Bước 3: phiên cũ còn dùng được, không phải đăng nhập lại")
            },
            { assertAddCameraRefused(editor, token) },
            {
                returnCameras(editor, before, 5)
                view.reload()
                assertAddOpens(view, 6)
            },
        )
    }

    @Test
    @Tag("TCUSER_029") @Tag("SecurityPermissionCase")
    @DisplayName("TCUSER_029 Farm Manager thấy nút Sửa quyền và icon bút nhưng không mở được hộp; API sửa quyền bằng token Farm Manager trả 403")
    fun TCUSER_029() {
        openUsers(Role.FARM_MANAGER)
        openGroupsTab(1)
        val before = matrix()
        val token = browserToken(loginPage)
        val cards = groups.cards()
        assertAll(
            { assertEquals(GROUPS_EN, cards.map { it.name }, "Bước 1: 4 thẻ nhóm") },
            { assertTrue(before.isNotEmpty() && before.values.all { it.size == GROUPS_EN.size }, "Bước 1: bảng quyền đủ 4 cột nhóm") },
            { assertTrue(cards.drop(1).all { it.icon == Icon.PENCIL && it.action.isNotEmpty() }, "Bước 1: nút sửa quyền ở 3 thẻ dưới vẫn hiện") },
            { assertTrue(groups.columns().drop(1).all { it.icon == Icon.PENCIL }, "Bước 1: icon bút ở 3 cột dưới vẫn hiện") },
        )
        independently(
            {
                groups.pressCardAction(OPERATOR_INDEX)
                assertNoDialog(2, "nút sửa quyền ở thẻ Operator của Farm Manager")
            },
            {
                groups.pressColumnIcon(PIGPRO_INDEX)
                assertNoDialog(3, "icon bút ở cột Pigpro của Farm Manager")
            },
            { assertEditRefused(OPERATOR_GROUP_CALL, OPERATOR_INDEX, 4, token, allow = true) },
            {
                users.reload()
                openGroupsTab(5)
                assertEquals(before, matrix(), "Bước 5: bảng quyền không đổi")
                val events = permissionList(PermissionMatrix.EN_NAMES, 5).getValue(Permission.HANDLE_EVENTS)
                assertEquals(false, before[events]?.get(OPERATOR_INDEX)?.allowed, "Bước 5: Operator vẫn ⊗ ở dòng $events")
            },
        )
    }

    // ── Hộp quyền trên giao diện ──────────────────────────────────────────────

    private fun selectedChoices(): List<String> = groups.userChoices().filter { it.selected }.map { it.text }

    private fun matrix(): Map<String, List<Cell>> = groups.permissionRows().associate { it.name to it.cells }

    /** Kiểm đủ điều kiện ghi và tên công tắc camera trước khi mở trang. */
    private fun cameraEditor(step: Int): PermissionEditor = permissionEditor(groups, step).also { it.nameOf(Permission.CAMERAS_AND_AI) }

    /** Mở hộp của Pigpro và gạt công tắc camera, pipeline và vùng AI sang [on], chưa lưu. */
    private fun setCameras(editor: PermissionEditor, on: Boolean, step: Int) {
        editor.open(PIGPRO_INDEX, step)
        editor.set(Permission.CAMERAS_AND_AI, on, step)
    }

    private fun saveCameras(editor: PermissionEditor, on: Boolean, step: Int) {
        setCameras(editor, on, step)
        editor.save(step)
    }

    private fun returnCameras(editor: PermissionEditor, before: Map<String, List<Cell>>, step: Int) {
        saveCameras(editor, on = true, step = step)
        editor.assertShown(before, step)
        assertEquals(emptyList<String>(), editor.offBaseline(permissionMatrices(step)), "Bước $step: quyền 4 nhóm trong API về mặc định")
    }

    // ── Nút thêm camera của Pigpro ────────────────────────────────────────────

    private fun assertAddOpens(view: CameraManagementPage, step: Int) {
        val wizard = view.onSameTab(::CameraWizardPage)
        assertTrue(view.waitForTitle(CameraManagementPage.TITLE_EN, OPEN_LIMIT), "Bước $step: Pigpro mở Camera Management")
        wizard.open()
        assertTrue(wizard.waitUntil { wizard.isOpen() }, "Bước $step: hộp thêm camera mở")
        wizard.close()
        assertTrue(wizard.waitUntil { !wizard.isOpen() }, "Bước $step: hộp thêm camera đóng")
    }

    private fun assertAddLocked(view: CameraManagementPage, step: Int) {
        assertTrue(view.waitForTitle(CameraManagementPage.TITLE_EN, OPEN_LIMIT), "Bước $step: Camera Management tải lại")
        assertPageSettled(view, step)
        assertAddCameraLocked(view, step)
    }

    /** Quyền chưa tắt trên API thì request sẽ tạo camera thật và test không gỡ được, nên kiểm trước khi gửi. */
    private fun assertAddCameraRefused(editor: PermissionEditor, token: String) {
        val cameraId = "TCUSER-${System.currentTimeMillis()}"
        val call = confirmedCall(ADD_CAMERA_CALL, 4, mapOf("cameraId" to cameraId), "cameraId")
        editor.assertApplied(PIGPRO_INDEX, Permission.CAMERAS_AND_AI, "false", permissionMatrices(4), 4)
        val report = { askDev("camera-to-remove", "kiểm và gỡ camera test", listOf(cameraId)) }
        val status = sendRefused({ it == 403 }, report) { ConfiguredApiClient(token, qaOrigin()).use { it.send(call) }.status }
        assertEquals(403, status, "Bước 4: Pigpro thêm camera $cameraId qua API")
    }

    // ── Sửa quyền qua API ─────────────────────────────────────────────────────

    /** Request [key] sửa nhóm thứ [group], có chỗ điền `{value}`. API lỡ nhận thì gửi lại đúng request đó với giá trị ngược lại bằng token System Admin. */
    private fun assertEditRefused(key: String, group: Int, step: Int, token: String, allow: Boolean) {
        val editor = permissionEditor(groups, step)
        fun call(value: Boolean) = confirmedCall(key, step, mapOf("value" to value.toString()), "value")
        fun send(call: ApiCall, token: String) = ConfiguredApiClient(token, qaOrigin()).use { it.send(call) }.status
        val attempt = call(allow)
        val undo = call(!allow)
        val status = editor.sendRefusedEdit(group, undo = { send(undo, tokenOf()) }) { send(attempt, token) }
        assertEquals(403, status, "Bước $step: API phải từ chối sửa quyền nhóm")
    }

    private companion object {
        const val CHOICE_WINDOW = 1_000L
        const val ADMIN_GROUP_CALL = "SF_TCUSER_API_EDIT_ADMIN_GROUP"
        const val OPERATOR_GROUP_CALL = "SF_TCUSER_API_EDIT_OPERATOR_GROUP"
        const val ADD_CAMERA_CALL = "SF_TCUSER_API_ADD_CAMERA"
    }
}
