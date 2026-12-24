package com.nextrobotics.swinefarm.tests.face

import com.nextrobotics.swinefarm.pages.common.LayoutPage
import com.nextrobotics.swinefarm.pages.face.FaceAccessPage
import com.nextrobotics.swinefarm.pages.face.FaceAccessPage.Box
import com.nextrobotics.swinefarm.pages.face.FaceAccessPage.Tab
import com.nextrobotics.swinefarm.pages.face.FaceBatchPage
import com.nextrobotics.swinefarm.pages.face.FaceLogPage
import com.nextrobotics.swinefarm.pages.face.FaceRegistrationPage.Field
import com.nextrobotics.swinefarm.pages.face.FaceRegistrationPage.SubTab
import com.nextrobotics.swinefarm.pages.face.FaceVerificationPage.Button
import com.nextrobotics.swinefarm.pages.face.FaceVerificationPage.Panel
import com.nextrobotics.swinefarm.tests.support.SampleFiles
import com.nextrobotics.swinefarm.tests.support.below
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

/**
 * Giả lập kích thước, cảm ứng, user agent: Chromium cho Android, WebKit cho iOS.
 * Chrome và Safari trên máy thật (vuốt, bàn phím ảo, xoay máy) vẫn cần chạy tay.
 */
@Tag("TCFACE")
class FaceMobileTest : FaceRecordSupport() {

    @Test
    @Tag("TCFACE_045") @Tag("HappyCase") @Tag("Android")
    @DisplayName("TCFACE_045 FaceID Access Control trên Android, màn dọc và ngang")
    fun TCFACE_045() = checkMobile()

    @Test
    @Tag("TCFACE_046") @Tag("HappyCase") @Tag("iOS")
    @DisplayName("TCFACE_046 FaceID Access Control trên iOS, màn dọc và ngang")
    fun TCFACE_046() = checkMobile()

    private fun checkMobile() {
        val camera = faceCamera()
        val userId = fixtureProfile()
        loginAs(waitForSidebar = false)
        assertTrue(LayoutPage().waitForMobileMenu(), "Điều kiện đầu: đăng nhập và thấy menu mobile")
        val started = System.nanoTime()
        face.navigate(FaceAccessPage.PATH)
        assertTrue(observeWithin(face, started, OPEN_LIMIT) { face.boxValues().values.all { it != null } }, "Bước 1: trang mở trong 10 giây")
        val positions = Box.entries.map { face.box(it)?.position }
        assertAll(
            { assertFalse(navBar.isMobileSidebarOnScreen(), "Bước 1: sidebar ẩn") },
            { assertTrue(LayoutPage().waitForMobileMenu(), "Bước 1: header có nút ≡") },
            { assertTrue(below(positions.last(), positions.first()), "Bước 1: 6 box xếp lại nhiều hàng") },
            { assertTrue(positions.all { it != null && it.x >= 0 && it.x + it.width <= PORTRAIT_WIDTH }, "Bước 1: 6 box vừa bề ngang") },
        )

        chooseCamera(camera, 2)
        assertTrue(verification.waitForLiveVideo(OPEN_LIMIT), "Bước 2: khung trực tiếp phát luồng")
        assertTrue(verification.waitForRecent(OPEN_LIMIT), "Bước 2: danh sách nhận dạng gần đây hiện")
        assertTrue(face.waitUntil { verification.button(Button.START)?.enabled == true }, "Bước 2: Start bấm được khi pipeline chưa chạy")
        assertAll(
            { assertTrue(below(verification.titleBox(Panel.RECENT), verification.titleBox(Panel.RESULTS)), "Bước 2: danh sách gần đây nằm dưới video") },
            { assertNotUsable(Button.STOP, 2) },
            { assertNoScroll(2) },
        )

        openLog(3)
        assertTrue(accessLog.scrollTableToEnd(), "Bước 3: bảng cuộn ngang trong khung tới cột cuối")
        assertNoScroll(3)
        val row = accessLog.rows().firstOrNull { it.text(FaceLogPage.EVIDENCE) == FaceLogPage.PHOTO } ?: blocked(4, "cần lượt có ảnh ở trang đầu của hôm nay")
        assertTrue(accessLog.openEvidence(row) && accessLog.waitForEvidenceContent(), "Bước 4: hộp ảnh mở, ảnh tải được")
        assertTrue(accessLog.evidenceFitsScreen(), "Bước 4: hộp ảnh vừa màn hình")
        assertTrue(accessLog.pressEvidenceDownload(DOWNLOAD_LIMIT).singleOrNull()?.bytes?.let(::isImage) == true, "Bước 4: tải được ảnh")
        assertTrue(accessLog.closeEvidence(), "Bước 4: X đóng hộp")

        openRegistration(step = 5)
        registration.type(Field.FULL_NAME, SAMPLE_NAME)
        assertAll(
            { assertEquals(SAMPLE_NAME, registration.value(Field.FULL_NAME), "Bước 5: ô nhập được") },
            { assertTrue(below(capture.panelBox(), registration.formBox()), "Bước 5: khối chụp nằm dưới form") },
            { assertNoScroll(5) },
        )

        openSubTab(SubTab.BATCH, 6)
        // Chỉ chọn file, không bấm Validate hay Upload nên không tạo hồ sơ.
        // Tên có mã chạy để không trùng tên file mẫu ghi sẵn trên trang.
        val csvName = "users_$runId.csv"
        batch.attach(SampleFiles.csv(files, csvName, listOf(FaceBatchPage.COLUMNS)))
        assertAll(
            { assertTrue(batch.waitForFile(csvName), "Bước 6: chọn được file") },
            { assertPaint(FILE_ACCEPTED, batch.fileFrame(csvName), "Bước 6: ô $csvName") },
            { assertTrue(below(batch.templateBox(), batch.uploadBox()), "Bước 6: khối file mẫu nằm dưới khối tải lên") },
            { assertNoScroll(6) },
        )

        openSubTab(SubTab.PROFILES, 7)
        openEdit(findProfile(userId, 7), 7)
        assertAll(
            { assertTrue(profiles.editFitsScreen(), "Bước 7: hộp sửa vừa màn hình dọc") },
            { assertEquals(emptyList<String>(), profiles.clippedEditTexts(), "Bước 7: chữ trong hộp sửa bị cắt") },
        )
        profiles.closeEdit()
        assertTrue(face.waitUntil { !dialog.isOpen() }, "Bước 8: X đóng hộp")

        face.setViewport(LANDSCAPE_WIDTH, PORTRAIT_WIDTH)
        Tab.entries.reversed().forEach { tab ->
            face.openTab(tab)
            assertEquals(Tab.entries.map { it.en }, face.tabs().map { it.text }, "Bước 8: đủ 3 tab ở màn ngang")
            assertNoScroll(8)
        }
    }

    private fun assertNoScroll(step: Int) = assertFalse(face.hasHorizontalScroll(), "Bước $step: trang không cuộn ngang")

    private companion object {
        const val PORTRAIT_WIDTH = 390
        const val LANDSCAPE_WIDTH = 844
        const val SAMPLE_NAME = "TC Mobile"
    }
}
