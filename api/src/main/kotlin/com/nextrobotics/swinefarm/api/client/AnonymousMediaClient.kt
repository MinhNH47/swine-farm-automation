package com.nextrobotics.swinefarm.api.client

import com.google.gson.JsonParser
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.ByteBuffer
import java.time.Duration

/** Chỉ đọc trạng thái và phân loại body lỗi từ GET không có cookie hay Authorization. */
object AnonymousMediaClient {
    data class Result(val status: Int, val errorContent: Boolean)

    fun read(uri: URI): Result {
        return try {
            val request = HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(15)).GET().build()
            val response = client.send(request, HttpResponse.BodyHandlers.ofInputStream())
            val contentType = response.headers().firstValue("content-type").orElse("").substringBefore(';').trim().lowercase()
            response.body().use { body ->
                val bytes = body.readNBytes(ERROR_LIMIT + 1)
                Result(response.statusCode(), bytes.isEmpty() || bytes.size <= ERROR_LIMIT && isError(bytes, contentType))
            }
        } catch (_: java.io.IOException) {
            error("GET ẩn danh của địa chỉ media không hoàn tất")
        }
    }

    private fun isError(bytes: ByteArray, contentType: String): Boolean {
        val text = runCatching { Charsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString() }.getOrNull()
            ?: return false
        if (text.any { it.isISOControl() && it !in "\r\n\t" } || EMBEDDED_MEDIA.containsMatchIn(text)) return false
        return when (contentType) {
            "application/json", "application/problem+json" -> {
                val entry = runCatching { JsonParser.parseString(text).asJsonObject }.getOrNull() ?: return false
                entry.size() > 0 && entry.keySet().all { it in ERROR_FIELDS } &&
                    entry.entrySet().all { it.value.isJsonPrimitive && it.value.asString.length < 1_000 }
            }
            "text/plain", "text/html" -> ERROR_WORDS.containsMatchIn(text)
            else -> false
        }
    }

    private val client = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NEVER)
        .connectTimeout(Duration.ofSeconds(15)).build()
    private const val ERROR_LIMIT = 16_384
    private val ERROR_FIELDS = setOf("error", "message", "statusCode", "status", "code", "detail", "title", "timestamp", "path", "type", "instance")
    private val ERROR_WORDS = Regex("unauthorized|forbidden|access denied|authentication|not authorized", RegexOption.IGNORE_CASE)
    private val EMBEDDED_MEDIA = Regex("data:|base64|<(video|object|iframe|audio)", RegexOption.IGNORE_CASE)
}
