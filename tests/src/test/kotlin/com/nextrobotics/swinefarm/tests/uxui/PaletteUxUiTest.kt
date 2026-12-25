package com.nextrobotics.swinefarm.tests.uxui

import com.nextrobotics.swinefarm.api.client.CameraApiClient
import com.nextrobotics.swinefarm.api.client.EdgeSystemApiClient
import com.nextrobotics.swinefarm.api.client.EventApiClient
import com.nextrobotics.swinefarm.api.spec.EdgeSystemSpec
import com.nextrobotics.swinefarm.api.spec.ResponseSpec
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.utils.CssColor
import com.nextrobotics.swinefarm.pages.camera.CameraManagementPage
import com.nextrobotics.swinefarm.pages.common.ConfirmDialogPage
import com.nextrobotics.swinefarm.pages.common.EdgeDevicesPage
import com.nextrobotics.swinefarm.pages.common.EdgeServicesPage
import com.nextrobotics.swinefarm.pages.common.NavBarPage
import com.nextrobotics.swinefarm.pages.events.EventsPage
import com.nextrobotics.swinefarm.tests.support.blockedAt
import com.nextrobotics.swinefarm.tests.support.leftOf
import com.nextrobotics.swinefarm.tests.support.near
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertAll
import org.junit.jupiter.api.assertNotNull

@Tag("TCUXUI")
@Tag("Windows")
class PaletteUxUiTest : EventUxUiSupport() {
    @Test
    @Tag("TCUXUI_026") @Tag("HappyCase")
    @DisplayName("TCUXUI_026 Bảng màu chung của AI Events, sidebar và Dashboard")
    fun TCUXUI_026() {
        loginAs()
        openEvents(1)
        assertTrue(events.waitForRows(), "Pre-condition: AI Events cần ít nhất một dòng")
        assertColor(PAGE_BG, layout.contentBackground(), "Bước 2: nền AI Events")
        assertMetricSurface(3, EventsPage.NEW_EVENTS)
        assertColor(MAIN_TEXT, layout.titleColor(), "Bước 4: chữ tiêu đề")
        assertColor(SECONDARY_TEXT, layout.subtitleColor(), "Bước 5: chữ phụ đề")
        val table = events.tableColors()
        assertAll("Bước 6",
            { assertEquals("EVENT ID", table.renderedHeader, "Tiêu đề in hoa") },
            { assertColor(TABLE_HEADING, table.header.text, "Chữ tiêu đề cột") },
            { assertColor(PAGE_BG, table.header.background, "Nền tiêu đề cột") },
        )
        assertAll("Bước 7",
            { assertColor(WHITE, table.rowBackground, "Nền dòng dữ liệu") },
            { assertTrue(table.rowBorderWidth > 0, "Thiếu kẻ dòng") },
            { assertColor(BORDER, table.rowBorder, "Màu kẻ dòng") },
        )
        assertColor(SIDEBAR, navBar.sidebarBackground(), "Bước 8: nền sidebar")
        assertColor(NavBarPage.INACTIVE_TEXT, navBar.menuTextColor(DASHBOARD_MENU), "Bước 9: mục không được chọn")

        navBar.clickMenu(DASHBOARD_MENU)
        assertTrue(layout.waitForPath("/") && layout.waitForTitle(), "Bước 10: chưa mở Dashboard")
        assertColor(PAGE_BG, layout.contentBackground(), "Bước 11: nền Dashboard")
        assertMetricSurface(12, ACTIVE_CAMERAS)
    }

    @Test
    @Tag("TCUXUI_027") @Tag("HappyCase")
    @DisplayName("TCUXUI_027 Màu nút chính, nút phụ, opacity nút bất hoạt và cột Actions không có nút xóa")
    fun TCUXUI_027() {
        val cameras = CameraManagementPage()
        loginAs()
        navBar.clickMenu(CAMERA_MENU)
        assertTrue(layout.waitForPath(CameraManagementPage.PATH) && layout.waitForTitle(), "Bước 1: chưa mở Camera Management")
        val loaded = cameras.waitUntil {
            cameras.total()?.let { it > 0 && cameras.actionIcons().size == minOf(it, CameraManagementPage.PAGE_SIZE) } == true
        }
        val total = cameras.total()
        assertNotNull(total, "Bước 1: thiếu box Total Cameras")
        cameras.refreshStyle().let { assertSecondary(2, it.background, it.text, it.border) }
        val add = cameras.addStyle()
        assertAll("Bước 3",
            { assertColor(NavBarPage.ACTIVE_BG, add.background, "Nền nút thêm camera") },
            { assertColor(WHITE, add.text, "Chữ nút thêm camera") },
            { assertColor(WHITE, add.icon, "Icon nút thêm camera") },
        )

        if (total == 0) {
            assertCameraTotal(4, total)
            blockedAt(4, "cần ít nhất một camera để xem cột Actions")
        }
        assertTrue(loaded, "Bước 4: số dòng camera chưa khớp box Total Cameras")
        val pages = (total - 1) / CameraManagementPage.PAGE_SIZE + 1
        val nextPage = EnvConfig.optional(NEXT_PAGE_KEY)
        repeat(if (nextPage == null) 1 else pages) { index ->
            if (index > 0 && nextPage != null) assertTrue(cameras.nextCameraPage(nextPage), "Bước 4: chưa sang trang camera ${index + 1}")
            assertAll("Bước 4", cameras.actionIcons().mapIndexed { row, icons ->
                { assertTrue(icons.size == 2 && icons.any { it == VIEW_ICON } && icons.any { it?.startsWith(SETTINGS_ICON) == true },
                    "Trang ${index + 1}, dòng ${row + 1}: chỉ có nút xem và cấu hình, đang có $icons") }
            })
        }

        checkRestartDialog()
        assertCameraTotal(7, total)

        openEvents(8)
        assertTrue(events.waitForRows() && events.noSelection(), "Bước 8: có dòng được chọn hoặc bảng chưa tải")
        assertTrue(events.bulkActionsStayDisabled(), "Bước 9: nút tác vụ phải bất hoạt, opacity 0.4 và không đổi khi hover/click")
        if (pages > 1 && nextPage == null) blockedAt(4, "cần $NEXT_PAGE_KEY để xem cột Actions ở các trang camera sau trang đầu")
    }

    private fun assertCameraTotal(step: Int, shown: Int) {
        val response = CameraApiClient(tokenOf()).use { it.list() }
        assertAll("Bước $step",
            { assertEquals(200, response.status, "GET /api/cameras") },
            { assertEquals(shown, ResponseSpec.integerField(response.json, "total") ?: ResponseSpec.items(response.json).size,
                "Tổng camera bằng box Total Cameras") },
        )
    }

    /** Bước 5–6: mở hộp Restart của một dịch vụ đang chạy rồi hủy, không gõ tên container. */
    private fun checkRestartDialog() {
        val edge = EdgeDevicesPage()
        val services = EdgeServicesPage()
        val dialog = ConfirmDialogPage()
        navBar.clickMenu(EdgeDevicesPage.MENU_EN)
        assertTrue(layout.waitForPath(EdgeDevicesPage.PATH), "Bước 5: chưa mở Edge Devices")
        edge.select(EdgeDevicesPage.Tab.SERVICES)
        assertTrue(edge.waitForTab(EdgeDevicesPage.Tab.SERVICES), "Bước 5: chưa mở tab Services")
        val rows = services.groups().flatten()
        val service = rows.firstOrNull { it.status == RUNNING }?.identity?.firstOrNull() ?: blockedWithoutRunningService(rows.size)
        services.openRestartConfirmation(service)
        assertTrue(dialog.waitForOpen(), "Bước 5: thiếu hộp xác nhận")
        assertAll("Bước 5",
            { assertTrue(dialog.isCentered(), "Hộp xác nhận phải ở giữa màn hình") },
            { assertTrue(leftOf(dialog.cancelBox(), dialog.actionBox(RESTART)), "Nút Cancel nằm bên trái nút Restart") },
            { assertEquals("", dialog.inputValue(), "Ô tên container còn trống") },
            { assertFalse(dialog.actionEnabled(RESTART), "Nút Restart phải bất hoạt") },
            { assertTrue(near(dialog.actionOpacity(RESTART), EventsPage.DISABLED_OPACITY, 0.01), "Nút Restart phải có opacity 0.4") },
        )
        dialog.cancelStyle().let { assertSecondary(5, it.background, it.text, it.border) }
        dialog.cancel()
        assertAll("Bước 6",
            { assertTrue(dialog.waitUntil { !dialog.isOpen() }, "Hộp xác nhận chưa đóng") },
            { assertEquals(RUNNING, services.rowData(service).status, "Trạng thái của $service") },
        )
    }

    /** Bảng không có dòng Running: Fail khi API có dịch vụ mà bảng thiếu hoặc ghi sai trạng thái, còn lại mới Blocked. */
    private fun blockedWithoutRunningService(shownRows: Int): Nothing {
        val response = EdgeSystemApiClient(tokenOf()).use { it.services() }
        assertEquals(200, response.status, "Bước 5: GET " + EdgeSystemApiClient.SERVICES)
        val directory = EdgeSystemSpec.services(response)
        assertNotNull(directory, "Bước 5: API trả đúng cấu trúc danh sách dịch vụ")
        assertEquals(directory.size, shownRows, "Bước 5: số dịch vụ trong bảng khớp API")
        val (statusField, running) = listOf(EDGE_STATUS_KEY, EDGE_RUNNING_KEY).map { key ->
            EnvConfig.optional(key) ?: blockedAt(5, "bảng không có dịch vụ $RUNNING, cần $key để đối chiếu trạng thái với API")
        }
        val statuses = directory.associate { it.id to EdgeSystemSpec.status(response, it.id, statusField) }
        assertEquals(emptySet<String>(), statuses.filterValues { it == running }.keys,
            "Bước 5: API có dịch vụ đang chạy nhưng bảng không có dòng $RUNNING")
        val unread = statuses.filterValues { it == null }.keys
        if (unread.isNotEmpty()) blockedAt(5, "không đọc được trạng thái của $unread trong API, kiểm lại tên trường ở $EDGE_STATUS_KEY")
        blockedAt(5, "cần ít nhất một dịch vụ đang chạy. API trả ${statuses.values.toSet()}, nếu có giá trị nghĩa là đang chạy thì kiểm lại $EDGE_RUNNING_KEY")
    }

    @Test
    @Tag("TCUXUI_028") @Tag("HappyCase")
    @DisplayName("TCUXUI_028 Màu badge mức và trạng thái của AI Events")
    fun TCUXUI_028() {
        loginAs()
        val critical = fixture("mau C", CRITICAL)
        val high = fixture("mau H", HIGH)
        val medium = fixture("mau W", MEDIUM)
        listOf(critical, high, medium).forEach { publish(1, it) }
        openEvents(2, critical, high, medium)
        events.setResolved(high.detectedObject)
        assertTrue(events.waitForStatus(high.detectedObject, RESOLVED), "Bước 3: thiếu trạng thái Resolved")
        events.setFalsePositive(medium.detectedObject)
        assertTrue(events.waitForStatus(medium.detectedObject, FALSE_POSITIVE), "Bước 4: thiếu trạng thái False Positive")

        assertEventBadge(5, critical.detectedObject, CRITICAL, "#FFE2E2", "#9F0712")
        assertEventBadge(5, high.detectedObject, HIGH, "#FFEDD4", "#9F2D00")
        assertEventBadge(5, medium.detectedObject, MEDIUM, "#FEF9C2", "#894B00")
        assertEventBadge(6, critical.detectedObject, NEW, "#FEF2F2", "#C10007")
        assertEventBadge(6, high.detectedObject, RESOLVED, "#F0FDF4", "#008236")
        assertEventBadge(6, medium.detectedObject, FALSE_POSITIVE, PAGE_BG, "#364153")
        val state = events.resolvedButtonState(high.detectedObject)
        assertAll("Bước 7",
            { assertTrue(state.disabled, "Icon tick vẫn bấm được") },
            { assertTrue(near(state.opacity, EventsPage.DISABLED_OPACITY, 0.01), "Icon tick phải có opacity 0.4") },
        )
        EventApiClient(tokenOf()).use { assertStatuses(8, it, critical to NEW, high to RESOLVED, medium to FALSE_POSITIVE) }
    }

    private fun assertEventBadge(step: Int, marker: String, label: String, background: String, text: String) {
        val badge = events.badgeColors(marker, label)
        assertAll("Bước $step",
            { assertColor(background, badge.background, "Nền badge $label") },
            { assertColor(text, badge.text, "Chữ badge $label") },
        )
    }

    private fun assertMetricSurface(step: Int, label: String) {
        val metric = layout.metricStyle(label)
        assertNotNull(metric, "Bước $step: thiếu box $label")
        assertAll("Bước $step",
            { assertColor(WHITE, metric.background, "Nền box $label") },
            { assertColor(BORDER, metric.border.color, "Màu viền box $label") },
            { assertTrue(metric.border.widthPx > 0, "Thiếu viền box $label") },
        )
    }

    private fun assertSecondary(step: Int, background: CssColor.Rgba, text: CssColor.Rgba, border: CssColor.Rgba) {
        assertAll("Bước $step",
            { assertColor(WHITE, background, "Nền nút phụ") },
            { assertColor(MAIN_TEXT, text, "Chữ nút phụ") },
            { assertColor(BUTTON_BORDER, border, "Viền nút phụ") },
        )
    }

    companion object {
        private const val ACTIVE_CAMERAS = "Active Cameras"
        private const val PAGE_BG = "#F9FAFB"
        private const val WHITE = "#FFFFFF"
        private const val BORDER = "#E5E7EB"
        private const val MAIN_TEXT = "#101828"
        private const val SECONDARY_TEXT = "#4A5565"
        private const val TABLE_HEADING = "#6A7282"
        private const val SIDEBAR = "#0F172B"
        private const val BUTTON_BORDER = "#D1D5DC"
        private const val RUNNING = "Running"
        private const val RESTART = "Restart"
        private const val VIEW_ICON = "lucide-eye"
        private const val SETTINGS_ICON = "lucide-settings"
        private const val EDGE_STATUS_KEY = "SF_EDGE_STATUS_FIELD"
        private const val EDGE_RUNNING_KEY = "SF_EDGE_RUNNING_VALUE"
        private const val NEXT_PAGE_KEY = "SF_CAM_NEXT_PAGE_EN"
    }
}
