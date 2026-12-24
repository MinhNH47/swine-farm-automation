package com.nextrobotics.swinefarm.tests.face

import com.google.gson.JsonObject
import com.nextrobotics.swinefarm.api.client.CameraApiClient
import com.nextrobotics.swinefarm.api.client.EventApiClient
import com.nextrobotics.swinefarm.api.spec.EventResponseSpec
import com.nextrobotics.swinefarm.api.spec.FaceRoiSpec
import com.nextrobotics.swinefarm.api.spec.FaceSpec.ProfileField
import com.nextrobotics.swinefarm.api.spec.FaceSpec.Record
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.utils.TimeText
import com.nextrobotics.swinefarm.pages.common.NavBarPage
import com.nextrobotics.swinefarm.pages.events.EventsPage
import com.nextrobotics.swinefarm.pages.face.FaceAccessPage
import com.nextrobotics.swinefarm.pages.face.FaceAccessPage.Box
import com.nextrobotics.swinefarm.pages.face.FaceAccessPage.Tab
import com.nextrobotics.swinefarm.pages.face.FaceLogPage
import com.nextrobotics.swinefarm.pages.face.FaceVerificationPage
import com.nextrobotics.swinefarm.pages.face.FaceVerificationPage.Panel
import com.nextrobotics.swinefarm.tests.support.near
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull

/** Khung trực tiếp và kết quả nhận diện với người thật trước camera. */
@Tag("TCFACE")
class FacePassTest : FacePassSupport() {
    private val events = EventsPage()

    @Test
    @Tag("TCFACE_009") @Tag("HappyCase")
    @DisplayName("TCFACE_009 Khối kết quả xác minh: video trực tiếp, nhãn, mã camera, hình bầu dục, không vẽ khung quanh mặt")
    fun TCFACE_009() {
        val camera = faceCamera()
        openModule()
        chooseCamera(camera)
        assertTrue(verification.waitForLiveVideo(OPEN_LIMIT), "Bước 1: khung video phát luồng trong 10 giây")
        assertTrue(verification.showsCamera(camera.code), "Bước 1: luồng của camera đã chọn")
        val live = verification.live(camera.code)
        assertNotNull(live, "Bước 2: có khung video")
        val label = live.label
        assertNotNull(label, "Bước 2: có nhãn ${FaceVerificationPage.LIVE_LABEL}")
        assertAll(
            { assertEquals(Panel.RESULTS.en, verification.titleText(Panel.RESULTS), "Bước 2: tiêu đề khối") },
            { assertTrue(live.labelAtTopLeft, "Bước 2: nhãn ở góc trên trái") },
            { assertTrue(live.codeAtBottomLeft, "Bước 2: mã camera ở góc dưới trái") },
            { assertColor("#111827", live.background, "Bước 3: nền ô video") },
            { assertTrue(label.background.isDark && label.background.a in 1..254, "Bước 3: nhãn nền đen mờ") },
            { assertColor(WHITE, label.color, "Bước 3: chữ nhãn") },
        )
        assertGuide(camera, 4)
        assertEquals(0, verification.faceBoxes(), "Bước 5: video không có khung chữ nhật khi chưa có người")
        if (EnvConfig.boolean("SF_TCFACE_PEOPLE_READY", false)) {
            var drawn = 0
            awaitPerson(5, "person-a-in-front", "Người A mặt thật đứng trong hình bầu dục khoảng 10 giây rồi rời đi") { drawn = maxOf(drawn, verification.faceBoxes()) }
            assertEquals(0, drawn, "Bước 5: video không vẽ khung quanh khuôn mặt")
        } else {
            block("Bước 5 cần người A đứng trước camera (SF_TCFACE_PEOPLE_READY=true)")
        }
        block("Bước 5 cần xem tay khi có người trước camera: khung vẽ bằng canvas hoặc có sẵn trong luồng hình không đọc được từ trang")
        finishWithBlockers()
    }

    /** Hình bầu dục viền trắng nội tiếp vùng đặt mặt đã lưu; vùng ghi theo tỉ lệ 0–1 hoặc phần trăm. */
    private fun assertGuide(camera: FaceCamera, step: Int) {
        val guide = verification.guide()
        assertNotNull(guide, "Bước $step: có hình bầu dục trên video")
        assertColor(WHITE, guide.stroke, "Bước $step: viền hình bầu dục")
        val fields = devTexts("SF_TCFACE_ROI_FIELDS", step, "tên trường trái, trên, rộng, cao của vùng đặt mặt") ?: return
        val region = assertOk(CameraApiClient(tokenOf()).use { it.faceRoi(camera.code) }, step, "API vùng đặt mặt")
        val saved = fields.map { FaceRoiSpec.value(region, it) ?: blocked(step, "response vùng đặt mặt không có trường số $it") }
        val scale = when {
            saved.size != 4 || saved.any { it < 0 || it > 100 } -> blocked(step, "vùng đặt mặt không theo tỉ lệ khung hình")
            saved.all { it <= 1 } -> 1.0
            else -> 100.0
        }
        val shown = listOf(guide.x, guide.y, guide.width, guide.height)
        assertTrue(shown.zip(saved).all { (actual, expected) -> near(actual, expected / scale, GUIDE_TOLERANCE) }, "Bước $step: hình bầu dục $shown khớp vùng đã lưu $saved")
    }

    @Test
    @Tag("TCFACE_011") @Tag("AccuracyAcceptanceCase")
    @DisplayName("TCFACE_011 Người có hồ sơ ra Approved, chưa đăng ký và đeo khẩu trang ra Unknown; mỗi người 1 lượt, hiện trong 5 giây")
    fun TCFACE_011() {
        requirePeople()
        requireDedicatedPipeline()
        val personA = requireConfig(PERSON_A)
        requireProfile(personA, "Active")
        val camera = runningCamera()
        val before = boxes(1)
        val screens = listOf(recentScreen(), secondTabLog(camera))
        val document = face.documentIdentity()
        val approved = arrival(2, "person-a", "Người A mặt thật đứng trong hình bầu dục 20 giây rồi rời đi", screens)
        assertSame(listOf(personA, FaceVerificationPage.APPROVED), approved.nameAndResult(), "Bước 2: tên hồ sơ của người A, nhãn Approved")
        val stranger = arrival(3, "person-b", "Người B chưa đăng ký đứng trong hình bầu dục rồi rời đi", screens)
        assertUnknown(stranger, 3)
        val masked = arrival(4, "person-a-masked", "Người A đeo khẩu trang đứng trong hình bầu dục rồi rời đi", screens)
        assertEquals(FaceVerificationPage.UNKNOWN, masked.key.last(), "Bước 4: người A đeo khẩu trang ra Unknown")
        val expected = mapOf(Box.ATTEMPTS to 3, Box.APPROVED to 1, Box.UNKNOWN to 2).mapValues { (box, added) -> before[box]?.plus(added) }
        assertTrue(face.waitUntil(LIVE_LIMIT) { face.boxValues().filterKeys { it in expected } == expected }, "Bước 5: 3 box thành $expected")

        openLog(6)
        val passes = listOf(masked, stranger, approved)
        assertTrue(face.waitUntil { logKeys(3) == passes.map { it.key } }, "Bước 6: 3 dòng đầu khớp 3 lượt (tên, giờ, kết quả)")
        val rows = accessLog.rows().take(3)
        assertAll(
            { assertEquals(RECOGNISED, rows[2].text(FaceLogPage.REASON), "Bước 6: lý do của người A") },
            { assertEquals(NOT_RECOGNISED, rows[1].text(FaceLogPage.REASON), "Bước 6: lý do của người B") },
            { assertDevText("SF_TCFACE_EN_REASON_MASK", listOf(rows[0].text(FaceLogPage.REASON)), 6, "lý do đeo khẩu trang") },
            { assertEquals(FaceLogPage.PHOTO, rows[2].text(FaceLogPage.EVIDENCE), "Bước 6: lượt của người A có ảnh bằng chứng") },
        )
        val total = accessLog.count()?.total
        assertNotNull(total, "Bước 7: chân bảng ghi tổng")
        val attempts = face.boxValues()[Box.ATTEMPTS]
        assertNotNull(attempts, "Bước 7: box Access Attempts Today có số")
        val live = arrival(
            7, "person-a-again", "Người A mặt thật đứng trong hình bầu dục rồi rời đi", listOf(Screen("Access Log") { logKeys() }),
            Live("chân bảng ghi ${total + 1}") { accessLog.count()?.total == total + 1 },
            Live("Access Attempts Today thành ${attempts + 1}") { face.boxValues()[Box.ATTEMPTS] == attempts + 1 },
        )
        assertAll(
            { assertSame(live.key, logKeys(1).single(), "Bước 8: lượt mới ở đầu bảng") },
            { assertSame(listOf(personA, FaceVerificationPage.APPROVED), live.nameAndResult(), "Bước 8: lượt của người A, nhãn Approved") },
            { assertEquals(document, face.documentIdentity(), "Bước 8: trang không tải lại") },
        )
        finishWithBlockers()
    }

    @Test
    @Tag("TCFACE_012") @Tag("AccuracyAcceptanceCase")
    @DisplayName("TCFACE_012 Ảnh in, màn hình điện thoại, hồ sơ hết hạn ra Denied đúng lý do; Denied và Unknown sinh event Medium")
    fun TCFACE_012() {
        requirePeople()
        requireDedicatedPipeline()
        val personC = requireConfig("SF_TCFACE_PERSON_C")
        requireProfile(personC, "Expired")
        val camera = runningCamera()
        val oldEvents = eventsOf(camera, 1).mapNotNull(EventResponseSpec::id).toSet()
        val screens = listOf(recentScreen(), secondTabLog(camera))
        val printed = arrival(2, "printed-photo", "Đưa ảnh in khuôn mặt người A vào hình bầu dục rồi rút ra", screens)
        assertEquals(FaceVerificationPage.DENIED, printed.key.last(), "Bước 2: ảnh in ra Denied")
        val phone = arrival(3, "phone-photo", "Đưa ảnh người A trên màn hình điện thoại vào hình bầu dục rồi rút ra", screens)
        assertEquals(FaceVerificationPage.DENIED, phone.key.last(), "Bước 3: ảnh trên điện thoại ra Denied")
        val expired = arrival(4, "person-c", "Người C có hồ sơ Expired đứng trong hình bầu dục rồi rời đi", screens)
        assertSame(listOf(personC, FaceVerificationPage.DENIED), expired.nameAndResult(), "Bước 4: tên hồ sơ của người C, nhãn Denied")
        val stranger = arrival(5, "person-b", "Người B chưa đăng ký đứng trong hình bầu dục rồi rời đi", screens)
        assertUnknown(stranger, 5)

        openLog(6)
        val passes = listOf(stranger, expired, phone, printed)
        assertTrue(face.waitUntil { logKeys(4) == passes.map { it.key } }, "Bước 6: 4 dòng đầu khớp 4 lượt (tên, giờ, kết quả)")
        val reasons = accessLog.rows().take(4).map { it.text(FaceLogPage.REASON) }
        assertAll(
            { assertEquals(NOT_RECOGNISED, reasons[0], "Bước 6: lý do của người B") },
            { assertEquals(EXPIRED, reasons[1], "Bước 6: lý do của người C") },
            { assertEquals(reasons[2], reasons[3], "Bước 6: ảnh in và màn hình điện thoại cùng lý do") },
            { assertDevText("SF_TCFACE_EN_REASON_SPOOF", listOf(reasons[3]), 6, "lý do mặt giả") },
        )
        assertEvents(camera, oldEvents, passes)
        finishWithBlockers()
    }

    /** 4 event Medium mới của camera ở bảng AI Events và ở API, cùng giờ với 4 lượt. */
    private fun assertEvents(camera: FaceCamera, old: Set<String>, passes: List<Arrival>) {
        fun added() = eventsOf(camera, 8).filterNot { EventResponseSpec.id(it) in old }
        face.waitUntil(OPEN_LIMIT) { added().size >= passes.size }
        val new = added()
        navBar.clickMenu(NavBarPage.EVENTS_MENU_EN)
        assertTrue(events.waitForRows(), "Bước 7: danh sách AI Events hiện")
        val ids = new.mapNotNull(EventResponseSpec::id).toSet()
        val shown = events.rows().filter { it.id in ids }
        val severity = events.columns().indexOfFirst { it.equals("SEVERITY", ignoreCase = true) }
        val times = passes.map { it.key[1] }.sorted()
        assertAll(
            { assertEquals(passes.size, shown.size, "Bước 7: bảng có 4 event mới của camera") },
            { assertTrue(shown.all { it.values.getOrNull(severity) == MEDIUM }, "Bước 7: 4 event mức Medium") },
            { assertTrue(times.all { time -> shown.any { row -> row.values.any { time in it } } }, "Bước 7: event cùng giờ với 4 lượt") },
            { assertEquals(passes.size, new.size, "Bước 8: API có 4 event mới của camera") },
            { assertEquals(setOf<String?>(MEDIUM), new.map(EventResponseSpec::severity).toSet(), "Bước 8: mức event trên API") },
            { assertEquals(times, new.map { event -> EventResponseSpec.time(event)?.let(TimeText::vietnamLines)?.last().orEmpty() }.sorted(), "Bước 8: giờ event trên API") },
        )
    }

    private fun eventsOf(camera: FaceCamera, step: Int): List<JsonObject> =
        rowsOf(EventApiClient(tokenOf()).use { it.list(EVENT_LIMIT) }, step, "API events").filter { EventResponseSpec.camera(it) == camera.code }

    private fun Arrival.nameAndResult(): List<String> = listOf(key.first(), key.last())

    private fun assertUnknown(pass: Arrival, step: Int) {
        assertEquals(FaceVerificationPage.UNKNOWN, pass.key.last(), "Bước $step: nhãn Unknown")
        unknownPerson(step)?.let { assertSame(it, pass.key.first(), "Bước $step: tên hiện cho lượt Unknown") }
    }

    private fun recentScreen() = Screen("Danh sách nhận dạng gần đây") { verification.recentRows().map { it.key } }

    /** Access Log của camera mở ở tab thứ hai trước khi có lượt, để thấy lượt ở cả 2 màn hình cùng lúc. */
    private fun secondTabLog(camera: FaceCamera): Screen {
        val tab = openNewTab()
        switchToTab(0)
        val access = FaceAccessPage(tab)
        val log = FaceLogPage(tab)
        access.navigate(FaceAccessPage.PATH)
        assertTrue(access.waitForTitle(FaceAccessPage.TITLE_EN, OPEN_LIMIT), "Bước 1: trang mở ở tab thứ hai")
        access.openTab(Tab.LOG)
        assertTrue(log.waitForTable(OPEN_LIMIT), "Bước 1: Access Log mở ở tab thứ hai")
        log.search(camera.code)
        access.waitUntil { log.rows().all { it.text(FaceLogPage.CAMERA) == camera.code } }
        return Screen("Access Log") { logKeys(page = log) }
    }

    /** Hồ sơ tên [name] có đúng một và ở trạng thái [status]; chưa có tên trường thì để kết quả nhận diện tự chứng minh. */
    private fun requireProfile(name: String, status: String) {
        val names = profileNames(1) ?: return
        val found = profileRows(1).map { Record(it, names) }.filter { it.text(ProfileField.FULL_NAME) == name }
        if (found.size != 1 || !isStatus(found.single().text(ProfileField.STATUS), status)) blocked(1, "cần đúng một hồ sơ $status của người test đã khai báo")
    }

    private companion object {
        const val RECOGNISED = "Recognised by FaceID"
        const val NOT_RECOGNISED = "Face not recognised"
        const val EXPIRED = "FaceID expired"
        const val MEDIUM = "Medium"
        const val EVENT_LIMIT = 50
        const val GUIDE_TOLERANCE = 0.03
    }
}
