package com.nextrobotics.swinefarm.tests.user

import com.nextrobotics.swinefarm.api.spec.UserListSpec
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.pages.common.ConfirmDialogPage
import com.nextrobotics.swinefarm.pages.common.NavBarPage
import com.nextrobotics.swinefarm.pages.user.PermissionGroupsPage
import com.nextrobotics.swinefarm.pages.user.UserFormPage
import com.nextrobotics.swinefarm.pages.user.UserManagementPage
import com.nextrobotics.swinefarm.pages.user.UserManagementPage.Action
import com.nextrobotics.swinefarm.pages.user.UserManagementPage.Tab
import com.nextrobotics.swinefarm.tests.support.AppTest
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assumptions.abort
import org.junit.jupiter.api.assertNotNull
import java.util.concurrent.TimeUnit

abstract class UserTestSupport : AppTest() {
    protected val users = UserManagementPage()
    protected val form = UserFormPage()
    protected val groups = PermissionGroupsPage()
    protected val dialog = ConfirmDialogPage()

    /** Trang hiện email của mọi tài khoản nên không lưu ảnh, video, trace. */
    override val captureSessionArtifacts = false

    private val blockers = mutableListOf<String>()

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

    protected fun changeLanguage(code: String, title: String, step: Int) {
        navBar.clickLanguage(code)
        assertTrue(users.waitForTitle(title, OPEN_LIMIT), "Bước $step: chữ trang đổi sang $code")
    }

    /** Đổi ngôn ngữ và kiểm không tải lại trang, không phát sinh request `/api` (TCUSER_002). */
    protected fun changeLanguageOffline(code: String, title: String, step: Int) {
        // Chờ request đang chạy từ lúc mở trang xong để không tính nhầm cho lần đổi ngôn ngữ.
        users.waitUntil {
            val previous = startedApiRequests().lastOrNull()
            previous == null || TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - previous.observedAtNanos) >= NETWORK_IDLE
        }
        val document = users.documentIdentity()
        clearNetwork()
        changeLanguage(code, title, step)
        users.waitUntil(NETWORK_WINDOW) { startedApiRequests().isNotEmpty() }
        val calls = startedApiRequests().map { it.method + " " + it.path }
        assertAll(
            { assertEquals(document, users.documentIdentity(), "Bước $step: không tải lại trang khi đổi sang $code") },
            { assertEquals(emptyList<String>(), calls, "Bước $step: request /api phát sinh khi đổi sang $code") },
        )
    }

    private fun startedApiRequests() = startedRequests().filter { it.path.startsWith("/api/") }

    // ── Chữ do dev cung cấp ───────────────────────────────────────────────────

    /** So [actual] với biến [key] (các chữ cách nhau bằng `|`). Biến còn trống thì ghi blocker, TC kết thúc ở [finishWithBlockers]. */
    protected fun assertDevText(key: String, actual: List<String>, step: Int, what: String) {
        val expected = EnvConfig.optional(key)
        if (expected == null) block("Bước $step cần dev xác nhận $key ($what)")
        else assertEquals(expected.split('|').map(String::trim), actual, "Bước $step: $what")
    }

    protected fun block(reason: String) {
        log.info("Blocked: {}", reason)
        blockers += reason
    }

    /** Gọi cuối TC, sau khi mọi phần kiểm được đã đạt. */
    protected fun finishWithBlockers() {
        if (blockers.isNotEmpty()) abort<Nothing>("Blocked: " + blockers.joinToString(" | "))
    }

    protected companion object {
        const val EN = "EN"
        const val VI = "VI"
        const val OPEN_LIMIT = 10_000L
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
        private const val NETWORK_IDLE = 1_000L
        private const val NETWORK_WINDOW = 1_500L
    }
}
