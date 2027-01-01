package com.nextrobotics.swinefarm.tests.pig

import java.io.ByteArrayOutputStream
import org.apache.pdfbox.pdmodel.PDDocument
import org.apache.pdfbox.pdmodel.PDPage
import org.apache.pdfbox.pdmodel.PDPageContentStream
import org.apache.pdfbox.pdmodel.common.PDRectangle
import org.apache.pdfbox.pdmodel.font.PDType1Font
import org.apache.pdfbox.pdmodel.font.Standard14Fonts
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull

class PigFieldEvidenceTest {
    @Test
    fun rejectsCorrectValuesWhenTheyAreInTheWrongPdfFields() {
        val values = mapOf("expected" to "100", "aiCount" to "97", "reason" to "")
        val cells = FormPdfFields.parse("expected,1,10,15,50,20|aiCount,1,10,45,50,20|reason,1,10,75,50,20", values.keys)
        assertNotNull(cells)
        assertTrue(FormPdfFields.match(pdf("100", "97", null), values, cells))
        assertFalse(FormPdfFields.match(pdf("97", "100", null), values, cells))
        assertFalse(FormPdfFields.match(pdf("100", "97", "filled"), values, cells))
        assertFalse(FormPdfFields.match(byteArrayOf(), values, cells))
    }

    @Test
    fun rejectsMissingAndOverlappingPdfCoordinates() {
        val required = setOf("expected", "aiCount")
        assertNull(FormPdfFields.parse("expected,1,0,0,10,10", required))
        assertNull(FormPdfFields.parse("expected,1,0,0,10,10|aiCount,1,5,5,10,10", required))
        assertNull(FormPdfFields.parse("expected,0,0,0,10,10|aiCount,1,10,10,10,10", required))
    }

    @Test
    fun validatesTimestampAndCalendarForBothSignatures() {
        assertTrue(validFormTime("29/02/2028 23:59:59"))
        assertFalse(validFormTime("29/02/2027 23:59:59"))
        assertFalse(validFormTime("01/01/2027 24:00:00"))
        assertFalse(validFormTime("2027-01-01T00:00:00"))
    }

    private fun pdf(first: String, second: String, third: String?): ByteArray =
        PDDocument().use { document ->
            val page = PDPage(PDRectangle(200f, 200f))
            document.addPage(page)
            PDPageContentStream(document, page).use { content ->
                listOfNotNull(first to 175f, second to 145f, third?.let { it to 115f }).forEach { (value, y) ->
                    content.beginText()
                    content.setFont(PDType1Font(Standard14Fonts.FontName.HELVETICA), 12f)
                    content.newLineAtOffset(15f, y)
                    content.showText(value)
                    content.endText()
                }
            }
            ByteArrayOutputStream().use { output ->
                document.save(output)
                output.toByteArray()
            }
        }
}
