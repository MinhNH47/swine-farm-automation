package com.nextrobotics.swinefarm.tests.role

import com.nextrobotics.swinefarm.api.client.UserApiClient
import com.nextrobotics.swinefarm.api.client.CameraApiClient
import com.nextrobotics.swinefarm.api.spec.CameraListSpec
import com.nextrobotics.swinefarm.api.spec.PermissionGroupSpec
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.pages.camera.CameraManagementPage
import com.nextrobotics.swinefarm.pages.common.DeleteControlsPage
import com.nextrobotics.swinefarm.pages.common.EdgeServicesPage
import com.nextrobotics.swinefarm.pages.common.LayoutPage
import com.nextrobotics.swinefarm.pages.common.LoginPage
import com.nextrobotics.swinefarm.pages.common.NavBarPage
import com.nextrobotics.swinefarm.pages.common.NavBarPage.Companion.MENU_EN
import com.nextrobotics.swinefarm.pages.common.OperationLogPage
import com.nextrobotics.swinefarm.pages.common.PigCountingHistoryPage
import com.nextrobotics.swinefarm.pages.events.EventDetailPage
import com.nextrobotics.swinefarm.pages.face.FaceAccessPage
import com.nextrobotics.swinefarm.pages.face.FaceProfilesPage
import com.nextrobotics.swinefarm.pages.face.FaceRegistrationPage
import com.nextrobotics.swinefarm.pages.user.PermissionGroupsPage
import com.nextrobotics.swinefarm.pages.user.UserFormPage
import com.nextrobotics.swinefarm.pages.user.UserManagementPage
import com.nextrobotics.swinefarm.pages.vehicle.RegisteredVehiclesPage
import com.nextrobotics.swinefarm.pages.vehicle.VehicleAccessPage
import com.nextrobotics.swinefarm.pages.vehicle.VehicleGatePage
import com.nextrobotics.swinefarm.pages.vehicle.VehicleRegistrationPage
import com.nextrobotics.swinefarm.tests.support.WaveOneTest
import com.nextrobotics.swinefarm.tests.support.PermissionMatrix
import com.nextrobotics.swinefarm.tests.support.devValues
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull

@Tag("TCROLE")
@Tag("wave1")
class RoleAcceptanceTest : WaveOneTest() {
    private val layout = LayoutPage()
    private val face = FaceAccessPage()
    private val faceForm = FaceRegistrationPage()
    private val faceProfiles = FaceProfilesPage()
    private val vehicles = VehicleAccessPage()
    private val vehicleForm = VehicleRegistrationPage()
    private val vehicleList = RegisteredVehiclesPage()
    private val gate = VehicleGatePage()
    private val history = PigCountingHistoryPage()
    private val event = EventDetailPage()
    private val operations = OperationLogPage()
    private val cameras = CameraManagementPage()
    private val edge = EdgeServicesPage()
    private val users = UserManagementPage()
    private val groups = PermissionGroupsPage()
    private val form = UserFormPage()
    private val removals = DeleteControlsPage()

    override fun checkPreconditions() {
        super.checkPreconditions()
        requireQaAccounts(*Role.entries.toTypedArray())
    }

    @Test
    @Tag("TCROLE_014") @Tag("E2ECase")
    @DisplayName("TCROLE_014 Nghiệm thu đủ bốn nhóm theo ma trận quyền đã ký")
    fun TCROLE_014() {
        val records = AcceptanceDocuments.read(requireConfig("SF_WAVE1_ROLE_SIGNED_MATRIX"),
            requireConfig("SF_WAVE1_ROLE_SUBMITTED_REPORT"))

        val path = requireConfig(AUDIT_PATH)
        val title = requireConfig(AUDIT_TITLE)
        if (!LOCAL_PATH.matches(path) || path in ROUTES.values) blocked(1, "dev cung cấp path riêng của nhật ký thao tác")
        val camera = requireConfig(CAMERA)
        val zone = requireConfig(ZONE)
        val activeEvent = requireConfig(EVENT)
        val eventTypeLabel = requireConfig("SF_WAVE1_ROLE_EVENT_TYPE_LABEL")
        val eventType = requireConfig("SF_WAVE1_ROLE_EVENT_TYPE")
        val service = requireConfig(SERVICE)
        val batch = requireConfig(BATCH)
        val createForm = requireConfig(FORM_LABEL)
        val keys = PermissionMatrix.values(PermissionMatrix.API_KEYS, 10)
        val expectedApi = PermissionMatrix.defaults(keys, devValues(PermissionMatrix.API_LEVELS, 10, Role.entries.size))

        records.check(expectedApi)
        signInQa(Role.SYSTEM_ADMIN, 2)
        val cameras = CameraApiClient(browserToken(loginPage), apiOrigin).use { it.list() }
        assertEquals(200, cameras.status, "Bước 2: danh sách camera QA tải được")
        val cameraFixture = CameraListSpec.managementCameras(cameras).singleOrNull { it.identity == camera }
        if (cameraFixture?.cameraStatus?.equals("online", ignoreCase = true) != true || cameraFixture.pipelines.isNullOrEmpty()) {
            blocked(3, "cần camera fixture Online đã gán AI service")
        }
        var adminMatrix: Map<String, Map<String, String>>? = null
        independently(*Role.entries.mapIndexed { index, role ->
            {
                val step = index * 2 + 2
                if (index > 0) {
                    if (navBar.isLogoutVisible()) navBar.logout()
                    assertTrue(loginPage.waitForPath(LoginPage.PATH, LIMIT) && !loginPage.hasStoredToken(),
                        "Bước $step: phiên trước đã đăng xuất và xóa token khỏi trình duyệt")
                    signInQa(role, step)
                }
                inspectSidebar(role, step)
                inspectRecords(role, step + 1, batch, createForm)
                inspectOperations(role, step + 1, path, title, camera, zone, activeEvent, eventTypeLabel, eventType, service)
                inspectUsers(role, step + 1)
                if (role == Role.SYSTEM_ADMIN) {
                    // Logout thu hồi token theo TCLOG_022. Đọc ma trận khi phiên Admin còn hiệu lực.
                    adminMatrix = permissions(browserToken(loginPage), 10)
                }
            }
        }.toTypedArray())
        val observed = adminMatrix
        assertNotNull(observed, "Bước 10: đã đọc ma trận API trong phiên System Admin")
        assertTrue(PermissionMatrix.differences(expectedApi, observed).isEmpty(), "Bước 10: quyền của bốn nhóm đúng ma trận")
    }

    private fun inspectSidebar(role: Role, step: Int) {
        val expected = if (role == Role.OPERATOR) MENU_EN - NavBarPage.USER_MANAGEMENT_EN else MENU_EN
        assertPageSettled(layout, step)
        assertEquals(expected, navBar.menuNames(), "Bước $step: đúng thứ tự và danh sách sidebar")
        for (name in expected) visit(name, step)
    }

    private fun visit(name: String, step: Int) {
        navBar.clickMenu(name, settleMs = 0)
        assertTrue(layout.waitUntil(LIMIT) { layout.currentPath() == ROUTES.getValue(name) && layout.titleText() != null },
            "Bước $step: mở đúng mục $name")
        assertPageSettled(layout, step)
    }

    private fun inspectRecords(role: Role, step: Int, batch: String, createForm: String) {
        val canEdit = role != Role.OPERATOR
        visit(NavBarPage.FACEID_MENU_EN, step)
        face.openTab(FaceAccessPage.Tab.REGISTRATION)
        faceForm.openSubTab(FaceRegistrationPage.SubTab.MANUAL)
        assertTrue(faceForm.waitForForm(LIMIT) && faceForm.submit()?.enabled == true, "Bước $step: Register FaceID khả dụng")
        faceForm.openSubTab(FaceRegistrationPage.SubTab.PROFILES)
        assertPageSettled(faceProfiles, step)
        val profile = faceProfiles.rows().firstOrNull() ?: blocked(step, "cần có Registered Profiles")
        assertEquals(canEdit, faceProfiles.editIcon(profile)?.enabled == true, "Bước $step: quyền sửa hồ sơ khuôn mặt")
        assertNoDelete(step, "hồ sơ khuôn mặt")

        visit(VEHICLE, step)
        vehicles.openTab(VehicleAccessPage.Tab.REGISTRATION)
        vehicleForm.openSubTab(VehicleRegistrationPage.SubTab.MANUAL)
        assertTrue(vehicleForm.waitForForm(LIMIT) && vehicleForm.submit()?.enabled == true, "Bước $step: Register Vehicle khả dụng")
        vehicleForm.openSubTab(VehicleRegistrationPage.SubTab.VEHICLES)
        assertPageSettled(vehicleList, step)
        val vehicle = vehicleList.rows().firstOrNull() ?: blocked(step, "cần có Registered Vehicles")
        assertEquals(canEdit, vehicleList.action(vehicle, RegisteredVehiclesPage.Action.EDIT)?.enabled == true, "Bước $step: quyền sửa hồ sơ xe")
        assertNoDelete(step, "hồ sơ xe")

        visit(PIG, step)
        history.openHistory()
        assertTrue(history.waitForTable(), "Bước $step: mở Counting History")
        assertPageSettled(history, step)
        if (history.rows().none { it.id == batch }) blocked(step, "thiếu phiên đã chốt ở $BATCH trên trang đầu")
        assertTrue(history.hasEnabledAction(batch, createForm), "Bước $step: có thể lập biểu mẫu của phiên đã chốt")
    }

    private fun inspectOperations(role: Role, step: Int, path: String, title: String, camera: String, zone: String,
                                  eventId: String, eventTypeLabel: String, eventType: String, service: String) {
        val canOperate = role != Role.OPERATOR
        visit(NavBarPage.EVENTS_MENU_EN, step)
        event.open(eventId)
        assertTrue(event.waitForContent(LIMIT) && event.details()?.status == "New", "Bước $step: fixture là event chưa xử lý")
        assertPageSettled(event, step)
        assertEquals(eventType, event.informationValue(eventTypeLabel), "Bước $step: đúng loại event thông thường do QA cấp")
        for (label in EVENT_ACTIONS) {
            assertEquals(canOperate, label in event.actionNames() && !event.actionDisabled(label), "Bước $step: quyền $label")
        }
        assertNoDelete(step, "event")

        visit(NavBarPage.CAMERA_MANAGEMENT_EN, step)
        assertTrue(cameras.waitUntil { cameras.hasCamera(camera) }, "Bước $step: có camera fixture")
        assertEquals(canOperate, cameras.addVisible() && !cameras.addLocked(), "Bước $step: quyền thêm camera")
        assertEquals(canOperate, cameras.editByIdEnabled(camera), "Bước $step: quyền mở cấu hình camera")
        visit(VEHICLE, step)
        vehicles.openTab(VehicleAccessPage.Tab.VERIFICATION)
        assertTrue(gate.waitForPanel(VehicleGatePage.Panel.SETUP, LIMIT), "Bước $step: có Vehicle Gate Setup")
        if (gate.selectedZone() != zone && gate.zoneCanBeChanged()) gate.chooseZone(zone)
        assertTrue(gate.waitUntil(LIMIT) { gate.selectedZone() == zone && gate.camera(camera) != null },
            "Bước $step: khu vực và camera đã chọn đúng fixture")
        assertPageSettled(gate, step)
        assertEquals(canOperate, gate.canStart() || gate.canStop(), "Bước $step: quyền thao tác pipeline")
        assertEquals(canOperate, gate.drawState(camera)?.enabled == true, "Bước $step: quyền Draw zone")
        VehicleGatePage.Duration.entries.forEach { kind ->
            val duration = gate.duration(kind)
            assertNotNull(duration, "Bước $step: hiển thị cấu hình ${kind.name}")
            if (canOperate && duration.editable) {
                val previous = duration.value.toIntOrNull()
                assertNotNull(previous, "Bước $step: đọc được thời lượng trước khi kiểm nút lưu")
                gate.typeDuration(kind, (if (previous > 1) previous - 1 else previous + 1).toString())
            }
            assertEquals(canOperate, gate.canSaveDuration(kind), "Bước $step: quyền lưu ${kind.name}")
        }

        visit(EDGE, step)
        edge.openServices()
        assertTrue(edge.waitUntil { edge.rowOrNull(service) != null }, "Bước $step: có dịch vụ fixture")
        assertPageSettled(edge, step)
        assertEquals(canOperate, edge.restartVisible(service) && edge.restartEnabled(service), "Bước $step: quyền Restart")

        if (role == Role.SYSTEM_ADMIN) {
            operations.navigate(path)
            assertTrue(operations.waitUntil { operations.headingVisible(title) && operations.tableVisible() },
                "Bước $step: System Admin xem được nhật ký")
            assertPageSettled(operations, step)
            assertNoDelete(step, "nhật ký")
        } else {
            assertFalse(title in navBar.menuNames(), "Bước $step: không có mục nhật ký")
            operations.navigate(path)
            assertPageSettled(operations, step)
            assertTrue(operations.rows().isEmpty(), "Bước $step: không thấy dữ liệu nhật ký")
            assertFalse(operations.headingVisible(title) && operations.tableVisible(), "Bước $step: trang dành cho admin không hiển thị")
        }
    }

    private fun inspectUsers(role: Role, step: Int) {
        if (role == Role.OPERATOR) {
            assertFalse(NavBarPage.USER_MANAGEMENT_EN in navBar.menuNames(), "Bước $step: Operator không có User Management")
            return
        }
        visit(NavBarPage.USER_MANAGEMENT_EN, step)
        val admin = role == Role.SYSTEM_ADMIN
        assertTrue(users.addEnabled(), "Bước $step: Add User khả dụng")
        val lower = users.rows().firstOrNull { it.group in GROUPS.drop(role.ordinal + 1) }
        assertNotNull(lower, "Bước $step: có tài khoản nhóm dưới trong bảng")
        assertEquals(admin, users.deleteEnabled(lower.email) == true, "Bước $step: quyền xóa tài khoản nhóm dưới")
        if (admin) {
            val ownGroup = users.rows().filter { it.group == GROUPS.first() }
            assertTrue(ownGroup.isNotEmpty(), "Bước $step: có dòng System Admin")
            assertTrue(ownGroup.none { users.deleteEnabled(it.email) == true }, "Bước $step: không được xóa System Admin")
        }
        users.openAdd()
        assertTrue(form.waitUntil { form.isOpen() }, "Bước $step: mở form Add User")
        assertEquals(GROUPS.drop(role.ordinal + 1), form.openGroups().map { it.text }, "Bước $step: đúng các lựa chọn nhóm quyền")
        form.cancel()
        assertTrue(form.waitUntil { !form.isOpen() }, "Bước $step: hủy form")
        users.openTab(UserManagementPage.Tab.GROUPS)
        assertTrue(groups.waitUntil { groups.columns().size == GROUPS.size }, "Bước $step: Permission Groups đã tải")
        assertPageSettled(groups, step)
        assertEquals(admin, GROUPS.indices.any(groups::canEditColumn), "Bước $step: quyền sửa Permission Groups")
    }

    private fun assertNoDelete(step: Int, what: String) =
        assertTrue(removals.onPage().isEmpty(), "Bước $step: không có thao tác xóa $what")

    private fun permissions(token: String, step: Int): Map<String, Map<String, String>> {
        val response = UserApiClient(token, apiOrigin).use { it.permissionGroups() }
        assertEquals(200, response.status, "Bước $step: GET /api/permission-groups trả 200")
        val matrix = PermissionGroupSpec.matrices(response)
        assertNotNull(matrix, "Bước $step: danh sách quyền có đúng dạng ma trận")
        return matrix
    }

    private companion object {
        const val AUDIT_PATH = "SF_TC01B_AUDIT_PATH"
        const val AUDIT_TITLE = "SF_TC01B_AUDIT_TITLE"
        const val CAMERA = "SF_TCROLE_CAMERA_ID"
        const val ZONE = "SF_TC01B_ROLE_VEHICLE_ZONE"
        const val EVENT = "SF_TC01B_ROLE_EVENT_ID"
        const val SERVICE = "SF_TC01B_ROLE_SERVICE"
        const val BATCH = "SF_TC01B_ROLE_BATCH"
        const val FORM_LABEL = "SF_TC01B_ROLE_FORM_LABEL"
        const val LIMIT = 10_000L
        const val VEHICLE = "Vehicle Access Control"
        const val PIG = "Pig Counting"
        const val EDGE = "Edge Devices"
        val LOCAL_PATH = Regex("/[A-Za-z0-9/_-]+")
        val GROUPS = PermissionGroupsPage.GROUPS_EN
        val EVENT_ACTIONS = listOf("Resolve", "False Positive")
        val ROUTES = NavBarPage.KNOWN_PATHS + mapOf(
            EDGE to "/edge-devices", VEHICLE to VehicleAccessPage.PATH, PIG to "/applications/pig-counting",
            "Face Monitoring" to "/applications/face-monitoring", "PPE Compliance" to "/applications/ppe-compliance",
        )
    }
}
