package com.nextrobotics.swinefarm.tests.playback

import com.nextrobotics.swinefarm.api.client.CameraApiClient
import com.nextrobotics.swinefarm.api.client.EventEvidenceClient
import com.nextrobotics.swinefarm.api.client.RecordDeleteClient
import com.nextrobotics.swinefarm.api.spec.CameraRecordingSpec
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.utils.TimeText.VN_ZONE
import com.nextrobotics.swinefarm.tests.support.DeleteRequest
import com.nextrobotics.swinefarm.tests.support.DeleteTarget
import com.nextrobotics.swinefarm.tests.support.RefusedDeletes
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import java.time.LocalTime

/** Ca có dev đổi thời hạn lưu, dọn dữ liệu hoặc làm hỏng tệp trên môi trường test. */
@Tag("TCCPB")
class PlaybackRetentionTest : PlaybackOperatorSupport() {
    @Test
    @Tag("TCCPB_013")
    @Tag("EdgeCase")
    @Tag("manual")
    @DisplayName("TCCPB_013 Xác minh video quá hạn lưu tự bị loại bỏ, video còn hạn giữ nguyên và không xóa được trước hạn")
    fun TCCPB_013() {
        val origin = qaOrigin()
        val expired = fixtureConfig("SF_CPB_FILE_EXPIRED", 2)
        val retained = fixtureConfig("SF_CPB_FILE_RETAINED", 3)
        requireFixture(expired.startsWith("/") && expired != retained, 2, "SF_CPB_FILE_EXPIRED cần là đường dẫn trên web test, khác tệp còn hạn")
        val goneCode = EnvConfig.optional(GONE_STATUS).let { if (it == null) 404 else it.toIntOrNull() }
        requireFixture(goneCode in GONE_CODES, 2, "$GONE_STATUS cần là một trong ${GONE_CODES.joinToString()}")
        val refusal = RefusedDeletes.expectedCodes(4, "SF_CPB_DELETE_STATUS", 1)
        val operator = operator(1)
        val camera = ownCamera("SF_CPB_RETENTION_CAMERA_ID", 5)
        val delete = refusedDelete(camera, retained, refusal, origin)
        val files = EventEvidenceClient(tokenOf())
        login()
        showRecordings(camera, today, 5)
        val kept = slotsColored(RECORDED).filter(::isFinished)
        requireFixture(kept.isNotEmpty(), 5, "camera cần có ít nhất một đoạn hôm nay đã ghi xong")
        requireFixture(listOf(expired, retained).all { files.download(it).status == 200 }, 1, "cả hai tệp phải đọc được (200) trước khi dọn dữ liệu")
        requireFixture(playback.opensVideoFile(retained, FILE_LIMIT_MS), 3, "tệp còn hạn phải mở được thành video trước khi dọn dữ liệu")

        runThenRestore({
            val cleanup = operator.ask("retention-shortened", 1,
                "Rút thời hạn lưu video còn 1 ngày trên môi trường test, chạy tác vụ dọn dữ liệu và chờ tác vụ xong.",
                "Video cũ hơn 1 ngày của mọi camera sẽ mất. Test gửi một lệnh DELETE vào tệp còn hạn để kiểm API từ chối.")
            operator.answer(cleanup) ?: blocked(1, "chưa có xác nhận tác vụ dọn dữ liệu đã chạy xong")
            independently(
                { assertEquals(goneCode, files.download(expired).status, "Bước 2: tệp quá hạn không còn đọc được") },
                { checkRetainedFile(files, retained, delete) },
                { checkRetainedSlots(camera, kept) },
            )
        }, { restored(operator, "retention-restored", 6, "Trả thời hạn lưu video về 30 ngày nếu đã đổi.") })
    }

    @Test
    @Tag("TCCPB_015")
    @Tag("NegativeCase")
    @Tag("manual")
    @DisplayName("TCCPB_015 Xác minh khung phát báo rõ tệp hỏng và đoạn hết hạn lưu, không quay tải mãi, đoạn khác vẫn phát")
    fun TCCPB_015() {
        val cameraId = fixtureConfig(FAULT_CAMERA, 1)
        val declared = fixtureConfig(FAULT_SLOTS, 1)
        // Dev đã làm hỏng tệp trước khi chạy, nên từ đây dừng ở đâu cũng phải yêu cầu trả lại.
        val leftover = "camera $cameraId, ngày ${dateLabel(today)}: trả lại tệp của đoạn hỏng (thứ tự hỏng|hết hạn|thường: $declared) và cấu hình thời hạn lưu"
        val operator = operator(4, leftover)
        runThenRestore({
            val (broken, expiring, normal) = faultSlots(declared)
            val camera = ownCamera(FAULT_CAMERA, 1)
            login()
            showRecordings(camera, today, 1)
            val background = playback.waitUntil { slotsColored(RECORDED).containsAll(setOf(broken, expiring, normal)) }
            assertTrue(background, "Bước 1: cả 3 đoạn $broken, $expiring, $normal có nền $RECORDED")
            val brokenNotice = openUnplayable(broken, 2)
            startsWithinTenSeconds(3, normal) { playback.clickSlot(normal) }
            assertFalse(playback.playerNotice()?.contains(brokenNotice) == true, "Bước 3: thông báo tệp hỏng đã mất")

            val document = playback.documentIdentity()
            val cleanup = operator.ask("slot-expired", 4,
                "Camera ${camera.id}, ngày ${dateLabel(today)}, đoạn $expiring: đặt thành quá hạn lưu, chạy tác vụ dọn dữ liệu và chờ xong. Không tải lại trang.")
            operator.answer(cleanup) ?: blocked(4, "chưa có xác nhận tác vụ dọn dữ liệu đã chạy xong")
            assertAll(
                { assertEquals(document, playback.documentIdentity(), "Bước 4: trang chưa tải lại") },
                { assertColor(RECORDED, playback.slot(expiring).style.background, "Bước 4: ô $expiring vẫn hiện như cũ") },
            )
            val expiredNotice = openUnplayable(expiring, 5)
            assertFalse(withoutTimes(expiredNotice) == withoutTimes(brokenNotice), "Bước 5: thông báo hết hạn lưu khác thông báo tệp hỏng")

            playback.reload()
            selectRecordings(camera, today, 6)
            assertTrue(playback.waitUntil { expiring in slotsColored(EMPTY) }, "Bước 6: ô $expiring có nền $EMPTY")
            assertNoticeText("SF_CPB_EN_FILE_BROKEN", brokenNotice, 2)
            assertNoticeText("SF_CPB_EN_FILE_EXPIRED", expiredNotice, 5)
            finishWithBlockers()
        }, { restored(operator, "recording-restored", 7, leftover) })
    }

    /**
     * Lệnh DELETE vào đúng tệp còn hạn [retained], được chuẩn bị trước khi dọn dữ liệu. Danh sách bản ghi của camera cho biết giờ bắt đầu của tệp;
     * [RefusedDeletes] chỉ chấp nhận đường dẫn khi GET phần trước `{id}` cũng trả danh sách có tệp với giờ đó, vì mã 404 cũng là từ chối.
     */
    private fun refusedDelete(camera: CameraFixture, retained: String, expected: List<Int>, origin: String): RefusedDeletes {
        val path = fixtureConfig(DELETE_PATH, 4)
        val file = retained.substringAfterLast('/')
        requireFixture(RecordDeleteClient.isRecordPath(path) && FILE_NAME.matches(file) && path.replace("{id}", file) == retained, 4,
            "$DELETE_PATH cần dạng /api/.../{id} và trỏ vào đúng tệp của SF_CPB_FILE_RETAINED")
        val target = listOf(today, today.minusDays(1)).firstNotNullOfOrNull { day ->
            val known = CameraApiClient(tokenOf()).use { it.recordings(camera.id, day) }
            CameraRecordingSpec.startOf(known, file)?.let { DeleteTarget(DELETE_PATH, file, known, listOf(it), mapOf("date" to day)) }
        } ?: blocked(4, "danh sách bản ghi hôm nay và hôm qua của camera không có tệp của SF_CPB_FILE_RETAINED")
        return RefusedDeletes.prepare(4, origin, DELETE_DISPOSABLE, tokenOf(), listOf(DeleteRequest("System Admin", tokenOf(), target)), expected)
    }

    private fun checkRetainedFile(files: EventEvidenceClient, path: String, delete: RefusedDeletes) {
        val before = files.download(path)
        assertEquals(200, before.status, "Bước 3: tệp còn hạn đọc được")
        assertTrue(playback.opensVideoFile(path, FILE_LIMIT_MS), "Bước 3: mở được video của tệp còn hạn")
        assertAll(
            { delete.sendAll() },
            { assertEquals(200 to before.bytes, files.download(path).let { it.status to it.bytes }, "Bước 4: gửi lại Request 2 vẫn trả 200, tệp còn nguyên") },
        )
    }

    private fun checkRetainedSlots(camera: CameraFixture, kept: List<String>) {
        showRecordings(camera, today, 5)
        assertTrue(playback.waitUntil { slotsColored(RECORDED).containsAll(kept) }, "Bước 5: các đoạn còn hạn của hôm nay vẫn có bản ghi")
        kept.forEach { range -> startsWithinTenSeconds(5, range) { playback.clickSlot(range) } }
        log.info("{} bước 5: đã phát {} đoạn còn hạn", testId, kept.size)
    }

    /** Bấm [range]; trong 10 giây khung phát phải đổi sang một thông báo và thôi tải. Trả thông báo đó. */
    private fun openUnplayable(range: String, step: Int): String {
        val idle = playback.playerNotice()
        val started = System.nanoTime()
        playback.clickSlot(range)
        val reported = observeWithin(playback, started, NOTICE_LIMIT_MS) {
            playback.playerNotice().let { it != null && it != idle } && !playback.loadingVisible()
        }
        val notice = playback.playerNotice()
        assertAll(
            { assertTrue(reported, "Bước $step: khung phát báo lý do trong tối đa 10 giây") },
            { assertFalse(playback.waitUntil(NO_RELOAD_MS) { playback.loadingVisible() }, "Bước $step: khung phát không quay tải mãi") },
            { assertFalse(playback.video()?.let { it.ready && !it.paused } == true, "Bước $step: đoạn $range không phát") },
        )
        assertNotNull(notice, "Bước $step: có thông báo trong khung phát")
        log.info("{} bước {}: khung phát báo \"{}\"", testId, step, notice)
        return notice
    }

    /** Hai thông báo chỉ khác giờ của đoạn thì vẫn là một thông báo. */
    private fun withoutTimes(notice: String): String = notice.filterNot(Char::isDigit)

    private fun assertNoticeText(key: String, notice: String, step: Int) {
        val expected = EnvConfig.optional(key) ?: return block("Bước $step cần dev xác nhận $key (chữ trong khung phát)")
        assertTrue(notice.contains(expected), "Bước $step: khung phát phải ghi \"$expected\", đang ghi \"$notice\"")
    }

    /** 3 đoạn khác nhau của hôm nay, đã ghi xong, theo thứ tự hỏng, hết hạn, thường. */
    private fun faultSlots(declared: String): List<String> {
        val slots = declared.split('|').map { it.trim().replace('-', '–') }
        val ranges = (0 until 48).map(::slotRange)
        requireFixture(slots.size == 3 && slots.distinct().size == 3 && slots.all { it in ranges && isFinished(it) }, 1,
            "$FAULT_SLOTS cần 3 ô 30 phút khác nhau đã ghi xong của hôm nay, thứ tự hỏng|hết hạn|thường")
        return slots
    }

    private fun isFinished(range: String): Boolean =
        today.atTime(LocalTime.parse(range.substringBefore('–'))).plusSeconds(SLOT_SECONDS.toLong()).atZone(VN_ZONE).toInstant() <= finishedSlots

    private fun restored(operator: OperatorWatch, label: String, step: Int, detail: String) {
        operator.answer(operator.ask(label, step, detail))
            ?: blocked(step, "chưa có xác nhận đã trả lại, môi trường test có thể chưa về trạng thái đầu")
    }

    companion object {
        private const val GONE_STATUS = "SF_CPB_FILE_GONE_STATUS"
        private const val DELETE_PATH = "SF_CPB_API_DELETE_FILE"
        private const val DELETE_DISPOSABLE = "SF_CPB_FILE_DELETE_DISPOSABLE"
        private const val FAULT_CAMERA = "SF_CPB_FAULT_CAMERA_ID"
        private const val FAULT_SLOTS = "SF_CPB_FAULT_SLOTS"

        /** Mã báo tệp không còn; mã khác như 200, 403 hoặc 500 không chứng minh được là đã dọn. */
        private val GONE_CODES = setOf(404, 410)
        private const val NOTICE_LIMIT_MS = 10_000L
        private const val NO_RELOAD_MS = 3_000L
        private const val FILE_LIMIT_MS = 120_000L
        private val FILE_NAME = Regex("[A-Za-z0-9._~-]+")
    }
}
