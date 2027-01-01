package com.nextrobotics.swinefarm.api.client

import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.base.BaseApiClient

class PigCountingApiClient(token: String?, targetOrigin: String? = null) : BaseApiClient(token, targetOrigin) {
    fun startSession(body: Map<String, Any>): ApiResult = post("/api/pig-counting/sessions", body)

    fun sessions(): ApiResult = get("/api/pig-counting/sessions")
    fun sessions(offset: Int): ApiResult = get("/api/pig-counting/sessions",
        if (offset == 0) mapOf("limit" to 200) else mapOf("limit" to 200, "offset" to offset))

    /** `limit` đúng nguyên chuỗi [limit], để kiểm giá trị không phải số. */
    fun sessionsWithLimit(limit: String): ApiResult = get("/api/pig-counting/sessions", mapOf("limit" to limit))

    fun cameras(offset: Int): ApiResult =
        get("/api/cameras", mapOf("limit" to 200, "service" to "counting", "offset" to offset))

    fun roi(camera: String): ApiResult = get("/api/cameras/${pathSegment(camera)}/roi")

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
