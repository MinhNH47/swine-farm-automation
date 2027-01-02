package com.nextrobotics.swinefarm.tests.security

import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.api.client.AnonymousMediaClient
import com.nextrobotics.swinefarm.pages.common.AccessLogPage
import com.nextrobotics.swinefarm.pages.common.EvidenceMediaPage
import com.nextrobotics.swinefarm.pages.common.EvidenceMediaPage.Kind
import com.nextrobotics.swinefarm.pages.common.PigCountingHistoryPage
import com.nextrobotics.swinefarm.pages.face.FaceAccessPage
import com.nextrobotics.swinefarm.pages.face.FaceLogPage
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage
import com.nextrobotics.swinefarm.pages.ppe.PpeLogPage
import com.nextrobotics.swinefarm.pages.ppe.PpePage
import com.nextrobotics.swinefarm.tests.support.WaveOneTest
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import java.net.URI

@Tag("TCSEC")
@Tag("wave1")
@Tag("SecurityPermissionCase")
class EvidenceAccessTest : WaveOneTest() {
    private data class ImageFixture(val camera: String, val time: String, val prefix: String)
    private lateinit var faceFixture: ImageFixture
    private lateinit var ppeFixture: ImageFixture
    private lateinit var sessionId: String
    private lateinit var videoPrefix: String

    override fun checkPreconditions() {
        super.checkPreconditions()
        requireQaAccounts(Role.SYSTEM_ADMIN)
        faceFixture = imageFixture("FACE", 1)
        sessionId = requireConfig("SF_WAVE1_MEDIA_PIG_SESSION")
        videoPrefix = mediaPrefix("PIG", 2)
        ppeFixture = imageFixture("PPE", 3)
    }

    @Test
    @Tag("TCSEC_006")
    @DisplayName("TCSEC_006 Bằng chứng ảnh và video chỉ đọc được khi có phiên đăng nhập")
    fun TCSEC_006() {
        signInQa(Role.SYSTEM_ADMIN, 1)
        val recorder = EvidenceMediaPage()
        val origin = URI(apiOrigin)

        val faceApp = FaceAccessPage()
        val face = FaceLogPage()
        faceApp.navigate(FaceAccessPage.PATH)
        faceApp.openTab(FaceAccessPage.Tab.LOG)
        val faceRow = findImageRow(face, faceFixture, FaceLogPage.CAMERA, FaceLogPage.TIME, 1)
        val photo = recorder.observe(Kind.IMAGE, origin, faceFixture.prefix, blobFile("FACE", 1)) {
            assertTrue(face.openEvidence(faceRow), "Bước 1: mở hộp ảnh của lượt FaceID QA")
        }
        assertNotNull(photo, "Bước 1: ảnh FaceID đã tải và có phản hồi Network cho đúng media")
        assertTrue(FACE_PATH.matches(face.evidenceBox().path), "Bước 1: chân hộp có đường dẫn faceid tương đối đúng mẫu")

        val history = PigCountingHistoryPage()
        history.navigate(PigCountingPage.PATH)
        history.openHistory()
        assertTrue(history.waitForTable() && history.waitUntil { history.evidenceRows(sessionId).size == 1 },
            "Bước 2: tìm đúng phiên QA trong Counting History")
        val video = recorder.observe(Kind.VIDEO, origin, videoPrefix, blobFile("PIG", 2)) {
            history.openEvidence(history.evidenceRows(sessionId).single())
        }
        assertNotNull(video, "Bước 2: video phiên QA tải được và có phản hồi Network tương ứng")

        val ppeApp = PpePage()
        val ppe = PpeLogPage()
        ppeApp.navigate(PpePage.PATH)
        ppeApp.openTab(PpePage.Tab.LOG)
        val ppeRow = findImageRow(ppe, ppeFixture, PpeLogPage.CAMERA, PpeLogPage.TIME, 3)
        val ppePhoto = recorder.observe(Kind.IMAGE, origin, ppeFixture.prefix, blobFile("PPE", 3)) {
            assertTrue(ppe.openEvidence(ppeRow), "Bước 3: mở hộp ảnh của lượt PPE QA")
        }
        assertNotNull(ppePhoto, "Bước 3: ảnh PPE tải được và có phản hồi Network tương ứng")

        val addresses = listOf(photo, video, ppePhoto)
        assertTrue(addresses.indices.all { i -> addresses.drop(i + 1).all(addresses[i]::differsFrom) },
            "Bước 3: ba hộp bằng chứng truy xuất ba tài nguyên khác nhau")
        for (address in addresses) {
            val attempt = EvidenceMediaPage(openIsolatedTab()).viewWithoutSession(address)
            assertTrue(attempt.cleanSession && !attempt.hasMedia && (attempt.redirectedToLogin || attempt.status in DENIED),
                "Bước 4: phiên ẩn danh không xem được tệp bằng chứng")
        }
        for (address in addresses) {
            val response = AnonymousMediaClient.read(address.requestUri())
            assertTrue(response.status in DENIED && response.errorContent, "Bước 5: GET không xác thực bị từ chối và không trả file")
        }
    }

    private fun findImageRow(logPage: AccessLogPage, fixture: ImageFixture, camera: String, time: String, step: Int): AccessLogPage.Row {
        fun matches() = logPage.rows().filter { fixture.camera in it.lines(camera) && it.text(time) == fixture.time }
        assertTrue(logPage.waitForRows(10_000), "Bước $step: Access Log đã tải")
        do {
            val found = matches()
            if (found.isNotEmpty()) {
                assertTrue(found.size == 1, "Bước $step: trên trang chỉ có một lượt khớp camera và giờ")
                return found.single()
            }
        } while (logPage.nextPageEnabled() && logPage.openNextPage())
        blocked(step, "không tìm thấy lượt Access Log của fixture QA")
    }

    private fun imageFixture(kind: String, step: Int) = ImageFixture(
        requireConfig("SF_WAVE1_MEDIA_" + kind + "_CAMERA"),
        requireConfig("SF_WAVE1_MEDIA_" + kind + "_TIME"),
        mediaPrefix(kind, step),
    )

    private fun blobFile(kind: String, step: Int): String? {
        val file = EnvConfig.optional("SF_WAVE1_MEDIA_" + kind + "_FILE")?.takeIf(String::isNotBlank) ?: return null
        if (!FILE.matches(file) || file in setOf(".", "..")) blocked(step, "cần tên tệp QA để nhận dạng media được mở bằng blob")
        return file
    }

    private fun mediaPrefix(kind: String, step: Int): String {
        val prefix = requireConfig("SF_WAVE1_MEDIA_" + kind + "_PREFIX")
        if (!PREFIX.matches(prefix)) blocked(step, "cần tiền tố đường dẫn media cùng origin")
        return prefix
    }

    private companion object {
        val FILE = Regex("[A-Za-z0-9._-]+")
        val PREFIX = Regex("/(?:[A-Za-z0-9_-]+/)+")
        val FACE_PATH = Regex("""faceid/captures_sightings_[0-9_-]+_[0-9_-]+_[A-Za-z0-9_-]+_t[0-9]+_[A-Za-z0-9_-]+[.]jpg""")
        val DENIED = setOf(401, 403)
    }
}
