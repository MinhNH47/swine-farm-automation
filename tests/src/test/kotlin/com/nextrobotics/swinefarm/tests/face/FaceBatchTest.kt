package com.nextrobotics.swinefarm.tests.face

import com.nextrobotics.swinefarm.core.base.BasePage.DownloadedFile
import com.nextrobotics.swinefarm.core.config.Role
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
import kotlin.random.Random

/** Tab con Batch Upload: bố cục, file mẫu, chọn file, kiểm tra, đăng ký hàng loạt và quyền Operator. */
@Tag("TCFACE")
class FaceBatchTest : FaceRecordSupport() {

    @Test
    @Tag("TCFACE_031") @Tag("HappyCase")
    @DisplayName("TCFACE_031 Bố cục Batch Upload EN: 6 chip, khối tải lên, 4 nút, khối file mẫu, bảng dòng mẫu")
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
            { assertEquals(emptyList<String>(), FaceBatchPage.NAMING_RULE.filterNot { it in text }, "Bước 3: quy tắc đặt tên còn thiếu") },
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
            { assertTrue(FaceBatchPage.REMOVED_COLUMNS.none { it in text }, "Bước 6: không có address, idNumber") },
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

    /** 10 cột đúng thứ tự, 3 dòng mẫu, ngày dd/mm/yyyy. */
    private fun assertTemplate(rows: List<List<String>>, step: Int, what: String) {
        assertEquals(FaceBatchPage.COLUMNS, rows.firstOrNull(), "Bước $step: cột của $what")
        val data = rows.drop(1)
        val dates = data.flatMap { row -> listOf("validFrom", "validTo").map { row.getOrElse(FaceBatchPage.COLUMNS.indexOf(it)) { "" } } }.filter { it.isNotEmpty() && it != DASH }
        assertAll(
            { assertEquals(FaceBatchPage.EXAMPLE_IDS, data.map { it.first() }, "Bước $step: 3 dòng của $what") },
            { assertTrue(dates.isNotEmpty() && dates.all { it.matches(DATE_TEXT) }, "Bước $step: ngày của $what dạng dd/mm/yyyy, đang là $dates") },
        )
    }

    @Test
    @Tag("TCFACE_032") @Tag("HappyCase")
    @DisplayName("TCFACE_032 File mẫu CSV, Excel có 10 cột cùng thứ tự bảng dòng mẫu, 3 dòng, ngày dd/mm/yyyy")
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

    /** Test chỉ chọn file, không bấm Validate hay Upload nên ảnh trong ZIP là ảnh một màu, không phải khuôn mặt. */
    @Test
    @Tag("TCFACE_033") @Tag("NegativeCase")
    @DisplayName("TCFACE_033 Không nhận PDF, ZIP 25 MB; đủ 2 file thì Validate File bấm được; Clear Upload xóa cả 2")
    fun TCFACE_033() {
        val image = SampleFiles.image(files, "EMP001.jpg", "jpg", 640, 480).toFile().readBytes()
        val pdf = SampleFiles.pdf(files, "users.pdf")
        val large = SampleFiles.zip(files, "face_images_25MB.zip", mapOf("face_images/EMP001.jpg" to image, "face_images/filler.jpg" to Random(0).nextBytes(LARGE_ZIP)))
        val csv = SampleFiles.csv(files, "users_faceid.csv", listOf(FaceBatchPage.COLUMNS, listOf("EMP001", "TC File", EMPLOYEE, "Gate", "face_images/EMP001.jpg", "", "", "", "", "")))
        val zip = SampleFiles.zip(files, "face_images.zip", mapOf("face_images/EMP001.jpg" to image))
        openModule()
        openRegistration(SubTab.BATCH)
        batch.drop(pdf, "application/pdf")
        assertDevShown("SF_TCFACE_EN_WRONG_FORMAT", 2, "lỗi sai định dạng")
        assertFalse(face.waitUntil(NO_OPEN_WINDOW) { batch.holdsFile("users.pdf") }, "Bước 2: không nhận users.pdf")
        batch.attach(large)
        assertDevShown("SF_TCFACE_EN_TOO_LARGE", 3, "lỗi quá dung lượng")
        assertFalse(face.waitUntil(NO_OPEN_WINDOW) { batch.holdsFile("face_images_25MB.zip") }, "Bước 3: không nhận ZIP 25 MB")
        batch.attach(csv)
        assertTrue(batch.waitForFile("users_faceid.csv"), "Bước 4: ô CSV hiện tên file")
        assertDisabled(Action.VALIDATE, 4)
        batch.attach(zip)
        assertTrue(batch.waitForFile("face_images.zip"), "Bước 5: ô ZIP hiện tên file")
        val names = listOf("users_faceid.csv", "face_images.zip")
        assertAll(names.flatMap { name ->
            listOf(
                Executable { assertPaint(FILE_ACCEPTED, batch.fileFrame(name), "Bước 5: ô $name") },
                Executable { assertTrue(batch.fileFrameHasIcon(name), "Bước 5: ô $name có icon file") },
            )
        })
        assertTrue(face.waitUntil { batch.action(Action.VALIDATE)?.enabled == true }, "Bước 5: Validate File bấm được")
        batch.press(Action.CLEAR)
        assertTrue(face.waitUntil { names.none(batch::holdsFile) }, "Bước 6: 2 file không còn")
        assertDisabled(Action.VALIDATE, 6)
        finishWithBlockers()
    }

    @Test
    @Tag("TCFACE_034") @Tag("NegativeCase")
    @DisplayName("TCFACE_034 Kiểm tra file 6 dòng: 3 Ready, thiếu ảnh, trùng userId, trùng hồ sơ kèm giả mạo; chưa lưu")
    fun TCFACE_034() {
        qaOrigin()
        val duplicate = fixtureProfile()
        val before = savedJson(duplicate, 1)
        openModule()
        val rows = mixedRows(duplicate)
        openSubTab(SubTab.BATCH, 1)
        attachBatch(code, rows, 2)
        validate(2)
        val banner = batch.errorBanner()
        assertNotNull(banner, "Bước 3: có banner lỗi")
        assertAll(
            { assertColor("#FEF2F2", banner.paint.background, "Bước 3: nền banner") },
            { assertColor("#9F0712", banner.paint.color, "Bước 3: chữ banner") },
            { assertTrue(banner.hasIcon, "Bước 3: banner có icon") },
            { assertTrue(banner.lines.any { "3/6" in it.replace(" ", "") }, "Bước 3: banner ghi 3/6") },
            { assertDevText("SF_TCFACE_EN_ERROR_BANNER", banner.lines, 3, "chữ banner") },
        )
        val boxes = devTexts("SF_TCFACE_EN_RESULT_BOXES", 4, "nhãn 6 box: tổng, hợp lệ, lỗi, thiếu ảnh, trùng userId, nghi giả mạo")
        if (boxes != null) assertEquals(listOf(6, 3, 3, 1, 2, 1), boxes.map(batch::resultBox), "Bước 4: số ở 6 box")
        assertDevText("SF_TCFACE_EN_PREVIEW_HEADERS", batch.previewHeaders(), 5, "10 cột bảng xem trước")
        assertPreview(rows, 6)
        val saved = profileRows(7)
        assertEquals(emptyList<String>(), rows.map { it.userId }.distinct().filter { id -> id != duplicate && saved.any { it.holds(id) } }, "Bước 7: chưa lưu hồ sơ nào của file")
        assertSame(before, saved.singleOrNull { it.holds(duplicate) }, "Bước 7: hồ sơ $duplicate không đổi")
        finishWithBlockers()
    }

    private fun assertPreview(rows: List<BatchRow>, step: Int) {
        val shown = batch.previewRows()
        assertEquals(rows.map { it.userId }, shown.map { it.cells[USER_CELL] }, "Bước $step: 6 dòng theo thứ tự file")
        val labels = devTexts("SF_TCFACE_EN_RESULT_LABELS", step, "nhãn lỗi thiếu ảnh, trùng userId, giả mạo")
        if (labels != null && labels.size != 3) blocked(step, "SF_TCFACE_EN_RESULT_LABELS cần 3 nhãn")
        assertAll(
            { shown.take(3).forEachIndexed { index, row ->
                assertEquals(READY, row.cells[STATUS_CELL], "Bước $step: nhãn dòng ${index + 1}")
                assertEquals(DASH, row.cells[ERROR_CELL], "Bước $step: lỗi dòng ${index + 1}")
                assertTrue(row.errorColor.let { it.g > it.r && it.g > it.b }, "Bước $step: chữ lỗi dòng ${index + 1} màu xanh")
                assertTrue(row.background.a > 0 && row.background.g > row.background.r && row.background.r >= PALE, "Bước $step: dòng ${index + 1} nền xanh rất nhạt")
                assertPaint(GREEN_TAG.take(2), batch.previewLabel(index, READY), "Bước $step: nhãn dòng ${index + 1}")
            } },
            { listOf(rows[3].imagePath, rows[4].userId, rows[5].userId).forEachIndexed { index, value ->
                assertTrue(value in shown[index + 3].cells[ERROR_CELL], "Bước $step: lỗi dòng ${index + 4} ghi $value")
            } },
            { shown.drop(3).forEachIndexed { index, row -> assertColor("#E7000B", row.errorColor, "Bước $step: chữ lỗi dòng ${index + 4}") } },
            { labels?.let { (missing, repeated, spoof) ->
                assertPaint(RED_TAG.take(2), batch.previewLabel(3, missing), "Bước $step: nhãn thiếu ảnh dòng 4")
                assertPaint(RED_TAG.take(2), batch.previewLabel(4, repeated), "Bước $step: nhãn trùng userId dòng 5")
                assertPaint(RED_TAG.take(2), batch.previewLabel(5, repeated), "Bước $step: nhãn trùng hồ sơ dòng 6")
                assertPaint(ORANGE_TAG.take(2), batch.previewLabel(5, spoof), "Bước $step: nhãn giả mạo dòng 6")
            } },
        )
    }

    /** 6 dòng của TCFACE_034, 035: 1–3 hợp lệ, 4 thiếu ảnh, 5 lặp mã dòng 1, 6 trùng hồ sơ [duplicate] với ảnh chụp màn hình điện thoại. */
    private fun mixedRows(duplicate: String): List<BatchRow> {
        val people = approvedImages("person", 3)
        val phone = approvedImages("phone", 1).single()
        val valid = (1..4).map { "B$it$code" }
        requireUnused(*valid.toTypedArray())
        openRegistration()
        val gate = firstGate(1)
        return valid.take(3).mapIndexed { index, id -> BatchRow(id, people[index], gate) } +
            BatchRow(valid.last(), null, gate) + BatchRow(valid.first(), people.first(), gate) + BatchRow(duplicate, phone, gate)
    }

    @Test
    @Tag("TCFACE_035") @Tag("E2ECase")
    @DisplayName("TCFACE_035 Upload đăng ký dòng Ready, tải báo cáo 3 dòng lỗi, nộp lại phần đã sửa thì đăng ký thêm 3")
    fun TCFACE_035() {
        qaOrigin()
        val duplicate = fixtureProfile()
        val kept = savedJson(duplicate, 1)
        // 6 hồ sơ dùng 6 người khác nhau, 3 người đầu ở lần nộp thứ nhất.
        val people = approvedImages("person", 6).drop(3)
        requireUnused("B5$code", "B6$code")
        openModule()
        val before = boxes(1)[Box.REGISTERED] ?: blocked(1, "box Registered Users vừa tải lại")
        val rows = mixedRows(duplicate)
        val valid = rows.take(3)
        openSubTab(SubTab.BATCH, 1)
        attachBatch(code, rows, 2)
        validate(2)
        assertEquals(valid.map { it.userId }, readyIds(), "Bước 2: 3 dòng Ready")
        assertEquals(3, batch.previewRows().count { it.cells[STATUS_CELL] != READY }, "Bước 2: 3 dòng lỗi")
        upload(valid, before + 3, 3)
        // Dòng lỗi phải còn hiện để người dùng sửa.
        val left = batch.previewRows().filter { it.cells[STATUS_CELL] != READY && it.cells[ERROR_CELL] != DASH }.map { it.cells[USER_CELL] }
        assertTrue(left.containsAll(rows.drop(3).map { it.userId }), "Bước 3: 3 dòng lỗi vẫn hiện lỗi")
        val saved = profileRows(3)
        assertSame(kept, saved.singleOrNull { it.holds(duplicate) }, "Bước 3: hồ sơ $duplicate không bị ghi đè, không có bản thứ hai")
        assertEquals(0, saved.count { it.holds(rows[3].userId) }, "Bước 3: dòng thiếu ảnh không được đăng ký")
        assertReport(rows.drop(3), 4)

        batch.press(Action.CLEAR)
        assertTrue(face.waitUntil { !batch.hasPreview() }, "Bước 5: Clear Upload xóa kết quả kiểm tra")
        val fixed = people.mapIndexed { index, image -> BatchRow("B${index + 4}$code", image, valid.first().gate) }
        attachBatch("fix_$code", fixed, 5)
        validate(5)
        assertEquals(fixed.map { it.userId }, readyIds(), "Bước 5: 3 dòng Ready")
        upload(fixed, before + 6, 5)

        val all = valid + fixed
        assertListed(all, 6)
        all.forEach { assertSaved(it.userId, savedFields(it), 7) }
        finishWithBlockers()
    }

    /** Bấm Upload, chờ đủ hồ sơ; mỗi mã đúng một hồ sơ. */
    private fun upload(rows: List<BatchRow>, registered: Int?, step: Int, role: Role = Role.SYSTEM_ADMIN) {
        assertTrue(face.waitUntil { batch.action(Action.UPLOAD)?.enabled == true }, "Bước $step: Upload bấm được")
        batch.press(Action.UPLOAD)
        waitSaved(rows.map { it.userId }, step, role)
        if (registered != null) assertTrue(face.waitUntil(OPEN_LIMIT) { face.boxValues()[Box.REGISTERED] == registered }, "Bước $step: Registered Users thành $registered")
    }

    private fun assertReport(rejected: List<BatchRow>, step: Int) {
        val file = batch.downloadErrorReport(DOWNLOAD_LIMIT).singleOrNull()
        assertNotNull(file, "Bước $step: tải về đúng một báo cáo")
        val lines = (TableFile.rows(file) ?: blocked(step, "báo cáo lỗi không phải CSV hoặc XLSX")).drop(1)
        assertEquals(rejected.map { it.userId }, lines.map { line -> rejected.firstOrNull { it.userId in line }?.userId }, "Bước $step: báo cáo chỉ có dòng 4, 5, 6")
        // Nội dung lỗi ghi kèm giá trị sai (FACE-BULK-11), nằm ở ô khác các ô chép lại từ file đã nộp.
        val wrong = rejected.map { if (it.image == null) it.imagePath else it.userId }
        assertAll(rejected.indices.map { index ->
            val input = rejected[index].cells().toSet()
            Executable { assertTrue(lines[index].any { cell -> cell !in input && wrong[index] in cell }, "Bước $step: báo cáo dòng ${index + 4} kèm nội dung lỗi có ${wrong[index]}") }
        })
    }

    private fun assertListed(rows: List<BatchRow>, step: Int) {
        openSubTab(SubTab.PROFILES, step)
        profiles.search(code)
        val expected = rows.map { it.userId }.toSet()
        assertTrue(face.waitUntil { profiles.rows().map { it.text(Column.USER_ID) }.let { it.size == expected.size && it.toSet() == expected } }, "Bước $step: tìm $code có đúng ${expected.size} hồ sơ")
        assertTrue(profiles.rows().all { it.text(Column.STATUS) == FaceProfilesPage.ACTIVE }, "Bước $step: các hồ sơ đều Active")
    }

    @Test
    @Tag("TCFACE_036") @Tag("SecurityPermissionCase")
    @DisplayName("TCFACE_036 Operator tải mẫu, kiểm tra file và Upload được 2 hồ sơ Active")
    fun TCFACE_036() {
        qaOrigin()
        requireDefaultOperator()
        // Không dùng lại 6 người của TCFACE_035.
        val people = approvedImages("person", 8).drop(6)
        val ids = listOf("BO1$code", "BO2$code")
        requireUnused(*ids.toTypedArray())
        openModule(Role.OPERATOR)
        openRegistration()
        val gate = firstGate(1)
        openSubTab(SubTab.BATCH, 1)
        assertEquals(emptyList<Action>(), Action.entries.filter { batch.action(it) == null }, "Bước 1: nút còn thiếu so với System Admin")
        template(Template.CSV, 2)
        val rows = ids.mapIndexed { index, id -> BatchRow(id, people[index], gate) }
        attachBatch("op_$code", rows, 3)
        validate(3)
        assertEquals(ids, readyIds(), "Bước 3: 2 dòng Ready")
        clearNetwork()
        upload(rows, registered = null, step = 4, role = Role.OPERATOR)
        assertTrue(apiCalls().none { it.status == 401 || it.status == 403 }, "Bước 4: không có lỗi quyền")
        assertListed(rows, 5)
        rows.forEach { assertSaved(it.userId, savedFields(it), 6, Role.OPERATOR) }
        finishWithBlockers()
    }

    private companion object {
        const val LARGE_ZIP = 25 * 1024 * 1024
        const val PALE = 200
        val FILE_ACCEPTED = listOf("#F0FDF4", "#008236", "#05DF72")
    }
}
