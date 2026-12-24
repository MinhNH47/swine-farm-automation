package com.nextrobotics.swinefarm.tests.security

import com.nextrobotics.swinefarm.api.spec.UserListSpec
import com.nextrobotics.swinefarm.api.spec.UserListSpec.Account
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.tests.user.UserTestSupport
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Tag
import java.util.concurrent.TimeUnit

/** Điều kiện chạy chung của TCSEC. Không lưu ảnh, video, trace vì phiên giữ token và mật khẩu. */
@Tag("TCSEC")
abstract class SecurityTestSupport : UserTestSupport() {

    /** null khi origin chưa được xác nhận là QA: không gửi cả request kiểm kết nối. */
    override val serverUrl: String?
        get() = EnvConfig.baseUrl.takeIf { it == EnvConfig.optional("SF_CAM_QA_ORIGIN")?.trimEnd('/') }

    override val apiOrigin: String get() = qaOrigin()

    /**
     * Gọi [clean] tới khi trả true. [clean] đọc lại dữ liệu, còn lệch thì sửa rồi trả false, chưa đọc được cũng trả false.
     * Khi [uncertain] thì theo dõi hết [LATE_WRITE] dù dữ liệu đang đúng.
     */
    protected fun restoreUntilClean(uncertain: Boolean, failure: String, clean: () -> Boolean) {
        val started = System.nanoTime()
        val restored = cleanWithin(if (uncertain) LATE_WRITE else 0, RESTORE_LIMIT, { millisSince(started) }, ::restorePause, clean)
        assertTrue(restored, "Trả lại: $failure, cần kiểm tay")
    }

    /** Điều kiện tự đúng khi đủ giờ: để `waitUntil` hết giờ thì mất kết nối sẽ ngắt vòng dọn trước câu báo kiểm tay. */
    private fun restorePause() {
        val started = System.nanoTime()
        navBar.waitUntil(RESTORE_PAUSE * 5) { millisSince(started) >= RESTORE_PAUSE }
    }

    private fun millisSince(started: Long): Long = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - started)

    /** Gửi request trả dữ liệu; false khi bị từ chối hoặc mất kết nối, vòng [restoreUntilClean] sẽ thử lại. */
    protected fun sendForRestore(request: () -> ApiResult): Boolean =
        try {
            request().isSuccess
        } catch (e: IllegalStateException) {
            log.warn("Trả lại: request chưa hoàn tất: {}", e.message)
            false
        }

    protected fun hasRole(account: Account, role: Role): Boolean = UserListSpec.roleKey(account.role) == UserListSpec.roleKey(role.name)

    /** Điều kiện của ca có request ghi: đúng origin QA, tài khoản thử không ai dùng chung và đúng nhóm, quyền 4 nhóm ở mặc định. */
    protected fun requireWriteRun(vararg roles: Role): String {
        val origin = qaOrigin()
        if (!EnvConfig.boolean("SF_TCSEC_ACCOUNTS_DEDICATED", false)) {
            blocked(1, "cần xác nhận SF_OP_USER, SF_FM_USER là tài khoản thử riêng trong lúc chạy (SF_TCSEC_ACCOUNTS_DEDICATED=true)")
        }
        roles.forEach { role -> if (!hasRole(accountOf(role), role)) blocked(1, "tài khoản ${role.userKey} phải thuộc nhóm ${role.name}") }
        requireDefaultPermissions()
        return origin
    }

    private companion object {
        const val LATE_WRITE = 20_000L
        const val RESTORE_LIMIT = 30_000L
        const val RESTORE_PAUSE = 1_500L
    }
}
