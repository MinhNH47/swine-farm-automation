package com.nextrobotics.swinefarm.pages.common

import com.microsoft.playwright.Page
import com.microsoft.playwright.PlaywrightException
import com.microsoft.playwright.Response
import com.microsoft.playwright.TimeoutError
import com.microsoft.playwright.options.WaitUntilState
import com.nextrobotics.swinefarm.core.base.BasePage
import java.net.URI

/** Browser evidence for the installation checks. URLs are reduced to scheme, host and path. */
class InstallationPage(tab: Page? = null) : BasePage(tab) {
    data class Document(
        val status: Int?, val https: Boolean = false, val protocol: String? = null, val error: String? = null,
        val firstDocumentStatus: Int? = null, val firstDocumentHttps: Boolean = false, val firstDocumentHsts: String? = null,
    )
    data class Endpoint(val scheme: String?, val host: String?, val path: String?, val type: String)
    data class Traffic(
        val endpoints: MutableSet<Endpoint> = linkedSetOf(),
        var mixedContent: Int = 0,
        var consoleErrors: Int = 0,
        var scriptErrors: Int = 0,
        var failedSameOrigin: Int = 0,
    )

    fun open(url: URI, timeoutMs: Long = 10_000): Document = document {
        page.navigate(url.toASCIIString(), Page.NavigateOptions().setTimeout(timeoutMs.toDouble())
            .setWaitUntil(WaitUntilState.LOAD))
    }

    fun refresh(timeoutMs: Long): Document = document {
        page.reload(Page.ReloadOptions().setTimeout(timeoutMs.toDouble()).setWaitUntil(WaitUntilState.LOAD))
    }

    fun at(origin: URI, path: String): Boolean {
        val current = URI(page.url())
        return sameOrigin(origin, current) && current.path == path
    }

    fun sameOrigin(origin: URI): Boolean = sameOrigin(origin, URI(page.url()))

    fun freshTab(): InstallationPage = InstallationPage(page.context().newPage())

    fun captureTraffic(origin: URI): Traffic {
        val traffic = Traffic()
        fun add(url: String, type: String) {
            val uri = runCatching { URI(url) }.getOrNull()
            val path = uri?.path?.takeIf { it == NOTIFICATIONS }
            traffic.endpoints += Endpoint(uri?.scheme?.lowercase(), uri?.host?.lowercase(), path, type)
        }
        val context = page.context()
        context.onRequest { request -> add(request.url(), request.resourceType()) }
        context.onResponse { response ->
            val uri = runCatching { URI(response.url()) }.getOrNull()
            if (uri != null && sameOrigin(origin, uri) && response.status() in 400..599) traffic.failedSameOrigin++
        }
        fun observe(tab: Page) {
            tab.onWebSocket { socket -> add(socket.url(), WEBSOCKET) }
            tab.onConsoleMessage { message ->
                if (message.type() == "error") traffic.consoleErrors++
                if (message.type() in setOf("warning", "error") && MIXED_CONTENT.containsMatchIn(message.text())) {
                    traffic.mixedContent++
                }
            }
            tab.onPageError { traffic.scriptErrors++ }
        }
        context.onPage(::observe)
        observe(page)
        return traffic
    }

    /** Allows comparison with the online rendering in the same browser without saving screenshots. */
    fun loginAppearance(): List<*> = page.evaluate(
        """async () => {
            await document.fonts.ready;
            const fonts = [...document.fonts].filter(f => f.status === 'loaded')
                .map(f => [f.family, f.weight, f.style].join('|')).sort();
            const icons = [...document.querySelectorAll('svg')].filter(x => x.getClientRects().length)
                .map(x => x.getAttribute('class') || '').sort();
            const heading = document.querySelector('h1');
            return [getComputedStyle(document.body).fontFamily, fonts, icons,
                heading ? getComputedStyle(heading).fontFamily : ''];
        }"""
    ) as List<*>

    private fun document(action: () -> Response?): Document {
        val response = try {
            action()
        } catch (_: TimeoutError) {
            return Document(null, error = TIMEOUT)
        } catch (error: PlaywrightException) {
            return Document(null, error = BROWSER_ERROR.find(error.message.orEmpty())?.value ?: NAVIGATION_ERROR)
        }
        var first = response?.request()
        while (true) first = first?.redirectedFrom() ?: break
        val initial = if (first == response?.request()) response else first?.response()
        return Document(response?.status(), response?.url()?.let { URI(it).scheme == "https" } == true,
            response?.securityDetails()?.protocol, firstDocumentStatus = initial?.status(),
            firstDocumentHttps = initial?.url()?.let { URI(it).scheme == "https" } == true,
            firstDocumentHsts = initial?.headerValue("strict-transport-security"))
    }

    companion object {
        const val NOTIFICATIONS = "/api/stream/notifications"
        const val WEBSOCKET = "websocket"
        const val TIMEOUT = "TIMEOUT"
        private const val NAVIGATION_ERROR = "NAVIGATION_ERROR"
        private val BROWSER_ERROR = Regex("ERR_[A-Z0-9_]+")
        private val MIXED_CONTENT = Regex("""mixed[ -]content""", RegexOption.IGNORE_CASE)

        private fun sameOrigin(first: URI, second: URI): Boolean =
            first.scheme.equals(second.scheme, true) && first.host.equals(second.host, true) &&
                effectivePort(first) == effectivePort(second)

        private fun effectivePort(url: URI): Int =
            if (url.port >= 0) url.port else if (url.scheme.equals("https", true)) 443 else 80
    }
}
