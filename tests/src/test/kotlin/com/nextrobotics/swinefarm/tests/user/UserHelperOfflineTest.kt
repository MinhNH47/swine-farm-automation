package com.nextrobotics.swinefarm.tests.user

import com.nextrobotics.swinefarm.data.fixture.AccountFormData
import com.nextrobotics.swinefarm.pages.user.PermissionGroupsPage
import com.nextrobotics.swinefarm.pages.user.UserFormPage
import com.nextrobotics.swinefarm.pages.user.UserFormPage.Field
import com.nextrobotics.swinefarm.pages.user.UserManagementPage
import com.nextrobotics.swinefarm.pages.user.UserManagementPage.Filter
import com.nextrobotics.swinefarm.tests.support.withMarkup
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Kiểm page object và hàm hỗ trợ của TCUSER bằng trang tự viết, không mở web, không gọi API. */
class UserHelperOfflineTest {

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
