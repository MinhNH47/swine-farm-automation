package com.nextrobotics.swinefarm.tests.support

import com.nextrobotics.swinefarm.core.base.BasePage
import com.nextrobotics.swinefarm.core.config.EnvConfig
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assumptions.abort
import java.util.concurrent.TimeUnit

/** Test có phần chờ dev cung cấp: kiểm phần làm được trước, gom điều kiện còn thiếu rồi kết thúc Blocked. */
abstract class BlockerTest : AppTest() {
    private val blockers = mutableListOf<String>()

    /** So [actual] với biến [key] (các chữ cách nhau bằng `|`). Biến còn trống thì ghi blocker, TC kết thúc ở [finishWithBlockers]. */
    protected fun assertDevText(key: String, actual: List<String>, step: Int, what: String) {
        val expected = EnvConfig.optional(key)
        if (expected == null) block("Bước $step cần dev xác nhận $key ($what)")
        else assertEquals(expected.split('|').map(String::trim), actual, "Bước $step: $what")
    }

    protected fun block(reason: String) {
        log.info("Blocked: {}", reason)
        blockers += reason
    }

    /** Gọi cuối TC, sau khi mọi phần kiểm được đã đạt. */
    protected fun finishWithBlockers() {
        if (blockers.isNotEmpty()) abort<Nothing>("Blocked: " + blockers.joinToString(" | "))
    }

    /** [changed] chờ chữ của trang đổi theo ngôn ngữ mới. */
    protected fun changeLanguage(code: String, step: Int, changed: () -> Boolean) {
        navBar.clickLanguage(code)
        assertTrue(changed(), "Bước $step: chữ trang đổi sang $code")
    }

    /** Đổi ngôn ngữ và kiểm không tải lại trang, không phát sinh request `/api`. */
    protected fun changeLanguageOffline(view: BasePage, code: String, step: Int, changed: () -> Boolean) {
        // Chờ request đang chạy từ lúc mở trang xong để không tính nhầm cho lần đổi ngôn ngữ.
        view.waitUntil {
            val previous = startedApiRequests().lastOrNull()
            previous == null || TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - previous.observedAtNanos) >= NETWORK_IDLE
        }
        val document = view.documentIdentity()
        clearNetwork()
        changeLanguage(code, step, changed)
        view.waitUntil(NETWORK_WINDOW) { startedApiRequests().isNotEmpty() }
        val calls = startedApiRequests().map { it.method + " " + it.path }
        assertAll(
            { assertEquals(document, view.documentIdentity(), "Bước $step: không tải lại trang khi đổi sang $code") },
            { assertEquals(emptyList<String>(), calls, "Bước $step: request /api phát sinh khi đổi sang $code") },
        )
    }

    private fun startedApiRequests() = startedRequests().filter { it.path.startsWith("/api/") }

    protected companion object {
        const val EN = "EN"
        const val VI = "VI"
        const val OPEN_LIMIT = 10_000L
        private const val NETWORK_IDLE = 1_000L
        private const val NETWORK_WINDOW = 1_500L
    }
}
