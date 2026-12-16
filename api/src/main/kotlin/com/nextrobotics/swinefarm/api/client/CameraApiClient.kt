package com.nextrobotics.swinefarm.api.client

import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.base.BaseApiClient
import java.time.LocalDate

class CameraApiClient(token: String?, targetOrigin: String? = null) : BaseApiClient(token, targetOrigin) {
    /** GET /api/cameras */
    fun list(limit: Int = 500): ApiResult = get("/api/cameras", mapOf("limit" to limit))

    fun restoreFixture(path: String, body: String): ApiResult = post(path, body)

    fun recordings(cameraId: String, date: LocalDate): ApiResult =
        get("/api/cameras/${pathSegment(cameraId)}/recordings", mapOf("date" to date))
}
