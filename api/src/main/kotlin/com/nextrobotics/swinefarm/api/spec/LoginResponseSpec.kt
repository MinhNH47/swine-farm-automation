package com.nextrobotics.swinefarm.api.spec

import com.google.gson.JsonElement
import com.nextrobotics.swinefarm.core.base.ApiResult

/** Quan sát phản hồi đăng nhập mà không đưa body hoặc token vào thông báo test. */
object LoginResponseSpec {

    private val TOKEN_NAMES = setOf("token", "accessToken", "access_token", "jwt", "idToken")
    private val TOKEN_KEY = Regex("^(?:token|access_?token|refresh_?token|id_?token|jwt)$", RegexOption.IGNORE_CASE)
    private val JWT = Regex("""^eyJ[A-Za-z0-9_-]{6,}\.[A-Za-z0-9_-]{8,}\.[A-Za-z0-9_-]{8,}$""")
    private val INTERNAL_ERROR = Regex("""(?i)traceback|stack trace|sqlstate|syntax error at or near|(?m)^\s+at\s+[\w.$]+\(""")
    private val PASSWORD_KEY = Regex("^(?:password|hash|(?:password|passwd|pwd)[_-]?hash|hashed[_-]?password)$", RegexOption.IGNORE_CASE)
    private val PASSWORD_HASH = Regex("""^[$]2[abyx]?[$]|^[$]argon2|^[$][156y][$]|^pbkdf2[_$:.-]|^scrypt[_$:.-]""", RegexOption.IGNORE_CASE)
    private val HEX_DIGEST = Regex("^[a-f0-9]{32,}$", RegexOption.IGNORE_CASE)

    /** Trường token tìm được: [path] (ví dụ `data.accessToken`) để ghi log, [value] để gọi API; [toString] chỉ in path. */
    class TokenField(val path: String, val value: String) {
        override fun toString(): String = path
    }

    /** Trường token đầu tiên có giá trị (khóa `token`, `accessToken`…, ở bất kỳ độ sâu nào). */
    fun tokenField(result: ApiResult): TokenField? = tokenField(result.json, "")

    /** true khi phản hồi có khóa giống token hoặc chuỗi dạng JWT. */
    fun hasTokenField(result: ApiResult): Boolean =
        ResponseSpec.hasKeyMatching(result.json, TOKEN_KEY) || ResponseSpec.hasStringMatching(result.json, JWT)

    data class User(val email: String?, val name: String?, val role: String?)

    fun user(result: ApiResult): User? {
        val profile = result.json?.takeIf { it.isJsonObject }?.asJsonObject?.objectAt("user") ?: return null
        return User(profile.text("email"), profile.text("name"), profile.text("role"))
    }

    /** Kiểm cả tên trường chứa hash và chuỗi có định dạng hash mật khẩu. */
    fun hasPasswordOrHash(result: ApiResult): Boolean =
        exposesPassword(result) || ResponseSpec.hasStringMatching(result.json, HEX_DIGEST)

    /** Như [hasPasswordOrHash] nhưng không tính chuỗi hex dài, vì mã tài khoản trong danh sách cũng có thể có dạng đó. */
    fun exposesPassword(result: ApiResult): Boolean =
        ResponseSpec.hasKeyMatching(result.json, PASSWORD_KEY) || ResponseSpec.hasStringMatching(result.json, PASSWORD_HASH)

    /** Trường `detail` (chuỗi) ở gốc phản hồi. */
    fun detail(result: ApiResult): String? = result.json?.takeIf { it.isJsonObject }?.asJsonObject?.text("detail")

    fun hasInternalError(result: ApiResult): Boolean = INTERNAL_ERROR.containsMatchIn(result.body)

    private fun tokenField(node: JsonElement?, path: String): TokenField? = when {
        node == null -> null
        node.isJsonObject -> {
            val obj = node.asJsonObject
            TOKEN_NAMES.firstNotNullOfOrNull { key -> obj.text(key)?.let { TokenField(path + key, it) } }
                ?: obj.entrySet().firstNotNullOfOrNull { (key, value) -> tokenField(value, "$path$key.") }
        }
        node.isJsonArray -> node.asJsonArray.withIndex().firstNotNullOfOrNull { (index, value) -> tokenField(value, "$path[$index].") }
        else -> null
    }
}
