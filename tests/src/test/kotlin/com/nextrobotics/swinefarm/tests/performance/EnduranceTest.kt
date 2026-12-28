package com.nextrobotics.swinefarm.tests.performance

import com.nextrobotics.swinefarm.pages.common.EdgeDevicesPage
import com.nextrobotics.swinefarm.pages.common.EdgeServicesPage
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardOpenOption.CREATE_NEW
import java.time.Instant
import java.time.Duration
import java.util.Properties


abstract class EdgePerformanceSupport : PerformanceSupport() {
    protected fun uptime(edge: EdgeDevicesPage, step: Int, timeout: Long = 10000): Long {
        verify(timeout > 0 && edge.waitUntil(timeout) { edge.infoLabels().lastOrNull() == "Host uptime" },
            step, "thiếu Host uptime trong hạn")
        val parts = Regex("""(\d+)d (\d+)h (\d+)m""").matchEntire(edge.infoValues().last())
            ?: blocked(step, "không đọc được Host uptime")
        val (d, h, m) = parts.groupValues.drop(1).map(String::toLong)
        return d * 1440 + h * 60 + m
    }

    protected fun services(step: Int, deadline: Instant? = null, overview: (EdgeDevicesPage) -> Unit = {}): Map<String, Int> {
        view.navigate(routes[5])
        overview(EdgeDevicesPage())
        val table = EdgeServicesPage()
        table.openServices()
        val remaining = deadline?.let { Duration.between(Instant.now(), it).toMillis() } ?: 10000L
        verify(remaining > 0 && table.waitUntil(remaining) { table.rowCount() == 13 && table.groups().flatten().let { rows ->
            rows.size == 13 && rows.all { it.status == "Running" }
        } }, step, "cần 13 dịch vụ Running")
        return table.groups().flatten().associate {
            it.identity.first() to (it.restartCount.toIntOrNull() ?: blocked(step, "thiếu restart count"))
        }.also {
            verify(it.size == 13, step, "trùng dịch vụ")
            log.info("Bước {} số lần restart {}", step, it)
        }
    }
}

@Tag("TCPERF")
class EnduranceTest : EdgePerformanceSupport() {
    private data class Baseline(val start: Long, val uptime: Long, val restarts: Map<String, Int>)

    private fun snapshot(step: Int, host: Boolean): Baseline {
        var uptime = 0L
        val counts = services(step) { edge ->
            if (host) uptime = uptime(edge, step)
        }
        return Baseline(System.currentTimeMillis(), uptime, counts)
    }

    private fun baseline(hours: Int, begin: () -> Instant): Baseline {
        val run = config("RUN", 1)
        if (!run.matches(Regex("[a-zA-Z0-9_-]{1,48}"))) blocked(1, "SF_TCPERF_RUN không hợp lệ")
        val file = Path.of("reports", "performance", "$testId-$run.properties")
        val props = Properties()
        when (config("PHASE", 1)) {
            "start" -> {
                if (Files.exists(file)) blocked(1, "SF_TCPERF_RUN đã dùng")
                login()
                val first = snapshot(1, hours == 96)
                val started = begin()
                props.setProperty("start", started.toEpochMilli().toString())
                props.setProperty("uptime", first.uptime.toString())
                first.restarts.forEach { (service, count) -> props.setProperty("svc.$service", count.toString()) }
                Files.createDirectories(file.parent)
                Files.newOutputStream(file, CREATE_NEW).use { props.store(it, testId) }
                blocked(2, "đã ghi mốc đầu, chờ $hours giờ và SF_TCPERF_PHASE=end")
            }
            "end" -> {
                if (!Files.isRegularFile(file)) blocked(1, "thiếu mốc đầu SF_TCPERF_RUN")
                try {
                    Files.newInputStream(file).use(props::load)
                    val start = requireNotNull(props.getProperty("start")).toLong()
                    val services = props.stringPropertyNames().filter { it.startsWith("svc.") }
                        .associate { it.drop(4) to props.getProperty(it).toInt() }
                    require(services.size == 13 && System.currentTimeMillis() - start >= hours * 3600000L)
                    return Baseline(start, requireNotNull(props.getProperty("uptime")).toLong(), services)
                } catch (_: IllegalArgumentException) {
                    blocked(2, "mốc đầu không hợp lệ hoặc chưa đủ $hours giờ")
                }
            }
            else -> blocked(1, "SF_TCPERF_PHASE cần start hoặc end")
        }
    }

    private fun minutes(file: String, step: Int, start: Long, hours: Int, vararg fields: String,
                        check: (Int, Map<String, String>) -> Unit) = measure(file, step) {
        val size = rows("time", *fields).mapIndexed { i, row ->
            require(row.getValue("time").toLong() - start - i * 60000L in 0 until 60000L)
            check(i, row)
        }.count()
        require(size == hours * 60)
    }

    @Test
    @Tag("TCPERF_004")
    @Tag("EnduranceTest")
    @Tag("Windows")
    @Tag("manual")
    @DisplayName("TCPERF_004 Xác minh máy Edge chạy ổn định 96 giờ liên tục (24 giờ đầy tải với CPU, RAM, GPU/NPU ở 85% – 100%, rồi 72 giờ tải bình thường): không treo, không tự khởi động lại, không lỗi dữ liệu, nhiệt độ trong ngưỡng an toàn, máy không hư hỏng vật lý và khởi động nguội bình thường.")
    fun TCPERF_004() {
        requireLimits("record", "cold", "case", "capacitors", "parts", "odor", "boot")
        // Bước 1
        val first = baseline(96) {
            // Bước 2
            confirm(2, "record", "Ghi mỗi phút và ping đã có trả lời. Bắt đầu đầy tải 24 giờ, sau đó tải thường 72 giờ")
        }
        independently({
            // Bước 3
            minutes("THERMAL", 3, first.start, 96, "cpu", "gpu", "ram", "disk", "web") { i, r ->
                if (i < 1440) {
                    verify(listOf("cpu", "gpu", "ram").all { r.getValue(it).toDouble() in 85.0..100.0 } &&
                        r.getValue("disk").toDouble() in 20.0..30.0, 3, "sai tải phút $i")
                }
                // Bước 4
                verify(r.getValue("web").toBooleanStrict(), if (i < 1440) 3 else 4, "web gián đoạn phút $i")
            }
        }, {
            // Bước 5
            val limits = config("LIMITS", 5).split(',').map { it.toDouble().also { v -> require(v.isFinite()) } }
            if (limits.size != 5) blocked(5, "SF_TCPERF_LIMITS cần ba ngưỡng nhiệt và hai xung tối thiểu")
            val keys = arrayOf("cpuTemp", "gpuTemp", "ssdTemp", "cpuMHz", "gpuMHz")
            minutes("THERMAL", 5, first.start, 96, *keys) { i, r ->
                keys.forEachIndexed { k, field ->
                    val v = r.getValue(field).toDouble().also { require(it.isFinite()) }
                    verify(if (k < 3) v < limits[k] else v >= limits[k], 5, "$field ngoài ngưỡng phút $i")
                }
            }
        }, {
            // Bước 6
            val errors = arrayOf("bsod", "panic", "reboot", "ecc", "ram", "disk", "lan", "com")
            minutes("SYSTEM", 6, first.start, 96, *errors) { i, r ->
                verify(errors.all { r.getValue(it).toInt() == 0 }, 6, "lỗi hệ thống phút $i")
            }
        }, {
            // Bước 7
            login()
            val end = snapshot(7, true)
            verify(end.uptime - first.uptime >= (end.start - first.start) / 60000 &&
                first.restarts == end.restarts, 7, "uptime gián đoạn hoặc dịch vụ khởi động lại")
        }, {
            // Bước 8
            minutes("PING", 8, first.start, 96, "sent", "received") { i, r ->
                val sent = r.getValue("sent").toInt()
                require(sent > 0)
                verify(sent == r.getValue("received").toInt(), 8, "rớt gói phút $i")
            }
        }, {
            minutes("JMETER96", 8, first.start, 96, "users", "samples", "errors") { i, r ->
                require(r.getValue("samples").toInt() > 0 && r.getValue("users").toInt() == if (i < 1440) 30 else 5)
                verify(r.getValue("errors").toInt() == 0, 8, "JMeter có lỗi phút $i")
            }
        })
        // Bước 9
        confirm(9, "cold", "Đã tắt máy và chờ nguội hoàn toàn theo thời gian dev cấp")
        independently(
            { confirm(9, "case", "Vỏ không biến dạng") },
            { confirm(9, "capacitors", "Tụ không phồng rộp") },
            { confirm(9, "parts", "Linh kiện không phồng rộp") },
            { confirm(9, "odor", "Không có mùi khét") }
        )
        // Bước 10
        confirm(10, "boot", "Máy khởi động nguội bình thường")
        view.setLocalStorageItem("cpf_token", null)
        login()
        services(10)
    }

    @Test
    @Tag("TCPERF_006")
    @Tag("EnduranceTest")
    @Tag("Windows")
    @Tag("manual")
    @DisplayName("TCPERF_006 Xác minh hệ thống chạy 72 giờ liên tục ở tải thiết kế: P95 của CPU, GPU và RAM tối đa 60%, 30 người dùng xem đồng thời trong 30 phút (2 phiên Camera Wall, 28 phiên xem 1 camera) không bị ngắt, dịch vụ gặp lỗi thì tự chạy lại.")
    fun TCPERF_006() {
        requireLimits("pipelines")
        // Bước 1
        val first = baseline(72) {
            val started = confirm(1, "pipelines", "Bật mọi pipeline đã gán, giữ nguyên cho tới khi kết thúc")
            checkLabels(1, "ALL_RUNNING")
            started
        }
        independently({
            // Bước 2
            minutes("HISTORY72", 2, first.start, 72, "web", "manual", "unrecovered") { i, r ->
                verify(r.getValue("web").toBooleanStrict() && r.getValue("manual").toInt() == 0 &&
                    r.getValue("unrecovered").toInt() == 0, 2, "web hoặc tự phục hồi lỗi phút $i")
            }
        }, {
            // Bước 3
            measure("SIMULATION", 3) {
                val sessions = rows("id", "mode", "start", "end", "firstMs", "disconnects", "freezes").toList()
                require(sessions.map { it.getValue("id") }.distinct().size == 30 && sessions.size == 30 &&
                    sessions.count { it["mode"] == "wall" } == 2 && sessions.count { it["mode"] == "single" } == 28)
                val begin = sessions.maxOf { it.getValue("start").toLong() }
                val end = sessions.minOf { it.getValue("end").toLong() }
                require(sessions.all { it.getValue("start").toLong() >= first.start &&
                    it.getValue("end").toLong() <= first.start + 72 * 3600000L })
                verify(end - begin >= 1800000 && sessions.all { it.getValue("firstMs").toLong() in 0..10000 &&
                    it.getValue("disconnects").toInt() == 0 && it.getValue("freezes").toInt() == 0 },
                    3, "30 phiên cần có hình trong 10 giây và liên tục 30 phút")
            }
        }, {
            // Bước 4
            measure("HISTORY72", 4) { resources(null, first.start, 4320, 60000) }
        }, {
            // Bước 5
            login()
            val end = services(5)
            verify(end.keys == first.restarts.keys, 5, "khác danh sách dịch vụ")
            checkLabels(5, "PPE_RUNNING")
        })
    }

    private fun checkLabels(step: Int, key: String) {
        view.navigate(routes[4])
        val labels = config(key, step).split("&&")
        verify(view.waitUntil { labels.all { view.texts(it) == listOf("Running") } }, step, "pipeline chưa Running")
    }
}
