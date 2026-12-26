package com.nextrobotics.swinefarm.tests.support

import com.nextrobotics.swinefarm.api.client.ApiCall
import com.nextrobotics.swinefarm.api.client.UserApiClient
import com.nextrobotics.swinefarm.api.spec.PermissionGroupSpec
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.base.BasePage
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.core.utils.TimeText
import com.nextrobotics.swinefarm.pages.common.LoginPage
import com.nextrobotics.swinefarm.pages.user.PermissionGroupsPage
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assumptions.abort
import org.junit.jupiter.api.assertNotNull
import org.junit.jupiter.api.function.Executable
import org.opentest4j.TestAbortedException
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit

/** Kết thúc TC ở trạng thái Blocked tại [step]. */
internal fun blockedAt(step: Int, reason: String): Nothing = abort("Blocked: Bước $step $reason")

/** Test có phần chờ dev cung cấp: kiểm phần làm được trước, gom điều kiện còn thiếu rồi kết thúc Blocked. */
abstract class BlockerTest : AppTest() {
    private class Restore(val name: String, val action: () -> Unit)

    private val blockers = mutableListOf<String>()
    private val restores = ArrayDeque<Restore>()

    /** Phiên System Admin riêng để trả dữ liệu, không phụ thuộc trang mà ca đang dừng. */
    protected val restoreWindow: LoginPage by lazy { LoginPage(newSecondSession(Role.SYSTEM_ADMIN)).also { it.setViewport(1440, 900) } }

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

    protected fun blocked(step: Int, reason: String): Nothing = blockedAt(step, reason)

    /** Request do dev cung cấp trong [key]; chưa có thì ghi blocker và trả null. */
    protected fun devCall(key: String, step: Int, values: Map<String, String> = emptyMap()): ApiCall? {
        val text = EnvConfig.optional(key)
        if (text == null) {
            block("Bước $step cần dev cung cấp request $key")
            return null
        }
        return (ApiCall.parse(text) ?: blocked(step, "$key sai dạng \"METHOD /api/path [body]\"")).with(values)
    }

    /** Request do dev cung cấp trong [key]; thiếu, hoặc không có chỗ điền [required], thì Blocked để không gửi nhầm đối tượng. */
    protected fun confirmedCall(key: String, step: Int, values: Map<String, String>, vararg required: String): ApiCall {
        val missing = EnvConfig.optional(key)?.let { template -> required.filter { "{$it}" !in template } }.orEmpty()
        if (missing.isNotEmpty()) blocked(step, "$key cần có ${missing.joinToString { "{$it}" }}")
        return devCall(key, step, values) ?: blocked(step, "cần request $key")
    }

    /** Gọi cuối TC, sau khi mọi phần kiểm được đã đạt. */
    protected fun finishWithBlockers() {
        if (blockers.isNotEmpty()) abort<Nothing>("Blocked: " + blockers.joinToString(" | "))
    }

    /**
     * Chạy lần lượt các phần không phụ thuộc nhau: phần lỗi không chặn phần sau, để phần API vẫn được kiểm khi giao diện chưa đạt.
     * Mọi phần còn lại đều đạt thì TC mới kết thúc Blocked; phần bị chặn luôn được ghi log, kể cả khi TC Fail.
     */
    protected fun independently(vararg parts: () -> Unit) {
        val aborted = mutableListOf<TestAbortedException>()
        assertAll(parts.map { part ->
            Executable {
                try {
                    part()
                } catch (e: TestAbortedException) {
                    log.info("Phần chưa kiểm được: {}", e.message)
                    aborted += e
                }
            }
        })
        if (aborted.isNotEmpty()) throw TestAbortedException(aborted.mapNotNull { it.message }.distinct().joinToString(" | "))
    }

    /** [changed] chờ chữ của trang đổi theo ngôn ngữ mới. */
    protected fun changeLanguage(code: String, step: Int, changed: () -> Boolean) {
        navBar.clickLanguage(code)
        assertTrue(changed(), "Bước $step: chữ trang đổi sang $code")
    }

    /** Đổi ngôn ngữ và kiểm không tải lại trang, không phát sinh request `/api`. */
    protected fun changeLanguageOffline(view: BasePage, code: String, step: Int, changed: () -> Boolean) {
        waitForQuietNetwork(view)
        val document = view.documentIdentity()
        clearNetwork()
        changeLanguage(code, step, changed)
        view.waitUntil(NETWORK_WINDOW) { startedApiRequests().isNotEmpty() }
        val calls = startedApiRequests().map { it.method + " " + it.path }
        assertAll(
            { assertEquals(document, view.documentIdentity(), "Bước $step: không tải lại trang khi đổi sang $code") },
            { assertEquals(emptyList<String>(), calls, "Bước $step: request /api phát sinh khi đổi sang $code") },
        )
    }

    /** Đăng ký việc trả lại trước khi test đổi dữ liệu; chạy ngược thứ tự kể cả khi test lỗi. */
    protected fun onTeardown(name: String, action: () -> Unit) = restores.addFirst(Restore(name, action))

    @AfterEach
    fun restoreEnvironment() {
        val steps = restores.map { Executable { log.info("Trả lại: {}", it.name); it.action() } }
        restores.clear()
        assertAll("Trả lại môi trường", steps)
    }

    /** Đọc API khi trả dữ liệu: khác 200 hoặc mất kết nối là "chưa đọc được", để vòng chờ và bước báo ô còn lệch vẫn chạy tiếp. */
    protected fun readForRestore(read: () -> ApiResult): ApiResult? =
        try {
            read().takeIf { it.status == 200 }
        } catch (e: IllegalStateException) {
            log.warn("Trả lại: chưa đọc được API: {}", e.message)
            null
        }

    // ── Quyền nhóm ────────────────────────────────────────────────────────────

    /** Đúng [size] giá trị do dev cung cấp trong [key], cách nhau bằng `|`; thiếu hoặc sai số lượng thì Blocked. */
    protected fun devList(key: String, step: Int, size: Int): List<String> = devValues(key, step, size)

    /** Giá trị của 11 chức năng trong [key]. */
    internal fun permissionList(key: String, step: Int): Map<Permission, String> = PermissionMatrix.values(key, step)

    /** Mọi quyền của 4 nhóm theo khóa API. */
    protected fun permissionMatrices(step: Int): Map<String, Map<String, String>> {
        val response = UserApiClient(tokenOf(), apiOrigin).use { it.permissionGroups() }
        assertEquals(200, response.status, "Bước $step: GET /api/permission-groups")
        val matrices = PermissionGroupSpec.matrices(response)
        assertNotNull(matrices, "Bước $step: chưa nhận diện được schema GET /api/permission-groups")
        return matrices
    }

    /** Mọi nhóm phải ở quyền mặc định trước khi chạy; khác thì Blocked, không tự sửa. Trả quyền đang có. */
    protected fun requireDefaultPermissions(): Map<String, Map<String, String>> = defaultPermissions(1)

    private fun defaultPermissions(step: Int): Map<String, Map<String, String>> {
        val defaults = PermissionMatrix.defaults(permissionList(PermissionMatrix.API_KEYS, step), devList(PermissionMatrix.API_LEVELS, step, PermissionGroupsPage.GROUPS_EN.size))
        val current = permissionMatrices(step)
        val wrong = PermissionMatrix.differences(defaults, current)
        if (wrong.isNotEmpty()) blocked(step, "quyền nhóm khác mặc định: ${wrong.joinToString()}")
        return current
    }

    /**
     * Bộ đổi quyền nhóm trên [view]. Chỉ có khi đúng web QA, đã bật cờ cho phép và 4 nhóm đang ở mặc định, vì quyền áp cho mọi tài khoản của nhóm.
     * [namesKey] là khóa chứa tên các dòng quyền ở ngôn ngữ mà [view] đang hiện.
     */
    internal fun permissionEditor(view: PermissionGroupsPage, step: Int, namesKey: String = PermissionMatrix.EN_NAMES): PermissionEditor {
        qaOrigin()
        if (!EnvConfig.boolean(PERMISSION_CHANGE, false)) blocked(step, "cần $PERMISSION_CHANGE=true: đổi quyền ảnh hưởng mọi tài khoản của nhóm")
        val keys = permissionList(PermissionMatrix.API_KEYS, step)
        return PermissionEditor(view, defaultPermissions(step), keys, { permissionList(namesKey, step) }, object : PermissionSession {
            override fun read() = readForRestore { UserApiClient(tokenOf(), qaOrigin()).use { it.permissionGroups() } }?.let(PermissionGroupSpec::matrices)
            override fun onTeardown(name: String, action: () -> Unit) = this@BlockerTest.onTeardown(name, action)
            override fun restorePage() = restoreWindow
            override fun openRestoreGroups() = openPermissionGroups(restoreWindow, "Trả lại")
        })
    }

    /** Chờ bảng của [view] tải xong sau thao tác tìm, lọc: mọi request tới [apiPrefix] đã có response và [snapshot] giữ nguyên [STABLE] ms. */
    protected fun settle(view: BasePage, apiPrefix: String, snapshot: () -> Any?, action: () -> Unit) {
        clearNetwork()
        action()
        view.waitUntil(RELOAD_WINDOW) { startedRequests().any { it.path.startsWith(apiPrefix) } }
        waitForQuietNetwork(view)
        view.waitUntil { allAnswered(apiPrefix) }
        var previous = snapshot()
        var since = System.nanoTime()
        view.waitUntil {
            val now = snapshot()
            if (now != previous) {
                previous = now
                since = System.nanoTime()
            }
            TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - since) >= STABLE
        }
    }

    /** Mọi request tới [apiPrefix] từ lần `clearNetwork` gần nhất đã có response hoặc đã báo lỗi. */
    protected fun allAnswered(apiPrefix: String): Boolean =
        pendingRequests().none { it.path.startsWith(apiPrefix) }

    /**
     * Trang ở tab của [view] đã tải xong: request đã yên và mọi request `/api` có phản hồi. Gọi trước khi kết luận một nút bị khóa
     * hoặc không có, vì trang đang chờ quyền cũng khóa nút.
     */
    protected fun assertPageSettled(view: BasePage, step: Int) {
        waitForQuietNetwork(view)
        assertTrue(view.waitUntil(OPEN_LIMIT) { allAnswered("/api/") }, "Bước $step: request tải trang có phản hồi")
    }

    /** Chờ request đang chạy từ lúc mở trang xong để không tính nhầm cho thao tác sắp kiểm. */
    protected fun waitForQuietNetwork(view: BasePage): Boolean = view.waitUntil {
        val previous = startedApiRequests().lastOrNull()
        previous == null || TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - previous.observedAtNanos) >= NETWORK_IDLE
    }

    protected fun displayDate(date: LocalDate): String = DATE.format(date)

    protected val today: LocalDate get() = LocalDate.now(TimeText.VN_ZONE)

    private fun startedApiRequests() = startedRequests().filter { it.path.startsWith("/api/") }

    protected companion object {
        const val EN = "EN"
        const val VI = "VI"
        const val OPEN_LIMIT = 10_000L
        val FAR_DATE: LocalDate = LocalDate.of(2027, 12, 31)
        private val DATE = DateTimeFormatter.ofPattern("dd/MM/uuuu")
        private const val PERMISSION_CHANGE = "SF_TCUSER_PERMISSION_CHANGE"
        private const val NETWORK_IDLE = 1_000L
        private const val NETWORK_WINDOW = 1_500L
        private const val RELOAD_WINDOW = 1_500L
        private const val STABLE = 500L
    }
}
