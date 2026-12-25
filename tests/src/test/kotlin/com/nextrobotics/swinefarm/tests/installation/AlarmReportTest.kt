package com.nextrobotics.swinefarm.tests.installation

import com.nextrobotics.swinefarm.tests.support.InstallationCheckpoints
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import java.time.Instant

class AlarmReportTest {
    @TempDir
    private lateinit var files: Path

    private val occurred = Instant.parse("2026-12-16T14:00:00Z")

    private fun report(speaker: String, light: String): AlarmReport {
        val report = AlarmReport.parse("loa = $speaker\nden = $light\n")
        assertNotNull(report)
        return report
    }

    private fun at(second: Int) = "2026-12-16T21:00:%02d+07:00".format(second)

    @Test
    fun bothOnInTime() {
        val report = report(at(1), at(5))
        assertEquals(emptyList<String>(), report.failures(occurred))
        assertEquals(emptyList<String>(), report.early(occurred))
    }

    @Test
    fun deviceThatStaysOffFails() {
        assertEquals(listOf("loa không bật"), report("khong-bat", at(2)).failures(occurred))
        assertEquals(listOf("den không bật"), report(at(2), "Khong-bat").failures(occurred))
        assertEquals(listOf("loa không bật", "den không bật"), report("khong-bat", "khong-bat").failures(occurred))
    }

    @Test
    fun lateDeviceFails() = assertEquals(listOf("den bật sau 6 giây"), report(at(3), at(6)).failures(occurred))

    @Test
    fun timeBeforeTheEventProvesNothing() =
        assertEquals(listOf("loa"), report("2026-12-16T20:59:58+07:00", at(2)).early(occurred))

    @Test
    fun incompleteConfirmationIsNotAResult() {
        listOf("", at(5), "loa = ${at(2)}", "loa = ${at(2)}\nden =", "loa = ${at(2)}\nloa = ${at(2)}", "loa = ${at(2)}\nden = 2099-01-01T00:00:00+07:00", "loa = có\nden = có")
            .forEach { assertNull(AlarmReport.parse(it), it) }
    }

    @Test
    fun missingFileIsNotAResult() {
        val request = InstallationCheckpoints(files, "TC").request("alarm-observed", AlarmReport.NOTE)
        assertNull(AlarmReport.read(request))
        Files.writeString(request.confirmed, "loa = ${at(1)}\r\nden = khong-bat\r\n")
        assertEquals(listOf("den không bật"), AlarmReport.read(request)?.failures(occurred))
    }
}
