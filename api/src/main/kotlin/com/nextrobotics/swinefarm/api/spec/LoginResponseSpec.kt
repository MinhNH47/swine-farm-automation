package com.nextrobotics.swinefarm.api.spec

import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.nextrobotics.swinefarm.core.base.ApiResult

/** Quan sát phản hồi đăng nhập mà không đưa body hoặc token vào thông báo test. */
object LoginResponseSpec {
    private val tokenNames = setOf("token", "accessToken", "access_token", "jwt", "idToken")
    private val jwt = Regex("""^eyJ[A-Za-z0-9_-]{6,}\.[A-Za-z0-9_-]{8,}\.[A-Za-z0-9_-]{8,}$""")
    private val secretKeys = Regex("^password$", RegexOption.IGNORE_CASE)
    private val passwordHashes = Regex("""(?:^\$2[abyx]?\$|^[$]argon2|^[a-f0-9]{32,}$)""", RegexOption.IGNORE_CASE)

    class TokenField(val path: String, val value: String) {
        override fun toString(): String = path
    }

    fun tokenField(result: ApiResult): TokenField? = tokenField(result.json, "")

    fun hasTokenField(result: ApiResult): Boolean = ResponseSpec.hasKeyMatching(
        result.json, Regex("^(?:token|access_?token|refresh_?token|id_?token|jwt)$", RegexOption.IGNORE_CASE),
    ) || containsMatch(result.json, jwt)

    fun hasPasswordOrHash(result: ApiResult): Boolean =
        ResponseSpec.hasKeyMatching(result.json, secretKeys) || containsMatch(result.json, passwordHashes)

    fun detail(result: ApiResult): String? = result.json?.takeIf { it.isJsonObject }?.asJsonObject?.text("detail")

    private fun tokenField(node: JsonElement?, path: String): TokenField? = when {
        node == null -> null
        node.isJsonObject -> {
            val objectNode = node.asJsonObject
            objectNode.entrySet().firstNotNullOfOrNull { (key, _) ->
                if (key in tokenNames) objectNode.text(key)?.let { TokenField(path + key, it) } else null
            } ?: objectNode.entrySet().firstNotNullOfOrNull { (key, value) -> tokenField(value, "$path$key.") }
        }
        node.isJsonArray -> node.asJsonArray.withIndex().firstNotNullOfOrNull { (index, value) ->
            tokenField(value, "$path[$index].")
        }
        else -> null
    }

    private fun containsMatch(node: JsonElement?, pattern: Regex): Boolean = when {
        node == null -> false
        node.isJsonObject -> node.asJsonObject.entrySet().any { containsMatch(it.value, pattern) }
        node.isJsonArray -> node.asJsonArray.any { containsMatch(it, pattern) }
        node.isJsonPrimitive && node.asJsonPrimitive.isString -> pattern.containsMatchIn(node.asString)
        else -> false
    }

    private fun JsonObject.text(key: String): String? =
        get(key)?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }?.asString?.takeIf { it.isNotBlank() }
}
