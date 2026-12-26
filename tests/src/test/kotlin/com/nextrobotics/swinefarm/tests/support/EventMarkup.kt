package com.nextrobotics.swinefarm.tests.support

import com.microsoft.playwright.Browser
import com.microsoft.playwright.Page
import com.microsoft.playwright.Playwright
import com.microsoft.playwright.Route
import com.nextrobotics.swinefarm.core.config.EnvConfig

/** Trang giả ở `/events/EVT-1`. Context ngắt mạng, mọi request được trả tại chỗ, request API trả `{}`. */
internal fun withEventMarkup(html: String, check: (Page) -> Unit) {
    Playwright.create().use { engine ->
        engine.chromium().launch().use { browser ->
            browser.newContext(Browser.NewContextOptions().setOffline(true).setBaseURL(EnvConfig.baseUrl)).use { context ->
                context.route("**/*") { route ->
                    val api = "/api/" in route.request().url()
                    route.fulfill(Route.FulfillOptions().setContentType(if (api) "application/json" else "text/html; charset=utf-8")
                        .setBody(if (api) "{}" else html))
                }
                context.newPage().also { it.navigate("/events/EVT-1") }.let(check)
            }
        }
    }
}
