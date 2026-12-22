package com.nextrobotics.swinefarm.tests.user

import com.nextrobotics.swinefarm.api.spec.UserListSpec
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.pages.common.ConfirmDialogPage
import com.nextrobotics.swinefarm.pages.common.NavBarPage
import com.nextrobotics.swinefarm.pages.user.PermissionGroupsPage
import com.nextrobotics.swinefarm.pages.user.UserFormPage
import com.nextrobotics.swinefarm.pages.user.UserManagementPage
import com.nextrobotics.swinefarm.pages.user.UserManagementPage.Action
import com.nextrobotics.swinefarm.pages.user.UserManagementPage.Tab
import com.nextrobotics.swinefarm.tests.support.BlockerTest
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.assertNotNull
import java.util.concurrent.TimeUnit

abstract class UserTestSupport : BlockerTest() {
    protected val users = UserManagementPage()
    protected val form = UserFormPage()
    protected val groups = PermissionGroupsPage()
    protected val dialog = ConfirmDialogPage()

    /** Trang hiện email của mọi tài khoản nên không lưu ảnh, video, trace. */
    override val captureSessionArtifacts = false

    /** Đăng nhập bằng [role] rồi mở trang từ sidebar; [title] theo ngôn ngữ đang chọn. */
    protected fun openUsers(role: Role = Role.SYSTEM_ADMIN, step: Int = 1, title: String = UserManagementPage.TITLE_EN) {
        loginAs(role)
        users.setViewport(1440, 900)
        val start = System.nanoTime()
        fun remainingMs() = (OPEN_LIMIT - TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start)).coerceAtLeast(1)
        navBar.clickMenu(title, settleMs = 1, timeoutMs = remainingMs())
        assertTrue(users.waitForPath(UserManagementPage.PATH, remainingMs()), "Bước $step: URL /users trong 10 giây")
        assertTrue(users.waitForTitle(title, remainingMs()), "Bước $step: tiêu đề trang trong 10 giây")
        assertTrue(users.waitForRows(remainingMs()), "Bước $step: bảng tài khoản trong 10 giây")
    }

    protected fun signOut(step: Int) {
        navBar.logout()
        assertTrue(loginPage.waitOnLoginPage(), "Bước $step: về trang đăng nhập sau khi đăng xuất")
    }

    protected fun openGroupsTab(step: Int) {
        users.openTab(Tab.GROUPS)
        assertTrue(groups.waitForGroups(OPEN_LIMIT), "Bước $step: tab nhóm quyền hiện các thẻ nhóm")
    }

    /** Mọi tài khoản theo `GET /api/users`, dùng khi đếm hoặc kiểm không có tài khoản. */
    protected fun allAccounts(): List<UserListSpec.Account> {
        val directory = userDirectory()
        assertTrue(directory.isComplete, "GET /api/users trả thiếu tài khoản (có phân trang)")
        return directory.accounts
    }

    /** Tài khoản test của [role] theo `GET /api/users`. */
    protected fun accountOf(role: Role): UserListSpec.Account {
        val account = userDirectory().find(credentialsOf(role).username)
        assertNotNull(account, "API không có tài khoản test của ${role.name}")
        return account
    }

    protected fun emailOf(role: Role): String {
        val email = accountOf(role).email
        assertNotNull(email, "API không trả email tài khoản test của ${role.name}")
        return email
    }

    protected fun openAction(email: String, action: Action, step: Int) {
        val state = users.action(email, action)
        assertNotNull(state, "Bước $step: dòng tài khoản không có icon ${action.name}")
        assertTrue(state.enabled, "Bước $step: icon ${action.name} bấm được")
        users.clickAction(email, action)
        assertTrue(dialog.waitForOpen(), "Bước $step: bấm icon ${action.name} mở hộp")
    }

    protected fun openAddDialog(step: Int) {
        users.openAdd()
        assertTrue(dialog.waitForOpen(), "Bước $step: hộp thêm người dùng mở")
    }

    protected fun cancelDialog(step: Int) {
        dialog.cancel()
        assertDialogClosed(step)
    }

    protected fun assertDialogClosed(step: Int) =
        assertTrue(dialog.waitUntil { !dialog.isOpen() }, "Bước $step: hộp đóng")

    /** Hộp mở nhầm thì hủy trước khi báo lỗi để các bước sau còn chạy được. */
    protected fun assertNoDialog(step: Int, what: String) {
        val opened = dialog.waitUntil(DIALOG_WINDOW) { dialog.isOpen() }
        if (opened) cancelDialog(step)
        assertFalse(opened, "Bước $step: $what không được mở hộp")
    }

    protected fun assertModal(step: Int) = assertAll(
        { assertTrue(dialog.isCentered(), "Bước $step: hộp giữa màn hình") },
        { assertTrue(dialog.coversPage(), "Bước $step: lớp phủ tối cả trang kể cả sidebar") },
    )

    protected fun changeLanguage(code: String, title: String, step: Int) = changeLanguage(code, step) {
        users.waitForTitle(title, OPEN_LIMIT)
    }

    /** Đổi ngôn ngữ và kiểm không tải lại trang, không phát sinh request `/api` (TCUSER_002). */
    protected fun changeLanguageOffline(code: String, title: String, step: Int) = changeLanguageOffline(users, code, step) {
        users.waitForTitle(title, OPEN_LIMIT)
    }

    protected companion object {
        const val BLUE = NavBarPage.ACTIVE_BG
        const val GRAY = "#4A5565"
        const val LIGHT_BLUE = "#EFF6FF"
        const val GREEN = "#00A63E"
        const val RED = "#E7000B"
        const val DISABLED_GRAY = "#D1D5DC"
        const val SYSTEM_ADMIN = "System Admin"
        const val PIGPRO = "Pigpro"
        val GROUPS_EN = listOf(SYSTEM_ADMIN, "Farm Manager", PIGPRO, "Operator")
        val GROUPS_VI = listOf(SYSTEM_ADMIN, "Quản lý trại", PIGPRO, "Nhân viên vận hành")
        private const val DIALOG_WINDOW = 1_000L
    }
}
