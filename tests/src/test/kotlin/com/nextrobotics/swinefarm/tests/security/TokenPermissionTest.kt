package com.nextrobotics.swinefarm.tests.security

import com.nextrobotics.swinefarm.api.client.ApiCall
import com.nextrobotics.swinefarm.api.client.ConfiguredApiClient
import com.nextrobotics.swinefarm.api.client.PigCountingApiClient
import com.nextrobotics.swinefarm.api.client.UserApiClient
import com.nextrobotics.swinefarm.api.spec.PigCountingSpec
import com.nextrobotics.swinefarm.api.spec.PigCountingSpec.BatchSession
import com.nextrobotics.swinefarm.api.spec.ResponseSpec
import com.nextrobotics.swinefarm.api.spec.UserListSpec
import com.nextrobotics.swinefarm.api.spec.UserListSpec.Account
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.pages.common.NavBarPage
import com.nextrobotics.swinefarm.tests.support.temporaryPassword
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull

/** Token bị sửa và tự nâng quyền. Web lỗi có thể nhận request ghi, nên việc trả dữ liệu được đăng ký trước khi gửi. */
class TokenPermissionTest : SecurityTestSupport() {
    private val batches = listOf("TCSEC${runId}A", "TCSEC${runId}B")

    @Test
    @Tag("TCSEC_001") @Tag("SecurityPermissionCase")
    @DisplayName("TCSEC_001 Token Operator bị đổi nhóm quyền hoặc bỏ chữ ký đều nhận 401 khi đọc và ghi, không sinh phiên đếm")
    fun TCSEC_001() {
        val origin = requireWriteRun()
        val operator = tokenOf(Role.OPERATOR)
        val variants = TokenVariants.of(operator, tokenOf())
        log.info("Token A: {}", variants.method.note)
        val listed = UserApiClient(operator, origin).use { it.list() }
        // 401 của token sửa chỉ có nghĩa khi token gốc còn dùng được.
        if (listed.status != 200 && sessions(operator, origin).status != 200) blocked(1, "token Operator gốc không đọc được API nào")
        var sent = 0
        fun start(step: Int, token: String, batch: String) {
            val call = startCall(step, batch)
            confirmedCall(CANCEL_SESSION, step, emptyMap(), "sessionId")
            if (sent++ == 0) onTeardown("phiên đếm của lượt chạy") { cancelSessions(origin) }
            val result = ConfiguredApiClient(token, origin).use { it.send(call) }
            assertAll(
                { assertEquals(401, result.status, "Bước $step: POST phiên đếm bằng token sửa") },
                { if (result.status != 401) cancelSessions(origin) },
            )
        }
        independently(
            { assertEquals(200, listed.status, "Bước 1: GET /api/users bằng token Operator gốc") },
            { assertUnreadable(2, variants.elevated, origin) },
            { start(3, variants.elevated, batches[0]) },
            { assertUnreadable(4, variants.unsigned, origin) },
            { start(5, variants.unsigned, batches[1]) },
            {
                val result = sessions(operator, origin)
                assertEquals(200, result.status, "Bước 6: GET phiên đếm bằng token Operator gốc")
                val created = ownSessions(result)
                assertNotNull(created, "Bước 6: chưa nhận diện được danh sách phiên đếm")
                assertEquals(0, created.size, "Bước 6: số phiên tạo từ bước 3, 5")
                if (sent < batches.size) blocked(6, "chưa gửi đủ request của bước 3 và 5 nên không kết luận được")
            },
        )
    }

    @Test
    @Tag("TCSEC_002") @Tag("SecurityPermissionCase")
    @DisplayName("TCSEC_002 Operator tự đổi sang System Admin, Farm Manager tạo System Admin đều nhận 403 và dữ liệu không đổi")
    fun TCSEC_002() {
        val origin = requireWriteRun()
        val email = "sec$runId@test.local"
        val target = accountOf(Role.OPERATOR)
        if (!isOperator(target)) blocked(1, "tài khoản SF_OP_USER phải thuộc nhóm Operator")
        if (allAccounts().any { it.matches(email) }) blocked(2, "email của lượt chạy đã tồn tại")
        val operator = tokenOf(Role.OPERATOR)
        val manager = tokenOf(Role.FARM_MANAGER)
        independently(
            { promoteOperator(target, operator, origin) },
            { createAdmin(email, manager, origin) },
            {
                assertTrue(isOperator(accountOf(Role.OPERATOR)), "Bước 3: tài khoản Operator vẫn thuộc nhóm Operator")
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

    private fun ownSessions(result: ApiResult): List<BatchSession>? =
        batches.flatMap { PigCountingSpec.batchSessions(result, it) ?: return null }

    /** Hủy phiên đang chạy mang mã lô của lượt chạy bằng System Admin rồi đọc lại. */
    private fun cancelSessions(origin: String) {
        fun running() = readForRestore { sessions(tokenOf(), origin) }?.let(::ownSessions)?.filter { it.running }
        running()?.forEach { session ->
            val call = confirmedCall(CANCEL_SESSION, 0, mapOf("sessionId" to session.id), "sessionId")
            readForRestore { ConfiguredApiClient(tokenOf(), origin).use { it.send(call) } }
        }
        assertEquals(0, running()?.size, "Trả lại: còn phiên đếm ${batches.joinToString()} đang chạy hoặc chưa đọc được danh sách, cần kiểm tay")
    }

    // ── TCSEC_002 ─────────────────────────────────────────────────────────────

    private fun promoteOperator(target: Account, token: String, origin: String) {
        val values = mapOf("userId" to (target.id ?: blocked(1, "GET /api/users không trả mã tài khoản")))
        val promote = confirmedCall("SF_TCSEC_API_PROMOTE_OPERATOR", 1, values, "userId")
        val restore = confirmedCall("SF_TCSEC_API_RESTORE_OPERATOR", 1, values, "userId")
        if (promote.method != restore.method || promote.path != restore.path || promote.body == restore.body) {
            blocked(1, "request nâng quyền và request trả quyền phải cùng method, path và khác body")
        }
        fun trackedRole() = readForRestore { UserApiClient(tokenOf(), origin).use { it.list() } }
            ?.let(UserListSpec::directory)?.accounts?.singleOrNull { it.id == target.id }
        fun restoreRole() {
            if (trackedRole()?.let(::isOperator) != true) readForRestore { ConfiguredApiClient(tokenOf(), origin).use { it.send(restore) } }
            assertEquals(true, trackedRole()?.let(::isOperator), "Trả lại: tài khoản SF_OP_USER chưa về nhóm Operator, cần sửa bằng tay")
        }
        onTeardown("nhóm quyền của tài khoản Operator", ::restoreRole)
        val result = ConfiguredApiClient(token, origin).use { it.send(promote) }
        assertAll(
            { assertEquals(403, result.status, "Bước 1: Operator đổi nhóm quyền của chính mình") },
            { assertEquals(true, trackedRole()?.let(::isOperator), "Bước 1: nhóm quyền không đổi sau request") },
            { if (result.status != 403) restoreRole() },
        )
    }

    private fun createAdmin(email: String, token: String, origin: String) {
        val removal = EnvConfig.optional(REMOVE_USER) ?: blocked(2, "cần $REMOVE_USER để xóa tài khoản nếu web lỡ tạo")
        val create = confirmedCall("SF_TCSEC_API_CREATE_ADMIN", 2, mapOf("email" to email, "password" to temporaryPassword()), "email", "password")
        fun created() = readForRestore { UserApiClient(tokenOf(), origin).use { it.list() } }
            ?.let(UserListSpec::directory)?.takeIf { it.isComplete }?.accounts?.filter { it.matches(email) }
        fun removeCreated() {
            created()?.mapNotNull { it.id }?.forEach { id -> readForRestore { UserApiClient(tokenOf(), origin).use { it.remove(removal, id) } } }
            assertEquals(0, created()?.size, "Trả lại: còn tài khoản $email hoặc chưa đọc được danh sách, cần kiểm tay")
        }
        onTeardown("tài khoản $email", ::removeCreated)
        val result = ConfiguredApiClient(token, origin).use { it.send(create) }
        assertAll(
            { assertEquals(403, result.status, "Bước 2: Farm Manager tạo tài khoản System Admin") },
            { assertEquals(0, created()?.size, "Bước 2: số tài khoản được tạo") },
            { if (result.status != 403) removeCreated() },
        )
    }

    private fun isOperator(account: Account): Boolean = UserListSpec.roleKey(account.role) == "operator"

    private companion object {
        const val SESSIONS = "/api/pig-counting/sessions"
        const val START_SESSION = "SF_TCSEC_API_START_SESSION"
        const val CANCEL_SESSION = "SF_TCSEC_API_CANCEL_SESSION"
        const val REMOVE_USER = "SF_TCSEC_REMOVE_USER_PATH"
        const val MENU_WINDOW = 1_500L
        val ADMIN_ONLY = listOf(NavBarPage.USER_MANAGEMENT_EN, "Edge Devices")
    }
}
