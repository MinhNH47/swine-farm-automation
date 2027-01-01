package com.nextrobotics.swinefarm.pages.common

import com.microsoft.playwright.Page
import com.microsoft.playwright.PlaywrightException
import com.microsoft.playwright.Response
import com.nextrobotics.swinefarm.core.base.BasePage
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration
import java.util.function.Consumer

/** Quan sát phản hồi media trong tab đang mở hộp bằng chứng. URL đầy đủ chỉ được giữ trong bộ nhớ. */
class EvidenceMediaPage(tab: Page? = null) : BasePage(tab) {
    enum class Kind(val tag: String, val mime: String) { IMAGE("img", "image/"), VIDEO("video", "video/") }

    class Address internal constructor(internal val uri: URI) {
        fun differsFrom(other: Address): Boolean = uri != other.uri
        override fun toString(): String = "<địa chỉ media>"
    }

    data class AnonymousView(val status: Int?, val redirectedToLogin: Boolean, val hasMedia: Boolean, val cleanSession: Boolean)
    data class AnonymousResponse(val status: Int, val errorContent: Boolean)

    fun observe(kind: Kind, origin: URI, pathPrefix: String, open: () -> Unit): Address? {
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
                    source.startsWith("blob:") -> observed.singleOrNull()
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
        val listener = Consumer<Response> {
            if (it.request().isNavigationRequest && it.url() == address.uri.toString()) status = it.status()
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
                "media => media.some(e => e.tagName === 'IMG' ? e.naturalWidth > 0 : e.videoWidth > 0)",
            ) == true
            val finalUri = runCatching { URI(page.url()) }.getOrNull()
            val login = finalUri != null && sameOrigin(finalUri, address.uri) && currentPath() == LoginPage.PATH
            return AnonymousView(status, login, imageOrVideo, clean)
        } finally {
            page.offResponse(listener)
        }
    }

    fun getWithoutSession(address: Address): AnonymousResponse {
        return try {
            val request = HttpRequest.newBuilder(address.uri).timeout(Duration.ofSeconds(15)).GET().build()
            val response = ANONYMOUS_CLIENT.send(request, HttpResponse.BodyHandlers.ofInputStream())
            val contentType = response.headers().firstValue("content-type").orElse("").substringBefore(';').trim().lowercase()
            response.body().use { body ->
                val bytes = body.readNBytes(ERROR_LIMIT + 1)
                val errorContent = bytes.isEmpty() || bytes.size <= ERROR_LIMIT && isError(bytes, contentType)
                AnonymousResponse(response.statusCode(), errorContent)
            }
        } catch (_: java.io.IOException) {
            error("GET ẩn danh của địa chỉ media không hoàn tất")
        }
    }

    private fun isError(bytes: ByteArray, contentType: String): Boolean {
        val text = runCatching { Charsets.UTF_8.newDecoder().decode(java.nio.ByteBuffer.wrap(bytes)).toString() }.getOrNull()
            ?: return false
        if (text.any { it.isISOControl() && it !in "\r\n\t" } || EMBEDDED_MEDIA.containsMatchIn(text)) return false
        return when (contentType) {
            "application/json", "application/problem+json" -> {
                val entry = runCatching { com.google.gson.JsonParser.parseString(text).asJsonObject }.getOrNull() ?: return false
                entry.size() > 0 && entry.keySet().all { it in ERROR_FIELDS } &&
                    entry.entrySet().all { it.value.isJsonPrimitive && it.value.asString.length < 1_000 }
            }
            "text/plain", "text/html" -> ERROR_WORDS.containsMatchIn(text)
            else -> false
        }
    }

    private fun viewer() = page.locator("[role=dialog]:visible, div.fixed.inset-0:visible").last()

    private fun sameOrigin(a: URI, b: URI) = a.scheme == b.scheme && a.host == b.host &&
        effectivePort(a) == effectivePort(b)

    private fun effectivePort(uri: URI) = if (uri.port >= 0) uri.port else if (uri.scheme == "https") 443 else 80

    private companion object {
        val ANONYMOUS_CLIENT = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NEVER)
            .connectTimeout(Duration.ofSeconds(15)).build()
        const val ERROR_LIMIT = 16_384
        val ERROR_FIELDS = setOf("error", "message", "statusCode", "status", "code", "detail", "title", "timestamp", "path")
        val ERROR_WORDS = Regex("unauthorized|forbidden|access denied|authentication|not authorized", RegexOption.IGNORE_CASE)
        val EMBEDDED_MEDIA = Regex("data:|base64|<(img|video|object|iframe|audio)", RegexOption.IGNORE_CASE)
        const val SOURCE = """e => {
            const loaded = e.tagName === 'IMG' ? e.complete && e.naturalWidth > 0 : e.readyState >= 2 && e.videoWidth > 0;
            return loaded ? e.currentSrc : null;
        }"""
    }
}
