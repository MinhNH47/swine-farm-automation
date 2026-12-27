package com.nextrobotics.swinefarm.tests.face

import com.nextrobotics.swinefarm.api.client.CameraApiClient
import com.nextrobotics.swinefarm.api.spec.CameraListSpec
import com.nextrobotics.swinefarm.api.spec.FaceSpec.LogField
import com.nextrobotics.swinefarm.api.spec.ResponseSpec
import com.nextrobotics.swinefarm.pages.common.DashboardPage
import com.nextrobotics.swinefarm.pages.common.NavBarPage
import com.nextrobotics.swinefarm.pages.face.FaceAccessPage
import com.nextrobotics.swinefarm.pages.face.FaceAccessPage.Box
import com.nextrobotics.swinefarm.pages.face.FaceAccessPage.Tab
import com.nextrobotics.swinefarm.pages.face.FaceLogPage
import com.nextrobotics.swinefarm.pages.face.FaceVerificationPage
import com.nextrobotics.swinefarm.pages.face.FaceVerificationPage.Button
import com.nextrobotics.swinefarm.pages.face.FaceVerificationPage.Panel
import com.nextrobotics.swinefarm.pages.face.FaceVerificationPage.Select
import com.nextrobotics.swinefarm.tests.support.leftOf
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import org.junit.jupiter.api.function.Executable

/** Đầu trang, hàng box, khối thiết lập xác minh và trạng thái nút khi pipeline chưa chạy. */
@Tag("TCFACE")
class FaceVerificationTest : FaceTestSupport() {

    @Test
    @Tag("TCFACE_001") @Tag("HappyCase")
    @DisplayName("TCFACE_001 Bố cục EN: tiêu đề, 6 box, 3 tab với Face Verification mặc định, không có ô Farm")
    fun TCFACE_001() {
        openModule()
        assertTrue(navBar.waitUntil { NavBarPage.FACEID_MENU_EN in navBar.activeMenuNames() }, "Bước 1: mục sidebar có nền xanh")
        val icon = face.titleIcon()
        assertNotNull(icon, "Bước 2: có icon vân tay")
        assertAll(
            { assertColor(BLUE, icon.color, "Bước 2: icon vân tay") },
            { assertTrue(icon.beforeTitle, "Bước 2: icon trước tiêu đề") },
            { assertEquals(FaceAccessPage.TITLE_EN, face.title(), "Bước 2: tiêu đề") },
            { assertEquals(FaceAccessPage.SUBTITLE_EN, face.subtitle(), "Bước 2: phụ đề") },
            { assertColor(PLAIN_TEXT, face.subtitleColor(), "Bước 2: phụ đề") },
        )
        val shown = boxes(3)
        val states = Box.entries.associateWith { face.box(it) }
        assertAll(states.map { (box, state) -> Executable {
            assertNotNull(state, "Bước 3: có box ${box.label}")
            assertTrue(state.iconOnTop, "Bước 3: icon nằm trên nhãn ${box.label}")
        } })
        assertTrue(states.values.zipWithNext().all { (left, right) -> leftOf(left?.position, right?.position) }, "Bước 3: 6 box đúng thứ tự từ trái sang phải")
        val tabs = face.tabs()
        assertAll(
            { assertEquals(Tab.entries.map { it.en }, tabs.map { it.text }, "Bước 4: 3 tab theo thứ tự") },
            { assertColor(BLUE, tabs.first().color, "Bước 4: chữ tab đang chọn") },
            { assertColor(BLUE, tabs.first().underline, "Bước 4: gạch dưới tab đang chọn") },
            { tabs.drop(1).forEach { assertColor(PLAIN_TEXT, it.color, "Bước 4: chữ tab ${it.text}") } },
        )
        assertFalse(FARM.containsMatchIn(face.shownText()), "Bước 5: trang không có chữ Farm")
        assertSummary(shown, 6)
        finishWithBlockers()
    }

    /** Số trong response summary bằng 6 box, theo tên trường dev cung cấp. */
    private fun assertSummary(shown: Map<Box, Int?>, step: Int) {
        val summary = assertOk(api { summary() }, step, "API summary")
        val fields = devTexts("SF_TCFACE_SUMMARY_FIELDS", step, "tên trường của 6 box theo thứ tự trên trang") ?: return
        if (fields.size != Box.entries.size) blocked(step, "SF_TCFACE_SUMMARY_FIELDS cần ${Box.entries.size} tên trường")
        val reported = Box.entries.zip(fields).associate { (box, field) -> box to ResponseSpec.integerField(summary.json, field) }
        assertEquals(shown, reported, "Bước $step: số trên trang bằng response summary")
    }

    @Test
    @Tag("TCFACE_002") @Tag("HappyCase")
    @DisplayName("TCFACE_002 Màu số, icon, nền icon và nhãn của 6 box, giống nhau ở cả 3 tab")
    fun TCFACE_002() {
        openModule()
        val values = boxes(1)
        assertBoxColors(2, 3, 4)
        listOf(Tab.LOG to 5, Tab.REGISTRATION to 6).forEach { (tab, step) ->
            face.openTab(tab)
            assertTrue(face.waitUntil { face.tabs().any { it.text == tab.en && it.color.matches(BLUE) } }, "Bước $step: tab ${tab.en} đang chọn")
            assertAll(
                { assertEquals(FaceAccessPage.TITLE_EN, face.title(), "Bước $step: tiêu đề giữ nguyên") },
                { assertEquals(FaceAccessPage.SUBTITLE_EN, face.subtitle(), "Bước $step: phụ đề giữ nguyên") },
                { assertEquals(values, boxes(step), "Bước $step: số của 6 box giữ nguyên") },
                { assertBoxColors(step, step, step) },
            )
        }
    }

    private fun assertBoxColors(numberStep: Int, backgroundStep: Int, labelStep: Int) = assertAll(Box.entries.flatMap { box ->
        val state = face.box(box)
        listOf(
            Executable { assertColor(box.color, state?.color, "Bước $numberStep: số ${box.label}") },
            Executable { assertColor(box.color, state?.iconColor, "Bước $numberStep: icon ${box.label}") },
            Executable { assertColor(box.iconBackground, state?.iconBackground, "Bước $backgroundStep: nền icon ${box.label}") },
            Executable { assertColor(PLAIN_TEXT, state?.labelColor, "Bước $labelStep: nhãn ${box.label}") },
        )
    })

    @Test
    @Tag("TCFACE_003") @Tag("AccuracyAcceptanceCase")
    @DisplayName("TCFACE_003 Cách đếm 6 box: tổng lượt hôm nay, hồ sơ mọi trạng thái, cổng có camera FaceID Online")
    fun TCFACE_003() {
        openModule()
        val shown = boxes(1)
        assertEquals(
            shown[Box.ATTEMPTS], listOf(Box.APPROVED, Box.DENIED, Box.UNKNOWN).sumOf { shown[it] ?: 0 },
            "Bước 2: Access Attempts Today bằng tổng 3 kết quả",
        )
        assertSummary(shown, 3)
        assertTodayCounts(shown)
        assertEquals(shown[Box.REGISTERED], profileRows(5).size, "Bước 5: Registered Users bằng tổng hồ sơ mọi trạng thái")
        val online = faceCameras(6).filter(::isOnline)
        if (online.any { it.zone == null }) blocked(6, "có camera FaceID không trả khu vực")
        assertEquals(shown[Box.GATES], online.map { it.zone }.toSet().size, "Bước 6: Active Gates bằng số cổng có camera Online")
        assertTodayRows(7)
        finishWithBlockers()
    }

    /** Đếm từ dòng mới nhất tới dòng đầu tiên của ngày trước, vì bảng không lọc theo ngày. */
    private fun assertTodayRows(step: Int) {
        settleLog { face.openTab(Tab.LOG) }
        assertTrue(accessLog.waitForTable(OPEN_LIMIT), "Bước $step: tab Access Log hiện bảng")
        assertTrue(accessLog.rows().all { FaceLogPage.moment(it) != null }, "Bước $step: cột TIME ghi ngày dd/mm/yyyy và giờ hh:mm:ss")
        val attempts = face.boxValues()[Box.ATTEMPTS]
        val reading = logWalk().find { FaceLogPage.moment(it)?.toLocalDate() != today }
        if (!reading.complete) blocked(step, "mới đọc được ${reading.before}/${reading.total ?: "?"} dòng nhật ký, chưa đếm đủ lượt hôm nay")
        if (face.boxValues()[Box.ATTEMPTS] != attempts) blocked(step, "có lượt mới trong lúc đếm, cần chạy lại khi không có người qua cổng")
        assertEquals(attempts, reading.before, "Bước $step: số lượt hôm nay ở bảng bằng box Access Attempts Today")
    }

    private fun assertTodayCounts(shown: Map<Box, Int?>) {
        val entries = logEntries(api { accessLog(LOG_LIMIT) }, 4) ?: return
        val todays = entries.filter { it.day(LogField.TIME) == today }
        if (todays.size == LOG_LIMIT) return block("Bước 4 cần ít hơn $LOG_LIMIT lượt trong ngày để đếm đủ bằng request của Testcases")
        fun count(status: String) = todays.count { isStatus(it.text(LogField.STATUS), status) }
        assertAll(
            { assertEquals(shown[Box.ATTEMPTS], todays.size, "Bước 4: số lượt hôm nay") },
            { assertEquals(shown[Box.APPROVED], count(FaceVerificationPage.APPROVED), "Bước 4: số lượt Approved") },
            { assertEquals(shown[Box.DENIED], count(FaceVerificationPage.DENIED), "Bước 4: số lượt Denied") },
            { assertEquals(shown[Box.UNKNOWN], count(FaceVerificationPage.UNKNOWN), "Bước 4: số lượt Unknown") },
        )
        if (entries.none { it.day(LogField.TIME) != today }) block("Bước 4 cần có lượt của ngày trước để thấy lượt đó không được tính")
    }

    @Test
    @Tag("TCFACE_004") @Tag("HappyCase")
    @DisplayName("TCFACE_004 Khối thiết lập: 4 chip hướng dẫn đúng chữ, màu; bấm không có tác dụng; 1024 px xuống 2 hàng")
    fun TCFACE_004() {
        openModule()
        assertTrue(verification.waitForSetup(OPEN_LIMIT), "Bước 1: tab Face Verification đang mở")
        val chips = verification.chips(FaceVerificationPage.CHIPS)
        assertEquals(Panel.SETUP.en, verification.titleText(Panel.SETUP), "Bước 2: tiêu đề khối")
        assertChips(verification, FaceVerificationPage.CHIPS, 2)
        assertAll(chips.map { chip -> Executable { assertPaint(STEP_CHIP, chip.paint, "Bước 3: chip ${chip.text}") } })
        waitForQuietNetwork(face)
        val before = verification.setupLines()
        clearNetwork()
        FaceVerificationPage.CHIPS.forEach(verification::pressChip)
        assertEquals(emptyList<String>(), apiCallsWithin().map { "${it.method} ${it.path}" }, "Bước 4: bấm chip không gọi API")
        assertAll(
            { assertEquals(before, verification.setupLines(), "Bước 4: khối thiết lập giữ nguyên") },
            { assertEquals(FaceAccessPage.PATH, face.currentPath(), "Bước 4: trang giữ nguyên") },
            { assertFalse(dialog.isOpen(), "Bước 4: không mở hộp nào") },
        )
        face.setViewport(1024, 900)
        fun rows() = verification.chipBoxes(FaceVerificationPage.CHIPS).map { it?.y }.distinct()
        face.waitUntil { rows().size == 2 }
        val panel = verification.panelBox(Panel.SETUP)
        assertNotNull(panel, "Bước 5: khối thiết lập hiện")
        assertAll(
            { assertEquals(2, rows().size, "Bước 5: chip xuống 2 hàng") },
            { assertTrue(verification.chipBoxes(FaceVerificationPage.CHIPS).all { it != null && it.x >= panel.x && it.x + it.width <= panel.x + panel.width }, "Bước 5: chip không tràn khối") },
            { assertEquals(emptyList<String>(), verification.clippedSetupTexts().filter { it in FaceVerificationPage.CHIPS }, "Bước 5: chữ chip không bị cắt") },
        )
    }

    @Test
    @Tag("TCFACE_005") @Tag("HappyCase")
    @DisplayName("TCFACE_005 Camera chỉ liệt kê camera FaceID Online của khu vực; đổi Zone thì bỏ chọn camera")
    fun TCFACE_005() {
        val camera = faceCamera()
        openModule()
        assertTrue(verification.waitForSetup(OPEN_LIMIT), "Bước 1: khối thiết lập hiện")
        assertTrue(leftOf(verification.selectBox(Select.ZONE), verification.selectBox(Select.CAMERA)), "Bước 1: Zone, Camera cạnh nhau")
        val cameras = faceCameras(2)
        assertTrue(cameras.isNotEmpty() && cameras.all { it.status != null }, "Bước 2: mọi camera FaceID có trạng thái")
        val allCameras = CameraListSpec.completeManagementList(assertOk(CameraApiClient(tokenOf()).use { it.list() }, 3, "API mọi camera"))
            ?: blocked(3, "API camera chưa trả đủ danh sách để biết các khu vực của trại")
        val farmZones = allCameras.mapNotNull { it.zone }.toSet()
        assertTrue(face.waitUntil { verification.options(Select.ZONE).isNotEmpty() }, "Bước 3: Zone có lựa chọn")
        val zones = verification.options(Select.ZONE)
        assertEquals(emptySet<String>(), farmZones - zones.toSet(), "Bước 3: khu vực của trại còn thiếu trong Zone")
        verification.choose(Select.ZONE, camera.zone)
        val expected = cameras.filter { it.zone == camera.zone && isOnline(it) }.map { "${it.name} (${it.identity})" }.toSet()
        face.waitUntil { verification.options(Select.CAMERA).toSet() == expected }
        assertAll(
            { assertEquals(expected, verification.options(Select.CAMERA).toSet(), "Bước 4: chỉ có camera FaceID Online của khu vực") },
            { assertTrue(camera.option in verification.options(Select.CAMERA), "Bước 4: có camera của fixture") },
        )
        if (cameras.none { it.zone == camera.zone && !isOnline(it) }) block("Bước 4 cần khu vực có thêm camera FaceID Offline để thấy camera đó bị loại")
        verification.choose(Select.CAMERA, camera.option)
        assertEquals(camera.option, verification.selected(Select.CAMERA), "Bước 5: ô Camera hiện camera đã chọn")
        assertTrue(verification.waitForLiveVideo(OPEN_LIMIT), "Bước 5: khung trực tiếp phát video")
        assertTrue(verification.showsCamera(camera.code), "Bước 5: khung trực tiếp ghi mã camera đã chọn")
        val other = zones.firstOrNull { it != camera.zone } ?: blocked(6, "cần ít nhất 2 khu vực")
        verification.choose(Select.ZONE, other)
        assertTrue(face.waitUntil { verification.selected(Select.CAMERA) == FaceVerificationPage.NO_CAMERA }, "Bước 6: Camera về chưa chọn")
        assertNotUsable(Button.START, 6)
        assertEquals(listOf("Zone", "Camera"), verification.setupFieldLabels(), "Bước 7: chỉ có Zone, Camera, không có Gate, Farm")
        finishWithBlockers()
    }

    @Test
    @Tag("TCFACE_006") @Tag("HappyCase")
    @DisplayName("TCFACE_006 Nhớ Zone, Camera khi chuyển trang, F5, đăng xuất rồi đăng nhập lại")
    fun TCFACE_006() {
        val camera = faceCamera()
        openModule()
        chooseCamera(camera)
        assertChosen(camera, 1)
        navBar.clickMenu(NavBarPage.MENU_EN.first())
        assertTrue(face.waitForPath(DashboardPage.PATH), "Bước 2: Dashboard mở")
        navBar.clickMenu(NavBarPage.FACEID_MENU_EN)
        assertChosen(camera, 2)
        face.reload()
        assertChosen(camera, 3)
        navBar.logout()
        loginAs()
        assertEquals(DashboardPage.PATH, face.currentPath(), "Bước 4: Dashboard mở sau khi đăng nhập lại")
        navBar.clickMenu(NavBarPage.FACEID_MENU_EN)
        assertChosen(camera, 5)
    }

    private fun assertChosen(camera: FaceCamera, step: Int) {
        assertTrue(verification.waitForSetup(OPEN_LIMIT), "Bước $step: khối thiết lập hiện")
        face.waitUntil { verification.selected(Select.CAMERA) == camera.option }
        assertEquals(
            listOf(camera.zone, camera.option), listOf(verification.selected(Select.ZONE), verification.selected(Select.CAMERA)),
            "Bước $step: Zone, Camera đã chọn",
        )
    }

    @Test
    @Tag("TCFACE_007") @Tag("HappyCase")
    @DisplayName("TCFACE_007 Nút Start, Stop khi pipeline chưa chạy: trước và sau khi chọn camera")
    fun TCFACE_007() {
        val camera = faceCamera()
        openModule()
        assertTrue(verification.waitForSetup(OPEN_LIMIT), "Bước 1: tab Face Verification mở")
        if (verification.selected(Select.CAMERA) != FaceVerificationPage.NO_CAMERA) verification.clearCamera()
        assertEquals(FaceVerificationPage.NO_CAMERA, verification.selected(Select.CAMERA), "Bước 1: chưa chọn camera")
        assertNotUsable(Button.START, 2)
        assertNotUsable(Button.STOP, 2)
        chooseCamera(camera, 3)
        assertTrue(face.waitUntil { verification.button(Button.START)?.enabled == true }, "Bước 3: Start Pipeline bấm được")
        assertAll(
            { assertTrue(verification.hasIcon(Button.START), "Bước 3: Start có icon tam giác") },
            { assertTrue(verification.hasIcon(Button.STOP), "Bước 3: Stop có icon vuông") },
            { assertNotUsable(Button.STOP, 3) },
            { assertColor(BLUE, verification.button(Button.START)?.paint?.background, "Bước 4: nền Start Pipeline") },
            { assertColor(PLAIN_TEXT, verification.button(Button.STOP)?.paint?.background, "Bước 4: nền Stop Pipeline") },
        )
        assertFalse(isRunning(camera, 5), "Bước 5: API báo pipeline chưa chạy")
    }
}
