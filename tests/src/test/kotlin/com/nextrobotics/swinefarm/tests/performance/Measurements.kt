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

    fun jmeter(level: Int, start: Long, report: (Double, Long) -> Unit = { _, _ -> }) {
        val times = mutableListOf<Long>()
        val offsets = mutableListOf<Long>()
        var errors = 0
        var disconnected = false
        var unknown = false
        val valid = scan("timeStamp", "allThreads", "elapsed", "success", "responseCode") { row ->
            val offset = row.getValue("timeStamp").toLong() - start
            require(offset in 0 until HOLD_MS)
            val count = row["disconnects"]?.toIntOrNull()
            if (count == null || count < 0) unknown = true else if (count > 0) disconnected = true
            val success = row["success"]?.toBooleanStrictOrNull()
            val code = row["responseCode"]?.toIntOrNull()
            if (success == false || code != null && code !in 200..399) errors++
            require(success != null && (!success || code != null) && row.getValue("allThreads").toInt() == level)
            times += row.getValue("elapsed").toLong().also { require(it >= 0) }
            offsets += offset
        }
        offsets.sort()
        val covered = offsets.isNotEmpty() && offsets.first() <= 5000 && offsets.last() >= HOLD_MS - 5000 &&
            offsets.zipWithNext().all { (a, b) -> b - a <= 30000 }
        if (valid && covered) report(100.0 * errors / times.size, p95(times))
        assertTrue(!disconnected, "Bước $step: mức $level có phiên bị ngắt")
        require(valid && covered && !unknown)
    }

    fun simulation(start: Long) {
        val sessions = rows("id", "mode", "start", "end", "firstMs", "disconnects")
        require(sessions.size == 30 && sessions.map { it.getValue("id") }.toSet().size == 30 &&
            sessions.none { it.getValue("id").isBlank() } &&
            sessions.count { it["mode"] == "wall" } == 2 && sessions.count { it["mode"] == "single" } == 28)
        val begin = sessions.maxOf { it.getValue("start").toLong() }
        val end = sessions.minOf { it.getValue("end").toLong() }
        for (session in sessions) {
            val from = session.getValue("start").toLong()
            val to = session.getValue("end").toLong()
            require(from >= start && to <= start + 72 * 3600000L && from <= to)
            val disconnects = session.getValue("disconnects").toInt()
            require(disconnects >= 0)
            assertTrue(disconnects == 0, "Bước $step: có phiên bị ngắt")
            assertTrue(session.getValue("firstMs").toLong() in 0..(to - from), "Bước $step: có phiên không có hình")
        }
        assertTrue(end - begin >= 1800000, "Bước $step: 30 phiên chưa chạy đồng thời đủ 30 phút")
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

    fun uniforms(farm: Farm): List<Uniform> {
        val assignments = rows("farm", "camera", "area", "uniform").map {
            require(it["farm"] == farm.name)
            Uniform(it.getValue("camera").trim(), it.getValue("area").trim(), it.getValue("uniform").trim())
        }
        require(assignments.size == farm.ppeCount && assignments.map { it.camera }.distinct().size == farm.ppeCount)
        require(assignments.all { it.camera.isNotBlank() && it.area.isNotBlank() && it.outfit.isNotBlank() })
        return assignments
    }

    fun exportedTurns(): List<String> {
        val records = rows("id", "recentRows")
        val ids = records.map { it.getValue("id") }
        assertTrue(distinctTurns(ids), "Bước $step: cần 50 mã lượt khác nhau của TCACC_001")
        for (record in records) {
            assertTrue(record.getValue("recentRows").toInt() == 1, "Bước $step: mỗi lượt phải thêm đúng một dòng gần đây")
        }
        return ids
    }

    fun pairs(ids: List<String>, standalone: Boolean = true): Long {
        val records = rows("id", "frame", "shown")
        val keys = records.map { it.getValue("id") }
        assertTrue(distinctTurns(keys) &&
            keys.sorted() == ids.sorted(), "Bước $step: 50 cặp phải khớp từng lượt Access Log")
        val frames = records.map { it.getValue("frame").toLong() }
        if (standalone) require(frames.sorted().zipWithNext().all { (a, b) -> b - a >= 10_000 })
        return p95(records.mapIndexed { i, r -> (r.getValue("shown").toLong() - frames[i]).also { require(it >= 0) } })
    }
}

internal enum class Farm(val ppeCount: Int) { TC1(20), TC2(28) }

internal data class Uniform(val camera: String, val area: String, val outfit: String)

internal fun verifyUniforms(expected: List<Uniform>, observed: List<Uniform>) {
    assertTrue(observed.size == expected.size && observed.toSet() == expected.toSet(),
        "Bước 6: danh sách camera, khu vực hoặc bộ đồng phục khác danh sách CP")
}

private fun distinctTurns(ids: List<String>) =
    ids.size == 50 && ids.none(String::isBlank) && ids.toSet().size == 50

internal fun verifyAccessLog(ids: List<String>, actual: List<String>) {
    val counts = actual.groupingBy { it }.eachCount()
    assertTrue(distinctTurns(ids) && ids.all { counts[it] == 1 },
        "Bước 3: mỗi lượt trong 50 lượt đo phải có đúng một dòng Access Log")
}
