package com.nextrobotics.swinefarm.api.client

import com.nextrobotics.swinefarm.core.base.BaseApiClient

class EdgeSystemApiClient(token: String) : BaseApiClient(token) {
    fun overview() = get(OVERVIEW)
    fun services() = get(SERVICES)
    fun ppeCameraState(cameraId: String) = get("/api/ai-services/ppe/camera-state", mapOf("cameraId" to cameraId))
    fun requestPpeRestart(path: String, field: String, confirmation: String) =
        post(path, mapOf(field to confirmation))

    companion object {
        const val OVERVIEW = "/api/system/overview"
        const val SERVICES = "/api/system/services"
        const val RESOURCES = "/api/system/resources"
    }
}
