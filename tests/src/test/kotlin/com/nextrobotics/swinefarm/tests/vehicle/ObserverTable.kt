package com.nextrobotics.swinefarm.tests.vehicle

import com.nextrobotics.swinefarm.core.utils.TimeText
import com.nextrobotics.swinefarm.tests.support.SampleFiles
import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/** Bảng đối chiếu CSV do quan sát viên ghi: dòng đầu là tiêu đề, mỗi dòng sau là một lượt với 4 mốc giờ Việt Nam. */
internal object ObserverTable {
    val MARKS = listOf("xe đến", "vào nhà khử trùng", "vào khu cách ly", "rời khu cách ly")
    const val TIME_FORMAT = "dd/MM/yyyy HH:mm:ss"
    private val FORMAT = DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm:ss")

    fun header(): String = (listOf("lượt") + MARKS).joinToString(",")

    /** Mốc giờ của từng lượt; null khi thiếu mốc hoặc có giờ sai dạng. */
    fun parse(csv: String): List<List<Instant>>? = SampleFiles.parseCsv(csv).drop(1).map { row ->
        val marks = row.drop(1).map { cell -> runCatching { LocalDateTime.parse(cell.trim(), FORMAT) }.getOrNull() ?: return null }
        if (marks.size != MARKS.size) return null
        marks.map { it.atZone(TimeText.VN_ZONE).toInstant() }
    }

    /** Các mốc của hệ thống [logged] lệch quá [limit] so với [observed], tính cả hai chiều. */
    fun tooFar(observed: List<List<Instant>>, logged: List<List<Instant>>, limit: Duration): List<String> =
        observed.zip(logged).flatMapIndexed { turn, (seen, saved) ->
            MARKS.indices.mapNotNull { mark ->
                val gap = Duration.between(seen[mark], saved[mark])
                if (gap.abs() > limit) "lượt ${turn + 1}, ${MARKS[mark]} lệch ${gap.toMillis() / 1000.0} giây" else null
            }
        }
}
