package com.nextrobotics.swinefarm.tests.security

import com.nextrobotics.swinefarm.core.tools.SecretScan
import com.nextrobotics.swinefarm.core.utils.TraceRedactor
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.net.URLEncoder
import java.nio.file.Files
import java.nio.file.Path
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

@Tag("SecretScan")
class SecretCaseMatchingTest {
    @TempDir
    lateinit var root: Path

    @Test
    fun redactsMixedCaseInPlainJsonAndUrlForms() {
        val zip = writeZip("mixed.zip", forms.joinToString("\n").toByteArray())
        assertTrue(TraceRedactor.redact(zip, listOf(SYNTHETIC_SECRET)))
        ZipInputStream(Files.newInputStream(zip)).use { input ->
            input.nextEntry
            assertEquals(List(forms.size) { TraceRedactor.MASK }, input.readBytes().decodeToString().lines())
        }
    }

    @Test
    fun refusesBinaryTraceContainingAMixedCaseSecret() {
        val zip = writeZip("binary.zip", byteArrayOf(0xC0.toByte()) + CASE_VARIANT.encodeToByteArray())
        assertFalse(TraceRedactor.redact(zip, listOf(SYNTHETIC_SECRET)))
    }

    @Test
    fun scannerReportsMixedCaseWithoutPrintingTheSecret() {
        val init = ProcessBuilder("git", "init", "-q", root.toString()).start()
        assertEquals(0, init.waitFor())
        val outputs = Files.createDirectory(root.resolve("reports"))
        Files.writeString(root.resolve("plain.txt"), "first line\n" + CASE_VARIANT)
        Files.move(writeZip("archive.zip", forms.last().encodeToByteArray()), outputs.resolve("archive.zip"))
        val findings = SecretScan.run(root, mapOf("SF_FIXTURE_PASS" to SYNTHETIC_SECRET), listOf(outputs))
        assertEquals(setOf("plain.txt:2", "reports/archive.zip (entry 1)"), findings.map { it.location }.toSet())
        assertTrue(findings.all { it.rule == "chứa giá trị SF_FIXTURE_PASS" })
    }

    private fun writeZip(name: String, bytes: ByteArray): Path {
        val file = root.resolve(name)
        ZipOutputStream(Files.newOutputStream(file)).use { out ->
            out.putNextEntry(ZipEntry("page.trace"))
            out.write(bytes)
            out.closeEntry()
        }
        return file
    }

    private val forms: List<String> get() = listOf(
        CASE_VARIANT,
        CASE_VARIANT.replace("\"", "\\\""),
        URLEncoder.encode(CASE_VARIANT, Charsets.UTF_8).replace("+", "%20").lowercase(),
    )

    companion object {
        private const val SYNTHETIC_SECRET = "ZqR4é!\" +"
        private const val CASE_VARIANT = "zQr4É!\" +"
    }
}
