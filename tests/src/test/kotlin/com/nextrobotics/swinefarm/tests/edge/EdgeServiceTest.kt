package com.nextrobotics.swinefarm.tests.edge

import com.nextrobotics.swinefarm.api.client.EdgeSystemApiClient
import com.nextrobotics.swinefarm.api.spec.EdgeSystemSpec
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.core.utils.CssColor
import com.nextrobotics.swinefarm.core.utils.TimeText
import com.nextrobotics.swinefarm.pages.common.ConfirmDialogPage
import com.nextrobotics.swinefarm.pages.common.EdgeDevicesPage.Metric
import com.nextrobotics.swinefarm.pages.common.EdgeDevicesPage.Tab
import com.nextrobotics.swinefarm.pages.common.LoginPage
import com.nextrobotics.swinefarm.tests.support.leftOf
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import org.junit.jupiter.api.function.Executable
import java.time.Instant
import java.time.format.DateTimeFormatter

class EdgeServiceTest : EdgeScenario() {
    private var signedIn = false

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
        assertTrue(services.dotColors(FACE_ID).any { it.isGreen }, "Bước 2: nhãn Running có chấm xanh")
        assertTrue(face.uptime.firstOrNull()?.matches(RUNNING_EN) == true && face.uptime.size == 2, "Bước 2: uptime và thời điểm bắt đầu")
        assertTrue(services.restartVisible(FACE_ID), "Bước 2: có icon Restart")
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
        val start = requireConfig(START_LABEL)
        val stopped = requireConfig(STOPPED_LABEL)
        val restarting = requireConfig(RESTARTING_LABEL)
        val exit = exitCode()
        val stop = stopPpe(5, FINISHED_AT, rowStopped(stopped))
        assertShown(5, stop, 10, "dòng PPE tự chuyển sang đã dừng")
        val row = services.rowData(PPE)
        assertTrue(exit.containsMatchIn(row.status), "Bước 5: nhãn có mã thoát khớp lệnh")
        assertEquals("—", row.uptime.firstOrNull(), "Bước 5: không có thời gian chạy")
        if (stop.isLate) block("Bước 5 giờ dừng được ghi muộn nên chưa đối chiếu được với giờ trên web")
        else assertTrue(row.uptime.last().contains(CLOCK_MINUTES.format(stop.start)), "Bước 5: giờ dừng khớp giờ đã ghi")
        assertTrue(row.cpu == "—" && row.ram == "—", "Bước 5: CPU, RAM trống")
        assertTrue(services.startVisible(PPE, start), "Bước 5: có icon khởi động")
        assertTrue(services.stoppedDotIsRed(PPE), "Bước 5: nhãn đã dừng có chấm đỏ")
        val colors = services.statusColors(PPE)
        assertColor("#FEF2F2", colors.first, "Bước 6: nền đã dừng")
        assertColor("#C10007", colors.second, "Bước 6: chữ đã dừng")
        assertColor("#155DFC", services.startColor(PPE, start), "Bước 6: icon khởi động")
        var pending: RestartingRow? = null
        val startAgain = operate(7, "PPE_STARTED", listOf("Chạy docker start $PPE_ID.", COMMAND_TIME), ::ppeState, FirstSeen {
            pending = restartingRow(restarting)
            pending != null || services.rowData(PPE).status == RUNNING
        })
        assertShown(7, startAgain, 10, "dòng PPE chuyển sang đang khởi động lại hoặc Running")
        pending?.let(::verifyRestarting) ?: log.info("{}: bước 7 đã Running trong 10 giây, bỏ kiểm tra trạng thái trung gian", testId)
        awaitRunning(8)
        finishWithBlockers()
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
        val start = requireConfig(START_LABEL)
        val stopped = requireConfig(STOPPED_LABEL)
        val restarting = requireConfig(RESTARTING_LABEL)
        val oneStopped = requireConfig("SF_EDGE_ONE_STOPPED_EN")
        val document = edge.documentIdentity()
        val stop = stopPpe(2, COMMAND_TIME, rowStopped(stopped))
        assertShown(3, stop, 10, "dòng PPE tự chuyển sang đã dừng")
        assertTrue(services.servicesSummary().contains("12 running") &&
            services.servicesSummary().contains(oneStopped), "Bước 3: đếm dịch vụ dừng")
        clearNetwork()
        waitSeconds(30)
        val polls = startedRequests().filter { it.method == "GET" && it.path == EdgeSystemApiClient.SERVICES }
        assertTrue(polls.size >= 2 && polls.zipWithNext().all { (a, b) ->
            (b.observedAtNanos - a.observedAtNanos) / 1_000_000 in 8_000L..12_000L
        }, "Bước 4: chu kỳ lấy dữ liệu khoảng 10 giây")
        assertEquals(document, edge.documentIdentity(), "Bước 4: không tải lại trang")
        assertTrue(edge.waitUntil(3_000) {
            apiCalls().count { it.path == EdgeSystemApiClient.SERVICES && it.status == 200 } == polls.size
        }, "Bước 4: từng GET trả 200")
        services.clickStart(PPE, start)
        confirmPpe(5, start, typed = 6)
        assertTrue(edge.waitUntil(10_000) { services.rowData(PPE).status == restarting }, "Bước 6: đang bật lại")
        awaitRunning(7)
        assertEquals(ALL_RUNNING, services.servicesSummary(), "Bước 7: 13 dịch vụ Running")
        val result = EdgeSystemApiClient(tokenOf()).use { it.services() }
        assertEquals(200, result.status, "Bước 8: GET services")
        val runtime = EdgeSystemSpec.runtime(result, PPE_ID, requireConfig("SF_EDGE_RESTART_COUNT_FIELD"),
            requireConfig("SF_EDGE_STATUS_FIELD"))
        assertEquals(requireConfig("SF_EDGE_RUNNING_VALUE"), runtime?.status, "Bước 8: PPE đang chạy")
        finishWithBlockers()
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
        val hostStart = if (hasSshFixture) EdgeDockerReference.startedAt(hostname, EdgeDockerReference.Container.POSTGRES)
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
        assertRedWarning(DATABASE_CONFIRMATION.first(), 3)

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
        val hostEnd = EdgeDockerReference.startedAt(hostname, EdgeDockerReference.Container.POSTGRES)
            ?: blocked(9, "SSH chưa đọc được docker inspect sau khi đóng hộp")
        assertTrue(hostStart == hostEnd, "Bước 9: Docker StartedAt giữ nguyên")
    }

    @Test
    @Tag("TCEDG_015")
    @Tag("E2ECase")
    @DisplayName("TCEDG_015 — Restart PPE qua hộp xác nhận, từ chối tên sai hoa thường và đối chiếu StartedAt")
    fun TCEDG_015() {
        openOverview()
        val hostname = edge.infoValues().firstOrNull().orEmpty()
        fun dockerStart(step: Int) = EdgeDockerReference.startedAt(hostname, EdgeDockerReference.Container.PPE)
            ?: blocked(step, "Cần docker inspect PPE đúng máy Edge qua SSH đã cấu hình")
        selectTab(Tab.SERVICES, 1)
        assertEquals(RUNNING, services.rowData(PPE).status, "Bước 1: PPE đang Running")
        val before = dockerStart(1)
        assertEquals(before, ppeStartedAt(1), "Bước 1: StartedAt API khác Docker")
        val restarting = requireConfig(RESTARTING_LABEL)
        val wrongStatus = requireConfig("SF_EDGE_WRONG_NAME_STATUS").toIntOrNull()?.takeIf { it in 400..499 }
            ?: blocked(2, "Cần mã lỗi 4xx đã chốt")
        keepPpeRunning(2)
        assertEquals(wrongStatus, restartStatus(Role.SYSTEM_ADMIN, PPE_ID.uppercase()), "Bước 2: từ chối sai tên")
        assertEquals(before, ppeStartedAt(3), "Bước 3: không khởi động lại khi sai tên")
        assertEquals(before, dockerStart(3), "Bước 3: Docker không khởi động lại")
        services.openRestartConfirmation(PPE)
        val dialog = ConfirmDialogPage("Restart $PPE?")
        assertTrue(dialog.waitForOpen() && PPE_ID in dialog.content() &&
            AI_WARNING in dialog.content() &&
            IMPACT !in dialog.content() && "To confirm, type $PPE_ID below" in dialog.content(),
            "Bước 4: cảnh báo AI, tên và hướng dẫn")
        assertAiWarning(4)
        val clicked = confirmPpe(4, RESTART, typed = 5, closed = 6)
        assertTrue(edge.waitUntil(10_000) { services.rowData(PPE).status == restarting }, "Bước 6: đang khởi động lại")
        awaitRunning(7)
        val after = dockerStart(8)
        assertEquals(after, ppeStartedAt(8), "Bước 8: StartedAt API khác Docker")
        assertTrue(after > before && after > clicked, "Bước 8: StartedAt sau khi bấm Restart")
        assertTrue(services.rowData(PPE).uptime.last().contains(START_EN.format(after)), "Bước 7: thời điểm mới")
    }

    @Test
    @Tag("TCEDG_010")
    @Tag("SecurityPermissionCase")
    @DisplayName("TCEDG_010 — Bốn nhóm quyền xem được Edge Devices; Farm Manager, Pigpro khởi động lại được dịch vụ, Operator chỉ xem")
    fun TCEDG_010() {
        independently(
            { restartsFromWeb(Role.FARM_MANAGER, viewed = 1, restarted = 2) },
            { restartsFromWeb(Role.PIGPRO, viewed = 3, restarted = 3) },
            {
                openAs(Role.OPERATOR, 4)
                verifyMachineData(4)
                selectTab(Tab.SERVICES, 5)
                assertEdgeSettled(5)
                assertEquals(PPE, services.rowData(PPE).identity.firstOrNull(), "Bước 5: bảng có dòng PPE")
                assertFalse(services.rowActionOpensConfirmation(PPE), "Bước 5: Operator không mở được hộp xác nhận")
            },
            {
                assertAll(listOf(Role.FARM_MANAGER, Role.PIGPRO, Role.OPERATOR).map { role ->
                    Executable { assertEquals(200, EdgeSystemApiClient(tokenOf(role)).use { it.overview().status }, "Bước 6: GET số liệu bằng token ${role.name}") }
                })
            },
            {
                verifyConfiguredRole(Role.OPERATOR, 7)
                keepPpeRunning(7)
                val running = requireConfig(RUNNING_KEY)
                assertTrue(waitForState(RESTART_LIMIT) { ppeState()?.status == running }, "Bước 7: PPE đang chạy trước khi gửi request")
                val before = ppeState()
                val status = restartStatus(Role.OPERATOR, PPE_ID)
                waitForState(NO_RESTART_WINDOW) { ppeState().let { it != null && it != before } }
                assertAll(
                    { assertEquals(403, status, "Bước 7: từ chối khởi động lại bằng token Operator") },
                    { assertEquals(before, ppeState(), "Bước 7: dịch vụ không khởi động lại") },
                )
            },
        )
    }

    /** [role] xem được 3 tab ở [viewed], khởi động lại được PPE qua hộp xác nhận ở [restarted]. */
    private fun restartsFromWeb(role: Role, viewed: Int, restarted: Int) {
        openAs(role, viewed)
        verifyMachineData(viewed)
        selectTab(Tab.SERVICES, restarted)
        assertTrue(edge.waitUntil(RESTART_LIMIT) { services.rowData(PPE).status == RUNNING }, "Bước $restarted: PPE đang Running trước khi bấm")
        assertTrue(services.restartVisible(PPE) && services.restartEnabled(PPE), "Bước $restarted: ${role.name} có icon Restart bấm được")
        val restarting = requireConfig(RESTARTING_LABEL)
        keepPpeRunning(restarted)
        val before = ppeStartedAt(restarted)
        services.openRestartConfirmation(PPE)
        val deadline = confirmPpe(restarted, RESTART).plusMillis(RESTART_LIMIT)
        assertTrue(edge.waitUntil(10_000) { services.rowData(PPE).status == restarting }, "Bước $restarted: PPE đang khởi động lại")
        assertTrue(edge.waitUntil(RESTART_LIMIT) { services.rowData(PPE).status == RUNNING } && Instant.now() <= deadline,
            "Bước $restarted: PPE về Running trong 60 giây")
        assertTrue(ppeStartedAt(restarted) > before, "Bước $restarted: dịch vụ đã khởi động lại thật")
    }

    /** Đăng nhập bằng [role]; còn phiên của tài khoản trước thì đăng xuất. Tải lại trang để hộp xác nhận còn mở không che nút đăng xuất. */
    private fun openAs(role: Role, step: Int) {
        verifyConfiguredRole(role, step)
        if (signedIn && loginPage.currentPath() != LoginPage.PATH) {
            edge.reload()
            assertTrue(navBar.waitForSidebar(), "Bước $step: có sidebar để đăng xuất")
            navBar.logout()
            assertTrue(loginPage.waitOnLoginPage(), "Bước $step: đăng xuất trước khi đổi tài khoản")
        }
        signedIn = true
        openOverview(role = role, step = step)
    }

    /** Cả 3 tab có số liệu của máy Edge. */
    private fun verifyMachineData(step: Int) {
        selectTab(Tab.OVERVIEW, step)
        val info = edge.infoValues()
        assertTrue(info.size == 7 && info.none { it in EMPTY_VALUES }, "Bước $step: tab Overview có đủ 7 thông tin máy")
        assertEquals(emptyList<Metric>(), Metric.entries.filter { edge.metric(it).value in EMPTY_VALUES }, "Bước $step: ô số liệu Overview trống")
        selectTab(Tab.SERVICES, step)
        assertTrue(services.rowCount() == 13 && services.rowData(FACE_ID).status == RUNNING, "Bước $step: tab Services có 13 dịch vụ kèm trạng thái")
        selectTab(Tab.RESOURCES, step)
        RESOURCES.forEach { name -> percent(edge.resourceText(name), step) }
        DISKS.forEach { disk -> percent(edge.diskText(disk), step) }
    }

    private fun restartStatus(role: Role, name: String): Int {
        val path = requireConfig("SF_EDGE_PPE_RESTART_PATH")
        assumeTrue(path.startsWith(EdgeSystemApiClient.SERVICES + "/" + PPE_ID + "/") &&
            path.substringAfterLast('/').contains("restart") && path.matches(Regex("""/api/[a-zA-Z0-9_/-]+""")),
            "Cần đường dẫn restart đúng PPE đã xác nhận")
        return EdgeSystemApiClient(tokenOf(role)).use {
            it.requestPpeRestart(path, requireConfig("SF_EDGE_CONFIRM_FIELD"), name).status
        }
    }

    private fun ppeStartedAt(step: Int): Instant {
        val response = EdgeSystemApiClient(tokenOf()).use { it.services() }
        assertEquals(200, response.status, "Bước $step: GET services")
        val service = EdgeSystemSpec.services(response)?.singleOrNull { it.id == PPE_ID }
        assertNotNull(service, "Bước $step: API có PPE")
        return Instant.parse(service.startedAt)
    }

    private fun rowStopped(label: String) = FirstSeen { services.rowData(PPE).status.startsWith(label) }

    private class RestartingRow(
        val spinning: Boolean, val border: CssColor.Rgba, val colors: Pair<CssColor.Rgba, CssColor.Rgba>, val restartLocked: Boolean, val uptime: String?,
    )

    /** Dòng PPE lúc đang khởi động lại; null khi dòng không ở, hoặc vừa rời, trạng thái [label]. */
    private fun restartingRow(label: String): RestartingRow? {
        if (services.rowData(PPE).status != label) return null
        val locked = services.restartVisible(PPE) && services.restartDimmed(PPE) && !services.restartEnabled(PPE)
        val row = RestartingRow(services.spinnerRunning(PPE), services.statusBorder(PPE), services.statusColors(PPE), locked,
            services.rowData(PPE).uptime.firstOrNull())
        return row.takeIf { services.rowData(PPE).status == label }
    }

    private fun verifyRestarting(row: RestartingRow) = assertAll(
        { assertTrue(row.spinning, "Bước 7: icon đang xoay") },
        { assertColor("#FEFCE8", row.colors.first, "Bước 7: nền khởi động lại") },
        { assertColor("#FFF085", row.border, "Bước 7: viền đang khởi động") },
        { assertColor("#A65F00", row.colors.second, "Bước 7: chữ khởi động lại") },
        { assertEquals("—", row.uptime, "Bước 7: không có thời gian chạy") },
        { assertTrue(row.restartLocked, "Bước 7: icon Restart mờ, không bấm được") },
    )

    private fun awaitRunning(step: Int) {
        assertTrue(edge.waitUntil(RESTART_LIMIT) { services.rowData(PPE).status == RUNNING }, "Bước $step: PPE về Running")
    }

    private fun postgresStartedAt(step: Int): String =
        serviceDirectory(step).single { it.id == POSTGRES_ID }.startedAt.also {
            assertTrue(it.isNotBlank(), "Bước $step: API có StartedAt của CSDL chính")
        }

    @Test
    @Tag("TCEDG_016")
    @Tag("HappyCase")
    @DisplayName("TCEDG_016 — Mức cảnh báo khi mở và hủy Restart theo nhóm dịch vụ")
    fun TCEDG_016() {
        val countKey = requireConfig("SF_EDGE_RESTART_COUNT_FIELD")
        val statusKey = requireConfig("SF_EDGE_STATUS_FIELD")
        val running = requireConfig("SF_EDGE_RUNNING_VALUE")
        fun snapshot(step: Int): Map<String, EdgeSystemSpec.Runtime> {
            val result = EdgeSystemApiClient(tokenOf()).use { it.services() }
            assertEquals(200, result.status, "Bước $step: GET danh sách dịch vụ")
            val rows = EdgeSystemSpec.services(result)
            assertNotNull(rows, "Bước $step: đúng cấu trúc danh sách")
            assertEquals(13, rows.size, "Bước $step: đúng 13 container")
            return EXPECTED_GROUPS.flatten().associate { (_, id) ->
                val runtime = EdgeSystemSpec.runtime(result, id, countKey, statusKey)
                assertNotNull(runtime, "Bước $step: đủ trường kiểm trạng thái của $id")
                assertEquals(running, runtime.status, "Bước $step: $id đang chạy")
                id to runtime
            }
        }
        fun checkRows(step: Int) {
            val rows = services.groups().flatten()
            assertEquals(13, rows.size, "Bước $step: 13 dòng dịch vụ")
            assertTrue(rows.all { it.status == RUNNING }, "Bước $step: tất cả dòng Running")
        }
        openOverview()
        selectTab(Tab.SERVICES, 1)
        checkRows(1)
        val initial = snapshot(1)
        val missing = mutableListOf<String>()
        val targets = listOf(FACE_ID to FACE_CONTAINER) + EXPECTED_GROUPS.drop(1).flatten().filterNot { it.second == POSTGRES_ID }
        targets.forEachIndexed { index, (name, id) ->
            val step = index + 2
            val dialog = ConfirmDialogPage("$RESTART $name?")
            services.openRestartConfirmation(name)
            assertTrue(dialog.waitForOpen(), "Bước $step: hộp có đúng tiêu đề của $name")
            try {
                val lines = dialog.content()
                val prompt = "To confirm, type $id below"
                assertTrue(id in lines && prompt in lines, "Bước $step: mã và hướng dẫn $id")
                assertTrue(dialog.inputValue().isEmpty() && !dialog.actionEnabled(RESTART) &&
                    dialog.actionLooksDisabled(RESTART), "Bước $step: ô trống, nút mờ và vô hiệu")
                if (id == FACE_CONTAINER) {
                    assertTrue(AI_WARNING in lines && IMPACT !in lines, "Bước 2: cảnh báo AI không có IMPACT")
                    assertAiWarning(step)
                } else {
                    val impact = lines.indexOf(IMPACT)
                    assertTrue(impact > lines.indexOf(id) + 1 && lines.indexOf(prompt) > impact + 1,
                        "Bước $step: có cảnh báo và mô tả tác động của $name")
                    val warning = lines[impact - 1]
                    assertTrue(warning.isNotBlank() && lines.subList(impact + 1, lines.indexOf(prompt)).any { it.isNotBlank() },
                        "Bước $step: nội dung cảnh báo và tác động không trống")
                    val impactLines = lines.subList(impact + 1, lines.indexOf(prompt))
                    val key = "SF_EDGE_IMPACT_${id.uppercase()}"
                    val expected = EnvConfig.optional(key)
                    if (expected.isNullOrBlank()) missing.add(key)
                    else assertTrue(expected.split('|').map(String::trim) == impactLines, "Bước $step: tác động khớp $name")
                    assertRedWarning(warning, step)
                }
            } finally {
                dialog.cancel()
                assertTrue(edge.waitUntil { !dialog.isOpen() }, "Bước ${step + 1}: Cancel đóng hộp")
            }
        }
        checkRows(10)
        assertEquals(initial, snapshot(11), "Bước 11: cả 13 container giữ nguyên StartedAt và RestartCount")
        if (missing.isNotEmpty()) blocked(3, "Thiếu mô tả dev xác nhận, các dòng cách nhau bằng | trong $missing")
    }

    private fun assertAiWarning(step: Int) {
        val (background, border, _) = services.dialogWarningColors(AI_WARNING)
        assertTrue(background.isYellow || border.isYellow, "Bước $step: khung vàng")
    }

    private fun assertRedWarning(warning: String, step: Int) {
        val (background, border, color) = services.dialogWarningColors(warning)
        assertColor("#FEF2F2", background, "Bước $step: nền khung đỏ")
        assertColor(RED_BORDER, border, "Bước $step: viền khung đỏ")
        assertColor("#9F0712", color, "Bước $step: chữ khung đỏ")
    }

    private fun serviceDirectory(step: Int): List<EdgeSystemSpec.Service> {
        val result = EdgeSystemApiClient(tokenOf()).use { it.services() }
        assertEquals(200, result.status, "Bước $step: API danh sách dịch vụ trả 200")
        val directory = EdgeSystemSpec.services(result)
        assertNotNull(directory, "Bước $step: API trả đúng schema dịch vụ")
        return directory
    }

    companion object {
        private const val AI_WARNING = "Cameras will lose AI processing for about 30 seconds."
        private const val IMPACT = "IMPACT"
        private const val START_LABEL = "SF_EDGE_START_EN"
        private const val STOPPED_LABEL = "SF_EDGE_STOPPED_EN"
        private const val ALL_RUNNING = "13 running"
        /** docker restart chờ tiến trình cũ dừng tối đa 10 giây, nên theo dõi lâu hơn thế. */
        private const val NO_RESTART_WINDOW = 20_000L
        private val RESOURCES = listOf("CPU", "RAM", "GPU")
        private val DISKS = listOf(Metric.DEPLOYMENT, Metric.RAID)
        private const val MISMATCH = "Not matched — the action is enabled only when the container name matches exactly."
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
        private val START_VI = DateTimeFormatter.ofPattern("dd-MM-uuuu HH:mm").withZone(TimeText.VN_ZONE)
        private val DATABASE_CONFIRMATION = listOf(
            "System-wide interruption: event recording pauses and users may see errors for about 10–20 seconds.",
            IMPACT,
            "Pages may fail to load until the service is ready.",
            "AI events and FaceID access events during the interruption may not be recorded.",
            "New logins may be refused; existing sessions are retained.",
            "To confirm, type $POSTGRES_ID below",
        )
    }
}
