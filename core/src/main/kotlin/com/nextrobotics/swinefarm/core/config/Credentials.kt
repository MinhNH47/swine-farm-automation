package com.nextrobotics.swinefarm.core.config

/** Tài khoản đăng nhập; [toString] che mật khẩu để không lộ ra log hay báo cáo. */
data class Credentials(val username: String, val password: String) {
    override fun toString(): String = "Credentials(username=$username, password=***)"
}
