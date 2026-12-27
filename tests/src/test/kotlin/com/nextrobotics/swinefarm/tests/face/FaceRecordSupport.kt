package com.nextrobotics.swinefarm.tests.face

import com.google.gson.JsonObject
import com.nextrobotics.swinefarm.api.client.ApiCall
import com.nextrobotics.swinefarm.api.spec.FaceSpec.ProfileField
import com.nextrobotics.swinefarm.api.spec.FaceSpec.Record
import com.nextrobotics.swinefarm.api.spec.ResponseSpec
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.config.Role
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
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.assertNotNull
import org.junit.jupiter.api.function.Executable
import java.nio.file.Files
import java.nio.file.Path
import java.time.Instant
import java.time.LocalDate

/**
 * Đăng ký, tìm và sửa hồ sơ FaceID. Hồ sơ đã tạo không xóa được và User ID do hệ thống sinh, nên hồ sơ test nhận theo Full Name có mã chạy:
 * kiểm trùng trước khi tạo, ghi tên trước khi bấm lưu, cuối ca báo tên cần gỡ, không tự chạy lại.
 */
abstract class FaceRecordSupport : FacePassSupport() {
    protected val registration = FaceRegistrationPage()
    protected val capture = FaceCapturePage()
    protected val batch = FaceBatchPage()
    protected val profiles = FaceProfilesPage()

    private var captures = 0

    /** Hồ sơ test có thể đã nằm trên web. */
    private val created = linkedSetOf<String>()

    /** Tên cũ của hồ sơ test đã đổi tên thành công. */
    private val renamed = mutableSetOf<String>()

    /** Đã có chữ của nút khóa nên khóa lại được hồ sơ ca tạo. */
    private val canLock: Boolean get() = EnvConfig.optional(LOCK) != null

    /** Dữ liệu nhập ở form thủ công; rỗng hoặc null là để trống. */
    protected class Entry(
        val fullName: String, val role: String, val gate: String = "", val from: LocalDate? = null, val to: LocalDate? = null,
    )

    // ── Tạo hồ sơ ─────────────────────────────────────────────────────────────

    /** Ca có thể tạo hồ sơ: đúng máy chủ QA và có cờ đồng ý riêng; ca cần người trước camera chụp thì cần thêm [people]. */
    protected fun requireCreation(people: Boolean) {
        qaOrigin()
        if (!EnvConfig.boolean(CREATE_PROFILES, false)) blocked(1, "cần $CREATE_PROFILES=true: hồ sơ do TC tạo không xóa được trên web")
        if (people) requireCapture()
        onTeardown("báo hồ sơ FaceID test cần gỡ") {
            if (created.isNotEmpty()) {
                log.warn("Nhờ dev gỡ hồ sơ FaceID test: {}", created.joinToString())
                if (!canLock) log.warn("Thiếu {} nên chưa khóa: các hồ sơ này còn Active và mang khuôn mặt người test hoặc người trong ảnh, ca qua cổng sau có thể ghi nhầm tên", LOCK)
                EnvConfig.optional(checkpointKey)?.let { requestAction("profiles-to-remove", created.toList()) }
            }
        }
        if (canLock) onTeardown("khóa hồ sơ test của ca $code") {
            if (created.isNotEmpty()) {
                val absent = LeftoverProfiles(code, ::allProfiles, { done -> face.waitUntil(REFUSED_WINDOW, done) }) { name ->
                    reopenProfiles()
                    if (findNamed(name, 0).text(Column.STATUS) != FaceProfilesPage.DISABLED) setLocked(name, locked = true, step = 0)
                }.lockAll(created, renamed)
                if (absent.isNotEmpty()) log.warn("API hồ sơ không có các tên ca có thể đã tạo, nhờ kiểm tay khi rà hồ sơ: {}", absent.joinToString())
            }
        }
    }

    private fun allProfiles(): ProfileListing = readProfiles { offset ->
        val result = api { profiles(offset) }
        rowsOf(result, 0, "API hồ sơ") to ResponseSpec.total(result.json)
    }

    protected fun requireCapture() {
        requirePeople()
        captureCamera()
    }

    /** Gọi trước thao tác có thể tạo hồ sơ, để ca dừng giữa chừng vẫn báo đủ tên cần gỡ. */
    protected fun mayCreate(names: List<String>) {
        created += names
    }

    /**
     * Web từ chối lưu [name]: theo dõi thêm sau khi báo lỗi vì hồ sơ có thể được ghi chậm.
     * [before] là số hồ sơ trước khi bấm, để thấy cả hồ sơ bị lưu thiếu tên.
     */
    protected fun assertNotSaved(name: String, before: Int, step: Int) {
        assertFalse(face.waitUntil(REFUSED_WINDOW) { profileRows(step).size != before }, "Bước $step: web không được lưu hồ sơ")
        notCreated(name)
    }

    /** Hồ sơ [name] đã mang tên khác. Tên cũ vẫn được theo dõi, để thấy trường hợp web tạo hồ sơ mới thay vì đổi tên. */
    protected fun renamedFrom(name: String) {
        renamed += name
    }

    /** API xác nhận không có hồ sơ [name], nên không cần gỡ. */
    protected fun notCreated(name: String) {
        created -= name
    }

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
        registration.type(Field.FULL_NAME, entry.fullName)
        registration.choose(Field.ROLE, entry.role)
        if (entry.gate.isNotEmpty()) registration.choose(Field.GATE, entry.gate)
        registration.type(Field.VALID_FROM, entry.from?.let(::displayDate).orEmpty())
        registration.type(Field.VALID_TO, entry.to?.let(::displayDate).orEmpty())
        assertForm(entry, step)
    }

    /** Form còn đúng dữ liệu đã nhập. */
    protected fun assertForm(entry: Entry, step: Int) {
        val dates = mapOf(Field.VALID_FROM to entry.from, Field.VALID_TO to entry.to)
        val expected = mapOf(
            Field.FULL_NAME to entry.fullName, Field.ROLE to entry.role, Field.GATE to entry.gate,
        ) + dates.mapValues { (field, date) -> date?.let { if (registration.usesBrowserDate(field)) it.toString() else displayDate(it) }.orEmpty() }
        assertEquals(expected, expected.mapValues { registration.value(it.key) }, "Bước $step: dữ liệu trong form")
    }

    /** Bấm Register FaceID, web không hỏi ghi đè, API có đúng một hồ sơ tên [name]; trả về các dòng thông báo của dev còn thiếu. */
    protected fun registerNew(name: String, step: Int, role: Role = Role.SYSTEM_ADMIN): List<String> {
        mayCreate(listOf(name))
        registration.pressSubmit()
        // Thông báo có thể tự tắt nên đọc ngay sau khi bấm.
        val missing = devMissing("SF_TCFACE_EN_REGISTERED", step, "thông báo đăng ký thành công")
        assertFalse(dialog.isOpen(), "Bước $step: web không hỏi ghi đè")
        waitSaved(listOf(name), step, role)
        assertTrue(face.waitUntil { registration.value(Field.FULL_NAME).isEmpty() }, "Bước $step: form về trống sau khi lưu")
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
        assertEquals(values.associateWith { 1 }, found, "Bước $step: số hồ sơ đã lưu theo từng tên")
    }

    /** Toàn bộ hồ sơ [name] trên API, để so trước và sau thao tác không được lưu. */
    protected fun savedJson(name: String, step: Int): JsonObject {
        val row = profileRows(step).singleOrNull { it.holds(name) }
        assertNotNull(row, "Bước $step: API có đúng một hồ sơ ${shown(name)}")
        return row
    }

    /** Tên do ca này đặt thì ghi được vào thông báo; tên trong cấu hình có thể là tên người thật. */
    private fun shown(name: String): String = if (code in name) name else "test đã khai báo"

    /** Dừng trước khi tạo nếu một tên trong [names] đã có; trả về số hồ sơ đang có. */
    protected fun requireUnused(vararg names: String): Int {
        val rows = profileRows(1)
        val used = names.filter { name -> rows.any { it.holds(name) } }
        if (used.isNotEmpty()) blocked(1, "tên hồ sơ test đã có trên web: $used")
        return rows.size
    }

    /** So các trường của hồ sơ [name] trên API; [expected] null là trường phải trống. */
    protected fun assertSaved(name: String, expected: Map<ProfileField, String?>, step: Int, role: Role = Role.SYSTEM_ADMIN) =
        assertSaved(mapOf(name to expected), step, role)

    /** Như trên cho nhiều hồ sơ, đọc API một lần. */
    protected fun assertSaved(profiles: Map<String, Map<ProfileField, String?>>, step: Int, role: Role = Role.SYSTEM_ADMIN) {
        val rows = profileRows(step, role)
        assertEquals(emptyMap<String, Int>(), SavedProfiles.notSingle(rows, profiles.keys).mapKeys { shown(it.key) }, "Bước $step: hồ sơ không có đúng một trên API")
        val names = profileNames(step) ?: return
        val blank = profiles.values.flatMap { it.filterValues { value -> value == null }.keys }.toSet()
        val absent = SavedProfiles.absentFields(rows, names, blank)
        assertAll(profiles.flatMap { (name, expected) ->
            val profile = Record(rows.single { it.holds(name) }, names)
            expected.filterNot { (field, value) -> value == null && field in absent }.map { (field, value) ->
                Executable {
                    val actual = profile.text(field)
                    val matches = when {
                        value == null -> actual == null
                        field == ProfileField.VALID_FROM || field == ProfileField.VALID_TO -> value == actual || isDate(actual, LocalDate.parse(value, DAY))
                        field == ProfileField.STATUS || field == ProfileField.ROLE -> isStatus(actual, value)
                        else -> actual == value
                    }
                    assertTrue(matches, "Bước $step: trường $field của hồ sơ ${shown(name)} cần ${value ?: "trống"}")
                }
            }
        })
        if (absent.isNotEmpty()) block("Bước $step chưa kết luận được $absent để trống: không hồ sơ nào trong API có trường này, kiểm lại SF_TCFACE_PROFILE_FIELDS")
    }

    /** Hồ sơ trên API có trường chứa mã chạy của ca này, kể cả hồ sơ bị lưu thiếu Full Name. */
    protected fun runProfiles(step: Int): List<JsonObject> = profileRows(step).filter { row -> row.texts().any { code in it } }

    protected fun register(entry: Entry, step: Int, role: Role = Role.SYSTEM_ADMIN) {
        fillForm(entry, step)
        captureFace(step)
        registerNew(entry.fullName, step, role)
    }

    // ── Danh sách, hộp sửa ────────────────────────────────────────────────────

    /**
     * Full Name của hồ sơ test có sẵn khai ở [key], dùng thay cho tạo mới để không thêm hồ sơ không xóa được.
     * Ca làm hồ sơ này không dùng lại được cho việc khác thì nêu ở [apartFrom] các khóa không được khai cùng hồ sơ.
     */
    protected fun fixtureName(key: String = PROFILE, apartFrom: List<String> = emptyList()): String {
        val name = requireConfig(key)
        if (!name.startsWith(FIXTURE_PREFIX)) blocked(1, "hồ sơ của $key cần là hồ sơ test, Full Name bắt đầu bằng \"$FIXTURE_PREFIX\"")
        val shared = SavedProfiles.keysSharing(name, apartFrom)
        if (shared.isNotEmpty()) blocked(1, "hồ sơ của $key cần khác hồ sơ của ${shared.joinToString()}")
        if (profileRows(1).count { it.holds(name) } != 1) blocked(1, "cần đúng một hồ sơ có Full Name khai ở $key")
        return name
    }

    /** Chạy [action] rồi chờ bảng hồ sơ tải xong. */
    protected fun settleProfiles(action: () -> Unit) = settle({ profiles.count() to profiles.rows() }, action)

    /** Gõ [text] vào ô tìm và chờ bảng còn đúng các hồ sơ tên [names], không xét thứ tự. */
    protected fun findNamed(text: String, names: List<String>, step: Int): List<Profile> {
        val found = profiles.searchExactly(text, names)
        assertNotNull(found, "Bước $step: tìm theo tên còn đúng ${names.size} hồ sơ (không in tên)")
        return found
    }

    protected fun findNamed(name: String, step: Int): Profile = findNamed(name, listOf(name), step).single()

    protected fun generatedId(row: Profile, step: Int): String = row.text(Column.USER_ID).also {
        assertTrue(it.isNotEmpty() && it != DASH, "Bước $step: hồ sơ ${row.text(Column.FULL_NAME)} có User ID do hệ thống sinh")
    }

    /** Request đổi Full Name của hồ sơ test [userId]; mẫu thiếu chỗ điền thì không gửi, để không sửa nhầm hồ sơ khác. */
    protected fun renameCall(userId: String, name: String, step: Int): ApiCall? {
        if (EnvConfig.optional(API_EDIT) == null) return devCall(API_EDIT, step)
        return confirmedCall(API_EDIT, step, mapOf("userId" to userId, "fullName" to name), "userId", "fullName")
    }

    /** Operator thấy icon bút nhưng không mở được hộp sửa. */
    protected fun assertCannotEdit(row: Profile, step: Int) {
        val edit = profiles.editIcon(row)
        assertNotNull(edit, "Bước $step: icon bút hiện")
        assertTrue(edit.dimmed && !edit.enabled, "Bước $step: icon bút mờ, không bấm được")
        profiles.pressEdit(row)
        assertFalse(face.waitUntil(NO_OPEN_WINDOW) { dialog.isOpen() }, "Bước $step: bấm không mở hộp sửa")
    }

    /** Tìm theo User ID khi Full Name có thể đã đổi. */
    private fun findById(userId: String, step: Int): Profile {
        settleProfiles { profiles.searchFor(userId) }
        // Ô tìm so cả Full Name, Description nên bảng có thể còn dòng khác.
        val row = profiles.rows().singleOrNull { it.text(Column.USER_ID) == userId }
        assertNotNull(row, "Bước $step: có đúng một hồ sơ User ID $userId")
        return row
    }

    protected fun openEdit(row: Profile, step: Int) {
        profiles.pressEdit(row)
        assertTrue(dialog.waitForOpen(), "Bước $step: hộp sửa mở")
    }

    /** Chọn chụp ảnh mới trong hộp sửa; mặc định dropdown đang giữ ảnh hiện tại. */
    protected fun choosePhotoFromCamera(step: Int) {
        val options = devTexts("SF_TCFACE_EN_PHOTO_OPTIONS", step, "2 lựa chọn: giữ ảnh hiện tại, chụp ảnh từ camera")
        profiles.choosePhoto(options?.last() ?: profiles.photoOptions().last())
    }

    protected fun saveEdit(step: Int) {
        profiles.saveEdit()
        assertTrue(face.waitUntil(SAVE_LIMIT) { !dialog.isOpen() }, "Bước $step: lưu xong, hộp đóng")
    }

    /** Đăng ký trả các ô [values] của hồ sơ [userId] về như trước khi test sửa. */
    protected fun keepProfile(userId: String, values: Map<FaceProfilesPage.EditField, String>) = onTeardown("hồ sơ $userId") {
        reopenProfiles()
        openEdit(findById(userId, 0), 0)
        values.filter { (field, value) -> profiles.editValue(field) != value }.forEach { (field, value) -> profiles.typeEdit(field, value.asInput()) }
        if (profiles.saveState()?.enabled == true) saveEdit(0) else profiles.closeEdit()
        assertTrue(face.waitUntil { !dialog.isOpen() }, "Trả lại: hộp sửa đóng")
        openEdit(findById(userId, 0), 0)
        assertEquals(values, values.mapValues { profiles.editValue(it.key) }, "Trả lại: các ô của $userId")
    }

    private fun reopenProfiles() {
        reopenAsAdmin()
        openRegistration(SubTab.PROFILES, 0)
    }

    // ── Khóa, kích hoạt lại ───────────────────────────────────────────────────

    /** Chữ của thao tác khóa và kích hoạt lại; thiếu thì Blocked vì không đoán nút nào khóa hồ sơ. */
    protected fun lockTexts(step: Int): Pair<String, String> {
        val texts = devTexts(LOCK, step, "chữ hoặc gợi ý của nút khóa|kích hoạt lại") ?: blocked(step, "cần $LOCK để khóa hồ sơ")
        if (texts.size != 2) blocked(step, "$LOCK cần 2 chữ: khóa|kích hoạt lại")
        return texts.first() to texts.last()
    }

    /** Khóa hoặc kích hoạt lại hồ sơ [name] trong danh sách đang mở; dòng còn trong bảng và API xác nhận trạng thái mới. */
    protected fun setLocked(name: String, locked: Boolean, step: Int) {
        val (lock, unlock) = lockTexts(step)
        val wanted = if (locked) FaceProfilesPage.DISABLED else FaceProfilesPage.ACTIVE
        val row = findNamed(name, step)
        assertTrue(row.text(Column.STATUS) != wanted, "Bước $step: hồ sơ chưa ở trạng thái $wanted trước khi bấm")
        assertTrue(profiles.pressAction(row, if (locked) lock else unlock), "Bước $step: có đúng một nút ${if (locked) lock else unlock}")
        fun changed() = profiles.rows().singleOrNull()?.text(Column.STATUS) == wanted
        face.waitUntil { dialog.isOpen() || changed() }
        if (dialog.isOpen()) {
            val confirm = devTexts(LOCK_CONFIRM, step, "nút đồng ý trong hộp hỏi khi khóa|kích hoạt lại") ?: blocked(step, "cần $LOCK_CONFIRM")
            dialog.confirmAction(if (locked) confirm.first() else confirm.last())
        }
        assertTrue(face.waitUntil(SAVE_LIMIT) { changed() }, "Bước $step: trạng thái đổi sang $wanted, hồ sơ còn trong bảng")
        // Tìm lại từ đầu để chắc trạng thái đã lưu, không phải chỉ đổi trên màn hình.
        settleProfiles { profiles.searchFor("") }
        assertEquals(wanted, findNamed(name, step).text(Column.STATUS), "Bước $step: trạng thái khi tìm lại")
        assertSaved(name, mapOf(ProfileField.STATUS to wanted), step)
    }

    /** Đăng ký đưa hồ sơ [name] về Active nếu ca dừng khi hồ sơ đang khóa. Lệnh khóa gửi ngay trước lúc ca dừng có thể được lưu muộn nên theo dõi thêm. */
    protected fun keepActive(name: String) = onTeardown("hồ sơ của người test về Active") {
        reopenProfiles()
        val locked = findNamed(name, 0).text(Column.STATUS) == FaceProfilesPage.DISABLED ||
            face.waitUntil(REFUSED_WINDOW) { savedJson(name, 0).holds(FaceProfilesPage.DISABLED, ignoreCase = true) }
        if (locked) {
            settleProfiles { profiles.searchFor("") }
            setLocked(name, locked = false, step = 0)
        }
        assertEquals(FaceProfilesPage.ACTIVE, findNamed(name, 0).text(Column.STATUS), "Trả lại: trạng thái hồ sơ của người test")
    }

    /**
     * Hồ sơ [name] sắp bị thay ảnh bằng mặt người A: khóa lại khi xong ca để người A không có hai hồ sơ Active ở cổng, và mở lại ở đầu lần chạy sau.
     * Thiếu SF_TCFACE_EN_LOCK thì không khóa được, chỉ nhắc trong log.
     */
    protected fun useThenLock(name: String) {
        if (!canLock) return onTeardown("nhắc khóa tay hồ sơ vừa thay ảnh") {
            log.warn("Thiếu {} nên hồ sơ của {} còn Active và có thể mang khuôn mặt người A: khóa tay trước khi chạy ca qua cổng", LOCK, EDIT_PROFILE)
        }
        onTeardown("khóa hồ sơ của $EDIT_PROFILE") {
            reopenProfiles()
            if (findNamed(name, 0).text(Column.STATUS) != FaceProfilesPage.DISABLED) setLocked(name, locked = true, step = 0)
        }
        if (findNamed(name, 1).text(Column.STATUS) == FaceProfilesPage.DISABLED) setLocked(name, locked = false, step = 1)
    }

    /** Ô ngày của trình duyệt trả ISO, còn thao tác nhập dùng dd/mm/yyyy. */
    private fun String.asInput(): String = runCatching { displayDate(LocalDate.parse(this)) }.getOrDefault(this)

    protected fun assertUpdated(row: Profile, since: Instant, step: Int) = assertJustNow(row.text(Column.UPDATED), since, step, "LAST UPDATED")

    // ── File hàng loạt ────────────────────────────────────────────────────────

    /**
     * Dòng [label] của file hàng loạt, Full Name là "[label] <mã chạy>". Dòng lỗi: [image] null là ảnh không có trong ZIP,
     * [named] false là để trống Full Name, [to] trước hôm nay là sai thứ tự ngày.
     */
    protected inner class BatchRow(label: String, val image: Path?, val gate: String, named: Boolean = true, val to: LocalDate = FAR_DATE) {
        val fullName = if (named) "$label $code" else ""
        val from: LocalDate = today
        val description = "Lô test $label $code"
        val imagePath = "face_images/$label.${image?.fileName?.toString()?.substringAfterLast('.') ?: "jpg"}"

        /** Các ô của dòng theo thứ tự cột của file mẫu. */
        fun cells(): List<String> =
            listOf(fullName, EMPLOYEE, gate, imagePath, description, displayDate(from), displayDate(to), DEPARTMENT, PHONE)
    }

    /** [count] ảnh khuôn mặt khác nhau bộ phận QA đã duyệt để test; thiếu ảnh thì Blocked. */
    protected fun approvedImages(prefix: String, count: Int): List<Path> {
        val images = Files.list(imageFolder()).use { found -> found.filter { it.fileName.toString().matches(Regex("$prefix.*\\.(jpe?g|png)")) }.sorted().toList() }
        val distinct = differentPhotos(images)
        if (distinct.size < count) blocked(1, "$IMAGE_DIR cần $count ảnh khác nhau tên bắt đầu bằng $prefix, đang có ${distinct.size}")
        return distinct.take(count)
    }

    /** Ảnh đã duyệt theo đúng tên trong [names], đuôi jpg hoặc png, nội dung khác nhau từng ảnh. */
    protected fun approvedPhotos(names: List<String>): List<Path> {
        val folder = imageFolder()
        val photos = names.associateWith { name -> listOf("jpg", "png").map { folder.resolve("$name.$it") }.firstOrNull(Files::isRegularFile) }
        val missing = photos.filterValues { it == null }.keys
        if (missing.isNotEmpty()) blocked(1, "$IMAGE_DIR cần ảnh JPG hoặc PNG tên ${missing.joinToString()}")
        return photos.values.filterNotNull().also { if (differentPhotos(it).size != names.size) blocked(1, "$IMAGE_DIR có ảnh trùng nội dung trong ${names.joinToString()}") }
    }

    /** Thư mục ngoài repo. */
    private fun imageFolder(): Path =
        Path.of(requireConfig(IMAGE_DIR)).also { if (!Files.isDirectory(it)) blocked(1, "$IMAGE_DIR không phải thư mục") }

    private fun differentPhotos(photos: List<Path>): List<Path> = photos.distinctBy { Files.readAllBytes(it).contentHashCode() }

    /** Tạo CSV, ZIP của [rows] và chọn ở 2 ô file. */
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

    protected fun readyNames(): List<String> = batch.previewRows().filter { it.cells[STATUS_CELL] == READY }.map { it.cells[NAME_CELL] }

    /** Trường của dòng đã đăng ký từ file, theo dữ liệu trong [attachBatch]. */
    protected fun savedFields(row: BatchRow): Map<ProfileField, String?> = mapOf(
        ProfileField.FULL_NAME to row.fullName, ProfileField.ROLE to EMPLOYEE, ProfileField.GATE to row.gate,
        ProfileField.DESCRIPTION to row.description, ProfileField.DEPARTMENT to DEPARTMENT, ProfileField.PHONE to PHONE,
        ProfileField.VALID_FROM to displayDate(row.from), ProfileField.VALID_TO to displayDate(row.to), ProfileField.STATUS to FaceProfilesPage.ACTIVE,
    )

    protected companion object {
        /** Nền, chữ, viền của ô đã nhận file. */
        val FILE_ACCEPTED = listOf("#F0FDF4", "#008236", "#05DF72")
        const val EMPLOYEE = "Employee"
        const val CREATE_PROFILES = "SF_TCFACE_CREATE_PROFILES"
        const val PROFILE = "SF_TCFACE_PROFILE_NAME"
        const val EDIT_PROFILE = "SF_TCFACE_EDIT_PROFILE_NAME"
        const val EXPIRED_PROFILE = "SF_TCFACE_EXPIRED_PROFILE_NAME"
        private const val IMAGE_DIR = "SF_TCFACE_IMAGE_DIR"
        private const val API_EDIT = "SF_TCFACE_API_EDIT"
        const val READY = "Ready"
        /** Vị trí ô trong bảng xem trước: dòng, họ tên, vai trò, cổng, mô tả, file ảnh, xem trước, trạng thái, lỗi. */
        const val ROW_CELL = 0
        const val NAME_CELL = 1
        const val STATUS_CELL = 7
        const val ERROR_CELL = 8
        const val REGISTER_COLOR = "#00A63E"
        private const val FIXTURE_PREFIX = "TC "
        private const val LOCK = "SF_TCFACE_EN_LOCK"
        private const val LOCK_CONFIRM = "SF_TCFACE_EN_LOCK_CONFIRM"
        private const val DEPARTMENT = "Phòng QA"
        private const val PHONE = "0900000000"
        private const val CAPTURE_LIMIT = 15_000L
        const val REFUSED_WINDOW = 5_000L
        const val VALIDATE_LIMIT = 30_000L
    }
}
