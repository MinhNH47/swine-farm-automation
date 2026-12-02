package com.nextrobotics.swinefarm.data.fixture

/** Dữ liệu cố ý bị từ chối, lấy từ TCLOG_006–007. */
object LoginNegativeData {
    const val WRONG_PASSWORD = "Sai@12345"
    const val UNREGISTERED_USERNAME = "qa.chuadangky01@example.com"
    const val UNREGISTERED_PASSWORD = "Test@12345"

    val INVALID_PASSWORDS = listOf("Test@12", "Aa1@Aa1@Aa1@Aa1@Aa1@Aa1@Aa1@Aa1@X", "Mậtkhẩu@123")
    val MALFORMED_USERNAMES = listOf("admin", "admin@", "@example.com", "abcde@cpf.co.th")
    private const val LONG_USERNAME = "loginboundarysampleonlyabcdefg"
    private const val TEST_DOMAIN = "example.com"

    val USERNAME_LENGTHS = linkedMapOf(
        5 to "abcde@example.com",
        6 to "abcdef@example.com",
        30 to "$LONG_USERNAME@$TEST_DOMAIN",
        31 to "${LONG_USERNAME}h@$TEST_DOMAIN",
    )
    val INVALID_DOTS = listOf("abc..def@example.com", ".abcdef@example.com", "abcdef.@example.com", "abc_def@example.com")
    const val VALID_SINGLE_DOT = "abc.def1@example.com"
    val OVERLONG_FIELD = "a".repeat(300)
}
