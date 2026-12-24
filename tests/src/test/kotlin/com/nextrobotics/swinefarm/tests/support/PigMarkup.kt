package com.nextrobotics.swinefarm.tests.support

import com.microsoft.playwright.Browser
import com.microsoft.playwright.Playwright
import com.nextrobotics.swinefarm.pages.common.PigCountingHistoryPage
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage

/** Synthetic documents only. No application session, recording, credentials or network. */
internal fun withPigMarkup(html: String, check: (PigCountingPage, PigCountingHistoryPage) -> Unit) {
    Playwright.create().use { engine ->
        engine.chromium().launch().use { browser ->
            browser.newContext(Browser.NewContextOptions().setOffline(true)).use { context ->
                val page = context.newPage()
                page.setContent(html)
                check(PigCountingPage(page), PigCountingHistoryPage(page))
            }
        }
    }
}
