package com.nextrobotics.swinefarm.api.client

import com.nextrobotics.swinefarm.core.base.ApiResult

class VehicleApiClient(token: String?) : ConfiguredApiClient(token) {
    /** GET /api/vehicle-access/log */
    fun log(limit: Int, areaId: String? = null): ApiResult =
        get(LOG, buildMap { put("limit", limit); areaId?.let { put("areaId", it) } })

    /** GET /api/vehicle-access/whitelist */
    fun whitelist(): ApiResult = get(WHITELIST)

    /** GET /api/vehicle-access/areas/{areaId}/disinfection */
    fun disinfection(areaId: String): ApiResult = get("/api/vehicle-access/areas/${pathSegment(areaId)}/disinfection")

    /** GET /api/cameras theo khu vực, chỉ camera của dịch vụ xe. */
    fun areaCameras(zone: String): ApiResult =
        get("/api/cameras", mapOf("zone" to zone, "service" to "vehicle", "limit" to 200))

    /** GET /api/ai-services/disinfection/camera-state */
    fun cameraState(cameraId: String): ApiResult =
        get("/api/ai-services/disinfection/camera-state", mapOf("cameraId" to cameraId))

    /** GET /api/cameras/{id}/vehicle-zones */
    fun zones(cameraId: String): ApiResult = get("/api/cameras/${pathSegment(cameraId)}/vehicle-zones")

    companion object {
        const val LOG = "/api/vehicle-access/log"
        const val WHITELIST = "/api/vehicle-access/whitelist"
    }
}
