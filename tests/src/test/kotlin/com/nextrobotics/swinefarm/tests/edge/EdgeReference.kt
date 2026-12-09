package com.nextrobotics.swinefarm.tests.edge

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.nextrobotics.swinefarm.core.config.EnvConfig
import java.time.Duration
import java.time.Instant

/** Số đối chứng do dev lấy từ lệnh trên chính máy Edge của fixture. */
internal class EdgeReference private constructor(private val fields: JsonObject) {
    fun text(name: String): String? = value(name)?.takeIf { it.isString }?.asString?.trim()?.takeIf(String::isNotEmpty)
    fun number(name: String): Double? = value(name)?.takeIf { it.isNumber }?.asDouble?.takeIf(Double::isFinite)

    private fun value(name: String) = fields.get(name)?.takeIf { it.isJsonPrimitive }?.asJsonPrimitive

    companion object {
        const val KEY = "SF_EDGE_REFERENCE_JSON"

        fun read(testId: String): EdgeReference? {
            val source = EnvConfig.optional(KEY) ?: return null
            val fields = runCatching { JsonParser.parseString(source).asJsonObject }.getOrNull()
                ?: error("Biến $KEY cần chứa một object JSON")
            val sample = fields.get(testId) ?: return null
            val data = sample.takeIf { it.isJsonObject }?.asJsonObject ?: error("Mẫu $testId phải là object JSON")
            val timestamp = runCatching { Instant.parse(data.get("capturedAt").asString) }.getOrNull()
                ?: error("Mẫu $testId thiếu capturedAt dạng ISO-8601")
            if (Duration.between(timestamp, Instant.now()).abs() > Duration.ofMinutes(2)) return null
            return EdgeReference(data)
        }
    }
}
