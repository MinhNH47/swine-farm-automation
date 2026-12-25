package com.nextrobotics.swinefarm.tests.vehicle

import com.nextrobotics.swinefarm.api.spec.VehicleWhitelistSpec
import com.nextrobotics.swinefarm.pages.vehicle.RegisteredVehiclesPage
import com.nextrobotics.swinefarm.pages.vehicle.RegisteredVehiclesPage.Action
import com.nextrobotics.swinefarm.pages.vehicle.RegisteredVehiclesPage.Column
import com.nextrobotics.swinefarm.pages.vehicle.RegisteredVehiclesPage.EditField
import com.nextrobotics.swinefarm.pages.vehicle.RegisteredVehiclesPage.Vehicle
import com.nextrobotics.swinefarm.pages.vehicle.VehicleRegistrationPage
import com.nextrobotics.swinefarm.pages.vehicle.VehicleRegistrationPage.SubTab
import com.nextrobotics.swinefarm.tests.support.SampleFiles
import com.nextrobotics.swinefarm.tests.support.leftOf
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import org.junit.jupiter.api.function.Executable

/** Tab con Registered Vehicles, chỉ xem. */
@Tag("TCVEH")
class RegisteredVehiclesTest : VehicleTestSupport() {

    @Test
    @Tag("TCVEH_043") @Tag("HappyCase")
    @DisplayName("TCVEH_043 Bố cục Registered Vehicles EN: ô tìm, lọc trạng thái, 11 cột, nhãn Expired, dòng Disabled mờ, dòng đếm; không có Export")
    fun TCVEH_043() {
        requireStatuses()
        openModule()
        openRegistration(SubTab.VEHICLES)
        val rows = fleet.rows()
        val count = fleet.count()
        assertNotNull(count, "Bước 5: có dòng đếm số đang hiện / tổng")
        fun first(status: String) = rows.firstOrNull { it.text(Column.STATUS) == status } ?: blocked(4, "cần xe $status ở trang đầu danh sách")
        val disabled = first(RegisteredVehiclesPage.DISABLED)
        val expired = first(RegisteredVehiclesPage.EXPIRED)
        val active = first(RegisteredVehiclesPage.ACTIVE)
        assertAll(
            { assertTrue(fleet.toolbarBoxes().zipWithNext().all { (left, right) -> leftOf(left, right) }, "Bước 2: ô tìm, ô lọc trạng thái cùng hàng") },
            { assertTrue(fleet.toolbarBoxes().map { it?.width ?: 0.0 }.let { widths -> widths.first() == widths.max() }, "Bước 2: ô tìm rộng nhất") },
            { assertEquals(listOf(STATUSES), fleet.filters(), "Bước 2: chỉ có lọc trạng thái với 3 lựa chọn") },
            { assertEquals(null, fleet.export(), "Bước 2: không có nút Export") },
            { assertEquals(Column.entries.size, fleet.headers().size, "Bước 3: 11 cột") },
            { assertDevText("SF_TCVEH_EN_LIST_HEADERS", fleet.headers(), 3, "tên 11 cột") },
            { assertEquals(emptyList<String>(), fleet.headers().filter(REMOVED_COLUMNS::containsMatchIn), "Bước 3: không có cột danh sách được phép, cột Farm") },
            { rows.forEach { row -> DATES.forEach { assertTrue(row.text(it).let { date -> date.isEmpty() || date == DASH || date.matches(DATE_TEXT) }, "Bước 4: ${it.name} dòng ${row.index + 1} dạng dd/mm/yyyy") } } },
            { assertTrue(rows.all { it.text(Column.UPDATED) == DASH || it.text(Column.UPDATED).matches(UPDATED_TIME) }, "Bước 4: cập nhật cuối là — hoặc ngày giờ") },
            { assertColor(RED_TAG[0], fleet.paint(disabled, Column.STATUS)?.background, "Bước 4: nền nhãn Disabled") },
            { assertColor(RED_TAG[1], fleet.paint(disabled, Column.STATUS)?.color, "Bước 4: chữ nhãn Disabled") },
            { assertEquals(FADED, fleet.opacity(disabled), 0.01, "Bước 4: độ mờ dòng Disabled") },
            { assertEquals(1.0, fleet.opacity(active), 0.01, "Bước 4: dòng Active không mờ") },
            { devTexts("SF_TCVEH_EN_EXPIRED_COLORS", 4, "mã màu nền và chữ nhãn Expired")?.let { (background, color) ->
                assertColor(background, fleet.paint(expired, Column.STATUS)?.background, "Bước 4: nền nhãn Expired")
                assertColor(color, fleet.paint(expired, Column.STATUS)?.color, "Bước 4: chữ nhãn Expired")
            } },
            { assertEquals(rows.size, count.shown, "Bước 5: số đang hiện") },
            { assertEquals(VehicleWhitelistSpec.vehicles(whitelist(5)).size, count.total, "Bước 5: tổng số xe") },
            { assertDevText("SF_TCVEH_EN_LIST_COUNT", listOf(fleet.countText().replace(NUMBER, "#")), 5, "chữ dòng đếm, số thay bằng #") },
        )
        if (rows.none { it.text(Column.UPDATED) == DASH }) block("Bước 4 cần xe chưa sửa lần nào để thấy cập nhật cuối —")
        val manual = rows.firstOrNull { it.text(Column.METHOD) == "Manual" }
        if (manual == null) block("Bước 4 cần xe đăng ký Manual ở trang đầu danh sách")
        else assertPaint(listOf("#EFF6FF", "#1447E6", "#BEDBFF"), fleet.paint(manual, Column.METHOD), "Bước 4: nhãn Manual")
        finishWithBlockers()
    }

    @Test
    @Tag("TCVEH_044") @Tag("HappyCase")
    @DisplayName("TCVEH_044 Tìm theo biển số, nhà cung cấp, tài xế và kết hợp lọc trạng thái")
    fun TCVEH_044() {
        val fixture = requireVehicle(FLEET_PLATE)
        if (fixture.vendor != "CP Logistics" || fixture.driver != "Trần Văn Bình") blocked(1, "xe $FLEET_PLATE cần vendor CP Logistics, driver Trần Văn Bình")
        openModule()
        openRegistration(SubTab.VEHICLES)
        val all = fleet.rows()
        if (fleet.count()?.total != all.size) blocked(1, "danh sách xe có phân trang, chưa đọc đủ để đối chiếu kết quả lọc")
        SEARCHES.forEach { text ->
            fleet.search(text)
            val expected = all.filter { it.matches(text) }
            assertTrue(expected.any { it.text(Column.PLATE) == FLEET_PLATE }, "Bước 2: \"$text\" khớp xe $FLEET_PLATE")
            assertFiltered(expected, 2, "tìm \"$text\"")
        }
        fleet.search(SEARCHES.first())
        fleet.selectStatus(RegisteredVehiclesPage.DISABLED)
        assertFiltered(all.filter { it.matches(SEARCHES.first()) && it.text(Column.STATUS) == RegisteredVehiclesPage.DISABLED }, 3, "tìm 51D và Disabled")
        fleet.search("")
        fleet.selectStatus(RegisteredVehiclesPage.ACTIVE)
        assertFiltered(all.filter { it.text(Column.STATUS) == RegisteredVehiclesPage.ACTIVE }, 4, "lọc Active")
    }

    private fun Vehicle.matches(text: String): Boolean =
        SEARCHED.any { text(it).contains(text, ignoreCase = true) }

    private fun assertFiltered(expected: List<Vehicle>, step: Int, what: String) {
        val plates = expected.map { it.text(Column.PLATE) }
        fun shown() = fleet.rows().map { it.text(Column.PLATE) }
        vehicle.waitUntil { shown() == plates && fleet.count()?.shown == plates.size }
        assertAll(
            { assertEquals(plates, shown(), "Bước $step: xe còn lại khi $what") },
            { assertEquals(plates.size, fleet.count()?.shown, "Bước $step: dòng đếm khi $what") },
        )
    }

    /** Chỉ kiểm giao diện, không gửi request xóa. */
    @Test
    @Tag("TCVEH_045") @Tag("NegativeCase")
    @DisplayName("TCVEH_045 Danh sách xe không có thao tác Delete ở xe Active, Disabled, Expired")
    fun TCVEH_045() {
        requireStatuses()
        openModule()
        openRegistration(SubTab.VEHICLES)
        fun rowsWith(status: String, step: Int): List<Vehicle> {
            fleet.selectStatus(status)
            assertTrue(vehicle.waitUntil { fleet.rows().let { rows -> rows.isNotEmpty() && rows.all { it.text(Column.STATUS) == status } } },
                "Bước $step: lọc $status chỉ còn xe $status")
            return fleet.rows()
        }
        fun assertActions(rows: List<Vehicle>, step: Int) = assertAll(
            { assertTrue(rows.all { fleet.action(it, Action.VIEW) != null }, "Bước $step: mỗi dòng có icon mắt") },
            { assertTrue(rows.all { fleet.action(it, Action.EDIT)?.enabled == true }, "Bước $step: mỗi dòng có bút bấm được") },
            { assertTrue(rows.none(fleet::offersDelete), "Bước $step: không có nút Delete, icon thùng rác") },
        )
        val active = rowsWith(RegisteredVehiclesPage.ACTIVE, 2)
        assertAll(
            { assertActions(active, 2) },
            { assertTrue(active.all { fleet.actionCount(it) == 3 }, "Bước 2: có đúng xem, sửa và khóa hồ sơ") },
            { assertDevText("SF_TCVEH_EN_LOCK", listOf(fleet.lockText(active.first())), 2, "chữ thao tác khóa hồ sơ") },
        )
        listOf(RegisteredVehiclesPage.DISABLED, RegisteredVehiclesPage.EXPIRED).forEach { assertActions(rowsWith(it, 3), 3) }
        finishWithBlockers()
    }

    @Test
    @Tag("TCVEH_046") @Tag("HappyCase")
    @DisplayName("TCVEH_046 Hộp Edit có giá trị hiện tại, không sửa được biển số; Cancel và X không lưu")
    fun TCVEH_046() {
        if (requireVehicle(FLEET_PLATE).status != "active") blocked(1, "xe $FLEET_PLATE cần Active")
        openModule()
        openRegistration(SubTab.VEHICLES)
        val row = findVehicle(FLEET_PLATE, 1)
        openEdit(row, 2)
        val lines = fleet.editLines()
        val notes = lines.filter { it.endsWith(".") }
        val cancelNote = notes.lastOrNull()
        val save = fleet.saveState()
        assertNotNull(cancelNote, "Bước 3: có dòng ghi chú")
        assertNotNull(save, "Bước 3: có nút Save")
        assertAll(
            { assertTrue(dialog.isCentered(), "Bước 2: hộp giữa màn hình") },
            { assertTrue(dialog.coversPage(), "Bước 2: nền trang phủ tối") },
            { assertEquals("Edit vehicle — $FLEET_PLATE", fleet.editTitle(), "Bước 2: tiêu đề") },
            { assertTrue(fleet.editPlateIsMonospace(FLEET_PLATE), "Bước 2: biển số chữ đơn cách") },
            { assertDevText("SF_TCVEH_EN_EDIT_NOTES", notes, 2, "ghi chú không sửa được biển số và ghi chú áp dụng") },
            { EDITED.forEach { (field, column) -> assertEquals(row.text(column), fleet.editValue(field), "Bước 3: ô ${field.en} có giá trị hiện tại") } },
            { assertEquals(VehicleRegistrationPage.TYPES_EN, fleet.editOptions(EditField.TYPE), "Bước 3: 6 loại xe") },
            { assertFalse(fleet.hasEditField(EditField.PLATE), "Bước 3: không có ô biển số") },
            { assertFalse(fleet.hasCheckbox(), "Bước 3: không có ô tick hiệu lực") },
            { assertColor("#99A1AF", fleet.editTextColor(cancelNote), "Bước 3: chữ dòng ghi chú") },
            { assertTrue(dialog.cancelHasBorder(), "Bước 3: Cancel có viền") },
            { assertColor(BLUE, save.paint.background, "Bước 3: nền Save") },
        )
        fleet.typeEdit(EditField.DRIVER, "Tài xế $runId")
        assertClosedUnchanged(row, 4) { dialog.cancel() }
        openEdit(row, 5)
        assertClosedUnchanged(row, 5) { fleet.closeEdit() }
        finishWithBlockers()
    }

    private fun assertClosedUnchanged(row: Vehicle, step: Int, close: () -> Unit) {
        val writes = writesDuring(close)
        assertAll(
            { assertFalse(dialog.isOpen(), "Bước $step: hộp đóng") },
            { assertEquals(emptyList<String>(), writes, "Bước $step: không gửi request lưu") },
            { assertEquals(row, fleet.rows().singleOrNull(), "Bước $step: dòng không đổi") },
        )
    }

    @Test
    @Tag("TCVEH_048") @Tag("HappyCase")
    @DisplayName("TCVEH_048 Export danh sách xe chỉ gồm xe đang hiện, đúng 9 cột, ngày dd/mm/yyyy")
    fun TCVEH_048() {
        requireVehicle(FLEET_PLATE)
        openModule()
        openRegistration(SubTab.VEHICLES)
        fleet.search("51D")
        assertTrue(vehicle.waitUntil { fleet.rows().let { rows -> rows.isNotEmpty() && rows.all { it.matches("51D") } } }, "Bước 1: bảng chỉ còn xe khớp 51D")
        if (fleet.rows().map { it.text(Column.PLATE) } != listOf(FLEET_PLATE)) blocked(1, "chỉ được có một xe khớp 51D là $FLEET_PLATE")
        val row = fleet.rows().single()
        val file = fleet.pressExport(DOWNLOAD_LIMIT).singleOrNull()
        assertNotNull(file, "Bước 2: Export tải đúng một file")
        val rows = SampleFiles.parseCsv(file.text())
        assertTrue(file.name.endsWith(".csv", ignoreCase = true), "Bước 2: file CSV")
        assertEquals(EXPORT_COLUMNS, rows.firstOrNull(), "Bước 2: 9 cột đúng thứ tự")
        assertEquals(2, rows.size, "Bước 2: file chỉ có một dòng xe")
        val exported = EXPORT_COLUMNS.zip(rows[1]).toMap()
        assertAll(EXPORTED.map { (name, column) ->
            Executable { assertEquals(row.text(column), exported[name], "Bước 2: $name khớp dòng trên bảng") }
        } + DATE_COLUMNS.map { name ->
            Executable { assertTrue(exported[name]?.matches(DATE_TEXT) == true, "Bước 2: $name dạng dd/mm/yyyy") }
        })
    }

    private fun requireStatuses() {
        val statuses = VehicleWhitelistSpec.vehicles(whitelist(1)).mapNotNull { it.status }.toSet()
        val missing = setOf("active", "disabled", "expired") - statuses
        if (missing.isNotEmpty()) blocked(1, "cần xe ở trạng thái ${missing.joinToString()}")
    }

    private companion object {
        val STATUSES = listOf(RegisteredVehiclesPage.ALL_STATUSES, RegisteredVehiclesPage.ACTIVE, RegisteredVehiclesPage.DISABLED)
        val REMOVED_COLUMNS = Regex("^farm$|policy|allow(ed)? ?list|white ?list", RegexOption.IGNORE_CASE)
        val DATES = listOf(Column.VALID_FROM, Column.VALID_TO)
        val SEARCHED = listOf(Column.PLATE, Column.VENDOR, Column.DRIVER)
        val SEARCHES = listOf("51D", "CP Logistics", "Trần Văn Bình")
        val NUMBER = Regex("""\d+""")
        val EDITED = mapOf(
            EditField.VENDOR to Column.VENDOR, EditField.DRIVER to Column.DRIVER, EditField.TYPE to Column.TYPE,
            EditField.VALID_FROM to Column.VALID_FROM, EditField.VALID_TO to Column.VALID_TO,
        )
        val EXPORT_COLUMNS = listOf("PLATE", "VEHICLE_TYPE", "VENDOR", "DRIVER", "DRIVER_PHONE", "NOTE", "IMAGE_FILE", "VALID_FROM", "VALID_TO")
        val EXPORTED = mapOf(
            "PLATE" to Column.PLATE, "VEHICLE_TYPE" to Column.TYPE, "VENDOR" to Column.VENDOR, "DRIVER" to Column.DRIVER,
            "VALID_FROM" to Column.VALID_FROM, "VALID_TO" to Column.VALID_TO,
        )
        val DATE_COLUMNS = listOf("VALID_FROM", "VALID_TO")
    }
}
