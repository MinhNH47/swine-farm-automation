package com.nextrobotics.swinefarm.core.base

import java.io.IOException
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration
import java.util.concurrent.FutureTask
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException
import javax.net.ssl.SSLHandshakeException

/** HEAD không mang thông tin đăng nhập, không theo redirect, không chạy lại thao tác của TC. */
object ServerCheck {
    private const val ATTEMPTS = 3
    private const val TIMEOUT_MS = 2_000L
    private val client by lazy {
        // HTTP/2 mặc định gửi kèm "Upgrade: h2c", web test không trả lời request đó (PB-061).
        HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).connectTimeout(Duration.ofMillis(TIMEOUT_MS)).build()
    }

    /** Máy chủ TC đang dùng: địa chỉ gần nhất đã [verify] thành công. */
    private val current = ThreadLocal<Pair<String, String>?>()

    /** Gọi đầu mỗi TC để không kiểm nhầm máy chủ của TC trước. */
    internal fun reset() = current.remove()

    /** Kiểm lại máy chủ của TC đang chạy; TC chưa chọn máy chủ thì bỏ qua. */
    internal fun verifyCurrent() {
        current.get()?.let { (testId, url) -> verify(testId, url) }
    }

    fun verify(testId: String, url: String) {
        val request = try {
            val uri = URI.create(url)
            require(uri.userInfo == null)
            HttpRequest.newBuilder(uri.resolve("/")).HEAD().timeout(Duration.ofMillis(TIMEOUT_MS)).build()
        } catch (_: IllegalArgumentException) {
            error("Cấu hình địa chỉ máy chủ không hợp lệ")
        }
        checkResponse(testId, TIMEOUT_MS) {
            // Kể cả 4xx/5xx cũng chứng tỏ server phản hồi. TC tự kiểm trạng thái HTTP và chứng chỉ.
            client.send(request, HttpResponse.BodyHandlers.discarding())
        }
        current.set(testId to url)
    }

    internal fun checkResponse(testId: String, timeoutMs: Long, probe: () -> Unit) {
        repeat(ATTEMPTS) {
            // Giới hạn cả thời gian phân giải DNS, kể cả khi hệ điều hành chưa trả kết quả.
            val attempt = FutureTask {
                try {
                    probe()
                    true
                } catch (_: SSLHandshakeException) {
                    true
                } catch (_: IOException) {
                    false
                }
            }
            Thread.startVirtualThread(attempt)
            try {
                if (attempt.get(timeoutMs, TimeUnit.MILLISECONDS)) return
            } catch (_: TimeoutException) {
                // Thử lại với thời hạn mới.
            } finally {
                attempt.cancel(true)
            }
        }
        throw AssertionError("$testId · Không kết nối được máy chủ sau $ATTEMPTS lần (tối đa $timeoutMs ms/lần)")
    }
}
