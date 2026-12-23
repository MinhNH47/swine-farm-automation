package com.nextrobotics.swinefarm.api.client

import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.base.BaseApiClient

class EventApiClient(token: String?, targetOrigin: String? = null) : BaseApiClient(token, targetOrigin) {

    /** `GET /api/events` */
    fun list(limit: Int = 100): ApiResult = get("/api/events", mapOf("limit" to limit))

    fun list(params: Map<String, Any>): ApiResult = get("/api/events", params)

    fun updateStatus(id: String, status: String): ApiResult =
        patch("/api/events/" + pathSegment(id), mapOf("status" to status))

    fun create(body: Map<String, String>): ApiResult = post("/api/events", body)

    /** `GET /api/events/{id}` */
    fun byId(id: String): ApiResult = get("/api/events/" + pathSegment(id))

    /** `GET /api/events/unread-count`, trả `{"count": N}`. */
    fun unreadCount(): ApiResult = get("/api/events/unread-count")

    fun markRead(): ApiResult = post("/api/events/mark-read")

    /** `GET /api/events/recent` (danh sách trong hộp chuông) */
    fun recent(): ApiResult = get("/api/events/recent")

    /** GET thống kê cho các box trên AI Events. */
    fun summary(filters: Map<String, Any> = emptyMap()): ApiResult = get("/api/events/summary", filters)

    fun ppeEvidence(path: String, cameraId: String): ApiResult {
        require(PPE_RESOURCE.matches(path)) { "Expected a PPE live-evidence API resource path" }
        return get(path, mapOf("camera" to cameraId, "eventType" to "PPE", "limit" to 50))
    }

    private companion object {
        val PPE_RESOURCE = Regex("/api/(?:ppe|ppe-compliance|events)/(?:[A-Za-z0-9_-]+/)*[A-Za-z0-9_-]+")
    }
}
