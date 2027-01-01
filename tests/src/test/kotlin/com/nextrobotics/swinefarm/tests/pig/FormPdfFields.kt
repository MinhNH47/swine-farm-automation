package com.nextrobotics.swinefarm.tests.pig

import org.apache.pdfbox.Loader
import org.apache.pdfbox.text.PDFTextStripperByArea
import java.awt.Rectangle
import java.text.Normalizer

internal object FormPdfFields {
    data class Cell(val page: Int, val area: Rectangle)

    fun parse(config: String, required: Set<String>): Map<String, Cell>? {
        val entries = config.split('|')
        val cells = linkedMapOf<String, Cell>()
        for (entry in entries) {
            val fields = entry.split(',').map(String::trim)
            if (fields.size != 6) return null
            val key = fields.first()
            val box = fields.drop(1).map { it.toIntOrNull() ?: return null }
            val (page, x, y, width, height) = box
            if (key in cells || page < 1 || x < 0 || y < 0 || width < 1 || height < 1) return null
            val region = Rectangle(x, y, width, height)
            if (cells.values.any { it.page == page && it.area.intersects(region) }) return null
            cells[key] = Cell(page, region)
        }
        return cells.takeIf { it.keys == required }
    }

    fun match(pdf: ByteArray, values: Map<String, String>, cells: Map<String, Cell>): Boolean = runCatching {
        if (values.isEmpty() || values.keys != cells.keys) return false
        Loader.loadPDF(pdf).use { document ->
            cells.entries.groupBy { it.value.page }.all { (page, fields) ->
                if (page !in 1..document.numberOfPages) return@all false
                val source = PDFTextStripperByArea()
                fields.forEach { (key, cell) -> source.addRegion(key, cell.area) }
                source.extractRegions(document.getPage(page - 1))
                fields.all { (key, _) -> normalize(source.getTextForRegion(key)) == normalize(values.getValue(key)) }
            }
        }
    }.getOrDefault(false)

    private fun normalize(text: String): String =
        Normalizer.normalize(text, Normalizer.Form.NFC).trim().replace(Regex("""[\s\p{Z}]+"""), " ")
}
