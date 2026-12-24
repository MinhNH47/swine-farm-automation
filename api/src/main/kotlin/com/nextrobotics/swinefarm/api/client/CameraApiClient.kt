package com.nextrobotics.swinefarm.api.client

import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.base.BaseApiClient
import java.time.LocalDate

class CameraApiClient(token: String?, targetOrigin: String? = null) : BaseApiClient(token, targetOrigin) {
    /** GET /api/cameras */
    fun list(limit: Int = 500): ApiResult = get("/api/cameras", mapOf("limit" to limit))

    /** GET /api/cameras, lọc theo khu vực và service */
    fun inZone(zone: String, service: String): ApiResult =
        get("/api/cameras", mapOf("zone" to zone, "service" to service, "limit" to 200))

    fun restoreFixture(path: String, body: String): ApiResult = post(path, body)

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

    fun recordings(cameraId: String, date: LocalDate): ApiResult =
        get("/api/cameras/${pathSegment(cameraId)}/recordings", mapOf("date" to date))
}
