package com.nextrobotics.swinefarm.tests.playback

import com.nextrobotics.swinefarm.pages.camera.CameraPlaybackPage.ClockMark
import com.nextrobotics.swinefarm.tests.support.near
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import java.time.LocalTime
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.abs

@Tag("TCCPB")
class PlaybackCalendarTest : PlaybackTestSupport() {
    @Test
    @Tag("TCCPB_004")
    @Tag("HappyCase")
    @DisplayName("TCCPB_004 Xác minh 48 ô và trạng thái Dòng thời gian ngày hôm nay")
    fun TCCPB_004() {
        requireTime(LocalTime.of(2, 0))
        val camera = continuousCamera()
        login()
        openPlayback()
        chooseCamera(camera, 1)
        assertDate(1, today)
        awaitSlots(1)
        val slots = playback.slots()
        val legend = playback.legendStyles()
        val mark = playback.clockMark()
        val now = ZonedDateTime.now(VIETNAM).toLocalTime()

        assertAll(
            { assertTrue(playback.playIconVisible() && !playback.progressVisible() && !playback.controlsVisible(),
                "Bước 2: icon phát, chưa có thanh tiến độ và nút điều khiển") },
            { assertTrue(playback.timelineHeading()?.endsWith(dateLabel(today)) == true && playback.legendLabels().size == 4,
                "Bước 3: tiêu đề có ngày hôm nay và bốn chú thích") },
            { assertEquals(4, legend.size, "Bước 4: có bốn ô mẫu màu") },
            { assertColor(RECORDED, legend.getOrNull(0)?.background, "Bước 4: màu có bản ghi") },
            { assertColor(EMPTY, legend.getOrNull(1)?.background, "Bước 4: màu không có bản ghi") },
            { assertColor(PLAYING, legend.getOrNull(2)?.background, "Bước 4: màu đang phát") },
            { assertTrue(legend.getOrNull(3)?.dashed == true, "Bước 4: viền nét đứt chưa tới") },
            { assertEquals((0 until 48).map(::slotRange), slots.map { it.label.substringBefore(" · ") },
                "Bước 5: đúng 48 khung giờ nửa tiếng phủ đủ 24 giờ") },
            { assertEquals((0..24 step 2).map { "%02dh".format(it) }, playback.timelineTicks(),
                "Bước 5: mốc cách nhau 2 giờ từ 00 đến 24") },
            { assertCurrentMarker(mark, now, 6) },
            { assertTrue(slots.withIndex().filter { it.index * 30 * 60 > now.toSecondOfDay() }.all { it.value.style.dashed },
                "Bước 7: ô bắt đầu sau giờ hiện tại có viền nét đứt") },
            { assertTrue(slots.withIndex().filter { (it.index + 1) * 30 * 60 < now.toSecondOfDay() }
                .all { it.value.style.background.matches(RECORDED) }, "Bước 7: ô đã kết thúc màu có bản ghi") },
            { assertEquals(slots.count { it.style.background.matches(RECORDED) }, recordedCount(),
                "Bước 8: số đoạn có bản ghi bằng số ô nền #2B7FFF") },
        )
        assertSelectedInstructions(2)
        assertEquals("${englishLabel("TIMELINE_TITLE", 3)} · ${dateLabel(today)}",
            playback.timelineHeading(), "Bước 3: tiêu đề Dòng thời gian EN")
        assertEquals(listOf("RECORDED", "EMPTY", "PLAYING", "UPCOMING").map { englishLabel(it, 3) },
            playback.legendLabels(), "Bước 3: nhãn bốn chú thích EN")
        val count = slots.count { it.style.background.matches(RECORDED) }
        val countLabel = englishLabel("RECORDING_COUNT", 8).replace("{count}", count.toString())
        assertTrue(countLabel in playback.timelineFootnotes(), "Bước 8: nhãn EN của số đoạn")
    }

    @Test
    @Tag("TCCPB_009")
    @Tag("HappyCase")
    @DisplayName("TCCPB_009 Xác minh khối Ngày và đổi Dòng thời gian theo ngày chọn")
    fun TCCPB_009() {
        requireFixture(today.dayOfMonth >= 3, 1, "chạy từ ngày 3 của tháng")
        val camera = continuousCamera()
        login()
        openPlayback()
        chooseCamera(camera, 1)
        awaitSlots(1)
        assertDate(1, today)
        assertAll(
            { assertEquals(today.format(MONTH_EN), playback.monthHeading(), "Bước 2: lịch ở tháng và năm hiện tại") },
            { assertTrue(playback.monthNavigationVisible(), "Bước 2: hai nút chuyển tháng") },
            { assertEquals("Sunday", playback.firstWeekdayName(), "Bước 2: cột đầu là Chủ nhật") },
            { assertTrue(playback.retentionNote()?.let { "72" in it && "UTC+7" in it } == true,
                "Bước 2: ghi chú giữ 72 giờ và giờ UTC+7") },
            { assertSelected(today, 3) },
        )
        val yesterday = today.minusDays(1)
        selectDate(4, yesterday)
        assertSelected(yesterday, 4)
        assertFalse(playback.day(today).selected || playback.day(today).style.background.matches(BLUE),
            "Bước 4: hôm nay trở về nền thường")
        assertTrue(playback.waitUntil { recordedCount() == 48 }, "Bước 5: số đoạn có bản ghi là 48")
        val previous = playback.slots()
        assertTrue(previous.size == 48 && previous.all { it.style.background.matches(RECORDED) && !it.style.dashed },
            "Bước 5: cả 48 ô có nền #2B7FFF và không có viền nét đứt")
        selectDate(6, today.minusDays(2))
        assertTrue(playback.waitUntil { playback.slots().any { it.style.background.matches(RECORDED) } },
            "Bước 6: hôm kia có ô có bản ghi")
        selectDate(7, today)
        assertNotNull(playback.clockMark(), "Bước 7: hôm nay có vạch giờ")
        assertColor(NOW_RED, playback.clockMark()?.color, "Bước 7: vạch giờ màu đỏ")
        val time = ZonedDateTime.now(VIETNAM).toLocalTime()
        assertTrue(playback.slots().withIndex().any { it.index * 1_800 > time.toSecondOfDay() && it.value.style.dashed },
            "Bước 7: có ô nét đứt sau giờ hiện tại")
        assertEquals(englishLabel("DATE_TITLE", 2) + ": " + dateLabel(today), playback.dateHeading(), "Bước 2: đầu khối ngày EN")
        assertEquals(englishLabel("RETENTION", 2), playback.retentionNote(), "Bước 2: ghi chú EN")
    }

    @Test
    @Tag("TCCPB_010")
    @Tag("EdgeCase")
    @DisplayName("TCCPB_010 Xác minh thời hạn ngày chọn và điều hướng tháng")
    fun TCCPB_010() {
        requireFixture(today.dayOfMonth in 4 until today.lengthOfMonth(), 1,
            "ngày chạy ${dateLabel(today)} ngoài điều kiện ngày 4 đến áp chót. Ngày 1–2 cần Rin chốt bước 8 vì tháng trước còn ngày hợp lệ theo bước 2")
        val camera = continuousCamera()
        login()
        openPlayback()
        chooseCamera(camera, 1)
        awaitSlots(1)
        assertDate(1, today)
        val currentMonth = today.format(MONTH_EN)
        val pastMonth = today.minusMonths(1).format(MONTH_EN)
        assertEquals(currentMonth, playback.monthHeading(), "Bước 1: lịch ở tháng hiện tại")

        val earliest = today.dayOfMonth - 2
        val dates = playback.monthDays()
        assertEquals(today.lengthOfMonth(), dates.size, "Bước 2: lấy đủ ngày trong tháng")
        val todayNumber = today.dayOfMonth
        val misstyled = dates.filter {
            val enabled = it.number in earliest..todayNumber
            it.disabled == enabled || it.style.text.matches(DIM) == enabled
        }
        val tomorrow = today.plusDays(1)
        val expired = today.minusDays(3)
        assertAll(
            { assertTrue(misstyled.isEmpty(), "Bước 2: chỉ hôm nay, hôm qua và hôm kia có chữ thường và chọn được") },
            { assertColor(DIM, playback.day(tomorrow).style.text, "Bước 3: màu chữ ngày mai") },
            { assertColor(DIM, playback.day(expired).style.text, "Bước 3: màu chữ ngày quá hạn") },
        )
        playback.selectDay(tomorrow, attemptDisabled = true)
        assertDate(4, today)
        playback.selectDay(expired, attemptDisabled = true)
        assertDate(5, today)
        for (day in listOf(today.minusDays(2), today.minusDays(1), today)) selectDate(6, day)
        assertColor(DIM, playback.nextMonthStyle().text, "Bước 7: nút tháng sau mờ tại tháng hiện tại")
        assertTrue(playback.nextMonthDisabled(), "Bước 7: nút tháng sau bị vô hiệu hóa")
        playback.changeMonth(next = true, attemptDisabled = true)
        assertEquals(currentMonth, playback.monthHeading(), "Bước 7: không nhảy sang tháng tương lai")
        playback.changeMonth(next = false)
        assertEquals(pastMonth, playback.monthHeading(), "Bước 8: lịch sang tháng trước")
        val pastDays = playback.monthDays()
        assertTrue(pastDays.size == today.minusMonths(1).lengthOfMonth() && pastDays.all { it.disabled && it.style.text.matches(DIM) },
            "Bước 8: toàn bộ ngày tháng trước mờ và không chọn được")
        assertTrue(!playback.nextMonthDisabled() && !playback.nextMonthStyle().text.matches(DIM),
            "Bước 8: nút tháng sau không còn mờ")
        playback.changeMonth(next = true)
        assertEquals(currentMonth, playback.monthHeading(), "Bước 9: lịch về tháng hiện tại")
        assertDate(9, today)
        assertTrue(playback.day(today).selected, "Bước 9: hôm nay vẫn được chọn")
    }

    @Test
    @Tag("TCCPB_011")
    @Tag("NegativeCase")
    @DisplayName("TCCPB_011 Xác minh ngày hợp lệ nhưng camera không có bản ghi")
    fun TCCPB_011() {
        val fixture = sparseCamera(1)
        login()
        openPlayback()
        chooseCamera(fixture.camera, 1, assertLabel = true)
        navigateCalendarTo(fixture.emptyDay)
        selectDate(2, fixture.emptyDay)
        assertSelected(fixture.emptyDay, 2)
        awaitSlots(4)
        val slots = playback.slots()
        assertAll(
            { assertEquals(NO_RECORDINGS_EN, playback.playerMessage(), "Bước 3: thông báo trong khung phát") },
            { assertFalse(playback.progressVisible() || playback.controlsVisible(), "Bước 3: không hiện điều khiển") },
            { assertTrue(slots.size == 48 && slots.all { it.style.background.matches(EMPTY) && !it.style.background.matches(RECORDED) },
                "Bước 4: cả 48 ô rỗng, không có ô có bản ghi") },
            { assertEquals(0, recordedCount(), "Bước 4: số đoạn có bản ghi bằng 0") },
        )
        playback.clickSlot(EMPTY_DAY_SLOT, attemptDisabled = true)
        val started = playback.waitUntil(1_500) { playback.video()?.paused == false }
        assertFalse(started, "Bước 5: bấm ô rỗng không phát video")
        assertEquals(NO_RECORDINGS_EN, playback.playerMessage(), "Bước 5: thông báo trong khung phát giữ nguyên")
        navigateCalendarTo(fixture.recordedDay)
        selectDate(6, fixture.recordedDay)
        assertTrue(playback.waitUntil { (recordedCount() ?: 0) > 0 &&
            playback.slots().any { it.style.background.matches(RECORDED) } }, "Bước 6: thấy ô có bản ghi")
        assertEquals(englishLabel("PICK_MESSAGE", 6), playback.playerMessage(), "Bước 6: khung phát hướng dẫn chọn đoạn")
    }

    private fun assertCurrentMarker(mark: ClockMark?, now: LocalTime, step: Int) {
        assertNotNull(mark, "Bước $step: hiện vạch giờ hiện tại")
        assertColor(NOW_RED, mark.color, "Bước $step: vạch đỏ")
        val parsed = runCatching { LocalTime.parse(mark.time, DateTimeFormatter.ofPattern("HH:mm")) }.getOrNull()
        assertNotNull(parsed, "Bước $step: nhãn giờ có dạng HH:mm")
        assertTrue(abs(parsed.toSecondOfDay() / 60 - now.toSecondOfDay() / 60) <= 1,
            "Bước $step: nhãn lệch không quá 1 phút so với giờ Việt Nam")
        assertTrue(near(mark.fraction, now.toSecondOfDay() / 86_400.0, 1.0 / 1_440),
            "Bước $step: vị trí vạch đúng tỉ lệ giờ địa phương trong ngày")
    }

    private fun slotRange(index: Int): String {
        fun boundary(halfHours: Int) = "%02d:%02d".format(halfHours / 2, halfHours % 2 * 30)
        return boundary(index) + "–" + boundary(index + 1)
    }

    companion object {
        private const val EMPTY_DAY_SLOT = "08:00–08:30"
    }
}
