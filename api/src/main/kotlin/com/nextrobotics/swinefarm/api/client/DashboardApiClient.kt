package com.nextrobotics.swinefarm.api.client

import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.base.BaseApiClient

class DashboardApiClient(token: String?) : BaseApiClient(token) {
    fun overview(): ApiResult = get(PATH)

    companion object {
        const val PATH = "/api/dashboard"
    }
}
