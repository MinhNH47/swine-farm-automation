package com.nextrobotics.swinefarm.api.client

import com.nextrobotics.swinefarm.api.spec.ResponseSpec
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.base.BaseApiClient
import com.nextrobotics.swinefarm.core.config.Credentials

class AuthApiClient : BaseApiClient(token = null) {

    /** `POST /api/auth/login` với body `{username, password}`. */
    fun login(credentials: Credentials): ApiResult =
        post("/api/auth/login", mapOf("username" to credentials.username, "password" to credentials.password))

    /**
     * Token từ response đăng nhập; null khi đăng nhập không thành công hoặc không thấy token.
     * Tên trường token trong response là giả định (`token`, `accessToken`… hoặc chuỗi dạng JWT),
     * kiểm lại khi chạy lần đầu.
     */
    fun token(credentials: Credentials): String? {
        val result = login(credentials)
        return if (result.isSuccess) ResponseSpec.findToken(result.json) else null
    }
}
