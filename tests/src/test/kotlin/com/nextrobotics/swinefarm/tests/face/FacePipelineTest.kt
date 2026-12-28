package com.nextrobotics.swinefarm.tests.face

import com.nextrobotics.swinefarm.api.client.FaceApiClient
import com.nextrobotics.swinefarm.api.spec.FaceSpec.LogField
import com.nextrobotics.swinefarm.api.spec.VehicleGateSpec.PipelineState
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.core.utils.TimeText
import com.nextrobotics.swinefarm.pages.face.FaceLogPage
import com.nextrobotics.swinefarm.pages.face.FaceVerificationPage
import com.nextrobotics.swinefarm.pages.face.FaceVerificationPage.Button
import com.nextrobotics.swinefarm.pages.face.FaceVerificationPage.Panel
import com.nextrobotics.swinefarm.pages.face.FaceVerificationPage.Select
import com.nextrobotics.swinefarm.tests.support.below
import com.nextrobotics.swinefarm.tests.support.leftOf
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import org.junit.jupiter.api.function.Executable

/** Bật, tắt pipeline trên camera QA dành riêng, danh sách nhận dạng gần đây và quyền Operator. */
@Tag("TCFACE")
class FacePipelineTest : FaceTestSupport() {

    @Test
    @Tag("TCFACE_008") @Tag("E2ECase")
    @DisplayName("TCFACE_008 Bật pipeline không có khung chờ, khóa lựa chọn, giữ khi F5; tắt thì khóa 2 nút tới khi xong")
    fun TCFACE_008() {
        requireDedicatedPipeline()
        val camera = faceCamera()
        openModule()
        chooseCamera(camera)
        assertTrue(face.waitUntil { verification.button(Button.START)?.enabled == true }, "Bước 1: Start Pipeline bấm được")
        keepPipeline(camera, running = false)
        val before = verification.setupLines().toSet()
        verification.startWatching()
        issueStart { verification.press(Button.START) }
        assertTrue(face.waitUntil(startLimit()) { verification.runningFrame() != null }, "Bước 3: khung đang chạy hiện trong thời gian khởi động tối đa")
        val starting = verification.stopWatching()
        assertAll(
            { assertFalse(starting.moments.any { it.loading }, "Bước 2: nút không có hiệu ứng tải") },
            { assertEquals(emptySet<String>(), starting.lines - before - verification.setupLines().toSet(), "Bước 2: không có khung thông báo chờ") },
        )
        val frame = verification.runningFrame()
        assertNotNull(frame, "Bước 3: khung đang chạy còn hiện")
        val sentence = frame.lines.firstOrNull { it.startsWith(RUNNING_TEXT) }
        assertNotNull(sentence, "Bước 3: khung ghi \"$RUNNING_TEXT…\"")
        val note = frame.lines.filter { it != sentence }.joinToString(" ")
        assertAll(
            { assertPaint(RUNNING_FRAME, frame.paint, "Bước 3: khung đang chạy") },
            { assertColor(RUNNING_FRAME[1], verification.runningTextColor(sentence), "Bước 3: chữ khung đang chạy") },
            { assertTrue(below(verification.runningFrameBox(), verification.buttonBox(Button.PLACEMENT_ZONE)), "Bước 3: khung nằm dưới nút Face placement zone") },
            { assertDevText("SF_TCFACE_EN_RUNNING", listOf(sentence), 3, "câu đầy đủ của khung đang chạy") },
            { assertTrue(camera.code in note, "Bước 3: dòng phụ có mã camera") },
            { assertTrue(Regex("""\b\d+\b""").containsMatchIn(note.replace(camera.code, "")), "Bước 3: dòng phụ có số camera") },
        )
        assertRunningControls(4)
        face.reload()
        assertTrue(verification.waitForSetup(OPEN_LIMIT), "Bước 5: khối thiết lập hiện sau F5")
        assertTrue(face.waitUntil(OPEN_LIMIT) { verification.runningFrame() != null }, "Bước 5: khung đang chạy vẫn hiện")
        assertTrue(face.waitUntil { verification.button(Button.STOP)?.enabled == true }, "Bước 5: Stop Pipeline vẫn bấm được")
        assertTrue(isRunning(camera, 6), "Bước 6: API báo pipeline đang chạy")
        verification.startWatching()
        verification.press(Button.STOP)
        val stopped = face.waitUntil(startLimit()) { verification.runningFrame() == null && verification.button(Button.START)?.enabled == true }
        val stopping = verification.stopWatching()
        assertTrue(stopping.moments.any { !it.startEnabled && !it.stopEnabled }, "Bước 7: cả 2 nút khóa trong lúc tắt")
        assertTrue(stopped, "Bước 8: khung xanh không còn, Start Pipeline bấm được")
        assertNotUsable(Button.STOP, 8)
        Select.entries.forEach { assertTrue(verification.canChange(it), "Bước 8: dropdown ${it.name} chọn lại được") }
        assertFalse(isRunning(camera, 8), "Bước 8: pipeline về trạng thái chưa chạy")
        finishWithBlockers()
    }

    private fun assertRunningControls(step: Int) {
        assertAll(Select.entries.map { Executable { assertFalse(verification.canChange(it), "Bước $step: dropdown ${it.name} khóa") } })
        assertNotUsable(Button.START, step)
        assertColor("#8EC5FF", verification.button(Button.START)?.paint?.background, "Bước $step: nền Start Pipeline")
        assertEquals(true, verification.button(Button.STOP)?.enabled, "Bước $step: Stop Pipeline bấm được")
    }

    @Test
    @Tag("TCFACE_010") @Tag("HappyCase")
    @DisplayName("TCFACE_010 Xác minh danh sách \"Recent recognitions on this camera\": chỉ lượt của camera đang chọn, tối đa 5 dòng mới nhất ở trên, giờ hh:mm:ss, nhãn kết quả đúng màu, trùng 5 dòng đầu ở Access Log của camera đó; nút làm mới tải lại danh sách.")
    fun TCFACE_010() {
        val camera = faceCamera()
        if (rowsOf(api { accessLog(6, camera.code) }, 1, "API nhật ký").size < 6) blocked(1, "camera cần ít nhất 6 lượt nhận dạng")
        openModule()
        chooseCamera(camera)
        assertTrue(verification.waitForRecent(OPEN_LIMIT), "Bước 1: khối nhận dạng gần đây mở")
        assertAll(
            { assertColor(BLUE, verification.recentIconColor(), "Bước 2: icon nhịp") },
            { assertEquals(Panel.RECENT.en, verification.titleText(Panel.RECENT), "Bước 2: tiêu đề khối") },
            { assertColor(GRAY_TEXT, verification.refreshIconColor(), "Bước 2: icon làm mới") },
            { assertTrue(leftOf(verification.titleBox(Panel.RECENT), verification.refreshBox()), "Bước 2: nút làm mới ở góc phải") },
        )
        assertTrue(face.waitUntil(OPEN_LIMIT) { verification.recentRows().size == RECENT_ROWS }, "Bước 3: hiện 5 dòng")
        val rows = verification.recentRows()
        assertAll(rows.flatMapIndexed { index, row ->
            val place = "dòng ${index + 1}"
            listOf(
                Executable { assertTrue(row.hasImage, "Bước 3: $place có ảnh nhỏ") },
                Executable { assertTrue(row.time.matches(CLOCK_TEXT), "Bước 3: $place có giờ hh:mm:ss") },
                Executable { if (row.badge == FaceVerificationPage.UNKNOWN) assertNobody(row.name, 3, "lượt Unknown ở $place") },
                Executable { if (row.badge == FaceVerificationPage.APPROVED) assertFalse(isNobody(row.name), "Bước 3: $place có tên") },
                Executable { assertTrue(row.badge in RESULT_TAGS, "Bước 4: chữ trạng thái ở $place") },
                Executable { RESULT_TAGS[row.badge]?.let { assertPaint(it.take(2), row.badgePaint, "Bước 4: nhãn ${row.badge} ở $place") } },
                Executable { assertColor(GRAY_TEXT, row.timeColor, "Bước 4: giờ ở $place") },
                Executable { assertTrue(row.timeMonospace, "Bước 4: giờ ở $place là chữ đơn cách") },
            )
        })
        (RESULT_TAGS.keys - rows.map { it.badge }.toSet()).forEach { block("Bước 4 cần 5 lượt gần nhất có cả lượt $it để kiểm nhãn") }
        assertRecentMatchesApi(rows, camera, 5)
        val refresh = verification.refresh(FaceApiClient.ACCESS_LOG)
        assertNotNull(refresh, "Bước 6: có request GET ${FaceApiClient.ACCESS_LOG}")
        assertAll(
            { assertEquals(camera.code, refresh.query["cameraId"], "Bước 6: request có cameraId của camera") },
            { assertEquals(200, refresh.status, "Bước 6: request trả 200") },
            { assertTrue(face.waitUntil { verification.recentRows().map { it.key } == rows.map { it.key } }, "Bước 6: danh sách không đổi khi không có lượt mới") },
        )
        openLog(7)
        if (accessLog.hasSearch()) {
            settleLog { accessLog.search(camera.code) }
            assertTrue(accessLog.rows().all { it.text(FaceLogPage.CAMERA) == camera.code }, "Bước 7: bảng chỉ còn lượt của camera đã gõ")
        } else {
            block("Bước 7 cần chốt: Access Log không có ô tìm để gõ mã camera; 5 lượt của camera vẫn được so theo cột CAMERA")
        }
        val shown = logWalk().rows().filter { it.text(FaceLogPage.CAMERA) == camera.code }.take(RECENT_ROWS).map(::passKey).toList()
        assertSame(rows.map { passKey(it.name, it.time, it.badge) }, shown, "Bước 7: 5 dòng mới nhất của camera ở Access Log trùng danh sách gần đây (tên, giờ, kết quả)")
        finishWithBlockers()
    }

    private fun assertRecentMatchesApi(rows: List<FaceVerificationPage.Recent>, camera: FaceCamera, step: Int) {
        val entries = logEntries(api { accessLog(RECENT_ROWS, camera.code) }, step) ?: return
        val times = entries.map { it.time(LogField.TIME) }
        assertAll(
            { assertEquals(times.sortedByDescending { it }, times, "Bước $step: API trả lượt mới nhất trước") },
            { assertTrue(entries.all { it.text(LogField.CAMERA) == camera.code }, "Bước $step: 5 lượt đều của camera") },
            { assertEquals(times.map { it?.let(TimeText::vietnamLines)?.last() }, rows.map { it.time }, "Bước $step: giờ 5 dòng") },
            { assertEquals(entries.map { it.text(LogField.STATUS)?.lowercase() }, rows.map { it.badge.lowercase() }, "Bước $step: kết quả 5 dòng") },
        )
        // Lượt không gắn hồ sơ: trang có thể ghi chữ thay cho tên, API có thể để trống.
        assertSame(entries.map { personOf(it) }, rows.map { if (isNobody(it.name)) "" else it.name }, "Bước $step: tên người 5 dòng")
    }

    @Test
    @Tag("TCFACE_013") @Tag("SecurityPermissionCase")
    @DisplayName("TCFACE_013 Operator xem, chọn camera, làm mới được; Start, Stop, Face placement zone mờ")
    fun TCFACE_013() {
        requireDedicatedPipeline()
        requireDefaultOperator()
        val camera = faceCamera()
        openModule(Role.OPERATOR)
        boxes(1)
        chooseCamera(camera, 2)
        assertTrue(verification.waitForLiveVideo(OPEN_LIMIT), "Bước 2: khung trực tiếp phát video")
        assertTrue(verification.showsCamera(camera.code), "Bước 2: khung trực tiếp của camera đã chọn")
        val refresh = verification.refresh(FaceApiClient.ACCESS_LOG)
        assertEquals(200, refresh?.status, "Bước 3: danh sách gần đây tải lại, không báo lỗi quyền")
        Button.entries.forEach { assertNotUsable(it, 4) }
        keepPipeline(camera, running = false)
        val startWrites = issueStart { writesDuring { verification.press(Button.START) } }
        assertAll(
            { assertEquals(emptyList<String>(), startWrites, "Bước 5: bấm Start Pipeline không gửi request ghi") },
            { assertEquals(null, verification.runningFrame(), "Bước 5: không có khung đang chạy") },
            { assertFalse(isRunning(camera, 5), "Bước 5: pipeline không bật") },
        )
        val zoneWrites = writesDuring { verification.press(Button.PLACEMENT_ZONE) }
        assertAll(
            { assertFalse(dialog.isOpen(), "Bước 6: hộp vùng đặt mặt không mở") },
            { assertEquals(emptyList<String>(), zoneWrites, "Bước 6: không gửi request ghi") },
        )
        devCall("SF_TCFACE_API_START", 7, mapOf("cameraId" to camera.code))?.let { call ->
            issueStart { assertForbidden(call, 7, "API bật pipeline") }
            assertFalse(face.waitUntil(startRemaining()) { isRunning(camera, 7) }, "Bước 7: pipeline không bật")
        }
        assertEquals(PipelineState.STOPPED, pipeline(camera, 8, Role.OPERATOR), "Bước 8: Operator đọc được trạng thái chưa chạy")
        finishWithBlockers()
    }

    private companion object {
        const val RUNNING_TEXT = "The pipeline is running on this camera"
        const val RECENT_ROWS = 5
        val RUNNING_FRAME = listOf("#F0FDF4", "#016630", "#B9F8CF")
    }
}
