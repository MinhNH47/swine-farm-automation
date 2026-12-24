package com.nextrobotics.swinefarm.tests.support

import com.microsoft.playwright.Browser
import com.microsoft.playwright.Page
import com.microsoft.playwright.Playwright

/** Mở [html] tự viết trong trình duyệt ngắt mạng để kiểm locator của page object, không cần web test hay tài khoản. */
internal fun onMarkup(html: String, check: (Page) -> Unit) {
    Playwright.create().use { engine ->
        engine.chromium().launch().use { browser ->
            browser.newContext(Browser.NewContextOptions().setOffline(true).setViewportSize(1440, 900)).use { context ->
                context.setDefaultTimeout(3_000.0)
                val page = context.newPage()
                page.setContent(html)
                check(page)
            }
        }
    }
}
