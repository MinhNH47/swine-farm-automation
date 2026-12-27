package com.nextrobotics.swinefarm.core.utils

import com.microsoft.playwright.Page
import com.microsoft.playwright.Request
import java.net.URI
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList

/**
 * Ghi lại request, response của mọi tab trong 1 session.
 * Chỉ giữ path, không giữ query string hay body (có thể chứa token, mật khẩu).
 */
class NetworkRecorder {

    /**
     * 1 response; [status] = -1 khi request lỗi (mất kết nối, bị hủy).
     * [type] là loại tài nguyên của Playwright: `document`, `xhr`, `fetch`, `script`…
     */
    data class Entry(val method: String, val path: String, val status: Int, val type: String, val dashboardRange: String? = null) {
        override fun toString(): String = "$method $path → $status ($type)"
    }

    data class RequestStart(val method: String, val path: String, val type: String) {
        /** Monotonic timestamp at arrival of the request event. */
        val observedAtNanos: Long = System.nanoTime()

        /** Browser request start in epoch milliseconds, supplied by Playwright when the Media response arrives. */
        @Volatile
        var mediaStartedAtEpochMs: Double? = null
            internal set
    }

    private val starts = CopyOnWriteArrayList<RequestStart>()
    private val entries = CopyOnWriteArrayList<Entry>()
    private val topLevelPaths = CopyOnWriteArrayList<String>()
    private val pending = mutableMapOf<Request, RequestStart>()
    private val pendingApi = ConcurrentHashMap.newKeySet<Request>()

    /** Kết nối SSE đang mở và tab đã mở nó. */
    private val streams = ConcurrentHashMap<Request, Page>()

    @Volatile
    private var lastApiActivity = System.nanoTime()

    var unauthorizedCount = 0
        private set
    var basicChallenge = false
        private set

    fun attach(page: Page) {
        page.onFrameNavigated { frame ->
            if (frame.parentFrame() == null) topLevelPaths += pathOf(frame.url())
        }
        page.onRequest { request ->
            val start = RequestStart(request.method(), pathOf(request.url()), request.resourceType())
            pending[request] = start
            // Tải lại trang thì kết nối của trang cũ đóng theo
            if (start.type == "document" && request.frame().parentFrame() == null) streams.values.removeIf { it == page }
            if (start.type == "eventsource") streams[request] = page
            if (start.type in FETCH_TYPES && start.path.startsWith("/api")) {
                pendingApi += request
                lastApiActivity = System.nanoTime()
            }
            starts += start
        }
        page.onResponse { response ->
            if (response.status() == 401) {
                unauthorizedCount++
                if (response.headerValues("www-authenticate").orEmpty().any { BASIC.containsMatchIn(it) }) basicChallenge = true
            }
            val request = response.request()
            finishApi(request)
            pending.remove(request)?.takeIf { it.type == "media" }?.mediaStartedAtEpochMs = request.timing()?.startTime?.takeIf { it > 0 }
            entries += Entry(request.method(), pathOf(response.url()), response.status(), request.resourceType(), dashboardRange(response.url()))
        }
        page.onRequestFinished { request -> streams.remove(request) }
        page.onClose { streams.values.removeIf { it == page } }
        page.onRequestFailed { request ->
            pending.remove(request)
            streams.remove(request)
            finishApi(request)
            entries += Entry(request.method(), pathOf(request.url()), -1, request.resourceType())
        }
    }

    private fun finishApi(request: Request) {
        if (pendingApi.remove(request)) lastApiActivity = System.nanoTime()
    }

    /**
     * true khi không còn Fetch/XHR tới `/api` chờ response và đã yên [quietMs] kể từ [sinceNanos].
     * Kết nối SSE mở sẵn đã có response nên không giữ trạng thái chờ.
     */
    fun isApiQuietSince(sinceNanos: Long, quietMs: Number): Boolean =
        pendingApi.isEmpty() && System.nanoTime() - maxOf(sinceNanos, lastApiActivity) >= quietMs.toLong() * 1_000_000

    /** Response có path bắt đầu bằng `/api`. */
    fun apiCalls(): List<Entry> = entries.filter { it.path.startsWith("/api") }

    /** Request tải toàn trang (loại `document`). */
    fun documentRequests(): List<Entry> = entries.filter { it.type == "document" }

    /** Request được ghi từ khi bắt đầu, kể cả khi response chưa về. */
    fun startedRequests(): List<RequestStart> = starts.toList()

    /** Request đã phát từ lần [clear] gần nhất mà chưa có response và chưa báo lỗi. */
    fun pendingRequests(): List<RequestStart> = pending.values.toList()

    /** Số kết nối SSE đang mở ở mọi tab. Kết nối đã đóng không được tính, [clear] không làm mất kết nối đang mở. */
    fun openStreams(): Int = streams.size

    /** Path điều hướng main frame, gồm cả thay đổi URL trong SPA. */
    fun visitedPaths(): List<String> = topLevelPaths.toList()

    fun clear() {
        unauthorizedCount = 0
        basicChallenge = false
        starts.clear()
        entries.clear()
        topLevelPaths.clear()
        pending.clear()
    }

    companion object {
        private val FETCH_TYPES = setOf("fetch", "xhr")
        private val BASIC = Regex("""(?:^|,)\s*Basic(?:\s|$)""", RegexOption.IGNORE_CASE)
        // Only the allowlisted range is safe to retain. Ignore duplicates and unrelated endpoints.
        private fun dashboardRange(url: String): String? {
            val uri = runCatching { URI(url) }.getOrNull() ?: return null
            if (uri.path != "/api/dashboard") return null
            return uri.rawQuery?.split('&')?.singleOrNull { it.substringBefore('=') == "range" }
                ?.substringAfter('=')?.takeIf { it == "7d" || it == "30d" || it == "6m" }
        }

        fun pathOf(url: String): String = runCatching { URI(url).path.orEmpty() }.getOrDefault("")
    }
}
