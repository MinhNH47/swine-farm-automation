package com.nextrobotics.swinefarm.tests.user

import com.nextrobotics.swinefarm.api.client.ConfiguredApiClient
import com.nextrobotics.swinefarm.api.client.UserApiClient
import com.nextrobotics.swinefarm.api.spec.UserListSpec
import com.nextrobotics.swinefarm.core.config.Credentials
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.api.client.AuthApiClient
import com.nextrobotics.swinefarm.api.client.EventApiClient
import com.nextrobotics.swinefarm.api.spec.LoginResponseSpec
import com.nextrobotics.swinefarm.tests.support.InstallationCheckpoints
import java.nio.file.Path
import com.nextrobotics.swinefarm.pages.common.NavBarPage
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
                    { assertTrue(before == users.rows(), "Bước 5: bảng không đổi") },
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
    @io.qameta.allure.Issue("BUG-042")
    @DisplayName("TCUSER_019 Xác minh chỉ System Admin xóa được tài khoản của 3 nhóm dưới, không xóa được System Admin khác và chính mình; tài khoản đã xóa không dùng được nữa; Farm Manager, Pigpro, Operator không xóa được trên giao diện và API; không nhóm quyền nào khóa được tài khoản.")
    fun TCUSER_019() {
        requireAccountRun()
        openUsers()
        val account = NewAccount("TC Xoa $caseId", "tcxoa$caseId@cpf.co.th")
        createBeforehand(account)
        val first = firstLogin(account.credentials, 1)
        val changed = account.credentials.copy(password = temporaryPassword())
        assertPasswordChangeAsked(first, 1)
        changeInitial(first.window, 1, changed.password)
        val token = browserToken(first.window)
        val email = account.email
        val id = createdUsers.checkedId(email, allAccounts(), 1)
        val roles = listOf(Role.FARM_MANAGER, Role.PIGPRO, Role.OPERATOR)
        var history: List<String>? = null
        independently(
            *roles.take(2).map { role -> {
                assertEquals(emptyList<String>(), usersOf(role, 1).removalControls(), "Bước 1: không có nút xóa hoặc khóa")
            } }.toTypedArray(),
            {
                val known = UserApiClient(tokenOf(), qaOrigin()).use { it.list() }
                val target = DeleteTarget(DELETE_PATH, id, known, listOf(email))
                val requests = roles.map { DeleteRequest(it.name, tokenOf(it), target) }
                RefusedDeletes.prepare(2, qaOrigin(), CREATE_ACCOUNTS, tokenOf(), requests, List(3) { 403 }).sendAll()
            },
            { assertLockRefused(createdUsers.checkedId(email, allAccounts(), 3)) },
            { history = loginHistory(email, 11) },
            {
                users.navigate(UserManagementPage.PATH)
                assertTrue(users.waitForRows(OPEN_LIMIT), "Bước 4: bảng tài khoản")
                val before = allAccounts()
                val total = users.metrics().first { it.label == "Total Users" }.value
                org.junit.jupiter.api.assertNotNull(total, "Bước 4: đọc Total Users")
                log.info("Bước 4 Total Users {}", total)
                val admins = users.rows().filter { it.group == SYSTEM_ADMIN }
                independently(
                    {
                        assertTrue(users.deleteEnabled(email) == true && "khóa" !in users.removalControls(),
                            "Bước 4: tài khoản thử có Xóa và không dòng nào có khóa")
                        assertTrue(admins.any { it.ownLabel != null } && admins.all { users.deleteEnabled(it.email) != true },
                            "Bước 4: không thể xóa chính mình hoặc quản trị khác")
                        if (admins.none { it.ownLabel == null }) blocked(4, "cần System Admin thứ hai")
                    },
                    {
                        createdUsers.remove(users, email, 5, ::allAccounts)
                        assertTrue(users.waitUntil { users.metrics().firstOrNull { it.label == "Total Users" }?.value == total - 1 },
                            "Bước 5: Total Users giảm một")
                    },
                    {
                        first.window.reload()
                        assertTrue(first.window.waitOnLoginPage(), "Bước 6: tải lại về đăng nhập")
                    },
                    {
                        val rejected = submitLogin(changed, 7)
                        assertTrue(rejected.waitUntil { rejected.feedbackVisible(INVALID_LOGIN) } && !rejected.hasStoredToken(),
                            "Bước 7: từ chối tài khoản đã xóa")
                    },
                    { assertEquals(401, EventApiClient(token).use { it.list(5) }.status, "Bước 8: phiên cũ không còn hiệu lực") },
                    {
                        val after = allAccounts()
                        val others = before.filterNot { it.id == id }
                        assertTrue(after.size == others.size && after.toSet() == others.toSet() && after.none { it.matches(email) },
                            "Bước 9: chỉ mất tài khoản test")
                    },
                )
            },
            ::checkAdminRefusals,
            {
                val old = history ?: blocked(11, "chưa đọc được nhật ký trước khi xóa")
                assertTrue(loginHistory(email, 11).containsAll(old), "Bước 11: mất dòng đăng nhập cũ")
            },
            ::manualAdminRemoval,
        )
    }

    private fun loginHistory(email: String, step: Int): List<String> {
        val (path, label) = devList("SF_TCUSER_LOGIN_LOG", step, 2)
        if (!path.matches(Regex("""/[a-zA-Z0-9_/-]+""")) || path.startsWith("//")) blocked(step, "SF_TCUSER_LOGIN_LOG cần đường dẫn nội bộ")
        users.navigate(path)
        assertTrue(users.waitUntil { users.loginEntries(email, label).isNotEmpty() }, "Bước $step: không thấy nhật ký đăng nhập")
        return users.loginEntries(email, label)
    }

    private fun assertLockRefused(id: String) {
        val expected = RefusedDeletes.expectedCodes(3, LOCK_STATUS, 4)
        val call = confirmedCall(LOCK_CALL, 3, mapOf("userId" to id), "userId")
        val record = requireConfig(DELETE_PATH).replace("{id}", id)
        if (call.method == "GET" || (call.path != record && !call.path.startsWith("$record/"))) {
            blocked(3, "$LOCK_CALL phải ghi đúng tài khoản ở $DELETE_PATH")
        }
        val roles = listOf(Role.SYSTEM_ADMIN, Role.FARM_MANAGER, Role.PIGPRO, Role.OPERATOR)
        val calls = roles.map { role -> role.name to { ConfiguredApiClient(tokenOf(role), qaOrigin()).use { it.send(call) }.status } }
        val answers = refusedInTurn(3, "lệnh khóa", calls) { askDev("account-to-unlock", "kiểm tài khoản thử", createdUsers.pending) }
        assertEquals(expected, answers, "Bước 3: mã từ chối khóa")
    }

    private fun adminEmails() = listOf(ADMIN_ONE, ADMIN_TWO).map { EnvConfig.optional(it) ?: blocked(10, "thiếu $it") }

    private var verifiedPair = false

    private fun checkAdminRefusals() {
        val emails = adminEmails()
        val confirmed = EnvConfig.boolean(ADMIN_OK, false)
        val reserved = EnvConfig.declaredKeys("_USER").filter { it.startsWith("SF_") }.mapNotNull(EnvConfig::optional).toSet()
        val rows = allAccounts()
        if (!disposableAdmins(rows, emails, reserved, emails.first(), confirmed)) blocked(10, "$ADMIN_OK và hai tài khoản riêng phải được xác nhận")
        val password = EnvConfig.optional(ADMIN_PASS) ?: blocked(10, "thiếu $ADMIN_PASS")
        val login = AuthApiClient(qaOrigin()).use { it.loginSystemAdmin(Credentials(emails.first(), password)) }
        val token = LoginResponseSpec.tokenField(login)?.value
        val profile = LoginResponseSpec.user(login)
        if (login.status != 200 || token.isNullOrBlank() || profile?.role != SYSTEM_ADMIN ||
            !disposableAdmins(rows, emails, reserved, profile.email, confirmed)) blocked(10, "không xác nhận được chủ phiên test 1")
        val who = devCall("SF_TCUSER_CURRENT_LOGIN", 10)
        if (who == null || who.method != "GET" || who.body != null || !who.path.matches(Regex("""/api/[a-zA-Z0-9_/-]+""")))
            blocked(10, "SF_TCUSER_CURRENT_LOGIN cần GET hồ sơ phiên hiện tại")
        val identity = ConfiguredApiClient(token, qaOrigin()).use { it.send(who) }
        val owner = LoginResponseSpec.user(identity)
        if (identity.status != 200 || owner?.email != emails.first() || owner.role != SYSTEM_ADMIN)
            blocked(10, "chủ phiên API không đúng quản trị thử 1")
        val known = UserApiClient(tokenOf(), qaOrigin()).use { it.list() }
        val current = UserListSpec.directory(known)
        if (known.status != 200 || current?.isComplete != true || !disposableAdmins(current.accounts, emails, reserved, profile.email, confirmed))
            blocked(10, "API chưa xác nhận hai quản trị thử")
        val requests = emails.reversed().map { email ->
            val id = current.find(email)?.id ?: blocked(10, "thiếu ID thử")
            if (rows.single { it.email == email }.id != id) blocked(10, "ID thử thay đổi")
            DeleteRequest("quản trị thử", token, DeleteTarget(DELETE_PATH, id, known, listOf(email)))
        }
        verifiedPair = true
        RefusedDeletes.prepare(10, qaOrigin(), ADMIN_OK, tokenOf(), requests, listOf(403, 403)).sendAll()
        val after = allAccounts()
        assertTrue(emails.all { e -> after.singleOrNull { it.email == e }?.id == current.find(e)?.id }, "Bước 10: còn hai quản trị thử")
    }

    private fun manualAdminRemoval() {
        if (!verifiedPair) return
        val folder = EnvConfig.optional(CHECKPOINTS) ?: blocked(12, "thiếu $CHECKPOINTS")
        val checkpoints = InstallationCheckpoints(Path.of(folder), testId)
        val request = checkpoints.request("admins-removed", listOf(ADMIN_ONE, ADMIN_TWO))
        checkpoints.await(request) ?: blocked(12, "dev chưa xác nhận gỡ hai tài khoản thử")
        val after = allAccounts()
        assertTrue(adminEmails().none { email -> after.any { it.matches(email) } }, "Bước 12: còn quản trị thử")
    }

    private fun target(step: Int): Target {
        val credentials = Credentials(requireConfig(TARGET_USER), requireConfig(TARGET_PASS))
        val response = UserApiClient(tokenOf(), qaOrigin()).use { it.list() }
        val account = dedicatedOperator(TARGET_USER, UserListSpec.directory(response), step)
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
        const val ADMIN_ONE = "SF_TCUSER_ADMIN_ONE_EMAIL"
        const val ADMIN_TWO = "SF_TCUSER_ADMIN_TWO_EMAIL"
        const val ADMIN_OK = "SF_TCUSER_ADMIN_TEST_CONFIRMED"
        const val ADMIN_PASS = "SF_TCUSER_ADMIN_ONE_PASS"
        const val TARGET_USER = "SF_TCUSER_TARGET_USER"
        const val TARGET_PASS = "SF_TCUSER_TARGET_PASS"
        const val DISPOSABLE = "SF_TCUSER_DELETE_DISPOSABLE"
        const val LOCK_CALL = "SF_TCUSER_API_LOCK_USER"
        const val LOCK_STATUS = "SF_TCUSER_LOCK_STATUS"
    }
}
