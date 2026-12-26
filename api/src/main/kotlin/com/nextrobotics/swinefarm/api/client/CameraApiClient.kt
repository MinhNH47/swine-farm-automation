package com.nextrobotics.swinefarm.api.client

import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.base.BaseApiClient
import java.time.LocalDate

class CameraApiClient(token: String?, targetOrigin: String? = null) : BaseApiClient(token, targetOrigin) {
    /** GET /api/cameras */
    fun list(limit: Int = LIST_LIMIT): ApiResult = get("/api/cameras", mapOf("limit" to limit))

    /** GET /api/cameras, lọc theo service và khu vực; [zone] null là mọi khu vực */
    fun ofService(service: String, zone: String? = null): ApiResult =
        get("/api/cameras", buildMap { zone?.let { put("zone", it) }; put("service", service); put("limit", 200) })

    fun rename(cameraId: String, name: String): ApiResult =
        put("/api/cameras/" + pathSegment(cameraId), mapOf("name" to name))

    fun remove(cameraId: String): ApiResult = delete("/api/cameras/" + pathSegment(cameraId))

    fun stopService(pathTemplate: String, cameraId: String, service: String): ApiResult {
        require(pathTemplate.startsWith("/api/") && !pathTemplate.any { it == '?' || it == '#' || it == '\\' } &&
            pathTemplate.split('/').none { it == ".." || it == "." } &&
            "{cameraId}" in pathTemplate && "{service}" in pathTemplate) { "Chưa có đường dẫn dừng service đã xác nhận" }
        return post(pathTemplate.replace("{cameraId}", pathSegment(cameraId)).replace("{service}", pathSegment(service)))
    }

    /** GET /api/cameras/{id}/face-roi */
    fun faceRoi(cameraId: String): ApiResult = get("/api/cameras/${pathSegment(cameraId)}/face-roi")

    /** 5 lượt kiểm tra PPE mới nhất của camera. */
    fun ppeLog(cameraId: String): ApiResult = get("/api/pig-counting/ppe-events", mapOf("cameraId" to cameraId, "limit" to 5))

    fun recordings(cameraId: String, date: LocalDate): ApiResult =
        get("/api/cameras/${pathSegment(cameraId)}/recordings", mapOf("date" to date))

    companion object {
        /** Số camera tối đa của một lần đọc danh sách. */
        const val LIST_LIMIT = 500
    }
}
