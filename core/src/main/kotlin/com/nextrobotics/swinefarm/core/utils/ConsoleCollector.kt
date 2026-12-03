package com.nextrobotics.swinefarm.core.utils

import com.microsoft.playwright.Page
import java.util.concurrent.CopyOnWriteArrayList

/** Gom lỗi trình duyệt của mọi tab: console `error` và `pageerror` (exception JS chưa bắt) tách riêng. */
class ConsoleCollector {

    private val consoleErrors = CopyOnWriteArrayList<String>()
    private var missingTranslationWarnings = 0
    private val pageErrors = CopyOnWriteArrayList<String>()

    fun attach(page: Page) {
        page.onConsoleMessage { message ->
            if (message.type() == "error") consoleErrors += message.text()
            if ((message.type() == "warning" || message.type() == "error") && MISSING_TRANSLATION.containsMatchIn(message.text())) {
                missingTranslationWarnings++
            }
        }
        page.onPageError { e -> pageErrors += e }
    }

    fun consoleErrors(): List<String> = consoleErrors.toList()

    fun pageErrors(): List<String> = pageErrors.toList()

    fun missingTranslationWarnings(): Int = missingTranslationWarnings

    fun clear() {
        missingTranslationWarnings = 0
        consoleErrors.clear()
        pageErrors.clear()
    }

    companion object {
        private val MISSING_TRANSLATION = Regex("""missing\s*(?:key|translation)|translation\s*(?:key\s*)?(?:missing|not found)""", RegexOption.IGNORE_CASE)
    }
}
