package com.nextrobotics.swinefarm.tests.support

import com.nextrobotics.swinefarm.api.spec.PermissionGroupSpec
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.pages.user.PermissionGroupsPage.Companion.GROUPS_EN

/** 12 chức năng theo thứ tự ở Data input của TCUSER_024. [allowed] là mặc định của System Admin, Farm Manager, Pigpro, Operator. */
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
    DELETE_ACCOUNTS(true, false, false, false),
    ;

    val allowed: List<Boolean> = allowed.toList()
}

/** Ma trận phân quyền theo khóa của `GET /api/permission-groups`, dùng chung cho mọi module cần biết quyền mặc định. */
internal object PermissionMatrix {
    /** Tên dòng EN của 12 chức năng, cách nhau bằng `|`. Chức năng dùng chung dòng thì lặp lại tên. */
    const val EN_NAMES = "SF_TCUSER_EN_PERMISSIONS"

    /** Như [EN_NAMES], ở chế độ VI. */
    const val VI_NAMES = "SF_TCUSER_VI_PERMISSIONS"

    /** Khóa trong `matrix` của 12 chức năng, cách nhau bằng `|`. Chức năng có nhiều khóa thì nối bằng `+`. */
    const val API_KEYS = "SF_TCUSER_API_PERMISSIONS"

    /** Mức quản lý tài khoản mà API trả cho System Admin, Farm Manager, Pigpro, Operator, cách nhau bằng `|`. */
    const val API_LEVELS = "SF_TCUSER_API_USER_LEVELS"

    private val OPERATOR = GROUPS_EN.last()

    /** Giá trị của 12 chức năng trong khóa cấu hình [key]; thiếu hoặc sai số lượng thì Blocked tại [step]. */
    fun values(key: String, step: Int): Map<Permission, String> = Permission.entries.zip(devValues(key, step, Permission.entries.size)).toMap()

    /** Các khóa API của [permission] theo [keys] đọc từ [API_KEYS]. */
    fun keysOf(permission: Permission, keys: Map<Permission, String>): List<String> = keys.getValue(permission).split('+').map(String::trim)

    /** Nhóm → khóa API → giá trị do [value] trả cho từng chức năng và vị trí nhóm. */
    fun byApiKey(keys: Map<Permission, String>, value: (Permission, Int) -> String): Map<String, Map<String, String>> =
        GROUPS_EN.withIndex().associate { (group, name) ->
            name to keys.keys.flatMap { permission -> keysOf(permission, keys).map { it to value(permission, group) } }.toMap()
        }

    fun defaults(keys: Map<Permission, String>, levels: List<String>): Map<String, Map<String, String>> =
        byApiKey(keys) { permission, group -> if (permission == Permission.ACCOUNTS) levels[group] else permission.allowed[group].toString() }

    /** Các ô của [expected] mà [actual] có giá trị khác, dạng "nhóm / khóa: đang … cần …". */
    fun differences(expected: Map<String, Map<String, String>>, actual: Map<String, Map<String, String>>): List<String> =
        expected.flatMap { (group, cells) ->
            cells.filter { (key, value) -> actual[group]?.get(key) != value }
                .map { (key, value) -> "$group / $key: đang ${actual[group]?.get(key)}, cần $value" }
        }

    /**
     * Blocked tại [step] khi nhóm Operator khác mặc định ở một quyền bật, tắt. Không xét mức thêm, sửa tài khoản
     * vì các ca khuôn mặt, xe, vùng đặt không phụ thuộc quyền đó. [read] chỉ chạy khi đã có đủ khóa cấu hình.
     */
    fun requireOperatorDefaults(step: Int, read: () -> ApiResult) {
        val switches = values(API_KEYS, step) - Permission.ACCOUNTS
        val expected = byApiKey(switches) { permission, group -> permission.allowed[group].toString() }.filterKeys(OPERATOR::equals)
        val response = read()
        val actual = PermissionGroupSpec.matrices(response).takeIf { response.status == 200 }?.takeIf { OPERATOR in it }
            ?: blockedAt(step, "không đọc được quyền nhóm $OPERATOR")
        val wrong = differences(expected, actual)
        if (wrong.isNotEmpty()) blockedAt(step, "quyền nhóm $OPERATOR khác mặc định: ${wrong.joinToString()}")
    }
}

/** Đúng [size] giá trị do dev cung cấp trong [key], cách nhau bằng `|`; thiếu hoặc sai số lượng thì Blocked tại [step]. */
internal fun devValues(key: String, step: Int, size: Int): List<String> {
    val values = EnvConfig.optional(key)?.split('|')?.map(String::trim).orEmpty()
    if (values.size != size || values.any(String::isEmpty)) blockedAt(step, "$key cần đúng $size giá trị cách nhau bằng dấu |")
    return values
}
