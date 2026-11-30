package com.nextrobotics.swinefarm.core.base

import com.google.gson.JsonElement
import com.google.gson.JsonParser

/** Kết quả 1 lần gọi API. JSON chỉ được đọc khi cần; body không phải JSON thì [json] là null. */
class ApiResult(val status: Int, val body: String) {

    val json: JsonElement? by lazy { runCatching { JsonParser.parseString(body) }.getOrNull() }

    val isSuccess: Boolean get() = status in 200..299

    /** Che giá trị token trong body để không lộ ra log hay thông báo assertion. */
    override fun toString(): String = "ApiResult(status=$status, body=${maskSecrets(body).take(300)})"

    companion object {
        private val SECRET_FIELD = Regex(
            """("(?:token|accessToken|access_token|refreshToken|refresh_token|jwt|idToken|password)"\s*:\s*)"[^"]*"""",
            RegexOption.IGNORE_CASE,
        )
        private val JWT = Regex("""[A-Za-z0-9_-]{8,}\.[A-Za-z0-9_-]{8,}\.[A-Za-z0-9_-]{8,}""")

        fun maskSecrets(text: String): String = JWT.replace(SECRET_FIELD.replace(text) { "${it.groupValues[1]}\"***\"" }, "***")
    }
}
