package com.nextrobotics.swinefarm.tests.edge

import com.nextrobotics.swinefarm.api.client.EdgeSystemApiClient
import com.nextrobotics.swinefarm.api.spec.UserListSpec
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
import com.nextrobotics.swinefarm.tests.installation.InstallationCheckpoints
import com.nextrobotics.swinefarm.pages.common.ConfirmDialogPage
import java.nio.file.Files
import java.nio.file.Path
import java.time.Instant
import java.time.Duration
import java.time.LocalTime
import java.time.ZoneOffset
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
        if (role != Role.SYSTEM_ADMIN) verifyConfiguredRole(role, 1)
        loginAs(role)
        val menu = if (vi) EdgeServicesPage.MENU_VI else EdgeDevicesPage.MENU_EN
        assertTrue(navBar.waitUntil(10_000) { navBar.menuIsAvailable(menu) }, "Bước 1: sidebar có mục $menu với quyền ${role.name}")
        openWithin(Tab.OVERVIEW, 1) { navBar.clickMenu(menu) }
    }

    protected fun verifyConfiguredRole(role: Role, step: Int) {
        if (!EnvConfig.hasCredentials(Role.SYSTEM_ADMIN)) {
            blocked(step, "cần tài khoản System Admin đọc quyền fixture qua User Management")
        }
        val account = userDirectory().find(credentialsOf(role).username)
        if (UserListSpec.roleKey(account?.role) != UserListSpec.roleKey(role.name)) {
            blocked(step, "User Management chưa xác nhận tài khoản fixture có quyền ${role.name}")
        }
    }

    protected fun selectTab(tab: Tab, step: Int, touch: Boolean = false) =
        openWithin(tab, step) { edge.select(tab, touch) }

    protected fun openWithin(tab: Tab, step: Int, action: () -> Unit) {
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10)
        action()
        val remaining = deadline - System.nanoTime()
        assertTrue(remaining > 0 && edge.waitForTab(tab, TimeUnit.NANOSECONDS.toMillis(remaining).coerceAtLeast(1)) &&
            System.nanoTime() <= deadline, "Bước $step: tab ${tab.en} đúng URL và sẵn nội dung trong 10 giây từ thao tác")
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
        val path = when (tab) {
            Tab.OVERVIEW -> EdgeSystemApiClient.OVERVIEW
            Tab.SERVICES -> EdgeSystemApiClient.SERVICES
            Tab.RESOURCES -> EdgeSystemApiClient.RESOURCES
        }
        val document = edge.documentIdentity()
        // A Services request must begin before the estimated next poll, even if the response is slower.
        val requestStartDeadline = if (tab == Tab.SERVICES) {
            val last = { startedRequests().lastOrNull { it.method == "GET" && it.path == path } }
            assertTrue(edge.waitUntil(12_000) {
                last()?.let { TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - it.observedAtNanos) in 3_000..5_000 } == true
            }, "Bước $step: xác định khoảng trống giữa hai lượt GET Services")
            val recent = last()
            assertNotNull(recent, "Bước $step: có thời điểm lượt GET Services vừa bắt đầu")
            recent.observedAtNanos + TimeUnit.SECONDS.toNanos(8)
        } else Long.MAX_VALUE
        val previous = updated(step)
        assertTrue(edge.waitUntil(2_000) { edge.browserClock() != previous }, "Bước $step: đồng hồ qua mốc cập nhật cũ")
        clearNetwork()
        val load = edge.refresh(path, requestStartDeadline)
        val observed = startedRequests().count { it.method == "GET" && it.path == path }
        val statuses = apiCalls().filter { it.method == "GET" && it.path == path }.map { it.status }
        assertNotNull(load, "Bước $step: Refresh tab ${tab.en} có GET và response hợp lệ (quan sát $observed GET, trạng thái $statuses)")
        assertEquals(200, load.status, "Bước $step: request Refresh trả 200")

        val offset = ZoneOffset.ofTotalSeconds(edge.browserUtcOffsetMinutes() * 60)
        val receivedAt = load.receivedAt.atOffset(offset).toLocalTime()
        val clickedAt = load.clickedAt.atOffset(offset).toLocalTime()
        assertTrue(edge.waitUntil(3_000) {
            val displayed = edge.updatedTime()
            displayed != null && elapsedClock(previous, displayed) > 0 &&
                elapsedClock(clickedAt, displayed) >= -1 && elapsedClock(receivedAt, displayed) in -1..2 &&
                elapsedClock(displayed, edge.browserClock()) in -1..2
        }, "Bước $step: giờ cập nhật mới gắn với lượt Refresh")
        assertEquals(document, edge.documentIdentity(), "Bước $step: giữ nguyên tài liệu")
        assertTrue(documentRequests().isEmpty(), "Bước $step: không có request tải tài liệu")
        return updated(step)
    }

    /** Signed difference across midnight, so a clock correction backwards cannot look like a day's progress. */
    protected fun elapsedClock(first: LocalTime, last: LocalTime): Int {
        val seconds = Duration.between(first, last).seconds.toInt()
        return Math.floorMod(seconds + SECONDS_PER_DAY / 2, SECONDS_PER_DAY) - SECONDS_PER_DAY / 2
    }

    protected fun clockDifference(first: LocalTime, last: LocalTime): Int =
        abs(first.toSecondOfDay() - last.toSecondOfDay()).let { min(it, SECONDS_PER_DAY - it) }

    protected fun verifyAllRunning(step: Int) {
        assertEquals("13/13", edge.metric(Metric.SERVICES).value, "Bước $step: số dịch vụ đang chạy")
        assertEquals("0 not running", edge.metric(Metric.SERVICES).details, "Bước $step: dòng số dịch vụ không chạy")
        assertEquals("0", edge.stoppedCount(), "Bước $step: nhãn số dịch vụ không chạy")
        assertEquals("All 13 services are running", edge.stoppedMessage(), "Bước $step: thông báo toàn bộ dịch vụ đang chạy")
    }

    protected fun readPercent(text: String, step: Int): Double {
        val value = PERCENT.find(text)?.groupValues?.get(1)?.replace(',', '.')?.toDoubleOrNull()?.takeIf(Double::isFinite)
        assertNotNull(value, "Bước $step: có giá trị phần trăm")
        return value
    }

    protected fun percent(text: String, step: Int): Double {
        val value = readPercent(text, step)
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

    internal fun reference(step: Int): EdgeReference =
        EdgeReference.read(testId) ?: blocked(step, "cần mẫu đối chứng hợp lệ từ máy Edge trong ${EdgeReference.KEY}")

    internal fun referenceText(reference: EdgeReference, field: String, step: Int): String =
        reference.text(field) ?: blocked(step, "mẫu đối chứng thiếu trường chữ $field")

    internal fun referenceNumber(reference: EdgeReference, field: String, step: Int): Double =
        reference.number(field) ?: blocked(step, "mẫu đối chứng thiếu trường số $field")

    private val checkpoints by lazy {
        val root = Path.of(requireConfig("SF_EDGE_CHECKPOINT_DIR"))
        if (!Files.isDirectory(root)) blocked(1, "Thiếu thư mục phối hợp Edge")
        InstallationCheckpoints(root, testId)
    }

    protected fun checkpoint(step: Int, label: String): Instant {
        if (EnvConfig.optional("SF_EDGE_ISOLATED_CASE") != testId) blocked(step, ISOLATED)
        val request = checkpoints.request(label)
        log.info("{} bước {} đợi xác nhận {}", testId, step, request.label)
        return checkpoints.await(request) ?: blocked(step, "Chưa nhận xác nhận mới cho $label")
    }

    protected fun confirmPpe(step: Int, action: String): Instant {
        val dialog = ConfirmDialogPage()
        assertTrue(dialog.waitForOpen() && dialog.content().any { PPE in it } && dialog.inputValue().isEmpty() &&
            !dialog.actionEnabled(action), "Bước $step: xác nhận PPE và khóa nút trước khi gõ")
        dialog.fillConfirmation(PPE_ID)
        assertTrue(dialog.actionEnabled(action) && dialog.content().none { it.startsWith("Not matched") },
            "Bước ${step + 1}: tên khớp, nút bật")
        val clicked = Instant.now()
        dialog.confirmAction(action)
        assertTrue(edge.waitUntil { !dialog.isOpen() }, "Bước $step: hộp xác nhận đóng")
        return clicked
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
        val PERCENT = Regex("""([+-]?\d+(?:[.,]\d+)?)\s*%""")
    }
}
