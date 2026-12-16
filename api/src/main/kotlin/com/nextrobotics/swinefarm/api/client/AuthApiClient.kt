package com.nextrobotics.swinefarm.api.client

import com.nextrobotics.swinefarm.api.spec.LoginResponseSpec
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.base.BaseApiClient
import com.nextrobotics.swinefarm.core.config.Credentials

class AuthApiClient(targetOrigin: String? = null) : BaseApiClient(targetOrigin = targetOrigin) {

    /** `POST /api/auth/login` với body `{username, password}`. */
    fun login(credentials: Credentials): ApiResult =
        post("/api/auth/login", mapOf("username" to credentials.username, "password" to credentials.password))

    /** Token từ response đăng nhập; null khi đăng nhập không thành công hoặc không thấy trường token. */
    fun token(credentials: Credentials): String? =
        login(credentials).takeIf { it.isSuccess }?.let { LoginResponseSpec.tokenField(it)?.value }
}
