package com.nextrobotics.swinefarm.tests.vehicle

import com.nextrobotics.swinefarm.api.spec.VehicleWhitelistSpec
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.pages.vehicle.RegisteredVehiclesPage
import com.nextrobotics.swinefarm.pages.vehicle.RegisteredVehiclesPage.Column
import com.nextrobotics.swinefarm.pages.vehicle.VehicleAccessPage
import com.nextrobotics.swinefarm.pages.vehicle.VehicleAccessPage.Tab
import com.nextrobotics.swinefarm.pages.vehicle.VehicleBatchPage
import com.nextrobotics.swinefarm.pages.vehicle.VehicleBatchPage.Action
import com.nextrobotics.swinefarm.pages.vehicle.VehicleRegistrationPage
import com.nextrobotics.swinefarm.pages.vehicle.VehicleRegistrationPage.Field
import com.nextrobotics.swinefarm.pages.vehicle.VehicleRegistrationPage.SubTab
import com.nextrobotics.swinefarm.tests.support.SampleFiles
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

/** Đợt 1c: form đăng ký thủ công, đăng ký hàng loạt và chữ VI. Không TC nào ở đây được lưu xe. */
@Tag("TCVEH")
class VehicleRegistrationTest : VehicleTestSupport() {

    @Test
    @Tag("TCVEH_032") @Tag("HappyCase")
    @DisplayName("TCVEH_032 Bố cục Manual Registration EN: 3 tab con, các ô, dấu *, khối ảnh, khung lưu ý")
    fun TCVEH_032() {
        openModule()
        openRegistration()
        val tabs = registration.subTabs()
        val submit = registration.submit()
        assertNotNull(submit, "Bước 6: có nút Register Vehicle")
        assertAll(
            { assertEquals(SubTab.entries.map { it.en }, tabs.map { it.text }, "Bước 2: 3 tab con") },
            { tabs.forEachIndexed { index, tab ->
                assertColor(if (index == 0) "#DBEAFE" else "#F3F4F6", tab.paint.background, "Bước 2: nền tab ${tab.text}")
                assertColor(if (index == 0) "#1447E6" else "#4A5565", tab.paint.color, "Bước 2: chữ tab ${tab.text}")
            } },
            { assertTrue(registration.showsHeading("VEHICLE INFORMATION"), "Bước 3: tiêu đề khối") },
            { Field.entries.forEach { assertTrue(registration.has(it), "Bước 3: có ô ${it.en}") } },
            { ROWS.forEach { (left, right) -> assertTrue(leftOf(registration.box(left), registration.box(right)), "Bước 3: ${left.en} và ${right.en} cùng hàng") } },
            { assertTrue(ROWS.map { registration.box(it.first) }.zipWithNext().all { (upper, lower) -> below(lower, upper) }, "Bước 3: các hàng đúng thứ tự") },
            { assertTrue(below(registration.box(Field.NOTE), registration.box(Field.VALID_FROM)), "Bước 3: Note ở hàng cuối") },
            { assertDevText("SF_TCVEH_EN_GATE_POLICY", listOf(registration.labelText(Field.GATE), registration.labelText(Field.POLICY)) + registration.options(Field.POLICY), 3, "nhãn cổng, chính sách và 2 lựa chọn chính sách") },
            { assertTrue(vehicle.fieldLabels().none { it in REMOVED_FIELDS }, "Bước 3: không có ô Farm, Linked Flow") },
            { REQUIRED.forEach { assertTrue(registration.labelText(it).endsWith("*"), "Bước 4: ${it.en} có dấu *") } },
            { assertColor("#101828", registration.photoPanel().background, "Bước 5: nền khối ảnh") },
            { PHOTO_TEXTS.forEach { assertTrue(it in registration.photoLines(), "Bước 5: khối ảnh ghi $it") } },
            { assertTrue(leftOf(registration.box(Field.TYPE), registration.photoBox()), "Bước 5: khối ảnh ở bên phải") },
            { assertColor("#EFF6FF", registration.adviceBackground(), "Bước 5: nền khung lưu ý") },
            { assertColor("#1447E6", registration.adviceTitleColor(), "Bước 5: tiêu đề khung lưu ý") },
            { assertTrue(registration.adviceHasShield(), "Bước 5: icon khiên") },
            { assertEquals("Register Vehicle", submit.text, "Bước 6: chữ nút") },
            { assertColor("#00A63E", submit.paint.background, "Bước 6: nền nút") },
            { assertColor(WHITE, submit.paint.color, "Bước 6: chữ nút") },
            { assertTrue(submit.hasIcon, "Bước 6: icon xe") },
        )
        finishWithBlockers()
    }

    /** Bước 4, 5 nhập sẵn Vendor và ngày hợp lệ để lỗi của ô khác không che lỗi biển số. */
    @Test
    @Tag("TCVEH_033") @Tag("NegativeCase")
    @DisplayName("TCVEH_033 License Plate trống, sai định dạng, trùng thì không lưu; 4 biển hợp lệ không báo lỗi")
    fun TCVEH_033() {
        val before = whitelist(1)
        val duplicate = VehicleWhitelistSpec.vehicles(before).firstOrNull()?.plate ?: blocked(1, "cần ít nhất 1 xe đã đăng ký")
        openModule()
        openRegistration()
        assertAll(
            { assertEquals(VehicleRegistrationPage.PLATE_HINT, registration.placeholder(Field.PLATE), "Bước 2: placeholder") },
            { assertEquals("Format: 60C-12345 or 51AB12345", registration.noteUnder(Field.PLATE), "Bước 2: gợi ý dưới ô") },
        )
        fillDates(displayDate(today), displayDate(FAR_DATE))
        submitRejected(3, before)
        val empty = registration.error(Field.PLATE)
        assertNotNull(empty, "Bước 3: báo lỗi tại ô biển số")
        assertDevText("SF_TCVEH_EN_REQUIRED", listOf(empty.text), 3, "chữ báo cần nhập")

        registration.type(Field.VENDOR, VENDOR)
        registration.type(Field.PLATE, INVALID_PLATE)
        submitRejected(4, before)
        assertEquals("Invalid plate format (e.g. 60C-12345).", registration.error(Field.PLATE)?.text, "Bước 4: báo sai định dạng tại ô")

        registration.type(Field.PLATE, duplicate)
        submitRejected(5, before)
        val taken = registration.error(Field.PLATE)
        assertNotNull(taken, "Bước 5: báo trùng biển tại ô")
        assertDevText("SF_TCVEH_EN_DUPLICATE_PLATE", listOf(taken.text), 5, "chữ báo trùng biển")

        VALID_PLATES.forEach { plate ->
            registration.type(Field.PLATE, plate)
            registration.leave(Field.PLATE)
            assertFalse(vehicle.waitUntil(ERROR_WINDOW) { registration.error(Field.PLATE) != null }, "Bước 6: $plate không báo lỗi định dạng")
        }
        finishWithBlockers()
    }

    /** Trình duyệt chỉ hiện thông báo ở ô lỗi đầu tiên, nên bước 3 điền dần từng ô rồi bấm lại. */
    @Test
    @Tag("TCVEH_034") @Tag("NegativeCase")
    @DisplayName("TCVEH_034 Vendor và 2 ô ngày cần nhập, Valid to không sớm hơn Valid from, 6 loại xe")
    fun TCVEH_034() {
        val before = whitelist(1)
        openModule()
        openRegistration()
        assertAll(
            { assertEquals(VehicleRegistrationPage.TYPES_EN, registration.options(Field.TYPE), "Bước 2: 6 loại xe") },
            { assertEquals("Truck", registration.value(Field.TYPE), "Bước 2: mặc định Truck") },
        )
        registration.type(Field.PLATE, "60C-6${runId.takeLast(4)}")
        fun assertRequired(field: Field) {
            submitRejected(3, before)
            assertNotNull(registration.error(field), "Bước 3: ${field.en} báo cần nhập tại ô")
        }
        assertRequired(Field.VENDOR)
        registration.type(Field.VENDOR, VENDOR)
        assertRequired(Field.VALID_FROM)
        registration.type(Field.VALID_FROM, "01/06/2026")
        assertRequired(Field.VALID_TO)
        registration.type(Field.VALID_TO, "31/05/2026")
        submitRejected(4, before)
        val order = registration.error(Field.VALID_TO)
        assertNotNull(order, "Bước 4: Valid to báo lỗi tại ô")
        assertDevText("SF_TCVEH_EN_DATE_ORDER", listOf(order.text), 4, "chữ báo Valid to sớm hơn Valid from")
        assertAll(
            { DATES.forEach { field ->
                assertFalse(registration.usesBrowserDate(field), "Bước 5: ${field.en} không hiện ngày theo ngôn ngữ của máy")
                assertEquals(VehicleRegistrationPage.DATE_HINT, registration.placeholder(field), "Bước 5: placeholder ${field.en}")
            } },
            { assertEquals("01/06/2026", registration.value(Field.VALID_FROM), "Bước 5: ngày hiện dd/mm/yyyy") },
            { OPTIONAL.forEach { assertFalse("*" in registration.labelText(it), "Bước 6: ${it.en} không có dấu *") } },
        )
        finishWithBlockers()
    }

    @Test
    @Tag("TCVEH_036") @Tag("HappyCase")
    @DisplayName("TCVEH_036 Ảnh biển số nhận JPG, PNG và không nhận PDF")
    fun TCVEH_036() {
        openModule()
        openRegistration()
        registration.attachPhoto(SampleFiles.image(files, "plate.jpg", "jpg", 320, 200))
        assertTrue(vehicle.waitUntil { registration.previewSize() == 320 to 200 }, "Bước 2: ảnh plate.jpg hiện trong khối")
        registration.attachPhoto(SampleFiles.image(files, "plate.png", "png", 300, 180))
        assertTrue(vehicle.waitUntil { registration.previewSize() == 300 to 180 }, "Bước 3: ảnh đổi sang plate.png")
        registration.attachPhoto(SampleFiles.pdf(files, "plate.pdf"))
        val changed = vehicle.waitUntil(ERROR_WINDOW) { registration.previewSize() != 300 to 180 }
        assertAll(
            { assertFalse(changed, "Bước 4: giữ ảnh plate.png") },
            { assertTrue(registration.photoLines().none { "plate.pdf" in it }, "Bước 4: không nhận plate.pdf") },
        )
    }

    @Test
    @Tag("TCVEH_038") @Tag("HappyCase")
    @DisplayName("TCVEH_038 Bố cục Batch Upload EN: 6 chip, khối tải lên, 4 nút, file mẫu 10 cột, bảng ví dụ")
    fun TCVEH_038() {
        openModule()
        openRegistration(SubTab.BATCH)
        val chips = batch.chips(VehicleBatchPage.CHIPS_EN)
        val actions = Action.entries.associateWith(batch::action)
        val dropZone = batch.dropZoneLines()
        assertAll(
            { assertEquals(VehicleBatchPage.CHIPS_EN, chips.map { it.text }, "Bước 2: 6 chip") },
            { chips.forEach { chip ->
                assertColor("#EFF6FF", chip.paint.background, "Bước 2: nền chip ${chip.text}")
                assertColor("#BEDBFF", chip.paint.border, "Bước 2: viền chip ${chip.text}")
                assertColor("#1447E6", chip.paint.color, "Bước 2: chữ chip ${chip.text}")
            } },
            { assertTrue(batch.shows("Batch Vehicle Registration"), "Bước 3: tiêu đề khối") },
            { assertEquals("dashed", batch.dropZoneBorder().first, "Bước 3: vùng kéo thả viền đứt") },
            { assertColor("#D1D5DC", batch.dropZoneBorder().second, "Bước 3: viền vùng kéo thả") },
            { assertTrue(dropZone.any { ".csv" in it } && dropZone.any { ".xlsx" in it }, "Bước 3: dòng định dạng có .csv và .xlsx") },
            { assertDevText("SF_TCVEH_EN_DROP_ZONE", dropZone, 3, "chữ vùng kéo thả") },
            { assertEquals(BUTTONS_EN, actions.values.map { it?.text }, "Bước 3: 4 nút") },
            { assertColor(BLUE, actions[Action.VALIDATE]?.paint?.background, "Bước 3: nền Validate File") },
            { assertColor("#00A63E", actions[Action.REGISTER]?.paint?.background, "Bước 3: nền Register Valid Records") },
            { listOf(Action.ERROR_REPORT, Action.CLEAR).forEach { assertTrue(actions[it]?.paint?.border?.let { color -> color.a > 0 } == true, "Bước 3: nút ${it.name} có viền") } },
            { assertTrue(batch.shows("Download CSV Template") && batch.shows(VehicleBatchPage.TEMPLATE_NAME), "Bước 4: thẻ tải mẫu và tên file") },
            { assertColor("#00A63E", batch.templateIconColor(), "Bước 4: icon file") },
            { assertEquals(emptyList<String>(), VehicleBatchPage.COLUMNS.filterNot(batch::shows), "Bước 4: danh sách đủ 10 cột") },
            { assertTrue(batch.exampleHeaders().map(String::uppercase).containsAll(EXAMPLE_COLUMNS), "Bước 5: cột bảng ví dụ") },
            { assertEquals(3, batch.exampleRows().size, "Bước 5: 3 dòng ví dụ") },
            { assertTrue(batch.exampleRows().flatten().let { cells -> cells.any(DATE_TEXT::matches) && cells.none(ISO_DATE::matches) }, "Bước 5: ngày ví dụ dd/mm/yyyy") },
            { assertFalse("Farm" in vehicle.fieldLabels(), "Bước 5: không có ô Farm") },
        )
        finishWithBlockers()
    }

    @Test
    @Tag("TCVEH_039") @Tag("HappyCase")
    @DisplayName("TCVEH_039 File mẫu đủ 10 cột, ngày dd/mm/yyyy; chỉ nhận .csv và .xlsx")
    fun TCVEH_039() {
        openModule()
        openRegistration(SubTab.BATCH)
        val template = batch.downloadTemplate(DOWNLOAD_LIMIT).singleOrNull()
        assertNotNull(template, "Bước 2: tải về đúng một file")
        val rows = SampleFiles.parseCsv(template.text())
        val header = rows.firstOrNull().orEmpty()
        val dates = DATE_COLUMNS.map(header::indexOf)
        assertAll(
            { assertEquals(VehicleBatchPage.TEMPLATE_NAME, template.name, "Bước 2: tên file") },
            { assertEquals(VehicleBatchPage.COLUMNS, header, "Bước 2: đủ 10 cột") },
            { assertTrue(rows.size > 1 && dates.all { it >= 0 } && rows.drop(1).all { row -> dates.all { row[it].matches(DATE_TEXT) } }, "Bước 2: ngày ví dụ dd/mm/yyyy") },
        )
        batch.drop(SampleFiles.pdf(files, "vehicles.pdf"), "application/pdf")
        // Thông báo từ chối có thể nêu tên file, nên chỉ ô file nền xanh mới là đã nhận.
        assertFalse(vehicle.waitUntil(ERROR_WINDOW) { batch.fileFrame("vehicles.pdf")?.background?.matches("#F0FDF4") == true }, "Bước 3: không nhận vehicles.pdf")
        batch.attach(SampleFiles.xlsx(files, "vehicles.xlsx", listOf(VehicleBatchPage.COLUMNS)))
        assertTrue(batch.waitForFile("vehicles.xlsx"), "Bước 4: ô file hiện vehicles.xlsx")
        assertPaint(listOf("#F0FDF4", "#008236", "#05DF72"), batch.fileFrame("vehicles.xlsx"), "Bước 4: ô file")
        batch.attach(SampleFiles.csv(files, "vehicles.csv", listOf(VehicleBatchPage.COLUMNS)))
        assertTrue(batch.waitForFile("vehicles.csv"), "Bước 5: ô file hiện vehicles.csv")
    }

    @Test
    @Tag("TCVEH_050") @Tag("HappyCase")
    @DisplayName("TCVEH_050 Chữ VI của tab Đăng ký phương tiện: form, loại xe, đăng ký hàng loạt, danh sách xe")
    fun TCVEH_050() {
        openModule()
        val document = vehicle.documentIdentity()
        changeLanguage(VI, 1) { vehicle.waitForTitle(VehicleAccessPage.TITLE_VI, OPEN_LIMIT) }
        vehicle.openTab(Tab.REGISTRATION)
        assertTrue(registration.waitForForm(OPEN_LIMIT), "Bước 1: tab Đăng ký phương tiện mở")
        assertAll(
            { assertEquals(document, vehicle.documentIdentity(), "Bước 1: không tải lại trang") },
            { assertEquals(SubTab.entries.map { it.vi }, registration.subTabs().map { it.text }, "Bước 2: 3 tab con") },
            { FORM_FIELDS.forEach { assertEquals(it.vi, registration.labelText(it).trimEnd('*').trim(), "Bước 2: nhãn ${it.vi}") } },
            { assertEquals("Đăng ký phương tiện", registration.submit()?.text, "Bước 2: nút đăng ký") },
            { assertEquals(VehicleRegistrationPage.PLATE_HINT, registration.placeholder(Field.PLATE), "Bước 2: placeholder biển số") },
            { assertEquals(emptyList<String>(), registration.clippedTexts(), "Bước 2: chữ không tràn khỏi ô") },
            { assertEquals(VehicleRegistrationPage.TYPES_VI, registration.options(Field.TYPE), "Bước 3: 6 loại xe") },
            { assertEquals("Xe tải", registration.value(Field.TYPE), "Bước 3: mặc định Xe tải") },
        )
        registration.openSubTab(SubTab.BATCH)
        assertTrue(batch.waitForPanel(OPEN_LIMIT), "Bước 4: tab con Đăng ký hàng loạt mở")
        assertAll(
            { assertEquals(VehicleBatchPage.CHIPS_VI, batch.chips(VehicleBatchPage.CHIPS_VI).map { it.text }, "Bước 4: 6 chip bước") },
            { assertEquals("Tải báo cáo lỗi", batch.action(Action.ERROR_REPORT)?.text, "Bước 4: nút tải báo cáo lỗi") },
            { assertEquals("Xoá file đã tải", batch.action(Action.CLEAR)?.text, "Bước 4: nút xóa file") },
            { assertDevShown("SF_TCVEH_VI_BATCH_TEXTS", 4, "các chữ khác của khối đăng ký hàng loạt") },
        )
        registration.openSubTab(SubTab.VEHICLES)
        assertTrue(fleet.waitForRows(OPEN_LIMIT), "Bước 5: danh sách xe hiện")
        val rows = fleet.rows()
        assertAll(
            { assertEquals("Tìm theo biển số, nhà cung cấp hoặc tài xế...", fleet.searchPlaceholder(), "Bước 5: ô tìm") },
            { assertEquals("Tất cả chính sách", fleet.filterOptions(RegisteredVehiclesPage.Filter.POLICY).firstOrNull(), "Bước 5: lọc chính sách") },
            { assertEquals("Tất cả trạng thái", fleet.filterOptions(RegisteredVehiclesPage.Filter.STATUS).firstOrNull(), "Bước 5: lọc trạng thái") },
            { assertEquals("Xuất", fleet.export()?.text, "Bước 5: nút Xuất") },
            { assertEquals(COLUMNS_VI, fleet.headers(), "Bước 5: 12 cột") },
            { assertTrue(rows.any { it.text(Column.POLICY) == "Danh sách cho phép" }, "Bước 5: chính sách Danh sách cho phép") },
            { devTexts("SF_TCVEH_VI_LIST_LABELS", 5, "nhãn trạng thái và phương thức đăng ký")?.let { labels ->
                assertTrue(rows.all { it.text(Column.STATUS) in labels && it.text(Column.METHOD) in labels }, "Bước 5: nhãn trạng thái, phương thức")
            } },
        )
        changeLanguage(EN, 6) { vehicle.waitForTitle(VehicleAccessPage.TITLE_EN, OPEN_LIMIT) }
        assertEquals(SubTab.entries.map { it.en }, registration.subTabs().map { it.text }, "Bước 6: 3 tab con về tiếng Anh")
        finishWithBlockers()
    }

    private fun fillDates(from: String, to: String) {
        registration.type(Field.VALID_FROM, from)
        registration.type(Field.VALID_TO, to)
    }

    /** Bấm Register Vehicle và kiểm danh sách xe không đổi. Xe lưu nhầm không xóa được nên nêu biển số để báo dev. */
    private fun submitRejected(step: Int, before: ApiResult) {
        writesDuring { registration.pressSubmit() }
        val known = VehicleWhitelistSpec.vehicles(before).map { it.plate to it.id }
        val added = VehicleWhitelistSpec.vehicles(whitelist(step)).map { it.plate to it.id } - known.toSet()
        assertTrue(added.isEmpty(), "Bước $step: không được lưu, web đã đăng ký nhầm xe ${added.map { it.first }}")
    }

    private companion object {
        const val INVALID_PLATE = "6OC-1234"
        const val ERROR_WINDOW = 1_000L
        val VALID_PLATES = listOf("60C-123", "60C-1234", "60C-12345", "51AB12345")
        val ROWS = listOf(
            Field.PLATE to Field.TYPE, Field.VENDOR to Field.DRIVER, Field.PHONE to Field.GATE, Field.VALID_FROM to Field.VALID_TO,
        )
        val REQUIRED = listOf(Field.PLATE, Field.TYPE, Field.VENDOR)
        val OPTIONAL = listOf(Field.DRIVER, Field.PHONE, Field.NOTE)
        val DATES = listOf(Field.VALID_FROM, Field.VALID_TO)
        val FORM_FIELDS = Field.entries - listOf(Field.GATE, Field.POLICY)
        val REMOVED_FIELDS = listOf("Farm", "Linked Flow")
        val PHOTO_TEXTS = listOf("PLATE PHOTO (OPTIONAL)", "Click to attach a plate reference photo", "JPG / PNG")
        val BUTTONS_EN = listOf("Validate File", "Register Valid Records (0)", "Download Error Report", "Clear Upload")
        val EXAMPLE_COLUMNS = listOf("PLATE", "VEHICLE_TYPE", "VENDOR", "GATE", "ACCESS_POLICY")
        val DATE_COLUMNS = listOf("valid_from", "valid_to")
        val ISO_DATE = Regex("""\d{4}-\d{2}-\d{2}""")
        val COLUMNS_VI = listOf(
            "BIỂN SỐ", "LOẠI XE", "NHÀ CUNG CẤP", "LÁI XE", "CỔNG", "CHÍNH SÁCH RA/VÀO", "PHƯƠNG THỨC ĐĂNG KÝ",
            "HIỆU LỰC TỪ", "HIỆU LỰC ĐẾN", "TRẠNG THÁI", "CẬP NHẬT CUỐI", "THAO TÁC",
        )
    }
}
