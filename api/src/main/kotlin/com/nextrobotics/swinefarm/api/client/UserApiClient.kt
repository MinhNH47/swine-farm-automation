package com.nextrobotics.swinefarm.api.client

import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.base.BaseApiClient

class UserApiClient(token: String?, targetOrigin: String? = null) : BaseApiClient(token, targetOrigin) {

    /** `GET /api/users`; đọc kết quả bằng `UserListSpec.directory`. */
    fun list(): ApiResult = get("/api/users")

    /** `GET /api/permission-groups`; đọc kết quả bằng `PermissionGroupSpec.matrices`. */
    fun permissionGroups(): ApiResult = get("/api/permission-groups")

    /** Xóa tài khoản [userId] do test tạo; [pathTemplate] là đường dẫn dev xác nhận, có `{userId}`. */
    fun remove(pathTemplate: String, userId: String): ApiResult = delete(REMOVE_PATH.fill(pathTemplate, pathSegment(userId)))

    companion object {
        private val REMOVE_PATH = RecordPath("userId", "Chưa có đường dẫn xóa tài khoản đã xác nhận")

        /** true khi [pathTemplate] đúng dạng `/api/.../{userId}`. */
        fun isRemovePath(pathTemplate: String): Boolean = REMOVE_PATH.matches(pathTemplate)
    }
}
