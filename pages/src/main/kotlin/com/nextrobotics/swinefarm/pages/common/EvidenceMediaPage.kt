package com.nextrobotics.swinefarm.pages.common

import com.microsoft.playwright.Page
import com.microsoft.playwright.PlaywrightException
import com.microsoft.playwright.Response
import com.nextrobotics.swinefarm.core.base.BasePage
import java.net.URI
import java.util.function.Consumer

/** Quan sát phản hồi media trong tab đang mở hộp bằng chứng. URL đầy đủ chỉ được giữ trong bộ nhớ. */
class EvidenceMediaPage(tab: Page? = null) : BasePage(tab) {
    enum class Kind(val tag: String, val mime: String) { IMAGE("img", "image/"), VIDEO("video", "video/") }

    class Address internal constructor(internal val uri: URI) {
        fun differsFrom(other: Address): Boolean = uri != other.uri
        fun requestUri(): URI = uri
        override fun toString(): String = "<địa chỉ media>"
    }

    data class AnonymousView(val status: Int?, val redirectedToLogin: Boolean, val hasMedia: Boolean, val cleanSession: Boolean)

    fun observe(kind: Kind, origin: URI, pathPrefix: String, blobFile: String? = null, open: () -> Unit): Address? {
        val observed = linkedSetOf<URI>()
        val listener = Consumer<Response> { response ->
            val uri = runCatching { URI(response.url()) }.getOrNull()
            if (uri != null && sameOrigin(uri, origin) && uri.rawUserInfo == null && uri.rawFragment == null &&
                uri.path.startsWith(pathPrefix) && response.request().method() == "GET" && response.status() in 200..299 &&
                response.headers()["content-type"].orEmpty().startsWith(kind.mime, ignoreCase = true)) {
                observed += uri
            }
        }
        page.onResponse(listener)
        try {
            open()
            var address: URI? = null
            if (!waitUntil {
                val media = viewer().locator(kind.tag).first()
                val source = if (media.isVisible) media.evaluate(SOURCE) as? String else null
                address = when {
                    source == null -> null
                    source.startsWith("blob:") -> blobFile?.let { file -> observed.singleOrNull { it.path.substringAfterLast('/') == file } }
                    else -> observed.singleOrNull { it.toString() == source }
                }
                address != null
            }) return null
            return address?.let(::Address)
        } finally {
            page.offResponse(listener)
        }
    }

    fun viewWithoutSession(address: Address): AnonymousView {
        val clean = page.context().cookies().isEmpty() &&
            com.google.gson.JsonParser.parseString(page.context().storageState()).asJsonObject
                .getAsJsonArray("origins").size() == 0
        var status: Int? = null
        var exposed = false
        val listener = Consumer<Response> { response ->
            if (response.url() == address.uri.toString()) {
                if (response.request().isNavigationRequest) status = response.status()
                val type = response.headers()["content-type"].orEmpty()
                exposed = exposed || response.status() in 200..299 && Kind.entries.any { type.startsWith(it.mime, true) }
            }
        }
        page.onResponse(listener)
        try {
            try {
                page.navigate(address.uri.toString())
            } catch (_: PlaywrightException) {
                // Chromium có thể từ chối hiển thị document khi HTTP trả 401 hoặc 403.
                if (status !in setOf(401, 403)) error("Không mở được địa chỉ media trong phiên ẩn danh")
            }
            val imageOrVideo = page.locator("img, video").evaluateAll(
                """(media, source) => media.some(e => e.currentSrc === source &&
                    (e.tagName === 'IMG' ? e.naturalWidth > 0 : e.videoWidth > 0))""",
                address.uri.toString(),
            ) == true
            val finalUri = runCatching { URI(page.url()) }.getOrNull()
            val login = finalUri != null && sameOrigin(finalUri, address.uri) && currentPath() == LoginPage.PATH
            return AnonymousView(status, login, imageOrVideo || exposed, clean)
        } finally {
            page.offResponse(listener)
        }
    }

    private fun viewer() = page.locator("[role=dialog]:visible, div.fixed.inset-0:visible").last()

    private fun sameOrigin(a: URI, b: URI) = a.scheme == b.scheme && a.host == b.host &&
        effectivePort(a) == effectivePort(b)

    private fun effectivePort(uri: URI) = if (uri.port >= 0) uri.port else if (uri.scheme == "https") 443 else 80

    private companion object {
        const val SOURCE = """e => {
            const loaded = e.tagName === 'IMG' ? e.complete && e.naturalWidth > 0 : e.readyState >= 2 && e.videoWidth > 0;
            return loaded ? e.currentSrc : null;
        }"""
    }
}
