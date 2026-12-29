package com.nextrobotics.swinefarm.tests.installation

import com.nextrobotics.swinefarm.api.client.EventApiClient
import com.nextrobotics.swinefarm.api.client.UserApiClient
import com.nextrobotics.swinefarm.api.spec.EventResponseSpec
import com.nextrobotics.swinefarm.api.spec.ResponseSpec
import com.nextrobotics.swinefarm.api.spec.UserListSpec
import com.nextrobotics.swinefarm.core.base.ServerCheck
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.pages.camera.CameraManagementPage
import com.nextrobotics.swinefarm.pages.common.DashboardPage
import com.nextrobotics.swinefarm.pages.common.InstallationPage
import com.nextrobotics.swinefarm.pages.common.LoginPage
import com.nextrobotics.swinefarm.pages.common.NavBarPage
import com.nextrobotics.swinefarm.pages.events.EventDetailPage
import com.nextrobotics.swinefarm.pages.events.EventsPage
import com.nextrobotics.swinefarm.tests.support.InstallationCheckpoints
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import java.nio.file.Files
import java.nio.file.Path
import java.time.Duration
import java.time.Instant
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

class InstallationFarmTest : InstallationTest() {
    private data class EventFixture(
        val tile: CameraTile, val cameraId: String, val apiType: String, val uiType: String,
    )

    @Test
    @Tag("TCINS_008")
    @Tag("EdgeCase")
    @DisplayName("TCINS_008 Xác minh web, xử lý AI và lưu bằng chứng tại máy chủ biên vẫn chạy đủ khi mạng trại không có Internet.")
    fun TCINS_008() {
        val s = session(farm(1), 1)
        val checkpoints = checkpoints("TCINS_008", 1)
        val probe = parseOrigin(requireValue(INTERNET_PROBE, 1), INTERNET_PROBE)
        require(probe.scheme == "https" && probe.host == INTERNET_PROBE_HOST) { "Cần origin HTTPS của Google theo sheet" }
        val fixture = eventFixture(s.site, 5)
        val internet = s.browser.freshTab()
        val onlineProbe = internet.open(probe, documentOnly = true)
        if (onlineProbe.error != null || onlineProbe.status !in 200..399) {
            blocked(1, "cần đo đối chứng Google khi Internet còn hoạt động")
        }
        openLogin(s, 2, DashboardPage.PATH)
        val baseline = s.browser.loginAppearance()
        val outage = request(checkpoints, INTERNET_DOWN)
        val restoredAt: Instant?
        try {
            confirm(checkpoints, outage, 1)
            val offlineProbe = InstallationPage(openIsolatedTab()).open(probe, documentOnly = true)
            assertTrue(offlineProbe.status == null && offlineProbe.error in NETWORK_UNAVAILABLE) {
                "Bước 1: Chrome vẫn truy cập được Google hoặc gặp lỗi khác mất Internet"
            }
            val offline = FarmSession(s.site, s.origin, InstallationPage(openIsolatedTab()), s.credentials)
            val traffic = offline.browser.captureTraffic(s.origin)
            openLogin(offline, 2, DashboardPage.PATH)
            assertTrue(offline.browser.loginAppearance() == baseline && offline.login.formFitsCard() &&
                offline.login.credentialsFitViewport() && !offline.login.hasHorizontalScroll()) {
                "Bước 2: font, icon hoặc bố cục đăng nhập khác mốc còn Internet"
            }
            val started = submitToHome(offline, 3)
            dashboard(offline, 3, started, charts = true)
            val token = responseToken(apiLogin(offline, 4), 4)
            val online = onlineTiles(offline, token, fixture.tile, 4)
            cameraWall(offline, 4, knownOnline = fixture.tile, onlineTiles = online)
            // Yêu cầu quan sát loa, đèn phải tới phòng bảo vệ trước khi tạo event
            val alarm = request(checkpoints, ALARM, AlarmReport.NOTE)
            val occurred = confirm(checkpoints, request(checkpoints, EVENT_CREATED), 5)
            assertTrue(offline.browser.sameOrigin(s.origin) && traffic.scriptErrors == 0 &&
                traffic.consoleErrors == 0 && traffic.failedSameOrigin == 0) {
                "Bước 5: web ghi nhận lỗi lúc tạo event"
            }
            var rejected = ""
            offline.browser.waitUntil(ALARM_TIMEOUT) {
                AlarmReport.read(alarm) { text ->
                    if (text != rejected) log.warn("{}.confirmed sai dạng hoặc giờ ở tương lai, ghi lại theo hướng dẫn trong tệp ready", alarm.label)
                    rejected = text
                } != null
            }
            val report = AlarmReport.read(alarm) ?: blocked(6, "thiếu kết quả quan sát loa và đèn đúng dạng trong .confirmed")
            assertEquals(emptyList<String>(), report.failures(occurred),
                "Bước 6: loa phát và đèn sáng trong 5 giây sau event lúc ${timestamp(occurred)}")
            val early = report.early(occurred)
            if (early.isNotEmpty()) blocked(6, "$early có giờ bật trước giờ event, cần quan sát lại")
            val events = events(offline, 7)
            val row = matchingEvent(events, fixture, occurred, 7, firstOnly = true)
            verifyEvidence(offline, token, events, row, fixture, occurred)
            assertApiEvent(offline, token, row.id, fixture, occurred, 10)
        } finally {
            restoredAt = awaitRestoration(checkpoints, INTERNET_RESTORE)
        }
        if (restoredAt == null) blocked(10, "IT chưa xác nhận thời điểm khôi phục Internet")
    }

    @Test
    @Tag("TCINS_010")
    @Tag("HappyCase")
    @DisplayName("TCINS_010 Xác minh sau cài đặt, web của mỗi trại (URL riêng) có đủ camera của trại theo phạm vi (TC1 30, TC2 38), mỗi camera đúng edge device, gán đúng AI service và không có camera của trại kia.")
    fun TCINS_010() {
        farm(1)
        val tc1 = session(Site.TC1, 1)
        val tc2 = session(Site.TC2, 5, isolated = true)
        assertDistinctOrigins(tc1, tc2)
        val inventory1 = inventory(Site.TC1, 2)
        val inventory2 = inventory(Site.TC2, 8)
        // Bước 1–4: tổng số, từng dòng CP, từng tile và API trại 1
        auditFarm(tc1, inventory1, 1, 2, 3, 4, 1, 1)
        // Bước 5–10: mở trại 2, đăng nhập rồi đối chiếu cùng danh sách CP trại 2
        auditFarm(tc2, inventory2, 7, 8, 9, 10, 5, 6)
        val missing = listOf(WASH_SERVICE, ISOLATION_SERVICE).filter { EnvConfig.optional(it) == null }
        if (missing.isNotEmpty()) blocked(2, "thiếu ${missing.joinToString()}, mới kiểm được số AI service và các tên đã biết của hai trại")
    }

    @Test
    @Tag("TCINS_011")
    @Tag("RecoveryCase")
    @DisplayName("TCINS_011 · Edge TC1 dừng và phục hồi, TC2 vẫn chạy độc lập")
    fun TCINS_011() {
        farm(1)
        val tc1 = session(Site.TC1, 1)
        val tc2 = session(Site.TC2, 1, isolated = true)
        assertDistinctOrigins(tc1, tc2)
        val inventory1 = inventory(Site.TC1, 1)
        val inventory2 = inventory(Site.TC2, 1)
        val checkpoints = checkpoints("TCINS_011", 2)
        val fixture = eventFixture(Site.TC2, 6)
        val tc2Only = requireValue(TC2_ONLY_USER, 12)
        require(inventory2.cameras.any { it.tile() == fixture.tile }) { "Camera tạo event cần thuộc inventory TC2" }
        if ((inventory1.cameras + inventory2.cameras).any { it.hardwareDown }) {
            blocked(1, "IT cần xác nhận mọi camera sẵn sàng")
        }
        login(tc1, 1, 1)
        login(tc2, 1, 1)
        val token2 = responseToken(apiLogin(tc2, 1), 1)
        verifyUserPresence(tc2, token2, tc2Only, expected = true)
        tc2.menu.clickMenu(NavBarPage.CAMERA_MANAGEMENT_EN, 0, TEN_SECONDS)
        verifyManagement(tc2, inventory2, 1, 1)
        val stop = request(checkpoints, EDGE_DOWN)
        var restore: InstallationCheckpoints.Request? = null
        try {
            val stoppedAt = confirm(checkpoints, stop, 2)
            assertDocument(tc2.browser.refresh(TEN_SECONDS), 2)
            assertTrue(tc2.browser.at(tc2.origin, CameraManagementPage.PATH)) { "Bước 2: Camera Management TC2 không còn mở" }
            waitThreeMinutes(stoppedAt)
            val down = tc1.browser.refresh(60_000, documentOnly = true)
            assertTrue(down.status == null && down.error in NETWORK_UNAVAILABLE) {
                "Bước 3: Chrome không xác nhận được TC1 mất kết nối trong 60 giây"
            }
            assertDocument(tc2.browser.refresh(TEN_SECONDS), 4)
            verifyManagement(tc2, inventory2, 4, 4)
            cameraWall(tc2, 5, inventory2.tiles())
            val occurred = confirm(checkpoints, request(checkpoints, EVENT_CREATED), 6)
            val probe = tc2.browser.freshTab().open(tc2.origin.resolve(LoginPage.PATH))
            assertDocument(probe, 6)
            val events2 = events(tc2, 7)
            val row = matchingEvent(events2, fixture, occurred, 7)
            verifyCameras(tc2, token2, inventory2, inventory2.cameras.size, 8)
            assertApiEvent(tc2, token2, row.id, fixture, occurred, 9)

            restore = request(checkpoints, EDGE_RESTORE)
            waitThreeMinutes(confirm(checkpoints, restore, 10))
            ServerCheck.verify(testId, tc1.origin.toString())
            val started = System.nanoTime()
            val cameraUrl = tc1.origin.resolve(CameraManagementPage.PATH)
            assertDocument(tc1.browser.open(cameraUrl), 10)
            if (tc1.browser.at(tc1.origin, LoginPage.PATH)) {
                assertTrue(tc1.login.loginAndWait(tc1.credentials, remaining(started))) { "Bước 10: đăng nhập lại TC1 thất bại" }
                if (!tc1.browser.at(tc1.origin, CameraManagementPage.PATH)) {
                    tc1.menu.clickMenu(NavBarPage.CAMERA_MANAGEMENT_EN, 0, remaining(started))
                }
            }
            verifyManagement(tc1, inventory1, 10, 10, started)
            val wall = cameraWall(tc1, 11, inventory1.tiles())
            assertTrue(!wall.hasHorizontalScroll() && !tc1.layout.hasHorizontalOverflow()) {
                "Bước 11: Camera Wall TC1 tràn ngang"
            }
            val events1 = events(tc1, 12)
            val absent = events1.scanNewestRows { columns, candidate ->
                matches(eventColumns(columns, 12), candidate, fixture, occurred, 12)
            }
            assertTrue(absent == false) { "Bước 12: có event TC2 ở TC1 hoặc chưa duyệt đủ bảng" }

            val token1 = responseToken(apiLogin(tc1, 12), 12)
            verifyUserPresence(tc1, token1, tc2Only, expected = false)
            tc1.menu.clickMenu(NavBarPage.USER_MANAGEMENT_EN, 0, TEN_SECONDS)
            assertTrue(tc1.browser.waitUntil(TEN_SECONDS) {
                tc1.browser.at(tc1.origin, USERS_PATH) && tc1.layout.userIdentities().isNotEmpty()
            }) { "Bước 12: User Management TC1 chưa tải dữ liệu" }
            assertFalse(tc1.layout.userIdentities().any { (_, email) -> email.equals(tc2Only, true) }) {
                "Bước 12: trang User Management TC1 có email chỉ thuộc TC2"
            }
        } finally {
            if (restore == null) awaitRestoration(checkpoints, EDGE_RESTORE)
        }
    }

    private fun auditFarm(s: FarmSession, inventory: InstallationFixtures.Inventory, countStep: Int, rowStep: Int,
                          wallStep: Int, apiStep: Int, openStep: Int, submitStep: Int) {
        val services = InstallationFixtures.services(s.site.name, EnvConfig.optional(WASH_SERVICE), EnvConfig.optional(ISOLATION_SERVICE))
        login(s, openStep, submitStep)
        val started = System.nanoTime()
        s.menu.clickMenu(NavBarPage.CAMERA_MANAGEMENT_EN, 0, TEN_SECONDS)
        val total = verifyManagement(s, inventory, countStep, rowStep, started, services)
        val broken = inventory.cameras.filter { it.hardwareDown }
        log.info("{}: {} camera đã được IT xác nhận hỏng, miễn kiểm Online và phát hình", s.site, broken.size)
        broken.forEach { log.info("{}: camera CP {} đã xác nhận hỏng", s.site, it.cpCode) }
        checkFrames(s, inventory, broken.map { it.tile() }.toSet(), wallStep)
        val token = responseToken(apiLogin(s, apiStep), apiStep)
        verifyCameras(s, token, inventory, total, apiStep, services)
    }

    private fun checkFrames(s: FarmSession, inventory: InstallationFixtures.Inventory, broken: Set<CameraTile>, step: Int) {
        val site = s.site
        val active = inventory.cameras.filterNot { it.hardwareDown }.associate { it.cpCode to it.webId }
        if (active.isEmpty()) {
            cameraWall(s, step, inventory.tiles(), broken, measureFromMenu = false)
            return
        }
        val checkpoints = checkpoints("TCINS_010", step)
        val request = request(checkpoints, "frames-$site", listOf(
            "Đo khung hình đầu tiên của từng camera khi mở Camera Wall $site, đồng bộ giờ với máy test.",
            "Ghi vào frames-$site.frames mỗi dòng mã CP|webId|ID gửi|giờ gửi ISO UTC|ID hiện|giờ hiện ISO UTC.",
            "Ghi giờ hoàn tất ISO UTC vào .confirmed sau khi xuất xong.",
        ) + active.map { (code, id) -> "$code|$id" })
        cameraWall(s, step, inventory.tiles(), broken, measureFromMenu = false)
        val confirmed = confirm(checkpoints, request, step)
        val path = request.confirmed.resolveSibling("frames-$site.frames")
        val lines = try { Files.readAllLines(path) } catch (_: java.io.IOException) {
            blocked(step, "chưa đọc được tệp đo khung hình $site")
        }
        val delays = InstallationFixtures.frameDelays(lines, active, request.issued, confirmed)
            ?: blocked(step, "cần đủ từng camera của $site, đúng mã khung hình và mốc giờ trong lượt đo")
        val late = delays.filterValues { !InstallationFixtures.onTime(it) }.keys
        assertTrue(late.isEmpty(), "Bước $step: camera $site quá 10 giây từ lúc gửi đến lúc hiện hình: $late")
    }

    private fun inventory(site: Site, step: Int): InstallationFixtures.Inventory {
        val path = Path.of(requireValue(site.key("INVENTORY_JSON"), step))
        if (!Files.isRegularFile(path)) blocked(step, "thiếu file inventory CP/Edge/AI của $site")
        return InstallationFixtures.readInventory(path, site.name)
    }

    private fun verifyManagement(s: FarmSession, inventory: InstallationFixtures.Inventory, countStep: Int, rowStep: Int,
                                 started: Long = System.nanoTime(), services: Map<String, List<String?>>? = null): Int {
        val cameras = s.browser.onSameTab(::CameraManagementPage)
        val expected = inventory.cameras
        assertTrue(cameras.waitUntil(remaining(started)) {
            s.browser.at(s.origin, CameraManagementPage.PATH) &&
                cameras.total() == expected.size && cameras.visibleRowIds().size == expected.size
        } && remaining(started) > 1 && !cameras.hasErrorMessage()) { "Bước $countStep: Total Cameras hoặc số dòng của ${s.site} không đủ" }
        assertEquals(expected.map { it.webId }.toSet(), cameras.visibleRowIds().toSet(),
            "Bước $rowStep: mã camera Camera Management lệch danh sách CP của ${s.site}")
        for (entry in expected) {
            val row = cameras.rowDetails(entry.webId)
            assertNotNull(row, "Bước $rowStep: không đọc được dòng camera")
            val edge = cameras.cameraCell(entry.webId, CameraManagementPage.Column.EDGE)
            val status = cameras.rowStatus(entry.webId)?.label
            assertTrue(row.id == entry.webId && row.name == entry.name && row.zone == entry.zone &&
                sameAddress(row.address, entry.ip) && edge == inventory.edge && (entry.hardwareDown || status == ONLINE)) {
                "Bước $rowStep: camera, IP, Zone, Edge hoặc trạng thái sai ở mã CP ${entry.cpCode}"
            }
            if (services != null) {
                assertTrue(cameras.cameraCell(entry.webId, CameraManagementPage.Column.AI)?.lines()?.none { it.trim() == NO_AI } == true) {
                    "Bước $rowStep: mã CP ${entry.cpCode} đã gán AI nhưng còn nhãn $NO_AI"
                }
                val labels = cameras.aiBadges(entry.webId).map { it.label }
                assertTrue(InstallationFixtures.sameServices(services.getValue(entry.cpCode), labels)) {
                    "Bước $rowStep: gán AI ở mã CP ${entry.cpCode} cần ${services.getValue(entry.cpCode)}, đang là $labels"
                }
            }
        }
        val observed = cameras.total()
        assertNotNull(observed, "Bước $countStep: thiếu Total Cameras")
        return observed
    }

    private fun verifyCameras(s: FarmSession, token: String, inventory: InstallationFixtures.Inventory, total: Int, step: Int,
                              services: Map<String, List<String?>>? = null) {
        val cameras = cameraApi(s, token, step, strictItems = true)
        assertEquals(total, cameras.size, "Bước $step: số items API lệch Total Cameras")
        val expected = inventory.cameras.associateBy { it.webId }
        assertEquals(expected.keys, cameras.map { it.cameraId }.toSet(), "Bước $step: cameraId API lệch trại")
        for (camera in cameras) {
            val cameraId = camera.cameraId
            assertNotNull(cameraId, "Bước $step: thiếu cameraId")
            val entry = expected.getValue(cameraId)
            assertTrue(camera.name == entry.name && camera.zone == entry.zone &&
                (entry.hardwareDown || camera.cameraStatus == "online")) {
                "Bước $step: dữ liệu camera API sai ở mã CP ${entry.cpCode}"
            }
            if (services != null) {
                assertTrue(camera.ip == entry.ip && camera.edgeDevice == inventory.edge &&
                    InstallationFixtures.sameServices(services.getValue(entry.cpCode), camera.aiModels.orEmpty()) &&
                    PROVISIONING_FIELDS.all(camera::hasField)) {
                    "Bước $step: schema, IP, Edge hoặc AI sai ở mã CP ${entry.cpCode}"
                }
            }
        }
    }

    private fun events(s: FarmSession, step: Int): EventsPage {
        s.menu.clickMenu(NavBarPage.EVENTS_MENU_EN, 0, TEN_SECONDS)
        val events = s.browser.onSameTab(::EventsPage)
        assertTrue(events.waitForPath(EventsPage.PATH, TEN_SECONDS) && events.isTableVisible()) {
            "Bước $step: AI Events không tải bảng"
        }
        assertTrue(events.chooseMostRecent()) { "Bước $step: bảng sự kiện chưa chọn sắp xếp mới nhất" }
        return events
    }

    private fun eventFixture(site: Site, step: Int): EventFixture = EventFixture(
        CameraTile(requireValue(site.key("EVENT_CAMERA_NAME"), step), requireValue(site.key("EVENT_CAMERA_ZONE"), step)),
        requireValue(site.key("EVENT_CAMERA_ID"), step), requireValue(site.key("EVENT_API_TYPE"), step),
        requireValue(site.key("EVENT_UI_TYPE"), step),
    )

    private fun matchingEvent(events: EventsPage, fixture: EventFixture, occurred: Instant, step: Int,
                              firstOnly: Boolean = false): EventsPage.Row {
        var result: EventsPage.Row? = null
        events.waitUntil(TEN_SECONDS) {
            val rows = events.rows()
            if (rows.isEmpty()) return@waitUntil false
            val columns = eventColumns(events.columns(), step)
            result = (if (firstOnly) rows.take(1) else rows).singleOrNull { matches(columns, it, fixture, occurred, step) }
            result != null
        }
        val observed = result
        assertNotNull(observed, "Bước $step: không tìm được đúng event trong cửa sổ ±1 phút")
        return observed
    }

    private fun eventColumns(headers: List<String>, step: Int): Map<String, Int> {
        val columns = headers.map { it.trim().lowercase() }
        return EVENT_COLUMNS.associateWith { name ->
            val column = columns.withIndex().singleOrNull { it.value == name }
            assertNotNull(column, "Bước $step: bảng AI Events thiếu cột $name hoặc có cột trùng")
            column.index
        }
    }

    private fun matches(columns: Map<String, Int>, row: EventsPage.Row, fixture: EventFixture, occurred: Instant,
                        step: Int): Boolean {
        fun cell(name: String): String {
            val value = row.values.getOrNull(columns.getValue(name))
            assertNotNull(value, "Bước $step: thiếu ô dữ liệu event")
            return value
        }
        if (fixture.tile.name !in cell("camera").lines().map(String::trim) ||
            cell("zone") != fixture.tile.zone || cell("event type") != fixture.uiType) return false
        val time = InstallationFixtures.uiTime(cell("time"))
        assertNotNull(time, "Bước $step: không đọc được giờ của event cùng camera, Zone và loại")
        return InstallationFixtures.near(time, occurred)
    }

    private fun verifyEvidence(s: FarmSession, token: String, events: EventsPage, row: EventsPage.Row, fixture: EventFixture, occurred: Instant) {
        assertTrue(events.viewById(row.id)) { "Bước 8: dòng event đã đổi trước khi mở bằng chứng" }
        val detail = events.onSameTab(::EventDetailPage)
        assertEquals(row.id, detail.waitForDetail(TEN_SECONDS), "Bước 8: chi tiết đang mở sai event")
        assertTrue(detail.waitForContent(TEN_SECONDS) && detail.evidenceVisible()) { "Bước 8: thiếu khung bằng chứng" }
        val information = detail.details()
        assertNotNull(information, "Bước 8: thiếu thông tin event")
        assertTrue(information.camera == fixture.tile.name &&
            InstallationFixtures.near(InstallationFixtures.uiTime(information.detectedAt), occurred)) {
            "Bước 8: camera hoặc thời điểm trên trang chi tiết không khớp"
        }
        val result = EventApiClient(token, s.origin.toString()).use { it.byId(row.id) }
        assertEquals(200, result.status, "Bước 8: GET chi tiết event")
        val data = EventResponseSpec.event(result)
        assertNotNull(data, "Bước 8: thiếu chi tiết event")
        fun field(key: String) = EnvConfig.optional(key) ?: blocked(8, "thiếu $key")
        val media = EventResponseSpec.evidence(data, row.id, field("SF_TCEVT_IMAGE_FIELD"), field("SF_TCEVT_EVIDENCE_FIELD"))
        assertNotNull(media, "Bước 8: sai ID hoặc thiếu trường ảnh, clip trong API")
        assertTrue(detail.waitForEvidence(media.photo, media.clip, TEN_SECONDS),
            "Bước 9: thiếu bằng chứng, ảnh không tải được hoặc thiếu nút phát")
        if (!media.clip && !detail.hasClip()) return
        assertTrue(detail.playAvailable()) { "Bước 9: thiếu nút phát video bằng chứng" }
        detail.play()
        var first: Double? = null
        assertTrue(detail.waitUntil(TEN_SECONDS) {
            val time = detail.evidencePlaybackPosition() ?: return@waitUntil false
            val prior = first
            if (prior == null) first = time
            prior != null && time > prior
        }) { "Bước 9: video bằng chứng không giải mã và tiến thời gian" }
        assertTrue(detail.videoTimestamp()?.let { InstallationFixtures.near(InstallationFixtures.uiTime(it), occurred) } == true) {
            "Bước 9: thời gian video bằng chứng không khớp event"
        }
    }

    private fun assertApiEvent(s: FarmSession, token: String, id: String, fixture: EventFixture, occurred: Instant, step: Int) {
        val response = EventApiClient(token, s.origin.toString()).use { it.list(50) }
        assertEquals(200, response.status, "Bước $step: GET /api/events?limit=50")
        val items = ResponseSpec.rootItems(response.json)
        assertNotNull(items, "Bước $step: schema danh sách event chưa khớp")
        val event = items.singleOrNull { EventResponseSpec.id(it) == id }
        assertNotNull(event, "Bước $step: API thiếu event đã thấy trên UI")
        assertTrue(EventResponseSpec.camera(event) == fixture.cameraId && EventResponseSpec.type(event) == fixture.apiType &&
            EventResponseSpec.zone(event) == fixture.tile.zone && InstallationFixtures.near(EventResponseSpec.time(event), occurred)) {
            "Bước $step: event API sai camera, loại, Zone hoặc thời điểm"
        }
    }

    private fun verifyUserPresence(s: FarmSession, token: String, email: String, expected: Boolean) {
        val response = UserApiClient(token, s.origin.toString()).use { it.list() }
        assertEquals(200, response.status, "Bước 12: GET /api/users")
        val directory = UserListSpec.directory(response)
        assertNotNull(directory, "Bước 12: schema danh sách người dùng")
        assertTrue(directory.isComplete && directory.accounts.any { it.email.equals(email, true) } == expected) {
            "Bước 12: fixture người dùng TC2 hoặc đối chiếu dữ liệu hai trại sai"
        }
    }

    private fun assertDistinctOrigins(first: FarmSession, second: FarmSession) {
        val firstPort = first.origin.port.takeIf { it >= 0 } ?: 443
        val secondPort = second.origin.port.takeIf { it >= 0 } ?: 443
        require(!first.origin.host.equals(second.origin.host, true) || firstPort != secondPort) { "Cần hai origin trại riêng" }
    }

    private fun checkpoints(tc: String, step: Int): InstallationCheckpoints {
        val dir = Path.of(requireValue(CHECKPOINTS_DIR, step))
        if (!Files.isDirectory(dir)) blocked(step, "cần thư mục phối hợp Dev/IT đang tồn tại")
        return InstallationCheckpoints(dir, tc)
    }

    private fun request(checkpoints: InstallationCheckpoints, label: String,
                        details: List<String> = emptyList()): InstallationCheckpoints.Request =
        checkpoints.request(label, details).also { log.info("{} · chờ xác nhận thao tác tại {}", timestamp(), it.label) }

    private fun confirm(checkpoints: InstallationCheckpoints, request: InstallationCheckpoints.Request, step: Int): Instant {
        val instant = checkpoints.await(request) ?: blocked(step, "thiếu giờ xác nhận Dev/IT hoặc QA trong .confirmed")
        log.info("Bước {}: đã nhận mốc xác nhận {}", step, timestamp(instant))
        return instant
    }

    private fun awaitRestoration(checkpoints: InstallationCheckpoints, label: String): Instant? {
        val requested = request(checkpoints, label)
        val restored = checkpoints.await(requested)
        if (restored == null) log.warn("{}: Dev/IT chưa xác nhận phục hồi", label)
        else log.info("{} · xác nhận phục hồi {}", label, timestamp(restored))
        return restored
    }

    private fun waitThreeMinutes(from: Instant) {
        val remaining = Duration.between(Instant.now(), from.plus(Duration.ofMinutes(3)))
        if (!remaining.isNegative) CountDownLatch(1).await(remaining.toNanos(), TimeUnit.NANOSECONDS)
    }

    private fun sameAddress(actual: String?, ip: String): Boolean =
        actual == ip || actual?.removePrefix("$ip:")?.toIntOrNull() != null && actual.startsWith("$ip:") ||
            actual?.removePrefix("[$ip]:")?.toIntOrNull() != null && actual.startsWith("[$ip]:")

    private fun InstallationFixtures.Camera.tile() = CameraTile(name, zone)
    private fun InstallationFixtures.Inventory.tiles() = cameras.map { it.tile() }.toSet()

    companion object {
        private const val INTERNET_PROBE = "SF_TCINS_INTERNET_PROBE"
        private const val INTERNET_PROBE_HOST = "www.google.com"
        private const val CHECKPOINTS_DIR = "SF_TCINS_CHECKPOINTS_DIR"
        private const val TC2_ONLY_USER = "SF_TCINS_TC2_ONLY_USER"
        private const val INTERNET_DOWN = "internet-down"
        private const val INTERNET_RESTORE = "internet-restore"
        private const val EVENT_CREATED = "event-created"
        private const val ALARM = "alarm-observed"
        private const val ALARM_TIMEOUT = 600_000.0
        private const val WASH_SERVICE = "SF_TCINS_WASH_SERVICE"
        private const val ISOLATION_SERVICE = "SF_TCINS_ISOLATION_SERVICE"
        private const val EDGE_DOWN = "edge-tc1-down"
        private const val EDGE_RESTORE = "edge-tc1-restore"
        private val EVENT_COLUMNS = setOf("camera", "zone", "event type", "time")
        private const val ONLINE = "Online"
        private const val NO_AI = "No AI"
        private val PROVISIONING_FIELDS = setOf("port", "vendor", "protocol", "authStatus", "cameraStatus", "pipelines")
    }
}
