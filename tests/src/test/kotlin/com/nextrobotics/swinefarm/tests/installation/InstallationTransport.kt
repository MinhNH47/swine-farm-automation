package com.nextrobotics.swinefarm.tests.installation

import com.nextrobotics.swinefarm.core.base.ApiResult
import java.io.IOException
import java.net.InetAddress
import java.net.URI
import java.nio.file.Files
import java.nio.file.Paths
import java.security.cert.X509Certificate
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory

internal object InstallationTransport {
    data class Reply(val exit: Int, val status: Int?, val location: URI?, val hsts: String?, val usedRevocationRetry: Boolean)
    class HttpLogin(val status: Int, val location: URI?, val result: ApiResult)
    enum class Legacy { REJECTED, ACCEPTED, LOCAL_UNSUPPORTED, INCONCLUSIVE }

    fun curl(url: URI, tls12: Boolean = false, allowRevocationRetry: Boolean = false): Reply {
        val args = buildList {
            addAll(listOf("curl.exe", "-q", "-sS", "--noproxy", "*", "--connect-timeout", "10", "--max-time", "10",
                "-o", "NUL", "-D", "-", "-w", "\n%{http_code}"))
            if (tls12) add("--tlsv1.2")
        }
        val first = run(args + url.toASCIIString())
        val retry = allowRevocationRetry && first?.exit == 35 &&
            first.errors.contains("REVOCATION", ignoreCase = true)
        val result = if (retry) run(args + listOf("--ssl-revoke-best-effort", url.toASCIIString())) else first
        return Reply(result?.exit ?: -1, result?.output?.trimEnd()?.lineSequence()?.lastOrNull()?.toIntOrNull(),
            result?.header("location")?.let { runCatching { URI(it) }.getOrNull() },
            result?.header("strict-transport-security"), retry)
    }

    /** Windows curl with no redirect following and only the sheet's dummy login values. */
    fun postHttpLogin(url: URI): HttpLogin {
        val result = run(listOf("curl.exe", "-q", "-sS", "--noproxy", "*", "--connect-timeout", "10", "--max-time", "10",
            "--verbose", "--include", "-w", "\n%{http_code}", "-H", "Content-Type: application/json",
            "--data", DUMMY_LOGIN, url.toASCIIString()))
        if (result?.exit == 7 && REFUSED.containsMatchIn(result.errors)) return HttpLogin(0, null, ApiResult(0, ""))
        val status = result?.output?.trimEnd()?.lineSequence()?.lastOrNull()?.toIntOrNull()
        check(result?.exit == 0 && status != null) { "Bước 5: HTTP POST chưa có phản hồi xác định" }
        val raw = result.output.substringBeforeLast('\n').replace("\r\n", "\n")
        val body = raw.substringAfter("\n\n", "")
        val location = result.header("location")?.let { runCatching { URI(it) }.getOrNull() }
        return HttpLogin(status, location, ApiResult(status, body))
    }

    fun certificate(origin: URI): X509Certificate {
        val factory = SSLSocketFactory.getDefault() as SSLSocketFactory
        return try {
            val port = origin.port.takeIf { it >= 0 } ?: 443
            java.net.Socket().use { connection ->
                connection.connect(java.net.InetSocketAddress(origin.host, port), 10_000)
                (factory.createSocket(connection, origin.host, port, true) as SSLSocket).use { socket ->
                    socket.soTimeout = 10_000
                    socket.sslParameters = socket.sslParameters.apply { endpointIdentificationAlgorithm = "HTTPS" }
                    socket.startHandshake()
                    socket.session.peerCertificates.first() as X509Certificate
                }
            }
        } catch (failure: IOException) {
            throw IllegalStateException("Bước 3: TLS xác thực chứng chỉ/SAN không hoàn tất (${failure.javaClass.simpleName})")
        }
    }

    fun sanMatches(certificate: X509Certificate, host: String): Boolean {
        val value = host.removeSurrounding("[", "]")
        val ip = value.contains(':') || IPV4.matches(value)
        return certificate.subjectAlternativeNames.orEmpty().any { san ->
            val name = san.getOrNull(1) as? String ?: return@any false
            when (san.firstOrNull()) {
                7 -> ip && InetAddress.getByName(name) == InetAddress.getByName(value)
                2 -> !ip && (name.equals(value, true) ||
                    (name.startsWith("*.") && name.substring(2).equals(value.substringAfter('.', ""), true)))
                else -> false
            }
        }
    }

    fun openssl(configured: String?): String? {
        if (configured != null) return configured
        val installed = listOfNotNull(System.getenv("ProgramFiles"), System.getenv("ProgramFiles(x86)"))
            .map { Paths.get(it, "Git", "usr", "bin", "openssl.exe") }.firstOrNull(Files::isRegularFile)
        return installed?.toString() ?: "openssl.exe".takeIf { run(listOf(it, "version"))?.exit == 0 }
    }

    fun legacy(executable: String, origin: URI, version: String): Legacy {
        val host = origin.host.removeSurrounding("[", "]")
        val hostFlag = if (host.contains(':') || IPV4.matches(host)) "-verify_ip" else "-verify_hostname"
        val result = run(listOf(executable, "s_client", "-connect", "${origin.host}:${origin.port.takeIf { it >= 0 } ?: 443}",
            "-servername", host, version, "-cipher", "DEFAULT@SECLEVEL=0", "-msg",
            "-verify_return_error", hostFlag, host)) ?: return Legacy.LOCAL_UNSUPPORTED
        val out = result.output + result.errors
        return when {
            out.contains("ServerHello") || out.contains("BEGIN CERTIFICATE") -> Legacy.ACCEPTED
            out.contains("ClientHello") && PEER_ALERT.containsMatchIn(out) -> Legacy.REJECTED
            LOCAL_OPENSSL_ERROR.containsMatchIn(out) -> Legacy.LOCAL_UNSUPPORTED
            else -> Legacy.INCONCLUSIVE
        }
    }

    private class ProcessResult(val exit: Int, val output: String, val errors: String) {
        fun header(name: String): String? = output.lineSequence().takeWhile { it.isNotBlank() }.firstOrNull {
            it.substringBefore(':').equals(name, true)
        }?.substringAfter(':')?.trim()
    }

    private fun run(args: List<String>): ProcessResult? {
        val process = try {
            ProcessBuilder(args).start()
        } catch (_: IOException) {
            return null
        }
        try {
            process.outputStream.close()
            val output = CompletableFuture.supplyAsync { process.inputStream.bufferedReader().use { it.readText() } }
            val errors = CompletableFuture.supplyAsync { process.errorStream.bufferedReader().use { it.readText() } }
            if (!process.waitFor(15, TimeUnit.SECONDS)) return ProcessResult(-1, "", "")
            return ProcessResult(process.exitValue(), output.get(2, TimeUnit.SECONDS), errors.get(2, TimeUnit.SECONDS))
        } finally {
            if (process.isAlive) process.destroyForcibly()
        }
    }

    const val DUMMY_MARKER = "check_http"
    private const val DUMMY_LOGIN = """{"username": "$DUMMY_MARKER", "password": "$DUMMY_MARKER"}"""
    private val IPV4 = Regex("""[0-9]+(?:\.[0-9]+){3}""")
    private val REFUSED = Regex("connection refused|actively refused", RegexOption.IGNORE_CASE)
    private val LOCAL_OPENSSL_ERROR = Regex(
        "unknown option|unrecognized option|no protocols available|no ciphers available|unsupported protocol|no suitable signature algorithm",
        RegexOption.IGNORE_CASE,
    )
    private val PEER_ALERT = Regex("""(?im)^<<<[^\r\n]*Alert[^\r\n]*(?:protocol_version|handshake_failure)""")
}
