package com.nextrobotics.swinefarm.tests.performance

import com.nextrobotics.swinefarm.api.client.*
import com.nextrobotics.swinefarm.api.spec.CameraListSpec
import com.nextrobotics.swinefarm.api.spec.VehicleGateSpec
import com.nextrobotics.swinefarm.api.spec.VehicleGateSpec.PipelineState.*
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.tests.support.SharedCameras
import com.nextrobotics.swinefarm.pages.common.NavBarPage
import com.nextrobotics.swinefarm.tests.edge.Pace
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import com.nextrobotics.swinefarm.pages.face.FaceLogPage
import com.nextrobotics.swinefarm.pages.face.FaceAccessPage
import com.nextrobotics.swinefarm.pages.performance.PipelinePage

@Tag("TCPERF")
class ResponseTimeTest : PerformanceSupport() {
    private fun ready(index: Int, step: Int): () -> Boolean {
        if (index != 11) return { view.ready(index) }
        val ppe = config("READY_12", step).split("&&")
        return { ppe.all(view::shown) }
    }

    @Test
    @Tag("TCPERF_001")
    @Tag("PerformanceCase")
    @Tag("Windows")
    @DisplayName("TCPERF_001 Xác minh thời gian tải 12 trang trên mạng LAN của trại: mỗi trang tải xong và hiện dữ liệu trong tối đa 5 giây ở cả 5 lần đo.")
    fun TCPERF_001() {
        login()
        val error = config("ERROR", 1)
        fun route(index: Int, path: String): () -> Unit = {
            // Bước 1
            val data = ready(index, if (index == 0) 1 else 3)
            // Bước 2
            val samples = List(5) { round ->
                if (round == 0) view.navigate(path) else view.reload()
                val shown = view.waitUntil(5000) { data() || view.shown(error) } &&
                    !view.shown(error) && view.currentPath() == path
                val elapsed = view.elapsedMs()
                val loaded = view.loadedMs()
                log.info("{} lần {} load {} ms, dữ liệu {} ms, hiện đủ {}", path, round + 1, loaded, elapsed, shown)
                if (shown && loaded > 0) maxOf(loaded.toDouble(), elapsed) else null
            }
            // Bước 3
            val maximum = samples.filterNotNull().maxOrNull()
            log.info("{} lớn nhất {} ms, đủ dữ liệu {}/5 lần", path, maximum, samples.count { it != null })
            verify(samples.first() != null, if (index == 0) 1 else 3, "trang trắng, lỗi hoặc thiếu dữ liệu $path")
            verify(samples.none { it == null }, if (index == 0) 2 else 3, "cần 5 số cho $path")
            // Bước 4
            verify(maximum != null && maximum <= 5000, 4, "$path quá 5 giây")
        }
        independently(*routes.mapIndexed(::route).toTypedArray())
    }

    @Test
    @Tag("TCPERF_002")
    @Tag("PerformanceCase")
    @Tag("Windows")
    @DisplayName("TCPERF_002 Xác minh bật, tắt pipeline ở 4 trang AI service (FaceID Access Control, Face Monitoring, Vehicle Access Control, PPE Compliance) có hiệu lực trong tối đa 3 giây; nút và khung trạng thái đổi theo ngay trên trang, không cần chuyển trang hay F5.")
    fun TCPERF_002() {
        login()
        val token = tokenOf()
        independently(
            {
                // Bước 1
                val api = FaceApiClient(token)
                onTeardown("đóng API FaceID", api::close)
                // Bước 2 và bước 3 dùng chung đồng hồ cho API và giao diện sau từng lần bấm.
                // Bước 3 trả pipeline về trạng thái tắt.
                exercise("FACE", 7, 1, api::cameraState)
            },
            // Bước 4
            {
                val api = MonitoringClient(token)
                onTeardown("đóng API FMON", api::close)
                exercise("FMON", 8, 4, api::state)
            },
            // Bước 5
            {
                val api = VehicleApiClient(token)
                onTeardown("đóng API VEH", api::close)
                exercise("VEH", 9, 5, api::cameraState)
            },
            // Bước 6
            {
                val api = PpeApiClient(token)
                onTeardown("đóng API PPE", api::close)
                exercise("PPE", 11, 6, api::state)
            }
        )
    }

    private fun fixture(service: String, step: Int): String {
        val key = config("${service}_FIXTURE", step)
        if (key !in SharedCameras.keys || key.endsWith("_NAME")) blocked(step, "SF_TCPERF_${service}_FIXTURE cần khóa ID đã đăng ký")
        return EnvConfig.optional(key)?.takeUnless { it.contains('|') } ?: blocked(step, "cần một ID trong $key")
    }

    private fun initial(step: Int, result: ApiResult) {
        verify(result.status == 200, step, "API camera-state không trả 200")
        if (VehicleGateSpec.pipelineState(result) != STOPPED) blocked(step, "cần pipeline đang tắt")
    }

    private fun exercise(service: String, route: Int, step: Int, state: (String) -> ApiResult) {
        val id = fixture(service, step)
        val inventory = CameraApiClient(tokenOf()).use { CameraListSpec.completeManagementList(it.list()) }
            ?: blocked(step, "cần danh sách camera đầy đủ trước khi thao tác pipeline")
        val target = inventory.singleOrNull { it.identity == id && it.reportedStatus.equals("Online", true) }
            ?: blocked(step, "camera fixture cần Online và thuộc đúng Zone")
        val zone = target.zone ?: blocked(step, "camera fixture thiếu khu vực")
        val label = if (service == "PPE") "${target.name ?: blocked(step, "camera fixture thiếu tên")} ($id)"
            else config("${service}_LABEL", step)
        if (service != "PPE" && config("${service}_ZONE", step) != zone) blocked(step, "vùng cấu hình không khớp camera fixture")
        val panel = PipelinePage(service, zone, label, id)
        if (label !in setOf(id, target.name, "${target.name} ($id)")) blocked(step, "nhãn camera chưa khớp ID fixture")
        val peers = inventory.filter { it.zone == zone && it.identity != id }.map {
            it.identity ?: blocked(step, "camera khác cùng vùng thiếu ID")
        }
        fun peerStates() = peers.associateWith { peer ->
            val response = state(peer)
            if (response.status == 404) null
            else {
                verify(response.status == 200, step, "không đọc được trạng thái camera cùng vùng")
                VehicleGateSpec.pipelineState(response) ?: blocked(step, "trạng thái camera cùng vùng chưa rõ")
            }
        }
        val originalPeers = peerStates()
        if (originalPeers.values.any { it == RUNNING }) {
            blocked(step, "cần vùng test không có camera khác đang chạy pipeline của dịch vụ này")
        }
        if (service in setOf("VEH", "PPE") && !EnvConfig.boolean("SF_TCPERF_${service}_ISOLATED", false)) {
            blocked(step, "cần dev xác nhận thao tác chỉ áp dụng cho camera fixture")
        }
        val frame = if (service == "FMON") config("FMON_GREEN", step) else null
        fun select() {
            view.navigate(routes[route])
            verify(panel.select() && view.waitUntil { panel.control(true) != null && panel.control(false) != null },
                step, "chưa chọn đúng camera hoặc thiếu nút pipeline")
        }
        select()
        initial(step, state(id))
        val document = view.documentIdentity()
        var restored = false
        onTeardown("tắt lại $service") {
            if (!restored) {
                if (!panel.selected()) select()
                verify(peerStates() == originalPeers, step, "dừng dọn vì trạng thái camera khác cùng vùng đã đổi")
                val pace = Pace()
                var sent = false
                verify(view.waitUntil(15000) {
                    if (!sent && panel.control(false)?.enabled == true) {
                        panel.press(false)
                        sent = true
                    }
                    pace.due() && state(id).let { it.status == 200 && VehicleGateSpec.pipelineState(it) == STOPPED } &&
                        panel.matches(false, frame)
                }, step, "chưa tắt $service")
            }
        }
        for (running in listOf(true, false)) {
            val n = if (step != 1) step else if (running) 2 else 3
            val pace = Pace()
            var reached = false
            verify(panel.selected() && peerStates() == originalPeers, n, "chỉ thao tác khi đúng camera và camera khác cùng vùng giữ trạng thái")
            val started = System.nanoTime()
            panel.press(running)
            verify(observeWithin(view, started, 3000) {
                if (!reached && pace.due()) {
                    val result = state(id)
                    verify(result.status == 200, n, "camera-state không trả 200")
                    reached = VehicleGateSpec.pipelineState(result) == if (running) RUNNING else STOPPED
                }
                reached && panel.matches(running, frame) && document == view.documentIdentity() && view.currentPath() == routes[route]
            }, n, "$service API, nút và khung xanh phải đổi trong 3 giây trên cùng trang")
        }
        verify(peerStates() == originalPeers, step, "camera khác cùng vùng giữ nguyên trạng thái")
        restored = true
    }

    @Test
    @Tag("TCPERF_003")
    @Tag("PerformanceCase")
    @Tag("Windows")
    @Tag("manual")
    @DisplayName("TCPERF_003 Xác minh hệ thống chịu tải 10, 20, 30 người dùng đăng nhập và thao tác đồng thời trên web: mỗi mức chạy 10 phút, P95 mức dùng CPU, GPU, RAM của Edge tối đa 60%, không phiên nào bị ngắt, trang mở hoàn chỉnh trong tối đa 5 giây.")
    fun TCPERF_003() {
        requireLimits("active30", "export30")
        fun start(level: Int, step: Int) = config("START_$level", step).toLongOrNull()
            ?: blocked(step, "SF_TCPERF_START_$level cần epoch ms")
        fun requests(level: Int, step: Int) = measure("JTL_$level", step) {
            jmeter(level, start(level, step)) { errorPercent, latency ->
                log.info("Actual result bước {}, mức {} người dùng: Error % = {}%, P95 = {} ms",
                    step, level, errorPercent, latency)
            }
        }
        fun usage(level: Int, step: Int) = measure("CSV_$level", step) { resources(level, start(level, step)) }
        independently(
            // Bước 1
            { requests(10, 1) },
            // Bước 2
            { usage(10, 2) },
            // Bước 3
            { requests(20, 3) },
            // Bước 4
            { usage(20, 4) },
            // Bước 5
            {
                val time = start(30, 5)
                independently({
                    confirm(5, "active30", "Đang giữ tải 30 người dùng")
                    login()
                    // Bước 7
                    for (index in 0..2) {
                        val data = ready(index, 7)
                        val begin = System.currentTimeMillis()
                        val tick = System.nanoTime()
                        if (index == 0) view.navigate(routes.first()) else navBar.clickMenu(NavBarPage.MENU_EN[index], 0)
                        verify(observeWithin(view, tick, 5000) {
                            view.currentPath() == routes[index] && data()
                        }, 7, "trang $index chưa đủ dữ liệu sau 5 giây")
                        if (begin < time || System.currentTimeMillis() >= time + 600_000) blocked(7, "ngoài mức 30")
                    }
                }, {
                    confirm(5, "export30", "Đã xuất JTL và CSV mức 30")
                    independently({ requests(30, 5) },
                        // Bước 6
                        { usage(30, 6) })
                })
            }
        )
    }

    @Test
    @Tag("TCPERF_007")
    @Tag("PerformanceCase")
    @Tag("Windows")
    @Tag("manual")
    @DisplayName("TCPERF_007 Xác minh kết quả nhận diện ở cổng FaceID hiện trên web trong tối đa 3 giây (P95), tính từ khung hình đầu tiên thấy rõ mặt, đo trên 50 lượt.")
    fun TCPERF_007() {
        val standalone = when (EnvConfig.optional("SF_TCPERF_STANDALONE")) {
            null, "false" -> false
            "true" -> true
            else -> blocked(1, "SF_TCPERF_STANDALONE cần true hoặc false")
        }
        if (standalone) {
            if (EnvConfig.optional("SF_TCPERF_TCACC_001") != null) blocked(1, "đã có file TCACC_001, bỏ chế độ chạy riêng")
            requireLimits("turn", "pairs")
        }
        // Bước 1
        login()
        navBar.clickMenu(NavBarPage.FACEID_MENU_EN)
        val panel = PipelinePage("FACE", config("FACE_ZONE", 1), config("FACE_LABEL", 1))
        verify(panel.select() && panel.face.waitForLiveVideo(10000) && panel.face.runningFrame() != null,
            1, "cần luồng trực tiếp và pipeline đang chạy")
        // Bước 2
        val ids = if (standalone) manualTurns() else measure("TCACC_001", 2) { exportedTurns() }
        // Bước 3
        FaceAccessPage().openTab(FaceAccessPage.Tab.LOG)
        val logIds = config("LOG_IDS", 3)
        val table = FaceLogPage()
        verify(table.waitForRows(5000), 3, "thiếu Access Log")
        val actual = mutableListOf<String>()
        while (true) {
            assertPageSettled(view, 3)
            actual += view.texts(logIds)
            if (!table.nextPageEnabled()) break
            verify(table.openNextPage(), 3, "không mở được trang Access Log tiếp theo")
        }
        verifyAccessLog(ids, actual)
        // Bước 4
        if (standalone) confirm(4, "pairs", "Đã xuất file 50 cặp thời điểm")
        val latency = measure("PAIRS", 4) { pairs(ids, standalone) }
        // Bước 5
        log.info("TCPERF_007 P95 của 50 lượt: {} ms", latency)
        verify(latency <= 3000, 5, "P95 $latency ms vượt 3 giây")
    }

    private fun manualTurns(): List<String> {
        val recent = config("RECENT_IDS", 2)
        val ids = mutableListOf<String>()
        repeat(50) { i ->
            val before = view.texts(recent)
            confirm(2, "turn-$i", "Một lượt nhận dạng, cách lượt trước ít nhất 10 giây")
            verify(view.waitUntil { view.texts(recent) != before }, 2, "không có lượt mới")
            val added = view.texts(recent) - before.toSet()
            verify(added.size == 1, 2, "cần đúng một dòng mới")
            ids += added.single()
        }
        return ids
    }
}
