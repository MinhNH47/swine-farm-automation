package com.nextrobotics.swinefarm.core.config

import org.slf4j.LoggerFactory
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths

/**
 * Cấu hình chạy test.
 *
 * Thứ tự đọc 1 khóa: System property → biến môi trường → file `.env`
 * (`ENV_FILE`, `./.env`, `../.env`) → mặc định.
 * Giá trị không bao giờ được ghi ra log.
 */
object EnvConfig {

    private val log = LoggerFactory.getLogger(EnvConfig::class.java)

    private val fileValues: Map<String, String> by lazy { loadDotEnv() }

    // ── Đọc khóa ──────────────────────────────────────────────────────────────

    /** Giá trị của [key], null khi không khai báo hoặc rỗng. */
    fun optional(key: String): String? = raw(key) ?: fileValues[key].cleaned()

    fun optional(key: String, default: String): String = optional(key) ?: default

    /** Giá trị của [key]; thiếu thì báo lỗi nêu tên biến (mật khẩu không nhận qua `-P`). */
    fun required(key: String): String =
        optional(key) ?: throw IllegalStateException(
            "Thiếu biến cấu hình $key. Khai báo trong .env (xem .env.example) hoặc biến môi trường" +
                if (isSecretKey(key)) "" else ", hoặc -P$key=...",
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

    val baseUrl: String by lazy { required("SF_URL").trimEnd('/') }
    val defaultTimeoutMs: Int by lazy { int("SF_TIMEOUT_MS", 10_000) }
    val headless: Boolean by lazy { boolean("SF_HEADLESS", false) }
    val slowMoMs: Double by lazy { int("SF_SLOW_MO_MS", 0).toDouble() }

    /** Channel Chromium (`chrome`, `msedge`); `chromium` thì dùng Chromium do Playwright cài. */
    val browserChannel: String? by lazy { optional("SF_BROWSER_CHANNEL", "chrome").takeUnless { it == "chromium" } }

    /** Viewport desktop dạng `1440x900`. */
    val viewport: Pair<Int, Int> by lazy {
        val parts = optional("SF_VIEWPORT", "1440x900").lowercase().split("x").mapNotNull { it.trim().toIntOrNull() }
        check(parts.size == 2) { "Biến SF_VIEWPORT phải có dạng <rộng>x<cao>, ví dụ 1440x900" }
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

    /** Đường dẫn tới file [fileName] trong thư mục báo cáo [dir], tạo thư mục khi chưa có. */
    fun reportPath(dir: String, fileName: String): Path {
        val path = Paths.get(dir).resolve(fileName)
        Files.createDirectories(path.parent)
        return path
    }

    // ── Tài khoản, bí mật ─────────────────────────────────────────────────────

    /** Tài khoản của [role]; chỉ đọc khi được gọi để test không cần tài khoản vẫn chạy được. */
    fun credentials(role: Role): Credentials =
        Credentials(username = required(role.userKey), password = required(role.passKey))

    /** true khi đã khai báo đủ user và password của [role]. */
    fun hasCredentials(role: Role): Boolean = optional(role.userKey) != null && optional(role.passKey) != null

    /** Khóa chứa mật khẩu: không nhận qua `-P`, phải che trong mọi file báo cáo. */
    fun isSecretKey(key: String): Boolean = key.endsWith("_PASS")

    /** Tên khóa → giá trị của mọi khóa mật khẩu đã khai báo (System property, biến môi trường, `.env`). */
    fun secrets(): Map<String, String> =
        (System.getProperties().stringPropertyNames() + System.getenv().keys + fileValues.keys)
            .filter(::isSecretKey)
            .mapNotNull { key -> optional(key)?.let { key to it } }
            .toMap()

    /** Tên mọi khóa có giá trị (System property, biến môi trường, `.env`) kết thúc bằng [suffix]. */
    fun declaredKeys(suffix: String): Set<String> =
        (System.getProperties().stringPropertyNames() + System.getenv().keys + fileValues.keys)
            .filter { it.endsWith(suffix) && optional(it) != null }.toSet()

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

    /** Đọc dòng `KEY=VALUE`; bỏ dòng trống, dòng `#`, tiền tố `export`, dấu nháy bao quanh. */
    private fun parse(lines: List<String>): Map<String, String> =
        lines.asSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") && it.contains('=') }
            .map { it.removePrefix("export ").trim() }
            .associate { line ->
                val key = line.substringBefore('=').trim()
                val value = line.substringAfter('=').trim()
                val quoted = value.length >= 2 && value.first() in "\"'" && value.last() == value.first()
                key to if (quoted) value.substring(1, value.length - 1) else value
            }
}
