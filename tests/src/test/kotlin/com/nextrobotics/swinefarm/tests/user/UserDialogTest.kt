package com.nextrobotics.swinefarm.tests.user

import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.pages.user.UserFormPage.Field
import com.nextrobotics.swinefarm.pages.user.UserManagementPage
import com.nextrobotics.swinefarm.pages.user.UserManagementPage.Action
import com.nextrobotics.swinefarm.tests.support.below
import com.nextrobotics.swinefarm.tests.support.leftOf
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull

/** Hộp xem, thêm, xóa người dùng. Không TC nào trong class này tạo, sửa hay xóa tài khoản. */
@Tag("TCUSER")
class UserDialogTest : UserTestSupport() {

    @Test
    @Tag("TCUSER_009") @Tag("HappyCase")
    @DisplayName("TCUSER_009 Icon Xem mở hộp thông tin chỉ đọc, khớp API")
    fun TCUSER_009() {
        openUsers()
        val pigpro = emailOf(Role.PIGPRO)
        openAction(pigpro, Action.VIEW, 1)
        val opened = form.text()
        val account = accountOf(Role.PIGPRO)
        val name = account.fullName
        assertNotNull(name, "Bước 4: API trả họ tên")
        assertAll(
            { assertModal(1) },
            { assertEquals(0, form.inputCount(), "Bước 2: không có ô nhập") },
            { assertTrue(form.footerTexts().none { SAVE.containsMatchIn(it) }, "Bước 2: không có nút lưu") },
            { assertViewLabels(opened) },
            {
                form.typeOver(name, "X")
                assertTrue(opened == form.text(), "Bước 3: gõ X không đổi giá trị")
            },
            {
                // Họ tên và nhóm có thể trùng chữ (đều là "Pigpro") nên đếm đủ số lần xuất hiện.
                val expected = listOf(name, pigpro, account.role.orEmpty(), displayedLogin(account.lastLogin))
                expected.forEachIndexed { index, value ->
                    assertTrue(value.isNotEmpty() && opened.split(value).size - 1 >= expected.count { value in it },
                        "Bước 4: ${VIEW_FIELDS[index]} trong hộp khớp API")
                }
            },
        )
        form.close()
        assertDialogClosed(5)
        finishWithBlockers()
    }

    @Test
    @Tag("TCUSER_010") @Tag("HappyCase")
    @DisplayName("TCUSER_010 Hộp thêm người dùng: 4 ô 2 cột, gợi ý, mật khẩu che ký tự, 2 nút")
    fun TCUSER_010() {
        openUsers()
        openAddDialog(1)
        val boxes = Field.entries.associateWith(form::box)
        val hints = listOf(Field.EMAIL, Field.PASSWORD).map(form::note)
        val buttons = form.footerTexts()
        form.fill(Field.PASSWORD, TYPED_PASSWORD)
        assertAll(
            { assertModal(1) },
            { assertTrue(form.hasCloseButton(), "Bước 1: có nút X") },
            { assertDevText(EN_ADD_TITLE, listOf(form.title()), 1, "tiêu đề EN") },
            { assertEquals(4, form.fieldCount(), "Bước 2: đúng 4 ô") },
            { assertTrue(Field.entries.all { form.label(it).endsWith("*") }, "Bước 2: 4 nhãn có dấu *") },
            { assertDevText(EN_ADD_LABELS, Field.entries.map(form::label), 2, "nhãn EN 4 ô") },
            { assertTrue(leftOf(boxes[Field.NAME], boxes[Field.EMAIL]) && leftOf(boxes[Field.GROUP], boxes[Field.PASSWORD]), "Bước 2: xếp 2 cột") },
            { assertTrue(below(boxes[Field.GROUP], boxes[Field.NAME]), "Bước 2: nhóm quyền ở hàng dưới") },
            { assertTrue(hints.all { it.isNotEmpty() }, "Bước 2: có gợi ý dưới ô email và mật khẩu") },
            { assertDevText(EN_ADD_HINTS, hints, 2, "gợi ý EN email (gồm ý chữ thường toàn bộ) và mật khẩu") },
            { assertFalse(form.hasPasswordReveal(), "Bước 2: không có nút hiện mật khẩu") },
            { assertEquals(1, form.passwordInputCount(), "Bước 2: không có ô nhập lại mật khẩu") },
            { assertEquals("password", form.passwordType(), "Bước 3: type của ô mật khẩu") },
            { assertEquals(2, buttons.size, "Bước 4: nút hủy và nút tạo") },
            { assertColor(BLUE, form.submitBackground(), "Bước 4: nền nút tạo") },
            { assertDevText(EN_ADD_BUTTONS, buttons, 4, "chữ EN 2 nút") },
        )
        cancelDialog(4)
        finishWithBlockers()
    }

    /** Lớp phủ của hộp che sidebar nên bước 4 đóng hộp, bấm VI rồi mở lại hộp. */
    @Test
    @Tag("TCUSER_011") @Tag("SecurityPermissionCase")
    @DisplayName("TCUSER_011 Ô nhóm quyền chỉ có nhóm được quản lý theo từng tài khoản đăng nhập")
    fun TCUSER_011() {
        listOf(Role.SYSTEM_ADMIN, Role.FARM_MANAGER, Role.PIGPRO).forEach(::credentialsOf)
        openUsers()
        openAddDialog(1)
        assertGroups(listOf(0, 1, 2, 3), GROUPS_EN, 1)
        form.chooseGroup(PIGPRO)
        val checked = form.openGroups().filter { it.checked }
        assertAll(
            { assertEquals(1, checked.size, "Bước 2: đúng 1 dòng có dấu ✓") },
            { assertTrue(checked.all { PIGPRO in it.text }, "Bước 2: dấu ✓ ở dòng Pigpro") },
        )
        form.closeGroups()
        cancelDialog(3)

        signOut(3)
        openUsers(Role.FARM_MANAGER, 3)
        openAddDialog(3)
        assertGroups(listOf(2, 3), GROUPS_EN, 3)
        form.closeGroups()
        cancelDialog(4)
        changeLanguage(VI, UserManagementPage.TITLE_VI, 4)
        openAddDialog(4)
        assertAll(
            { assertEquals("Chỉ hiện các nhóm thấp hơn cấp của bạn (Quản lý trại).", form.note(Field.GROUP), "Bước 4: gợi ý dưới ô nhóm quyền") },
            { assertGroups(listOf(2, 3), GROUPS_VI, 4, "Cấp") },
        )
        form.closeGroups()
        cancelDialog(5)

        signOut(5)
        openUsers(Role.PIGPRO, 5, UserManagementPage.TITLE_VI)
        openAddDialog(5)
        assertGroups(listOf(3), GROUPS_VI, 5, "Cấp")
        form.closeGroups()
        cancelDialog(5)
    }

    /** Lớp phủ của hộp che sidebar nên bước 5 đóng hộp, bấm VI, mở lại hộp và bấm tạo với cùng dữ liệu. */
    @Test
    @Tag("TCUSER_012") @Tag("NegativeCase")
    @DisplayName("TCUSER_012 Bấm tạo khi còn ô trống thì báo lỗi từng ô, giữ giá trị đã nhập, không tạo tài khoản")
    fun TCUSER_012() {
        val name = "TC Empty $runId"
        openUsers(Role.FARM_MANAGER)
        val before = allAccounts().size
        openAddDialog(1)
        form.submit()
        form.waitUntil { form.style(Field.EMAIL).border.matches(ERROR_BORDER) }
        assertTrue(dialog.isOpen(), "Bước 2: hộp không đóng")
        assertAll(
            { Field.entries.forEach { assertInvalid(it, 2) } },
            { assertDevText(EN_REQUIRED, Field.entries.map(form::note), 2, "chữ lỗi EN dưới 4 ô") },
            { assertColor("#FEF2F2", form.style(Field.EMAIL).background, "Bước 3: nền ô email lỗi") },
            { assertColor(RED, form.noteColor(Field.EMAIL), "Bước 3: chữ lỗi ô email") },
        )
        form.fill(Field.NAME, name)
        form.submit()
        form.waitUntil { !form.style(Field.NAME).border.matches(ERROR_BORDER) }
        assertTrue(dialog.isOpen(), "Bước 4: hộp không đóng")
        assertAll(
            { assertEquals(name, form.value(Field.NAME), "Bước 4: giữ họ và tên") },
            { assertFalse(form.style(Field.NAME).border.matches(ERROR_BORDER), "Bước 4: ô họ và tên hết lỗi") },
            { assertEquals("", form.note(Field.NAME), "Bước 4: ô họ và tên hết chữ lỗi") },
            { (Field.entries - Field.NAME).forEach { assertInvalid(it, 4) } },
            { assertEquals(before, allAccounts().size, "Bước 4: không tạo tài khoản") },
        )
        cancelDialog(5)
        changeLanguage(VI, UserManagementPage.TITLE_VI, 5)
        openAddDialog(5)
        form.fill(Field.NAME, name)
        form.submit()
        assertTrue(form.waitUntil { form.style(Field.GROUP).border.matches(ERROR_BORDER) }, "Bước 5: ô nhóm quyền báo lỗi")
        val groupError = form.note(Field.GROUP)
        cancelDialog(6)
        assertAll(
            { assertEquals("Trường này là bắt buộc. Chọn Pigpro hoặc Nhân viên vận hành.", groupError, "Bước 5: chữ lỗi ô nhóm quyền") },
            { assertTrue(users.rows().none { it.name == name }, "Bước 6: bảng không có tài khoản \"$name\"") },
            { assertTrue(allAccounts().none { it.fullName == name }, "Bước 6: API không có tài khoản \"$name\"") },
        )
        finishWithBlockers()
    }

    /** Không bấm Delete: dòng Operator là tài khoản test dùng chung. */
    @Test
    @Tag("TCUSER_019") @Tag("HappyCase")
    @DisplayName("TCUSER_019 Hộp xác nhận xóa: nội dung, bấm ra ngoài không đóng, Esc và Cancel giữ tài khoản")
    fun TCUSER_019() {
        openUsers()
        val account = accountOf(Role.OPERATOR)
        val email = emailOf(Role.OPERATOR)
        openAction(email, Action.DELETE, 1)
        val content = dialog.content().joinToString("\n")
        assertAll(
            { assertModal(1) },
            { assertTrue(content.startsWith("Delete this user?"), "Bước 2: tiêu đề") },
            { assertTrue("This user will lose access immediately. This cannot be undone." in content, "Bước 2: câu mô tả") },
            { assertTrue("${account.fullName} ($email)" in content, "Bước 2: dòng họ tên (email)") },
            { assertTrue(account.role.orEmpty() in content.substringAfter("($email)"), "Bước 2: nhãn nhóm Operator") },
            { assertTrue(dialog.cancelHasBorder(), "Bước 2: nút Cancel có viền") },
            { assertTrue(leftOf(dialog.cancelBox(), dialog.actionBox(DELETE_EN)), "Bước 2: Cancel bên trái Delete") },
            { assertFalse(dialog.tryCloseButton(), "Bước 2: không có nút X") },
            { assertColor(RED, dialog.actionBackground(DELETE_EN), "Bước 3: nền nút Delete") },
        )
        dialog.clickBackdrop()
        assertFalse(dialog.waitUntil(BACKDROP_WINDOW) { !dialog.isOpen() }, "Bước 4: bấm ra ngoài không đóng hộp")
        users.pressEscape()
        assertDialogClosed(5)
        assertKept(email, 5)
        openAction(email, Action.DELETE, 6)
        cancelDialog(6)
        assertKept(email, 6)
    }

    private fun assertViewLabels(shown: String) {
        val labels = EnvConfig.optional(EN_VIEW_LABELS)
        if (labels == null) block("Bước 2 cần dev xác nhận $EN_VIEW_LABELS (nhãn họ tên, email, nhóm quyền, đăng nhập cuối)")
        else assertEquals(emptyList<String>(), labels.split('|').map(String::trim).filterNot { it in shown }, "Bước 2: nhãn thiếu trong hộp xem")
    }

    private fun assertKept(email: String, step: Int) = assertAll(
        { assertTrue(users.rows().any { it.email.equals(email, ignoreCase = true) }, "Bước $step: bảng còn tài khoản") },
        { assertTrue(allAccounts().any { it.email.equals(email, ignoreCase = true) }, "Bước $step: API còn tài khoản") },
    )

    private fun assertInvalid(field: Field, step: Int) = assertAll(
        { assertColor(ERROR_BORDER, form.style(field).border, "Bước $step: viền ô ${field.name}") },
        { assertTrue(form.note(field).isNotEmpty(), "Bước $step: chữ lỗi dưới ô ${field.name}") },
    )

    /** Các dòng là nhóm ở vị trí [levels] trong [names], mỗi dòng kèm cấp (vị trí + 1). */
    private fun assertGroups(levels: List<Int>, names: List<String>, step: Int, levelWord: String = "Level") {
        val options = form.openGroups()
        assertEquals(levels.size, options.size, "Bước $step: số nhóm trong ô")
        levels.zip(options).forEach { (level, option) ->
            assertTrue(names[level] in option.text && "$levelWord ${level + 1}" in option.text,
                "Bước $step: dòng ${names[level]} kèm cấp ${level + 1}, đang hiện \"${option.text}\"")
        }
    }

    /** `yyyy-MM-dd HH:mm` của API thành `dd/mm/yyyy hh:mm` theo TCUSER_006; null thành "—". */
    private fun displayedLogin(lastLogin: String?): String {
        if (lastLogin == null) return "—"
        val match = API_TIME.find(lastLogin)
        assertNotNull(match, "Bước 4: chưa nhận diện được dạng lastLogin của API")
        val (year, month, day, time) = match.destructured
        return "$day/$month/$year $time"
    }

    private companion object {
        const val ERROR_BORDER = "#FF6467"
        const val DELETE_EN = "Delete"
        const val BACKDROP_WINDOW = 1_000L

        /** Chuỗi gõ thử theo Data input của TCUSER_010, không phải mật khẩu của tài khoản nào. */
        const val TYPED_PASSWORD = "Test@1234"
        const val EN_VIEW_LABELS = "SF_TCUSER_EN_VIEW_LABELS"
        const val EN_ADD_TITLE = "SF_TCUSER_EN_ADD_TITLE"
        const val EN_ADD_LABELS = "SF_TCUSER_EN_ADD_LABELS"
        const val EN_ADD_HINTS = "SF_TCUSER_EN_ADD_HINTS"
        const val EN_ADD_BUTTONS = "SF_TCUSER_EN_ADD_BUTTONS"
        const val EN_REQUIRED = "SF_TCUSER_EN_REQUIRED"
        val VIEW_FIELDS = listOf("họ tên", "email", "nhóm", "đăng nhập cuối")
        val SAVE = Regex("""\b(save|update|create)\b""", RegexOption.IGNORE_CASE)
        val API_TIME = Regex("""^(\d{4})-(\d{2})-(\d{2})[ T](\d{2}:\d{2})""")
    }
}
