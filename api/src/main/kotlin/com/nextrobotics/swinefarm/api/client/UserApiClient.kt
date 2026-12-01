package com.nextrobotics.swinefarm.api.client

import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.base.BaseApiClient

class UserApiClient(token: String?) : BaseApiClient(token) {

    /** `GET /api/users` */
    fun list(): ApiResult = get("/api/users")

    data class Account(val identifiers: Set<String>, val fullName: String?, val role: String?) {
        fun matches(username: String): Boolean = identifiers.any { it.equals(username, ignoreCase = true) }
    }

    data class Directory(val accounts: List<Account>, val isComplete: Boolean)

    /** Trả null nếu schema danh sách không nhận diện được. TC kiểm vắng mặt cần danh sách đầy đủ. */
    fun directory(result: ApiResult): Directory? {
        val envelope = result.json ?: return null
        val rows = rowsOf(envelope) ?: return null
        val accounts = rows.map { row ->
            if (!row.isJsonObject) return null
            val user = row.asJsonObject
            val identifiers = listOfNotNull(user.text("username"), user.text("email")).toSet()
            if (identifiers.isEmpty()) return null
            val fullName = user.text("fullName") ?: user.text("full_name") ?: user.text("name") ?: user.text("displayName")
            val role = user.text("roleName") ?: user.text("role") ?: user.objectAt("role")?.text("name")
            Account(identifiers, fullName, role)
        }
        return Directory(accounts, includesAllRows(envelope, accounts.size))
    }

    private fun rowsOf(node: JsonElement): JsonArray? = when {
        node.isJsonArray -> node.asJsonArray
        node.isJsonObject -> listOf("users", "items", "data", "results", "content", "rows").firstNotNullOfOrNull { key ->
            node.asJsonObject.get(key)?.let(::rowsOf)
        }
        else -> null
    }

    private fun includesAllRows(node: JsonElement, size: Int): Boolean {
        if (!node.isJsonObject) return true
        val outer = node.asJsonObject
        val inner = outer.objectAt("data")
        val pagination = outer.objectAt("pagination") ?: inner?.objectAt("pagination")
        return listOfNotNull(outer, inner, pagination).all { container ->
            val hasMore = listOf("hasMore", "hasNext", "next", "nextPage", "nextCursor").any { key ->
                val value = container.get(key)
                value != null && !value.isJsonNull && (!value.isJsonPrimitive || value.asString !in setOf("", "false", "0"))
            }
            val totals = listOf("total", "totalCount", "total_count", "totalElements").mapNotNull { key ->
                container.get(key)?.takeIf { it.isJsonPrimitive }?.asString?.toIntOrNull()
            }
            !hasMore && totals.all { it <= size }
        }
    }

    private fun JsonObject.objectAt(key: String): JsonObject? = get(key)?.takeIf { it.isJsonObject }?.asJsonObject

    private fun JsonObject.text(key: String): String? =
        get(key)?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }?.asString?.trim()?.takeIf { it.isNotEmpty() }
}
