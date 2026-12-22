package com.nextrobotics.swinefarm.api.client

import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.base.BaseApiClient

/**
 * Request do dev xác nhận, khai báo trong cấu hình dạng `METHOD /api/path [body JSON]`.
 * Chỉ nhận GET, POST, PUT, PATCH tới `/api/` cùng web: không xóa hồ sơ xe và không gọi máy khác.
 */
data class ApiCall(val method: String, val path: String, val body: String?) {
    /** Thay `{areaId}`, `{cameraId}`… trong path và body. */
    fun with(values: Map<String, String>): ApiCall {
        fun String.filled() = values.entries.fold(this) { text, (key, value) -> text.replace("{$key}", value) }
        return copy(path = path.filled(), body = body?.filled())
    }

    companion object {
        private val METHODS = setOf("GET", "POST", "PUT", "PATCH")

        fun parse(text: String): ApiCall? {
            val parts = text.trim().split(Regex("""\s+"""), limit = 3)
            val method = parts[0].uppercase()
            if (parts.size < 2 || method !in METHODS || !parts[1].startsWith("/api/")) return null
            return ApiCall(method, parts[1], parts.getOrNull(2))
        }
    }
}

class VehicleApiClient(token: String?) : BaseApiClient(token) {
    /** GET /api/vehicle-access/log */
    fun log(limit: Int, areaId: String? = null): ApiResult =
        get(LOG, buildMap { put("limit", limit); areaId?.let { put("areaId", it) } })

    /** GET /api/vehicle-access/whitelist */
    fun whitelist(): ApiResult = get(WHITELIST)

    /** PATCH /api/vehicle-access/whitelist/{id} */
    fun updateVehicle(id: String, fields: Map<String, String>): ApiResult = patch("$WHITELIST/${pathSegment(id)}", fields)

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

    fun send(call: ApiCall): ApiResult = when (call.method) {
        "GET" -> get(call.path)
        "POST" -> post(call.path, call.body)
        "PUT" -> put(call.path, call.body.orEmpty())
        else -> patch(call.path, call.body.orEmpty())
    }

    companion object {
        const val LOG = "/api/vehicle-access/log"
        const val WHITELIST = "/api/vehicle-access/whitelist"
    }
}
