package com.nextrobotics.swinefarm.api.client

import com.nextrobotics.swinefarm.core.config.EnvConfig
import java.io.IOException
import java.io.OutputStream
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration

/** Tải trực tiếp bằng chứng trong cùng origin, không giữ file, query hay URL trong kết quả. */
class EventEvidenceClient(private val token: String) {
    data class Download(val status: Int, val type: String, val bytes: Long)

    private val origin = URI.create(EnvConfig.baseUrl)

    // Web test không trả lời request http có kèm Upgrade: h2c (PB-061).
    private val client = HttpClient.newBuilder()
        .version(if (origin.scheme == "http") HttpClient.Version.HTTP_1_1 else HttpClient.Version.HTTP_2)
        .followRedirects(HttpClient.Redirect.NEVER).build()

    private fun endpoint(value: String): URI {
        val uri = runCatching { origin.resolve(value) }.getOrNull()
        require(value.isNotBlank() && uri != null && uri.scheme == origin.scheme && uri.host != null &&
            uri.host.equals(origin.host, ignoreCase = true) && uri.port == origin.port &&
            uri.userInfo == null && uri.fragment == null && uri.path.isNotBlank() && uri.path != "/") {
            "Cần đường dẫn bằng chứng cùng origin với web test"
        }
        return uri
    }

    fun sameFile(link: String, expected: String): Boolean = endpoint(link).normalize() == endpoint(expected).normalize()

    fun download(path: String): Download {
        val request = HttpRequest.newBuilder(endpoint(path))
            .timeout(Duration.ofMillis(EnvConfig.defaultTimeoutMs.toLong()))
            .header("Authorization", "Bearer $token")
            .GET().build()
        try {
            val response = client.send(request, HttpResponse.BodyHandlers.ofInputStream())
            val bytes = response.body().use { it.transferTo(OutputStream.nullOutputStream()) }
            val type = response.headers().firstValue("Content-Type").orElse("").substringBefore(';').trim().lowercase()
            return Download(response.statusCode(), type, bytes)
        } catch (_: IOException) {
            throw IllegalStateException("GET bằng chứng không hoàn tất")
        }
    }
}
