package com.nextrobotics.swinefarm.tests.support

import com.nextrobotics.swinefarm.tests.installation.checkAlarm
import com.nextrobotics.swinefarm.tests.security.ExpectedOperation
import com.nextrobotics.swinefarm.tests.security.LITERAL_SAMPLE
import com.nextrobotics.swinefarm.tests.security.assertLiteralMarkup
import com.nextrobotics.swinefarm.tests.security.matches
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.opentest4j.TestAbortedException
import java.time.Instant

class HandoverEvidenceOfflineTest {
    @Test
    fun parsesOnlyOneValuePerKeyAndKeepsMarkupLiteral() {
        val evidence = fixture("form.value=$LITERAL_SAMPLE\nlist=a|b\nempty=-")
        assertEquals(LITERAL_SAMPLE, evidence.text(1, "form.value"))
        assertEquals(listOf("a", "b"), evidence.list(1, "list"))
        assertEquals(emptyList<String>(), evidence.list(1, "empty"))
        assertThrows(AssertionError::class.java) { fixture("entry=x\nentry=y") }
        assertThrows(AssertionError::class.java) { fixture("entry=x||y").list(1, "entry") }
    }

    @Test
    fun acceptsUtf8BomOnlyAtStartOfFile() {
        val evidence = HandoverEvidence.parse("TCSEC_010", "\uFEFF" + header("TCSEC_010") + "check.ok=true")
        assertTrue(evidence.flag(1, "check.ok"))
        assertThrows(AssertionError::class.java) { fixture("\uFEFFcheck.ok=true") }
    }

    @Test
    fun evidenceIsBoundToCaseRunAndInstalledRelease() {
        val evidence = fixture("check.ok=true")
        evidence.requireRun("run-A", "qa-build-1")
        assertThrows(TestAbortedException::class.java) { evidence.requireRun("run-B", "qa-build-1") }
        assertThrows(TestAbortedException::class.java) { evidence.requireRun("run-A", "qa-build-2") }
        assertThrows(AssertionError::class.java) { HandoverEvidence.parse("TCSEC_009", header("TCSEC_008")) }
        assertThrows(TestAbortedException::class.java) { evidence.text(2, "check.missing") }
    }

    @Test
    fun malformedFieldErrorsDoNotDiscloseInput() {
        val candidate = "private-field-value"
        val evidence = fixture("time.at=$candidate\ncheck.flag=$candidate\nsize.bytes=$candidate")
        for (read in listOf<() -> Any>({ evidence.moment(3, "time.at") }, { evidence.flag(4, "check.flag") }, { evidence.number(5, "size.bytes") })) {
            val error = assertThrows(AssertionError::class.java) { read() }
            assertFalse(error.message.orEmpty().contains(candidate))
        }
    }

    @Test
    fun alarmChecksFiveSecondReactionAndThreeToFiveSecondSound() {
        val good = """
            guard.triggered=2027-01-01T01:00:00Z
            guard.sirenOn=2027-01-01T01:00:05Z
            guard.lampOn=2027-01-01T01:00:04Z
            guard.sirenOff=2027-01-01T01:00:08Z
            guard.lampStillOn=true
        """.trimIndent()
        checkAlarm(fixture(good), "guard", 4)
        assertThrows(AssertionError::class.java) {
            checkAlarm(fixture(good.replace("01:00:05Z", "01:00:06Z")), "guard", 4)
        }
        assertThrows(AssertionError::class.java) {
            checkAlarm(fixture(good.replace("01:00:08Z", "01:00:11Z")), "guard", 4)
        }
        assertThrows(AssertionError::class.java) {
            checkAlarm(fixture(good.replace("lampStillOn=true", "lampStillOn=false")), "guard", 4)
        }
    }

    @Test
    fun detectsMarkupParsedAsAnElementEvenWhenTitleDidNotChange() {
        val evidence = buildString {
            appendLine("initial.title=QA")
            for (surface in listOf("ppe", "ppeReopened", "counting", "user")) {
                appendLine("$surface.title=QA")
                appendLine("$surface.text=$LITERAL_SAMPLE")
                appendLine("$surface.parsedBoldNodes=0")
            }
            appendLine("ppe.unexpectedMediaRequests=0")
            appendLine("counting.status=Cancelled")
            appendLine("user.email=xss20270101151201@test.local")
            appendLine("user.created=true")
            appendLine("user.cleanupEmail=xss20270101151201@test.local")
            appendLine("user.presentAfterCleanup=false")
        }
        assertLiteralMarkup(fixture(evidence))
        assertThrows(AssertionError::class.java) {
            assertLiteralMarkup(fixture(evidence.replace("counting.parsedBoldNodes=0", "counting.parsedBoldNodes=1")))
        }
    }

    @Test
    fun auditRowRequiresTheSameActorTargetActionTimeAndNote() {
        val expected = ExpectedOperation("row-A", "actor-A", Instant.parse("2027-01-01T01:00:00Z"), "Note", "event-A", "Reason")
        val row = listOf("row-A", "actor-A", "2027-01-01T01:01:00Z", "Note", "event-A", "Reason")
        assertTrue(matches(row, expected))
        assertFalse(matches(row, expected.copy(target = "event-B")))
        assertFalse(matches(row, expected.copy(actor = "actor-B")))
        assertFalse(matches(row, expected.copy(at = expected.at.minusSeconds(1))))
        assertFalse(matches(row, expected.copy(note = "Different")))
    }


    private fun fixture(body: String) = HandoverEvidence.parse("TCSEC_010", header("TCSEC_010") + body)
    private fun header(id: String) = "case=$id\nformat=1\nrun=run-A\nrelease=qa-build-1\n"
}
