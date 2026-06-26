package base

import com.microsoft.playwright.APIRequest
import com.microsoft.playwright.APIRequestContext
import com.microsoft.playwright.APIResponse
import com.microsoft.playwright.Playwright
import com.microsoft.playwright.options.RequestOptions
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import config.EnvConfig
import org.slf4j.LoggerFactory

/**
 * Lớp nền tảng cho tất cả API client trong module api/.
 * Implement AutoCloseable để tránh rò rỉ bộ nhớ (memory leak) do tiến trình Node.js của Playwright.
 */
abstract class BaseApiClient : AutoCloseable {

    private val log = LoggerFactory.getLogger(this::class.java)
    protected val gson = Gson()

    /**
     * Playwright instance riêng cho API.
     * Lưu ý: Mỗi instance tạo ra 1 tiến trình Node.js ngầm, bắt buộc phải gọi close() hoặc dispose() sau khi dùng.
     */
    private val playwright: Playwright by lazy { Playwright.create() }

    /** APIRequestContext chứa base URL và common headers */
    private val requestContext: APIRequestContext by lazy { createContext() }

    /** Bearer token — set sau khi login thành công */
    private var bearerToken: String? = null

    // ── HTTP Methods ──────────────────────────────────────────────────────────

    protected fun get(
        path: String,
        params: Map<String, String> = emptyMap()
    ): APIResponse {
        log.debug("GET $path params=$params")
        val options = RequestOptions.create().apply {
            params.forEach { (k, v) -> setQueryParam(k, v) }
            bearerToken?.let { setHeader("Authorization", "Bearer $it") }
        }
        return requestContext.get(path, options).also { logResponse(it, path) }
    }

    protected fun post(path: String, body: Any? = null): APIResponse {
        log.debug("POST $path body=${gson.toJson(body)}")
        val options = RequestOptions.create().apply {
            body?.let { setData(gson.toJson(it)) }
            setHeader("Content-Type", "application/json")
            bearerToken?.let { setHeader("Authorization", "Bearer $it") }
        }
        return requestContext.post(path, options).also { logResponse(it, path) }
    }

    protected fun put(path: String, body: Any? = null): APIResponse {
        log.debug("PUT $path body=${gson.toJson(body)}")
        val options = RequestOptions.create().apply {
            body?.let { setData(gson.toJson(it)) }
            setHeader("Content-Type", "application/json")
            bearerToken?.let { setHeader("Authorization", "Bearer $it") }
        }
        return requestContext.put(path, options).also { logResponse(it, path) }
    }

    protected fun delete(path: String): APIResponse {
        log.debug("DELETE $path")
        val options = RequestOptions.create().apply {
            bearerToken?.let { setHeader("Authorization", "Bearer $it") }
        }
        return requestContext.delete(path, options).also { logResponse(it, path) }
    }

    // ── Token management ──────────────────────────────────────────────────────

    fun setToken(token: String) {
        bearerToken = token
        log.debug("Bearer token đã được set")
    }

    fun clearToken() {
        bearerToken = null
    }

    // ── Response helpers ──────────────────────────────────────────────────────

    protected inline fun <reified T> APIResponse.parse(): T {
        assertSuccess()
        return gson.fromJson(text(), T::class.java)
    }

    protected inline fun <reified T> APIResponse.parseList(): List<T> {
        assertSuccess()
        val type = TypeToken.getParameterized(List::class.java, T::class.java).type
        return gson.fromJson(text(), type)
    }

    /** Lấy response body dạng Map an toàn với TypeToken */
    protected fun APIResponse.asMap(): Map<String, Any> {
        assertSuccess()
        val type = object : TypeToken<Map<String, Any>>() {}.type
        return gson.fromJson(text(), type)
    }

    /**
     * Throw AssertionError thay vì IllegalStateException để JUnit/Allure
     * ghi nhận đây là Test Failure (lỗi logic) thay vì Broken Test (lỗi crash).
     */
    protected fun APIResponse.assertSuccess(expectedStatus: Int? = null) {
        val status = status()
        val ok = expectedStatus?.let { status == it } ?: (status in 200..299)
        if (!ok) {
            val body = runCatching { text() }.getOrDefault("<Không thể đọc body>")
            throw AssertionError("API call thất bại — Status: $status, Body: $body")
        }
    }

    // ── Lifecycle ─────────────────────────────────────────────────────────────

    /** Dọn dẹp tài nguyên thủ công */
    fun dispose() {
        runCatching { requestContext.dispose() }
        runCatching { playwright.close() }
        log.debug("Đã giải phóng Playwright API instance")
    }

    /** Tự động gọi dispose() khi dùng với cấu trúc khối (ví dụ: client.use { ... }) */
    override fun close() {
        dispose()
    }

    // ── Private helpers ───────────────────────────────────────────────────────

    private fun createContext(): APIRequestContext =
        playwright.request().newContext(
            APIRequest.NewContextOptions()
                .setBaseURL(EnvConfig.baseUrl)
                .setTimeout(EnvConfig.defaultTimeoutMs.toDouble())
                .setIgnoreHTTPSErrors(true)
        )

    private fun logResponse(response: APIResponse, path: String) {
        log.debug("← ${response.status()} $path")
    }
}