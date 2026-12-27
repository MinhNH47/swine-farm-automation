package com.nextrobotics.swinefarm.tests.vehicle

import com.nextrobotics.swinefarm.tests.support.InstallationCheckpoints
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import java.text.Normalizer
import java.time.Instant

/** Bài offline: đọc câu trả lời của người trực cổng. */
class GateReportTest {
    @TempDir
    private lateinit var files: Path

    @Test
    fun answerIsReadWithOrWithoutMarks() {
        mapOf("cong-tu-mo = co" to true, "Cổng tự mở = Có" to true, "cong tu mo=KHONG" to false, "\uFEFFCổng tự mở = không\n" to false).forEach { (text, opened) ->
            Normalizer.Form.entries.forEach { assertEquals(opened, GateReport.parse(Normalizer.normalize(text, it)), text) }
        }
    }

    /** Chỉ ghi giờ như các tệp xác nhận khác thì không biết cổng có mở hay không. */
    @Test
    fun timeAloneIsNotAnAnswer() = listOf(
        Instant.now().toString(), "co", "khong", "cong-tu-mo", "cong-tu-mo =", "cong-tu-mo = co/khong", "cong-tu-mo = khong biet",
        "cong-mo = co", "cong-tu-mo = co\ncong-tu-mo = khong",
    ).forEach { assertNull(GateReport.parse(it), it) }

    @Test
    fun malformedFileIsReportedAtOnce() {
        val request = InstallationCheckpoints(files, "TC").request("gate", GateReport.NOTE)
        val rejected = mutableListOf<String>()
        assertNull(GateReport.read(request, rejected::add))
        Files.writeString(request.confirmed, "")
        assertNull(GateReport.read(request, rejected::add))
        assertEquals(0, rejected.size)
        Files.writeString(request.confirmed, Instant.now().toString())
        assertNull(GateReport.read(request, rejected::add))
        assertEquals(1, rejected.size)
        Files.writeString(request.confirmed, "cong-tu-mo = co")
        assertEquals(true, GateReport.read(request, rejected::add))
        assertEquals(1, rejected.size)
    }
}
