package com.nextrobotics.swinefarm.tests.edge

import com.nextrobotics.swinefarm.pages.common.EdgeDevicesPage.Metric
import com.nextrobotics.swinefarm.pages.common.EdgeDevicesPage.Tab
import com.nextrobotics.swinefarm.tests.support.below
import com.nextrobotics.swinefarm.tests.support.leftOf
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

class EdgeResourceTest : EdgeScenario() {
    @Test
    @Tag("TCEDG_018")
    @Tag("HappyCase")
    @DisplayName("TCEDG_018 — Bố cục bốn thẻ Resources, nội dung, màu biểu đồ và không có nút xuất số liệu")
    fun TCEDG_018() {
        openOverview()
        selectTab(Tab.RESOURCES, 1)
        val cards = edge.resourceCards()
        assertTrue(leftOf(cards[0], cards[1]) && leftOf(cards[2], cards[3]) &&
            below(cards[2], cards[0]) && below(cards[3], cards[1]), "Bước 2: CPU và RAM trên, GPU và Disks dưới")
        assertTrue(CHARTS.keys.all { edge.resourceText(it).contains(LAST_HOUR) }, "Bước 2: ba biểu đồ có Last hour")

        val cpu = edge.resourceText(CPU)
        val ram = edge.ramSummaryText()
        assertTrue(CPU_MODEL.containsMatchIn(cpu) && CPU_LOAD.containsMatchIn(cpu), "Bước 3: model CPU, cores, threads và load average")
        percent(cpu, 3)
        assertTrue(edge.resourcePrimaryColor(CPU).isGreen, "Bước 3: số CPU màu xanh")
        verifyPercentAxis(CPU, 3)
        val ramSizes = storageValues(ram)
        assertTrue(ramSizes.size == 3 && ram.contains(FREE), "Bước 3: RAM có tổng, đã dùng và còn trống")
        percent(ram, 3)
        assertTrue(edge.resourcePrimaryColor(RAM).isGreen, "Bước 3: số RAM màu xanh")
        val yRam = edge.yAxisLabels(RAM).mapNotNull { NUMBER.find(it)?.value?.toDoubleOrNull() }
        assertTrue(yRam.firstOrNull() == 0.0 && (yRam.lastOrNull()?.let { kotlin.math.abs(it - ramSizes.first()) <= 1 } == true),
            "Bước 3: trục RAM từ 0 tới tổng GB")

        val gpu = edge.resourceText(GPU)
        assertTrue(GPU_MODEL.containsMatchIn(gpu) && gpu.contains("VRAM") && gpu.contains("Temperature") && gpu.contains("Power"),
            "Bước 4: tên GPU, driver, VRAM, Temperature và Power")
        assertTrue(storageValues(gpu).size >= 2 && TEMPERATURE.containsMatchIn(gpu) && POWER.containsMatchIn(gpu),
            "Bước 4: VRAM, nhiệt độ °C và công suất W có số")
        percent(gpu, 4)
        verifyPercentAxis(GPU, 4)
        for ((metric, path, purposeKey) in DISKS) {
            val disk = edge.diskText(metric)
            val metadata = edge.diskMetadata(metric)
            assertNotNull(metadata, "Bước 5: có mục ${metric.en}")
            assertEquals(metric.en, metadata.label, "Bước 5: nhãn ổ đĩa")
            val description = disk.lineSequence().map(String::trim).filter(String::isNotEmpty).toList()
            assertAll(
                { assertTrue(metadata.device !in MISSING_DISK_TYPE, "Bước 5: ${metric.en} có loại ổ") },
                { assertTrue(metadata.mount == path, "Bước 5: ${metric.en} có đúng điểm gắn $path") },
                { assertTrue(metadata.purpose.isNotBlank() && !BACKUP.containsMatchIn(metadata.purpose),
                    "Bước 5: ${metric.en} có dòng nội dung chứa, không nhắc bản sao lưu") },
                { assertDevText(purposeKey, listOf(metadata.purpose), 5, "nội dung chứa của ${metric.en}") },
            )
            if (metric == Metric.RAID) assertTrue(RETENTION.containsMatchIn(metadata.purpose), "Bước 5: RAID disk ghi thời hạn giữ 30 ngày")
            val used = description.firstOrNull { it.startsWith(USED) }.orEmpty()
            val free = description.firstOrNull { it.startsWith(FREE) }.orEmpty()
            assertTrue(storageValues(used).size == 2 && storageValues(free).size == 1,
                "Bước 5: ${metric.en} có số đã dùng / tổng và dung lượng còn trống")
            percent(disk, 5)
            val gauge = edge.diskGauge(metric)
            assertTrue(leftOf(gauge.label, gauge.percent) && gauge.hasBar, "Bước 5: ${metric.en} có phần trăm bên phải và thanh")
        }
        CHARTS.forEach { (name, color) -> assertColor(color, edge.resourceChartColor(name), "Bước 6: màu đường $name") }
        assertPageSettled(edge, 7)
        assertEquals(emptyList<String>(), edge.exportControls(), "Bước 7: không có nút xuất số liệu")
        finishWithBlockers()
    }

    @Test
    @Tag("TCEDG_019")
    @Tag("AccuracyAcceptanceCase")
    @DisplayName("TCEDG_019 — Resources khớp số đo máy Edge và biểu đồ một giờ")
    fun TCEDG_019() {
        openOverview()
        selectTab(Tab.RESOURCES, 1)
        refreshTab(Tab.RESOURCES, 1)
        val observedAt = edge.browserClock()
        val resources = (CHARTS.keys + "Disks").associateWith(edge::resourceText)
        assertTrue(resources.values.all { it.isNotBlank() && !it.contains("NaN") && NUMBER.containsMatchIn(it) },
            "Bước 1: đủ bốn thẻ có giá trị")
        val reference = reference(2)
        val cpu = resources.getValue(CPU)
        val cpuModel = CPU_MODEL.find(cpu)
        assertNotNull(cpuModel, "Bước 2: có tên CPU, cores và threads")
        val expectedCpu = referenceText(reference, "cpu", 2)
        val cores = referenceNumber(reference, "cores", 2)
        val threads = referenceNumber(reference, "threads", 2)
        assertTrue(cpuModel.groupValues[1] == expectedCpu && cpuModel.groupValues[2].toDouble() == cores &&
            cpuModel.groupValues[3].toDouble() == threads, "Bước 2: cấu hình CPU khớp lscpu")
        assertNear(reference, "loadAverage", CPU_LOAD.find(cpu)?.groupValues?.get(1)?.toDoubleOrNull(), 2.0, 2)
        val ram = storageValues(edge.ramSummaryText())
        assertEquals(3, ram.size, "Bước 3: RAM có tổng, đã dùng và còn trống")
        assertNear(reference, "ramTotalGb", ram[0], 0.1, 3)
        assertNear(reference, "ramUsedGb", ram[1], 1.0, 3)
        assertEquals(ram[0] - ram[1], ram[2], 0.15, "Bước 3: Free bằng tổng trừ đã dùng")
        val gpu = resources.getValue(GPU)
        val gpuModel = GPU_MODEL.find(gpu)
        assertNotNull(gpuModel, "Bước 4: có model GPU và driver")
        val expectedGpu = referenceText(reference, "gpu", 4)
        val driver = referenceText(reference, "driver", 4)
        assertTrue(gpuModel.groupValues[1] == expectedGpu && gpuModel.groupValues[2] == driver,
            "Bước 4: GPU và driver khớp nvidia-smi")
        val gpuUtilization = referenceNumber(reference, "gpuUtilPercent", 4)
        assertEquals(Math.round(gpuUtilization), Math.round(percent(gpu, 4)),
            "Bước 4: phần trăm GPU khớp nvidia-smi ở mức nguyên")
        val vram = storageValues(gpu)
        assertEquals(2, vram.size, "Bước 4: VRAM có đã dùng và tổng")
        assertNear(reference, "vramUsedGb", vram[0], 1.0, 4)
        assertNear(reference, "vramTotalGb", vram[1], 1.0, 4)
        assertNear(reference, "gpuTemperatureC", TEMPERATURE.find(gpu)?.groupValues?.get(1)?.toDoubleOrNull(), 3.0, 4)
        assertNear(reference, "gpuPowerW", POWER.find(gpu)?.groupValues?.get(1)?.toDoubleOrNull(), 30.0, 4)
        for ((metric, prefix) in listOf(Metric.DEPLOYMENT to "deployment", Metric.RAID to "raid")) {
            val disk = edge.diskText(metric)
            val diskSizes = storageValues(disk)
            assertEquals(3, diskSizes.size, "Bước 5: ${metric.en} có đã dùng, tổng và còn trống")
            assertNear(reference, "${prefix}UsedGb", diskSizes[0], 1.0, 5)
            assertNear(reference, "${prefix}TotalGb", diskSizes[1], 1.0, 5)
            assertNear(reference, "${prefix}FreeGb", diskSizes[2], 1.0, 5)
            assertNear(reference, "${prefix}Percent", percent(disk, 5), 1.0, 5)
        }
        val previousWindows = CHARTS.keys.associateWith { name -> checkChartWindow(name, observedAt, 6) }
        waitSeconds(60)
        val refreshed = refreshTab(Tab.RESOURCES, 7)
        CHARTS.keys.forEach { name ->
            val previous = previousWindows.getValue(name)
            val current = checkChartWindow(name, refreshed, 7)
            assertTrue(elapsedClock(previous.lastTick, current.lastTick) in 1..120,
                "Bước 7: mốc cuối trục thời gian $name dịch theo giờ tải")
            assertTrue(elapsedClock(previous.lastSample, current.lastSample) in 1..120,
                "Bước 7: điểm cuối $name có thời điểm mới sau Refresh")
        }
    }

    private fun verifyPercentAxis(name: String, step: Int) {
        val labels = edge.yAxisLabels(name)
        assertTrue(labels.firstOrNull()?.trim() == "0%" && labels.lastOrNull()?.trim() == "100%",
            "Bước $step: trục $name từ 0% đến 100%")
    }

    private data class ChartWindow(val lastTick: LocalTime, val lastSample: LocalTime)

    private fun checkChartWindow(name: String, end: LocalTime, step: Int): ChartWindow {
        val ticks = edge.xAxisLabels(name).mapNotNull(::parseChartClock)
        assertTrue(ticks.size >= 2, "Bước $step: biểu đồ $name có ít nhất hai mốc thời gian")
        assertTrue(clockDifference(ticks.first(), end.minusHours(1)) <= 60 && clockDifference(ticks.last(), end) <= 60,
            "Bước $step: trục $name tạo cửa sổ một giờ, sai số tối đa một phút")

        val (firstLabel, lastLabel) = edge.chartBoundaryLabels(name)
        val first = firstLabel?.let(::parseChartClock)
        val last = lastLabel?.let(::parseChartClock)
        assertNotNull(first, "Bước $step: điểm dữ liệu đầu $name có timestamp")
        assertNotNull(last, "Bước $step: điểm dữ liệu cuối $name có timestamp")
        val minute = end.truncatedTo(ChronoUnit.MINUTES)
        val firstAge = elapsedClock(first.truncatedTo(ChronoUnit.MINUTES), minute)
        val lastAge = elapsedClock(last.truncatedTo(ChronoUnit.MINUTES), minute)
        assertTrue(firstAge in 3_540..3_600, "Bước $step: điểm đầu $name nằm sát đầu cửa sổ và trong một giờ")
        assertTrue(lastAge in 0..60, "Bước $step: điểm cuối $name cách giờ tải tối đa một phút")
        return ChartWindow(ticks.last(), last)
    }

    private fun parseChartClock(label: String): LocalTime? {
        val normalized = label.replace('\u00A0', ' ').replace('\u202F', ' ')
        val clock = CLOCK.find(normalized)?.value ?: return null
        return runCatching {
            if (' ' in clock) LocalTime.parse(clock.uppercase(Locale.ROOT), CLOCK_12_HOUR)
            else LocalTime.parse(clock.padStart(5, '0'))
        }.getOrNull()
    }

    private fun assertNear(reference: EdgeReference, field: String, actual: Double?, delta: Double, step: Int) {
        assertNotNull(actual, "Bước $step: UI có số liệu $field")
        assertEquals(referenceNumber(reference, field, step), actual, delta,
            "Bước $step: $field khớp máy Edge trong sai số theo sheet")
    }

    companion object {
        private const val CPU = "CPU"
        private const val RAM = "RAM"
        private const val GPU = "GPU"
        private const val LAST_HOUR = "Last hour"
        private const val FREE = "Free "
        private const val USED = "Used "
        private val MISSING_DISK_TYPE = setOf("", "—", "-")
        private val RETENTION = Regex("""\b30[ -]*days?\b""", RegexOption.IGNORE_CASE)
        private val CHARTS = linkedMapOf(CPU to "#2563EB", RAM to "#9333EA", GPU to "#16A34A")
        private val DISKS = listOf(
            Triple(Metric.DEPLOYMENT, "/", "SF_EDGE_DEPLOYMENT_PURPOSE_EN"),
            Triple(Metric.RAID, "/data", "SF_EDGE_RAID_PURPOSE_EN"),
        )
        private val NUMBER = Regex("""\d+(?:\.\d+)?""")
        private val CPU_MODEL = Regex("""([^\n]+) · (\d+) cores / (\d+) threads""")
        private val CPU_LOAD = Regex("""1-minute load average\s+(\d+(?:\.\d+)?)""", RegexOption.IGNORE_CASE)
        private val GPU_MODEL = Regex("""([^\n]+) · driver ([^\n]+)""")
        private val TEMPERATURE = Regex("""(\d+(?:\.\d+)?)\s*°C""")
        private val POWER = Regex("""(\d+(?:\.\d+)?)\s*W""")
        private val BACKUP = Regex("""\bbackups?\b|bản sao lưu""", RegexOption.IGNORE_CASE)
        private val CLOCK = Regex("""\b(?:[01]?\d|2[0-3]):[0-5]\d(?:\s+[AP]M)?\b""", RegexOption.IGNORE_CASE)
        private val CLOCK_12_HOUR = DateTimeFormatter.ofPattern("h:mm a", Locale.US)
    }
}
