package com.nextrobotics.swinefarm.tests.edge

import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.pages.common.ConfirmDialogPage
import com.nextrobotics.swinefarm.pages.common.EdgeDevicesPage
import com.nextrobotics.swinefarm.pages.common.EdgeDevicesPage.Tab
import com.nextrobotics.swinefarm.pages.common.LayoutPage
import com.nextrobotics.swinefarm.tests.support.below
import com.nextrobotics.swinefarm.tests.support.leftOf
import com.nextrobotics.swinefarm.tests.support.near
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

class EdgeMobileTest : EdgeScenario() {
    @Test
    @Tag("TCEDG_020")
    @Tag("HappyCase")
    @Tag("Android")
    @DisplayName("TCEDG_020 — Edge Devices trên Chrome Android dọc và ngang")
    fun TCEDG_020() = checkMobile()

    @Test
    @Tag("TCEDG_021")
    @Tag("HappyCase")
    @Tag("iOS")
    @DisplayName("TCEDG_021 — Edge Devices trên Safari iOS dọc và ngang")
    fun TCEDG_021() = checkMobile()

    private fun checkMobile() {
        if (!EnvConfig.hasCredentials(Role.SYSTEM_ADMIN)) blocked(1, "cần tài khoản System Admin")
        loginAs(waitForSidebar = false)
        assertTrue(LayoutPage().waitForMobileMenu(), "Điều kiện đầu: đăng nhập và thấy menu mobile")
        openWithin(Tab.OVERVIEW, 1) { edge.navigate(EdgeDevicesPage.PATH) }
        assertTrue(navBar.mobileMenuVisible() && !navBar.isMobileSidebarOnScreen(), "Bước 1: menu ≡ hiện, sidebar ẩn")
        assertFalse(edge.hasHorizontalScroll(), "Bước 1: toàn trang không cuộn ngang")

        val metrics = edge.metricBoxes()
        assertEquals(6, metrics.size, "Bước 2: đủ sáu ô số liệu")
        assertTrue(metrics.chunked(2).all { (left, right) -> leftOf(left, right) } &&
            metrics.drop(2).zip(metrics).all { (next, previous) -> below(next, previous) }, "Bước 2: các ô xếp hai cột")
        val info = edge.infoBoxes()
        assertEquals(7, info.size, "Bước 2: đủ bảy mục thông tin")
        assertTrue(info.mapNotNull { it?.x?.toInt() }.toSet().size in 1..2 && edge.infoFits(),
            "Bước 2: một hoặc hai cột thông tin, chữ không bị cắt")

        val scrolledTabs = edge.scrollTabsHorizontally()
        selectTab(Tab.SERVICES, 3, touch = true)
        assertFalse(edge.hasHorizontalScroll(), "Bước 3: toàn trang không cuộn ngang")
        val scrolledTable = services.scrollTableToActions()
        assertTrue(services.actionsInViewport(), "Bước 4: cột ACTIONS trong vùng nhìn sau cuộn")
        assertFalse(edge.hasHorizontalScroll(), "Bước 4: chỉ khung bảng cuộn ngang")

        services.openLogs(FACE_ID, touch = true)
        assertTrue(services.waitForLogContent(), "Bước 5: ngăn nhật ký mở")
        val fullDrawer = edge.waitUntil { near(services.drawerBox()?.width, PORTRAIT_WIDTH.toDouble(), 2.0) }
        services.closeLogs(touch = true)
        assertTrue(edge.waitUntil { !services.drawerVisible() }, "Bước 6: đóng ngăn nhật ký")
        val initialStatus = services.rowData(PPE).status
        services.openRestartConfirmation(PPE, touch = true)
        val dialog = ConfirmDialogPage("Restart Tuân thủ PPE?")
        assertTrue(dialog.waitForOpen(), "Bước 6: hộp xác nhận mở")
        val fullDialog = near(services.confirmationBox()?.width, PORTRAIT_WIDTH.toDouble(), 2.0)
        val input = services.confirmationInputBox()
        val controlsFit = input != null && input.x >= 0 && input.x + input.width <= PORTRAIT_WIDTH &&
            dialog.layoutFitsHorizontally()
        dialog.cancel(touch = true)
        assertTrue(edge.waitUntil { !dialog.isOpen() } && services.rowData(PPE).status == initialStatus,
            "Bước 7: hộp đóng, trạng thái PPE giữ nguyên")
        selectTab(Tab.RESOURCES, 7, touch = true)
        val cards = edge.resourceCards()
        val cardsOneColumn = cards.zipWithNext().all { (first, next) -> below(next, first) && near(next?.x, first?.x ?: 0.0) }
        val chartsFit = edge.waitUntil(3_000) { CHARTS.all(edge::chartFits) }
        edge.setViewport(LANDSCAPE_WIDTH, PORTRAIT_WIDTH)
        assertTrue(edge.waitForTab(Tab.RESOURCES), "Bước 8: vẫn ở Resources khi xoay ngang")
        val landscapeFits = edge.waitUntil(3_000) {
            edge.resourceCardsFitViewport() && CHARTS.all(edge::chartFits)
        }
        assertAll(
            { assertTrue(scrolledTabs, "Bước 3: thanh tab cuộn ngang trong khung") },
            { assertTrue(scrolledTable, "Bước 4: khung bảng cuộn ngang") },
            { assertTrue(fullDrawer, "Bước 5: ngăn nhật ký phủ ngang viewport") },
            { assertTrue(fullDialog && controlsFit, "Bước 6: hộp phủ ngang và không cắt các điều khiển") },
            { assertTrue(cardsOneColumn && chartsFit, "Bước 7: bốn thẻ một cột, biểu đồ và nhãn trục vừa khung") },
            { assertTrue(landscapeFits && !edge.hasHorizontalScroll(), "Bước 8: thẻ, biểu đồ và trang vừa màn ngang") },
        )
    }

    companion object {
        private const val PORTRAIT_WIDTH = 390
        private const val LANDSCAPE_WIDTH = 844
        private val CHARTS = listOf("CPU", "RAM", "GPU")
    }
}
