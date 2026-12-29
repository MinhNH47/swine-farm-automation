package com.nextrobotics.swinefarm.tests.dashboard

import com.microsoft.playwright.Page
import com.microsoft.playwright.Playwright
import com.nextrobotics.swinefarm.api.spec.PigCountingSpec
import com.nextrobotics.swinefarm.core.utils.NetworkRecorder
import com.sun.net.httpserver.HttpServer
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.URI
import java.time.OffsetDateTime
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors

/** Các hàm đọc và đối chiếu số liệu của Dashboard, chạy không cần web. */
class DashboardReadingsTest {
    @Test
    fun comparesUnknownWithinTheSameSeconds() {
        val start = java.time.Instant.parse("2026-12-28T01:00:01Z")
        val rows = listOf("Unknown", "Compliant", "Violation", "Unknown", "Violation").mapIndexed { i, label ->
            mapOf("TIME" to "28/12/2026 08:00:0$i", "PPE STATUS" to label)
        }
        val api = mapOf("Compliant" to 1, "Violation" to 1, "Unknown" to 1)
        assertEquals(api, ppeLogCounts(rows, start, start.plusSeconds(2)))
        assertNotEquals(api, ppeLogCounts(rows.take(3), start, start.plusSeconds(2)))
    }

    @Test
    fun allThreePpeResultsAreDistinct() {
        assertEquals(listOf("Compliant", "Violation", "Unknown"), DashboardAcceptanceTest.PPE_RESULTS)
    }

    /** Đồng hồ giả: mỗi lần đọc trang mất 100 ms, vòng chờ dừng khi hết hạn. */
    private class Clock(var ms: Long) {
        fun wait(budgetMs: Long, check: () -> Boolean): Boolean {
            val end = ms + budgetMs
            while (ms < end) if (check()) return true
            return false
        }

        fun timing(confirmedAtMs: Long, limitMs: Long, holds: (Long) -> Boolean): Timing =
            timing(confirmedAtMs * NANOS, limitMs, 5_000, ::wait, { ms * NANOS }) { ms += READ_MS; holds(ms) }
    }

    @Test
    fun lateConfirmationIsUnmeasuredWhenPageIsRight() {
        assertEquals(Timing.UNMEASURED, Clock(70_000).timing(0, 60_000) { true })
        assertEquals(Timing.UNMEASURED, Clock(59_950).timing(0, 60_000) { true }, "Lần đọc đầu xong sau hạn")
    }

    @Test
    fun lateConfirmationStillFailsWhenPageIsWrong() {
        assertEquals(Timing.MISSED, Clock(70_000).timing(0, 60_000) { false })
    }

    @Test
    fun confirmationInTimeKeepsTheLimit() {
        assertEquals(Timing.MET, Clock(10_000).timing(0, 60_000) { it >= 59_000 })
        assertEquals(Timing.MISSED, Clock(10_000).timing(0, 60_000) { it >= 61_000 }, "Trang đổi sau hạn")
    }

    @Test
    fun steadyMismatchIsReturned() {
        val readings = ArrayDeque(listOf(5 to 5, 6 to 5, 6 to 5, 6 to 6))
        assertEquals(6 to 5, settled(6, {}, { it }) { readings.removeFirst() }, "Hai số đứng yên mà lệch nhau phải giữ nguyên để bài test Fail")
    }

    @Test
    fun changingNumbersNeverSettle() {
        var value = 0
        var pauses = 0
        assertNull(settled(4, { pauses++ }, { it }) { value++ })
        assertEquals(3, pauses)
    }

    @Test
    fun comparesOnlyKeyOfReadings() {
        var size = 0
        assertEquals("a" to 2, settled(3, {}, { it.first }) { "a" to ++size })
    }

    @Test
    fun mismatchIsReadAgainOnlyWhenSourceChanged() {
        fun run(vararg readings: Reading<Int>): Pair<Reading<Int>?, Int> {
            var used = 0
            return comparable(3) { readings[used++] } to used
        }
        val wrong = Reading(4, 3, sourceChanged = false)
        val moved = Reading(4, 5, sourceChanged = true)
        assertEquals(wrong to 1, run(wrong, Reading(4, 4, false)), "Lệch khi dữ liệu không đổi là lỗi thật, không đọc lại")
        assertEquals(Reading(5, 5, false) to 2, run(moved, Reading(5, 5, false)))
        assertEquals(null to 3, run(moved, moved, moved))
    }

    /** Event của nguồn khác làm web gọi lại API ở lượt đầu, lượt sau đọc sạch. */
    @Test
    fun requestsOfADiscardedRoundAreNotReported() {
        val rounds = ArrayDeque(listOf(Reading(4, 5, true, listOf("GET /api/dashboard")), Reading(5, 5, false)))
        assertEquals(emptyList<String>(), comparable(3) { rounds.removeFirst() }?.strayRequests)
        assertEquals(listOf("GET /api/dashboard"), comparable(3) { Reading(5, 5, false, listOf("GET /api/dashboard")) }?.strayRequests, "Request của lượt được dùng")
    }

    /** Máy chủ ngắt sau mỗi tin, trình duyệt tự nối lại: nhiều lần mở nhưng lúc nào cũng chỉ có tối đa một kết nối. */
    @Test
    fun reconnectedStreamIsCountedOnce() = streaming { page, network ->
        fun opened() = network.startedRequests().count { it.type == "eventsource" }
        page.evaluate("() => { new EventSource('/drop') }")
        var peak = 0
        page.waitForCondition { peak = maxOf(peak, network.openStreams()); opened() >= 4 }
        assertEquals(1, peak)
    }

    @Test
    fun onlyStreamsStillOpenAreCounted() = streaming { page, network ->
        fun open(count: Int) = page.evaluate("async n => { for (let i = 0; i < n; i++) await new Promise(ok => (window.s = new EventSource('/keep')).onopen = ok) }", count)
        open(1)
        page.evaluate("() => window.s.close()")
        page.waitForCondition { network.openStreams() == 0 }
        open(2)
        network.clear()
        assertEquals(2, network.openStreams(), "Hai kết nối cùng lúc, bản ghi đã xóa giữa các bước")
        page.reload()
        assertEquals(0, network.openStreams(), "Tải lại trang thì kết nối của trang cũ đã đóng")
        open(1)
        assertEquals(1, network.openStreams())
        page.close()
        assertEquals(0, network.openStreams(), "Tab đã đóng")
    }

    /** Máy chủ trên loopback: `/drop` gửi một tin rồi ngắt, `/keep` giữ kết nối tới hết bài, đường dẫn khác trả trang trống. */
    private fun streaming(check: (Page, NetworkRecorder) -> Unit) {
        val finished = CountDownLatch(1)
        val workers = Executors.newCachedThreadPool()
        val server = HttpServer.create(InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0)
        server.executor = workers
        server.createContext("/") { exchange ->
            val path = exchange.requestURI.path
            val stream = path == "/drop" || path == "/keep"
            exchange.responseHeaders.add("Content-Type", if (stream) "text/event-stream" else "text/html")
            exchange.sendResponseHeaders(200, 0)
            exchange.responseBody.use {
                it.write((if (stream) "retry: 100\ndata: 1\n\n" else "<p>trang</p>").toByteArray())
                it.flush()
                if (path == "/keep") finished.await()
            }
        }
        server.start()
        try {
            Playwright.create().use { engine ->
                engine.chromium().launch().use { browser ->
                    val page = browser.newPage()
                    val network = NetworkRecorder().apply { attach(page) }
                    page.navigate(URI("http", null, server.address.address.hostAddress, server.address.port, "/", null, null).toString())
                    check(page, network)
                }
            }
        } finally {
            finished.countDown()
            server.stop(0)
            workers.shutdownNow()
        }
    }

    private fun session(id: String, saved: Boolean = true) = PigCountingSpec.Session(id, "in", 3, OffsetDateTime.MIN, OffsetDateTime.MAX, saved)

    @Test
    fun readsEveryPageOfSessions() {
        val all = (1..250).map { session("S$it") }
        val offsets = mutableListOf<Int>()
        assertEquals(all, readAll { known -> offsets += known; all.drop(known).take(200) to all.size })
        assertEquals(listOf(0, 200), offsets)
        assertNull(readAll { all.take(200) to all.size }, "Server bỏ qua offset")
    }

    @Test
    fun dropsCancelledSessions() {
        val sessions = listOf(PigSession(session("S1"), "Matched"), PigSession(session("S2"), "cancelled"), PigSession(session("S3", saved = false), null))
        assertEquals(listOf("S1", "S3"), sessions.withoutCancelled().map { it.id })
    }

    @Test
    fun findsRatesThatDoNotShowUpdates() {
        val added = listOf(Tally(2, 1), Tally(1, 1))
        fun unchanged(vararg current: Tally, shown: List<String?>? = null) =
            unchangedRates(current.toList(), current.zip(added) { now, more -> now + more }, 1, shown)
        assertEquals(listOf(0, 1), unchanged(Tally(2, 1), Tally(1, 1)), "Chạy lần hai trong ngày")
        assertEquals(emptyList<Int>(), unchanged(Tally(0, 0), Tally(0, 0)), "Ngày chưa có lượt")
        assertEquals(listOf(1), unchanged(Tally(0, 0), Tally(3, 0), shown = listOf(null, "80.0%")), "Biểu đồ đang hiện sẵn số mong đợi")
    }

    @Test
    fun readsNumberOnEitherSideOfLabel() {
        assertEquals("3", numberBeside("25/12 In: 40 Out: 12 Sessions: 3", "Sessions"))
        assertEquals("1,204", numberBeside("25/12 In 40 Out 12 1,204 lots", "lots"))
        assertNull(numberBeside("25/12 In 40 Out 12", "Sessions"))
    }

    @Test
    fun numberElsewhereInBlockIsNotTheTotal() {
        val wrong = listOf("Face Monitoring", "Last 7 Days", "Total Denied", "9")
        assertEquals(ShownNumber.WRONG, numberOfLabel(wrong, "Denied", "7"))
        assertEquals(ShownNumber.RIGHT, numberOfLabel(wrong, "Denied", "9"))
        assertEquals(ShownNumber.RIGHT, numberOfLabel(listOf("Face Monitoring", "1,204 denied"), "Denied", "1,204"))
        assertEquals(ShownNumber.RIGHT, numberOfLabel(listOf("7", "Denied"), "Denied", "7"))
        assertEquals(ShownNumber.WRONG, numberOfLabel(listOf("Face Monitoring", "Denied"), "Denied", "7"))
    }

    @Test
    fun ambiguousTotalIsUnclear() {
        listOf(
            listOf("Approved", "7", "Denied", "9"),
            listOf("Denied", "Unknown", "Total", "7"),
            listOf("Denied", "Total: 7"),
        ).forEach { assertEquals(ShownNumber.UNCLEAR, numberOfLabel(it, "Denied", "7"), it.toString()) }
    }

    @Test
    fun unknownInAnotherColumnIsNotTheResult() {
        val row = mapOf("DRIVER" to "Unknown", "WASH RESULT" to "Failed")
        assertNotEquals(emptyList<String>(), cellMismatches(row, mapOf("Wash result" to "Unknown")))
        assertEquals(emptyList<String>(), cellMismatches(row, mapOf("Wash result" to "Failed")))
        assertEquals(1, cellMismatches(row, mapOf("Missing" to "Failed")).size, "Bảng thiếu cột")
    }

    private companion object {
        const val NANOS = 1_000_000L
        const val READ_MS = 100L
    }
}
