package com.nextrobotics.swinefarm.tests.user

import com.nextrobotics.swinefarm.pages.user.PermissionGroupsPage.Companion.GROUPS_EN

/** 11 chức năng theo thứ tự ở Data input của TCUSER_024. [allowed] là mặc định của System Admin, Farm Manager, Pigpro, Operator. */
internal enum class Permission(vararg allowed: Boolean) {
    VIEW_SCREENS(true, true, true, true),
    REGISTER_PROFILES(true, true, true, true),
    EDIT_PROFILES(true, true, true, false),
    COUNTING_FORMS(true, true, true, true),
    HANDLE_EVENTS(true, true, true, false),
    CAMERAS_AND_AI(true, true, true, false),
    SPRAY_AND_ISOLATION_TIME(true, true, true, false),
    ACCOUNTS(true, true, true, false),
    PERMISSION_TABLE(true, false, false, false),
    RESTART_EDGE(true, true, true, false),
    OPERATION_LOG(true, false, false, false),
    ;

    val allowed: List<Boolean> = allowed.toList()
}

/** Ma trận phân quyền theo khóa của `GET /api/permission-groups`. */
internal object PermissionMatrix {
    /** Tên dòng EN của 11 chức năng, cách nhau bằng `|`. Chức năng dùng chung dòng thì lặp lại tên. */
    const val EN_NAMES = "SF_TCUSER_EN_PERMISSIONS"

    /** Khóa trong `matrix` của 11 chức năng, cách nhau bằng `|`. Chức năng có nhiều khóa thì nối bằng `+`. */
    const val API_KEYS = "SF_TCUSER_API_PERMISSIONS"

    /** Mức quản lý tài khoản mà API trả cho System Admin, Farm Manager, Pigpro, Operator, cách nhau bằng `|`. */
    const val API_LEVELS = "SF_TCUSER_API_USER_LEVELS"

    /** Nhóm → khóa API → giá trị do [value] trả cho từng chức năng và vị trí nhóm. */
    fun byApiKey(keys: Map<Permission, String>, value: (Permission, Int) -> String): Map<String, Map<String, String>> =
        GROUPS_EN.withIndex().associate { (group, name) ->
            name to keys.flatMap { (permission, joined) -> joined.split('+').map { it.trim() to value(permission, group) } }.toMap()
        }

    fun defaults(keys: Map<Permission, String>, levels: List<String>): Map<String, Map<String, String>> =
        byApiKey(keys) { permission, group -> if (permission == Permission.ACCOUNTS) levels[group] else permission.allowed[group].toString() }

    /** Các ô của [expected] mà [actual] có giá trị khác, dạng "nhóm / khóa: đang … cần …". */
    fun differences(expected: Map<String, Map<String, String>>, actual: Map<String, Map<String, String>>): List<String> =
        expected.flatMap { (group, cells) ->
            cells.filter { (key, value) -> actual[group]?.get(key) != value }
                .map { (key, value) -> "$group / $key: đang ${actual[group]?.get(key)}, cần $value" }
        }
}
