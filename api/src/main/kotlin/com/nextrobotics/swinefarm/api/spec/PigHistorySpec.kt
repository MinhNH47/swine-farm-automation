package com.nextrobotics.swinefarm.api.spec

import com.nextrobotics.swinefarm.core.base.ApiResult
import java.time.LocalDate
import java.time.ZoneId

object PigHistorySpec {
    val vietnam: ZoneId = ZoneId.of("Asia/Ho_Chi_Minh")

    data class Fields(val saved: String, val expected: String, val camera: String, val batch: String)
    data class Entry(
        val session: PigCountingSpec.Session, val expected: Int, val camera: String, val batch: String,
    ) {
        val id get() = session.id
        val diff get() = session.count - expected
        val status get() = if (diff == 0) "Matched" else "Discrepancy"
        val day get() = session.start.atZoneSameInstant(vietnam).toLocalDate()
    }

    fun entries(result: ApiResult, fields: Fields): List<Entry>? {
        val items = ResponseSpec.rootItems(result.json) ?: return null
        val sessions = PigCountingSpec.sessions(result, fields.saved) ?: return null
        if (sessions.size != items.size || sessions.distinctBy { it.id }.size != items.size) return null
        return items.zip(sessions).map { (item, s) ->
            if ((s.stop == null && item.get("stopTime")?.isJsonNull != true) || s.saved && s.stop == null || s.stop?.isBefore(s.start) == true ||
                s.count < 0 || s.direction !in setOf("in", "out") || s.id.isBlank()) return null
            Entry(s, ResponseSpec.integerField(item, fields.expected)?.takeIf { it >= 0 } ?: return null,
                item.text(fields.camera)?.takeIf(String::isNotBlank) ?: return null,
                item.text(fields.batch)?.takeIf(String::isNotBlank) ?: return null)
        }
    }

    data class Region(val vertices: Int, val anchor: String, val frames: Int)

    fun region(result: ApiResult, fields: List<String>): Region? {
        if (fields.size != 3 || fields.distinct().size != 3 || fields.any(String::isBlank)) return null
        val root = result.json?.takeIf { it.isJsonObject }?.asJsonObject ?: return null
        val points = root.get(fields[0])?.takeIf { it.isJsonArray }?.asJsonArray ?: return null
        if (points.any { !it.isJsonObject && !it.isJsonArray }) return null
        return Region(points.size(), root.text(fields[1]) ?: return null,
            ResponseSpec.integerField(root, fields[2]) ?: return null)
    }

    fun totals(entries: List<Entry>, day: LocalDate): List<Long> {
        val saved = entries.filter { it.session.saved && it.session.stop?.atZoneSameInstant(vietnam)?.toLocalDate() == day }
        return listOf(saved.size.toLong(), saved.sumOf { it.session.count.toLong() }, saved.count { it.diff != 0 }.toLong())
    }

    /** Hai trường API phải cùng thuộc đúng một phiên đã lưu. */
    fun resultFields(result: ApiResult, id: String, status: String, reason: String): Pair<String?, String?>? =
        ResponseSpec.items(result.json).singleOrNull { it.text("sessionId") == id }?.let { it.text(status) to it.text(reason) }
}
