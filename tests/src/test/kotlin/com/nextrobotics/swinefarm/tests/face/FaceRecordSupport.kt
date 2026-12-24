package com.nextrobotics.swinefarm.tests.face

import com.google.gson.JsonObject
import com.nextrobotics.swinefarm.api.spec.FaceSpec.ProfileField
import com.nextrobotics.swinefarm.api.spec.FaceSpec.Record
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.core.utils.TimeText
import com.nextrobotics.swinefarm.pages.face.FaceAccessPage.Tab
import com.nextrobotics.swinefarm.pages.face.FaceBatchPage
import com.nextrobotics.swinefarm.pages.face.FaceBatchPage.Action
import com.nextrobotics.swinefarm.pages.face.FaceCapturePage
import com.nextrobotics.swinefarm.pages.face.FaceProfilesPage
import com.nextrobotics.swinefarm.pages.face.FaceProfilesPage.Column
import com.nextrobotics.swinefarm.pages.face.FaceProfilesPage.Profile
import com.nextrobotics.swinefarm.pages.face.FaceRegistrationPage
import com.nextrobotics.swinefarm.pages.face.FaceRegistrationPage.Field
import com.nextrobotics.swinefarm.pages.face.FaceRegistrationPage.SubTab
import com.nextrobotics.swinefarm.tests.support.SampleFiles
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.assertNotNull
import org.junit.jupiter.api.function.Executable
import java.nio.file.Files
import java.nio.file.Path
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * Đăng ký, tìm và sửa hồ sơ FaceID. Hồ sơ đã tạo không xóa được: mã dùng thời điểm bắt đầu TC, kiểm trùng trước khi tạo,
 * không tự chạy lại, mã đã tạo ghi trong log để đưa vào bàn giao.
 */
abstract class FaceRecordSupport : FaceTestSupport() {
    protected val registration = FaceRegistrationPage()
    protected val capture = FaceCapturePage()
    protected val batch = FaceBatchPage()
    protected val profiles = FaceProfilesPage()

    /** <mã chạy> của Testcases: thời điểm bắt đầu TC, khác nhau giữa các TC của một lượt chạy. */
    protected val code: String = LocalDateTime.now(TimeText.VN_ZONE).format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))

    private var captures = 0

    /** Dữ liệu nhập ở form thủ công; null là để trống. */
    protected class Entry(
        val userId: String, val fullName: String, val role: String, val gate: String, val from: LocalDate? = null, val to: LocalDate? = null,
    )

    // ── Mở tab ────────────────────────────────────────────────────────────────

    protected fun openRegistration(tab: SubTab = SubTab.MANUAL, step: Int = 1) {
        face.openTab(Tab.REGISTRATION)
        assertTrue(registration.waitForForm(OPEN_LIMIT), "Bước $step: tab FaceID Registration mở")
        if (tab != SubTab.MANUAL) openSubTab(tab, step)
    }

    protected fun openSubTab(tab: SubTab, step: Int) {
        registration.openSubTab(tab)
        val opened = when (tab) {
            SubTab.MANUAL -> registration.waitForForm(OPEN_LIMIT)
            SubTab.BATCH -> batch.waitForPanel(OPEN_LIMIT)
            SubTab.PROFILES -> profiles.waitForRows(OPEN_LIMIT)
        }
        assertTrue(opened, "Bước $step: tab con ${tab.en} mở")
    }

    /** Cổng đầu tiên trong danh sách của form thủ công. */
    protected fun firstGate(step: Int): String =
        registration.options(Field.GATE).firstOrNull() ?: blocked(step, "dropdown cổng không có lựa chọn nào")

    // ── Chụp ảnh ──────────────────────────────────────────────────────────────

    /** Chỉ tạo, sửa hồ sơ ở đúng máy chủ QA; ca cần người trước camera chụp thì cần thêm [people]. */
    protected fun requireRecordRun(people: Boolean) {
        qaOrigin()
        if (people) {
            requirePeople()
            captureCamera()
        }
    }

    protected fun captureCamera(): String = requireConfig("SF_TCFACE_CAPTURE_CAMERA_ID")

    /** Nhờ người A đứng trước camera rồi chụp; hồ sơ chưa được lưu ở bước này. */
    protected fun captureFace(step: Int) {
        assertTrue(capture.waitForLiveVideo(OPEN_LIMIT), "Bước $step: khối chụp phát luồng trực tiếp")
        captures++
        confirm(step, "person-a-capture-$captures", listOf("Người A mặt thật nhìn thẳng camera chụp trong hình bầu dục, tạo tệp confirmed khi đã đứng đúng chỗ, giữ nguyên thêm 20 giây"))
        capture.press(FaceCapturePage.Button.CAPTURE)
        assertTrue(face.waitUntil(CAPTURE_LIMIT) { capture.button(FaceCapturePage.Button.RETAKE) != null }, "Bước $step: ảnh đạt")
    }

    // ── Đăng ký thủ công ──────────────────────────────────────────────────────

    protected fun fillForm(entry: Entry, step: Int) {
        registration.type(Field.USER_ID, entry.userId)
        registration.type(Field.FULL_NAME, entry.fullName)
        registration.choose(Field.ROLE, entry.role)
        registration.choose(Field.GATE, entry.gate)
        registration.type(Field.VALID_FROM, entry.from?.let(::displayDate).orEmpty())
        registration.type(Field.VALID_TO, entry.to?.let(::displayDate).orEmpty())
        assertForm(entry, step)
    }

    /** Form còn đúng dữ liệu đã nhập. */
    protected fun assertForm(entry: Entry, step: Int) {
        val dates = mapOf(Field.VALID_FROM to entry.from, Field.VALID_TO to entry.to)
        val expected = mapOf(
            Field.USER_ID to entry.userId, Field.FULL_NAME to entry.fullName, Field.ROLE to entry.role, Field.GATE to entry.gate,
        ) + dates.mapValues { (field, date) -> date?.let { if (registration.usesBrowserDate(field)) it.toString() else displayDate(it) }.orEmpty() }
        assertEquals(expected, expected.mapValues { registration.value(it.key) }, "Bước $step: dữ liệu trong form")
    }

    /** Bấm Register FaceID, không có hộp ghi đè, API có hồ sơ [value]; trả về các dòng thông báo của dev còn thiếu. */
    protected fun registerNew(value: String, step: Int, role: Role = Role.SYSTEM_ADMIN): List<String> {
        registration.pressSubmit()
        // Thông báo có thể tự tắt nên đọc ngay sau khi bấm.
        val missing = devMissing("SF_TCFACE_EN_REGISTERED", step, "thông báo đăng ký thành công")
        assertTrue(!dialog.isOpen(), "Bước $step: không có hộp ghi đè")
        waitSaved(listOf(value), step, role)
        return missing
    }

    /** Chờ API có đủ hồ sơ mang [values], mỗi giá trị đúng một hồ sơ. */
    protected fun waitSaved(values: List<String>, step: Int, role: Role = Role.SYSTEM_ADMIN) {
        var found = emptyMap<String, Int>()
        face.waitUntil(SAVE_LIMIT) {
            val rows = profileRows(step, role)
            found = values.associateWith { value -> rows.count { it.holds(value) } }
            found.values.all { it > 0 }
        }
        log.info("Hồ sơ FaceID test đã tạo, không xóa được: {}", found.filterValues { it > 0 }.keys)
        assertEquals(values.associateWith { 1 }, found, "Bước $step: số hồ sơ đã lưu theo từng mã")
    }

    /** Hồ sơ có trường bằng đúng [value]; so giá trị nên không cần biết tên trường. */
    protected fun JsonObject.holds(value: String): Boolean =
        entrySet().any { (_, field) -> field.isJsonPrimitive && field.asString == value }

    /** Toàn bộ hồ sơ [userId] trên API, để so trước và sau thao tác không được lưu. */
    protected fun savedJson(userId: String, step: Int): JsonObject {
        val row = profileRows(step).singleOrNull { it.holds(userId) }
        assertNotNull(row, "Bước $step: API có đúng một hồ sơ $userId")
        return row
    }

    /** Dừng trước khi tạo nếu một mã trong [ids] đã có. */
    protected fun requireUnused(vararg ids: String) {
        val rows = profileRows(1)
        val used = ids.filter { id -> rows.any { it.holds(id) } }
        if (used.isNotEmpty()) blocked(1, "mã test đã có hồ sơ: $used")
    }

    /** So các trường của hồ sơ [userId] trên API; [expected] null là trường phải trống. */
    protected fun assertSaved(userId: String, expected: Map<ProfileField, String?>, step: Int, role: Role = Role.SYSTEM_ADMIN) {
        val row = profileRows(step, role).singleOrNull { it.holds(userId) }
        assertNotNull(row, "Bước $step: API có đúng một hồ sơ $userId")
        val names = profileNames(step) ?: return
        val profile = Record(row, names)
        assertAll(expected.map { (field, value) ->
            Executable {
                val actual = profile.text(field)
                val matches = when {
                    value == null -> actual == null
                    field == ProfileField.VALID_FROM || field == ProfileField.VALID_TO -> value == actual || isDate(actual, LocalDate.parse(value, DAY))
                    field == ProfileField.STATUS || field == ProfileField.ROLE -> isStatus(actual, value)
                    else -> actual == value
                }
                assertTrue(matches, "Bước $step: trường $field của $userId cần ${value ?: "trống"}")
            }
        })
    }

    // ── Danh sách, hộp sửa ────────────────────────────────────────────────────

    /** Hồ sơ test dành riêng đã có sẵn, dùng thay cho hồ sơ "TCF<mã chạy>" để không tạo thêm hồ sơ không xóa được. */
    protected fun fixtureProfile(key: String = "SF_TCFACE_PROFILE_ID"): String {
        val id = requireConfig(key)
        if (!id.startsWith(FIXTURE_PREFIX)) blocked(1, "hồ sơ của $key cần là hồ sơ test, mã bắt đầu bằng $FIXTURE_PREFIX")
        if (profileRows(1).count { it.holds(id) } != 1) blocked(1, "cần đúng một hồ sơ $id")
        return id
    }

    protected fun findProfile(userId: String, step: Int): Profile {
        profiles.search(userId)
        assertTrue(face.waitUntil { profiles.rows().map { it.text(Column.USER_ID) } == listOf(userId) }, "Bước $step: tìm $userId còn đúng 1 dòng")
        return profiles.rows().single()
    }

    protected fun openEdit(row: Profile, step: Int) {
        profiles.pressEdit(row)
        assertTrue(dialog.waitForOpen(), "Bước $step: hộp sửa mở")
    }

    protected fun saveEdit(step: Int) {
        profiles.saveEdit()
        assertTrue(face.waitUntil(SAVE_LIMIT) { !dialog.isOpen() }, "Bước $step: lưu xong, hộp đóng")
    }

    /** Đăng ký trả các ô [values] của hồ sơ [userId] về như trước khi test sửa. */
    protected fun keepProfile(userId: String, values: Map<FaceProfilesPage.EditField, String>) = onTeardown("hồ sơ $userId") {
        reopenAsAdmin()
        openRegistration(SubTab.PROFILES, 0)
        openEdit(findProfile(userId, 0), 0)
        values.filter { (field, value) -> profiles.editValue(field) != value }.forEach { (field, value) -> profiles.typeEdit(field, value.asInput()) }
        if (profiles.saveState()?.enabled == true) saveEdit(0) else profiles.closeEdit()
        assertTrue(face.waitUntil { !dialog.isOpen() }, "Trả lại: hộp sửa đóng")
        openEdit(findProfile(userId, 0), 0)
        assertEquals(values, values.mapValues { profiles.editValue(it.key) }, "Trả lại: các ô của $userId")
    }

    /** Ô ngày của trình duyệt trả ISO, còn thao tác nhập dùng dd/mm/yyyy. */
    private fun String.asInput(): String = runCatching { displayDate(LocalDate.parse(this)) }.getOrDefault(this)

    /** LAST UPDATED nằm giữa [since] và hiện tại, cho lệch đồng hồ máy chủ 1 phút. */
    protected fun assertUpdated(row: Profile, since: Instant, step: Int) {
        val text = row.text(Column.UPDATED)
        assertTrue(text.matches(UPDATED_TIME), "Bước $step: LAST UPDATED dạng dd/mm/yyyy hh:mm:ss")
        val time = LocalDateTime.parse(text, UPDATED).atZone(TimeText.VN_ZONE).toInstant()
        assertTrue(time >= since.minusSeconds(CLOCK_SKEW) && time <= Instant.now().plusSeconds(CLOCK_SKEW), "Bước $step: LAST UPDATED là lúc vừa lưu, đang là $text")
    }

    // ── File hàng loạt ────────────────────────────────────────────────────────

    /** Một dòng của file hàng loạt; [image] null là ảnh không có trong ZIP. */
    protected class BatchRow(val userId: String, val image: Path?, val gate: String, val role: String = "Employee") {
        val fullName = "Nguyễn Văn Lô $userId"
        val imagePath = "face_images/$userId.${image?.fileName?.toString()?.substringAfterLast('.') ?: "jpg"}"
        val description = "Lô test $userId"

        /** Các ô của dòng theo thứ tự cột của file mẫu. */
        fun cells(): List<String> = listOf(
            userId, fullName, role, gate, imagePath, description, DAY.format(LocalDate.now(TimeText.VN_ZONE)), DAY.format(FAR_DATE), DEPARTMENT, PHONE,
        )
    }

    /** [count] ảnh khuôn mặt khác nhau bộ phận QA đã duyệt để test, đọc từ thư mục ngoài repo; thiếu ảnh thì Blocked. */
    protected fun approvedImages(prefix: String, count: Int): List<Path> {
        val folder = Path.of(requireConfig("SF_TCFACE_IMAGE_DIR"))
        if (!Files.isDirectory(folder)) blocked(1, "SF_TCFACE_IMAGE_DIR không phải thư mục")
        val images = Files.list(folder).use { found -> found.filter { it.fileName.toString().matches(Regex("$prefix.*\\.(jpe?g|png)")) }.sorted().toList() }
        val distinct = images.distinctBy { Files.readAllBytes(it).contentHashCode() }
        if (distinct.size < count) blocked(1, "SF_TCFACE_IMAGE_DIR cần $count ảnh khác nhau tên bắt đầu bằng $prefix, đang có ${distinct.size}")
        return distinct.take(count)
    }

    /** Tạo CSV, ZIP của [rows] và chọn ở 2 ô file. Các dòng cùng mã dùng chung ảnh. */
    protected fun attachBatch(name: String, rows: List<BatchRow>, step: Int) {
        val csv = SampleFiles.csv(files, "users_$name.csv", listOf(FaceBatchPage.COLUMNS) + rows.map { it.cells() })
        val zip = SampleFiles.zip(files, "face_images_$name.zip", rows.mapNotNull { row -> row.image?.let { row.imagePath to Files.readAllBytes(it) } }.toMap())
        listOf(csv, zip).forEach { file ->
            batch.attach(file)
            assertTrue(batch.waitForFile(file.fileName.toString()), "Bước $step: ô file hiện ${file.fileName}")
        }
    }

    protected fun validate(step: Int) {
        assertTrue(face.waitUntil { batch.action(Action.VALIDATE)?.enabled == true }, "Bước $step: Validate File bấm được")
        batch.press(Action.VALIDATE)
        assertTrue(batch.waitForPreview(VALIDATE_LIMIT), "Bước $step: có kết quả kiểm tra trong 30 giây")
    }

    protected fun readyIds(): List<String> = batch.previewRows().filter { it.cells[STATUS_CELL] == READY }.map { it.cells[USER_CELL] }

    /** Trường của dòng đã đăng ký từ file, theo dữ liệu trong [attachBatch]. */
    protected fun savedFields(row: BatchRow): Map<ProfileField, String?> = mapOf(
        ProfileField.USER_ID to row.userId, ProfileField.FULL_NAME to row.fullName, ProfileField.ROLE to row.role, ProfileField.GATE to row.gate,
        ProfileField.DESCRIPTION to row.description, ProfileField.DEPARTMENT to DEPARTMENT, ProfileField.PHONE to PHONE,
        ProfileField.VALID_FROM to displayDate(today), ProfileField.VALID_TO to displayDate(FAR_DATE), ProfileField.STATUS to FaceProfilesPage.ACTIVE,
    )

    protected companion object {
        /** Nền, chữ, viền của ô đã nhận file. */
        val FILE_ACCEPTED = listOf("#F0FDF4", "#008236", "#05DF72")
        const val EMPLOYEE = "Employee"
        const val READY = "Ready"
        /** Vị trí ô trong bảng xem trước: dòng, User ID, họ tên, vai trò, cổng, mô tả, file ảnh, xem trước, trạng thái, lỗi. */
        const val USER_CELL = 1
        const val STATUS_CELL = 8
        const val ERROR_CELL = 9
        const val SAVE_LIMIT = 10_000L
        const val REGISTER_COLOR = "#00A63E"
        val DAY: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/uuuu")
        val UPDATED: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm:ss")
        private const val FIXTURE_PREFIX = "TC"
        private const val DEPARTMENT = "Phòng QA"
        private const val PHONE = "0900000000"
        private const val CAPTURE_LIMIT = 15_000L
        private const val VALIDATE_LIMIT = 30_000L
        private const val CLOCK_SKEW = 60L
    }
}
