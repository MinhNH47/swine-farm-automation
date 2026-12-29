package com.nextrobotics.swinefarm.tests.support

import com.nextrobotics.swinefarm.api.spec.UserListSpec.Account
import com.nextrobotics.swinefarm.pages.user.UserManagementPage
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class CreatedUsersOfflineTest {
    private val email = "run@offline.test"
    private val similar = "x$email"

    @Test
    fun firstChangeRequiresBothTitleAndFields() = withMarkup("""
        <h1>Change</h1><input type="password"><input type="password">
        <button onclick="if(document.querySelectorAll('input')[0].value === document.querySelectorAll('input')[1].value)
            document.querySelector('h1').textContent='Saved'">Save</button>""") {
        val page = com.nextrobotics.swinefarm.pages.common.LoginPage(it)
        assertFalse(page.changeScreen("Saved"))
        assertTrue(page.changeScreen("Change"))
        page.submitNewPassword(temporaryPassword(), "Save")
        assertTrue(page.changeScreen("Saved"))
    }

    private fun row(address: String) = """<tr><td><div>test</div><div>$address</div></td><td>Operator</td><td>—</td>
        <td><button onclick="document.querySelector('p').textContent='$address';document.querySelector('dialog').showModal()">
        <svg class="lucide-trash"></svg></button></td></tr>"""

    private fun checkTable(rows: String, target: String = email, test: (UserManagementPage) -> Unit) =
        withMarkup("""<main><div><div><h1>User Management</h1></div></div><p>untouched</p>
            <table><tbody>$rows</tbody></table><dialog>$target
            <button onclick="this.parentNode.close();document.querySelector('p').textContent+=' yes'">Yes</button>
            <button onclick="this.parentNode.close();document.querySelector('p').textContent+=' no'">No</button></dialog></main>""") {
            test(UserManagementPage(it))
        }

    private fun remove(view: UserManagementPage) = view.deleteConfirmed(email, "{email} Yes No", "Yes", "No")

    @Test
    fun reorderedRowsStillSelectExactEmail() {
        for (rows in listOf(row(email) + row(similar), row(similar) + row(email))) checkTable(rows) {
            assertTrue(remove(it))
            assertTrue(it.contentText().lines().contains("$email yes"))
        }
    }

    @Test
    fun filteredSimilarAndDuplicateRowsStayUntouched() {
        for (rows in listOf("", row(similar), row(email.uppercase()), row(email) + row(email))) checkTable(rows) {
            assertFalse(remove(it))
            assertTrue("untouched" in it.contentText())
        }
    }

    @Test
    fun wrongDialogIsCancelled() = checkTable(row(email), similar) {
        assertFalse(remove(it))
        assertTrue("$email no" in it.contentText())
    }

    @Test
    fun ownershipRejectsExistingAdminAndChangedIds() {
        val owned = CreatedUsers()
        val record = Account(setOf(email), null, "Operator", email, id = "1")
        assertThrows(AssertionError::class.java) { owned.before(email, listOf(record), 1) }
        assertThrows(org.opentest4j.TestAbortedException::class.java) { owned.record(email, listOf(record), 1) }
        owned.before(email, emptyList(), 1)
        assertThrows(org.opentest4j.TestAbortedException::class.java) {
            owned.record(email, listOf(record.copy(role = "System Admin")), 1)
        }
        owned.before(email, emptyList(), 1)
        owned.record(email, listOf(record), 1)
        assertThrows(AssertionError::class.java) { owned.checkedId(email, listOf(record.copy(id = "2")), 1) }
        assertEquals(12, Permission.entries.size)
        assertEquals(listOf(true, false, false, false), Permission.DELETE_ACCOUNTS.allowed)
    }
}
