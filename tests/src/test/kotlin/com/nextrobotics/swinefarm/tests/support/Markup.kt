package com.nextrobotics.swinefarm.tests.support

import com.microsoft.playwright.Browser
import com.microsoft.playwright.Page
import com.microsoft.playwright.Playwright

/** Mở [html] tự viết trong trình duyệt ngắt mạng để kiểm page object, không mở web, không dùng tài khoản. */
internal fun withMarkup(html: String, check: (Page) -> Unit) {
    Playwright.create().use { engine ->
        engine.chromium().launch().use { browser ->
            browser.newContext(Browser.NewContextOptions().setOffline(true)).use { context ->
                val page = context.newPage()
                page.setContent(html)
                check(page)
            }
        }
    }
}
