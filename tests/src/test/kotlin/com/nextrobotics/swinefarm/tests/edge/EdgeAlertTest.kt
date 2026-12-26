package com.nextrobotics.swinefarm.tests.edge

import com.nextrobotics.swinefarm.api.client.EventApiClient
import com.nextrobotics.swinefarm.api.spec.VehicleGateSpec
import com.nextrobotics.swinefarm.api.spec.VehicleGateSpec.PipelineState
import com.nextrobotics.swinefarm.core.utils.TimeText
import com.nextrobotics.swinefarm.pages.common.BellPanel
import com.nextrobotics.swinefarm.pages.common.EdgeDevicesPage
import com.nextrobotics.swinefarm.pages.common.EdgeDevicesPage.Metric
import com.nextrobotics.swinefarm.pages.common.EdgeDevicesPage.Tab
import com.nextrobotics.swinefarm.pages.common.EventBellPage
import com.nextrobotics.swinefarm.pages.common.NavBarPage
import com.nextrobotics.swinefarm.pages.events.EventsPage
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import java.time.Duration
import java.time.Instant

/** Sự cố trên máy Edge được báo ở chuông và AI Events. Người thao tác gây sự cố, test chỉ quan sát. */
class EdgeAlertTest : EdgeScenario() {
    private val bell = EventBellPage()
    private val panel = BellPanel()
    private val inbox = EventsPage()
    private val eventApi by lazy { EventApiClient(tokenOf()).also { onTeardown("đóng kết nối đọc event", it::close) } }

    @Test
    @Tag("TCEDG_017")
    @Tag("RecoveryCase")
    @Tag("manual")
    @DisplayName("TCEDG_017 — Dịch vụ PPE gặp sự cố thì có cảnh báo High, tự khởi động lại và pipeline chạy như trước")
    fun TCEDG_017() {
        openOverview()
        fun dockerRun(step: Int) = EdgeDockerReference.run(edgeHost, EdgeDockerReference.Container.PPE)
            ?: blocked(step, "cần đọc docker inspect của $PPE_ID đúng máy Edge qua ${EdgeDockerReference.SSH_ALIAS_KEY}")
        selectTab(Tab.SERVICES, 1)
        assertEquals(RUNNING, services.rowData(PPE).status, "Bước 1: PPE đang Running")
        val camera = requireConfig("SF_EDGE_PPE_CAMERA_ID")
        val seconds = positive("SF_EDGE_SERVICE_RESTART_SECONDS", 1)
        val name = requireConfig("SF_EDGE_SERVICE_ALERT_EN")
        val before = dockerRun(1)
        if (pipeline(camera) != PipelineState.RUNNING) blocked(1, "cần pipeline PPE của camera $camera đang chạy trước sự cố")
        val watch = AlertWatch(knownEvents(1), name)
        keepPpeRunning(2)
        val started = ppeState()?.startedAt
        val running = requireConfig(RUNNING_KEY)
        val pace = Pace()
        val crash = operatePpe(2, "PPE_CRASHED", listOf(
            "Làm tiến trình chính của $PPE_ID dừng đột ngột theo cách dev cung cấp. Không dùng docker stop, docker restart, docker start, không bấm Restart trên web.",
            FINISHED_AT,
        ), FirstSeen {
            pace.due() && ppeState()?.let { it.status == running && it.startedAt != started } == true && services.rowOrNull(PPE)?.status == RUNNING
        })
        assertShown(3, crash, seconds, "dòng PPE tự về Running")
        val limit = Duration.ofSeconds(seconds)
        val observedUntil = crash.start + limit
        edge.waitUntil(limit.toMillis() + OPEN_LIMIT) { Instant.now() >= observedUntil }
        assertEquals(RUNNING, services.rowData(PPE).status, "Bước 3: PPE vẫn Running khi hết thời gian theo dõi")
        independently(
            {
                assertTrue(waitWeb(OPEN_LIMIT, watch::shown), "Bước 4: chuông có dòng của sự cố")
                verifyBellDot(4, watch)
                verifyInbox(4, watch, crash.startOnEdge, limit)
            },
            {
                closeBell()
                openFromMenu(5)
                selectTab(Tab.SERVICES, 5)
                val after = dockerRun(5)
                assertEquals(before.restarts + 1, after.restarts, "Bước 5: RestartCount tăng 1")
                assertTrue(after.startedAt > before.startedAt, "Bước 5: StartedAt đổi sau sự cố")
                if (crash.isLate) block("Bước 5 giờ sự cố được ghi muộn nên chưa đối chiếu được với StartedAt")
                else assertTrue(crash.precedes(after.startedAt), "Bước 5: StartedAt là giờ sau sự cố")
                val row = services.rowData(PPE)
                assertEquals(after.restarts.toString(), row.restartCount, "Bước 5: cột RESTART COUNT khớp lệnh")
                assertTrue(row.uptime.last().contains(START_EN.format(after.startedAt)), "Bước 5: cột UPTIME khớp StartedAt")
            },
            { assertEquals(PipelineState.RUNNING, pipeline(camera, 6), "Bước 6: pipeline PPE chạy như trước sự cố") },
            {
                val raised = alertsSince(6, watch.known, setOf(name)).hasHigh ?: blocked(6, TOO_MANY_EVENTS)
                assertTrue(raised, "Bước 6: danh sách event có event High của sự cố")
            },
        )
        finishWithBlockers()
    }

    @Test
    @Tag("TCEDG_020")
    @Tag("RecoveryCase")
    @Tag("manual")
    @DisplayName("TCEDG_020 — GPU, ổ đĩa vượt ngưỡng thì có cảnh báo High; hết sự cố thì số liệu về bình thường, không sinh thêm event")
    fun TCEDG_020() {
        openOverview()
        val before = TILES.associateWith { percent(edge.metric(it).value, 1) }
        log.info("{} bước 1: {}", testId, before)
        val gpuLimit = positive("SF_EDGE_GPU_ALERT_PERCENT", 1)
        val diskLimit = positive("SF_EDGE_DISK_ALERT_PERCENT", 1)
        val limits = mapOf(Metric.GPU to gpuLimit, Metric.DEPLOYMENT to diskLimit, Metric.RAID to diskLimit)
        val seconds = positive("SF_EDGE_ALERT_SECONDS", 1)
        val gpuName = requireConfig("SF_EDGE_GPU_ALERT_EN")
        val diskName = requireConfig("SF_EDGE_DISK_ALERT_EN")
        if (gpuName.equals(diskName, ignoreCase = true)) blocked(1, "cần tên khác nhau ở SF_EDGE_GPU_ALERT_EN và SF_EDGE_DISK_ALERT_EN để phân biệt hai cảnh báo")
        val disk = DISKS[requireConfig(DISK_KEY)] ?: blocked(1, "$DISK_KEY phải là ${DISKS.keys.joinToString(" hoặc ")}")
        val high = before.filter { (tile, value) -> value >= limits.getValue(tile) }.keys
        if (high.isNotEmpty()) blocked(1, "cần ${high.joinToString { it.en }} dưới ngưỡng trước khi giả lập")
        val known = knownEvents(1)
        val gpu = AlertWatch(known, gpuName)

        requireIsolated(2)
        var simulating = false
        restoreByOperator("SIMULATION_CLEARED", "Bỏ mọi giả lập GPU và ổ đĩa.", { simulating || requestPending }) {
            edge.navigate(EdgeDevicesPage.PATH)
            edge.waitForTab(Tab.OVERVIEW) && limits.keys.none { over(it, limits) != false }
        }
        val gpuUp = operate(2, "GPU_SIMULATED", listOf("Giả lập GPU vượt $gpuLimit%.", SIMULATION_TIME), { over(Metric.GPU, limits) }, FirstSeen(gpu::shown)) { simulating = true }
        assertShown(3, gpuUp, seconds, "chuông có dòng cảnh báo GPU")
        verifyBellDot(3, gpu)
        verifyInbox(3, gpu, gpuUp.startOnEdge, Duration.ofSeconds(seconds))

        openFromMenu(4)
        val diskAlert = AlertWatch(known + gpu.seen(3).id, diskName)
        val diskUp = operate(4, "DISK_SIMULATED", listOf("Bỏ giả lập GPU, sau đó giả lập ${disk.en} vượt $diskLimit%.", SIMULATION_TIME),
            { over(disk, limits) }, FirstSeen(diskAlert::shown))
        assertShown(5, diskUp, seconds, "chuông có thêm dòng cảnh báo ổ đĩa")
        verifyBellDot(5, diskAlert)
        refreshTab(Tab.OVERVIEW, 4)
        assertAll(
            { assertEquals(false, over(Metric.GPU, limits), "Bước 4: ô GPU về dưới ngưỡng") },
            { assertEquals(true, over(disk, limits), "Bước 4: ô ${disk.en} vượt ngưỡng") },
        )
        verifyInbox(5, diskAlert, diskUp.startOnEdge, Duration.ofSeconds(seconds))

        openFromMenu(6)
        operate(6, "DISK_CLEARED", listOf("Bỏ giả lập ổ đĩa.", "Giờ cần ghi: lúc bỏ giả lập."), { over(disk, limits) })
        refreshTab(Tab.OVERVIEW, 6)
        assertEquals(emptyList<Metric>(), limits.keys.filter { over(it, limits) != false }, "Bước 6: ba ô đều dưới ngưỡng")
        simulating = false

        waitSeconds(QUIET_SECONDS)
        val since = alertsSince(7, known, setOf(gpuName, diskName))
        val raised = listOf(gpu, diskAlert).map { it.seen(7).id }
        assertEquals(emptyList<EdgeAlert>(), since.alerts.filter { it.id !in raised }, "Bước 7: không sinh thêm cảnh báo GPU, ổ đĩa")
        if (!since.complete) block("Bước 7 $TOO_MANY_EVENTS")
        else assertEquals(raised.toSet(), since.alerts.filter { it.severity == EdgeAlert.HIGH }.map { it.id }.toSet(), "Bước 7: đúng 2 event High của GPU và ổ đĩa")
        finishWithBlockers()
    }

    /** Chờ cảnh báo tên [name] không có trong [known]: event có trong API và dòng của nó hiện ở hộp chuông. */
    private inner class AlertWatch(val known: Set<String>, private val name: String) {
        private val pace = Pace(BELL_PACE)
        private var alert: EdgeAlert? = null

        fun shown(): Boolean {
            if (!pace.due()) return false
            val found = alert ?: readForRestore { eventApi.list(EVENT_LIMIT) }?.let(EdgeAlert::listOf)
                ?.let { AlertsSince(it, known, setOf(name), EVENT_LIMIT).alerts.lastOrNull() } ?: return false
            alert = found
            return bellShows(found.id)
        }

        fun seen(step: Int): EdgeAlert {
            val found = alert
            assertNotNull(found, "Bước $step: có event $name")
            return found
        }
    }

    /** Hộp chuông đọc danh sách lúc mở, nên mở lại ở mỗi lượt. */
    private fun bellShows(id: String): Boolean {
        closeBell()
        return bell.open() && bell.waitUntil(BELL_LOAD) { "${EventsPage.PATH}/$id" in bell.snapshot().rows }
    }

    private fun closeBell() {
        if (panel.isOpen()) bell.toggle()
    }

    private fun verifyBellDot(step: Int, watch: AlertWatch) {
        assertTrue(panel.eventDotColor(watch.seen(step).id)?.isOrange == true, "Bước $step: dòng trên chuông có chấm cam")
        closeBell()
    }

    private fun verifyInbox(step: Int, watch: AlertWatch, start: Instant, limit: Duration) {
        val alert = watch.seen(step)
        navBar.clickMenu(NavBarPage.EVENTS_MENU_EN)
        assertTrue(inbox.heading() && inbox.waitForRows(), "Bước $step: mở AI Events")
        var row: EventsPage.Row? = null
        inbox.waitUntil {
            row = inbox.rows().firstOrNull { it.id == alert.id }
            row != null
        }
        val shown = row
        assertNotNull(shown, "Bước $step: AI Events có event của sự cố")
        assertAll(
            { assertEquals(listOf(EdgeAlert.HIGH, EdgeAlert.NEW), listOf(shown.values[2], shown.values[8]), "Bước $step: mức và Status") },
            { assertTrue(alert.names.any { it == shown.values[3] || it == shown.values[6] }, "Bước $step: tên event trên web khớp API") },
            { assertTrue(alert.matchesTime(start, limit), "Bước $step: thời điểm của event khớp giờ đã ghi") },
            { assertEquals(alert.time?.let(TimeText::vietnamLines), shown.values[7].lines().map(String::trim).filter(String::isNotEmpty),
                "Bước $step: thời điểm trên web khớp API") },
        )
    }

    private fun knownEvents(step: Int): Set<String> = recentEvents(step).map { it.id }.toSet()

    private fun alertsSince(step: Int, known: Set<String>, names: Set<String>) = AlertsSince(recentEvents(step), known, names, EVENT_LIMIT)

    private fun recentEvents(step: Int): List<EdgeAlert> {
        val result = eventApi.list(EVENT_LIMIT)
        assertEquals(200, result.status, "Bước $step: GET /api/events")
        return EdgeAlert.listOf(result)
    }

    private fun pipeline(camera: String, step: Int = 1): PipelineState? {
        val result = system.ppeCameraState(camera)
        assertEquals(200, result.status, "Bước $step: GET trạng thái pipeline PPE của camera")
        return VehicleGateSpec.pipelineState(result)
    }

    /** null khi tab Overview chưa hiện số liệu hoặc ô chưa có phần trăm. */
    private fun over(tile: Metric, limits: Map<Metric, Long>): Boolean? = if (!edge.overviewDataVisible()) null
        else PERCENT.find(edge.metric(tile).value)?.groupValues?.get(1)?.replace(',', '.')?.toDoubleOrNull()?.let { it >= limits.getValue(tile) }

    private companion object {
        const val EVENT_LIMIT = 50
        const val TOO_MANY_EVENTS = "có hơn $EVENT_LIMIT event trong lúc chạy nên danh sách không lùi tới lúc bắt đầu"
        const val QUIET_SECONDS = 120L
        const val BELL_PACE = 2_000L
        const val BELL_LOAD = 1_500L
        const val DISK_KEY = "SF_EDGE_SIMULATED_DISK"
        const val SIMULATION_TIME = "Giờ cần ghi: lúc số liệu bắt đầu vượt ngưỡng."
        val DISKS = mapOf("DEPLOYMENT" to Metric.DEPLOYMENT, "RAID" to Metric.RAID)
        val TILES = listOf(Metric.GPU, Metric.DEPLOYMENT, Metric.RAID)
    }
}
