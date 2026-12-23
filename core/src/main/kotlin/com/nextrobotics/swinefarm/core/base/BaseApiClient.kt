package com.nextrobotics.swinefarm.core.base

import com.google.gson.Gson
import com.microsoft.playwright.APIRequest
import com.microsoft.playwright.APIRequestContext
import com.microsoft.playwright.APIResponse
import com.microsoft.playwright.Playwright
import com.microsoft.playwright.PlaywrightException
import com.microsoft.playwright.options.RequestOptions
import com.nextrobotics.swinefarm.core.config.EnvConfig
import org.slf4j.LoggerFactory

/**
 * Lớp nền cho REST client (Playwright APIRequestContext).
 *
 * Không ném lỗi theo mã HTTP: test cần kiểm cả 401, 404. Playwright chỉ được tạo ở lần gọi đầu;
 * dùng với `use { }` để giải phóng tiến trình nền.
 *
 * @param token Bearer token; null để gọi không kèm token.
 */
abstract class BaseApiClient(
    private val token: String? = null,
    private val targetOrigin: String? = null,
) : AutoCloseable {

    private val log = LoggerFactory.getLogger(this::class.java)
    protected val gson = Gson()

    private var playwright: Playwright? = null
    private var request: APIRequestContext? = null

    protected fun get(path: String, params: Map<String, Any> = emptyMap()): ApiResult {
        val options = RequestOptions.create()
        params.forEach { (k, v) -> options.setQueryParam(k, v.toString()) }
        return send("GET", path) { ctx -> ctx.get(path, authorize(options)) }
    }

    protected fun post(path: String, body: Any? = null): ApiResult {
        val options = RequestOptions.create().setHeader("Content-Type", "application/json")
        if (body != null) options.setData(if (body is String) body else gson.toJson(body))
        return send("POST", path) { ctx -> ctx.post(path, authorize(options)) }
    }

    protected fun patch(path: String, body: Any): ApiResult {
        val options = RequestOptions.create().setHeader("Content-Type", "application/json")
            .setData(if (body is String) body else gson.toJson(body))
        return send("PATCH", path) { ctx -> ctx.patch(path, authorize(options)) }
    }

    protected fun put(path: String, body: Any): ApiResult {
        val options = RequestOptions.create().setHeader("Content-Type", "application/json")
            .setData(if (body is String) body else gson.toJson(body))
        return send("PUT", path) { ctx -> ctx.put(path, authorize(options)) }
    }

    protected fun delete(path: String): ApiResult =
        send("DELETE", path) { ctx -> ctx.delete(path, authorize(RequestOptions.create())) }

    /** Mã hóa 1 đoạn path (`/`, `?`, `#`, `..` không đổi được endpoint đích). */
    protected fun pathSegment(value: String): String =
        java.net.URLEncoder.encode(value, Charsets.UTF_8).replace("+", "%20").replace(".", "%2E")

    override fun close() {
        runCatching { request?.dispose() }
        runCatching { playwright?.close() }
        request = null
        playwright = null
    }

    private fun authorize(options: RequestOptions): RequestOptions {
        if (targetOrigin != null) options.setMaxRedirects(0)
        token?.let { options.setHeader("Authorization", "Bearer $it") }
        return options
    }

    /**
     * Gửi request. Lỗi mạng (không có response) đổi thành [IllegalStateException] chỉ nêu method và path:
     * thông báo gốc của Playwright có thể kèm header `Authorization` hoặc dữ liệu request.
     */
    private fun send(method: String, path: String, call: (APIRequestContext) -> APIResponse): ApiResult {
        val response = try {
            call(context())
        } catch (e: PlaywrightException) {
            throw IllegalStateException("$method $path không hoàn tất (${e.javaClass.simpleName})")
        }
        val result = ApiResult(response.status(), runCatching { response.text() }.getOrDefault(""))
        log.debug("{} {} → {}", method, path, result.status)
        response.dispose()
        return result
    }

    private fun context(): APIRequestContext {
        request?.let { return it }
        val pw = Playwright.create().also { playwright = it }
        return pw.request().newContext(
            APIRequest.NewContextOptions()
                .setBaseURL(targetOrigin ?: EnvConfig.baseUrl)
                .setTimeout(EnvConfig.defaultTimeoutMs.toDouble())
                .setIgnoreHTTPSErrors(targetOrigin == null && EnvConfig.ignoreHttpsErrors),
        ).also { request = it }
    }
}
