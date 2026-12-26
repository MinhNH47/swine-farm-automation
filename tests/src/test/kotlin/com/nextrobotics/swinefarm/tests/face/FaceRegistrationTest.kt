package com.nextrobotics.swinefarm.tests.face

import com.nextrobotics.swinefarm.api.client.CameraApiClient
import com.nextrobotics.swinefarm.api.spec.CameraListSpec
import com.nextrobotics.swinefarm.api.spec.FaceSpec.ProfileField
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.core.utils.TimeText
import com.nextrobotics.swinefarm.pages.face.FaceAccessPage.Box
import com.nextrobotics.swinefarm.pages.face.FaceCapturePage
import com.nextrobotics.swinefarm.pages.face.FaceProfilesPage
import com.nextrobotics.swinefarm.pages.face.FaceProfilesPage.Column
import com.nextrobotics.swinefarm.pages.face.FaceProfilesPage.Profile
import com.nextrobotics.swinefarm.pages.face.FaceRegistrationPage
import com.nextrobotics.swinefarm.pages.face.FaceRegistrationPage.Field
import com.nextrobotics.swinefarm.pages.face.FaceRegistrationPage.SubTab
import com.nextrobotics.swinefarm.tests.support.below
import com.nextrobotics.swinefarm.tests.support.leftOf
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import org.junit.jupiter.api.fail
import java.nio.file.Path
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime

/** Tab con Manual Registration: bố cục, kiểm ảnh, kiểm ô, đăng ký, lỗi hệ thống và quyền Operator. */
@Tag("TCFACE")
class FaceRegistrationTest : FaceRecordSupport() {

    @Test
    @Tag("TCFACE_022") @Tag("HappyCase")
    @DisplayName("TCFACE_022 Bố cục Manual Registration EN: 3 tab con, đủ ô, không có User ID, dấu *; khối chụp có tải ảnh lên, Register FaceID mờ")
    fun TCFACE_022() {
        val camera = captureCamera()
        openModule()
        openRegistration()
        val tabs = registration.subTabs()
        assertEquals(SubTab.entries.map { it.en }, tabs.map { it.first }, "Bước 2: 3 tab con theo thứ tự")
        assertAll(
            { assertPaint(ACTIVE_TAB, tabs.first().second, "Bước 2: tab con đang chọn") },
            { tabs.drop(1).forEach { (name, paint) -> assertPaint(IDLE_TAB, paint, "Bước 2: tab con $name") } },
        )
        val labels = registration.labels()
        val known = Field.entries.map { it.en } - Field.GATE.en
        fun box(field: Field) = registration.box(field)
        val wide = box(Field.DESCRIPTION)
        val left = box(Field.FULL_NAME)
        val right = box(Field.ROLE)
        assertAll(
            { assertTrue(registration.hasTitle(), "Bước 3: tiêu đề ${FaceRegistrationPage.TITLE}") },
            { assertFalse(registration.hasUserIdField(), "Bước 3: không có ô User ID") },
            { assertEquals(known, labels.filter { it in known }, "Bước 3: các ô theo thứ tự") },
            { assertTrue(leftOf(left, right), "Bước 3: Full Name, Role Type cùng hàng") },
            { assertTrue(leftOf(box(Field.DEPARTMENT), box(Field.PHONE)), "Bước 3: Department, Phone Number cùng hàng") },
            { assertTrue(leftOf(box(Field.VALID_FROM), box(Field.VALID_TO)), "Bước 3: 2 ô ngày cùng hàng") },
            { assertTrue(wide != null && left != null && right != null && wide.width >= left.width + right.width, "Bước 3: Description chiếm cả hàng") },
            { assertNotNull(box(Field.GATE), "Bước 3: có dropdown cổng") },
            { assertDevText("SF_TCFACE_EN_GATE_LABEL", labels.filterNot { it in known }, 3, "nhãn dropdown cổng") },
            { assertTrue(labels.none { '*' in it }, "Bước 4: không nhãn nào có dấu *") },
            { assertFalse(FARM.containsMatchIn(face.shownText()), "Bước 4: không có ô Farm") },
        )
        assertTrue(capture.waitForLiveVideo(OPEN_LIMIT), "Bước 5: khung xem trực tiếp phát luồng")
        val advice = capture.advice()
        assertNotNull(advice, "Bước 5: có khung hướng dẫn")
        assertAll(
            { assertTrue(capture.hasTitle(), "Bước 5: tiêu đề ${FaceCapturePage.TITLE}") },
            { assertTrue(capture.hasCameraIcon(), "Bước 5: icon camera ở góc phải") },
            { assertTrue(capture.showsCamera(camera), "Bước 5: có mã camera chụp") },
            { assertColor("#111827", capture.screenBackground(), "Bước 5: nền khung xem trực tiếp") },
            { assertColor(WHITE, capture.guide()?.stroke, "Bước 5: viền hình bầu dục") },
            { assertColor(BLUE, capture.button(FaceCapturePage.Button.CAPTURE)?.paint?.background, "Bước 5: nền Capture Face") },
            { assertTrue(capture.acceptsUpload(), "Bước 5: có cách tải ảnh lên") },
            { assertDevShown("SF_TCFACE_EN_PHOTO_UPLOAD", 5, "chữ của phần tải ảnh lên") },
            { assertColor("#EFF6FF", advice.paint.background, "Bước 5: nền khung hướng dẫn") },
            { assertColor("#DBEAFE", advice.paint.border, "Bước 5: viền khung hướng dẫn") },
            { assertEquals(FaceCapturePage.ADVICE, advice.lines, "Bước 5: 4 dòng hướng dẫn") },
        )
        assertRegisterLocked(6)
        finishWithBlockers()
    }

    private fun assertRegisterLocked(step: Int) {
        val submit = registration.submit()
        assertNotNull(submit, "Bước $step: có nút Register FaceID")
        assertColor(PALE_TEXT, submit.paint.background, "Bước $step: Register FaceID mờ")
        assertFalse(submit.enabled, "Bước $step: Register FaceID không bấm được")
    }

    @Test
    @Tag("TCFACE_023") @Tag("HappyCase")
    @DisplayName("TCFACE_023 Role Type có đúng 4 loại, mặc định Employee; cổng chọn từ danh sách của trại")
    fun TCFACE_023() {
        openModule()
        openRegistration()
        assertEquals(EMPLOYEE, registration.value(Field.ROLE), "Bước 2: Role Type mặc định")
        val roles = registration.options(Field.ROLE)
        assertAll(
            { assertEquals(listOf(EMPLOYEE, DRIVER, VISITOR), roles.take(3), "Bước 3: 3 loại đầu") },
            { assertEquals(4, roles.size, "Bước 3: đúng 4 loại") },
            { assertDevText("SF_TCFACE_EN_SUPPLIER", roles.drop(3), 3, "chữ của loại nhà cung cấp") },
        )
        val gates = registration.options(Field.GATE)
        val gate = firstGate(4)
        registration.choose(Field.GATE, gate)
        assertEquals(gate, registration.value(Field.GATE), "Bước 4: chọn được 1 cổng")
        val cameras = CameraListSpec.completeManagementList(assertOk(CameraApiClient(tokenOf()).use { it.list() }, 4, "API camera"))
            ?: blocked(4, "API camera chưa trả đủ danh sách để biết các cổng của trại")
        assertEquals(emptySet<String>(), faceCameras(4).mapNotNull { it.zone }.toSet() - gates.toSet(), "Bước 4: cổng có camera FaceID còn thiếu trong dropdown")
        val zones = cameras.mapNotNull { it.zone }.toSet()
        if (!zones.containsAll(gates)) block("Bước 4 cần dev xác nhận nguồn danh sách cổng: có cổng không phải khu vực của camera nào")
        finishWithBlockers()
    }

    @Test
    @Tag("TCFACE_024") @Tag("NegativeCase")
    @DisplayName("TCFACE_024 Chụp khi không có mặt: khung đỏ, báo lỗi, chụp lại được; ảnh đạt: khung xanh, Retake")
    fun TCFACE_024() {
        requirePeople()
        val camera = captureCamera()
        openModule()
        openRegistration()
        assertTrue(capture.waitForLiveVideo(OPEN_LIMIT), "Bước 1: khối chụp phát luồng trực tiếp")
        assertTrue(capture.showsCamera(camera), "Bước 1: luồng của camera chụp")
        confirm(2, "camera-empty", listOf("Không để ai trước camera chụp, giữ trống thêm 20 giây"))
        capture.press(FaceCapturePage.Button.CAPTURE)
        assertTrue(face.waitUntil(CAPTURE_RESULT) { capture.label()?.paint?.background?.isRed == true }, "Bước 2: có nhãn lỗi nền đỏ")
        val error = capture.label()
        assertNotNull(error, "Bước 2: nhãn lỗi còn hiện")
        val captureButton = capture.button(FaceCapturePage.Button.CAPTURE)
        assertAll(
            { assertTrue(capture.frameBorder()?.isRed == true, "Bước 2: khung viền đỏ") },
            { assertTrue(error.atBottomCenter, "Bước 2: nhãn ở giữa cạnh dưới khung") },
            { assertTrue(error.rounded, "Bước 2: nhãn bo tròn") },
            { assertDevText("SF_TCFACE_EN_CAPTURE_ERROR", listOf(error.text), 2, "lỗi không có khuôn mặt hợp lệ") },
            { assertEquals(true, captureButton?.enabled, "Bước 3: Capture Face bấm được") },
            { assertColor(BLUE, captureButton?.paint?.background, "Bước 3: nền Capture Face") },
            { assertRegisterLocked(3) },
        )
        captureFace(4)
        val done = capture.label()
        val box = capture.faceBox()
        val retake = capture.button(FaceCapturePage.Button.RETAKE)
        assertNotNull(done, "Bước 4: có nhãn đã chụp")
        assertNotNull(box, "Bước 4: có khung chữ nhật quanh khuôn mặt")
        assertNotNull(retake, "Bước 5: nút đổi thành Retake")
        assertAll(
            { assertTrue(capture.showsPhoto(), "Bước 4: khung hiện ảnh vừa chụp") },
            { assertDevText("SF_TCFACE_EN_CAPTURED", listOf(done.text), 4, "nhãn đã chụp có dấu ✓") },
            { assertTrue(done.atBottomCenter, "Bước 4: nhãn ở cuối khung") },
            { assertColor(GOOD_FACE, capture.frameBorder(), "Bước 5: viền khung") },
            { assertColor(GOOD_FACE, box.border, "Bước 5: viền khung quanh mặt") },
            { assertTrue(box.background.a in OVERLAY_ALPHA, "Bước 5: nền khung quanh mặt mờ 0.2") },
            { assertColor(GOOD_FACE, done.paint.background, "Bước 5: nền nhãn") },
            { assertColor(WHITE, done.paint.color, "Bước 5: chữ nhãn") },
            { assertColor(PLAIN_TEXT, retake.paint.background, "Bước 5: nền Retake") },
            { assertTrue(retake.hasIcon, "Bước 5: Retake có icon camera") },
        )
        capture.press(FaceCapturePage.Button.RETAKE)
        assertTrue(face.waitUntil { capture.button(FaceCapturePage.Button.CAPTURE) != null }, "Bước 6: nút về Capture Face")
        assertTrue(capture.waitForLiveVideo(OPEN_LIMIT), "Bước 6: khung về xem trực tiếp")
        assertFalse(capture.showsPhoto(), "Bước 6: ảnh bị bỏ")
        assertRegisterLocked(6)
        finishWithBlockers()
    }

    @Test
    @Tag("TCFACE_025") @Tag("NegativeCase")
    @DisplayName("TCFACE_025 Thiếu Full Name, ngày sai thứ tự thì không lưu, báo tại ô, giữ dữ liệu và ảnh; để trống cổng vẫn hợp lệ")
    fun TCFACE_025() {
        requireCreation(people = true)
        val name = "$FULL_NAME $code"
        val before = requireUnused(name)
        openModule()
        openRegistration()
        val nameless = Entry("", EMPLOYEE)
        fillForm(nameless, 2)
        captureFace(2)
        assertEquals(true, registration.submit()?.enabled, "Bước 2: Register FaceID bấm được")
        assertRefused(nameless, Field.FULL_NAME, "SF_TCFACE_EN_NAME_REQUIRED", before, 3)
        assertTrue(registration.border(Field.FULL_NAME).isRed, "Bước 3: ô Full Name viền đỏ")

        val wrongDates = Entry(name, EMPLOYEE, from = WRONG_FROM, to = WRONG_TO)
        fillForm(wrongDates, 4)
        assertRefused(wrongDates, Field.VALID_TO, "SF_TCFACE_EN_DATE_ORDER", before, 4)
        assertNull(registration.error(Field.GATE), "Bước 4: cổng để trống không báo lỗi")

        val past = today.minusMonths(1).withDayOfMonth(1)
        registration.type(Field.VALID_FROM, displayDate(past))
        if (registration.usesBrowserDate(Field.VALID_FROM)) {
            assertEquals(past.toString(), registration.value(Field.VALID_FROM), "Bước 5: chọn được ngày quá khứ")
            block("Bước 5 cần xem tay: ô ngày của trình duyệt hiện ngày theo ngôn ngữ máy, không đọc được dd/mm/yyyy từ trang")
        } else {
            assertEquals(displayDate(past), registration.value(Field.VALID_FROM), "Bước 5: ngày quá khứ hiện dd/mm/yyyy")
        }
        assertEquals(0, profileRows(6).count { it.holds(name) }, "Bước 6: API không có hồ sơ $name")
        finishWithBlockers()
    }

    /** Bấm Register FaceID: báo lỗi tại [field], giữ ảnh và dữ liệu [kept], không lưu thêm hồ sơ nào so với [before]. */
    private fun assertRefused(kept: Entry, field: Field, textKey: String, before: Int, step: Int) {
        val name = kept.fullName.ifEmpty { "hồ sơ không có Full Name, tạo lúc ${DAY_TIME.format(LocalDateTime.now(TimeText.VN_ZONE))}" }
        mayCreate(listOf(name))
        registration.pressSubmit()
        assertTrue(face.waitUntil { registration.error(field) != null }, "Bước $step: ô ${field.en} báo lỗi tại ô")
        val shown = registration.error(field)?.text.orEmpty()
        assertAll(
            { assertDevText(textKey, listOf(shown), step, "chữ lỗi ô ${field.en}") },
            { assertNotSaved(name, before, step) },
            { assertNotNull(capture.button(FaceCapturePage.Button.RETAKE), "Bước $step: ảnh giữ nguyên") },
            { assertForm(kept, step) },
        )
    }

    @Test
    @Tag("TCFACE_026") @Tag("E2ECase")
    @DisplayName("TCFACE_026 Đăng ký thủ công, để trống ô không bắt buộc: hồ sơ Active, User ID tự sinh, Registered Users tăng 1")
    fun TCFACE_026() {
        requireCreation(people = true)
        val name = "$FULL_NAME $code"
        requireUnused(name)
        openModule()
        val before = registeredUsers(1)
        openRegistration()
        val blank = formValues()
        val entry = Entry(name, DRIVER, firstGate(2), FROM, FAR_DATE)
        fillForm(entry, 2)
        listOf(Field.PHONE, Field.DEPARTMENT, Field.DESCRIPTION).forEach { assertEquals("", registration.value(it), "Bước 2: ${it.en} để trống") }
        captureFace(3)
        val submit = registration.submit()
        assertColor(REGISTER_COLOR, submit?.paint?.background, "Bước 3: nền Register FaceID")
        assertEquals(true, submit?.enabled, "Bước 3: Register FaceID bấm được")
        val since = Instant.now()
        val missing = registerNew(name, 4)
        assertEquals(emptyList<String>(), missing, "Bước 4: thông báo đăng ký thành công còn thiếu trên trang")
        assertEquals(blank, formValues(), "Bước 4: form về như lúc mở")
        assertNull(capture.button(FaceCapturePage.Button.RETAKE), "Bước 4: ảnh vừa dùng đã bỏ")
        assertTrue(face.waitUntil(OPEN_LIMIT) { face.boxValues()[Box.REGISTERED] == before + 1 }, "Bước 5: Registered Users tăng 1, không cần F5")
        openSubTab(SubTab.PROFILES, 6)
        val row = findNamed(name, 6)
        val expected = mapOf(
            Column.ROLE to DRIVER, Column.GATE to entry.gate, Column.VALID_FROM to displayDate(FROM),
            Column.VALID_TO to displayDate(FAR_DATE), Column.STATUS to FaceProfilesPage.ACTIVE,
        )
        assertEquals(expected, expected.mapValues { row.text(it.key) }, "Bước 6: dòng $name")
        val userId = generatedId(row, 6)
        assertUpdated(row, since, 6)
        assertSaved(name, entry.fields() + (ProfileField.USER_ID to userId), 7)
        finishWithBlockers()
    }

    private fun formValues(): Map<Field, String> = Field.entries.associateWith(registration::value)

    private fun registeredUsers(step: Int): Int = boxes(step)[Box.REGISTERED] ?: blocked(step, "box Registered Users vừa tải lại")

    private fun Entry.fields(): Map<ProfileField, String?> = mapOf(
        ProfileField.FULL_NAME to fullName, ProfileField.ROLE to role, ProfileField.GATE to gate, ProfileField.VALID_FROM to from?.let(::displayDate),
        ProfileField.VALID_TO to to?.let(::displayDate), ProfileField.STATUS to FaceProfilesPage.ACTIVE,
    )

    @Test
    @Tag("TCFACE_027") @Tag("EdgeCase")
    @DisplayName("TCFACE_027 Form không có ô User ID, 2 hồ sơ liên tiếp có mã tự sinh khác nhau; để trống 2 ngày thì không hết hạn, hiện —")
    fun TCFACE_027() {
        requireCreation(people = true)
        val names = listOf("TC Auto 1 $code", "TC Auto 2 $code")
        requireUnused(*names.toTypedArray())
        openModule()
        openRegistration()
        assertTrue(registration.labels().isNotEmpty(), "Bước 2: khối ${FaceRegistrationPage.TITLE} có các ô")
        assertFalse(registration.hasUserIdField(), "Bước 2: không có ô nhập User ID")
        val gate = firstGate(3)
        names.forEachIndexed { index, name ->
            // Hồ sơ 1 nhập và chụp ở bước 3; bước 4 bấm lưu rồi lặp lại với hồ sơ 2.
            val step = 3 + index
            fillForm(Entry(name, VISITOR, gate), step)
            captureFace(step)
            assertEquals(true, registration.submit()?.enabled, "Bước $step: Register FaceID bấm được")
            registerNew(name, 4)
        }
        openSubTab(SubTab.PROFILES, 5)
        val rows = findNamed(code, names, 5)
        val ids = rows.map { generatedId(it, 5) }
        assertEquals(names.size, ids.distinct().size, "Bước 5: 2 User ID khác nhau")
        rows.forEach { row ->
            val shown = listOf(Column.VALID_FROM, Column.VALID_TO, Column.STATUS).map(row::text)
            assertEquals(listOf(DASH, DASH, FaceProfilesPage.ACTIVE), shown, "Bước 5: 2 cột ngày, trạng thái của ${row.text(Column.FULL_NAME)}")
        }
        rows.zip(ids).forEach { (row, id) ->
            assertSaved(row.text(Column.FULL_NAME), mapOf(ProfileField.USER_ID to id, ProfileField.VALID_FROM to null, ProfileField.VALID_TO to null), 6)
        }
        finishWithBlockers()
    }

    private fun generatedId(row: Profile, step: Int): String = row.text(Column.USER_ID).also {
        assertTrue(it.isNotEmpty() && it != DASH, "Bước $step: hồ sơ ${row.text(Column.FULL_NAME)} có User ID do hệ thống sinh")
    }

    @Test
    @Tag("TCFACE_028") @Tag("NegativeCase")
    @DisplayName("TCFACE_028 Tải lên ảnh mờ, tối, đeo kính râm, nghiêng, che mặt đều bị chặn lưu và nêu lý do; ảnh đạt thì đăng ký được")
    fun TCFACE_028() {
        requireCreation(people = false)
        val photos = approvedPhotos(BAD_PHOTOS + GOOD_PHOTO)
        val name = "TC Anh $code"
        val before = requireUnused(name)
        openModule()
        openRegistration()
        fillForm(Entry(name, EMPLOYEE), 1)
        assertRegisterLocked(1)
        assertTrue(capture.acceptsUpload(), "Bước 2: khối chụp có cách tải ảnh lên")
        val reasons = photos.dropLast(1).map { photo -> refusalOf(photo, 2).also { assertRegisterLocked(2) } }
        assertEquals(BAD_PHOTOS.size, reasons.distinct().size, "Bước 2: mỗi loại ảnh có lý do riêng, đang là $reasons")
        assertDevText("SF_TCFACE_EN_PHOTO_REJECTED", reasons, 2, "lý do từ chối: mờ, thiếu sáng, đeo kính, góc mặt, che mặt")
        assertNotSaved(name, before, 3)
        assertRegisterLocked(3)

        capture.upload(photos.last())
        assertTrue(face.waitUntil(CAPTURE_RESULT) { registration.submit()?.enabled == true }, "Bước 4: ảnh đạt, Register FaceID bấm được")
        assertNull(capture.problem(), "Bước 4: không còn lý do từ chối")
        registerNew(name, 4)
        openSubTab(SubTab.PROFILES, 5)
        val row = findNamed(name, 5)
        assertAll(
            { assertEquals(FaceProfilesPage.ACTIVE, row.text(Column.STATUS), "Bước 5: trạng thái $name") },
            { assertTrue(face.waitUntil { profiles.hasFaceImage(row) }, "Bước 5: cột FACE IMAGE có ảnh") },
        )
        finishWithBlockers()
    }

    /** Lý do web từ chối [photo]. Mỗi ảnh một lý do nên chữ còn giống ảnh trước nghĩa là web chưa xét ảnh này. */
    private fun refusalOf(photo: Path, step: Int): String {
        val previous = capture.problem()
        var reason: String? = null
        capture.upload(photo)
        face.waitUntil(CAPTURE_RESULT) { reason = capture.problem(); reason != null && reason != previous }
        return reason?.takeIf { it != previous } ?: fail("Bước $step: web chưa từ chối ${photo.fileName} với lý do riêng")
    }

    /** Dev tạm dừng dịch vụ FaceID ở môi trường QA dành riêng; test không tự dừng hay bật dịch vụ. */
    @Test
    @Tag("TCFACE_029") @Tag("RecoveryCase")
    @DisplayName("TCFACE_029 Dịch vụ FaceID lỗi: banner đỏ, giữ form và ảnh; chạy lại thì đăng ký được đúng 1 hồ sơ")
    fun TCFACE_029() {
        requireCreation(people = true)
        if (!EnvConfig.boolean("SF_TCFACE_SERVICE_DEDICATED", false)) blocked(1, "cần dịch vụ FaceID của môi trường QA dành riêng (SF_TCFACE_SERVICE_DEDICATED=true)")
        val name = "TC Error $code"
        requireUnused(name)
        openModule()
        openRegistration()
        val entry = Entry(name, EMPLOYEE, firstGate(1))
        fillForm(entry, 1)
        captureFace(1)
        assertEquals(true, registration.submit()?.enabled, "Bước 1: Register FaceID bấm được")
        assertNull(registration.banner(), "Bước 1: chưa có banner lỗi")
        var stopped = true
        onTeardown("dịch vụ FaceID chạy lại") { if (stopped) resumeService(0, "faceid-service-restored") }
        confirm(2, "faceid-service-stopped", listOf("Dev tạm dừng dịch vụ FaceID của môi trường QA dành riêng"))
        mayCreate(listOf(name))
        registration.pressSubmit()
        assertTrue(face.waitUntil(ERROR_LIMIT) { registration.banner() != null }, "Bước 2: có banner lỗi")
        val banner = registration.banner()
        assertNotNull(banner, "Bước 2: banner còn hiện")
        assertAll(
            { assertDevText("SF_TCFACE_EN_SERVICE_ERROR", banner.lines, 2, "chữ banner lỗi hệ thống") },
            { assertTrue(below(registration.bannerBox(), registration.titleBox()), "Bước 2: banner dưới tiêu đề khối") },
            { assertTrue(below(registration.box(Field.FULL_NAME), registration.bannerBox()), "Bước 2: banner trên các ô nhập") },
        )
        assertForm(entry, 3)
        assertNotNull(capture.button(FaceCapturePage.Button.RETAKE), "Bước 3: ảnh giữ nguyên")
        resumeService(4, "faceid-service-resumed")
        stopped = false
        assertEquals(0, profileRows(4).count { it.holds(name) }, "Bước 2: lần bấm khi dịch vụ dừng không lưu hồ sơ")
        registerNew(name, 4)
        assertTrue(face.waitUntil { registration.banner() == null }, "Bước 4: banner không còn")
        openSubTab(SubTab.PROFILES, 5)
        assertEquals(FaceProfilesPage.ACTIVE, findNamed(name, 5).text(Column.STATUS), "Bước 5: trạng thái $name")
        finishWithBlockers()
    }

    private fun resumeService(step: Int, label: String) {
        confirm(step, label, listOf("Dev bật lại dịch vụ FaceID, tạo tệp confirmed khi dịch vụ đã sẵn sàng"))
    }

    @Test
    @Tag("TCFACE_030") @Tag("SecurityPermissionCase")
    @DisplayName("TCFACE_030 Operator đăng ký thủ công được, không sửa được hồ sơ đã có, API sửa trả 403")
    fun TCFACE_030() {
        requireCreation(people = true)
        requireDefaultOperator()
        val old = "TC Goc $code"
        val own = "TC Operator $code"
        val changed = "TC Sua $code"
        requireUnused(old, own, changed)
        openModule()
        openRegistration()
        register(Entry(old, EMPLOYEE, firstGate(1)), 1)
        navBar.logout()

        openModule(Role.OPERATOR)
        openRegistration()
        val entry = Entry(own, EMPLOYEE, firstGate(2))
        register(entry, 2, Role.OPERATOR)
        assertSaved(own, entry.fields(), 2, Role.OPERATOR)
        openSubTab(SubTab.PROFILES, 3)
        val row = findNamed(old, 3)
        assertCannotEdit(row, 3)
        renameCall(row.text(Column.USER_ID), changed, 4)?.let { assertForbidden(it, 4, "API sửa hồ sơ") }
        val rows = profileRows(5, Role.OPERATOR)
        assertEquals(listOf(1, 0), listOf(old, changed).map { name -> rows.count { it.holds(name) } }, "Bước 5: hồ sơ $old giữ Full Name cũ")
        finishWithBlockers()
    }

    private fun register(entry: Entry, step: Int, role: Role = Role.SYSTEM_ADMIN) {
        fillForm(entry, step)
        captureFace(step)
        registerNew(entry.fullName, step, role)
    }

    private companion object {
        const val DRIVER = "Driver"
        const val VISITOR = "Visitor"
        const val FULL_NAME = "Nguyễn Văn An"
        const val GOOD_FACE = "#00C950"
        /** Cùng thứ tự với lý do trong SF_TCFACE_EN_PHOTO_REJECTED. */
        val BAD_PHOTOS = listOf("anh_mo", "anh_toi", "anh_kinh_ram", "anh_nghieng", "anh_che_mat")
        const val GOOD_PHOTO = "anh_dat"
        const val CAPTURE_RESULT = 15_000L
        const val ERROR_LIMIT = 30_000L
        /** 0.2 trên thang 0–255, sai số 2. */
        val OVERLAY_ALPHA = 49..53
        val ACTIVE_TAB = listOf("#DBEAFE", "#1447E6")
        val IDLE_TAB = listOf("#F3F4F6", PLAIN_TEXT)
        val FROM: LocalDate = LocalDate.of(2026, 1, 1)
        val WRONG_FROM: LocalDate = LocalDate.of(2026, 11, 4)
        val WRONG_TO: LocalDate = LocalDate.of(2026, 11, 1)
    }
}
