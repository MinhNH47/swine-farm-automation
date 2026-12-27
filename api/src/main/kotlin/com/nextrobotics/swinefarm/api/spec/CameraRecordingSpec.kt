package com.nextrobotics.swinefarm.api.spec

import com.nextrobotics.swinefarm.core.base.ApiResult
import java.time.Instant
import java.time.OffsetDateTime

/** Dữ liệu nguồn để xác nhận fixture trước khi kiểm giao diện Playback. */
object CameraRecordingSpec {
    data class Interval(val start: Instant, val end: Instant)

    class Coverage(private val intervals: List<Interval>) {
        fun isEmpty(): Boolean = intervals.isEmpty()

        fun intersects(start: Instant, end: Instant): Boolean =
            intervals.any { it.start < end && it.end > start }

        fun covers(start: Instant, end: Instant): Boolean {
            var coveredThrough = start
            for (interval in intervals) {
                if (interval.start > coveredThrough) break
                if (interval.end > coveredThrough) coveredThrough = interval.end
                if (coveredThrough >= end) return true
            }
            return false
        }
    }

    fun coverage(result: ApiResult): Coverage? {
        val response = result.json?.takeIf { it.isJsonObject }?.asJsonObject ?: return null
        val segments = response.get("segments")?.takeIf { it.isJsonArray }?.asJsonArray ?: return null
        val intervals = segments.map { entry ->
            val segment = entry.takeIf { it.isJsonObject }?.asJsonObject ?: return null
            val start = instant(segment.text("start")) ?: return null
            val duration = segment.get("durationSec")?.takeIf { it.isJsonPrimitive }?.asString
                ?.toDoubleOrNull()?.takeIf { it.isFinite() && it > 0 } ?: return null
            Interval(start, start.plusMillis((duration * 1_000).toLong()))
        }
        return Coverage(intervals.sortedBy(Interval::start))
    }

    /** Trường `start` của đoạn ghi có một trường mang đúng tên tệp hoặc mã [file]; null khi không có đúng một đoạn như vậy. */
    fun startOf(result: ApiResult, file: String): String? = ResponseSpec.items(result.json)
        .singleOrNull { segment -> segment.entrySet().any { it.value.isJsonPrimitive && it.value.asString == file } }?.text("start")

    private fun instant(text: String?): Instant? =
        text?.let { runCatching { OffsetDateTime.parse(it).toInstant() }.getOrNull() }
}
