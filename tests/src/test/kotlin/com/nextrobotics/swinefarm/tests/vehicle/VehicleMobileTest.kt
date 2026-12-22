package com.nextrobotics.swinefarm.tests.vehicle

import com.nextrobotics.swinefarm.pages.common.LayoutPage
import com.nextrobotics.swinefarm.pages.vehicle.VehicleAccessPage
import com.nextrobotics.swinefarm.pages.vehicle.VehicleAccessPage.Box
import com.nextrobotics.swinefarm.pages.vehicle.VehicleAccessPage.Tab
import com.nextrobotics.swinefarm.pages.vehicle.VehicleBatchPage
import com.nextrobotics.swinefarm.pages.vehicle.VehicleGatePage.Panel
import com.nextrobotics.swinefarm.pages.vehicle.VehicleLogPage
import com.nextrobotics.swinefarm.pages.vehicle.VehicleRegistrationPage.Field
import com.nextrobotics.swinefarm.pages.vehicle.VehicleRegistrationPage.SubTab
import com.nextrobotics.swinefarm.tests.support.SampleFiles
import com.nextrobotics.swinefarm.tests.support.below
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

/** Đợt 3: giả lập màn hình Android và iOS. Vẫn cần chạy tay trên máy thật. */
@Tag("TCVEH")
class VehicleMobileTest : VehicleTestSupport() {

    @Test
    @Tag("TCVEH_051") @Tag("HappyCase") @Tag("Android")
    @DisplayName("TCVEH_051 Vehicle Access Control trên Android, màn dọc và ngang")
    fun TCVEH_051() = checkMobile()

    @Test
    @Tag("TCVEH_052") @Tag("HappyCase") @Tag("iOS")
    @DisplayName("TCVEH_052 Vehicle Access Control trên iOS, màn dọc và ngang")
    fun TCVEH_052() = checkMobile()

    private fun checkMobile() {
        val area = gateOf(GateSet.THREE_CAMERAS)
        startLimit()
        val camera = area.codes.first()
        requireVehicle(FLEET_PLATE)
        loginAs(waitForSidebar = false)
        assertTrue(LayoutPage().waitForMobileMenu(), "Điều kiện đầu: đăng nhập và thấy menu mobile")
        vehicle.navigate(VehicleAccessPage.PATH)
        assertTrue(vehicle.waitForTitle(VehicleAccessPage.TITLE_EN, OPEN_LIMIT), "Bước 1: trang mở")
        boxes(1)
        chooseZone(area)
        tickOnly(area, camera)
        assertAll(
            { assertFalse(navBar.isMobileSidebarOnScreen(), "Bước 1: sidebar ẩn") },
            { assertTrue(Box.entries.map { vehicle.box(it)?.position }.let { boxes -> below(boxes.last(), boxes.first()) }, "Bước 1: 5 box xếp lại nhiều hàng") },
            { assertTrue(below(gate.panelBox(Panel.PLATE), gate.panelBox(Panel.SETUP)), "Bước 1: khối kết quả dưới khối thiết lập") },
            { assertNoScroll(1) },
        )
        keepStopped(area)
        issueStart { gate.pressStartZone() }
        assertTrue(waitRunning(camera, true, 2), "Bước 2: pipeline bật")
        assertTrue(vehicle.waitUntil { gate.stopZone()?.enabled == true }, "Bước 2: nút tắt bấm được")
        gate.pressStopZone()
        assertTrue(waitRunning(camera, false, 2), "Bước 2: pipeline tắt")

        openLog(3)
        assertEquals(VehicleLogPage.COLUMNS, accessLog.headers().filter { it in VehicleLogPage.COLUMNS }, "Bước 3: đủ cột")
        assertTrue(accessLog.scrollTableToEnd(), "Bước 3: bảng cuộn ngang trong khung tới cột cuối")
        assertEquals(1, accessLog.pressExport(DOWNLOAD_LIMIT).size, "Bước 3: tải được file")
        assertNoScroll(3)

        openRegistration(step = 4)
        registration.type(Field.VENDOR, VENDOR)
        assertAll(
            { assertEquals(VENDOR, registration.value(Field.VENDOR), "Bước 4: form nhập được") },
            { assertTrue(below(registration.photoBox(), registration.box(Field.NOTE)) || below(registration.box(Field.PLATE), registration.photoBox()), "Bước 4: form và khối ảnh xếp dọc") },
            { assertNoScroll(4) },
        )

        openRegistration(SubTab.BATCH, 5)
        // Dòng trùng biển: kiểm được file mà không có xe nào sẵn sàng đăng ký.
        val row = listOf(FLEET_PLATE, "Truck", VENDOR, "", "", "", "", displayDate(today), displayDate(FAR_DATE), "")
        batch.attach(SampleFiles.csv(files, "vehicles_$runId.csv", listOf(VehicleBatchPage.COLUMNS, row)))
        batch.press(VehicleBatchPage.Action.VALIDATE)
        assertTrue(batch.waitForPreview(DOWNLOAD_LIMIT), "Bước 5: chọn file, kiểm tra được")
        assertNoScroll(5)

        openRegistration(SubTab.VEHICLES, 6)
        openEdit(findVehicle(FLEET_PLATE, 6), 6)
        assertTrue(fleet.editFitsScreen(), "Bước 6: hộp Edit vừa màn hình")
        dialog.cancel()
        assertTrue(vehicle.waitUntil { !dialog.isOpen() }, "Bước 6: hộp đóng")

        vehicle.setViewport(LANDSCAPE_WIDTH, PORTRAIT_WIDTH)
        Tab.entries.reversed().forEach { tab ->
            vehicle.openTab(tab)
            assertTrue(vehicle.tabs().any { it.text == tab.en }, "Bước 7: tab ${tab.en} hiện ở màn ngang")
            assertNoScroll(7)
        }
    }

    private fun assertNoScroll(step: Int) = assertFalse(vehicle.hasHorizontalScroll(), "Bước $step: trang không cuộn ngang")

    private companion object {
        const val PORTRAIT_WIDTH = 390
        const val LANDSCAPE_WIDTH = 844
    }
}
