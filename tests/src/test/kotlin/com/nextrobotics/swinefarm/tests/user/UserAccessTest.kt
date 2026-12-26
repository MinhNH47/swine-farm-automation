package com.nextrobotics.swinefarm.tests.user

import com.nextrobotics.swinefarm.api.client.ConfiguredApiClient
import com.nextrobotics.swinefarm.api.client.UserApiClient
import com.nextrobotics.swinefarm.api.spec.UserListSpec
import com.nextrobotics.swinefarm.core.config.Credentials
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.pages.common.NavBarPage
import com.nextrobotics.swinefarm.pages.user.UserFormPage
import com.nextrobotics.swinefarm.pages.user.UserFormPage.Field
import com.nextrobotics.swinefarm.pages.user.UserManagementPage
import com.nextrobotics.swinefarm.pages.user.UserManagementPage.Action
import com.nextrobotics.swinefarm.tests.support.DeleteRequest
import com.nextrobotics.swinefarm.tests.support.DeleteTarget
import com.nextrobotics.swinefarm.tests.support.RefusedDeletes
import com.nextrobotics.swinefarm.tests.support.temporaryPassword
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

/**
 * Quyền quản lý tài khoản của từng nhóm và các lệnh API phải bị từ chối. Lệnh xóa, khóa chỉ gửi vào tài khoản Operator
 * dành riêng cho việc này: web lỗi thì tài khoản có thể mất thật, nên không dùng tài khoản đăng nhập của automation.
 */
@Tag("TCUSER")
class UserAccessTest : AccountTestSupport() {

    /** Tài khoản thử cho lệnh xóa, khóa. */
    private class Target(val credentials: Credentials, val id: String, val record: DeleteTarget)

    @Test
    @Tag("TCUSER_008") @Tag("SecurityPermissionCase")
    @DisplayName("TCUSER_008 Pigpro chỉ thêm, sửa được tài khoản Operator và không xóa được; Operator không vào được quản lý tài khoản; API trả 403")
    fun TCUSER_008() {
        openUsers(Role.PIGPRO)
        val operator = accountOf(Role.OPERATOR)
        val operatorEmail = emailOf(Role.OPERATOR)
        val refused = "tcop$caseId@cpf.co.th"
        val before = users.rows()
        independently(
            {
                val edit = users.action(operatorEmail, Action.EDIT)
                assertAll(
                    { assertTrue(users.addEnabled(), "Bước 2: nút Add User bấm được") },
                    { assertEquals(true, edit?.enabled, "Bước 2: icon Sửa ở dòng Operator bấm được") },
                    { assertColor(GRAY, edit?.color, "Bước 2: icon Sửa ở dòng Operator") },
                    { assertNoRemovalControls(2, PIGPRO) },
                )
            },
            {
                openAddDialog(3)
                val offered = offeredGroups()
                cancelDialog(4)
                assertEquals(listOf(OPERATOR), offered, "Bước 3: nhóm chọn được ở hộp thêm")
            },
            {
                openAction(operatorEmail, Action.EDIT, 4)
                val shown = listOf(Field.NAME, Field.EMAIL, Field.GROUP).map(form::value)
                val offered = offeredGroups()
                cancelDialog(5)
                assertAll(
                    { assertTrue(listOf(operator.fullName, operator.email, operator.role) == shown, "Bước 4: hộp sửa có đúng họ tên, email, nhóm của Operator") },
                    { assertEquals(listOf(OPERATOR), offered, "Bước 4: nhóm chọn được ở hộp sửa") },
                    { assertEquals(before, users.rows(), "Bước 5: bảng không đổi") },
                )
            },
            {
                val target = target(5)
                RefusedDeletes.prepare(5, qaOrigin(), DISPOSABLE, tokenOf(), listOf(DeleteRequest(PIGPRO, tokenOf(Role.PIGPRO), target.record)), listOf(403)).sendAll()
                assertEquals(1, allAccounts().count { it.id == target.id }, "Bước 9: tài khoản Operator dùng để thử vẫn còn")
            },
            ::assertOperatorClosed,
            { assertEquals(403, createByApi(refused, temporaryPassword(), tokenOf(Role.OPERATOR), 8).status, "Bước 8: Operator thêm tài khoản qua API") },
            {
                val admin = usersOf(Role.SYSTEM_ADMIN, 9)
                admin.search(refused)
                admin.waitUntil { admin.rows().isEmpty() }
                val accounts = allAccounts()
                assertAll(
                    { assertTrue(admin.rows().isEmpty(), "Bước 9: bảng không có $refused") },
                    { assertEquals(0, accounts.count { it.matches(refused) }, "Bước 9: API không có $refused") },
                    { assertEquals(1, accounts.count { it.matches(operatorEmail) }, "Bước 9: tài khoản Operator vẫn còn") },
                )
            },
            ::finishWithBlockers,
        )
    }

    private fun assertOperatorClosed() {
        val tab = newSecondSession(Role.OPERATOR)
        val sidebar = NavBarPage(tab)
        assertTrue(sidebar.waitForSidebar(OPEN_LIMIT), "Bước 6: Operator vào được web")
        val view = UserManagementPage(tab)
        independently(
            { assertFalse(NavBarPage.USER_MANAGEMENT_EN in sidebar.menuNames(), "Bước 6: sidebar của Operator không có mục User Management") },
            {
                view.navigate(UserManagementPage.PATH)
                assertUsersClosed(view, EN_NO_ACCESS, 7)
            },
        )
    }

    @Test
    @Tag("TCUSER_019") @Tag("SecurityPermissionCase")
    @DisplayName("TCUSER_019 Không nhóm quyền nào có nút khóa, xóa tài khoản và API từ chối cả hai lệnh")
    fun TCUSER_019() {
        val operatorEmail = emailOf(Role.OPERATOR)
        val screens = MANAGERS.map { (role, name) ->
            {
                val view = usersOf(role, 1)
                assertAll(
                    { assertEquals(emptyList<String>(), view.removalControls(), "Bước 1: điều khiển xóa, khóa tài khoản trong bảng của $name") },
                    { if (role == Role.SYSTEM_ADMIN) assertEditHasNoRemoval(view, operatorEmail) },
                )
            }
        }
        independently(*screens.toTypedArray(), ::assertRemovalRefused)
    }

    private fun assertEditHasNoRemoval(view: UserManagementPage, email: String) {
        val edit = view.onSameTab(::UserFormPage)
        view.clickAction(email, Action.EDIT)
        assertTrue(edit.waitUntil { edit.isOpen() }, "Bước 2: hộp sửa của tài khoản Operator mở")
        assertEquals(emptyList<String>(), edit.removalControls(), "Bước 2: nút xóa, công tắc khóa tài khoản trong hộp sửa")
    }

    /** Lệnh xóa được nhận thì dừng ngay: tài khoản không còn nên lệnh khóa và bước 5 không còn ý nghĩa. */
    private fun assertRemovalRefused() {
        val target = target(3)
        val requests = MANAGERS.map { (role, name) -> DeleteRequest(name, tokenOf(role), target.record) }
        RefusedDeletes.prepare(3, qaOrigin(), DISPOSABLE, tokenOf(), requests, RefusedDeletes.expectedCodes(3, DELETE_STATUS, MANAGERS.size)).sendAll()
        independently(
            { assertLockRefused(target) },
            {
                assertAll(
                    { assertEquals(1, allAccounts().count { it.id == target.id }, "Bước 5: API vẫn có tài khoản thử") },
                    { assertTrue(firstLogin(target.credentials, 5).entered, "Bước 5: tài khoản thử đăng nhập vào được web") },
                )
            },
        )
    }

    /** Đường dẫn khóa phải là đường dẫn tài khoản đã kiểm ở bước 3 hoặc nằm dưới nó, vì 404 do gõ sai đường dẫn cũng là mã từ chối. */
    private fun assertLockRefused(target: Target) {
        val expected = RefusedDeletes.expectedCodes(4, LOCK_STATUS, MANAGERS.size)
        val call = confirmedCall(LOCK_CALL, 4, mapOf("userId" to target.id), "userId")
        val record = requireConfig(DELETE_PATH).replace("{id}", target.id)
        if (call.method == "GET" || (call.path != record && !call.path.startsWith("$record/"))) {
            blocked(4, "$LOCK_CALL phải là lệnh ghi vào tài khoản ở $DELETE_PATH hoặc đường dẫn con của nó")
        }
        val answers = MANAGERS.map { (role, name) ->
            val status = ConfiguredApiClient(tokenOf(role), qaOrigin()).use { it.send(call) }.status
            assertTrue(status in 400..499, "Bước 4: API phải từ chối lệnh khóa của $name, đang trả $status")
            status
        }
        assertEquals(expected, answers, "Bước 4: mã từ chối lệnh khóa của ${MANAGERS.joinToString { it.second }}")
    }

    private fun target(step: Int): Target {
        val credentials = Credentials(requireConfig(TARGET_USER), requireConfig(TARGET_PASS))
        val response = UserApiClient(tokenOf(), qaOrigin()).use { it.list() }
        val account = UserListSpec.directory(response)?.find(credentials.username) ?: blocked(step, "API không có đúng một tài khoản $TARGET_USER")
        val inUse = Role.entries.filter(EnvConfig::hasCredentials).any { account.matches(EnvConfig.credentials(it).username) }
        if (inUse) blocked(step, "$TARGET_USER phải là tài khoản dùng riêng, khác 4 tài khoản đăng nhập của automation")
        if (account.role != OPERATOR) blocked(step, "$TARGET_USER phải thuộc nhóm Operator")
        val id = account.id ?: blocked(step, "API không trả mã của $TARGET_USER")
        val email = account.email ?: blocked(step, "API không trả email của $TARGET_USER")
        return Target(credentials, id, DeleteTarget(DELETE_PATH, id, response, listOf(email)))
    }

    /** Trang quản lý tài khoản của [role] ở cửa sổ riêng, web ở chế độ EN. */
    private fun usersOf(role: Role, step: Int): UserManagementPage {
        val view = UserManagementPage(newSecondSession(role))
        view.setViewport(1440, 900)
        view.navigate(UserManagementPage.PATH)
        assertTrue(view.waitForTitle(UserManagementPage.TITLE_EN, OPEN_LIMIT) && view.waitForRows(OPEN_LIMIT), "Bước $step: ${role.name} mở trang User Management")
        return view
    }

    private fun offeredGroups(): List<String?> {
        val options = form.openGroups().map { it.text }
        form.closeGroups()
        return options.map { text -> GROUPS_EN.firstOrNull { it in text } }
    }

    private companion object {
        val MANAGERS = listOf(Role.SYSTEM_ADMIN to SYSTEM_ADMIN, Role.FARM_MANAGER to FARM_MANAGER, Role.PIGPRO to PIGPRO)
        const val TARGET_USER = "SF_TCUSER_TARGET_USER"
        const val TARGET_PASS = "SF_TCUSER_TARGET_PASS"
        const val DISPOSABLE = "SF_TCUSER_DELETE_DISPOSABLE"
        const val DELETE_PATH = "SF_TCUSER_API_DELETE_USER"
        const val DELETE_STATUS = "SF_TCUSER_DELETE_STATUS"
        const val LOCK_CALL = "SF_TCUSER_API_LOCK_USER"
        const val LOCK_STATUS = "SF_TCUSER_LOCK_STATUS"
    }
}
