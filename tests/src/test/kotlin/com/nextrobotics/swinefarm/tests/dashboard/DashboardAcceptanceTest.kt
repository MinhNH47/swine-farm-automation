package com.nextrobotics.swinefarm.tests.dashboard

import com.nextrobotics.swinefarm.pages.common.DashboardPage
import com.nextrobotics.swinefarm.pages.common.DashboardPage.Panel
import com.nextrobotics.swinefarm.tests.installation.InstallationCheckpoints
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.math.RoundingMode
import java.nio.file.Path

@Tag("TCDASH")
@Tag("partial")
@Tag("AccuracyAcceptanceCase")
class DashboardAcceptanceTest : DashboardTestSupport() {
    @Test
    @Tag("TCDASH_029")
    @DisplayName("TCDASH_029 Biosecurity chỉ đếm lượt ô tô được kiểm tra")
    fun TCDASH_029() {
        val labels = labels("SF_DASH_BIO_LABELS", 4)
        val result = observe(Panel.BIO, labels, listOf(2, 1, 1, 1), "vehicle-a-f")
        assertTrue(result.counts.take(2).all { it != null }, "Bước 3: Thiếu số khử trùng")
        assertTrue(dashboard.lineChart(Panel.BIO), "Bước 4: Biosecurity phải là biểu đồ đường")
        if (result.counts.takeLast(2).any { it == null }) blocked(3, "Chưa có nguồn Cách ly để xác minh lượt A, B")
        blocked(5, "Chờ định danh 6 lượt A–F và schema nhật ký xe, Biosecurity")
    }

    @Test
    @Tag("TCDASH_030")
    @DisplayName("TCDASH_030 Hai lượt PPE và tỉ lệ đạt trong ngày")
    fun TCDASH_030() {
        val labels = labels("SF_DASH_PPE_LABELS", 2)
        val result = observe(Panel.PPE, labels, listOf(1, 1), "ppe-second-result")
        val colors = dashboard.legendColors(Panel.PPE)
        val compliant = present(colors[labels.first()], "Bước 3: Thiếu màu PPE đạt")
        assertTrue(compliant.g > maxOf(compliant.r, compliant.b) && colors[labels.last()]?.isRed == true,
            "Bước 3: PPE đạt xanh, không đạt đỏ")
        val passed = result.counts.first() ?: blocked(3, "Thiếu số PPE đạt")
        val total = result.counts.filterNotNull().sum()
        val rate = BigDecimal.valueOf(passed * 100L).divide(BigDecimal.valueOf(total.toLong()), 1, RoundingMode.HALF_UP)
        val displayed = Regex("""(?<![\d.,])(\d+\.\d)%""").find(result.tooltip)?.groupValues?.get(1)
        assertEquals(rate.toPlainString(), displayed, "Bước 4: Tỉ lệ PPE đạt")
        blocked(5, "Cần kiểm cửa sổ Recent PPE results, Access Log và schema PPE")
    }

    @Test
    @Tag("TCDASH_031")
    @DisplayName("TCDASH_031 Face Monitoring không cộng lượt của FaceID")
    fun TCDASH_031() {
        val labels = listOf("Approved", "Denied", "Unknown")
        observe(Panel.FACE, labels, listOf(1, 1, 1), "face-monitoring-and-faceid")
        val colors = dashboard.legendColors(Panel.FACE)
        val approved = present(colors[labels[0]], "Bước 4: Thiếu Approved")
        val unknown = present(colors[labels[2]], "Bước 4: Thiếu Unknown")
        assertTrue(approved.g > maxOf(approved.r, approved.b) && colors[labels[1]]?.isRed == true &&
            unknown.r > unknown.g && unknown.g > unknown.b, "Bước 4: Sai màu chú thích")
        blocked(5, "Cần kiểm nhận diện, Access Log và schema Face Monitoring")
    }

    private data class Point(val counts: List<Int?>, val tooltip: String)

    private fun labels(key: String, count: Int): List<String> {
        val labels = fixture(1, key, "Dev xác nhận nhãn EN từng chuỗi, phân cách bằng |").split('|').map(String::trim)
        if (labels.distinct().size != count || labels.size != count || labels.any { it.isEmpty() }) {
            blocked(1, "Cần $count nhãn riêng biệt trong $key")
        }
        return labels
    }

    private fun observe(panel: Panel, labels: List<String>, delta: List<Int>, checkpoint: String): Point {
        val day = duringDay(1)
        val directory = fixture(1, "SF_DASH_CHECKPOINTS", "Cần lịch dev và thư mục nhận xác nhận")
        val checkpoints = InstallationCheckpoints(Path.of(directory), testId)
        openDashboard()
        if (dashboard.selectedPeriod() != DashboardPage.WEEK) dashboard.selectPeriod(DashboardPage.WEEK)
        val days = dayLabels(day)
        assertTrue(dashboard.waitUntil { dashboard.chartDates(panel) == days }, "Bước 1: Sai trục ${panel.en}")
        fun read(): Point {
            val lines = dashboard.chartTooltip(panel, days.lastIndex)
            assertTrue(lines.any { it.contains(days.last()) }, "Bước 1/3: Tooltip sai ngày")
            val text = lines.joinToString(" ")
            val values = labels.mapIndexed { i, label ->
                val pattern = Regex("""(?:^|\s)${Regex.escape(label)}\s*:?\s*([\d,]+|–|—|-)(?=\s|$)""")
                val number = pattern.find(text)?.groupValues?.get(1)?.replace(",", "")?.toIntOrNull()
                if (panel != Panel.BIO || i < 2) assertTrue(number != null, "Bước 1/3: Tooltip thiếu $label")
                number
            }
            return Point(values, text)
        }
        val initial = read()
        val expected = initial.counts.mapIndexed { index, count -> count?.plus(delta[index]) }
        clearNetwork()
        val start = signal(checkpoints, checkpoint, 2)
        var actual = initial
        assertTrue(observedWithin(start) {
            actual = read()
            actual.counts == expected
        }, "Bước 3: ${panel.en} chưa cập nhật đúng trong 5 giây")
        assertNoReload(3)
        return actual
    }
}
