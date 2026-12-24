package com.nextrobotics.swinefarm.api.spec

import com.nextrobotics.swinefarm.core.base.ApiResult
import java.time.OffsetDateTime

object PigCountingSpec {
    data class Session(
        val id: String, val direction: String, val count: Int,
        val start: OffsetDateTime, val stop: OffsetDateTime?, val saved: Boolean,
    )

    data class ActiveSession(val cameraId: String, val batchCode: String, val aiCount: Int)
    data class ActiveSessionState(val session: ActiveSession?)

    fun activeSessionState(result: ApiResult): ActiveSessionState? {
        val root = result.json?.takeIf { it.isJsonObject }?.asJsonObject ?: return null
        val active = root.get("activeSession") ?: return null
        if (active.isJsonNull) return ActiveSessionState(null)
        val fields = active.takeIf { it.isJsonObject }?.asJsonObject ?: return null
        return ActiveSessionState(ActiveSession(
            fields.text("cameraId") ?: return null,
            fields.text("batchCode") ?: return null,
            ResponseSpec.integerField(fields, "aiCount") ?: return null,
        ))
    }

    fun hasBatchInHistory(result: ApiResult, cameraId: String, batchCode: String): Boolean? {
        val json = result.json ?: return null
        val items = if (json.isJsonArray) {
            if (json.asJsonArray.any { !it.isJsonObject }) return null
            json.asJsonArray.map { it.asJsonObject }
        } else {
            val rows = ResponseSpec.rootItems(json) ?: return null
            if (ResponseSpec.integerField(json, "total") != rows.size) return null
            rows
        }
        val batches = items.map { row -> (row.text("cameraId") ?: return null) to (row.text("batchCode") ?: return null) }
        return cameraId to batchCode in batches
    }

    data class BatchSession(val id: String, val running: Boolean)

    /** Các phiên mang mã lô [batchCode], không phụ thuộc tên trường mã lô; null khi không có danh sách hoặc phiên thiếu `sessionId`. */
    fun batchSessions(result: ApiResult, batchCode: String): List<BatchSession>? =
        FaceSpec.rows(result)?.filter { ResponseSpec.hasValue(it, batchCode) }?.map { row ->
            BatchSession(row.text("sessionId") ?: return null, running = row.text("stopTime") == null)
        }

    fun sessions(result: ApiResult, savedField: String): List<Session>? =
        ResponseSpec.items(result.json).map { item ->
            val start = item.text("startTime")?.let(::parseTime) ?: return null
            val stop = item.text("stopTime")?.let { parseTime(it) ?: return null }
            val saved = item.get(savedField)?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isBoolean }
                ?.asBoolean ?: return null
            Session(
                item.text("sessionId") ?: return null,
                item.text("direction")?.lowercase() ?: return null,
                item.get("aiCount")?.takeIf { it.isJsonPrimitive }?.asString?.toIntOrNull() ?: return null,
                start,
                stop,
                saved,
            )
        }

    private fun parseTime(value: String): OffsetDateTime? =
        runCatching { OffsetDateTime.parse(value) }.getOrNull()
}
