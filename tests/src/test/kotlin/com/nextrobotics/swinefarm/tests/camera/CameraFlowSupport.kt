package com.nextrobotics.swinefarm.tests.camera

import com.nextrobotics.swinefarm.api.client.CameraApiClient
import com.nextrobotics.swinefarm.api.client.RecordDeleteClient
import com.nextrobotics.swinefarm.api.spec.CameraListSpec
import com.nextrobotics.swinefarm.api.spec.CameraListSpec.ManagementCamera
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.pages.camera.CameraManagementPage
import com.nextrobotics.swinefarm.pages.camera.CameraWallPage
import com.nextrobotics.swinefarm.pages.camera.CameraWizardPage
import com.nextrobotics.swinefarm.pages.camera.CameraWizardPage.CameraFixture
import com.nextrobotics.swinefarm.pages.camera.CameraWizardPage.Step
import com.nextrobotics.swinefarm.pages.common.DashboardPage
import com.nextrobotics.swinefarm.pages.common.DeleteControlsPage
import com.nextrobotics.swinefarm.pages.common.LoginPage
import com.nextrobotics.swinefarm.tests.support.CameraActionSupport
import com.nextrobotics.swinefarm.tests.support.InstallationCheckpoints
import com.nextrobotics.swinefarm.tests.support.cameraCheckpoints
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assumptions.abort
import org.junit.jupiter.api.assertNotNull
import java.net.URI
import java.util.UUID

abstract class CameraFlowSupport : CameraActionSupport() {
    override val captureSessionArtifacts = false

    protected lateinit var management: CameraManagementPage
    protected lateinit var wizard: CameraWizardPage
    protected lateinit var admin: LoginPage
    private lateinit var checkpoints: InstallationCheckpoints
    private var removal: InstallationCheckpoints.Request? = null

    protected fun openManagement() {
        loginAs()
        admin = loginPage.onSameTab(::LoginPage)
        management = navBar.onSameTab(::CameraManagementPage)
        wizard = management.onSameTab(::CameraWizardPage)
        openList(management)
    }

    protected fun browserToken(): String = browserToken(admin)

    protected fun cameraResult(step: Int, login: LoginPage = admin): ApiResult {
        val result = CameraApiClient(browserToken(login)).use { it.list() }
        assertEquals(200, result.status, "Bước $step: GET /api/cameras")
        return result
    }

    protected fun records(step: Int, login: LoginPage = admin): List<ManagementCamera> =
        CameraListSpec.managementCameras(cameraResult(step, login))

    protected fun byId(id: String, step: Int): ManagementCamera {
        val record = records(step).singleOrNull { it.identity == id }
        assertNotNull(record, "Bước $step: API còn đúng một bản ghi camera fixture")
        return record
    }

    protected fun needFixture(ready: Boolean, reason: String) {
        if (!ready) abort<Nothing>("Blocked: $reason")
    }

    protected fun addFixture(): CameraFixture {
        qaOrigin()
        val ip = requireConfig("SF_CAM_TEST_IP")
        val stream = requireConfig("SF_TEST_CAMERA_RTSP_URL")
        val source = runCatching { URI(stream) }.getOrNull()
        needFixture(ipv4(ip) && source?.host == ip && source.scheme.equals(RTSP, true),
            "fixture RTSP phải dùng đúng IP camera QA đã khai báo")
        val fixture = CameraFixture(
            requireConfig("SF_CAM_TEST_NAME") + " " + runId,
            "$testId-" + UUID.randomUUID().toString().take(12),
            requireConfig("SF_CAM_ZONE_1"), requireConfig("SF_CAM_TEST_VENDOR"),
            ip, RTSP_PORT, requireConfig("SF_CAM_TEST_USER"), requireConfig("SF_CAM_TEST_PASS"), stream,
        )
        val inventory = CameraListSpec.completeManagementList(cameraResult(1))
        needFixture(inventory != null, "API camera phải trả danh sách đầy đủ, có items và total trước khi tạo fixture")
        assertNotNull(inventory, "Bước 1: danh sách camera đủ phạm vi")
        needFixture(inventory.none { it.identity == fixture.id || it.name == fixture.name || it.reportedIp == ip },
            "camera RTSP QA phải chưa có trong danh sách")
        return fixture
    }

    protected fun openAdd(fixture: CameraFixture, view: CameraWizardPage = wizard) {
        view.open()
        assertStep(view, Step.INFO, 1)
        view.fillBasics(fixture)
        next(view, Step.CONNECTION, 1)
        view.selectProtocol(RTSP)
        view.fillConnection(fixture)
        next(view, Step.AUTH, 1)
    }

    protected fun enterBasic(view: CameraWizardPage, fixture: CameraFixture) {
        view.authType(BASIC_AUTH)
        view.fillAuthentication(fixture)
    }

    protected fun checkSuccess(view: CameraWizardPage, step: Int) {
        checkResult(view, true, requireConfig("SF_CAM_EN_AUTH_OK"), step)
        checkResult(view, false, requireConfig("SF_CAM_EN_STREAM_OK"), step)
    }

    protected fun checkResult(view: CameraWizardPage, auth: Boolean, label: String, step: Int) {
        if (auth) view.checkAuthentication() else view.checkStream()
        assertTrue(view.waitUntil(10_000) { view.resultVisible(label) }, "Bước $step: kết quả kiểm tra camera trong 10 giây")
    }

    /**
     * Chạy [action] với camera do ca này thêm. Web không có thao tác xóa camera (PB-115): cuối ca, kể cả khi lỗi, test nhờ dev gỡ camera
     * khỏi dữ liệu test rồi kiểm lại bằng API. Thiếu thư mục nhận xác nhận thì Blocked trước khi thêm.
     */
    protected fun <T> withOwnedCamera(fixture: CameraFixture, action: () -> T): T {
        checkpoints = cameraCheckpoints(testId, 1)
        onTeardown("gỡ camera test khỏi dữ liệu") { verifyRemoved(fixture) }
        return action()
    }

    /** Nhờ dev gỡ camera test khỏi dữ liệu; true khi đã có xác nhận. Mỗi ca chỉ yêu cầu và chờ một lần. */
    protected fun cameraRemoved(fixture: CameraFixture): Boolean {
        removal?.let { return checkpoints.confirmation(it) != null }
        val request = checkpoints.request("camera-removed", listOf(fixture.id, fixture.name))
        removal = request
        log.info("Chờ dev gỡ camera test khỏi dữ liệu, xác nhận {}", request.label)
        return checkpoints.await(request) != null
    }

    private fun verifyRemoved(fixture: CameraFixture) {
        CameraApiClient(browserToken(), qaOrigin()).use { client ->
            var record: ManagementCamera? = null
            management.waitUntil(5_000) {
                record = findOwned(client, fixture.id)
                record != null
            }
            val owned = record ?: return
            assertTrue(owned.reportedIp == fixture.ip, "Hoàn nguyên: camera mang mã của ca này không đúng IP fixture, chưa yêu cầu gỡ")
            assertTrue(cameraRemoved(fixture), "Hoàn nguyên: camera test còn trên web vì chưa có xác nhận gỡ của dev")
            assertTrue(management.waitUntil(5_000) { findOwned(client, fixture.id) == null }, "Hoàn nguyên: API không còn camera QA")
        }
    }

    private fun findOwned(client: CameraApiClient, id: String): ManagementCamera? {
        val result = client.list()
        assertEquals(200, result.status, "Hoàn nguyên: GET /api/cameras")
        val cameraList = CameraListSpec.completeManagementList(result)
        assertNotNull(cameraList, "Hoàn nguyên: GET thiếu danh sách camera đầy đủ, chưa thể xác nhận đã dọn fixture")
        return cameraList.singleOrNull { it.identity == id }
    }

    /** Mọi trang của bảng camera không có điều khiển xóa; xem xong về lại trang đầu. */
    protected fun assertNoDelete(view: CameraManagementPage, step: Int, who: String) {
        assertTrue(view.waitUntil { view.visibleRowIds().isNotEmpty() }, "Bước $step: bảng camera của $who có dữ liệu")
        val total = view.tableCount()?.total
        assertNotNull(total, "Bước $step: dòng đếm camera của $who")
        val controls = view.onSameTab(::DeleteControlsPage)
        val pages = (total - 1) / CameraManagementPage.PAGE_SIZE + 1
        val next = EnvConfig.optional(NEXT_PAGE)
        if (pages > 1 && next == null) block("Bước $step cần dev xác nhận $NEXT_PAGE để xem các trang sau của bảng")
        repeat(if (next == null) 1 else pages) { index ->
            if (index > 0) assertTrue(view.nextCameraPage(next.orEmpty()), "Bước $step: mở trang ${index + 1} của bảng camera")
            assertEquals(emptyList<String>(), controls.onPage(), "Bước $step: $who không thấy thao tác xóa ở trang ${index + 1}")
        }
        if (pages > 1) openList(view, step)
    }

    /**
     * Đường dẫn DELETE dùng để kiểm API từ chối xóa camera [id]. Chỉ trả khi máy là QA, dev xác nhận mất camera cũng không ảnh hưởng,
     * đường dẫn trỏ đúng một bản ghi và [id] không dùng cho ca khác; thiếu điều kiện nào thì Blocked tại [step], chưa gửi gì.
     */
    protected fun confirmedDeletePath(step: Int, id: String): String {
        qaOrigin()
        if (!EnvConfig.boolean(DELETE_DISPOSABLE, false)) blocked(step, "cần $DELETE_DISPOSABLE=true: camera chỉ dùng để thử lệnh xóa")
        val path = EnvConfig.optional(DELETE_PATH) ?: blocked(step, "cần dev cung cấp $DELETE_PATH")
        if (!RecordDeleteClient.isRecordPath(path)) blocked(step, "$DELETE_PATH cần có dạng /api/.../{id}")
        SHARED_CAMERAS.firstOrNull { EnvConfig.optional(it) == id }?.let { blocked(step, "camera để thử lệnh xóa không được trùng $it") }
        return path
    }

    /** Gửi một lệnh xóa camera [id] bằng [token] sau khi đủ điều kiện của [confirmedDeletePath]. */
    protected fun sendDelete(step: Int, id: String, token: String): ApiResult {
        val path = confirmedDeletePath(step, id)
        return RecordDeleteClient(token, qaOrigin()).use { it.send(path, id) }
    }

    protected fun editFixture(step: Int, forMutation: Boolean = false): ManagementCamera {
        if (forMutation) qaOrigin()
        val id = requireConfig("SF_CAM_EDIT_ID")
        val record = records(step).singleOrNull { it.identity == id }
        needFixture(record != null && record.reportedStatus.equals(ONLINE, true) && record.reportedEdge != null &&
            record.location == null && record.model == null &&
            (record.authType ?: EnvConfig.optional("SF_CAM_EDIT_AUTH_MODE")).equals(BASIC_AUTH, true),
            "cần camera riêng để sửa, Online, Basic Auth, đã gán Edge và để trống vị trí/mẫu")
        assertNotNull(record, "Bước $step: fixture camera chỉnh sửa")
        return record
    }

    protected fun emptyIp(): String {
        qaOrigin()
        val ip = requireConfig("SF_CAM_EMPTY_IP")
        needFixture(ipv4(ip) && records(1).none { it.reportedIp == ip },
            "cần IPv4 QA do dev xác nhận không có thiết bị")
        return ip
    }

    protected fun openEdit(id: String, step: Int) = openEdit(id, step, management, wizard)

    protected fun confirmCheckLabels(): List<String> {
        val labels = requireConfig("SF_CAM_EN_CONFIRM_CHECK_LABELS").split('|').map(String::trim)
        needFixture(labels.size == 2 && labels.none(String::isBlank) && labels.distinct().size == 2,
            "cần hai tên dòng xác thực và luồng khác nhau trong tóm tắt")
        return labels
    }

    protected fun checkSummaryStates(editor: CameraWizardPage, labels: List<String>, states: List<String>): Boolean =
        states.size == 2 && labels.zip(states).all { (label, state) -> editor.summaryCheckHasState(label, state) }

    protected fun closeEditor(step: Int) = closeEditor(wizard, step)

    protected fun wallTab(): CameraWallPage =
        CameraWallPage(openNewTab()).also { it.navigate(CameraWallPage.PATH) }

    protected fun dashboardTab(): DashboardPage =
        DashboardPage(openNewTab()).also { it.navigate(DashboardPage.PATH) }

    protected fun roleTab(role: Role): Pair<CameraManagementPage, LoginPage> {
        val tab = newSecondSession(role)
        val view = CameraManagementPage(tab)
        openList(view)
        return view to LoginPage(tab)
    }

    protected fun values(view: CameraManagementPage = management): List<Int?> = view.metrics().map { it.value }

    protected fun ipv4(address: String): Boolean = address.split('.').let { parts ->
        parts.size == 4 && parts.all { it.toIntOrNull() in 0..255 && it.all(Char::isDigit) }
    }

    protected companion object {
        const val BASIC_AUTH = "Basic Auth"
        const val OFFLINE = "Offline"
        const val RTSP = "RTSP"
        const val RTSP_PORT = "554"
        const val PIG_COUNTING = "Pig Counting"
        const val PPE = "PPE Compliance"
        const val FACE_MONITORING = "Face Monitoring"
        const val DELETE_DISPOSABLE = "SF_CAM_DELETE_DISPOSABLE"
        const val DELETE_PATH = "SF_CAM_API_DELETE"
        private const val NEXT_PAGE = "SF_CAM_NEXT_PAGE_EN"
        private val SHARED_CAMERAS = listOf(
            "SF_CAMERA_ID", "SF_TEST_CAMERA_ID", "SF_CAM_ONLINE_ID", "SF_CAM_OFFLINE_ID", "SF_CAM_NO_AUTH_ID", "SF_CAM_UNASSIGNED_ID",
            "SF_CAM_NO_AI_ID", "SF_CAM_NVR_ID", "SF_CAM_EDIT_ID", "SF_CAM_STOPPED_ID", "SF_CAM_CONFIGURED_ID",
            "SF_CAM_PIPELINE_STOPPED_ID", "SF_CAM_PIPELINE_RUNNING_ID", "SF_CAM_TWO_SERVICES_ID", "SF_CAM_PPE_A_ID", "SF_CAM_PPE_B_ID",
            "SF_TCWALL_ONLINE_CAMERA_ID", "SF_TCWALL_OFFLINE_CAMERA_ID", "SF_TCWALL_RECOVERY_CAMERA_ID", "SF_TCWALL_PPE_CAMERA_ID",
            "SF_TCWALL_FACE_CAMERA_ID", "SF_TCWALL_VEHICLE_CAMERA_ID", "SF_TCWALL_PIG_CAMERA_ID", "SF_CPB_CONTINUOUS_CAMERA_ID",
            "SF_CPB_SPARSE_CAMERA_ID", "SF_CPB_PARTIAL_CAMERA_ID", "SF_TCEVT_CAMERA_2_ID", "SF_TCINS_TC1_EVENT_CAMERA_ID",
            "SF_TCINS_TC2_EVENT_CAMERA_ID", "SF_TCFACE_CAMERA_ID", "SF_TCFACE_CAPTURE_CAMERA_ID", "SF_TCFMON_CAMERA_ID",
            "SF_TCROLE_CAMERA_ID", "SF_TCROLE_FACE_CAMERA_ID", "SF_TCCOMPAT_CAMERA_ID",
        )
    }
}
