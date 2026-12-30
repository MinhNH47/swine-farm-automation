package com.nextrobotics.swinefarm.tests.support

import com.nextrobotics.swinefarm.core.utils.TimeText
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardOpenOption.CREATE_NEW
import java.nio.file.StandardWatchEventKinds.ENTRY_CREATE
import java.nio.file.StandardWatchEventKinds.ENTRY_MODIFY
import java.time.Duration
import java.time.Instant
import java.util.concurrent.TimeUnit

/**
 * Câu trả lời trong tệp xác nhận, đọc bằng [parse]; null khi chưa có hoặc chưa dùng được. Tệp có nội dung mà [parse] trả null thì gửi nội dung
 * cho [rejected] để người ghi sửa ngay.
 */
internal fun <T : Any> InstallationCheckpoints.Request.answer(rejected: (String) -> Unit, parse: (String) -> T?): T? {
    // Đọc byte để tệp lưu sai mã hóa vẫn báo được là sai dạng
    val text = runCatching { String(Files.readAllBytes(confirmed)) }.getOrNull()?.takeIf(String::isNotBlank) ?: return null
    return parse(text) ?: null.also { rejected(text) }
}

/** Hands off operator actions using fresh files for each run. No infrastructure commands are issued. */
internal class InstallationCheckpoints(root: Path, testId: String) {
    private val directory = Files.createTempDirectory(root, "$testId-")

    class Request internal constructor(internal val confirmed: Path, internal val issued: Instant, val label: String)

    /** [details] là nội dung gửi kèm cho người thao tác (biển số, kịch bản), ghi từ dòng 2 của tệp ready. */
    fun request(label: String, details: List<String> = emptyList()): Request {
        val issued = Instant.now()
        Files.writeString(directory.resolve("$label.ready"), (listOf(issued.toString()) + details).joinToString("\n"), CREATE_NEW)
        return Request(directory.resolve("$label.confirmed"), issued, directory.resolve(label).toString())
    }

    fun await(request: Request, timeout: Duration = Duration.ofMinutes(10), observe: () -> Unit = {}): Instant? {
        val deadline = System.nanoTime() + timeout.toNanos()
        directory.fileSystem.newWatchService().use { watcher ->
            directory.register(watcher, ENTRY_CREATE, ENTRY_MODIFY)
            while (true) {
                observe()
                confirmation(request)?.let { return it }
                val remaining = deadline - System.nanoTime()
                if (remaining <= 0) return null
                val tick = watcher.poll(minOf(remaining, TimeUnit.SECONDS.toNanos(1)), TimeUnit.NANOSECONDS)
                tick?.pollEvents()
                tick?.reset()
            }
        }
    }

    /** Giờ trong tệp xác nhận. [toLocal] đổi giờ đó sang đồng hồ máy test khi người thao tác ghi theo đồng hồ máy khác. */
    fun confirmation(request: Request, toLocal: (Instant) -> Instant = { it }): Instant? = request.confirmed.takeIf(Files::isRegularFile)?.let {
        try {
            TimeText.parseInstant(Files.readString(it).trim())?.let(toLocal)?.takeUnless { time ->
                time.isBefore(request.issued.truncatedTo(java.time.temporal.ChronoUnit.SECONDS)) || time.isAfter(Instant.now())
            }
        } catch (_: java.io.IOException) {
            null
        }
    }
}
