package com.nextrobotics.swinefarm.tests.edge

import com.nextrobotics.swinefarm.core.config.EnvConfig
import java.io.IOException
import java.time.Instant
import java.util.concurrent.TimeUnit

/** Read-only host observation. SSH uses a preconfigured alias and trusted host key. */
internal object EdgeDockerReference {
    const val SSH_ALIAS_KEY = "SF_EDGE_SSH_ALIAS"

    enum class Container(val id: String) { POSTGRES("ai_camera_postgres"), PPE("ai_camera_ppe") }

    data class Run(val startedAt: Instant, val restarts: Int)

    fun startedAt(expectedHost: String, container: Container): Instant? = inspect(expectedHost, container, STARTED_AT)
        ?.let { runCatching { Instant.parse(it) }.getOrNull() }

    /** Lần chạy hiện tại và số lần Docker đã tự khởi động lại [container]. */
    fun run(expectedHost: String, container: Container): Run? = inspect(expectedHost, container, "$STARTED_AT {{.RestartCount}}")?.let(::parseRun)

    internal fun parseRun(line: String): Run? {
        val (started, count) = line.split(' ').takeIf { it.size == 2 } ?: return null
        return Run(runCatching { Instant.parse(started) }.getOrNull() ?: return null, count.toIntOrNull() ?: return null)
    }

    private fun inspect(expectedHost: String, container: Container, format: String): String? {
        val alias = EnvConfig.optional(SSH_ALIAS_KEY)?.takeIf(SSH_ALIAS::matches) ?: return null
        val process = try {
            ProcessBuilder(
                "ssh", "-o", "BatchMode=yes", "-o", "StrictHostKeyChecking=yes",
                "-o", "ConnectTimeout=5", alias, "hostname && docker inspect --format '$format' ${container.id}",
            ).redirectError(ProcessBuilder.Redirect.DISCARD).start()
        } catch (_: IOException) {
            return null
        }
        try {
            if (!process.waitFor(12, TimeUnit.SECONDS) || process.exitValue() != 0) return null
            val result = process.inputReader(Charsets.UTF_8).use { it.readLines() }
            if (result.size != 2 || result[0].trim() != expectedHost) return null
            return result[1].trim()
        } catch (_: IOException) {
            return null
        } finally {
            if (process.isAlive) process.destroyForcibly()
        }
    }

    private val SSH_ALIAS = Regex("""[A-Za-z0-9][A-Za-z0-9._-]*""")
    private const val STARTED_AT = "{{.State.StartedAt}}"
}
