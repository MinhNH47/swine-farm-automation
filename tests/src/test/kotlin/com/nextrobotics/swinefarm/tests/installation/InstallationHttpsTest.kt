package com.nextrobotics.swinefarm.tests.installation

import com.nextrobotics.swinefarm.api.spec.LoginResponseSpec
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.pages.camera.CameraManagementPage
import com.nextrobotics.swinefarm.pages.common.InstallationPage
import com.nextrobotics.swinefarm.pages.common.LoginPage
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import java.net.URI
import java.time.LocalDate
import javax.security.auth.x500.X500Principal

class InstallationHttpsTest : InstallationTest() {
    @Test
    @Tag("TCINS_001")
    @Tag("HappyCase")
    @DisplayName("TCINS_001 · Chrome mở trang đăng nhập qua HTTPS trong mạng trại")
    fun TCINS_001() {
        val url = origin(farm(1), 1)
        val document = chromeLogin(url, 2)
        assertTrue(document.firstDocumentHttps && document.firstDocumentStatus == 200) {
            "Bước 4: document đầu của Chrome chưa có HTTPS và HTTP 200"
        }
        curlLogin(url, 5)
    }

    @Test
    @Tag("TCINS_002")
    @Tag("HappyCase")
    @DisplayName("TCINS_002 · Chứng chỉ HTTPS đúng tổ chức cấp, SAN và hạn dùng")
    fun TCINS_002() {
        val site = farm(1)
        val url = origin(site, 1)
        val issuerValue = requireValue(site.key("CERT_ISSUER_DN"), 3)
        val issuer = runCatching { X500Principal(issuerValue) }.getOrElse { error("Cần Issued By dạng RFC 2253") }
        val expiryValue = requireValue(site.key("CERT_EXPIRY_DATE"), 3)
        val expires = runCatching { LocalDate.parse(expiryValue) }.getOrElse { error("Cần ngày hết hạn dạng yyyy-MM-dd") }
        chromeLogin(url, 1)
        curlLogin(url, 4)
        val certificate = InstallationTransport.certificate(url)
        assertTrue(certificate.issuerX500Principal == issuer &&
            certificate.issuerX500Principal != certificate.subjectX500Principal) {
            "Bước 3: tổ chức cấp chứng chỉ không khớp hoặc Issued By trùng Issued To"
        }
        assertTrue(InstallationTransport.sanMatches(certificate, url.host)) { "Bước 3: SAN không khớp tên máy chủ" }
        val actualExpiry = certificate.notAfter.toInstant().atZone(VN).toLocalDate()
        assertTrue(actualExpiry == expires && actualExpiry.isAfter(LocalDate.now(VN))) {
            "Bước 3: ngày hết hạn phải sau ngày kiểm tra và khớp thông tin dev"
        }
    }

    @Test
    @Tag("TCINS_003")
    @Tag("HappyCase")
    @DisplayName("TCINS_003 · Chrome dùng TLS 1.2 trở lên và máy chủ từ chối TLS cũ")
    fun TCINS_003() {
        val url = origin(farm(1), 1)
        val browser = InstallationPage()
        chromeLogin(url, 1, browser = browser)
        val document = browser.refresh(TEN_SECONDS)
        assertDocument(document, 3)
        assertTrue(document.https && browser.sameOrigin(url) && document.protocol in MODERN_TLS) {
            "Bước 3: sau khi tải lại, Chrome không ghi nhận TLS 1.2 hoặc TLS 1.3 trên đúng origin"
        }
        curlLogin(url, 4, tls12 = true)
        val openssl = InstallationTransport.openssl(EnvConfig.optional(OPENSSL_KEY))
            ?: blocked(5, "cần OpenSSL của Git for Windows ($OPENSSL_KEY)")
        val results = listOf(5 to "-tls1_1", 6 to "-tls1").associate { (step, option) ->
            step to InstallationTransport.legacy(openssl, url, option)
        }
        results.filterValues { it != InstallationTransport.Legacy.LOCAL_UNSUPPORTED }.forEach { (step, result) ->
            assertEquals(InstallationTransport.Legacy.REJECTED, result, "Bước $step: cần alert từ máy chủ sau ClientHello")
        }
        results.entries.firstOrNull { it.value == InstallationTransport.Legacy.LOCAL_UNSUPPORTED }?.let {
            blocked(it.key, "OpenSSL cục bộ không gửi được ClientHello với phiên bản TLS của bước")
        }
    }

    @Test
    @Tag("TCINS_004")
    @Tag("NegativeCase")
    @DisplayName("TCINS_004 · HTTP chuyển sang HTTPS và không xử lý đăng nhập qua HTTP")
    fun TCINS_004() {
        val url = origin(farm(1), 1)
        val plain = URI("http", null, url.host, -1, "/", null, null)
        val browser = InstallationPage()
        val rootResult = chromeLogin(plain, 1, url, browser)
        assertTrue(rootResult.insecureDocumentStatuses.all { it in REDIRECTS }) { "Bước 2: Chrome nhận nội dung qua HTTP" }
        val child = plain.resolve(CameraManagementPage.PATH)
        val childResult = chromeLogin(child, 3, url, browser)
        assertTrue(childResult.insecureDocumentStatuses.all { it in REDIRECTS }) { "Bước 4: Chrome nhận nội dung qua HTTP" }

        val post = InstallationTransport.postHttpLogin(plain.resolve(LoginPage.LOGIN_API))
        assertTrue(post.status == 0 || post.status in REDIRECTS) { "Bước 5: HTTP POST không bị từ chối hoặc chuyển hướng" }
        assertTrue(post.status == 0 || secureLocation(post.location)) { "Bước 6: Location không dùng HTTPS" }
        assertFalse(LoginResponseSpec.hasTokenField(post.result) || LoginResponseSpec.hasPasswordOrHash(post.result) ||
            USER_DATA.containsMatchIn(post.result.body) || RAW_JWT.containsMatchIn(post.result.body) ||
            post.result.body.contains(InstallationTransport.DUMMY_MARKER)) { "Bước 6: HTTP body chứa token, mật khẩu hoặc dữ liệu người dùng" }

        val result = InstallationTransport.curl(child)
        assertTrue(result.exit == 7 || (result.exit == 0 && result.status in REDIRECTS && secureLocation(result.location))) {
            "Bước 7: curl HTTP không trả mã chuyển hướng HTTPS hoặc lỗi 7"
        }
    }

    @Test
    @Tag("TCINS_005")
    @Tag("EdgeCase")
    @DisplayName("TCINS_005 · Document và phản hồi HTTPS có HSTS max-age dương")
    fun TCINS_005() {
        val url = origin(farm(1), 1)
        val document = chromeLogin(url, 2)
        assertTrue(hasPositiveMaxAge(document.firstDocumentHsts)) { "Bước 3: document Chrome thiếu HSTS max-age dương" }
        val curl = curlLogin(url, 4, allowRevocationRetry = false)
        assertTrue(hasPositiveMaxAge(curl.hsts)) { "Bước 4: curl thiếu HSTS max-age dương" }
    }

    private fun chromeLogin(target: URI, step: Int, expected: URI = target,
                            browser: InstallationPage = InstallationPage()): InstallationPage.Document {
        val started = System.nanoTime()
        val document = browser.open(target)
        assertDocument(document, step)
        assertTrue(document.https && browser.sameOrigin(expected)) {
            "Bước $step: document đăng nhập chưa ở đúng origin HTTPS"
        }
        assertLoginForm(browser.onSameTab(::LoginPage), step, remaining(started))
        assertTrue(remaining(started) > 1) { "Bước $step: Chrome tải trang quá 10 giây" }
        return document
    }

    private fun curlLogin(url: URI, step: Int, tls12: Boolean = false,
                          allowRevocationRetry: Boolean = true): InstallationTransport.Reply {
        val result = InstallationTransport.curl(url.resolve(LoginPage.PATH), tls12, allowRevocationRetry)
        if (result.usedRevocationRetry) log.info("Bước {}: curl thử lại với --ssl-revoke-best-effort", step)
        assertTrue(result.exit == 0 && result.status == 200) {
            "Bước $step: curl xác thực HTTPS, exit ${result.exit}, HTTP ${result.status}"
        }
        return result
    }

    private fun secureLocation(location: URI?): Boolean = location?.scheme == "https" && location.host != null

    private fun hasPositiveMaxAge(header: String?): Boolean =
        header?.split(';')?.mapNotNull { MAX_AGE.matchEntire(it.trim()) }?.singleOrNull()?.let {
            it.groupValues[1].any { digit -> digit != '0' }
        } == true

    companion object {
        private const val OPENSSL_KEY = "SF_TCINS_OPENSSL"
        private val MODERN_TLS = setOf("TLS 1.2", "TLS 1.3", "TLSv1.2", "TLSv1.3")
        private val REDIRECTS = setOf(301, 302, 307, 308)
        private val RAW_JWT = Regex("""\beyJ[A-Za-z0-9_\-]{6,}\.[A-Za-z0-9_\-]{8,}\.[A-Za-z0-9_\-]{8,}\b""")
        private val USER_DATA = Regex("""(?i)"(?:user|users|username|email|name|role|token|access_token)"\s*:""")
        private val MAX_AGE = Regex("""max-age\s*=\s*(\d+)""", RegexOption.IGNORE_CASE)
    }
}
