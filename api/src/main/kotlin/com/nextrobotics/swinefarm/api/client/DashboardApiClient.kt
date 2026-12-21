package com.nextrobotics.swinefarm.api.client

import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.base.BaseApiClient

class DashboardApiClient(token: String?) : BaseApiClient(token) {
    enum class Range(val code: String) { WEEK("7d"), MONTH("30d"), SIX_MONTHS("6m") }

    fun overview(range: Range): ApiResult = get(PATH, mapOf("range" to range.code))

    fun overview(): ApiResult = get(PATH)

    companion object {
        const val PATH = "/api/dashboard"
    }
}
