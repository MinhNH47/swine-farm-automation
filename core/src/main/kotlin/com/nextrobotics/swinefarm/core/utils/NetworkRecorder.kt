package com.nextrobotics.swinefarm.core.utils

import com.microsoft.playwright.Page
import java.net.URI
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
    data class Entry(val method: String, val path: String, val status: Int, val type: String) {
        override fun toString(): String = "$method $path → $status ($type)"
    }

    data class RequestStart(val method: String, val path: String, val type: String) {
        /** Monotonic timestamp at arrival of the request event. */
        val observedAtNanos: Long = System.nanoTime()
    }

    private val starts = CopyOnWriteArrayList<RequestStart>()
    private val entries = CopyOnWriteArrayList<Entry>()
    private val topLevelPaths = CopyOnWriteArrayList<String>()

    fun attach(page: Page) {
        page.onFrameNavigated { frame ->
            if (frame.parentFrame() == null) topLevelPaths += pathOf(frame.url())
        }
        page.onRequest { r -> starts += RequestStart(r.method(), pathOf(r.url()), r.resourceType()) }
        page.onResponse { r -> entries += Entry(r.request().method(), pathOf(r.url()), r.status(), r.request().resourceType()) }
        page.onRequestFailed { r -> entries += Entry(r.method(), pathOf(r.url()), -1, r.resourceType()) }
    }

    /** Response có path bắt đầu bằng `/api`. */
    fun apiCalls(): List<Entry> = entries.filter { it.path.startsWith("/api") }

    /** Request tải toàn trang (loại `document`). */
    fun documentRequests(): List<Entry> = entries.filter { it.type == "document" }

    /** Request được ghi từ khi bắt đầu, kể cả khi response chưa về. */
    fun startedRequests(): List<RequestStart> = starts.toList()

    /** Path điều hướng main frame, gồm cả thay đổi URL trong SPA. */
    fun visitedPaths(): List<String> = topLevelPaths.toList()

    fun clear() {
        starts.clear()
        entries.clear()
        topLevelPaths.clear()
    }

    companion object {
        fun pathOf(url: String): String = runCatching { URI(url).path.orEmpty() }.getOrDefault("")
    }
}
