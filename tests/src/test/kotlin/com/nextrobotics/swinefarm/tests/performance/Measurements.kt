package com.nextrobotics.swinefarm.tests.performance

import kotlin.math.ceil
import org.junit.jupiter.api.Assertions.assertTrue

internal fun <T : Comparable<T>> p95(values: List<T>): T {
    require(values.isNotEmpty())
    return values.sorted()[ceil(values.size * .95).toInt() - 1]
}

// Dữ liệu thiếu hoặc sai định dạng không phải là bằng chứng hệ thống lỗi.
internal class Measurement(val run: String, val step: Int, val lines: List<String>) {
    fun rows(vararg columns: String): Sequence<Map<String, String>> {
        val header = lines.first().removePrefix("\uFEFF").split(',')
        require(header.distinct().size == header.size && (columns.toList() + "run").all { it in header })
        require(lines.size > 1)
        return lines.asSequence().drop(1).map { line ->
            val cells = line.split(',')
            require(cells.size == header.size)
            header.zip(cells).toMap().also { require(it["run"] == run && run.isNotBlank()) }
        }
    }

    fun jmeter(level: Int, start: Long, seconds: Int = 600, latency: Boolean = true) {
        val times = mutableListOf<Long>()
        val coverage = BooleanArray(seconds)
        for (r in rows("timeStamp", "allThreads", "elapsed", "success", "responseCode")) {
            val offset = r.getValue("timeStamp").toLong() - start
            require(offset in 0 until seconds * 1000L && r.getValue("allThreads").toInt() == level)
            coverage[(offset / 1000).toInt()] = true
            assertTrue(r.getValue("success").toBooleanStrict() && r.getValue("responseCode").toInt() in 200..399,
                "Bước $step: mức $level có request lỗi")
            times += r.getValue("elapsed").toLong().also { require(it >= 0) }
        }
        require(coverage.all { it })
        if (latency) assertTrue(p95(times) <= 2000, "Bước $step: P95 phản hồi vượt 2000 ms")
    }

    fun resources(level: Int?, start: Long, count: Int = 600, interval: Long = 1000) {
        val metrics = listOf("cpu", "gpu", "ram")
        val samples = rows("time", *metrics.toTypedArray()).mapIndexed { i, r ->
            if (level != null) require(r.getValue("level").toInt() == level)
            require(r.getValue("time").toLong() - start - interval * i in 0 until interval)
            metrics.map { r.getValue(it).toDouble().also { v -> require(v in 0.0..100.0) } }
        }.toList()
        require(samples.size == count)
        metrics.forEachIndexed { i, name ->
            assertTrue(p95(samples.map { it[i] }) <= 60, "Bước $step: P95 $name vượt 60%")
        }
    }

    fun pairs(ids: List<String>): Long {
        val records = rows("id", "frame", "shown").toList()
        val keys = records.map { it.getValue("id") }
        assertTrue(keys.size == 50 && keys.toSet().size == 50 && keys.none(String::isBlank) &&
            keys.sorted() == ids.sorted(), "Bước $step: 50 cặp phải khớp từng lượt Access Log")
        val frames = records.map { it.getValue("frame").toLong() }
        require(frames.sorted().zipWithNext().all { (a, b) -> b - a >= 10_000 })
        return p95(records.mapIndexed { i, r -> (r.getValue("shown").toLong() - frames[i]).also { require(it >= 0) } })
    }
}
