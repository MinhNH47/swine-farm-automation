package com.nextrobotics.swinefarm.tests.login

import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.nextrobotics.swinefarm.api.spec.LoginResponseSpec
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.data.fixture.LoginNegativeData
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/** Kiểm cách nhận diện lỗi nội bộ của TCLOG_026 trên phản hồi giả, không gọi mạng. */
class LoginResponseOfflineTest {
    @Test
    fun sqlAndStackTraceAreInternalErrors() {
        val leaks = listOf(
            "(psycopg.errors.X) boom\n[SQL: SELECT users.id FROM users WHERE users.email = %(email_1)s]",
            "SELECT id, email FROM users",
            "select * from users where email = 'a'",
            "INSERT INTO sessions (id) VALUES (1)",
            "update users set last_login = now()",
            "delete from sessions where id = 1",
            "syntax error at or near \"OR\"",
            "You have an error in your SQL syntax",
            "Traceback (most recent call last):",
            "File \"/app/auth.py\", line 42, in login",
            "Error: boom\n    at Object.<anonymous> (/app/server.js:10:5)\n    at async handler (/app/a.ts:3:1)",
            "java.lang.IllegalStateException: boom\n\tat com.acme.Auth.login(Auth.java:12)",
            "boom\n\tat com.acme.Auth.login(Native Method)",
        )
        assertEquals(emptyList<String>(), leaks.filterNot { LoginResponseSpec.hasInternalError(nested(it)) }, "Bị bỏ sót trong JSON")
        assertEquals(emptyList<String>(), leaks.filterNot { LoginResponseSpec.hasInternalError(ApiResult(400, it)) }, "Bị bỏ sót trong body chữ")
    }

    @Test
    fun echoedInputAndPlainMessagesAreNotInternalErrors() {
        val harmless = LoginNegativeData.UNUSUAL_LOGIN_INPUTS + listOf(
            "Invalid username or password.",
            "Sai tên đăng nhập hoặc mật khẩu.",
            "Please select a role from the list",
            "Update your password, then set a new one",
            "Delete from the list is not allowed",
            "String should have at most 254 characters\nat 10:30",
        )
        assertEquals(emptyList<String>(), harmless.filter { LoginResponseSpec.hasInternalError(nested(it)) }, "Bị bắt nhầm")
        assertEquals(emptyList<String>(), harmless.filter { LoginResponseSpec.hasInternalError(ApiResult(400, it)) }, "Bị bắt nhầm trong body chữ")
    }

    /** Chuỗi nằm trong mảng `detail`, được escape như phản hồi JSON thật. */
    private fun nested(text: String): ApiResult {
        val item = JsonObject().apply { addProperty("msg", text) }
        val body = JsonObject().apply { add("detail", JsonArray().apply { add(item) }) }
        return ApiResult(422, body.toString())
    }
}
