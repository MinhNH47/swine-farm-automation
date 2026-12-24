package com.nextrobotics.swinefarm.tests.support

import com.nextrobotics.swinefarm.core.base.BasePage.DownloadedFile
import org.w3c.dom.Element
import org.w3c.dom.NodeList
import java.io.ByteArrayInputStream
import java.math.BigDecimal
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.zip.ZipInputStream
import javax.xml.XMLConstants
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.math.roundToLong

/** Đọc tệp bảng tải về (CSV, XLSX) thành các dòng chữ, theo đúng dạng Excel hiện cho ô ngày. */
object TableFile {

    /** null khi tệp không phải CSV hoặc XLSX. */
    fun rows(file: DownloadedFile): List<List<String>>? = when (file.name.substringAfterLast('.').lowercase()) {
        "csv" -> SampleFiles.parseCsv(file.text())
        "xlsx" -> sheetRows(file.bytes)
        else -> null
    }

    /** Trang tính đầu tiên; ô bỏ trống giữa dòng là chuỗi rỗng, bỏ dòng trống. */
    private fun sheetRows(bytes: ByteArray): List<List<String>> {
        val parts = xmlParts(bytes)
        val shared = parts["xl/sharedStrings.xml"]?.elements("si")?.map(::plainText).orEmpty()
        val formats = cellFormats(parts["xl/styles.xml"])
        val sheet = parts.entries.filter { it.key.startsWith("xl/worksheets/") }.minByOrNull { it.key }?.value ?: error("Tệp xlsx không có trang tính")
        return sheet.elements("row").map { row ->
            val cells = mutableListOf<String>()
            row.elements("c").forEach { cell ->
                val column = cell.getAttribute("r").takeIf(String::isNotEmpty)?.let(::columnIndex) ?: cells.size
                while (cells.size < column) cells += ""
                cells += valueOf(cell, shared, formats)
            }
            cells
        }.filter { row -> row.any(String::isNotEmpty) }
    }

    private fun valueOf(cell: Element, shared: List<String>, formats: List<String?>): String {
        if (cell.getAttribute("t") == "inlineStr") return plainText(cell)
        val value = cell.elements("v").firstOrNull()?.textContent.orEmpty()
        val format = cell.getAttribute("s").toIntOrNull()?.let(formats::getOrNull)
        return when {
            cell.getAttribute("t") == "s" -> shared[value.toInt()]
            cell.getAttribute("t").let { it.isEmpty() || it == "n" } && value.isNotEmpty() && format != null -> dateText(value, format)
            else -> value
        }
    }

    /** Mẫu ngày của từng kiểu ô; null khi kiểu ô không phải ngày. */
    private fun cellFormats(styles: Element?): List<String?> {
        val custom = styles?.elements("numFmt").orEmpty().associate { it.getAttribute("numFmtId") to it.getAttribute("formatCode") }
        val cellStyles = styles?.elements("cellXfs")?.firstOrNull()?.elements("xf").orEmpty()
        return cellStyles.map { style ->
            val id = style.getAttribute("numFmtId")
            (custom[id] ?: BUILT_IN_DATES[id])?.takeIf { code -> code.contains('y', true) && code.contains('d', true) }
        }
    }

    private fun dateText(serial: String, code: String): String {
        val seconds = (BigDecimal(serial).toDouble() * SECONDS_PER_DAY).roundToLong()
        val pattern = code.substringBefore(';').replace(Regex("""\[[^]]*]|["\\]"""), "").lowercase()
            .replace(Regex("""h+:m+(:s+)?""")) { it.value.uppercase().replace('M', '#').replace('S', 's') }
            .replace('m', 'M').replace('#', 'm').replace('y', 'u')
        return DateTimeFormatter.ofPattern(pattern).format(EXCEL_EPOCH.plusSeconds(seconds))
    }

    private fun xmlParts(bytes: ByteArray): Map<String, Element> = ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
        generateSequence { zip.nextEntry }.filter { it.name.endsWith(".xml") }.associate { it.name to parse(zip.readBytes()) }
    }

    private fun parse(xml: ByteArray): Element = DocumentBuilderFactory.newInstance().apply {
        isNamespaceAware = true
        setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true)
        setFeature("http:" + "//apache.org/xml/features/disallow-doctype-decl", true)
    }.newDocumentBuilder().parse(ByteArrayInputStream(xml)).documentElement

    private fun plainText(node: Element): String = node.elements("t").joinToString("") { it.textContent }

    private fun Element.elements(name: String): List<Element> = getElementsByTagNameNS("*", name).asList()

    private fun NodeList.asList(): List<Element> = (0 until length).map { item(it) as Element }

    /** `C7` → 2. */
    private fun columnIndex(reference: String): Int =
        reference.takeWhile(Char::isLetter).fold(0) { index, letter -> index * 26 + (letter.uppercaseChar() - 'A' + 1) } - 1

    private const val SECONDS_PER_DAY = 86_400
    private val EXCEL_EPOCH = LocalDateTime.of(1899, 12, 30, 0, 0)

    /** Mẫu ngày dựng sẵn của Excel, viết theo máy tiếng Anh (Mỹ). */
    private val BUILT_IN_DATES = mapOf("14" to "m/d/yyyy", "22" to "m/d/yyyy h:mm")
}
