package com.nextrobotics.swinefarm.tests.vehicle

import com.nextrobotics.swinefarm.api.spec.VehicleWhitelistSpec
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.pages.vehicle.RegisteredVehiclesPage
import com.nextrobotics.swinefarm.pages.vehicle.RegisteredVehiclesPage.Action
import com.nextrobotics.swinefarm.pages.vehicle.RegisteredVehiclesPage.Column
import com.nextrobotics.swinefarm.pages.vehicle.RegisteredVehiclesPage.EditField
import com.nextrobotics.swinefarm.pages.vehicle.RegisteredVehiclesPage.Vehicle
import com.nextrobotics.swinefarm.pages.vehicle.VehicleRegistrationPage
import com.nextrobotics.swinefarm.pages.vehicle.VehicleRegistrationPage.SubTab
import com.nextrobotics.swinefarm.tests.support.DeleteRequest
import com.nextrobotics.swinefarm.tests.support.DeleteTarget
import com.nextrobotics.swinefarm.tests.support.RefusedDeletes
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
        openModule()
        openRegistration(SubTab.VEHICLES)
        assertPageSettled(vehicle, 2)
        val rows = fleet.rows()
        val count = fleet.count()
        // Danh sách thiếu xe ở một trạng thái chỉ làm Blocked phần nhãn của trạng thái đó, không che lỗi của phần khác.
        fun first(status: String) = rows.firstOrNull { it.text(Column.STATUS) == status } ?: null.also { block("Bước 4 cần xe $status ở trang đầu danh sách") }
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
            { first(RegisteredVehiclesPage.DISABLED)?.let { disabled ->
                assertColor(RED_TAG[0], fleet.paint(disabled, Column.STATUS)?.background, "Bước 4: nền nhãn Disabled")
                assertColor(RED_TAG[1], fleet.paint(disabled, Column.STATUS)?.color, "Bước 4: chữ nhãn Disabled")
                assertEquals(FADED, fleet.opacity(disabled), 0.01, "Bước 4: độ mờ dòng Disabled")
            } },
            { first(RegisteredVehiclesPage.ACTIVE)?.let { assertEquals(1.0, fleet.opacity(it), 0.01, "Bước 4: dòng Active không mờ") } },
            { first(RegisteredVehiclesPage.EXPIRED)?.let(::assertExpiredColors) },
            {
                assertNotNull(count, "Bước 5: có dòng đếm số đang hiện / tổng")
                assertAll(
                    { assertEquals(rows.size, count.shown, "Bước 5: số đang hiện") },
                    { assertEquals(VehicleWhitelistSpec.vehicles(whitelist(5)).size, count.total, "Bước 5: tổng số xe") },
                    { assertDevText("SF_TCVEH_EN_LIST_COUNT", listOf(fleet.countText().replace(NUMBER, "#")), 5, "chữ dòng đếm, số thay bằng #") },
                )
            },
        )
        if (rows.none { it.text(Column.UPDATED) == DASH }) block("Bước 4 cần xe chưa sửa lần nào để thấy cập nhật cuối —")
        val manual = rows.firstOrNull { it.text(Column.METHOD) == "Manual" }
        if (manual == null) block("Bước 4 cần xe đăng ký Manual ở trang đầu danh sách")
        else assertPaint(listOf("#EFF6FF", "#1447E6", "#BEDBFF"), fleet.paint(manual, Column.METHOD), "Bước 4: nhãn Manual")
        finishWithBlockers()
    }

    private fun assertExpiredColors(expired: Vehicle) {
        val (background, color) = devTexts("SF_TCVEH_EN_EXPIRED_COLORS", 4, "mã màu nền và chữ nhãn Expired", 2) ?: return
        assertColor(background, fleet.paint(expired, Column.STATUS)?.background, "Bước 4: nền nhãn Expired")
        assertColor(color, fleet.paint(expired, Column.STATUS)?.color, "Bước 4: chữ nhãn Expired")
    }

    @Test
    @Tag("TCVEH_044") @Tag("HappyCase")
    @DisplayName("TCVEH_044 Tìm theo biển số, nhà cung cấp, tài xế và kết hợp lọc trạng thái")
    fun TCVEH_044() {
        val fixture = requireVehicle(FLEET_PLATE)
        val driver = requireConfig(FLEET_DRIVER)
        if (PLATE_PART !in fixture.plate || fixture.vendor != FLEET_VENDOR || fixture.driver != driver) {
            blocked(1, "xe ở $FLEET_PLATE cần biển có $PLATE_PART, vendor $FLEET_VENDOR, tài xế như $FLEET_DRIVER")
        }
        openModule()
        openRegistration(SubTab.VEHICLES)
        val all = fleet.rows()
        if (fleet.count()?.total != all.size) blocked(1, "danh sách xe có phân trang, chưa đọc đủ để đối chiếu kết quả lọc")
        mapOf("biển số" to PLATE_PART, "nhà cung cấp" to FLEET_VENDOR, "tài xế" to driver).forEach { (what, text) ->
            fleet.searchFor(text)
            val expected = all.filter { it.matches(text) }
            assertTrue(expected.any { it.text(Column.PLATE) == fixture.plate }, "Bước 2: tìm theo $what khớp xe ở $FLEET_PLATE")
            assertFiltered(expected, 2, "tìm theo $what")
        }
        fleet.searchFor(PLATE_PART)
        fleet.selectStatus(RegisteredVehiclesPage.DISABLED)
        assertFiltered(all.filter { it.matches(PLATE_PART) && it.text(Column.STATUS) == RegisteredVehiclesPage.DISABLED }, 3, "tìm $PLATE_PART và Disabled")
        fleet.searchFor("")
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
            { assertTrue(shown() == plates, "Bước $step: các xe còn lại khi $what không khớp dữ liệu trước khi lọc") },
            { assertEquals(plates.size, fleet.count()?.shown, "Bước $step: dòng đếm khi $what") },
        )
    }

    /** Bước 4 gửi request xóa thật vào xe Disabled ở [DELETE_PLATE]: API nhận xóa thì TC Fail và xe đó không còn. */
    @Test
    @Tag("TCVEH_045") @Tag("NegativeCase")
    @DisplayName("TCVEH_045 Danh sách xe không có thao tác Delete ở xe Active, Disabled; API xóa xe bị từ chối")
    fun TCVEH_045() {
        val saved = whitelist(1)
        requireStatuses(VehicleWhitelistSpec.vehicles(saved))
        openModule()
        openRegistration(SubTab.VEHICLES)
        assertPageSettled(vehicle, 2)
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
        assertActions(fleet.rows(), 3)
        assertDeleteRefused(saved)
        finishWithBlockers()
    }

    private fun assertActions(rows: List<Vehicle>, step: Int) = assertAll(
        { assertTrue(rows.all { fleet.action(it, Action.VIEW) != null }, "Bước $step: mỗi dòng có icon mắt") },
        { assertTrue(rows.all { fleet.action(it, Action.EDIT)?.enabled == true }, "Bước $step: mỗi dòng có bút bấm được") },
        { assertTrue(rows.none(fleet::offersDelete), "Bước $step: không có nút Delete, icon thùng rác") },
    )

    private fun assertDeleteRefused(saved: ApiResult) {
        val disposable = requireVehicle(DELETE_PLATE)
        val id = disposable.id ?: blocked(4, "API danh sách xe không có id")
        if (disposable.status != "disabled") blocked(4, "xe ở $DELETE_PLATE cần Disabled")
        val shared = OTHER_PLATES.filter { key -> EnvConfig.optional(key)?.let { VehicleWhitelistSpec.samePlate(it, disposable.plate) } == true }
        if (shared.isNotEmpty()) blocked(4, "xe ở $DELETE_PLATE trùng xe của ${shared.joinToString()}")
        val request = DeleteRequest("System Admin xóa xe", tokenOf(), DeleteTarget("SF_TCVEH_API_DELETE", id, saved, listOf(disposable.plate)))
        val expected = RefusedDeletes.expectedCodes(4, "SF_TCVEH_DELETE_STATUS", 1)
        RefusedDeletes.prepare(4, qaOrigin(), "SF_TCVEH_DELETE_DISPOSABLE", tokenOf(), listOf(request), expected).sendAll()
        assertNotNull(VehicleWhitelistSpec.find(whitelist(4), disposable.plate), "Bước 4: API vẫn có xe thử xóa")
        vehicle.reload()
        openRegistration(SubTab.VEHICLES, 4)
        findVehicle(disposable.plate, 4)
    }

    @Test
    @Tag("TCVEH_046") @Tag("HappyCase")
    @DisplayName("TCVEH_046 Hộp Edit có giá trị hiện tại, không sửa được biển số; Cancel và X không lưu")
    fun TCVEH_046() {
        val saved = requireVehicle(FLEET_PLATE)
        if (saved.status != "active") blocked(1, "xe ở $FLEET_PLATE cần Active")
        openModule()
        openRegistration(SubTab.VEHICLES)
        val row = findVehicle(saved.plate, 1)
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
            { assertTrue(fleet.editTitle() == "Edit vehicle — ${saved.plate}", "Bước 2: tiêu đề ghi Edit vehicle và biển số của xe") },
            { assertTrue(fleet.editPlateIsMonospace(saved.plate), "Bước 2: biển số chữ đơn cách") },
            { assertDevText("SF_TCVEH_EN_EDIT_NOTES", notes, 2, "ghi chú không sửa được biển số và ghi chú áp dụng") },
            { EDITED.forEach { (field, column) -> assertTrue(row.text(column) == fleet.editValue(field), "Bước 3: ô ${field.en} có giá trị hiện tại") } },
            { assertEquals(VehicleRegistrationPage.TYPES_EN, fleet.editOptions(EditField.TYPE), "Bước 3: 6 loại xe") },
            { assertFalse(fleet.hasEditField(EditField.PLATE), "Bước 3: không có ô biển số") },
            { assertFalse(fleet.hasCheckbox(), "Bước 3: không có ô tick hiệu lực") },
            { assertColor("#99A1AF", fleet.editTextColor(cancelNote), "Bước 3: chữ dòng ghi chú") },
            { assertTrue(dialog.cancelHasBorder(), "Bước 3: Cancel có viền") },
            { assertColor(BLUE, save.paint.background, "Bước 3: nền Save") },
        )
        keepDriver(saved)
        fleet.typeEdit(EditField.DRIVER, "Tài xế $runId")
        assertClosedUnchanged(row, 4) { dialog.cancel() }
        openEdit(row, 5)
        assertClosedUnchanged(row, 5) { fleet.closeEdit() }
        finishWithBlockers()
    }

    /** Phòng khi web lưu nhầm lúc bấm Cancel hoặc X. */
    private fun keepDriver(saved: VehicleWhitelistSpec.Vehicle) = onTeardown("tài xế của xe ở $FLEET_PLATE") {
        fun restored(): Boolean? = readForRestore { api { whitelist() } }?.let { VehicleWhitelistSpec.find(it, saved.plate) }?.let { it.driver == saved.driver }
        if (!stays(::restored)) {
            reopenModule()
            openRegistration(SubTab.VEHICLES, 0)
            openEdit(findVehicle(saved.plate, 0), 0)
            fleet.typeEdit(EditField.DRIVER, saved.driver.orEmpty())
            fleet.saveEdit()
            assertTrue(returned(::restored), "Trả lại: tài xế của xe ở $FLEET_PLATE chưa về ban đầu")
        }
    }

    private fun assertClosedUnchanged(row: Vehicle, step: Int, close: () -> Unit) {
        val writes = writesDuring(close)
        assertAll(
            { assertFalse(dialog.isOpen(), "Bước $step: hộp đóng") },
            { assertEquals(emptyList<String>(), writes, "Bước $step: không gửi request lưu") },
            { assertTrue(row == fleet.rows().singleOrNull(), "Bước $step: dòng không đổi") },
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
        const val PLATE_PART = "51D"
        const val FLEET_VENDOR = "CP Logistics"
        const val FLEET_DRIVER = "SF_TCVEH_FLEET_DRIVER"
        const val DELETE_PLATE = "SF_TCVEH_DELETE_PLATE"

        /** Xe các TC khác cần, không được dùng để thử lệnh xóa. */
        val OTHER_PLATES = listOf(FLEET_PLATE, EXPIRED_PLATE, FLOW_PLATE, MOTORBIKE_PLATE)
        val NUMBER = Regex("""\d+""")
        val EDITED = mapOf(
            EditField.VENDOR to Column.VENDOR, EditField.DRIVER to Column.DRIVER, EditField.TYPE to Column.TYPE,
            EditField.VALID_FROM to Column.VALID_FROM, EditField.VALID_TO to Column.VALID_TO,
        )
    }
}
