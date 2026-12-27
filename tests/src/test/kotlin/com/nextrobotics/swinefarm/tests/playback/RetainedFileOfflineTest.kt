package com.nextrobotics.swinefarm.tests.playback

import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.tests.support.DeleteRequest
import com.nextrobotics.swinefarm.tests.support.OfflineConfig
import com.nextrobotics.swinefarm.tests.support.RefusedDeletes
import com.sun.net.httpserver.HttpServer
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.opentest4j.TestAbortedException
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.URI
import java.time.Instant
import java.time.LocalDate
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors

/** Tệp còn hạn của TCCPB_013 với API giả trên loopback. Điều phải giữ: tệp không dùng được thì Blocked trước khi dọn dữ liệu và gửi DELETE. */
class RetainedFileOfflineTest {
    private val config = OfflineConfig()
    private val calls = CopyOnWriteArrayList<String>()
    private val closing = CountDownLatch(1)
    private val worker = Executors.newCachedThreadPool()
    private var server: HttpServer? = null

    @AfterEach
    fun stop() {
        closing.countDown()
        server?.stop(0)
        worker.shutdownNow()
        config.restore()
    }

    @Test
    fun acceptsOnlyAFileThatStaysWithinOneDay() {
        fun start(now: String) = RetainedFile.target(PATH_KEY, "clip.mp4", LIST, DAY, Instant.parse(now)).marks
        assertAll(
            { assertEquals(listOf("2026-12-26T06:30:00+07:00"), start("2026-12-26T14:00:00+07:00")) },
            { assertEquals(listOf("2026-12-26T06:30:00+07:00"), start("2026-12-27T06:00:00+07:00")) },
            { assertBlocked("Bước 3", "quá 1 ngày") { start("2026-12-27T06:00:01+07:00") } },
            { assertBlocked("Bước 3", "quay trong hôm nay") { RetainedFile.target(PATH_KEY, "other.mp4", LIST, DAY) } },
            { assertBlocked("Bước 3", "không đọc được giờ") { RetainedFile.target(PATH_KEY, "clip.mp4", ApiResult(200, """[{"start":"6h30","file":"clip.mp4"}]"""), DAY) } },
        )
    }

    /** Đường dẫn xóa không có danh sách JSON, tệp tải lâu hơn thời gian chờ của một GET. */
    @Test
    fun aFileThatLoadsTooSlowlyIsBlockedWithTheReason() {
        serve(hangs = true)
        assertBlocked("Bước 4", PATH_KEY, "chưa xong sau", "chưa gửi lệnh xóa") { RetainedFile.readInTime(4, PATH_KEY, read = ::prepare) }
        assertTrue(calls.any { it.startsWith("GET /api/files/video/clip") } && calls.none { it.startsWith("DELETE") }, calls.toString())
    }

    /** Mất kết nối không phải tệp lớn: lỗi giữ nguyên để không bị coi là thiếu dữ liệu. */
    @Test
    fun aLostConnectionStaysAnError() {
        serve(hangs = false)
        assertThrows(IllegalStateException::class.java) { RetainedFile.readInTime(4, PATH_KEY, read = ::prepare) }
    }

    @Test
    fun aFinishedReadIsReturned() = assertEquals(200, RetainedFile.readInTime(1, "đọc tệp") { 200 })

    private fun prepare(): RefusedDeletes {
        val request = DeleteRequest("System Admin", "admin-token", RetainedFile.target(PATH_KEY, "clip.mp4", LIST, DAY, Instant.parse("2026-12-26T07:00:00Z")))
        return RefusedDeletes.prepare(4, checkNotNull(System.getProperty("SF_URL")), DISPOSABLE, "admin-token", listOf(request), listOf(403))
    }

    /** Danh sách trả 404. GET tệp chờ mãi khi [hangs], ngược lại máy chủ cắt kết nối. */
    private fun serve(hangs: Boolean) {
        val running = HttpServer.create(InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0)
        server = running
        running.executor = worker
        running.createContext("/") { exchange ->
            calls += "${exchange.requestMethod} ${exchange.requestURI.path}"
            when {
                exchange.requestURI.path == "/api/files/video" -> exchange.sendResponseHeaders(404, -1)
                hangs -> closing.await()
            }
            exchange.close()
        }
        running.start()
        val origin = URI("http", null, InetAddress.getLoopbackAddress().hostAddress, running.address.port, null, null, null).toString()
        config.set("SF_CAM_QA_ORIGIN" to origin, "SF_URL" to origin, DISPOSABLE to "true", PATH_KEY to "/api/files/video/{id}")
    }

    private fun assertBlocked(vararg parts: String, action: () -> Unit) {
        val stopped = assertThrows(TestAbortedException::class.java) { action() }
        assertTrue(parts.all { it in stopped.message.orEmpty() }, stopped.message)
    }

    private companion object {
        const val PATH_KEY = "SF_CPB_API_DELETE_FILE"
        const val DISPOSABLE = "SF_CPB_FILE_DELETE_DISPOSABLE"
        val DAY: LocalDate = LocalDate.of(2026, 12, 26)
        val LIST = ApiResult(200, """[{"start":"2026-12-26T06:30:00+07:00","file":"clip.mp4"}]""")
    }
}
