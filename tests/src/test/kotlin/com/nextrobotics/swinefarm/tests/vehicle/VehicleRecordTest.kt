package com.nextrobotics.swinefarm.tests.vehicle

import com.nextrobotics.swinefarm.api.client.ApiCall
import com.nextrobotics.swinefarm.api.client.VehicleApiClient
import com.nextrobotics.swinefarm.api.spec.VehicleWhitelistSpec
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.core.utils.TimeText
import com.nextrobotics.swinefarm.pages.vehicle.RegisteredVehiclesPage
import com.nextrobotics.swinefarm.pages.vehicle.RegisteredVehiclesPage.Action
import com.nextrobotics.swinefarm.pages.vehicle.RegisteredVehiclesPage.Column
import com.nextrobotics.swinefarm.pages.vehicle.RegisteredVehiclesPage.EditField
import com.nextrobotics.swinefarm.pages.vehicle.VehicleBatchPage
import com.nextrobotics.swinefarm.pages.vehicle.VehicleRegistrationPage.Field
import com.nextrobotics.swinefarm.pages.vehicle.VehicleRegistrationPage.SubTab
import com.nextrobotics.swinefarm.tests.support.SampleFiles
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
import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/** Tạo và sửa hồ sơ xe. Xe đã tạo không xóa được, biển số ghi trong log để đưa vào bàn giao. */
@Tag("TCVEH")
class VehicleRecordTest : VehicleTestSupport() {

    @Test
    @Tag("TCVEH_035") @Tag("E2ECase")
    @DisplayName("TCVEH_035 Đăng ký thủ công, để trống ô không bắt buộc, xe hiện Manual, Active")
    fun TCVEH_035() {
        requireVehicleCreation()
        val plate = newPlates("60C-7").single()
        openModule()
        openRegistration()
        val gate = fillForm(plate, "Pickup")
        OPTIONAL.forEach { assertEquals("", registration.value(it), "Bước 2: ${it.en} để trống") }
        // Thông báo có thể tự tắt nên đọc ngay sau khi bấm.
        var missing = emptyList<String>()
        val saved = registerVehicles(listOf(plate), 3) {
            registration.pressSubmit()
            missing = devMissing("SF_TCVEH_EN_REGISTERED", 3, "thông báo đăng ký thành công")
        }.single()
        assertEquals(emptyList<String>(), missing, "Bước 3: thông báo đăng ký thành công còn thiếu trên trang")
        assertTrue(vehicle.waitUntil { registration.value(Field.PLATE).isEmpty() && registration.value(Field.VENDOR).isEmpty() }, "Bước 3: form về trống")
        registration.openSubTab(SubTab.VEHICLES)
        assertTrue(fleet.waitForRows(OPEN_LIMIT), "Bước 4: danh sách xe hiện")
        val row = findVehicle(plate, 4)
        val expected = mapOf(
            Column.TYPE to "Pickup", Column.VENDOR to VENDOR, Column.GATE to gate, Column.METHOD to "Manual",
            Column.VALID_FROM to displayDate(today), Column.VALID_TO to displayDate(FAR_DATE), Column.STATUS to RegisteredVehiclesPage.ACTIVE,
        )
        assertEquals(expected, expected.mapValues { row.text(it.key) }, "Bước 4: dòng của xe vừa đăng ký")
        assertAll(
            { assertTrue(saved.registrationMethod.equals("Manual", ignoreCase = true), "Bước 5: registrationMethod Manual") },
            { assertEquals("active", saved.status, "Bước 5: trạng thái") },
        )
        finishWithBlockers()
    }

    /** Data input của TC thiếu Vendor trong khi Vendor cần nhập (TCVEH_032, 034): dùng "An Phát". */
    @Test
    @Tag("TCVEH_037") @Tag("SecurityPermissionCase")
    @DisplayName("TCVEH_037 Operator đăng ký thủ công được")
    fun TCVEH_037() {
        requireVehicleCreation()
        requireDefaultOperator()
        val plate = newPlates("60C-8").single()
        openModule(Role.OPERATOR)
        openRegistration()
        fillForm(plate, "Truck")
        registerVehicles(listOf(plate), 2, Role.OPERATOR) { registration.pressSubmit() }
        registration.openSubTab(SubTab.VEHICLES)
        assertTrue(fleet.waitForRows(OPEN_LIMIT), "Bước 3: danh sách xe hiện")
        assertEquals(RegisteredVehiclesPage.ACTIVE, findVehicle(plate, 3).text(Column.STATUS), "Bước 3: trạng thái xe vừa đăng ký")
    }

    /** Điền các ô nêu ở Data input rồi trả tên cổng đã chọn. */
    private fun fillForm(plate: String, type: String): String {
        val gate = registration.firstGate() ?: blocked(2, "ô cổng không có lựa chọn nào")
        registration.type(Field.PLATE, plate)
        registration.choose(Field.TYPE, type)
        registration.type(Field.VENDOR, VENDOR)
        registration.choose(Field.GATE, gate)
        registration.type(Field.VALID_FROM, displayDate(today))
        registration.type(Field.VALID_TO, displayDate(FAR_DATE))
        val expected = mapOf(
            Field.PLATE to plate, Field.TYPE to type, Field.VENDOR to VENDOR, Field.GATE to gate,
            Field.VALID_FROM to displayDate(today), Field.VALID_TO to displayDate(FAR_DATE),
        )
        assertEquals(expected, expected.mapValues { registration.value(it.key) }, "Bước 2: các ô nhận giá trị")
        return gate
    }

    @Test
    @Tag("TCVEH_040") @Tag("NegativeCase")
    @DisplayName("TCVEH_040 Kiểm tra file 10 dòng: 6 Ready, thiếu Vendor, sai định dạng, sai ngày, trùng biển; chưa lưu xe")
    fun TCVEH_040() {
        val file = mixedFile("vehicles", "61A")
        openModule()
        openRegistration(SubTab.BATCH)
        validate(file.path, 2)
        val boxes = devTexts(RESULT_BOXES, 3, "nhãn 6 box: tổng, hợp lệ, lỗi, trùng, sai định dạng, sẵn sàng")
        if (boxes != null) assertEquals(listOf(10, 6, 4, 1, 1, 6), boxes.map(batch::resultBox), "Bước 3: số ở 6 box")
        assertEquals(ERROR + 1, batch.previewHeaders().size, "Bước 4: bảng xem trước có 8 cột")
        assertDevText("SF_TCVEH_EN_PREVIEW_HEADERS", batch.previewHeaders(), 4, "8 cột bảng xem trước")
        val rows = batch.previewRows()
        assertEquals((2..11).map(Int::toString), rows.map { it.cells.first() }, "Bước 5: số dòng file")
        assertAll(
            { rows.take(file.valid.size).forEachIndexed { index, row ->
                assertEquals(READY, row.cells[STATUS], "Bước 5: dòng ${index + 2}")
                assertEquals(DASH, row.cells[ERROR], "Bước 5: lỗi dòng ${index + 2}")
                assertTrue(row.background.a > 0 && row.background.g > row.background.r && row.background.r >= PALE, "Bước 5: dòng ${index + 2} nền xanh rất nhạt")
                assertLabel(index, READY, GREEN_TAG)
            } },
            { assertTrue(rows.drop(file.valid.size).none { it.cells[STATUS] == READY }, "Bước 5: dòng 8–11 không phải Ready") },
            { assertLabel(7, INVALID, RED_TAG) },
            { assertLabel(9, DUPLICATE, RED_TAG) },
            { assertDevText("SF_TCVEH_EN_ROW_ERRORS", listOf(rows[6], rows[8]).map { it.cells[STATUS] }, 5, "nhãn dòng thiếu trường, nhãn dòng sai ngày") },
            { file.rejected.zip(rows.drop(file.valid.size)).forEach { (wrong, row) ->
                assertTrue(wrong.reason.containsMatchIn(row.cells[ERROR]), "Bước 5: lỗi dòng ${row.cells.first()} nêu đúng lý do")
                assertColor("#E7000B", row.errorColor, "Bước 5: chữ lỗi dòng ${row.cells.first()}")
            } },
            { assertEquals("Register Valid Records (6)", batch.action(VehicleBatchPage.Action.REGISTER)?.text, "Bước 5: nút đăng ký") },
        )
        val saved = whitelist(6)
        assertEquals(emptyList<String>(), file.fresh.filter { VehicleWhitelistSpec.find(saved, it) != null }, "Bước 6: chưa lưu xe nào của file")
        finishWithBlockers()
    }

    private fun assertLabel(row: Int, text: String, colors: List<String>) {
        val paint = batch.previewLabel(row, text)
        assertNotNull(paint, "Bước 5: dòng ${row + 2} có nhãn $text")
        assertColor(colors[0], paint.background, "Bước 5: nền nhãn $text")
        assertColor(colors[1], paint.color, "Bước 5: chữ nhãn $text")
    }

    @Test
    @Tag("TCVEH_041") @Tag("E2ECase")
    @DisplayName("TCVEH_041 File 10 dòng: đăng ký đúng 6 dòng Ready, báo cáo lỗi 4 dòng kèm lý do; Clear Upload")
    fun TCVEH_041() {
        requireVehicleCreation()
        val file = mixedFile("vehicles_dk", "61C")
        openModule()
        openRegistration(SubTab.BATCH)
        validate(file.path, 1)
        assertTrue(readyPlates() == file.valid, "Bước 1: đúng 6 dòng đầu của tệp là Ready")
        assertEquals(file.rejected.size, batch.previewRows().count { it.cells[STATUS] != READY }, "Bước 1: 4 dòng lỗi")
        assertEquals("Register Valid Records (6)", batch.action(VehicleBatchPage.Action.REGISTER)?.text, "Bước 2: nút đăng ký")
        val before = whitelist(2)
        val refused = file.fresh - file.valid.toSet() + WRONG_PLATE
        log.info("Biển của các dòng lỗi trong tệp, web đăng ký nhầm thì cũng cần gỡ: {}", refused)
        log.info("Dòng lỗi cuối trùng biển với xe ở {}, web nhận nhầm thì cần trả lại hồ sơ xe đó", FLEET_PLATE)
        registerVehicles(file.valid, 2) { batch.press(VehicleBatchPage.Action.REGISTER) }
        val after = whitelist(2)
        val (old, new) = listOf(before, after).map { result -> VehicleWhitelistSpec.vehicles(result).map { it.plate } }
        assertAll(
            { assertEquals(emptyList<String>(), refused.filter { VehicleWhitelistSpec.find(after, it) != null }, "Bước 2: xe của dòng lỗi bị đăng ký, cần gỡ") },
            { assertTrue(VehicleWhitelistSpec.sameRecords(before, after, file.duplicate), "Bước 2: dòng trùng biển bị ghi thêm hoặc ghi đè, cần trả lại hồ sơ xe ở $FLEET_PLATE") },
            { assertTrue(new.toSet() - old.toSet() == file.valid.toSet() && new.size - old.size == file.valid.size, "Bước 2: thêm ${new.size - old.size} hồ sơ, cần đúng 6 xe của các dòng Ready") },
        )

        val report = batch.downloadErrorReport(DOWNLOAD_LIMIT).singleOrNull()
        assertNotNull(report, "Bước 3: tải về đúng một báo cáo")
        val lines = SampleFiles.parseCsv(report.text()).drop(1)
        assertEquals(file.rejected.size, lines.size, "Bước 3: báo cáo chỉ có 4 dòng lỗi")
        assertAll(file.rejected.mapIndexed { index, wrong ->
            Executable {
                val number = (index + file.valid.size + 2).toString()
                val line = lines.firstOrNull { number in it && wrong.plate in it }
                assertNotNull(line, "Bước 3: báo cáo có dòng $number kèm biển của dòng đó")
                assertTrue(line.any { cell -> cell.isNotBlank() && cell != number && cell !in wrong.cells }, "Bước 3: dòng $number kèm lý do")
            }
        })

        clearUpload(file.path, 4)
        registration.openSubTab(SubTab.VEHICLES)
        assertTrue(fleet.waitForRows(OPEN_LIMIT), "Bước 5: danh sách xe hiện")
        assertListed("61C-", file.valid, 5)
        assertTrue(fleet.rows().none { it.text(Column.PLATE) in refused }, "Bước 5: không có xe của dòng lỗi")
        assertSaved(file.valid, 6, Role.SYSTEM_ADMIN)
        val saved = whitelist(6)
        assertEquals(emptyList<String>(), refused.filter { VehicleWhitelistSpec.find(saved, it) != null }, "Bước 6: API không có xe của dòng lỗi")
        finishWithBlockers()
    }

    @Test
    @Tag("TCVEH_042") @Tag("SecurityPermissionCase")
    @DisplayName("TCVEH_042 Operator tải mẫu, kiểm tra file và đăng ký hàng loạt 2 xe")
    fun TCVEH_042() {
        requireVehicleCreation()
        requireDefaultOperator()
        val plates = newPlates("61B-1", "61B-2")
        val path = SampleFiles.csv(files, "vehicles_op_$runId.csv", listOf(VehicleBatchPage.COLUMNS) + plates.map { row(it) })
        openModule(Role.OPERATOR)
        openRegistration(SubTab.BATCH)
        assertTrue(VehicleBatchPage.Action.entries.all { batch.action(it) != null }, "Bước 1: 4 nút hiện")
        assertEquals(listOf(VehicleBatchPage.TEMPLATE_NAME), batch.downloadTemplate(DOWNLOAD_LIMIT).map { it.name }, "Bước 2: tải file mẫu")
        validate(path, 3)
        val register = batch.action(VehicleBatchPage.Action.REGISTER)
        assertAll(
            { assertEquals(plates, readyPlates(), "Bước 3: 2 dòng Ready") },
            { assertEquals("Register Valid Records (2)", register?.text, "Bước 3: chữ nút đăng ký") },
            { assertEquals(true, register?.enabled, "Bước 3: nút đăng ký bấm được") },
        )
        clearNetwork()
        registerVehicles(plates, 4, Role.OPERATOR) { batch.press(VehicleBatchPage.Action.REGISTER) }
        assertTrue(apiCalls().none { it.status == 401 || it.status == 403 }, "Bước 4: không có lỗi quyền")
        registration.openSubTab(SubTab.VEHICLES)
        assertTrue(fleet.waitForRows(OPEN_LIMIT), "Bước 5: danh sách xe hiện")
        val rows = assertListed("61B-", plates, 5)
        devTexts("SF_TCVEH_EN_FILE_METHOD", 5, "nhãn phương thức đăng ký theo file")?.let { (method) ->
            assertTrue(rows.all { it.text(Column.METHOD) == method }, "Bước 5: phương thức đăng ký theo file")
        }
        assertSaved(plates, 6, Role.OPERATOR)
        finishWithBlockers()
    }

    /** [reason] là nội dung phải có ở cột lỗi của bảng xem trước. */
    private class Rejected(val cells: List<String>, val reason: Regex) {
        val plate: String get() = cells.first()
    }

    /** [fresh] là mọi biển mới trong file, gồm cả biển của dòng lỗi; [duplicate] là biển của xe đã đăng ký. */
    private class MixedFile(val path: Path, val valid: List<String>, val fresh: List<String>, val rejected: List<Rejected>, val duplicate: String)

    /** File của TCVEH_040, 041: dòng 2–7 hợp lệ, dòng 8 thiếu Vendor, dòng 9 sai định dạng, dòng 10 sai ngày, dòng 11 trùng xe đã đăng ký. */
    private fun mixedFile(name: String, prefix: String): MixedFile {
        val duplicate = requireVehicle(FLEET_PLATE).plate
        val plates = newPlates(*Array(READY_ROWS + 2) { "$prefix-${it + 1}" })
        val valid = plates.take(READY_ROWS)
        val rejected = listOf(
            Rejected(row(plates[READY_ROWS], vendor = ""), Regex("vendor|company", RegexOption.IGNORE_CASE)),
            Rejected(row(WRONG_PLATE), Regex(WRONG_PLATE)),
            Rejected(row(plates.last(), from = displayDate(FAR_DATE), to = "01/01/2027"), Regex("valid|date|01/01/2027", RegexOption.IGNORE_CASE)),
            Rejected(row(duplicate), Regex(Regex.escape(duplicate))),
        )
        val rows = listOf(VehicleBatchPage.COLUMNS) + valid.map { row(it) } + rejected.map { it.cells }
        return MixedFile(SampleFiles.csv(files, "${name}_$runId.csv", rows), valid, plates, rejected, duplicate)
    }

    private fun row(plate: String, vendor: String = VENDOR, from: String = displayDate(today), to: String = displayDate(FAR_DATE)) =
        listOf(plate, "Truck", vendor, requireConfig(DRIVER), PHONE, requireConfig("SF_TCVEH_CSV_GATE"), from, to, "")

    private fun validate(file: Path, step: Int) {
        batch.attach(file)
        assertTrue(batch.waitForFile(file.fileName.toString()), "Bước $step: ô file hiện tên file")
        batch.press(VehicleBatchPage.Action.VALIDATE)
        assertTrue(batch.waitForPreview(VALIDATE_LIMIT), "Bước $step: có kết quả kiểm tra trong 30 giây")
    }

    private fun clearUpload(file: Path, step: Int) {
        batch.press(VehicleBatchPage.Action.CLEAR)
        assertTrue(vehicle.waitUntil { !batch.showsFile(file.fileName.toString()) && !batch.hasPreview() }, "Bước $step: file và kết quả kiểm tra không còn")
    }

    private fun readyPlates(): List<String> = batch.previewRows().filter { it.cells[STATUS] == READY }.map { it.cells[PLATE] }

    private fun assertListed(prefix: String, plates: List<String>, step: Int): List<RegisteredVehiclesPage.Vehicle> {
        fleet.searchFor(prefix)
        fun rows() = plates.mapNotNull { plate -> fleet.rows().singleOrNull { it.text(Column.PLATE) == plate } }
        assertTrue(vehicle.waitUntil { rows().size == plates.size }, "Bước $step: tìm $prefix có đủ ${plates.size} xe")
        return rows().also { rows ->
            assertTrue(rows.all { it.text(Column.STATUS) == RegisteredVehiclesPage.ACTIVE }, "Bước $step: các xe Active")
        }
    }

    private fun assertSaved(plates: List<String>, step: Int, role: Role) {
        val result = whitelist(step, role)
        val vehicles = plates.mapNotNull { VehicleWhitelistSpec.find(result, it) }
        val fields = mapOf("cổng" to vehicles.map { it.gate }, "điện thoại" to vehicles.map { it.phone }, "Valid from" to vehicles.map { it.validFrom })
        fields.filterValues { null in it }.keys.forEach { block("Bước $step cần dev cho biết trường $it trong response danh sách xe") }
        fun <T : Any> each(values: List<T?>, what: String, matches: (T) -> Boolean) =
            values.filterNotNull().forEach { assertTrue(matches(it), "Bước $step: $what đang là $it") }
        val gateName = requireConfig("SF_TCVEH_CSV_GATE")
        val driver = requireConfig(DRIVER)
        assertAll(
            { each(vehicles.map { it.gate }, "cổng") { it.equals(gateName, ignoreCase = true) } },
            { each(vehicles.map { it.phone }, "điện thoại") { it == PHONE } },
            { each(vehicles.map { it.validFrom }, "Valid from") { isDate(it, today) } },
        )
        assertAll(plates.mapIndexed { index, plate ->
            Executable {
                val what = "của xe thứ ${index + 1} trong tệp"
                val saved = VehicleWhitelistSpec.find(result, plate)
                assertNotNull(saved, "Bước $step: API có dữ liệu $what")
                assertEquals(listOf(VENDOR, "active"), listOf(saved.vendor, saved.status), "Bước $step: nhà cung cấp, trạng thái $what")
                assertTrue(saved.driver == driver, "Bước $step: tài xế $what")
                assertTrue(saved.vehicleType.equals("Truck", ignoreCase = true), "Bước $step: loại xe $what")
                assertTrue(isDate(saved.validTo, FAR_DATE), "Bước $step: Valid to $what")
            }
        })
    }

    @Test
    @Tag("TCVEH_047") @Tag("E2ECase")
    @DisplayName("TCVEH_047 Xe Expired sửa Valid to thành Active; Valid to trước Valid from không lưu, để trống vẫn lưu; API không đổi được biển số")
    fun TCVEH_047() {
        val original = requireVehicle(EXPIRED_PLATE)
        val plate = original.plate
        val id = original.id ?: blocked(1, "API danh sách xe không có id")
        if (!original.expired(today)) blocked(1, "xe ở $EXPIRED_PLATE cần Expired (Valid to đã qua)")
        openModule()
        openRegistration(SubTab.VEHICLES)
        val row = findVehicle(plate, 1)
        // Bước 2 nhập ngày này làm ngày trước Valid from. Xe có Valid from sớm hơn thì web lưu là đúng.
        if (!isLater(row.text(Column.VALID_FROM), WRONG_VALID_TO)) blocked(1, "xe ở $EXPIRED_PLATE cần Valid from sau $WRONG_VALID_TO")
        val validTo = row.text(Column.VALID_TO)
        assertEquals(RegisteredVehiclesPage.EXPIRED, row.text(Column.STATUS), "Bước 1: nhãn")
        onTeardown("Valid to $validTo của xe ở $EXPIRED_PLATE") { expireAgain(plate, validTo) }
        openEdit(row, 2)
        fleet.typeEdit(EditField.VALID_TO, WRONG_VALID_TO)
        fleet.saveEdit()
        assertTrue(vehicle.waitUntil { fleet.hasEditError(EditField.VALID_TO) }, "Bước 2: ô Valid to báo lỗi khi trước Valid from")
        assertAll(
            { assertTrue(dialog.isOpen(), "Bước 2: hộp còn mở") },
            { assertEquals(original.validTo, VehicleWhitelistSpec.find(whitelist(2), plate)?.validTo, "Bước 2: không lưu") },
        )
        fleet.typeEdit(EditField.VALID_TO, displayDate(FAR_DATE))
        val pressed = Instant.now()
        clearNetwork()
        fleet.saveEdit()
        assertTrue(vehicle.waitUntil { !dialog.isOpen() }, "Bước 3: hộp đóng")
        val save = startedRequests().lastOrNull { it.path.startsWith("${VehicleApiClient.WHITELIST}/") && it.method != "GET" }
        assertTrue(vehicle.waitUntil { findVehicle(plate, 3).text(Column.STATUS) == RegisteredVehiclesPage.ACTIVE }, "Bước 3: xe về Active")
        val updated = findVehicle(plate, 3)
        val time = updated.text(Column.UPDATED)
        assertTrue(time.matches(UPDATED_TIME), "Bước 3: Cập nhật cuối dạng dd/mm/yyyy hh:mm:ss")
        val moment = LocalDateTime.parse(time, UPDATED).atZone(TimeText.VN_ZONE).toInstant()
        assertAll(
            { assertEquals(displayDate(FAR_DATE), updated.text(Column.VALID_TO), "Bước 3: Valid to") },
            { assertTrue(Duration.between(pressed, moment).abs() <= CLOCK_TOLERANCE, "Bước 3: Cập nhật cuối là lúc vừa lưu") },
        )
        openEdit(updated, 4)
        fleet.typeEdit(EditField.VALID_TO, "")
        fleet.saveEdit()
        assertTrue(vehicle.waitUntil { !dialog.isOpen() }, "Bước 4: để trống Valid to vẫn lưu được")
        assertTrue(vehicle.waitUntil { findVehicle(plate, 4).text(Column.VALID_TO) in NO_DATE }, "Bước 4: Valid to để trống hoặc hiện $DASH")
        assertEquals(RegisteredVehiclesPage.ACTIVE, findVehicle(plate, 4).text(Column.STATUS), "Bước 4: dòng vẫn Active")
        assertEquals("active", VehicleWhitelistSpec.find(whitelist(5), plate)?.status, "Bước 5: API trả xe Active")
        // Dùng đúng endpoint mà nút Save vừa gọi. PUT cần đủ mọi trường, gửi thiếu có thể làm mất dữ liệu xe.
        val field = original.plateField
        if (save?.method == "PATCH" && field != null) assertPlateLocked(id, plate, field, save.path)
        else block("Bước 6 cần dev cung cấp API sửa một trường của xe, web đang lưu bằng ${save?.method}")
        finishWithBlockers()
    }

    private fun assertPlateLocked(id: String, plate: String, field: String, path: String) {
        fun change(value: String) = api { send(ApiCall("PATCH", path, """{"$field":"$value"}""")) }
        val other = newPlates("60C-9").single()
        onTeardown("biển số của xe ở $EXPIRED_PLATE") {
            fun restored(): Boolean? = readForRestore { api { whitelist() } }?.let { plateOf(it, id) == plate }
            if (!stays(::restored)) {
                change(plate)
                assertTrue(returned(::restored), "Trả lại: biển số của xe có id $id")
            }
        }
        val result = change(other)
        assertAll(
            { assertTrue(result.isSuccess || result.status in REFUSALS, "Bước 6: API từ chối đổi biển hoặc bỏ qua plate, đang trả ${result.status}") },
            { assertTrue(plateOf(whitelist(6), id) == plate, "Bước 6: biển số không đổi") },
        )
    }

    private fun plateOf(list: ApiResult, id: String): String? = VehicleWhitelistSpec.vehicles(list).firstOrNull { it.id == id }?.plate

    /** TC không yêu cầu trả xe về Expired: chỉ cố trả để lần chạy sau dùng lại, web không cho lưu ngày đã qua thì ghi log. */
    private fun expireAgain(plate: String, validTo: String) {
        fun expired(): Boolean? = readForRestore { api { whitelist() } }?.let { VehicleWhitelistSpec.find(it, plate) }?.expired(today)
        if (stays(::expired)) return
        reopenModule()
        openRegistration(SubTab.VEHICLES, 0)
        openEdit(findVehicle(plate, 0), 0)
        fleet.typeEdit(EditField.VALID_TO, validTo)
        fleet.saveEdit()
        if (!returned(::expired)) log.warn("Xe ở {} chưa về Expired, cần xe Expired khác cho lần chạy sau", EXPIRED_PLATE)
    }

    @Test
    @Tag("TCVEH_048") @Tag("NegativeCase")
    @DisplayName("TCVEH_048 Tệp quá 500 dòng hoặc quá 500 MB báo lỗi, không nhập; 2 dòng cùng biển số trong tệp báo trùng")
    fun TCVEH_048() {
        val (twice, once) = newPlates("61D-1", "61D-2")
        val plates = unusedPlates("61H-1", MAX_ROWS + 1)
        fun csv(name: String, plates: List<String>) = SampleFiles.csv(files, name, listOf(VehicleBatchPage.COLUMNS) + plates.map { row(it) })
        val over = csv("vehicles_501.csv", plates)
        val full = csv("vehicles_500.csv", plates.take(MAX_ROWS))
        val duplicated = csv("vehicles_dup.csv", listOf(twice, twice, once))
        val heavy = SampleFiles.heavyXlsx(files, "vehicles_501MB.xlsx", listOf(VehicleBatchPage.COLUMNS, row(plates.first())), OVER_SIZE)
        openModule()
        openRegistration(SubTab.BATCH)
        val overRows = devTexts("SF_TCVEH_EN_OVER_ROWS", 2, "chữ báo vượt 500 dòng")
        batch.attach(over)
        assertOverRows(overRows)
        clearUpload(over, 3)

        val overSize = devTexts("SF_TCVEH_EN_OVER_SIZE", 3, "chữ báo vượt 500 MB")
        batch.attach(heavy)
        if (overSize != null) assertTrue(vehicle.waitUntil(VALIDATE_LIMIT) { overSize.all(vehicle::shows) }, "Bước 3: báo vượt 500 MB")
        assertFalse(vehicle.waitUntil(OPEN_LIMIT) { canValidate() || batch.hasPreview() }, "Bước 3: tệp 501 MB không được nhận")

        validate(full, 4)
        devTexts(RESULT_BOXES, 4, "nhãn 6 box kết quả kiểm tra")?.let { labels ->
            assertEquals(MAX_ROWS, batch.resultBox(labels.first()), "Bước 4: kết quả kiểm tra hiện 500 dòng")
        }
        assertTrue(listOfNotNull(overRows, overSize).flatten().none(vehicle::shows), "Bước 4: không báo vượt giới hạn")
        clearUpload(full, 5)

        validate(duplicated, 5)
        val rows = batch.previewRows()
        assertEquals(listOf("2", "3", "4"), rows.map { it.cells.first() }, "Bước 5: đủ 3 dòng")
        val repeated = rows.filter { it.cells[STATUS] == DUPLICATE }
        assertAll(
            { assertTrue(repeated.isNotEmpty() && repeated.all { it.cells[PLATE] == twice }, "Bước 5: báo $DUPLICATE ở dòng của biển lặp lại") },
            { assertTrue(repeated.all { row -> OTHER_ROW.containsMatchIn(row.cells[ERROR].replace(twice, "")) || twice in row.cells[ERROR] }, "Bước 5: lỗi nêu dòng hoặc biển bị trùng") },
            { assertEquals(READY, rows.last().cells[STATUS], "Bước 5: dòng 4") },
        )
        clearUpload(duplicated, 6)
        val saved = whitelist(6)
        assertEquals(emptyList<String>(), (plates + twice + once).filter { VehicleWhitelistSpec.find(saved, it) != null }, "Bước 6: API không có xe của 4 tệp")
        finishWithBlockers()
    }

    private fun canValidate(): Boolean = batch.canPress(VehicleBatchPage.Action.VALIDATE)

    /** Web có thể báo ngay khi chọn tệp hoặc sau khi bấm Validate File. */
    private fun assertOverRows(texts: List<String>?) {
        fun reported() = texts != null && texts.all(vehicle::shows)
        vehicle.waitUntil { reported() || canValidate() }
        if (!reported() && canValidate()) {
            batch.press(VehicleBatchPage.Action.VALIDATE)
            vehicle.waitUntil(VALIDATE_LIMIT) { reported() || batch.hasPreview() }
        }
        if (texts != null) assertTrue(vehicle.waitUntil { reported() }, "Bước 2: báo vượt 500 dòng")
        assertTrue(batch.action(VehicleBatchPage.Action.REGISTER)?.enabled != true, "Bước 2: Register Valid Records không bấm được")
    }

    private fun unusedPlates(prefix: String, count: Int): List<String> {
        val saved = whitelist(1)
        return (0 until PLATE_NUMBERS).asSequence().map { prefix + "%04d".format(it) }
            .filter { VehicleWhitelistSpec.find(saved, it) == null }.take(count).toList()
            .also { if (it.size < count) blocked(1, "không đủ $count biển số trống dạng $prefix") }
    }

    @Test
    @Tag("TCVEH_049") @Tag("SecurityPermissionCase")
    @DisplayName("TCVEH_049 Operator xem, tìm được xe; không sửa, không khóa được, API sửa trả 403; không có Export, Delete")
    fun TCVEH_049() {
        requireDefaultOperator()
        val original = requireVehicle(FLEET_PLATE)
        if (original.status != "active") blocked(1, "xe ở $FLEET_PLATE cần Active")
        openModule(Role.OPERATOR)
        openRegistration(SubTab.VEHICLES)
        val row = findVehicle(original.plate, 1)
        assertPageSettled(vehicle, 2)
        val edit = fleet.action(row, Action.EDIT)
        val lock = fleet.lock(row)
        val known = knowsLock(row)
        assertAll(
            { assertEquals(null, fleet.export(), "Bước 2: không có nút Export") },
            { assertFalse(fleet.showsDelete(row), "Bước 2: không có nút Delete, icon thùng rác") },
            { assertTrue(edit?.enabled != true, "Bước 3: bút ẩn hoặc không bấm được") },
            { assertTrue(lock?.enabled != true, "Bước 3: khóa hồ sơ ẩn hoặc không bấm được") },
        )
        if (!known) block("Bước 3 $UNKNOWN_BUTTON")
        onTeardown("hồ sơ của xe ở $FLEET_PLATE ở trạng thái Active") {
            fun active(): Boolean? = readForRestore { api { whitelist() } }?.let { VehicleWhitelistSpec.find(it, original.plate) }?.let { it.status == original.status }
            if (!stays(::active)) {
                reopenModule()
                setLock(original.plate, RegisteredVehiclesPage.ACTIVE, 0)
                assertTrue(returned(::active), "Trả lại: xe ở $FLEET_PLATE chưa về Active")
            }
        }
        val writes = writesDuring {
            if (edit != null) fleet.forceAction(row, Action.EDIT)
            if (lock != null) fleet.pressLock(row)
        }
        assertAll(
            { assertFalse(dialog.isOpen(), "Bước 3: hộp Edit không mở") },
            { assertEquals(emptyList<String>(), writes, "Bước 3: không gửi request sửa, khóa") },
        )
        fleet.openAction(row, Action.VIEW)
        assertTrue(dialog.waitForOpen(), "Bước 4: icon mắt mở thông tin xe")
        assertAll(
            { assertTrue(fleet.editLines().any { original.plate in it }, "Bước 4: thông tin đúng xe đã bấm") },
            { assertEquals(null, fleet.saveState(), "Bước 4: không có nút lưu") },
        )
        fleet.closeEdit()
        assertTrue(vehicle.waitUntil { !dialog.isOpen() }, "Bước 4: hộp đóng")
        assertEditForbidden(original)
        val after = VehicleWhitelistSpec.find(whitelist(6, Role.OPERATOR), original.plate)
        assertNotNull(after, "Bước 6: API vẫn có xe")
        assertAll(
            { assertTrue(original.note == after.note, "Bước 6: Note không đổi") },
            { assertEquals("active", after.status, "Bước 6: trạng thái") },
        )
        if (after.note == null) block("Bước 6 cần dev cho biết trường Note trong response danh sách xe")
        finishWithBlockers()
    }

    /** API nhận sửa thì TC Fail và Note được trả lại bằng token System Admin. */
    private fun assertEditForbidden(original: VehicleWhitelistSpec.Vehicle) {
        val id = original.id ?: blocked(5, "API danh sách xe không có id")
        fun request(note: String) = devCall(API_EDIT_NOTE, 5, mapOf("id" to id, "note" to note))
        val call = request("op $runId") ?: return
        onTeardown("Note của xe ở $FLEET_PLATE") {
            fun restored(): Boolean? = readForRestore { api { whitelist() } }?.let { VehicleWhitelistSpec.find(it, original.plate) }?.let { it.note == original.note }
            if (!stays(::restored)) {
                request(original.note.orEmpty())?.let { api { send(it) } }
                assertTrue(returned(::restored), "Trả lại: Note của xe ở $FLEET_PLATE")
            }
        }
        assertForbidden(call, 5, "API sửa xe")
    }

    private companion object {

        /** Từ chối nội dung. 401, 404, 405 là gọi sai nên không chứng minh quy tắc cấm đổi biển số. */
        val REFUSALS = setOf(400, 403, 409, 422)
        const val PHONE = "0901234567"
        const val WRONG_PLATE = "6OC-1234"
        const val READY_ROWS = 6
        const val WRONG_VALID_TO = "01/01/2026"
        val NO_DATE = setOf("", DASH)
        const val MAX_ROWS = 500
        const val OVER_SIZE = 501L shl 20
        const val PLATE_NUMBERS = 10_000
        const val API_EDIT_NOTE = "SF_TCVEH_API_EDIT_NOTE"
        const val VALIDATE_LIMIT = 30_000L
        const val PLATE = 1
        const val STATUS = 6
        const val ERROR = 7
        const val PALE = 230
        const val READY = "Ready"
        const val RESULT_BOXES = "SF_TCVEH_EN_RESULT_BOXES"
        const val DUPLICATE = "Duplicate Plate"
        const val INVALID = "Invalid Plate Format"
        val OTHER_ROW = Regex("""\b[23]\b""")
        val OPTIONAL = listOf(Field.DRIVER, Field.PHONE, Field.NOTE)
        val CLOCK_TOLERANCE: Duration = Duration.ofMinutes(2)
        val UPDATED: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm:ss")
    }
}
