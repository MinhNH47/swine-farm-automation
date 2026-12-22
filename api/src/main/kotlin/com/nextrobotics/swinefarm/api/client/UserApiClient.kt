package com.nextrobotics.swinefarm.api.client

import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.base.BaseApiClient

class UserApiClient(token: String?, targetOrigin: String? = null) : BaseApiClient(token, targetOrigin) {

    /** `GET /api/users`; đọc kết quả bằng `UserListSpec.directory`. */
    fun list(): ApiResult = get("/api/users")

    /** `GET /api/permission-groups`; đọc kết quả bằng `PermissionGroupSpec.groups`. */
    fun permissionGroups(): ApiResult = get("/api/permission-groups")
}
