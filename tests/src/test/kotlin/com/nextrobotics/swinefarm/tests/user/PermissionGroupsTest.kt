package com.nextrobotics.swinefarm.tests.user

import com.nextrobotics.swinefarm.api.client.UserApiClient
import com.nextrobotics.swinefarm.api.spec.PermissionGroupSpec
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.pages.user.PermissionGroupsPage.Cell
import com.nextrobotics.swinefarm.pages.user.PermissionGroupsPage.Icon
import com.nextrobotics.swinefarm.pages.user.PermissionGroupsPage.PermissionRow
import com.nextrobotics.swinefarm.pages.user.UserManagementPage
import com.nextrobotics.swinefarm.pages.user.UserManagementPage.Filter
import com.nextrobotics.swinefarm.pages.user.UserManagementPage.Tab as PageTab
import com.nextrobotics.swinefarm.tests.support.below
import com.nextrobotics.swinefarm.tests.support.leftOf
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull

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
        val tab = users.tabs()[PageTab.GROUPS.ordinal]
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
        val accounts = userDirectory().accounts
        assertAll(
            { assertEquals(total, filtered.sum(), "Bước 1: tổng 4 nhóm bằng số ở tab") },
            { assertEquals(GROUPS_EN, permissionGroups(3).map { it.name }, "Bước 3: API trả đủ 4 nhóm") },
            { assertEquals(GROUPS_EN.zip(filtered), cards.map { it.name to it.userCount }, "Bước 4: số trên thẻ bằng số dòng nhóm") },
            { assertEquals(GROUPS_EN.map { group -> accounts.count { it.role == group } }, cards.map { it.userCount }, "Bước 4: số trên thẻ bằng API") },
            { assertEquals(total, cards.sumOf { it.userCount ?: 0 }, "Bước 4: tổng 4 thẻ bằng số ở tab") },
        )
    }

    @Test
    @Tag("TCUSER_024") @Tag("HappyCase")
    @DisplayName("TCUSER_024 Bảng quyền theo nhóm: chữ, icon, 6 dòng quyền, giá trị mặc định và khớp API")
    fun TCUSER_024() {
        openUsers()
        openGroupsTab(1)
        changeLanguage(VI, UserManagementPage.TITLE_VI, 1)
        val rows = groups.permissionRows()
        val columns = groups.columns()
        assertEquals(PERMISSIONS_VI, rows.map { it.name }, "Bước 4: 6 dòng quyền theo thứ tự")
        assertTrue(rows.all { it.cells.size == GROUPS_VI.size }, "Bước 5: mỗi dòng có 4 cột nhóm")
        val userManagement = rows[USER_MANAGEMENT_ROW].cells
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
            { assertTrue(rows.all { it.description.isNotEmpty() && it.descriptionColor.isGray }, "Bước 4: mỗi dòng có mô tả xám") },
            { DEFAULTS.forEach { (index, expected) -> assertEquals(expected, rows[index].cells.map { it.allowed }, "Bước 5: ${rows[index].name}") } },
            { verifyCameraDelete(rows) },
            { assertDevText(VI_ADMIN_USERS, listOf(userManagement.first().text), 5, "chữ quản lý người dùng của System Admin") },
            { assertEquals(listOf("Thêm/Xoá · cấp thấp hơn", ADD_ONLY_VI), userManagement.subList(1, 3).map { it.text }, "Bước 5: quản lý người dùng của Farm Manager, Pigpro") },
            { assertEquals(false, userManagement.last().allowed, "Bước 5: Operator không quản lý người dùng") },
            {
                val shown = GROUPS_EN.indices.map { group ->
                    rows.mapIndexed { index, row -> if (index == USER_MANAGEMENT_ROW) userLevel(row.cells[group]) else row.cells[group].allowed.toString() }
                }
                assertEquals(GROUPS_EN.zip(shown), permissionGroups(6).map { it.name to it.permissions }, "Bước 6: quyền từng nhóm khớp API")
            },
            {
                changeLanguage(EN, UserManagementPage.TITLE_EN, 7)
                val english = groups.permissionRows()
                assertAll(
                    { assertDevText(EN_PERMISSIONS, english.map { it.name }, 7, "tên EN 6 dòng quyền") },
                    { assertTrue(english.zip(rows).all { (en, vi) -> en.name != vi.name }, "Bước 7: chữ bảng đổi sang EN") },
                    { assertEquals(rows.map { row -> row.cells.map { it.allowed } }, english.map { row -> row.cells.map { it.allowed } }, "Bước 7: giá trị không đổi") },
                )
            },
        )
        finishWithBlockers()
    }

    /** Lớp phủ của hộp che sidebar nên bước 2 đóng hộp, bấm VI rồi mở lại hộp. */
    @Test
    @Tag("TCUSER_025") @Tag("HappyCase")
    @DisplayName("TCUSER_025 Nút Sửa quyền và icon bút cùng mở hộp chỉnh sửa quyền của Pigpro")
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
            { assertEquals(PERMISSIONS_VI - PERMISSIONS_VI[USER_MANAGEMENT_ROW], switches.map { it.name }, "Bước 3: 5 công tắc") },
            { assertTrue(switches.all { it.on }, "Bước 3: 5 công tắc đều bật") },
            { switches.filter { it.on }.forEach { assertColor(BLUE, it.color, "Bước 3: nền công tắc ${it.name}") } },
            { assertEquals(listOf("Không", ADD_ONLY_VI, "Thêm & xoá · cấp thấp hơn"), choices.map { it.text }, "Bước 4: 3 lựa chọn") },
            { assertEquals(listOf(ADD_ONLY_VI), selected.map { it.text }, "Bước 4: lựa chọn đang chọn") },
            { selected.forEach { assertColor(LIGHT_BLUE, it.background, "Bước 4: nền lựa chọn đang chọn") } },
            { assertEquals("Chỉ với tài khoản thuộc nhóm cấp thấp hơn Pigpro (Nhân viên vận hành)", groups.userManagementTexts().last(), "Bước 4: dòng mô tả") },
            { assertEquals("Bảng quyền ở tab Nhóm quyền dùng cùng dữ liệu này.", groups.dialogNote(), "Bước 5: ghi chú (i)") },
            { assertEquals(listOf("Hủy", "Lưu thay đổi"), groups.dialogButtons(), "Bước 5: 2 nút") },
        )
        cancelDialog(5)
        assertEquals(before, groups.permissionRows(), "Bước 5: bảng quyền không đổi")
        groups.clickColumnIcon(PIGPRO_INDEX)
        assertTrue(dialog.waitForOpen(), "Bước 6: icon bút mở hộp")
        val fromColumn = dialog.content()
        cancelDialog(6)
        assertEquals(content, fromColumn, "Bước 6: cùng nội dung với hộp mở từ thẻ")
    }

    private fun permissionGroups(step: Int): List<PermissionGroupSpec.Group> {
        val response = UserApiClient(tokenOf()).use { it.permissionGroups() }
        assertEquals(200, response.status, "Bước $step: GET /api/permission-groups")
        val result = PermissionGroupSpec.groups(response)
        assertNotNull(result, "Bước $step: chưa nhận diện được schema GET /api/permission-groups")
        return result
    }

    /** Quyền xóa camera chỉ của System Admin; tên dòng hoặc cách hiện do dev cung cấp. */
    private fun verifyCameraDelete(rows: List<PermissionRow>) {
        val name = EnvConfig.optional(VI_CAMERA_DELETE)
        if (name == null) {
            block("Bước 5 cần dev xác nhận $VI_CAMERA_DELETE (cách hiện quyền xóa camera)")
        } else {
            val cells = rows.firstOrNull { it.name == name }?.cells?.map { it.allowed }
            assertEquals(listOf(true, false, false, false), cells, "Bước 5: chỉ System Admin xóa được camera")
        }
    }

    /** Mức quản lý người dùng theo giá trị của API. */
    private fun userLevel(cell: Cell): String = when {
        cell.allowed == false -> PermissionGroupSpec.USER_MANAGEMENT_NONE
        cell.text == ADD_ONLY_VI -> PermissionGroupSpec.USER_MANAGEMENT_ADD
        else -> PermissionGroupSpec.USER_MANAGEMENT_ADD_DELETE
    }

    private companion object {
        const val SYSTEM_ADMIN_INDEX = 0
        const val PIGPRO_INDEX = 2
        const val USER_MANAGEMENT_ROW = 2
        const val ADD_ONLY_VI = "Chỉ thêm · cấp thấp hơn"
        const val EN_LEVELS = "SF_TCUSER_EN_LEVELS"
        const val EN_CARD_ACTIONS = "SF_TCUSER_EN_CARD_ACTIONS"
        const val EN_PERMISSIONS = "SF_TCUSER_EN_PERMISSIONS"
        const val VI_ADMIN_USERS = "SF_TCUSER_VI_ADMIN_USERS"
        const val VI_CAMERA_DELETE = "SF_TCUSER_VI_CAMERA_DELETE"
        val PERMISSIONS_VI = listOf(
            "Xử lý sự kiện (Resolve)", "Quản lý camera (thêm / sửa / xoá)", "Quản lý người dùng",
            "Cấu hình thuật toán AI", "Dữ liệu đăng ký dịch vụ — thêm, sửa", "Dữ liệu đăng ký dịch vụ — xoá",
        )

        /** Vị trí dòng quyền → ✓/⊗ của System Admin, Farm Manager, Pigpro, Operator. */
        val DEFAULTS = mapOf(
            0 to listOf(true, true, true, false),
            1 to listOf(true, true, true, false),
            3 to listOf(true, true, true, false),
            4 to listOf(true, true, true, true),
            5 to listOf(false, false, false, false),
        )
    }
}
