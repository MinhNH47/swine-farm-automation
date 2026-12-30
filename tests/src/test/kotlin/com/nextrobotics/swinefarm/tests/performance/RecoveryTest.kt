package com.nextrobotics.swinefarm.tests.performance

import com.nextrobotics.swinefarm.api.client.*
import com.nextrobotics.swinefarm.api.spec.VehicleGateSpec
import com.nextrobotics.swinefarm.api.spec.VehicleGateSpec.PipelineState.*
import com.nextrobotics.swinefarm.core.base.ApiResult
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import com.nextrobotics.swinefarm.api.spec.CameraListSpec
import com.nextrobotics.swinefarm.api.spec.EventResponseSpec
import com.nextrobotics.swinefarm.api.spec.ResponseSpec
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.pages.common.LoginPage
import com.nextrobotics.swinefarm.pages.events.EventsPage
import com.nextrobotics.swinefarm.tests.playback.poll
import com.nextrobotics.swinefarm.tests.playback.ServerWatch
import com.nextrobotics.swinefarm.tests.playback.OperatorWatch
import com.nextrobotics.swinefarm.pages.common.EdgeDevicesPage
import com.nextrobotics.swinefarm.tests.edge.Pace

import java.time.Duration
import java.time.Instant

@Tag("TCPERF")
class RecoveryTest : EdgePerformanceSupport() {
    private data class Inventory(val events: Int, val sessions: Int, val cameras: Int, val online: Int,
                                 val people: Int, val vehicles: Int)

    private fun inventory(token: String, step: Int, event: String? = null): Inventory {
        fun count(response: ApiResult): Int {
            verify(response.status == 200, step, "API danh sách không trả 200")
            return ResponseSpec.total(response.json) ?: ResponseSpec.items(response.json).size
        }
        val events = EventApiClient(token).use { it.list(50) }
        val sessions = PerformanceApiClient(token).use { it.sessions(200) }
        val cameras = CameraApiClient(token).use { it.list(500) }
        val counts = listOf(events, sessions, cameras).map(::count)
        val items = CameraListSpec.cameras(cameras)
        if (event == null && (items.size != counts[2] || items.any { it.status.isNullOrBlank() }))
            blocked(step, "thiếu trạng thái camera")
        val online = items.count { it.status.equals("online", true) }
        val people = if (event == null) 0 else FaceApiClient(token).use { count(it.profiles(0)) }
        val vehicles = if (event == null) 0 else VehicleApiClient(token).use { count(it.whitelist()) }
        if (step == 1 && (counts.any { it < 1 } || event != null && (people < 1 || vehicles < 1 ||
            EventResponseSpec.items(events).none { EventResponseSpec.id(it) == event })))
            blocked(step, "thiếu dữ liệu đầu hoặc SF_TCPERF_EVENT_ID")
        return Inventory(counts[0], counts[1], counts[2], online, people, vehicles).also {
            log.info("Bước {} {}", step, it)
        }
    }

    private fun pipelines(token: String, step: Int): Map<Pair<String, String>, Boolean> {
        val states = mutableMapOf<Pair<String, String>, Boolean>()
        fun read(name: String, route: Int, state: (String) -> ApiResult) {
            if (step == 6) view.navigate(routes[route])
            val service = config("${name}_SERVICE", step)
            val response = CameraApiClient(token).use { it.ofService(service) }
            verify(response.status == 200, step, "danh sách camera $name")
            val cameras = CameraListSpec.cameras(response).map {
                it.identity ?: blocked(step, "thiếu ID camera $name")
            }.sorted()
            val count = ResponseSpec.total(response.json)
            if (cameras.isEmpty() || cameras.distinct().size != cameras.size ||
                (count != null && count != cameras.size) || (count == null && cameras.size >= 200))
                blocked(step, "chưa đủ danh sách camera $name")
            val labels = config("${name}_LABELS", step).split("&&")
            if (labels.size != cameras.size) blocked(step, "kiểm SF_TCPERF_${name}_LABELS")
            cameras.forEachIndexed { index, id ->
                val result = state(id)
                verify(result.status == 200, step, "camera-state $name")
                val value = VehicleGateSpec.pipelineState(result)
                if (step == 2 && value !in listOf(RUNNING, STOPPED)) blocked(step, "trạng thái $name chưa ổn định")
                verify(value == RUNNING || value == STOPPED, step, "pipeline $name lỗi")
                val running = value == RUNNING
                states[name to id] = running
                if (step == 6) {
                    val expected = if (running) "Running" else config("STOPPED", step)
                    verify(view.waitUntil { view.texts(labels[index]) == listOf(expected) }, 6, "nhãn $name sai")
                }
            }
        }
        FaceApiClient(token).use { read("FACE", 7, it::cameraState) }
        MonitoringClient(token).use { read("FMON", 8, it::state) }
        VehicleApiClient(token).use { read("VEH", 9, it::cameraState) }
        EdgeSystemApiClient(token).use { read("PPE", 11, it::ppeCameraState) }
        return states
    }

    @Test
    @Tag("TCPERF_005")
    @Tag("RecoveryCase")
    @Tag("Windows")
    @Tag("manual")
    @DisplayName("TCPERF_005 Xác minh hệ thống phục hồi sau khi khởi động lại máy Edge: web truy cập lại được, 13 dịch vụ và pipeline AI đang chạy trước đó tự chạy lại mà không cần thao tác tay, camera về Online, dữ liệu trước khi khởi động lại còn nguyên.")
    fun TCPERF_005() {
        requireLimits("restart")
        val limit = EnvConfig.optional("SF_EDGE_RESTART_SECONDS")?.toLongOrNull()?.takeIf { it > 0 }
            ?.let(Duration::ofSeconds) ?: blocked(1, "thiếu SF_EDGE_RESTART_SECONDS")
        // Bước 1
        login()
        val before = inventory(tokenOf(), 1)
        // Bước 2
        view.navigate(routes[5])
        val previous = uptime(EdgeDevicesPage(), 2)
        if (previous == 0L) blocked(2, "uptime ban đầu dưới một phút, chưa phân biệt được lần khởi động")
        val states = pipelines(tokenOf(), 2)
        if (states.values.none { it }) blocked(2, "cần pipeline đang chạy")
        view.setLocalStorageItem("cpf_token", null)
        val operator = OperatorWatch(view, checkpoints, log)
        val pace = Pace(30000)
        val watch = ServerWatch({
            try {
                CameraApiClient(null).use { it.list(1) }.status < 500
            } catch (_: IllegalStateException) {
                false
            }
        }, { pace.due() && view.available(LoginPage.PATH) && loginPage.isFormVisible() })
        val request = operator.ask("restart", 2, "Khởi động lại Edge, ghi giờ bắt đầu, không can thiệp tiếp")
        // Bước 3
        val start = operator.follow(request, waitLimit("restart"), limit, { watch.reopenedAt != null }, watch::observe)
            ?: blocked(2, "thiếu xác nhận restart")
        val clock = restartClock(start, watch)
        val up = watch.reopenedAt
        verify(clock.within(limit, null, up) == true, 3, "web không mở lại trong hạn")
        log.info("Bước 3 web phục hồi sau {} ms", Duration.between(start, up).toMillis())
        loginAs()
        // Bước 4
        val deadline = clock.earliest + limit
        services(4, deadline) { edge ->
            val now = uptime(edge, 4, Duration.between(Instant.now(), deadline).toMillis())
            verify(resetObserved(previous, now, Duration.between(start, Instant.now())), 4,
                "Host uptime chưa đặt lại sau khởi động")
        }
        verify(Instant.now() <= deadline, 4, "13 dịch vụ quá hạn")
        // Bước 5
        val until = Instant.now().plusSeconds(120)
        view.poll(Duration.ofSeconds(121), 500) { true.takeIf { Instant.now() >= until } }
        val token = browserToken(loginPage)
        val after = inventory(token, 5)
        verify(after.events >= before.events && after.sessions >= before.sessions && after.online == before.online,
            5, "giảm dữ liệu hoặc đổi số camera Online")
        // Bước 6
        val current = pipelines(token, 6)
        verify(states.filterValues { it }.keys.all { current[it] == true }, 6, "pipeline không tự chạy lại")
    }

    @Test
    @Tag("TCPERF_008")
    @Tag("RecoveryCase")
    @Tag("Windows")
    @Tag("manual")
    @DisplayName("TCPERF_008 Xác minh phục hồi được hệ thống từ bản sao lưu trên môi trường kiểm thử: dữ liệu, cấu hình và bằng chứng trở về đúng thời điểm sao lưu; web không có chức năng sao lưu.")
    fun TCPERF_008() {
        if (config("ISOLATED", 1) != "true") blocked(1, "cần SF_TCPERF_ISOLATED=true")
        requireLimits("baseline", "backup", "loss", "restore-start", "restore-end", "zone", "permissions", "no-backup")
        // Bước 1
        login()
        val event = config("EVENT_ID", 1)
        val empty = config("EMPTY", 3)
        val media = config("EVIDENCE", 6)
        val before = inventory(tokenOf(), 1, event)
        confirm(1, "baseline", "Ghi lại vùng đã vẽ của camera và bảng quyền hiện tại để đối chiếu ở bước 7 trước khi sao lưu")
        // Bước 2
        val backup = confirm(2, "backup", "Đã sao lưu CSDL, cấu hình và bằng chứng trên môi trường riêng")
        log.info("Bước 2 giờ sao lưu {}", backup)
        // Bước 3
        confirm(3, "loss", "Dev xác nhận đã làm mất dữ liệu trên môi trường riêng")
        verify(!view.available(routes.first()) || view.waitUntil {
            view.shown(empty) || (view.currentPath() == LoginPage.PATH && loginPage.isFormVisible())
        }, 3, "vẫn còn dữ liệu cũ")
        // Bước 4
        val start = confirm(4, "restore-start", "Bắt đầu phục hồi bản sao lưu")
        val end = confirm(4, "restore-end", "Phục hồi hoàn tất, không bước nào lỗi")
        log.info("Bước 4 thời gian phục hồi {} ms", Duration.between(start, end).toMillis())
        // Bước 5
        loginPage.open()
        view.setLocalStorageItem("cpf_token", null)
        login()
        val after = inventory(browserToken(loginPage), 5, event)
        verify(after.copy(online = 0) == before.copy(online = 0), 5, "5 số lượng sau phục hồi không khớp")
        // Bước 6
        val events = EventsPage().open()
        verify(events.waitUntil { events.hasEventId(event) } && events.clickViewById(event) &&
            view.waitUntil { view.shown(media) && view.mediaReady(media) }, 6, "không mở được bằng chứng")
        // Bước 7
        actions("ZONE", 7)
        confirm(7, "zone", "Vùng camera giống trước khi phục hồi")
        view.navigate(routes[6])
        actions("PERMISSIONS", 7)
        confirm(7, "permissions", "Bảng quyền giống trước khi phục hồi")
        // Bước 8
        val backupUi = config("BACKUP_UI", 8)
        routes.forEach { path ->
            view.navigate(path)
            assertPageSettled(view, 8)
            verify(view.currentPath() == path && view.texts(backupUi).isEmpty(), 8, "kiểm tra sao lưu ở $path")
        }
        confirm(8, "no-backup", "Đã kiểm cả trang con, không có nút hay trang sao lưu")
    }
}
