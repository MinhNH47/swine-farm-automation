package com.nextrobotics.swinefarm.tests.role

import com.nextrobotics.swinefarm.api.client.UserApiClient
import com.nextrobotics.swinefarm.api.spec.PermissionGroupSpec
import com.nextrobotics.swinefarm.api.spec.PermissionGroupSpec.Group
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.pages.common.LoginPage
import com.nextrobotics.swinefarm.pages.common.NavBarPage
import com.nextrobotics.swinefarm.pages.user.PermissionGroupsPage
import com.nextrobotics.swinefarm.pages.user.PermissionGroupsPage.Companion.GROUPS_EN
import com.nextrobotics.swinefarm.pages.user.UserManagementPage
import com.nextrobotics.swinefarm.pages.user.UserManagementPage.Tab
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.assertNotNull

/**
 * Đổi quyền của cả nhóm trên giao diện System Admin ở phiên chính rồi trả lại.
 * Mọi người đang dùng tài khoản nhóm đó trên QA đều bị ảnh hưởng nên các test này chạy riêng, tuần tự (PB-035).
 */
abstract class RolePermissionSupport : RoleTestSupport() {

    /** Công tắc quyền; [row] là vị trí ở bảng quyền, trùng thứ tự `PermissionGroupSpec.KEYS`. */
    protected enum class Permission(val row: Int) { EVENT(0), CAMERA(1), AI(3), REGISTRATION(4) }

    /** Lần lưu quyền: [savedAt] là lúc hộp đóng (System.nanoTime), [before] là bảng quyền trước khi lưu. */
    protected class Change(val savedAt: Long, val before: List<List<String>>, val role: Role, val permission: Permission, val on: Boolean)

    private val groups = PermissionGroupsPage()
    private var baseline = emptyList<Group>()

    /** Giá trị mà lần bấm lưu gần nhất đang ghi: nhóm, vị trí quyền, giá trị. */
    private var lastSave: Triple<String, Int, String>? = null

    /** Kiểm đúng máy chủ QA và quyền mặc định, đăng nhập System Admin và mở tab nhóm quyền ở phiên chính. */
    protected fun openPermissionGroups() {
        qaOrigin()
        baseline = requireDefaultPermissions()
        loginAs()
        loginPage.setViewport(1440, 900)
        openGroups(loginPage, groups, 1)
    }

    /**
     * Mở hộp sửa quyền ở bước [openStep], gạt đúng một công tắc rồi lưu ở bước [step].
     * Việc trả quyền được đăng ký trước lần lưu đầu tiên.
     */
    protected fun changePermission(role: Role, permission: Permission, on: Boolean, step: Int, openStep: Int = step): Change {
        val before = matrix(groups)
        val name = groups.permissionRows()[permission.row].name
        openEditor(groups, role, openStep)
        assertEquals(!on, switchOn(groups, name), "Bước $openStep: trạng thái ban đầu của công tắc $name")
        groups.toggle(name)
        assertTrue(groups.waitUntil { switchOn(groups, name) == on }, "Bước $step: công tắc $name đổi sang ${if (on) "bật" else "tắt"}")
        if (lastSave == null) {
            log.info("Bắt đầu đổi quyền nhóm {}", GROUPS_EN[role.ordinal])
            onTeardown("quyền 4 nhóm về mặc định", ::restorePermissions)
        }
        lastSave = Triple(GROUPS_EN[role.ordinal], permission.row, on.toString())
        groups.save()
        assertTrue(groups.waitUntil(OPEN_LIMIT) { !groups.dialogOpen() }, "Bước $step: hộp quyền đóng sau khi lưu")
        return Change(System.nanoTime(), before, role, permission, on)
    }

    /** Bảng quyền đổi đúng một ô của [change], các ô khác giữ nguyên. */
    protected fun assertOnlyChanged(change: Change, step: Int) {
        val expected = change.before.mapIndexed { row, cells ->
            cells.mapIndexed { column, cell -> if (row == change.permission.row && column == change.role.ordinal) change.on.toString() else cell }
        }
        groups.waitUntil { matrix(groups) == expected }
        assertEquals(expected, matrix(groups), "Bước $step: bảng quyền chỉ đổi ô ${change.permission} của ${GROUPS_EN[change.role.ordinal]}")
    }

    /** `GET /api/permission-groups` trả đủ 6 quyền của 4 nhóm như trước khi test đổi. */
    protected fun assertPermissionsRestored(step: Int) =
        assertEquals(emptyList<String>(), differences(permissionGroups(step)), "Bước $step: quyền các nhóm về mặc định")

    private fun openGroups(window: LoginPage, view: PermissionGroupsPage, step: Int) {
        val users = window.onSameTab(::UserManagementPage)
        window.onSameTab(::NavBarPage).clickMenu(NavBarPage.USER_MANAGEMENT_EN)
        assertTrue(users.waitForTitle(UserManagementPage.TITLE_EN, OPEN_LIMIT), "Bước $step: mở User Management")
        users.openTab(Tab.GROUPS)
        assertTrue(view.waitForGroups(OPEN_LIMIT), "Bước $step: tab Permission Groups hiện các thẻ nhóm")
        assertEquals(GROUPS_EN, view.cards().map { it.name }, "Bước $step: thứ tự 4 thẻ nhóm")
    }

    private fun openEditor(view: PermissionGroupsPage, role: Role, step: Int) {
        view.clickCardAction(role.ordinal)
        assertTrue(view.waitUntil(OPEN_LIMIT) { view.dialogOpen() }, "Bước $step: hộp chỉnh sửa quyền mở")
        assertTrue(view.dialogTitle().endsWith(GROUPS_EN[role.ordinal]), "Bước $step: hộp quyền của ${GROUPS_EN[role.ordinal]}")
    }

    private fun switchOn(view: PermissionGroupsPage, name: String): Boolean? = view.switches().singleOrNull { it.name == name }?.on

    private fun matrix(view: PermissionGroupsPage): List<List<String>> =
        view.permissionRows().map { row -> row.cells.map { it.allowed?.toString() ?: it.text } }

    // ── Hoàn nguyên ───────────────────────────────────────────────────────────

    /** Quyền đang khác mốc ban đầu, dạng "nhóm / quyền: đang … cần …". */
    private fun differences(groups: List<Group>): List<String> {
        val current = groups.associateBy { it.name }
        return baseline.flatMap { group ->
            val now = current[group.name]?.permissions
            PermissionGroupSpec.KEYS.indices.filter { now?.get(it) != group.permissions[it] }
                .map { "${group.name} / ${PermissionGroupSpec.KEYS[it]}: đang ${now?.get(it)}, cần ${group.permissions[it]}" }
        }
    }

    /** Quyền hiện tại; null khi API chưa trả được, để phần trả quyền còn thử tiếp. */
    private fun readGroups(): List<Group>? =
        UserApiClient(tokenOf()).use { it.permissionGroups() }.takeIf { it.status == 200 }?.let(PermissionGroupSpec::groups)

    /**
     * Trả từng công tắc bằng phiên System Admin riêng rồi đọc lại API. Không sửa quyền nào ngoài các ô đang lệch.
     * Chỉ dùng [restoreWindow]: trang của test có thể đã hỏng. Phần nào lỗi thì các phần sau vẫn chạy.
     */
    private fun restorePermissions() {
        // Chỉ bỏ qua phần sửa khi đã đọc được là đúng; đọc lỗi thì coi như còn lệch.
        var clean = false
        assertAll(
            {
                // Lần lưu cuối có thể còn đang chạy khi test dừng giữa chừng: chờ nó ghi xong rồi mới đọc.
                lastSave?.let { (group, key, value) ->
                    restoreWindow.waitUntil { readGroups()?.singleOrNull { it.name == group }?.permissions?.get(key) == value }
                }
                clean = readGroups()?.let(::differences)?.isEmpty() == true
            },
            { if (!clean) resetOnScreen() },
            {
                restoreWindow.waitUntil { readGroups()?.let(::differences)?.isEmpty() == true }
                val groups = readGroups()
                assertNotNull(groups, "Trả lại: không đọc lại được quyền nhóm, cần kiểm và trả bằng tay về: $baseline")
                assertEquals(emptyList<String>(), differences(groups), "Trả lại: quyền nhóm còn lệch, cần sửa bằng tay")
            },
        )
        log.info("Đã trả quyền 4 nhóm về mốc ban đầu")
    }

    private fun resetOnScreen() {
        val view = restoreWindow.onSameTab(::PermissionGroupsPage)
        openGroups(restoreWindow, view, 0)
        val names = view.permissionRows().map { it.name }
        val shown = matrix(view)
        Role.entries.forEach { role ->
            val wanted = baseline.single { it.name == GROUPS_EN[role.ordinal] }.permissions
            val wrong = Permission.entries.filter { shown[it.row][role.ordinal] != wanted[it.row] }
            if (wrong.isEmpty()) return@forEach
            openEditor(view, role, 0)
            wrong.forEach { if (switchOn(view, names[it.row]) != wanted[it.row].toBoolean()) view.toggle(names[it.row]) }
            view.save()
            assertTrue(view.waitUntil(OPEN_LIMIT) { !view.dialogOpen() }, "Trả lại: hộp quyền của ${GROUPS_EN[role.ordinal]} đóng sau khi lưu")
        }
    }

    protected companion object {
        /** Quyền mới phải áp cho phiên đang mở trong 5 giây kể từ lúc hộp quyền lưu xong. */
        const val APPLY_LIMIT = 5_000L
    }
}
