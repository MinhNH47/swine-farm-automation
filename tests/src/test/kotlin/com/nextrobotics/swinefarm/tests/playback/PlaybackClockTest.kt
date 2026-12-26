package com.nextrobotics.swinefarm.tests.playback

import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.utils.TimeText.VN_ZONE
import com.nextrobotics.swinefarm.tests.support.InstallationCheckpoints
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import java.time.LocalDateTime
import kotlin.math.abs

@Tag("TCCPB")
class PlaybackClockTest : PlaybackOperatorSupport() {
    /** [step] là bước phát tới mốc, [compareStep] là bước so giờ. */
    private class Mark(val name: String, val camera: CameraFixture, val time: LocalDateTime, val step: Int, val compareStep: Int = step)

    @Test
    @Tag("TCCPB_016")
    @Tag("AccuracyAcceptanceCase")
    @Tag("manual")
    @Tag("real-data")
    @DisplayName("TCCPB_016 Xác minh giờ trên video xem lại lệch tối đa 5 giây so với đồng hồ chuẩn ở camera IP và camera analog")
    fun TCCPB_016() {
        requireFixture(!EnvConfig.headless, 1, "đặt SF_HEADLESS=false để người kiểm đọc được đồng hồ trong hình")
        requireFixture(EnvConfig.boolean("SF_CPB_NTP_CONFIRMED", false), 1, "dev xác nhận máy Edge, camera và đầu ghi đã đồng bộ NTP bằng SF_CPB_NTP_CONFIRMED=true")
        val checkpoints = checkpoints(2)
        val marks = marks()
        login()
        val offsets = linkedMapOf<String, Long>()
        independently(*marks.map { mark -> { offsets[mark.name] = compare(mark, checkpoints) } }.toTypedArray())
        assertAll(
            { assertEquals(marks.map { it.name }, offsets.keys.toList(), "Bước 6: đủ 4 độ lệch") },
            { assertTrue(offsets.values.all { abs(it) <= LIMIT_SECONDS }, "Bước 6: không độ lệch nào quá $LIMIT_SECONDS giây, đang có $offsets") },
        )
        log.info("{} bước 6: độ lệch theo giây {}", testId, offsets)
    }

    /** Phát tới mốc, dừng hình, chờ người kiểm ghi giờ trên đồng hồ. Trả độ lệch tính bằng giây. */
    private fun compare(mark: Mark, checkpoints: InstallationCheckpoints): Long {
        showRecordings(mark.camera, mark.time.toLocalDate(), mark.step)
        val range = slotOf(mark.time.toLocalTime())
        assertColor(RECORDED, playback.slot(range).style.background, "Bước ${mark.step}: ô $range có bản ghi")
        startsWithinTenSeconds(mark.step, range) { playback.clickSlot(range) }
        // Đồng hồ được giữ trong hình 30 giây từ đầu phút của mốc.
        dragTo(mark.step, range, mark.time.plusSeconds(INTO_MARK), mark.time..mark.time.plusSeconds(HOLD_SECONDS))
        pauseAndObserve(mark.compareStep)
        val shown = overlayTime()
        assertNotNull(shown, "Bước ${mark.compareStep}: đọc giờ ở góc video")

        val request = checkpoints.request("clock-${mark.name}", listOf(
            "Mốc ${mark.name}, camera ${mark.camera.id}: video đang dừng, giờ ở góc ${shown.format(CLOCK_DATE)}.", ClockReading.NOTE))
        log.info("{} bước {}: chờ kết quả đọc đồng hồ {}", testId, mark.compareStep, request.label)
        var reported: String? = null
        val reading = poll(ACTION_LIMIT) {
            ClockReading.read(request) { text -> if (text != reported) log.warn("{}: tệp kết quả sai dạng: {}", testId, text).also { reported = text } }
        } ?: blocked(mark.compareStep, "chưa có kết quả đọc đồng hồ ở mốc ${mark.name}")
        assertTrue(playback.video()?.paused == true && overlayTime() == shown, "Bước ${mark.compareStep}: video vẫn dừng ở khung hình đã đọc")
        val actual = reading.time
        assertNotNull(actual, "Bước ${mark.step}: thấy đồng hồ trong hình ở mốc ${mark.name}")
        val offset = ClockReading.offsetSeconds(shown.toLocalTime(), actual)
        log.info("{} bước {}: mốc {} góc video {}, đồng hồ {}, lệch {} giây", testId, mark.compareStep, mark.name, shown, actual, offset)
        assertTrue(abs(offset) <= LIMIT_SECONDS, "Bước ${mark.compareStep}: mốc ${mark.name} lệch $offset giây, tối đa $LIMIT_SECONDS giây")
        return offset
    }

    /** 4 mốc M1 đến M4: hai mốc đầu của camera IP, hai mốc sau của camera analog, mỗi camera hai ngày khác nhau trong 7 ngày gần nhất. */
    private fun marks(): List<Mark> {
        val times = fixtureConfig(MARKS, 1).split('|').map { runCatching { LocalDateTime.parse(it.trim()) }.getOrNull() }.filterNotNull()
        val recent = today.minusDays(6)..today
        requireFixture(times.size == 4 && times.all { it.toLocalDate() in recent && it.second == 0 && it.plusMinutes(1) <= LocalDateTime.now(VN_ZONE) }, 1,
            "$MARKS cần 4 mốc yyyy-MM-ddTHH:mm trong 7 ngày gần nhất, theo thứ tự M1|M2|M3|M4")
        requireFixture(times[0].toLocalDate() != times[1].toLocalDate() && times[2].toLocalDate() != times[3].toLocalDate(), 1,
            "hai mốc của cùng một camera cần ở hai ngày khác nhau")
        requireFixture(fixtureConfig(IP_CAMERA, 1) != fixtureConfig(ANALOG_CAMERA, 1), 1, "cần một camera IP và một camera analog khác nhau")
        val ip = configuredCamera(IP_CAMERA, 1)
        val analog = configuredCamera(ANALOG_CAMERA, 4)
        return listOf(
            Mark("M1", ip, times[0], step = 1, compareStep = 2), Mark("M2", ip, times[1], step = 3),
            Mark("M3", analog, times[2], step = 4), Mark("M4", analog, times[3], step = 5),
        )
    }

    companion object {
        private const val IP_CAMERA = "SF_CPB_IP_CAMERA_ID"
        private const val ANALOG_CAMERA = "SF_CPB_ANALOG_CAMERA_ID"
        private const val MARKS = "SF_CPB_CLOCK_MARKS"
        private const val LIMIT_SECONDS = 5L
        private const val INTO_MARK = 10L
        private const val HOLD_SECONDS = 30L
    }
}
