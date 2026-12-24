package com.nextrobotics.swinefarm.tests.security

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.util.Base64

/** Token A và Token B của TCSEC_001, sửa từ token Operator. Chỉ giữ trong bộ nhớ, [toString] không in token. */
internal class TokenVariants private constructor(val elevated: String, val unsigned: String, val method: Method) {

    enum class Method(val note: String) {
        ROLE_REPLACED("đổi trường nhóm quyền trong phần nội dung"),
        ROLE_ADDED("phần nội dung không có trường nhóm quyền nên thêm trường role"),
        CHARACTER_CHANGED("token không phải JWT nên sửa 1 ký tự ở giữa"),
    }

    override fun toString(): String = "TokenVariants($method)"

    companion object {
        private const val SYSTEM_ADMIN = "System Admin"
        private val ROLE_KEY = Regex("role|group", RegexOption.IGNORE_CASE)

        /** Giá trị nhóm quyền System Admin lấy từ token [admin] để đúng cách web ghi (tên, mã số…). */
        fun of(operator: String, admin: String): TokenVariants {
            val claims = claimsOf(operator)
            if (claims == null) {
                val middle = operator.length / 2
                return TokenVariants(changeCharacter(operator, middle), changeCharacter(operator, middle + 1), Method.CHARACTER_CHANGED)
            }
            val replaced = claimsOf(admin)?.let { elevate(claims, it) } ?: false
            if (!replaced) claims.addProperty("role", SYSTEM_ADMIN)
            val (header, payload, signature) = operator.split('.')
            val changed = Base64.getUrlEncoder().withoutPadding().encodeToString(claims.toString().toByteArray())
            return TokenVariants(
                "$header.$changed.$signature", "$header.$payload.", if (replaced) Method.ROLE_REPLACED else Method.ROLE_ADDED,
            )
        }

        /** Chép giá trị các trường nhóm quyền khác nhau từ [source] sang [target], kể cả trong object con; false khi không có trường nào. */
        private fun elevate(target: JsonObject, source: JsonObject): Boolean {
            var replaced = false
            for (key in target.keySet().toList()) {
                val current = target.get(key)
                val wanted = source.get(key) ?: continue
                if (current.isJsonObject && wanted.isJsonObject) {
                    replaced = elevate(current.asJsonObject, wanted.asJsonObject) || replaced
                } else if (ROLE_KEY.containsMatchIn(key) && current != wanted) {
                    target.add(key, wanted)
                    replaced = true
                }
            }
            return replaced
        }

        /** Phần nội dung của JWT đủ 3 phần; null khi token không phải JWT. */
        private fun claimsOf(token: String): JsonObject? {
            val parts = token.split('.')
            if (parts.size != 3 || parts.any(String::isEmpty)) return null
            return runCatching {
                val (header, payload) = parts.take(2).map { JsonParser.parseString(String(Base64.getUrlDecoder().decode(it))) }
                payload.takeIf { header.isJsonObject && it.isJsonObject }?.asJsonObject
            }.getOrNull()
        }

        private fun changeCharacter(token: String, index: Int): String =
            token.replaceRange(index, index + 1, if (token[index] == 'A') "B" else "A")
    }
}
