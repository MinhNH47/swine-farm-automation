package com.nextrobotics.swinefarm.tests.edge

import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull

/** Kiểm điều kiện coi PPE đã được trả lại, với API giả, không mở web. */
class ServiceKeeperTest {
    private var state: PpeState? = FIRST
    private val keeper = ServiceKeeper(RUNNING) { state }

    @Test
    @DisplayName("Đã đổi thì API báo đang chạy ở lần chạy cũ chưa tính là đã trả lại")
    fun needsANewRunAfterAChange() {
        assertTrue(keeper.restored(), "chưa đổi")
        keeper.changed(FIRST)
        assertFalse(keeper.restored(), "API đổi chậm, còn báo lần chạy cũ")
        state = PpeState(FIRST.startedAt, "exited")
        assertFalse(keeper.restored(), "đã dừng")
        state = null
        assertFalse(keeper.restored(), "không đọc được")
        state = SECOND
        assertTrue(keeper.restored(), "đang chạy ở lần chạy mới")
        keeper.changed(SECOND)
        state = FIRST
        assertFalse(keeper.restored(), "đổi hai lần thì cả hai lần chạy trước đều là cũ")
    }

    @Test
    @DisplayName("Request bị từ chối mà dịch vụ giữ nguyên thì không cần trả lại")
    fun refusedRequestChangesNothing() {
        val refusal = keeper.sendRefused(twice) { 403 }
        assertNotNull(refusal, "đã gửi")
        assertAll(
            { assertEquals(403, refusal.status) },
            { assertFalse(refusal.restarted, "giữ lần chạy cũ") },
            { assertTrue(keeper.restored(), "không cần trả lại") },
        )
    }

    @Test
    @DisplayName("Request lỡ được nhận hoặc lỗi giữa chừng thì phải chờ lần chạy mới, dù API còn báo đang chạy")
    fun acceptedRequestNeedsRestore() {
        assertFalse(keeper.sendRefused(twice) { 200 }?.restarted == true, "API chưa kịp đổi")
        assertFalse(keeper.restored(), "request được nhận")
        state = SECOND
        assertThrows(IllegalStateException::class.java) { keeper.sendRefused(twice) { error("mất kết nối") } }
        assertFalse(keeper.restored(), "không rõ request đã được nhận chưa")
    }

    @Test
    @DisplayName("Trả 403 mà dịch vụ vẫn khởi động lại thì được thấy")
    fun restartAfterRefusalIsSeen() {
        val refusal = keeper.sendRefused(twice) { state = PpeState(FIRST.startedAt, "restarting"); 403 }
        assertTrue(refusal?.restarted == true, "dịch vụ đã đổi trạng thái")
        assertFalse(keeper.restored(), "cần chờ lần chạy mới")
    }

    @Test
    @DisplayName("Không đọc được trạng thái trước request thì không gửi")
    fun unreadableStateSendsNothing() {
        state = null
        var sent = false
        assertNull(keeper.sendRefused(twice) { sent = true; 403 })
        assertFalse(sent, "chưa gửi request")
        state = FIRST
        val blind = keeper.sendRefused(twice) { state = null; 403 }
        assertNotNull(blind, "đã gửi")
        assertAll({ assertNull(blind.after, "không đọc được sau request") }, { assertFalse(blind.restarted) })
    }

    /** Hỏi hai lần rồi thôi, thay cho vòng chờ theo thời gian. */
    private val twice = { _: Long, reached: () -> Boolean -> reached() || reached() }

    private companion object {
        const val RUNNING = "running"
        val FIRST = PpeState("2026-12-26T07:00:00Z", RUNNING)
        val SECOND = PpeState("2026-12-26T08:00:00Z", RUNNING)
    }
}
