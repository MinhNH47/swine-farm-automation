package com.nextrobotics.swinefarm.tests.playback

import com.nextrobotics.swinefarm.api.client.ConfiguredApiClient
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.pages.camera.CameraManagementPage
import com.nextrobotics.swinefarm.pages.camera.CameraPlaybackPage
import com.nextrobotics.swinefarm.pages.camera.CameraWizardPage
import com.nextrobotics.swinefarm.pages.camera.CameraWizardPage.Basics
import com.nextrobotics.swinefarm.pages.camera.CameraWizardPage.Step
import com.nextrobotics.swinefarm.pages.camera.RecordingControlsPage
import com.nextrobotics.swinefarm.tests.support.RefusedDeletes
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

@Tag("TCCPB")
class PlaybackRecordingTest : PlaybackTestSupport() {
    @Test
    @Tag("TCCPB_012")
    @Tag("SecurityPermissionCase")
    @DisplayName("TCCPB_012 Xác minh camera ghi liên tục đủ 144 đoạn trong 72 giờ, không nhóm quyền nào bật, tắt được ghi hình trên web hoặc API")
    fun TCCPB_012() {
        login()
        val pages = Role.entries.map { role ->
            { assertNoRecordingControl(1, role, if (role == Role.SYSTEM_ADMIN) playback else CameraPlaybackPage(newSecondSession(role))) }
        }
        independently(*pages.toTypedArray(), ::checkAddDialog, ::checkEditDialog, ::checkRecordingRequests, ::checkRecordedHours)
    }

    /** Chờ danh sách camera tải xong và mạng yên rồi mới kết luận là không có. */
    private fun assertNoRecordingControl(step: Int, role: Role, view: CameraPlaybackPage) {
        view.open()
        assertTrue(view.waitForHeading() && view.waitUntil { view.cameraChoicesLoaded() }, "Bước $step: ${role.name} mở Camera Playback")
        waitForQuietNetwork(view)
        assertPageWithoutRecordingControl(step, role, view)
    }

    private fun assertPageWithoutRecordingControl(step: Int, role: Role, view: CameraPlaybackPage) = assertAll(
        { assertEquals(emptyList<String>(), view.onSameTab(::RecordingControlsPage).onPage(), "Bước $step: ${role.name} không thấy điều khiển ghi hình") },
        { assertFalse(view.hasRecordingControl(), "Bước $step: ${role.name} không thấy công tắc hoặc khối lưu bản ghi") },
    )

    private fun checkAddDialog() {
        val address = fixtureConfig("SF_CAM_EMPTY_IP", 2)
        val (_, wizard) = cameraList()
        wizard.open()
        assertStep(wizard, Step.INFO, 2)
        val zone = wizard.zoneOptions().firstOrNull()
        assertNotNull(zone, "Bước 2: hộp thêm camera có khu vực để chọn")
        assertNoRecordingField(wizard, "hộp thêm camera") { step ->
            when (step) {
                Step.INFO -> wizard.fillBasics(Basics("TCCPB_012 $runId", "TCCPB-012-$runId", zone, "Automation"))
                Step.CONNECTION -> wizard.enterIp(address)
                Step.AUTH -> wizard.authType(NO_AUTH)
                else -> Unit
            }
        }
    }

    private fun checkEditDialog() {
        val camera = configuredCamera(CONTINUOUS_CAMERA, 2)
        val (list, wizard) = cameraList()
        requireFixture(list.waitUntil { camera.id in list.visibleRowIds() }, 2, "camera ghi 1 cần nằm ở trang đầu của bảng Camera Management")
        openEdit(camera.id, 2, list, wizard)
        assertNoRecordingField(wizard, "hộp sửa camera")
    }

    private fun cameraList(): Pair<CameraManagementPage, CameraWizardPage> {
        val list = CameraManagementPage()
        openList(list, 2)
        return list to list.onSameTab(::CameraWizardPage)
    }

    /** Đi qua đủ 5 bước, [fill] điền phần cần có để sang bước sau, rồi đóng hộp mà không lưu. */
    private fun assertNoRecordingField(wizard: CameraWizardPage, dialog: String, fill: (Step) -> Unit = {}) {
        val controls = wizard.onSameTab(::RecordingControlsPage)
        val found = Step.entries.associate { step ->
            if (step != Step.INFO) next(wizard, step, 2)
            fill(step)
            step.title to controls.onPage()
        }.filterValues { it.isNotEmpty() }
        closeEditor(wizard, 2)
        assertEquals(emptyMap<String, List<String>>(), found, "Bước 2: $dialog không có công tắc ghi hình hoặc lưu bản ghi ở bước nào")
    }

    /**
     * Request bật gửi trước request tắt: web lỗi mà nhận lệnh bật thì ghi hình không đổi, và test dừng trước khi gửi lệnh tắt.
     * Lệnh tắt không bị từ chối rõ ràng thì cuối ca gửi lại lệnh bật.
     */
    private fun checkRecordingRequests() {
        val origin = qaOrigin()
        val codes = RefusedDeletes.expectedCodes(3, "SF_CPB_RECORDING_STATUS", Role.entries.size)
        val camera = mapOf("cameraId" to configuredCamera(CONTINUOUS_CAMERA, 3).id)
        val turnOn = confirmedCall("SF_CPB_API_RECORDING_ON", 3, camera, "cameraId")
        val turnOff = confirmedCall("SF_CPB_API_RECORDING_OFF", 3, camera, "cameraId")
        if (listOf(turnOn, turnOff).any { it.method == "GET" }) blocked(3, "request bật, tắt ghi hình không dùng method GET")
        val tokens = Role.entries.associateWith(::tokenOf)
        fun send(role: Role, turningOn: Boolean): Int =
            ConfiguredApiClient(tokens.getValue(role), origin).use { it.send(if (turningOn) turnOn else turnOff) }.status

        var maybeOff = false
        onTeardown("bật lại ghi hình của camera ghi 1") {
            if (maybeOff) assertTrue(send(Role.SYSTEM_ADMIN, turningOn = true) in 200..299,
                "Trả lại: lệnh tắt ghi hình có thể đã được nhận và chưa bật lại được, cần dev bật ghi hình cho camera")
        }
        Role.entries.zip(codes).forEach { (role, code) ->
            assertEquals(code, send(role, turningOn = true), "Bước 3: API từ chối ${role.name} bật ghi hình")
            maybeOff = true
            val status = send(role, turningOn = false)
            maybeOff = status !in 400..499
            assertEquals(code, status, "Bước 3: API từ chối ${role.name} tắt ghi hình")
        }
    }

    private fun checkRecordedHours() {
        val start = recordingStart()
        requireFixture(fixtureConfig(CONTINUOUS_CAMERA, 4) != fixtureConfig(SECOND_CAMERA, 4), 4, "cần hai camera khác nhau")
        independently(
            { assertEverySlotRecorded(CONTINUOUS_CAMERA, start) },
            { assertEverySlotRecorded(SECOND_CAMERA, start) },
        )
    }

    /** Giờ bắt đầu do dev cung cấp; 72 giờ phải trọn ô nửa giờ và kết thúc trong vòng một ngày trước lúc chạy. */
    private fun recordingStart(): LocalDateTime {
        val start = runCatching { LocalDateTime.parse(fixtureConfig(RECORDING_START, 4)) }.getOrNull()
        requireFixture(start != null && start.minute % 30 == 0 && start == start.truncatedTo(ChronoUnit.MINUTES), 4,
            "$RECORDING_START cần dạng yyyy-MM-ddTHH:mm, đúng đầu một ô 30 phút")
        assertNotNull(start)
        val end = start.plusHours(HOURS)
        val now = runTime.toLocalDateTime()
        requireFixture(end <= now && end > now.minusDays(1), 4, "$RECORDING_START cần cách lúc chạy từ 72 tới 96 giờ")
        return start
    }

    private fun assertEverySlotRecorded(key: String, start: LocalDateTime) {
        val camera = configuredCamera(key, 4)
        val expected = (0 until SLOTS).map { start.plusMinutes(30L * it) }.groupBy({ it.toLocalDate() }, { slotOf(it.toLocalTime()) })
        showRecordings(camera, expected.keys.first(), 4)
        assertPageWithoutRecordingControl(4, Role.SYSTEM_ADMIN, playback)
        val missing = expected.flatMap { (day, ranges) ->
            showDay(day, 4)
            var empty = ranges
            playback.waitUntil {
                val recorded = slotsColored(RECORDED)
                empty = ranges.filterNot(recorded::contains)
                empty.isEmpty()
            }
            empty.map { "${dateLabel(day)} $it" }
        }
        log.info("{} bước 4: camera {} có {}/{} đoạn trong 72 giờ từ {}", testId, camera.id, SLOTS - missing.size, SLOTS, start)
        assertEquals(emptyList<String>(), missing, "Bước 4: camera ${camera.id} có đủ $SLOTS đoạn 30 phút, các đoạn đang trống")
    }

    companion object {
        private const val SECOND_CAMERA = "SF_CPB_SECOND_CAMERA_ID"
        private const val RECORDING_START = "SF_CPB_RECORDING_START"
        private const val NO_AUTH = "No Auth"
        private const val HOURS = 72L
        private const val SLOTS = 144
    }
}
