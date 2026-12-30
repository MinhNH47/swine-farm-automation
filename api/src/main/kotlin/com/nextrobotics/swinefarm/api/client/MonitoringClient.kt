package com.nextrobotics.swinefarm.api.client

class MonitoringClient(token: String) : ConfiguredApiClient(token) {
    fun summary() = get("/api/faceid/summary", mapOf("service" to SERVICE))
    fun cameras() = get("/api/cameras", mapOf("limit" to 200, "service" to SERVICE, "offset" to 0))
    fun state(id: String) = get("/api/ai-services/$SERVICE/camera-state", mapOf("cameraId" to id))
    fun zone(id: String) = get(zonePath(id))
    fun logPage(camera: String? = null, filters: Map<String, String> = emptyMap(), limit: Int = if (camera == null) LOG_PAGE else RECENT) =
        get(LOG, buildMap<String, Any> {
            require(filters.keys.none { it in setOf("limit", "service") || (camera != null && it == "cameraId") })
            putAll(filters)
            put("limit", limit)
            put("service", SERVICE)
            camera?.let { put("cameraId", it) }
        })

    companion object {
        const val SERVICE = "face-monitoring"
        const val LOG = "/api/faceid/access-log"

        /** Số lượt của khối nhận dạng gần đây. */
        const val RECENT = 5
        private const val LOG_PAGE = 100

        fun zonePath(camera: String) = "/api/cameras/$camera/face-monitoring-zone"
    }
}
