package com.nextrobotics.swinefarm.api.client

import com.nextrobotics.swinefarm.core.base.ApiResult

/** Các GET của FaceID ghi trong Testcases. Request khác do dev cung cấp qua [send]. */
class FaceApiClient(token: String?, targetOrigin: String? = null) : ConfiguredApiClient(token, targetOrigin) {
    /** GET /api/faceid/summary */
    fun summary(): ApiResult = get("/api/faceid/summary", mapOf("service" to SERVICE))

    /** GET /api/faceid/access-log */
    fun accessLog(limit: Int, cameraId: String? = null): ApiResult = get(
        ACCESS_LOG, buildMap { put("limit", limit); put("service", SERVICE); cameraId?.let { put("cameraId", it) } },
    )

    /** GET /api/faceid/profiles */
    fun profiles(offset: Int): ApiResult = profilesAt(offset.toString())

    /** `offset` đúng nguyên chuỗi [offset], để kiểm giá trị không phải số. */
    fun profilesAt(offset: String): ApiResult = get("/api/faceid/profiles", mapOf("limit" to PROFILE_PAGE, "offset" to offset))

    /** GET /api/cameras, chỉ camera đã gán FaceID */
    fun cameras(): ApiResult = get("/api/cameras", mapOf("limit" to CAMERA_PAGE, "service" to SERVICE, "offset" to 0))

    /** GET /api/ai-services/faceid/camera-state */
    fun cameraState(cameraId: String): ApiResult = get("/api/ai-services/faceid/camera-state", mapOf("cameraId" to cameraId))

    companion object {
        const val ACCESS_LOG = "/api/faceid/access-log"
        const val PROFILE_PAGE = 50
        const val CAMERA_PAGE = 200
        private const val SERVICE = "faceid"
    }
}
