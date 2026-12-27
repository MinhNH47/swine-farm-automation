package com.nextrobotics.swinefarm.tests.role

import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.pages.user.PermissionGroupsPage
import com.nextrobotics.swinefarm.pages.user.PermissionGroupsPage.Cell
import com.nextrobotics.swinefarm.pages.user.PermissionGroupsPage.Companion.GROUPS_EN
import com.nextrobotics.swinefarm.tests.support.Permission
import com.nextrobotics.swinefarm.tests.support.PermissionEditor
import com.nextrobotics.swinefarm.tests.support.openPermissionGroups
import org.junit.jupiter.api.Assertions.assertEquals

/**
 * Đổi quyền của cả nhóm trên giao diện System Admin ở phiên chính rồi trả lại ([PermissionEditor]).
 * Mọi người đang dùng tài khoản nhóm đó trên QA đều bị ảnh hưởng nên các test này chạy riêng, tuần tự (PB-035).
 */
abstract class RolePermissionSupport : RoleTestSupport() {

    /** Lần lưu quyền; [before] là bảng quyền trên trang trước khi lưu. */
    internal class Change(val role: Role, val permission: Permission, val on: Boolean, val before: Map<String, List<Cell>>)

    private val groups = PermissionGroupsPage()

    /** Có sau [openGroups], tức là sau khi mọi điều kiện ghi quyền đã đủ. */
    internal lateinit var permissions: PermissionEditor
        private set

    /** Kiểm đủ điều kiện đổi [permission], đăng nhập System Admin và mở tab nhóm quyền ở phiên chính. */
    internal fun openGroups(permission: Permission, step: Int) {
        permissions = permissionEditor(groups, step).also { it.nameOf(permission) }
        loginAs()
        loginPage.setViewport(1440, 900)
        openPermissionGroups(loginPage, "Bước $step")
        assertEquals(GROUPS_EN, groups.cards().map { it.name }, "Bước $step: thứ tự 4 thẻ nhóm")
    }

    /** Mở hộp sửa quyền ở bước [openStep], gạt công tắc của [permission] rồi lưu ở bước [step]. [opened] kiểm hộp trước khi gạt. */
    internal fun changePermission(role: Role, permission: Permission, on: Boolean, step: Int, openStep: Int = step, opened: () -> Unit = {}): Change {
        val before = permissions.matrix()
        permissions.open(role.ordinal, openStep)
        permissions.assertSwitch(permission, !on, openStep)
        opened()
        permissions.set(permission, on, step)
        permissions.save(step)
        return Change(role, permission, on, before)
    }

    /** Bảng quyền đổi đúng một ô của [change], các ô khác giữ nguyên. */
    internal fun assertOnlyChanged(change: Change, step: Int) =
        permissions.assertOnlyChanged(change.before, change.role.ordinal, change.permission, change.on, step)

    /** API đã tắt quyền của [change]. Gọi trước request phải bị cấm: quyền chưa tắt thì request được nhận và ghi dữ liệu thật. */
    internal fun assertRevoked(change: Change, step: Int) =
        permissions.assertApplied(change.role.ordinal, change.permission, "false", permissionMatrices(step), step)

    /** `GET /api/permission-groups` trả đủ quyền của 4 nhóm như trước khi test đổi. */
    protected fun assertPermissionsRestored(step: Int) =
        assertEquals(emptyList<String>(), permissions.offBaseline(permissionMatrices(step)), "Bước $step: quyền 4 nhóm về mặc định")

    /** Tên các công tắc trong hộp đang mở. */
    protected fun switchNames(): List<String> = groups.switches().map { it.name }
}

/**
 * Công tắc riêng cho camera, pipeline hoặc vùng AI trong [shown], ngoài các công tắc đã biết của 11 chức năng ([known]).
 * Công tắc đã biết có thể nhắc tới AI mà không phải quyền camera, ví dụ xử lý sự kiện AI.
 */
internal fun separateCameraSwitches(shown: List<String>, known: Collection<String>): List<String> =
    shown.filter { it !in known && CAMERA_OR_AI.containsMatchIn(it) }

private val CAMERA_OR_AI = Regex("""(?iu)camera|pipeline|algorithm|roi|zone|(?<!\p{L})AI(?!\p{L})""")
