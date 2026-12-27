package com.nextrobotics.swinefarm.tests.support

import com.microsoft.playwright.Page
import com.microsoft.playwright.Route
import com.nextrobotics.swinefarm.core.utils.NetworkRecorder
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.net.URI

/** Ghi nhận response 401 trên trang có response giả, không mở web. */
class NetworkRecorderOfflineTest {
    /** Response 401 thiếu header `WWW-Authenticate` từng làm lệnh Playwright kế tiếp ném lỗi. */
    @Test
    fun countsA401WithAndWithoutTheChallengeHeader() = withMarkup("<p>farm</p>") { page ->
        page.route("**/*") { route ->
            val challenge = mapOf("/api/bearer" to "Bearer", "/api/basic" to "Basic realm=\"farm\"")[URI(route.request().url()).path]
            val answer = Route.FulfillOptions().setStatus(if (route.request().url().contains("/api/")) 401 else 200).setBody("{}")
            route.fulfill(if (challenge == null) answer else answer.setHeaders(mapOf("WWW-Authenticate" to challenge)))
        }
        page.navigate(URI("https", "farm.test", "/", null).toString())
        val recorder = NetworkRecorder().also { it.attach(page) }
        fun seen(path: String): Pair<Int, Boolean> {
            page.read(path)
            return recorder.unauthorizedCount to recorder.basicChallenge
        }
        assertAll(
            { assertEquals(1 to false, seen("/api/plain"), "không có header") },
            { assertEquals(2 to false, seen("/api/bearer"), "header của Bearer") },
            { assertEquals(3 to true, seen("/api/basic"), "header của Basic") },
        )
    }

    private fun Page.read(path: String) {
        evaluate("path => fetch(path).then(answer => answer.text())", path)
    }
}
