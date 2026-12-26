package com.nextrobotics.swinefarm.tests.compat

import org.apache.pdfbox.Loader
import org.apache.pdfbox.rendering.PDFRenderer
import org.apache.pdfbox.text.PDFTextStripper
import java.awt.Rectangle
import java.awt.image.BufferedImage
import java.text.Normalizer
import javax.imageio.ImageIO

/** Vùng chữ ký theo điểm PDF trên trang đã xoay, gốc ở góc trên trái. */
internal object ConfirmationPdf {
    data class Region(val page: Int, val box: Rectangle)

    fun regions(value: String): List<Region> {
        val items = value.split('|').mapNotNull { entry ->
            val parts = entry.split(',').map { it.trim().toIntOrNull() ?: return@mapNotNull null }
            if (parts.size != 5 || parts[0] < 1 || parts.any { it !in 0..10000 } ||
                parts[3] < 10 || parts[4] < 10) return@mapNotNull null
            Region(parts[0] - 1, Rectangle(parts[1], parts[2], parts[3], parts[4]))
        }
        if (items.size != 2 || value.count { it == '|' } != 1 ||
            items[0].page == items[1].page && items[0].box.intersects(items[1].box))
            blocked("Bước 6: cần hai vùng chữ ký riêng")
        return items
    }

    fun matches(pdf: ByteArray, fields: List<String>, signatures: List<ByteArray>, zones: List<Region>): Boolean =
        runCatching {
            Loader.loadPDF(pdf).use { document ->
                val text = normalize(PDFTextStripper().apply { sortByPosition = true }.getText(document))
                val renderer = PDFRenderer(document)
                val pages = mutableMapOf<Int, BufferedImage>()
                fields.isNotEmpty() && fields.all { field ->
                    val value = Regex.escape(normalize(field))
                    Regex("""(?<![\p{L}\p{N}])$value(?![\p{L}\p{N}])""").containsMatchIn(text)
                } && signatures.size == 2 && zones.size == 2 && zones.withIndex().all { (i, zone) ->
                    val page = pages.getOrPut(zone.page) { renderer.renderImage(zone.page, 2f) }
                    val image = with(zone.box) { page.getSubimage(x * 2, y * 2, width * 2, height * 2) }
                    val original = ImageIO.read(signatures[i].inputStream()) ?: return@all false
                    sameInk(original, image)
                }
            }
        }.getOrDefault(false)

    private fun normalize(text: String) =
        Normalizer.normalize(text, Normalizer.Form.NFC).trim().replace(Regex("""[\s\p{Z}]+"""), " ")

    // Bỏ nền trắng và lề. Đối chiếu nét mực trên lưới 32 × 16, cho phép sai khác do raster hóa.
    private fun ink(image: BufferedImage): Set<Int> {
        val bounds = Rectangle(-1, -1)
        fun marked(x: Int, y: Int): Boolean {
            val pixel = image.getRGB(x, y)
            return pixel ushr 24 > 100 && ((pixel shr 16 and 255) + (pixel shr 8 and 255) + (pixel and 255)) < 550
        }
        for (y in 0 until image.height) for (x in 0 until image.width) if (marked(x, y)) bounds.add(x, y)
        if (bounds.width < 8 || bounds.height < 4) return emptySet()
        return buildSet {
            for (y in bounds.y..bounds.y + bounds.height) for (x in bounds.x..bounds.x + bounds.width) {
                if (marked(x, y)) add(32 * ((y - bounds.y) * 16 / (bounds.height + 1)) +
                    (x - bounds.x) * 32 / (bounds.width + 1))
            }
        }
    }

    private fun sameInk(original: BufferedImage, copy: BufferedImage): Boolean {
        val a = ink(original)
        val b = ink(copy)
        return a.size in 16..450 && b.size in 16..450 && a.intersect(b).size >= 0.7 * a.union(b).size
    }
}
