package com.nextrobotics.swinefarm.tests.user

import com.nextrobotics.swinefarm.api.client.ConfiguredApiClient
import com.nextrobotics.swinefarm.api.client.UserApiClient
import com.nextrobotics.swinefarm.api.spec.PermissionGroupSpec
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.pages.camera.CameraManagementPage
import com.nextrobotics.swinefarm.pages.camera.CameraWizardPage
import com.nextrobotics.swinefarm.pages.common.LoginPage
import com.nextrobotics.swinefarm.pages.common.NavBarPage
import com.nextrobotics.swinefarm.pages.user.PermissionGroupsPage
import com.nextrobotics.swinefarm.pages.user.PermissionGroupsPage.Cell
import com.nextrobotics.swinefarm.pages.user.PermissionGroupsPage.Icon
import com.nextrobotics.swinefarm.pages.user.UserManagementPage
import com.nextrobotics.swinefarm.pages.user.UserManagementPage.Tab
import com.nextrobotics.swinefarm.tests.support.assertAddCameraLocked
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

/**
 * Sửa quyền nhóm và các lần sửa phải bị từ chối. Quyền áp cho mọi tài khoản của nhóm nên phần có ghi chỉ chạy khi bật cờ,
 * khi 4 nhóm đang ở mặc định, và việc trả quyền được đăng ký trước lần ghi đầu tiên.
 */
@Tag("TCUSER")
class PermissionChangeTest : UserTestSupport() {

    /** Quyền 4 nhóm theo API ngay trước khi test ghi, là mốc phải trả về. */
    private var baseline = emptyMap<String, Map<String, String>>()

    /** Công tắc của Pigpro trước khi test gạt. */
    private var initialSwitches = emptyMap<String, Boolean>()

    /** Giá trị mà lần lưu gần nhất đang ghi cho quyền camera, pipeline và vùng AI của Pigpro. */
    private var lastSaved: Boolean? = null

    /** Phiên System Admin riêng để trả quyền: trang của test có thể đang dừng giữa hộp. */
    private val restoreWindow: LoginPage by lazy { LoginPage(newSecondSession(Role.SYSTEM_ADMIN)) }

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
            { assertEditRefused(ADMIN_GROUP_CALL, 4, tokenOf(), allow = false) },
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
        requirePermissionRun(1)
        val cameras = cameraSwitch(1)
        openUsers()
        openGroupsTab(1)
        val before = matrix(groups)
        val document = users.documentIdentity()
        setSwitch(cameras, on = false, step = 2)
        groups.closeDialog()
        assertDialogClosed(2)
        waitForQuietNetwork(users)
        assertEquals(before, matrix(groups), "Bước 2: bảng quyền không đổi khi đóng bằng X")
        saveSwitch(cameras, on = false, step = 3)
        independently(
            {
                assertOnlyCamerasChanged(before, cameras, 4)
                assertEquals(document, users.documentIdentity(), "Bước 4: trang không tải lại")
            },
            {
                val keys = cameraKeys(5)
                val expected = baseline + (PIGPRO to baseline.getValue(PIGPRO).mapValues { (key, value) -> if (key in keys) "false" else value })
                assertEquals(emptyList<String>(), PermissionMatrix.differences(expected, permissionMatrices(5)), "Bước 5: chỉ quyền camera, pipeline và vùng AI của Pigpro bị tắt")
            },
            { returnCameras(before, cameras, 6) },
        )
    }

    @Test
    @Tag("TCUSER_028") @Tag("E2ECase")
    @DisplayName("TCUSER_028 Tắt quyền camera của Pigpro thì API trả 403 tức thì, nút thêm camera khóa sau F5 mà không cần đăng nhập lại; trả quyền về mặc định")
    fun TCUSER_028() {
        requirePermissionRun(1)
        val cameras = cameraSwitch(2)
        val pigpro = LoginPage(newSecondSession(Role.PIGPRO))
        pigpro.setViewport(1440, 900)
        val token = browserToken(pigpro)
        val view = pigpro.onSameTab(::CameraManagementPage)
        view.navigate(CameraManagementPage.PATH)
        assertAddOpens(view, 1)
        openUsers(step = 2)
        openGroupsTab(2)
        val before = matrix(groups)
        saveSwitch(cameras, on = false, step = 2)
        independently(
            { assertOnlyCamerasChanged(before, cameras, 2) },
            {
                view.reload()
                assertAddLocked(view, 3)
                assertEquals(token, browserToken(pigpro), "Bước 3: phiên cũ còn dùng được, không phải đăng nhập lại")
            },
            { assertAddCameraRefused(token) },
            {
                returnCameras(before, cameras, 5)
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
        val before = matrix(groups)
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
            { assertEditRefused(OPERATOR_GROUP_CALL, 4, token, allow = true) },
            {
                users.reload()
                openGroupsTab(5)
                assertEquals(before, matrix(groups), "Bước 5: bảng quyền không đổi")
                val events = permissionList(PermissionMatrix.EN_NAMES, 5).getValue(Permission.HANDLE_EVENTS)
                assertEquals(false, before[events]?.get(OPERATOR_INDEX)?.allowed, "Bước 5: Operator vẫn ⊗ ở dòng $events")
            },
        )
    }

    // ── Hộp quyền trên giao diện ──────────────────────────────────────────────

    private fun selectedChoices(): List<String> = groups.userChoices().filter { it.selected }.map { it.text }

    private fun matrix(view: PermissionGroupsPage): Map<String, List<Cell>> = view.permissionRows().associate { it.name to it.cells }

    private fun switchOn(view: PermissionGroupsPage, name: String): Boolean? = view.switches().singleOrNull { it.name == name }?.on

    private fun cameraSwitch(step: Int): String = permissionList(PermissionMatrix.EN_NAMES, step).getValue(Permission.CAMERAS_AND_AI)

    private fun cameraKeys(step: Int): List<String> =
        permissionList(PermissionMatrix.API_KEYS, step).getValue(Permission.CAMERAS_AND_AI).split('+').map(String::trim)

    /** Mở hộp của Pigpro và gạt công tắc [name] sang [on], chưa lưu. Lần đầu thì ghi trạng thái cũ và đăng ký trả quyền trước. */
    private fun setSwitch(name: String, on: Boolean, step: Int) {
        openPigproEditor(groups, step)
        if (initialSwitches.isEmpty()) {
            initialSwitches = groups.switches().associate { it.name to it.on }
            onTeardown("quyền 4 nhóm về mốc ban đầu", ::restoreOnScreen)
        }
        assertEquals(!on, switchOn(groups, name), "Bước $step: trạng thái công tắc $name khi mở hộp")
        groups.toggle(name)
        assertTrue(groups.waitUntil { switchOn(groups, name) == on }, "Bước $step: công tắc $name đổi sang ${if (on) "bật" else "tắt"}")
    }

    private fun saveSwitch(name: String, on: Boolean, step: Int) {
        // Mở sẵn phiên trả quyền: không đăng nhập được thì dừng ở đây, trước khi quyền bị đổi.
        restoreWindow.setViewport(1440, 900)
        setSwitch(name, on, step)
        lastSaved = on
        groups.save()
        assertDialogClosed(step)
    }

    private fun assertOnlyCamerasChanged(before: Map<String, List<Cell>>, cameras: String, step: Int) {
        val expected = before.mapValues { (name, cells) ->
            if (name == cameras) cells.mapIndexed { group, cell -> if (group == PIGPRO_INDEX) cell.copy(allowed = false) else cell } else cells
        }
        groups.waitUntil { matrix(groups) == expected }
        assertEquals(expected, matrix(groups), "Bước $step: bảng quyền chỉ đổi ô $cameras của Pigpro sang ⊗")
    }

    private fun returnCameras(before: Map<String, List<Cell>>, cameras: String, step: Int) {
        saveSwitch(cameras, on = true, step = step)
        groups.waitUntil { matrix(groups) == before }
        assertEquals(before, matrix(groups), "Bước $step: bảng quyền về như trước TC")
        assertEquals(emptyList<String>(), PermissionMatrix.differences(baseline, permissionMatrices(step)), "Bước $step: quyền 4 nhóm trong API về mặc định")
    }

    private fun openPigproEditor(view: PermissionGroupsPage, step: Int) {
        view.clickCardAction(PIGPRO_INDEX)
        assertTrue(view.waitUntil(OPEN_LIMIT) { view.dialogOpen() }, "Bước $step: hộp chỉnh sửa quyền mở")
        assertTrue(PIGPRO in view.dialogTitle(), "Bước $step: hộp là của Pigpro")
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
        waitForQuietNetwork(view)
        assertTrue(view.waitUntil(OPEN_LIMIT) { allAnswered("/api/") }, "Bước $step: request tải trang có phản hồi")
        assertAddCameraLocked(view, step)
    }

    /** Quyền chưa tắt trên API thì request sẽ tạo camera thật và test không gỡ được, nên kiểm trước khi gửi. */
    private fun assertAddCameraRefused(token: String) {
        val cameraId = "TCUSER-${System.currentTimeMillis()}"
        val call = confirmedCall(ADD_CAMERA_CALL, 4, mapOf("cameraId" to cameraId), "cameraId")
        val pigpro = permissionMatrices(4).getValue(PIGPRO)
        assertTrue(cameraKeys(4).all { pigpro[it] == "false" }, "Bước 4: quyền camera của Pigpro phải tắt trong API trước khi gửi request")
        val report = { askDev("camera-to-remove", "kiểm và gỡ camera test", listOf(cameraId)) }
        val status = sendRefused({ it == 403 }, report) { ConfiguredApiClient(token, qaOrigin()).use { it.send(call) }.status }
        assertEquals(403, status, "Bước 4: Pigpro thêm camera $cameraId qua API")
    }

    // ── Sửa quyền qua API ─────────────────────────────────────────────────────

    /** Request [key] có chỗ điền `{value}`. API lỡ nhận thì gửi lại đúng request đó với giá trị ngược lại bằng token System Admin. */
    private fun assertEditRefused(key: String, step: Int, token: String, allow: Boolean) {
        requirePermissionRun(step)
        fun call(value: Boolean) = confirmedCall(key, step, mapOf("value" to value.toString()), "value")
        val attempt = call(allow)
        val undo = call(!allow)
        onTeardown("quyền 4 nhóm về mốc ban đầu") {
            if (offBaseline()?.isEmpty() != true) ConfiguredApiClient(tokenOf(), qaOrigin()).use { it.send(undo) }
            assertBackToBaseline()
        }
        assertEquals(403, ConfiguredApiClient(token, qaOrigin()).use { it.send(attempt) }.status, "Bước $step: API phải từ chối sửa quyền nhóm")
    }

    // ── Điều kiện chạy và trả quyền ───────────────────────────────────────────

    /** Chỉ ghi quyền trên đúng web QA, khi đã bật cờ và 4 nhóm đang ở mặc định. */
    private fun requirePermissionRun(step: Int) {
        qaOrigin()
        if (!EnvConfig.boolean(PERMISSION_CHANGE, false)) blocked(step, "cần $PERMISSION_CHANGE=true: đổi quyền ảnh hưởng mọi tài khoản của nhóm")
        val keys = permissionList(PermissionMatrix.API_KEYS, step)
        val levels = devList(PermissionMatrix.API_LEVELS, step, GROUPS_EN.size)
        baseline = permissionMatrices(step)
        val wrong = PermissionMatrix.differences(PermissionMatrix.defaults(keys, levels), baseline)
        if (wrong.isNotEmpty()) blocked(step, "quyền nhóm khác mặc định: ${wrong.joinToString()}")
    }

    /** Ô đang lệch mốc ban đầu; null khi chưa đọc được API. */
    private fun offBaseline(): List<String>? = readMatrices()?.let { PermissionMatrix.differences(baseline, it) }

    private fun readMatrices(): Map<String, Map<String, String>>? =
        readForRestore { UserApiClient(tokenOf(), qaOrigin()).use { it.permissionGroups() } }?.let(PermissionGroupSpec::matrices)

    private fun assertBackToBaseline() {
        if (offBaseline()?.isEmpty() == true) return
        restoreWindow.waitUntil { offBaseline()?.isEmpty() == true }
        assertEquals(emptyList<String>(), offBaseline() ?: listOf("không đọc được API"), "Trả lại: quyền nhóm còn lệch, cần sửa bằng tay")
    }

    /** Lần lưu cuối có thể còn đang chạy khi test dừng giữa chừng nên chờ nó ghi xong rồi mới đọc. Phần nào lỗi thì phần sau vẫn chạy. */
    private fun restoreOnScreen() = assertAll(
        {
            lastSaved?.let { on ->
                val keys = cameraKeys(0)
                restoreWindow.waitUntil { readMatrices()?.get(PIGPRO)?.let { cells -> keys.all { cells[it] == on.toString() } } == true }
            }
        },
        { if (offBaseline()?.isEmpty() != true) resetSwitches() },
        { assertBackToBaseline() },
    )

    private fun resetSwitches() {
        val page = restoreWindow.onSameTab(::UserManagementPage)
        val view = restoreWindow.onSameTab(::PermissionGroupsPage)
        restoreWindow.onSameTab(::NavBarPage).clickMenu(NavBarPage.USER_MANAGEMENT_EN)
        assertTrue(page.waitForTitle(UserManagementPage.TITLE_EN, OPEN_LIMIT), "Trả lại: mở User Management")
        page.openTab(Tab.GROUPS)
        assertTrue(view.waitForGroups(OPEN_LIMIT), "Trả lại: tab nhóm quyền hiện các thẻ nhóm")
        openPigproEditor(view, 0)
        initialSwitches.forEach { (name, on) -> if (switchOn(view, name) != on) view.toggle(name) }
        view.save()
        assertTrue(view.waitUntil(OPEN_LIMIT) { !view.dialogOpen() }, "Trả lại: hộp quyền của Pigpro đóng sau khi lưu")
    }

    private companion object {
        const val CHOICE_WINDOW = 1_000L
        const val PERMISSION_CHANGE = "SF_TCUSER_PERMISSION_CHANGE"
        const val ADMIN_GROUP_CALL = "SF_TCUSER_API_EDIT_ADMIN_GROUP"
        const val OPERATOR_GROUP_CALL = "SF_TCUSER_API_EDIT_OPERATOR_GROUP"
        const val ADD_CAMERA_CALL = "SF_TCUSER_API_ADD_CAMERA"
    }
}
