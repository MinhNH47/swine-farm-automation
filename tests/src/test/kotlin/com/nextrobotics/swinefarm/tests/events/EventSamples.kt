package com.nextrobotics.swinefarm.tests.events

import com.google.gson.JsonObject
import com.nextrobotics.swinefarm.api.spec.EventResponseSpec
import com.nextrobotics.swinefarm.tests.support.SampleFiles
import kotlin.math.ceil

internal object EventSamples {
    fun p95(values: Collection<Double>): Double {
        require(values.isNotEmpty() && values.all { it.isFinite() && it >= 0 })
        return values.sorted()[ceil(values.size * .95).toInt() - 1]
    }

    fun timings(text: String, field: String): Map<String, Double> {
        val rows = SampleFiles.parseCsv(text)
        require(rows.size == 101 && rows.first() == listOf("eventId", field))
        return rows.drop(1).associate { cells ->
            require(cells.size == 2 && cells.first().isNotBlank())
            cells.first().trim() to cells.last().trim().toDouble().also { require(it.isFinite() && it >= 0) }
        }.also { require(it.size == 100) }
    }

    fun belongsToRun(events: List<JsonObject>, kinds: Set<String>, start: Long): Boolean =
        events.size == 100 && events.mapNotNull(EventResponseSpec::id).distinct().size == 100 &&
            events.map(EventResponseSpec::type).toSet() == kinds && events.all {
                val time = EventResponseSpec.time(it) ?: return@all false
                time.toEpochMilli() in start until start + 72 * 3600000L
            }

    fun history(text: String, run: String, start: Long): Map<String, Double> {
        val rows = SampleFiles.parseCsv(text)
        val header = rows.first()
        require(rows.size == 4321 && header.distinct().size == header.size)
        val metrics = listOf("cpu", "gpu", "ram").associateWith { mutableListOf<Double>() }
        rows.drop(1).forEachIndexed { i, cells ->
            require(header.size == cells.size)
            val row = header.zip(cells).toMap()
            require(row["run"] == run && row.getValue("time").toLong() - start - i * 60000L in 0 until 60000L)
            metrics.forEach { (key, values) ->
                values += row.getValue(key).toDouble().also { require(it in 0.0..100.0) }
            }
        }
        return metrics.mapValues { p95(it.value) }
    }

    fun evidenceIds(numbers: List<Int>) = numbers.filter { it in 1..9 && it != 3 }.distinct().take(5)
}
