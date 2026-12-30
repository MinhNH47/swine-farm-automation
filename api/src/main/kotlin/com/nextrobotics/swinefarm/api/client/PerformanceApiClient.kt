package com.nextrobotics.swinefarm.api.client

import com.nextrobotics.swinefarm.core.base.BaseApiClient

class PerformanceApiClient(token: String) : BaseApiClient(token) {
    fun sessions(limit: Int) = get("/api/pig-counting/sessions", mapOf("limit" to limit))
    fun monitoring() = get(MonitoringClient.LOG, mapOf("limit" to 50, "service" to "face-monitoring"))
    fun ppe() = get("/api/pig-counting/ppe-events", mapOf("limit" to 50))
}
