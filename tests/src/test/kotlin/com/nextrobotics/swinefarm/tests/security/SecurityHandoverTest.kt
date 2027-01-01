package com.nextrobotics.swinefarm.tests.security

import com.nextrobotics.swinefarm.pages.common.NavBarPage
import com.nextrobotics.swinefarm.tests.support.HandoverEvidence
import com.nextrobotics.swinefarm.tests.support.blockedAt
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import java.time.Instant

/** Chỉ đọc bản trích đã lọc từ lượt kiểm được thực hiện riêng. */
@Tag("TCSEC")
@Tag("manual")
@Tag("SecurityPermissionCase")
class SecurityHandoverTest {
    @Test
    @Tag("TCSEC_004")
    @DisplayName("TCSEC_004 Chuỗi HTML vô hại giữ nguyên dạng văn bản trong ba luồng")
    fun TCSEC_004() {
        assertLiteralMarkup(HandoverEvidence.open("TCSEC_004"))
        blockedAt(3, "đã đối chiếu chuỗi HTML trơ, chưa có bằng chứng độc lập cho yêu cầu tác động của chuỗi gốc")
    }

    @Test
    @Tag("TCSEC_007")
    @DisplayName("TCSEC_007 Đối chiếu báo cáo bảo mật mã nguồn, thư viện và web của bản cài")
    fun TCSEC_007() {
        val evidence = HandoverEvidence.open("TCSEC_007")
        for ((index, report) in REPORTS.withIndex()) {
            val step = index + 1
            evidence.equal(step, "$report.release", evidence.text(1, "release"))
            evidence.text(step, "$report.tool")
            assertReport(evidence, step, report)
            evidence.check(step, "$report.scannedAt", evidence.moment(step, "$report.scannedAt") <= Instant.now())
            if (report != "web") evidence.equal(step, "$report.openCritical", "0")
        }
        evidence.equal(3, "web.mode", "passive")
        evidence.check(3, "web.menu", evidence.list(3, "web.menu") == NavBarPage.MENU_EN)
        val spider = HandoverEvidence.readReport(evidence, 3, "web.spiderRef")
        val routeLines = spider.lineSequence().map(String::trim).filter(String::isNotEmpty).toList()
        evidence.check(3, "web.spiderRef", UI_ROUTES.all { it in routeLines }, "thiếu route sidebar trong kết quả spider đã cấp")
        evidence.yes(4, "web.passiveFinished")
        val high = evidence.list(4, "web.high")
        val reviewed = evidence.list(4, "web.highReviewed")
        evidence.check(4, "web.highReviewed", high.distinct().size == high.size && high.toSet() == reviewed.toSet() && reviewed.size == high.size)
        evidence.equal(4, "web.openCriticalAfterReview", "0")
        val html = HandoverEvidence.readReport(evidence, 5, "web.htmlRef")
        evidence.check(5, "web.htmlRef", html.contains("<html", ignoreCase = true) && html.contains("</html>", ignoreCase = true))
        evidence.check(5, "web.htmlSeverities", listOf("High", "Medium", "Low", "Informational").all {
            html.contains(it, ignoreCase = true)
        })
    }

    private fun assertReport(evidence: HandoverEvidence, step: Int, report: String) {
        val source = HandoverEvidence.readReport(evidence, step, "$report.reportRef")
        val release = evidence.text(step, "$report.release")
        val tool = evidence.text(step, "$report.tool")
        evidence.check(step, "$report.reportRef", source.contains(release) && source.contains(tool, ignoreCase = true),
            "tệp nguồn thiếu phiên bản hoặc tên công cụ đã ghi")
    }

    private companion object {
        val UI_ROUTES = NavBarPage.KNOWN_PATHS.values + listOf(
            "/edge-devices", "/applications/face-monitoring", "/applications/vehicle-access-control",
            "/applications/pig-counting", "/applications/ppe-compliance",
        )
        val REPORTS = listOf("source", "dependencies", "web")
    }
}

internal const val LITERAL_SAMPLE = "<b>QA sample</b>"

internal fun assertLiteralMarkup(evidence: HandoverEvidence) {
    val title = evidence.text(1, "initial.title")
    for ((step, surface) in listOf(2 to "ppe", 4 to "ppeReopened", 5 to "counting", 9 to "user")) {
        evidence.equal(step, "$surface.text", LITERAL_SAMPLE)
        evidence.equal(step, "$surface.parsedBoldNodes", "0")
    }
    evidence.equal(3, "ppe.title", title)
    evidence.equal(3, "ppe.unexpectedMediaRequests", "0")
    evidence.equal(4, "ppeReopened.title", title)
    evidence.equal(6, "counting.title", title)
    evidence.equal(7, "counting.status", "Cancelled")
    val email = evidence.text(8, "user.email")
    evidence.check(8, "user.email", email.matches(Regex("xss[0-9]{14}@test\\.local")))
    evidence.yes(8, "user.created")
    evidence.equal(9, "user.title", title)
    evidence.equal(10, "user.cleanupEmail", email)
    evidence.no(10, "user.presentAfterCleanup")
}
