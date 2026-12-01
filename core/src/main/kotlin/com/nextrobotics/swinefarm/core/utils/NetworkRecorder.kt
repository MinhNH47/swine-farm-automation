package com.nextrobotics.swinefarm.core.utils

import com.microsoft.playwright.Page
import java.net.URI
import java.util.concurrent.CopyOnWriteArrayList

/** Ghi lại response và điều hướng main frame của mọi tab trong 1 session. */
class NetworkRecorder {

    /**
     * 1 response; [status] = -1 khi request lỗi (mất kết nối, bị hủy).
     * [type] là loại tài nguyên của Playwright: `document`, `xhr`, `fetch`, `script`…
     */
    data class Entry(
        val method: String,
        val url: String,
        val path: String,
        val status: Int,
        val type: String = "",
    ) {
        /** Không in query string (có thể chứa token) khi đưa vào log hay thông báo assertion. */
        override fun toString(): String = "$method $path → $status ($type)"
    }

    data class RequestStart(val method: String, val path: String, val type: String)

    private val starts = CopyOnWriteArrayList<RequestStart>()
    private val entries = CopyOnWriteArrayList<Entry>()
    private val navigations = CopyOnWriteArrayList<String>()

    fun attach(page: Page) {
        page.onRequest { r -> starts += RequestStart(r.method(), pathOf(r.url()), r.resourceType()) }
        page.onResponse { r ->
            entries += Entry(r.request().method(), r.url(), pathOf(r.url()), r.status(), r.request().resourceType())
        }
        page.onRequestFailed { r -> entries += Entry(r.method(), r.url(), pathOf(r.url()), -1, r.resourceType()) }
        page.onFrameNavigated { f -> if (f.parentFrame() == null) navigations += f.url() }
    }

    /** Response có path bắt đầu bằng `/api`. */
    fun apiCalls(): List<Entry> = entries.filter { it.path.startsWith("/api") }

    /** Request tải toàn trang (loại `document`). */
    fun documentRequests(): List<Entry> = entries.filter { it.type == "document" }

    /** Path main frame theo thứ tự đã đi qua. */
    fun visitedPaths(): List<String> = navigations.map { pathOf(it) }

    /** Request được ghi từ khi bắt đầu, kể cả khi response chưa về. */
    fun startedRequests(): List<RequestStart> = starts.toList()

    fun clear() {
        starts.clear()
        entries.clear()
        navigations.clear()
    }

    companion object {
        fun pathOf(url: String): String = runCatching { URI(url).path.orEmpty() }.getOrDefault("")
    }
}
