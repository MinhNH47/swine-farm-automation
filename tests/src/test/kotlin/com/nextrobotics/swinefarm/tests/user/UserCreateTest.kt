package com.nextrobotics.swinefarm.tests.user

import com.nextrobotics.swinefarm.data.fixture.AccountFormData
import com.nextrobotics.swinefarm.pages.user.UserFormPage.Field
import com.nextrobotics.swinefarm.pages.user.UserManagementPage
import com.nextrobotics.swinefarm.tests.support.temporaryPassword
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull

/**
 * Hộp thêm người dùng khi bấm tạo hoặc hủy. TCUSER_014 để lại 1 tài khoản, 015 để lại 2, 016 để lại 1 cho tới lúc dev gỡ;
 * 013 và 017 không tạo tài khoản nào nếu web chạy đúng.
 */
@Tag("TCUSER")
class UserCreateTest : AccountTestSupport() {

    /**
     * Email trùng lấy từ một tài khoản Operator dùng riêng, không phải tài khoản Operator dùng chung của automation: web lỡ nhận thì
     * có hai tài khoản cùng email đó. Lớp phủ của hộp che sidebar nên câu báo ở chế độ VI được kiểm sau bước 5, khi mở lại hộp với cùng dữ liệu.
     */
    @Test
    @Tag("TCUSER_013") @Tag("NegativeCase")
    @DisplayName("TCUSER_013 Email đã có tài khoản thì báo dưới ô và không tạo, kể cả viết HOA hoặc có khoảng trắng đầu")
    fun TCUSER_013() {
        requireAccountRun()
        dedicatedUser(DUPLICATE_USER, 1)
        openUsers()
        val email = dedicatedOperator(DUPLICATE_USER, userDirectory(), 1).email ?: blocked(1, "API không trả email của $DUPLICATE_USER")
        track("họ tên $DUPLICATE_NAME (trùng email với $DUPLICATE_USER)") { it.fullName == DUPLICATE_NAME }
        openAddDialog(1)
        fillForm(DUPLICATE_NAME, email, temporaryPassword(), 1)
        independently(
            {
                val notes = refuseEach(Field.EMAIL, 2, linkedMapOf(
                    "email đã có tài khoản" to email,
                    "email đã có tài khoản, viết HOA (bước 3)" to email.uppercase(),
                    "email đã có tài khoản, có khoảng trắng đầu (bước 4)" to " $email",
                ))
                assertEquals(1, notes.distinct().size, "Bước 3–4: báo trùng như bước 2")
                assertDevText("SF_TCUSER_EN_DUPLICATE", notes.distinct(), 2, "chữ EN báo email trùng")
            },
            { if (dialog.isOpen()) cancelDialog(5) },
            {
                assertEquals(1, allAccounts().count { it.matches(email) }, "Bước 2: web đã tạo tài khoản trùng email nên không thử tiếp ở chế độ VI")
                changeLanguage(VI, UserManagementPage.TITLE_VI, 2)
                openAddDialog(2)
                fillForm(DUPLICATE_NAME, email, temporaryPassword(), 2, GROUPS_VI.last())
                assertRefused(Field.EMAIL, 2, "email đã có tài khoản, chế độ VI")
                assertEquals("Đã có người dùng với email này.", form.note(Field.EMAIL), "Bước 2: chữ VI báo email trùng")
            },
            {
                val accounts = allAccounts()
                assertAll(
                    { assertEquals(1, accounts.count { it.matches(email) }, "Bước 6: số tài khoản có email của $DUPLICATE_USER") },
                    { assertEquals(0, accounts.count { it.fullName == DUPLICATE_NAME }, "Bước 6: số tài khoản họ tên $DUPLICATE_NAME") },
                )
            },
            ::finishWithBlockers,
        )
    }

    @Test
    @Tag("TCUSER_014") @Tag("NegativeCase")
    @DisplayName("TCUSER_014 Xác minh ô email theo quy tắc chuẩn Gmail: phần trước @ dài 6–30 ký tự, chỉ a–z, 0–9 và dấu chấm, không có 2 dấu chấm liền, không bắt đầu hoặc kết thúc bằng dấu chấm; email chữ HOA hợp lệ được tạo và đổi về chữ thường.")
    fun TCUSER_014() {
        requireAccountRun()
        openUsers()
        val email = "tcup$caseId@cpf.co.th"
        val password = temporaryPassword()
        track("họ tên $UPPER_NAME, email $email") { it.fullName == UPPER_NAME || it.matches(email) }
        openAddDialog(1)
        fillForm(UPPER_NAME, "", password, 1)
        independently(
            {
                val notes = refuseEach(Field.EMAIL, 2, AccountFormData.INVALID_EMAILS)
                assertDevText("SF_TCUSER_EN_EMAIL_ERROR", notes.distinct(), 2, "chữ EN báo email sai định dạng")
            },
            {
                create(UPPER_NAME, email.uppercase(), password, 3)
                assertAll(
                    { assertEquals(email, rowOf(email)?.email, "Bước 4: email ở bảng là chữ thường toàn bộ") },
                    { assertEquals(email, apiAccount(email)?.email, "Bước 5: email trong API là chữ thường toàn bộ") },
                )
            },
            { removeCreated(6) },
            ::finishWithBlockers,
        )
    }

    /** Lớp phủ của hộp che sidebar nên bước 3 đóng hộp, bấm VI rồi mở lại hộp và nhập lại dữ liệu. */
    @Test
    @Tag("TCUSER_015") @Tag("NegativeCase")
    @DisplayName("TCUSER_015 Xác minh ô mật khẩu theo quy tắc: dài 8 đến 32 ký tự, có đủ chữ cái không dấu, chữ số và ký hiệu, không bắt đầu hoặc kết thúc bằng khoảng trắng; thiếu 1 trong 3 loại ký tự thì không tạo được, kể cả khi gọi thẳng API.")
    fun TCUSER_015() {
        requireAccountRun()
        openUsers()
        val (shortest, longest, byApi) = listOf("tcpass", "tcpasx", "tcpasy").map { "$it$caseId@cpf.co.th" }
        track("họ tên $PASSWORD_NAME, email $shortest, $longest, $byApi") { account ->
            account.fullName == PASSWORD_NAME || listOf(shortest, longest, byApi).any(account::matches)
        }
        openAddDialog(1)
        fillForm(PASSWORD_NAME, shortest, "", 1)
        independently(
            {
                val notes = refuseEach(Field.PASSWORD, 2, AccountFormData.INVALID_PASSWORDS)
                assertDevText("SF_TCUSER_EN_PASSWORD_ERRORS", notes, 2, "chữ EN báo lỗi của từng mật khẩu sai")
            },
            {
                if (dialog.isOpen()) cancelDialog(3)
                assertEquals(0, allAccounts().count { it.matches(shortest) }, "Bước 3: web đã tạo tài khoản với mật khẩu sai nên không thử tiếp ở chế độ VI")
                changeLanguage(VI, UserManagementPage.TITLE_VI, 3)
                openAddDialog(3)
                fillForm(PASSWORD_NAME, shortest, AccountFormData.SHORT_PASSWORD, 3, GROUPS_VI.last())
                assertRefused(Field.PASSWORD, 3, "mật khẩu có 7 ký tự")
                assertEquals("Mật khẩu phải dài 8–32 ký tự.", form.note(Field.PASSWORD), "Bước 3: chữ VI báo sai độ dài")
            },
            { create(PASSWORD_NAME, shortest, validPassword(8), 4, GROUPS_VI.last()) },
            { create(PASSWORD_NAME, longest, validPassword(32), 5, GROUPS_VI.last()) },
            { assertApiRefusesLettersOnly(byApi) },
            { removeCreated(7) },
            ::finishWithBlockers,
        )
    }

    private fun assertApiRefusesLettersOnly(email: String) {
        val result = createByApi(email, AccountFormData.LETTERS_ONLY, tokenOf(), 6)
        assertAll(
            { assertTrue(result.status in 400..499, "Bước 6: API phải từ chối mật khẩu chỉ có chữ cái, đang trả ${result.status}") },
            { assertDevText("SF_TCUSER_PASSWORD_STATUS", listOf(result.status.toString()), 6, "mã API từ chối mật khẩu sai quy tắc") },
            { assertEquals(0, allAccounts().count { it.matches(email) }, "Bước 6: API không tạo tài khoản") },
        )
    }

    /** Mật khẩu đúng quy tắc dài đúng [length] ký tự, gồm chữ, số, ký hiệu; sinh lúc chạy. */
    private fun validPassword(length: Int): String = (temporaryPassword() + temporaryPassword()).take(length)

    @Test
    @Tag("TCUSER_016") @Tag("E2ECase")
    @DisplayName("TCUSER_016 Xác minh tạo người dùng hợp lệ: hộp đóng, tài khoản mới hiện trong bảng với đăng nhập cuối \"—\", box Total Users và số ở tab tăng 1, tài khoản mới đăng nhập được.")
    fun TCUSER_016() {
        requireAccountRun()
        openUsers()
        val account = newAccount()
        val total = totalUsers(1)
        val tab = users.userTabCount()
        val document = users.documentIdentity()
        track(account.email)
        create(account.name, account.email, account.password, 2)
        independently(
            {
                users.waitUntil { totalUsers(3) == total + 1 && users.userTabCount() == total + 1 }
                val row = rowOf(account.email)
                assertAll(
                    { assertEquals(total, tab, "Bước 1: số ở tab bằng Total Users") },
                    { assertEquals(listOf(account.name, OPERATOR, NEVER), listOf(row?.name, row?.group, row?.lastLogin), "Bước 3: họ tên, nhóm, đăng nhập cuối") },
                    { assertEquals(total + 1, totalUsers(3), "Bước 3: Total Users tăng 1") },
                    { assertEquals(total + 1, users.userTabCount(), "Bước 3: số ở tab tăng 1") },
                    { assertEquals(document, users.documentIdentity(), "Bước 3: trang không tải lại") },
                )
            },
            {
                val created = apiAccount(account.email)
                assertNotNull(created, "Bước 4: API có tài khoản vừa tạo")
                assertAll(
                    { assertEquals(OPERATOR, created.role, "Bước 4: nhóm trong API") },
                    { assertTrue(created.reportsLastLogin && created.lastLogin == null, "Bước 4: lastLogin là null") },
                )
            },
            { val first = firstLogin(account.credentials, 5)
                try {
                    assertPasswordChangeAsked(first, 5)
                } finally {
                    first.window.closeIsolatedWindow()
                } },
            { removeCreated(6) },
        )
    }

    @Test
    @Tag("TCUSER_017") @Tag("HappyCase")
    @DisplayName("TCUSER_017 Bấm hủy hoặc X ở hộp thêm người dùng thì đóng hộp, không tạo tài khoản")
    fun TCUSER_017() {
        openUsers()
        val account = newAccount()
        val total = totalUsers(1)
        track(account.email)
        listOf(2 to { dialog.cancel() }, 3 to { form.close() }).forEach { (step, close) ->
            openAddDialog(step)
            fillForm(account.name, account.email, account.password, step)
            close()
            assertDialogClosed(step)
            waitForQuietNetwork(users)
            assertAll(
                { assertTrue(rowOf(account.email) == null, "Bước $step: bảng không có dòng mới") },
                { assertEquals(total, totalUsers(step), "Bước $step: Total Users không đổi") },
            )
        }
        assertEquals(0, allAccounts().count { it.matches(account.email) }, "Bước 4: API không có email vừa nhập")
    }

    private fun totalUsers(step: Int): Int {
        val total = users.metrics().firstOrNull()?.value
        assertNotNull(total, "Bước $step: đọc được số ở box Total Users")
        return total
    }

    private companion object {
        const val DUPLICATE_USER = "SF_TCUSER_DUPLICATE_USER"
        const val DUPLICATE_NAME = "TC Dup"
        const val UPPER_NAME = "TC Upper"
        const val PASSWORD_NAME = "TC Pass"
    }
}
