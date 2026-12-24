package com.nextrobotics.swinefarm.tests.security

import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.tests.user.UserTestSupport
import org.junit.jupiter.api.Tag

/** Điều kiện chạy chung của TCSEC. Không lưu ảnh, video, trace vì phiên giữ token và mật khẩu. */
@Tag("TCSEC")
abstract class SecurityTestSupport : UserTestSupport() {

    /** null khi origin chưa được xác nhận là QA: không gửi cả request kiểm kết nối. */
    override val serverUrl: String?
        get() = EnvConfig.baseUrl.takeIf { it == EnvConfig.optional("SF_CAM_QA_ORIGIN")?.trimEnd('/') }

    /** Điều kiện của ca có request ghi: đúng origin QA, tài khoản thử không ai dùng chung, quyền 4 nhóm ở mặc định. */
    protected fun requireWriteRun(): String {
        val origin = qaOrigin()
        if (!EnvConfig.boolean("SF_TCSEC_ACCOUNTS_DEDICATED", false)) {
            blocked(1, "cần xác nhận SF_OP_USER, SF_FM_USER là tài khoản thử riêng trong lúc chạy (SF_TCSEC_ACCOUNTS_DEDICATED=true)")
        }
        requireDefaultPermissions()
        return origin
    }
}
