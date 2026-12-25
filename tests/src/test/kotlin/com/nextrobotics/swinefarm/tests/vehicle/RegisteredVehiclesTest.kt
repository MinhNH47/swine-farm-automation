package com.nextrobotics.swinefarm.tests.vehicle

import com.nextrobotics.swinefarm.api.spec.VehicleWhitelistSpec
import com.nextrobotics.swinefarm.pages.vehicle.RegisteredVehiclesPage
import com.nextrobotics.swinefarm.pages.vehicle.RegisteredVehiclesPage.Action
import com.nextrobotics.swinefarm.pages.vehicle.RegisteredVehiclesPage.Column
import com.nextrobotics.swinefarm.pages.vehicle.RegisteredVehiclesPage.EditField
import com.nextrobotics.swinefarm.pages.vehicle.RegisteredVehiclesPage.Vehicle
import com.nextrobotics.swinefarm.pages.vehicle.VehicleRegistrationPage
import com.nextrobotics.swinefarm.pages.vehicle.VehicleRegistrationPage.SubTab
import com.nextrobotics.swinefarm.tests.support.leftOf
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull

/** Tab con Registered Vehicles, chỉ xem. */
@Tag("TCVEH")
class RegisteredVehiclesTest : VehicleTestSupport() {

    @Test
    @Tag("TCVEH_043") @Tag("HappyCase")
    @DisplayName("TCVEH_043 Bố cục Registered Vehicles EN: ô tìm, lọc trạng thái, 11 cột, nhãn Expired, dòng Disabled mờ, dòng đếm; không có Export")
    fun TCVEH_043() {
        val saved = VehicleWhitelistSpec.vehicles(whitelist(1))
        if (saved.none { it.expired(today) }) blocked(1, "cần xe đã qua Valid to")
        requireStatuses(saved)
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

    /** Bước 4 gửi request xóa thật: API nhận xóa thì TC Fail và xe Disabled đó không còn. */
    @Test
    @Tag("TCVEH_045") @Tag("NegativeCase")
    @DisplayName("TCVEH_045 Danh sách xe không có thao tác Delete ở xe Active, Disabled; API xóa xe bị từ chối")
    fun TCVEH_045() {
        requireStatuses(VehicleWhitelistSpec.vehicles(whitelist(1)))
        openModule()
        openRegistration(SubTab.VEHICLES)
        val active = fleet.rows().filter { it.text(Column.STATUS) == RegisteredVehiclesPage.ACTIVE }
        if (active.isEmpty()) blocked(2, "cần xe Active ở trang đầu danh sách")
        assertAll(
            { assertActions(active, 2) },
            { assertTrue(active.all { fleet.lock(it) != null && fleet.actionCount(it) == 3 }, "Bước 2: có đúng xem, sửa và khóa hồ sơ") },
            { assertDevText("SF_TCVEH_EN_LOCK", listOf(fleet.lockText(active.first())), 2, "chữ thao tác khóa hồ sơ") },
        )
        fleet.selectStatus(RegisteredVehiclesPage.DISABLED)
        assertTrue(vehicle.waitUntil { fleet.rows().let { rows -> rows.isNotEmpty() && rows.all { it.text(Column.STATUS) == RegisteredVehiclesPage.DISABLED } } },
            "Bước 3: lọc Disabled chỉ còn xe Disabled")
        val disabled = fleet.rows()
        assertActions(disabled, 3)
        assertDeleteRefused(disabled.first().text(Column.PLATE))
        finishWithBlockers()
    }

    private fun assertActions(rows: List<Vehicle>, step: Int) = assertAll(
        { assertTrue(rows.all { fleet.action(it, Action.VIEW) != null }, "Bước $step: mỗi dòng có icon mắt") },
        { assertTrue(rows.all { fleet.action(it, Action.EDIT)?.enabled == true }, "Bước $step: mỗi dòng có bút bấm được") },
        { assertTrue(rows.none(fleet::offersDelete), "Bước $step: không có nút Delete, icon thùng rác") },
    )

    private fun assertDeleteRefused(plate: String) {
        val id = requireVehicle(plate).id ?: blocked(4, "API danh sách xe không có id")
        val call = devCall("SF_TCVEH_API_DELETE", 4, mapOf("id" to id)) ?: return
        val status = api { send(call) }.status
        assertAll(
            { assertTrue(status in DELETE_REFUSALS, "Bước 4: API từ chối xóa xe, đang trả $status") },
            { assertNotNull(VehicleWhitelistSpec.find(whitelist(4), plate), "Bước 4: API vẫn có xe $plate") },
        )
        vehicle.reload()
        openRegistration(SubTab.VEHICLES, 4)
        findVehicle(plate, 4)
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

    private fun requireStatuses(saved: List<VehicleWhitelistSpec.Vehicle>) {
        val missing = setOf("active", "disabled") - saved.filterNot { it.expired(today) }.mapNotNull { it.status }.toSet()
        if (missing.isNotEmpty()) blocked(1, "cần xe còn hạn ở trạng thái ${missing.joinToString()}")
    }

    private companion object {
        val STATUSES = listOf(RegisteredVehiclesPage.ALL_STATUSES, RegisteredVehiclesPage.ACTIVE, RegisteredVehiclesPage.DISABLED)
        val REMOVED_COLUMNS = Regex("^farm$|policy|allow(ed)? ?list|white ?list", RegexOption.IGNORE_CASE)
        val DATES = listOf(Column.VALID_FROM, Column.VALID_TO)
        val SEARCHED = listOf(Column.PLATE, Column.VENDOR, Column.DRIVER)
        val SEARCHES = listOf("51D", "CP Logistics", "Trần Văn Bình")
        val DELETE_REFUSALS = setOf(403, 404, 405)
        val NUMBER = Regex("""\d+""")
        val EDITED = mapOf(
            EditField.VENDOR to Column.VENDOR, EditField.DRIVER to Column.DRIVER, EditField.TYPE to Column.TYPE,
            EditField.VALID_FROM to Column.VALID_FROM, EditField.VALID_TO to Column.VALID_TO,
        )
    }
}
