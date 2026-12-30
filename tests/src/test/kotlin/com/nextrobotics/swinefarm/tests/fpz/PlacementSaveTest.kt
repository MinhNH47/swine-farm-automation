package com.nextrobotics.swinefarm.tests.fpz

import com.nextrobotics.swinefarm.api.client.ApiCall
import com.nextrobotics.swinefarm.api.client.CameraApiClient
import com.nextrobotics.swinefarm.api.client.ConfiguredApiClient
import com.nextrobotics.swinefarm.api.spec.VehicleGateSpec.PipelineState
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.pages.face.FacePlacementZonePage.Action
import com.nextrobotics.swinefarm.pages.face.FaceVerificationPage.Button
import com.nextrobotics.swinefarm.pages.face.Zone
import com.nextrobotics.swinefarm.tests.support.FaceZones
import com.nextrobotics.swinefarm.tests.support.answer
import com.nextrobotics.swinefarm.tests.support.retryRestore
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

/** Các ca gửi lệnh lưu vùng đặt mặt lên web. Vùng gốc luôn được đọc trước và trả lại ở cuối ca, API đọc lại để xác nhận. */
@Tag("TCFPZ")
class PlacementSaveTest : PlacementSupport() {
    /** Pipeline có thể đã nạp vùng do ca lưu, nên trả vùng xong phải khởi động lại. */
    private var newZoneLoaded = false

    @Test
    @Tag("TCFPZ_007") @Tag("E2ECase")
    @DisplayName("TCFPZ_007 Lưu riêng vùng camera A khi pipeline dừng, kiểm tra B và hoàn nguyên")
    fun TCFPZ_007() {
        requireDedicatedPipeline()
        val a = fixture()
        val b = faceCamera(null, SECOND_CAMERA)
        if (a.code == b.code) blocked(1, "cần hai camera khác nhau")
        val initial = savedZone(a)
        val other = FaceZones.requireSaved(b.code, referenceCameras(b), tokenOf(), 1)
        select(a, 2)
        val draft = prepare(initial, 2)
        val zone = keepZone(a, initial, running = false, step = 4)
        zone.sending(draft)
        zonePage.click(Action.SAVE)
        closed(4)
        independently(
            { live(a, draft, 5) },
            {
                assertEquals(draft, open(6), "Bước 6: mở lại đúng vùng mới")
                close(6)
            },
            {
                assertStored(a, draft, 7)
                zone.settled()
            },
            { assertEquals(other, zoneNow(b, 8), "Bước 8: vùng của ${b.code} không đổi, nếu đổi thì cần dev đặt lại $other") },
        )
        returnOnPage(a, initial, zone, 9)
    }

    @Test
    @Tag("TCFPZ_008") @Tag("E2ECase")
    @DisplayName("TCFPZ_008 Kiểm tra cảnh báo và vùng AI sau khi khởi động lại pipeline")
    fun TCFPZ_008() {
        requireDedicatedPipeline()
        requirePeople()
        val warning = requireConfig("SF_TCFPZ_WARNING")
        val camera = fixture(true)
        val initial = savedZone(camera)
        select(camera)
        if (shows(warning)) blocked(2, "cảnh báo có sẵn trước khi lưu")
        val draft = prepare(initial, 1)
        val zone = keepZone(camera, initial, running = true, step = 2)
        zone.sending(draft)
        zonePage.click(Action.SAVE)
        assertTrue(face.waitUntil { shows(warning) }, "Bước 2: cảnh báo vẫn áp dụng vùng cũ")
        closed(2)
        assertStored(camera, draft, 2)
        zone.settled()
        live(camera, draft, 3)
        assertTrue(isRunning(camera, 4), "Bước 4: pipeline vẫn chạy trước khi bấm Stop")
        newZoneLoaded = true
        restart(camera, 4)
        running(camera, draft, 5)
        independently(
            { verifyAppliedRegion(5, "new-region", listOf(1, 0)) },
            {
                val returned = returnOnPage(camera, initial, zone, 6)
                restart(camera, 6)
                newZoneLoaded = false
                running(camera, returned, 6)
                verifyAppliedRegion(6, "original-region", listOf(0, 1))
            },
        )
    }

    private fun verifyAppliedRegion(step: Int, label: String, expected: List<Int>) {
        val request = requestAction(label, listOf(
            "Thử một lần tại điểm chỉ thuộc vùng mới và một lần tại điểm chỉ thuộc vùng gốc. Xem số lượt AI thực tế ở camera QA.",
            "Ghi hai số vào tệp confirmed theo thứ tự điểm mới, điểm gốc. Ghi số thực tế kể cả khi kết quả sai.",
        ))
        fun observations(): List<Int>? = request.answer({}) { text ->
            val tokens = text.trim().split(Regex("[,\\s]+"))
            if (tokens.size != 2) null else tokens.mapNotNull(String::toIntOrNull).takeIf { it.size == 2 && it.all { n -> n >= 0 } }
        }
        if (!face.waitUntil(600_000) { observations() != null }) blocked(step, "thiếu đối chứng số lượt AI ở hai điểm")
        assertEquals(expected, observations(), "Bước $step: số lượt AI tại điểm chỉ thuộc vùng mới và điểm chỉ thuộc vùng gốc")
    }

    @Test
    @Tag("TCFPZ_010") @Tag("SecurityPermissionCase")
    @DisplayName("TCFPZ_010 Operator xem được vùng nhưng không mở hộp hay lưu qua API")
    fun TCFPZ_010() {
        requireDefaultOperator()
        val camera = fixture()
        val original = savedZone(camera)
        select(camera, role = Role.OPERATOR)
        val operator = browserToken(loginPage)
        independently(
            {
                assertPageSettled(face, 2)
                assertNotUsable(Button.PLACEMENT_ZONE, 2)
                verification.press(Button.PLACEMENT_ZONE)
                assertFalse(face.waitUntil(NO_OPEN_WINDOW) { zonePage.visibleDialog() }, "Bước 3: hộp không mở")
            },
            { live(camera, original, 4) },
            { assertEquals(original, zoneNow(camera, 5, operator), "Bước 5: Operator đọc cùng vùng với Admin") },
            { assertSaveRefused(camera, original, operator) },
        )
    }

    /** Vùng đích khác vùng đang lưu, nên web lỡ nhận thì thấy được trên API và phải trả lại vùng gốc. */
    private fun assertSaveRefused(camera: FaceCamera, original: Zone, operator: String) {
        requireDedicatedPipeline(6)
        val dx = when {
            original.corner.x <= 94 -> 5.0
            original.x >= 6 -> -5.0
            else -> blocked(6, "thiếu khoảng trống để dịch vùng")
        }
        val target = original.copy(x = original.x + dx)
        val call = FaceZones.saveCall(camera.code, target, 6)
        val zone = keepZone(camera, original, running = false, step = 6)
        zone.sending(target)
        val status = ConfiguredApiClient(operator).use { it.send(call) }.status
        // Chỉ 4xx mới chắc server đã từ chối. Mã khác hoặc lỗi mạng thì vùng có thể vẫn được ghi muộn.
        if (status in 400..499) zone.settled()
        assertAll(
            { assertEquals(403, status, "Bước 6: từ chối lưu") },
            { assertEquals(original, zoneNow(camera, 7, operator), "Bước 7: vùng của ${camera.code} không đổi") },
        )
    }

    private fun prepare(initial: Zone, step: Int): Zone {
        val shown = open(step)
        checkZone(initial, shown, step)
        if (initial.corner.x > 94) blocked(step, "cần đủ chỗ dịch vùng 5 điểm %")
        return move(step + 1, shown)
    }

    /** API trả vùng vừa lưu; chờ vì hộp có thể đóng trước khi server ghi xong. */
    private fun assertStored(camera: FaceCamera, expected: Zone, step: Int) {
        face.waitUntil(SAVE_LIMIT) { sameZone(expected, zoneNow(camera, step)) }
        checkZone(expected, zoneNow(camera, step), step)
    }

    /** Bước cuối của TC: kéo vùng về giá trị đầu ca trên trang rồi lưu. */
    private fun returnOnPage(camera: FaceCamera, original: Zone, zone: ZoneReturn, step: Int): Zone {
        val returned = returnDraft(step, original)
        zone.returning(returned)
        zonePage.click(Action.SAVE)
        closed(step)
        assertStored(camera, returned, step)
        zone.settled()
        return returned
    }

    private fun running(camera: FaceCamera, zone: Zone, step: Int) {
        assertTrue(face.waitUntil(startLimit()) { verification.showsRunning() }, "Bước $step: khung đang chạy")
        assertPaint(RUNNING_FRAME, verification.runningFrame()?.paint, "Bước $step: khung xanh")
        live(camera, zone, step)
    }

    private fun restart(camera: FaceCamera, step: Int) {
        // Lệnh bật trước chưa có kết quả thì API vẫn báo chưa chạy, bấm Start thêm là gửi hai lệnh.
        if (isRunning(camera, step) || face.waitUntil(startRemaining()) { isRunning(camera, step) }) {
            assertTrue(face.waitUntil { verification.button(Button.STOP)?.enabled == true }, "Bước $step: có thể tắt")
            verification.press(Button.STOP)
        }
        assertTrue(face.waitUntil(startLimit()) {
            pipeline(camera, step) == PipelineState.STOPPED && !verification.showsRunning() && verification.button(Button.START)?.enabled == true
        }, "Bước $step: đã tắt hẳn")
        issueStart { verification.press(Button.START) }
        assertTrue(face.waitUntil(startLimit()) { isRunning(camera, step) }, "Bước $step: đã chạy lại")
    }

    /**
     * Đăng ký trả vùng [original] và trạng thái pipeline ngay trước lần ghi đầu, chạy cả khi ca Fail hoặc Blocked giữa chừng.
     * Pipeline được đưa về sau cùng.
     */
    private fun keepZone(camera: FaceCamera, original: Zone, running: Boolean, step: Int): ZoneReturn {
        if (original.w < MIN_SIZE || original.h < MIN_SIZE) blocked(step, "vùng quá nhỏ để kéo trả an toàn")
        requireState(camera, running, step)
        if (zoneNow(camera, step) != original) blocked(step, "vùng của ${camera.code} vừa bị nơi khác đổi")
        val zone = ZoneReturn(camera.code, original, SAVE_LIMIT, { readForRestore { CameraApiClient(tokenOf()).use { it.faceRoi(camera.code) } } }, face::waitUntil)
        keepPipeline(camera, running)
        onTeardown("vùng đặt mặt của ${camera.code}") {
            retryRestore(2, log) { zone.putBack { sendOriginal(camera, original, zone) } }
            if (newZoneLoaded) {
                openForRestore(camera)
                restart(camera, 0)
            }
        }
        return zone
    }

    /** Gửi đúng vùng gốc qua API khi dev đã cung cấp request lưu, không được thì kéo trả trên trang. */
    private fun sendOriginal(camera: FaceCamera, original: Zone, zone: ZoneReturn) {
        val call: ApiCall? = runCatching { FaceZones.saveCall(camera.code, original, 0) }.getOrNull()
        if (call != null) {
            zone.sending(original)
            val status = runCatching { ConfiguredApiClient(tokenOf()).use { it.send(call) }.status }.getOrNull()
            if (status != null && status in 200..299) return
            log.warn("Trả lại: request lưu vùng trả {}, kéo trả trên trang", status ?: "lỗi mạng")
        }
        openForRestore(camera)
        zone.returning(returnDraft(0, original))
        zonePage.click(Action.SAVE)
        closed(0)
    }

    private fun openForRestore(camera: FaceCamera) {
        reopenAsAdmin()
        selectVerification(camera, 0)
    }

    private companion object {
        const val MIN_SIZE = 4
        val RUNNING_FRAME = listOf("#F0FDF4", "#016630", "#B9F8CF")
    }
}
