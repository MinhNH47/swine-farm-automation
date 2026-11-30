package com.nextrobotics.swinefarm.core.config

/** Nhóm quyền trên web và tiền tố biến môi trường chứa tài khoản tương ứng. */
enum class Role(private val prefix: String) {
    SYSTEM_ADMIN("SF_ADMIN"),
    FARM_MANAGER("SF_FM"),
    PIGPRO("SF_PIGPRO"),
    OPERATOR("SF_OP");

    val userKey: String get() = "${prefix}_USER"
    val passKey: String get() = "${prefix}_PASS"
}
