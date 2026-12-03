package com.nextrobotics.swinefarm.api.spec

import com.nextrobotics.swinefarm.core.base.ApiResult
import java.time.OffsetDateTime

object PigCountingSpec {
    data class Session(val id: String, val direction: String, val count: Int, val stop: OffsetDateTime?, val saved: Boolean)

    fun sessions(result: ApiResult, savedField: String): List<Session>? =
        ResponseSpec.items(result.json).map { item ->
            val stop = item.text("stopTime")?.let { runCatching { OffsetDateTime.parse(it) }.getOrNull() }
            val saved = item.get(savedField)?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isBoolean }
                ?.asBoolean ?: return null
            Session(
                item.text("sessionId") ?: return null,
                item.text("direction")?.lowercase() ?: return null,
                item.get("aiCount")?.takeIf { it.isJsonPrimitive }?.asString?.toIntOrNull() ?: return null,
                stop,
                saved,
            )
        }
}
