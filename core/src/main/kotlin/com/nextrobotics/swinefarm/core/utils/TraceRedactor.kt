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
        val forms = formsOf(secrets) ?: return true

        val entries = read(zip)
        val redacted = entries.map { (name, bytes) -> name to (redactText(bytes, forms) ?: bytes) }
        if (redacted.any { (name, bytes) ->
                forms.containsMatchIn(name) || forms.containsMatchIn(bytes.toString(Charsets.UTF_8))
            }
        ) return false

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

    /** Khớp không phân biệt hoa thường với dạng nguyên văn, escape JSON và mã hóa URL. */
    internal fun formsOf(secrets: Collection<String>): Regex? {
        val variants = secrets.filter(String::isNotBlank).distinct().sortedByDescending(String::length)
            .flatMap { listOf(urlPattern(it), Regex.escape(jsonEscape(it)), Regex.escape(it)) }.distinct()
        if (variants.isEmpty()) return null
        return Regex(variants.joinToString("|"), RegexOption.IGNORE_CASE)
    }

    /** Các entry (tên, nội dung) của file zip, bỏ thư mục. */
    internal fun read(zip: Path): List<Pair<String, ByteArray>> =
        ZipInputStream(Files.newInputStream(zip)).use { input ->
            generateSequence { input.nextEntry }.filterNot { it.isDirectory }.map { it.name to input.readBytes() }.toList()
        }

    /** Một ký tự Unicode đổi hoa thường có thể đổi cả dãy byte đã mã hóa URL. */
    private fun urlPattern(secret: String): String = buildString {
        secret.codePoints().forEach { codePoint ->
            val variants = listOf(codePoint, Character.toLowerCase(codePoint), Character.toUpperCase(codePoint))
                .map { URLEncoder.encode(String(Character.toChars(it)), Charsets.UTF_8) }.distinct()
            if (variants == listOf("+")) {
                append("""(?:\+|%20)""")
            } else if (variants.size == 1) {
                append(Regex.escape(variants.single()))
            } else {
                append(variants.joinToString("|", "(?:", ")", transform = Regex::escape))
            }
        }
    }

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
    private fun redactText(bytes: ByteArray, forms: Regex): ByteArray? {
        val text = try {
            Charsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(bytes)).toString()
        } catch (_: CharacterCodingException) {
            return null
        }
        val redacted = forms.replace(text, MASK)
        return if (redacted == text) null else redacted.toByteArray(Charsets.UTF_8)
    }
}
