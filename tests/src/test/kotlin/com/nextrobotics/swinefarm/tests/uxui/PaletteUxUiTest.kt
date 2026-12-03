package com.nextrobotics.swinefarm.tests.uxui

import com.nextrobotics.swinefarm.api.client.CameraApiClient
import com.nextrobotics.swinefarm.api.client.EventApiClient
import com.nextrobotics.swinefarm.api.spec.ResponseSpec
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.pages.camera.CameraManagementPage
import com.nextrobotics.swinefarm.pages.common.NavBarPage
import com.nextrobotics.swinefarm.pages.events.EventsPage
import com.nextrobotics.swinefarm.tests.support.leftOf
import com.nextrobotics.swinefarm.tests.support.near
import org.junit.jupiter.api.Assertions.assertEquals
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
    @DisplayName("TCUXUI_027 Màu nút chính, phụ, xóa và opacity nút bất hoạt")
    fun TCUXUI_027() {
        val cameras = CameraManagementPage()
        loginAs()
        navBar.clickMenu(CAMERA_MENU)
        assertTrue(layout.waitForPath(CameraManagementPage.PATH) && layout.waitForTitle(), "Bước 1: chưa mở Camera Management")
        val camera = cameras.firstCamera()
        val total = cameras.total()
        assertNotNull(camera, "Pre-condition: cần ít nhất một camera")
        assertNotNull(total, "Pre-condition: thiếu box Total Cameras")
        assertSecondary(2, cameras.refreshStyle())
        val add = cameras.addStyle()
        assertAll("Bước 3",
            { assertColor(NavBarPage.ACTIVE_BG, add.background, "Nền nút thêm camera") },
            { assertColor(WHITE, add.text, "Chữ nút thêm camera") },
            { assertColor(WHITE, add.icon, "Icon nút thêm camera") },
        )

        cameras.openDelete(camera)
        assertTrue(cameras.waitUntil { cameras.dialogOpen() }, "Bước 4: thiếu hộp xác nhận xóa")
        val dialog = cameras.dialogBox()
        assertNotNull(dialog, "Bước 4: thiếu kích thước hộp xác nhận")
        val (w, h) = EnvConfig.viewport
        assertAll("Bước 4",
            { assertTrue(near(dialog.x + dialog.width / 2, w / 2.0, 5.0) &&
                near(dialog.y + dialog.height / 2, h / 2.0, 5.0), "Hộp xác nhận phải ở giữa viewport") },
            { assertTrue(cameras.hasCamera(camera) && cameras.total() == total, "Camera chưa bị xóa") },
        )
        val delete = cameras.deleteStyle()
        val (cancelBox, deleteBox) = cameras.actionPositions()
        assertAll("Bước 5",
            { assertColor(DANGER, delete.background, "Nền nút xóa") },
            { assertColor(WHITE, delete.text, "Chữ nút xóa") },
            { assertTrue(leftOf(cancelBox, deleteBox), "Nút hủy nằm bên trái nút xóa") },
        )
        assertSecondary(5, cameras.cancelStyle())
        cameras.cancelDelete()
        assertAll("Bước 6",
            { assertTrue(cameras.waitUntil { !cameras.dialogOpen() }, "Hộp xác nhận đã đóng") },
            { assertTrue(cameras.hasCamera(camera), "Camera vẫn có trong bảng") },
            { assertEquals(total, cameras.total(), "Tổng camera") },
        )
        val response = CameraApiClient(tokenOf()).use { it.list() }
        assertAll("Bước 7",
            { assertEquals(200, response.status, "GET /api/cameras") },
            { assertTrue(ResponseSpec.items(response.json).any { ResponseSpec.hasValue(it, camera) }, "API vẫn có camera") },
            { assertEquals(total, ResponseSpec.integerField(response.json, "total") ?: ResponseSpec.items(response.json).size,
                "Tổng camera bằng box Total Cameras") },
        )

        openEvents(8)
        assertTrue(events.waitForRows() && events.noSelection(), "Bước 8: có dòng được chọn hoặc bảng chưa tải")
        assertTrue(events.bulkActionsStayDisabled(), "Bước 9: nút tác vụ phải bất hoạt, opacity 0.4 và không đổi khi hover/click")
    }

    @Test
    @Tag("TCUXUI_028") @Tag("HappyCase")
    @DisplayName("TCUXUI_028 Màu badge mức và trạng thái của AI Events")
    fun TCUXUI_028() {
        loginAs()
        val critical = fixture("mau C", CRITICAL)
        val high = fixture("mau H", HIGH)
        val warning = fixture("mau W", WARNING)
        listOf(critical, high, warning).forEach { publish(1, it) }
        openEvents(2, critical, high, warning)
        events.setResolved(high.detectedObject)
        assertTrue(events.waitForStatus(high.detectedObject, RESOLVED), "Bước 3: thiếu trạng thái Resolved")
        events.setFalsePositive(warning.detectedObject)
        assertTrue(events.waitForStatus(warning.detectedObject, FALSE_POSITIVE), "Bước 4: thiếu trạng thái False Positive")

        assertEventBadge(5, critical.detectedObject, CRITICAL, "#FFE2E2", "#9F0712")
        assertEventBadge(5, high.detectedObject, HIGH, "#FFEDD4", "#9F2D00")
        assertEventBadge(5, warning.detectedObject, WARNING, "#FEF9C2", "#894B00")
        assertEventBadge(6, critical.detectedObject, NEW, "#FEF2F2", "#C10007")
        assertEventBadge(6, high.detectedObject, RESOLVED, "#F0FDF4", "#008236")
        assertEventBadge(6, warning.detectedObject, FALSE_POSITIVE, PAGE_BG, "#364153")
        val state = events.resolvedButtonState(high.detectedObject)
        assertAll("Bước 7",
            { assertTrue(state.disabled, "Icon tick vẫn bấm được") },
            { assertTrue(near(state.opacity, EventsPage.DISABLED_OPACITY, 0.01), "Icon tick phải có opacity 0.4") },
        )
        EventApiClient(tokenOf()).use { assertStatuses(8, it, critical to NEW, high to RESOLVED, warning to FALSE_POSITIVE) }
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

    private fun assertSecondary(step: Int, button: CameraManagementPage.ButtonStyle) {
        assertAll("Bước $step",
            { assertColor(WHITE, button.background, "Nền nút phụ") },
            { assertColor(MAIN_TEXT, button.text, "Chữ nút phụ") },
            { assertColor(BUTTON_BORDER, button.border, "Viền nút phụ") },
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
        private const val DANGER = "#E7000B"
    }
}
