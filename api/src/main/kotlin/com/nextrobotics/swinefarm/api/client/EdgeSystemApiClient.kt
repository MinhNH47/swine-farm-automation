package com.nextrobotics.swinefarm.api.client

import com.nextrobotics.swinefarm.core.base.BaseApiClient

class EdgeSystemApiClient(token: String) : BaseApiClient(token) {
    fun overview() = get(OVERVIEW)
    fun services() = get(SERVICES)
    fun logs(container: String) = get(logsPath(pathSegment(container)))

    companion object {
        const val OVERVIEW = "/api/system/overview"
        const val SERVICES = "/api/system/services"
        const val RESOURCES = "/api/system/resources"

        fun logsPath(container: String): String = "$SERVICES/$container/logs"
    }
}
