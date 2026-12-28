package com.nextrobotics.swinefarm.tests.performance

import com.nextrobotics.swinefarm.tests.support.SampleFiles
import kotlin.math.ceil
import org.junit.jupiter.api.Assertions.assertTrue

internal fun <T : Comparable<T>> p95(values: List<T>): T {
    require(values.isNotEmpty())
    return values.sorted()[ceil(values.size * .95).toInt() - 1]
}

// Dữ liệu thiếu hoặc sai định dạng không phải là bằng chứng hệ thống lỗi.
internal class Measurement(val run: String, val step: Int, val lines: List<String>) {
    private val csv by lazy { SampleFiles.parseCsv(lines.joinToString("\n")) }

    // Đọc hết lượt, bỏ riêng dòng sai cấu trúc. Xét lỗi đo trước khi báo thiếu mẫu.
    private fun scan(vararg columns: String, read: (Map<String, String>) -> Unit): Boolean {
        val header = csv.first()
        require(run.isNotBlank() && header.distinct().size == header.size && "run" in header)
        var complete = csv.size > 1 && columns.all { it in header } && lines.sumOf { it.count { ch -> ch == '"' } } % 2 == 0
        for (cells in csv.drop(1)) {
            val row = header.zip(cells).toMap()
            if (row["run"] != run || cells.size != header.size) {
                complete = false
                continue
            }
            try {
                read(row)
            } catch (_: IllegalArgumentException) {
                complete = false
            } catch (_: NoSuchElementException) {
                complete = false
            }
        }
        return complete
    }

    fun rows(vararg columns: String): List<Map<String, String>> = buildList {
        require(scan(*columns) { add(it) })
    }

    fun minutes(start: Long, hours: Int, fields: Array<out String>, check: (Int, Map<String, String>) -> Unit) {
        val seen = mutableSetOf<Int>()
        val valid = scan("time", *fields) { row ->
            val offset = row.getValue("time").toLong() - start
            require(offset in 0 until hours * 3600000L)
            val minute = (offset / 60000).toInt()
            check(minute, row)
            require(seen.add(minute))
        }
        require(valid && seen.size == hours * 60)
    }

    fun jmeter(level: Int, start: Long) {
        val times = mutableListOf<Long>()
        val offsets = mutableListOf<Long>()
        var errors = 0
        val valid = scan("timeStamp", "allThreads", "elapsed", "success", "responseCode") { row ->
            val offset = row.getValue("timeStamp").toLong() - start
            require(offset in 0 until HOLD_MS)
            val success = row["success"]?.toBooleanStrictOrNull()
            val code = row["responseCode"]?.toIntOrNull()
            if (success == false || code != null && code !in 200..399) errors++
            require(success != null && code != null && row.getValue("allThreads").toInt() == level)
            times += row.getValue("elapsed").toLong().also { require(it >= 0) }
            offsets += offset
        }
        assertTrue(errors == 0, "Bước $step: mức $level có $errors request lỗi")
        offsets.sort()
        require(offsets.isNotEmpty())
        val covered = offsets.first() <= 5000 && offsets.last() >= HOLD_MS - 5000 &&
            offsets.zipWithNext().all { (a, b) -> b - a <= 30000 }
        if (covered) assertTrue(p95(times) <= 2000, "Bước $step: P95 phản hồi vượt 2000 ms")
        require(valid && covered)
    }

    fun resources(level: Int?, start: Long, count: Int = 600, interval: Long = 1000) {
        val metrics = listOf("cpu", "gpu", "ram")
        val samples = metrics.associateWith { DoubleArray(count) }
        val seen = mutableSetOf<Int>()
        var missing = false
        val valid = scan("time", *metrics.toTypedArray()) { row ->
            if (level != null) require(row.getValue("level").toInt() == level)
            val offset = row.getValue("time").toLong() - start
            require(offset in 0 until interval * count)
            val slot = (offset / interval).toInt()
            require(seen.add(slot))
            for ((name, values) in samples) {
                val value = row[name]?.toDoubleOrNull()
                if (value == null || value !in 0.0..100.0) missing = true else values[slot] = value
            }
        }
        // Ô thiếu tạm tính 0 để chỉ kết luận Fail nếu ngay cận dưới của P95 đã vượt ngưỡng.
        for ((name, values) in samples) {
            assertTrue(p95(values.toList()) <= 60, "Bước $step: P95 $name vượt 60%")
        }
        require(valid && !missing && seen.size == count)
    }

    private companion object {
        const val HOLD_MS = 600000L
    }

    fun pairs(ids: List<String>): Long {
        val records = rows("id", "frame", "shown")
        val keys = records.map { it.getValue("id") }
        assertTrue(keys.size == 50 && keys.toSet().size == 50 && keys.none(String::isBlank) &&
            keys.sorted() == ids.sorted(), "Bước $step: 50 cặp phải khớp từng lượt Access Log")
        val frames = records.map { it.getValue("frame").toLong() }
        require(frames.sorted().zipWithNext().all { (a, b) -> b - a >= 10_000 })
        return p95(records.mapIndexed { i, r -> (r.getValue("shown").toLong() - frames[i]).also { require(it >= 0) } })
    }
}
