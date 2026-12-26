package com.nextrobotics.swinefarm.tests.edge

import com.nextrobotics.swinefarm.api.client.EdgeSystemApiClient
import com.nextrobotics.swinefarm.api.spec.EdgeSystemSpec
import com.nextrobotics.swinefarm.api.spec.UserListSpec
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.core.utils.CssColor
import com.nextrobotics.swinefarm.core.utils.TimeText
import com.nextrobotics.swinefarm.pages.common.ConfirmDialogPage
import com.nextrobotics.swinefarm.pages.common.EdgeDevicesPage
import com.nextrobotics.swinefarm.pages.common.EdgeDevicesPage.Metric
import com.nextrobotics.swinefarm.pages.common.EdgeDevicesPage.Tab
import com.nextrobotics.swinefarm.pages.common.EdgeServicesPage
import com.nextrobotics.swinefarm.tests.support.BlockerTest
import com.nextrobotics.swinefarm.tests.support.InstallationCheckpoints
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.assertNotNull
import org.junit.jupiter.api.fail
import java.nio.file.Files
import java.nio.file.Path
import java.time.Instant
import java.time.Duration
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.min

@Tag("TCEDG")
abstract class EdgeScenario : BlockerTest() {
    protected val edge = EdgeDevicesPage()
    protected val services = EdgeServicesPage()

    // The app can display credentials before masking. Disable every browser artifact for this module.
    final override val captureSessionArtifacts = false

    /** Tên máy Edge trên tab Overview, để chắc SSH trỏ đúng máy đang test. */
    protected var edgeHost = ""
        private set

    protected fun openOverview(vi: Boolean = false, role: Role = Role.SYSTEM_ADMIN, step: Int = 1) {
        if (!EnvConfig.hasCredentials(role)) blocked(step, "cần tài khoản ${role.name} được cấp cho web test")
        loginAs(role)
        openFromMenu(step, if (vi) EdgeServicesPage.MENU_VI else EdgeDevicesPage.MENU_EN, role)
        edgeHost = edge.infoValues().firstOrNull().orEmpty()
    }

    protected fun openFromMenu(step: Int, menu: String = EdgeDevicesPage.MENU_EN, role: Role = Role.SYSTEM_ADMIN) {
        assertTrue(navBar.waitUntil(10_000) { navBar.menuIsAvailable(menu) }, "Bước $step: sidebar có mục $menu với quyền ${role.name}")
        openWithin(Tab.OVERVIEW, step) { navBar.clickMenu(menu) }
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

    protected fun selectTab(tab: Tab, step: Int) = openWithin(tab, step) { edge.select(tab) }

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

    internal fun reference(step: Int): EdgeReference =
        EdgeReference.read(testId) ?: blocked(step, "cần mẫu đối chứng hợp lệ từ máy Edge trong ${EdgeReference.KEY}")

    internal fun referenceText(reference: EdgeReference, field: String, step: Int): String =
        reference.text(field) ?: blocked(step, "mẫu đối chứng thiếu trường chữ $field")

    internal fun referenceNumber(reference: EdgeReference, field: String, step: Int): Double =
        reference.number(field) ?: blocked(step, "mẫu đối chứng thiếu trường số $field")

    private val operator by lazy {
        val root = Path.of(requireConfig("SF_EDGE_CHECKPOINT_DIR"))
        if (!Files.isDirectory(root)) blocked(1, "SF_EDGE_CHECKPOINT_DIR chưa phải thư mục có sẵn")
        EdgeOperator(InstallationCheckpoints(root, testId), pageWait)
    }

    /** Playwright hiểu 0 mili giây là chờ mãi. */
    private val pageWait = { limit: Duration, done: () -> Boolean -> edge.waitUntil(limit.toMillis().coerceAtLeast(1), done) }

    /** Người thao tác còn yêu cầu chưa trả lời, nên chưa biết máy Edge đã bị đổi hay chưa. */
    protected val requestPending: Boolean get() = operator.unanswered
    private var clock: ClockOffset? = null

    /** Đóng trong lúc trả lại. Việc đăng ký trước chạy sau, nên cần đọc API một lần trước khi đăng ký trả lại để lúc đó kết nối còn mở. */
    protected val system by lazy { EdgeSystemApiClient(tokenOf()).also { onTeardown("đóng kết nối đọc trạng thái Edge", it::close) } }
    internal val ppe by lazy { ServiceKeeper(requireConfig(RUNNING_KEY), ::ppeState) }
    private var ppeKept = false

    /** Thao tác làm đổi dịch vụ hay tài nguyên của máy Edge chỉ chạy khi được đồng ý cho đúng TC này, trên đúng web QA. */
    protected fun requireIsolated(step: Int) {
        if (EnvConfig.optional(ISOLATED_KEY) != testId) {
            blocked(step, "cần $ISOLATED_KEY=$testId, xác nhận máy Edge đang test không phục vụ trại trong lúc chạy")
        }
        qaOrigin()
    }

    /** Độ lệch giữa đồng hồ máy Edge và máy test, đo một lần cho cả ca. Không đo được thì Blocked trước khi nhờ thao tác. */
    internal fun edgeClock(step: Int): ClockOffset {
        requireConfig(EdgeDockerReference.SSH_ALIAS_KEY)
        return clock ?: EdgeDockerReference.clockOffset(edgeHost)?.also { clock = it; log.info("{}", it) }
            ?: blocked(step, "không đọc được giờ máy Edge qua ${EdgeDockerReference.SSH_ALIAS_KEY} (đúng tên máy trên web, trả lời trong 1 giây) " +
                "nên không so được giờ thao tác với giờ máy test")
    }

    /**
     * Nhờ người thao tác làm [label] trên máy Edge. Trong lúc chờ vẫn đọc [state] và tìm [shown] trên web,
     * nên thay đổi xảy ra trước khi có tệp xác nhận vẫn được thấy. [touched] chạy khi máy đã bị đổi: có xác nhận, hoặc [state] đã khác.
     */
    internal fun operate(
        step: Int, label: String, details: List<String>, state: () -> Any?, shown: FirstSeen? = null, touched: () -> Unit = {},
    ): OperatorStep {
        requireIsolated(step)
        val offset = edgeClock(step)
        if (operator.unanswered) blocked(step, "người thao tác chưa trả lời yêu cầu trước nên không nhờ tiếp $label")
        val change = StateWatch(state() ?: blocked(step, "chưa đọc được trạng thái trước khi nhờ $label"), state)
        shown?.check()
        if (shown?.at != null) blocked(step, "web đã ở trạng thái cần kiểm trước khi nhờ $label")
        val pace = Pace(WEB_PACE)
        var written: Instant? = null
        try {
            written = operator.ask(label, details, offset) {
                change.check()
                if (pace.due()) shown?.check()
            }
        } finally {
            if (written != null || change.changedAt != null) touched()
        }
        return OperatorStep(written ?: blocked(step, "chưa nhận xác nhận dùng được cho $label"), offset, change, shown)
    }

    /** Nhờ thao tác làm đổi PPE; máy đã bị đổi thì lúc trả lại phải thấy lần chạy mới. */
    internal fun operatePpe(step: Int, label: String, details: List<String>, shown: FirstSeen? = null): OperatorStep {
        val before = ppeState() ?: blocked(step, "chưa đọc được trạng thái $PPE_ID trước khi nhờ $label")
        return operate(step, label, details, ::ppeState, shown) { ppe.changed(before) }
    }

    /**
     * Dấu hiệu gắn với [operated] phải thấy trên web trong [limitSeconds] giây. Giờ ghi muộn thì phần đo thời gian là chưa kiểm được.
     * [more] là mốc giờ cần nêu thêm khi không đạt.
     */
    internal fun assertShown(step: Int, operated: OperatorStep, limitSeconds: Long, what: String, more: () -> String = { "" }) {
        val limit = Duration.ofSeconds(limitSeconds)
        val pace = Pace(WEB_PACE)
        waitWeb(limit.toMillis() + CHECK_SLACK) {
            if (pace.due()) operated.check()
            operated.shownAt != null || Instant.now() > operated.start + limit
        }
        when (operated.timing(limit)) {
            Timing.TOO_LATE -> fail("Bước $step: $what trong $limitSeconds giây (${operated.marks()}${more()})")
            Timing.UNMEASURED -> block("Bước $step giờ thao tác được ghi muộn hơn lúc trạng thái đổi nên chưa đo được: $what (${operated.marks()}${more()})")
            Timing.IN_TIME -> Unit
        }
    }

    /**
     * Đăng ký nhờ người thao tác trả lại trước khi máy Edge bị đổi. Chạy cả khi TC Fail hoặc Blocked giữa chừng;
     * [needed] sai thì không nhờ, [restored] kiểm máy đã về trạng thái đầu.
     */
    protected fun restoreByOperator(label: String, instruction: String, needed: () -> Boolean, restored: () -> Boolean) {
        // Mở trước để lúc trả lại không còn bị chặn vì thiếu cấu hình
        val keeper = operator
        onTeardown(label) { assertTrue(keeper.restore(label, instruction, needed, restored), "máy Edge chưa về trạng thái đầu, cần làm tay: $instruction") }
    }

    /** Gọi trước mọi thao tác có thể làm PPE dừng hoặc khởi động lại. */
    protected fun keepPpeRunning(step: Int) {
        requireIsolated(step)
        if (ppeKept) return
        requireConfig(STATUS_KEY)
        if (!ppe.restored()) blocked(step, "cần đọc được trạng thái $PPE_ID qua API và dịch vụ đang chạy trước khi đổi")
        // Dịch vụ đang tự khởi động lại thì chờ nó xong trước khi nhờ người thao tác.
        // Dùng docker restart vì cần lần chạy mới, để phân biệt với API còn báo trạng thái cũ
        restoreByOperator("PPE_RESTORED", "Bảo đảm $PPE_ID đang chạy: docker restart $PPE_ID.",
            { !waitForState(RESTART_LIMIT, ppe::restored) }, ppe::restored)
        ppeKept = true
    }

    /** Chờ trạng thái đọc qua API, mỗi giây hỏi một lần. */
    protected fun waitForState(limitMs: Long, reached: () -> Boolean): Boolean {
        val pace = Pace()
        return edge.waitUntil(limitMs) { pace.due() && reached() }
    }

    /** Chờ dấu hiệu trên web cho đủ [limitMs], kể cả khi một lượt đọc bên trong phải chờ phần tử tới hết giờ. */
    protected fun waitWeb(limitMs: Long, reached: () -> Boolean): Boolean = waitThrough(Duration.ofMillis(limitMs), pageWait, reached)

    /** Dòng PPE trên web ở trạng thái [status] trong [limitMs]; lúc bảng tạm thiếu dòng này thì chờ tiếp. */
    protected fun ppeShows(status: String, limitMs: Long): Boolean = edge.waitUntil(limitMs) { services.rowOrNull(PPE)?.status == status }

    /** PPE trong API danh sách dịch vụ; null khi chưa đọc được. */
    internal fun ppeState(): PpeState? {
        val result = readForRestore(system::services) ?: return null
        val startedAt = EdgeSystemSpec.services(result)?.singleOrNull { it.id == PPE_ID }?.startedAt ?: return null
        return PpeState(startedAt, EdgeSystemSpec.status(result, PPE_ID, requireConfig(STATUS_KEY)) ?: return null)
    }

    /** Mã trả về của API Tổng quan; null khi mất kết nối. */
    protected fun overviewStatus(): Int? = runCatching { system.overview().status }.getOrNull()

    /** Dừng PPE sau khi đã đăng ký bật lại; [time] nêu giờ người thao tác cần ghi. */
    internal fun stopPpe(step: Int, time: String, shown: FirstSeen? = null): OperatorStep {
        keepPpeRunning(step)
        return operatePpe(step, "PPE_STOPPED", listOf("Chạy docker stop $PPE_ID.", time), shown)
    }

    protected fun exitCode(): Regex = exitCodePattern(requireConfig("SF_EDGE_PPE_EXIT_CODE"))

    /** Số nguyên dương trong [key]; thiếu hoặc sai dạng thì Blocked. */
    protected fun positive(key: String, step: Int): Long =
        requireConfig(key).toLongOrNull()?.takeIf { it > 0 } ?: blocked(step, "$key phải là số nguyên dương")

    /** Hộp xác nhận mở ở [step], gõ tên ở [typed], đóng ở [closed]. Trả thời điểm bấm [action]. */
    protected fun confirmPpe(step: Int, action: String, typed: Int = step, closed: Int = typed): Instant {
        val dialog = ConfirmDialogPage()
        assertTrue(dialog.waitForOpen() && dialog.content().any { PPE in it } && dialog.inputValue().isEmpty() &&
            !dialog.actionEnabled(action) && dialog.actionLooksDisabled(action), "Bước $step: hộp xác nhận của PPE, ô trống, nút mờ và bị khóa")
        dialog.fillConfirmation(PPE_ID)
        assertTrue(dialog.actionEnabled(action) && dialog.content().none { it.startsWith("Not matched") },
            "Bước $typed: tên khớp, nút bật")
        ppe.changed(ppeState() ?: blocked(typed, "cần đọc được trạng thái $PPE_ID qua API trước khi bấm $action"))
        val clicked = Instant.now()
        dialog.confirmAction(action)
        assertTrue(edge.waitUntil { !dialog.isOpen() }, "Bước $closed: hộp xác nhận đóng")
        return clicked
    }

    protected companion object {
        const val RED_BORDER = "#FFC9C9"
        const val PPE = "Tuân thủ PPE"
        const val PPE_ID = "ai_camera_ppe"
        const val FACE_ID = "Kiểm soát FaceID"
        const val FACE_CONTAINER = "ai_camera_faceid"
        const val POSTGRES = "CSDL chính"
        const val POSTGRES_ID = "ai_camera_postgres"
        const val RUNNING = "Running"
        const val RESTART = "Restart"
        const val STATUS_KEY = "SF_EDGE_STATUS_FIELD"
        const val RUNNING_KEY = "SF_EDGE_RUNNING_VALUE"
        const val RESTARTING_LABEL = "SF_EDGE_RESTARTING_EN"
        const val FINISHED_AT = "Giờ cần ghi: kết quả lệnh docker inspect -f '{{.State.FinishedAt}}' $PPE_ID."
        const val COMMAND_TIME = "Giờ cần ghi: lúc bắt đầu chạy lệnh đó, lấy bằng cách chạy lệnh in giờ ngay trước, trên cùng một dòng."
        const val SECONDS_PER_DAY = 86_400
        const val RESTART_LIMIT = ServiceKeeper.START_LIMIT
        val START_EN: DateTimeFormatter = DateTimeFormatter.ofPattern("MM/dd HH:mm").withZone(TimeText.VN_ZONE)
        val CLOCK_MINUTES: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm").withZone(TimeText.VN_ZONE)
        val EMPTY_VALUES = setOf("", "—", "0", "NaN")
        val PERCENT = Regex("""([+-]?\d+(?:[.,]\d+)?)\s*%""")
        private const val ISOLATED_KEY = "SF_EDGE_ISOLATED_CASE"
        private const val WEB_PACE = 200L
        private const val CHECK_SLACK = 5_000L
    }
}

/** Xanh lá, cho TC chỉ nêu tên màu: kênh lục trội hẳn hai kênh kia, nên không nhận vàng chanh, xanh ngọc, nền gần trắng hay gần đen. */
internal val CssColor.Rgba.isGreen: Boolean get() = a > 0 && g >= 80 && maxOf(r, b) <= g * 0.75

/** Mã thoát [code] đứng riêng trong chữ hiển thị, không lẫn với giờ hh:mm hay số khác. */
internal fun exitCodePattern(code: String): Regex = Regex("""(?<![\d:])${Regex.escape(code)}(?![\d:])""")
