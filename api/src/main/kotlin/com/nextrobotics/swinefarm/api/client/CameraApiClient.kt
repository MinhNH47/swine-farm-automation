package com.nextrobotics.swinefarm.api.client

import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.base.BaseApiClient

class CameraApiClient(token: String?) : BaseApiClient(token) {
    /** GET /api/cameras */
    fun list(limit: Int = 500): ApiResult = get("/api/cameras", mapOf("limit" to limit))
}
