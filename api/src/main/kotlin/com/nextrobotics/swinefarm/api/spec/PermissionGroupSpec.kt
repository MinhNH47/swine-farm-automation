package com.nextrobotics.swinefarm.api.spec

import com.nextrobotics.swinefarm.core.base.ApiResult

/** Đọc quyền từng nhóm từ `GET /api/permission-groups`. */
object PermissionGroupSpec {

    /** Tên nhóm → mọi quyền trong `matrix`, theo đúng khóa API trả; null khi thiếu tên nhóm, thiếu `matrix` hoặc có hai nhóm cùng tên. */
    fun matrices(result: ApiResult): Map<String, Map<String, String>>? {
        val groups = ResponseSpec.items(result.json).map { group ->
            val name = group.text("name") ?: return null
            val matrix = group.objectAt("matrix") ?: return null
            name to matrix.entrySet().associate { (key, value) -> key to (if (value.isJsonPrimitive) value.asString else value.toString()) }
        }
        return groups.toMap().takeIf { it.isNotEmpty() && it.size == groups.size }
    }
}
