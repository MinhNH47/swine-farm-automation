package com.nextrobotics.swinefarm.tests.edge

import com.nextrobotics.swinefarm.api.client.EdgeSystemApiClient
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.pages.common.EdgeDevicesPage
import com.nextrobotics.swinefarm.pages.common.EdgeDevicesPage.Metric
import com.nextrobotics.swinefarm.pages.common.EdgeDevicesPage.Tab
import com.nextrobotics.swinefarm.pages.common.EdgeServicesPage
import com.nextrobotics.swinefarm.tests.support.AppTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assumptions.abort
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.assertNotNull
import java.time.LocalTime
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.min

@Tag("TCEDG")
abstract class EdgeScenario : AppTest() {
    protected val edge = EdgeDevicesPage()
    protected val services = EdgeServicesPage()

    // The app can display credentials before masking. Disable every browser artifact for this module.
    final override val captureSessionArtifacts = false

    protected fun openOverview(vi: Boolean = false, role: Role = Role.SYSTEM_ADMIN) {
        if (!EnvConfig.hasCredentials(role)) blocked(1, "cần tài khoản ${role.name} được cấp cho web test")
        loginAs(role)
        val menu = if (vi) EdgeServicesPage.MENU_VI else EdgeDevicesPage.MENU_EN
        assertTrue(navBar.waitUntil(10_000) { navBar.menuIsAvailable(menu) }, "Bước 1: sidebar có mục $menu với quyền ${role.name}")
        navBar.clickMenu(menu)
        assertTrue(edge.waitForTab(Tab.OVERVIEW)) { "Bước 1: Overview mở với đủ khối trong 10 giây (${edge.overviewAvailability()})" }
    }

    protected fun selectTab(tab: Tab, step: Int, touch: Boolean = false) {
        edge.select(tab, touch)
        assertTrue(edge.waitForTab(tab), "Bước $step: tab ${tab.en} mở với đúng URL trong 10 giây")
    }

    protected fun updated(step: Int): LocalTime {
        val time = edge.updatedTime()
        assertNotNull(time, "Bước $step: giờ cập nhật hh:mm:ss")
        return time
    }

    protected fun waitSeconds(seconds: Long) {
        val nanos = TimeUnit.SECONDS.toNanos(seconds)
        val start = System.nanoTime()
        assertTrue(edge.waitUntil(TimeUnit.SECONDS.toMillis(seconds + 2)) { System.nanoTime() - start >= nanos },
            "Chờ đủ $seconds giây giữa các thao tác")
    }

    protected fun refreshTab(tab: Tab, step: Int): LocalTime {
        val previous = updated(step)
        val path = when (tab) {
            Tab.OVERVIEW -> EdgeSystemApiClient.OVERVIEW
            Tab.SERVICES -> EdgeSystemApiClient.SERVICES
            Tab.RESOURCES -> EdgeSystemApiClient.RESOURCES
        }
        val document = edge.documentIdentity()
        // A timestamp label has one-second resolution.
        assertTrue(edge.waitUntil(2_000) { edge.browserClock() != previous }, "Bước $step: đồng hồ qua mốc cập nhật cũ")
        clearNetwork()
        edge.refresh()
        assertTrue(edge.waitUntil(10_000) { apiCalls().any { it.method == "GET" && it.path == path && it.status == 200 } },
            "Bước $step: Refresh nhận GET 200 của tab ${tab.en}")
        assertTrue(edge.waitUntil(10_000) { edge.updatedTime()?.let { it != previous } == true },
            "Bước $step: giờ cập nhật đổi")
        assertEquals(document, edge.documentIdentity(), "Bước $step: giữ nguyên tài liệu")
        assertTrue(documentRequests().isEmpty(), "Bước $step: không có request tải tài liệu")
        return updated(step)
    }

    protected fun elapsedClock(first: LocalTime, last: LocalTime): Int =
        Math.floorMod(last.toSecondOfDay() - first.toSecondOfDay(), SECONDS_PER_DAY)

    protected fun clockDifference(first: LocalTime, last: LocalTime): Int =
        abs(first.toSecondOfDay() - last.toSecondOfDay()).let { min(it, SECONDS_PER_DAY - it) }

    protected fun verifyAllRunning(step: Int) {
        assertEquals("13/13", edge.metric(Metric.SERVICES).value, "Bước $step: số dịch vụ đang chạy")
        assertEquals("0 not running", edge.metric(Metric.SERVICES).details, "Bước $step: dòng số dịch vụ không chạy")
        assertEquals("0", edge.stoppedCount(), "Bước $step: nhãn số dịch vụ không chạy")
        assertEquals("All 13 services are running", edge.stoppedMessage(), "Bước $step: thông báo toàn bộ dịch vụ đang chạy")
    }

    protected fun percent(text: String, step: Int): Double {
        val value = PERCENT.find(text)?.groupValues?.get(1)?.replace(',', '.')?.toDoubleOrNull()
        assertNotNull(value, "Bước $step: có giá trị phần trăm")
        assertTrue(value in 0.0..100.0, "Bước $step: phần trăm trong khoảng 0–100")
        return value
    }

    protected fun verifyGaugeColor(metric: Metric, threshold: Double, step: Int) {
        val high = percent(edge.metric(metric).value, step) >= threshold
        val colors = edge.gaugeColors(metric)
        assertColor(if (high) RED_NUMBER else GREEN_NUMBER, colors.value, "Bước $step: màu số ${metric.en}")
        assertColor(if (high) RED_BAR else GREEN_BAR, colors.bar, "Bước $step: màu thanh ${metric.en}")
        if (high) assertColor(RED_BORDER, colors.border, "Bước $step: viền cảnh báo ${metric.en}")
        else assertFalse(colors.border.matches(RED_BORDER), "Bước $step: không có viền đỏ ở ${metric.en}")
    }

    protected fun blocked(step: Int, condition: String): Nothing = abort("Blocked · Bước $step: $condition")

    protected companion object {
        const val RED_NUMBER = "#E7000B"
        const val RED_BAR = "#FB2C36"
        const val RED_BORDER = "#FFC9C9"
        const val GREEN_NUMBER = "#00A63E"
        const val GREEN_BAR = "#00C950"
        const val GRAY_TRACK = "#E5E7EB"
        const val PPE = "Tuân thủ PPE"
        const val PPE_ID = "ai_camera_ppe"
        const val FACE_ID = "Kiểm soát FaceID"
        const val FACE_CONTAINER = "ai_camera_faceid"
        const val POSTGRES = "CSDL chính"
        const val POSTGRES_ID = "ai_camera_postgres"
        const val RUNNING = "Running"
        const val RESTART = "Restart"
        const val ISOLATED = "Rin xác nhận và cho phép thao tác trên fixture Edge cô lập"
        const val DISK_THRESHOLD = 85.0
        const val RAM_THRESHOLD = 90.0
        const val SECONDS_PER_DAY = 86_400
        val PERCENT = Regex("""(\d+(?:[.,]\d+)?)\s*%""")
    }
}
