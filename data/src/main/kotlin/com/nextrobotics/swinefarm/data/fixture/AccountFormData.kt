package com.nextrobotics.swinefarm.data.fixture

/** Giá trị mà hộp thêm người dùng phải từ chối, theo Data input của TCUSER_014 và TCUSER_015. Khóa là lý do sai, dùng trong thông báo. */
object AccountFormData {
    /** Chuỗi 7 ký tự nhập ở chế độ VI. */
    const val SHORT_PASSWORD = "Test@12"

    /** Chuỗi chỉ có chữ cái, gửi cả qua API. */
    const val LETTERS_ONLY = "abcdefgh"

    val INVALID_PASSWORDS = linkedMapOf(
        "mật khẩu có 7 ký tự" to SHORT_PASSWORD,
        "mật khẩu có dấu" to "Mậtkhẩu@123",
        "mật khẩu có khoảng trắng đầu" to " Test@1234",
        "mật khẩu có khoảng trắng cuối" to "Test@1234 ",
        "mật khẩu có 33 ký tự" to "Test@1234567890123456789012345678",
        "mật khẩu không có số, ký hiệu" to LETTERS_ONLY,
        "mật khẩu không có ký hiệu" to "Test1234",
        "mật khẩu không có số" to "Test@abcd",
    )

    val INVALID_EMAILS = linkedMapOf(
        "email thiếu tên miền" to "admin@",
        "email có tên miền thiếu dấu chấm" to "admin@cpf",
        "email có phần trước @ dài 5 ký tự" to "qa123@example.com",
        "email có 2 dấu chấm liền" to "an..nguyen@cpf.co.th",
        "email bắt đầu bằng dấu chấm" to ".annguyen@cpf.co.th",
    )
}
