package com.nextrobotics.swinefarm.tests.installation

import com.nextrobotics.swinefarm.api.client.CameraApiClient
import com.nextrobotics.swinefarm.api.client.EventApiClient
import com.nextrobotics.swinefarm.api.spec.CameraRecordingSpec
import com.nextrobotics.swinefarm.api.spec.EventResponseSpec
import com.nextrobotics.swinefarm.core.utils.TimeText.VN_ZONE
import com.nextrobotics.swinefarm.pages.camera.CameraManagementPage
import com.nextrobotics.swinefarm.pages.camera.CameraPlaybackPage
import com.nextrobotics.swinefarm.pages.common.DashboardPage
import com.nextrobotics.swinefarm.pages.common.EdgeDevicesPage
import com.nextrobotics.swinefarm.pages.common.InstallationPage
import com.nextrobotics.swinefarm.pages.common.LoginPage
import com.nextrobotics.swinefarm.pages.common.NavBarPage
import com.nextrobotics.swinefarm.pages.events.EventDetailPage
import com.nextrobotics.swinefarm.pages.events.EventsPage
import com.nextrobotics.swinefarm.pages.user.UserManagementPage
import com.nextrobotics.swinefarm.tests.support.HandoverEvidence
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import java.nio.file.Files
import java.nio.file.Path
import java.time.Duration
import java.time.Instant

@Tag("manual")
class InstallationAcceptanceTest : InstallationTest() {
    private data class OutageEvent(val id: String, val camera: String, val at: Instant, val type: String, val severity: String)

    @Test
    @Tag("TCINS_012") @Tag("E2ECase")
    @DisplayName("TCINS_012 Hai trại duy trì dịch vụ và ghi hình qua một giờ mất Internet")
    fun TCINS_012() {
        val evidence = HandoverEvidence.open(testId)
        for (site in PRODUCTION) {
            val prefix = site.name
            val outageStart = evidence.moment(1, "$prefix.internetDown")
            val outageEnd = evidence.moment(11, "$prefix.internetUp")
            evidence.check(11, "$prefix.outageLength", Duration.between(outageStart, outageEnd) == Duration.ofHours(1))
            evidence.equal(1, "$prefix.publicBeforeRestore", "connection-error")
            evidence.check(2, "$prefix.liveWithinMs", evidence.number(2, "$prefix.liveWithinMs") in 0..10_000)

            val observed = OUTAGE_SERVICES.map { service ->
                val key = "$prefix.$service"
                val time = evidence.moment(3, "$key.observedAt")
                evidence.check(3, "$key.observedAt", time in outageStart..outageEnd)
                val severity = evidence.text(3, "$key.severity")
                if (service != "pigCounting") evidence.check(3, "$key.severity", severity in AI_SEVERITIES)
                OutageEvent(evidence.text(3, "$key.eventId"), evidence.text(3, "$key.cameraId"), time,
                    evidence.text(3, "$key.eventType"), severity)
            }
            evidence.check(3, "$prefix.eventIds", observed.map { it.id }.distinct().size == 5 && observed.map { it.type }.distinct().size == 5)
            val firstAlarm = observed.dropLast(1).filter { it.severity in HIGH_SEVERITIES }.minByOrNull { it.at }
            assertNotNull(firstAlarm, "Bước 4: có ít nhất một event Critical hoặc High từ bốn dịch vụ")
            evidence.equal(4, "$prefix.guard.eventId", firstAlarm.id)
            evidence.check(4, "$prefix.guard.triggered", evidence.moment(4, "$prefix.guard.triggered") == firstAlarm.at)
            checkAlarm(evidence, "$prefix.guard", 4)
            val batch = evidence.text(5, "$prefix.batch")
            evidence.check(5, "$prefix.batch", batch.matches(Regex("INS[0-9]{14}")))
            evidence.equal(5, "$prefix.expectedCount", "5")
            evidence.equal(5, "$prefix.aiCount", "0")
            evidence.equal(5, "$prefix.direction", "Inbound")
            evidence.equal(5, "$prefix.sessionState", "Discrepancy")
            evidence.equal(6, "$prefix.formBatch", batch)
            evidence.equal(6, "$prefix.formDriver", "Trần Văn Bình")
            evidence.equal(6, "$prefix.formPlate", "60C-12345")
            evidence.equal(6, "$prefix.formSignatures", "2")
            evidence.yes(6, "$prefix.pdfReadable")
            val plate = "60C-9" + batch.takeLast(4)
            evidence.equal(7, "$prefix.vehiclePlate", plate)
            evidence.equal(7, "$prefix.vehicleType", "Truck")
            evidence.equal(7, "$prefix.vehicleVendor", "An Phát")
            evidence.equal(7, "$prefix.vehicleRegistered", "Active")
            evidence.equal(12, "$prefix.vehicleCleaned", "Disabled")
            evidence.no(8, "$prefix.guard.lampAfterViewing")
            evidence.check(10, "$prefix.playbackMs", evidence.number(10, "$prefix.playbackMs") in 0..10_000)
            evidence.equal(11, "$prefix.publicAfterRestore", "200")

            val farm = manualSite(site, 8)
            val token = farm.login.storedSessionToken()
            assertNotNull(token, "Bước 8: có phiên System Admin của trại")
            val list = events(farm, token, 9)
            val page = farm.browser.onSameTab(::EventsPage)
            val detail = farm.browser.onSameTab(::EventDetailPage)
            for ((id, camera, time, type, severity) in observed) {
                val row = list.singleOrNull { EventResponseSpec.id(it) == id }
                assertNotNull(row, "Bước 9: xuất hiện đúng một lần mỗi event của lượt ngắt mạng")
                val actualTime = EventResponseSpec.time(row)
                assertTrue(EventResponseSpec.camera(row) == camera && EventResponseSpec.type(row) == type &&
                    EventResponseSpec.severity(row) == severity && actualTime != null &&
                    Duration.between(time, actualTime).abs() <= Duration.ofMinutes(1),
                    "Bước 9: dữ liệu đúng camera và thời điểm lệch không quá 1 phút")
                farm.menu.clickMenu(NavBarPage.EVENTS_MENU_EN)
                assertTrue(page.chooseAllTime() && page.scanNewestRows { _, item -> item.id == id } == true &&
                    page.clickViewById(id) && detail.waitForDetail(TEN_SECONDS) == id, "Bước 8: mở lại đúng event qua icon xem bằng chứng")
                assertTrue(detail.waitForPlayableEvidence(TEN_SECONDS),
                    "Bước 8: có ảnh giải mã được hoặc clip bằng chứng")
            }
            farm.menu.clickMenu(PLAYBACK_MENU)
            val playback = farm.browser.onSameTab(::CameraPlaybackPage)
            assertTrue(playback.waitForHeading() && playback.blocks().let { it.camera != null && it.timeline != null }, "Bước 12: mở dòng thời gian Camera Playback")
            val cameraIds = evidence.list(12, "$prefix.recordingCameras")
            evidence.check(12, "$prefix.recordingCameras", cameraIds.size == 2 && cameraIds.distinct().size == 2)
            CameraApiClient(token, farm.origin.toString()).use { api ->
                val firstDay = outageStart.atZone(VN_ZONE).toLocalDate()
                val lastDay = outageEnd.atZone(VN_ZONE).toLocalDate()
                for (camera in cameraIds) for (day in setOf(firstDay, lastDay)) {
                    val start = maxOf(day.atStartOfDay(VN_ZONE).toInstant(), outageStart)
                    val end = minOf(day.plusDays(1).atStartOfDay(VN_ZONE).toInstant(), outageEnd)
                    if (start >= end) continue
                    val result = api.recordings(camera, day)
                    assertEquals(200, result.status, "Bước 12: đọc được khoảng ghi của camera")
                    val coverage = CameraRecordingSpec.coverage(result)
                    assertNotNull(coverage, "Bước 12: API có khoảng giờ bắt đầu và kết thúc")
                    assertTrue(coverage.covers(start, end), "Bước 12: không có khoảng thiếu bản ghi trong giờ mất Internet")
                }
            }
        }
    }

    @Test
    @Tag("TCINS_013") @Tag("SecurityPermissionCase")
    @DisplayName("TCINS_013 Web và API của trại chỉ mở được từ mạng LAN")
    fun TCINS_013() {
        val farm = farm(1)
        val evidence = HandoverEvidence.open(testId)
        evidence.equal(1, "site", farm.name)
        val web = origin(farm, 1)
        val browser = InstallationPage()
        assertDocument(browser.open(web.resolve(LoginPage.PATH)), 1)
        assertLoginForm(browser.onSameTab(::LoginPage), 1)
        val workstation = evidence.text(2, "external.machine")
        assertTrue(workstation != evidence.text(1, "lan.machine"), "Bước 2: đối chứng dùng đúng hai máy")
        evidence.equal(2, "external.internetStatus", "200")
        evidence.equal(3, "external.web", "connection-error")
        evidence.no(3, "external.loginShown")
        evidence.equal(4, "external.public", "connection-error")
        evidence.no(4, "external.publicLoginShown")
        evidence.equal(5, "external.api", "no-http-response")
        evidence.equal(6, "joined.machine", workstation)
        evidence.yes(6, "joined.loginShown")
        evidence.check(6, "joined.time", evidence.moment(6, "joined.time") > evidence.moment(5, "external.time"))
    }

    @Test
    @Tag("TCINS_014") @Tag("E2ECase")
    @DisplayName("TCINS_014 Mỗi trại có đủ ba bộ loa đèn và chỉ báo đúng vị trí")
    fun TCINS_014() {
        val evidence = HandoverEvidence.open(testId)
        for ((site, positions) in PRODUCTION.zip(ALARM_LOCATIONS)) {
            val prefix = site.name
            evidence.check(1, "$prefix.locations", evidence.list(1, "$prefix.locations") == positions)
            evidence.check(1, "$prefix.inventory", evidence.list(1, "$prefix.inventory") == positions)
            evidence.no(1, "$prefix.guard.initialOn", "$prefix.disinfection.initialOn", "$prefix.gate.initialOn")
            for (location in listOf("disinfection", "gate")) {
                val key = "$prefix.$location"
                evidence.equal(2, "$key.configuredMinutes", "1")
                evidence.equal(10, "$key.restoredMinutes", evidence.text(2, "$key.originalMinutes"))
            }
            for ((index, alarm) in ALARMS.withIndex()) {
                val step = 3 + index * 2
                checkAlarm(evidence, "$prefix.$alarm", step)
                for (other in ALARMS - alarm) evidence.no(step, "$prefix.$alarm.${other}Siren", "$prefix.$alarm.${other}Lamp")
                evidence.no(step + 1, "$prefix.$alarm.lampAfterOpening")
            }

            val farm = manualSite(site, 4)
            val criticalId = evidence.text(4, "$prefix.guard.eventId")
            val detail = farm.browser.onSameTab(::EventDetailPage)
            farm.menu.clickMenu(NavBarPage.EVENTS_MENU_EN)
            val page = farm.browser.onSameTab(::EventsPage)
            assertTrue(page.chooseAllTime() && page.scanNewestRows { _, item -> item.id == criticalId } == true &&
                page.clickViewById(criticalId) && detail.waitForDetail(TEN_SECONDS) == criticalId,
                "Bước 4: mở chi tiết event người lạ theo mã đã ghi nhận")
            assertEquals("Critical", detail.details()?.severity, "Bước 4: chi tiết event người lạ mức Critical")
            val token = farm.login.storedSessionToken()
            assertNotNull(token, "Bước 9: có phiên System Admin của trại")
            val response = events(farm, token, 9)
            val stranger = response.singleOrNull { EventResponseSpec.id(it) == criticalId }
            assertTrue(stranger?.let(EventResponseSpec::severity) == "Critical", "Bước 9: API có đúng event Critical người lạ")
            val plate = evidence.text(5, "$prefix.vehiclePlate")
            for (place in listOf("disinfection", "gate")) {
                val at = evidence.moment(5, "$prefix.$place.finishedAt")
                val arrived = evidence.moment(5, "$prefix.$place.enteredAt")
                evidence.check(5, "$prefix.$place.finishedAt", Duration.between(arrived, at) >= Duration.ofMinutes(1))
                val camera = evidence.text(5, "$prefix.$place.cameraId")
                assertTrue(response.none { row ->
                    EventResponseSpec.title(row)?.contains(plate, ignoreCase = true) == true &&
                        EventResponseSpec.camera(row) == camera &&
                        EventResponseSpec.time(row)?.let { Duration.between(it, at).abs() <= Duration.ofMinutes(1) } == true &&
                        EventResponseSpec.severity(row) in setOf("Critical", "High")
                }, "Bước 9: không có event High hoặc Critical của xe hoàn tất cách ly")
            }
        }
    }

    @Test
    @Tag("TCINS_015") @Tag("AccuracyAcceptanceCase")
    @DisplayName("TCINS_015 Hồ sơ bàn giao và hai System Admin khớp hệ thống đã lắp tại hai trại")
    fun TCINS_015() {
        val evidence = HandoverEvidence.open(testId)
        evidence.equal(1, "training.signatures", "2")
        evidence.moment(1, "training.date")
        evidence.check(1, "training.groups", evidence.list(1, "training.groups").toSet() == TRAINING_ROLES)
        evidence.check(2, "manual.groups", evidence.list(2, "manual.groups").toSet() == TRAINING_ROLES - "CNTT CP")
        evidence.check(3, "technical.documents", evidence.list(3, "technical.documents").toSet() == HANDOVER_DOCS)
        for ((step, documents) in listOf(1 to setOf("training"), 2 to setOf("manual"), 3 to HANDOVER_DOCS,
            9 to setOf("installationGuide", "operatingSource"))) {
            for (document in documents) {
                assertTrue(HandoverEvidence.readReport(evidence, step, "$document.readableRef").isNotBlank(),
                    "Bước $step: đọc được tệp hoặc bản trích của $document")
            }
        }

        for (site in PRODUCTION) {
            val farm = manualSite(site, 4)
            val key = site.key("INVENTORY_JSON")
            val path = Path.of(requireValue(key, 4))
            if (!Files.isRegularFile(path)) blocked(4, "chưa có danh sách cấu hình thiết bị $key")
            val inventory = InstallationFixtures.readInventory(path, site.name)
            val expected = inventory.cameras.associateBy { it.webId }
            farm.menu.clickMenu(NavBarPage.CAMERA_MANAGEMENT_EN)
            val management = farm.browser.onSameTab(::CameraManagementPage)
            assertTrue(management.waitUntil {
                management.total() == expected.size && management.visibleRowIds().toSet() == expected.keys
            }, "Bước 4: số và mã camera UI đúng danh sách cấu hình")
            for ((id, item) in expected) {
                val row = management.rowDetails(id)
                assertNotNull(row, "Bước 4: đọc đủ dòng camera")
                assertTrue(row.address?.substringBefore(':') == item.ip, "Bước 4: địa chỉ camera khớp hồ sơ bàn giao")
            }
            farm.menu.clickMenu(EDGE_MENU)
            val edge = farm.browser.onSameTab(::EdgeDevicesPage)
            assertTrue(edge.waitUntil { edge.overviewDataVisible() && edge.infoValues().isNotEmpty() }, "Bước 4: Edge Devices có thông tin")
            val documentedEdge = evidence.list(4, "${site.name}.edgeIdentities")
            assertTrue(edge.infoValues().containsAll(documentedEdge) && documentedEdge.isNotEmpty(),
                "Bước 4: thông tin Edge trùng danh sách sau lắp đặt")
            evidence.check(4, "${site.name}.diagramCameras", evidence.list(4, "${site.name}.diagramCameras").toSet() == expected.keys)
            evidence.check(4, "${site.name}.diagramEdge", evidence.list(4, "${site.name}.diagramEdge").toSet() == documentedEdge.toSet())

            val expectedAdmins = evidence.list(5, "${site.name}.admins")
            evidence.check(5, "${site.name}.admins", expectedAdmins.size == 2 && expectedAdmins.distinct().size == 2)
            farm.menu.clickMenu(NavBarPage.USER_MANAGEMENT_EN)
            val users = farm.browser.onSameTab(::UserManagementPage)
            assertTrue(users.waitUntil { users.showsUserData() && users.rows().isNotEmpty() }, "Bước 6: User Management có dữ liệu")
            users.selectFilter(UserManagementPage.Filter.GROUP, ADMIN)
            assertTrue(users.waitUntil { users.rows().size == 2 && users.rows().all { it.group == ADMIN } },
                "Bước 6: lọc đúng hai System Admin")
            val accounts = users.rows().associateBy { it.email }
            assertTrue(accounts.keys == expectedAdmins.toSet(), "Bước 6: hai tài khoản khớp danh sách bàn giao")
            for ((index, email) in expectedAdmins.withIndex()) {
                farm.menu.logout()
                assertTrue(farm.login.waitForPath(LoginPage.PATH), "Bước 7: phiên cũ đã đăng xuất")
                waitAdmin(farm, 7, "người giữ tài khoản thứ ${index + 1} tự xác thực")
                val token = farm.login.storedSessionToken()
                assertNotNull(token, "Bước 7: có phiên được xác thực")
                val card = farm.menu.accountCard()
                assertTrue(card.fullName == accounts.getValue(email).name && card.role == ADMIN,
                    "Bước 7: thẻ đúng chủ tài khoản và nhóm System Admin")
                farm.menu.clickMenu(NavBarPage.USER_MANAGEMENT_EN)
                assertTrue(users.waitUntil { users.rows().any { it.email == email && it.ownLabel != null } },
                    "Bước 7: User Management nhận ra đúng dòng tài khoản đang đăng nhập")
            }
        }
        evidence.check(9, "transfer.items", evidence.list(9, "transfer.items").toSet() == setOf("installationGuide", "operatingSource"))
    }

    private fun manualSite(site: Site, step: Int): FarmSession {
        val farm = session(site, step, isolated = true)
        openLogin(farm, step)
        waitAdmin(farm, step, "người giữ tài khoản tự đăng nhập")
        return farm
    }

    private fun waitAdmin(farm: FarmSession, step: Int, instruction: String) {
        farm.login.setViewport(1440, 900)
        farm.login.activateTab()
        log.info("Bước {} · {}: {} và hoàn tất MFA trong trình duyệt.", step, farm.site, instruction)
        if (!farm.login.waitUntil(180_000) {
            farm.browser.at(farm.origin, DashboardPage.PATH) && farm.menu.accountCard().role == ADMIN &&
                farm.login.hasNonBlankStoredToken()
        }) blocked(step, "chưa có phiên System Admin của ${farm.site}")
    }

    private fun events(farm: FarmSession, token: String, step: Int): List<com.google.gson.JsonObject> {
        val response = EventApiClient(token, farm.origin.toString()).use { it.list(50) }
        assertEquals(200, response.status, "Bước $step: GET /api/events?limit=50 của trại trả 200")
        return EventResponseSpec.items(response)
    }

    private companion object {
        val PRODUCTION = listOf(Site.TC1, Site.TC2)
        val OUTAGE_SERVICES = listOf("faceId", "faceMonitoring", "vehicle", "ppe", "pigCounting")
        val HIGH_SEVERITIES = setOf("Critical", "High")
        val AI_SEVERITIES = HIGH_SEVERITIES + "Medium"
        val ALARMS = listOf("guard", "disinfection", "gate")
        val ALARM_LOCATIONS = listOf(
            listOf("phòng bảo vệ", "TST 100M", "Cổng trại - trạm cân"),
            listOf("phòng bảo vệ", "Trạm sát trùng xe ngoài trại", "Cổng chính"),
        )
        val TRAINING_ROLES = setOf("System Admin", "Farm Manager", "Pigpro", "Operator", "CNTT CP")
        val HANDOVER_DOCS = setOf("diagram", "operations", "troubleshooting", "deviceConfiguration", "systemAccounts")
        const val ADMIN = "System Admin"
        const val PLAYBACK_MENU = "Camera Playback"
        const val EDGE_MENU = "Edge Devices"
    }
}

internal fun checkAlarm(evidence: HandoverEvidence, key: String, step: Int) {
    val triggered = evidence.moment(step, "$key.triggered")
    val siren = evidence.moment(step, "$key.sirenOn")
    val lamp = evidence.moment(step, "$key.lampOn")
    val stopped = evidence.moment(step, "$key.sirenOff")
    evidence.check(step, "$key.sirenOn", Duration.between(triggered, siren) in Duration.ZERO..Duration.ofSeconds(5))
    evidence.check(step, "$key.lampOn", Duration.between(triggered, lamp) in Duration.ZERO..Duration.ofSeconds(5))
    evidence.check(step, "$key.sirenOff", Duration.between(siren, stopped) in Duration.ofSeconds(3)..Duration.ofSeconds(5))
    evidence.yes(step, "$key.lampStillOn")
}
