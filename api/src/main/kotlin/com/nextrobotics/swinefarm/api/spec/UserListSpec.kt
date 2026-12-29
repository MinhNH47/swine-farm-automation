package com.nextrobotics.swinefarm.api.spec

import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.nextrobotics.swinefarm.core.base.ApiResult

/** Đọc danh sách tài khoản từ `GET /api/users` (tên trường chưa có trong tài liệu API: thử các tên thường gặp). */
object UserListSpec {

    /** 1 tài khoản: [identifiers] là username và email, [role] là chữ nhóm quyền như API trả. */
    data class Account(
        val identifiers: Set<String>,
        val fullName: String?,
        val role: String?,
        val email: String? = null,
        val status: String? = null,
        val lastLogin: String? = null,
        val reportsLastLogin: Boolean = false,
        val id: String? = null,
    ) {
        fun matches(username: String): Boolean = identifiers.any { it.equals(username, ignoreCase = true) }
    }

    /** [isComplete] = false khi response cho biết còn trang sau; TC kiểm "không có tài khoản X" cần danh sách đầy đủ. */
    data class Directory(val accounts: List<Account>, val isComplete: Boolean) {
        /** Tài khoản duy nhất khớp [username]; null khi không có hoặc có nhiều hơn 1. */
        fun find(username: String): Account? = accounts.singleOrNull { it.matches(username) }
    }

    private const val LAST_LOGIN = "lastLogin"

    /** null khi không nhận diện được schema (body không phải JSON, bản ghi thiếu cả username lẫn email). */
    fun directory(result: ApiResult): Directory? {
        val json = result.json?.takeIf { it.isJsonObject || it.isJsonArray } ?: return null
        val accounts = ResponseSpec.items(json).map { user ->
            val email = user.text("email")
            val identifiers = listOfNotNull(user.text("username"), email).toSet()
            if (identifiers.isEmpty()) return null
            val fullName = listOf("fullName", "full_name", "name", "displayName").firstNotNullOfOrNull { user.text(it) }
            val role = user.text("roleName") ?: user.text("role") ?: user.objectAt("role")?.text("name")
            Account(identifiers, fullName, role, email, user.text("status"), user.text(LAST_LOGIN), user.has(LAST_LOGIN), idOf(user))
        }
        return Directory(accounts, includesAllRows(json, accounts.size))
    }

    private fun idOf(user: JsonObject): String? =
        listOf("id", "userId").firstNotNullOfOrNull { key -> user.get(key)?.takeIf { it.isJsonPrimitive }?.asString }

    /** GET chi tiết tại chính đường dẫn sắp xóa, không nhận mã hoặc email tham chiếu ở bản ghi con. */
    fun matchesDetail(result: ApiResult, id: String, email: String, group: String): Boolean {
        if (result.status != 200 || id.isBlank() || email.isBlank()) return false
        val root = result.json?.takeIf { it.isJsonObject }?.asJsonObject ?: return false
        val row = if (root.has("data") && !root.has("id") && !root.has("userId")) root.objectAt("data") ?: return false else root
        val role = row.text("roleName") ?: row.text("role") ?: row.objectAt("role")?.text("name")
        return idOf(row) == id && row.text("email") == email && roleKey(role) == roleKey(group)
    }

    /** Chuẩn hóa tên nhóm quyền để so UI với API: "Farm Manager", "farm_manager" → "farmmanager". */
    fun roleKey(role: String?): String? = role?.lowercase()?.filter { it.isLetterOrDigit() }

    /** The deployment contract names email, name and role directly on each account. */
    fun installationAccount(result: ApiResult, email: String): Account? =
        ResponseSpec.items(result.json).singleOrNull { it.text("email") == email }?.let {
            Account(setOf(email), it.text("name"), it.text("role"), email)
        }

    private fun includesAllRows(node: JsonElement, size: Int): Boolean {
        if (!node.isJsonObject) return true
        val outer = node.asJsonObject
        val inner = outer.objectAt("data")
        val pagination = outer.objectAt("pagination") ?: inner?.objectAt("pagination")
        return listOfNotNull(outer, inner, pagination).all { !hasMorePages(it) && totals(it).all { total -> total <= size } }
    }

    private fun hasMorePages(container: JsonObject): Boolean =
        listOf("hasMore", "hasNext", "next", "nextPage", "nextCursor").any { key ->
            val value = container.get(key)
            value != null && !value.isJsonNull && (!value.isJsonPrimitive || value.asString !in setOf("", "false", "0"))
        }

    private fun totals(container: JsonObject): List<Int> =
        listOf("total", "totalCount", "total_count", "totalElements").mapNotNull { key ->
            container.get(key)?.takeIf { it.isJsonPrimitive }?.asString?.toIntOrNull()
        }
}
