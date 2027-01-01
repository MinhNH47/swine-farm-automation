package com.nextrobotics.swinefarm.tests.support

import com.nextrobotics.swinefarm.core.config.EnvConfig
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assumptions.abort
import java.nio.file.Files
import java.nio.file.LinkOption
import java.nio.file.Path
import java.time.Instant

/**
 * Bằng chứng đã lọc từ lượt kiểm riêng, mỗi dòng là khóa=giá trị. Không dùng log trình duyệt,
 * HAR, body đăng nhập hoặc bản ghi có bí mật làm đầu vào. Thông báo chỉ hiện tên trường của hợp đồng.
 */
internal class HandoverEvidence private constructor(private val values: Map<String, String>) {
    fun text(step: Int, key: String): String =
        values[key] ?: blockedAt(step, "bằng chứng thiếu trường $key")

    fun number(step: Int, key: String): Long =
        text(step, key).toLongOrNull() ?: invalid(step, key, "cần số nguyên")

    fun moment(step: Int, key: String): Instant {
        val value = text(step, key)
        return runCatching { Instant.parse(value) }.getOrElse { invalid(step, key, "cần thời điểm UTC dạng ISO 8601") }
    }

    fun flag(step: Int, key: String): Boolean =
        text(step, key).toBooleanStrictOrNull() ?: invalid(step, key, "cần true hoặc false")

    fun list(step: Int, key: String): List<String> =
        text(step, key).let { value ->
            if (value == "-") emptyList()
            else value.split('|').map(String::trim).also { entries ->
                check(step, key, entries.none(String::isEmpty), "danh sách có mục trống")
            }
        }

    fun yes(step: Int, vararg keys: String) = keys.forEach { check(step, it, flag(step, it)) }
    fun no(step: Int, vararg keys: String) = keys.forEach { check(step, it, !flag(step, it)) }

    fun equal(step: Int, key: String, expected: String) =
        check(step, key, text(step, key) == expected)

    fun check(step: Int, key: String, passed: Boolean, reason: String = "lệch kết quả yêu cầu") =
        assertTrue(passed, "Bước $step: $key $reason")

    fun requireRun(run: String, release: String) {
        if (text(1, "run") != run || text(1, "release") != release) {
            blockedAt(1, "bằng chứng không thuộc lượt và phiên bản được cấu hình")
        }
    }

    private fun invalid(step: Int, key: String, reason: String): Nothing =
        throw AssertionError("Bước $step: $key $reason")

    companion object {
        const val FOLDER = "SF_TC01B_EVIDENCE_DIR"
        const val RUN = "SF_TC01B_EVIDENCE_RUN"
        const val RELEASE = "SF_TC01B_RELEASE"
        private val REPORT_NAME = Regex("[A-Za-z0-9][A-Za-z0-9_.-]*\\.(?:html|json|sarif|xml|txt)")
        private const val MAX_BYTES = 256 * 1024L
        private val FIELD = Regex("[A-Za-z][A-Za-z0-9_.-]*")

        fun open(testId: String): HandoverEvidence {
            val folder = EnvConfig.optional(FOLDER) ?: blockedAt(1, "cần thư mục bằng chứng $FOLDER cho $testId")
            val file = Path.of(folder).resolve("$testId.properties")
            if (!Files.isRegularFile(file)) blockedAt(1, "chưa có bằng chứng $testId.properties")
            val text = runCatching {
                require(Files.size(file) <= MAX_BYTES)
                Files.readString(file)
            }.getOrElse { abort("Blocked: Bước 1 không đọc được bằng chứng $testId") }
            val run = EnvConfig.optional(RUN) ?: blockedAt(1, "cần $RUN được xác nhận riêng với file")
            val release = EnvConfig.optional(RELEASE) ?: blockedAt(1, "cần $RELEASE đang nghiệm thu")
            return parse(testId, text).apply { requireRun(run, release) }
        }

        fun readReport(evidence: HandoverEvidence, step: Int, reference: String): String {
            val name = evidence.text(step, reference)
            evidence.check(step, reference, REPORT_NAME.matches(name), "cần tên tệp báo cáo trong thư mục bàn giao")
            val folder = EnvConfig.optional(FOLDER) ?: blockedAt(step, "cần $FOLDER chứa báo cáo đã có")
            val file = Path.of(folder).resolve(name)
            if (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) blockedAt(step, "thiếu tệp được trỏ từ $reference")
            return runCatching {
                require(Files.size(file) in 1..20_000_000L)
                Files.readString(file)
            }.getOrElse { blockedAt(step, "không đọc được tệp của $reference") }
        }

        fun parse(testId: String, text: String): HandoverEvidence {
            val values = mutableMapOf<String, String>()
            text.removePrefix("\uFEFF").lineSequence().map(String::trim).forEachIndexed { index, line ->
                if (line.isEmpty() || line.startsWith("#")) return@forEachIndexed
                val key = line.substringBefore('=')
                val value = line.substringAfter('=', "").trim()
                if (!FIELD.matches(key) || value.isEmpty() || values.putIfAbsent(key, value) != null) {
                    throw AssertionError("Bước 1: dòng bằng chứng ${index + 1} sai dạng key=value hoặc trùng khóa")
                }
            }
            return HandoverEvidence(values).apply {
                equal(1, "case", testId)
                equal(1, "format", "1")
                text(1, "run")
                text(1, "release")
            }
        }
    }
}
