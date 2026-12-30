package com.nextrobotics.swinefarm.tests.camera

import com.nextrobotics.swinefarm.api.client.CameraApiClient
import com.nextrobotics.swinefarm.api.spec.CameraListSpec
import com.nextrobotics.swinefarm.api.spec.CameraListSpec.ManagementCamera
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.base.BasePage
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
import com.nextrobotics.swinefarm.tests.support.DeleteRequest
import com.nextrobotics.swinefarm.tests.support.InstallationCheckpoints
import com.nextrobotics.swinefarm.tests.support.RefusedDeletes
import com.nextrobotics.swinefarm.tests.support.SharedCameras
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

    /** Danh sách camera cho bước trả lại, dùng với `readForRestore` nên chưa kiểm mã trả về. */
    protected fun cameraList(): ApiResult = CameraApiClient(browserToken()).use { it.list() }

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

    /**
     * Web có thể ghi camera sau khi nút thêm báo hết giờ (PB-082), nên chưa yêu cầu gỡ lần nào thì theo dõi hết [LATE_CREATE] rồi mới coi là chưa tạo.
     */
    private fun verifyRemoved(fixture: CameraFixture) {
        CameraApiClient(browserToken(), qaOrigin()).use { client ->
            var owned = findOwned(client, fixture.id)
            if (owned == null && removal == null) {
                pollApi(management, LATE_CREATE) { findOwned(client, fixture.id).also { owned = it } != null }
                if (owned == null) log.warn("Hoàn nguyên: sau {} giây API chưa có camera {}. Đã bấm nút thêm thì cần dev kiểm lại và gỡ", LATE_CREATE / 1000, fixture.id)
            }
            val record = owned ?: return
            assertTrue(record.reportedIp == fixture.ip, "Hoàn nguyên: camera mang mã của ca này không đúng IP fixture, chưa yêu cầu gỡ")
            assertTrue(cameraRemoved(fixture), "Hoàn nguyên: camera ${fixture.id} còn trên web vì chưa có xác nhận gỡ của dev")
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
        val pages = (total - 1) / CameraManagementPage.PAGE_SIZE + 1
        val next = EnvConfig.optional(NEXT_PAGE)
        if (pages > 1 && next == null) block("Bước $step cần dev xác nhận $NEXT_PAGE để xem các trang sau của bảng")
        repeat(if (next == null) 1 else pages) { index ->
            if (index > 0) assertTrue(view.nextCameraPage(next.orEmpty()), "Bước $step: mở trang ${index + 1} của bảng camera")
            assertNoDeleteControls(view, step, "$who không thấy thao tác xóa ở trang ${index + 1}")
        }
        if (pages > 1) openList(view, step)
    }

    /**
     * Trang và hộp đang mở không có điều khiển xóa. Quyền của tài khoản có thể tải sau bảng rồi mới thêm nút (PB-042, PB-091),
     * nên chờ request của trang xong và theo dõi thêm [LATE_CONTROL]. Trang còn request chưa trả lời thì Blocked, không kết luận là không có nút.
     */
    protected fun assertNoDeleteControls(view: BasePage, step: Int, what: String) {
        waitForQuietNetwork(view)
        val loaded = view.waitUntil { allAnswered("/api/") }
        assertEquals(emptyList<String>(), view.onSameTab(::DeleteControlsPage).appearingOnPage(LATE_CONTROL), "Bước $step: $what")
        if (!loaded) blocked(step, "chưa kết luận được \"$what\" vì trang còn request chưa trả lời")
    }

    /**
     * Lệnh xóa camera khai ở [idKey] bằng [token] của nhóm [who], API phải trả 403. Gọi trước khi ca đổi tên camera, vì phải so tên với API
     * để chứng minh đúng bản ghi; lệnh chỉ được gửi khi gọi hàm trả về. Thiếu điều kiện thì chỉ hàm đó Blocked, các bước khác của ca vẫn chạy.
     */
    protected fun forbiddenDelete(step: Int, idKey: String, who: String, token: String): () -> Unit {
        val prepared = runCatching {
            val target = SharedCameras.deleteTarget(step, idKey, DELETE_PATH, cameraResult(step))
            RefusedDeletes.prepare(step, qaOrigin(), DELETE_DISPOSABLE, browserToken(), listOf(DeleteRequest(who, token, target)), listOf(403))
        }
        return { prepared.getOrThrow().sendAll() }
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
        private const val LATE_CONTROL = 2_000L
        private const val LATE_CREATE = 60_000L
    }
}
