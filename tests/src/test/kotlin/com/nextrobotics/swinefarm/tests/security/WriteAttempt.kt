package com.nextrobotics.swinefarm.tests.security

import com.nextrobotics.swinefarm.core.base.ApiResult

/** Một request ghi phải bị từ chối nhưng web lỗi có thể nhận; [response] null khi chưa gửi xong hoặc mất kết nối. */
internal class WriteAttempt {
    var response: ApiResult? = null
        private set

    fun send(request: () -> ApiResult): ApiResult = request().also { response = it }

    val accepted: Boolean get() = response?.isSuccess == true

    /** Không có response hoặc lỗi 5xx: web vẫn có thể ghi xong sau đó. */
    val uncertain: Boolean get() = response?.let { it.status >= 500 } ?: true
}

/**
 * Gọi [clean] tới khi trả true, tối đa [limitMs] sau [watchMs]; dữ liệu đang đúng vẫn phải theo dõi hết [watchMs].
 * [pause] là khoảng nghỉ giữa 2 lượt để không gửi dồn request. False khi hết giờ mà chưa sạch.
 */
internal fun cleanWithin(watchMs: Long, limitMs: Long, elapsedMs: () -> Long, pause: () -> Unit, clean: () -> Boolean): Boolean {
    while (true) {
        val done = clean()
        val elapsed = elapsedMs()
        if (done && elapsed >= watchMs) return true
        if (elapsed >= watchMs + limitMs) return false
        pause()
    }
}
