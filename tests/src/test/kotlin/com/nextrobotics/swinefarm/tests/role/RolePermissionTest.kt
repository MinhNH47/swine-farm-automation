package com.nextrobotics.swinefarm.tests.role

import com.nextrobotics.swinefarm.api.client.AuthApiClient
import com.nextrobotics.swinefarm.api.client.ConfiguredApiClient
import com.nextrobotics.swinefarm.api.spec.UserListSpec
import com.nextrobotics.swinefarm.api.spec.VehicleWhitelistSpec
import com.nextrobotics.swinefarm.core.config.Credentials
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.pages.camera.CameraManagementPage
import com.nextrobotics.swinefarm.pages.camera.CameraManagementPage.PipelineAction
import com.nextrobotics.swinefarm.pages.camera.CameraWizardPage
import com.nextrobotics.swinefarm.pages.camera.CameraWizardPage.Step
import com.nextrobotics.swinefarm.pages.common.LoginPage
import com.nextrobotics.swinefarm.pages.common.NavBarPage
import com.nextrobotics.swinefarm.pages.events.EventDetailPage
import com.nextrobotics.swinefarm.pages.events.EventsPage
import com.nextrobotics.swinefarm.pages.vehicle.RegisteredVehiclesPage
import com.nextrobotics.swinefarm.pages.vehicle.RegisteredVehiclesPage.Action
import com.nextrobotics.swinefarm.pages.vehicle.RegisteredVehiclesPage.EditField
import com.nextrobotics.swinefarm.pages.vehicle.VehicleAccessPage
import com.nextrobotics.swinefarm.pages.vehicle.VehicleRegistrationPage
import com.nextrobotics.swinefarm.pages.vehicle.VehicleRegistrationPage.Field
import com.nextrobotics.swinefarm.pages.vehicle.VehicleRegistrationPage.SubTab
import com.nextrobotics.swinefarm.tests.support.EventFixtures.Seed
import com.nextrobotics.swinefarm.tests.support.Permission
import com.nextrobotics.swinefarm.tests.support.VehicleFixtures
import com.nextrobotics.swinefarm.tests.support.assertAddCameraOpensNothing
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull

/** Đợt 3: đổi quyền nhóm rồi kiểm tài khoản của nhóm đó ở phiên thứ hai. */
class RolePermissionTest : RolePermissionSupport() {

    @Test
    @Tag("TCROLE_005") @Tag("E2ECase")
    @DisplayName("TCROLE_005 Bật quyền Xử lý sự kiện cho Operator thì đổi được Status, nút pipeline và nút thêm camera vẫn khóa; tắt lại thì về mặc định")
    fun TCROLE_005() {
        openGroups(Permission.HANDLE_EVENTS, 2)
        val camera = serviceCamera()
        val operator = window(Role.OPERATOR)
        val token = browserToken(operator)
        val events = operator.onSameTab(::EventsPage)
        val management = operator.onSameTab(::CameraManagementPage)
        val (e1, e2) = publishEvents(1, "E1", "E2")
        val e2Id = fixtures.seededId(e2, 1)
        val granted = changePermission(Role.OPERATOR, Permission.HANDLE_EVENTS, on = true, step = 3, openStep = 2)
        independently(
            { assertOnlyChanged(granted, 3) },
            {
                openEvents(events, 4, e1)
                assertTrue(events.waitUntil { RESOLVED in events.rowActionNames(e1.marker) }, "Bước 4: dòng E1 có icon tick")
                events.setResolved(e1.marker)
                assertTrue(events.waitForStatus(e1.marker, RESOLVED), "Bước 4: Status dòng E1 đổi sang Resolved")
            },
            { assertStatusChanged(e2Id, e2, token, 5) },
            {
                openList(management, 6)
                requireRunning(camera, 6)
                assertStopLocked(management, camera, 6)
            },
            {
                openList(management, 7)
                assertPageSettled(management, 7)
                assertAddCameraOpensNothing(management, 7)
            },
            {
                val revoked = changePermission(Role.OPERATOR, Permission.HANDLE_EVENTS, on = false, step = 8)
                independently(
                    { assertOnlyChanged(revoked, 8) },
                    { assertPermissionsRestored(9) },
                    {
                        openEvents(events, 10)
                        events.reload()
                        assertTrue(events.waitForRows(OPEN_LIMIT), "Bước 10: bảng có dòng event sau F5")
                        assertPageSettled(events, 10)
                        events.waitUntil(SETTLE) { events.shownActionNames() != setOf(VIEW_EVIDENCE) }
                        assertEquals(setOf(VIEW_EVIDENCE), events.shownActionNames(), "Bước 10: cột Actions chỉ có icon mắt ở mọi dòng")
                    },
                )
            },
        )
    }

    @Test
    @Tag("TCROLE_006") @Tag("E2ECase")
    @DisplayName("TCROLE_006 Tắt quyền Xử lý sự kiện của Pigpro thì mọi tài khoản Pigpro không đổi được Status, vẫn dùng được nút pipeline; bật lại thì về mặc định")
    fun TCROLE_006() {
        val second = secondPigpro()
        openGroups(Permission.HANDLE_EVENTS, 2)
        val camera = serviceCamera()
        val pigpro = window(Role.PIGPRO)
        val events = pigpro.onSameTab(::EventsPage)
        val management = pigpro.onSameTab(::CameraManagementPage)
        val seeds = publishEvents(1, "E1", "E2", "E3")
        val (e1, e2, e3) = seeds
        val (e1Id, e2Id, e3Id) = seeds.map { fixtures.seededId(it, 1) }
        val revoked = changePermission(Role.PIGPRO, Permission.HANDLE_EVENTS, on = false, step = 3, openStep = 2)
        independently(
            { assertOnlyChanged(revoked, 3) },
            {
                openEvents(events, 4, e1)
                independently(
                    { assertNoStatusIcons(events, e1, 4) },
                    {
                        val detail = openDetail(events, e1, e1Id, 5)
                        independently({ assertNoStatusButtons(detail, 5) }, { assertNoteLocked(detail, 5) })
                    },
                )
            },
            {
                assertAll(
                    { assertDenied(changeStatus(e2Id, RESOLVED, second), 6, "Pigpro thứ hai đổi Status") },
                    { assertEquals(listOf(NEW), eventStatuses(6, listOf(e2)), "Bước 6: E2 giữ New") },
                )
            },
            { stopAndStart(management, camera, 7) },
            {
                val granted = changePermission(Role.PIGPRO, Permission.HANDLE_EVENTS, on = true, step = 9)
                independently(
                    { assertOnlyChanged(granted, 9) },
                    { assertStatusChanged(e3Id, e3, second, 10) },
                    { assertPermissionsRestored(11) },
                )
            },
        )
    }

    @Test
    @Tag("TCROLE_007") @Tag("E2ECase")
    @DisplayName("TCROLE_007 Bật một công tắc quản lý camera, pipeline và vùng AI cho Operator thì mở được hộp thêm, sửa được camera, dừng và bật được pipeline; tắt lại thì API trả 403")
    fun TCROLE_007() {
        openGroups(Permission.CAMERAS_AND_AI, 1)
        val camera = serviceCamera()
        val operator = window(Role.OPERATOR)
        val token = browserToken(operator)
        val management = operator.onSameTab(::CameraManagementPage)
        val editor = operator.onSameTab(::CameraWizardPage)
        val name = "$TEST_NAME op $runId"
        var renamed = false
        keepCameraName(camera.id, camera.name)
        val switches = mutableListOf<String>()
        val granted = changePermission(Role.OPERATOR, Permission.CAMERAS_AND_AI, on = true, step = 2, openStep = 1) { switches += switchNames() }
        independently(
            {
                assertEquals(emptyList<String>(), separateCameraSwitches(switches, Permission.entries.map(permissions::nameOf)),
                    "Bước 1: công tắc riêng cho quản lý camera hoặc cấu hình thuật toán AI")
            },
            { assertOnlyChanged(granted, 2) },
            {
                val before = cameras(3).map { it.identity }.toSet()
                openList(management, 3)
                assertTrue(management.addVisible(), "Bước 3: nút thêm camera hiện")
                management.tryAdd()
                assertStep(editor, Step.INFO, 3)
                closeEditor(editor, 4)
                assertEquals(before, cameras(4).map { it.identity }.toSet(), "Bước 4: đóng hộp thêm, không thêm camera")
            },
            {
                openList(management, 4)
                renameCamera(management, editor, camera.id, name, 5)
                renamed = true
            },
            { stopAndStart(management, camera, 6) },
            {
                if (!renamed) blocked(8, "chưa kiểm được tên mới vì Operator chưa sửa được tên ở bước 5")
                independently(
                    { assertEquals(name, cameraName(camera.id, 8, token), "Bước 8: API trả tên mới") },
                    {
                        openList(management, 9)
                        renameCamera(management, editor, camera.id, camera.name, 9)
                    },
                )
            },
            {
                val revoked = changePermission(Role.OPERATOR, Permission.CAMERAS_AND_AI, on = false, step = 10)
                val current = cameraName(camera.id, 11)
                independently(
                    { assertOnlyChanged(revoked, 10) },
                    { assertDenied(renameByApi(camera.id, "$TEST_NAME op2 $runId", token), 11, "Operator sửa tên camera") },
                    { assertEquals(current, cameraName(camera.id, 11), "Bước 11: tên camera không đổi") },
                    { assertPermissionsRestored(12) },
                )
            },
        )
    }

    @Test
    @Tag("TCROLE_010") @Tag("E2ECase")
    @DisplayName("TCROLE_010 Tắt quyền đăng ký hồ sơ của Operator thì không đăng ký được xe, API trả 403; bật lại thì đăng ký được; ở cả hai trạng thái đều không sửa được hồ sơ xe")
    fun TCROLE_010() {
        val registered = requireConfig("SF_TCROLE_REGISTERED_PLATE")
        openGroups(Permission.REGISTER_PROFILES, 1)
        val operator = window(Role.OPERATOR)
        val fleet = operator.onSameTab(::RegisteredVehiclesPage)
        val vehicle = operator.onSameTab(::VehicleAccessPage)
        val form = operator.onSameTab(::VehicleRegistrationPage)
        val records = VehicleFixtures(operator, log, ::tokenOf)
        if (VehicleWhitelistSpec.find(records.whitelist(1), registered)?.status != ACTIVE) blocked(1, "xe $registered phải đang Active")
        val (first, second) = records.newPlates("60C-7", "60C-6")
        val token = browserToken(operator)
        fun assertNotCreated(step: Int) =
            assertEquals(null, VehicleWhitelistSpec.find(records.whitelist(step), first)?.plate, "Bước $step: không có xe $first trên server")

        fun assertRegisterOff(step: Int) =
            permissions.assertApplied(Role.OPERATOR.ordinal, Permission.REGISTER_PROFILES, "false", permissionMatrices(step), step)

        val revoked = changePermission(Role.OPERATOR, Permission.REGISTER_PROFILES, on = false, step = 2, openStep = 1)
        var locked = false
        independently(
            {
                independently(
                    { assertOnlyChanged(revoked, 2) },
                    {
                        reopenRegistration(operator, vehicle, form, 3)
                        fillVehicle(form, first, 3)
                        assertNotNull(form.submit(), "Bước 3: nút Register Vehicle hiện")
                        assertPageSettled(form, 3)
                        assertStaysLocked(form, "Bước 3: nút Register Vehicle không bấm được") { form.submit()?.enabled == true }
                        // Xe không xóa được: nút đã khóa và quyền đã tắt ở API thì mới bấm thử. Request ở bước 5 cũng dùng đúng biển này.
                        assertRegisterOff(3)
                        form.forceSubmit()
                        form.waitUntil(SETTLE) { VehicleWhitelistSpec.find(records.whitelist(3), first) != null }
                        assertNotCreated(3)
                    },
                    {
                        openVehicles(form, fleet, 4)
                        assertEditLocked(fleet, records.find(fleet, registered, 4), 4)
                    },
                    {
                        val call = confirmedCall("SF_TCROLE_API_REGISTER_VEHICLE", 5, vehicleValues(first), "plate")
                        assertRegisterOff(5)
                        assertAll(
                            { assertDenied(ConfiguredApiClient(token, qaOrigin()).use { it.send(call) }, 5, "Operator đăng ký xe $first") },
                            { assertNotCreated(5) },
                        )
                    },
                )
                locked = true
            },
            {
                val granted = changePermission(Role.OPERATOR, Permission.REGISTER_PROFILES, on = true, step = 6)
                independently(
                    { assertOnlyChanged(granted, 6) },
                    {
                        // Xe không xóa được: chỉ tạo khi các bước khóa đã đạt đủ.
                        if (!locked) blocked(7, "chưa đăng ký xe $second vì các bước 2–5 chưa đạt đủ")
                        reopenRegistration(operator, vehicle, form, 7)
                        form.openSubTab(SubTab.MANUAL)
                        fillVehicle(form, second, 7)
                        assertTrue(form.waitUntil { form.submit()?.enabled == true }, "Bước 7: nút Register Vehicle bấm được")
                        records.register(listOf(second), 7, Role.OPERATOR, form::pressSubmit)
                        openVehicles(form, fleet, 8)
                        val row = records.find(fleet, second, 8)
                        independently(
                            { assertEquals(RegisteredVehiclesPage.ACTIVE, row.text(RegisteredVehiclesPage.Column.STATUS), "Bước 8: xe $second Active") },
                            { assertEditLocked(fleet, row, 8) },
                            {
                                if (EditField.entries.any(fleet::hasEditField)) blocked(8, "hộp Edit đang mở nên chưa tìm được xe $first")
                                fleet.search(first)
                                assertTrue(vehicle.waitUntil { fleet.rows().none { VehicleWhitelistSpec.mentions(it.text(RegisteredVehiclesPage.Column.PLATE), second) } },
                                    "Bước 8: bảng lọc lại theo $first")
                                assertFalse(vehicle.waitUntil(SETTLE) { fleet.rows().any { VehicleWhitelistSpec.mentions(it.text(RegisteredVehiclesPage.Column.PLATE), first) } },
                                    "Bước 8: không có xe $first")
                                assertNotCreated(8)
                            },
                        )
                    },
                    { assertPermissionsRestored(9) },
                )
            },
        )
    }

    @Test
    @Tag("TCROLE_011") @Tag("E2ECase")
    @DisplayName("TCROLE_011 Đổi quyền Xử lý sự kiện khi Operator đang mở chi tiết event: sau F5 nút Resolve hiện rồi mất theo quyền, không phải đăng nhập lại")
    fun TCROLE_011() {
        openGroups(Permission.HANDLE_EVENTS, 3)
        val operator = window(Role.OPERATOR)
        val token = browserToken(operator)
        val events = operator.onSameTab(::EventsPage)
        val seeds = publishEvents(1, "E1", "E2")
        val (e1, e2) = seeds
        val (e1Id, e2Id) = seeds.map { fixtures.seededId(it, 1) }
        openEvents(events, 2, e1)
        val detail = openDetail(events, e1, e1Id, 2)
        assertNoStatusButtons(detail, 2)
        fun canResolve() = RESOLVE in detail.actionNames() && !detail.actionDisabled(RESOLVE)
        fun refresh(step: Int) {
            detail.reload()
            assertTrue(detail.waitForContent(OPEN_LIMIT) && detail.waitUntil(OPEN_LIMIT) { detail.actionsVisible() }, "Bước $step: trang chi tiết tải lại sau F5")
            assertTrue(token == browserToken(operator), "Bước $step: phiên cũ còn dùng được, không phải đăng nhập lại")
        }

        val granted = changePermission(Role.OPERATOR, Permission.HANDLE_EVENTS, on = true, step = 3)
        independently(
            { assertOnlyChanged(granted, 3) },
            {
                refresh(4)
                assertTrue(detail.waitUntil(OPEN_LIMIT, ::canResolve), "Bước 4: nút Resolve hiện và bấm được sau F5")
                detail.clickAction(RESOLVE)
                assertTrue(detail.waitForStatus(RESOLVED), "Bước 4: Status đổi sang Resolved")
            },
            {
                events.browserBack()
                assertTrue(events.waitForPath(EventsPage.PATH, OPEN_LIMIT) && events.waitForEvent(e2.marker, OPEN_LIMIT), "Bước 5: về danh sách, có dòng E2")
                openDetail(events, e2, e2Id, 5)
                val canResolveSecond = detail.waitUntil(condition = ::canResolve)
                val revoked = changePermission(Role.OPERATOR, Permission.HANDLE_EVENTS, on = false, step = 6)
                independently(
                    { assertTrue(canResolveSecond, "Bước 5: nút Resolve của E2 bấm được") },
                    { assertOnlyChanged(revoked, 6) },
                    {
                        refresh(7)
                        assertNoStatusButtons(detail, 7)
                        assertTrue(detail.statusIs(NEW), "Bước 7: Status E2 giữ New")
                    },
                    { assertEquals(listOf(RESOLVED, NEW), eventStatuses(8, seeds), "Bước 8: status E1, E2") },
                    { assertPermissionsRestored(9) },
                )
            },
        )
    }

    // ── Bước dùng chung ───────────────────────────────────────────────────────

    /** Dừng service ở bước [step] rồi bật lại ở bước kế tiếp bằng 2 nút trên [view]. */
    private fun stopAndStart(view: CameraManagementPage, camera: ServiceCamera, step: Int) {
        openList(view, step)
        requireRunning(camera, step)
        keepServiceRunning(camera)
        pressService(view, camera, PipelineAction.STOP, step)
        pressService(view, camera, PipelineAction.START, step + 1)
    }

    private fun assertStatusChanged(id: String, seed: Seed, token: String, step: Int) {
        assertEquals(200, changeStatus(id, RESOLVED, token).status, "Bước $step: đổi Status qua API")
        assertEquals(listOf(RESOLVED), eventStatuses(step, listOf(seed)), "Bước $step: status sau khi đổi")
    }

    /** Có nút Note bấm được thì thử bấm, ô nhập vẫn không được mở. */
    private fun assertNoteLocked(detail: EventDetailPage, step: Int) {
        if (NOTE in detail.actionNames() && !detail.actionDisabled(NOTE)) detail.clickAction(NOTE)
        assertFalse(detail.waitUntil(SETTLE) { detail.noteEditorVisible() }, "Bước $step: không mở được ô nhập ghi chú")
    }

    /** Token của tài khoản Pigpro thứ hai; phải khác tài khoản Pigpro chính và thuộc nhóm Pigpro. */
    private fun secondPigpro(): String {
        val credentials = Credentials(requireConfig("SF_PIGPRO2_USER"), requireConfig("SF_PIGPRO2_PASS"))
        val directory = userDirectory()
        val account = directory.find(credentials.username) ?: blocked(1, "SF_PIGPRO2_USER phải có trong GET /api/users")
        if (UserListSpec.roleKey(account.role) != UserListSpec.roleKey(PIGPRO)) blocked(1, "SF_PIGPRO2_USER phải thuộc nhóm $PIGPRO")
        if (account == directory.find(credentialsOf(Role.PIGPRO).username)) blocked(1, "SF_PIGPRO2_USER phải khác SF_PIGPRO_USER")
        return AuthApiClient().use { it.token(credentials) } ?: blocked(1, "SF_PIGPRO2_USER không đăng nhập được")
    }

    /** F5 rồi mở lại form đăng ký xe, để trang nhận quyền mới của tài khoản. */
    private fun reopenRegistration(operator: LoginPage, vehicle: VehicleAccessPage, form: VehicleRegistrationPage, step: Int) {
        operator.reload()
        operator.onSameTab(::NavBarPage).clickMenu(VehicleAccessPage.TITLE_EN)
        assertTrue(vehicle.waitForTitle(VehicleAccessPage.TITLE_EN, OPEN_LIMIT), "Bước $step: mở Vehicle Access Control")
        vehicle.openTab(VehicleAccessPage.Tab.REGISTRATION)
        assertTrue(form.waitForForm(OPEN_LIMIT), "Bước $step: mở tab Vehicle Registration")
    }

    private fun openVehicles(form: VehicleRegistrationPage, fleet: RegisteredVehiclesPage, step: Int) {
        form.openSubTab(SubTab.VEHICLES)
        assertTrue(fleet.waitForRows(OPEN_LIMIT), "Bước $step: mở Registered Vehicles")
    }

    /** Icon bút hiện nhưng khóa, bấm vào không mở hộp Edit. */
    private fun assertEditLocked(fleet: RegisteredVehiclesPage, row: RegisteredVehiclesPage.Vehicle, step: Int) {
        assertNotNull(fleet.action(row, Action.EDIT), "Bước $step: icon bút hiện")
        assertPageSettled(fleet, step)
        assertStaysLocked(fleet, "Bước $step: icon bút không bấm được") { fleet.action(row, Action.EDIT)?.enabled == true }
        fleet.forceAction(row, Action.EDIT)
        assertFalse(fleet.waitUntil(SETTLE) { EditField.entries.any(fleet::hasEditField) }, "Bước $step: không mở hộp Edit")
    }

    private fun fillVehicle(form: VehicleRegistrationPage, plate: String, step: Int) {
        assertTrue(form.waitForForm(OPEN_LIMIT), "Bước $step: form đăng ký hiện")
        form.type(Field.PLATE, plate)
        form.choose(Field.TYPE, TRUCK)
        form.type(Field.VENDOR, VehicleFixtures.VENDOR)
        form.choose(Field.GATE, form.firstGate() ?: blocked(step, "ô cổng không có lựa chọn nào"))
        form.type(Field.VALID_FROM, displayDate(today))
        form.type(Field.VALID_TO, displayDate(FAR_DATE))
    }

    private fun vehicleValues(plate: String): Map<String, String> = mapOf(
        "plate" to plate, "type" to TRUCK, "vendor" to VehicleFixtures.VENDOR,
        "validFrom" to today.toString(), "validTo" to FAR_DATE.toString(),
    )

    private companion object {
        const val PIGPRO = "Pigpro"
        const val NOTE = "Note"
        const val TRUCK = "Truck"
        const val ACTIVE = "active"
    }
}
