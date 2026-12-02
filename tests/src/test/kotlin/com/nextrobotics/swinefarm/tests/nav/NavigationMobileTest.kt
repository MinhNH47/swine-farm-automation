package com.nextrobotics.swinefarm.tests.nav

import com.nextrobotics.swinefarm.api.client.CameraApiClient
import com.nextrobotics.swinefarm.api.spec.CameraListSpec
import com.nextrobotics.swinefarm.api.spec.NavEventSpec
import com.nextrobotics.swinefarm.core.base.UiLanguage
import com.nextrobotics.swinefarm.core.utils.TimeText
import com.nextrobotics.swinefarm.pages.camera.CameraManagementPage
import com.nextrobotics.swinefarm.pages.common.ConfirmDialogPage
import com.nextrobotics.swinefarm.pages.common.DashboardPage
import com.nextrobotics.swinefarm.pages.common.LoginPage
import com.nextrobotics.swinefarm.pages.common.NotFoundPage
import com.nextrobotics.swinefarm.pages.events.EventsPage
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import java.time.OffsetDateTime
import java.util.concurrent.TimeUnit.NANOSECONDS

class NavigationMobileTest : NavScenarioTest() {

    @Test
    @Tag("TCNAV_016")
    @Tag("HappyCase")
    @Tag("Android")
    @DisplayName("TCNAV_016 Chrome Android mở trực tiếp, tải lại và trang 404")
    fun TCNAV_016() = checkMobileRoutes("TCNAV phone link seed")

    @Test
    @Tag("TCNAV_017")
    @Tag("HappyCase")
    @Tag("iOS")
    @DisplayName("TCNAV_017 Safari iOS mở trực tiếp, tải lại và trang 404")
    fun TCNAV_017() = checkMobileRoutes("TCNAV phone link seed iOS")

    @Test
    @Tag("TCNAV_018")
    @Tag("HappyCase")
    @Tag("Android")
    @UiLanguage("vi")
    @DisplayName("TCNAV_018 Android hộp xóa camera qua xoay màn hình, Hủy và giờ sự kiện")
    fun TCNAV_018() = checkMobileCamera("TCNAV phone seed")

    @Test
    @Tag("TCNAV_019")
    @Tag("HappyCase")
    @Tag("iOS")
    @UiLanguage("vi")
    @DisplayName("TCNAV_019 iOS hộp xóa camera qua xoay màn hình, Hủy và giờ sự kiện")
    fun TCNAV_019() = checkMobileCamera("TCNAV phone seed iOS")

    private fun checkMobileRoutes(prefix: String) {
        val seed = fixture(prefix)
        seedFixture(seed)
        loginMobile()

        requireVisibleRoute(1, EventsPage.PATH, EVENTS_TITLE) { events.open() }
        assertAll(
            { assertTrue(loginPage.hasNonBlankStoredToken(), "Bước 1: vẫn có phiên đăng nhập") },
            { assertFalse(navBar.isMobileSidebarOnScreen(), "Bước 1: sidebar ẩn") },
            { assertFalse(layout.hasHorizontalScroll(), "Bước 1: trang không cuộn ngang") },
        )

        clearNetwork()
        requireVisibleRoute(2, EventsPage.PATH, EVENTS_TITLE) { events.reload() }
        assertFalse(visitedPaths().any { it == DashboardPage.PATH || it == LoginPage.PATH },
            "Bước 2: tải lại không đi qua Dashboard hay đăng nhập")

        val response = readEventList(3, limit = 1, token = tokenOf())
        val latest = NavEventSpec.firstItem(response)
        assertNotNull(latest, "Bước 3: API trả một event mới nhất trong items[0]")
        val latestTime = latest.time
        assertNotNull(latestTime, "Bước 3: item mới nhất có thời điểm phát hiện")
        assertTrue(latestTime >= OffsetDateTime.parse(seed.ts).toInstant(), "Bước 3: item mới nhất không cũ hơn event seed")
        assertTrue(events.waitForRows(), "Bước 3: bảng trên thiết bị có dữ liệu")
        val first = events.firstEvent()
        assertNotNull(first, "Bước 3: dòng đầu có mô tả phát hiện, mức độ và thời gian")
        assertAll(
            { assertTrue(latest.detection == first.detection, "Bước 3: mô tả item 0 trùng dòng đầu trên điện thoại") },
            { assertTrue(latest.severity == first.severity, "Bước 3: mức độ item 0 trùng dòng đầu") },
            { assertEquals(TimeText.vietnamLines(latestTime), first.time, "Bước 3: ngày giờ item 0 trùng dòng đầu") },
        )

        val notFound = NotFoundPage()
        val opened = System.nanoTime()
        layout.navigate(MISSING_PATH)
        val left = ROUTE_TIMEOUT_MS - NANOSECONDS.toMillis(System.nanoTime() - opened)
        assertTrue(left > 0 && notFound.waitUntil(left) {
            notFound.currentPath() == MISSING_PATH && notFound.hasNotFoundHeading() && notFound.hasEnglishMessage()
        }, "Bước 4: trang 404 đúng đường dẫn, có thông báo không tìm thấy bằng tiếng Anh trong tối đa 10 giây")
        assertAll(
            { assertFalse(notFound.hasTechnicalError(), "Bước 4: hiện trang 404 của sản phẩm") },
            { check404Layout(4, notFound) },
        )

        landscape()
        notFound.scrollToDashboardControl()
        check404Layout(5, notFound)

        portrait()
        requireVisibleRoute(6, DashboardPage.PATH, DashboardPage.LIVE_TITLE) { notFound.tapDashboard() }
        assertAll(
            { assertTrue(loginPage.hasNonBlankStoredToken(), "Bước 6: Dashboard giữ phiên đăng nhập") },
            { assertFalse(navBar.isMobileSidebarOnScreen(), "Bước 6: sidebar ẩn") },
        )
    }

    private fun checkMobileCamera(prefix: String) {
        val seed = fixture(prefix)
        seedFixture(seed)
        loginMobile()
        val cameraId = seed.cameraId
        val cameras = CameraManagementPage()
        val dialog = ConfirmDialogPage(CameraManagementPage.DELETE_TITLE)

        openMobileSidebar(1)
        requireVisibleRoute(2, CameraManagementPage.PATH, CameraManagementPage.TITLE_VI) {
            navBar.tapMenu(CameraManagementPage.TITLE_VI)
        }
        assertAll(
            { assertTrue(cameras.waitUntil(ROUTE_TIMEOUT_MS) { cameras.hasCamera(cameraId) }, "Bước 2: bảng có camera đã chỉ định") },
            { assertTrue(navBar.waitUntil(ROUTE_TIMEOUT_MS) { !navBar.isMobileSidebarOnScreen() }, "Bước 2: sidebar tự đóng") },
            { assertTrue(cameras.tableScrollsWithinContainer(), "Bước 2: bảng cuộn ngang trong khung riêng") },
            { assertFalse(layout.hasHorizontalScroll(), "Bước 2: toàn trang không cuộn ngang") },
        )

        cameras.openDelete(cameraId, touch = true)
        try {
            assertTrue(dialog.waitForOpen(), "Bước 3: hộp xác nhận mở")
            assertAll(
                { assertTrue(dialog.isCentered(), "Bước 3: hộp nằm giữa màn hình dọc") },
                { assertTrue(dialog.layoutFitsHorizontally(), "Bước 3: hộp nằm trọn theo chiều ngang") },
                { assertTrue(dialog.content().contains(CameraManagementPage.DELETE_TITLE), "Bước 3: có tiêu đề xác nhận") },
                { assertTrue(dialog.content().any { it.contains("($cameraId)") && it.contains("Không thể hoàn tác") },
                    "Bước 3: hiển thị hậu quả xóa camera đã chọn") },
                { assertTrue(dialog.controlsCanBePressed(ConfirmDialogPage.DELETE), "Bước 3: thấy và bấm được cả Hủy và Xóa") },
                { assertTrue(dialog.coversPage(), "Bước 3: trang phía sau được phủ tối") },
            )

            landscape()
            assertAll(
                { assertTrue(dialog.layoutFitsHorizontally(), "Bước 4: hộp không chồng nội dung hoặc tràn ngang") },
                { assertTrue(dialog.controlsCanBePressed(ConfirmDialogPage.DELETE), "Bước 4: cả Hủy và Xóa bấm được sau xoay") },
            )

            portrait()
            assertAll(
                { assertTrue(dialog.isOpen(), "Bước 5: hộp vẫn mở sau xoay về dọc") },
                { assertTrue(dialog.layoutFitsHorizontally(), "Bước 5: hộp vẫn vừa bề ngang màn dọc") },
            )
        } finally {
            if (dialog.isOpen()) dialog.cancel(touch = true)
        }
        assertAll(
            { assertTrue(dialog.waitUntil(ROUTE_TIMEOUT_MS) { !dialog.isOpen() }, "Bước 6: Hủy đóng hộp") },
            { assertTrue(cameras.hasCamera(cameraId), "Bước 6: camera vẫn có trong bảng") },
        )

        val response = CameraApiClient(tokenOf()).use { it.list() }
        assertAll(
            { assertEquals(200, response.status, "Bước 7: GET /api/cameras?limit=500 trả HTTP 200") },
            { assertTrue(CameraListSpec.containsCamera(response, cameraId), "Bước 7: camera vẫn có trong API") },
        )

        openMobileSidebar(8)
        requireVisibleRoute(9, EventsPage.PATH, EVENTS_TITLE_VI) { navBar.tapMenu(EVENTS_MENU_VI) }
        awaitFixture(9, seed)
        assertAll(
            { assertTrue(navBar.waitUntil(ROUTE_TIMEOUT_MS) { !navBar.isMobileSidebarOnScreen() }, "Bước 9: sidebar tự đóng") },
            { assertEquals(TimeText.vietnamLines(OffsetDateTime.parse(seed.ts).toInstant()), events.timeLines(seed.detectedObject),
                "Bước 9: ô thời gian có ngày và giờ trên hai dòng theo giờ Việt Nam") },
            { assertTrue(events.timeTextFits(seed.detectedObject), "Bước 9: chữ ngày giờ không bị cắt") },
            { assertFalse(layout.hasHorizontalScroll(), "Bước 9: trang không cuộn ngang") },
        )
    }

    private fun loginMobile() {
        portrait()
        loginAs(waitForSidebar = false)
        assertTrue(layout.waitForBell(), "Pre-condition: khung ứng dụng trên điện thoại đã tải")
    }

    private fun openMobileSidebar(step: Int) {
        layout.tapMobileMenu()
        assertTrue(layout.waitUntil(ROUTE_TIMEOUT_MS) { navBar.isMobileSidebarOnScreen() && layout.hasMobileMenuBackdrop() },
            "Bước $step: sidebar trượt ra và phủ lên trang")
    }

    private fun check404Layout(step: Int, page: NotFoundPage) {
        assertAll(
            { assertTrue(page.layoutFitsHorizontally(), "Bước $step: nội dung 404 vừa bề ngang và không chồng lên nhau") },
            { assertTrue(page.isDashboardControlTappable(), "Bước $step: nút về Dashboard nhìn thấy và bấm được") },
            { assertFalse(page.hasHorizontalScroll(), "Bước $step: trang 404 không cuộn ngang") },
        )
    }

    private fun portrait() = layout.setViewport(PORTRAIT_WIDTH, PORTRAIT_HEIGHT)
    private fun landscape() = layout.setViewport(PORTRAIT_HEIGHT, PORTRAIT_WIDTH)

    companion object {
        private const val PORTRAIT_WIDTH = 390
        private const val PORTRAIT_HEIGHT = 844
        private const val MISSING_PATH = "/abc"
        private const val EVENTS_MENU_VI = "Sự kiện AI"
    }
}
