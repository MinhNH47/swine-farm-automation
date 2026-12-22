package com.nextrobotics.swinefarm.tests.vehicle

import com.nextrobotics.swinefarm.api.client.ApiCall
import com.nextrobotics.swinefarm.api.client.VehicleApiClient
import com.nextrobotics.swinefarm.api.spec.VehicleWhitelistSpec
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

/** Đợt 2: tạo và sửa hồ sơ xe. Xe đã tạo không xóa được, biển số ghi trong log để đưa vào bàn giao. */
@Tag("TCVEH")
class VehicleRecordTest : VehicleTestSupport() {

    @Test
    @Tag("TCVEH_035") @Tag("E2ECase")
    @DisplayName("TCVEH_035 Đăng ký thủ công, để trống ô không bắt buộc, xe hiện Manual, Active")
    fun TCVEH_035() {
        val plate = newPlates("60C-7").single()
        openModule()
        openRegistration()
        val policy = fillForm(plate, "Pickup")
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
            Column.TYPE to "Pickup", Column.VENDOR to VENDOR, Column.GATE to policy.gate, Column.POLICY to policy.allow, Column.METHOD to "Manual",
            Column.VALID_FROM to displayDate(today), Column.VALID_TO to displayDate(FAR_DATE), Column.STATUS to RegisteredVehiclesPage.ACTIVE,
        )
        assertEquals(expected, expected.mapValues { row.text(it.key) }, "Bước 4: dòng $plate")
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
        requireDefaultOperator()
        val plate = newPlates("60C-8").single()
        openModule(Role.OPERATOR)
        openRegistration()
        fillForm(plate, "Truck")
        registerVehicles(listOf(plate), 2, Role.OPERATOR) { registration.pressSubmit() }
        registration.openSubTab(SubTab.VEHICLES)
        assertTrue(fleet.waitForRows(OPEN_LIMIT), "Bước 3: danh sách xe hiện")
        assertEquals(RegisteredVehiclesPage.ACTIVE, findVehicle(plate, 3).text(Column.STATUS), "Bước 3: trạng thái $plate")
    }

    private class Chosen(val gate: String, val allow: String)

    private fun fillForm(plate: String, type: String): Chosen {
        val gate = firstGate()
        val allow = requireConfig("SF_TCVEH_EN_POLICIES").substringBefore('|').trim()
        registration.type(Field.PLATE, plate)
        registration.choose(Field.TYPE, type)
        registration.type(Field.VENDOR, VENDOR)
        registration.choose(Field.POLICY, allow)
        registration.choose(Field.GATE, gate)
        registration.type(Field.VALID_FROM, displayDate(today))
        registration.type(Field.VALID_TO, displayDate(FAR_DATE))
        val expected = mapOf(
            Field.PLATE to plate, Field.TYPE to type, Field.VENDOR to VENDOR, Field.POLICY to allow, Field.GATE to gate,
            Field.VALID_FROM to displayDate(today), Field.VALID_TO to displayDate(FAR_DATE),
        )
        assertEquals(expected, expected.mapValues { registration.value(it.key) }, "Bước 2: các ô nhận giá trị")
        return Chosen(gate, allow)
    }

    /** Cổng đầu tiên, bỏ qua lựa chọn gợi ý (chuỗi rỗng hoặc dạng "Select …"). */
    private fun firstGate(): String =
        registration.options(Field.GATE).firstOrNull { it.isNotEmpty() && !it.startsWith("Select", ignoreCase = true) && it != DASH }
            ?: blocked(2, "ô cổng không có lựa chọn nào")

    @Test
    @Tag("TCVEH_040") @Tag("NegativeCase")
    @DisplayName("TCVEH_040 Kiểm tra file 6 dòng: 3 Ready, trùng biển, sai định dạng, cổng không tồn tại; chưa lưu xe")
    fun TCVEH_040() {
        val file = mixedFile()
        openModule()
        openRegistration(SubTab.BATCH)
        validate(file.path, 2)
        val boxes = devTexts("SF_TCVEH_EN_RESULT_BOXES", 3, "nhãn 6 box: tổng, hợp lệ, lỗi, trùng, sai định dạng, sẵn sàng")
        if (boxes != null) assertEquals(listOf(6, 3, 3, 1, 1, 3), boxes.map(batch::resultBox), "Bước 3: số ở 6 box")
        assertDevText("SF_TCVEH_EN_PREVIEW_HEADERS", batch.previewHeaders(), 4, "9 cột bảng xem trước")
        val rows = batch.previewRows()
        assertEquals((2..7).map(Int::toString), rows.map { it.cells.first() }, "Bước 5: số dòng file")
        assertAll(
            { rows.take(3).forEachIndexed { index, row ->
                assertEquals(READY, row.cells[STATUS], "Bước 5: dòng ${index + 2}")
                assertEquals(DASH, row.cells[ERROR], "Bước 5: lỗi dòng ${index + 2}")
                assertTrue(row.background.a > 0 && row.background.g > row.background.r && row.background.r >= PALE, "Bước 5: dòng ${index + 2} nền xanh rất nhạt")
                assertLabel(index, READY, GREEN_TAG)
            } },
            { assertEquals(listOf(DUPLICATE, INVALID, UNKNOWN_GATE), rows.drop(3).map { it.cells[STATUS] }, "Bước 5: nhãn dòng 5, 6, 7") },
            { assertLabel(3, DUPLICATE, RED_TAG) },
            { assertLabel(4, INVALID, RED_TAG) },
            { assertLabel(5, UNKNOWN_GATE, ORANGE_TAG) },
            { file.rejected.zip(rows.drop(3)).forEach { (wrong, row) -> assertTrue(wrong.shown in row.cells[ERROR], "Bước 5: lỗi dòng ${row.cells.first()} ghi ${wrong.shown}") } },
            { assertTrue(rows[5].cells[ERROR].let { "date" in it.lowercase() || WRONG_DATE in it || "valid_from" in it }, "Bước 5: dòng 7 ghi lỗi ngày") },
            { rows.drop(3).forEach { assertColor("#E7000B", it.errorColor, "Bước 5: chữ lỗi dòng ${it.cells.first()}") } },
            { assertEquals("Register Valid Records (3)", batch.action(VehicleBatchPage.Action.REGISTER)?.text, "Bước 5: nút đăng ký") },
        )
        val saved = whitelist(6)
        assertEquals(emptyList<String>(), file.valid.filter { VehicleWhitelistSpec.find(saved, it) != null }, "Bước 6: chưa lưu xe hợp lệ nào")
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
    @DisplayName("TCVEH_041 Chỉ đăng ký dòng Ready, đúng chính sách theo file; báo cáo lỗi 3 dòng; Clear Upload")
    fun TCVEH_041() {
        val (allow, deny) = requirePolicies("SF_TCVEH_EN_POLICIES")
        val file = mixedFile()
        openModule()
        openRegistration(SubTab.BATCH)
        validate(file.path, 1)
        assertEquals(file.valid, readyPlates(), "Bước 1: 3 dòng Ready")
        assertEquals("Register Valid Records (3)", batch.action(VehicleBatchPage.Action.REGISTER)?.text, "Bước 2: nút đăng ký")
        val before = VehicleWhitelistSpec.vehicles(whitelist(2)).map { it.plate }
        registerVehicles(file.valid, 2) { batch.press(VehicleBatchPage.Action.REGISTER) }
        val after = whitelist(2)
        assertEquals(file.valid.toSet(), VehicleWhitelistSpec.vehicles(after).map { it.plate }.toSet() - before.toSet(), "Bước 2: dòng lỗi không đăng ký")

        val report = batch.downloadErrorReport(DOWNLOAD_LIMIT).singleOrNull()
        assertNotNull(report, "Bước 3: tải về đúng một báo cáo")
        val lines = SampleFiles.parseCsv(report.text()).drop(1)
        assertEquals(file.rejected.size, lines.size, "Bước 3: báo cáo chỉ có 3 dòng lỗi")
        assertAll(file.rejected.mapIndexed { index, wrong ->
            Executable {
                val number = (index + 5).toString()
                val line = lines.firstOrNull { number in it && wrong.plate in it }
                assertNotNull(line, "Bước 3: báo cáo có dòng $number, biển ${wrong.plate}")
                assertTrue(line.any { cell -> cell.isNotBlank() && cell != number && cell !in wrong.cells }, "Bước 3: dòng $number kèm lý do")
            }
        })

        batch.press(VehicleBatchPage.Action.CLEAR)
        assertTrue(vehicle.waitUntil { batch.fileFrame(file.path.fileName.toString()) == null && !batch.hasPreview() }, "Bước 4: file và kết quả kiểm tra không còn")
        registration.openSubTab(SubTab.VEHICLES)
        assertTrue(fleet.waitForRows(OPEN_LIMIT), "Bước 5: danh sách xe hiện")
        assertListed("61A-", file.valid, 5, listOf(allow, allow, deny))
        assertSaved(file.valid, listOf(allow, allow, deny), 6, Role.SYSTEM_ADMIN)
        finishWithBlockers()
    }

    @Test
    @Tag("TCVEH_042") @Tag("SecurityPermissionCase")
    @DisplayName("TCVEH_042 Operator tải mẫu, kiểm tra file và đăng ký hàng loạt 2 xe")
    fun TCVEH_042() {
        requireDefaultOperator()
        val plates = newPlates("61B-1", "61B-2")
        val (allowInFile, _) = requirePolicies("SF_TCVEH_CSV_POLICIES")
        val (allow, _) = requirePolicies("SF_TCVEH_EN_POLICIES")
        val path = SampleFiles.csv(files, "vehicles_op_$runId.csv", listOf(VehicleBatchPage.COLUMNS) + plates.map { validRow(it, allowInFile) })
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
        val rows = assertListed("61B-", plates, 5, listOf(allow, allow))
        devTexts("SF_TCVEH_EN_FILE_METHOD", 5, "nhãn phương thức đăng ký theo file")?.let { (method) ->
            assertTrue(rows.all { it.text(Column.METHOD) == method }, "Bước 5: phương thức đăng ký theo file")
        }
        assertSaved(plates, listOf(allow, allow), 6, Role.OPERATOR)
        finishWithBlockers()
    }

    private class Rejected(val cells: List<String>, val shown: String) {
        val plate: String get() = cells.first()
    }

    private class MixedFile(val path: Path, val valid: List<String>, val rejected: List<Rejected>)

    /** File của TCVEH_040, 041: dòng 2–4 hợp lệ (dòng 4 thuộc Danh sách từ chối), dòng 5 trùng, dòng 6 sai định dạng, dòng 7 sai cổng và ngày. */
    private fun mixedFile(): MixedFile {
        val (allow, deny) = requirePolicies("SF_TCVEH_CSV_POLICIES")
        val duplicate = requireVehicle(FLEET_PLATE).plate
        val plates = newPlates("61A-1", "61A-2", "61A-3", "61A-4")
        val valid = plates.take(3)
        val rejected = listOf(
            Rejected(validRow(duplicate, allow), duplicate),
            Rejected(validRow(WRONG_PLATE, allow), WRONG_PLATE),
            Rejected(validRow(plates.last(), allow, gate = WRONG_GATE, from = WRONG_DATE), WRONG_GATE),
        )
        val rows = listOf(validRow(valid[0], allow), validRow(valid[1], allow), validRow(valid[2], deny)) + rejected.map { it.cells }
        return MixedFile(SampleFiles.csv(files, "vehicles_$runId.csv", listOf(VehicleBatchPage.COLUMNS) + rows), valid, rejected)
    }

    private fun validRow(plate: String, policy: String, gate: String = requireConfig("SF_TCVEH_CSV_GATE"), from: String = displayDate(today)) =
        listOf(plate, "Truck", VENDOR, DRIVER, PHONE, gate, policy, from, displayDate(FAR_DATE), "")

    private fun requirePolicies(key: String): List<String> = requireConfig(key).split('|').map(String::trim)
        .also { if (it.size != 2) blocked(1, "$key cần 2 giá trị: Danh sách cho phép|Danh sách từ chối") }

    private fun validate(file: Path, step: Int) {
        batch.attach(file)
        assertTrue(batch.waitForFile(file.fileName.toString()), "Bước $step: ô file hiện tên file")
        batch.press(VehicleBatchPage.Action.VALIDATE)
        assertTrue(batch.waitForPreview(VALIDATE_LIMIT), "Bước $step: có kết quả kiểm tra trong 30 giây")
    }

    private fun readyPlates(): List<String> = batch.previewRows().filter { it.cells[STATUS] == READY }.map { it.cells[PLATE] }

    private fun assertListed(prefix: String, plates: List<String>, step: Int, policies: List<String>): List<RegisteredVehiclesPage.Vehicle> {
        fleet.search(prefix)
        fun rows() = plates.mapNotNull { plate -> fleet.rows().singleOrNull { it.text(Column.PLATE) == plate } }
        assertTrue(vehicle.waitUntil { rows().size == plates.size }, "Bước $step: tìm $prefix có đủ ${plates.size} xe")
        val rows = rows()
        assertAll(
            { assertTrue(rows.all { it.text(Column.STATUS) == RegisteredVehiclesPage.ACTIVE }, "Bước $step: các xe Active") },
            { assertEquals(policies, rows.map { it.text(Column.POLICY) }, "Bước $step: chính sách từng xe") },
        )
        return rows
    }

    /**
     * Giá trị chính sách trên API chưa rõ, nên kiểm xe cùng chính sách có cùng giá trị và khác chính sách thì khác giá trị;
     * nhãn từng xe đã kiểm ở bảng.
     */
    private fun assertSaved(plates: List<String>, policies: List<String>, step: Int, role: Role) {
        val result = whitelist(step, role)
        val vehicles = plates.mapNotNull { VehicleWhitelistSpec.find(result, it) }
        val fields = mapOf("chính sách" to vehicles.map { it.accessPolicy }, "cổng" to vehicles.map { it.gate }, "điện thoại" to vehicles.map { it.phone }, "Valid from" to vehicles.map { it.validFrom })
        fields.filterValues { null in it }.keys.forEach { block("Bước $step cần dev cho biết trường $it trong response danh sách xe") }
        fun <T : Any> each(values: List<T?>, what: String, matches: (T) -> Boolean) =
            values.filterNotNull().forEach { assertTrue(matches(it), "Bước $step: $what đang là $it") }
        val gateName = requireConfig("SF_TCVEH_CSV_GATE")
        assertAll(
            { each(vehicles.map { it.gate }, "cổng") { it.equals(gateName, ignoreCase = true) } },
            { each(vehicles.map { it.phone }, "điện thoại") { it == PHONE } },
            { each(vehicles.map { it.validFrom }, "Valid from") { isDate(it, today) } },
            { if (null !in fields.getValue("chính sách")) {
                val saved = vehicles.map { it.accessPolicy }
                assertEquals(policies.map(policies::indexOf), saved.map(saved::indexOf), "Bước $step: chính sách từng xe theo file, đang là $saved")
            } },
        )
        assertAll(plates.map { plate ->
            Executable {
                val saved = VehicleWhitelistSpec.find(result, plate)
                assertNotNull(saved, "Bước $step: API có xe $plate")
                assertEquals(listOf(VENDOR, DRIVER, "active"), listOf(saved.vendor, saved.driver, saved.status), "Bước $step: dữ liệu $plate")
                assertTrue(saved.vehicleType.equals("Truck", ignoreCase = true), "Bước $step: loại xe $plate")
                assertTrue(isDate(saved.validTo, FAR_DATE), "Bước $step: Valid to $plate")
            }
        })
    }

    @Test
    @Tag("TCVEH_047") @Tag("E2ECase")
    @DisplayName("TCVEH_047 Xe Expired sửa Valid to thành Active; ngày trống, ngày sai không lưu; API không đổi được biển số")
    fun TCVEH_047() {
        val plate = requireConfig("SF_TCVEH_EXPIRED_PLATE")
        val original = requireVehicle(plate)
        val id = original.id ?: blocked(1, "API danh sách xe không có id")
        if (original.status != "expired") blocked(1, "xe $plate cần Expired")
        openModule()
        openRegistration(SubTab.VEHICLES)
        val row = findVehicle(plate, 1)
        val validTo = row.text(Column.VALID_TO)
        assertAll(
            { assertEquals(RegisteredVehiclesPage.EXPIRED, row.text(Column.STATUS), "Bước 1: trạng thái") },
            { assertEquals(FADED, fleet.opacity(row), 0.01, "Bước 1: dòng mờ") },
        )
        onTeardown("Valid to $validTo của $plate") { expireAgain(plate, validTo) }
        openEdit(row, 2)
        fun assertRejected(step: Int, what: String) {
            fleet.saveEdit()
            assertTrue(vehicle.waitUntil { fleet.editError(EditField.VALID_TO) != null }, "Bước $step: ô Valid to báo lỗi khi $what")
            assertAll(
                { assertTrue(dialog.isOpen(), "Bước $step: hộp còn mở") },
                { assertEquals(original.validTo, VehicleWhitelistSpec.find(whitelist(step), plate)?.validTo, "Bước $step: không lưu") },
            )
        }
        fleet.typeEdit(EditField.VALID_TO, "")
        assertRejected(2, "để trống")
        fleet.typeEdit(EditField.VALID_TO, WRONG_VALID_TO)
        assertRejected(3, "trước Valid from")
        fleet.typeEdit(EditField.VALID_TO, displayDate(FAR_DATE))
        val pressed = Instant.now()
        clearNetwork()
        fleet.saveEdit()
        assertTrue(vehicle.waitUntil { !dialog.isOpen() }, "Bước 4: hộp đóng")
        val save = startedRequests().lastOrNull { it.path.startsWith("${VehicleApiClient.WHITELIST}/") && it.method != "GET" }
        assertTrue(vehicle.waitUntil { findVehicle(plate, 4).text(Column.STATUS) == RegisteredVehiclesPage.ACTIVE }, "Bước 4: xe về Active")
        val updated = findVehicle(plate, 4)
        val time = updated.text(Column.UPDATED)
        assertTrue(time.matches(UPDATED_TIME), "Bước 4: Cập nhật cuối dạng dd/mm/yyyy hh:mm:ss")
        val moment = LocalDateTime.parse(time, UPDATED).atZone(TimeText.VN_ZONE).toInstant()
        assertAll(
            { assertEquals(displayDate(FAR_DATE), updated.text(Column.VALID_TO), "Bước 4: Valid to") },
            { assertTrue(Duration.between(pressed, moment).abs() <= CLOCK_TOLERANCE, "Bước 4: Cập nhật cuối là lúc vừa lưu") },
            { assertEquals("active", VehicleWhitelistSpec.find(whitelist(5), plate)?.status, "Bước 5: API trả xe Active") },
        )
        // Dùng đúng endpoint mà nút Save vừa gọi. PUT cần đủ mọi trường, gửi thiếu có thể làm mất dữ liệu xe.
        val field = original.plateField
        if (save?.method == "PATCH" && field != null) assertPlateLocked(id, plate, field, save.path)
        else block("Bước 6 cần dev cung cấp API sửa một trường của xe, web đang lưu bằng ${save?.method}")
        finishWithBlockers()
    }

    private fun assertPlateLocked(id: String, plate: String, field: String, path: String) {
        fun change(value: String) = api { send(ApiCall("PATCH", path, """{"$field":"$value"}""")) }
        val other = newPlates("60C-9").single()
        onTeardown("biển số $plate") {
            if (plateOf(id) != plate) {
                change(plate)
                assertEquals(plate, plateOf(id), "Trả lại: biển số của xe $id")
            }
        }
        val result = change(other)
        assertAll(
            { assertTrue(result.isSuccess || result.status in REFUSALS, "Bước 6: API từ chối đổi biển hoặc bỏ qua plate, đang trả ${result.status}") },
            { assertEquals(plate, plateOf(id), "Bước 6: biển số không đổi") },
        )
    }

    private fun plateOf(id: String): String? = VehicleWhitelistSpec.vehicles(whitelist(6)).firstOrNull { it.id == id }?.plate

    /** TC không yêu cầu trả xe về Expired: chỉ cố trả để lần chạy sau dùng lại, web không cho lưu ngày đã qua thì ghi log. */
    private fun expireAgain(plate: String, validTo: String) {
        vehicle.reload()
        openRegistration(SubTab.VEHICLES, 0)
        val row = findVehicle(plate, 0)
        if (row.text(Column.VALID_TO) == validTo) return
        openEdit(row, 0)
        fleet.typeEdit(EditField.VALID_TO, validTo)
        fleet.saveEdit()
        if (!vehicle.waitUntil { VehicleWhitelistSpec.find(whitelist(0), plate)?.status == "expired" }) {
            log.warn("Xe {} chưa về Expired, cần xe Expired khác cho lần chạy sau", plate)
        }
    }

    /** Hộp Edit theo TCVEH_046 không có ô Note: thiếu ô thì Blocked ở bước 3, không đổi sang ô khác. */
    @Test
    @Tag("TCVEH_049") @Tag("SecurityPermissionCase")
    @DisplayName("TCVEH_049 Operator tìm và sửa xe được, không xuất được danh sách, không có thao tác xóa")
    fun TCVEH_049() {
        requireDefaultOperator()
        requireVehicle(FLEET_PLATE)
        openModule(Role.OPERATOR)
        openRegistration(SubTab.VEHICLES)
        val row = findVehicle(FLEET_PLATE, 1)
        val export = fleet.export()
        assertNotNull(export, "Bước 2: nút Export hiện")
        clearNetwork()
        val downloads = fleet.pressExport(NO_DOWNLOAD_WINDOW)
        val requests = startedRequests().map { it.path }.filter { "export" in it.lowercase() }
        assertAll(
            { assertTrue(export.dimmed && !export.enabled, "Bước 2: Export mờ, không bấm được") },
            { assertEquals(0, downloads.size, "Bước 2: không có tệp tải về") },
            { assertEquals(emptyList<String>(), requests, "Bước 2: không gửi request xuất") },
            { assertFalse(fleet.offersDelete(row), "Bước 4: không có nút Delete") },
        )
        devCall("SF_TCVEH_API_LIST_EXPORT", 2)?.let { assertForbidden(it, 2, "API xuất danh sách xe") }
        openEdit(row, 3)
        if (!fleet.hasEditField(EditField.NOTE)) {
            block("Bước 3 cần ô Note ở hộp Edit, danh sách ô của TCVEH_046 không có")
            finishWithBlockers()
            return
        }
        val original = fleet.editValue(EditField.NOTE)
        onTeardown("Note của $FLEET_PLATE") {
            vehicle.reload()
            openRegistration(SubTab.VEHICLES, 0)
            openEdit(findVehicle(FLEET_PLATE, 0), 0)
            if (fleet.editValue(EditField.NOTE) != original) saveNote(original, 0) else dialog.cancel()
        }
        saveNote("TCVEH $runId", 3)
        assertNote("TCVEH $runId")
        saveNote(original, 3)
        assertNote(original)
        dialog.cancel()
        finishWithBlockers()
    }

    private fun saveNote(text: String, step: Int) {
        fleet.typeEdit(EditField.NOTE, text)
        fleet.saveEdit()
        assertTrue(vehicle.waitUntil { !dialog.isOpen() }, "Bước $step: lưu được, hộp đóng")
    }

    private fun assertNote(text: String) {
        fleet.openAction(findVehicle(FLEET_PLATE, 3), Action.EDIT)
        assertTrue(dialog.waitForOpen(), "Bước 3: mở lại hộp Edit")
        assertEquals(text, fleet.editValue(EditField.NOTE), "Bước 3: Note đã lưu")
    }

    private companion object {

        /** Từ chối nội dung. 401, 404, 405 là gọi sai nên không chứng minh quy tắc cấm đổi biển số. */
        val REFUSALS = setOf(400, 403, 409, 422)
        const val PHONE = "0901234567"
        const val WRONG_PLATE = "6OC-1234"
        const val WRONG_GATE = "Back Gate"
        const val WRONG_DATE = "2026-06-01"
        const val WRONG_VALID_TO = "01/01/2026"
        const val VALIDATE_LIMIT = 30_000L
        const val PLATE = 1
        const val STATUS = 7
        const val ERROR = 8
        const val PALE = 230
        const val READY = "Ready"
        const val DUPLICATE = "Duplicate Plate"
        const val INVALID = "Invalid Plate Format"
        const val UNKNOWN_GATE = "Unknown Gate"
        val OPTIONAL = listOf(Field.DRIVER, Field.PHONE, Field.NOTE)
        val CLOCK_TOLERANCE: Duration = Duration.ofMinutes(2)
        val UPDATED: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm:ss")
    }
}
