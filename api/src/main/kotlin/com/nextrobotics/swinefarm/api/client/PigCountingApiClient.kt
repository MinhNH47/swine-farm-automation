package com.nextrobotics.swinefarm.api.client

import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.base.BaseApiClient

class PigCountingApiClient(token: String?) : BaseApiClient(token) {
    fun sessions(): ApiResult = get("/api/pig-counting/sessions")
    fun sessions(offset: Int): ApiResult = get("/api/pig-counting/sessions",
        if (offset == 0) mapOf("limit" to 200) else mapOf("limit" to 200, "offset" to offset))

    fun cameras(offset: Int): ApiResult =
        get("/api/cameras", mapOf("limit" to 200, "service" to "counting", "offset" to offset))

    fun roi(camera: String): ApiResult = get("/api/cameras/${pathSegment(camera)}/roi")
}
