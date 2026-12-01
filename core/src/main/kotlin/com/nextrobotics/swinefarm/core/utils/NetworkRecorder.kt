package com.nextrobotics.swinefarm.core.utils

import com.microsoft.playwright.Page
import java.net.URI
import java.util.concurrent.CopyOnWriteArrayList

/** Ghi lại response và điều hướng main frame của mọi tab trong 1 session. */
class NetworkRecorder {

    /** 1 response; [status] = -1 khi request lỗi (mất kết nối, bị hủy). */
    /** @param type loại tài nguyên của Playwright: `document`, `xhr`, `fetch`, `script`… */
    data class Entry(
        val method: String,
        val url: String,
        val path: String,
        val status: Int,
        val atMs: Long,
        val type: String = "",
    ) {
        /** Không in query string (có thể chứa token) khi đưa vào log hay thông báo assertion. */
        override fun toString(): String = "$method $path → $status ($type)"
    }

    private val entries = CopyOnWriteArrayList<Entry>()
    private val navigations = CopyOnWriteArrayList<String>()

    fun attach(page: Page) {
        page.onResponse { r ->
            entries += Entry(r.request().method(), r.url(), pathOf(r.url()), r.status(), now(), r.request().resourceType())
        }
        page.onRequestFailed { r -> entries += Entry(r.method(), r.url(), pathOf(r.url()), -1, now(), r.resourceType()) }
        page.onFrameNavigated { f -> if (f.parentFrame() == null) navigations += f.url() }
    }

    fun entries(): List<Entry> = entries.toList()

    /** Response có path bắt đầu bằng `/api`. */
    fun apiCalls(): List<Entry> = entries.filter { it.path.startsWith("/api") }

    /** Request tải toàn trang (loại `document`). */
    fun documentRequests(): List<Entry> = entries.filter { it.type == "document" }

    /** URL main frame theo thứ tự đã đi qua. */
    fun navigations(): List<String> = navigations.toList()

    fun visitedPaths(): List<String> = navigations.map { pathOf(it) }

    fun clear() {
        entries.clear()
        navigations.clear()
    }

    private fun now() = System.currentTimeMillis()

    companion object {
        fun pathOf(url: String): String = runCatching { URI(url).path.orEmpty() }.getOrDefault("")
    }
}
