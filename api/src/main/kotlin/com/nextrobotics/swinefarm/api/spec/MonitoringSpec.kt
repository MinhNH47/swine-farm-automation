package com.nextrobotics.swinefarm.api.spec

import com.nextrobotics.swinefarm.api.client.MonitoringClient
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.utils.TimeText
import java.time.Instant
import java.time.LocalDate

/** Tên trường do dev xác nhận, không suy diễn theo FaceID Access. */
object MonitoringSpec {
    class Entry(val id: String, val at: Instant, val camera: String, val person: String, val type: String, val result: String)

    private fun fields(names: String, count: Int) = fieldNames(names, count)?.takeIf { it.distinct().size == count }

    fun summary(response: ApiResult, names: String): List<Int>? = response.counts(names, 4)

    fun vertices(response: ApiResult, key: String): Int? =
        response.payload()?.get(key)?.takeIf { it.isJsonArray }?.asJsonArray?.size()

    fun entries(response: ApiResult, names: String): List<Entry>? {
        val keys = fields(names, 7) ?: return null
        val root = response.json ?: return null
        val holder = response.payload() ?: root
        val array = when {
            holder.isJsonArray -> holder.asJsonArray
            holder.isJsonObject -> holder.asJsonObject.entrySet().singleOrNull { it.value.isJsonArray }?.value?.asJsonArray
            else -> null
        } ?: return null
        val seen = mutableSetOf<String>()
        return array.map { element ->
            val row = element.takeIf { it.isJsonObject }?.asJsonObject ?: return null
            val values = keys.map { row.get(it)?.takeIf { v -> v.isJsonPrimitive }?.asString?.takeIf(String::isNotBlank) ?: return null }
            if (values[0] != MonitoringClient.SERVICE || !seen.add(values[1])) return null
            Entry(values[1], TimeText.parseInstant(values[2]) ?: return null, values[3], values[4], values[5], values[6])
        }
    }

    fun validService(response: ApiResult, names: String): Boolean? {
        val service = fields(names, 7)?.first() ?: return null
        val rows = FaceSpec.rows(response) ?: return null
        if (rows.any { it.get(service)?.isJsonPrimitive != true }) return null
        return rows.all { it.get(service).asString == MonitoringClient.SERVICE }
    }

    fun counts(rows: List<Entry>, day: LocalDate): List<Int>? {
        val today = rows.filter { it.at.atZone(TimeText.VN_ZONE).toLocalDate() == day }
        if (today.any { it.result !in setOf("Approved", "Denied", "Unknown") }) return null
        val strangers = today.count { it.result == "Unknown" }
        return listOf(today.size, today.size - strangers, strangers)
    }
}
