package com.nextrobotics.swinefarm.data.fixture

/** Dữ liệu cố ý bị từ chối, lấy từ TCLOG_006–007. */
object LoginNegativeData {
    const val WRONG_PASSWORD = "Sai@12345"
    const val UNREGISTERED_USERNAME = "qa.chuadangky01@example.com"
    const val UNREGISTERED_PASSWORD = "Test@12345"

    val INVALID_PASSWORDS = listOf("Test@12", "Aa1@Aa1@Aa1@Aa1@Aa1@Aa1@Aa1@Aa1@X", "Mậtkhẩu@123")
    val MALFORMED_USERNAMES = listOf("admin", "admin@", "@example.com", "abcde@cpf.co.th")

    val USERNAME_LENGTHS = linkedMapOf(
        5 to "abcde@example.com",
        6 to "abcdef@example.com",
        30 to "abcdefghij0123456789abcdefghij@example.com",
        31 to "abcdefghij0123456789abcdefghijk@example.com",
    )
    val INVALID_DOTS = listOf("abc..def@example.com", ".abcdef@example.com", "abcdef.@example.com", "abc_def@example.com")
    const val VALID_SINGLE_DOT = "abc.def1@example.com"
    /** Dấu câu và thẻ HTML trơ dùng để kiểm giá trị hiển thị dưới dạng chữ. */
    val UNUSUAL_LOGIN_INPUTS = listOf(
        "QA sample with ' and \" punctuation",
        "<qa-sample>plain text</qa-sample>",
        "a".repeat(300),
    )
}
