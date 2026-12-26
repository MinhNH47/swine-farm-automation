package com.nextrobotics.swinefarm.tests.support

import java.security.SecureRandom

private const val LENGTH = 16
private val ALPHABET = ('a'..'z') + ('A'..'Z') + ('0'..'9')

/** Mật khẩu cho tài khoản tạm, đúng quy tắc 8–32 ký tự Latin; chỉ giữ trong bộ nhớ (PB-016). */
internal fun temporaryPassword(): String {
    val random = SecureRandom()
    return "Qa1@" + List(LENGTH) { ALPHABET[random.nextInt(ALPHABET.size)] }.joinToString("")
}
