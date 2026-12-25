package com.nextrobotics.swinefarm.tests.lang

import com.nextrobotics.swinefarm.api.client.CameraApiClient
import com.nextrobotics.swinefarm.api.client.EventApiClient
import com.nextrobotics.swinefarm.api.spec.LanguageResponseSpec
import com.nextrobotics.swinefarm.api.spec.NavEventSpec
import com.nextrobotics.swinefarm.core.base.UiLanguage
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.pages.camera.CameraManagementPage
import com.nextrobotics.swinefarm.pages.common.DashboardPage.Panel
import com.nextrobotics.swinefarm.pages.common.EdgeDevicesPage
import com.nextrobotics.swinefarm.pages.common.EdgeServicesPage
import com.nextrobotics.swinefarm.pages.common.NavBarPage
import com.nextrobotics.swinefarm.pages.events.EventsPage
import com.nextrobotics.swinefarm.tests.support.near
import java.math.RoundingMode
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull

@Tag("Windows")
class LanguageContentTest : LanguageTest() {

    @Test
    @Tag("TCLANG_012")
    @Tag("HappyCase")
    @UiLanguage("vi")
    @DisplayName("TCLANG_012 Giữ nguyên tên riêng và thuật ngữ trên UI")
    fun TCLANG_012() {
        loginAs()
        val product = NavBarPage.PRODUCT_NAME
        assertEquals(product, navBar.productName()?.text, "Bước 1: tên sản phẩm ở sidebar giữ nguyên")
        dashboardIn(2, vi = true)
        val menu = navBar.menuNames()
        assertTrue(NavBarPage.FACEID_MENU_VI in menu && NavBarPage.PPE_MENU_VI in menu,
            "Bước 3: nhóm ứng dụng giữ thuật ngữ FaceID và PPE")

        navBar.clickMenu(NavBarPage.FACEID_MENU_VI)
        assertTrue(layout.waitUntil(TIMEOUT) { layout.isHeadingVisible(FACEID_VI) }, "Bước 4: tiêu đề Kiểm soát cổng FaceID")
        layout.selectApplicationTab(FACEID_VERIFY_TAB_VI)
        assertTrue(layout.waitUntil(TIMEOUT) { layout.sectionHasButtons(FACEID_SETUP_VI, PIPELINE_BUTTONS) },
            "Bước 4: có hai nút Bật pipeline và Tắt pipeline ở khối thiết lập")
        navBar.logout()
        verifyLoginBrand(5, vi = true)
        loginPage.switchLanguage(EN)
        verifyLoginBrand(6, vi = false)
    }

    @Test
    @Tag("TCLANG_013")
    @Tag("HappyCase")
    @DisplayName("TCLANG_013 Dịch mức độ, trạng thái và bộ lọc trên AI Events, không hiện event Low")
    fun TCLANG_013() {
        val shown = SEVERITIES_EN.map { seed(1, "TCLANG muc $it", it) }
        val low = seed(1, "TCLANG muc $LOW", LOW)
        loginAs()
        (shown + low).forEach { publish(1, it) }
        events.open()
        shown.forEach { awaitFixture(2, it) }
        // Low gửi sau cùng nên theo dõi thêm trước khi kết luận dòng này không hiện.
        assertFalse(events.waitUntil(LOW_WATCH) { events.hasDetection(low.detectedObject) }, "Bước 2: không có dòng event Low")

        val englishLabels = shown.map { fixture ->
            val labels = events.labels(fixture.detectedObject)
            assertNotNull(labels, "Bước 2: tìm thấy nhãn mức độ và trạng thái của fixture")
            assertEquals(fixture.severity, labels.severity, "Bước 2: mức độ EN khớp payload")
            assertEquals(NEW_EN, labels.status, "Bước 2: event seed có trạng thái New")
            labels
        }
        assertEquals(listOf(ALL_SEVERITY_EN) + SEVERITIES_EN, events.filterOptions(ALL_SEVERITY_EN),
            "Bước 3: dropdown chỉ có 4 lựa chọn EN, không có Low")
        navBar.switchLanguage(VI)
        eventsIn(4, vi = true)
        shown.forEachIndexed { index, fixture ->
            val actual = events.labels(fixture.detectedObject)
            assertNotNull(actual, "Bước 4: còn đủ nhãn của event fixture")
            assertAll(
                { assertEquals(SEVERITIES_VI[index], actual.severity, "Bước 4: mức độ hiển thị đúng chữ VI") },
                { assertEquals(NEW_VI, actual.status, "Bước 4: trạng thái hiển thị Mới") },
                { assertEquals(englishLabels[index].severityColors, actual.severityColors, "Bước 4: giữ màu nhãn mức độ") },
                { assertEquals(englishLabels[index].statusColors, actual.statusColors, "Bước 4: giữ màu nhãn trạng thái") },
            )
        }
        val severities = listOf(ALL_SEVERITY_VI) + SEVERITIES_VI
        assertEquals(severities, events.filterOptions(ALL_SEVERITY_VI), "Bước 5: dropdown chỉ có 4 lựa chọn VI, không có Thấp")
        val critical = SEVERITIES_VI.first()
        events.selectFilter(ALL_SEVERITY_VI, critical)
        assertTrue(events.waitUntil(TIMEOUT) {
            events.hasDetection(shown.first().detectedObject) &&
                (shown.drop(1) + low).none { events.hasDetection(it.detectedObject) } &&
                events.rowSeverities().let { it.isNotEmpty() && it.all { label -> label == critical } }
        }, "Bước 6: bảng chỉ có Nghiêm trọng, gồm seed Critical và loại các seed còn lại")

        val statuses = events.filterOptions(ALL_STATUS_VI)
        assertTrue(statuses.size == STATUSES_VI.size && statuses.toSet() == STATUSES_VI,
            "Bước 7: dropdown có đúng bốn lựa chọn VI, mỗi lựa chọn một lần")
        val response = EventApiClient(browserToken(8)).use { it.list(50) }
        assertEquals(200, response.status, "Bước 8: GET /api/events?limit=50 trả 200")
        for (fixture in shown) {
            val event = NavEventSpec.find(response, fixture.detectedObject)
                ?: blocked(8, "chưa đối chiếu được fixture trong items của GET events, cần mẫu response hoặc dữ liệu ổn định")
            assertEquals(fixture.severity, event.severity, "Bước 8: giá trị severity của API giữ theo payload")
        }

        events.resetFilters(RESET_VI)
        assertTrue(events.hasSelectedFilter(ALL_SEVERITY_VI), "Bước 9: bộ lọc mức độ về mặc định")
        shown.forEach { awaitFixture(9, it) }
        assertFalse(events.hasDetection(low.detectedObject), "Bước 9: event Low vẫn không hiện")
        switchToEnglish(10)
        eventsIn(10, vi = false)
    }

    @Test
    @Tag("TCLANG_014")
    @Tag("EdgeCase")
    @DisplayName("TCLANG_014 Dịch loại sự kiện và giữ nguyên mô tả từ AI")
    fun TCLANG_014() {
        val fixture = seed(1, "TCLANG worker without boots", severity = "High")
        loginAs()
        publish(1, fixture)
        events.open()
        awaitFixture(2, fixture)
        assertEquals(fixture.eventType, events.type(fixture.detectedObject), "Bước 2: dòng EN có loại PPE")
        assertEquals(fixture.zone, events.zone(fixture.detectedObject), "Bước 2: vùng fixture giữ đúng chữ")
        navBar.switchLanguage(VI)
        eventsIn(3, vi = true)
        assertTrue(events.hasTypeColumn(EVENT_TYPE_COLUMN_VI), "Bước 3: cột LOẠI SỰ KIỆN đã dịch")
        awaitFixture(3, fixture)
        val viTypes = config(3, "SF_TCLANG_EVENT_TYPES_VI", "6 tên loại sự kiện VI đã chốt theo thứ tự sheet")
            .split('|').map(String::trim)
        if (viTypes.size != 6 || viTypes.any(String::isBlank) || viTypes.toSet().size != 6) {
            blocked(3, "fixture từ điển cần đúng 6 tên loại khác nhau, phân tách bằng |")
        }
        assertEquals(viTypes[1], events.type(fixture.detectedObject), "Bước 3: PPE hiện đúng bản dịch được cấp")
        events.toggleFilters(FILTER_VI)
        val expectedTypes = listOf(ALL_TYPES_VI) + viTypes
        val options = events.filterOptions(ALL_TYPES_VI)
        assertTrue(options.size == expectedTypes.size && options.toSet() == expectedTypes.toSet(),
            "Bước 4: dropdown có sáu loại đã dịch và một Tất cả loại")
        openBell(5, vi = true)
        assertTrue(bell.waitUntil(TIMEOUT) { bell.hasDetection(fixture.detectedObject) },
            "Bước 5: chuông có đúng mô tả fixture")
        switchToEnglish(6)
        awaitFixture(6, fixture)
        assertEquals(fixture.eventType, events.type(fixture.detectedObject), "Bước 6: loại trở lại PPE, mô tả giữ nguyên")

        val response = EventApiClient(browserToken(7)).use { it.list(50) }
        assertEquals(200, response.status, "Bước 7: GET /api/events?limit=50 trả 200")
        val type = LanguageResponseSpec.eventType(response, fixture.detectedObject)
            ?: blocked(7, "cần hợp đồng tên trường loại/mô tả hoặc fixture còn trong 50 event mới nhất")
        assertEquals(fixture.eventType, type, "Bước 7: eventType của bản ghi có mô tả nguyên văn là PPE")
    }

    @Test
    @Tag("TCLANG_015")
    @Tag("E2ECase")
    @UiLanguage("")
    @DisplayName("TCLANG_015 Đối chiếu cặp bản dịch ở đăng nhập, sidebar và chuông")
    fun TCLANG_015() {
        val fixture = seed(5, "TCLANG chuong seed")
        publish(5, fixture, setup = true)
        loginPage.openFresh()
        assertTrue(loginPage.initialStorageWasClear(), "Bước 1: khởi tạo hồ sơ trống")
        val en = loginComponents(1, vi = false)
        val count = loginPage.visibleControlCount()

        loginPage.switchLanguage(VI)
        val vi = loginComponents(2, vi = true)
        assertEquals(count, loginPage.visibleControlCount(), "Bước 2: giữ số điều khiển khi đổi VI")
        assertTrue(en.zip(vi).all { (before, after) ->
            before != null && after != null && near(before.x, after.x) && near(before.y, after.y)
        },
            "Bước 2: các thành phần tương ứng giữ vị trí và bố cục")

        assertTrue(loginPage.loginAndWait(credentialsOf(Role.SYSTEM_ADMIN)), "Bước 3: đăng nhập ở VI")
        dashboardIn(3, vi = true)
        sidebarIn(3, vi = true)
        assertEquals(NavBarPage.MENU_VI, loadedMenu(3, vi = true), "Bước 3: đủ 12 nhãn VI đúng thứ tự")
        val icons = navBar.menuIconShapes()
        assertTrue(icons.size == NavBarPage.MENU_VI.size && icons.none(String::isBlank), "Bước 3: mỗi mục có icon")
        val paths = navBar.menuPaths()

        switchToEnglish(4)
        assertEquals(NavBarPage.MENU_EN, navBar.menuNames(), "Bước 4: đủ 12 nhãn EN đúng thứ tự")
        assertEquals(paths, navBar.menuPaths(), "Bước 4: route ở cùng vị trí")
        assertEquals(icons, navBar.menuIconShapes(), "Bước 4: giữ từng icon")

        openBell(5, vi = false)
        if (!bell.waitUntil(TIMEOUT) { bell.hasDetection(fixture.detectedObject) }) {
            blocked(5, "fixture Medium vừa publish chưa xuất hiện trong chuông")
        }
        val before = bell.snapshot()
        assertTrue(before.total != null && before.rows.isNotEmpty(), "Bước 5: đọc tổng và các dòng của chuông EN")
        navBar.switchLanguage(VI)
        assertTrue(bell.waitUntil(TIMEOUT) { !bell.isOpen() }, "Bước 6: đổi VI đóng chuông")
        dashboardIn(6, vi = true)
        sidebarIn(6, vi = true)

        openBell(7, vi = true)
        assertTrue(bell.waitUntil(TIMEOUT) { bell.hasDetection(fixture.detectedObject) }, "Bước 7: còn dòng seed trong chuông")
        assertTrue(before == bell.snapshot(), "Bước 7: tổng, số dòng và thứ tự giống EN")
        val response = EventApiClient(browserToken(8)).use { it.recent() }
        assertEquals(200, response.status, "Bước 8: GET /api/events/recent trả 200")
        val recent = LanguageResponseSpec.recentCount(response) ?: blocked(8, "cần schema danh sách GET /api/events/recent")
        assertEquals(before.rows.size, recent, "Bước 8: số event API bằng số dòng của chuông")
        switchToEnglish(9)
        dashboardIn(9, vi = false)
    }

    @Test
    @Tag("TCLANG_016")
    @Tag("HappyCase")
    @DisplayName("TCLANG_016 Giữ định dạng ngày giờ và phần trăm khi đổi ngôn ngữ")
    fun TCLANG_016() {
        val fixture = seed(1, "TCLANG dinh dang seed")
        loginAs()
        publish(1, fixture, setup = true)
        events.open()
        awaitFixture(1, fixture)
        events.changeStatus(fixture.detectedObject, EventsPage.RESOLVED)
        assertTrue(events.waitUntil(FIXTURE_TIMEOUT) { events.status(fixture.detectedObject) == EventsPage.RESOLVED },
            "Bước 1: event seed của riêng ca đã Resolved")
        events.reload()
        awaitFixture(1, fixture)
        val rate = settledFalsePositiveRate(1)
        assertTrue(ONE_DECIMAL_PERCENT.matches(rate), "Bước 1: False Positive Rate có một số lẻ, dấu chấm")
        val first = events.firstEvent()
        assertNotNull(first, "Bước 1: bảng có ô giờ của dòng đầu")
        assertTimestamp(1, first.time)

        navBar.switchLanguage(VI)
        eventsIn(2, vi = true)
        assertEquals(first.time, events.timeLines(first.detection), "Bước 2: thời điểm mốc giữ nguyên, không có AM/PM")
        assertEquals(rate, events.falsePositiveRate(vietnamese = true), "Bước 2: tỷ lệ giữ nguyên")
        openBell(3, vi = true)
        val times = bell.timestampRows()
        assertTrue(times.isNotEmpty(), "Bước 3: chuông có dòng event")
        times.forEach { assertTimestamp(3, it) }

        navBar.clickMenu(NavBarPage.MENU_VI.first())
        dashboardIn(4, vi = true)
        dashboard.selectPeriod(WEEK_VI)
        assertTrue(dashboard.waitUntil(TIMEOUT) { dashboard.selectedPeriod() == WEEK_VI },
            "Bước 4: chọn khoảng 7 ngày")
        val vi = chartValues(4, vi = true)
        switchToEnglish(5)
        dashboardIn(5, vi = false)
        assertEquals(vi, chartValues(5, vi = false, point = vi.point), "Bước 5: chuỗi ngày và phần trăm giữ nguyên")

        assertEquals(apiFalsePositiveRate(6), rate, "Bước 6: phần trăm làm tròn ở box khớp falsePositiveRate")
    }

    private fun apiFalsePositiveRate(step: Int): String {
        val response = EventApiClient(browserToken(step)).use { it.summary() }
        assertEquals(200, response.status, "Bước $step: GET /api/events/summary trả 200")
        val rate = LanguageResponseSpec.falsePositiveRate(response)
        assertNotNull(rate, "Bước $step: body có trường falsePositiveRate dạng số")
        return rate.setScale(1, RoundingMode.HALF_UP).toPlainString() + "%"
    }

    /** Chờ box tính lại sau khi đổi trạng thái event: số trên box bằng số của API. Hỏi API tối đa 1 lần mỗi giây. */
    private fun settledFalsePositiveRate(step: Int): String {
        var expected = apiFalsePositiveRate(step)
        var nextPoll = System.nanoTime() + RATE_POLL_NANOS
        assertTrue(events.waitUntil(FIXTURE_TIMEOUT) {
            if (System.nanoTime() >= nextPoll) {
                expected = apiFalsePositiveRate(step)
                nextPoll = System.nanoTime() + RATE_POLL_NANOS
            }
            events.falsePositiveRate(vietnamese = false) == expected
        }, "Bước $step: box False Positive Rate khớp falsePositiveRate của API")
        return expected
    }

    @Test
    @Tag("TCLANG_017")
    @Tag("EdgeCase")
    @DisplayName("TCLANG_017 Giữ dấu phân cách hàng nghìn trên AI Events")
    fun TCLANG_017() {
        loginAs()
        val token = browserToken(1)
        val response = EventApiClient(token).use { it.list(1) }
        assertEquals(200, response.status, "Bước 1: GET /api/events?limit=1 trả 200")
        val total = LanguageResponseSpec.total(response)
        assertNotNull(total, "Bước 1: body có trường total dạng số")
        if (total < 1_000) blocked(1, "fixture hiện có $total event, cần ít nhất 1.000")
        events.open()
        eventsIn(1, vi = false)
        assertTrue(events.waitForRows(FIXTURE_TIMEOUT) && events.waitUntil(TIMEOUT) { events.countLine() != null },
            "Bước 1: bảng có dòng đếm")
        assertTrue(events.hasSelectedFilter(ALL_SEVERITY_EN) && events.hasSelectedFilter(ALL_STATUS_EN) &&
            events.hasSelectedFilter(MOST_RECENT_EN), "Bước 1: giữ bộ lọc mặc định")
        val enLine = events.countLine().orEmpty()
        val enMatch = COUNT_LINE.matchEntire(enLine)
        val enCount = enMatch?.groupValues?.get(1)
        assertNotNull(enCount, "Bước 1: đọc được tổng từ dòng đếm EN")

        navBar.switchLanguage(VI)
        eventsIn(2, vi = true)
        val viLine = events.countLine()
        val current = EventApiClient(token).use { it.list(1) }
        assertEquals(200, current.status, "Bước 3: GET /api/events?limit=1 trả 200")
        val uiTotal = enCount.filter(Char::isDigit).toIntOrNull()
        assertNotNull(uiTotal, "Bước 3: đọc được số nguyên tổng")
        assertEquals(uiTotal, LanguageResponseSpec.total(current), "Bước 3: total khớp dòng đếm")
        val boxes = events.summaryValues()
        assertEquals(4, boxes.size, "Bước 4: có đủ bốn box")
        assertTrue(boxes.all(::validThousands), "Bước 4: số nguyên từ ngàn trở lên dùng dấu phẩy")
        switchToEnglish(5)
        eventsIn(5, vi = false)
        assertAll(
            { assertTrue(GROUPED.matches(enCount), "Bước 1: tổng EN có dấu phẩy hàng nghìn") },
            { assertTrue(enMatch.groupValues[2].isNotBlank(),
                "Bước 1: EN có đơn vị tiếng Anh theo hợp đồng") },
            { assertEquals("1–50 / $enCount sự kiện", viLine, "Bước 2: đúng khoảng 1–50, dấu phẩy và đơn vị sự kiện") },
        )
        val englishUnit = config(1, "SF_TCLANG_EVENTS_UNIT_EN", "đơn vị tiếng Anh đã được dev xác nhận")
        assertEquals(englishUnit, enMatch.groupValues[2], "Bước 1: đơn vị EN đúng hợp đồng đã chốt")
    }

    @Test
    @Tag("TCLANG_018")
    @Tag("EdgeCase")
    @DisplayName("TCLANG_018 Giữ nguyên dữ liệu nghiệp vụ khi đổi ngôn ngữ")
    fun TCLANG_018() {
        loginAs()
        val camera = CameraManagementPage()
        val token = browserToken(1)
        navBar.clickMenu(NavBarPage.CAMERA_MANAGEMENT_EN)
        if (!camera.waitUntil(TIMEOUT) { camera.cameraIdentity(MIXED_CAMERA, CAMERA_ZONE).isNotEmpty() }) {
            blocked(1, "thiếu fixture Cổng Gate 01 test ở khu vực Văn phòng")
        }
        val identity = camera.cameraIdentity(MIXED_CAMERA, CAMERA_ZONE)
        assertTrue(identity.size >= 3 && MIXED_CAMERA in identity && CAMERA_ZONE in identity, "Bước 1: đọc tên, mã và khu vực")
        val admin = navBar.accountCard()
        assertTrue(!admin.fullName.isNullOrBlank(), "Bước 2: thẻ có họ tên System Admin")
        assertEquals(ADMIN_ROLE, admin.role, "Bước 2: nhóm quyền System Admin")

        navBar.switchLanguage(VI)
        assertTrue(layout.waitUntil(TIMEOUT) {
            layout.isHeadingVisible(CameraManagementPage.TITLE_VI) && camera.hasVietnameseControls()
        }, "Bước 3: tiêu đề cột và nút chuyển sang VI")
        assertEquals(identity, camera.cameraIdentity(MIXED_CAMERA, CAMERA_ZONE), "Bước 3: giữ nguyên tên, mã và khu vực")
        val translated = navBar.accountCard()
        assertTrue(admin.fullName == translated.fullName, "Bước 4: họ tên không đổi")
        assertEquals(ADMIN_ROLE, translated.role, "Bước 4: System Admin giữ nguyên chữ")

        navBar.clickMenu(NavBarPage.USER_MANAGEMENT_VI)
        assertTrue(layout.waitUntil(TIMEOUT) { layout.userIdentities().isNotEmpty() }, "Bước 5: đọc họ tên và email của User Management")
        val directory = userDirectory(token)
        val displayed = layout.userIdentities()
        assertTrue(displayed.size == layout.dataRowCount() && displayed.all { (name, email) ->
            directory.accounts.any { acc -> email == acc.email && name == acc.fullName }
        }, "Bước 5: họ tên và email của từng dòng khớp dữ liệu gốc từng ký tự")

        val response = CameraApiClient(token).use { it.list() }
        assertEquals(200, response.status, "Bước 6: GET /api/cameras?limit=500 trả 200")
        assertTrue(LanguageResponseSpec.containsCamera(response, MIXED_CAMERA, CAMERA_ZONE), "Bước 6: name và zone chính xác")
        switchToEnglish(7)
        navBar.clickMenu(NavBarPage.CAMERA_MANAGEMENT_EN)
        assertTrue(camera.waitUntil(TIMEOUT) { camera.cameraIdentity(MIXED_CAMERA, CAMERA_ZONE) == identity },
            "Bước 7: Camera Management EN còn nguyên khu vực Văn phòng")
    }

    @Test
    @Tag("TCLANG_019")
    @Tag("HappyCase")
    @Tag("partial")
    @UiLanguage("vi")
    @DisplayName("TCLANG_019 Duyệt khóa dịch, Console và cuộn ngang ở chế độ VI")
    fun TCLANG_019() = checkLocalizedPages(vi = true)

    @Test
    @Tag("TCLANG_020")
    @Tag("HappyCase")
    @Tag("partial")
    @DisplayName("TCLANG_020 Duyệt khóa dịch, Console và cuộn ngang ở chế độ EN")
    fun TCLANG_020() = checkLocalizedPages(vi = false)

    private fun loadedMenu(step: Int, vi: Boolean): List<String> {
        val users = if (vi) NavBarPage.USER_MANAGEMENT_VI else NavBarPage.USER_MANAGEMENT_EN
        assertTrue(navBar.waitUntil(TIMEOUT) { users in navBar.menuNames() },
            "Bước $step: sidebar đã tải quyền quản lý người dùng")
        return navBar.menuNames()
    }

    private fun checkLocalizedPages(vi: Boolean) {
        layout.setViewport(DESKTOP_WIDTH, DESKTOP_HEIGHT)
        loginAs()
        dashboardIn(1, vi)
        val initialErrors = consoleIssueCount()
        val labels = if (vi) NavBarPage.MENU_VI else NavBarPage.MENU_EN
        val names = loadedMenu(2, vi)
        val paths = navBar.menuPaths()
        assertEquals(names.size, paths.size, "Bước 2: mỗi mục sidebar có một đường dẫn")
        val routeByLabel = names.zip(paths).toMap()
        val expectedPaths = labels.mapNotNull(routeByLabel::get)
        assertTrue(expectedPaths.size == labels.size && expectedPaths.distinct().size == labels.size &&
            expectedPaths.all { it.startsWith("/") }, "Bước 2: 12 mục trong sheet có đường dẫn riêng")

        val eventsMenu = if (vi) NavBarPage.EVENTS_MENU_VI else NavBarPage.EVENTS_MENU_EN
        val cameraMenu = if (vi) CameraManagementPage.TITLE_VI else NavBarPage.CAMERA_MANAGEMENT_EN
        val userMenu = if (vi) NavBarPage.USER_MANAGEMENT_VI else NavBarPage.USER_MANAGEMENT_EN
        val edgeMenu = if (vi) EdgeServicesPage.MENU_VI else EdgeDevicesPage.MENU_EN
        // Số tab theo sheet: Thiết bị Edge 3, Quản lý người dùng 2.
        val requiredTabs = mapOf(edgeMenu to EdgeDevicesPage.Tab.entries.size, userMenu to USER_TABS)
        val findings = mutableListOf<String>()
        val unchecked = mutableListOf<String>()
        fun settle(step: Int, place: String) {
            if (!waitForApiQuiet(TIMEOUT)) unchecked += "Bước $step $place chưa tải xong dữ liệu sau 10 giây"
        }
        fun inspectText(step: Int, place: String) {
            if (layout.hasBrokenTranslation()) findings += "Bước $step $place hiện mã khóa dịch hoặc undefined"
            if (layout.hasHorizontalScroll()) findings += "Bước 5 $place cuộn ngang toàn trang"
        }
        fun visit(step: Int, label: String, inspect: () -> Unit) {
            navBar.clickMenu(label)
            assertTrue(layout.waitUntil(TIMEOUT) {
                layout.currentPath() == routeByLabel.getValue(label) && layout.contentHeadings().isNotEmpty()
            }, "Bước $step: trang đã mở và có tiêu đề $label")
            settle(step, label)
            inspect()
        }
        for ((index, label) in labels.withIndex()) {
            val application = index >= NavBarPage.MAIN_MENU_COUNT
            val step = if (application) 3 else 2
            visit(step, label) {
                inspectText(step, label)
                val inspectTab = { tab: String ->
                    settle(step, "$label / $tab")
                    inspectText(step, "$label / $tab")
                }
                val tabCount = if (label == edgeMenu) inspectEdgeTabs(vi, inspectTab) else layout.inspectApplicationTabs(inspectTab)
                val required = requiredTabs[label] ?: 0
                if (application && tabCount == 0) findings += "Bước 3 $label không thấy tab ứng dụng"
                if (tabCount < required) unchecked += "Bước $step $label mới rà $tabCount/$required tab"
            }
        }
        val filter = if (vi) FILTER_VI else FILTER_EN
        visit(4, eventsMenu) {
            events.toggleFilters(filter)
            if (!layout.visibleFiltersAreReadable()) findings += "Bước 4 $eventsMenu thiếu dropdown hoặc có lỗi dịch"
            events.toggleFilters(filter)
        }
        val addMenus = listOf(
            cameraMenu to (if (vi) ADD_CAMERA_VI else ADD_CAMERA_EN),
            userMenu to (if (vi) ADD_USER_VI else ADD_USER_EN),
        )
        for ((label, add) in addMenus) {
            visit(4, label) {
                if (!layout.visibleFiltersAreReadable()) findings += "Bước 4 $label thiếu dropdown hoặc có lỗi dịch"
                if (layout.waitUntil(TIMEOUT) { layout.hasButton(add) }) {
                    if (!layout.openAndCloseDialog(add, if (vi) CANCEL_VI else CANCEL_EN)) {
                        findings += "Bước 4 $label lỗi hiển thị hoặc đóng hộp thêm mới"
                    }
                } else {
                    findings += "Bước 4 $label thiếu nút $add"
                }
            }
        }
        for (label in labels) {
            visit(5, label) {
                inspectText(5, label)
                if (vi && navBar.sidebarWidth()?.let { kotlin.math.abs(it - SIDEBAR_WIDTH) <= 1 } != true) {
                    findings += "Bước 5 $label sidebar khác 256 px"
                }
            }
        }

        val consoleCount = consoleIssueCount()
        val translationWarnings = missingTranslationWarnings()
        val englishNames = if (vi) {
            switchToEnglish(7)
            navBar.menuNames()
        } else null
        assertAll(
            { assertEquals(0, initialErrors, "Bước 1: Console sạch tại Dashboard") },
            { assertEquals(labels, names, "Bước 2: đúng danh sách 12 mục theo thứ tự") },
            { assertTrue(findings.isEmpty()) { findings.joinToString("\n") } },
            { assertEquals(0, consoleCount, "Bước 6: không có lỗi Console hoặc JavaScript") },
            { assertEquals(0, translationWarnings, "Bước 6: không có cảnh báo thiếu khóa dịch") },
            { if (englishNames != null) assertEquals(NavBarPage.MENU_EN, englishNames, "Bước 7: sidebar trở lại đủ 12 mục EN") },
        )
        if (unchecked.isNotEmpty()) blocked(2, "Chưa rà đủ trang: ${unchecked.joinToString("; ")}")
    }

    /** Thiết bị Edge có dải tab riêng, mở từng tab theo tên trên sheet. Trả số tab đã mở được và đã rà. */
    private fun inspectEdgeTabs(vi: Boolean, inspect: (String) -> Unit): Int {
        val edge = EdgeDevicesPage()
        val shown = edge.tabLabels()
        return EdgeDevicesPage.Tab.entries.count { tab ->
            val label = if (vi) tab.vi else tab.en
            if (label !in shown) return@count false
            edge.select(tab)
            edge.waitForTab(tab, TIMEOUT).also { opened -> if (opened) inspect(label) }
        }
    }

    private fun verifyLoginBrand(step: Int, vi: Boolean) {
        loginIn(step, vi)
        assertEquals(NavBarPage.PRODUCT_NAME, loginPage.headingText(), "Bước $step: tiêu đề trang đăng nhập giữ tên riêng")
        assertTrue(loginPage.hasFooterLine(COPYRIGHT), "Bước $step: chân trang có dòng bản quyền chính xác")
    }

    private fun loginComponents(step: Int, vi: Boolean) = loginPage.languageComponentPositions(
        COPYRIGHT, if (vi) FOOTER_VI else FOOTER_EN,
    ).also { positions ->
        verifyLoginBrand(step, vi)
        assertEquals(if (vi) SUBTITLE_VI else SUBTITLE_EN, loginPage.subtitleText(), "Bước $step: phụ đề đúng ngôn ngữ")
        assertEquals(if (vi) PLACEHOLDERS_VI else PLACEHOLDERS_EN, loginPage.fields().map { it.placeholder },
            "Bước $step: hai placeholder đúng ngôn ngữ")
        assertTrue(positions.all { it != null }, "Bước $step: đủ thành phần đăng nhập đã định vị")
    }

    private fun assertTimestamp(step: Int, lines: List<String>) {
        assertTrue(lines.size == 2 && DAY.matches(lines[0]) && CLOCK.matches(lines[1]),
            "Bước $step: có dd/mm/yyyy ở trên, hh:mm:ss 24 giờ ở dưới")
    }

    private data class ChartValues(val dates: List<String>, val point: String, val percent: String)

    private fun chartValues(step: Int, vi: Boolean, point: String? = null): ChartValues {
        assertTrue(dashboard.waitUntil(TIMEOUT) {
            dashboard.chartDates(Panel.TREND, vi).size == 7 && dashboard.chartDates(Panel.HEALTH, vi).isNotEmpty()
        }, "Bước $step: biểu đồ có mốc ngày trong khoảng 7 ngày")
        val dates = dashboard.chartDates(Panel.TREND, vi)
        assertTrue(dates.all(CHART_DATE::matches), "Bước $step: trục ngày có dạng dd/mm")
        val ticks = dashboard.chartDates(Panel.HEALTH, vi)
        for ((index, day) in ticks.withIndex()) {
            if (point != null && day != point) continue
            val tooltip = dashboard.chartTooltip(Panel.HEALTH, index, languageVi = vi)
            val percent = tooltip.firstOrNull { '%' in it } ?: continue
            val value = percent.substringAfterLast(' ').trim()
            assertTrue(ONE_DECIMAL_PERCENT.matches(value), "Bước $step: tỷ lệ trực tuyến có một số lẻ, dấu chấm")
            return ChartValues(dates, day, value)
        }
        throw AssertionError("Bước $step: thiếu tỷ lệ trực tuyến khi rê chuột vào mốc ${point ?: "có dữ liệu"}")
    }

    private fun validThousands(value: String): Boolean =
        value == "—" || ONE_DECIMAL_PERCENT.matches(value) || GROUPED.matches(value) || SMALL_NUMBER.matches(value)

    companion object {
        private const val WEEK_VI = "7 ngày"
        private const val DESKTOP_WIDTH = 1440
        private const val DESKTOP_HEIGHT = 900
        private const val SIDEBAR_WIDTH = 256.0
        private const val ADD_CAMERA_EN = "Add Camera"
        private const val ADD_CAMERA_VI = "Thêm camera"
        private const val ADD_USER_EN = "Add User"
        private const val ADD_USER_VI = "Thêm người dùng"
        private const val CANCEL_EN = "Cancel"
        private const val CANCEL_VI = "Hủy"
        private const val FACEID_VI = "Kiểm soát cổng FaceID"
        private const val FACEID_VERIFY_TAB_VI = "Xác minh khuôn mặt"
        private const val FACEID_SETUP_VI = "THIẾT LẬP XÁC MINH"
        private val PIPELINE_BUTTONS = listOf("Bật pipeline", "Tắt pipeline")
        private const val NEW_EN = "New"
        private const val NEW_VI = "Mới"
        private const val MOST_RECENT_EN = "Most Recent"
        private const val RESET_VI = "Đặt lại"
        private const val FILTER_EN = "Filter"
        private const val FILTER_VI = "Lọc"
        private const val EVENT_TYPE_COLUMN_VI = "LOẠI SỰ KIỆN"
        private const val ALL_TYPES_VI = "Tất cả loại"
        private const val MIXED_CAMERA = "Cổng Gate 01 test"
        private const val CAMERA_ZONE = "Văn phòng"
        private const val ADMIN_ROLE = "System Admin"
        private const val SUBTITLE_EN = "Biosecurity & Risk Monitoring Platform"
        private const val SUBTITLE_VI = "Nền tảng giám sát an toàn sinh học & rủi ro"
        private val PLACEHOLDERS_EN = listOf("Enter your username", "Enter your password")
        private val PLACEHOLDERS_VI = listOf("Nhập tên đăng nhập", "Nhập mật khẩu")
        private const val USER_TABS = 2
        private const val RATE_POLL_NANOS = 1_000_000_000L
        private const val LOW = "Low"
        private const val LOW_WATCH = 3_000L
        private val SEVERITIES_EN = listOf("Critical", "High", "Medium")
        private val SEVERITIES_VI = listOf("Nghiêm trọng", "Cao", "Trung bình")
        private val STATUSES_VI = setOf(ALL_STATUS_VI, NEW_VI, "Đã giải quyết", "Báo động giả")
        private val DAY = Regex("""(0[1-9]|[12]\d|3[01])/(0[1-9]|1[0-2])/\d{4}""")
        private val CLOCK = Regex("""([01]\d|2[0-3]):[0-5]\d:[0-5]\d""")
        private val CHART_DATE = Regex("""(0[1-9]|[12]\d|3[01])/(0[1-9]|1[0-2])""")
        private val ONE_DECIMAL_PERCENT = Regex("""\d+\.\d%""")
        private val GROUPED = Regex("""[1-9]\d{0,2}(?:,\d{3})+""")
        private val SMALL_NUMBER = Regex("""\d{1,3}""")
        private val COUNT_LINE = Regex("""1[–-]50\s*/\s*(\d[\d,. ]*?)\s*(\p{L}.*)?""")
    }
}
