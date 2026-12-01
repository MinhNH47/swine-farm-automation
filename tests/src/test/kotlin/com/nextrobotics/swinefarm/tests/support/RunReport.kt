package com.nextrobotics.swinefarm.tests.support

import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.utils.RunId
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths

/**
 * Thư mục kết quả của lần chạy: `docs/automation/runs/<yyyymmdd-hhmm>/`.
 * Ghi tiếp vào thư mục có sẵn bằng `-PSF_RUN_DIR=<yyyymmdd-hhmm>`.
 */
object RunReport {

    val dir: Path by lazy {
        val id = RunId.value
        val name = EnvConfig.optional("SF_RUN_DIR") ?: (id.substring(0, 8) + "-" + id.substring(8, 12))
        require(Regex("^\\d{8}-\\d{4}$").matches(name)) { "SF_RUN_DIR phải có dạng yyyymmdd-hhmm" }
        Paths.get("docs", "automation", "runs", name).also { Files.createDirectories(it) }
    }

    /** Ghi [content] vào file [name] trong thư mục kết quả; trả đường dẫn tuyệt đối. */
    fun write(name: String, content: String): Path {
        val file = dir.resolve(name)
        Files.writeString(file, content, Charsets.UTF_8)
        return file.toAbsolutePath().normalize()
    }
}
