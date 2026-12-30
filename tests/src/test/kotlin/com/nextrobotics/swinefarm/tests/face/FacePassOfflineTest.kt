package com.nextrobotics.swinefarm.tests.face

import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.tests.support.FaceZones
import com.nextrobotics.swinefarm.tests.support.OfflineConfig
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.opentest4j.TestAbortedException
import java.time.Duration
import java.time.Instant

/** Hạn thời gian của lượt, event và cách nhận biết camera chưa có vùng, thử bằng đồng hồ và response tự đặt. */
class FacePassOfflineTest {
    private val config = OfflineConfig()
    private val entered: Instant = Instant.parse("2026-12-27T01:00:00Z")
    private var clock = entered

    @Test
    fun unknownRequiresVisiblePaintButNoFixedShade() {
        assertTrue(visibleUnknownTag(0.4, 1))
        assertTrue(visibleUnknownTag(1, 0.7))
        assertFalse(visibleUnknownTag(0, 1))
        assertFalse(visibleUnknownTag(1, 0))
    }

    @AfterEach
    fun restore() = config.restore()

    private fun at(seconds: Long) {
        clock = entered.plusSeconds(seconds)
    }

    @Test
    @DisplayName("Lượt hiện ở giây thứ 6: chỉ trễ với ca có hạn 5 giây, không trễ với ca TC không đặt hạn")
    fun limitBelongsToTheCase() {
        val strict = Live("lượt mới", limitMs = 5_000, now = { clock }) { clock >= entered.plusSeconds(6) }
        val free = Live("lượt mới", limitMs = 30_000, now = { clock }) { clock >= entered.plusSeconds(6) }
        listOf(1L, 6L, 9L).forEach { at(it); strict.observe(); free.observe() }
        assertAll(
            { assertFalse(strict.inTime(entered)) },
            { assertTrue(free.inTime(entered)) },
            { assertEquals(6000L, free.elapsed(entered)) },
            { assertFalse(Live("chưa hiện", 5_000) { false }.apply { observe() }.inTime(entered)) },
        )
    }

    @Test
    @DisplayName("Lượt hiện ở giây thứ 29 vẫn đạt khi TC không đặt hạn, thời gian thực tế có trong báo cáo; chưa hiện thì ghi chưa thấy")
    fun slowPassIsVisibleInTheReport() {
        val slow = Live("lượt mới", limitMs = 30_000, now = { clock }) { clock >= entered.plusSeconds(29) }
        assertEquals("chưa thấy", slow.took(entered))
        listOf(1L, 29L, 30L).forEach { at(it); slow.observe() }
        val watch = EventWatch(Duration.ofMillis(500), { clock }) { if (clock >= entered.plusSeconds(4)) setOf("moi") else emptySet() }
        clock = entered.plusMillis(4_200); watch.observe()
        assertAll(
            { assertTrue(slow.inTime(entered)) },
            { assertEquals("29.0 giây", slow.took(entered)) },
            { assertEquals("chưa thấy", watch.took("khac", entered)) },
        )
    }

    @Test
    @DisplayName("So dữ liệu của người thật bị lệch thì báo lỗi nhưng thông báo không có giá trị nào")
    fun mismatchHidesPersonalData() {
        assertSameUnprinted(listOf("Người 1", "08:00:00"), listOf("Người 1", "08:00:00"), "lượt cũ")
        val message = assertThrows(AssertionError::class.java) { assertSameUnprinted("Người 1", "Người 2", "tên của lượt") }.message.orEmpty()
        assertAll({ assertTrue("tên của lượt" in message) }, { assertFalse("Người 1" in message || "Người 2" in message, message) })
    }

    @Test
    @DisplayName("Event có trên API ở giây thứ 3 thì đúng hạn dù lượt hiện trên trang muộn hơn; ở giây thứ 7 thì trễ; event cũ không tính")
    fun eventIsTimedOnItsOwn() {
        var ids = setOf("cu")
        val watch = EventWatch(Duration.ofMillis(500), { clock }) { ids }
        at(1); watch.observe()
        ids = ids + "som"
        at(3); watch.observe()
        ids = ids + "muon"
        at(7); watch.observe()
        assertAll(
            { assertTrue(watch.inTime("som", entered, 5_000)) },
            { assertFalse(watch.inTime("muon", entered, 5_000)) },
            { assertFalse(watch.inTime("cu", entered, 5_000), "event có trước lượt") },
            { assertEquals(setOf("cu"), watch.old) },
        )
    }

    @Test
    @DisplayName("API events không bị hỏi dồn trong lúc chờ người thao tác")
    fun eventsAreAskedAtAPace() {
        var asked = 0
        val watch = EventWatch(Duration.ofMillis(500), { clock }) { asked++; emptySet() }
        repeat(10) { step -> clock = entered.plusMillis(step * 100L); watch.observe() }
        assertEquals(3, asked, "1 lần lấy mốc, 2 lần trong 1 giây")
    }

    @Test
    @DisplayName("Khai sai tên trường vùng thì Blocked trước khi vẽ, không coi camera có vùng thật là chưa có vùng")
    fun wrongRoiFieldsStopBeforeDrawing() {
        val drawn = ApiResult(200, """{"roi":{"x":10,"y":10,"w":30,"h":40}}""")
        config.set("SF_TCFPZ_SCALE" to "100", "SF_TCFACE_ROI_FIELDS" to "roi.left|roi.top|roi.width|roi.height")
        assertNull(FaceZones.savedIn(drawn, 1), "đọc bằng tên sai thì vùng có thật cũng ra trống")
        assertThrows(TestAbortedException::class.java) { FaceZones.requireReadable(drawn, 1) }
        config.set("SF_TCFACE_ROI_FIELDS" to "roi.x|roi.y|roi.w|roi.h")
        FaceZones.requireReadable(drawn, 1)
        assertAll(
            { assertEquals(listOf(10.0, 10.0, 30.0, 40.0), FaceZones.savedIn(drawn, 1)?.values) },
            { assertNull(FaceZones.savedIn(ApiResult(200, """{"roi":{"x":null,"y":null,"w":null,"h":null}}"""), 1)) },
            { assertNull(FaceZones.savedIn(ApiResult(200, """{"roi":null}"""), 1)) },
            { assertThrows(TestAbortedException::class.java) { FaceZones.savedIn(ApiResult(200, """{"roi":{"x":10,"y":10}}"""), 1) } },
        )
    }
}
