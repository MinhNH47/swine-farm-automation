package com.nextrobotics.swinefarm.tests.user

import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.pages.common.NavBarPage
import com.nextrobotics.swinefarm.pages.user.UserFormPage.Field
import com.nextrobotics.swinefarm.pages.user.UserManagementPage
import com.nextrobotics.swinefarm.pages.user.UserManagementPage.Action
import com.nextrobotics.swinefarm.pages.user.UserManagementPage.Filter
import com.nextrobotics.swinefarm.pages.user.UserManagementPage.UserRow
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
import org.junit.jupiter.api.function.Executable

@Tag("TCUSER")
class UserListTest : UserTestSupport() {

    @Test
    @Tag("TCUSER_001") @Tag("HappyCase")
    @DisplayName("TCUSER_001 Bố cục User Management ở chế độ EN: đầu trang, 2 tab, 2 box, thanh lọc không có ô trạng thái, khung nhóm, bảng 4 cột")
    fun TCUSER_001() {
        openUsers()
        val own = emailOf(Role.SYSTEM_ADMIN)
        val tabs = users.tabs()
        val metrics = users.metrics()
        val filters = users.filterBoxes()
        val headers = users.headers()
        val total = metrics.getOrNull(0)
        val active = metrics.getOrNull(1)
        assertEquals(2, tabs.size, "Bước 2: đúng 2 tab")
        assertAll(
            { assertTrue(navBar.waitUntil { navBar.menuBackground(UserManagementPage.TITLE_EN).matches(BLUE) }, "Bước 1: nền mục sidebar đang chọn") },
            { assertEquals(SUBTITLE_EN, users.subtitle(), "Bước 2: phụ đề") },
            { assertEquals(UserManagementPage.ADD_EN, users.addText(), "Bước 2: nút chính có icon +") },
            { assertTrue(leftOf(users.titleBox(), users.addBox()), "Bước 2: nút Add User ở bên phải tiêu đề") },
            { assertNotNull(users.userTabCount(), "Bước 2: tab người dùng kèm số") },
            { assertDevText(EN_TABS, tabs.map { it.text.replace(TAB_COUNT, "") }, 2, "chữ EN 2 tab") },
            { assertColor(BLUE, tabs[0].color, "Bước 3: chữ tab đang chọn") },
            { assertColor(BLUE, tabs[0].underline, "Bước 3: gạch dưới tab đang chọn") },
            { assertColor(GRAY, tabs[1].color, "Bước 3: chữ tab còn lại") },
            { assertEquals(listOf("Total Users", "Active"), metrics.map { it.label }, "Bước 4: đúng 2 box, không có box tài khoản đã khóa") },
            { assertTrue(metrics.all { it.hasUserIcon && it.value != null }, "Bước 4: mỗi box có icon người và số") },
            { assertColor(BLUE, total?.color, "Bước 5: số Total Users") },
            { assertColor(LIGHT_BLUE, total?.iconBackground, "Bước 5: nền icon Total Users") },
            { assertColor(GREEN, active?.color, "Bước 5: số Active") },
            { assertColor("#F0FDF4", active?.iconBackground, "Bước 5: nền icon Active") },
            { assertTrue(users.hasSearchIcon(), "Bước 6: ô tìm có icon kính lúp") },
            { assertTrue(filters.zipWithNext().all { (left, right) -> leftOf(left, right) }, "Bước 6: ô tìm, nhóm quyền, đặt lại cùng hàng") },
            { assertFalse(users.hasFilter(Filter.STATUS), "Bước 6: không có ô lọc trạng thái") },
            { assertTrue(below(users.infoBox(), filters.first()), "Bước 6: khung thông tin nằm dưới thanh lọc") },
            { assertColor(LIGHT_BLUE, users.infoStyle().background, "Bước 6: nền khung thông tin") },
            { assertTrue(SYSTEM_ADMIN in users.infoBoldTexts(), "Bước 6: tên nhóm System Admin chữ đậm") },
            { assertInfoNames(GROUPS_EN, 6) },
            { assertDevText(EN_ADMIN_INFO, listOf(users.infoText()), 6, "chữ EN khung System Admin") },
            { assertEquals(4, headers.size, "Bước 7: đúng 4 cột") },
            { assertFalse(headers.any { it.contains("status", ignoreCase = true) }, "Bước 7: không có cột trạng thái") },
            { assertDevText(EN_HEADERS, headers, 7, "tiêu đề EN 4 cột") },
            { assertDevText(EN_OWN, listOf(assertOwnRow(own, 7)), 7, "nhãn EN dòng của mình") },
        )
        finishWithBlockers()
    }

    @Test
    @Tag("TCUSER_002") @Tag("HappyCase")
    @DisplayName("TCUSER_002 Chữ tiếng Việt của trang, hộp thêm và tab nhóm quyền; không dòng nào có icon xóa, khóa")
    fun TCUSER_002() {
        openUsers()
        val own = emailOf(Role.SYSTEM_ADMIN)
        val names = users.rows().flatMap { listOf(it.name, it.email) }
        val englishLines = users.contentLines()
        changeLanguageOffline(VI, UserManagementPage.TITLE_VI, 1)
        val rows = users.rows()
        assertAll(
            { assertEquals("Quản lý người dùng và nhóm quyền (System Admin → Quản lý trại → Pigpro → Nhân viên vận hành)", users.subtitle(), "Bước 2: phụ đề") },
            { assertEquals(UserManagementPage.ADD_VI, users.addText(), "Bước 2: nút thêm") },
            { assertEquals(listOf("Người dùng (${rows.size})", "Nhóm quyền"), users.tabs().map { it.text }, "Bước 2: 2 tab") },
            { assertEquals(listOf("Tổng người dùng", "Hoạt động"), users.metrics().map { it.label }, "Bước 2: đúng 2 box, không có box \"Đã khoá\"") },
            { assertEquals("Tìm theo tên hoặc email...", users.searchPlaceholder()?.withThreeDots(), "Bước 2: ô tìm") },
            { assertEquals("Tất cả nhóm quyền", users.selectedFilter(Filter.GROUP), "Bước 2: ô lọc nhóm quyền") },
            { verifyStatusFilterVi() },
            { assertEquals("Đặt lại", users.resetText(), "Bước 2: nút đặt lại") },
            { assertInfoNames(GROUPS_VI, 3) },
            { assertDevText(VI_ADMIN_INFO, listOf(users.infoText()), 3, "chữ VI khung System Admin") },
            { assertEquals(listOf("NGƯỜI DÙNG", "NHÓM QUYỀN", "ĐĂNG NHẬP CUỐI", "THAO TÁC"), users.headers(), "Bước 3: tiêu đề cột") },
            { assertEquals("Bạn", assertOwnRow(own, 3), "Bước 3: nhãn dòng của mình") },
            { assertEquals("Hiển thị ${rows.size} người dùng", users.shownText(), "Bước 3: dòng số người dùng") },
            { verifyAddDialogVi() },
            { assertNoRemovalControls(5) },
            { assertEquals(GROUPS_VI.toSet(), rows.map { it.group }.toSet(), "Bước 7: tên nhóm trong bảng ở chế độ VI") },
            { assertEquals(GROUPS_VI, users.filterOptions(Filter.GROUP).drop(1), "Bước 7: tên nhóm trong ô lọc ở chế độ VI") },
            {
                val vietnameseLines = users.contentLines()
                openGroupsTab(6)
                val vietnameseGroupLines = users.contentLines()
                assertAll(
                    { verifyGroupsTabVi() },
                    { assertEquals(GROUPS_VI, groups.columns().map { it.name }, "Bước 7: tên nhóm ở đầu cột bảng quyền") },
                    {
                        changeLanguageOffline(EN, UserManagementPage.TITLE_EN, 7)
                        val englishGroupLines = users.contentLines()
                        changeLanguageOffline(VI, UserManagementPage.TITLE_VI, 7)
                        val leaked = (vietnameseLines intersect englishLines) + (vietnameseGroupLines intersect englishGroupLines)
                        assertEquals(emptySet<String>(), leaked - names.toSet() - setOf(SYSTEM_ADMIN, PIGPRO), "Bước 7: chữ tiếng Anh còn lại ở chế độ VI")
                    },
                )
            },
        )
        finishWithBlockers()
    }

    /** TCUSER_002 còn liệt kê ô trạng thái, TCUSER_001 và 004 thì ghi không có ô này. Chưa chốt nên không tính là lỗi web khi ô không hiện. */
    private fun verifyStatusFilterVi() {
        if (users.hasFilter(Filter.STATUS)) assertEquals(ALL_STATUS_VI, users.selectedFilter(Filter.STATUS), "Bước 2: ô lọc trạng thái")
        else block("Bước 2: chờ chốt ô \"$ALL_STATUS_VI\", TCUSER_002 có còn TCUSER_001, 004 thì không")
    }

    private fun verifyAddDialogVi() {
        openAddDialog(4)
        try {
            assertAll(
                { assertEquals("Thêm người dùng mới", form.title(), "Bước 4: tiêu đề hộp") },
                { assertEquals(listOf("Họ và tên *", "Email *", "Nhóm quyền *", "Mật khẩu *"), Field.entries.map(form::label), "Bước 4: nhãn 4 ô") },
                { assertTrue(form.note(Field.EMAIL).startsWith("Email cũng là tên đăng nhập."), "Bước 4: gợi ý ô Email") },
                { assertDevText(VI_EMAIL_HINT, listOf(form.note(Field.EMAIL)), 4, "gợi ý tên đăng nhập viết chữ thường") },
                { assertEquals("Chọn nhóm quyền...", form.value(Field.GROUP).withThreeDots(), "Bước 4: ô nhóm quyền") },
                { assertEquals("8–32 ký tự: chữ Latin không dấu, chữ số và ký hiệu, không có khoảng trắng ở đầu/cuối.", form.note(Field.PASSWORD), "Bước 4: gợi ý mật khẩu") },
                { assertEquals(listOf("Hủy", "Tạo người dùng"), form.footerTexts(), "Bước 4: 2 nút") },
            )
        } finally {
            cancelDialog(5)
        }
    }

    private fun verifyGroupsTabVi() {
        val cards = groups.cards()
        assertAll(
            { assertEquals("Cấp nhóm quyền", groups.levelsTitle(), "Bước 6: dòng tiêu đề") },
            { assertEquals("cao → thấp · mỗi nhóm chỉ quản lý tài khoản thuộc nhóm cấp thấp hơn", groups.levelsNote(), "Bước 6: chú thích") },
            { assertEquals(GROUPS_VI, cards.map { it.name }, "Bước 6: tên 4 thẻ") },
            { assertEquals(listOf("Cấp 1 · cao nhất", "Cấp 2", "Cấp 3", "Cấp 4 · thấp nhất"), cards.map { it.level }, "Bước 6: cấp trên thẻ") },
            { assertEquals(CARD_DESCRIPTIONS_VI, cards.map { it.description }, "Bước 6: mô tả thẻ") },
            { assertTrue(cards.all { USER_COUNT_VI.matches(it.users) }, "Bước 6: mỗi thẻ ghi \"<N> người dùng\"") },
            { assertEquals(listOf("Cố định", "Sửa quyền", "Sửa quyền", "Sửa quyền"), cards.map { it.action }, "Bước 6: nút trên thẻ") },
            { assertEquals("Bảng quyền theo nhóm", groups.matrixHeading().firstOrNull(), "Bước 6: tiêu đề bảng quyền") },
            { assertEquals(listOf("Được phép", "Không được phép"), groups.legend(), "Bước 6: chú thích bảng") },
            { assertEquals("QUYỀN", groups.permissionHeader(), "Bước 6: cột quyền") },
        )
    }

    @Test
    @Tag("TCUSER_003") @Tag("HappyCase")
    @DisplayName("TCUSER_003 Số ở tab, 2 box và bảng khớp nhau, xếp theo cấp nhóm và khớp API; không có box tài khoản đã khóa")
    fun TCUSER_003() {
        openUsers()
        val tab = users.userTabCount()
        val metrics = users.metrics()
        val rows = users.rows()
        val total = metrics.getOrNull(0)?.value
        val active = metrics.getOrNull(1)?.value
        val accounts = allAccounts()
        assertAll(
            { assertEquals(2, metrics.size, "Bước 1: đúng 2 box, không có box tài khoản đã khóa") },
            { assertTrue(tab != null && total != null && active != null, "Bước 1: đọc được số ở tab và 2 box") },
            { assertEquals(tab, rows.size, "Bước 2: số dòng bằng số ở tab") },
            { assertEquals(rows.map { it.group }.sortedBy(GROUPS_EN::indexOf), rows.map { it.group }, "Bước 2: xếp theo cấp nhóm từ cao xuống thấp") },
            { assertEquals(GROUPS_EN.toSet(), rows.map { it.group }.toSet(), "Bước 2: có đủ 4 nhóm") },
            {
                val incomplete = accounts.count {
                    it.fullName.isNullOrBlank() || it.email.isNullOrBlank() || it.role !in GROUPS_EN || !it.reportsLastLogin || it.status.isNullOrBlank()
                }
                assertEquals(0, incomplete, "Bước 3: số tài khoản API thiếu họ tên, email, nhóm, lastLogin hoặc trạng thái")
            },
            { assertEquals(total, tab, "Bước 4: N = T") },
            { assertEquals(accounts.size, total, "Bước 4: T bằng số tài khoản API trả về") },
            { assertEquals(total, active, "Bước 4: A = T vì không có trạng thái khóa tài khoản") },
        )
    }

    @Test
    @Tag("TCUSER_004") @Tag("HappyCase")
    @DisplayName("TCUSER_004 Tìm theo họ tên, email, lọc nhóm quyền, lọc kết hợp và đặt lại; không có ô lọc trạng thái")
    fun TCUSER_004() {
        openUsers()
        val all = users.rows()
        val allGroups = users.selectedFilter(Filter.GROUP)
        val operator = emailOf(Role.OPERATOR)
        val fullName = accountOf(Role.PIGPRO).fullName
        assertNotNull(fullName, "Data input: họ tên tài khoản Pigpro")
        val namePart = fullName.take(3).lowercase()
        val emailPart = operator.substringBefore('@')
        assertEquals(all.size, users.shownCount(), "Bước 1: dòng hiển thị ghi N người dùng")

        // Ô tìm khớp cả họ tên lẫn email theo nhãn ô.
        fun matching(text: String) = all.filter { it.name.contains(text, ignoreCase = true) || it.email.contains(text, ignoreCase = true) }

        users.search(namePart)
        assertShown(matching(namePart), "Bước 2: tìm theo họ tên")
        users.search(emailPart)
        assertShown(matching(emailPart), "Bước 3: tìm theo email")
        assertTrue(users.rows().any { it.email.equals(operator, ignoreCase = true) }, "Bước 3: có dòng tài khoản Operator")
        users.search("")
        assertShown(all, "Bước 4: xóa ô tìm")
        assertEquals(GROUPS_EN, users.filterOptions(Filter.GROUP).drop(1), "Bước 4: đúng 4 nhóm ngoài lựa chọn tất cả")
        users.selectFilter(Filter.GROUP, PIGPRO)
        assertShown(all.filter { it.group == PIGPRO }, "Bước 5: lọc nhóm Pigpro")
        users.search(emailPart)
        assertShown(emptyList(), "Bước 6: Operator không thuộc nhóm Pigpro")
        users.resetFilters()
        assertShown(all, "Bước 7: đặt lại")
        assertAll(
            { assertTrue(users.searchValue().isEmpty(), "Bước 7: ô tìm trống") },
            { assertEquals(allGroups, users.selectedFilter(Filter.GROUP), "Bước 7: ô nhóm quyền về lựa chọn tất cả") },
            { assertFalse(users.hasFilter(Filter.STATUS), "Kịch bản: không có ô lọc trạng thái") },
        )
    }

    @Test
    @Tag("TCUSER_005") @Tag("HappyCase")
    @DisplayName("TCUSER_005 Khung thông tin ghi đúng nhóm đang đăng nhập và nhóm được quản lý, Operator không mở được trang")
    fun TCUSER_005() {
        Role.entries.forEach(::credentialsOf) // thiếu tài khoản thì Skip ngay, không gom vào assertAll
        openUsers()
        changeLanguage(VI, UserManagementPage.TITLE_VI, 1)
        val style = users.infoStyle()
        assertAll(
            { assertInfoNames(GROUPS_VI, 1) },
            { assertDevText(VI_ADMIN_INFO, listOf(users.infoText()), 1, "chữ VI khung System Admin") },
            { assertTrue(SYSTEM_ADMIN in users.infoBoldTexts(), "Bước 1: tên nhóm chữ đậm") },
            { assertColor(LIGHT_BLUE, style.background, "Bước 2: nền khung") },
            { assertColor("#BEDBFF", style.border, "Bước 2: viền khung") },
            { assertColor("#193CB8", style.color, "Bước 2: chữ khung") },
            {
                reopenAsVi(Role.FARM_MANAGER, 3)
                assertManagedInfo(GROUPS_VI.drop(1), VI_FM_INFO, 3)
            },
            {
                reopenAsVi(Role.PIGPRO, 4)
                assertManagedInfo(GROUPS_VI.drop(2), VI_PIGPRO_INFO, 4)
            },
            {
                signOut(5)
                loginAs(Role.OPERATOR)
                users.navigate(UserManagementPage.PATH)
                assertTrue(navBar.waitForSidebar(), "Bước 5: web tải xong sau khi mở /users")
                assertUsersClosed(users, "SF_TCUSER_VI_NO_ACCESS", 5)
            },
            {
                reopenAsVi(Role.PIGPRO, 6)
                changeLanguage(EN, UserManagementPage.TITLE_EN, 6)
                assertManagedInfo(GROUPS_EN.drop(2), EN_PIGPRO_INFO, 6)
            },
        )
        finishWithBlockers()
    }

    @Test
    @Tag("TCUSER_007") @Tag("SecurityPermissionCase")
    @DisplayName("TCUSER_007 Farm Manager chỉ sửa được dòng Pigpro, Operator, xem được mọi dòng; không dòng nào có icon Xóa")
    fun TCUSER_007() {
        openUsers(Role.FARM_MANAGER)
        val admin = emailOf(Role.SYSTEM_ADMIN)
        val own = emailOf(Role.FARM_MANAGER)
        val operator = accountOf(Role.OPERATOR)
        val operatorEmail = emailOf(Role.OPERATOR)
        val before = users.rows()
        assertTrue(before.any { it.group == SYSTEM_ADMIN }, "Bước 1: bảng có dòng System Admin")
        assertOwnRow(own, 2)
        assertAll(
            { assertAll(before.mapIndexed { index, row -> Executable { assertRowActions(row, index + 1) } }) },
            { assertNoRemovalControls(2, "Farm Manager") },
            {
                users.clickAction(admin, Action.EDIT)
                assertNoDialog(4, "icon Sửa dòng System Admin")
            },
            {
                users.clickAction(own, Action.EDIT)
                assertNoDialog(5, "icon Sửa dòng của mình")
            },
            {
                openAction(admin, Action.VIEW, 6)
                val inputs = form.inputCount()
                form.close()
                assertDialogClosed(7)
                assertEquals(0, inputs, "Bước 6: hộp xem chỉ đọc")
            },
            {
                openAction(operatorEmail, Action.EDIT, 7)
                val shown = listOf(Field.NAME, Field.EMAIL, Field.GROUP).map(form::value)
                cancelDialog(8)
                assertTrue(listOf(operator.fullName, operator.email, operator.role) == shown, "Bước 7: hộp sửa có đúng họ tên, email, nhóm của Operator")
            },
        )
        assertEquals(before, users.rows(), "Bước 8: bảng không đổi")
    }

    /** Farm Manager sửa được dòng Pigpro, Operator; dòng System Admin và Farm Manager, kể cả của mình, xám và không bấm được. */
    private fun assertRowActions(row: UserRow, number: Int) {
        val editable = row.group == PIGPRO || row.group == OPERATOR
        val edit = users.action(row.email, Action.EDIT)
        val view = users.action(row.email, Action.VIEW)
        val what = "dòng thứ $number (${row.group})"
        assertAll(
            { assertEquals(editable, edit?.enabled, "Bước 2: icon Sửa ở $what có bấm được không") },
            { assertColor(if (editable) GRAY else DISABLED_GRAY, edit?.color, "Bước 3: icon Sửa ở $what") },
            { assertTrue(view != null && view.enabled && !view.color.matches(DISABLED_GRAY), "Bước 2: icon Xem ở $what màu thường, bấm được") },
        )
    }

    private fun assertInfoNames(names: List<String>, step: Int) {
        val info = users.infoText()
        assertEquals(emptyList<String>(), names.filterNot { it in info }, "Bước $step: tên nhóm thiếu trong khung thông tin")
    }

    /** Khung của nhóm chỉ thêm, sửa tài khoản cấp dưới: có đủ [names] (nhóm của mình trước), không nhắc tới xóa, đúng chữ dev cung cấp. */
    private fun assertManagedInfo(names: List<String>, key: String, step: Int) = assertAll(
        { assertInfoNames(names, step) },
        { assertFalse(DELETE_WORD.containsMatchIn(users.infoText()), "Bước $step: khung thông tin không nhắc tới xóa") },
        { assertDevText(key, listOf(users.infoText()), step, "chữ khung ${names.first()}") },
    )

    /** Trả nhãn cạnh tên ở dòng của [email]; chỉ dòng này có nhãn. */
    private fun assertOwnRow(email: String, step: Int): String {
        val labelled = users.rows().filter { it.ownLabel != null }
        assertEquals(1, labelled.size, "Bước $step: đúng 1 dòng có nhãn của mình")
        assertTrue(labelled.single().email.equals(email, ignoreCase = true), "Bước $step: nhãn nằm ở dòng của tài khoản đang đăng nhập")
        return labelled.single().ownLabel.orEmpty()
    }

    private fun assertShown(expected: List<UserRow>, what: String) {
        users.waitUntil { users.rows() == expected && users.shownCount() == expected.size }
        assertAll(
            { assertEquals(expected, users.rows(), "$what, các dòng còn lại") },
            { assertEquals(expected.size, users.shownCount(), "$what, dòng hiển thị số người dùng") },
        )
    }

    /** Ngôn ngữ đã chọn giữ trong Local Storage nên phiên mới vẫn ở VI. */
    private fun reopenAsVi(role: Role, step: Int) {
        signOut(step)
        openUsers(role, step, NavBarPage.USER_MANAGEMENT_VI)
    }

    private fun UserManagementPage.contentLines(): Set<String> =
        contentText().lines().flatMap { it.split('\t') }.map(String::trim).filter { WORD.containsMatchIn(it) }.toSet()

    /** Web dùng ký tự "…", TC ghi "...". */
    private fun String.withThreeDots(): String = replace("…", "...")

    private companion object {
        const val SUBTITLE_EN = "Manage users and permission groups (System Admin → Farm Manager → Pigpro → Operator)"
        const val ALL_STATUS_VI = "Tất cả trạng thái"
        const val EN_TABS = "SF_TCUSER_EN_TABS"
        const val EN_ADMIN_INFO = "SF_TCUSER_EN_ADMIN_INFO"
        const val EN_PIGPRO_INFO = "SF_TCUSER_EN_PIGPRO_INFO"
        const val EN_HEADERS = "SF_TCUSER_EN_HEADERS"
        const val EN_OWN = "SF_TCUSER_EN_OWN"
        const val VI_ADMIN_INFO = "SF_TCUSER_VI_ADMIN_INFO"
        const val VI_FM_INFO = "SF_TCUSER_VI_FM_INFO"
        const val VI_PIGPRO_INFO = "SF_TCUSER_VI_PIGPRO_INFO"
        const val VI_EMAIL_HINT = "SF_TCUSER_VI_EMAIL_HINT"
        val TAB_COUNT = Regex("""\s*\(\d+\)""")
        val USER_COUNT_VI = Regex("""\d+ người dùng""")

        /** Dòng có từ 3 chữ cái liền nhau; bỏ chữ viết tắt trong avatar. */
        val WORD = Regex("""\p{L}{3}""")
        val CARD_DESCRIPTIONS_VI = listOf(
            "Toàn quyền hệ thống, cấu hình mọi nhóm quyền.",
            "Quản lý trang trại, camera, thuật toán AI và tài khoản cấp dưới.",
            "Xử lý sự kiện, cấu hình camera & AI; chỉ thêm được tài khoản cấp dưới.",
            "Theo dõi, nhập và cập nhật dữ liệu đăng ký dịch vụ.",
        )
    }
}
