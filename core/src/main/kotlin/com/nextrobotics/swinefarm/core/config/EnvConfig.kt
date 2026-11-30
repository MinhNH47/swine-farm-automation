package com.nextrobotics.swinefarm.core.config

import org.slf4j.LoggerFactory
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths

/**
 * Cấu hình chạy test.
 *
 * Thứ tự đọc 1 khóa: System property → biến môi trường → file `.env`
 * (`ENV_FILE`, `./.env`, `../.env`) → classpath `env/<ENV>.env` → mặc định.
 * Giá trị không bao giờ được ghi ra log.
 */
object EnvConfig {

    private val log = LoggerFactory.getLogger(EnvConfig::class.java)

    /** Tên môi trường cho file classpath `env/<ENV>.env`; chỉ đọc từ System property hoặc biến môi trường. */
    val env: String = raw("ENV") ?: "staging"

    private val fileValues: Map<String, String> by lazy { loadClasspathEnv() + loadDotEnv() }

    // ── Đọc khóa ──────────────────────────────────────────────────────────────

    /** Giá trị của [key], null khi không khai báo hoặc rỗng. */
    fun optional(key: String): String? = raw(key) ?: fileValues[key].cleaned()

    fun optional(key: String, default: String): String = optional(key) ?: default

    /** Giá trị của [key]; thiếu thì báo lỗi nêu tên biến. */
    fun required(key: String): String =
        optional(key) ?: throw IllegalStateException(
            "Thiếu biến cấu hình $key. Khai báo trong .env (xem .env.example), biến môi trường hoặc -P$key=..."
        )

    fun int(key: String, default: Int): Int {
        val v = optional(key) ?: return default
        return v.toIntOrNull() ?: throw IllegalStateException("Biến $key phải là số nguyên")
    }

    fun boolean(key: String, default: Boolean): Boolean =
        when (optional(key)?.lowercase()) {
            null -> default
            "true", "1", "yes" -> true
            "false", "0", "no" -> false
            else -> throw IllegalStateException("Biến $key phải là true hoặc false")
        }

    // ── Giá trị dùng chung ────────────────────────────────────────────────────

    val baseUrl: String by lazy { optional("SF_URL", "http://192.168.88.234:3000").trimEnd('/') }
    val defaultTimeoutMs: Int by lazy { int("SF_TIMEOUT_MS", 10_000) }
    val headless: Boolean by lazy { boolean("SF_HEADLESS", false) }
    val slowMoMs: Double by lazy { int("SF_SLOW_MO_MS", 0).toDouble() }

    /** Channel Chromium (`chrome`, `msedge`); rỗng thì dùng Chromium do Playwright cài. */
    val browserChannel: String? by lazy { optional("SF_BROWSER_CHANNEL", "chrome").takeUnless { it == "chromium" } }

    /** Viewport desktop dạng `1440x900`. */
    val viewport: Pair<Int, Int> by lazy {
        val v = optional("SF_VIEWPORT", "1440x900")
        val parts = v.lowercase().split("x").mapNotNull { it.trim().toIntOrNull() }
        if (parts.size != 2) throw IllegalStateException("Biến SF_VIEWPORT phải có dạng <rộng>x<cao>, ví dụ 1440x900")
        parts[0] to parts[1]
    }
    val locale: String by lazy { optional("SF_LOCALE", "en-US") }
    val timezone: String by lazy { optional("SF_TIMEZONE", "Asia/Ho_Chi_Minh") }

    /** Bỏ qua lỗi chứng chỉ HTTPS; chỉ bật cho web test dùng chứng chỉ tự ký. */
    val ignoreHttpsErrors: Boolean by lazy { boolean("SF_IGNORE_HTTPS_ERRORS", false) }

    val trace: Boolean by lazy { boolean("SF_TRACE", true) }
    val recordVideo: Boolean by lazy { boolean("SF_RECORD_VIDEO", false) }

    const val REPORTS_DIR = "reports"
    val traceDir: String = "$REPORTS_DIR/traces"
    val screenshotDir: String = "$REPORTS_DIR/screenshots"
    val videoDir: String = "$REPORTS_DIR/videos"
    val allureResultsDir: String = "$REPORTS_DIR/allure-results"

    /** Tài khoản của [role]; chỉ đọc khi được gọi để test không cần tài khoản vẫn chạy được. */
    fun credentials(role: Role): Credentials =
        Credentials(username = required(role.userKey), password = required(role.passKey))

    /** true khi đã khai báo đủ user và password của [role]. */
    fun hasCredentials(role: Role): Boolean = optional(role.userKey) != null && optional(role.passKey) != null

    // ── Nội bộ ────────────────────────────────────────────────────────────────

    private fun String?.cleaned(): String? = this?.trim()?.takeIf { it.isNotEmpty() }

    private fun raw(key: String): String? = System.getProperty(key).cleaned() ?: System.getenv(key).cleaned()

    private fun loadDotEnv(): Map<String, String> {
        val candidates = listOfNotNull(raw("ENV_FILE")?.let { Paths.get(it) }, Paths.get(".env"), Paths.get("../.env"))
        val file = candidates.firstOrNull { Files.isRegularFile(it) }
        if (file == null) {
            log.info("Không thấy file .env; dùng System property, biến môi trường hoặc mặc định")
            return emptyMap()
        }
        log.info("Đọc cấu hình từ {}", file.toAbsolutePath().normalize())
        return parse(Files.readAllLines(file, Charsets.UTF_8))
    }

    private fun loadClasspathEnv(): Map<String, String> {
        val stream = EnvConfig::class.java.classLoader.getResourceAsStream("env/$env.env") ?: return emptyMap()
        return stream.use { parse(it.reader(Charsets.UTF_8).readLines()) }
    }

    /** Đọc dòng `KEY=VALUE`; bỏ dòng trống, dòng `#`, tiền tố `export`, dấu nháy bao quanh. */
    private fun parse(lines: List<String>): Map<String, String> =
        lines.asSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") && it.contains('=') }
            .map { it.removePrefix("export ").trim() }
            .associate { line ->
                val key = line.substringBefore('=').trim()
                var value = line.substringAfter('=').trim()
                if (value.length >= 2 && (value.first() == '"' || value.first() == '\'') && value.last() == value.first()) {
                    value = value.substring(1, value.length - 1)
                }
                key to value
            }

    /** Đường dẫn tuyệt đối tới thư mục báo cáo con, tạo khi chưa có. */
    fun reportPath(dir: String, fileName: String): Path {
        val path = Paths.get(dir).resolve(fileName)
        Files.createDirectories(path.parent)
        return path
    }
}
