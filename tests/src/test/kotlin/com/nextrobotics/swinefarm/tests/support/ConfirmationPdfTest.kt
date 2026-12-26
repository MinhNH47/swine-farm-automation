package com.nextrobotics.swinefarm.tests.support

import com.nextrobotics.swinefarm.tests.compat.ConfirmationPdf
import org.apache.pdfbox.pdmodel.PDDocument
import org.apache.pdfbox.pdmodel.PDPage
import org.apache.pdfbox.pdmodel.PDPageContentStream
import org.apache.pdfbox.pdmodel.font.PDType1Font
import org.apache.pdfbox.pdmodel.font.Standard14Fonts
import org.apache.pdfbox.pdmodel.graphics.image.LosslessFactory
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.awt.Color
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import javax.imageio.ImageIO

class ConfirmationPdfTest {
    @Test
    fun comparesFieldsAndBothMarks() {
        val marks = listOf(10, 80).map { y ->
            BufferedImage(200, 100, BufferedImage.TYPE_INT_RGB).apply {
                createGraphics().apply {
                    color = Color.WHITE
                    fillRect(0, 0, 200, 100)
                    color = Color.BLUE
                    for (i in 0..3) drawLine(10, y + i, 180, 90 - y + i)
                    dispose()
                }
            }
        }
        val bytes = marks.map { ByteArrayOutputStream().apply { ImageIO.write(it, "png", this) }.toByteArray() }
        val zones = ConfirmationPdf.regions("1,10,92,100,50|1,150,92,100,50")
        val pdf = ByteArrayOutputStream()
        PDDocument().use { doc ->
            val page = PDPage()
            doc.addPage(page)
            PDPageContentStream(doc, page).use { stream ->
                stream.beginText()
                stream.setFont(PDType1Font(Standard14Fonts.FontName.HELVETICA), 12f)
                stream.newLineAtOffset(20f, 740f)
                stream.showText("QA-001 Hà 123")
                stream.endText()
                marks.forEachIndexed { i, mark ->
                    stream.drawImage(LosslessFactory.createFromImage(doc, mark), 10f + i * 140f, 650f, 100f, 50f)
                }
            }
            doc.save(pdf)
        }
        fun matches(driver: String, images: List<ByteArray>) =
            ConfirmationPdf.matches(pdf.toByteArray(), listOf("QA-001", driver, "123"), images, zones)
        assertTrue(matches("Hà", bytes))
        assertFalse(matches("Ha", bytes))
        assertFalse(matches("Hà", bytes.reversed()))
        assertFalse(matches("Hà", bytes.take(1)))
    }
}
