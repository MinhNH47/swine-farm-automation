package com.nextrobotics.swinefarm.core.utils

import java.net.URLEncoder
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.CodingErrorAction
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Che mật khẩu trong file trace Playwright đã lưu.
 *
 * Trace ghi giá trị ô nhập vào DOM snapshot và body request vào `resources/`, nên mật khẩu đã gõ
 * nằm trong trace dù có tạm dừng ghi lúc nhập. Che sau khi lưu giữ được toàn bộ trace (kể cả các
 * lần đăng nhập lại) mà không để lại mật khẩu.
 */
object TraceRedactor {

    const val MASK = "********"

    /**
     * Thay mọi [secrets] trong các entry dạng chữ của [zip] bằng [MASK], gồm cả dạng escape JSON và dạng mã hóa URL.
     * Trả false khi sau khi che vẫn còn [secrets] ở bất kỳ entry nào (ví dụ entry nhị phân); khi đó không nên giữ file.
     */
    fun redact(zip: Path, secrets: Collection<String>): Boolean {
        val forms = formsOf(secrets)
        if (forms.isEmpty()) return true

        val entries = read(zip)
        val redacted = entries.map { (name, bytes) -> name to (redactText(bytes, forms) ?: bytes) }
        if (redacted.any { (_, bytes) -> containsAny(bytes, forms) }) return false

        val tmp = Files.createTempFile(zip.parent, zip.fileName.toString(), ".tmp")
        ZipOutputStream(Files.newOutputStream(tmp)).use { out ->
            for ((name, bytes) in redacted) {
                out.putNextEntry(ZipEntry(name))
                out.write(bytes)
                out.closeEntry()
            }
        }
        Files.move(tmp, zip, StandardCopyOption.REPLACE_EXISTING)
        return true
    }

    /** Mọi dạng của [secrets] có thể nằm trong file: nguyên văn, escape JSON, mã hóa URL; dạng dài đứng trước. */
    internal fun formsOf(secrets: Collection<String>): List<String> =
        secrets.filter { it.isNotBlank() }.flatMap { variantsOf(it) }.distinct().sortedByDescending { it.length }

    /** Các entry (tên, nội dung) của file zip, bỏ thư mục. */
    internal fun read(zip: Path): List<Pair<String, ByteArray>> =
        ZipInputStream(Files.newInputStream(zip)).use { input ->
            generateSequence { input.nextEntry }.filterNot { it.isDirectory }.map { it.name to input.readBytes() }.toList()
        }

    private fun variantsOf(secret: String): List<String> = listOf(
        secret,
        jsonEscape(secret),
        URLEncoder.encode(secret, Charsets.UTF_8),
        URLEncoder.encode(secret, Charsets.UTF_8).replace("+", "%20"),
    )

    private fun jsonEscape(s: String): String = buildString {
        for (c in s) {
            when {
                c == '"' -> append("\\\"")
                c == '\\' -> append("\\\\")
                c < ' ' -> append("\\u%04x".format(c.code))
                else -> append(c)
            }
        }
    }

    /** Nội dung đã che, hoặc null khi entry không phải chữ UTF-8 hay không có gì để che. */
    private fun redactText(bytes: ByteArray, forms: List<String>): ByteArray? {
        val text = try {
            Charsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(bytes)).toString()
        } catch (_: CharacterCodingException) {
            return null
        }
        var out = text
        for (f in forms) out = out.replace(f, MASK)
        return if (out == text) null else out.toByteArray(Charsets.UTF_8)
    }

    private fun containsAny(bytes: ByteArray, forms: List<String>): Boolean =
        forms.any { indexOf(bytes, it.toByteArray(Charsets.UTF_8)) >= 0 }

    /** Vị trí đầu tiên của [target] trong [data]; -1 khi không có. */
    internal fun indexOf(data: ByteArray, target: ByteArray): Int {
        if (target.isEmpty() || target.size > data.size) return -1
        outer@ for (i in 0..data.size - target.size) {
            for (j in target.indices) if (data[i + j] != target[j]) continue@outer
            return i
        }
        return -1
    }
}
