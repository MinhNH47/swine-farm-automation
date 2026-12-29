package com.nextrobotics.swinefarm.tests.role

import com.nextrobotics.swinefarm.api.client.ApiCall
import com.nextrobotics.swinefarm.api.client.RecordDeleteClient
import com.nextrobotics.swinefarm.api.spec.UserListSpec
import com.nextrobotics.swinefarm.tests.support.blockedAt
import com.nextrobotics.swinefarm.api.client.ConfiguredApiClient
import com.nextrobotics.swinefarm.api.client.UserApiClient
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.pages.common.LoginPage
import com.nextrobotics.swinefarm.pages.user.PermissionGroupsPage.Cell
import com.nextrobotics.swinefarm.pages.user.UserManagementPage
import com.nextrobotics.swinefarm.pages.user.UserManagementPage.Action
import com.nextrobotics.swinefarm.pages.user.UserManagementPage.Tab
import com.nextrobotics.swinefarm.tests.support.DeleteRequest
import com.nextrobotics.swinefarm.tests.support.DeleteTarget
import com.nextrobotics.swinefarm.tests.support.Permission
import com.nextrobotics.swinefarm.tests.support.PermissionEditor
import com.nextrobotics.swinefarm.tests.support.PermissionMatrix
import com.nextrobotics.swinefarm.tests.support.RefusedDeletes
import com.nextrobotics.swinefarm.tests.support.temporaryPassword
import com.nextrobotics.swinefarm.tests.user.AccountTestSupport
import com.nextrobotics.swinefarm.tests.user.WrongDataAttempts
import com.nextrobotics.swinefarm.tests.user.mayHaveCreated
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

/** Quyền thêm, sửa, xóa tài khoản theo cấp. Chỉ xóa bản ghi vừa tạo trên QA. */
@Tag("TCROLE")
class RoleAccountTest : AccountTestSupport() {

    /** Tài khoản test cùng request thêm nó. Request có mật khẩu nên không đưa vào thông báo. */
    private class NewUser(val email: String, val group: String, val request: ApiCall)

    private val userName = "TC Role $caseId"

    /** Mã của request thêm gần nhất; null khi chưa nhận được phản hồi. */
    private var lastStatus: Int? = null

    /** API lỡ nhận một request phải bị từ chối thì các request thêm sau không được gửi. */
    private val refusedCreates = WrongDataAttempts { mayHaveCreated(lastStatus) }

    @Test
    @Tag("TCROLE_004") @Tag("SecurityPermissionCase")
    @io.qameta.allure.Issue("BUG-042")
    @DisplayName("TCROLE_004 Xác minh quản lý tài khoản theo cấp ở API: mỗi nhóm chỉ thêm được tài khoản nhóm thấp hơn; thêm tài khoản cùng cấp hoặc cao hơn, Operator thêm tài khoản đều bị từ chối; chỉ System Admin xóa được tài khoản, 3 nhóm còn lại bị từ chối.")
    fun TCROLE_004() {
        requireAccountRun()
        requireDefaultPermissions()
        var refusalsVerified = false
        val path = requireConfig(DELETE_PATH)
        if (!RecordDeleteClient.isRecordPath(path)) blocked(6, "$DELETE_PATH cần dạng /api/.../{id}")
        val pigpro = newUser("tcrpp$caseId@cpf.co.th", PIGPRO)
        val manager = newUser("tcrfs$caseId@cpf.co.th", FARM_MANAGER)
        val sameLevel = listOf(
            Role.SYSTEM_ADMIN to newUser("tcrsa$caseId@cpf.co.th", SYSTEM_ADMIN),
            Role.FARM_MANAGER to newUser("tcrfm$caseId@cpf.co.th", FARM_MANAGER),
            Role.PIGPRO to pigpro,
            Role.OPERATOR to newUser("tcrop$caseId@cpf.co.th", OPERATOR),
        )
        val tokens = Role.entries.associateWith { tokenOf(it) }
        val refused = sameLevel.mapIndexed { index, (role, user) ->
            { assertCreateRefused(user, tokens.getValue(role), index + 1, "${role.name} thêm tài khoản ${user.group}") }
        }
        independently(*refused.toTypedArray(), {
            if (refusedCreates.stopped) blocked(5, "API đã nhận một request thêm phải bị từ chối nên không tạo thêm tài khoản")
            independently(
                {
                    assertCreated(pigpro, tokens.getValue(Role.FARM_MANAGER), 5, "Farm Manager thêm tài khoản Pigpro")
                    val target = deleteTarget(pigpro)
                    val reader = tokenOf()
                    RecordDeleteClient(reader, qaOrigin()).use { api ->
                        for (role in DELETERS) {
                            val request = DeleteRequest(role.name, tokens.getValue(role), target)
                            val refusal = RefusedDeletes.prepare(6, qaOrigin(), CREATE_ACCOUNTS, reader, listOf(request), listOf(403))
                            verifyUserEndpoint(api, path, target.id, pigpro.email, pigpro.group, 6)
                            refusal.sendAll()
                        }
                    }
                    refusalsVerified = true
                },
                { assertCreated(manager, tokens.getValue(Role.SYSTEM_ADMIN), 7, "System Admin thêm tài khoản Farm Manager") },
                {
                    val emails = (sameLevel.map { it.second } + manager).map { it.email }
                    val found = allAccounts().filter { row -> emails.any(row::matches) }
                    assertTrue(found.size == 2 && listOf(pigpro, manager).all { u ->
                        found.singleOrNull { it.email == u.email }?.role == u.group
                    }, "Bước 8: tài khoản của lượt chạy và nhóm quyền")
                },
                {
                    if (!refusalsVerified) blocked(9, "chưa xác minh xong đường dẫn và ba lần từ chối ở bước 6")
                    RecordDeleteClient(tokens.getValue(Role.SYSTEM_ADMIN), qaOrigin()).use { api ->
                        for (user in listOf(pigpro, manager)) {
                            val id = createdUsers.checkedId(user.email, allAccounts(), 9)
                            removeVerifiedUser(api, path, id, user.email, user.group)
                            createdUsers.verifyGone(user.email, allAccounts(), 9)
                        }
                    }
                },
                {
                    val emails = (sameLevel.map { it.second } + manager).map { it.email }
                    assertTrue(allAccounts().none { account -> emails.any(account::matches) }, "Bước 10: không còn email của lượt chạy")
                },
            )
        })
    }

    /** Hộp sửa quyền ở chế độ VI để đọc được chữ "Không" của TC; lớp phủ của hộp che sidebar nên đổi ngôn ngữ trước khi mở. */
    @Test
    @Tag("TCROLE_009") @Tag("E2ECase")
    @DisplayName("TCROLE_009 Xác minh đổi mức quyền Quản lý người dùng của nhóm Pigpro: ở mức không có quyền thì Pigpro không mở được trang quản lý tài khoản, API thêm tài khoản trả 403; trả về mức thêm, sửa thì Pigpro thêm, sửa được tài khoản Operator; không mức nào cho xóa tài khoản.")
    fun TCROLE_009() {
        requireAccountRun()
        val editor = permissionEditor(groups, 1, PermissionMatrix.VI_NAMES).also { it.nameOf(Permission.ACCOUNTS) }
        val levels = devList(PermissionMatrix.API_LEVELS, 1, GROUPS_EN.size)
        val account = newUser("tcrole$caseId@cpf.co.th", OPERATOR)
        val pigpro = LoginPage(newSecondSession(Role.PIGPRO)).also { it.setViewport(1440, 900) }
        val token = browserToken(pigpro)
        val view = pigpro.onSameTab(::UserManagementPage)
        assertUsersOpen(view, 1)
        openUsers()
        openGroupsTab(1)
        changeLanguage(VI, UserManagementPage.TITLE_VI, 1)
        val before = editor.matrix()
        editor.open(PIGPRO_INDEX, 1)
        val choices = groups.userChoices()
        val none = choices.indexOfFirst { it.text == NONE_VI }
        val lower = choices.indexOfFirst { it.selected }
        assertAll(
            { assertTrue(choices.getOrNull(lower)?.text.orEmpty().contains(ADD_EDIT_VI), "Bước 1: đang chọn mức thêm, sửa, thực tế ${choices.filter { it.selected }.map { it.text }}") },
            { assertTrue(none >= 0, "Bước 1: có lựa chọn \"$NONE_VI\"") },
            { assertEquals(emptyList<String>(), choices.map { it.text }.filter(DELETE_WORD::containsMatchIn), "Bước 1: lựa chọn xóa tài khoản") },
        )
        editor.chooseLevel(none, levels[OPERATOR_INDEX], 2)
        editor.save(2)
        var refused = false
        independently(
            { editor.assertOnlyChanged(before, PIGPRO_INDEX, Permission.ACCOUNTS, allowed = false, step = 2) },
            {
                view.reload()
                assertPageSettled(view, 3)
                assertUsersClosed(view, EN_NO_ACCESS, 3)
            },
            {
                editor.assertApplied(PIGPRO_INDEX, Permission.ACCOUNTS, levels[OPERATOR_INDEX], permissionMatrices(4), 4)
                assertCreateRefused(account, token, 4, "Pigpro thêm tài khoản khi không có quyền")
                assertEquals(0, allAccounts().count { it.matches(account.email) }, "Bước 4: không tạo tài khoản")
                refused = true
            },
            { returnLevel(editor, before, lower, levels[PIGPRO_INDEX]) },
            {
                // Chưa chắc bước 4 không tạo tài khoản thì gửi lại có thể sinh hai tài khoản cùng email.
                if (!refused) blocked(6, "chưa xác nhận được API từ chối ở bước 4 nên không gửi lại request thêm")
                assertCreated(account, token, 6, "Pigpro thêm tài khoản Operator khi có lại quyền")
                assertEditableRow(view, account.email)
            },
            { assertEquals(emptyList<String>(), editor.offBaseline(permissionMatrices(8)), "Bước 8: quyền 4 nhóm về mặc định") },
            {
                users.openTab(Tab.USERS)
                removeCreated(9)
            },
            ::finishWithBlockers,
        )
    }

    private fun returnLevel(editor: PermissionEditor, before: Map<String, List<Cell>>, index: Int, apiValue: String) {
        editor.open(PIGPRO_INDEX, 5)
        editor.chooseLevel(index, apiValue, 5)
        editor.save(5)
        editor.assertShown(before, 5)
    }

    private fun assertUsersOpen(view: UserManagementPage, step: Int) {
        view.navigate(UserManagementPage.PATH)
        assertTrue(view.waitForTitle(UserManagementPage.TITLE_EN, OPEN_LIMIT) && view.waitForRows(OPEN_LIMIT), "Bước $step: Pigpro mở được trang User Management")
    }

    private fun assertEditableRow(view: UserManagementPage, email: String) {
        assertUsersOpen(view, 7)
        view.search(email)
        assertTrue(view.waitUntil(OPEN_LIMIT) { view.rows().map { it.email.lowercase() } == listOf(email.lowercase()) }, "Bước 7: bảng của Pigpro có dòng tài khoản vừa thêm")
        assertPageSettled(view, 7)
        assertAll(
            { assertEquals(userName, view.rows().single().name, "Bước 7: họ tên của tài khoản vừa thêm") },
            { assertTrue(view.action(email, Action.EDIT)?.enabled == true, "Bước 7: icon Sửa bấm được") },
            { assertEquals(emptyList<String>(), view.removalControls(), "Bước 7: icon xóa, khóa tài khoản") },
        )
    }

    // ── Request thêm tài khoản ────────────────────────────────────────────────

    /** Tài khoản test mới; request do dev cung cấp phải có chỗ điền đủ email, mật khẩu, họ tên và nhóm. */
    private fun newUser(email: String, group: String): NewUser {
        val value = devList(GROUP_VALUES, 1, GROUPS_EN.size)[GROUPS_EN.indexOf(group)]
        val values = mapOf("email" to email, "password" to temporaryPassword(), "name" to userName, "group" to value)
        return NewUser(email, group, confirmedCall(CREATE_USER, 1, values, *values.keys.toTypedArray()))
    }

    /** Ghi lại email trước khi gửi: mất kết nối giữa chừng thì tài khoản vẫn có thể đã được tạo. */
    private fun send(user: NewUser, token: String): Int {
        createdUsers.before(user.email, allAccounts(), 1)
        track(user.email)
        lastStatus = null
        return ConfiguredApiClient(token, qaOrigin()).use { it.send(user.request) }.status.also { lastStatus = it }
    }

    private fun assertCreateRefused(user: NewUser, token: String, step: Int, what: String) = refusedCreates.press(step) {
        assertEquals(403, send(user, token), "Bước $step: $what phải bị từ chối")
    }

    private fun assertCreated(user: NewUser, token: String, step: Int, what: String) {
        val status = send(user, token)
        assertTrue(status in 200..299, "Bước $step: $what phải thành công, API trả $status")
        createdUsers.record(user.email, allAccounts(), step)
    }

    private fun deleteTarget(user: NewUser): DeleteTarget {
        val response = UserApiClient(tokenOf(), qaOrigin()).use { it.list() }
        val id = createdUsers.checkedId(user.email, allAccounts(), 6)
        return DeleteTarget(DELETE_PATH, id, response, listOf(user.email))
    }

    private companion object {
        /** Thứ tự gửi lệnh xóa, cũng là thứ tự mã trong khóa cấu hình. */
        val DELETERS = listOf(Role.FARM_MANAGER, Role.PIGPRO, Role.OPERATOR)
        const val CREATE_USER = "SF_TCROLE_API_CREATE_USER"
        const val GROUP_VALUES = "SF_TCROLE_API_GROUP_VALUES"
    }
}

private fun verifyUserEndpoint(api: RecordDeleteClient, path: String, id: String, email: String, group: String, step: Int) {
    if (!UserListSpec.matchesDetail(api.record(path, id), id, email, group)) {
        blockedAt(step, "SF_TCUSER_API_DELETE_USER: GET chi tiết không xác nhận đúng ID, email và nhóm tài khoản thử")
    }
}

internal fun removeVerifiedUser(api: RecordDeleteClient, path: String, id: String, email: String, group: String) {
    verifyUserEndpoint(api, path, id, email, group, 9)
    val status = api.send(path, id).status
    assertTrue(status in 200..299, "Bước 9: API xóa phải trả 2xx, nhận $status")
}
