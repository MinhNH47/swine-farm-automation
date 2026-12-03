package com.nextrobotics.swinefarm.api.client

import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.base.BaseApiClient

class PigCountingApiClient(token: String?) : BaseApiClient(token) {
    fun sessions(): ApiResult = get("/api/pig-counting/sessions")
}
