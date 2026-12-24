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

    /** [id] null khi API không trả `sessionId`. [stopped] false khi `stopTime` là JSON null, null khi không đọc được `stopTime`. */
    data class BatchSession(val id: String?, val stopped: Boolean?)

    /** Các phiên có giá trị trùng một trong [marks] (mã lô, mã phiên), không phụ thuộc tên trường mã lô; null khi không có danh sách. */
    fun markedSessions(result: ApiResult, marks: Collection<String>): List<BatchSession>? =
        FaceSpec.rows(result)?.filter { row -> marks.any { ResponseSpec.hasValue(row, it) } }?.map { row ->
            BatchSession(row.text("sessionId"), stopped = if (row.get("stopTime")?.isJsonNull == true) false else row.text("stopTime")?.let { true })
        }

    /** Mã phiên trong response của request tạo phiên; null khi không có `sessionId`. */
    fun createdSessionId(result: ApiResult): String? =
        result.json?.takeIf { it.isJsonObject }?.asJsonObject?.let { it.text("sessionId") ?: it.objectAt("data")?.text("sessionId") }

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
