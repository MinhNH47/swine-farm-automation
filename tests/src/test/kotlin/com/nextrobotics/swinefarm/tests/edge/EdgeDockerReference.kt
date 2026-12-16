package com.nextrobotics.swinefarm.tests.edge

import com.nextrobotics.swinefarm.core.config.EnvConfig
import java.io.IOException
import java.time.Instant
import java.util.concurrent.TimeUnit

/** Read-only host observation. SSH uses a preconfigured alias and trusted host key. */
internal object EdgeDockerReference {
    const val SSH_ALIAS_KEY = "SF_EDGE_SSH_ALIAS"

    enum class Container(val id: String) { POSTGRES("ai_camera_postgres"), PPE("ai_camera_ppe") }

    fun startedAt(expectedHost: String, container: Container): Instant? {
        val alias = EnvConfig.optional(SSH_ALIAS_KEY)?.takeIf(SSH_ALIAS::matches) ?: return null
        val process = try {
            ProcessBuilder(
                "ssh", "-o", "BatchMode=yes", "-o", "StrictHostKeyChecking=yes",
                "-o", "ConnectTimeout=5", alias, STARTED_AT_COMMAND + container.id,
            ).redirectError(ProcessBuilder.Redirect.DISCARD).start()
        } catch (_: IOException) {
            return null
        }
        try {
            if (!process.waitFor(12, TimeUnit.SECONDS) || process.exitValue() != 0) return null
            val result = process.inputReader(Charsets.UTF_8).use { it.readLines() }
            if (result.size != 2 || result[0].trim() != expectedHost) return null
            return runCatching { Instant.parse(result[1].trim()) }.getOrNull()
        } catch (_: IOException) {
            return null
        } finally {
            if (process.isAlive) process.destroyForcibly()
        }
    }

    private val SSH_ALIAS = Regex("""[A-Za-z0-9][A-Za-z0-9._-]*""")
    private const val STARTED_AT_COMMAND = "hostname && docker inspect --format '{{.State.StartedAt}}' "
}
