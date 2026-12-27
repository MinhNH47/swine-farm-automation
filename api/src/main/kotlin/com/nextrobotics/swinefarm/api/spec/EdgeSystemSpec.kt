package com.nextrobotics.swinefarm.api.spec

import com.google.gson.JsonObject
import com.nextrobotics.swinefarm.core.base.ApiResult

object EdgeSystemSpec {
    enum class ServiceGroup(val key: String) {
        AI("ai"), INFRASTRUCTURE("infra"), APPLICATION("app"),
    }

    data class Service(val id: String, val name: String, val group: ServiceGroup, val ports: List<Int>, val startedAt: String)

    data class Runtime(val started: String, val restarts: Int, val status: String)

    /** Trạng thái của dịch vụ [id]; null khi không có trường [statusKey] hoặc giá trị không phải chuỗi. */
    fun status(result: ApiResult, id: String, statusKey: String): String? = serviceRow(result, id)?.text(statusKey)

    private fun serviceRow(result: ApiResult, id: String): JsonObject? = result.json?.takeIf { it.isJsonArray }?.asJsonArray
        ?.singleOrNull { it.isJsonObject && it.asJsonObject.text("id") == id }?.asJsonObject

    fun runtime(result: ApiResult, id: String, countKey: String, statusKey: String): Runtime? {
        val row = serviceRow(result, id) ?: return null
        return Runtime(
            row.text("startedAt")?.takeIf { it.isNotBlank() } ?: return null,
            row.get(countKey)?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isNumber }?.asString?.toIntOrNull() ?: return null,
            row.text(statusKey) ?: return null,
        )
    }

    fun errorMessage(result: ApiResult): String? {
        val body = result.json ?: return result.body.trim()
        return when {
            body.isJsonObject -> body.asJsonObject.text("detail") ?: body.asJsonObject.text("message")
            body.isJsonPrimitive && body.asJsonPrimitive.isString -> body.asString
            else -> null
        }
    }

    fun services(result: ApiResult): List<Service>? {
        val array = result.json?.takeIf { it.isJsonArray }?.asJsonArray ?: return null
        return array.map { element ->
            val service = element.takeIf { it.isJsonObject }?.asJsonObject ?: return null
            val ports = service.get("ports")?.takeIf { it.isJsonArray }?.asJsonArray ?: return null
            val group = service.text("group")
            Service(
                service.text("id") ?: return null, service.text("displayName") ?: return null,
                ServiceGroup.entries.firstOrNull { it.key == group } ?: return null,
                ports.map { port ->
                    port.takeIf { it.isJsonPrimitive }?.asString?.trim()?.removePrefix(":")?.toIntOrNull() ?: return null
                },
                service.text("startedAt").orEmpty(),
            )
        }
    }

}
