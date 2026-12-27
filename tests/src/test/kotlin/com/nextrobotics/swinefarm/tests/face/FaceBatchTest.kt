package com.nextrobotics.swinefarm.tests.face

import com.nextrobotics.swinefarm.api.spec.FaceSpec.ProfileField
import com.nextrobotics.swinefarm.core.base.BasePage.DownloadedFile
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.pages.common.BatchUploadPage.PreviewRow
import com.nextrobotics.swinefarm.pages.face.FaceAccessPage.Box
import com.nextrobotics.swinefarm.pages.face.FaceBatchPage
import com.nextrobotics.swinefarm.pages.face.FaceBatchPage.Action
import com.nextrobotics.swinefarm.pages.face.FaceBatchPage.Template
import com.nextrobotics.swinefarm.pages.face.FaceProfilesPage
import com.nextrobotics.swinefarm.pages.face.FaceProfilesPage.Column
import com.nextrobotics.swinefarm.pages.face.FaceRegistrationPage.SubTab
import com.nextrobotics.swinefarm.tests.support.SampleFiles
import com.nextrobotics.swinefarm.tests.support.TableFile
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import org.junit.jupiter.api.function.Executable
import java.nio.file.Path

/** Tab con Batch Upload: bố cục, file mẫu, chọn file, kiểm tra, đăng ký hàng loạt và quyền Operator. */
@Tag("TCFACE")
class FaceBatchTest : FaceRecordSupport() {

    @Test
    @Tag("TCFACE_031") @Tag("HappyCase")
    @DisplayName("TCFACE_031 Bố cục Batch Upload EN: 6 chip, khối tải lên, 4 nút, khối file mẫu, bảng dòng mẫu 9 cột không có userId")
    fun TCFACE_031() {
        openModule()
        openRegistration(SubTab.BATCH)
        val chips = batch.chips(FaceBatchPage.CHIPS)
        assertChips(batch, FaceBatchPage.CHIPS, 2)
        assertAll(chips.map { chip -> Executable { assertPaint(STEP_CHIP, chip.paint, "Bước 2: chip ${chip.text}") } })
        waitForQuietNetwork(face)
        clearNetwork()
        FaceBatchPage.CHIPS.forEach(batch::pressChip)
        assertEquals(emptyList<String>(), apiCallsWithin().map { "${it.method} ${it.path}" }, "Bước 2: bấm chip không gọi API")
        assertFalse(dialog.isOpen() || batch.hasPreview(), "Bước 2: bấm chip không có tác dụng")

        val (borderStyle, borderColor) = batch.dropZoneBorder()
        val zone = batch.dropZoneLines().joinToString(" ")
        val text = face.shownText()
        assertAll(
            { assertEquals(emptyList<String>(), FaceBatchPage.TEXTS.filterNot(batch::shows), "Bước 3: tiêu đề, phụ đề còn thiếu") },
            { assertEquals("dashed", borderStyle, "Bước 3: kiểu viền vùng kéo thả") },
            { assertColor("#D1D5DC", borderColor, "Bước 3: viền vùng kéo thả") },
            { assertEquals(emptyList<String>(), FaceBatchPage.DROP_ZONE.filterNot { it in zone }, "Bước 3: chữ vùng kéo thả còn thiếu") },
            { assertEquals(FaceBatchPage.FILE_LABELS, batch.fieldLabels(), "Bước 3: 2 ô file, không có dấu *") },
            { assertEquals(emptyList<String>(), FaceBatchPage.NAMING_RULE.filterNot { it in text }, "Bước 3: khung quy tắc còn thiếu") },
            { assertDevShown("SF_TCFACE_EN_NAMING_RULE", 3, "câu trong khung quy tắc") },
            { assertNoUserId(text, 3) },
            { assertFalse(FARM.containsMatchIn(text), "Bước 3: không có ô Farm") },
        )
        val actions = Action.entries.associateWith { batch.action(it) }
        assertEquals(emptySet<Action>(), actions.filterValues { it == null }.keys, "Bước 4: nút còn thiếu")
        assertAll(
            { assertColor(BLUE, actions[Action.VALIDATE]?.paint?.background, "Bước 4: nền Validate File") },
            { assertColor(REGISTER_COLOR, actions[Action.UPLOAD]?.paint?.background, "Bước 4: nền Upload") },
            { assertTrue(batch.hasFingerprint(Action.UPLOAD), "Bước 4: Upload có icon vân tay") },
            { assertDevText("SF_TCFACE_EN_ERROR_REPORT", listOfNotNull(actions[Action.ERROR_REPORT]?.text), 4, "chữ nút tải báo cáo lỗi") },
            { listOf(Action.ERROR_REPORT, Action.CLEAR).forEach { assertTrue((actions[it]?.paint?.border?.a ?: 0) > 0, "Bước 4: nút ${it.name} có viền") } },
            { listOf(Action.VALIDATE, Action.UPLOAD, Action.ERROR_REPORT).forEach { assertDisabled(it, 4) } },
        )
        assertAll(
            { assertEquals(emptyList<String>(), FaceBatchPage.TEMPLATE_TEXTS.filterNot(batch::shows), "Bước 5: tiêu đề, phụ đề còn thiếu") },
            { Template.entries.forEach { assertTrue(batch.templateLines(it).any { line -> it.fileName in line }, "Bước 5: thẻ ghi ${it.fileName}") } },
            { assertTrue(FaceBatchPage.ZIP_NOTE in text, "Bước 5: khung hướng dẫn nén ảnh") },
            { assertEquals(FaceBatchPage.REQUIRED_COLUMNS, batch.columnsUnder(FaceBatchPage.REQUIRED_TITLE), "Bước 6: cột cần có") },
            { assertEquals(FaceBatchPage.OPTIONAL_COLUMNS, batch.columnsUnder(FaceBatchPage.OPTIONAL_TITLE), "Bước 6: cột không cần") },
            { assertTrue(FaceBatchPage.REMOVED_COLUMNS.none { it in text }, "Bước 6: không có userId, address, idNumber") },
            { assertTrue(batch.shows(FaceBatchPage.EXAMPLE_TITLE), "Bước 7: tiêu đề bảng dòng mẫu") },
        )
        // Trang có thể viết hoa tiêu đề bằng CSS nên tên cột trên trang so không phân biệt hoa thường; tên trong file so đúng chữ.
        assertTrue(sameColumns(batch.exampleHeaders()), "Bước 7: cột của bảng dòng mẫu, đang là ${batch.exampleHeaders()}")
        assertTemplate(listOf(FaceBatchPage.COLUMNS) + batch.exampleRows(), 7, "bảng dòng mẫu")
        finishWithBlockers()
    }

    private fun assertDisabled(action: Action, step: Int) {
        val state = batch.action(action)
        assertNotNull(state, "Bước $step: nút ${action.name} hiện")
        assertFalse(state.enabled, "Bước $step: nút ${action.name} không bấm được")
        assertTrue(state.dimmed, "Bước $step: nút ${action.name} mờ")
    }

    private fun sameColumns(headers: List<String>): Boolean = headers.map(String::lowercase) == FaceBatchPage.COLUMNS.map(String::lowercase)

    private fun assertNoUserId(text: String, step: Int) = assertFalse(USER_ID.containsMatchIn(text), "Bước $step: không nhắc tới User ID")

    /** 9 cột đúng thứ tự, 3 dòng mẫu có đủ ô cần có, ngày dd/mm/yyyy. */
    private fun assertTemplate(rows: List<List<String>>, step: Int, what: String) {
        assertEquals(FaceBatchPage.COLUMNS, rows.firstOrNull(), "Bước $step: cột của $what")
        val data = rows.drop(1).map { row -> FaceBatchPage.COLUMNS.zip(row).toMap() }
        val dates = data.flatMap { row -> listOf("validFrom", "validTo").mapNotNull(row::get) }.filter { it.isNotEmpty() && it != DASH }
        assertAll(
            { assertEquals(FaceBatchPage.EXAMPLE_ROWS, data.size, "Bước $step: số dòng mẫu của $what") },
            { assertTrue(data.all { row -> FaceBatchPage.REQUIRED_COLUMNS.none { row[it].isNullOrEmpty() } }, "Bước $step: dòng mẫu của $what có đủ ô cần có") },
            { assertTrue(dates.isNotEmpty() && dates.all { it.matches(DATE_TEXT) }, "Bước $step: ngày của $what dạng dd/mm/yyyy, đang là $dates") },
        )
    }

    @Test
    @Tag("TCFACE_032") @Tag("HappyCase")
    @DisplayName("TCFACE_032 File mẫu CSV, Excel có 9 cột cùng thứ tự bảng dòng mẫu, không có userId, 3 dòng, ngày dd/mm/yyyy")
    fun TCFACE_032() {
        openModule()
        openRegistration(SubTab.BATCH)
        assertTrue(batch.shows(FaceBatchPage.TEMPLATE_TITLE), "Bước 1: khối file mẫu hiện")
        val csv = template(Template.CSV, 2)
        val csvRows = SampleFiles.parseCsv(csv.text())
        assertFalse('\uFFFD' in csv.text(), "Bước 3: file CSV mã UTF-8")
        assertTemplate(csvRows, 3, "file CSV")
        assertTrue(sameColumns(batch.exampleHeaders()), "Bước 3: bảng dòng mẫu có cùng cột, cùng thứ tự với file")
        val excelRows = TableFile.rows(template(Template.EXCEL, 4))
        assertNotNull(excelRows, "Bước 5: đọc được file Excel")
        assertTemplate(excelRows, 5, "file Excel")
        // Ô trống cuối dòng không được ghi trong xlsx nên so sau khi bỏ phần trống ở cuối.
        assertEquals(csvRows.map { it.dropLastWhile(String::isEmpty) }, excelRows.map { it.dropLastWhile(String::isEmpty) }, "Bước 5: file Excel cùng dữ liệu với file CSV")
    }

    private fun template(template: Template, step: Int): DownloadedFile {
        val file = batch.downloadTemplate(template, DOWNLOAD_LIMIT).singleOrNull()
        assertNotNull(file, "Bước $step: tải về đúng một file")
        assertEquals(template.fileName, file.name, "Bước $step: tên file mẫu")
        return file
    }

    /** Test không bấm Upload nên ảnh trong ZIP là ảnh một màu, không phải khuôn mặt. */
    @Test
    @Tag("TCFACE_033") @Tag("NegativeCase")
    @DisplayName("TCFACE_033 Không nhận PDF, ZIP 501 MB, file 501 dòng; đủ 2 file thì Validate File bấm được; Clear Upload xóa cả 2")
    fun TCFACE_033() {
        qaOrigin()
        val image = SampleFiles.image(files, "EMP001.jpg", "jpg", 640, 480).toFile().readBytes()
        val images = mapOf(SAMPLE_IMAGE to image)
        fun table(name: String, count: Int) = SampleFiles.csv(files, name, listOf(FaceBatchPage.COLUMNS) +
            (1..count).map { listOf("TC Dong $it $code", EMPLOYEE, "", SAMPLE_IMAGE, "", "", "", "", "") })
        val pdf = SampleFiles.pdf(files, "users.pdf")
        val large = SampleFiles.largeZip(files, "face_images_501MB.zip", images, LARGE_ZIP_MB)
        val zip = SampleFiles.zip(files, "face_images.zip", images)
        openModule()
        openRegistration(SubTab.BATCH)
        batch.drop(pdf, "application/pdf")
        assertDevShown("SF_TCFACE_EN_WRONG_FORMAT", 2, "lỗi sai định dạng")
        assertNotTaken("users.pdf", 2)
        batch.attach(large)
        assertDevShown("SF_TCFACE_EN_TOO_LARGE", 3, "lỗi quá dung lượng")
        assertNotTaken("face_images_501MB.zip", 3)
        batch.attach(table("users_faceid.csv", 1))
        assertTrue(batch.waitForFile("users_faceid.csv"), "Bước 4: ô CSV hiện tên file")
        assertDisabled(Action.VALIDATE, 4)
        batch.attach(zip)
        assertTrue(batch.waitForFile("face_images.zip"), "Bước 5: ô ZIP hiện tên file")
        assertAll(listOf("users_faceid.csv", "face_images.zip").flatMap { name ->
            listOf(
                Executable { assertPaint(FILE_ACCEPTED, batch.fileFrame(name), "Bước 5: ô $name") },
                Executable { assertTrue(batch.fileFrameHasIcon(name), "Bước 5: ô $name có icon file") },
            )
        })
        assertTrue(face.waitUntil { batch.action(Action.VALIDATE)?.enabled == true }, "Bước 5: Validate File bấm được")
        assertTooManyRows(table("users_501.csv", MAX_ROWS + 1), 6)
        batch.press(Action.CLEAR)
        assertTrue(face.waitUntil { listOf("users_501.csv", "face_images.zip").none(batch::holdsFile) }, "Bước 7: 2 file không còn")
        assertDisabled(Action.VALIDATE, 7)
        finishWithBlockers()
    }

    private fun assertNotTaken(name: String, step: Int) =
        assertFalse(face.waitUntil(NO_OPEN_WINDOW) { batch.holdsFile(name) }, "Bước $step: không nhận $name")

    /** Validate [table] quá 500 dòng: chờ web kiểm xong rồi mới kết luận Upload không bấm được và không có hồ sơ nào. */
    private fun assertTooManyRows(table: Path, step: Int) {
        batch.attach(table)
        assertTrue(batch.waitForFile(table.fileName.toString()), "Bước $step: ô CSV đổi sang ${table.fileName}")
        assertTrue(face.waitUntil { batch.action(Action.VALIDATE)?.enabled == true }, "Bước $step: Validate File bấm được")
        settle(batch::hasPreview) { batch.press(Action.VALIDATE) }
        assertTrue(face.waitUntil(VALIDATE_LIMIT) { allAnswered("/api/faceid/") }, "Bước $step: web kiểm xong trong 30 giây")
        assertDevShown("SF_TCFACE_EN_TOO_MANY_ROWS", step, "lỗi vượt 500 dòng")
        assertFalse(batch.action(Action.UPLOAD)?.enabled == true, "Bước $step: Upload không bấm được")
        assertEquals(0, runProfiles(step).size, "Bước $step: không hồ sơ nào của lần chạy $code được nhập")
    }

    @Test
    @Tag("TCFACE_034") @Tag("NegativeCase")
    @DisplayName("TCFACE_034 Kiểm tra file 10 dòng: 7 Ready, 3 lỗi thiếu họ tên, sai ngày, ảnh không đạt; chưa lưu hồ sơ nào")
    fun TCFACE_034() {
        qaOrigin()
        val people = approvedImages("person", 9)
        val badPhoto = approvedPhotos(listOf(BAD_PHOTO)).single()
        openModule()
        openRegistration()
        val gate = firstGate(1)
        val rows = validRows(people, gate) + BatchRow("B8", people[7], gate, named = false) +
            BatchRow("B9", people[8], gate, to = today.minusDays(1)) + BatchRow("B10", badPhoto, gate)
        openSubTab(SubTab.BATCH, 1)
        attachBatch(code, rows, 2)
        validate(2)
        val banner = batch.errorBanner()
        assertNotNull(banner, "Bước 3: có banner lỗi")
        assertAll(
            { assertColor("#FEF2F2", banner.paint.background, "Bước 3: nền banner") },
            { assertColor("#9F0712", banner.paint.color, "Bước 3: chữ banner") },
            { assertTrue(banner.hasIcon, "Bước 3: banner có icon") },
            { assertTrue(banner.lines.any { "3/10" in it.replace(" ", "") }, "Bước 3: banner ghi 3/10") },
            { assertDevText("SF_TCFACE_EN_ERROR_BANNER", banner.lines, 3, "chữ banner") },
        )
        assertResultBoxes(4)
        assertNoUserId(face.shownText(), 4)
        assertEquals(PREVIEW_COLUMNS, batch.previewHeaders().size, "Bước 5: số cột bảng xem trước")
        assertDevText("SF_TCFACE_EN_PREVIEW_HEADERS", batch.previewHeaders(), 5, "9 cột bảng xem trước")
        assertPreview(rows, 6)
        assertEquals(0, runProfiles(7).size, "Bước 7: chưa lưu hồ sơ nào của lần chạy $code")
        finishWithBlockers()
    }

    /** 7 dòng hợp lệ B1–B7 của TCFACE_034, 035, mỗi dòng một người trong [people]. */
    private fun validRows(people: List<Path>, gate: String): List<BatchRow> = (1..VALID_ROWS).map { BatchRow("B$it", people[it - 1], gate) }

    /** Các box: tổng, hợp lệ, lỗi, rồi tới từng loại lỗi. */
    private fun assertResultBoxes(step: Int) {
        val labels = devTexts("SF_TCFACE_EN_RESULT_BOXES", step, "nhãn box: tổng|hợp lệ|lỗi|các loại lỗi") ?: return
        if (labels.size <= TOTAL_BOXES) blocked(step, "SF_TCFACE_EN_RESULT_BOXES cần 3 box tổng và ít nhất 1 box loại lỗi")
        val values = labels.map(batch::resultBox)
        assertAll(
            { assertEquals(listOf(10, 7, 3), values.take(TOTAL_BOXES), "Bước $step: tổng, hợp lệ, lỗi") },
            { assertEquals(3, values.drop(TOTAL_BOXES).sumOf { it ?: 0 }, "Bước $step: các box loại lỗi cộng lại, đang là $values") },
            { assertFalse(null in values, "Bước $step: đủ box $labels") },
        )
    }

    private fun assertPreview(rows: List<BatchRow>, step: Int) {
        val shown = batch.previewRows()
        // Ô họ tên trống có thể hiện "—".
        assertEquals(rows.map { it.fullName }, shown.map { row -> row.cells[NAME_CELL].takeUnless { it == DASH }.orEmpty() }, "Bước $step: 10 dòng theo thứ tự file")
        val numbers = shown.map { it.cells[ROW_CELL].toIntOrNull() }
        assertTrue(numbers.zipWithNext().all { (a, b) -> a != null && b == a + 1 }, "Bước $step: số dòng tăng dần, đang là $numbers")
        val (ready, wrong) = shown.withIndex().partition { it.index < VALID_ROWS }
        assertAll(
            { ready.forEach { (index, row) ->
                assertEquals(listOf(READY, DASH), listOf(row.cells[STATUS_CELL], row.cells[ERROR_CELL]), "Bước $step: nhãn, lỗi dòng ${index + 1}")
                assertPaint(GREEN_TAG.take(2), batch.previewLabel(index, READY), "Bước $step: nhãn dòng ${index + 1}")
            } },
            { wrong.forEach { (index, row) ->
                assertTrue(isRejected(row), "Bước $step: dòng ${index + 1} có nhãn lỗi và nội dung lỗi")
                assertPaint(RED_TAG.take(2), batch.previewLabel(index, row.cells[STATUS_CELL]), "Bước $step: nhãn dòng ${index + 1}")
                assertColor("#E7000B", row.errorColor, "Bước $step: chữ lỗi dòng ${index + 1}")
            } },
            { assertReasons("SF_TCFACE_EN_ROW_ERRORS", "thiếu họ tên|sai ngày hiệu lực|ảnh không đạt", wrong.map { it.value.cells[ERROR_CELL] }, step) },
        )
    }

    private fun isRejected(row: PreviewRow): Boolean = row.cells[STATUS_CELL] != READY && row.cells[ERROR_CELL].let { it.isNotEmpty() && it != DASH }

    /** Mỗi lỗi trong [errors] một nội dung riêng, có chữ của dev; ảnh không đạt còn ghi thêm lý do nên chỉ cần chứa. */
    private fun assertReasons(key: String, what: String, errors: List<String>, step: Int) {
        assertEquals(errors.size, errors.distinct().size, "Bước $step: mỗi loại lỗi một nội dung, đang là $errors")
        val texts = devTexts(key, step, what) ?: return
        assertEquals(texts.size, errors.size, "Bước $step: số lỗi theo $key")
        assertEquals(emptyList<String>(), texts.zip(errors).filterNot { (text, error) -> text in error }.map { it.first }, "Bước $step: nội dung lỗi còn thiếu, đang là $errors")
    }

    @Test
    @Tag("TCFACE_035") @Tag("E2ECase")
    @DisplayName("TCFACE_035 Upload đăng ký 7 dòng Ready, xem lỗi 3 dòng còn lại trên trang, nộp lại phần đã sửa thì đăng ký thêm 3")
    fun TCFACE_035() {
        requireCreation(people = false)
        // 10 hồ sơ dùng 10 người khác nhau.
        val people = approvedImages("person", 10)
        val badPhoto = approvedPhotos(listOf(BAD_PHOTO)).single()
        openModule()
        val before = boxes(1)[Box.REGISTERED] ?: blocked(1, "box Registered Users vừa tải lại")
        openRegistration()
        val gate = firstGate(1)
        val valid = validRows(people, gate)
        val wrong = listOf(BatchRow("B8", null, gate), BatchRow("B9", people[8], gate, to = today.minusDays(1)), BatchRow("B10", badPhoto, gate))
        requireUnused(*(valid + wrong).map { it.fullName }.toTypedArray())
        openSubTab(SubTab.BATCH, 1)
        attachBatch(code, valid + wrong, 2)
        validate(2)
        assertEquals(valid.map { it.fullName }, readyNames(), "Bước 2: 7 dòng Ready")
        val rejected = rejectedRows()
        assertEquals(wrong.map { it.fullName }, rejected.map { it[1] }, "Bước 2: 3 dòng lỗi")
        // Dòng lỗi cũng ghi tên trước, vì web có thể đăng ký nhầm.
        mayCreate(wrong.map { it.fullName })
        upload(valid, before + valid.size, 3)
        val saved = profileRows(3)
        assertEquals(emptyList<String>(), wrong.map { it.fullName }.filter { name -> saved.any { it.holds(name) } }, "Bước 3: dòng lỗi không được đăng ký")
        assertEquals(rejected, rejectedRows(), "Bước 4: 3 dòng lỗi còn hiện số dòng và nội dung lỗi")
        assertReasons("SF_TCFACE_EN_UPLOAD_ERRORS", "ảnh không có trong ZIP|sai ngày hiệu lực|ảnh không đạt", rejected.map { it.last() }, 4)

        batch.press(Action.CLEAR)
        assertTrue(face.waitUntil { !batch.hasPreview() }, "Bước 5: Clear Upload xóa kết quả kiểm tra")
        val fixed = (8..10).map { BatchRow("B$it", people[it - 1], gate) }
        attachBatch("fix_$code", fixed, 5)
        validate(5)
        assertEquals(fixed.map { it.fullName }, readyNames(), "Bước 5: 3 dòng Ready")
        upload(fixed, before + valid.size + fixed.size, 5)
        assertRegistered(valid + fixed, 6)
        finishWithBlockers()
    }

    /** Số dòng, họ tên, nội dung lỗi của các dòng lỗi đang hiện. */
    private fun rejectedRows(): List<List<String>> =
        batch.previewRows().filter(::isRejected).map { row -> listOf(ROW_CELL, NAME_CELL, ERROR_CELL).map(row.cells::get) }

    /** Bấm Upload, chờ đủ hồ sơ; mỗi tên đúng một hồ sơ. */
    private fun upload(rows: List<BatchRow>, registered: Int?, step: Int, role: Role = Role.SYSTEM_ADMIN) {
        assertTrue(face.waitUntil { batch.action(Action.UPLOAD)?.enabled == true }, "Bước $step: Upload bấm được")
        val names = rows.map { it.fullName }
        mayCreate(names)
        batch.press(Action.UPLOAD)
        waitSaved(names, step, role)
        if (registered != null) assertTrue(face.waitUntil(OPEN_LIMIT) { face.boxValues()[Box.REGISTERED] == registered }, "Bước $step: Registered Users thành $registered")
    }

    /** Bước [step] xem danh sách, bước sau đó xem API: đúng các hồ sơ của [rows], Active, User ID tự sinh không trùng. */
    private fun assertRegistered(rows: List<BatchRow>, step: Int, role: Role = Role.SYSTEM_ADMIN) {
        openSubTab(SubTab.PROFILES, step)
        val listed = findNamed(code, rows.map { it.fullName }, step)
        assertTrue(listed.all { it.text(Column.STATUS) == FaceProfilesPage.ACTIVE }, "Bước $step: các hồ sơ đều Active")
        val ids = listed.associate { it.text(Column.FULL_NAME) to generatedId(it, step) }
        assertEquals(rows.size, ids.values.distinct().size, "Bước $step: User ID không trùng nhau")
        assertSaved(rows.associate { it.fullName to savedFields(it) + (ProfileField.USER_ID to ids[it.fullName]) }, step + 1, role)
    }

    @Test
    @Tag("TCFACE_036") @Tag("SecurityPermissionCase")
    @DisplayName("TCFACE_036 Operator tải mẫu, kiểm tra file và Upload được 2 hồ sơ Active, User ID tự sinh")
    fun TCFACE_036() {
        requireCreation(people = false)
        requireDefaultOperator()
        // Không dùng lại 10 người của TCFACE_035.
        val people = approvedImages("person", 12).drop(10)
        openModule(Role.OPERATOR)
        openRegistration()
        val gate = firstGate(1)
        val rows = people.mapIndexed { index, image -> BatchRow("BO${index + 1}", image, gate) }
        val names = rows.map { it.fullName }
        requireUnused(*names.toTypedArray())
        openSubTab(SubTab.BATCH, 1)
        assertEquals(emptyList<Action>(), Action.entries.filter { batch.action(it) == null }, "Bước 1: nút còn thiếu so với System Admin")
        template(Template.CSV, 2)
        attachBatch("op_$code", rows, 3)
        validate(3)
        assertEquals(names, readyNames(), "Bước 3: 2 dòng Ready")
        clearNetwork()
        upload(rows, registered = null, step = 4, role = Role.OPERATOR)
        assertTrue(apiCalls().none { it.status == 401 || it.status == 403 }, "Bước 4: không có lỗi quyền")
        assertRegistered(rows, 5, Role.OPERATOR)
        finishWithBlockers()
    }

    private companion object {
        const val LARGE_ZIP_MB = 501
        const val MAX_ROWS = 500
        const val VALID_ROWS = 7
        const val TOTAL_BOXES = 3
        const val PREVIEW_COLUMNS = 9
        const val SAMPLE_IMAGE = "face_images/EMP001.jpg"
        /** Ảnh vừa mờ vừa đeo khẩu trang. */
        const val BAD_PHOTO = "anh_mo_khau_trang"
        val USER_ID = Regex("""\buser[\s_-]*id""", RegexOption.IGNORE_CASE)
    }
}
