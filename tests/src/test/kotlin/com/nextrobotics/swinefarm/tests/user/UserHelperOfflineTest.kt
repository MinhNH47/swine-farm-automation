package com.nextrobotics.swinefarm.tests.user

import com.nextrobotics.swinefarm.api.spec.UserListSpec.Account
import com.nextrobotics.swinefarm.core.utils.NetworkRecorder.Entry
import com.nextrobotics.swinefarm.core.utils.NetworkRecorder.RequestStart
import com.nextrobotics.swinefarm.data.fixture.AccountFormData
import com.nextrobotics.swinefarm.pages.common.LoginPage
import com.nextrobotics.swinefarm.pages.user.PermissionGroupsPage
import com.nextrobotics.swinefarm.pages.user.UserFormPage
import com.nextrobotics.swinefarm.pages.user.UserFormPage.Field
import com.nextrobotics.swinefarm.pages.user.UserManagementPage
import com.nextrobotics.swinefarm.pages.user.UserManagementPage.Filter
import com.nextrobotics.swinefarm.tests.support.Permission
import com.nextrobotics.swinefarm.tests.support.PermissionMatrix
import com.nextrobotics.swinefarm.tests.support.withMarkup
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.opentest4j.AssertionFailedError
import org.opentest4j.TestAbortedException

/** Kiểm page object và hàm hỗ trợ của TCUSER bằng trang tự viết, không mở web, không gọi API. */
class UserHelperOfflineTest {

    @Test
    fun bothAdminsMustBeDisposableAndTokenOwnerMustBeFirst() {
        val emails = listOf("first@offline.test", "second@offline.test")
        val pair = emails.mapIndexed { i, e -> Account(setOf(e, "alias$i"), null, "System Admin", e, id = "$i") }
        fun ok(rows: List<Account> = pair, reserved: Set<String> = emptySet(), owner: String = emails.first(), flag: Boolean = true) =
            disposableAdmins(rows, emails, reserved, owner, flag)
        assertTrue(ok())
        assertFalse(ok(flag = false))
        assertFalse(ok(owner = emails.last()))
        assertFalse(ok(reserved = setOf("ALIAS1")))
        assertFalse(ok(reserved = setOf(emails.first())))
        assertFalse(ok(pair.take(1)))
        assertFalse(ok(pair + pair.last()))
        assertFalse(ok(listOf(pair.first(), pair.last().copy(role = "Operator"))))
        assertFalse(ok(listOf(pair.first(), pair.last().copy(id = "0"))))
    }

    @Test
    fun firstLoginMustReachHomeAndRetainTheSubmittedPassword() {
        val initial = com.nextrobotics.swinefarm.core.config.Credentials("first@offline.test",
            com.nextrobotics.swinefarm.tests.support.temporaryPassword())
        val screen = """<h1>Change</h1><input type="password"><input type="password">"""
        withMarkup(screen + "<button>Save</button>") {
            assertThrows(AssertionFailedError::class.java) {
                changeFirstPassword(initial, LoginPage(it), "Change", "Save", 5, SHORT_WAIT)
            }
        }
        withMarkup(screen + """<button onclick="document.querySelector('nav').hidden=false">Save</button>
            <nav hidden><a href="#">Dashboard</a></nav>""") {
            val window = LoginPage(it)
            val current = changeFirstPassword(initial, window, "Change", "Save", 1, SHORT_WAIT)
            assertTrue(current.password != initial.password && window.passwordMatches(current.password))
        }
    }

    @Test
    fun everyAdminDeleteControlMustBeDisabledAndDimmed() {
        fun safe(actions: String, email: String = "a@b.vn"): Boolean {
            var safe = false
            withMarkup(usersPage(actions)) { safe = UserManagementPage(it).deletionUnavailable(email) }
            return safe
        }
        val active = """<button><svg class="lucide-trash"></svg></button>"""
        val faded = """<button disabled style="opacity:.4">Xóa</button>"""
        assertTrue(safe(""))
        assertTrue(safe(faded))
        assertFalse(safe("", "missing@offline.test"))
        assertFalse(safe(active + active))
        assertFalse(safe(faded + active))
        assertFalse(safe("""<button aria-label="Delete"><svg class="other"></svg></button>"""))
        assertFalse(safe("<button disabled>Delete</button>"))
    }

    @Test
    fun removalControlsAreFoundInRowsOnlyWhenTheyExist() {
        val kept = """<button><svg class="lucide lucide-pencil"></svg></button><svg class="lucide lucide-clock"></svg>"""
        fun found(actions: String): List<String> {
            var result = emptyList<String>()
            withMarkup(usersPage(actions)) { result = UserManagementPage(it).removalControls() }
            return result
        }
        assertAll(
            { assertEquals(emptyList<String>(), found(kept)) },
            { assertEquals(listOf("xóa"), found("""$kept<button><svg class="lucide lucide-trash-2"></svg></button>""")) },
            { assertEquals(listOf("khóa"), found("""$kept<button title="Khóa tài khoản">...</button>""")) },
            { assertEquals(emptyList<String>(), found("""$kept<button style="display:none">Delete</button>""")) },
        )
    }

    @Test
    fun removalControlsAreFoundInTheEditDialog() {
        fun found(extra: String): List<String> {
            var result = emptyList<String>()
            withMarkup(formDialog(extra)) { result = UserFormPage(it).removalControls() }
            return result
        }
        assertAll(
            { assertEquals(emptyList<String>(), found("")) },
            { assertEquals(listOf("khóa"), found("""<div><p>Lock account</p><button role="switch">&nbsp;</button></div>""")) },
            { assertEquals(listOf("khóa"), found("<select><option>Active</option><option>Suspended</option></select>")) },
            { assertEquals(listOf("xóa"), found("<button>Xóa tài khoản</button>")) },
        )
    }

    @Test
    fun missingFiltersAndDisabledAddButtonAreReported() {
        withMarkup(usersPage("")) {
            val users = UserManagementPage(it)
            assertAll(
                { assertTrue(users.hasFilter(Filter.GROUP)) },
                { assertFalse(users.addEnabled()) },
            )
        }
    }

    @Test
    fun passwordCutByTheInputIsNoticedBeforeSubmitting() = withMarkup(formDialog("")) {
        val form = UserFormPage(it)
        form.fill(Field.PASSWORD, AccountFormData.INVALID_PASSWORDS.getValue("mật khẩu có 33 ký tự"))
        assertEquals(32, form.passwordLength())
    }

    @Test
    fun lockedPasswordFieldIsReportedWithoutTheTypedValue() = withMarkup(formDialog("")) {
        it.setDefaultTimeout(SHORT_WAIT)
        it.evaluate("() => { document.querySelector('[type=password]').disabled = true }")
        val typed = AccountFormData.LETTERS_ONLY
        val error = assertThrows(IllegalStateException::class.java) { UserFormPage(it).fill(Field.PASSWORD, typed) }
        assertAll(
            { assertFalse(typed in error.stackTraceToString()) },
            { assertNull(error.cause) },
        )
    }

    /** Web lỡ lưu dữ liệu sai: phần kiểm chữ VI ở sau không được bấm tạo lần nữa. */
    @Test
    fun wrongDataIsNotSubmittedAgainOnceTheWebAcceptedIt() {
        var submitted = 0
        var closed = false
        val attempts = WrongDataAttempts { closed }
        attempts.press(2) { submitted++ }
        assertThrows(AssertionFailedError::class.java) { attempts.press(2) { submitted++; closed = true } }
        closed = false
        assertThrows(AssertionFailedError::class.java) { attempts.press(3) { submitted++ } }
        assertAll({ assertEquals(2, submitted) }, { assertTrue(attempts.stopped) })
    }

    /** Hộp đóng muộn hơn phản hồi: request đã được nhận, hoặc chưa rõ kết quả, thì không bấm thêm dù hộp còn mở. */
    @Test
    fun acceptedRequestStopsTheAttemptsWhileTheDialogIsStillOpen() {
        fun pressed(answered: List<Entry>, pending: List<RequestStart> = emptyList()): Int {
            var count = 0
            val attempts = WrongDataAttempts { mayHaveSaved(dialogOpen = true, answered, pending) }
            repeat(3) { runCatching { attempts.press(2) { count++ } } }
            return count
        }
        fun post(status: Int) = listOf(Entry("POST", "/api/users", status, "fetch"))
        assertAll(
            { assertEquals(1, pressed(post(201))) },
            { assertEquals(1, pressed(post(-1)), "mất kết nối") },
            { assertEquals(1, pressed(emptyList(), listOf(RequestStart("POST", "/api/users", "fetch")))) },
            { assertEquals(3, pressed(post(400)), "web từ chối") },
            { assertEquals(3, pressed(emptyList()), "web chặn ngay trên form") },
            { assertEquals(3, pressed(listOf(Entry("GET", "/api/users", 200, "fetch")))) },
        )
    }

    @Test
    fun missingDedicatedAccountBlocksWithTheKeyName() {
        val blocked = assertThrows(TestAbortedException::class.java) { dedicatedUser("SF_OFFLINE_NOT_DECLARED", 1) }
        assertTrue("Blocked: Bước 1 cần khai SF_OFFLINE_NOT_DECLARED" in blocked.message.orEmpty(), blocked.message)
    }

    /** Màn đổi mật khẩu cho kết quả false để nơi gọi báo Blocked. Trang trắng, trang lỗi cũng làm form đăng nhập biến mất nhưng là lỗi của web. */
    @Test
    fun onlyAPageWithTheSidebarCountsAsEntered() {
        fun entered(html: String): Boolean {
            var result = false
            withMarkup(html) { result = enteredAfterLogin(LoginPage(it), 6, SHORT_WAIT.toLong()) }
            return result
        }
        assertAll(
            { assertThrows(AssertionFailedError::class.java) { entered("<main></main>") } },
            { assertThrows(AssertionFailedError::class.java) { entered("<h1>500 Internal Server Error</h1>") } },
            { assertFalse(entered("<h1>Change password</h1><input type='password'><button>Save</button>")) },
            { assertTrue(entered("<div><nav><a href='#'>Dashboard</a></nav><button>Sign Out</button></div>")) },
            { assertThrows(AssertionFailedError::class.java) { entered("<input type='password'><button>Sign In</button>") } },
            { assertThrows(AssertionFailedError::class.java) { entered("<p>$INVALID_LOGIN</p>") } },
        )
    }

    /** Tài khoản đích của lệnh xóa, khóa không được trùng bất kỳ tài khoản đăng nhập nào, kể cả tài khoản ngoài 4 nhóm chính. */
    @Test
    fun loginAccountsOfOtherCasesAreRecognised() {
        fun account(email: String) = Account(setOf(email), fullName = null, role = "Operator", email = email)
        System.setProperty(OTHER_USER, "Other@offline.test")
        try {
            assertAll(
                { assertEquals(OTHER_USER, loginKeyOf(account("other@offline.test"), "SF_TCUSER_TARGET_USER")) },
                { assertNull(loginKeyOf(account("other@offline.test"), OTHER_USER)) },
                { assertNull(loginKeyOf(account("own@offline.test"), "SF_TCUSER_TARGET_USER")) },
            )
        } finally {
            System.clearProperty(OTHER_USER)
        }
    }

    /** Mất kết nối sau khi máy chủ đã nhận lệnh thì vẫn phải báo bản ghi cần gỡ. */
    @Test
    fun requestWithoutARefusalIsReported() {
        fun reports(send: () -> Int): Int {
            var count = 0
            runCatching { sendRefused({ it == 403 }, { count++ }, send) }
            return count
        }
        assertAll(
            { assertEquals(0, reports { 403 }) },
            { assertEquals(1, reports { 201 }) },
            { assertEquals(1, reports { throw IllegalStateException("mất kết nối") }) },
        )
    }

    @Test
    fun requestsStopAtTheFirstAnswerThatIsNotARefusal() {
        fun sent(vararg codes: Int): Pair<Int, Int> {
            var count = 0
            var reports = 0
            runCatching { refusedInTurn(4, "lệnh khóa", codes.map { code -> "nhóm" to { count++; code } }) { reports++ } }
            return count to reports
        }
        assertAll(
            { assertEquals(3 to 0, sent(403, 404, 405)) },
            { assertEquals(1 to 1, sent(400, 403, 403)) },
            { assertEquals(2 to 1, sent(403, 200, 403)) },
        )
    }

    @Test
    fun rejectedPasswordsMatchTheReasonTheyAreNamedAfter() {
        val lengths = AccountFormData.INVALID_PASSWORDS.mapValues { it.value.length }
        assertAll(
            { assertEquals(7, lengths["mật khẩu có 7 ký tự"]) },
            { assertEquals(33, lengths["mật khẩu có 33 ký tự"]) },
            { assertEquals(8, AccountFormData.INVALID_PASSWORDS.size) },
            { assertEquals(5, AccountFormData.INVALID_EMAILS.size) },
        )
    }

    @Test
    fun lockedPermissionControlsStayUnchangedWhenPressed() = withMarkup(GROUPS_PAGE) {
        val groups = PermissionGroupsPage(it)
        groups.pressCardAction(3)
        groups.pressColumnIcon(0)
        assertFalse(it.evaluate("() => document.body.dataset.pressed") == "true")
        groups.pressUserChoice(1)
        assertEquals(listOf(true, false), groups.userChoices().map { choice -> choice.selected })
        groups.toggle("Cameras")
        assertAll(
            { assertEquals(listOf("Cameras" to false, "Events" to true), groups.switches().map { switch -> switch.name to switch.on }) },
            { assertEquals(listOf(true, false), groups.permissionRows().single().cells.map { cell -> cell.allowed }) },
            { assertEquals("", groups.permissionRows().single().description) },
        )
        groups.closeDialog()
        assertFalse(groups.dialogOpen())
    }

    @Test
    fun matrixIsComparedByApiKeyIncludingFunctionsWithSeveralKeys() {
        val keys = Permission.entries.associateWith { it.name } + (Permission.CAMERAS_AND_AI to "camera + roi")
        val levels = listOf("all", "lower", "operator", "none")
        val defaults = PermissionMatrix.defaults(keys, levels)
        val changed = defaults + ("Pigpro" to defaults.getValue("Pigpro") + ("roi" to "false"))
        assertAll(
            { assertEquals(levels, defaults.values.map { it[Permission.ACCOUNTS.name] }) },
            { assertEquals(listOf("true", "true", "true", "false"), defaults.values.map { it["camera"] }) },
            { assertEquals(emptyList<String>(), PermissionMatrix.differences(defaults, defaults)) },
            { assertEquals(listOf("Pigpro / roi: đang false, cần true"), PermissionMatrix.differences(defaults, changed)) },
            { assertEquals(Permission.entries.size + 1, PermissionMatrix.differences(defaults, defaults - "Operator").size) },
        )
    }

    private companion object {
        const val SHORT_WAIT = 500.0
        const val OTHER_USER = "SF_OFFLINE_OTHER_USER"

        fun usersPage(actions: String) = """<main><div><div><h1>User Management</h1><p>.</p></div>
            <button disabled><svg class="lucide-plus"></svg>Add User</button></div>
            <select><option>All groups</option></select>
            <table><tbody><tr><td><div>A</div><div>a@b.vn</div></td><td>Operator</td><td>—</td><td>$actions</td></tr></tbody></table></main>"""

        /** Bốn ô theo thứ tự của `Field`, rồi phần [extra] và chân hộp. */
        fun formDialog(extra: String) = """<div role="dialog" aria-modal="true"><h2>Edit</h2>
            <div><div><label>Name</label><input></div><div><label>Email</label><input></div>
            <div><label>Group</label><button aria-haspopup="listbox">Operator</button></div>
            <div><label>Password</label><input type="password" maxlength="32"></div>$extra</div>
            <div><button>Cancel</button><button>Save</button></div></div>"""

        const val GROUPS_PAGE = """<section><div><p><svg class="lucide-shield" width="9" height="9"></svg></p>
            <div><div>1</div><div>2</div><div>3</div><div><div>4</div><div><span>1</span>
                <button disabled onclick="document.body.dataset.pressed = true">Edit</button></div></div></div></div>
            <div><table><thead><tr><th>P</th><th>A<svg class="lucide-lock" width="9" height="9"></svg></th><th>B</th></tr></thead>
                <tbody><tr><td><div>Cameras</div></td><td><svg class="lucide-circle-check-big" width="9" height="9"></svg></td>
                <td><svg class="lucide-circle-x" width="9" height="9"></svg></td></tr></tbody></table></div></section>
            <div role="dialog" aria-modal="true"><button onclick="this.parentElement.remove()"><svg class="lucide-x" width="9" height="9"></svg></button>
                <div><p>Cameras</p><button role="switch" aria-checked="true" onclick="this.setAttribute('aria-checked', 'false')"><span>.</span></button></div>
                <div><p>Events</p><button role="switch" aria-checked="true"><span>.</span></button></div>
                <div role="radiogroup"><label><input type="radio" name="u" checked disabled>None</label><label><input type="radio" name="u" disabled>Add</label></div></div>"""
    }
}
