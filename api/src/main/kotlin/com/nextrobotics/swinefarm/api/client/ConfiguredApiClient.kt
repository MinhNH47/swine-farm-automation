package com.nextrobotics.swinefarm.api.client

import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.base.BaseApiClient

/**
 * Request do dev xác nhận, khai báo trong cấu hình dạng `METHOD /api/path [body JSON]`.
 * Chỉ nhận request tới `/api/` cùng web, không gọi máy khác. DELETE chỉ dùng ở TC kiểm API từ chối xóa.
 */
data class ApiCall(val method: String, val path: String, val body: String?) {
    /** Thay `{areaId}`, `{cameraId}`… trong path và body. */
    fun with(values: Map<String, String>): ApiCall {
        fun String.filled() = values.entries.fold(this) { text, (key, value) -> text.replace("{$key}", value) }
        return copy(path = path.filled(), body = body?.filled())
    }

    /** Body có thể chứa mật khẩu tạm nên không in ra. */
    override fun toString(): String = "$method $path"

    companion object {
        private val METHODS = setOf("GET", "POST", "PUT", "PATCH", "DELETE")

        fun parse(text: String): ApiCall? {
            val parts = text.trim().split(Regex("""\s+"""), limit = 3)
            val method = parts[0].uppercase()
            if (parts.size < 2 || method !in METHODS || !parts[1].startsWith("/api/")) return null
            return ApiCall(method, parts[1], parts.getOrNull(2))
        }
    }
}

/** Gửi request do dev xác nhận qua cấu hình. */
open class ConfiguredApiClient(token: String?, targetOrigin: String? = null) : BaseApiClient(token, targetOrigin) {
    fun send(call: ApiCall): ApiResult = when (call.method) {
        "GET" -> get(call.path)
        "POST" -> post(call.path, call.body)
        "PUT" -> put(call.path, call.body.orEmpty())
        "DELETE" -> delete(call.path)
        else -> patch(call.path, call.body.orEmpty())
    }
}
