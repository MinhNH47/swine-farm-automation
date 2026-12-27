package com.nextrobotics.swinefarm.tests.fmon

import com.nextrobotics.swinefarm.api.spec.MonitoringSpec
import com.nextrobotics.swinefarm.api.spec.MonitoringSpec.SavedZone
import com.nextrobotics.swinefarm.core.base.ApiResult
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.Instant
import java.time.LocalDate

/** Phần đọc dữ liệu và phép tính của nhóm TCFMON trên dữ liệu tự viết, không mở web, không gọi API. */
class MonitoringOfflineTest {
    private fun parse(ids: IntRange, service: String = "face-monitoring") = MonitoringSpec.entries(
        ApiResult(200, ids.joinToString(",", "[", "]") { id ->
            val time = if (id == 0) "16:59:59" else "17:00:00"
            val result = if (id == 1) "Denied" else if (id == 2) "approved" else "Unknown"
            """{"s":"$service","id":$id,"t":"2026-12-23T${time}Z","cam":"X","p":"QA","type":"test","r":"$result"}"""
        }), NAMES
    )

    private fun entry(fields: String) = MonitoringSpec.entries(ApiResult(200, """[{"s":"face-monitoring","id":"1","t":"2026-12-24T01:00:00Z","cam":"X","type":"test",$fields}]"""), NAMES)

    /** Lượt 0 thuộc ngày trước; lượt Unknown chỉ nằm trong tổng, không tính vào Strangers. */
    @Test
    fun countsOnlyTheVietnamDayAndKeepsUnknownOutOfStrangers() {
        assertEquals(listOf(101, 1, 1), MonitoringSpec.counts(requireNotNull(parse(0..101)), DAY))
        assertNull(MonitoringSpec.counts(requireNotNull(entry(""""p":"QA","r":"Expired"""")), DAY), "kết quả ngoài 3 giá trị")
    }

    @Test
    fun acceptsAPassWithoutAPersonOnlyWhenTheFieldExists() {
        assertAll(
            { assertEquals("", entry(""""p":null,"r":"Denied"""")?.single()?.person) },
            { assertEquals("", entry(""""p":"","r":"Denied"""")?.single()?.person) },
            { assertNull(entry(""""person":"QA","r":"Denied""""), "tên trường khai sai thì không coi là lượt để trống tên") },
        )
    }

    @Test
    fun readsTheZoneOnlyWhenEveryCornerIsReadable() {
        fun zone(corners: String) = MonitoringSpec.zone(ApiResult(200, """{"zone":$corners,"anchor":"faceCenter","minFrames":3}"""))
        val corners = listOf(listOf(0.1, 0.1), listOf(0.4, 0.1), listOf(0.4, 0.9))
        assertAll(
            { assertEquals(SavedZone(corners, "faceCenter", 3), zone("[[0.1,0.1],[0.4,0.1],[0.4,0.9]]")) },
            { assertEquals(corners, zone("""[{"x":0.1,"y":0.1},{"x":0.4,"y":0.1},{"x":0.4,"y":0.9}]""")?.corners) },
            { assertNull(zone("[[0.1,0.1],[0.4]]"), "đỉnh thiếu tọa độ") },
            { assertNull(zone("""[{"left":0.1,"top":0.1}]"""), "đỉnh khác tên trường") },
            { assertNull(zone("null")) },
            { assertNull(MonitoringSpec.zone(ApiResult(200, """{"points":[[0.1,0.1]]}""")), "khác tên trường zone thì không đọc được, không phải chưa có vùng") },
        )
    }

    @Test
    fun comparesZonesWithinOnePercentOfTheFrame() {
        fun square(size: Double, shift: Double = 0.0) = SavedZone(listOf(listOf(shift, 0.0), listOf(size, 0.0), listOf(size, size)), "faceCenter", 3)
        assertAll(
            { assertTrue(square(0.4).matches(square(0.4, 0.009))) },
            { assertFalse(square(0.4).matches(square(0.4, 0.02))) },
            { assertTrue(square(40.0).matches(square(40.0, 0.9))) },
            { assertFalse(square(40.0).matches(square(40.0, 2.0))) },
            { assertFalse(square(0.4).matches(square(0.4).copy(minFrames = 1))) },
            { assertFalse(square(0.4).matches(square(0.4).let { it.copy(corners = it.corners.dropLast(1)) })) },
        )
    }

    @Test
    fun fullWindow() {
        assertEquals(listOf("6", "7"), arrivals(requireNotNull(parse(1..5)), requireNotNull(parse(3..7))).map { it.id })
    }

    /** Danh sách giữ 5 dòng: lượt mới đẩy dòng cuối ra, hai lượt cùng giờ vẫn là hai lượt. */
    @Test
    fun countsRowsAddedOnTopOfAFixedWindow() {
        fun rows(vararg names: String) = names.map { listOf(it, "12:00:01", "R") }
        val before = rows("5", "4", "3", "2", "1")
        assertAll(
            { assertEquals(emptyList<List<String>>(), newRows(before, before)) },
            { assertEquals(rows("6"), newRows(before, rows("6", "5", "4", "3", "2"))) },
            { assertEquals(rows("7", "6"), newRows(before, rows("7", "6", "5", "4", "3"))) },
            { assertEquals(rows("5"), newRows(before, rows("5", "5", "4", "3", "2")), "lượt mới giống hệt lượt trước") },
            { assertEquals(rows("1"), newRows(emptyList(), rows("1"))) },
            { assertEquals(rows("2"), newRows(rows("1"), rows("2", "1")), "danh sách chưa đủ 5 dòng") },
        )
    }

    /** Đóng hộp ảnh mà có lượt mới: web giữ nguyên trang đang xem, hoặc dời các dòng xuống đúng số lượt mới. */
    @Test
    fun acceptsAKeptOrShiftedPage() {
        val before = listOf("5", "4", "3")
        assertAll(
            { assertTrue(isKept(before, before, 0)) },
            { assertTrue(isKept(before, before, 1), "có lượt mới mà trang giữ nguyên") },
            { assertTrue(isKept(before, listOf("6", "5", "4"), 1)) },
            { assertFalse(isKept(before, listOf("7", "6", "5"), 1), "dời nhiều hơn số lượt mới") },
            { assertFalse(isKept(before, listOf("9", "8", "7"), 0), "sang trang khác") },
        )
    }

    /** Chỉ nghi là dịch vụ khác khi bỏ trọn một loại event thì phần còn lại vừa đúng; thừa cùng loại vẫn là lỗi. */
    @Test
    fun suspectsAnotherServiceOnlyWhenOneTypeExplainsTheSurplus() {
        val expected = listOf("Critical", "Medium")
        val own = listOf("stranger" to "Critical", "unclear" to "Medium")
        assertAll(
            { assertFalse(hasOtherService(expected, own)) },
            { assertTrue(hasOtherService(expected, own + ("ppe" to "Critical"))) },
            { assertFalse(hasOtherService(expected, own + ("stranger" to "Critical"))) },
            { assertFalse(hasOtherService(expected, listOf("stranger" to "Critical")), "thiếu event") },
        )
    }

    /** Hạn 5 giây, mốc do người ghi có thể lệch 2 giây: chỉ kết luận khi phần lệch không đổi được kết quả. */
    @Test
    fun concludesTheLimitOnlyOutsideTheClockError() {
        fun after(ms: Long) = timingOf(Instant.EPOCH, Instant.EPOCH.plusMillis(ms))
        assertAll(
            { listOf(-2000L, 0, 3000).forEach { assertEquals(Timing.ON_TIME, after(it), "$it ms") } },
            { listOf(-2001L, 3001, 5000, 7000).forEach { assertEquals(Timing.UNSURE, after(it), "$it ms") } },
            { assertEquals(Timing.LATE, after(7001)) },
        )
    }

    /** Vùng PPE: chưa biết tên trường nên chỉ cần thấy một danh sách từ 3 đỉnh ở bất kỳ đâu. */
    @Test
    fun findsAPolygonOfAnotherService() {
        fun hasPolygon(body: String) = MonitoringSpec.hasPolygon(ApiResult(200, body).json)
        assertAll(
            { assertTrue(hasPolygon("""{"data":{"zones":[{"points":[[1,1],[5,1],[5,5]]}]}}""")) },
            { assertTrue(hasPolygon("""{"zone":[{"x":1,"y":1},{"x":5,"y":1},{"x":5,"y":5}]}""")) },
            { assertFalse(hasPolygon("""{"zones":[],"classes":["a","b","c"]}"""), "danh sách chữ không phải vùng") },
            { assertFalse(hasPolygon("null")) },
        )
    }

    @Test
    fun serviceAndMissingFields() {
        assertNull(parse(1..5, "faceid"))
        assertNull(MonitoringSpec.summary(ApiResult(200, "{}"), "a|b|c|d"))
        assertNull(MonitoringSpec.cornerCount(ApiResult(200, "{}")))
        assertEquals(0, MonitoringSpec.cornerCount(ApiResult(200, """{"zone":[]}""")))
    }

    private companion object {
        const val NAMES = "s|id|t|cam|p|type|r"
        val DAY: LocalDate = LocalDate.of(2026, 12, 24)
    }
}
