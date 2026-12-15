package com.nextrobotics.swinefarm.tests.edge

import com.nextrobotics.swinefarm.api.client.EdgeSystemApiClient
import com.nextrobotics.swinefarm.api.spec.EdgeSystemSpec
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.core.utils.TimeText
import com.nextrobotics.swinefarm.core.utils.TraceRedactor
import com.nextrobotics.swinefarm.pages.common.ConfirmDialogPage
import com.nextrobotics.swinefarm.pages.common.EdgeDevicesPage.Tab
import com.nextrobotics.swinefarm.tests.support.leftOf
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import java.time.Instant
import java.time.format.DateTimeFormatter

class EdgeServiceTest : EdgeScenario() {
    @Test
    @Tag("TCEDG_010")
    @Tag("SecurityPermissionCase")
    @DisplayName("TCEDG_010 — Quyền xem Edge Devices, nhật ký và thao tác dịch vụ")
    fun TCEDG_010() {
        openOverview(role = Role.FARM_MANAGER)
        assertEquals(7, edge.infoLabels().size, "Bước 1: Farm Manager xem được Overview và đủ thông tin Edge")
        assertEquals(6, edge.metricLabels().size, "Bước 1: Farm Manager xem đủ sáu ô số liệu")
        selectTab(Tab.SERVICES, 2)
        assertEquals(13, services.rowCount(), "Bước 2: có đủ 13 dịch vụ")
        assertTrue(services.restartVisible(PPE), "Bước 2: icon Restart hiện")
        assertFalse(services.restartEnabled(PPE) || ConfirmDialogPage().isOpen(), "Bước 2: Restart bị vô hiệu, không có hộp xác nhận")
        services.openLogs(FACE_ID)
        assertTrue(services.waitForLogContent(), "Bước 3: ngăn nhật ký có nội dung")
        assertTrue(services.downloadVisible(), "Bước 4: có nút Download (.log)")
        assertFalse(services.downloadEnabled(), "Bước 4: nút tải bị vô hiệu")
        services.closeLogs()
        selectTab(Tab.RESOURCES, 5)
        assertTrue(edge.resourceCards().all { it != null }, "Bước 5: đủ bốn thẻ tài nguyên")
        if (EnvConfig.hasCredentials(Role.OPERATOR)) {
            verifyConfiguredRole(Role.OPERATOR, 8)
            val result = EdgeSystemApiClient(tokenOf(Role.OPERATOR)).use { it.logs(PPE_ID) }
            assertEquals(200, result.status, "Bước 8: Operator GET nhật ký PPE trả 200")
            assertTrue(EdgeSystemSpec.logLines(result).orEmpty().isNotEmpty(), "Bước 8: API có dòng nhật ký")
        }
        blocked(6, "$ISOLATED để kiểm API restart trả 403 cho Farm Manager, Pigpro và Operator; bước 8 cần tài khoản Operator")
    }

    @Test
    @Tag("TCEDG_011")
    @Tag("HappyCase")
    @DisplayName("TCEDG_011 — Bảng Docker services và API danh sách")
    fun TCEDG_011() {
        openOverview()
        selectTab(Tab.SERVICES, 1)
        assertEquals("Docker services", services.servicesTitle(), "Bước 2: tiêu đề bảng")
        assertEquals(ALL_RUNNING, services.servicesSummary(), "Bước 2: dòng đếm")
        assertTrue(services.autoRefreshVisible(), "Bước 2: ghi chu kỳ tự làm mới 10 giây")
        assertEquals(HEADERS, services.headers(), "Bước 2: đúng bảy cột")
        assertEquals(GROUP_LABELS, services.groupLabels(), "Bước 3: đúng ba nhóm và số dịch vụ")
        assertTrue(services.groupIconsVisible(), "Bước 3: các nhóm có icon")
        assertEquals(13, services.rowCount(), "Bước 3: đúng 13 dòng dịch vụ")
        val ui = services.groups()
        assertEquals(EXPECTED_GROUPS.map { it.size }, ui.map { it.size }, "Bước 3: số dòng từng nhóm")
        ui.zip(EXPECTED_GROUPS).forEach { (rows, expected) ->
            assertTrue(rows.zip(expected).all { (row, identity) ->
                row.identity.firstOrNull() == identity.first && row.identity.getOrNull(1)?.substringBefore(" · ") == identity.second
            }, "Bước 3: tên và mã container khớp nhóm")
        }
        assertEquals(listOf(FACE_ID, "$FACE_CONTAINER · :8094"), services.rowData(FACE_ID).identity, "Bước 4: thông tin FaceID")
        assertTrue(services.identityIsMonospaced(FACE_ID), "Bước 4: mã container font đơn cách")
        assertTrue(services.identityColor(FACE_ID).isGray, "Bước 4: cổng chữ xám")

        val api = serviceDirectory(5)
        assertEquals(13, api.size, "Bước 5: API trả đúng 13 container")
        val byId = api.associateBy { it.id }
        assertEquals(api.size, byId.size, "Bước 5: API không có container trùng")
        ui.zip(EdgeSystemSpec.ServiceGroup.entries).forEach { (rows, group) ->
            rows.forEach { row ->
                val identity = row.identity[1].split(" · ", limit = 2)
                val ports = Regex(""":(\d+)""").findAll(identity.getOrElse(1) { "" }).map { it.groupValues[1].toInt() }.toList()
                val service = byId[identity[0]]
                assertNotNull(service, "Bước 5: API có container tương ứng")
                assertAll(
                    { assertTrue(service.name == row.identity[0], "Bước 5: tên API khớp dòng ${service.id}") },
                    { assertEquals(group, service.group, "Bước 5: nhóm API khớp dòng ${service.id}") },
                    { assertEquals(ports.sorted(), service.ports.sorted(), "Bước 5: cổng API khớp dòng ${service.id}") },
                )
            }
        }
    }

    @Test
    @Tag("TCEDG_012")
    @Tag("HappyCase")
    @DisplayName("TCEDG_012 — Cột trạng thái, thời gian chạy và số liệu dịch vụ")
    fun TCEDG_012() {
        openOverview()
        selectTab(Tab.SERVICES, 1)
        assertEquals(13, services.rowCount(), "Bước 1: bảng có 13 dòng")
        val face = services.rowData(FACE_ID)
        assertEquals(RUNNING, face.status, "Bước 2: FaceID đang chạy")
        assertTrue(face.uptime.firstOrNull()?.matches(RUNNING_EN) == true && face.uptime.size == 2, "Bước 2: uptime và thời điểm bắt đầu")
        assertTrue(services.restartVisible(FACE_ID) && services.logsVisible(FACE_ID), "Bước 2: có icon Restart và View logs")
        val cpu = readPercent(face.cpu, 2)
        assertTrue(cpu >= 0, "Bước 2: phần trăm CPU của container không âm")
        val ram = storageValues(face.ram)
        assertEquals(1, ram.size, "Bước 2: RAM có đơn vị GB")
        val reference = EdgeReference.read(testId) ?: blocked(2, "cần docker inspect và docker stats FaceID trong ${EdgeReference.KEY}")
        val startedAt = reference.text("startedAt")?.let { runCatching { Instant.parse(it) }.getOrNull() }
            ?: blocked(2, "mẫu đối chứng thiếu StartedAt từ docker inspect")
        assertTrue(face.uptime.last().contains(START_EN.format(startedAt)), "Bước 2: thời điểm bắt đầu dùng GMT+7")
        assertEquals(reference.number("restartCount")?.toInt() ?: blocked(2, "mẫu thiếu RestartCount"),
            face.restartCount.toIntOrNull(), "Bước 2: số lần restart khớp docker inspect")
        assertEquals(reference.number("cpuPercent") ?: blocked(2, "mẫu thiếu CPU từ docker stats"), cpu, 0.5,
            "Bước 2: CPU khớp mức làm tròn")
        assertEquals(reference.number("ramUsedGb") ?: blocked(2, "mẫu thiếu RAM từ docker stats"), ram.single(), 0.05,
            "Bước 2: RAM khớp mức làm tròn")

        navBar.clickLanguage("VI")
        assertTrue(edge.waitUntil { services.rowData(FACE_ID).uptime.firstOrNull()?.matches(RUNNING_VI) == true },
            "Bước 3: uptime dạng ngày, giờ, phút")
        assertTrue(services.rowData(FACE_ID).uptime.last() == "từ ${START_VI.format(startedAt)}", "Bước 3: thời điểm bắt đầu tiếng Việt")
        navBar.clickLanguage("EN")
        assertTrue(edge.waitUntil { services.rowData(FACE_ID).status == RUNNING }, "Bước 4: nhãn Running ở EN")
        val (background, color) = services.statusColors(FACE_ID)
        assertColor("#F0FDF4", background, "Bước 4: nền nhãn Running")
        assertColor("#008236", color, "Bước 4: màu chữ Running")
        blocked(5, "$ISOLATED để dừng, lấy exit code và bật lại PPE")
    }

    @Test
    @Tag("TCEDG_013")
    @Tag("E2ECase")
    @DisplayName("TCEDG_013 — Services tự cập nhật khi trạng thái dịch vụ đổi")
    fun TCEDG_013() {
        openOverview()
        selectTab(Tab.SERVICES, 1)
        assertEquals(13, services.rowCount(), "Bước 1: có 13 dịch vụ")
        assertEquals(ALL_RUNNING, services.servicesSummary(), "Bước 1: dòng đếm có 13 running")
        assertTrue(services.groups().flatten().all { it.status == RUNNING }, "Bước 1: toàn bộ dòng Running")
        clearNetwork()
        blocked(2, "$ISOLATED để dừng PPE, đo chu kỳ tự cập nhật, bật lại qua UI và đối chiếu API")
    }

    @Test
    @Tag("TCEDG_014")
    @Tag("NegativeCase")
    @DisplayName("TCEDG_014 — Hộp Restart CSDL chính từ chối sai tên và cho hủy")
    fun TCEDG_014() {
        openOverview()
        val hostname = edge.infoValues().firstOrNull().orEmpty()
        val hasSshFixture = EnvConfig.optional(EdgeDockerReference.SSH_ALIAS_KEY) != null
        selectTab(Tab.SERVICES, 1)
        assertEquals(RUNNING, services.rowData(POSTGRES).status, "Bước 1: CSDL chính đang Running")
        val initial = postgresStartedAt(1)
        val hostStart = if (hasSshFixture) EdgeDockerReference.postgresStartedAt(hostname)
            ?: blocked(1, "SSH chưa đọc được docker inspect trên cùng máy Edge") else null
        val dialog = ConfirmDialogPage("Restart CSDL chính?")
        clearNetwork()
        services.openRestartConfirmation(POSTGRES)
        assertTrue(dialog.waitForOpen() && dialog.isCentered() && dialog.coversPage(), "Bước 2: hộp ở giữa và phủ tối trang")
        assertFalse(services.hasCloseIconInConfirmation(), "Bước 2: không có nút X")
        assertTrue(POSTGRES_ID in dialog.content(), "Bước 2: có mã container")
        assertTrue(DATABASE_CONFIRMATION.all { it in dialog.content() }, "Bước 3: đủ cảnh báo, ba dòng IMPACT và hướng dẫn")
        assertTrue(services.confirmationInputVisible() && dialog.cancelHasBorder() && leftOf(dialog.cancelBox(), dialog.actionBox(RESTART)),
            "Bước 3: có ô nhập, Cancel có viền và bên trái Restart")
        val (background, border, color) = services.dialogWarningColors(DATABASE_CONFIRMATION.first())
        assertColor("#FEF2F2", background, "Bước 3: nền khung đỏ")
        assertColor(RED_BORDER, border, "Bước 3: viền khung đỏ")
        assertColor("#9F0712", color, "Bước 3: chữ khung đỏ")

        listOf("ai_camera_post", "AI_CAMERA_POSTGRES").forEachIndexed { index, wrong ->
            val step = index + 4
            dialog.fillConfirmation(wrong)
            assertFalse(dialog.actionEnabled(RESTART), "Bước $step: Restart vô hiệu khi tên nhập sai")
            assertTrue(MISMATCH in dialog.content(), "Bước $step: có gợi ý sai tên")
        }
        dialog.clickBackdrop()
        assertTrue(dialog.isOpen(), "Bước 6: bấm ngoài không đóng hộp")
        dialog.cancel()
        assertTrue(edge.waitUntil { !dialog.isOpen() } && services.rowData(POSTGRES).status == RUNNING,
            "Bước 7: Cancel đóng hộp và CSDL chính còn Running")
        services.openRestartConfirmation(POSTGRES)
        assertTrue(dialog.waitForOpen(), "Bước 8: mở lại hộp")
        services.dismissConfirmationWithEscape()
        assertTrue(edge.waitUntil { !dialog.isOpen() }, "Bước 8: Esc đóng hộp")
        assertTrue(startedRequests().none { it.method == "POST" && it.path.startsWith(EdgeSystemApiClient.SERVICES) },
            "Bước 8: không gửi POST thao tác dịch vụ")
        assertTrue(initial == postgresStartedAt(9), "Bước 9: API vẫn ghi cùng StartedAt")
        if (hostStart == null) blocked(9, "cần ${EdgeDockerReference.SSH_ALIAS_KEY} để lấy docker inspect trước và sau thao tác UI")
        val hostEnd = EdgeDockerReference.postgresStartedAt(hostname)
            ?: blocked(9, "SSH chưa đọc được docker inspect sau khi đóng hộp")
        assertTrue(hostStart == hostEnd, "Bước 9: Docker StartedAt giữ nguyên")
    }

    @Test
    @Tag("TCEDG_015")
    @Tag("E2ECase")
    @DisplayName("TCEDG_015 — Restart PPE, đối chiếu StartedAt và audit log")
    fun TCEDG_015() {
        openOverview()
        selectTab(Tab.SERVICES, 1)
        assertEquals(RUNNING, services.rowData(PPE).status, "Bước 1: PPE đang Running")
        blocked(1, "$ISOLATED, cần docker inspect T0 và hợp đồng API/audit log trước khi thử yêu cầu restart ở bước 2")
    }

    @Test
    @Tag("TCEDG_016")
    @Tag("HappyCase")
    @DisplayName("TCEDG_016 — Ngăn nhật ký FaceID, định dạng và thứ tự thời gian")
    fun TCEDG_016() {
        openOverview()
        selectTab(Tab.SERVICES, 1)
        assertEquals(13, services.rowCount(), "Bước 1: bảng đủ 13 dòng")
        services.openLogs(FACE_ID)
        assertTrue(services.waitForLogContent(), "Bước 2: ngăn mở và tải nhật ký")
        assertTrue(edge.waitUntil { services.drawerAnchoredRight() } && services.drawerSlidesFromRight(),
            "Bước 2: ngăn trượt từ mép phải")
        assertEquals("Logs · $FACE_ID", services.logsTitle(), "Bước 3: tiêu đề ngăn")
        assertTrue(services.logSubtitle(FACE_CONTAINER) && services.downloadVisible() && services.logRefreshVisible(),
            "Bước 3: mã container, Latest 200 lines, Download (.log) và Refresh")
        assertTrue(services.logsMonospaced(), "Bước 4: nhật ký font đơn cách")
        val times = verifyLogFormat(services.logLines(), 4)
        assertTrue(services.scrollLogToBottom(), "Bước 5: cuộn nhật ký xuống cuối")
        assertTrue(times.zipWithNext().all { (before, after) -> before <= after }, "Bước 5: thời gian tăng dần")
        assertTrue(services.logHintVisible() && services.closeVisible(), "Bước 5: có thông báo che thông tin và nút Close")
        services.closeLogs()
        assertTrue(edge.waitUntil { !services.drawerVisible() } && edge.waitForTab(Tab.SERVICES), "Bước 6: ngăn đóng, giữ tab Services")
    }

    @Test
    @Tag("TCEDG_017")
    @Tag("SecurityPermissionCase")
    @DisplayName("TCEDG_017 — Che thông tin đăng nhập camera ở UI, tệp và API")
    fun TCEDG_017() {
        openOverview()
        selectTab(Tab.SERVICES, 1)
        services.openLogs(FACE_ID)
        assertTrue(services.waitForLogContent(), "Bước 1: ngăn mở và có nhật ký")
        val initial = services.logLines()
        val cameraUser = EnvConfig.optional(LOG_USER_KEY)
        val cameraSecret = EnvConfig.optional(LOG_PASS_KEY)
        val cameraMarker = EnvConfig.optional(LOG_MARKER_KEY)
        verifyNoRawCredentials(initial, cameraSecret, 2)
        if (cameraUser == null || cameraSecret == null || cameraMarker == null || !hasMaskedCameraStream(initial, cameraMarker)) {
            blocked(2, "cần dev xác nhận FaceID có dòng camera fixture trong 200 dòng và cấu hình $LOG_USER_KEY, $LOG_PASS_KEY, $LOG_MARKER_KEY")
        }

        val old = verifyLogFormat(initial, 2).last()
        waitSeconds(10)
        clearNetwork()
        services.refreshLogs()
        val path = EdgeSystemApiClient.logsPath(FACE_CONTAINER)
        assertTrue(edge.waitUntil { apiCalls().any { it.path == path && it.method == "GET" && it.status == 200 } },
            "Bước 3: Refresh nhật ký trả GET 200")
        assertTrue(edge.waitUntil {
            services.logLines().lastOrNull()?.let { parseLogTime(it)?.isAfter(old) } == true
        }, "Bước 3: nhật ký render dòng mới sau Refresh")
        val current = services.logLines()
        assertTrue(verifyLogFormat(current, 3).last() > old, "Bước 3: dòng cuối mới hơn sau Refresh")
        verifyMasking(current, cameraMarker, cameraSecret, 3)

        services.inspectLogDownload { count, isLog, content ->
            assertEquals(1, count, "Bước 4: một lần bấm tải đúng một tệp")
            assertTrue(isLog, "Bước 4: tệp tải về có đuôi .log")
            val lines = content.trimEnd('\r', '\n').lines()
            verifyLogFormat(lines, 5)
            verifyMasking(lines, cameraMarker, cameraSecret, 5)
        }
        val result = EdgeSystemApiClient(tokenOf()).use { it.logs(FACE_CONTAINER) }
        assertEquals(200, result.status, "Bước 6: API nhật ký trả 200")
        val lines = EdgeSystemSpec.logLines(result)
        assertNotNull(lines, "Bước 6: API có danh sách log")
        verifyLogFormat(lines, 6)
        verifyNoRawCredentials(listOf(result.body), cameraSecret, 6)
        verifyMasking(lines, cameraMarker, cameraSecret, 6)
    }

    private fun postgresStartedAt(step: Int): String =
        serviceDirectory(step).single { it.id == POSTGRES_ID }.startedAt.also {
            assertTrue(it.isNotBlank(), "Bước $step: API có StartedAt của CSDL chính")
        }

    private fun serviceDirectory(step: Int): List<EdgeSystemSpec.Service> {
        val result = EdgeSystemApiClient(tokenOf()).use { it.services() }
        assertEquals(200, result.status, "Bước $step: API danh sách dịch vụ trả 200")
        val directory = EdgeSystemSpec.services(result)
        assertNotNull(directory, "Bước $step: API trả đúng schema dịch vụ")
        return directory
    }

    private fun verifyLogFormat(lines: List<String>, step: Int): List<Instant> {
        assertTrue(lines.size in 1..200, "Bước $step: có 1–200 dòng nhật ký")
        assertTrue(lines.none { ANSI.containsMatchIn(it) }, "Bước $step: không có mã điều khiển màu")
        return lines.map { line ->
            val instant = parseLogTime(line)
            assertNotNull(instant, "Bước $step: mỗi dòng có thời điểm UTC, luồng và nội dung")
            instant
        }
    }

    private fun parseLogTime(line: String): Instant? =
        LOG_LINE.matchEntire(line)?.groupValues?.get(1)?.let { runCatching { Instant.parse(it) }.getOrNull() }

    private fun verifyMasking(lines: List<String>, marker: String, secret: String, step: Int) {
        verifyNoRawCredentials(lines, secret, step)
        assertTrue(hasMaskedCameraStream(lines, marker), "Bước $step: URL luồng của camera fixture được che bằng ***@")
    }

    private fun verifyNoRawCredentials(lines: List<String>, secret: String?, step: Int) {
        val secretForms = TraceRedactor.formsOf(listOfNotNull(secret))
        assertTrue(lines.none { line ->
            UNMASKED_STREAM.containsMatchIn(line) || secretForms?.containsMatchIn(line) == true
        }, "Bước $step: không có thông tin đăng nhập trong nhật ký")
    }

    companion object {
        private const val ALL_RUNNING = "13 running"
        private const val MISMATCH = "Not matched — the action is enabled only when the container name matches exactly."
        private const val LOG_USER_KEY = "SF_EDGE_LOG_CAMERA_USER"
        private const val LOG_PASS_KEY = "SF_EDGE_LOG_CAMERA_PASS"
        private const val LOG_MARKER_KEY = "SF_EDGE_LOG_CAMERA_MARKER"
        private val HEADERS = listOf("SERVICE", "STATUS", "UPTIME", "RESTART COUNT", "CPU", "RAM", "ACTIONS")
        private val GROUP_LABELS = listOf("AI · 5 services", "INFRASTRUCTURE · 6 services", "APPLICATION · 2 services")
        private val EXPECTED_GROUPS = listOf(
            listOf(FACE_ID to FACE_CONTAINER, "Giám sát khuôn mặt" to "ai_camera_facemonitoring",
                "Đếm heo" to "ai_camera_pigcount", PPE to PPE_ID, "Kiểm soát xe / khử trùng" to "ai_camera_disinfection"),
            listOf(POSTGRES to POSTGRES_ID, "CSDL tầng AI" to "ai_camera_cpfarm_postgres", "Redis" to "ai_camera_redis",
                "Lưu trữ ảnh (MinIO)" to "ai_camera_minio", "MQTT broker (Mosquitto)" to "ai_camera_broker",
                "Luồng video (mediamtx)" to "ai_camera_mediamtx"),
            listOf("Backend API" to "ai_camera_backend", "Giao diện web" to "ai_camera_frontend"),
        )
        private val RUNNING_EN = Regex("""\d+d \d+h \d+m""")
        private val RUNNING_VI = Regex("""\d+ ngày \d+ giờ \d+ phút""")
        private val START_EN = DateTimeFormatter.ofPattern("MM/dd HH:mm").withZone(TimeText.VN_ZONE)
        private val START_VI = DateTimeFormatter.ofPattern("dd-MM-uuuu HH:mm").withZone(TimeText.VN_ZONE)
        private val DATABASE_CONFIRMATION = listOf(
            "System-wide interruption: event recording pauses and users may see errors for about 10–20 seconds.",
            "IMPACT",
            "Pages may fail to load until the service is ready.",
            "AI events and FaceID access events during the interruption may not be recorded.",
            "New logins may be refused; existing sessions are retained.",
            "To confirm, type $POSTGRES_ID below",
        )
        private val LOG_LINE = Regex("""(\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}(?:\.\d+)?Z)\s*\[(stderr|stdout)]\s*\S.*""", RegexOption.DOT_MATCHES_ALL)
        private val ANSI = Regex("""(?:\u001B)?\[(?:\d+;)*\d+m""")
        private val UNMASKED_STREAM = Regex("""rtsp://(?!\*\*\*@)[^\s/@]+@""", RegexOption.IGNORE_CASE)
    }
}

internal fun hasMaskedCameraStream(lines: List<String>, marker: String): Boolean =
    marker.isNotBlank() && lines.any { line -> MASKED_STREAM.findAll(line).any { url -> url.value.contains(marker) } }

private val MASKED_STREAM = Regex("""rtsp://\*\*\*@[\w.\-]+:\d+/[^\s"'<>]+""", RegexOption.IGNORE_CASE)
