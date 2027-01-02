package com.nextrobotics.swinefarm.tests.security

import com.nextrobotics.swinefarm.core.base.BasePage
import com.nextrobotics.swinefarm.core.utils.TimeText.VN_ZONE
import com.nextrobotics.swinefarm.pages.camera.CameraManagementPage
import com.nextrobotics.swinefarm.pages.camera.CameraWizardPage
import com.nextrobotics.swinefarm.pages.common.ConfirmDialogPage
import com.nextrobotics.swinefarm.pages.common.LoginPage
import com.nextrobotics.swinefarm.pages.face.FaceAccessPage
import com.nextrobotics.swinefarm.pages.face.FaceCapturePage
import com.nextrobotics.swinefarm.pages.face.FaceProfilesPage
import com.nextrobotics.swinefarm.pages.face.FaceRegistrationPage
import com.nextrobotics.swinefarm.pages.fmon.ActiveZonePage
import com.nextrobotics.swinefarm.pages.pig.PigCountingPage
import com.nextrobotics.swinefarm.pages.ppe.PpePage
import com.nextrobotics.swinefarm.pages.user.PermissionGroupsPage
import com.nextrobotics.swinefarm.pages.user.UserFormPage
import com.nextrobotics.swinefarm.pages.user.UserManagementPage
import com.nextrobotics.swinefarm.pages.vehicle.RegisteredVehiclesPage
import com.nextrobotics.swinefarm.pages.vehicle.VehicleAccessPage
import com.nextrobotics.swinefarm.pages.vehicle.VehicleRegistrationPage
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.assertNotNull
import java.nio.file.Path
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** Thao tác trong đúng tab đã đăng nhập. Mỗi lần bấm lưu đi qua bộ ghi giờ của ca. */
internal class AuditWorkflowUi(
    private val admin: LoginPage,
    private val manager: LoginPage,
    private val fixture: Map<String, String>,
    private val execute: (String, () -> Unit) -> Unit,
) {
    private val from = LocalDate.now(VN_ZONE).format(DATE)
    private val until = LocalDate.now(VN_ZONE).plusDays(7).format(DATE)
    private fun setting(key: String) = fixture.getValue(key)

    fun person() {
        val person = setting("person")
        val face = manager.onSameTab(::FaceAccessPage)
        val form = manager.onSameTab(::FaceRegistrationPage)
        val capture = manager.onSameTab(::FaceCapturePage)
        val profiles = manager.onSameTab(::FaceProfilesPage)
        val confirm = manager.onSameTab { tab -> ConfirmDialogPage(tab = tab) }
        face.navigate(FaceAccessPage.PATH)
        face.openTab(FaceAccessPage.Tab.REGISTRATION)
        form.openSubTab(FaceRegistrationPage.SubTab.MANUAL)
        assertTrue(form.waitForForm(LIMIT), "Bước 2: mở form đăng ký khuôn mặt")
        form.type(FaceRegistrationPage.Field.FULL_NAME, person)
        form.choose(FaceRegistrationPage.Field.ROLE, setting("faceRole"))
        form.choose(FaceRegistrationPage.Field.GATE, setting("faceGate"))
        form.type(FaceRegistrationPage.Field.VALID_FROM, from)
        form.type(FaceRegistrationPage.Field.VALID_TO, until)
        assertTrue(capture.acceptsUpload(), "Bước 2: đăng ký trên UI hỗ trợ tải ảnh fixture")
        capture.upload(Path.of(setting("facePhoto")))
        assertTrue(form.waitUntil(LIMIT) { form.submit()?.enabled == true && capture.showsPhoto() },
            "Bước 2: ảnh fixture được nhận, nút đăng ký khả dụng")
        execute("personCreate", form::pressSubmit)

        form.openSubTab(FaceRegistrationPage.SubTab.PROFILES)
        profiles.searchFor(person)
        fun row() = unique(profiles, 2, "hồ sơ FaceID của lượt") {
            profiles.rows().filter { it.text(FaceProfilesPage.Column.FULL_NAME) == person }
        }
        profiles.pressEdit(row())
        assertTrue(confirm.waitForOpen(), "Bước 2: hộp sửa hồ sơ FaceID mở")
        val description = setting("description")
        profiles.typeEdit(FaceProfilesPage.EditField.DESCRIPTION, description)
        execute("personEdit", profiles::saveEdit)
        assertTrue(profiles.waitUntil(LIMIT) {
            profiles.rows().singleOrNull { it.text(FaceProfilesPage.Column.FULL_NAME) == person }
                ?.text(FaceProfilesPage.Column.DESCRIPTION) == description
        }, "Bước 2: Description đã đổi trên đúng hồ sơ")

        execute("personLock") {
            assertTrue(profiles.pressAction(row(), setting("faceLock")), "Bước 2: bấm khóa hồ sơ FaceID của lượt")
            acceptLock(confirm, setting("faceLockConfirm")) { row().text(FaceProfilesPage.Column.STATUS) == FaceProfilesPage.DISABLED }
        }
        assertTrue(profiles.waitUntil { row().text(FaceProfilesPage.Column.STATUS) == FaceProfilesPage.DISABLED },
            "Bước 2: hồ sơ FaceID đã khóa")
    }

    fun vehicle() {
        val plate = setting("vehicle")
        val app = manager.onSameTab(::VehicleAccessPage)
        val form = manager.onSameTab(::VehicleRegistrationPage)
        val list = manager.onSameTab(::RegisteredVehiclesPage)
        val confirm = manager.onSameTab { tab -> ConfirmDialogPage(tab = tab) }
        app.navigate(VehicleAccessPage.PATH)
        app.openTab(VehicleAccessPage.Tab.REGISTRATION)
        form.openSubTab(VehicleRegistrationPage.SubTab.MANUAL)
        assertTrue(form.waitForForm(LIMIT), "Bước 3: mở form đăng ký xe")
        form.type(VehicleRegistrationPage.Field.PLATE, plate)
        form.choose(VehicleRegistrationPage.Field.TYPE, setting("vehicleType"))
        form.type(VehicleRegistrationPage.Field.VENDOR, VENDOR)
        form.type(VehicleRegistrationPage.Field.DRIVER, INITIAL_DRIVER)
        form.choose(VehicleRegistrationPage.Field.GATE, setting("vehicleGate"))
        form.type(VehicleRegistrationPage.Field.VALID_FROM, from)
        form.type(VehicleRegistrationPage.Field.VALID_TO, until)
        assertTrue(form.waitUntil { form.submit()?.enabled == true }, "Bước 3: form xe hợp lệ")
        execute("vehicleCreate", form::pressSubmit)

        form.openSubTab(VehicleRegistrationPage.SubTab.VEHICLES)
        list.searchFor(plate)
        fun row() = unique(list, 3, "hồ sơ xe của lượt") {
            list.rows().filter { it.text(RegisteredVehiclesPage.Column.PLATE) == plate }
        }
        list.openAction(row(), RegisteredVehiclesPage.Action.EDIT)
        assertTrue(confirm.waitForOpen(), "Bước 3: hiện hộp sửa xe")
        list.typeEdit(RegisteredVehiclesPage.EditField.DRIVER, setting("editedDriver"))
        execute("vehicleEdit", list::saveEdit)
        assertTrue(list.waitUntil {
            list.rows().singleOrNull { it.text(RegisteredVehiclesPage.Column.PLATE) == plate }
                ?.text(RegisteredVehiclesPage.Column.DRIVER) == setting("editedDriver")
        }, "Bước 3: Driver đã lưu trên đúng xe")
        execute("vehicleLock") {
            list.pressLock(row())
            acceptLock(confirm, setting("vehicleLockConfirm")) {
                row().text(RegisteredVehiclesPage.Column.STATUS) == RegisteredVehiclesPage.DISABLED
            }
        }
        assertTrue(list.waitUntil { row().text(RegisteredVehiclesPage.Column.STATUS) == RegisteredVehiclesPage.DISABLED },
            "Bước 3: xe QA đã khóa")
    }

    fun account() {
        val email = setting("user")
        val page = admin.onSameTab(::UserManagementPage)
        val form = admin.onSameTab(::UserFormPage)
        page.navigate(UserManagementPage.PATH)
        page.openTab(UserManagementPage.Tab.USERS)
        page.openAdd()
        assertTrue(form.waitUntil { form.isOpen() }, "Bước 4: mở Add User")
        form.fill(UserFormPage.Field.NAME, setting("initialUserName"))
        form.fill(UserFormPage.Field.EMAIL, email)
        assertTrue(form.openGroups().any { it.text == OPERATOR }, "Bước 4: Add User có nhóm Operator")
        form.chooseGroup(OPERATOR)
        form.fill(UserFormPage.Field.PASSWORD, setting("temporaryPassword"))
        execute("userCreate", form::submit)
        page.search(email)
        val added = unique(page, 4, "tài khoản QA vừa thêm") { page.rows().filter { it.email == email } }
        assertEquals(OPERATOR, added.group, "Bước 4: tài khoản mới thuộc nhóm Operator")

        page.clickAction(email, UserManagementPage.Action.EDIT)
        assertTrue(form.waitUntil { form.isOpen() }, "Bước 4: mở hộp sửa tài khoản vừa tạo")
        assertTrue(form.value(UserFormPage.Field.EMAIL) == email, "Bước 4: hộp sửa đúng tài khoản QA")
        form.fill(UserFormPage.Field.NAME, setting("editedUserName"))
        execute("userEdit", form::submit)
        assertTrue(page.waitUntil { page.rows().singleOrNull { it.email == email }?.name == setting("editedUserName") },
            "Bước 4: họ tên tài khoản đã đổi")
        execute("userDelete") {
            assertTrue(page.deleteConfirmed(email, setting("userDeleteTemplate"), setting("userDeleteConfirm"), setting("cancel")),
                "Bước 4: xác nhận xóa đúng tài khoản vừa tạo")
        }
        assertTrue(page.waitUntil { page.rows().none { it.email == email } }, "Bước 4: tài khoản không còn trong danh sách")

        page.openTab(UserManagementPage.Tab.GROUPS)
        val groups = admin.onSameTab(::PermissionGroupsPage)
        val operatorColumn = PermissionGroupsPage.GROUPS_EN.indexOf(OPERATOR)
        assertTrue(groups.waitUntil { groups.canEditColumn(operatorColumn) }, "Bước 4: có nút sửa đúng nhóm Operator")
        groups.clickColumnIcon(operatorColumn)
        assertTrue(groups.waitUntil { groups.dialogOpen() }, "Bước 4: mở hộp sửa quyền Operator")
        val original = groups.switches().associate { it.name to it.on }
        val permission = setting("permissionLabel")
        val before = original[permission]
        assertNotNull(before, "Bước 4: có đúng công tắc quyền được chỉ định")
        groups.toggle(permission)
        val changed = groups.switches().associate { it.name to it.on }
        assertEquals(original + (permission to !before), changed, "Bước 4: chỉ đúng một quyền đã đổi")
        execute("operatorPermissionEdit", groups::save)
        assertTrue(groups.waitUntil { !groups.dialogOpen() }, "Bước 4: lưu quyền Operator")
    }

    fun camera() {
        val id = setting("camera")
        val camera = manager.onSameTab(::CameraManagementPage)
        val editor = manager.onSameTab(::CameraWizardPage)
        camera.navigate(CameraManagementPage.PATH)
        assertTrue(camera.waitUntil { camera.editByIdEnabled(id) }, "Bước 5: có nút sửa đúng mã camera QA")
        camera.openEditById(id)
        assertTrue(editor.waitUntil { editor.at(CameraWizardPage.Step.INFO) } && editor.basics().id == id,
            "Bước 5: hộp cấu hình đúng camera")
        val label = setting("cameraDescriptionLabel")
        assertTrue(editor.visibleField(label), "Bước 5: hộp sửa camera có ô mô tả")
        val description = setting("description")
        assertTrue(editor.fieldValue(label) != description, "Bước 5: mô tả test khác ban đầu")
        editor.enterField(label, description)
        CameraWizardPage.Step.entries.drop(1).forEach { step ->
            editor.next()
            assertTrue(editor.waitUntil { editor.at(step) }, "Bước 5: mở bước cấu hình " + step.title)
        }
        execute("cameraEdit", editor::confirm)
        assertTrue(editor.waitUntil { !editor.isOpen() }, "Bước 5: lưu mô tả và đóng hộp")

        val ppe = manager.onSameTab(::PpePage)
        val tool = PpePage.Tool.WORK_ZONE
        val zone = manager.onSameTab { tab -> ActiveZonePage(tool.label, tab) }
        ppe.navigate(PpePage.PATH)
        ppe.openTab(PpePage.Tab.VERIFICATION)
        ppe.choose(PpePage.ZONE, setting("ppeZone"))
        val cameraLabel = setting("ppeCameraLabel")
        assertTrue(ppe.waitUntil { cameraLabel in ppe.options(PpePage.CAMERA) }, "Bước 5: chọn đúng camera PPE đã cấp")
        ppe.choose(PpePage.CAMERA, cameraLabel)
        val ready = zone.openedBy(setting("ppeZoneReadPath").replace("{camera}", id), LIMIT) { ppe.open(tool) }
        assertTrue(ready && zone.waitUntil { zone.title(id) && zone.photo.loaded() }, "Bước 5: hộp Work zone của camera QA có ảnh")
        val existing = zone.shape()
        zone.click(ActiveZonePage.CLEAR)
        val points = setting("ppePoints").split('|').map { point -> point.split(',').map(String::toDouble) }
        for ((x, y) in points) {
            val at = zone.point(x, y)
            assertNotNull(at, "Bước 5: điểm nằm trong ảnh PPE")
            zone.add(at)
        }
        assertTrue(zone.count() == points.size && zone.shape() != null && zone.shape() != existing,
            "Bước 5: vùng mới có đủ đỉnh và khác vùng ban đầu")
        val expected = zone.drawnZone()
        assertNotNull(expected, "Bước 5: đọc được hình vùng trước khi lưu")
        execute("ppeZoneSave") { zone.click(ActiveZonePage.SAVE) }
        if (zone.photo.visibleDialog()) zone.click(ActiveZonePage.CLOSE)
        assertTrue(zone.waitUntil { !zone.photo.visibleDialog() }, "Bước 5: đóng hộp trước khi đọc lại")
        val reopened = zone.openedBy(setting("ppeZoneReadPath").replace("{camera}", id), LIMIT) { ppe.open(tool) }
        assertTrue(reopened && zone.waitUntil { zone.photo.loaded() && zone.drawnZone()?.matches(expected, 2.0) == true },
            "Bước 5: mở lại và thấy đúng vùng PPE mới lưu")
    }

    fun counting() {
        val ui = manager.onSameTab(::PigCountingPage)
        val batch = setting("batch")
        fun start(operation: String) {
            ui.navigate(PigCountingPage.PATH)
            assertTrue(ui.waitUntil { ui.fieldVisible(PigCountingPage.ZONE) }, "Bước 8: mở thao tác đếm")
            ui.choose(PigCountingPage.ZONE, setting("countZone"))
            assertTrue(ui.waitUntil { setting("countCameraLabel") in ui.options(PigCountingPage.CAMERA) },
                "Bước 8: đúng camera đếm QA")
            ui.choose(PigCountingPage.CAMERA, setting("countCameraLabel"))
            assertTrue(!ui.visible(PigCountingPage.RUNNING) && ui.selected(PigCountingPage.CAMERA) == setting("countCameraLabel"),
                "Bước 8: camera QA chưa có phiên đang chạy")
            ui.fill(PigCountingPage.BATCH, batch)
            ui.typeNumber("50")
            ui.choose(PigCountingPage.DIRECTION, PigCountingPage.INBOUND)
            assertTrue(ui.enabled(PigCountingPage.START), "Bước 8: Start khả dụng")
            execute(operation) { ui.press(PigCountingPage.START) }
            assertTrue(ui.waitUntil { ui.visible(PigCountingPage.RUNNING) && ui.value(PigCountingPage.BATCH) == batch },
                "Bước 8: đúng phiên QA đang chạy")
        }

        fun close(action: String, operation: String, confirmation: String) {
            ui.press(action)
            assertTrue(ui.waitUntil { ui.dialogOpen() } && ui.confirmLabel() == confirmation &&
                batch in ui.dialogText() && setting("countCamera") in ui.dialogText(), "Bước 8: hộp xác nhận đúng camera và lô QA")
            ui.typeCode(batch)
            assertTrue(ui.canConfirm(), "Bước 8: nhập đúng mã lô")
            execute(operation, ui::accept)
            assertTrue(ui.waitUntil { !ui.dialogOpen() && !ui.visible(PigCountingPage.RUNNING) },
                "Bước 8: phiên đã dừng")
        }

        start("countStartFirst")
        close(PigCountingPage.STOP, "countStop", setting("countStopConfirm"))
        start("countStartSecond")
        close(PigCountingPage.RESET, "countReset", setting("countResetConfirm"))
    }

    private fun acceptLock(dialog: ConfirmDialogPage, label: String, changed: () -> Boolean) {
        assertTrue(dialog.waitUntil { dialog.isOpen() || changed() }, "Hồ sơ có phản hồi sau thao tác khóa")
        if (dialog.isOpen()) dialog.confirmAction(label)
    }

    private fun <T> unique(view: BasePage, step: Int, what: String, records: () -> List<T>): T {
        assertTrue(view.waitUntil(LIMIT) { records().size == 1 }, "Bước $step: nhận dạng duy nhất $what")
        return records().single()
    }

    companion object {
        const val OPERATOR = "Operator"
        private const val VENDOR = "Wave One QA"
        private const val INITIAL_DRIVER = "Tai xe QA"
        private const val LIMIT = 10_000L
        private val DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy")
    }
}
