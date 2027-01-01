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
    @Tag("TCSEC_006")
    @DisplayName("TCSEC_006 Bằng chứng ảnh và video chỉ đọc được khi có phiên đăng nhập")
    fun TCSEC_006() {
        val capture = HandoverEvidence.open("TCSEC_006")
        val path = capture.text(1, "face.relativePath")
        capture.check(1, "face.relativePath", FACE_PATH.matches(path))
        for ((index, kind) in MEDIA.withIndex()) {
            val step = index + 1
            val reference = capture.text(step, "$kind.mediaRef")
            capture.equal(4, "$kind.anonymousBrowserRef", reference)
            capture.equal(5, "$kind.anonymousApiRef", reference)
            capture.check(step, "$kind.authorizedStatus", capture.number(step, "$kind.authorizedStatus") in 200L..299L)
            capture.check(step, "$kind.authorizedBytes", capture.number(step, "$kind.authorizedBytes") > 0)
            capture.yes(step, "$kind.authorizedRendered")
            capture.no(4, "$kind.anonymousRendered", "$kind.anonymousBrowserCookie", "$kind.anonymousBrowserToken")
            val authenticatedRequired = capture.number(4, "$kind.anonymousBrowserStatus") in DENIED ||
                capture.text(4, "$kind.anonymousBrowserFinalPath") == "/login"
            capture.check(4, "$kind.anonymousBrowserStatus", authenticatedRequired)
            capture.check(5, "$kind.anonymousApiStatus", capture.number(5, "$kind.anonymousApiStatus") in DENIED)
            capture.no(5, "$kind.anonymousApiFile", "$kind.anonymousApiAuthorization", "$kind.anonymousApiCookie")
        }
        capture.check(5, "mediaRef", MEDIA.map { capture.text(1, "$it.mediaRef") }.distinct().size == MEDIA.size)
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
        val FACE_PATH = Regex("""faceid/captures_sightings_[0-9_-]+_[0-9:_-]+_[A-Za-z0-9-]+_t\d+_[A-Za-z0-9_-]+\.jpg""")
        val MEDIA = listOf("face", "counting", "ppe")
        val DENIED = setOf(401L, 403L)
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
