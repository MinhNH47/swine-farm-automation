package com.nextrobotics.swinefarm.tests.dashboard

import com.nextrobotics.swinefarm.pages.common.DashboardPage
import com.nextrobotics.swinefarm.tests.support.InstallationCheckpoints
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import java.nio.file.Path

@Tag("TCDASH")
class DashboardAverageTimeTest : DashboardTestSupport() {
    @Test
    @Tag("TCDASH_041")
    @Tag("EdgeCase")
    @DisplayName("TCDASH_041 Hai ô thời gian trung bình tính event trong 72 giờ gần nhất, không đổi theo bộ lọc thời gian")
    fun TCDASH_041() {
        gated(1, "SF_DASH_AVERAGE_ENV", "Cần môi trường riêng chưa có event để dev nạp E1 đến E5")
        val checkpoints = InstallationCheckpoints(Path.of(fixture(1, "SF_DASH_CHECKPOINTS", "Dev nạp dữ liệu theo tín hiệu")), testId)
        val day = duringDay(1)
        val labels = mapOf(
            Box.PROCESS_TIME to fixture(1, "SF_DASH_PROCESS_TIME_EN", "Cần nhãn EN của ô thời gian xử lý sự kiện"),
            Box.ALERT_TIME to fixture(1, "SF_DASH_ALERT_TIME_EN", "Cần nhãn EN của ô thời gian phản hồi cảnh báo"),
        )
        fun assertAverages(step: Int, process: String, alert: String) {
            val expected = mapOf(Box.PROCESS_TIME to process, Box.ALERT_TIME to alert)
            dashboard.waitUntil { dashboard.metrics(labels.values.toList()) == expected.values.toList() }
            assertEquals(expected, boxValues(step, labels), "Bước $step: Hai ô thời gian trung bình")
        }

        AutoCloseable { signal(checkpoints, "average-restore", 6, listOf("Trả môi trường về dữ liệu ban đầu")) }.use {
            signal(checkpoints, "average-load", 1, SEEDS)
            openWeekDashboard()
            assertAverages(1, "2.00 s", "3.00 s")
            restoreWeekAfter {
                choose(2, thirtyDays(2), (29L downTo 0L).map { day.minusDays(it).format(DAY_LABEL) })
                assertAverages(2, "2.00 s", "3.00 s")
                choose(2, DashboardPage.MONTHS, monthLabels(day))
                assertAverages(2, "2.00 s", "3.00 s")
            }
            assertAverages(2, "2.00 s", "3.00 s")
            signal(checkpoints, "average-add", 3, listOf(LAST_SEED))
            dashboard.reload()
            assertTrue(dashboard.waitUntil { dashboard.metrics()[0] != null }, "Bước 4: Dashboard chưa tải lại")
            assertAverages(4, "3.00 s", "4.00 s")
            val api = response(5)
            assertDevNumber(5, "SF_DASH_PROCESS_TIME_FIELD", "thời gian xử lý trung bình", 3, api)
            assertDevNumber(5, "SF_DASH_ALERT_TIME_FIELD", "thời gian phản hồi cảnh báo trung bình", 4, api)
        }
        finishWithBlockers()
    }

    companion object {
        private val SEEDS = listOf(
            "E1: cách lúc nạp 71 giờ, xử lý 1 giây, phản hồi 2 giây",
            "E2: cách lúc nạp 10 giờ, xử lý 2 giây, phản hồi 4 giây",
            "E3: cách lúc nạp 1 giờ, xử lý 3 giây, phản hồi 3 giây",
            "E4: cách lúc nạp 73 giờ, xử lý 30 giây, phản hồi 60 giây",
        )
        private const val LAST_SEED = "E5: thời điểm nạp, xử lý 6 giây, phản hồi 7 giây"
    }
}
