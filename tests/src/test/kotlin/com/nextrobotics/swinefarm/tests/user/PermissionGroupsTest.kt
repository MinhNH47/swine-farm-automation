package com.nextrobotics.swinefarm.tests.user

import com.nextrobotics.swinefarm.pages.user.PermissionGroupsPage.Icon
import com.nextrobotics.swinefarm.pages.user.PermissionGroupsPage.PermissionRow
import com.nextrobotics.swinefarm.pages.user.UserManagementPage
import com.nextrobotics.swinefarm.pages.user.UserManagementPage.Filter
import com.nextrobotics.swinefarm.pages.user.UserManagementPage.Tab as PageTab
import com.nextrobotics.swinefarm.tests.support.Permission
import com.nextrobotics.swinefarm.tests.support.PermissionMatrix
import com.nextrobotics.swinefarm.tests.support.below
import com.nextrobotics.swinefarm.tests.support.leftOf
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.function.Executable

/** Tab nhóm quyền. Các TC ở đây chỉ xem và hủy, không lưu thay đổi quyền. */
@Tag("TCUSER")
class PermissionGroupsTest : UserTestSupport() {

    @Test
    @Tag("TCUSER_022") @Tag("HappyCase")
    @DisplayName("TCUSER_022 Tab nhóm quyền: đầu trang giữ nguyên, 4 thẻ theo cấp, nút khóa và nút sửa")
    fun TCUSER_022() {
        openUsers()
        val header = listOf(users.subtitle(), users.addText())
        openGroupsTab(1)
        fun groupsTab() = users.tabs()[PageTab.GROUPS.ordinal]
        users.waitUntil { groupsTab().let { it.color.matches(BLUE) && it.underline.matches(BLUE) } } // chờ hết hiệu ứng (PB-009)
        val tab = groupsTab()
        val cards = groups.cards()
        assertEquals(GROUPS_EN, cards.map { it.name }, "Bước 3: 4 thẻ theo thứ tự cấp")
        val admin = groups.actionStyle(SYSTEM_ADMIN_INDEX)
        val pigpro = groups.actionStyle(PIGPRO_INDEX)
        assertAll(
            { assertEquals("Permission Groups", tab.text, "Bước 1: tên tab") },
            { assertColor(BLUE, tab.color, "Bước 1: chữ tab") },
            { assertColor(BLUE, tab.underline, "Bước 1: gạch dưới tab") },
            { assertTrue(users.waitForTitle(UserManagementPage.TITLE_EN, OPEN_LIMIT), "Bước 2: tiêu đề giữ nguyên") },
            { assertEquals(header, listOf(users.subtitle(), users.addText()), "Bước 2: phụ đề và nút Add User giữ nguyên") },
            { assertTrue(groups.hasShieldIcon(), "Bước 2: icon khiên") },
            { assertTrue(groups.levelsNoteColor().isGray, "Bước 2: chú thích màu xám, đo được ${groups.levelsNoteColor()}") },
            { assertDevText(EN_LEVELS, listOf(groups.levelsTitle(), groups.levelsNote()), 2, "chữ EN dòng tiêu đề và chú thích") },
            { assertTrue(cards.zipWithNext().all { (left, right) -> leftOf(left.box, right.box) }, "Bước 3: 4 thẻ cùng hàng") },
            { assertTrue(cards.all { it.level.isNotEmpty() && it.description.isNotEmpty() && it.userCount != null && it.hasUsersIcon }, "Bước 3: mỗi thẻ có cấp, mô tả, số người dùng kèm icon") },
            { cards.forEach { card ->
                val box = card.box
                val level = card.levelBox
                val action = card.actionBox
                assertTrue(box != null && level != null && level.x > box.x + box.width / 2 && level.y < box.y + box.height / 2, "Bước 3: cấp ở góc phải thẻ ${card.name}")
                assertTrue(box != null && action != null && action.x > box.x + box.width / 2 && action.y > box.y + box.height / 2, "Bước 3: nút ở góc dưới phải thẻ ${card.name}")
            } },
            { assertEquals(listOf(Icon.LOCK, Icon.PENCIL, Icon.PENCIL, Icon.PENCIL), cards.map { it.icon }, "Bước 4: icon khóa ở System Admin, icon bút ở 3 thẻ còn lại") },
            { assertColor("#99A1AF", admin.color, "Bước 4: chữ nút thẻ System Admin") },
            { assertColor("#101828", pigpro.color, "Bước 4: chữ nút thẻ Pigpro") },
            { assertColor(DISABLED_GRAY, pigpro.border, "Bước 4: viền nút thẻ Pigpro") },
            { assertDevText(EN_CARD_ACTIONS, listOf(cards[SYSTEM_ADMIN_INDEX].action, cards[PIGPRO_INDEX].action), 4, "chữ EN nút khóa và nút sửa") },
        )
        groups.clickCardAction(SYSTEM_ADMIN_INDEX)
        assertNoDialog(5, "nút ở thẻ System Admin")
        finishWithBlockers()
    }

    @Test
    @Tag("TCUSER_023") @Tag("HappyCase")
    @DisplayName("TCUSER_023 Số người dùng trên thẻ bằng số dòng từng nhóm, tổng bằng số ở tab, khớp API")
    fun TCUSER_023() {
        openUsers()
        val total = users.userTabCount()
        val filtered = GROUPS_EN.map { group ->
            users.selectFilter(Filter.GROUP, group)
            assertTrue(users.waitUntil { users.rows().let { rows -> rows.all { it.group == group } && rows.size == users.shownCount() } },
                "Bước 1: bảng chỉ còn nhóm $group và khớp dòng hiển thị")
            users.rows().size
        }
        openGroupsTab(2)
        val cards = groups.cards()
        val accounts = allAccounts()
        assertAll(
            { assertEquals(total, filtered.sum(), "Bước 1: tổng 4 nhóm bằng số ở tab") },
            { assertEquals(GROUPS_EN, permissionMatrices(3).keys.toList(), "Bước 3: API trả đủ 4 nhóm") },
            { assertEquals(GROUPS_EN.zip(filtered), cards.map { it.name to it.userCount }, "Bước 4: số trên thẻ bằng số dòng nhóm") },
            { assertEquals(GROUPS_EN.map { group -> accounts.count { it.role == group } }, cards.map { it.userCount }, "Bước 4: số trên thẻ bằng API") },
            { assertEquals(total, cards.sumOf { it.userCount ?: 0 }, "Bước 4: tổng 4 thẻ bằng số ở tab") },
        )
    }

    @Test
    @Tag("TCUSER_024") @Tag("HappyCase")
    @DisplayName("TCUSER_024 Bảng quyền theo nhóm: chữ, icon, 11 chức năng đúng ma trận mặc định, không có quyền xóa, khớp API")
    fun TCUSER_024() {
        openUsers()
        openGroupsTab(1)
        changeLanguage(VI, UserManagementPage.TITLE_VI, 1)
        val rows = groups.permissionRows()
        val columns = groups.columns()
        assertTrue(rows.isNotEmpty() && rows.all { it.cells.size == GROUPS_VI.size }, "Bước 5: mỗi dòng quyền có 4 cột nhóm")
        independently(
            {
                assertAll(
                    { assertTrue(groups.cards().all { below(groups.matrixBox(), it.box) }, "Bước 1: bảng quyền dưới 4 thẻ") },
                    { assertEquals(listOf("Bảng quyền theo nhóm", "Cùng dữ liệu với hộp thoại “Chỉnh sửa quyền” — sửa ở hộp thoại, bảng cập nhật ngay."), groups.matrixHeading(), "Bước 2: tiêu đề, phụ đề") },
                    { assertEquals(listOf("Được phép", "Không được phép"), groups.legend(), "Bước 2: chú thích") },
                    { assertEquals("QUYỀN", groups.permissionHeader(), "Bước 2: cột quyền") },
                    { assertEquals(GROUPS_VI, columns.map { it.name }, "Bước 2: nhãn 4 cột nhóm") },
                    { assertEquals(listOf("Cấp 1", "Cấp 2", "Cấp 3", "Cấp 4"), columns.map { it.level }, "Bước 2: cấp ở đầu cột") },
                    { assertEquals(listOf(Icon.LOCK, Icon.PENCIL, Icon.PENCIL, Icon.PENCIL), columns.map { it.icon }, "Bước 2: icon đầu cột") },
                    { assertColor(GREEN, groups.allowedColor(), "Bước 3: icon ✓") },
                    { assertColor(DISABLED_GRAY, groups.deniedColor(), "Bước 3: icon ⊗") },
                )
            },
            {
                assertAll(
                    { assertEquals(emptyList<String>(), rows.filter { it.description.isEmpty() }.map { it.name }, "Bước 4: dòng quyền thiếu mô tả") },
                    { assertEquals(emptyList<String>(), rows.map { it.name }.filter(REMOVED_PERMISSION::containsMatchIn), "Bước 4: dòng quyền xóa hoặc tắt loa, đèn") },
                    { assertEquals(emptyList<String>(), rows.flatMap { row -> row.cells.map { it.text } }.filter(DELETE_WORD::containsMatchIn), "Bước 5: ô ghi quyền xóa") },
                    { assertEquals(emptyList<String>(), rows.filter { it.cells.first().allowed == false }.map { it.name }, "Bước 5: quyền System Admin không có") },
                )
            },
            { assertDefaultMatrix(rows) },
            { assertMatrixMatchesApi(rows) },
            { assertEnglishMatrix(rows) },
        )
    }

    /** 11 chức năng có thể dùng chung dòng; dòng ngoài 11 chức năng thì chưa có giá trị mặc định để so. */
    private fun assertDefaultMatrix(rows: List<PermissionRow>) {
        val names = permissionList(PermissionMatrix.VI_NAMES, 4)
        fun cells(permission: Permission) = rows.singleOrNull { it.name == names[permission] }?.cells
        independently(
            {
                assertAll(
                    { assertEquals(emptyList<String>(), names.values.distinct() - rows.map { it.name }.toSet(), "Bước 4: chức năng thiếu dòng quyền") },
                    {
                        assertAll((Permission.entries - Permission.ACCOUNTS).map { permission ->
                            Executable { assertEquals(permission.allowed, cells(permission)?.map { it.allowed }, "Bước 5: ${names[permission]}") }
                        })
                    },
                    { assertEquals(false, cells(Permission.ACCOUNTS)?.last()?.allowed, "Bước 5: Operator không thêm, sửa được tài khoản") },
                )
            },
            {
                val levels = devList(VI_USER_LEVELS, 5, GROUPS_VI.size - 1)
                assertEquals(levels, cells(Permission.ACCOUNTS)?.dropLast(1)?.map { it.text }, "Bước 5: mức thêm, sửa tài khoản của 3 nhóm trên")
            },
            {
                val unknown = rows.map { it.name } - names.values.toSet()
                if (unknown.isNotEmpty()) blocked(4, "dòng quyền ngoài 11 chức năng, cần dev xác nhận: ${unknown.joinToString()}")
            },
        )
    }

    private fun assertMatrixMatchesApi(rows: List<PermissionRow>) {
        val api = permissionMatrices(6)
        val names = permissionList(PermissionMatrix.VI_NAMES, 6)
        val apiLevels = devList(PermissionMatrix.API_LEVELS, 6, GROUPS_VI.size)
        val levels = devList(VI_USER_LEVELS, 6, GROUPS_VI.size - 1).zip(apiLevels).toMap()
        val shown = PermissionMatrix.byApiKey(permissionList(PermissionMatrix.API_KEYS, 6)) { permission, group ->
            val cell = rows.singleOrNull { it.name == names[permission] }?.cells?.get(group)
            when {
                cell == null -> "không có dòng"
                permission == Permission.ACCOUNTS && cell.allowed == false -> apiLevels.last()
                else -> cell.allowed?.toString() ?: levels[cell.text] ?: cell.text
            }
        }
        assertEquals(emptyList<String>(), PermissionMatrix.differences(shown, api), "Bước 6: quyền từng nhóm trong API khớp bảng")
    }

    private fun assertEnglishMatrix(rows: List<PermissionRow>) {
        changeLanguage(EN, UserManagementPage.TITLE_EN, 7)
        val english = groups.permissionRows()
        assertAll(
            { assertEquals(emptySet<String>(), rows.map { it.name } intersect english.map { it.name }.toSet(), "Bước 7: tên dòng quyền chưa đổi sang EN") },
            { assertEquals(rows.map { row -> row.cells.map { it.allowed } }, english.map { row -> row.cells.map { it.allowed } }, "Bước 7: giá trị không đổi") },
        )
        assertEquals(permissionList(PermissionMatrix.EN_NAMES, 7).values.toSet(), english.map { it.name }.toSet(), "Bước 7: tên EN các dòng quyền")
    }

    /** Lớp phủ của hộp che sidebar nên bước 2 đóng hộp, bấm VI rồi mở lại hộp. */
    @Test
    @Tag("TCUSER_025") @Tag("HappyCase")
    @DisplayName("TCUSER_025 Nút Sửa quyền và icon bút cùng mở hộp chỉnh sửa quyền của Pigpro, giá trị khớp bảng quyền, không có quyền xóa")
    fun TCUSER_025() {
        openUsers()
        openGroupsTab(1)
        groups.clickCardAction(PIGPRO_INDEX)
        assertTrue(dialog.waitForOpen(), "Bước 1: hộp chỉnh sửa quyền mở")
        assertModal(1)
        cancelDialog(2)
        changeLanguage(VI, UserManagementPage.TITLE_VI, 2)
        val before = groups.permissionRows()
        val count = groups.cards()[PIGPRO_INDEX].userCount
        groups.clickCardAction(PIGPRO_INDEX)
        assertTrue(dialog.waitForOpen(), "Bước 2: hộp chỉnh sửa quyền mở ở chế độ VI")
        val content = dialog.content()
        val switches = groups.switches()
        val choices = groups.userChoices()
        val selected = choices.filter { it.selected }
        assertAll(
            { assertEquals("Chỉnh sửa quyền — Pigpro", groups.dialogTitle(), "Bước 2: tiêu đề kèm nhãn nhóm") },
            { assertEquals("Cấp 3 · $count người dùng · thay đổi áp dụng cho mọi người dùng trong nhóm.", groups.dialogSubtitle(), "Bước 2: dòng phụ") },
            { assertTrue(groups.hasCloseButton(), "Bước 2: nút X") },
            { assertDevText(PIGPRO_SWITCHES, listOf(switches.size.toString()), 3, "số công tắc của Pigpro") },
            {
                val table = before.associate { it.name to it.cells[PIGPRO_INDEX].allowed }
                assertEquals(switches.map { it.name to table[it.name] }, switches.map { it.name to it.on }, "Bước 3: công tắc khớp cột Pigpro ở bảng quyền")
            },
            { assertEquals(emptyList<String>(), switches.map { it.name }.filter(DELETE_WORD::containsMatchIn), "Bước 3: công tắc quyền xóa") },
            { switches.filter { it.on }.forEach { assertColor(BLUE, it.color, "Bước 3: nền công tắc ${it.name}") } },
            { assertTrue(choices.any { it.text == NONE_VI }, "Bước 4: có lựa chọn \"$NONE_VI\"") },
            { assertEquals(emptyList<String>(), choices.map { it.text }.filter(DELETE_WORD::containsMatchIn), "Bước 4: lựa chọn xóa tài khoản") },
            { assertTrue(selected.singleOrNull()?.text.orEmpty().contains(ADD_EDIT_VI), "Bước 4: đang chọn mức thêm, sửa, thực tế ${selected.map { it.text }}") },
            { selected.forEach { assertColor(LIGHT_BLUE, it.background, "Bước 4: nền lựa chọn đang chọn") } },
            { assertEquals(emptyList<String>(), GROUPS_VI.drop(PIGPRO_INDEX).filterNot { it in groups.userManagementTexts().last() }, "Bước 4: tên nhóm thiếu ở dòng mô tả") },
            { assertDevText(VI_PIGPRO_SCOPE, listOf(groups.userManagementTexts().last()), 4, "dòng mô tả quản lý người dùng của Pigpro") },
            { assertEquals("Bảng quyền ở tab Nhóm quyền dùng cùng dữ liệu này.", groups.dialogNote(), "Bước 5: ghi chú (i)") },
            { assertEquals(listOf("Hủy", "Lưu thay đổi"), groups.dialogButtons(), "Bước 5: 2 nút") },
        )
        cancelDialog(5)
        assertEquals(before, groups.permissionRows(), "Bước 5: bảng quyền không đổi")
        independently(
            {
                groups.clickColumnIcon(PIGPRO_INDEX)
                assertTrue(dialog.waitForOpen(), "Bước 6: icon bút mở hộp")
                val fromColumn = dialog.content()
                cancelDialog(6)
                assertEquals(content, fromColumn, "Bước 6: cùng nội dung với hộp mở từ thẻ")
            },
            {
                val defaults = permissionList(PermissionMatrix.VI_NAMES, 3).entries.associate { (permission, name) -> name to permission.allowed[PIGPRO_INDEX] }
                assertEquals(switches.map { it.name to defaults[it.name] }, switches.map { it.name to it.on }, "Bước 3: công tắc đúng giá trị mặc định của Pigpro")
            },
            ::finishWithBlockers,
        )
    }

    private companion object {
        const val EN_LEVELS = "SF_TCUSER_EN_LEVELS"
        const val EN_CARD_ACTIONS = "SF_TCUSER_EN_CARD_ACTIONS"
        const val VI_USER_LEVELS = "SF_TCUSER_VI_USER_LEVELS"
        const val VI_PIGPRO_SCOPE = "SF_TCUSER_VI_PIGPRO_SCOPE"
        const val PIGPRO_SWITCHES = "SF_TCUSER_PIGPRO_SWITCHES"

        /** Dòng quyền không được có: xóa camera, tài khoản, dữ liệu đăng ký và tắt loa, đèn. */
        val REMOVED_PERMISSION = Regex("""(?iu)(?<!\p{L})(xóa|xoá|loa|đèn|còi)(?!\p{L})""")
    }
}
