package com.nextrobotics.swinefarm.tests.edge

import com.nextrobotics.swinefarm.core.config.EnvConfig
import java.io.IOException
import java.time.Instant
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit

/** Read-only host observation. SSH uses a preconfigured alias and trusted host key. */
internal object EdgeDockerReference {
    const val SSH_ALIAS_KEY = "SF_EDGE_SSH_ALIAS"

    enum class Container(val id: String) { POSTGRES("ai_camera_postgres"), PPE("ai_camera_ppe") }

    data class Run(val startedAt: Instant, val restarts: Int)

    fun startedAt(expectedHost: String, container: Container): Instant? = instant(expectedHost, container, STARTED_AT)

    /** Lúc [container] dừng hẳn ở lần dừng gần nhất. */
    fun finishedAt(expectedHost: String, container: Container): Instant? = instant(expectedHost, container, "{{.State.FinishedAt}}")

    /** Độ lệch đồng hồ của máy [expectedHost], đo bằng một lệnh chỉ đọc giờ. */
    fun clockOffset(expectedHost: String): ClockOffset? = remote("hostname && read -r _ && date +%s%3N") { process ->
        ClockOffset.ask(process.inputReader(Charsets.UTF_8), process.outputWriter(Charsets.UTF_8), expectedHost)
    }

    /** Lần chạy hiện tại và số lần Docker đã tự khởi động lại [container]. */
    fun run(expectedHost: String, container: Container): Run? = inspect(expectedHost, container, "$STARTED_AT {{.RestartCount}}")?.let(::parseRun)

    internal fun parseRun(line: String): Run? {
        val (started, count) = line.split(' ').takeIf { it.size == 2 } ?: return null
        return Run(runCatching { Instant.parse(started) }.getOrNull() ?: return null, count.toIntOrNull() ?: return null)
    }

    private fun instant(expectedHost: String, container: Container, format: String): Instant? =
        inspect(expectedHost, container, format)?.let { runCatching { Instant.parse(it) }.getOrNull() }

    private fun inspect(expectedHost: String, container: Container, format: String): String? =
        remote("hostname && docker inspect --format '$format' ${container.id}") { process ->
            val result = process.inputReader(Charsets.UTF_8).readLines()
            if (process.waitFor() == 0 && result.size == 2 && result[0].trim() == expectedHost) result[1].trim() else null
        }

    /** Chạy [command] chỉ đọc qua SSH rồi đọc kết quả bằng [read]; null khi thiếu cấu hình, lỗi kết nối hoặc quá giờ. */
    private fun <T : Any> remote(command: String, read: (Process) -> T?): T? {
        val alias = EnvConfig.optional(SSH_ALIAS_KEY)?.takeIf(SSH_ALIAS::matches) ?: return null
        val process = try {
            ProcessBuilder(
                "ssh", "-o", "BatchMode=yes", "-o", "StrictHostKeyChecking=yes", "-o", "ConnectTimeout=5", alias, command,
            ).redirectError(ProcessBuilder.Redirect.DISCARD).start()
        } catch (_: IOException) {
            return null
        }
        // Lượt đọc dòng có thể treo, nên ngắt kết nối khi quá giờ để nó dừng
        val watchdog = CompletableFuture.runAsync({ process.destroyForcibly() }, CompletableFuture.delayedExecutor(SSH_LIMIT, TimeUnit.SECONDS))
        return try {
            read(process)
        } catch (_: IOException) {
            null
        } finally {
            watchdog.cancel(false)
            process.destroyForcibly()
        }
    }

    private val SSH_ALIAS = Regex("""[A-Za-z0-9][A-Za-z0-9._-]*""")
    private const val STARTED_AT = "{{.State.StartedAt}}"
    private const val SSH_LIMIT = 12L
}
