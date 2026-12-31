package com.nextrobotics.swinefarm.tests.support

import com.nextrobotics.swinefarm.core.base.BasePage.DownloadedFile
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import java.util.zip.ZipFile

/** Kiểm bộ đọc CSV, XLSX và bộ tạo ZIP bằng dữ liệu giả, không cần web. */
class TableFileTest {
    @TempDir
    lateinit var directory: Path

    private val table = listOf(listOf("userId", "fullName", "validTo"), listOf("TC1", "Nguyễn Văn \"An\", <A&B>", ""), listOf("TC2", "Dòng\nhai", "31/12/2027"))

    @Test
    fun readsTablesWrittenBySampleFiles() {
        assertEquals(table, TableFile.rows(downloaded(SampleFiles.csv(directory, "a.csv", table))))
        assertEquals(table, TableFile.rows(downloaded(SampleFiles.xlsx(directory, "a.xlsx", table))))
        assertNull(TableFile.rows(DownloadedFile("a.pdf", ByteArray(0))))
    }

    @Test
    fun heavyWorkbookIsStillReadable() {
        val file = SampleFiles.heavyXlsx(directory, "heavy.xlsx", table, 3L shl 20)
        assertTrue(Files.size(file) > 3L shl 20)
        assertEquals(table, TableFile.rows(downloaded(file)))
    }

    /** Excel thật dùng chuỗi chung, bỏ ô trống khỏi dòng và ghi ngày bằng số kèm kiểu ô. */
    @Test
    fun readsSharedStringsGapsAndDateCells() {
        val parts = mapOf(
            "xl/sharedStrings.xml" to """<sst xmlns="m"><si><t>EMP001</t></si><si><r><t>Trần </t></r><r><t>Bình</t></r></si></sst>""",
            "xl/styles.xml" to """<styleSheet xmlns="m"><numFmts><numFmt numFmtId="164" formatCode="dd/mm/yyyy"/><numFmt numFmtId="165" formatCode="dd/mm/yyyy\ hh:mm:ss"/></numFmts>
                <cellStyleXfs><xf numFmtId="0"/></cellStyleXfs><cellXfs><xf numFmtId="0"/><xf numFmtId="164"/><xf numFmtId="165"/><xf numFmtId="14"/></cellXfs></styleSheet>""",
            "xl/worksheets/sheet1.xml" to """<worksheet xmlns="m"><sheetData><row><c r="A1" t="s"><v>0</v></c><c r="B1" t="s"><v>1</v></c><c r="D1" s="1"><v>46023</v></c>
                <c r="E1" s="2"><v>46023.5</v></c><c r="F1" s="3"><v>46023</v></c><c r="G1"><v>7</v></c></row><row/></sheetData></worksheet>""",
        )
        val file = SampleFiles.zip(directory, "b.xlsx", parts.mapValues { it.value.toByteArray() })
        assertEquals(listOf(listOf("EMP001", "Trần Bình", "", "01/01/2026", "01/01/2026 12:00:00", "1/1/2026", "7")), TableFile.rows(downloaded(file)))
    }

    @Test
    fun zipKeepsPathsAndBytes() {
        val image = Files.readAllBytes(SampleFiles.image(directory, "face.jpg", "jpg", 64, 48))
        ZipFile(SampleFiles.zip(directory, "c.zip", mapOf("face_images/TC1.jpg" to image)).toFile()).use { zip ->
            assertEquals(listOf("face_images/TC1.jpg"), zip.entries().toList().map { it.name })
            assertArrayEquals(image, zip.getInputStream(zip.getEntry("face_images/TC1.jpg")).readBytes())
        }
    }

    private fun downloaded(file: Path) = DownloadedFile(file.fileName.toString(), Files.readAllBytes(file))
}
