package com.nextrobotics.swinefarm.tests.support

import com.nextrobotics.swinefarm.api.client.ApiCall
import com.nextrobotics.swinefarm.core.base.BasePage
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.utils.TimeText
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assumptions.abort
import org.junit.jupiter.api.function.Executable
import org.opentest4j.TestAbortedException
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit

/** Kết thúc TC ở trạng thái Blocked tại [step]. */
internal fun blockedAt(step: Int, reason: String): Nothing = abort("Blocked: Bước $step $reason")

/** Test có phần chờ dev cung cấp: kiểm phần làm được trước, gom điều kiện còn thiếu rồi kết thúc Blocked. */
abstract class BlockerTest : AppTest() {
    private class Restore(val name: String, val action: () -> Unit)

    private val blockers = mutableListOf<String>()
    private val restores = ArrayDeque<Restore>()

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

    protected fun blocked(step: Int, reason: String): Nothing = blockedAt(step, reason)

    /** Request do dev cung cấp trong [key]; chưa có thì ghi blocker và trả null. */
    protected fun devCall(key: String, step: Int, values: Map<String, String> = emptyMap()): ApiCall? {
        val text = EnvConfig.optional(key)
        if (text == null) {
            block("Bước $step cần dev cung cấp request $key")
            return null
        }
        return (ApiCall.parse(text) ?: blocked(step, "$key sai dạng \"METHOD /api/path [body]\"")).with(values)
    }

    /** Gọi cuối TC, sau khi mọi phần kiểm được đã đạt. */
    protected fun finishWithBlockers() {
        if (blockers.isNotEmpty()) abort<Nothing>("Blocked: " + blockers.joinToString(" | "))
    }

    /**
     * Chạy lần lượt các phần không phụ thuộc nhau: phần lỗi không chặn phần sau, để phần API vẫn được kiểm khi giao diện chưa đạt.
     * Mọi phần còn lại đều đạt thì TC mới kết thúc Blocked; phần bị chặn luôn được ghi log, kể cả khi TC Fail.
     */
    protected fun independently(vararg parts: () -> Unit) {
        val aborted = mutableListOf<TestAbortedException>()
        assertAll(parts.map { part ->
            Executable {
                try {
                    part()
                } catch (e: TestAbortedException) {
                    log.info("Phần chưa kiểm được: {}", e.message)
                    aborted += e
                }
            }
        })
        if (aborted.isNotEmpty()) throw TestAbortedException(aborted.mapNotNull { it.message }.distinct().joinToString(" | "))
    }

    /** [changed] chờ chữ của trang đổi theo ngôn ngữ mới. */
    protected fun changeLanguage(code: String, step: Int, changed: () -> Boolean) {
        navBar.clickLanguage(code)
        assertTrue(changed(), "Bước $step: chữ trang đổi sang $code")
    }

    /** Đổi ngôn ngữ và kiểm không tải lại trang, không phát sinh request `/api`. */
    protected fun changeLanguageOffline(view: BasePage, code: String, step: Int, changed: () -> Boolean) {
        waitForQuietNetwork(view)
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

    /** Đăng ký việc trả lại trước khi test đổi dữ liệu; chạy ngược thứ tự kể cả khi test lỗi. */
    protected fun onTeardown(name: String, action: () -> Unit) = restores.addFirst(Restore(name, action))

    @AfterEach
    fun restoreEnvironment() {
        val steps = restores.map { Executable { log.info("Trả lại: {}", it.name); it.action() } }
        restores.clear()
        assertAll("Trả lại môi trường", steps)
    }

    /** Chờ request đang chạy từ lúc mở trang xong để không tính nhầm cho thao tác sắp kiểm. */
    protected fun waitForQuietNetwork(view: BasePage): Boolean = view.waitUntil {
        val previous = startedApiRequests().lastOrNull()
        previous == null || TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - previous.observedAtNanos) >= NETWORK_IDLE
    }

    protected fun displayDate(date: LocalDate): String = DATE.format(date)

    protected val today: LocalDate get() = LocalDate.now(TimeText.VN_ZONE)

    private fun startedApiRequests() = startedRequests().filter { it.path.startsWith("/api/") }

    protected companion object {
        const val EN = "EN"
        const val VI = "VI"
        const val OPEN_LIMIT = 10_000L
        val FAR_DATE: LocalDate = LocalDate.of(2027, 12, 31)
        private val DATE = DateTimeFormatter.ofPattern("dd/MM/uuuu")
        private const val NETWORK_IDLE = 1_000L
        private const val NETWORK_WINDOW = 1_500L
    }
}
