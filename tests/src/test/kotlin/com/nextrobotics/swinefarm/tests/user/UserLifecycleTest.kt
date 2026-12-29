package com.nextrobotics.swinefarm.tests.user

import com.nextrobotics.swinefarm.api.client.EventApiClient
import com.nextrobotics.swinefarm.api.spec.SessionResponseSpec
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.core.utils.TimeText
import com.nextrobotics.swinefarm.pages.common.LoginPage
import com.nextrobotics.swinefarm.pages.common.NavBarPage
import com.nextrobotics.swinefarm.pages.events.EventsPage
import com.nextrobotics.swinefarm.pages.user.UserFormPage.Field
import com.nextrobotics.swinefarm.pages.user.UserManagementPage
import com.nextrobotics.swinefarm.pages.user.UserManagementPage.Action
import com.nextrobotics.swinefarm.tests.support.temporaryPassword
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/** Đăng nhập, sửa, đổi mật khẩu, đổi nhóm của tài khoản test do System Admin tạo ngay trước TC. Mỗi TC để lại 1 tài khoản cho tới lúc dev gỡ. */
@Tag("TCUSER")
@Tag("manual")
class UserLifecycleTest : AccountTestSupport() {

    @Test
    @Tag("TCUSER_006") @Tag("HappyCase")
    @DisplayName("TCUSER_006 Xác minh cột đăng nhập cuối ghi thời điểm đăng nhập gần nhất dạng dd/mm/yyyy hh:mm:ss, tài khoản chưa đăng nhập lần nào ghi \"—\"; khớp lastLogin của API.")
    fun TCUSER_006() {
        requireAccountRun()
        openUsers()
        val account = newAccount()
        createBeforehand(account)
        independently(
            { assertEquals(NEVER, rowOf(account.email)?.lastLogin, "Bước 1: đăng nhập cuối khi chưa đăng nhập") },
            {
                val created = apiAccount(account.email)
                assertTrue(created != null && created.reportsLastLogin && created.lastLogin == null, "Bước 2: lastLogin trong API là null")
            },
            {
                val pressedAt = changeAndClose(account.credentials, 3)
                assertLastLogin(account.email, pressedAt)
            },
            { removeCreated(6) },
        )
    }

    private fun assertLastLogin(email: String, pressedAt: Instant) {
        users.reload()
        assertTrue(users.waitForRows(OPEN_LIMIT), "Bước 4: bảng tài khoản tải lại")
        val shown = rowOf(email)?.lastLogin.orEmpty()
        val shownAt = runCatching { LocalDateTime.parse(shown, LOGIN_TIME).atZone(TimeText.VN_ZONE).toInstant() }.getOrNull()
        val reported = apiAccount(email)?.lastLogin
        val reportedAt = reported?.let(TimeText::parseInstant)
        assertAll(
            { assertNotNull(shownAt, "Bước 4: đăng nhập cuối dạng dd/mm/yyyy hh:mm:ss, đang hiện \"$shown\"") },
            { assertTrue(shownAt != null && Duration.between(pressedAt, shownAt).abs() <= LOGIN_TOLERANCE, "Bước 4: đăng nhập cuối \"$shown\" lệch giờ đăng nhập không quá 1 phút") },
            {
                assertNotNull(reportedAt, "Bước 5: API trả lastLogin đọc được, đang trả \"$reported\"")
                // API chỉ ghi tới phút thì so tới phút.
                val expected = TimeText.vietnamLines(reportedAt).joinToString(" ").dropLast(if (WITH_SECONDS.containsMatchIn(reported)) 0 else 3)
                assertTrue(shown.startsWith(expected), "Bước 5: lastLogin của API khớp ô, API $expected, ô $shown")
            },
        )
    }

    /** Lớp phủ của hộp che sidebar nên tiêu đề ở chế độ VI được kiểm sau bước 5, khi mở lại hộp. */
    @Test
    @Tag("TCUSER_018") @Tag("E2ECase")
    @DisplayName("TCUSER_018 Xác minh hộp sửa người dùng: điền sẵn thông tin, ô nhóm quyền có 3 nhóm Farm Manager, Pigpro, Operator khi đăng nhập System Admin, lỗi như hộp thêm, mật khẩu để trống thì giữ mật khẩu cũ, \"Lưu thay đổi\" cập nhật bảng; trả lại giá trị cũ.")
    fun TCUSER_018() {
        requireAccountRun()
        openUsers()
        val account = newAccount()
        val newName = "TC Edit $caseId"
        openAddDialog(1)
        assertRefused(Field.NAME, 1, "4 ô còn trống")
        val required = form.note(Field.NAME)
        createBeforehand(account)
        openAction(account.email, Action.EDIT, 1)
        independently(
            { assertPrefilled(account) },
            {
                form.fill(Field.NAME, "")
                assertRefused(Field.NAME, 3, "họ và tên trống")
                assertAll(
                    { assertEquals(required, form.note(Field.NAME), "Bước 3: chữ lỗi như hộp thêm") },
                    { assertEquals(account.name, apiAccount(account.email)?.fullName, "Bước 3: chưa lưu gì") },
                )
            },
            {
                form.fill(Field.NAME, newName)
                form.openGroups()
                form.chooseGroup(PIGPRO)
                val pressedAt = System.nanoTime()
                submitForm()
                assertDialogClosed(4)
                assertTrue(observeWithin(users, pressedAt, SAVE_LIMIT) { rowOf(account.email)?.let { it.name == newName && it.group == PIGPRO } == true },
                    "Bước 4: dòng hiện họ tên mới, nhóm Pigpro trong 5 giây")
                val stored = apiAccount(account.email)
                assertEquals(listOf(newName, PIGPRO), listOf(stored?.fullName, stored?.role), "Bước 5: họ tên, nhóm trong API")
            },
            {
                if (dialog.isOpen()) cancelDialog(2)
                changeLanguage(VI, UserManagementPage.TITLE_VI, 2)
                openAction(account.email, Action.EDIT, 2)
                val shown = listOf(form.title()) + form.footerTexts()
                cancelDialog(2)
                assertEquals(listOf("Sửa người dùng", "Hủy", "Lưu thay đổi"), shown, "Bước 2: tiêu đề và 2 nút ở chế độ VI")
            },
            { assertPasswordChangeAsked(firstLogin(account.credentials, 6), 6) },
            { removeCreated(7) },
            ::finishWithBlockers,
        )
    }

    private fun assertPrefilled(account: NewAccount) {
        val options = form.openGroups().map { it.text }
        form.closeGroups()
        assertAll(
            { assertDevText("SF_TCUSER_EN_EDIT_TITLE", listOf(form.title()), 2, "tiêu đề EN hộp sửa") },
            { assertDevText("SF_TCUSER_EN_EDIT_BUTTONS", form.footerTexts(), 2, "chữ EN 2 nút của hộp sửa") },
            { assertEquals(listOf(account.name, account.email), listOf(Field.NAME, Field.EMAIL).map(form::value), "Bước 2: họ tên, email điền sẵn") },
            { assertTrue(account.group in form.value(Field.GROUP), "Bước 2: nhóm quyền điền sẵn") },
            { assertEquals(0, form.passwordLength(), "Bước 2: mật khẩu trống") },
            { assertEquals(GROUPS_EN.drop(1), options.map { text -> GROUPS_EN.firstOrNull { it in text } }, "Bước 2: 3 nhóm, không có System Admin") },
        )
    }

    /**
     * TC cho đổi mật khẩu khởi tạo sang "mật khẩu cũ" trước bước 1. Web chưa có màn đổi lần đầu thì mật khẩu khởi tạo đóng vai mật khẩu cũ,
     * có màn này rồi thì TC Blocked tới khi test nhận diện được màn.
     */
    @Test
    @Tag("TCUSER_020") @Tag("E2ECase")
    @DisplayName("TCUSER_020 Xác minh cấp trên đổi mật khẩu của tài khoản thì phiên đang mở của tài khoản đó hết hiệu lực (API 401), mật khẩu cũ không đăng nhập được, mật khẩu mới đăng nhập được.")
    fun TCUSER_020() {
        requireAccountRun()
        openUsers()
        val account = newAccount()
        createBeforehand(account)
        val first = firstLogin(account.credentials, 1)
        assertPasswordChangeAsked(first, 1)
        val window = first.window
        val current = changeInitial(account.credentials, window, 1)
        val token = browserToken(window)
        val changed = account.credentials.copy(password = temporaryPassword())
        assertEquals(200, EventApiClient(token).use { it.unreadCount() }.status, "Bước 1: phiên của tài khoản test đang còn")
        openAction(account.email, Action.EDIT, 2)
        form.fill(Field.PASSWORD, changed.password)
        submitForm()
        assertDialogClosed(2)
        independently(
            {
                val result = EventApiClient(token).use { it.unreadCount() }
                assertAll(
                    { assertEquals(401, result.status, "Bước 3: token cũ hết hiệu lực") },
                    { assertFalse(SessionResponseSpec.hasUnreadCountField(result), "Bước 3: body không có dữ liệu") },
                )
            },
            { assertSessionEnded(window) },
            {
                val rejected = submitLogin(current, 5)
                assertTrue(rejected.waitUntil(OPEN_LIMIT) { rejected.feedbackVisible(INVALID_LOGIN) }, "Bước 5: mật khẩu cũ bị từ chối với \"$INVALID_LOGIN\"")
                assertFalse(rejected.hasStoredToken(), "Bước 5: không có phiên mới")
            },
            { enterWith(changed, 6) },
            { removeCreated(7) },
        )
    }

    private fun assertSessionEnded(window: LoginPage) {
        clearNetwork()
        val started = System.nanoTime()
        window.onSameTab(::NavBarPage).clickMenuIfSignedIn(NavBarPage.EVENTS_MENU_EN)
        val ended = observeWithin(window, started, SESSION_LIMIT) { window.currentPath() == LoginPage.PATH && window.isFormVisible() }
        assertAll(
            { assertTrue(ended, "Bước 4: web về /login trong 5 giây") },
            { assertFalse(basicChallengeInSession(), "Bước 4: trình duyệt không hiện hộp đăng nhập \"Sign in\"") },
            { assertFalse(window.onSameTab(::EventsPage).isTableVisible(), "Bước 4: không xem được dữ liệu") },
        )
    }

    /** Phần đổi mật khẩu khởi tạo trước bước 1 áp dụng như TCUSER_020. */
    @Test
    @Tag("TCUSER_021") @Tag("SecurityPermissionCase")
    @DisplayName("TCUSER_021 Xác minh không tự đổi nhóm của mình; đổi nhóm của tài khoản đang đăng nhập thì API áp nhóm mới tức thì, giao diện theo quyền mới sau khi tải lại trang.")
    fun TCUSER_021() {
        requireAccountRun()
        openUsers()
        val own = emailOf(Role.SYSTEM_ADMIN)
        val account = NewAccount("TC Group $caseId", "tcgrp$caseId@cpf.co.th", PIGPRO)
        createBeforehand(account)
        val window = enterWith(account.credentials, 1)
        val token = browserToken(window)
        val view = window.onSameTab(::UserManagementPage)
        view.navigate(UserManagementPage.PATH)
        assertTrue(view.waitForTitle(UserManagementPage.TITLE_EN, OPEN_LIMIT) && view.waitForRows(OPEN_LIMIT), "Pre-condition: tài khoản Pigpro mở User Management")
        independently(
            {
                val edit = users.action(own, Action.EDIT)
                users.clickAction(own, Action.EDIT)
                assertNoDialog(1, "icon Sửa ở dòng của mình")
                assertColor(DISABLED_GRAY, edit?.color, "Bước 1: icon Sửa ở dòng của mình")
            },
            {
                openAction(account.email, Action.EDIT, 2)
                form.openGroups()
                form.chooseGroup(OPERATOR)
                submitForm()
                assertDialogClosed(2)
                assertTrue(users.waitUntil { rowOf(account.email)?.group == OPERATOR }, "Bước 2: dòng đổi sang nhóm Operator")
                independently(
                    {
                        val result = createByApi("tcgrx$caseId@cpf.co.th", temporaryPassword(), token, 3)
                        assertEquals(403, result.status, "Bước 3: API áp nhóm Operator tức thì")
                    },
                    { assertClosedAfterReload(view) },
                )
            },
            { removeCreated(6) },
            ::finishWithBlockers,
        )
    }

    private fun assertClosedAfterReload(view: UserManagementPage) {
        val sidebar = view.onSameTab(::NavBarPage)
        view.reload()
        assertTrue(sidebar.waitForSidebar(OPEN_LIMIT), "Bước 4: web tải lại xong, không phải đăng nhập lại")
        independently(
            { assertUsersClosed(view, EN_NO_ACCESS, 4) },
            { assertFalse(NavBarPage.USER_MANAGEMENT_EN in sidebar.menuNames(), "Bước 4: sidebar không có mục User Management") },
            { assertEquals(OPERATOR, sidebar.accountCard().role, "Bước 5: nhóm ở thẻ tài khoản") },
        )
    }

    private companion object {
        const val SAVE_LIMIT = 5_000L
        const val SESSION_LIMIT = 5_000L
        val LOGIN_TOLERANCE: Duration = Duration.ofMinutes(1)
        val LOGIN_TIME: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm:ss")
        val WITH_SECONDS = Regex("""\d{2}:\d{2}:\d{2}""")
    }
}
