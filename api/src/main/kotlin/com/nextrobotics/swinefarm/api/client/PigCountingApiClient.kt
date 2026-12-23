package com.nextrobotics.swinefarm.api.client

import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.base.BaseApiClient

class PigCountingApiClient(token: String?, targetOrigin: String? = null) : BaseApiClient(token, targetOrigin) {
    fun sessions(): ApiResult = get("/api/pig-counting/sessions")

    fun activeSession(path: String, cameraId: String): ApiResult {
        require(ACTIVE_SESSION_PATH.matches(path)) { "Expected a pig-counting API resource path" }
        return get(path, mapOf("cameraId" to cameraId))
    }

    private companion object {
        val ACTIVE_SESSION_PATH = Regex("/api/pig-counting/(?:[A-Za-z0-9_-]+/)*[A-Za-z0-9_-]+")
    }
}
