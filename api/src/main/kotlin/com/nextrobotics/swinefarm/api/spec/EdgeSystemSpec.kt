package com.nextrobotics.swinefarm.api.spec

import com.nextrobotics.swinefarm.core.base.ApiResult

object EdgeSystemSpec {
    data class Service(val id: String, val name: String, val group: String, val ports: List<Int>, val startedAt: String)

    fun services(result: ApiResult): List<Service>? {
        val array = result.json?.takeIf { it.isJsonArray }?.asJsonArray ?: return null
        return array.map { element ->
            val service = element.takeIf { it.isJsonObject }?.asJsonObject ?: return null
            val ports = service.get("ports")?.takeIf { it.isJsonArray }?.asJsonArray ?: return null
            Service(
                service.text("id") ?: return null, service.text("displayName") ?: return null,
                service.text("group") ?: return null,
                ports.map { port ->
                    port.takeIf { it.isJsonPrimitive }?.asString?.trim()?.removePrefix(":")?.toIntOrNull() ?: return null
                },
                service.text("startedAt").orEmpty(),
            )
        }
    }

    fun logLines(result: ApiResult): List<String>? {
        val root = result.json?.takeIf { it.isJsonObject }?.asJsonObject ?: return null
        val lines = root.get("lines")?.takeIf { it.isJsonArray }?.asJsonArray ?: return null
        return lines.map { item ->
            val line = item.takeIf { it.isJsonObject }?.asJsonObject ?: return null
            val timestamp = line.text("ts") ?: return null
            val stream = line.text("stream") ?: return null
            val text = line.text("text") ?: return null
            "$timestamp [$stream] $text"
        }
    }
}
