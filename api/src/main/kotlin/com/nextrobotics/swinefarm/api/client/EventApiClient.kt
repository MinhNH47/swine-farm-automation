package com.nextrobotics.swinefarm.api.client

import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.base.BaseApiClient

class EventApiClient(token: String?) : BaseApiClient(token) {

    /** `GET /api/events` */
    fun list(limit: Int = 100): ApiResult = get("/api/events", mapOf("limit" to limit))

    /** `GET /api/events/{id}` */
    fun byId(id: String): ApiResult = get("/api/events/" + pathSegment(id))

    /** `GET /api/events/unread-count`, trả `{"count": N}`. */
    fun unreadCount(): ApiResult = get("/api/events/unread-count")

    fun markRead(): ApiResult = post("/api/events/mark-read")

    /** `GET /api/events/recent` (danh sách trong hộp chuông) */
    fun recent(): ApiResult = get("/api/events/recent")

    /** GET thống kê cho các box trên AI Events. */
    fun summary(): ApiResult = get("/api/events/summary")
}
