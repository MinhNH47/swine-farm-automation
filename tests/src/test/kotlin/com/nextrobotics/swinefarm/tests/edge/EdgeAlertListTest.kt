package com.nextrobotics.swinefarm.tests.edge

import com.nextrobotics.swinefarm.core.base.ApiResult
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import java.time.Duration
import java.time.Instant

/** Kiểm cách nhận ra cảnh báo của máy Edge trong danh sách event, không gọi API. */
class EdgeAlertListTest {
    @Test
    @DisplayName("Đọc tên, mức, trạng thái, giờ từ JSON danh sách event")
    fun readsEventList() {
        val body = """{"items":[{"id":"EVT-9","eventType":"$GPU","severity":"HIGH","status":"new","ts":"2026-12-26T07:00:05Z"},
            {"eventType":"$GPU"}],"total":2,"limit":50,"offset":0}"""
        assertEquals(listOf(EdgeAlert("EVT-9", setOf(GPU), "High", "New", START.plusSeconds(5))), EdgeAlert.listOf(ApiResult(200, body)))
    }

    @Test
    @DisplayName("Event có sẵn từ trước, event tên khác không bị nhận là cảnh báo của lượt chạy")
    fun onlyNewAlertsCount() {
        val since = AlertsSince(listOf(alert("3", GPU), alert("2", "Camera Offline"), alert("1", GPU)), setOf("1"), setOf(GPU, DISK), 50)
        assertEquals(listOf("3"), since.alerts.map { it.id })
        assertTrue(since.complete)
    }

    @Test
    @DisplayName("Cảnh báo sinh thêm bị phát hiện dù khác mức")
    fun repeatedAlertIsFound() {
        val since = AlertsSince(listOf(alert("4", GPU, "Medium"), alert("3", DISK), alert("2", GPU), alert("1", GPU)), setOf("1"), setOf(GPU, DISK), 50)
        assertEquals(listOf("4"), since.alerts.map { it.id } - setOf("2", "3"))
    }

    @Test
    @DisplayName("Danh sách đầy mà không còn event cũ thì có thể đã thiếu cảnh báo")
    fun fullListWithoutOldEventsIsIncomplete() {
        val full = (1..3).map { alert("$it", "Camera Offline") }
        assertAll(
            { assertFalse(AlertsSince(full, setOf("0"), setOf(GPU), 3).complete, "đầy, không còn event cũ") },
            { assertTrue(AlertsSince(full, setOf("1"), setOf(GPU), 3).complete, "còn event cũ") },
            { assertTrue(AlertsSince(full, emptySet(), setOf(GPU), 50).complete, "chưa đầy") },
        )
    }

    @Test
    @DisplayName("Không thấy cảnh báo High trong danh sách thiếu thì chưa kết luận là web không báo")
    fun incompleteListGivesNoVerdict() {
        val full = (1..3).map { alert("$it", "Camera Offline") }
        assertAll(
            { assertNull(AlertsSince(full, setOf("0"), setOf(GPU), 3).hasHigh, "danh sách đầy, không còn event cũ") },
            { assertEquals(false, AlertsSince(full, setOf("1"), setOf(GPU), 3).hasHigh, "đủ danh sách mà không có") },
            { assertEquals(false, AlertsSince(listOf(alert("4", GPU, "Medium")), setOf("0"), setOf(GPU), 50).hasHigh, "có nhưng khác mức") },
            { assertEquals(true, AlertsSince(full + alert("4", GPU), setOf("0"), setOf(GPU), 4).hasHigh, "đã thấy thì không cần đủ danh sách") },
        )
    }

    @Test
    @DisplayName("Giờ của event khớp giờ sự cố trong giới hạn")
    fun matchesIncidentTime() {
        fun matches(time: Instant?) = alert("1", GPU).copy(time = time).matchesTime(START, Duration.ofSeconds(60))
        assertAll(
            { assertTrue(matches(START.plusSeconds(60)), "đúng hạn") },
            { assertTrue(matches(START.minusSeconds(30)), "giờ chỉ ghi tới phút") },
            { assertFalse(matches(START.plusSeconds(61)), "quá hạn") },
            { assertFalse(matches(START.minusSeconds(61)), "event của lần trước") },
            { assertFalse(matches(null), "event không có giờ") },
        )
    }

    @Test
    @DisplayName("Đọc StartedAt và RestartCount từ docker inspect")
    fun readsDockerRun() {
        assertAll(
            { assertEquals(EdgeDockerReference.Run(START, 3), EdgeDockerReference.parseRun("2026-12-26T07:00:00Z 3")) },
            { assertNull(EdgeDockerReference.parseRun("2026-12-26T07:00:00Z"), "thiếu số lần") },
            { assertNull(EdgeDockerReference.parseRun("2026-12-26T07:00:00Z <no value>"), "không phải số") },
        )
    }

    private fun alert(id: String, name: String, severity: String = EdgeAlert.HIGH) = EdgeAlert(id, setOf(name), severity, EdgeAlert.NEW, START)

    private companion object {
        const val GPU = "GPU over threshold"
        const val DISK = "Disk over threshold"
        val START: Instant = Instant.parse("2026-12-26T07:00:00Z")
    }
}
