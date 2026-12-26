package com.nextrobotics.swinefarm.api.spec

import com.nextrobotics.swinefarm.core.base.ApiResult

/** Đọc quyền từng nhóm từ `GET /api/permission-groups`. */
object PermissionGroupSpec {

    /** [permissions] theo thứ tự [KEYS]: "true", "false" hoặc mức quản lý người dùng (`none`, `add`, `addDelete`). */
    data class Group(val name: String, val permissions: List<String>)

    /** null khi thiếu tên nhóm hoặc thiếu 1 trong 6 quyền. */
    fun groups(result: ApiResult): List<Group>? = ResponseSpec.items(result.json).map { group ->
        val name = group.text("name") ?: return null
        val matrix = group.objectAt("matrix") ?: return null
        Group(name, KEYS.map { key -> matrix.get(key)?.takeIf { it.isJsonPrimitive }?.asString ?: return null })
    }.takeIf { it.isNotEmpty() }

    /** Mọi quyền trong `matrix` của từng nhóm, theo đúng khóa API trả; null khi thiếu tên nhóm hoặc `matrix`. */
    fun matrices(result: ApiResult): Map<String, Map<String, String>>? = ResponseSpec.items(result.json).associate { group ->
        val name = group.text("name") ?: return null
        val matrix = group.objectAt("matrix") ?: return null
        name to matrix.entrySet().associate { (key, value) -> key to (if (value.isJsonPrimitive) value.asString else value.toString()) }
    }.takeIf { it.isNotEmpty() }

    const val USER_MANAGEMENT_NONE = "none"
    const val USER_MANAGEMENT_ADD = "add"
    const val USER_MANAGEMENT_ADD_DELETE = "addDelete"
    val KEYS = listOf("eventManage", "cameraManage", "userManagement", "roiManage", "registrationEdit", "registrationDelete")
}
