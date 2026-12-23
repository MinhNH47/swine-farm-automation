package com.nextrobotics.swinefarm.tests.events

import java.nio.file.Path
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle
import java.util.concurrent.TimeUnit

/** OCR giờ ghi trên ảnh khung hình chính. Ảnh đi qua stdin, không tạo artifact. */
internal object BurnedVideoClock {
    fun crop(value: String): List<Double>? {
        val numbers = value.split(',').map { it.trim().toDoubleOrNull() ?: return null }
        if (numbers.size != 4 || numbers.any { it !in 0.0..1.0 }) return null
        val (x, y, width, height) = numbers
        return numbers.takeIf { width > 0 && height > 0 && x + width <= 1 && y + height <= 1 }
    }

    fun read(tesseract: Path, pixels: ByteArray): LocalTime? {
        val process = ProcessBuilder(tesseract.toString(), "stdin", "stdout", "--psm", "7",
            "-c", "tessedit_char_whitelist=0123456789:")
            .redirectError(ProcessBuilder.Redirect.DISCARD).start()
        return try {
            process.outputStream.use { it.write(pixels) }
            if (!process.waitFor(8, TimeUnit.SECONDS) || process.exitValue() != 0) return null
            parse(process.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() })
        } finally {
            if (process.isAlive) process.destroyForcibly()
        }
    }

    private fun parse(text: String): LocalTime? = CLOCK.findAll(text)
        .mapNotNull { runCatching { LocalTime.parse(it.value, FORMAT) }.getOrNull() }.distinct().singleOrNull()

    private val CLOCK = Regex("""(?<!\d)\d{2}:\d{2}:\d{2}(?!\d)""")
    private val FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss").withResolverStyle(ResolverStyle.STRICT)
}
