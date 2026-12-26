package com.nextrobotics.swinefarm.tests.face

import com.nextrobotics.swinefarm.api.spec.FaceSpec.ProfileField
import com.nextrobotics.swinefarm.pages.face.FaceProfilesPage
import com.nextrobotics.swinefarm.pages.face.FaceProfilesPage.Column
import com.nextrobotics.swinefarm.pages.face.FaceProfilesPage.EditField
import com.nextrobotics.swinefarm.pages.face.FaceRegistrationPage.SubTab
import com.nextrobotics.swinefarm.pages.face.FaceVerificationPage
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import java.time.Instant

/** Đổi hồ sơ ở Registered Profiles rồi cho chủ hồ sơ qua cổng: hết hạn, khóa và kích hoạt lại, đổi họ tên và ảnh. */
@Tag("TCFACE")
class FaceProfilePassTest : FaceRecordSupport() {

    @Test
    @Tag("TCFACE_042") @Tag("E2ECase")
    @DisplayName("TCFACE_042 Hồ sơ quá Access Valid To ghi Expired, chủ hồ sơ bị Denied và có event Critical; gia hạn thì Approved")
    fun TCFACE_042() {
        requirePeople()
        requireDedicatedPipeline()
        val name = fixtureName("SF_TCFACE_EXPIRED_PROFILE_NAME")
        val camera = runningCamera()
        openRegistration(SubTab.PROFILES)
        val yesterday = displayDate(today.minusDays(1))
        expireProfile(name, yesterday)

        val expired = findNamed(name, 2)
        assertEquals(listOf(yesterday, FaceProfilesPage.EXPIRED), listOf(expired.text(Column.VALID_TO), expired.text(Column.STATUS)), "Bước 2: Access Valid To, trạng thái")
        openLog(3)
        val (denied, event) = deniedPass(camera, "person-h-expired", 3)
        assertPersonPass(denied, name, FaceVerificationPage.DENIED, 3)
        assertCriticalEvent(event, 4)

        returnToModule(5)
        openRegistration(SubTab.PROFILES, 5)
        openEdit(findNamed(name, 5), 5)
        assertEquals(false, profiles.saveState()?.enabled, "Bước 5: Save chưa bấm được khi chưa đổi")
        profiles.typeEdit(EditField.VALID_TO, displayDate(FAR_DATE))
        assertTrue(face.waitUntil { profiles.saveState()?.enabled == true }, "Bước 5: Save bấm được khi đã đổi ngày")
        val since = Instant.now()
        saveEdit(6)
        assertTrue(face.waitUntil { findNamed(name, 6).text(Column.STATUS) == FaceProfilesPage.ACTIVE }, "Bước 6: trạng thái Active")
        val renewed = findNamed(name, 6)
        assertEquals(displayDate(FAR_DATE), renewed.text(Column.VALID_TO), "Bước 6: Access Valid To")
        assertUpdated(renewed, since, 6)

        openLog(7)
        val approved = arrival(7, "person-h-renewed", "Người H đứng lại trong hình bầu dục rồi rời đi", listOf(logScreen(camera)))
        assertPersonPass(approved, name, FaceVerificationPage.APPROVED, 7)
        assertSaved(name, mapOf(ProfileField.STATUS to FaceProfilesPage.ACTIVE, ProfileField.VALID_TO to displayDate(FAR_DATE)), 8)
        finishWithBlockers()
    }

    /** Đặt Access Valid To về [yesterday] qua hộp sửa nếu fixture chưa ở ngày đó; cuối ca trả lại ngày cũ. */
    private fun expireProfile(name: String, yesterday: String) {
        val row = findNamed(name, 1)
        if (row.text(Column.STATUS) == FaceProfilesPage.DISABLED) blocked(1, "hồ sơ của SF_TCFACE_EXPIRED_PROFILE_NAME đang bị khóa")
        val from = dateOf(row.text(Column.VALID_FROM))
        if (from != null && !from.isBefore(today)) blocked(1, "hồ sơ của SF_TCFACE_EXPIRED_PROFILE_NAME cần Access Valid From trước hôm nay hoặc để trống")
        openEdit(row, 1)
        keepProfile(generatedId(row, 1), mapOf(EditField.VALID_TO to profiles.editValue(EditField.VALID_TO)))
        if (row.text(Column.VALID_TO) == yesterday) return profiles.closeEdit()
        profiles.typeEdit(EditField.VALID_TO, yesterday)
        saveEdit(1)
        assertTrue(face.waitUntil { findNamed(name, 1).text(Column.VALID_TO) == yesterday }, "Bước 1: Access Valid To đã là hôm qua")
    }
}
