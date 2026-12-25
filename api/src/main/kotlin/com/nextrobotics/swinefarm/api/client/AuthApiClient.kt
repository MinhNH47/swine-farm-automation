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
    fun token(credentials: Credentials): String? = tokenIn(login(credentials))

    /**
     * Đăng nhập System Admin, trả response của bước cuối.
     * Web chưa có bước nhập mã MFA nên bước cuối là `POST /api/auth/login`; khi có thì chỉ thêm bước đó ở đây.
     */
    fun loginSystemAdmin(credentials: Credentials): ApiResult = login(credentials)

    /** Token System Admin từ [loginSystemAdmin]; null như [token]. */
    fun systemAdminToken(credentials: Credentials): String? = tokenIn(loginSystemAdmin(credentials))

    private fun tokenIn(response: ApiResult): String? =
        response.takeIf { it.isSuccess }?.let { LoginResponseSpec.tokenField(it)?.value }
}
