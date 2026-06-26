package config

import org.slf4j.LoggerFactory
import java.util.Properties

object EnvConfig {
    private val log = LoggerFactory.getLogger(EnvConfig::class.java)

    private val ALLOWED_ENVS = setOf("staging", "production", "development")

    val env: String = (System.getProperty("ENV").cleaned() ?: System.getenv("ENV").cleaned() ?: "staging")
        .also {
            if (it !in ALLOWED_ENVS) error("EnvConfig: Môi trường '\$it' không hợp lệ. Chỉ chấp nhận: \$ALLOWED_ENVS")
        }

    val baseUrl: String = resolve("BASE_URL", "http://localhost:3000")
    val defaultTimeoutMs: Int = resolveInt("DEFAULT_TIMEOUT_MS", 10000)
    val headless: Boolean = resolveBoolean("HEADLESS", false)
    val slowMoMs: Double = resolveDouble("SLOW_MO_MS", 0.0)

// ── Credentials ──────────────────────────────────────────────────────────

    val adminUsername: String = resolve("ADMIN_USERNAME", "admin")
    val adminPassword: String = resolveRequired("ADMIN_PASSWORD")

    val operatorUsername: String = resolve("OPERATOR_USERNAME", "operator")
    val operatorPassword: String = resolveRequired("OPERATOR_PASSWORD")

    val guardUsername: String = resolve("GUARD_USERNAME", "guard")
    val guardPassword: String = resolveRequired("GUARD_PASSWORD")

// ── Video, Screenshot & Tracing ───────────────────────────────────────────

    /** Bật/tắt ghi hình video toàn cục (Nên tắt trên CI, chỉ bật khi debug) */
    val recordVideo: Boolean = resolveBoolean("RECORD_VIDEO", false)

    /** Bật/tắt Playwright Tracing */
    val enableTracing: Boolean = resolveBoolean("ENABLE_TRACING", false)

    val videoDir: String = resolve("VIDEO_DIR", "reports/videos")
    val screenshotDir: String = resolve("SCREENSHOT_DIR", "reports/screenshots")
    val allureResultsDir: String = resolve("ALLURE_RESULTS_DIR", "reports/allure-results")

// ── Private helpers ───────────────────────────────────────────────────────

    private val envFileProps: Properties by lazy { loadEnvFile() }

    // Sử dụng isNotBlank() thay vì isNotEmpty() để handle tốt hơn các chuỗi trắng
    private fun String?.cleaned(): String? = this?.trim()?.takeIf { it.isNotBlank() }

    private fun resolve(key: String, default: String): String =
        System.getProperty(key).cleaned()
            ?: System.getenv(key).cleaned()
            ?: envFileProps.getProperty(key).cleaned()
            ?: default

    private fun resolveRequired(key: String): String =
        System.getProperty(key).cleaned()
            ?: System.getenv(key).cleaned()
            ?: envFileProps.getProperty(key).cleaned()
            ?: error("EnvConfig: Thiếu cấu hình bảo mật quan trọng cho key '\$key'")

    private fun resolveInt(key: String, default: Int): Int {
        val raw = resolveOrNull(key) ?: return default
        return raw.toIntOrNull()
            ?: error("EnvConfig: '\$key' phải là số nguyên, nhận được '\$raw'")
    }

    private fun resolveDouble(key: String, default: Double): Double {
        val raw = resolveOrNull(key) ?: return default
        return raw.toDoubleOrNull()
            ?: error("EnvConfig: '\$key' phải là số thực, nhận được '\$raw'")
    }

    private fun resolveBoolean(key: String, default: Boolean): Boolean {
        val raw = resolveOrNull(key) ?: return default
        return when (raw.lowercase()) {
            "true" -> true
            "false" -> false
            else -> error("EnvConfig: '\$key' phải là true/false, nhận được '\$raw'")
        }
    }

    private fun resolveOrNull(key: String): String? =
        System.getProperty(key).cleaned()
            ?: System.getenv(key).cleaned()
            ?: envFileProps.getProperty(key).cleaned()

    private fun loadEnvFile(): Properties {
        val props = Properties()
        val resourcePath = "env/\$env.env"
        // Fix ClassLoader: Sử dụng ClassLoader của EnvConfig an toàn hơn trong môi trường CI/Parallel Test
        val stream = EnvConfig::class.java.classLoader.getResourceAsStream(resourcePath)

        if (stream != null) {
            // Fix Encoding: Sử dụng reader với UTF-8 để đảm bảo mật khẩu có ký tự đặc biệt không bị lỗi font
            stream.use { props.load(it.reader(Charsets.UTF_8)) }
        } else {
            log.warn(
                "Không tìm thấy file cấu hình tại {}. Đang sử dụng Environment Variables hoặc Default values.",
                resourcePath
            )
        }
        return props
    }
}