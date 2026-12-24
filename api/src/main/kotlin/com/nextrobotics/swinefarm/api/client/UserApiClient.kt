package com.nextrobotics.swinefarm.api.client

import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.base.BaseApiClient

class UserApiClient(token: String?, targetOrigin: String? = null) : BaseApiClient(token, targetOrigin) {

    /** `GET /api/users`; đọc kết quả bằng `UserListSpec.directory`. */
    fun list(): ApiResult = get("/api/users")

    /** `GET /api/permission-groups`; đọc kết quả bằng `PermissionGroupSpec.groups`. */
    fun permissionGroups(): ApiResult = get("/api/permission-groups")

    /** Xóa tài khoản [userId] do test tạo; [pathTemplate] là đường dẫn dev xác nhận, có `{userId}`. */
    fun remove(pathTemplate: String, userId: String): ApiResult {
        require(isRemovePath(pathTemplate)) { "Chưa có đường dẫn xóa tài khoản đã xác nhận" }
        return delete(pathTemplate.replace("{userId}", pathSegment(userId)))
    }

    companion object {
        private val REMOVE_PATH = Regex("""/api/(?:[A-Za-z0-9_-]+/)+\{userId}""")

        /** true khi [pathTemplate] đúng dạng `/api/.../{userId}`. */
        fun isRemovePath(pathTemplate: String): Boolean = REMOVE_PATH.matches(pathTemplate)
    }
}
