package com.nextrobotics.swinefarm.tests.wall

import com.google.gson.JsonObject
import com.nextrobotics.swinefarm.api.client.CameraApiClient
import com.nextrobotics.swinefarm.api.client.EventApiClient
import com.nextrobotics.swinefarm.api.client.PigCountingApiClient
import com.nextrobotics.swinefarm.api.spec.CameraListSpec
import com.nextrobotics.swinefarm.api.spec.CameraListSpec.ManagementCamera
import com.nextrobotics.swinefarm.api.spec.EventResponseSpec
import com.nextrobotics.swinefarm.api.spec.PigCountingSpec
import com.nextrobotics.swinefarm.api.spec.ResponseSpec
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.data.factory.TestDataFactory
import com.nextrobotics.swinefarm.data.model.EventPayload
import com.nextrobotics.swinefarm.pages.camera.CameraWallPage
import com.nextrobotics.swinefarm.pages.camera.CameraWallPage.Mode
import com.nextrobotics.swinefarm.pages.common.PigCountingLivePage
import com.nextrobotics.swinefarm.pages.events.EventsPage
import com.nextrobotics.swinefarm.tests.camera.CameraFlowSupport
import com.nextrobotics.swinefarm.tests.support.InstallationCheckpoints
import com.nextrobotics.swinefarm.tests.support.sameRow
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assumptions.abort
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import java.nio.file.Files
import java.nio.file.Path
import java.time.Instant
import java.time.temporal.ChronoUnit

@Tag("TCWALL")
@Execution(ExecutionMode.SAME_THREAD)
class CameraWallAlertTest : CameraFlowSupport() {
    private lateinit var wall: CameraWallPage
    private lateinit var eventTab: EventsPage
    private lateinit var checkpoints: InstallationCheckpoints
    private val published = mutableMapOf<String, Instant>()

    private data class Target(val id: String, val name: String, val zone: String)
    private data class Evidence(val id: String, val event: JsonObject)
    private data class EventWindow(val total: Int, val records: List<Evidence>) {
        val ids: Set<String> get() = records.map(Evidence::id).toSet()
    }
    private data class Seed(val target: Target, val type: String, val severity: String, val marker: String, val oldIds: Set<String>)
    private data class AlertBaseline(val alerts: Int, val document: Double)

    @Test
    @Tag("TCWALL_008") @Tag("E2ECase")
    @DisplayName("TCWALL_008 Cảnh báo High giữ sau khi người rời ROI và tắt khi Resolve")
    fun TCWALL_008() {
        val inventory = prepareAlertRun()
        requireWallPair(inventory)
        val ppe = target(inventory, PPE_CAMERA, PPE, 1)
        val initial = baseline(ppe)
        val oldEvents = eventWindow(ppe, 1, PPE_EVENT)
        var entered: Instant? = null
        var exited: Instant? = null
        var captured: Evidence? = null
        var needsExit = false
        AutoCloseable {
            AutoCloseable {
                val known = captured
                val enterTime = entered
                val exitTime = exited
                if (known != null) resolveOwned(ppe, known, PPE_EVENT, HIGH)
                else if (enterTime != null && exitTime != null) cleanPhysicalHigh(ppe, oldEvents.ids, enterTime, exitTime)
                else log.warn("Cần xác minh thủ công event PPE của lượt vì thiếu mốc thao tác ROI")
            }.use {
                if (needsExit) exited = checkpoint(6, "ppe-missing-boots-recovery-exit", ppe, "Rời ROI để trả lại fixture QA.")
            }
        }.use {
            needsExit = true
            val enteredAt = checkpoint(2, "ppe-missing-boots-entered", ppe, "Thiếu ủng. Vào ROI và đứng yên đến tín hiệu rời vùng.")
            entered = enteredAt
            awaitAlert(initial, ppe, 3, true, enteredAt)
            val style = wall.alertStyle(ppe.name, ppe.zone)
            assertTrue(style.triangle && sameRow(style.label, style.state), "Bước 3: Alert có tam giác cạnh LIVE")
            assertColor(ALERT_RED, style.background, "Bước 4: nền nhãn Alert")
            assertColor(WHITE, style.text, "Bước 4: chữ Alert")
            assertTrue(style.redBorder, "Bước 4: viền ô đỏ")
            wall.selectMode(Mode.LIST)
            val row = wall.tableRows().singleOrNull { it.cameraId == ppe.id }
            assertNotNull(row, "Bước 5: dòng camera PPE")
            assertTrue(row.alertText == ACTIVE && row.alertIcon, "Bước 5: Active có icon tam giác")

            exited = checkpoint(6, "ppe-missing-boots-exited", ppe, "Rời ROI.") {
                val rowDuringExit = wall.tableRows().singleOrNull { it.cameraId == ppe.id }
                assertTrue(rowDuringExit?.alertText == ACTIVE && alerts() == initial.alerts + 1,
                    "Bước 6: Alert giữ tới khi xử lý event")
            }
            needsExit = false
            wall.selectMode(Mode.GRID)
            keepState(7) { state(initial, ppe, true) }
            val added = eventWindow(ppe, 8, PPE_EVENT)
            assertEquals(oldEvents.total + 1, added.total, "Bước 8: đúng một event PPE mới trước khi thao tác")
            val freshHigh = fresh(added, oldEvents.ids, enteredAt, HIGH)
                .singleOrNull { timeWithin(it, enteredAt, UPDATE_MS) }
            assertNotNull(freshHigh, "Bước 8: đúng một event High của lượt vi phạm")
            captured = freshHigh
            assertEquals(NEW, EventResponseSpec.status(freshHigh.event), "Bước 8: event của lượt đang New")
            val resolved = changeThroughUi(ppe, freshHigh, PPE_EVENT, HIGH, EventsPage.RESOLVED, 8)
            awaitAlert(initial, ppe, 9, false, resolved)
            awaitStatus(ppe, freshHigh, PPE_EVENT, HIGH, EventsPage.RESOLVED, 8)
            assertEquals(oldEvents.total + 1, eventWindow(ppe, 10, PPE_EVENT).total,
                "Bước 10: tổng PPE tăng đúng 1 sau Resolve")
        }
    }

    @Test
    @Tag("TCWALL_009") @Tag("EdgeCase")
    @DisplayName("TCWALL_009 Low và Medium không bật Alert, High và Critical chỉ tính một camera")
    fun TCWALL_009() {
        requireMqtt()
        val lowEvidence = config(2, "SF_TCWALL_PPE_EVIDENCE_PATH")
        fixture(PPE_EVIDENCE.matches(lowEvidence), 2, "Cần đường dẫn API đọc bằng chứng PPE Low theo camera")
        val inventory = prepareAlertRun()
        requireWallPair(inventory)
        val ppe = target(inventory, PPE_CAMERA, PPE, 1)
        val initial = baseline(ppe)
        val lowBefore = ppeEvidence(ppe, lowEvidence).ids
        val observePpe = { assertTrue(state(initial, ppe, false), "Bước 2: đủ PPE không bật Alert") }
        val inside = AutoCloseable {
            checkpoint(2, "ppe-compliant-exited", ppe, "Rời ROI.", observePpe)
        }.use {
            val entered = checkpoint(2, "ppe-compliant-entered", ppe, "Mặc đủ PPE, vào ROI và đứng ít nhất 10 giây.", observePpe)
            keepState(2) { state(initial, ppe, false) }
            entered
        }
        assertTrue(wall.waitUntil(EVENT_EVIDENCE_MS) {
            observePpe()
            fresh(ppeEvidence(ppe, lowEvidence), lowBefore, inside, LOW).isNotEmpty()
        }, "Bước 2: dịch vụ PPE sinh kết quả Low mới cho lượt đủ PPE")

        val medium = seed(ppe, PIG_COUNTING, MEDIUM, "mqtt 1", 3)
        val high = seed(ppe, PPE_EVENT, HIGH, "mqtt 2", 5)
        val critical = seed(ppe, PPE_EVENT, CRITICAL, "mqtt 3", 5)
        AutoCloseable { cleanSeeds(listOf(medium, high, critical)) }.use {
            publish(medium, 3)
            keepState(4) { state(initial, ppe, false) }
            awaitSeed(medium, 4)

            val sent = publish(high, 5)
            publish(critical, 5)
            awaitAlert(initial, ppe, 5, true, sent)
            val highEvent = awaitSeed(high, 5)
            val criticalEvent = awaitSeed(critical, 5)
            assertEquals(NEW, EventResponseSpec.status(highEvent.event), "Bước 5: High còn New")
            assertEquals(NEW, EventResponseSpec.status(criticalEvent.event), "Bước 5: Critical còn New")
            changeThroughUi(ppe, highEvent, high.type, high.severity, EventsPage.FALSE_POSITIVE, 6)
            awaitStatus(ppe, highEvent, high.type, high.severity, EventsPage.FALSE_POSITIVE, 6)
            assertTrue(state(initial, ppe, true), "Bước 6: còn Critical New nên giữ Alert")
            assertEquals(NEW, statusOf(ppe, criticalEvent, critical.type, critical.severity, 6),
                "Bước 6: Critical vẫn New")
            val resolved = changeThroughUi(ppe, criticalEvent, critical.type, critical.severity, EventsPage.RESOLVED, 7)
            awaitAlert(initial, ppe, 7, false, resolved)
            awaitStatus(ppe, criticalEvent, critical.type, critical.severity, EventsPage.RESOLVED, 7)
            assertNoApiAlerts(8, listOf(ppe))
        }
    }

    @Test
    @Tag("TCWALL_010") @Tag("E2ECase")
    @DisplayName("TCWALL_010 Sự kiện Medium và Low từ các dịch vụ không bật Alert")
    fun TCWALL_010() {
        requireMqtt()
        val activePath = config(10, "SF_TCWALL_PIG_ACTIVE_PATH")
        val countPath = config(6, "SF_TCWALL_PIG_EVIDENCE_PATH")
        val resetLabel = config(10, "SF_TCWALL_PIG_RESET_CONFIRM")
        val faceType = config(2, "SF_TCWALL_FACE_EVENT_TYPE")
        val vehicleType = config(4, "SF_TCWALL_VEH_EVENT_TYPE")
        fixture(PIG_ACTIVE.matches(activePath), 10, "Cần đường dẫn đọc phiên đếm theo camera đã được dev xác nhận")
        fixture(PIG_ACTIVE.matches(countPath), 6, "Cần đường dẫn đọc kết quả đếm Low theo camera và mã lô")
        val inventory = prepareAlertRun()
        val face = target(inventory, FACE_CAMERA, FACE_MONITORING, 1)
        val vehicle = target(inventory, VEHICLE_CAMERA, config(4, "SF_TCWALL_VEH_SERVICE"), 1)
        val pig = target(inventory, PIG_CAMERA, PIG_COUNTING, 1, requireRunning = false)
        val targets = listOf(face, vehicle, pig)
        fixture(targets.map(Target::id).toSet().size == 3, 1, "Cần ba camera QA khác nhau")
        val faceBefore = eventWindow(face, 2, faceType).ids
        val vehicleBefore = eventWindow(vehicle, 4, vehicleType).ids
        val plate = "72B-2" + runId.takeLast(4)
        val batch = "TCW$runId"
        fixture(activePig(activePath, pig, 1) == null, 1, "Camera đếm phải rảnh trước khi mở phiên mới của lượt")
        fixture(!savedPigBatch(pig, batch, 1), 1, "Mã lô của lượt đã có trong lịch sử phiên đếm")
        val offline = seed(pig, CAMERA_OFFLINE, MEDIUM, "offline", 7)
        AutoCloseable {
            try {
                cleanSeeds(listOf(offline))
            } finally {
                resetOwnedPig(activePath, pig, batch, resetLabel)
            }
        }.use {
            checkpoint(1, "pig-session-started", pig, "Bắt đầu phiên mới trên đúng camera với mã lô $batch.")
            val startedSession = activePig(activePath, pig, 1)
            assertTrue(startedSession?.cameraId == pig.id && startedSession.batchCode == batch,
                "Bước 1: chưa có phiên đếm đúng camera và mã lô của lượt")
            assertNotNull(startedSession, "Bước 1: phiên chạy của lượt")
            val initial = baseline(*targets.toTypedArray())
            val pigBefore = pigEvidence(countPath, pig, batch).ids

            val observeFace = {
                assertTrue(state(initial, face, false), "Bước 2: camera giám sát không bật Alert")
            }
            AutoCloseable { checkpoint(3, "unknown-face-exited", face, "Người chưa đăng ký rời ROI.", observeFace) }.use {
                val entered = checkpoint(2, "unknown-face-entered", face, "Người chưa đăng ký vào ROI và đứng yên.", observeFace)
                keepState(2) { state(initial, face, false) }
                assertTrue(wall.waitUntil(EVENT_EVIDENCE_MS) {
                    observeFace()
                    fresh(eventWindow(face, 2, faceType), faceBefore, entered, MEDIUM).isNotEmpty()
                }, "Bước 2: có event Medium mới từ camera giám sát")
            }
            keepState(3) { state(initial, face, false) }

            val vehicleEntered = checkpoint(4, "unregistered-vehicle-entered", vehicle,
                "Dùng công cụ giả lập dịch vụ với biển $plate chưa đăng ký. Giữ xe trong vùng 20 giây, báo ngay lúc xe vào.") {
                assertTrue(state(initial, vehicle, false), "Bước 4: camera khử trùng không bật Alert khi xe vào")
            }
            keepState(4, 20_000) { state(initial, vehicle, false) }
            checkpoint(5, "unregistered-vehicle-exited", vehicle, "Xác nhận xe đã rời vùng.") {
                assertTrue(state(initial, vehicle, false), "Bước 5: camera khử trùng không bật Alert khi xe rời")
            }
            keepState(5) { state(initial, vehicle, false) }
            assertTrue(wall.waitUntil(EVENT_EVIDENCE_MS) {
                fresh(eventWindow(vehicle, 5, vehicleType), vehicleBefore, vehicleEntered, MEDIUM)
                    .any { ResponseSpec.hasValue(it.event, plate) }
            }, "Bước 5: có event Medium từ dịch vụ khử trùng cho đúng biển thử")

            val crossed = checkpoint(6, "pig-crossed-roi", pig, "Cho heo test đi qua vùng đếm của phiên $batch. Xác nhận giờ heo vào vùng.") {
                assertTrue(state(initial, pig, false), "Bước 6: camera đếm không bật Alert")
            }
            keepState(6) { state(initial, pig, false) }
            assertTrue(wall.waitUntil(EVENT_EVIDENCE_MS) {
                val observed = activePig(activePath, pig, 6)
                assertTrue(state(initial, pig, false), "Bước 6: giữ nguyên trạng thái khi đối chiếu kết quả đếm")
                observed?.cameraId == pig.id && observed.batchCode == batch && observed.aiCount > startedSession.aiCount &&
                    fresh(pigEvidence(countPath, pig, batch), pigBefore, crossed, LOW).isNotEmpty()
            }, "Bước 6: phiên đếm ghi nhận heo và dịch vụ trả kết quả Low mới đúng camera/mã lô")

            publish(offline, 7)
            keepState(8) { state(initial, pig, false) && wall.tileBadge(pig.name, pig.zone) == LIVE }
            awaitSeed(offline, 8)
            assertNoApiAlerts(9, targets)
            resetOwnedPig(activePath, pig, batch, resetLabel)
            assertTrue(activePig(activePath, pig, 10) == null, "Bước 10: phiên của lượt đã hủy")
            assertFalse(savedPigBatch(pig, batch, 10), "Bước 10: phiên hủy không được lưu vào lịch sử")
        }
    }

    private fun prepareAlertRun(): List<ManagementCamera> {
        qaOrigin()
        fixture(EnvConfig.boolean("SF_TCWALL_ISOLATED", false), 1, "Dev xác nhận QA riêng và các pipeline ngoài lượt đã tạm dừng")
        val root = Path.of(config(1, "SF_TCWALL_CHECKPOINTS"))
        fixture(Files.isDirectory(root), 1, "Cần thư mục checkpoint hiện hữu")
        checkpoints = InstallationCheckpoints(root, testId)
        loginAs()
        wall = loginPage.onSameTab(::CameraWallPage)
        wall.setViewport(1440, 900)
        return CameraApiClient(tokenOf(), qaOrigin()).use { api ->
            val response = api.list()
            assertEquals(200, response.status, "Bước 1: GET /api/cameras")
            val cameras = CameraListSpec.completeManagementList(response)
            fixture(cameras != null, 1, "Cần danh sách camera đầy đủ để xác minh fixture riêng")
            assertNotNull(cameras, "Bước 1: danh sách camera đầy đủ")
            cameras
        }
    }

    private fun requireWallPair(inventory: List<ManagementCamera>) {
        val online = config(1, "SF_TCWALL_ONLINE_CAMERA_ID")
        val offline = config(1, "SF_TCWALL_OFFLINE_CAMERA_ID")
        fixture(online != offline && inventory.all { it.reportedEdge != null } &&
            inventory.any { it.identity == online && it.reportedStatus.equals(ONLINE, true) } &&
            inventory.any { it.identity == offline && it.reportedStatus.equals(OFFLINE, true) }, 1,
            "Cần đúng hai camera Online/Offline và mọi camera đã gán Edge")
    }

    private fun target(inventory: List<ManagementCamera>, key: String, service: String, step: Int, requireRunning: Boolean = true): Target {
        val id = config(step, key)
        val item = inventory.singleOrNull { it.identity == id && it.reportedEdge != null && it.reportedStatus.equals(ONLINE, true) }
        val name = item?.name
        val zone = item?.zone
        val pipeline = item?.pipelines?.singleOrNull { it.service == service }
        val serviceReady = if (requireRunning) pipeline?.state.equals(RUNNING, true)
            else pipeline != null || item?.aiModels?.contains(service) == true
        fixture(name != null && zone != null && serviceReady, step,
            "Cần camera QA Online có Edge, khu vực và dịch vụ đã gán phù hợp ($key)")
        assertNotNull(name, "Bước $step: tên camera fixture")
        assertNotNull(zone, "Bước $step: khu vực camera fixture")
        return Target(id, name, zone)
    }

    private fun baseline(vararg targets: Target): AlertBaseline {
        targets.forEach { target ->
            fixture(eventWindow(target, 1).records.none {
                EventResponseSpec.status(it.event) == NEW && EventResponseSpec.severity(it.event) in ALERT_SEVERITIES
            }, 1, "Camera dành riêng còn event High/Critical New từ trước lượt")
        }
        wall.navigate(CameraWallPage.PATH)
        assertTrue(wall.waitUntil { targets.all { wall.tileVisible(it.name, it.zone) } && alerts() != null },
            "Bước 1: Camera Wall có các ô fixture và đủ số box")
        val count = alerts()
        assertNotNull(count, "Bước 1: ghi A0")
        val baseline = AlertBaseline(count, wall.documentIdentity())
        targets.forEach { assertTrue(state(baseline, it, false), "Bước 1: fixture chưa có Alert") }
        return baseline
    }

    private fun alerts() = wall.metrics().singleOrNull { it.label == ALERTS_BOX }?.number

    private fun state(baseline: AlertBaseline, target: Target, active: Boolean): Boolean {
        if (!wall.tileVisible(target.name, target.zone) || wall.documentIdentity() != baseline.document) return false
        val style = wall.alertStyle(target.name, target.zone)
        return (style.label != null) == active && style.redBorder == active &&
            alerts() == baseline.alerts + if (active) 1 else 0
    }

    private fun keepState(step: Int, timeoutMs: Long = STABLE_MS, correct: () -> Boolean) {
        assertFalse(wall.waitUntil(timeoutMs) { !correct() }, "Bước $step: Alert, viền, box và document phải giữ nguyên")
    }

    private fun awaitAlert(baseline: AlertBaseline, target: Target, step: Int, active: Boolean, action: Instant) {
        val deadline = action.plusMillis(UPDATE_MS)
        val remaining = (deadline.toEpochMilli() - Instant.now().toEpochMilli()).coerceAtLeast(0)
        assertTrue(remaining > 0 && wall.waitUntil(remaining) {
            state(baseline, target, active) && !Instant.now().isAfter(deadline)
        }, "Bước $step: Alert, viền và box cập nhật trong 5 giây, giữ nguyên document")
    }

    private fun checkpoint(step: Int, name: String, target: Target, instructions: String, watch: () -> Unit = {}): Instant {
        val request = checkpoints.request(name, listOf("Camera: ${target.id}", instructions))
        log.info("Bước {}: chờ xác nhận {}", step, request.label)
        var confirmed: Instant? = null
        var observationFailure: AssertionError? = null
        var observeAt = System.nanoTime()
        val ready = wall.waitUntil(CHECKPOINT_MS) {
            if (observationFailure == null && System.nanoTime() >= observeAt) {
                try {
                    watch()
                } catch (error: AssertionError) {
                    observationFailure = error
                }
                observeAt = System.nanoTime() + 200_000_000
            }
            confirmed = checkpoints.confirmation(request)
            confirmed != null
        }
        observationFailure?.let { throw it }
        return confirmed?.takeIf { ready } ?: abort("Blocked bước $step. Chưa có xác nhận thao tác QA đúng lượt.")
    }

    private fun eventWindow(target: Target, step: Int, type: String? = null): EventWindow =
        EventApiClient(tokenOf(), qaOrigin()).use { api ->
            val records = mutableListOf<Evidence>()
            var expectedTotal: Int? = null
            do {
                val params = mutableMapOf<String, Any>("camera" to target.id, "limit" to PAGE_SIZE)
                if (records.isNotEmpty()) params["offset"] = records.size
                if (type != null) params["eventType"] = type
                val result = api.list(params)
                assertEquals(200, result.status, "Bước $step: GET /api/events")
                val page = EventResponseSpec.list(result)
                assertNotNull(page, "Bước $step: API events có items, total, offset và limit")
                if (expectedTotal == null) expectedTotal = page.total
                assertEquals(expectedTotal, page.total, "Bước $step: tập event phải ổn định khi đọc phân trang")
                assertEquals(records.size, page.offset, "Bước $step: offset kết quả")
                assertTrue(page.items.isNotEmpty() || page.total == records.size, "Bước $step: trang event còn dữ liệu")
                records += evidence(page.items, target, type, step)
            } while (records.size < expectedTotal)
            assertEquals(expectedTotal, records.size, "Bước $step: đọc đủ danh sách event")
            assertEquals(records.size, records.map(Evidence::id).toSet().size, "Bước $step: ID event phải duy nhất")
            EventWindow(records.size, records)
        }

    private fun evidence(items: List<JsonObject>, target: Target, type: String?, step: Int): List<Evidence> = items.map {
        val id = EventResponseSpec.id(it)
        assertNotNull(id, "Bước $step: event có ID")
        assertEquals(target.id, EventResponseSpec.camera(it), "Bước $step: chỉ đọc event đúng camera fixture")
        if (type != null) assertEquals(type, EventResponseSpec.type(it), "Bước $step: đúng loại event")
        Evidence(id, it)
    }

    private fun ppeEvidence(target: Target, path: String): EventWindow =
        EventApiClient(tokenOf(), qaOrigin()).use { api ->
            val result = api.ppeEvidence(path, target.id)
            assertEquals(200, result.status, "Bước 2: API bằng chứng PPE")
            val evidencePage = EventResponseSpec.list(result)
            assertNotNull(evidencePage, "Bước 2: API bằng chứng PPE có kết quả Low")
            EventWindow(evidencePage.total, evidence(evidencePage.items, target, PPE_EVENT, 2))
        }

    private fun fresh(window: EventWindow, old: Set<String>, action: Instant, severity: String): List<Evidence> =
        window.records.filter {
            it.id !in old && EventResponseSpec.severity(it.event) == severity &&
                EventResponseSpec.time(it.event)?.isBefore(action.truncatedTo(ChronoUnit.SECONDS)) == false
        }

    private fun timeWithin(owned: Evidence, action: Instant, timeoutMs: Long): Boolean =
        EventResponseSpec.time(owned.event)?.isAfter(action.plusMillis(timeoutMs)) == false

    private fun cleanPhysicalHigh(target: Target, old: Set<String>, enterTime: Instant, exitTime: Instant) {
        val until = exitTime.plusMillis(EVENT_EVIDENCE_MS)
        val remaining = until.toEpochMilli() - Instant.now().toEpochMilli()
        if (remaining > 0) wall.waitUntil(remaining) { false }
        val owned = fresh(eventWindow(target, 10, PPE_EVENT), old, enterTime, HIGH).filter {
            EventResponseSpec.time(it.event)?.isAfter(until) == false
        }
        assertTrue(owned.size <= 1, "Bước 10: cần xác minh thủ công vì có nhiều event High mới trong cửa sổ thao tác")
        owned.singleOrNull()?.let { resolveOwned(target, it, PPE_EVENT, HIGH) }
    }

    private fun seed(target: Target, type: String, severity: String, label: String, step: Int): Seed {
        val marker = "TCWALL $label $runId"
        val existing = eventWindow(target, step, type)
        fixture(existing.records.none { EventResponseSpec.title(it.event) == marker }, step,
            "Dấu nhận diện event của lượt đã tồn tại")
        return Seed(target, type, severity, marker, existing.ids)
    }

    private fun requireMqtt() {
        val host = config(3, "SF_MQTT_HOST")
        val farm = config(3, "SF_FARM_ID")
        fixture(host == config(3, "SF_TCWALL_MQTT_QA_HOST") && farm == config(3, "SF_TCWALL_MQTT_QA_FARM"),
            3, "Cần broker/topic QA được xác nhận riêng cho lượt")
    }

    private fun publish(seed: Seed, step: Int): Instant {
        val start = Instant.now()
        published[seed.marker] = start
        assertTrue(publishEvent(EventPayload(seed.type, seed.severity, seed.target.id, seed.target.zone, seed.marker,
            TestDataFactory.nowVnIso())), "Bước $step: broker xác nhận gửi fixture của lượt")
        return start
    }

    private fun findSeed(seed: Seed, step: Int): Evidence? {
        val sentAt = published[seed.marker]?.truncatedTo(ChronoUnit.SECONDS) ?: return null
        return eventWindow(seed.target, step, seed.type).records.singleOrNull {
            it.id !in seed.oldIds && EventResponseSpec.title(it.event) == seed.marker && EventResponseSpec.severity(it.event) == seed.severity &&
                EventResponseSpec.zone(it.event) == seed.target.zone &&
                EventResponseSpec.time(it.event)?.isBefore(sentAt) == false
        }
    }

    private fun awaitSeed(seed: Seed, step: Int): Evidence {
        var found: Evidence? = null
        assertTrue(wall.waitUntil(EVENT_EVIDENCE_MS) { (findSeed(seed, step)).also { found = it } != null },
            "Bước $step: backend lưu đúng event có dấu nhận diện riêng của lượt")
        val result = found
        assertNotNull(result, "Bước $step: fixture event đã đọc lại")
        return result
    }

    private fun cleanSeeds(seeds: List<Seed>) {
        if (seeds.isEmpty()) return
        AutoCloseable { cleanSeeds(seeds.drop(1)) }.use {
            val seed = seeds.first()
            if (seed.marker !in published) return@use
            var owned: Evidence? = null
            wall.waitUntil(EVENT_EVIDENCE_MS) {
                owned = findSeed(seed, 10)
                owned != null
            }
            val found = owned
            if (found != null) resolveOwned(seed.target, found, seed.type, seed.severity)
            else log.warn("Cần xác minh thủ công fixture MQTT vì chưa tìm được đúng một event sau khi đợi ingest")
        }
    }

    private fun changeThroughUi(target: Target, owned: Evidence, type: String, severity: String, status: String, step: Int): Instant {
        assertEquals(NEW, statusOf(target, owned, type, severity, step), "Bước $step: event riêng còn New")
        if (!::eventTab.isInitialized) {
            eventTab = EventsPage(openNewTab())
            eventTab.navigate(EventsPage.PATH)
            assertTrue(eventTab.chooseAllTime(), "Bước $step: mở danh sách sự kiện")
        } else switchToTab(1)
        assertTrue(eventTab.waitUntil { eventTab.hasEventId(owned.id) }, "Bước $step: danh sách có duy nhất event của lượt")
        val action = Instant.now()
        assertTrue(eventTab.changeStatusById(owned.id, status), "Bước $step: bấm nút của đúng event")
        switchToTab(0)
        return action
    }

    private fun awaitStatus(target: Target, owned: Evidence, type: String, severity: String, status: String, step: Int) {
        assertTrue(wall.waitUntil(UPDATE_MS) { statusOf(target, owned, type, severity, step) == status },
            "Bước $step: event của lượt chuyển $status")
    }

    private fun statusOf(target: Target, owned: Evidence, type: String, severity: String, step: Int): String? =
        EventApiClient(tokenOf(), qaOrigin()).use { api ->
            val response = api.byId(owned.id)
            assertEquals(200, response.status, "Bước $step: GET chi tiết event của lượt")
            val event = EventResponseSpec.event(response)
            assertNotNull(event, "Bước $step: chi tiết event hợp lệ")
            assertTrue(EventResponseSpec.id(event) == owned.id && EventResponseSpec.camera(event) == target.id &&
                EventResponseSpec.type(event) == type && EventResponseSpec.severity(event) == severity &&
                EventResponseSpec.title(event) == EventResponseSpec.title(owned.event) &&
                EventResponseSpec.time(event) == EventResponseSpec.time(owned.event),
                "Bước $step: xác nhận danh tính event trước khi thao tác")
            EventResponseSpec.status(event)
        }

    private fun resolveOwned(target: Target, owned: Evidence, type: String, severity: String) {
        if (statusOf(target, owned, type, severity, 10) == NEW) {
            EventApiClient(tokenOf(), qaOrigin()).use { api ->
                assertTrue(api.updateStatus(owned.id, EventsPage.RESOLVED).isSuccess, "Bước 10: dọn đúng event New của lượt")
            }
            assertTrue(wall.waitUntil { statusOf(target, owned, type, severity, 10) == EventsPage.RESOLVED },
                "Bước 10: xác nhận event của lượt đã Resolved")
        }
    }

    private fun assertNoApiAlerts(step: Int, targets: List<Target>) {
        CameraApiClient(tokenOf(), qaOrigin()).use { api ->
            val result = api.list()
            assertEquals(200, result.status, "Bước $step: GET /api/cameras")
            val rows = CameraListSpec.wallCameras(result)
            targets.forEach { target ->
                assertEquals(false, rows.singleOrNull { it.camera.identity == target.id }?.alert,
                    "Bước $step: đúng mã camera không còn cờ cảnh báo")
            }
        }
    }

    private fun activePig(path: String, pig: Target, step: Int): PigCountingSpec.ActiveSession? =
        PigCountingApiClient(tokenOf(), qaOrigin()).use { api ->
            val result = api.activeSession(path, pig.id)
            assertEquals(200, result.status, "Bước $step: GET phiên đếm đang hoạt động")
            val state = PigCountingSpec.activeSessionState(result)
            assertNotNull(state, "Bước $step: API cần activeSession null hoặc object cameraId, batchCode, aiCount")
            state.session
        }

    private fun savedPigBatch(pig: Target, batch: String, step: Int): Boolean =
        PigCountingApiClient(tokenOf(), qaOrigin()).use { api ->
            val result = api.sessions()
            assertEquals(200, result.status, "Bước $step: GET lịch sử phiên đếm")
            val saved = PigCountingSpec.hasBatchInHistory(result, pig.id, batch)
            assertNotNull(saved, "Bước $step: lịch sử cần đầy đủ cameraId và batchCode")
            saved
        }

    private fun pigEvidence(path: String, pig: Target, batch: String): EventWindow =
        PigCountingApiClient(tokenOf(), qaOrigin()).use { api ->
            val result = api.countEvidence(path, pig.id, batch)
            assertEquals(200, result.status, "Bước 6: GET kết quả dịch vụ đếm")
            val source = EventResponseSpec.list(result)
            assertNotNull(source, "Bước 6: API dịch vụ đếm cần danh sách kết quả có mức Low")
            assertTrue(source.items.all { EventResponseSpec.string(it, "batchCode") == batch },
                "Bước 6: kết quả chỉ thuộc mã lô của lượt")
            EventWindow(source.total, evidence(source.items, pig, PIG_COUNTING, 6))
        }

    private fun resetOwnedPig(path: String, pig: Target, batch: String, confirm: String) {
        val active = activePig(path, pig, 10) ?: return
        assertTrue(active.cameraId == pig.id && active.batchCode == batch,
            "Bước 10: chỉ Reset đúng camera và mã lô sở hữu bởi lượt")
        val page = PigCountingLivePage(openNewTab())
        page.navigate(PigCountingLivePage.PATH)
        assertTrue(page.selectScope(pig.zone, pig.id, pig.name), "Bước 10: chọn đúng khu vực và camera")
        assertEquals(active.batchCode, activePig(path, pig, 10)?.takeIf { it.cameraId == pig.id }?.batchCode,
            "Bước 10: phiên hiện hành vẫn là phiên sở hữu bởi lượt")
        assertTrue(page.openReset() && page.confirmReset(batch, confirm), "Bước 10: nhập đúng mã lô và xác nhận Reset")
        assertTrue(page.waitUntil { activePig(path, pig, 10) == null }, "Bước 10: camera không còn phiên đang chạy")
        switchToTab(0)
    }

    private fun config(step: Int, key: String): String =
        EnvConfig.optional(key) ?: abort("Blocked bước $step. Thiếu fixture $key.")

    private fun fixture(ready: Boolean, step: Int, reason: String) {
        if (!ready) abort<Nothing>("Blocked bước $step. $reason")
    }

    private companion object {
        const val PPE_CAMERA = "SF_TCWALL_PPE_CAMERA_ID"
        const val FACE_CAMERA = "SF_TCWALL_FACE_CAMERA_ID"
        const val VEHICLE_CAMERA = "SF_TCWALL_VEHICLE_CAMERA_ID"
        const val PIG_CAMERA = "SF_TCWALL_PIG_CAMERA_ID"
        const val PPE_EVENT = "PPE"
        const val CAMERA_OFFLINE = "Camera Offline"
        const val LIVE = "LIVE"
        const val HIGH = "High"
        const val CRITICAL = "Critical"
        const val MEDIUM = "Medium"
        const val LOW = "Low"
        const val NEW = "New"
        const val RUNNING = "running"
        const val ACTIVE = "Active"
        const val ALERTS_BOX = "With Alerts"
        const val ALERT_RED = "#E7000B"
        const val WHITE = "#FFFFFF"
        const val UPDATE_MS = 5_000L
        const val STABLE_MS = 10_000L
        const val EVENT_EVIDENCE_MS = 10_000L
        const val CHECKPOINT_MS = 600_000L
        const val PAGE_SIZE = 50
        val ALERT_SEVERITIES = setOf(HIGH, CRITICAL)
        val PPE_EVIDENCE = Regex("/api/(?:ppe|ppe-compliance|events)/(?:[A-Za-z0-9_-]+/)*[A-Za-z0-9_-]+")
        val PIG_ACTIVE = Regex("/api/pig-counting/(?:[A-Za-z0-9_-]+/)*[A-Za-z0-9_-]+")
    }
}
