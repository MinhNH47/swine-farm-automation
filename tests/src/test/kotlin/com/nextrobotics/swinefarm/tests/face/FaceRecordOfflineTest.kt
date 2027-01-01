package com.nextrobotics.swinefarm.tests.face

import com.google.gson.JsonObject
import com.microsoft.playwright.Page
import com.nextrobotics.swinefarm.api.spec.FaceSpec.ProfileField
import com.nextrobotics.swinefarm.pages.face.FaceBatchPage
import com.nextrobotics.swinefarm.pages.face.FaceCapturePage
import com.nextrobotics.swinefarm.pages.face.FaceLogPage
import com.nextrobotics.swinefarm.pages.face.FaceProfilesPage
import com.nextrobotics.swinefarm.pages.face.FaceProfilesPage.Column
import com.nextrobotics.swinefarm.pages.face.FaceRegistrationPage
import com.nextrobotics.swinefarm.pages.face.FaceRegistrationPage.Field
import com.nextrobotics.swinefarm.tests.support.OfflineConfig
import com.nextrobotics.swinefarm.tests.support.SampleFiles
import com.nextrobotics.swinefarm.tests.support.withMarkup
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import java.time.LocalDate
import java.util.zip.ZipFile

/** Cách đọc form đăng ký, khối chụp, đăng ký hàng loạt và bảng hồ sơ trên trang tự viết, ở những chỗ đọc sai thì ca vẫn đạt. */
class FaceRecordOfflineTest {

    @Test
    @DisplayName("Ô User ID bị phát hiện cả khi có nhãn lẫn khi chỉ có chữ gợi ý")
    fun findsUserIdField() {
        fun check(extra: String, expected: Boolean) = screen(form(extra)) { page ->
            assertTrue(FaceRegistrationPage(page).waitForForm(1_000), "form đã hiện")
            assertEquals(expected, FaceRegistrationPage(page).hasUserIdField(), extra)
        }
        check("", false)
        check("<input type='hidden' name='userId'>", false)
        check("<div><label>User ID</label><input></div>", true)
        check("<div><input placeholder='Leave blank to auto-generate a User ID'></div>", true)
    }

    @Test
    @DisplayName("Cổng ở dòng gợi ý là để trống, web tự chọn cổng đầu thì không phải để trống")
    fun blankGate() {
        fun gate(hint: String) = "<div><label>Gate</label><select>$hint<option value='g1'>Cổng 1</option></select></div>"
        screen(form(gate("<option value=''>Select gate</option>"))) { assertEquals("", FaceRegistrationPage(it).value(Field.GATE)) }
        screen(form(gate(""))) { assertEquals("Cổng 1", FaceRegistrationPage(it).value(Field.GATE)) }
    }

    @Test
    @DisplayName("Lý do từ chối ảnh: nhãn đỏ trong khung hoặc dòng chữ đỏ; nhãn xanh, nút đỏ, chữ xám không phải lý do")
    fun readsPhotoProblem() {
        fun check(body: String, expected: String?) = screen(
            "<div class='rounded'><h2>FACE CAPTURE</h2>$body<button>Capture Face</button></div>",
        ) { assertEquals(expected, FaceCapturePage(it).problem(), body) }
        check("<div class='bg-gray-900' style='width:200px;height:100px'></div><p>Ảnh JPG, PNG</p>", null)
        check("<button style='color:#e7000b'><span>Remove</span></button>", null)
        check("<p style='color:#00a63e'>Photo accepted</p>", null)
        check("<p style='color:#e7000b'>Photo is blurry</p>", "Photo is blurry")
        check(
            "<div class='bg-gray-900' style='width:200px;height:100px'><span class='bg-red-500' style='background:#fb2c36;color:#fff'>Too dark</span></div>",
            "Too dark",
        )
    }

    @Test
    @DisplayName("Ô FACE IMAGE có ảnh hỏng hoặc trống thì không tính là có ảnh")
    fun readsFaceImage() {
        fun check(image: String, expected: Boolean) = screen(table(image)) { page ->
            val profiles = FaceProfilesPage(page)
            assertEquals(expected, profiles.waitUntil(1_000) { profiles.hasFaceImage(profiles.rows().single()) }, image)
        }
        check("", false)
        check("<img src='data:image/png;base64,AAAA' width='20' height='20'>", false)
        check("<img src='$PIXEL' width='20' height='20'>", true)
    }

    @Test
    @DisplayName("Bảng hồ sơ: thứ tự cột, chân bảng và dòng trống")
    fun readsProfileTable() = screen(table("")) { page ->
        val profiles = FaceProfilesPage(page)
        val row = profiles.rows().single()
        assertAll(
            { assertEquals("TC Goc 1", row.text(Column.FULL_NAME)) },
            { assertEquals("Active", row.text(Column.STATUS)) },
            { assertFalse(profiles.offersDelete(row)) },
            { assertNull(profiles.count(), "chưa có chân bảng thì không coi là 0 hồ sơ") },
        )
    }

    @Test
    @DisplayName("Nhóm tên cột của Batch Upload trả cả cột lạ, để thấy cột userId còn sót")
    fun readsColumnGroups() = screen(
        "<div><h2>${FaceBatchPage.REQUIRED_TITLE}</h2><p>userId, fullName, roleType</p><p>imageFile</p>" +
            "<h2>${FaceBatchPage.OPTIONAL_TITLE}</h2><p>gate</p></div>",
    ) { page ->
        val batch = FaceBatchPage(page)
        assertAll(
            { assertEquals(listOf("userId", "fullName", "roleType", "imageFile"), batch.columnsUnder(FaceBatchPage.REQUIRED_TITLE)) },
            { assertEquals(listOf("gate"), batch.columnsUnder(FaceBatchPage.OPTIONAL_TITLE)) },
        )
    }

    @Test
    @DisplayName("Bảng xem trước không lẫn với bảng dòng mẫu; đọc đúng màu nhãn và chữ lỗi của từng dòng")
    fun readsPreview() {
        val example = "<table><thead><tr><th>fullName</th><th>imageFile</th></tr></thead><tbody><tr><td>A</td><td>a.jpg</td></tr></tbody></table>"
        screen(example) { assertFalse(FaceBatchPage(it).hasPreview(), "chỉ có bảng dòng mẫu") }
        fun row(number: Int, name: String, status: String, color: String, error: String) = "<tr>" +
            listOf("$number", name, "Employee", "", "", "a.jpg", "", "<span style='background:$color'>$status</span>", "<span style='color:#e7000b'>$error</span>")
                .joinToString("") { "<td>$it</td>" } + "</tr>"
        val rows = row(1, "B1", "Ready", "#dcfce7", "—") + row(2, "", "Missing name", "#ffe2e2", "Full name is missing")
        screen("$example<table><thead><tr><th>Row</th></tr></thead><tbody>$rows</tbody></table>") { page ->
            val batch = FaceBatchPage(page)
            val wrong = batch.previewRows().last()
            assertAll(
                { assertEquals(listOf("B1", ""), batch.previewRows().map { it.cells[1] }) },
                { assertEquals("Full name is missing", wrong.cells.last()) },
                { assertTrue(wrong.errorColor.matches("#E7000B")) },
                { assertEquals(true, batch.previewLabel(1, "Missing name")?.background?.matches("#FFE2E2")) },
                { assertNull(batch.previewLabel(1, "Ready"), "nhãn của dòng khác") },
            )
        }
    }

    @Test
    @DisplayName("Tệp ZIP lớn vượt dung lượng đã chọn và vẫn mở được")
    fun largeZipIsValid(@TempDir folder: Path) {
        val zip = SampleFiles.largeZip(folder, "large.zip", mapOf("face_images/a.jpg" to byteArrayOf(1, 2, 3)), megabytes = 3)
        assertTrue(Files.size(zip) > 3L * 1024 * 1024, "dung lượng tệp")
        ZipFile(zip.toFile()).use { assertEquals(3, it.getInputStream(it.getEntry("face_images/a.jpg")).readAllBytes().size) }
    }

    @Test
    @DisplayName("Hồ sơ lưu thất bại hoặc lưu trùng đều bị thấy; tên chỉ giống một phần không tính là đã lưu")
    fun seesFailedAndDoubleSaves() {
        val saved = profile("TC An 1")
        assertAll(
            { assertEquals(emptyMap<String, Int>(), SavedProfiles.notSingle(listOf(saved, profile("TC An 12")), listOf("TC An 1"))) },
            { assertEquals(mapOf("TC An 1" to 0), SavedProfiles.notSingle(listOf(profile("TC An 12")), listOf("TC An 1"))) },
            { assertEquals(mapOf("TC An 1" to 2), SavedProfiles.notSingle(listOf(saved, saved), listOf("TC An 1"))) },
        )
    }

    @Test
    @DisplayName("Web báo lỗi mà vẫn lưu: hồ sơ đổi một trường, mất tên hoặc bị nhân đôi đều là đã đổi")
    fun seesRefusedEditThatWasSaved() {
        val before = profile("TC An 1")
        fun changed(vararg rows: JsonObject) = SavedProfiles.changed(before, rows.toList(), "TC An 1")
        assertAll(
            { assertFalse(changed(profile("TC An 1"), profile("TC Khác"))) },
            { assertTrue(changed(profile("TC An 1", validTo = null))) },
            { assertTrue(changed(profile(""))) },
            { assertTrue(changed()) },
            { assertTrue(changed(before, profile("TC An 1"))) },
        )
    }

    @Test
    @DisplayName("Tên trường khai sai không được đọc thành trường để trống")
    fun wrongFieldNameIsNotBlank() {
        val rows = listOf(profile("TC An 1", validTo = null))
        fun absent(name: String) = SavedProfiles.absentFields(rows, mapOf(ProfileField.VALID_TO to name), listOf(ProfileField.VALID_TO))
        assertEquals(emptyList<ProfileField>(), absent("validTo"))
        assertEquals(listOf(ProfileField.VALID_TO), absent("valid_to"))
    }

    @Test
    @DisplayName("Lọc sót hoặc thừa một hồ sơ Disabled thì lệch số với API; hồ sơ quá hạn không làm lệch vì chưa chốt nhóm lọc")
    fun countsLockedProfiles() {
        val today = LocalDate.of(2026, 12, 27)
        val expired = "Expired" to LocalDate.of(2026, 12, 26)
        val api = listOf("disabled" to null, "disabled" to today, "active" to null, "disabled" to expired.second)
        fun shown(vararg rows: Pair<String?, LocalDate?>) = SavedProfiles.lockedInDate(rows.toList(), today)
        val saved = SavedProfiles.lockedInDate(api, today)
        assertAll(
            { assertEquals(saved, shown("Disabled" to null, "Disabled" to today)) },
            { assertEquals(saved, shown("Disabled" to null, "Disabled" to today, expired)) },
            { assertNotEquals(saved, shown("Disabled" to null), "web lọc sót") },
        )
    }

    @Test
    @DisplayName("Hồ sơ sửa khai trùng hồ sơ của ca khác thì bị thấy; khóa còn trống không tính là trùng")
    fun seesSharedFixtures() {
        val config = OfflineConfig()
        val keys = listOf("SF_TCFACE_EXPIRED_PROFILE_NAME", "SF_TCFACE_PROFILE_NAME")
        try {
            config.set(keys[0] to "TC Hết hạn", keys[1] to null)
            assertEquals(listOf(keys[0]), SavedProfiles.keysSharing("TC hết hạn", keys))
            assertEquals(emptyList<String>(), SavedProfiles.keysSharing("TC Sửa", keys))
        } finally {
            config.restore()
        }
    }

    private fun profile(name: String, validTo: String? = "2027-12-31") = JsonObject().apply {
        addProperty("id", 7)
        addProperty("fullName", name)
        addProperty("validTo", validTo)
    }

    @Test
    @DisplayName("Chỉ bấm nút khóa khi có đúng một nút mang chữ dev cung cấp; không bấm nhầm nút khác trong dòng")
    fun pressesOnlyTheNamedAction() {
        fun check(actions: String, name: String, pressed: String?) = screen(table("", actions)) { page ->
            val profiles = FaceProfilesPage(page)
            assertEquals(pressed != null, profiles.pressAction(profiles.rows().single(), name), actions)
            assertEquals(pressed.orEmpty(), page.title(), "nút đã bấm")
        }
        fun button(name: String) = "<button title='$name' onclick='document.title=this.title'><svg width='9' height='9'></svg></button>"
        check(button("Edit") + button("Lock profile"), "Lock profile", "Lock profile")
        check(button("Edit") + button("Delete"), "Lock profile", null)
        check(button("Lock profile") + button("Lock profile"), "Lock profile", null)
    }

    @Test
    @DisplayName("So nội dung ảnh bằng chứng: ảnh khác thì dấu vân tay khác, không đọc được ảnh thì không kết luận là giống")
    fun comparesEvidencePhotos() {
        fun fingerprint(source: String): String? {
            var found: String? = null
            withMarkup("<div role='dialog'><img src='$source' width='20' height='20'></div>") { found = FaceLogPage(it).evidenceFingerprint() }
            return found
        }
        assertAll(
            { assertNotNull(fingerprint(PIXEL)) },
            { assertEquals(fingerprint(PIXEL), fingerprint(PIXEL)) },
            { assertNotEquals(fingerprint(PIXEL), fingerprint(OTHER_PIXEL)) },
            { assertNull(fingerprint("missing.jpg")) },
        )
    }

    private fun form(extra: String) =
        "<div class='rounded'><h2>PERSON INFORMATION</h2><div><label>Full Name</label><input></div>$extra</div>"

    private fun table(image: String, actions: String = "<button>Edit</button>"): String {
        val cells = listOf("AUTO-1", "TC Goc 1", "Employee", "—", "—", image, "—", "—", "Active", "26/12/2026 08:00:00", actions)
        return "<table><thead><tr><th>USER ID</th></tr></thead><tbody><tr>${cells.joinToString("") { "<td>$it</td>" }}</tr></tbody></table>"
    }

    @Test
    @DisplayName("Chỉ ảnh tải được mới được tính là ảnh bằng chứng")
    fun waitsForLoadedEvidenceImage() {
        withMarkup("""<div role="dialog"><img src="$PIXEL" width="20" height="20"></div>""") {
            assertTrue(FaceLogPage(it).waitForEvidenceImage(500))
        }
        withMarkup("""<div role="dialog"><img src="data:image/png;base64,AA" width="20" height="20"><video controls></video></div>""") {
            assertFalse(FaceLogPage(it).waitForEvidenceImage(300))
        }
    }

    private fun screen(body: String, check: (Page) -> Unit) =
        withMarkup("<main><div><div><h1>FaceID Access Control</h1></div></div>$body</main>", check)

    private companion object {
        /** Hai ảnh PNG 1×1 khác nội dung. */
        const val OTHER_PIXEL = "data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNkYAAAAAYAAjCB0C8AAAAASUVORK5CYII="
        const val PIXEL = "data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNk+M9QDwADhgGAWjR9awAAAABJRU5ErkJggg=="
    }
}
