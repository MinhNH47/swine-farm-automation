package com.nextrobotics.swinefarm.tests.camera

import com.nextrobotics.swinefarm.api.client.CameraApiClient
import com.nextrobotics.swinefarm.api.spec.CameraListSpec
import com.nextrobotics.swinefarm.api.spec.CameraListSpec.ManagementCamera
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.base.BasePage
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.pages.camera.CameraManagementPage
import com.nextrobotics.swinefarm.pages.camera.CameraManagementPage.PipelineTarget
import com.nextrobotics.swinefarm.pages.camera.CameraWallPage
import com.nextrobotics.swinefarm.pages.camera.CameraWizardPage
import com.nextrobotics.swinefarm.pages.camera.CameraWizardPage.CameraFixture
import com.nextrobotics.swinefarm.pages.camera.CameraWizardPage.Step
import com.nextrobotics.swinefarm.pages.common.DashboardPage
import com.nextrobotics.swinefarm.pages.common.LoginPage
import com.nextrobotics.swinefarm.tests.support.AppTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assumptions.abort
import org.junit.jupiter.api.assertNotNull
import java.net.URI
import java.util.UUID
import java.util.concurrent.TimeUnit

abstract class CameraFlowSupport : AppTest() {
    override val captureSessionArtifacts = false

    protected lateinit var management: CameraManagementPage
    protected lateinit var wizard: CameraWizardPage
    protected lateinit var admin: LoginPage

    protected fun openManagement() {
        loginAs()
        admin = loginPage.onSameTab(::LoginPage)
        management = navBar.onSameTab(::CameraManagementPage)
        wizard = management.onSameTab(::CameraWizardPage)
        openList(management)
    }

    protected fun openList(view: CameraManagementPage) {
        view.navigate(CameraManagementPage.PATH)
        assertTrue(view.waitUntil(10_000) { view.isCameraTableVisible() }, "Bước 1: bảng Quản lý camera đã mở")
    }

    protected fun browserToken(login: LoginPage = admin): String {
        val token = login.storedSessionToken()
        assertNotNull(token, "Bước 1: thiếu cpf_token của phiên UI")
        return token
    }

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

    protected fun qaOrigin(): String {
        val configured = requireConfig("SF_CAM_QA_ORIGIN").trimEnd('/')
        val uri = runCatching { URI(configured) }.getOrNull()
        needFixture(uri != null && uri.isAbsolute && uri.host != null && uri.rawUserInfo == null &&
            uri.path.isEmpty() && uri.rawQuery == null && uri.rawFragment == null && configured == EnvConfig.baseUrl.trimEnd('/'),
            "SF_CAM_QA_ORIGIN phải là origin QA đã xác nhận và trùng SF_URL")
        return configured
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

    protected fun assertStep(view: CameraWizardPage, step: Step, number: Int) {
        assertTrue(view.waitUntil { view.at(step) }, "Bước $number: mở " + step.title)
    }

    protected fun next(view: CameraWizardPage, step: Step, number: Int) {
        view.next()
        assertStep(view, step, number)
    }

    protected fun toConfirm(view: CameraWizardPage, current: Step, number: Int) {
        Step.entries.drop(current.ordinal + 1).forEach { next(view, it, number) }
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

    protected fun createOwnedCamera(fixture: CameraFixture, models: Set<String> = emptySet()) {
        openAdd(fixture)
        enterBasic(wizard, fixture)
        checkSuccess(wizard, 2)
        next(wizard, Step.AI, 3)
        models.forEach { wizard.setModel(it, true) }
        next(wizard, Step.CONFIRM, 4)
        assertTrue(wizard.submitEnabled(), "Bước 4: nút thêm bật sau khi hai lần kiểm tra đạt")
        val submitted = System.nanoTime()
        assertTrue(wizard.submit(), "Bước 5: POST tạo camera QA thành công")
        assertTrue(observeWithin(wizard, submitted, 5_000) { !wizard.isOpen() && management.hasCamera(fixture.id) },
            "Bước 5: camera QA đã được thêm")
        assertTrue(byId(fixture.id, 5).name == fixture.name, "Bước 5: danh tính camera mới khớp fixture")
    }

    protected fun <T> withOwnedCamera(fixture: CameraFixture, action: () -> T): T =
        AutoCloseable { removeOwnedCamera(fixture) }.use { action() }

    private fun removeOwnedCamera(fixture: CameraFixture) {
        val origin = qaOrigin()
        CameraApiClient(browserToken(), origin).use { client ->
            var record: ManagementCamera? = null
            management.waitUntil(5_000) {
                record = findOwned(client, fixture.id)
                record != null
            }
            val owned = record ?: return
            assertTrue(owned.reportedIp == fixture.ip && owned.identity == fixture.id,
                "Hoàn nguyên: IP và mã phải khớp đúng camera QA do ca này tạo")
            assertTrue(client.remove(fixture.id).isSuccess, "Hoàn nguyên: xóa đúng camera QA do ca này tạo")
            assertTrue(management.waitUntil(5_000) { findOwned(client, fixture.id) == null },
                "Hoàn nguyên: API không còn camera QA")
        }
    }

    private fun findOwned(client: CameraApiClient, id: String): ManagementCamera? {
        val result = client.list()
        assertEquals(200, result.status, "Hoàn nguyên: GET /api/cameras")
        val cameraList = CameraListSpec.completeManagementList(result)
        assertNotNull(cameraList, "Hoàn nguyên: GET thiếu danh sách camera đầy đủ, chưa thể xác nhận đã dọn fixture")
        return cameraList.singleOrNull { it.identity == id }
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

    protected fun openEdit(id: String, step: Int, view: CameraManagementPage = management, editor: CameraWizardPage = wizard) {
        view.openEditById(id)
        assertStep(editor, Step.INFO, step)
    }

    protected fun saveEdit(editor: CameraWizardPage, step: Int, timeoutMs: Long = 5_000): Long {
        assertTrue(editor.submitEnabled(), "Bước $step: nút Lưu thay đổi khả dụng")
        val started = System.nanoTime()
        editor.confirm()
        assertTrue(observeWithin(editor, started, timeoutMs) { !editor.isOpen() }, "Bước $step: hộp sửa đóng sau khi lưu")
        return started
    }

    protected fun observeWithin(view: BasePage, started: Long, limitMs: Long, condition: () -> Boolean): Boolean {
        val deadline = started + TimeUnit.MILLISECONDS.toNanos(limitMs)
        val remaining = TimeUnit.NANOSECONDS.toMillis(deadline - System.nanoTime())
        return remaining > 0 && view.waitUntil(remaining) { condition() && System.nanoTime() <= deadline }
    }

    protected fun pipelineTarget(record: ManagementCamera, service: String, step: Int): PipelineTarget {
        val names = record.pipelines?.map { it.service }
        assertNotNull(names, "Bước $step: API cần danh sách service của riêng camera")
        assertTrue(service in names && names.size == names.toSet().size, "Bước $step: service phải có và duy nhất trên camera")
        val id = record.identity
        assertNotNull(id, "Bước $step: mã camera mục tiêu")
        return PipelineTarget(id, service, names.toSet())
    }

    protected fun confirmCheckLabels(): List<String> {
        val labels = requireConfig("SF_CAM_EN_CONFIRM_CHECK_LABELS").split('|').map(String::trim)
        needFixture(labels.size == 2 && labels.none(String::isBlank) && labels.distinct().size == 2,
            "cần hai tên dòng xác thực và luồng khác nhau trong tóm tắt")
        return labels
    }

    protected fun checkSummaryStates(editor: CameraWizardPage, labels: List<String>, states: List<String>): Boolean =
        states.size == 2 && labels.zip(states).all { (label, state) -> editor.summaryCheckHasState(label, state) }

    protected fun closeEditor(view: CameraWizardPage = wizard, step: Int) {
        view.close()
        assertFalse(view.isOpen(), "Bước $step: hộp camera đóng")
    }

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
        const val ONLINE = "Online"
        const val OFFLINE = "Offline"
        const val RTSP = "RTSP"
        const val RTSP_PORT = "554"
        const val PIG_COUNTING = "Pig Counting"
        const val PPE = "PPE Compliance"
        const val FACE_MONITORING = "Face Monitoring"
    }
}
