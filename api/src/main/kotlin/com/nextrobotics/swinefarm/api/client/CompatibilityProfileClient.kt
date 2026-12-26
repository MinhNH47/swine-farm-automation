package com.nextrobotics.swinefarm.api.client

import com.nextrobotics.swinefarm.core.base.BaseApiClient

class CompatibilityProfileClient(token: String) : BaseApiClient(token) {
    fun profiles(offset: Int) = get("/api/faceid/profiles", mapOf("offset" to offset, "limit" to 50))
}
