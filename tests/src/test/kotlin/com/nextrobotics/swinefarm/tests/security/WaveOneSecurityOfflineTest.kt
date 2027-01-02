package com.nextrobotics.swinefarm.tests.security

import com.microsoft.playwright.Playwright
import com.nextrobotics.swinefarm.api.client.AnonymousMediaClient
import com.nextrobotics.swinefarm.pages.common.EvidenceMediaPage
import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.URI
import java.time.Instant
import java.util.Base64

class WaveOneSecurityOfflineTest {
    @Test
    fun auditCoverageNeedsSeparateRowsAcrossPages() {
        val at = Instant.parse("2027-01-01T01:00:00Z")
        val first = ExpectedOperation("", "manager", at, "Start", "batch", "")
        val second = first.copy(at = at.plusSeconds(30))
        val saved = second.copy(operation = "Stop")
        fun row(id: String, time: Instant, action: String) = listOf(id, "manager", time.toString(), action, "batch", "")

        val early = listOf(row("before", at, "Start"), row("first", at, "Start"))
        val late = listOf(row("second", at.plusSeconds(30), "Start"), row("saved", at.plusSeconds(40), "Stop"))
        val old = setOf("before")
        assertFalse(coversOperations(early + listOf(late.last()), listOf(first, second, saved), old))
        assertFalse(coversOperations(early + listOf(early.last(), late.last()), listOf(first, second, saved), old))
        assertTrue(coversOperations(early + late, listOf(first, second, saved), old))
    }

    @Test
    fun auditTimestampUsesThePrecisionVisibleInTheBrowser() {
        assertTrue(sameAuditMoment("01/01/2027 08:00:02", "2027-01-01T01:00:02.950Z"))
        assertTrue(sameAuditMoment("01/01/2027 08:00", "2027-01-01T01:00:59.950Z"))
        assertFalse(sameAuditMoment("01/01/2027 08:01", "2027-01-01T01:00:59.950Z"))
    }

    @Test
    fun loginRedirectDoesNotMistakeTheLogoForTheEvidenceFile() = withMediaFixture { media, origin, open, anonymous ->
        val address = media.observe(EvidenceMediaPage.Kind.IMAGE, origin, "/media/", open = open)
        assertNotNull(address)
        val denied = anonymous.viewWithoutSession(address)
        assertTrue(denied.cleanSession && denied.redirectedToLogin && !denied.hasMedia)
        assertEquals(302, denied.status)
    }

    @Test
    fun deniedApiResponseCannotContainAnImageWithATextHeader() = withMediaFixture { media, origin, open, _ ->
        val address = media.observe(EvidenceMediaPage.Kind.IMAGE, origin, "/media/", open = open)
        assertNotNull(address)
        assertEquals(302, AnonymousMediaClient.read(address.requestUri()).status)
        val forbidden = AnonymousMediaClient.read(origin.resolve("/media/binary"))
        assertEquals(403, forbidden.status)
        assertFalse(forbidden.errorContent)
        val error = AnonymousMediaClient.read(origin.resolve("/media/refused"))
        assertEquals(401, error.status)
        assertTrue(error.errorContent)
    }
}

private fun withMediaFixture(check: (EvidenceMediaPage, URI, () -> Unit, EvidenceMediaPage) -> Unit) {
    val loopback = InetAddress.getLoopbackAddress()
    val server = HttpServer.create(InetSocketAddress(loopback, 0), 0)
    val origin = URI("http", null, loopback.hostAddress, server.address.port, null, null, null)
    val logo = "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+aR1sAAAAASUVORK5CYII="
    val image = Base64.getDecoder().decode(logo)
    server.createContext("/preview") { call ->
        call.responseHeaders.add("Set-Cookie", "fixture=approved; Path=/")
        val markup = """<button id="open" onclick="document.body.insertAdjacentHTML('beforeend','<div role=dialog><img src=/media/sample.png></div>')">Open</button>"""
        call.respond(200, "text/html", markup.toByteArray())
    }
    server.createContext("/media/sample.png") { call ->
        if (call.requestHeaders.getFirst("Cookie") == "fixture=approved") call.respond(200, "image/png", image)
        else {
            call.responseHeaders.add("Location", "/login")
            call.respond(302, "text/plain", "Login".toByteArray())
        }
    }
    server.createContext("/media/binary") { it.respond(403, "text/plain", image) }
    server.createContext("/media/refused") { it.respond(401, "application/json", """{"message":"Unauthorized"}""".toByteArray()) }
    server.createContext("/login") { it.respond(200, "text/html", """<main><img src="data:image/png;base64,$logo">Sign In</main>""".toByteArray()) }
    server.start()
    try {
        Playwright.create().use { runtime ->
            runtime.chromium().launch().use { browser ->
                browser.newContext().use { signedIn ->
                    browser.newContext().use { visitor ->
                        val tab = signedIn.newPage()
                        tab.navigate(origin.resolve("/preview").toString())
                        check(EvidenceMediaPage(tab), origin, { tab.locator("#open").click() }, EvidenceMediaPage(visitor.newPage()))
                    }
                }
            }
        }
    } finally {
        server.stop(0)
    }
}

private fun HttpExchange.respond(status: Int, type: String, contents: ByteArray) {
    responseHeaders.add("Content-Type", type)
    sendResponseHeaders(status, contents.size.toLong())
    responseBody.use { it.write(contents) }
}
