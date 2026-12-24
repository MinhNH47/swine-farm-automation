package com.nextrobotics.swinefarm.tests.compat

import com.nextrobotics.swinefarm.core.config.BrowserTarget
import com.nextrobotics.swinefarm.core.config.DeviceProfile.Engine
import com.nextrobotics.swinefarm.core.config.EnvConfig
import org.opentest4j.TestAbortedException
import java.nio.file.Files
import java.nio.file.Path

internal enum class Product { CHROME, EDGE, FIREFOX, COCCOC }

internal data class Compatibility(val windows: Int, val product: Product) {
    fun target(path: Path?) = when (product) {
        Product.EDGE -> BrowserTarget(Engine.CHROMIUM, channel = "msedge")
        Product.FIREFOX -> BrowserTarget(Engine.FIREFOX)
        else -> BrowserTarget(Engine.CHROMIUM, executable = requireNotNull(path))
    }

    fun verifiedTarget(): BrowserTarget {
        val version = systemInfo("[Environment]::OSVersion.Version.ToString()")
        val build = version.split('.').getOrNull(2)?.toIntOrNull() ?: blocked("thiếu build Windows")
        val caption = systemInfo("(Get-CimInstance Win32_OperatingSystem).Caption")
        if (!caption.contains("Windows $windows") || (build >= 22000) != (windows == 11))
            blocked("yêu cầu Windows $windows, máy chạy $caption $version")
        org.slf4j.LoggerFactory.getLogger(Compatibility::class.java).info("OS {} build {}", caption, version)
        val path = if (product in listOf(Product.CHROME, Product.COCCOC)) {
            val binary = EnvConfig.optional("SF_TCCOMPAT_${product}_EXE")?.let { Path.of(it) }
            if (binary == null || !binary.isAbsolute || !Files.isRegularFile(binary)) blocked("thiếu binary $product")
            val name = systemInfo("[Diagnostics.FileVersionInfo]::GetVersionInfo(\$env:COMPAT_BINARY).ProductName", binary)
            if (!name.equals(if (product == Product.CHROME) "Google Chrome" else "Cốc Cốc", true))
                blocked("sai binary $product")
            binary
        } else null
        return target(path)
    }

    private fun systemInfo(expression: String, binary: Path? = null): String {
        val builder = ProcessBuilder("powershell.exe", "-NoProfile", "-NonInteractive", "-Command",
            "[Console]::OutputEncoding=[Text.Encoding]::UTF8; $expression")
        binary?.let { builder.environment()["COMPAT_BINARY"] = it.toString() }
        return runCatching {
            val process = builder.start()
            process.inputStream.bufferedReader().use { it.readText().trim() }
        }.getOrElse { blocked("không xác minh được môi trường Windows") }
    }

    companion object {
        val matrix = listOf(10, 11).flatMap { os -> Product.entries.map { Compatibility(os, it) } }
            .minus(Compatibility(11, Product.CHROME))

        fun select(name: String, layout: Boolean): Compatibility {
            val choices = if (layout) listOf(10, 11).map { Compatibility(it, Product.CHROME) } else matrix
            return choices.singleOrNull { name == "WIN${it.windows}_${it.product}" }
                ?: blocked("SF_TCCOMPAT_TARGET thiếu hoặc sai nhóm")
        }
    }
}

internal fun blocked(reason: String): Nothing = throw TestAbortedException("Blocked: $reason")
