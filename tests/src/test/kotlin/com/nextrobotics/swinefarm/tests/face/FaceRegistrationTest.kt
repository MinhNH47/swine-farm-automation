package com.nextrobotics.swinefarm.tests.face

import com.nextrobotics.swinefarm.api.client.CameraApiClient
import com.nextrobotics.swinefarm.api.spec.CameraListSpec
import com.nextrobotics.swinefarm.api.spec.FaceSpec.ProfileField
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.pages.face.FaceAccessPage.Box
import com.nextrobotics.swinefarm.pages.face.FaceCapturePage
import com.nextrobotics.swinefarm.pages.face.FaceProfilesPage
import com.nextrobotics.swinefarm.pages.face.FaceProfilesPage.Column
import com.nextrobotics.swinefarm.pages.face.FaceRegistrationPage
import com.nextrobotics.swinefarm.pages.face.FaceRegistrationPage.Answer
import com.nextrobotics.swinefarm.pages.face.FaceRegistrationPage.Field
import com.nextrobotics.swinefarm.pages.face.FaceRegistrationPage.SubTab
import com.nextrobotics.swinefarm.tests.support.below
import com.nextrobotics.swinefarm.tests.support.leftOf
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import java.time.Instant
import java.time.LocalDate

/** Tab con Manual Registration: bố cục, kiểm ảnh, kiểm ô, đăng ký, ghi đè, lỗi hệ thống và quyền Operator. */
@Tag("TCFACE")
class FaceRegistrationTest : FaceRecordSupport() {

    @Test
    @Tag("TCFACE_022") @Tag("HappyCase")
    @DisplayName("TCFACE_022 Bố cục Manual Registration EN: 3 tab con, đủ ô, không dấu *, khối chụp, Register FaceID mờ")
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
    @DisplayName("TCFACE_025 Thiếu Full Name, thiếu cổng, ngày sai thứ tự thì không lưu, báo tại ô, giữ dữ liệu và ảnh")
    fun TCFACE_025() {
        requireRecordRun(people = true)
        val userId = "TCF$code"
        requireUnused(userId)
        openModule()
        openRegistration()
        val gate = firstGate(2)
        val nameless = Entry(userId, "", EMPLOYEE, gate)
        fillForm(nameless, 2)
        captureFace(2)
        assertEquals(true, registration.submit()?.enabled, "Bước 2: Register FaceID bấm được")
        assertRefused(nameless, Field.FULL_NAME, "SF_TCFACE_EN_NAME_REQUIRED", 3)
        assertTrue(registration.border(Field.FULL_NAME).isRed, "Bước 3: ô Full Name viền đỏ")

        registration.type(Field.FULL_NAME, FULL_NAME)
        if (registration.clearChoice(Field.GATE)) {
            assertEquals("", registration.value(Field.GATE).takeIf { it in registration.options(Field.GATE) }.orEmpty(), "Bước 4: đã bỏ chọn cổng")
            assertRefused(null, Field.GATE, "SF_TCFACE_EN_GATE_REQUIRED", 4)
            assertEquals(listOf(userId, FULL_NAME), listOf(registration.value(Field.USER_ID), registration.value(Field.FULL_NAME)), "Bước 4: các ô khác giữ nguyên")
        } else {
            block("Bước 4 không bỏ chọn được cổng: dropdown không có dòng gợi ý")
        }

        val wrongDates = Entry(userId, FULL_NAME, EMPLOYEE, gate, WRONG_FROM, WRONG_TO)
        fillForm(wrongDates, 5)
        assertRefused(wrongDates, Field.VALID_TO, "SF_TCFACE_EN_DATE_ORDER", 5)
        val past = today.minusMonths(1).withDayOfMonth(1)
        registration.type(Field.VALID_FROM, displayDate(past))
        if (registration.usesBrowserDate(Field.VALID_FROM)) {
            assertEquals(past.toString(), registration.value(Field.VALID_FROM), "Bước 6: chọn được ngày quá khứ")
            block("Bước 6 cần xem tay: ô ngày của trình duyệt hiện ngày theo ngôn ngữ máy, không đọc được dd/mm/yyyy từ trang")
        } else {
            assertEquals(displayDate(past), registration.value(Field.VALID_FROM), "Bước 6: ngày quá khứ hiện dd/mm/yyyy")
        }
        assertEquals(0, profileRows(7).count { it.holds(userId) }, "Bước 7: API không có hồ sơ $userId")
        finishWithBlockers()
    }

    /** Bấm Register FaceID: báo lỗi tại [field], không lưu, giữ ảnh và dữ liệu [kept]. */
    private fun assertRefused(kept: Entry?, field: Field, textKey: String, step: Int) {
        registration.pressSubmit()
        assertTrue(face.waitUntil { registration.error(field) != null }, "Bước $step: ô ${field.en} báo lỗi tại ô")
        val shown = registration.error(field)?.text.orEmpty()
        assertAll(
            { assertDevText(textKey, listOf(shown), step, "chữ lỗi ô ${field.en}") },
            { assertNotNull(capture.button(FaceCapturePage.Button.RETAKE), "Bước $step: ảnh giữ nguyên") },
            { if (kept != null) assertForm(kept, step) },
            { assertEquals(0, profileRows(step).count { it.holds("TCF$code") }, "Bước $step: không lưu hồ sơ") },
        )
    }

    @Test
    @Tag("TCFACE_026") @Tag("E2ECase")
    @DisplayName("TCFACE_026 Đăng ký thủ công, để trống ô không bắt buộc: hồ sơ Active, Registered Users tăng 1")
    fun TCFACE_026() {
        requireRecordRun(people = true)
        val userId = "TCF$code"
        requireUnused(userId)
        openModule()
        val before = registeredUsers(1)
        openRegistration()
        val entry = Entry(userId, "$FULL_NAME $code", DRIVER, firstGate(2), FROM, FAR_DATE)
        fillForm(entry, 2)
        listOf(Field.PHONE, Field.DEPARTMENT, Field.DESCRIPTION).forEach { assertEquals("", registration.value(it), "Bước 2: ${it.en} để trống") }
        captureFace(3)
        val submit = registration.submit()
        assertColor(REGISTER_COLOR, submit?.paint?.background, "Bước 3: nền Register FaceID")
        assertEquals(true, submit?.enabled, "Bước 3: Register FaceID bấm được")
        val since = Instant.now()
        val missing = registerNew(userId, 4)
        assertEquals(emptyList<String>(), missing, "Bước 4: thông báo đăng ký thành công còn thiếu trên trang")
        assertTrue(face.waitUntil { registration.value(Field.USER_ID).isEmpty() && registration.value(Field.FULL_NAME).isEmpty() }, "Bước 4: form về trống")
        assertTrue(face.waitUntil(OPEN_LIMIT) { face.boxValues()[Box.REGISTERED] == before + 1 }, "Bước 5: Registered Users tăng 1, không cần F5")
        openSubTab(SubTab.PROFILES, 6)
        val row = findProfile(userId, 6)
        val expected = mapOf(
            Column.USER_ID to userId, Column.FULL_NAME to entry.fullName, Column.ROLE to DRIVER, Column.GATE to entry.gate,
            Column.VALID_FROM to displayDate(FROM), Column.VALID_TO to displayDate(FAR_DATE), Column.STATUS to FaceProfilesPage.ACTIVE,
        )
        assertEquals(expected, expected.mapValues { row.text(it.key) }, "Bước 6: dòng $userId")
        assertUpdated(row, since, 6)
        assertSaved(userId, entry.fields(), 7)
        finishWithBlockers()
    }

    private fun registeredUsers(step: Int): Int = boxes(step)[Box.REGISTERED] ?: blocked(step, "box Registered Users vừa tải lại")

    private fun Entry.fields(): Map<ProfileField, String?> = mapOf(
        ProfileField.FULL_NAME to fullName, ProfileField.ROLE to role, ProfileField.GATE to gate, ProfileField.VALID_FROM to from?.let(::displayDate),
        ProfileField.VALID_TO to to?.let(::displayDate), ProfileField.STATUS to FaceProfilesPage.ACTIVE,
    )

    @Test
    @Tag("TCFACE_027") @Tag("EdgeCase")
    @DisplayName("TCFACE_027 Để trống User ID thì hệ thống tự sinh mã; để trống 2 ngày thì không hết hạn, ngày hiện —")
    fun TCFACE_027() {
        requireRecordRun(people = true)
        val name = "TC Auto $code"
        requireUnused(name)
        openModule()
        openRegistration()
        assertEquals(FaceRegistrationPage.USER_ID_HINT, registration.placeholder(Field.USER_ID), "Bước 2: placeholder User ID")
        val entry = Entry("", name, VISITOR, firstGate(3))
        fillForm(entry, 3)
        captureFace(3)
        assertEquals(true, registration.submit()?.enabled, "Bước 3: Register FaceID bấm được")
        registerNew(name, 4)
        openSubTab(SubTab.PROFILES, 5)
        profiles.search(name)
        assertTrue(face.waitUntil { profiles.rows().map { it.text(Column.FULL_NAME) } == listOf(name) }, "Bước 5: tìm $name còn đúng 1 dòng")
        val row = profiles.rows().single()
        val userId = row.text(Column.USER_ID)
        assertAll(
            { assertTrue(userId.isNotEmpty() && userId != DASH, "Bước 5: User ID do hệ thống sinh") },
            { assertEquals(listOf(DASH, DASH), listOf(row.text(Column.VALID_FROM), row.text(Column.VALID_TO)), "Bước 5: 2 cột ngày") },
            { assertEquals(FaceProfilesPage.ACTIVE, row.text(Column.STATUS), "Bước 5: trạng thái") },
        )
        assertSaved(userId, entry.fields() + (ProfileField.USER_ID to userId), 6)
        finishWithBlockers()
    }

    @Test
    @Tag("TCFACE_028") @Tag("NegativeCase")
    @DisplayName("TCFACE_028 Trùng User ID hiện hộp ghi đè: No giữ form, Yes cập nhật hồ sơ cũ; cùng mặt khác mã không hỏi")
    fun TCFACE_028() {
        requireRecordRun(people = true)
        val userId = "TCF$code"
        val otherId = "TCG$code"
        requireUnused(userId, otherId)
        openModule()
        openRegistration()
        val gate = firstGate(1)
        // Testcases không nêu ngày hiệu lực nên cả 3 lần đều để trống.
        val old = Entry(userId, "$FULL_NAME $code", DRIVER, gate)
        register(old, 1)
        val created = updatedAt(userId, 1)

        val changed = Entry(userId, "Nguyễn Văn Bình $code", EMPLOYEE, gate)
        fillForm(changed, 1)
        captureFace(1)
        openOverwrite(2)
        assertOverwrite(old, 2)
        assertSaved(userId, old.fields(), 2)
        registration.press(Answer.NO)
        assertTrue(face.waitUntil { !dialog.isOpen() }, "Bước 3: hộp đóng")
        assertForm(changed, 3)
        assertNotNull(capture.button(FaceCapturePage.Button.RETAKE), "Bước 3: ảnh giữ nguyên")
        assertSaved(userId, old.fields(), 3)
        openOverwrite(4)
        val since = Instant.now()
        registration.press(Answer.YES)
        assertTrue(face.waitUntil(SAVE_LIMIT) { !dialog.isOpen() }, "Bước 4: hộp đóng")
        assertTrue(face.waitUntil(SAVE_LIMIT) { profileRows(4).any { it.holds(changed.fullName) } }, "Bước 4: lưu thành công")

        openSubTab(SubTab.PROFILES, 5)
        val row = findProfile(userId, 5)
        assertEquals(listOf(changed.fullName, EMPLOYEE), listOf(row.text(Column.FULL_NAME), row.text(Column.ROLE)), "Bước 5: dòng $userId")
        assertUpdated(row, since, 5)
        assertTrue(row.text(Column.UPDATED) != created, "Bước 5: LAST UPDATED đã đổi")
        openSubTab(SubTab.MANUAL, 6)
        // Data input của lần 3 chỉ ghi User ID; các ô bắt buộc còn lại lấy như lần 2.
        val sameFace = Entry(otherId, changed.fullName, EMPLOYEE, gate)
        register(sameFace, 6)
        assertSaved(userId, changed.fields(), 7)
        assertSaved(otherId, sameFace.fields(), 7)
        finishWithBlockers()
    }

    private fun register(entry: Entry, step: Int) {
        fillForm(entry, step)
        captureFace(step)
        registerNew(entry.userId, step)
        assertTrue(face.waitUntil { registration.value(Field.USER_ID).isEmpty() }, "Bước $step: form về trống sau khi lưu")
    }

    private fun updatedAt(userId: String, step: Int): String {
        openSubTab(SubTab.PROFILES, step)
        return findProfile(userId, step).text(Column.UPDATED).also { openSubTab(SubTab.MANUAL, step) }
    }

    private fun openOverwrite(step: Int) {
        registration.pressSubmit()
        assertTrue(dialog.waitForOpen(), "Bước $step: hộp ghi đè mở")
    }

    private fun assertOverwrite(old: Entry, step: Int) {
        val texts = devTexts("SF_TCFACE_EN_OVERWRITE", step, "tiêu đề và câu mô tả hộp ghi đè")
        if (texts != null && texts.size != 2) blocked(step, "SF_TCFACE_EN_OVERWRITE cần tiêu đề|câu mô tả")
        val lines = dialog.content()
        val shown = registration.overwrite(texts?.last())
        val no = registration.answer(Answer.NO)
        val yes = registration.answer(Answer.YES)
        assertNotNull(no, "Bước $step: có nút No")
        assertNotNull(yes, "Bước $step: có nút Yes")
        assertAll(
            { assertTrue("${old.fullName} (${old.userId})" in lines, "Bước $step: dòng họ tên và mã của hồ sơ cũ") },
            { assertTrue(shown.titleBold, "Bước $step: tiêu đề đậm") },
            { assertTrue(lines.none { '%' in it }, "Bước $step: không có tỉ lệ khớp") },
            { assertFalse(shown.hasIcon || shown.hasInput, "Bước $step: không có icon, ô gõ mã") },
            { if (texts != null) {
                assertEquals(texts.first(), shown.title, "Bước $step: tiêu đề hộp")
                assertColor("#717182", shown.descriptionColor, "Bước $step: câu mô tả")
            } },
            { assertColor("#0A0A0A", no.paint.color, "Bước $step: chữ nút No") },
            { assertTrue(no.paint.border.a > 0, "Bước $step: nút No có viền") },
            { assertColor("#030213", yes.paint.background, "Bước $step: nền nút Yes") },
            { assertColor(WHITE, yes.paint.color, "Bước $step: chữ nút Yes") },
        )
    }

    /** Dev tạm dừng dịch vụ FaceID ở môi trường QA dành riêng; test không tự dừng hay bật dịch vụ. */
    @Test
    @Tag("TCFACE_029") @Tag("RecoveryCase")
    @DisplayName("TCFACE_029 Dịch vụ FaceID lỗi: banner đỏ, giữ form và ảnh; chạy lại thì đăng ký được đúng 1 hồ sơ")
    fun TCFACE_029() {
        requireRecordRun(people = true)
        if (!EnvConfig.boolean("SF_TCFACE_SERVICE_DEDICATED", false)) blocked(1, "cần dịch vụ FaceID của môi trường QA dành riêng (SF_TCFACE_SERVICE_DEDICATED=true)")
        val userId = "TCE$code"
        requireUnused(userId)
        openModule()
        openRegistration()
        val entry = Entry(userId, "TC Error $code", EMPLOYEE, firstGate(1))
        fillForm(entry, 1)
        captureFace(1)
        assertEquals(true, registration.submit()?.enabled, "Bước 1: Register FaceID bấm được")
        var stopped = true
        onTeardown("dịch vụ FaceID chạy lại") { if (stopped) resumeService(0, "faceid-service-restored") }
        confirm(2, "faceid-service-stopped", listOf("Dev tạm dừng dịch vụ FaceID của môi trường QA dành riêng"))
        registration.pressSubmit()
        assertTrue(face.waitUntil(ERROR_LIMIT) { registration.banner() != null }, "Bước 2: có banner lỗi")
        val banner = registration.banner()
        assertNotNull(banner, "Bước 2: banner còn hiện")
        assertAll(
            { assertDevText("SF_TCFACE_EN_SERVICE_ERROR", banner.lines, 2, "chữ banner lỗi hệ thống") },
            { assertTrue(below(registration.bannerBox(), registration.titleBox()), "Bước 2: banner dưới tiêu đề khối") },
            { assertTrue(below(registration.box(Field.USER_ID), registration.bannerBox()), "Bước 2: banner trên các ô nhập") },
        )
        assertForm(entry, 3)
        assertNotNull(capture.button(FaceCapturePage.Button.RETAKE), "Bước 3: ảnh giữ nguyên")
        resumeService(4, "faceid-service-resumed")
        stopped = false
        assertEquals(0, profileRows(4).count { it.holds(userId) }, "Bước 2: lần bấm khi dịch vụ dừng không lưu hồ sơ")
        registerNew(userId, 4)
        assertTrue(face.waitUntil { registration.banner() == null }, "Bước 4: banner không còn")
        openSubTab(SubTab.PROFILES, 5)
        assertEquals(FaceProfilesPage.ACTIVE, findProfile(userId, 5).text(Column.STATUS), "Bước 5: trạng thái $userId")
        finishWithBlockers()
    }

    private fun resumeService(step: Int, label: String) {
        confirm(step, label, listOf("Dev bật lại dịch vụ FaceID, tạo tệp confirmed khi dịch vụ đã sẵn sàng"))
    }

    @Test
    @Tag("TCFACE_030") @Tag("SecurityPermissionCase")
    @DisplayName("TCFACE_030 Operator đăng ký thủ công được, không ghi đè được hồ sơ trùng User ID")
    fun TCFACE_030() {
        requireRecordRun(people = true)
        requireDefaultOperator()
        val userId = "TCF$code"
        val operatorId = "TCO$code"
        requireUnused(userId, operatorId)
        openModule()
        openRegistration()
        val old = Entry(userId, "$FULL_NAME $code", EMPLOYEE, firstGate(1))
        register(old, 1)
        navBar.logout()

        openModule(Role.OPERATOR)
        openRegistration()
        val own = Entry(operatorId, "TC Operator $code", EMPLOYEE, firstGate(2))
        fillForm(own, 2)
        captureFace(2)
        registerNew(operatorId, 2, Role.OPERATOR)
        assertSaved(operatorId, own.fields(), 2, Role.OPERATOR)
        assertTrue(face.waitUntil { registration.value(Field.USER_ID).isEmpty() }, "Bước 2: form về trống sau khi lưu")
        val changed = Entry(userId, "TC Overwrite $code", EMPLOYEE, firstGate(3))
        fillForm(changed, 3)
        captureFace(3)
        openOverwrite(3)
        val yes = registration.answer(Answer.YES)
        assertNotNull(yes, "Bước 4: nút Yes hiện")
        val writes = writesDuring { registration.press(Answer.YES) }
        assertAll(
            { assertTrue(yes.dimmed && !yes.enabled, "Bước 4: Yes mờ, không bấm được") },
            { assertEquals(emptyList<String>(), writes, "Bước 4: bấm Yes không gửi request ghi") },
        )
        registration.press(Answer.NO)
        assertTrue(face.waitUntil { !dialog.isOpen() }, "Bước 5: No đóng hộp")
        openSubTab(SubTab.PROFILES, 5)
        assertEquals(old.fullName, findProfile(userId, 5).text(Column.FULL_NAME), "Bước 5: $userId giữ Full Name cũ")
        devCall("SF_TCFACE_API_OVERWRITE", 6, mapOf("userId" to userId, "fullName" to changed.fullName))?.let { assertForbidden(it, 6, "API ghi đè hồ sơ") }
        val saved = profileRows(7, Role.OPERATOR).singleOrNull { it.holds(userId) }
        assertNotNull(saved, "Bước 7: API có đúng một hồ sơ $userId")
        assertTrue(saved.holds(old.fullName) && !saved.holds(changed.fullName), "Bước 7: $userId giữ Full Name cũ")
        finishWithBlockers()
    }

    private companion object {
        const val DRIVER = "Driver"
        const val VISITOR = "Visitor"
        const val FULL_NAME = "Nguyễn Văn An"
        const val GOOD_FACE = "#00C950"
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
