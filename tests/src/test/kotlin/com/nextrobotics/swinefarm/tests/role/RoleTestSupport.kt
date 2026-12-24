package com.nextrobotics.swinefarm.tests.role

import com.nextrobotics.swinefarm.api.client.ApiCall
import com.nextrobotics.swinefarm.api.client.CameraApiClient
import com.nextrobotics.swinefarm.api.client.ConfiguredApiClient
import com.nextrobotics.swinefarm.api.client.EventApiClient
import com.nextrobotics.swinefarm.api.client.UserApiClient
import com.nextrobotics.swinefarm.api.spec.CameraListSpec
import com.nextrobotics.swinefarm.api.spec.CameraListSpec.ManagementCamera
import com.nextrobotics.swinefarm.api.spec.EventResponseSpec
import com.nextrobotics.swinefarm.api.spec.PermissionGroupSpec
import com.nextrobotics.swinefarm.api.spec.PermissionGroupSpec.Group
import com.nextrobotics.swinefarm.core.base.ApiResult
import com.nextrobotics.swinefarm.core.base.BasePage
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.pages.camera.CameraManagementPage
import com.nextrobotics.swinefarm.pages.camera.CameraManagementPage.PipelineAction
import com.nextrobotics.swinefarm.pages.camera.CameraManagementPage.PipelineTarget
import com.nextrobotics.swinefarm.pages.camera.CameraWizardPage
import com.nextrobotics.swinefarm.pages.common.LoginPage
import com.nextrobotics.swinefarm.pages.events.EventDetailPage
import com.nextrobotics.swinefarm.pages.events.EventsPage
import com.nextrobotics.swinefarm.pages.user.PermissionGroupsPage.Companion.GROUPS_EN
import com.nextrobotics.swinefarm.tests.support.CameraActionSupport
import com.nextrobotics.swinefarm.tests.support.EventFixtures
import com.nextrobotics.swinefarm.tests.support.EventFixtures.Seed
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.assertNotNull
import org.junit.jupiter.api.function.Executable
import org.opentest4j.TestAbortedException
import java.util.concurrent.TimeUnit

/** Fixture, thao tác API và phần hoàn nguyên chung của các test phân quyền. */
@Tag("TCROLE")
abstract class RoleTestSupport : CameraActionSupport() {
    override val captureSessionArtifacts = false
    protected val fixtures = EventFixtures("TCROLE", loginPage) { tokenOf() }

    /** Camera QA cố định và service đang chạy của nó; [name] là tên trước khi test đổi. */
    protected class ServiceCamera(val id: String, val name: String, val target: PipelineTarget)

    /** Phiên System Admin riêng để hoàn nguyên, không phụ thuộc trang mà test đang dừng. */
    protected val restoreWindow: LoginPage by lazy { window(Role.SYSTEM_ADMIN) }

    /** Trạng thái mà lệnh dừng, bật cuối cùng đang đưa service tới; null khi chưa có lệnh nào được nhận. */
    private var expectedState: String? = null

    private var serviceKept = false

    @AfterEach
    fun disconnectBroker() = fixtures.close()

    /** Cửa sổ thứ hai (context riêng) đã đăng nhập bằng [role]. */
    protected fun window(role: Role): LoginPage = LoginPage(newSecondSession(role)).also { it.setViewport(1440, 900) }

    /**
     * Chạy lần lượt các phần không phụ thuộc nhau: phần lỗi không chặn phần sau, để phần API vẫn được kiểm khi giao diện chưa đạt.
     * Mọi phần còn lại đều đạt thì TC mới kết thúc Blocked; phần bị chặn luôn được ghi log, kể cả khi TC Fail.
     */
    protected fun independently(vararg parts: () -> Unit) {
        val aborted = mutableListOf<TestAbortedException>()
        assertAll(parts.map { part ->
            Executable {
                try {
                    part()
                } catch (e: TestAbortedException) {
                    log.info("Phần chưa kiểm được: {}", e.message)
                    aborted += e
                }
            }
        })
        if (aborted.isNotEmpty()) throw TestAbortedException(aborted.mapNotNull { it.message }.distinct().joinToString(" | "))
    }

    /** Để trôi hết [limitMs] tính từ [started], đúng như bước "chờ N giây" của TC. */
    protected fun waitOut(view: BasePage, started: Long, limitMs: Long) {
        val deadline = started + TimeUnit.MILLISECONDS.toNanos(limitMs)
        view.waitUntil(limitMs + OPEN_LIMIT) { System.nanoTime() >= deadline }
    }

    protected fun assertDenied(result: ApiResult, step: Int, what: String) =
        assertEquals(403, result.status, "Bước $step: $what phải bị từ chối")

    // ── Nhóm quyền ────────────────────────────────────────────────────────────

    protected fun permissionGroups(step: Int): List<Group> {
        val response = UserApiClient(tokenOf()).use { it.permissionGroups() }
        assertEquals(200, response.status, "Bước $step: GET /api/permission-groups")
        val groups = PermissionGroupSpec.groups(response)
        assertNotNull(groups, "Bước $step: chưa nhận diện được schema GET /api/permission-groups")
        return groups
    }

    /** Mọi nhóm phải ở quyền mặc định trước khi chạy; khác thì Blocked, không tự sửa. Trả quyền đang có. */
    protected fun requireDefaultPermissions(): List<Group> {
        val groups = permissionGroups(1)
        val wrong = DEFAULTS.flatMap { (name, expected) ->
            val actual = groups.singleOrNull { it.name == name }?.permissions
            PermissionGroupSpec.KEYS.indices.filter { expected[it] != null && expected[it] != actual?.get(it) }
                .map { "$name / ${PermissionGroupSpec.KEYS[it]}" }
        }
        if (wrong.isNotEmpty()) blocked(1, "quyền nhóm khác mặc định: ${wrong.joinToString()}")
        return groups
    }

    // ── Event ─────────────────────────────────────────────────────────────────

    /** Publish các event `TCROLE <tên> <mã chạy>` ở camera chính. */
    protected fun publishEvents(step: Int, vararg names: String): List<Seed> {
        val camera = fixtures.camera(step)
        return names.map { fixtures.publish(step, it, camera) }
    }

    protected fun changeStatus(id: String, status: String, token: String): ApiResult =
        EventApiClient(token).use { it.updateStatus(id, status) }

    /** Status của [seeds] theo `GET /api/events?limit=50`, đúng thứ tự truyền vào. */
    protected fun eventStatuses(step: Int, seeds: List<Seed>, token: String = tokenOf()): List<String?> {
        val result = EventApiClient(token).use { it.list(50) }
        assertEquals(200, result.status, "Bước $step: GET /api/events")
        return seeds.map { seed -> EventResponseSpec.find(result, seed.marker)?.let(EventResponseSpec::status) }
    }

    protected fun openEvents(view: EventsPage, step: Int, vararg seeds: Seed) {
        val started = System.nanoTime()
        view.open()
        val opened = view.waitForPath(EventsPage.PATH, OPEN_LIMIT) && view.heading()
        val elapsed = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - started)
        assertTrue(opened && elapsed <= OPEN_LIMIT, "Bước $step: mở AI Events trong 10 giây")
        seeds.forEach { assertTrue(view.waitForEvent(it.marker, OPEN_LIMIT), "Bước $step: bảng có dòng ${it.marker}") }
    }

    protected fun openDetail(view: EventsPage, seed: Seed, id: String, step: Int): EventDetailPage {
        view.clickViewEvidence(seed.marker)
        val detail = view.onSameTab(::EventDetailPage)
        assertTrue(detail.waitForDetail(OPEN_LIMIT) == id && detail.waitForContent(OPEN_LIMIT), "Bước $step: mở chi tiết ${seed.marker}")
        assertTrue(detail.waitUntil(OPEN_LIMIT) { detail.actionsVisible() }, "Bước $step: khối thao tác đã tải")
        return detail
    }

    /** Dòng của [seed] chỉ có icon mắt, status New. Chờ thêm một nhịp để nút hiện muộn không bị bỏ sót. */
    protected fun assertNoStatusIcons(view: EventsPage, seed: Seed, step: Int) {
        view.waitUntil(SETTLE) { view.rowActionNames(seed.marker) != listOf(VIEW_EVIDENCE) }
        assertAll(
            { assertEquals(listOf(VIEW_EVIDENCE), view.rowActionNames(seed.marker), "Bước $step: cột Actions chỉ có icon mắt") },
            { assertEquals(NEW, view.status(seed.marker), "Bước $step: status trên bảng") },
        )
    }

    /** Khối thao tác không có hai nút đổi Status. */
    protected fun assertNoStatusButtons(detail: EventDetailPage, step: Int) {
        detail.waitUntil(SETTLE) { detail.actionNames().any(STATUS_BUTTONS::contains) }
        assertEquals(emptyList<String>(), detail.actionNames().filter(STATUS_BUTTONS::contains), "Bước $step: không có nút đổi Status")
    }

    // ── Camera và service ─────────────────────────────────────────────────────

    /** Camera QA cố định: đúng origin QA, Online, service đang chạy, tên không phải tên của lượt chạy trước. */
    protected fun serviceCamera(): ServiceCamera {
        qaOrigin()
        val id = requireConfig("SF_TCROLE_CAMERA_ID")
        val service = requireConfig("SF_TCROLE_SERVICE")
        val record = cameras(1).singleOrNull { it.identity == id } ?: blocked(1, "cần camera $id có trong GET /api/cameras")
        val name = record.name ?: blocked(1, "camera $id phải có tên")
        if (name.startsWith(TEST_NAME)) blocked(1, "tên camera $id còn của lượt chạy trước, trả lại tên gốc trước khi chạy")
        if (!record.reportedStatus.equals(ONLINE, true)) blocked(1, "camera $id phải Online")
        if (record.pipelines?.count { it.service == service } != 1) blocked(1, "camera $id phải có đúng một service $service")
        val camera = ServiceCamera(id, name, pipelineTarget(record, service, 1))
        requireRunning(camera, 1)
        return camera
    }

    protected fun cameras(step: Int, token: String = tokenOf()): List<ManagementCamera> {
        val result = CameraApiClient(token).use { it.list() }
        assertEquals(200, result.status, "Bước $step: GET /api/cameras")
        val list = CameraListSpec.completeManagementList(result)
        assertNotNull(list, "Bước $step: GET /api/cameras phải trả items đủ số lượng total")
        return list
    }

    protected fun cameraName(camera: ServiceCamera, step: Int, token: String = tokenOf()): String? =
        cameras(step, token).singleOrNull { it.identity == camera.id }?.name

    protected fun serviceState(camera: ServiceCamera, step: Int, token: String = tokenOf()): String? =
        cameras(step, token).state(camera.id, camera.target.service)

    /** Pipeline tự dừng sau 5 phút không có người xem (BUG-037) nên kiểm lại ngay trước bước thao tác. */
    protected fun requireRunning(camera: ServiceCamera, step: Int) {
        if (serviceState(camera, step) != RUNNING) blocked(step, "service ${camera.target.service} của ${camera.id} phải đang chạy trước khi thao tác")
    }

    protected fun assertState(camera: ServiceCamera, state: String, step: Int) {
        val limit = if (state == RUNNING) START_LIMIT else STOP_LIMIT
        assertTrue(loginPage.waitUntil(limit) { serviceState(camera, step) == state }, "Bước $step: service chuyển sang $state trong ${limit / 1000} giây")
    }

    protected fun stopByApi(camera: ServiceCamera, token: String): ApiResult {
        val path = requireConfig("SF_CAM_STOP_SERVICE_PATH")
        return commandByApi(STOPPED) { CameraApiClient(token, qaOrigin()).use { it.stopService(path, camera.id, camera.target.service) } }
    }

    /** Ghi trạng thái đích trước khi gửi: request hết giờ ở client vẫn có thể được server xử lý. Chỉ 403 mới chắc là không đổi gì. */
    private fun commandByApi(state: String, send: () -> ApiResult): ApiResult {
        val previous = expectedState
        expectedState = state
        return send().also { if (it.status == 403) expectedState = previous }
    }

    /** Bật service bằng request do dev cung cấp; chưa có thì Blocked ở [step]. */
    protected fun startByApi(camera: ServiceCamera, token: String, step: Int): ApiResult {
        val call = confirmedCall("SF_TCROLE_API_START_SERVICE", step, mapOf("cameraId" to camera.id, "service" to camera.target.service), "cameraId", "service")
        return commandByApi(RUNNING) { ConfiguredApiClient(token).use { it.send(call) } }
    }

    /** Request do dev cung cấp trong [key]; thiếu, hoặc không có chỗ điền [required], thì Blocked để không gửi nhầm đối tượng. */
    protected fun confirmedCall(key: String, step: Int, values: Map<String, String>, vararg required: String): ApiCall {
        val missing = EnvConfig.optional(key)?.let { template -> required.filter { "{$it}" !in template } }.orEmpty()
        if (missing.isNotEmpty()) blocked(step, "$key cần có ${missing.joinToString { "{$it}" }}")
        return devCall(key, step, values) ?: blocked(step, "cần request $key")
    }

    protected fun renameByApi(camera: ServiceCamera, name: String, token: String): ApiResult =
        CameraApiClient(token, qaOrigin()).use { it.rename(camera.id, name) }

    /** Bấm nút dừng hoặc bật service trên [view] và chờ nhãn, bộ nút đổi theo. */
    protected fun pressService(view: CameraManagementPage, camera: ServiceCamera, action: PipelineAction, step: Int) {
        val stopped = requireConfig(STOPPED_LABEL_KEY)
        if (action == PipelineAction.STOP) {
            expectedState = STOPPED
            command(view, camera.target, action, STOP_LIMIT, RUNNING_LABEL, stopped, step)
        } else {
            expectedState = RUNNING
            command(view, camera.target, action, START_LIMIT, stopped, RUNNING_LABEL, step)
        }
    }

    /** Nút dừng hiện, khóa suốt một nhịp chứ không chỉ lúc đang tải; bấm vào thì service vẫn chạy trên giao diện và API. */
    protected fun assertStopLocked(view: CameraManagementPage, camera: ServiceCamera, step: Int, press: Boolean = true) {
        assertTrue(view.waitUntil(OPEN_LIMIT) { view.serviceHasStatus(camera.target, RUNNING_LABEL) }, "Bước $step: nhãn service là $RUNNING_LABEL")
        assertStaysLocked(view, "Bước $step: nút dừng không bấm được") {
            view.serviceHasStatus(camera.target, RUNNING_LABEL) && view.serviceActionEnabled(camera.target, RUNNING_LABEL, PipelineAction.STOP)
        }
        assertTrue(PipelineAction.STOP in view.serviceActions(camera.target, RUNNING_LABEL), "Bước $step: nút dừng vẫn hiện")
        if (press) {
            forceStop(view, camera)
            // Service có thể cần gần hết STOP_LIMIT mới dừng: chờ ngắn hơn thì lệnh lọt qua vẫn báo đạt.
            view.waitUntil(STOP_LIMIT) { !view.serviceHasStatus(camera.target, RUNNING_LABEL) }
        }
        assertAll(
            { assertTrue(view.serviceHasStatus(camera.target, RUNNING_LABEL), "Bước $step: nhãn giữ $RUNNING_LABEL") },
            { assertEquals(RUNNING, serviceState(camera, step), "Bước $step: service vẫn chạy theo API") },
        )
    }

    /** Bấm vào nút dừng dù nút đang khóa. Việc trả service được đăng ký trước phòng khi web vẫn nhận lệnh. */
    protected fun forceStop(view: CameraManagementPage, camera: ServiceCamera) {
        keepServiceRunning(camera)
        expectedState = STOPPED
        view.forceServiceAction(camera.target, RUNNING_LABEL, PipelineAction.STOP)
    }

    protected fun assertStaysLocked(view: BasePage, message: String, enabled: () -> Boolean) =
        assertFalse(view.waitUntil(SETTLE, enabled), message)

    /** Nút thêm camera phải hiện (ẩn là Fail) và bấm vào không mở hộp. */
    protected fun assertAddLocked(view: CameraManagementPage, step: Int) {
        val wizard = view.onSameTab(::CameraWizardPage)
        assertTrue(view.addVisible(), "Bước $step: nút thêm camera hiện")
        view.forceAdd()
        assertFalse(view.waitUntil(SETTLE) { wizard.isOpen() || view.dialogOpen() }, "Bước $step: không mở hộp thêm camera")
    }

    // ── Hoàn nguyên ───────────────────────────────────────────────────────────

    protected fun keepCameraName(camera: ServiceCamera) = onTeardown("tên camera ${camera.id}") {
        if (cameraName(camera, 0) != camera.name) renameByApi(camera, camera.name, tokenOf())
        assertEquals(camera.name, cameraName(camera, 0), "Trả lại: tên camera ${camera.id}")
    }

    /** Bật lại service trên giao diện của System Admin khi test để nó dừng. Gọi nhiều lần chỉ đăng ký một lần. */
    protected fun keepServiceRunning(camera: ServiceCamera) {
        if (serviceKept) return
        // Bật lại trên giao diện cần nhãn này: thiếu thì dừng trước khi service bị tắt.
        requireConfig(STOPPED_LABEL_KEY)
        serviceKept = true
        onTeardown("service ${camera.target.service} đang chạy") { restoreService(camera) }
    }

    /** Chỉ dùng [restoreWindow]: trang của test có thể đã hỏng. Đọc trạng thái lỗi thì vẫn thử bật lại. */
    private fun restoreService(camera: ServiceCamera) {
        var running = false
        assertAll(
            {
                expectedState?.let { state ->
                    restoreWindow.waitUntil(if (state == RUNNING) START_LIMIT else STOP_LIMIT) { readState(camera) == state }
                }
                running = readState(camera) == RUNNING
            },
            {
                if (!running) {
                    val view = restoreWindow.onSameTab(::CameraManagementPage)
                    openList(view, 0)
                    pressService(view, camera, PipelineAction.START, 0)
                }
            },
            {
                assertTrue(restoreWindow.waitUntil(START_LIMIT) { readState(camera) == RUNNING },
                    "Trả lại: service ${camera.target.service} của ${camera.id} chưa chạy lại, cần bật bằng tay")
            },
        )
    }

    /** Trạng thái service; null khi API chưa trả được danh sách. */
    private fun readState(camera: ServiceCamera): String? =
        readForRestore { CameraApiClient(tokenOf()).use { it.list() } }
            ?.let(CameraListSpec::completeManagementList)?.state(camera.id, camera.target.service)

    /** Đọc API khi trả dữ liệu: khác 200 hoặc mất kết nối là "chưa đọc được", để vòng chờ và bước báo ô còn lệch vẫn chạy tiếp. */
    protected fun readForRestore(read: () -> ApiResult): ApiResult? =
        try {
            read().takeIf { it.status == 200 }
        } catch (e: IllegalStateException) {
            log.warn("Trả lại: chưa đọc được API: {}", e.message)
            null
        }

    protected companion object {
        const val NEW = "New"
        const val RESOLVED = EventsPage.RESOLVED
        const val FALSE_POSITIVE = EventsPage.FALSE_POSITIVE
        const val RESOLVE = "Resolve"
        const val VIEW_EVIDENCE = "View Evidence"
        const val TEST_NAME = "TCROLE"
        const val STOP_LIMIT = 10_000L
        private const val START_LIMIT = 30_000L
        const val SETTLE = 1_500L
        private const val STOPPED_LABEL_KEY = "SF_CAM_EN_STOPPED"
        private val STATUS_BUTTONS = setOf(RESOLVE, FALSE_POSITIVE)

        /** Quyền mặc định theo thứ tự [PermissionGroupSpec.KEYS]; null là giá trị TC không nêu. */
        private val DEFAULTS: Map<String, List<String?>> = GROUPS_EN.zip(
            listOf(
                listOf("true", "true", null, "true", "true", "false"),
                listOf("true", "true", PermissionGroupSpec.USER_MANAGEMENT_ADD_DELETE, "true", "true", "false"),
                listOf("true", "true", PermissionGroupSpec.USER_MANAGEMENT_ADD, "true", "true", "false"),
                listOf("false", "false", PermissionGroupSpec.USER_MANAGEMENT_NONE, "false", "true", "false"),
            ),
        ).toMap()
    }
}
