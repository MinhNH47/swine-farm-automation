package com.nextrobotics.swinefarm.tests.fmon

import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

/** Trả pipeline, vùng hoạt động về trạng thái đầu trên API giả, không mở web. */
class MonitoringRestoreOfflineTest {

    @Test
    @DisplayName("Lệnh bật quá hạn rồi mới có hiệu lực: chờ xong mới so, sau đó tắt lại")
    fun waitsForTheLastCommand() {
        val api = FakeApi("stopped", "stopped", null, "running")
        assertNull(api.restore(last = "running"))
        assertEquals(listOf("stopped"), api.sent)
    }

    @Test
    @DisplayName("Đã về trạng thái đầu thì không gửi lệnh nào")
    fun sendsNothingWhenAlreadyBack() {
        val api = FakeApi("stopped")
        assertNull(api.restore(last = "stopped"))
        assertEquals(emptyList<String>(), api.sent)
    }

    @Test
    @DisplayName("Không đọc được trạng thái thì không ghi đè; lệnh không có tác dụng thì báo lỗi")
    fun reportsWhatCouldNotBeRestored() {
        val silent = FakeApi(null)
        val stuck = FakeApi("stopped")
        val deaf = FakeApi("running", obeys = false)
        assertAll(
            { assertTrue("chưa đọc được" in silent.restore(last = "running").orEmpty()) },
            { assertTrue("chưa có kết quả" in stuck.restore(last = "running").orEmpty(), "lệnh bật còn treo") },
            { assertTrue("chưa về" in deaf.restore(last = "running").orEmpty()) },
            { assertEquals(emptyList<String>(), silent.sent + stuck.sent) },
            { assertEquals(listOf("stopped"), deaf.sent) },
        )
    }

    /** Mỗi lần đọc trả giá trị kế tiếp của [states], hết thì giữ giá trị cuối. Mỗi giây chờ tương ứng một lần đọc. */
    private class FakeApi(vararg states: String?, private val obeys: Boolean = true) {
        private val pending = ArrayDeque(states.asList())
        val sent = mutableListOf<String>()

        fun restore(last: String): String? = putBack(
            "stopped", 5_000, settled = { it == last }, same = { a, b -> a == b },
            read = { if (pending.size > 1) pending.removeFirst() else pending.first() },
            poll = { limit, reached -> (0 until limit / 1000).any { reached() } },
        ) {
            sent += "stopped"
            if (obeys) { pending.clear(); pending += "stopped" }
        }
    }
}
