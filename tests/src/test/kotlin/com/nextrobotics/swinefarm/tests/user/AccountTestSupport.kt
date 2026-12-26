package com.nextrobotics.swinefarm.tests.user

import com.nextrobotics.swinefarm.api.client.ConfiguredApiClient
import com.nextrobotics.swinefarm.api.client.UserApiClient
import com.nextrobotics.swinefarm.api.spec.UserListSpec
import com.nextrobotics.swinefarm.api.spec.UserListSpec.Account
import com.nextrobotics.swinefarm.api.spec.UserListSpec.Directory
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.config.Credentials
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.utils.TimeText
import com.nextrobotics.swinefarm.pages.common.LoginPage
import com.nextrobotics.swinefarm.pages.user.UserFormPage.Field
import com.nextrobotics.swinefarm.pages.user.UserManagementPage.UserRow
import com.nextrobotics.swinefarm.tests.support.InstallationCheckpoints
import com.nextrobotics.swinefarm.tests.support.temporaryPassword
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.function.Executable
import java.nio.file.Path
import java.time.Instant
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * TC có tạo tài khoản. Web không có thao tác xóa nên mỗi TC chỉ tạo đúng số tài khoản TC yêu cầu,
 * ghi lại dấu nhận biết trước khi bấm tạo và nhờ dev gỡ ở bước cuối, kể cả khi TC dừng giữa chừng.
 */
abstract class AccountTestSupport : UserTestSupport() {

    /** Mã chạy của riêng TC này. Nhiều TC dùng chung mẫu email `tcuser<mã chạy>` nên mã của cả lượt chạy sẽ trùng nhau. */
    protected val caseId: String = CASE_ID.format(LocalDateTime.now(TimeText.VN_ZONE))

    /** Tài khoản test; mật khẩu khởi tạo sinh ngẫu nhiên và chỉ giữ trong bộ nhớ. */
    protected class NewAccount(val name: String, val email: String, val group: String = OPERATOR) {
        val password: String = temporaryPassword()
        val credentials: Credentials get() = Credentials(email, password)
    }

    /** Lần đăng nhập đầu ở cửa sổ riêng; [entered] là vào thẳng web, không qua màn đổi mật khẩu khởi tạo. */
    protected class FirstLogin(val window: LoginPage, val pressedAt: Instant, val entered: Boolean)

    private val tracked = linkedMapOf<String, (Account) -> Boolean>()
    private var removalAsked = false

    /** Web lỡ lưu thì hộp đóng. Dùng chung cho mọi bước của TC để phần sau không bấm tạo lại với dữ liệu sai. */
    private val wrongData = WrongDataAttempts { !dialog.isOpen() }

    protected fun newAccount() = NewAccount("TC User $caseId", "tcuser$caseId@cpf.co.th")

    /** Chỉ tạo tài khoản trên đúng web QA và khi đã bật cờ, vì tài khoản nằm lại tới lúc dev gỡ. */
    protected fun requireAccountRun(step: Int = 1) {
        qaOrigin()
        if (!EnvConfig.boolean(CREATE_ACCOUNTS, false)) blocked(step, "cần $CREATE_ACCOUNTS=true: tài khoản do TC tạo chỉ dev gỡ được")
    }

    /**
     * Tài khoản Operator khai ở [key], dành riêng cho phép thử có thể làm hỏng tài khoản nếu web lỗi.
     * Không có đúng một trong [directory], trùng một tài khoản đăng nhập khác của automation hoặc sai nhóm thì Blocked.
     */
    protected fun dedicatedOperator(key: String, directory: Directory?, step: Int): Account {
        val account = directory?.find(requireConfig(key)) ?: blocked(step, "API không có đúng một tài khoản $key")
        loginKeyOf(account, key)?.let { blocked(step, "$key đang trùng tài khoản của $it, cần một tài khoản dùng riêng") }
        if (account.role != OPERATOR) blocked(step, "$key phải thuộc nhóm Operator")
        return account
    }

    // ── Hộp thêm, sửa ─────────────────────────────────────────────────────────

    /** Ghi lại tài khoản có thể sắp được tạo để nhờ dev gỡ; [label] là dấu nhận biết gửi cho dev. */
    protected fun track(label: String, mine: (Account) -> Boolean = { it.matches(label) }) {
        if (tracked.isEmpty()) onTeardown("báo tài khoản test còn lại", ::reportLeftovers)
        tracked[label] = mine
    }

    protected fun fillForm(name: String, email: String, password: String, step: Int, group: String = OPERATOR) {
        form.fill(Field.NAME, name)
        form.fill(Field.EMAIL, email)
        form.openGroups()
        form.chooseGroup(group)
        form.fill(Field.PASSWORD, password)
        assertAll(
            { assertEquals(name, form.value(Field.NAME), "Bước $step: ô họ và tên nhận giá trị") },
            { assertTrue(holds(Field.EMAIL, email), "Bước $step: ô email nhận giá trị") },
            { assertTrue(group in form.value(Field.GROUP), "Bước $step: ô nhóm quyền nhận giá trị") },
            { assertEquals(password.length, form.passwordLength(), "Bước $step: ô mật khẩu nhận đủ ký tự") },
        )
    }

    /** Bấm nút chính của hộp rồi chờ request ghi có phản hồi. Không có request nào là web chặn ngay trên form. */
    protected fun submitForm() {
        clearNetwork()
        form.submit()
        form.waitUntil(SUBMIT_WINDOW) { startedRequests().any { isWrite(it.method, it.path) } || !dialog.isOpen() }
        form.waitUntil { pendingRequests().none { isWrite(it.method, it.path) } }
    }

    /** Web giữ hộp mở và báo lỗi ở ô [field]. Web đã lỡ lưu ở lần trước thì Fail ngay, không bấm. */
    protected fun assertRefused(field: Field, step: Int, reason: String) = wrongData.press(step) {
        submitForm()
        assertFalse(dialog.waitUntil(CLOSE_WINDOW) { !dialog.isOpen() }, "Bước $step: web không được lưu khi $reason")
        assertInvalid(field, step)
    }

    /**
     * Nhập lần lượt [values] (lý do sai → giá trị) vào ô [field], mỗi lần bấm tạo và phải bị từ chối. Trả các chữ lỗi đã hiện.
     * Web lỡ tạo tài khoản thì không thử tiếp, để không sinh thêm tài khoản. Ô cắt bớt ký tự thì cũng không bấm tạo.
     */
    protected fun refuseEach(field: Field, step: Int, values: Map<String, String>): List<String> {
        val notes = mutableListOf<String>()
        assertAll(values.map { (reason, value) ->
            Executable {
                if (wrongData.stopped) return@Executable
                form.fill(field, value)
                assertTrue(holds(field, value), "Bước $step: ô nhận đủ ký tự khi $reason")
                assertRefused(field, step, reason)
                notes += form.note(field)
                assertTrue(holds(field, value), "Bước $step: ô giữ giá trị khi $reason")
            }
        })
        return notes
    }

    /** Điền đủ 4 ô (mở hộp nếu đang đóng), bấm tạo; hộp đóng và API có đúng một tài khoản. */
    protected fun create(name: String, email: String, password: String, step: Int, group: String = OPERATOR) {
        if (!dialog.isOpen()) openAddDialog(step)
        fillForm(name, email, password, step, group)
        submitForm()
        assertDialogClosed(step)
        assertTrue(users.waitUntil { rowOf(email) != null }, "Bước $step: bảng có dòng tài khoản mới")
        assertEquals(1, allAccounts().count { it.matches(email) }, "Bước $step: số tài khoản API có email vừa tạo")
    }

    /** Pre-condition: System Admin tạo [account] ngay trước TC, chưa đăng nhập lần nào. */
    protected fun createBeforehand(account: NewAccount) {
        track(account.email)
        create(account.name, account.email, account.password, 1, account.group)
    }

    protected fun rowOf(email: String): UserRow? = users.rows().singleOrNull { it.email.equals(email, ignoreCase = true) }

    /** Tài khoản [email] trong `GET /api/users`; null khi không có đúng một. */
    protected fun apiAccount(email: String): Account? = allAccounts().singleOrNull { it.matches(email) }

    /** Request thêm tài khoản Operator do dev cung cấp. Web lỡ nhận thì tài khoản nằm lại như khi tạo trên form, nên cần cùng cờ cho phép. */
    protected fun createByApi(email: String, password: String, token: String, step: Int): ApiResult {
        requireAccountRun(step)
        val call = confirmedCall(CREATE_CALL, step, mapOf("email" to email, "password" to password), "email", "password")
        track(email)
        return ConfiguredApiClient(token, qaOrigin()).use { it.send(call) }
    }

    // ── Đăng nhập bằng tài khoản test ─────────────────────────────────────────

    /** Gửi đăng nhập ở cửa sổ ẩn danh mới, web ở chế độ EN; [onPress] chạy ngay trước khi bấm nút. */
    protected fun submitLogin(account: Credentials, step: Int, onPress: () -> Unit = {}): LoginPage {
        val window = LoginPage(openIsolatedTab()).open()
        window.setViewport(1440, 900)
        assertTrue(window.waitForForm(), "Bước $step: cửa sổ ẩn danh mở form đăng nhập")
        window.switchLanguage(EN)
        window.fillUsername(account.username)
        window.fillPassword(account.password)
        val response = window.loginResponse {
            onPress()
            window.submitByClick()
        }
        if (response.status == LoginPage.TOO_MANY_REQUESTS) blocked(step, "bị giới hạn số lần đăng nhập, chạy lại sau ít nhất 1 phút")
        assertTrue(response.status < 500, "Bước $step: máy chủ trả ${response.status} khi đăng nhập")
        return window
    }

    /** Web phải nhận [account]: không báo sai tài khoản, mật khẩu và rời form đăng nhập. */
    protected fun firstLogin(account: Credentials, step: Int): FirstLogin {
        var pressedAt = Instant.now()
        val window = submitLogin(account, step) { pressedAt = Instant.now() }
        return FirstLogin(window, pressedAt, enteredAfterLogin(window, step, OPEN_LIMIT))
    }

    protected fun assertPasswordChangeAsked(login: FirstLogin, step: Int) {
        assertFalse(login.entered, "Bước $step: vào thẳng web, không yêu cầu đổi mật khẩu khởi tạo")
        blocked(step, UNKNOWN_CHANGE_SCREEN)
    }

    /** Đăng nhập và phải vào được web; web ra màn khác thì Blocked vì chưa nhận diện được màn đó. */
    protected fun enterWith(account: Credentials, step: Int): LoginPage {
        val login = firstLogin(account, step)
        if (!login.entered) blocked(step, UNKNOWN_CHANGE_SCREEN)
        return login.window
    }

    // ── Nhờ dev gỡ ────────────────────────────────────────────────────────────

    /** Bước cuối: dev gỡ tài khoản test, F5 thì bảng và API không còn. */
    protected fun assertRemovedByDev(step: Int) {
        val left = awaitRemoval(step)
        if (left.isEmpty()) return
        users.reload()
        assertTrue(users.waitForRows(OPEN_LIMIT), "Bước $step: bảng tài khoản tải lại")
        val accounts = allAccounts()
        assertAll(
            { assertRemovedFromApi(left, accounts, step) },
            { assertTrue(users.rows().none { row -> accounts.none { it.matches(row.email) } }, "Bước $step: bảng còn dòng của tài khoản đã gỡ") },
        )
    }

    protected fun assertRemovedFromApi(labels: List<String>, accounts: List<Account>, step: Int) =
        assertEquals(emptyList<String>(), labels.filter { label -> accounts.any(tracked.getValue(label)) }, "Bước $step: tài khoản test còn trong API")

    /** Nhờ dev gỡ các tài khoản test còn trên web và chờ xác nhận; trả danh sách đã nhờ gỡ. Chưa có xác nhận là Blocked, kèm danh sách cần gỡ. */
    protected fun awaitRemoval(step: Int): List<String> {
        val left = leftovers()
        if (left.isEmpty()) return left
        val folder = EnvConfig.optional(CHECKPOINTS)
        if (folder == null) {
            removalAsked = true
            blocked(step, "cần dev gỡ tài khoản test ${left.joinToString()}; khai $CHECKPOINTS nếu muốn test chờ dev xác nhận")
        }
        val checkpoints = InstallationCheckpoints(Path.of(folder), testId)
        val request = checkpoints.request("accounts-removed", left)
        removalAsked = true
        checkpoints.await(request) ?: blocked(step, "dev chưa xác nhận đã gỡ ${left.joinToString()}")
        return left
    }

    /** Dấu nhận biết của các tài khoản test còn trên web. Chưa đọc được API thì coi như còn đủ. */
    private fun leftovers(): List<String> {
        val accounts = readForRestore { UserApiClient(tokenOf(), apiOrigin).use { it.list() } }?.let(UserListSpec::directory)?.accounts
        return tracked.filterValues { mine -> accounts?.any(mine) ?: true }.keys.toList()
    }

    /** TC dừng trước bước cuối: ghi lại tài khoản còn trên web để dev gỡ. */
    private fun reportLeftovers() {
        if (removalAsked) return
        val left = leftovers()
        if (left.isEmpty()) return
        askDev("accounts-to-remove", "gỡ tài khoản test", left)
    }

    private fun isWrite(method: String, path: String): Boolean = method != "GET" && path.startsWith("/api/")

    private fun holds(field: Field, typed: String): Boolean =
        form.value(field).let { if (field == Field.PASSWORD) it == typed else sameText(typed, it) }

    /** Ô email của trình duyệt tự bỏ khoảng trắng hai đầu, web có thể tự đổi chữ thường: hai việc này không tính là mất ký tự. */
    private fun sameText(typed: String, shown: String): Boolean = typed.trim().equals(shown.trim(), ignoreCase = true)

    protected companion object {
        /** Ô đăng nhập cuối của tài khoản chưa đăng nhập lần nào. */
        const val NEVER = "—"
        const val CREATE_ACCOUNTS = "SF_TCUSER_CREATE_ACCOUNTS"

        /** Đường dẫn xóa tài khoản và mã từ chối với token System Admin, Farm Manager, Pigpro. */
        const val DELETE_PATH = "SF_TCUSER_API_DELETE_USER"
        const val DELETE_STATUS = "SF_TCUSER_DELETE_STATUS"
        private const val UNKNOWN_CHANGE_SCREEN = "chưa có màn đổi mật khẩu khởi tạo để nhận diện, dev cần cung cấp chữ và các ô của màn này"
        private const val CREATE_CALL = "SF_TCUSER_API_CREATE_OPERATOR"
        private const val SUBMIT_WINDOW = 1_500L
        private const val CLOSE_WINDOW = 1_000L
        private val CASE_ID = DateTimeFormatter.ofPattern("yyyyMMddHHmmss")
    }
}
