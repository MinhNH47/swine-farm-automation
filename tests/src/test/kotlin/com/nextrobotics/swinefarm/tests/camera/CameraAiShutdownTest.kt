package com.nextrobotics.swinefarm.tests.camera

import com.nextrobotics.swinefarm.api.client.CameraApiClient
import com.nextrobotics.swinefarm.api.client.EventApiClient
import com.nextrobotics.swinefarm.api.spec.CameraListSpec
import com.nextrobotics.swinefarm.api.spec.CameraListSpec.ManagementCamera
import com.nextrobotics.swinefarm.api.spec.EventResponseSpec
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.utils.TimeText.VN_ZONE
import com.nextrobotics.swinefarm.pages.camera.CameraManagementPage
import com.nextrobotics.swinefarm.pages.camera.CameraManagementPage.PipelineAction
import com.nextrobotics.swinefarm.pages.camera.CameraWallPage
import com.nextrobotics.swinefarm.pages.events.EventDetailPage
import com.nextrobotics.swinefarm.pages.events.EventsPage
import com.nextrobotics.swinefarm.tests.playback.PlaybackTestSupport
import com.nextrobotics.swinefarm.tests.support.SharedCameras
import com.nextrobotics.swinefarm.tests.support.WallMotion
import com.nextrobotics.swinefarm.tests.support.retryRestore
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import org.junit.jupiter.api.function.Executable
import org.junit.jupiter.api.Assertions.assertAll
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

@Tag("TCCAM")
@Tag("wave1")
class CameraAiShutdownTest : PlaybackTestSupport() {
    private lateinit var cameraKey: String
    private lateinit var cameraId: String
    private lateinit var stoppedLabel: String
    private lateinit var sessionToken: String

    override fun checkPreconditions() {
        qaOrigin("SF_WAVE1_QA_ORIGIN")
        qaOrigin()
        if (!EnvConfig.boolean(DESIGNATED, false)) blocked(1, "cần $DESIGNATED=true cho camera QA tách biệt")
        cameraKey = if (testId == "TCCAM_035") LIVE_CAMERA else RECORDED_CAMERA
        cameraId = requireConfig(cameraKey)
        val otherCamera = EnvConfig.optional(if (cameraKey == LIVE_CAMERA) RECORDED_CAMERA else LIVE_CAMERA)
        if (cameraId == otherCamera) blocked(1, "hai ca cần hai mã camera QA khác nhau")
        stoppedLabel = requireConfig(STOPPED_LABEL)
    }

    @Test
    @Tag("TCCAM_035") @Tag("HappyCase")
    @DisplayName("TCCAM_035 Tắt toàn bộ dịch vụ AI mà Camera Wall vẫn phát và tổng camera giữ nguyên")
    fun TCCAM_035() {
        login()
        sessionToken = browserToken(loginPage)
        val original = fixture(1)
        val name = original.name ?: blocked(1, "$cameraKey thiếu tên")
        val wall = loginPage.newTab().onSameTab(::CameraWallPage)
        wall.navigate(CameraWallPage.PATH)
        assertTrue(wall.waitUntil { wall.tiles().count { it.name == name } == 1 }, "Bước 1: Camera Wall có đúng một ô của camera QA")
        val tile = wall.tiles().single { it.name == name }
        assertEquals(original.zone, tile.location, "Bước 1: ô Camera Wall khớp khu vực của mã camera QA")
        assertTrue(wall.waitUntil(LIMIT) { total(wall) != null }, "Bước 1: đọc được Total Cameras")
        val before = total(wall)
        assertNotNull(before, "Bước 1: đọc số tổng Camera Wall")
        val list = CameraListSpec.completeManagementList(cameraResult())
        assertNotNull(list, "Bước 1: cần đủ danh sách camera và tổng để đối chiếu Camera Wall")
        assertTrue(list.any { it.identity == cameraId } && before == list.size,
            "Bước 1: Total Cameras bằng tập camera API đầy đủ có mã camera QA")
        assertLive(wall, name, tile.location, 1)

        val management = loginPage.newTab().onSameTab(::CameraManagementPage)
        val restore = stopAi(management, original, 2, 3, 6)
        assertLive(wall, name, tile.location, 4)
        assertEquals(before, total(wall), "Bước 4: Total Cameras giữ nguyên sau khi tắt hết AI")
        assertTrue(camera(5).cameraStatus.equals(ONLINE, ignoreCase = true), "Bước 5: GET /api/cameras?limit=500 còn camera QA online")
        restore()
    }

    @Test
    @Tag("TCCAM_036") @Tag("E2ECase")
    @DisplayName("TCCAM_036 Event và bản ghi hôm qua vẫn xem được sau khi tắt toàn bộ dịch vụ AI")
    fun TCCAM_036() {
        login()
        sessionToken = browserToken(loginPage)
        val original = fixture(1)
        val name = original.name ?: blocked(1, "$cameraKey thiếu tên")
        val zone = original.zone ?: blocked(2, "$cameraKey thiếu khu vực")
        val events = loginPage.newTab().onSameTab(::EventsPage)
        val detail = events.onSameTab(::EventDetailPage)
        val sample = existingEvent(1)
        val before = eventRow(events, sample.id, 1)
        assertTrue(events.clickViewById(sample.id) && detail.waitForDetail(LIMIT) == sample.id, "Bước 1: mở URL đúng mã event")
        val details = detail.details()
        assertNotNull(details, "Bước 1: chi tiết có thông tin camera và thời gian")
        assertTrue(detail.isEventHeadingVisible(before.code), "Bước 1: tiêu đề hiện mã event đã ghi")

        val fixture = CameraFixture(cameraId, name, zone)
        val day = runTime.toLocalDate().minusDays(1)
        val coverage = recordedThrough(fixture, day, 2, sessionToken, qaOrigin())
        showRecordings(fixture, day, 2)
        val range = playback.slots().firstNotNullOfOrNull { slot ->
            if (!slot.enabled || !slot.style.background.matches(RECORDED)) return@firstNotNullOfOrNull null
            val label = slot.label.substringBefore(" · ")
            val start = day.atTime(LocalTime.parse(label.substringBefore('–'))).atZone(VN_ZONE).toInstant()
            label.takeIf { coverage.intersects(start, start.plusSeconds(SLOT_SECONDS.toLong())) }
        } ?: blocked(2, "chưa có ô bản ghi hôm qua khớp cả UI và API")
        val initial = playRecorded(range, day, 2)

        val management = loginPage.newTab().onSameTab(::CameraManagementPage)
        val restore = stopAi(management, original, 3, 3, 7)
        val after = eventRow(events, sample.id, 4)
        assertTrue(before == after, "Bước 4: đúng dòng event, mã, tên, camera và giờ vẫn giữ nguyên")
        assertTrue(events.clickViewById(sample.id) && detail.waitForDetail(LIMIT) == sample.id, "Bước 4: mở lại đúng chi tiết")
        assertTrue(detail.details()?.let { it.camera == details.camera && it.detectedAt == details.detectedAt } == true,
            "Bước 4: camera và thời điểm trong chi tiết giữ nguyên")
        assertTrue(detail.waitForPlayableEvidence(LIMIT), "Bước 4: ảnh tải được hoặc video bằng chứng thực sự phát")

        showRecordings(fixture, day, 5)
        val replay = playRecorded(range, day, 5)
        assertTrue(Duration.between(initial, replay).abs() <= Duration.ofSeconds(5),
            "Bước 5: giờ nguồn ở lần phát lại khớp đoạn đã chọn")
        val first = eventList(50, 6).filter { EventResponseSpec.id(it) == sample.id }
        val latest = if (first.isEmpty()) {
            eventList(CameraApiClient.LIST_LIMIT, 6).filter { EventResponseSpec.id(it) == sample.id }
        } else first
        val saved = latest.singleOrNull()
        assertNotNull(saved, "Bước 6: GET /api/events còn đúng mã event")
        assertTrue(EventResponseSpec.camera(saved) == cameraId && EventResponseSpec.time(saved) == sample.at,
            "Bước 6: event trên API giữ nguyên mã camera và thời điểm")
        restore()
    }

    private fun fixture(step: Int): ManagementCamera = camera(step).also { camera ->
        if (!camera.cameraStatus.equals(ONLINE, true)) blocked(step, "$cameraKey cần camera online theo cameraStatus")
        SharedCameras.keyOf(cameraId, camera.name, cameraKey)?.let { other ->
            blocked(step, "$cameraKey trùng camera với $other")
        }
        val pipelines = camera.pipelines ?: blocked(step, "$cameraKey thiếu danh sách AI services")
        if (pipelines.none { it.state == RUNNING } || pipelines.any { it.state !in setOf(RUNNING, STOPPED) } ||
            pipelines.map { it.service }.distinct().size != pipelines.size) {
            blocked(step, "$cameraKey cần tập service riêng, ổn định và có service đang chạy")
        }
    }

    private fun cameraResult(): ApiResult = CameraApiClient(sessionToken, qaOrigin()).use { it.list() }

    private fun camera(step: Int): ManagementCamera {
        val result = cameraResult()
        assertEquals(200, result.status, "Bước $step: GET /api/cameras?limit=500 trả 200")
        val camera = CameraListSpec.managementCameras(result).singleOrNull { it.identity == cameraId }
        assertNotNull(camera, "Bước $step: đúng một bản ghi camera QA")
        return camera
    }

    private fun total(wall: CameraWallPage) = wall.metrics().singleOrNull { it.label == TOTAL }?.number

    private fun assertLive(wall: CameraWallPage, name: String, location: String, step: Int) {
        val motion = WallMotion(setOf(name to location))
        if (step == 1 && wall.hasPlay(name, location)) wall.clickPlay(name, location, LIMIT)
        assertTrue(wall.waitUntil(LIMIT) { motion.observe(wall.tiles()) }, "Bước $step: đúng ô camera phát khung hình có thời gian tiến")
    }

    private fun stopAi(
        management: CameraManagementPage, original: ManagementCamera, openStep: Int, stopStep: Int, restoreStep: Int,
    ): () -> Unit {
        val before = original.pipelines.orEmpty().associate { it.service to it.state }
        val targets = before.filterValues { it == RUNNING }.keys.map { pipelineTarget(original, it, openStep) }
        fun openRow() {
            openList(management, openStep)
            assertTrue(management.waitUntil { management.hasCamera(cameraId) }, "Bước $openStep: mở dòng cấu hình đúng camera QA")
        }
        openRow()
        assertTrue(targets.all { management.serviceHasStatus(it, RUNNING_LABEL) }, "Bước $openStep: giao diện khớp các service đang chạy")
        onTeardown("đối chiếu toàn bộ cấu hình AI trước và sau") {
            assertTrue(camera(restoreStep).pipelines?.associate { it.service to it.state } == before,
                "Bước $restoreStep: trạng thái mọi service đã trở về ban đầu")
        }
        for (target in targets) {
            onTeardown("trả service ${target.service} của camera QA") {
                retryRestore(2, log) {
                    restorePipeline(management, target, RUNNING, stoppedLabel, restoreStep, ::cameraResult, ::openRow)
                }
            }
        }
        fun readStates(step: Int) = camera(step).pipelines?.associate { it.service to it.state }
        assertTrue(readStates(openStep) == before, "Bước $openStep: tập service giữ ổn định trước lần tắt")
        for (target in targets) {
            command(management, target, PipelineAction.STOP, LIMIT, RUNNING_LABEL, stoppedLabel, stopStep)
        }
        assertTrue(pollApi(management, LIMIT) { readStates(stopStep) == before.mapValues { STOPPED } },
            "Bước $stopStep: máy chủ xác nhận đúng tập service đều đã dừng")
        assertTrue(camera(stopStep).cameraStatus.equals(ONLINE, true), "Bước $stopStep: camera vẫn Online")
        return {
            assertAll(targets.map { target ->
                Executable { restorePipeline(management, target, RUNNING, stoppedLabel, restoreStep, ::cameraResult, ::openRow) }
            })
            assertTrue(readStates(restoreStep) == before, "Bước $restoreStep: đúng từng service đã về trạng thái ban đầu")
        }
    }

    private data class EventSample(val id: String, val at: java.time.Instant)

    private fun existingEvent(step: Int): EventSample {
        val now = runTime.toInstant()
        for (limit in listOf(50, CameraApiClient.LIST_LIMIT)) {
            val row = eventList(limit, step).firstOrNull { event ->
                EventResponseSpec.camera(event) == cameraId &&
                    EventResponseSpec.time(event)?.let { it in now.minus(Duration.ofDays(7))..now } == true &&
                    EventResponseSpec.id(event)?.let { id ->
                        EventResponseSpec.evidence(event, id, requireConfig(IMAGE_FIELD), requireConfig(CLIP_FIELD))
                            ?.let { it.photo || it.clip }
                    } == true
            }
            val id = row?.let(EventResponseSpec::id)
            val at = row?.let(EventResponseSpec::time)
            if (id != null && at != null) return EventSample(id, at)
        }
        blocked(step, "$cameraKey thiếu event có ảnh hoặc video trong 7 ngày ở GET /api/events")
    }

    private fun eventList(limit: Int, step: Int): List<com.google.gson.JsonObject> {
        val response = EventApiClient(sessionToken, qaOrigin()).use { it.list(limit) }
        assertEquals(200, response.status, "Bước $step: GET /api/events trả 200")
        return EventResponseSpec.items(response)
    }

    private fun eventRow(events: EventsPage, id: String, step: Int): EventsPage.Row {
        events.open()
        assertTrue(events.chooseAllTime(), "Bước $step: lọc AI Events theo toàn bộ thời gian")
        var match: EventsPage.Row? = null
        val found = events.scanNewestRows { _, row -> (row.id == id).also { if (it) match = row } }
        assertTrue(found == true, "Bước $step: event fixture còn trong bảng AI Events")
        val result = match
        assertNotNull(result, "Bước $step: đọc được dòng event")
        return result
    }

    private fun playRecorded(range: String, day: LocalDate, step: Int): LocalDateTime {
        val slotStart = LocalTime.parse(range.substringBefore('–'))
        startsWithinTenSeconds(step, range) { playback.clickSlot(range) }
        val stamp = playback.overlayClock()?.text
        if (stamp == null || '/' !in stamp) blocked(step, "thiếu ngày nguồn trong đồng hồ của video, chưa xác minh được đoạn hôm qua")
        val timestamp = overlayTime()
        assertNotNull(timestamp, "Bước $step: video có ngày giờ đầy đủ của đoạn đã ghi")
        assertEquals(day, timestamp.toLocalDate(), "Bước $step: ngày nguồn của video khớp ngày đã chọn")
        assertTrue(Duration.between(slotStart, timestamp.toLocalTime()).seconds in 0..<SLOT_SECONDS.toLong(), "Bước $step: video phát đúng ô nửa giờ đã chọn")
        return timestamp
    }

    private companion object {
        const val DESIGNATED = "SF_CAM_ALL_AI_QA"
        const val LIVE_CAMERA = "SF_CAM_ALL_AI_35_ID"
        const val RECORDED_CAMERA = "SF_CAM_ALL_AI_36_ID"
        const val STOPPED_LABEL = "SF_CAM_EN_STOPPED"
        const val IMAGE_FIELD = "SF_TCEVT_IMAGE_FIELD"
        const val CLIP_FIELD = "SF_TCEVT_EVIDENCE_FIELD"
        const val TOTAL = "Total Cameras"
        const val LIMIT = 10_000L
    }
}
