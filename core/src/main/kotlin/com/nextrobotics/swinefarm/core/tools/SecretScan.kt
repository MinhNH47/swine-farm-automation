package com.nextrobotics.swinefarm.core.tools

import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.utils.TraceRedactor
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.util.concurrent.TimeUnit
import kotlin.system.exitProcess

/**
 * Bước kiểm tra lộ mật khẩu. Tự chạy sau `:tests:test`; chạy riêng: `gradlew.bat :tests:secretScan`.
 *
 * - Giá trị mọi khóa `*_PASS` (nguyên văn, escape JSON, mã hóa URL) không có trong file git có thể commit
 *   và trong thư mục kết quả (`reports/`, kết quả test của Gradle), kể cả bên trong file zip (trace).
 * - Git không theo dõi `.env`, `reports/`, trace, video; `.env.example` để trống mọi khóa `*_PASS`.
 * - Code Kotlin không chèn mật khẩu vào chuỗi, không đưa mật khẩu vào log hay `println`,
 *   không viết cứng URL, IP, không bật cứng bỏ qua lỗi chứng chỉ HTTPS.
 *
 * Kết quả chỉ nêu file, dòng, quy tắc và tên khóa; không in giá trị.
 */
object SecretScan {

    data class Finding(val location: String, val rule: String) {
        override fun toString(): String = "$location: $rule"
    }

    private const val MAX_FILE_BYTES = 64L * 1024 * 1024
    private val BINARY_EXTENSIONS = setOf("png", "jpg", "jpeg", "gif", "webp", "ico", "webm", "mp4", "woff", "woff2", "ttf", "eot", "jar", "class")
    private val CODE_EXTENSIONS = setOf("kt", "kts")
    private val FORBIDDEN_TRACKED = Regex("""(^|/)\.env$|^reports/|\.(zip|webm|mp4)$""")

    // Quy tắc code: chuỗi trong code được xóa nội dung trước khi tìm tên biến, để chữ "password" trong câu thông báo không bị tính.
    private val STRING_LITERAL = Regex(""""(?:[^"\\]|\\.)*"""")
    private val PASSWORD_TEMPLATE = Regex("\\$\\{[^}]*\\bpassword\\b(?!\\s*\\.\\s*length)[^}]*}|\\$" + "password\\b")
    private val LOG_CALL = Regex("""\b(println|print|log\.(trace|debug|info|warn|error))\s*\(""")
    private val PASSWORD_NAME = Regex("""\bpassword\b(?!\s*\.\s*length)""")
    private val URL_OR_IP = Regex("""https?://|(?<![\w./-])\d{1,3}(\.\d{1,3}){3}(?![\w.])""")
    private val IGNORE_HTTPS = Regex("""setIgnoreHTTPSErrors\(\s*true\s*\)""")
    private val COMMENT = Regex("""^\s*(//|/?\*)""")

    /**
     * @param secrets tên khóa → mật khẩu
     * @param outputDirs thư mục kết quả bị git bỏ qua nhưng vẫn cần quét (reports/, build/test-results…)
     */
    fun run(root: Path, secrets: Map<String, String>, outputDirs: List<Path>): List<Finding> {
        val forms = secrets.mapValues { (_, value) -> TraceRedactor.formsOf(listOf(value)) }
        val committable = git(root, "ls-files", "-z", "--cached", "--others", "--exclude-standard").map(root::resolve)
        val outputs = outputDirs.filter(Files::isDirectory).flatMap { dir ->
            Files.walk(dir).use { files -> files.filter(Files::isRegularFile).toList() }
        }
        return buildList {
            git(root, "ls-files", "-z", "--cached").filter(FORBIDDEN_TRACKED::containsMatchIn).forEach {
                add(Finding(it, "git đang theo dõi file không được commit (.env, reports/, trace, video)"))
            }
            (committable + outputs).distinct().filter(Files::isRegularFile).forEach { file ->
                addAll(scanValues(root, file, forms))
                if (extensionOf(file.fileName.toString()) in CODE_EXTENSIONS && file.fileName.toString() != "SecretScan.kt") {
                    addAll(scanCode(root, file))
                }
            }
            root.resolve(".env.example").takeIf(Files::isRegularFile)?.let { addAll(scanEnvExample(root, it)) }
        }
    }

    private fun scanValues(root: Path, file: Path, forms: Map<String, List<String>>): List<Finding> {
        val name = file.fileName.toString()
        if (forms.isEmpty() || extensionOf(name) in BINARY_EXTENSIONS || Files.size(file) > MAX_FILE_BYTES) return emptyList()
        val location = relative(root, file)
        if (extensionOf(name) == "zip") {
            val entries = runCatching { TraceRedactor.read(file) }.getOrElse { return listOf(Finding(location, "không đọc được file zip để quét")) }
            return entries.filter { (entry, _) -> extensionOf(entry) !in BINARY_EXTENSIONS }.flatMap { (entry, bytes) ->
                leaks(bytes, forms).keys.map { key -> Finding("$location!$entry", "chứa giá trị $key") }
            }
        }
        val bytes = Files.readAllBytes(file)
        return leaks(bytes, forms).map { (key, index) -> Finding("$location:${lineAt(bytes, index)}", "chứa giá trị $key") }
    }

    private fun scanCode(root: Path, file: Path): List<Finding> {
        val location = relative(root, file)
        return Files.readAllLines(file, Charsets.UTF_8).withIndex().flatMap { (i, line) ->
            val code = STRING_LITERAL.replace(line, "\"\"")
            buildList {
                if (PASSWORD_TEMPLATE.containsMatchIn(line)) add("chèn mật khẩu vào chuỗi")
                if (LOG_CALL.containsMatchIn(code) && PASSWORD_NAME.containsMatchIn(code)) add("đưa mật khẩu vào log hoặc println")
                if (!COMMENT.containsMatchIn(line) && URL_OR_IP.containsMatchIn(line)) add("viết cứng URL hoặc IP (đọc qua EnvConfig)")
                if (IGNORE_HTTPS.containsMatchIn(code)) add("bật cứng bỏ qua lỗi chứng chỉ HTTPS")
            }.map { Finding("$location:${i + 1}", it) }
        }
    }

    private fun scanEnvExample(root: Path, file: Path): List<Finding> =
        Files.readAllLines(file, Charsets.UTF_8).withIndex().filter { (_, raw) ->
            val line = raw.trim()
            !line.startsWith("#") && line.contains('=') &&
                EnvConfig.isSecretKey(line.substringBefore('=').trim()) && line.substringAfter('=').isNotBlank()
        }.map { Finding("${relative(root, file)}:${it.index + 1}", "khóa mật khẩu phải để trống") }

    /** Tên khóa → vị trí đầu tiên giá trị của khóa đó xuất hiện trong [bytes]. */
    private fun leaks(bytes: ByteArray, forms: Map<String, List<String>>): Map<String, Int> =
        forms.mapNotNull { (key, variants) ->
            variants.map { TraceRedactor.indexOf(bytes, it.toByteArray(Charsets.UTF_8)) }.filter { it >= 0 }.minOrNull()?.let { key to it }
        }.toMap()

    private fun lineAt(bytes: ByteArray, index: Int): Int = 1 + (0 until index).count { bytes[it] == '\n'.code.toByte() }

    private fun extensionOf(name: String): String = name.substringAfterLast('.', "").lowercase()

    private fun relative(root: Path, file: Path): String = root.relativize(file).toString().replace('\\', '/')

    private fun git(root: Path, vararg args: String): List<String> {
        val process = ProcessBuilder(listOf("git", *args)).directory(root.toFile())
            .redirectError(ProcessBuilder.Redirect.INHERIT).start()
        val output = process.inputStream.readBytes().toString(Charsets.UTF_8)
        check(process.waitFor(60, TimeUnit.SECONDS) && process.exitValue() == 0) { "Lệnh git ${args.joinToString(" ")} lỗi" }
        return output.split('\u0000').filter { it.isNotEmpty() }
    }
}

/** `SecretScan <thư mục gốc> [thư mục kết quả…]`; có vi phạm thì thoát mã 1. */
fun main(args: Array<String>) {
    val root = Paths.get(args.firstOrNull() ?: ".").toAbsolutePath().normalize()
    val secrets = EnvConfig.secrets()
    if (secrets.isEmpty()) println("Secret scan: chưa khai báo khóa *_PASS nào, chỉ kiểm quy tắc code và file git.")
    val findings = SecretScan.run(root, secrets, args.drop(1).map(root::resolve))
    if (findings.isEmpty()) {
        println("Secret scan: đạt (${secrets.size} khóa mật khẩu, không thấy rò rỉ).")
        return
    }
    System.err.println("Secret scan: ${findings.size} vi phạm (chỉ nêu vị trí, không in giá trị):")
    findings.forEach { System.err.println("  $it") }
    exitProcess(1)
}
