package com.nextrobotics.swinefarm.api.client

import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.base.BaseApiClient

class UserApiClient(token: String?) : BaseApiClient(token) {

    /** `GET /api/users`; đọc kết quả bằng `UserListSpec.directory`. */
    fun list(): ApiResult = get("/api/users")
}
