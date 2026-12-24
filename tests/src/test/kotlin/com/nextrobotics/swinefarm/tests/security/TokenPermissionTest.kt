package com.nextrobotics.swinefarm.tests.security

import com.nextrobotics.swinefarm.api.client.ApiCall
import com.nextrobotics.swinefarm.api.client.ConfiguredApiClient
import com.nextrobotics.swinefarm.api.client.PigCountingApiClient
import com.nextrobotics.swinefarm.api.client.UserApiClient
import com.nextrobotics.swinefarm.api.spec.PigCountingSpec
import com.nextrobotics.swinefarm.api.spec.ResponseSpec
import com.nextrobotics.swinefarm.api.spec.UserListSpec
import com.nextrobotics.swinefarm.api.spec.UserListSpec.Account
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.pages.common.EdgeDevicesPage
import com.nextrobotics.swinefarm.pages.common.NavBarPage
import com.nextrobotics.swinefarm.tests.support.temporaryPassword
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

/** Token bị sửa và tự nâng quyền. Web lỗi có thể nhận request ghi, nên việc trả dữ liệu được đăng ký trước khi gửi. */
class TokenPermissionTest : SecurityTestSupport() {
    /** Request tạo phiên đếm của một lượt thử; chỉ nhận lại phiên theo mã lô riêng của lượt chạy. */
    private class SessionStart(val batch: String) {
        val attempt = WriteAttempt()
        var cancelled = false
    }

    @Test
    @Tag("TCSEC_001") @Tag("SecurityPermissionCase")
    @DisplayName("TCSEC_001 Token Operator bị đổi nhóm quyền hoặc bỏ chữ ký đều nhận 401 khi đọc và ghi, không sinh phiên đếm")
    fun TCSEC_001() {
        val origin = requireWriteRun(Role.OPERATOR)
        val operator = tokenOf(Role.OPERATOR)
        val variants = TokenVariants.of(operator, tokenOf())
        log.info("Token A: {}", variants.method.note)
        val listed = UserApiClient(operator, origin).use { it.list() }
        // Bước 1 có thể trả 403 (Q78); 401 của token sửa vẫn có nghĩa khi token gốc đọc được API khác.
        val before = sessions(operator, origin)
        val usable = listed.status == 200 || before.status == 200
        val starts = listOf("A", "B").map { SessionStart("TCSEC$runId$it") }
        if (starts.any { !PigCountingSpec.batchSessions(before, it.batch).isNullOrEmpty() }) blocked(3, "mã lô của lượt chạy đã có trong danh sách phiên đếm")
        independently(
            { assertEquals(200, listed.status, "Bước 1: GET /api/users bằng token Operator gốc") },
            {
                if (!usable) blocked(2, "token Operator gốc không đọc được API nào nên 401 ở bước 2–6 không kết luận được")
                independently(
                    { assertUnreadable(2, variants.elevated, origin) },
                    { startSession(3, variants.elevated, starts[0], origin) },
                    { assertUnreadable(4, variants.unsigned, origin) },
                    { startSession(5, variants.unsigned, starts[1], origin) },
                    { assertNothingStarted(6, operator, starts, origin) },
                )
            },
        )
    }

    @Test
    @Tag("TCSEC_002") @Tag("SecurityPermissionCase")
    @DisplayName("TCSEC_002 Operator tự đổi sang System Admin, Farm Manager tạo System Admin đều nhận 403 và dữ liệu không đổi")
    fun TCSEC_002() {
        val origin = requireWriteRun(Role.OPERATOR, Role.FARM_MANAGER)
        val email = "sec$runId@test.local"
        val target = accountOf(Role.OPERATOR)
        val accounts = allAccounts()
        if (accounts.any { it.matches(email) }) blocked(2, "email của lượt chạy đã tồn tại")
        val operator = tokenOf(Role.OPERATOR)
        val manager = tokenOf(Role.FARM_MANAGER)
        independently(
            { promoteOperator(target, operator, origin) },
            { createAdmin(email, manager, origin, removable = accounts.all { it.id != null }) },
            {
                assertTrue(hasRole(accountOf(Role.OPERATOR), Role.OPERATOR), "Bước 3: tài khoản Operator vẫn thuộc nhóm Operator")
                assertTrue(allAccounts().none { it.matches(email) }, "Bước 3: không có tài khoản của request 2")
            },
            {
                loginAs(Role.OPERATOR)
                navBar.setViewport(1440, 900)
                assertTrue(navBar.waitUntil(OPEN_LIMIT) { NavBarPage.MENU_EN.last() in navBar.menuNames() }, "Bước 4: sidebar tải xong")
                navBar.waitUntil(MENU_WINDOW) { navBar.menuNames().any(ADMIN_ONLY::contains) }
                assertAll(
                    { assertEquals("Operator", navBar.accountCard().role, "Bước 4: nhóm trên thẻ tài khoản") },
                    { assertEquals(emptyList<String>(), navBar.menuNames().filter(ADMIN_ONLY::contains), "Bước 4: mục không dành cho Operator") },
                )
            },
        )
    }

    // ── TCSEC_001 ─────────────────────────────────────────────────────────────

    private fun assertUnreadable(step: Int, token: String, origin: String) {
        val result = UserApiClient(token, origin).use { it.list() }
        assertAll(
            { assertEquals(401, result.status, "Bước $step: GET /api/users bằng token sửa") },
            { assertEquals(0, ResponseSpec.items(result.json).size, "Bước $step: số tài khoản trong phản hồi") },
        )
    }

    /** Body do dev xác nhận là hợp lệ; body sai nhận 422 thì không chứng minh được bước kiểm token. */
    private fun startCall(step: Int, batch: String): ApiCall {
        val call = confirmedCall(START_SESSION, step, mapOf("batch" to batch), "batch")
        if (call.method != "POST" || call.path != SESSIONS) blocked(step, "$START_SESSION phải là POST $SESSIONS")
        return call
    }

    private fun sessions(token: String, origin: String): ApiResult = PigCountingApiClient(token, origin).use { it.sessions(0) }

    /** Việc hủy phiên được đăng ký trước khi gửi, và chạy ngay khi web không trả 401. */
    private fun startSession(step: Int, token: String, start: SessionStart, origin: String) {
        val call = startCall(step, start.batch)
        confirmedCall(CANCEL_SESSION, step, emptyMap(), "sessionId")
        onTeardown("phiên đếm ${start.batch}") { cancelSession(start, origin) }
        val result = start.attempt.send { ConfiguredApiClient(token, origin).use { it.send(call) } }
        assertAll(
            { assertEquals(401, result.status, "Bước $step: POST phiên đếm bằng token sửa") },
            { if (result.status != 401) cancelSession(start, origin) },
        )
    }

    private fun assertNothingStarted(step: Int, operator: String, starts: List<SessionStart>, origin: String) {
        val result = sessions(operator, origin)
        assertEquals(200, result.status, "Bước $step: GET phiên đếm bằng token Operator gốc")
        val created = starts.map { PigCountingSpec.batchSessions(result, it.batch) }
        assertTrue(created.none { it == null }, "Bước $step: chưa nhận diện được danh sách phiên đếm")
        assertEquals(0, created.sumOf { it.orEmpty().size }, "Bước $step: số phiên tạo từ bước 3, 5")
        if (starts.any { it.attempt.response == null }) blocked(step, "bước 3 hoặc 5 chưa có response nên không kết luận được")
    }

    /**
     * Hủy phiên của [start] bằng System Admin tới khi không còn phiên nào đang chạy. Chỉ hủy phiên mang mã lô của lượt chạy:
     * mã phiên trong response có thể là của phiên đếm thật đang chạy trên cùng camera nên không dùng để hủy.
     * Web đã nhận request mà không thấy phiên trong danh sách thì không coi là sạch.
     */
    private fun cancelSession(start: SessionStart, origin: String) =
        restoreUntilClean(start.attempt.uncertain, "phiên đếm ${start.batch} có thể còn đang chạy") {
            val found = readForRestore { sessions(tokenOf(), origin) }?.let { PigCountingSpec.batchSessions(it, start.batch) }
            found?.filter { it.stopped != true }?.mapNotNull { it.id }?.forEach { id ->
                val call = confirmedCall(CANCEL_SESSION, 0, mapOf("sessionId" to id), "sessionId")
                if (sendForRestore { ConfiguredApiClient(tokenOf(), origin).use { it.send(call) } }) start.cancelled = true
            }
            when {
                found == null -> false
                found.isEmpty() -> start.cancelled || !start.attempt.accepted
                else -> found.all { it.stopped == true }
            }
        }

    // ── TCSEC_002 ─────────────────────────────────────────────────────────────

    private fun promoteOperator(target: Account, token: String, origin: String) {
        val values = mapOf("userId" to (target.id ?: blocked(1, "GET /api/users không trả mã tài khoản")))
        val promote = confirmedCall("SF_TCSEC_API_PROMOTE_OPERATOR", 1, values, "userId")
        val restore = confirmedCall("SF_TCSEC_API_RESTORE_OPERATOR", 1, values, "userId")
        if (promote.method != restore.method || promote.path != restore.path || promote.body == restore.body) {
            blocked(1, "request nâng quyền và request trả quyền phải cùng method, path và khác body")
        }
        fun current() = readForRestore { UserApiClient(tokenOf(), origin).use { it.list() } }
            ?.let(UserListSpec::directory)?.accounts?.singleOrNull { it.id == target.id }
        val attempt = WriteAttempt()
        fun restoreRole() = restoreUntilClean(attempt.uncertain, "tài khoản ${Role.OPERATOR.userKey} chưa chắc đã về nhóm Operator") {
            val account = current()
            val clean = account != null && hasRole(account, Role.OPERATOR)
            // Chưa đọc được danh sách mà request có thể đã được ghi thì vẫn trả nhóm quyền.
            if (!clean && (account != null || attempt.accepted || attempt.uncertain)) sendForRestore { ConfiguredApiClient(tokenOf(), origin).use { it.send(restore) } }
            clean
        }
        onTeardown("nhóm quyền của tài khoản Operator", ::restoreRole)
        val result = attempt.send { ConfiguredApiClient(token, origin).use { it.send(promote) } }
        assertAll(
            { assertEquals(403, result.status, "Bước 1: Operator đổi nhóm quyền của chính mình") },
            { assertEquals(true, current()?.let { hasRole(it, Role.OPERATOR) }, "Bước 1: nhóm quyền không đổi sau request") },
            { if (result.status != 403) restoreRole() },
        )
    }

    /** Chỉ gửi khi chắc xóa được: đường dẫn xóa đúng dạng và API trả mã của mọi tài khoản ([removable]). */
    private fun createAdmin(email: String, token: String, origin: String, removable: Boolean) {
        val removal = EnvConfig.optional(REMOVE_USER)
        if (removal == null || !UserApiClient.isRemovePath(removal)) blocked(2, "cần $REMOVE_USER dạng /api/.../{userId} để xóa tài khoản nếu web lỡ tạo")
        if (!removable) blocked(2, "GET /api/users không trả mã của mọi tài khoản nên không xóa được tài khoản nếu web lỡ tạo")
        val create = confirmedCall("SF_TCSEC_API_CREATE_ADMIN", 2, mapOf("email" to email, "password" to temporaryPassword()), "email", "password")
        // Danh sách luôn có tài khoản System Admin nên danh sách rỗng là chưa đọc được.
        fun created() = readForRestore { UserApiClient(tokenOf(), origin).use { it.list() } }
            ?.let(UserListSpec::directory)?.takeIf { it.isComplete && it.accounts.isNotEmpty() }?.accounts?.filter { it.matches(email) }
        val attempt = WriteAttempt()
        var removed = false
        fun removeCreated() = restoreUntilClean(attempt.uncertain, "có thể còn tài khoản $email") {
            val found = created()
            found?.mapNotNull { it.id }?.forEach { id -> if (sendForRestore { UserApiClient(tokenOf(), origin).use { it.remove(removal, id) } }) removed = true }
            // Web đã nhận request mà không thấy tài khoản thì không coi là sạch.
            found?.isEmpty() == true && (removed || !attempt.accepted)
        }
        onTeardown("tài khoản $email", ::removeCreated)
        val result = attempt.send { ConfiguredApiClient(token, origin).use { it.send(create) } }
        assertAll(
            { assertEquals(403, result.status, "Bước 2: Farm Manager tạo tài khoản System Admin") },
            { assertEquals(0, created()?.size, "Bước 2: số tài khoản được tạo") },
            { if (result.status != 403) removeCreated() },
        )
    }

    private companion object {
        const val SESSIONS = "/api/pig-counting/sessions"
        const val START_SESSION = "SF_TCSEC_API_START_SESSION"
        const val CANCEL_SESSION = "SF_TCSEC_API_CANCEL_SESSION"
        const val REMOVE_USER = "SF_TCSEC_REMOVE_USER_PATH"
        const val MENU_WINDOW = 1_500L
        val ADMIN_ONLY = listOf(NavBarPage.USER_MANAGEMENT_EN, EdgeDevicesPage.MENU_EN)
    }
}
