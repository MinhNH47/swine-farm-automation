package com.nextrobotics.swinefarm.api.client

import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.base.BaseApiClient

class PigCountingApiClient(token: String?, targetOrigin: String? = null) : BaseApiClient(token, targetOrigin) {
    fun sessions(): ApiResult = get("/api/pig-counting/sessions")

    fun activeSession(path: String, cameraId: String): ApiResult {
        require(PIG_RESOURCE.matches(path)) { "Expected a pig-counting API resource path" }
        return get(path, mapOf("cameraId" to cameraId))
    }

    fun countEvidence(path: String, cameraId: String, batchCode: String): ApiResult {
        require(PIG_RESOURCE.matches(path)) { "Expected a pig-counting API resource path" }
        return get(path, mapOf("cameraId" to cameraId, "batchCode" to batchCode, "limit" to 50))
    }

    private companion object {
        val PIG_RESOURCE = Regex("/api/pig-counting/(?:[A-Za-z0-9_-]+/)*[A-Za-z0-9_-]+")
    }
}
