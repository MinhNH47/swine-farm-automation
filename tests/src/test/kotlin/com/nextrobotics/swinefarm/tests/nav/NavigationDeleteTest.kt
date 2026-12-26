package com.nextrobotics.swinefarm.tests.nav

import com.google.gson.JsonObject
import com.nextrobotics.swinefarm.api.client.CameraApiClient
import com.nextrobotics.swinefarm.api.client.EventApiClient
import com.nextrobotics.swinefarm.api.client.FaceApiClient
import com.nextrobotics.swinefarm.api.client.PigCountingApiClient
import com.nextrobotics.swinefarm.api.client.UserApiClient
import com.nextrobotics.swinefarm.api.client.VehicleApiClient
import com.nextrobotics.swinefarm.api.spec.CameraListSpec
import com.nextrobotics.swinefarm.api.spec.EventResponseSpec
import com.nextrobotics.swinefarm.api.spec.FaceSpec
import com.nextrobotics.swinefarm.api.spec.FaceSpec.ProfileField
import com.nextrobotics.swinefarm.api.spec.ResponseSpec
import com.nextrobotics.swinefarm.api.spec.VehicleWhitelistSpec
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.pages.camera.CameraManagementPage
import com.nextrobotics.swinefarm.pages.common.ConfirmDialogPage
import com.nextrobotics.swinefarm.pages.common.DeleteControlsPage
import com.nextrobotics.swinefarm.pages.common.LayoutPage
import com.nextrobotics.swinefarm.pages.common.NavBarPage
import com.nextrobotics.swinefarm.pages.common.PigCountingHistoryPage
import com.nextrobotics.swinefarm.pages.common.PigCountingLivePage
import com.nextrobotics.swinefarm.pages.events.EventsPage
import com.nextrobotics.swinefarm.pages.face.FaceAccessPage
import com.nextrobotics.swinefarm.pages.face.FaceProfilesPage
import com.nextrobotics.swinefarm.pages.face.FaceRegistrationPage
import com.nextrobotics.swinefarm.pages.user.UserManagementPage
import com.nextrobotics.swinefarm.pages.vehicle.RegisteredVehiclesPage
import com.nextrobotics.swinefarm.pages.vehicle.VehicleAccessPage
import com.nextrobotics.swinefarm.pages.vehicle.VehicleRegistrationPage
import com.nextrobotics.swinefarm.tests.support.BlockerTest
import com.nextrobotics.swinefarm.tests.support.DeleteRequest
import com.nextrobotics.swinefarm.tests.support.DeleteTarget
import com.nextrobotics.swinefarm.tests.support.RefusedDeletes
import com.nextrobotics.swinefarm.tests.support.VehicleFixtures
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull

/** Không xóa được dữ liệu trên giao diện và qua API. Trang có tên, email, ảnh mặt nên không lưu ảnh, video, trace. */
@Tag("TCNAV")
@Tag("Windows")
class NavigationDeleteTest : BlockerTest() {
    override val captureSessionArtifacts = false

    private val layout = LayoutPage()
    private val controls = DeleteControlsPage()
    private val dialog = ConfirmDialogPage()
    private val events = EventsPage()
    private val cameras = CameraManagementPage()
    private val users = UserManagementPage()
    private val face = FaceAccessPage()
    private val faceForm = FaceRegistrationPage()
    private val profiles = FaceProfilesPage()
    private val vehicle = VehicleAccessPage()
    private val vehicleForm = VehicleRegistrationPage()
    private val fleet = RegisteredVehiclesPage()
    private val pigHistory = PigCountingHistoryPage()

    /**
     * [open] kiểm trang đã mở và chọn đúng tab, [hasRows] là bảng có dữ liệu, [listed] là danh sách của bảng trong API,
     * [openDialog] mở hộp chi tiết hoặc hộp sửa của dòng đầu.
     */
    private class Screen(
        val name: String, val path: String, val open: (Int) -> Unit, val hasRows: () -> Boolean, val listed: (String) -> ApiResult,
        val openDialog: (() -> Unit)? = null,
    )

    private val eventScreen = Screen(
        NavBarPage.EVENTS_MENU_EN, EventsPage.PATH,
        { step -> assertTrue(events.heading(), "Bước $step: AI Events mở") }, { events.rows().isNotEmpty() },
        { token -> EventApiClient(token).use { it.list() } },
    )
    private val cameraScreen = Screen(
        CameraManagementPage.TITLE_EN, CameraManagementPage.PATH,
        { step -> assertTrue(cameras.waitForTitle(CameraManagementPage.TITLE_EN, OPEN_LIMIT), "Bước $step: Camera Management mở") },
        { cameras.visibleRowIds().isNotEmpty() }, { token -> CameraApiClient(token).use { it.list() } },
        { cameras.openDetails(cameras.visibleRowIds().firstNotNullOf { it }) },
    )
    private val userScreen = Screen(
        UserManagementPage.TITLE_EN, UserManagementPage.PATH,
        { step -> assertTrue(users.waitForTitle(UserManagementPage.TITLE_EN, OPEN_LIMIT), "Bước $step: User Management mở") },
        { users.rows().isNotEmpty() }, { token -> UserApiClient(token).use { it.list() } },
        { users.clickAction(users.rows().first().email, UserManagementPage.Action.VIEW) },
    )
    private val faceScreen = Screen(
        NavBarPage.FACEID_MENU_EN, FaceAccessPage.PATH, ::openFaceProfiles,
        { profiles.rows().isNotEmpty() }, { token -> FaceApiClient(token).use { it.profiles(0) } },
        { profiles.pressEdit(profiles.rows().first()) },
    )
    private val vehicleScreen = Screen(
        VEHICLE_TITLE, VehicleAccessPage.PATH, ::openVehicles,
        { fleet.rows().isNotEmpty() }, { token -> VehicleApiClient(token).use { it.whitelist() } },
        { fleet.openAction(fleet.rows().first(), RegisteredVehiclesPage.Action.EDIT) },
    )
    private val pigScreen = Screen(
        "Pig Counting", PigCountingLivePage.PATH, ::openPigHistory, { pigHistory.records().isNotEmpty() },
        { token -> PigCountingApiClient(token).use { it.sessions() } },
    )

    /** Bản ghi test do dev cung cấp: [idKey] là mã đặt vào đường dẫn, [pathKey] là đường dẫn DELETE. */
    private enum class Kind(val label: String, val idKey: String, val pathKey: String) {
        CAMERA("camera", "SF_TCNAV_DELETE_CAMERA_ID", "SF_TCNAV_API_DELETE_CAMERA"),
        USER("tài khoản", "SF_TCNAV_DELETE_USER_ID", "SF_TCNAV_API_DELETE_USER"),
        FACE("hồ sơ khuôn mặt", "SF_TCNAV_DELETE_FACE_ID", "SF_TCNAV_API_DELETE_FACE"),
        VEHICLE("hồ sơ xe", "SF_TCNAV_DELETE_VEHICLE_ID", "SF_TCNAV_API_DELETE_VEHICLE"),
        EVENT("event", "SF_TCNAV_DELETE_EVENT_ID", "SF_TCNAV_API_DELETE_EVENT"),
    }

    /** [shown] là mã hiện ở bảng, dùng để tìm dòng của bản ghi. */
    private class Target(val kind: Kind, val record: DeleteTarget, val shown: String)

    @Test
    @Tag("TCNAV_013")
    @Tag("SecurityPermissionCase")
    @DisplayName("TCNAV_013 Không trang nào có thao tác xóa và API từ chối lệnh xóa của System Admin")
    fun TCNAV_013() {
        loginAs()
        val pages = listOf(eventScreen, cameraScreen, userScreen, faceScreen, vehicleScreen, pigScreen)
            .map { screen -> { checkScreen(screen) } }
        independently(*pages.toTypedArray(), ::checkDeleteRequests, ::finishWithBlockers)
    }

    // ── Bước 1, 2 ─────────────────────────────────────────────────────────────

    private fun checkScreen(screen: Screen) {
        show(screen, 1)
        if (!layout.waitUntil(OPEN_LIMIT) { screen.hasRows() }) reportEmpty(screen)
        waitForQuietNetwork(layout)
        independently(
            { assertEquals(emptyList<String>(), controls.onPage(), "Bước 1: ${screen.name} không có điều khiển xóa") },
            { screen.openDialog?.let { checkDialog(screen.name, it) } },
        )
    }

    /** Bảng trống: API có dữ liệu mà trang không hiện là lỗi, API cũng trống thì chờ dữ liệu của Pre-condition. */
    private fun reportEmpty(screen: Screen): Nothing {
        val result = screen.listed(tokenOf())
        assertEquals(200, result.status, "Bước 1: API danh sách của ${screen.name}")
        assertTrue(ResponseSpec.items(result.json).isEmpty(), "Bước 1: ${screen.name} không hiện dòng nào dù API có dữ liệu")
        blocked(1, "${screen.name} cần có ít nhất 1 dòng dữ liệu")
    }

    private fun checkDialog(name: String, open: () -> Unit) {
        open()
        assertTrue(dialog.waitForOpen(), "Bước 2: mở được hộp của 1 dòng ở $name")
        waitForQuietNetwork(layout)
        assertEquals(emptyList<String>(), controls.inDialog(), "Bước 2: hộp ở $name không có nút xóa")
    }

    private fun show(screen: Screen, step: Int, reload: Boolean = false) {
        layout.navigate(screen.path)
        if (reload) layout.reload()
        screen.open(step)
    }

    private fun openFaceProfiles(step: Int) {
        assertTrue(face.waitForTitle(NavBarPage.FACEID_MENU_EN, OPEN_LIMIT), "Bước $step: FaceID Access Control mở")
        face.openTab(FaceAccessPage.Tab.REGISTRATION)
        assertTrue(faceForm.waitForForm(OPEN_LIMIT), "Bước $step: tab FaceID Registration mở")
        faceForm.openSubTab(FaceRegistrationPage.SubTab.PROFILES)
    }

    private fun openVehicles(step: Int) {
        assertTrue(vehicle.waitForTitle(VEHICLE_TITLE, OPEN_LIMIT), "Bước $step: Vehicle Access Control mở")
        vehicle.openTab(VehicleAccessPage.Tab.REGISTRATION)
        assertTrue(vehicleForm.waitForForm(OPEN_LIMIT), "Bước $step: tab Vehicle Registration mở")
        vehicleForm.openSubTab(VehicleRegistrationPage.SubTab.VEHICLES)
    }

    private fun openPigHistory(step: Int) {
        pigHistory.openHistory()
        assertTrue(pigHistory.waitForTable(), "Bước $step: tab Counting History của Pig Counting mở")
    }

    // ── Bước 3 tới 5 ──────────────────────────────────────────────────────────

    private fun checkDeleteRequests() {
        val origin = qaOrigin()
        val keys = listOf(DISPOSABLE_KEY, STATUS_KEY, FACE_FIELDS_KEY) + Kind.entries.flatMap { listOf(it.idKey, it.pathKey) }
        val missing = keys.filter { EnvConfig.optional(it) == null }
        if (missing.isNotEmpty()) blocked(3, "cần dev cung cấp ${missing.joinToString()}")
        val expected = RefusedDeletes.expectedCodes(3, STATUS_KEY, Kind.entries.size)
        val targets = Kind.entries.map { target(it, requireConfig(it.idKey)) ?: blocked(3, "API không có ${it.label} của ${it.idKey}") }
        val requests = targets.map { DeleteRequest(it.kind.label, tokenOf(), it.record) }
        val deletes = RefusedDeletes.prepare(3, origin, DISPOSABLE_KEY, tokenOf(), requests, expected)
        val before = targets.associateWith(::readBefore)
        val kept = targets.map { target ->
            {
                assertTrue(before[target] == readRow(target, 4, reload = true),
                    "Bước 4: ${target.kind.label} đã dùng vẫn còn và nội dung không đổi sau khi tải lại trang")
            }
        }
        independently(deletes::sendAll, *kept.toTypedArray(), { assertCameraListed(requireConfig(Kind.CAMERA.idKey)) })
    }

    private fun assertCameraListed(id: String) {
        val result = CameraApiClient(tokenOf()).use { it.list() }
        assertAll(
            { assertEquals(200, result.status, "Bước 5: GET /api/cameras?limit=500 trả 200") },
            { assertTrue(CameraListSpec.containsCamera(result, id), "Bước 5: items vẫn có camera đã dùng ở Request 1") },
        )
    }

    /** Bản ghi [id] đọc từ API của đúng loại; null khi API không có. */
    private fun target(kind: Kind, id: String): Target? = when (kind) {
        Kind.CAMERA -> {
            if (SHARED_CAMERAS.any { EnvConfig.optional(it) == id }) blocked(3, "${kind.idKey} không được trùng ${SHARED_CAMERAS.joinToString()}")
            val result = CameraApiClient(tokenOf()).use { it.list() }
            CameraListSpec.managementCameras(result).singleOrNull { it.identity == id }
                ?.let { target(kind, id, id, result, listOf(it.name, it.reportedIp), mapOf("limit" to CAMERA_LIMIT)) }
        }
        Kind.USER -> userDirectory().accounts.singleOrNull { it.id == id }?.let { account ->
            val inUse = Role.entries.filter(EnvConfig::hasCredentials).any { account.matches(EnvConfig.credentials(it).username) }
            if (inUse) blocked(3, "${kind.idKey} không được là tài khoản đăng nhập của automation")
            target(kind, id, account.email, UserApiClient(tokenOf()).use { it.list() }, listOf(account.email))
        }
        Kind.FACE -> faceTarget(id)
        Kind.VEHICLE -> {
            val result = VehicleFixtures(vehicle, log, ::tokenOf).whitelist(3)
            VehicleWhitelistSpec.vehicles(result).singleOrNull { it.id == id }?.let { target(kind, id, it.plate, result, listOf(it.plate)) }
        }
        Kind.EVENT -> EventApiClient(tokenOf()).use { it.byId(id) }.takeIf { it.status == 200 }
            ?.let { target(kind, id, id, it, listOf(EventResponseSpec.event(it)?.let(EventResponseSpec::title))) }
    }

    private fun target(
        kind: Kind, id: String, shown: String?, known: ApiResult, marks: List<String?>, listQuery: Map<String, Any> = emptyMap(),
    ): Target = Target(
        kind, DeleteTarget(kind.pathKey, id, known, marks.filterNotNull(), listQuery),
        shown ?: blocked(3, "API không trả giá trị hiện ở bảng của ${kind.label}"),
    )

    private fun faceTarget(id: String): Target? {
        val names = ProfileField.entries.zip(requireConfig(FACE_FIELDS_KEY).split('|').map(String::trim)).toMap()
        if (names.size != ProfileField.entries.size) blocked(3, "$FACE_FIELDS_KEY cần ${ProfileField.entries.size} tên trường")
        var previous = emptyList<JsonObject>()
        FaceApiClient(tokenOf()).use { api ->
            var offset = 0
            do {
                val page = api.profiles(offset)
                assertEquals(200, page.status, "Bước 3: API hồ sơ khuôn mặt trả 200")
                val rows = FaceSpec.rows(page).orEmpty()
                rows.singleOrNull { row -> row.entrySet().any { it.value.isJsonPrimitive && it.value.asString == id } }?.let { row ->
                    val profile = FaceSpec.Record(row, names)
                    return target(
                        Kind.FACE, id, profile.text(ProfileField.USER_ID), page,
                        listOf(profile.text(ProfileField.USER_ID), profile.text(ProfileField.FULL_NAME)),
                        mapOf("limit" to FaceApiClient.PROFILE_PAGE, "offset" to offset),
                    )
                }
                val more = rows.size == FaceApiClient.PROFILE_PAGE && rows != previous
                previous = rows
                offset += rows.size
            } while (more)
        }
        return null
    }

    private fun readBefore(target: Target): List<String?> {
        val row = readRow(target, 3)
        if (row == null && target.kind == Kind.CAMERA && EnvConfig.optional(NEXT_PAGE_KEY) == null) {
            blocked(3, "cần $NEXT_PAGE_KEY để tìm camera ở các trang sau")
        }
        assertNotNull(row, "Bước 3: ${target.kind.label} có trong API và hiện ở danh sách trước khi gửi lệnh xóa")
        return row
    }

    /** Nội dung dòng của [target]; null khi bảng không còn dòng này. */
    private fun readRow(target: Target, step: Int, reload: Boolean = false): List<String?>? = when (target.kind) {
        Kind.CAMERA -> {
            show(cameraScreen, step, reload)
            cameraRow(target.shown)
        }
        Kind.USER -> {
            show(userScreen, step, reload)
            users.search(target.shown)
            only { users.rows().filter { it.email.equals(target.shown, ignoreCase = true) } }?.let { listOf(it.name, it.email, it.group) }
        }
        Kind.FACE -> {
            show(faceScreen, step, reload)
            profiles.search(target.shown)
            only { profiles.rows().filter { it.text(FaceProfilesPage.Column.USER_ID) == target.shown } }?.cells
        }
        Kind.VEHICLE -> {
            show(vehicleScreen, step, reload)
            fleet.search(target.shown)
            only { fleet.rows().filter { VehicleWhitelistSpec.samePlate(it.text(RegisteredVehiclesPage.Column.PLATE), target.shown) } }?.cells
        }
        Kind.EVENT -> {
            show(eventScreen, step, reload)
            settle(events, "/api/events", events::rows) { assertTrue(events.chooseAllTime(), "Bước $step: AI Events chọn được All time") }
            val id = target.record.id
            if (events.scanNewestRows { _, row -> row.id == id } == true) events.rows().single { it.id == id }.values else null
        }
    }

    private fun cameraRow(id: String): List<String?>? {
        cameras.waitUntil(OPEN_LIMIT) { cameras.visibleRowIds().isNotEmpty() }
        while (!cameras.hasCamera(id)) {
            val next = EnvConfig.optional(NEXT_PAGE_KEY) ?: return null
            if (!cameras.nextCameraPage(next)) return null
        }
        return cameras.rowDetails(id)?.let { listOf(it.name, it.id, it.zone, it.location, it.address, it.channel, it.vendor) }
    }

    /** Chờ bảng lọc xong; null khi không còn đúng một dòng khớp. */
    private fun <T> only(matching: () -> List<T>): T? {
        layout.waitUntil(OPEN_LIMIT) { matching().size == 1 }
        return matching().singleOrNull()
    }

    private companion object {
        const val DISPOSABLE_KEY = "SF_TCNAV_DELETE_DISPOSABLE"
        const val STATUS_KEY = "SF_TCNAV_DELETE_STATUS"
        const val FACE_FIELDS_KEY = "SF_TCFACE_PROFILE_FIELDS"
        const val NEXT_PAGE_KEY = "SF_CAM_NEXT_PAGE_EN"
        const val CAMERA_LIMIT = 500
        const val VEHICLE_TITLE = "Vehicle Access Control"
        val SHARED_CAMERAS = listOf("SF_CAMERA_ID", "SF_TEST_CAMERA_ID")
    }
}
