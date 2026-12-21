package com.nextrobotics.swinefarm.tests.nav

import com.nextrobotics.swinefarm.api.client.EdgeSystemApiClient
import com.nextrobotics.swinefarm.api.spec.EdgeSystemSpec
import com.nextrobotics.swinefarm.api.client.CameraApiClient
import com.nextrobotics.swinefarm.api.spec.CameraListSpec
import com.nextrobotics.swinefarm.api.spec.NavEventSpec
import com.nextrobotics.swinefarm.core.base.UiLanguage
import com.nextrobotics.swinefarm.pages.camera.CameraManagementPage
import com.nextrobotics.swinefarm.pages.common.ConfirmDialogPage
import com.nextrobotics.swinefarm.pages.common.EdgeServicesPage
import com.nextrobotics.swinefarm.pages.events.EventDetailPage
import com.nextrobotics.swinefarm.pages.events.EventsPage
import com.nextrobotics.swinefarm.tests.support.leftOf
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import java.util.Locale

@Tag("Windows")
class NavigationConfirmationTest : NavScenarioTest() {
    private val cameras = CameraManagementPage()
    private val deleteDialog = ConfirmDialogPage(CameraManagementPage.DELETE_TITLE)

    @Test
    @Tag("TCNAV_012")
    @Tag("HappyCase")
    @UiLanguage("vi")
    @DisplayName("TCNAV_012 Hộp xác nhận xóa camera và thao tác Hủy")
    fun TCNAV_012() {
        val cameraId = requireConfig(TEST_CAMERA_ID)
        val cameraName = requireConfig(TEST_CAMERA_NAME)
        openCameraManagement()
        val total = readTotalWithFixture(cameraId)

        cameras.openDelete(cameraId)
        try {
            assertTrue(deleteDialog.waitForOpen(), "Bước 2: hộp xác nhận mở")
            assertAll(
                { assertTrue(deleteDialog.isCentered(), "Bước 2: hộp ở giữa màn hình") },
                { assertTrue(deleteDialog.coversPage(), "Bước 2: lớp phủ tối che cả sidebar và header") },
                { assertTrue(cameras.hasCamera(cameraId), "Bước 2: camera vẫn ở bảng sau hộp") },
            )
            assertDeleteText(3, cameraId, cameraName)
            assertAll(
                { assertTrue(deleteDialog.cancelHasBorder(), "Bước 3: nút Hủy có viền") },
                { assertTrue(leftOf(deleteDialog.cancelBox(), deleteDialog.actionBox(ConfirmDialogPage.DELETE)),
                    "Bước 3: Hủy nằm bên trái Xóa") },
            )

            assertAll(
                { assertColor(DELETE_BACKGROUND, deleteDialog.actionBackground(ConfirmDialogPage.DELETE), "Bước 4: nền nút Xóa") },
                { assertColor(DELETE_TEXT, deleteDialog.actionColor(ConfirmDialogPage.DELETE), "Bước 4: chữ nút Xóa") },
            )

            val beforeOutside = deleteDialog.content()
            deleteDialog.clickBackdrop()
            assertAll(
                { assertTrue(deleteDialog.isOpen(), "Bước 5: bấm ngoài không đóng hộp") },
                { assertEquals(beforeOutside, deleteDialog.content(), "Bước 5: nội dung hộp không đổi") },
                { assertTrue(cameras.hasCamera(cameraId), "Bước 5: camera vẫn còn") },
            )
        } finally {
            if (deleteDialog.isOpen()) deleteDialog.cancel()
        }
        assertAll(
            { assertTrue(deleteDialog.waitUntil(ROUTE_TIMEOUT_MS) { !deleteDialog.isOpen() }, "Bước 6: Hủy đóng hộp") },
            { assertTrue(cameras.hasCamera(cameraId), "Bước 6: dòng camera test vẫn còn") },
            { assertEquals(total, cameras.total(), "Bước 6: Tổng camera giữ nguyên") },
        )
        assertCameraInApi(7, cameraId, requireCameraIdField = true)
    }

    @Test
    @Tag("TCNAV_013")
    @Tag("E2ECase")
    @UiLanguage("vi")
    @DisplayName("TCNAV_013 Camera chỉ bị xóa sau khi xác nhận và được tạo lại")
    fun TCNAV_013() {
        val cameraId = requireConfig(TEST_CAMERA_ID)
        val cameraName = requireConfig(TEST_CAMERA_NAME)
        openCameraManagement()
        val total = readTotalWithFixture(cameraId)
        assertTrue(cameras.waitUntil(ROUTE_TIMEOUT_MS) { (cameras.listedCount() ?: 0) > 0 },
            "Bước 1: ghi được dòng đếm sau khi dữ liệu camera tải")

        cameras.openDelete(cameraId)
        try {
            assertTrue(deleteDialog.waitForOpen(), "Bước 2: hộp xác nhận mở")
            assertDeleteText(2, cameraId, cameraName)
            assertTrue(cameras.hasCamera(cameraId), "Bước 2: camera vẫn có trong bảng trước khi xác nhận")
            assertCameraInApi(3, cameraId)
            val count = cameras.listedCount()
            assertNotNull(count, "Bước 1: có dòng đếm camera")
            val restorePath = requireConfig("SF_NAV_RESTORE_PATH")
            val body = requireConfig("SF_NAV_RESTORE_BODY")
            val success = requireConfig("SF_NAV_RESTORE_STATUS").toIntOrNull()
            assumeTrue(restorePath.matches(Regex("""/api/cameras(?:/[a-zA-Z0-9_-]+)*""")) &&
                success != null && success in 200..299 && CameraListSpec.matchesRestoreFixture(body, cameraId, cameraName) &&
                requireConfig("SF_NAV_DISPOSABLE_CAMERA_ID") == cameraId && total <= 500,
                "Blocked: chỉ xóa fixture camera chuyên dùng có POST phục hồi được xác nhận")
            val token = browserToken()
            val initialDocument = cameras.documentIdentity()
            try {
                cameras.confirmDelete()
                assertTrue(cameras.waitUntil(ROUTE_TIMEOUT_MS) {
                    !deleteDialog.isOpen() && !cameras.hasCamera(cameraId) &&
                        cameras.total() == total - 1 && cameras.listedCount() == count - 1
                }, "Bước 4: đóng hộp, mất dòng và hai bộ đếm giảm một")
                assertEquals(initialDocument, cameras.documentIdentity(), "Bước 4: không tải lại trang")
                cameras.reload()
                assertTrue(cameras.waitUntil(ROUTE_TIMEOUT_MS) {
                    cameras.total() == total - 1 && !cameras.hasCamera(cameraId)
                }, "Bước 5: F5 vẫn không có camera test")
                val result = CameraApiClient(token).use { it.list() }
                assertEquals(200, result.status, "Bước 6: danh sách camera")
                val items = CameraListSpec.managementItems(result)
                assertNotNull(items, "Bước 6: API có mảng items")
                assertTrue(items.size == total - 1 && items.none { it.identity == cameraId },
                    "Bước 6: thiếu đúng camera test")
            } finally {
                CameraApiClient(token).use { api ->
                    val state = api.list()
                    assertEquals(200, state.status, "Bước 7: đọc trạng thái trước phục hồi")
                    val items = CameraListSpec.managementItems(state)
                    assertNotNull(items, "Bước 7: có danh sách trước phục hồi")
                    if (items.none { it.identity == cameraId }) {
                        assertEquals(success, api.restoreFixture(restorePath, body).status, "Bước 7: POST tạo lại camera")
                    }
                }
            }
            cameras.reload()
            assertTrue(cameras.waitUntil(ROUTE_TIMEOUT_MS) {
                cameras.total() == total && cameras.hasCamera(cameraId)
            }, "Bước 7: sau F5 dòng và tổng camera được phục hồi")
        } finally {
            if (deleteDialog.isOpen()) deleteDialog.cancel()
        }
    }

    @Test
    @Tag("TCNAV_014")
    @Tag("HappyCase")
    @DisplayName("TCNAV_014 Đổi trạng thái hai event seed mà không mở hộp xác nhận")
    fun TCNAV_014() {
        val first = fixture("TCNAV doi tt 1")
        val second = fixture("TCNAV doi tt 2")
        val dialogs = ConfirmDialogPage()
        val detail = EventDetailPage()
        loginAs()
        publishFixtures(1, first, second)
        events.open()
        awaitFixture(2, first)
        awaitFixture(3, second)

        for ((index, expected) in listOf(first to EventsPage.RESOLVED, second to EventsPage.FALSE_POSITIVE).withIndex()) {
            val step = index + 2
            val (seed, status) = expected
            val before = events.status(seed.detectedObject)
            assertNotNull(before, "Bước $step: đọc trạng thái của event ngay trước thao tác")
            assertNotEquals(status, before, "Bước $step: trạng thái trước thao tác khác trạng thái đích")
            val appeared = dialogs.observeConfirmation {
                events.changeStatus(seed.detectedObject, status)
                assertTrue(events.waitUntil(STATUS_TIMEOUT_MS) { events.status(seed.detectedObject) == status },
                    "Bước $step: trạng thái dòng đổi sang $status trong giới hạn kiểm tra")
            }
            assertFalse(appeared, "Bước $step: không xuất hiện hộp xác nhận hay lớp phủ")
        }

        events.clickViewEvidence(first.detectedObject)
        assertNotNull(detail.waitForDetail(), "Bước 4: mở chi tiết event đã xử lý")
        assertTrue(detail.waitUntil(ROUTE_TIMEOUT_MS) { detail.details() != null }, "Bước 4: chi tiết event tải xong")
        assertAll(
            { assertEquals(EventsPage.RESOLVED, detail.details()?.status, "Bước 4: Status là Resolved") },
            { assertFalse(detail.resetToNewVisible(), "Bước 4: không có thao tác Reset to New") },
        )

        val response = readEventList(5)
        assertAll(
            { assertEquals(EventsPage.RESOLVED, NavEventSpec.find(response, first.detectedObject)?.status, "Bước 5: API giữ Resolved cho event 1") },
            { assertEquals(EventsPage.FALSE_POSITIVE, NavEventSpec.find(response, second.detectedObject)?.status, "Bước 5: API giữ False Positive cho event 2") },
        )
    }

    @Test
    @Tag("TCNAV_015")
    @Tag("EdgeCase")
    @UiLanguage("vi")
    @DisplayName("TCNAV_015 Xác nhận restart phân biệt hoa thường và có thể hủy")
    fun TCNAV_015() {
        val service = requireConfig(TEST_SERVICE)
        val container = requireConfig(TEST_CONTAINER)
        val uppercase = container.uppercase(Locale.ROOT)
        assumeTrue(uppercase != container && container.length > 1,
            "Blocked: dev cần tên container có chữ thường và ít nhất hai ký tự để kiểm phân biệt hoa thường")
        val restart = EdgeServicesPage.RESTART
        val question = "$restart $service?"
        val dialog = ConfirmDialogPage(question)
        val edge = EdgeServicesPage()
        loginAs()
        navBar.clickMenu(EdgeServicesPage.MENU_VI)
        edge.openServices()
        assertTrue(edge.waitUntil(ROUTE_TIMEOUT_MS) { edge.hasRunningService(service) }, "Bước 1: dịch vụ được chỉ định đang chạy")

        val groups = edge.groups()
        val labels = edge.groupLabels()
        val group = groups.indices.singleOrNull { index ->
            groups[index].any { row ->
                row.identity.firstOrNull() == service && row.identity.getOrNull(1)?.substringBefore(" · ") == container
            }
        }
        assertNotNull(group, "Bước 1: tên dịch vụ và container phải thuộc cùng một dòng")
        val category = labels.getOrNull(group)?.substringBefore(" · ")
        assumeTrue(category in IMPACT_GROUPS, "Blocked: cần dịch vụ Hạ tầng hoặc Ứng dụng có mục TÁC ĐỘNG")
        val initial = containerState(container, 1)
        edge.openRestartConfirmation(service)
        try {
            assertTrue(dialog.waitForOpen(), "Bước 2: hộp xác nhận mở")
            assertAll(
                { assertTrue(dialog.isCentered() && dialog.coversPage(), "Bước 2: hộp ở giữa, phủ tối trang") },
                { assertTrue(dialog.content().contains(question) && dialog.content().contains(IMPACT), "Bước 2: đúng tiêu đề và khung tác động") },
                { assertTrue(dialog.content().contains("Để xác nhận, gõ $container vào ô bên dưới"), "Bước 2: hướng dẫn yêu cầu đúng tên container") },
                { assertEquals("", dialog.inputValue(), "Bước 2: ô nhập rỗng") },
                { assertFalse(dialog.actionEnabled(restart), "Bước 2: nút restart bị vô hiệu") },
                { assertTrue(dialog.actionLooksDisabled(restart), "Bước 2: nút restart nhìn mờ") },
            )
            dialog.fillConfirmation(uppercase)
            assertMismatch(3, dialog)
            dialog.fillConfirmation(container.dropLast(1))
            assertMismatch(4, dialog)
            dialog.appendConfirmation(container.takeLast(1))
            assertAll(
                { assertTrue(dialog.actionEnabled(restart), "Bước 5: nút bật khi khớp toàn bộ tên") },
                { assertFalse(dialog.content().contains(MISMATCH), "Bước 5: dòng chưa khớp biến mất") },
            )
            clearNetwork()
            dialog.cancel()
            assertAll(
                { assertTrue(dialog.waitUntil(ROUTE_TIMEOUT_MS) { !dialog.isOpen() }, "Bước 6: Hủy đóng hộp") },
                { assertTrue(edge.hasRunningService(service), "Bước 6: dịch vụ vẫn Đang chạy") },
                { assertTrue(pageErrors().isEmpty() && consoleErrors().isEmpty(), "Bước 6: web không báo lỗi khi Hủy") },
            )

            edge.openRestartConfirmation(service)
            assertTrue(dialog.waitForOpen(), "Bước 7: hộp mở lại")
            assertAll(
                { assertEquals("", dialog.inputValue(), "Bước 7: ô nhập được xóa") },
                { assertFalse(dialog.actionEnabled(restart), "Bước 7: nút restart bị vô hiệu") },
                { assertTrue(dialog.actionLooksDisabled(restart), "Bước 7: nút restart nhìn mờ") },
            )
            dialog.fillConfirmation(container)
            assertTrue(dialog.actionEnabled(restart), "Bước 8: nút restart được bật")
            if (!dialog.tryCloseButton()) {
                log.info("Bước 9: hộp không có nút X, đóng bằng Hủy")
                dialog.cancel()
            }
            assertAll(
                { assertTrue(dialog.waitUntil(ROUTE_TIMEOUT_MS) { !dialog.isOpen() }, "Bước 9: hộp đóng") },
                { assertTrue(edge.hasRunningService(service), "Bước 9: dịch vụ vẫn Đang chạy") },
            )
            assertEquals(initial, containerState(container, 10), "Bước 10: trạng thái, StartedAt và RestartCount không đổi")
        } finally {
            if (dialog.isOpen()) dialog.cancel()
        }
    }

    private fun containerState(container: String, step: Int): EdgeSystemSpec.Runtime {
        val response = EdgeSystemApiClient(browserToken()).use { it.services() }
        assertEquals(200, response.status, "Bước $step: danh sách container")
        val state = EdgeSystemSpec.runtime(response, container, requireConfig("SF_EDGE_RESTART_COUNT_FIELD"),
            requireConfig("SF_EDGE_STATUS_FIELD"))
        assertNotNull(state, "Bước $step: API có container, trạng thái, StartedAt và RestartCount")
        assertEquals(requireConfig("SF_EDGE_RUNNING_VALUE"), state.status, "Bước $step: container đang chạy")
        return state
    }

    private fun openCameraManagement() {
        loginAs()
        requireVisibleRoute(1, CameraManagementPage.PATH, CameraManagementPage.TITLE_VI) {
            navBar.clickMenu(CameraManagementPage.TITLE_VI)
        }
    }

    private fun readTotalWithFixture(cameraId: String): Int {
        var loadedTotal: Int? = null
        assertTrue(cameras.waitUntil(ROUTE_TIMEOUT_MS) {
            loadedTotal = cameras.total()?.takeIf { it > 0 && cameras.hasCamera(cameraId) }
            loadedTotal != null
        }, "Bước 1: Tổng camera đã tải và bảng có camera test")
        val observed = loadedTotal
        assertNotNull(observed, "Bước 1: ghi số Tổng camera của danh sách đã tải")
        return observed
    }

    private fun assertDeleteText(step: Int, cameraId: String, cameraName: String) {
        val content = deleteDialog.content()
        assertAll(
            { assertTrue(content.contains(CameraManagementPage.DELETE_TITLE), "Bước $step: tiêu đề hộp xác nhận đúng") },
            { assertTrue(content.contains("Camera $cameraName ($cameraId) sẽ bị xoá. Không thể hoàn tác."),
                "Bước $step: câu hậu quả nêu đúng tên, mã camera và không thể hoàn tác") },
        )
    }

    private fun assertCameraInApi(step: Int, cameraId: String, requireCameraIdField: Boolean = false) {
        val result = CameraApiClient(browserToken()).use { it.list() }
        assertAll(
            { assertEquals(200, result.status, "Bước $step: GET /api/cameras?limit=500 trả HTTP 200") },
            { assertTrue(CameraListSpec.containsCamera(result, cameraId), "Bước $step: API vẫn có mã camera đã chọn") },
        )
        if (requireCameraIdField) {
            assertTrue(CameraListSpec.containsCameraIdField(result, cameraId),
                "Bước $step: contract API có trường cameraId bằng mã camera test")
        }
    }

    private fun assertMismatch(step: Int, dialog: ConfirmDialogPage) {
        assertAll(
            { assertFalse(dialog.actionEnabled(EdgeServicesPage.RESTART), "Bước $step: nút restart vẫn vô hiệu") },
            { assertTrue(dialog.actionLooksDisabled(EdgeServicesPage.RESTART), "Bước $step: nút restart vẫn nhìn mờ") },
            { assertTrue(dialog.content().contains(MISMATCH), "Bước $step: có dòng chưa khớp") },
        )
    }

    companion object {
        private const val TEST_CAMERA_ID = "SF_TEST_CAMERA_ID"
        private const val TEST_CAMERA_NAME = "SF_TEST_CAMERA_NAME"
        private const val TEST_SERVICE = "SF_TEST_EDGE_SERVICE_NAME"
        private const val TEST_CONTAINER = "SF_TEST_EDGE_CONTAINER_NAME"
        private const val DELETE_BACKGROUND = "#E7000B"
        private const val DELETE_TEXT = "#FFFFFF"
        private const val STATUS_TIMEOUT_MS = 3_000L
        private val IMPACT_GROUPS = setOf("HẠ TẦNG", "ỨNG DỤNG")
        private const val IMPACT = "TÁC ĐỘNG"
        private const val MISMATCH = "Chưa khớp — nút Khởi động lại chỉ bật khi gõ đúng tên container."
    }
}
