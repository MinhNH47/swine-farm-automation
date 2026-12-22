package com.nextrobotics.swinefarm.tests.camera

import com.nextrobotics.swinefarm.api.client.CameraApiClient
import com.nextrobotics.swinefarm.api.client.DashboardApiClient
import com.nextrobotics.swinefarm.api.spec.CameraListSpec.ManagementCamera
import com.nextrobotics.swinefarm.api.spec.DashboardSpec
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.pages.camera.CameraManagementPage
import com.nextrobotics.swinefarm.pages.camera.CameraManagementPage.Column
import com.nextrobotics.swinefarm.pages.camera.CameraManagementPage.PipelineAction
import com.nextrobotics.swinefarm.pages.camera.CameraWizardPage
import com.nextrobotics.swinefarm.pages.camera.CameraWizardPage.Step
import com.nextrobotics.swinefarm.pages.common.DashboardPage
import com.nextrobotics.swinefarm.tests.support.leftOf
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import java.util.concurrent.TimeUnit

@Tag("TCCAM")
class CameraLifecycleTest : CameraFlowSupport() {

    @Test
    @Tag("TCCAM_010") @Tag("E2ECase")
    @DisplayName("TCCAM_010 Bật, dừng và khởi động lại đúng pipeline")
    fun TCCAM_010() {
        qaOrigin()
        openManagement()
        val stoppedId = requireConfig("SF_CAM_STOPPED_ID")
        val runningId = requireConfig("SF_CAM_ONLINE_ID")
        val stoppedService = requireConfig("SF_CAM_STOPPED_SERVICE")
        val runningService = requireConfig("SF_CAM_RUNNING_SERVICE")
        val restartPath = requireConfig("SF_CAM_RESTART_PATH")
            .replace("{cameraId}", runningId).replace("{service}", runningService)
        needFixture(stoppedId != runningId, "cần hai camera QA khác nhau dành riêng để bật/dừng và restart")
        val baseline = records(1)
        needFixture(baseline.state(stoppedId, stoppedService) == STOPPED &&
            baseline.state(runningId, runningService) == RUNNING, "cần hai service QA có state stopped và running")
        val document = management.documentIdentity()
        val stoppedText = requireConfig("SF_CAM_EN_STOPPED")
        AutoCloseable {
            val current = records(7)
            if (current.state(stoppedId, stoppedService) == RUNNING) {
                command(management, stoppedId, stoppedService, PipelineAction.STOP, 10_000, stoppedText, 7)
            }
            if (current.state(runningId, runningService) == STOPPED) {
                command(management, runningId, runningService, PipelineAction.START, 30_000, RUNNING_LABEL, 7)
            }
            val restored = records(7)
            assertAll(
                { assertEquals(STOPPED, restored.state(stoppedId, stoppedService), "Bước 7: service dừng về trạng thái đầu") },
                { assertEquals(RUNNING, restored.state(runningId, runningService), "Bước 7: service chạy về trạng thái đầu") },
            )
        }.use {
            command(management, stoppedId, stoppedService, PipelineAction.START, 30_000, RUNNING_LABEL, 2)
            assertEquals(document, management.documentIdentity(), "Bước 1: trang giữ nguyên document")
            val afterStart = records(3)
            assertAll(
                { assertEquals(RUNNING, afterStart.state(stoppedId, stoppedService), "Bước 3: API xác nhận đúng service đã chạy") },
                { assertTrue(baseline.otherStates(stoppedId, stoppedService) == afterStart.otherStates(stoppedId, stoppedService),
                    "Bước 3: trạng thái của các service khác không thay đổi") },
            )
            command(management, stoppedId, stoppedService, PipelineAction.STOP, 10_000, stoppedText, 4)
            clearNetwork()
            management.actOnService(runningId, runningService, PipelineAction.RESTART)
            assertTrue(management.waitUntil(30_000) {
                apiCalls().any { it.path == restartPath && it.method == "POST" && it.status in 200..299 } &&
                    hasPipeline(management, runningId, runningService, RUNNING_LABEL)
            }, "Bước 6: request khởi động lại đúng service thành công và về Running")
            assertAll(
                { assertEquals(document, management.documentIdentity(), "Bước 5: khởi động lại không tải trang") },
                { assertTrue(hasPipeline(management, stoppedId, stoppedService, stoppedText), "Bước 6: service khác vẫn dừng") },
            )
        }
    }

    @Test
    @Tag("TCCAM_013") @Tag("E2ECase")
    @DisplayName("TCCAM_013 Hủy và xác nhận xóa camera kiểm thử")
    fun TCCAM_013() {
        qaOrigin()
        openManagement()
        val fixture = addFixture()
        val title = requireConfig("SF_CAM_EN_DELETE_TITLE")
        val irreversible = requireConfig("SF_CAM_EN_DELETE_IRREVERSIBLE")
        withOwnedCamera(fixture) {
            createOwnedCamera(fixture)
            val previous = values()
            val firstCount = management.tableCount()
            val state = management.rowStatus(fixture.id)?.label
            assertNotNull(firstCount, "Bước 1: dòng đếm camera")
            assertTrue(previous.size == 4 && previous.all { it != null } && state in setOf(ONLINE, OFFLINE),
                "Bước 1: đọc đủ bốn box và trạng thái camera fixture")
            val document = management.documentIdentity()
            management.openDeleteById(fixture.id)
            val (cancel, remove) = management.actionPositions()
            assertAll(
                { assertEquals(title, management.dialogTitle(), "Bước 2: tiêu đề xác nhận") },
                { assertTrue(management.overlayCoversViewport() && centered(management), "Bước 2: hộp giữa, nền phủ tối cả sidebar") },
                {
                    val message = management.deleteDialogMessage().orEmpty()
                    assertTrue(message.contains(fixture.name + " (" + fixture.id + ")") && message.contains(irreversible),
                        "Bước 2: cảnh báo chứa tên, mã và thông tin không thể hoàn tác")
                },
                { assertTrue(leftOf(cancel, remove) && management.cancelStyle().border.a > 0,
                    "Bước 2: nút Hủy có viền bên trái nút xóa") },
            )
            management.clickOutsideDialog()
            assertTrue(management.dialogOpen(), "Bước 3: bấm ngoài không đóng hộp")
            management.cancelDelete()
            assertTrue(management.waitUntil(5_000) { !management.dialogOpen() && management.hasCamera(fixture.id) && values() == previous },
                "Bước 4: Hủy giữ camera và bốn box")
            management.openDeleteById(fixture.id)
            assertColor("#E7000B", management.deleteStyle().background, "Bước 5: nút Xóa nền đỏ")
            management.confirmDelete()
            val expected = previous.mapIndexed { index, value ->
                if (index == 0 || index == 1 && state == ONLINE || index == 2 && state == OFFLINE) value?.minus(1) else value
            }
            assertTrue(management.waitUntil(5_000) {
                !management.hasCamera(fixture.id) && values() == expected &&
                    management.tableCount()?.total == firstCount.total - 1
            }, "Bước 6: camera biến mất, số box và dòng đếm cập nhật trong 5 giây")
            assertAll(
                { assertEquals(document, management.documentIdentity(), "Bước 6: không tải lại trang") },
                { assertFalse(records(7).any { it.identity == fixture.id }, "Bước 7: API không còn camera đã xóa") },
            )
        }
    }

    @Test
    @Tag("TCCAM_016") @Tag("SecurityPermissionCase")
    @DisplayName("TCCAM_016 Quyền Operator xem camera và chặn ghi")
    fun TCCAM_016() {
        val origin = qaOrigin()
        openManagement()
        val fixture = addFixture()
        val stopPath = requireConfig("SF_CAM_STOP_SERVICE_PATH")
        val detailLabels = requireConfig("SF_CAM_DETAIL_LABELS_EN").split('|').map(String::trim)
        withOwnedCamera(fixture) {
            createOwnedCamera(fixture, setOf(PIG_COUNTING))
            configuredRunning(fixture.id, 1)
            val (operator, operatorLogin) = roleTab(Role.OPERATOR)
            val controls = operator.onSameTab(::CameraWizardPage)
            assertAll(
                { assertTrue(operator.addVisible() && operator.actions(fixture.id).any { it.icon?.contains("settings") == true },
                    "Bước 1: nút thêm và sửa hiện với Operator") },
                { assertEquals(RUNNING_ACTIONS, operator.serviceActions(fixture.id, PIG_COUNTING), "Bước 1: nút service hiện") },
            )
            operator.tryAdd()
            assertFalse(controls.isOpen(), "Bước 2: Operator không mở được hộp thêm")
            operator.tryEdit(fixture.id)
            assertFalse(controls.isOpen(), "Bước 3: Operator không mở được hộp sửa")
            assertNoDelete(operator, 4)
            operator.tryServiceAction(fixture.id, PIG_COUNTING, PipelineAction.STOP)
            assertTrue(hasPipeline(operator, fixture.id, PIG_COUNTING, RUNNING_LABEL), "Bước 5: service vẫn Running")
            operator.openDetails(fixture.id)
            assertEquals(detailLabels, operator.detailLabels(), "Bước 6: Operator mở được đủ dữ liệu chi tiết")
            operator.closeDetails()
            assertTrue(records(7, operatorLogin).any { it.identity == fixture.id }, "Bước 7: Operator đọc được danh sách")
            CameraApiClient(browserToken(operatorLogin), origin).use { client ->
                assertAll(
                    { assertEquals(403, client.rename(fixture.id, "TCCAM op $runId").status, "Bước 8: Operator sửa trả 403") },
                    { assertEquals(403, client.stopService(stopPath, fixture.id, PIG_COUNTING).status, "Bước 9: Operator dừng trả 403") },
                    { assertEquals(403, client.remove(fixture.id).status, "Bước 10: Operator xóa trả 403") },
                )
            }
            val after = records(11, operatorLogin)
            assertTrue(after.singleOrNull { it.identity == fixture.id }?.name == fixture.name &&
                after.state(fixture.id, PIG_COUNTING) == RUNNING, "Bước 11: API xác nhận tên và service giữ nguyên")
        }
    }

    @Test
    @Tag("TCCAM_017") @Tag("SecurityPermissionCase")
    @DisplayName("TCCAM_017 Quyền Pigpro thêm, sửa và điều khiển pipeline")
    fun TCCAM_017() {
        val origin = qaOrigin()
        openManagement()
        val fixture = addFixture()
        val stopped = requireConfig("SF_CAM_EN_STOPPED")
        withOwnedCamera(fixture) {
            createOwnedCamera(fixture, setOf(PIG_COUNTING))
            configuredRunning(fixture.id, 1)
            val (pigpro, login) = roleTab(Role.PIGPRO)
            val editor = pigpro.onSameTab(::CameraWizardPage)
            val count = pigpro.tableCount()
            editor.open()
            assertStep(editor, Step.INFO, 1)
            closeEditor(editor, 2)
            assertEquals(count, pigpro.tableCount(), "Bước 2: đóng form thêm không đổi dòng đếm")
            val original = byId(fixture.id, 3).name
            assertNotNull(original, "Bước 3: tên camera trước sửa")
            val updated = "TCCAM pigpro $runId"
            renameCamera(pigpro, editor, fixture.id, updated, 3)
            command(pigpro, fixture.id, PIG_COUNTING, PipelineAction.STOP, 10_000, stopped, 5)
            command(pigpro, fixture.id, PIG_COUNTING, PipelineAction.START, 30_000, RUNNING_LABEL, 6)
            assertNoDelete(pigpro, 7)
            CameraApiClient(browserToken(login), origin).use { client ->
                assertEquals(403, client.remove(fixture.id).status, "Bước 7: Pigpro xóa trả 403")
            }
            val current = records(8, login)
            assertTrue(current.singleOrNull { it.identity == fixture.id }?.name == updated &&
                current.state(fixture.id, PIG_COUNTING) == RUNNING, "Bước 8: tên mới và service Running trong API")
            renameCamera(pigpro, editor, fixture.id, original, 9)
        }
    }

    @Test
    @Tag("TCCAM_027") @Tag("E2ECase")
    @DisplayName("TCCAM_027 Khóa thêm đến khi hai kiểm tra đạt và đồng bộ camera mới")
    fun TCCAM_027() {
        qaOrigin()
        openManagement()
        val fixture = addFixture()
        needFixture(requireConfig("SF_CAM_TEST_DUPLICATE_USER_CONFIRMED") == "true",
            "dev cần xác nhận user camera test trùng user của một camera đã có")
        val pending = requireConfig("SF_CAM_EN_CONFIRM_PENDING").split('|').map(String::trim)
        val passed = requireConfig("SF_CAM_EN_CONFIRM_OK").split('|').map(String::trim)
        needFixture(pending.size == 2 && passed.size == 2, "cần hai nhãn chưa kiểm tra và hai nhãn đạt")
        val previous = values()
        val total = previous.getOrNull(0)
        val ai = previous.getOrNull(3)
        assertNotNull(total, "Bước 1: tổng camera trước khi thêm")
        assertNotNull(ai, "Bước 1: số AI Enabled trước khi thêm")
        withOwnedCamera(fixture) {
            openAdd(fixture)
            enterBasic(wizard, fixture)
            next(wizard, Step.AI, 2)
            wizard.setModel(PIG_COUNTING, true)
            next(wizard, Step.CONFIRM, 2)
            assertTrue(pending.all(wizard::resultVisible) && !wizard.submitEnabled(),
                "Bước 3: hai dòng chưa kiểm tra và nút thêm khóa")
            val back = requireConfig("SF_CAM_EN_PREVIOUS")
            repeat(2) { wizard.previous(back) }
            assertStep(wizard, Step.AUTH, 4)
            checkResult(wizard, true, requireConfig("SF_CAM_EN_AUTH_OK"), 4)
            toConfirm(wizard, Step.AUTH, 4)
            assertTrue(wizard.resultVisible(passed.first()) && wizard.resultVisible(pending.last()) && !wizard.submitEnabled(),
                "Bước 4: chỉ xác thực đạt vẫn khóa thêm vì chưa kiểm tra luồng")
            repeat(2) { wizard.previous(back) }
            assertStep(wizard, Step.AUTH, 4)
            checkResult(wizard, false, requireConfig("SF_CAM_EN_STREAM_OK"), 4)
            toConfirm(wizard, Step.AUTH, 4)
            assertTrue(passed.all(wizard::resultVisible) && wizard.submitEnabled(),
                "Bước 4: hai kiểm tra đạt và nút thêm mở")
            val document = management.documentIdentity()
            val submitted = System.nanoTime()
            assertTrue(wizard.submit(), "Bước 5: POST tạo camera QA thành công")
            val createBudget = (5_000 - TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - submitted)).coerceAtLeast(1)
            assertTrue(management.waitUntil(createBudget) {
                val counts = values()
                !wizard.isOpen() && management.hasCamera(fixture.id) && counts[0] == total + 1 && counts[3] == ai + 1
            }, "Bước 5–6: thêm thành công với user trùng, bảng và box cập nhật trong 5 giây")
            assertEquals(document, management.documentIdentity(), "Bước 6: bảng cập nhật không F5")
            val wall = wallTab()
            val timeLeft = 10_000 - TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - submitted)
            assertTrue(timeLeft > 0 && wall.waitUntil(timeLeft) { wall.tileVisible(fixture.name, fixture.zone) },
                "Bước 7: Camera Wall hiện camera mới trong 10 giây")
            val dashboard = dashboardTab()
            assertTrue(dashboard.waitUntil { totalOnDashboard(dashboard) == total + 1 }, "Bước 7: Dashboard tăng tổng camera")
            val dashboardResponse = DashboardApiClient(browserToken()).use { it.overview() }
            val cameraTotals = DashboardSpec.cameraTotals(dashboardResponse)
            assertTrue(dashboardResponse.status == 200 && cameraTotals != null &&
                cameraTotals.active + cameraTotals.offline == total + 1, "Bước 7: tổng camera từ API Dashboard tăng")
            val created = byId(fixture.id, 8)
            assertAll(
                { assertTrue(created.aiModels?.any { it == PIG_COUNTING } == true && created.pipelines?.any { it.service == PIG_COUNTING } == true,
                    "Bước 8: API có mô hình và service Pig Counting") },
                { assertTrue(management.rowStatus(fixture.id)?.label.equals(created.reportedStatus, true),
                    "Bước 6: trạng thái bảng khớp trạng thái API") },
                { assertTrue(hasPipeline(management, fixture.id, PIG_COUNTING, pipelineLabel(created, PIG_COUNTING)),
                    "Bước 6: nhãn Pipeline khớp trạng thái API") },
            )
            management.openDeleteById(fixture.id)
            management.confirmDelete()
            assertTrue(management.waitUntil(5_000) { !management.hasCamera(fixture.id) && values().firstOrNull() == total },
                "Bước 9: xóa camera test và tổng về giá trị đầu")
            assertFalse(records(10).any { it.identity == fixture.id }, "Bước 10: API không còn camera test")
        }
    }

    @Test
    @Tag("TCCAM_031") @Tag("E2ECase")
    @DisplayName("TCCAM_031 Hủy và lưu đổi tên, mô hình rồi hoàn nguyên")
    fun TCCAM_031() {
        qaOrigin()
        openManagement()
        val fixture = editFixture(1, forMutation = true)
        val id = fixture.identity.orEmpty()
        val name = fixture.name
        val models = fixture.aiModels
        assertNotNull(name, "Bước 1: có tên gốc")
        needFixture(models != null && FACE_MONITORING !in models, "camera sửa chưa được gán Face Monitoring")
        val pending = requireConfig("SF_CAM_EN_CONFIRM_PENDING").split('|').map(String::trim)
        val cameraLabels = requireConfig("SF_CAM_EN_SUMMARY_CAMERA").split('|').map(String::trim)
        val connectionLabels = requireConfig("SF_CAM_EN_SUMMARY_CONNECTION").split('|').map(String::trim)
        val wall = wallTab()
        val wallDocument = wall.documentIdentity()
        val newName = "TCCAM sửa $runId"
        openEdit(id, 1)
        wizard.changeName(newName)
        assertTrue(wizard.basics().name == newName, "Bước 1: ô tên nhận giá trị mới")
        wizard.cancel()
        openEdit(id, 2)
        assertTrue(wizard.basics().name == name, "Bước 2: hủy giữ tên cũ")
        wizard.changeName(newName)
        next(wizard, Step.CONNECTION, 3)
        next(wizard, Step.AUTH, 3)
        next(wizard, Step.AI, 3)
        wizard.setModel(FACE_MONITORING, true)
        next(wizard, Step.CONFIRM, 3)
        assertAll(
            { assertTrue(wizard.summaryReadOnly() && cameraLabels.size == 8 &&
                cameraLabels.all { wizard.summaryItem(it) != null } && connectionLabels.size == 10 &&
                connectionLabels.all { wizard.summaryItem(it) != null }, "Bước 4: hai cột tóm tắt với đủ thông tin") },
            { assertTrue(pending.size == 2 && pending.all(wizard::resultVisible) &&
                wizard.resultVisible(FACE_MONITORING), "Bước 4: hai dòng chưa kiểm tra và mô hình mới") },
            { assertTrue(wizard.submitEnabled() && wizard.confirmIcon().orEmpty().contains("save"),
                "Bước 4: nút lưu mở, icon đĩa") },
            { assertColor("#155DFC", wizard.confirmStyle(), "Bước 4: nút lưu màu xanh") },
        )
        AutoCloseable {
            if (management.dialogOpen()) management.closeDetails()
            openEdit(id, 10)
            wizard.changeName(name)
            next(wizard, Step.CONNECTION, 10)
            next(wizard, Step.AUTH, 10)
            next(wizard, Step.AI, 10)
            wizard.setModel(FACE_MONITORING, false)
            next(wizard, Step.CONFIRM, 10)
            saveEdit(wizard, 10)
            val restored = byId(id, 10)
            assertTrue(restored.name == name && restored.aiModels?.toSet() == models?.toSet(),
                "Bước 10: API xác nhận tên và mô hình về trạng thái đầu")
            assertTrue(management.waitUntil(5_000) { management.rowDetails(id)?.name == name &&
                management.aiBadges(id).none { it.label == FACE_MONITORING } }, "Bước 10: bảng về tên và mô hình cũ")
        }.use {
            val document = management.documentIdentity()
            val started = System.nanoTime()
            saveEdit(wizard, 5)
            val tableBudget = (5_000 - TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - started)).coerceAtLeast(1)
            assertTrue(management.waitUntil(tableBudget) { management.rowDetails(id)?.name == newName &&
                FACE_MONITORING in management.cameraCell(id, Column.PIPELINE).orEmpty() &&
                management.aiBadges(id).any { it.label == FACE_MONITORING } }, "Bước 6: tên, AI và pipeline cập nhật")
            val remaining = 5_000 - TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - started)
            assertTrue(remaining > 0 && wall.waitUntil(remaining) { wall.tileVisible(newName, fixture.zone) }, "Bước 8: Camera Wall đổi tên trong 5 giây")
            management.openDetails(id)
            assertTrue(management.dialogTitle() == newName && management.detailValues().any { FACE_MONITORING in it },
                "Bước 7: chi tiết hiện tên và mô hình mới")
            management.closeDetails()
            assertTrue(document == management.documentIdentity() && wallDocument == wall.documentIdentity(),
                "Bước 8: hai trang giữ nguyên document")
            val current = byId(id, 9)
            assertTrue(current.name == newName && current.aiModels?.contains(FACE_MONITORING) == true,
                "Bước 9: API khớp tên và AI mới")
        }
    }

    @Test
    @Tag("TCCAM_033") @Tag("RecoveryCase")
    @DisplayName("TCCAM_033 Đổi IP và khôi phục trạng thái ở ba trang")
    fun TCCAM_033() {
        qaOrigin()
        openManagement()
        val fixture = editFixture(1, forMutation = true)
        val originalIp = fixture.ip
        val name = fixture.name
        val id = fixture.identity.orEmpty()
        assertNotNull(originalIp, "Bước 1: API có IP gốc")
        assertNotNull(name, "Bước 1: tên camera fixture")
        val unreachable = emptyIp()
        needFixture(originalIp != unreachable && ipv4(originalIp), "cần IP gốc và IPv4 QA trống khác nhau")
        val streamOk = requireConfig("SF_CAM_EN_STREAM_OK")
        val initial = values()
        val initialOnline = initial.getOrNull(1)
        val initialOffline = initial.getOrNull(2)
        assertNotNull(initialOnline, "Bước 1: số Online trước sửa")
        assertNotNull(initialOffline, "Bước 1: số Offline trước sửa")
        assertEquals(ONLINE, management.rowStatus(id)?.label, "Bước 1: camera Online trước đổi IP")
        val document = management.documentIdentity()
        var recoveryWall: com.nextrobotics.swinefarm.pages.camera.CameraWallPage? = null
        var recoveryDashboard: DashboardPage? = null
        AutoCloseable {
            if (wizard.isOpen()) closeEditor(step = 6)
            openEdit(id, 6)
            next(wizard, Step.CONNECTION, 6)
            wizard.enterIp(originalIp)
            next(wizard, Step.AUTH, 6)
            var restoreStarted = System.nanoTime()
            AutoCloseable {
                toConfirm(wizard, Step.AUTH, 7)
                restoreStarted = System.nanoTime()
                saveEdit(wizard, 7)
            }.use { checkResult(wizard, false, streamOk, 6) }
            val remaining = (65_000 - TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - restoreStarted)).coerceAtLeast(1)
            assertTrue(management.waitUntil(remaining) {
                management.rowStatus(id)?.label == ONLINE && values().getOrNull(1) == initialOnline &&
                    (recoveryWall?.tileBadge(name, fixture.zone)?.contains("LIVE") ?: true) &&
                    (recoveryDashboard?.let(::offlineOnDashboard) ?: initialOffline) == initialOffline
            }, "Bước 8: quản lý, Wall và Dashboard về trạng thái ban đầu trong 65 giây")
            val restored = byId(id, 8)
            assertTrue(restored.ip == originalIp && restored.cameraStatus == "online" &&
                document == management.documentIdentity(), "Bước 8: API và UI đã hoàn nguyên, không tải lại trang")
        }.use {
            openEdit(id, 2)
            next(wizard, Step.CONNECTION, 2)
            wizard.enterIp(unreachable)
            toConfirm(wizard, Step.CONNECTION, 2)
            val changed = System.nanoTime()
            saveEdit(wizard, 2)
            val remaining = (35_000 - TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - changed)).coerceAtLeast(1)
            assertTrue(management.waitUntil(remaining) {
                management.rowStatus(id)?.label == OFFLINE && values().getOrNull(1) == initialOnline - 1
            }, "Bước 3: Offline và số Online giảm trong 35 giây")
            val wall = wallTab().also { recoveryWall = it }
            val dashboard = dashboardTab().also { recoveryDashboard = it }
            assertAll(
                { assertTrue(wall.waitUntil { wall.tileBadge(name, fixture.zone) == "OFFLINE" }, "Bước 4: ô Camera Wall Offline") },
                { assertTrue(dashboard.waitUntil { offlineOnDashboard(dashboard) == initialOffline + 1 }, "Bước 4: Dashboard tăng Offline một camera") },
            )
            val observed = byId(id, 5)
            assertTrue(observed.ip == unreachable && observed.cameraStatus == "offline" && document == management.documentIdentity(),
                "Bước 5: API có IP thử và cameraStatus offline")
        }
    }

    private fun renameCamera(view: CameraManagementPage, editor: CameraWizardPage, id: String, name: String, step: Int) {
        openEdit(id, step, view, editor)
        editor.changeName(name)
        assertTrue(editor.basics().name == name, "Bước $step: ô tên nhận giá trị mới")
        toConfirm(editor, Step.INFO, step)
        saveEdit(editor, step)
        assertTrue(view.waitUntil(5_000) { view.rowDetails(id)?.name == name }, "Bước $step: bảng hiện tên đã lưu")
    }

    private fun assertNoDelete(view: CameraManagementPage, step: Int) {
        assertFalse(view.deleteVisibleInActions(), "Bước $step: quyền không có nút thùng rác")
    }

    private fun configuredRunning(id: String, step: Int) {
        assertTrue(management.waitUntil(30_000) { hasPipeline(management, id, PIG_COUNTING, RUNNING_LABEL) },
            "Bước $step: service QA phải chạy trên camera vừa thêm")
        assertEquals(RUNNING, records(step).state(id, PIG_COUNTING), "Bước $step: API xác nhận service Running")
    }

    private fun command(view: CameraManagementPage, id: String, service: String, action: PipelineAction,
        timeout: Int, label: String, step: Int) {
        val deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(timeout.toLong())
        view.actOnService(id, service, action)
        val remaining = TimeUnit.NANOSECONDS.toMillis(deadline - System.nanoTime())
        assertTrue(remaining > 0 && view.waitUntil(remaining) {
            hasPipeline(view, id, service, label) && view.serviceActions(id, service) ==
                if (action == PipelineAction.STOP) setOf(PipelineAction.START) else RUNNING_ACTIONS
        }, "Bước $step: trạng thái và nút pipeline cập nhật trong thời hạn")
    }

    private fun hasPipeline(view: CameraManagementPage, id: String, service: String, label: String): Boolean =
        view.serviceHasStatus(id, service, label)

    private fun List<ManagementCamera>.state(id: String, service: String): String? =
        singleOrNull { it.identity == id }?.pipelines?.singleOrNull { it.service == service }?.state

    private fun List<ManagementCamera>.otherStates(excludedId: String, excludedService: String) =
        flatMap { camera -> camera.pipelines.orEmpty().map { (service, state) -> Triple(camera.identity, service, state) } }
            .filterNot { it.first == excludedId && it.second == excludedService }.toSet()

    private fun pipelineLabel(camera: ManagementCamera, service: String): String =
        when (camera.pipelines?.singleOrNull { it.service == service }?.state) {
            RUNNING -> RUNNING_LABEL
            STOPPED -> requireConfig("SF_CAM_EN_STOPPED")
            "configured" -> requireConfig("SF_CAM_EN_CONFIGURED")
            "unreachable" -> requireConfig("SF_CAM_EN_UNREACHABLE")
            else -> throw AssertionError("Bước 6: trạng thái service API ngoài contract")
        }

    private fun totalOnDashboard(page: DashboardPage): Int? =
        page.metrics(listOf(DashboardPage.LABELS.first())).single()?.substringAfterLast('/')?.trim()?.toIntOrNull()

    private fun offlineOnDashboard(page: DashboardPage): Int? =
        page.metrics(listOf(DashboardPage.LABELS[1])).single()?.trim()?.toIntOrNull()

    private fun centered(view: CameraManagementPage): Boolean {
        val box = view.dialogBox() ?: return false
        val (width, height) = com.nextrobotics.swinefarm.core.config.EnvConfig.viewport
        return com.nextrobotics.swinefarm.tests.support.near(box.x + box.width / 2, width / 2.0, 3.0) &&
            com.nextrobotics.swinefarm.tests.support.near(box.y + box.height / 2, height / 2.0, 3.0)
    }

    private companion object {
        const val RUNNING = "running"
        const val STOPPED = "stopped"
        const val RUNNING_LABEL = "Running"
        val RUNNING_ACTIONS = setOf(PipelineAction.STOP, PipelineAction.RESTART)
    }
}
