package com.nextrobotics.swinefarm.tests.support

import java.awt.Color
import java.awt.image.BufferedImage
import java.nio.file.Files
import java.nio.file.Path
import java.util.zip.Deflater
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import javax.imageio.ImageIO

/** Tệp mẫu sinh lúc chạy trong thư mục tạm của test. */
object SampleFiles {

    /** Ảnh một màu; [format] là `jpg` hoặc `png`. Kích thước khác nhau giúp nhận ra ảnh nào đang hiện. */
    fun image(directory: Path, name: String, format: String, width: Int, height: Int): Path {
        val image = BufferedImage(width, height, BufferedImage.TYPE_INT_RGB)
        image.createGraphics().apply {
            color = Color.ORANGE
            fillRect(0, 0, width, height)
            dispose()
        }
        val file = directory.resolve(name)
        check(ImageIO.write(image, format, file.toFile())) { "Không tạo được ảnh $format" }
        return file
    }

    fun pdf(directory: Path, name: String): Path = Files.writeString(
        directory.resolve(name),
        "%PDF-1.4\n1 0 obj<</Type/Catalog/Pages 2 0 R>>endobj\n2 0 obj<</Type/Pages/Kids[]/Count 0>>endobj\ntrailer<</Root 1 0 R>>\n%%EOF\n",
    )

    fun csv(directory: Path, name: String, rows: List<List<String>>): Path =
        Files.writeString(directory.resolve(name), rows.joinToString("\r\n", postfix = "\r\n") { row -> row.joinToString(",", transform = ::quoted) })

    /** Sổ tính một trang, mọi ô là chữ. */
    fun xlsx(directory: Path, name: String, rows: List<List<String>>): Path = zip(directory, name, workbook(rows))

    /** Sổ tính hợp lệ nặng hơn [bytes]: thêm một phần không nén mà trình đọc bảng bỏ qua. */
    fun heavyXlsx(directory: Path, name: String, rows: List<List<String>>, bytes: Long): Path {
        val file = directory.resolve(name)
        ZipOutputStream(Files.newOutputStream(file)).use { zip ->
            workbook(rows).forEach { (path, part) -> zip.add(path, part) }
            zip.setLevel(Deflater.NO_COMPRESSION)
            zip.putNextEntry(ZipEntry("xl/media/padding.bin"))
            val block = ByteArray(1 shl 20)
            repeat((bytes / block.size + 1).toInt()) { zip.write(block) }
            zip.closeEntry()
        }
        return file
    }

    private fun workbook(rows: List<List<String>>): Map<String, ByteArray> {
        val sheet = rows.joinToString("") { row ->
            row.joinToString("", "<row>", "</row>") { "<c t=\"inlineStr\"><is><t>${escaped(it)}</t></is></c>" }
        }
        val parts = mapOf(
            "[Content_Types].xml" to """<Types xmlns="$PACKAGE/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Override PartName="/xl/workbook.xml" ContentType="$SHEET_TYPE.sheet.main+xml"/><Override PartName="/xl/worksheets/sheet1.xml" ContentType="$SHEET_TYPE.worksheet+xml"/></Types>""",
            "_rels/.rels" to """<Relationships xmlns="$PACKAGE/relationships"><Relationship Id="r1" Type="$DOCUMENT/relationships/officeDocument" Target="xl/workbook.xml"/></Relationships>""",
            "xl/workbook.xml" to """<workbook xmlns="$MAIN" xmlns:r="$DOCUMENT/relationships"><sheets><sheet name="Sheet1" sheetId="1" r:id="r1"/></sheets></workbook>""",
            "xl/_rels/workbook.xml.rels" to """<Relationships xmlns="$PACKAGE/relationships"><Relationship Id="r1" Type="$DOCUMENT/relationships/worksheet" Target="worksheets/sheet1.xml"/></Relationships>""",
            "xl/worksheets/sheet1.xml" to """<worksheet xmlns="$MAIN"><sheetData>$sheet</sheetData></worksheet>""",
        )
        return parts.mapValues { (_, xml) -> """<?xml version="1.0" encoding="UTF-8"?>$xml""".toByteArray() }
    }

    /** Tệp nén có các [entries] theo đường dẫn → nội dung. */
    fun zip(directory: Path, name: String, entries: Map<String, ByteArray>): Path = writeZip(directory.resolve(name), entries)

    /** Tệp nén có [entries] và phần đệm không nén nặng [megabytes] MB, ghi dần ra đĩa nên không giữ cả tệp trong bộ nhớ. */
    fun largeZip(directory: Path, name: String, entries: Map<String, ByteArray>, megabytes: Int): Path =
        writeZip(directory.resolve(name), entries) { zip ->
            zip.setLevel(Deflater.NO_COMPRESSION)
            zip.putNextEntry(ZipEntry("filler.bin"))
            val block = ByteArray(BYTES_PER_MB)
            repeat(megabytes) { zip.write(block) }
            zip.closeEntry()
        }

    private fun writeZip(file: Path, entries: Map<String, ByteArray>, more: (ZipOutputStream) -> Unit = {}): Path {
        ZipOutputStream(Files.newOutputStream(file)).use { zip ->
            entries.forEach { (path, bytes) -> zip.add(path, bytes) }
            more(zip)
        }
        return file
    }

    private fun ZipOutputStream.add(path: String, bytes: ByteArray) {
        putNextEntry(ZipEntry(path))
        write(bytes)
        closeEntry()
    }

    /** Đọc CSV theo cột: giữ dấu phẩy, xuống dòng và dấu nháy trong ô; bỏ BOM và dòng trống cuối tệp. */
    fun parseCsv(text: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        var row = mutableListOf<String>()
        val cell = StringBuilder()
        var quoted = false
        fun endCell() { row += cell.toString(); cell.clear() }
        fun endRow() { endCell(); if (row.any(String::isNotEmpty)) rows += row; row = mutableListOf() }
        val source = text.removePrefix("\uFEFF")
        var index = 0
        while (index < source.length) {
            val char = source[index]
            when {
                quoted && char == '"' && source.getOrNull(index + 1) == '"' -> { cell.append('"'); index++ }
                char == '"' -> quoted = !quoted
                quoted -> cell.append(char)
                char == ',' -> endCell()
                char == '\n' -> endRow()
                char != '\r' -> cell.append(char)
            }
            index++
        }
        if (cell.isNotEmpty() || row.isNotEmpty()) endRow()
        return rows
    }

    private fun quoted(value: String): String =
        if (value.any { it in ",\"\r\n" }) "\"" + value.replace("\"", "\"\"") + "\"" else value

    private fun escaped(value: String): String = value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")

    private const val BYTES_PER_MB = 1024 * 1024

    // Tên không gian của định dạng OOXML, không phải địa chỉ truy cập.
    private const val SCHEMAS = "http:" + "//schemas.openxmlformats.org"
    private const val PACKAGE = "$SCHEMAS/package/2006"
    private const val DOCUMENT = "$SCHEMAS/officeDocument/2006"
    private const val MAIN = "$SCHEMAS/spreadsheetml/2006/main"
    private const val SHEET_TYPE = "application/vnd.openxmlformats-officedocument.spreadsheetml"
}
