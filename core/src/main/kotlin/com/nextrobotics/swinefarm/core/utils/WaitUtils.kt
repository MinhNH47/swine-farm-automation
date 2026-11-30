package com.nextrobotics.swinefarm.core.utils

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.options.WaitForSelectorState
import com.nextrobotics.swinefarm.core.config.EnvConfig
import org.slf4j.LoggerFactory

/**
 * Custom wait helpers bổ sung cho Playwright built-in waits.
 * Dùng để xử lý các logic nghiệp vụ đặc thù mà Auto-wait không phủ được.
 */
object WaitUtils {

    private val log = LoggerFactory.getLogger(this::class.java)

    /**
     * Đợi loading spinner biến mất. Không ném lỗi nếu không tìm thấy.
     */
    fun waitForSpinnerToDisappear(
        page: Page,
        spinnerSelector: String = "[data-testid='loading-spinner'], .loading, .spinner",
        timeoutMs: Double = EnvConfig.defaultTimeoutMs.toDouble()
    ) {
        runCatching {
            page.locator(spinnerSelector).waitFor(
                Locator.WaitForOptions()
                    .setState(WaitForSelectorState.HIDDEN)
                    .setTimeout(timeoutMs)
            )
        }.onFailure {
            log.debug("Spinner không xuất hiện hoặc đã ẩn sẵn — tiếp tục luồng test")
        }
    }

    /**
     * Đợi toast notification xuất hiện và trả về nội dung của nó.
     */
    fun waitForToast(
        page: Page,
        toastSelector: String = "[data-testid='toast'], .toast, .notification",
        timeoutMs: Double = 5000.0
    ): String {
        return runCatching {
            val locator = page.locator(toastSelector)
            locator.waitFor(
                Locator.WaitForOptions()
                    .setState(WaitForSelectorState.VISIBLE)
                    .setTimeout(timeoutMs)
            )
            locator.textContent()?.trim() ?: ""
        }.onFailure {
            log.debug("Toast không xuất hiện trong ${timeoutMs}ms")
        }.getOrDefault("")
    }

    /**
     * Đợi một giá trị văn bản trong element ổn định (ngừng thay đổi).
     * Rất hữu ích cho các counter đếm số liệu real-time từ AI.
     */
    fun waitForStableValue(
        page: Page,
        selector: String,
        stableForMs: Long = 1000,
        pollIntervalMs: Long = 200,
        timeoutMs: Long = EnvConfig.defaultTimeoutMs.toLong()
    ): String {
        val start = System.currentTimeMillis()
        var lastValue = ""
        var stableSince = System.currentTimeMillis()

        while (System.currentTimeMillis() - start < timeoutMs) {
            // Lấy giá trị an toàn mà không làm throw exception nếu element tạm thời nháy (detach)
            val current = runCatching {
                page.locator(selector).textContent()?.trim() ?: ""
            }.getOrDefault("")

            if (current != lastValue) {
                lastValue = current
                stableSince = System.currentTimeMillis()
            } else if (System.currentTimeMillis() - stableSince >= stableForMs) {
                log.debug("Giá trị ổn định tại '$lastValue' sau ${stableForMs}ms")
                return lastValue
            }

            // Chấp nhận dùng Thread.sleep vì E2E Kotlin không có coroutine built-in cho Playwright
            Thread.sleep(pollIntervalMs)
        }

        log.warn("waitForStableValue timeout — lấy giá trị cuối cùng ghi nhận được: '$lastValue'")
        return lastValue
    }

    /**
     * [CẢNH BÁO BẢO MẬT]
     * Việc phụ thuộc vào window.__wsLastMessage đòi hỏi Frontend phải rò rỉ dữ liệu ra global scope.
     * Cân nhắc sử dụng tính năng đánh chặn `page.waitForWebSocket()` gốc của Playwright trong tương lai.
     */
    fun waitForWebSocketMessage(
        page: Page,
        keyword: String,
        timeoutMs: Double = EnvConfig.defaultTimeoutMs.toDouble()
    ): Boolean {
        return runCatching {
            page.waitForCondition(
                { page.evaluate("k => window.__wsLastMessage?.includes(k) ?? false", keyword) as Boolean },
                Page.WaitForConditionOptions().setTimeout(timeoutMs)
            )
            true
        }.onFailure {
            log.warn("Không nhận được WS message chứa từ khóa đã cho trong ${timeoutMs}ms")
        }.getOrDefault(false)
    }

    /**
     * Cực kỳ hạn chế sử dụng. Hãy tìm element để waitFor thay vì ép hệ thống ngủ.
     */
    fun hardWait(ms: Long, reason: String) {
        log.warn("CẢNH BÁO: Đang sử dụng hardWait ${ms}ms — Lý do: $reason")
        Thread.sleep(ms)
    }
}