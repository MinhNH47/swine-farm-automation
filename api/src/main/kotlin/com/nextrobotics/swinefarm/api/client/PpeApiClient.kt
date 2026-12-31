package com.nextrobotics.swinefarm.api.client

import com.nextrobotics.swinefarm.core.base.ApiResult

/** Các GET của trang PPE Compliance ghi trong Testcases. Request ghi dữ liệu gửi bằng [send] theo cấu hình do dev xác nhận. */
class PpeApiClient(token: String) : ConfiguredApiClient(token) {
    fun summary(): ApiResult = get("/api/ppe/summary")

    fun cameras(): ApiResult = get("/api/cameras", mapOf("limit" to 200, "service" to "ppe", "offset" to 0))

    fun state(cameraId: String): ApiResult = get("/api/ai-services/ppe/camera-state", mapOf("cameraId" to cameraId))

    fun colours(): ApiResult = get("/api/ppe/colors")

    fun zone(cameraId: String): ApiResult = get("/api/cameras/${pathSegment(cameraId)}/roi")

    fun rules(cameraId: String): ApiResult = get("/api/ppe/cameras/${pathSegment(cameraId)}/rules")

    /** Gửi yêu cầu kiểm từ chối DELETE trong phạm vi API PPE, chỉ trên fixture test được cấp. */
    fun deleteFixture(template: String, values: Map<String, String>): ApiResult {
        val path = ApiCall("DELETE", template, null).with(values.mapValues { pathSegment(it.value) }).path
        require(path.startsWith("/api/ppe/") && path.none { it in "{}" } && path.split('/').none { it == ".." || it == "." })
        return delete(path)
    }

    /** Tối đa 5 lượt mới nhất của một camera. */
    fun recent(cameraId: String): ApiResult = get(LOG, mapOf("cameraId" to cameraId, "limit" to RECENT_SIZE))

    /** Một trang nhật ký; [offset] là tham số bỏ qua các lượt đã đọc, theo tên dev xác nhận. */
    fun log(offset: Map<String, Int> = emptyMap()): ApiResult = get(LOG, mapOf("limit" to PAGE_SIZE) + offset)

    companion object {
        const val LOG = "/api/pig-counting/ppe-events"
        const val RECENT_SIZE = 5
        const val PAGE_SIZE = 100
    }
}
