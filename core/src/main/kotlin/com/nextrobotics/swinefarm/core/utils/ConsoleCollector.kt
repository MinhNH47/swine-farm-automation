package com.nextrobotics.swinefarm.core.utils

import com.microsoft.playwright.Page
import java.util.concurrent.CopyOnWriteArrayList

/** Gom lỗi trình duyệt của mọi tab: console `error` và `pageerror` (exception JS chưa bắt) tách riêng. */
class ConsoleCollector {

    private val consoleErrors = CopyOnWriteArrayList<String>()
    private val pageErrors = CopyOnWriteArrayList<String>()

    fun attach(page: Page) {
        page.onConsoleMessage { m -> if (m.type() == "error") consoleErrors += m.text() }
        page.onPageError { e -> pageErrors += e }
    }

    fun consoleErrors(): List<String> = consoleErrors.toList()

    fun pageErrors(): List<String> = pageErrors.toList()

    fun clear() {
        consoleErrors.clear()
        pageErrors.clear()
    }
}
