package com.nextrobotics.swinefarm.tests.compat

import com.nextrobotics.swinefarm.api.client.CompatibilityProfileClient
import com.nextrobotics.swinefarm.api.spec.CompatibilityProfileSpec
import com.nextrobotics.swinefarm.core.base.BasePage.DownloadedFile
import com.nextrobotics.swinefarm.pages.common.CompatibilityPage
import com.nextrobotics.swinefarm.pages.face.FaceBatchPage
import com.nextrobotics.swinefarm.tests.support.SampleFiles
import com.nextrobotics.swinefarm.tests.support.TableFile
import org.junit.jupiter.api.Assertions.assertTrue
import java.nio.file.Files
import java.nio.file.Path
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle

internal class CompatibilityFiles {
    private val batch = FaceBatchPage()
    private val view = CompatibilityPage()

    fun validate(code: String, token: () -> String) {
        view.press("FaceID Registration")
        view.press("Batch Upload")
        assertTrue(batch.waitForPanel(10000), "Bước 1: Batch Upload")
        val sample = batch.downloadTemplate(FaceBatchPage.Template.CSV, 10000)
        assertTrue(sample.singleOrNull()?.name?.endsWith(".csv", true) == true, "Bước 1: một CSV")
        val columns = rows(1, sample).first()
        val root = Path.of(setting("FIXTURES", 1))
        val baseline = csv(root.resolve("chrome11.csv"), 1).firstOrNull()
        assertTrue(columns == baseline && columns.containsAll(FaceBatchPage.REQUIRED_COLUMNS),
            "Bước 1: cột giống Chrome Windows 11")
        val source = csv(root.resolve("input.csv"), 2)
        val archive = root.resolve("images.zip")
        if (source.size != 4 || source.first() != columns || !Files.isRegularFile(archive))
            blocked("Bước 2: cần CSV ba dòng và ZIP tương ứng")
        val idIndex = columns.indexOf("userId")
        val input = source.drop(1).mapIndexed { index, row ->
            if (row.size != columns.size) blocked("Bước 2: sai số cột fixture")
            row.toMutableList().apply { this[idIndex] = "QA$code$index" }
        }
        val ids = input.map { it[idIndex] }.toSet()
        val auth = token()
        absent(2, auth, ids)
        val dir = Files.createTempDirectory("compat")
        val csv = dir.resolve("faceid_$code.csv")
        val zip = dir.resolve("faceid_$code.zip")
        try {
            SampleFiles.csv(dir, csv.fileName.toString(), listOf(columns) + input)
            Files.copy(archive, zip)
            listOf(csv, zip).forEach { file ->
                batch.attach(file)
                assertTrue(batch.waitForFile(file.fileName.toString()), "Bước 2: nhận file")
            }
            batch.press(FaceBatchPage.Action.VALIDATE)
            assertTrue(batch.waitForPreview(10000) && batch.waitUntil {
                val preview = batch.previewRows()
                preview.size == 3 && preview.all { it.cells.getOrNull(8) == "Ready" } &&
                    preview.map { it.cells.getOrNull(1) }.toSet() == ids
            }, "Bước 2: đúng ba dòng hợp lệ")
            absent(2, auth, ids)
            batch.press(FaceBatchPage.Action.CLEAR)
            assertTrue(batch.waitUntil {
                !batch.hasPreview() && listOf(csv, zip).none { batch.holdsFile(it.fileName.toString()) } &&
                    batch.action(FaceBatchPage.Action.VALIDATE)?.enabled == false
            }, "Bước 3: vùng tải trống")
            absent(3, auth, ids)
        } finally {
            listOf(csv, zip, dir).map { runCatching { Files.deleteIfExists(it) } }.also { results ->
                assertTrue(results.all { it.isSuccess }, "Bước 3: dọn file tạm")
            }
        }
    }

    private fun csv(path: Path, step: Int) = runCatching {
        SampleFiles.parseCsv(Files.readString(path).removePrefix("\uFEFF"))
    }.getOrElse { blocked("Bước $step: thiếu hoặc sai CSV đối chứng/đầu vào") }

    private fun absent(step: Int, token: String, ids: Set<String>) {
        val field = setting("PROFILE_FIELD", step)
        val found = mutableSetOf<String>()
        CompatibilityProfileClient(token).use { client ->
            while (true) {
                val page = CompatibilityProfileSpec.ids(client.profiles(found.size), field)
                    ?: blocked("Bước $step: cần xác nhận schema profiles")
                if (page.isEmpty()) return
                assertTrue(page.none(ids::contains), "Bước $step: không có hồ sơ mang mã thử")
                if (!page.all(found::add) || found.size > 100000) blocked("Bước $step: không xác minh được phân trang")
            }
        }
    }

    private fun rows(step: Int, downloads: List<DownloadedFile>): List<List<String>> {
        val table = downloads.singleOrNull()?.let { runCatching { TableFile.rows(it) }.getOrNull() }
        assertTrue(!table.isNullOrEmpty(), "Bước $step: đúng một file bảng đọc được")
        return table.orEmpty()
    }

    fun export(step: Int, files: List<DownloadedFile>, expected: String? = null, total: Int? = null) {
        val data = rows(step, files).drop(1)
        if (step == 6) {
            assertTrue(data.size == total && data.isNotEmpty(), "Bước 6: số dòng khớp tổng")
            return
        }
        if (expected == null || !expected.any { it.code > 127 }) blocked("Bước $step: cần mẫu có dấu")
        assertTrue(data.any { row -> row.any { expected in it } }, "Bước $step: khớp chữ tiếng Việt có dấu")
        if (step == 4) {
            val format = DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm:ss").withResolverStyle(ResolverStyle.STRICT)
            assertTrue(data.all { row -> row.any { runCatching { LocalDateTime.parse(it, format) }.isSuccess } },
                "Bước 4: ngày giờ dd/MM/yyyy HH:mm:ss")
        }
    }
}
