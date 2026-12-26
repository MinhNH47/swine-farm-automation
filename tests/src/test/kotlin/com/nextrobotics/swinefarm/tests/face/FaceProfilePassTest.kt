package com.nextrobotics.swinefarm.tests.face

import com.nextrobotics.swinefarm.api.spec.FaceSpec.LogField
import com.nextrobotics.swinefarm.api.spec.FaceSpec.ProfileField
import com.nextrobotics.swinefarm.core.utils.TimeText
import com.nextrobotics.swinefarm.pages.common.AccessLogPage.Row
import com.nextrobotics.swinefarm.pages.face.FaceLogPage
import com.nextrobotics.swinefarm.pages.face.FaceProfilesPage
import com.nextrobotics.swinefarm.pages.face.FaceProfilesPage.Column
import com.nextrobotics.swinefarm.pages.face.FaceProfilesPage.EditField
import com.nextrobotics.swinefarm.pages.face.FaceRegistrationPage.SubTab
import com.nextrobotics.swinefarm.pages.face.FaceVerificationPage
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import org.junit.jupiter.api.function.Executable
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

    @Test
    @Tag("TCFACE_043") @Tag("E2ECase")
    @DisplayName("TCFACE_043 Khóa hồ sơ thì chủ hồ sơ bị Denied và có event Critical, hồ sơ còn trong bảng; kích hoạt lại thì Approved")
    fun TCFACE_043() {
        requirePeople()
        requireDedicatedPipeline()
        val personA = requireConfig(PERSON_A)
        requireActiveProfile(personA)
        lockTexts(1)
        val camera = runningCamera()
        openRegistration(SubTab.PROFILES)
        keepActive(personA)
        setLocked(personA, locked = true, step = 1)

        openLog(2)
        val (denied, event) = deniedPass(camera, "person-a-locked", 2)
        val row = rowOf(denied, camera)
        assertNotNull(row, "Bước 2: Access Log có lượt vừa bị từ chối")
        assertDevText("SF_TCFACE_EN_REASON_LOCKED", listOf(row.text(FaceLogPage.REASON)), 2, "lý do hồ sơ đã khóa")
        assertCriticalEvent(event, 3)

        returnToModule(4)
        openRegistration(SubTab.PROFILES, 4)
        setLocked(personA, locked = false, step = 4)
        openLog(5)
        val approved = arrival(5, "person-a-unlocked", "Người A đứng lại trong hình bầu dục rồi rời đi", listOf(logScreen(camera)))
        assertPersonPass(approved, personA, FaceVerificationPage.APPROVED, 5)
        assertSaved(personA, mapOf(ProfileField.STATUS to FaceProfilesPage.ACTIVE), 6)
        finishWithBlockers()
    }

    private fun rowOf(pass: Arrival, camera: FaceCamera): Row? = logRows(camera).firstOrNull { passKey(it) == pass.key }

    /** Ca tự tạo hồ sơ "TC Cu" bằng ảnh chụp người A, đổi tên rồi khóa lại ở bước cuối; hồ sơ sẵn có của người A tạm khóa trong lúc chạy. */
    @Test
    @Tag("TCFACE_045") @Tag("EdgeCase")
    @DisplayName("TCFACE_045 Sửa họ tên, thay ảnh: lượt cũ trong Access Log giữ tên, mã người dùng, ảnh lúc phát sinh; lượt mới ghi tên mới")
    fun TCFACE_045() {
        requireCreation(people = true)
        requireDedicatedPipeline()
        val personA = requireConfig(PERSON_A)
        val oldName = "TC Cu $code"
        val newName = "TC Moi $code"
        requireUnused(oldName, newName)
        lockTexts(1)
        val camera = runningCamera()
        prepareOnlyProfile(personA, oldName)

        openLog(1)
        val first = arrival(1, "person-a-old-name", "Người A đứng trong hình bầu dục rồi rời đi", listOf(logScreen(camera)))
        assertPersonPass(first, oldName, FaceVerificationPage.APPROVED, 1)
        val row = rowOf(first, camera)
        assertNotNull(row, "Bước 2: Access Log có lượt vừa phát sinh")
        val userColumn = userColumn()
        assertNotNull(userColumn, "Bước 2: bảng có một cột mã người dùng")
        assertEquals(oldName, row.text(FaceLogPage.PERSON), "Bước 2: PERSON của lượt")
        assertTrue(row.text(userColumn).any(Char::isLetterOrDigit), "Bước 2: lượt có mã người dùng")
        val photo = readEvidence(row, 3)
        assertTrue(oldName in photo.title, "Bước 3: tiêu đề hộp ghi $oldName")

        openRegistration(SubTab.PROFILES, 4)
        openEdit(findNamed(oldName, 4), 4)
        mayCreate(listOf(newName))
        profiles.typeEdit(EditField.FULL_NAME, newName)
        choosePhotoFromCamera(4)
        captureFace(4)
        val since = Instant.now()
        saveEdit(4)
        assertUpdated(findNamed(newName, 4), since, 4)

        openLog(5)
        val moment = FaceLogPage.moment(row)
        assertNotNull(moment, "Bước 5: đọc được giờ của lượt cũ")
        val kept = findLogRow(5, "lượt đã ghi ở bước 2", passed = { FaceLogPage.moment(it)?.isBefore(moment) == true }) {
            FaceLogPage.moment(it) == moment && it.text(FaceLogPage.CAMERA) == camera.code
        }
        assertNotNull(kept, "Bước 5: lượt cũ còn trong Access Log")
        val columns = listOf(FaceLogPage.TIME, FaceLogPage.PERSON, userColumn)
        assertEquals(columns.map(row::text), columns.map(kept::text), "Bước 5: giờ, PERSON, mã người dùng của lượt cũ")
        assertSamePhoto(photo, readEvidence(kept, 6), 6)

        openLog(7)
        val second = arrival(7, "person-a-new-name", "Người A đứng lại trong hình bầu dục rồi rời đi", listOf(logScreen(camera)))
        assertPersonPass(second, newName, FaceVerificationPage.APPROVED, 7)
        assertLogNames(camera, listOf(second, first), 8)

        openRegistration(SubTab.PROFILES, 9)
        setLocked(newName, locked = true, step = 9)
        finishWithBlockers()
    }

    /** Người A chỉ còn đúng một hồ sơ Active là [name]: tạm khóa hồ sơ [existing] rồi đăng ký hồ sơ mới. */
    private fun prepareOnlyProfile(existing: String, name: String) {
        openRegistration(SubTab.PROFILES)
        if (findNamed(existing, 1).text(Column.STATUS) == FaceProfilesPage.ACTIVE) {
            keepActive(existing)
            setLocked(existing, locked = true, step = 1)
        }
        openSubTab(SubTab.MANUAL, 1)
        lockCreated()
        register(Entry(name, EMPLOYEE, firstGate(1)), 1)
    }

    private class Photo(val title: String, val path: String, val fingerprint: String?)

    private fun readEvidence(row: Row, step: Int): Photo {
        assertTrue(accessLog.openEvidence(row), "Bước $step: hộp ảnh bằng chứng mở")
        assertTrue(accessLog.waitForEvidenceContent(), "Bước $step: ảnh tải được")
        val photo = Photo(accessLog.evidence().title, accessLog.evidenceBox().path, accessLog.evidenceFingerprint())
        assertTrue(accessLog.closeEvidence(), "Bước $step: X đóng hộp")
        return photo
    }

    private fun assertSamePhoto(expected: Photo, actual: Photo, step: Int) {
        assertEquals(expected.title, actual.title, "Bước $step: tiêu đề hộp giữ họ tên cũ")
        assertSame(expected.path, actual.path, "Bước $step: đường dẫn ảnh giữ nguyên")
        if (expected.fingerprint == null || actual.fingerprint == null) block("Bước $step cần xem tay ảnh: trang không đọc lại được tệp ảnh để so")
        else assertEquals(expected.fingerprint, actual.fingerprint, "Bước $step: nội dung ảnh giữ nguyên")
    }

    /** API nhật ký ghi đúng tên của từng lượt trong [passes]. */
    private fun assertLogNames(camera: FaceCamera, passes: List<Arrival>, step: Int) {
        val entries = logEntries(api { accessLog(LOG_LIMIT) }, step) ?: return
        val shown = entries.filter { it.text(LogField.CAMERA) == camera.code }
            .map { listOf(personOf(it), it.time(LogField.TIME)?.let(TimeText::vietnamLines)?.last()) }
        assertAll(passes.map { pass ->
            Executable { assertTrue(pass.key.take(2) in shown, "Bước $step: API có lượt lúc ${pass.key[1]} ghi ${pass.key.first()}") }
        })
    }
}
