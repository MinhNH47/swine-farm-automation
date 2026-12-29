package com.nextrobotics.swinefarm.tests.face

import com.nextrobotics.swinefarm.api.spec.EventResponseSpec
import com.nextrobotics.swinefarm.api.spec.FaceSpec.ProfileField
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.pages.common.NavBarPage
import com.nextrobotics.swinefarm.pages.face.FaceAccessPage.Box
import com.nextrobotics.swinefarm.pages.face.FaceLogPage
import com.nextrobotics.swinefarm.pages.face.FaceVerificationPage
import com.nextrobotics.swinefarm.pages.face.FaceVerificationPage.Panel
import com.nextrobotics.swinefarm.pages.face.Zone
import com.nextrobotics.swinefarm.tests.support.FaceZones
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

    @Test
    @Tag("TCFACE_009") @Tag("HappyCase")
    @DisplayName("TCFACE_009 Khối kết quả xác minh: video trực tiếp, nhãn, mã camera, hình bầu dục, không vẽ khung quanh mặt")
    fun TCFACE_009() {
        val camera = faceCamera()
        val zone = FaceZones.readIfSaved(camera.code, tokenOf(), 1)
        if (zone == null || zone.isFullFrame) blocked(1, "camera cần đã lưu vùng đặt mặt, đang chưa có vùng riêng")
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
        assertGuide(zone, 4)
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

    /** Hình bầu dục viền trắng nội tiếp vùng đặt mặt đã lưu [zone]. */
    private fun assertGuide(zone: Zone, step: Int) {
        val guide = verification.guide()
        assertNotNull(guide, "Bước $step: có hình bầu dục trên video")
        assertColor(WHITE, guide.stroke, "Bước $step: viền hình bầu dục")
        val shown = listOf(guide.x, guide.y, guide.width, guide.height).map { it * 100 }
        assertTrue(shown.zip(zone.values).all { (actual, expected) -> near(actual, expected, GUIDE_TOLERANCE) }, "Bước $step: hình bầu dục $shown khớp vùng đã lưu $zone")
    }

    @Test
    @Tag("TCFACE_011") @Tag("AccuracyAcceptanceCase")
    @DisplayName("TCFACE_011 Xác minh kết quả nhận diện với người thật: hồ sơ Active ra Approved; người chưa đăng ký, thấy rõ mặt ra Denied; người đeo khẩu trang ra Unknown; mỗi người đứng trước camera chỉ ghi 1 lượt; dòng mới tự hiện trong tối đa 5 giây ở danh sách nhận dạng gần đây và ở Access Log đang mở, box tự tăng.")
    fun TCFACE_011() {
        requirePeople()
        requireDedicatedPipeline()
        val personA = requireConfig(PERSON_A)
        requireActiveProfile(personA)
        val camera = faceCamera(running = true)
        openModule()
        chooseCamera(camera)
        val before = boxes(1)
        val screens = listOf(recentScreen(), secondTabLog(camera))
        val document = face.documentIdentity()
        val approved = arrival(2, "person-a", "Người A mặt thật đứng trong hình bầu dục 20 giây rồi rời đi", screens, within = LIVE_LIMIT)
        assertPersonPass(approved, personA, FaceVerificationPage.APPROVED, 2)
        val stranger = arrival(3, "person-b", "Người B chưa đăng ký đứng trong hình bầu dục rồi rời đi", screens, within = LIVE_LIMIT)
        assertNobodyPass(stranger, FaceVerificationPage.DENIED, 3)
        val masked = arrival(4, "person-a-masked", "Người A đeo khẩu trang đứng trong hình bầu dục rồi rời đi", screens, within = LIVE_LIMIT)
        assertEquals(FaceVerificationPage.UNKNOWN, masked.key.last(), "Bước 4: người A đeo khẩu trang ra Unknown")
        val expected = mapOf(Box.ATTEMPTS to 3, Box.APPROVED to 1, Box.DENIED to 1, Box.UNKNOWN to 1).mapValues { (box, added) -> before[box]?.plus(added) }
        assertTrue(face.waitUntil(LIVE_LIMIT) { face.boxValues().filterKeys { it in expected } == expected }, "Bước 5: 4 box thành $expected")

        openLog(6)
        val passes = listOf(masked, stranger, approved)
        assertTrue(face.waitUntil { logRows(camera, 3).map(::passKey) == passes.map { it.key } }, "Bước 6: 3 dòng mới nhất khớp 3 lượt (tên, giờ, kết quả)")
        val rows = logRows(camera, 3)
        assertAll(
            { assertEquals(RECOGNISED, rows[2].text(FaceLogPage.REASON), "Bước 6: lý do của người A") },
            { assertDevText(UNREGISTERED_KEY, listOf(rows[1].text(FaceLogPage.REASON)), 6, "lý do người chưa đăng ký") },
            { assertDevText("SF_TCFACE_EN_REASON_UNKNOWN", listOf(rows[0].text(FaceLogPage.REASON)), 6, "lý do Unknown") },
            { assertEquals(FaceLogPage.PHOTO, rows[2].text(FaceLogPage.EVIDENCE), "Bước 6: lượt của người A có ảnh bằng chứng") },
        )
        val total = accessLog.count()?.total
        assertNotNull(total, "Bước 7: chân bảng ghi tổng")
        val attempts = face.boxValues()[Box.ATTEMPTS]
        assertNotNull(attempts, "Bước 7: box Access Attempts Today có số")
        val live = arrival(
            7, "person-a-again", "Người A mặt thật đứng trong hình bầu dục rồi rời đi", listOf(logScreen(camera)),
            Live("chân bảng ghi ${total + 1}", LIVE_LIMIT) { accessLog.count()?.total == total + 1 },
            Live("Access Attempts Today thành ${attempts + 1}", LIVE_LIMIT) { face.boxValues()[Box.ATTEMPTS] == attempts + 1 },
            within = LIVE_LIMIT,
        )
        assertPersonPass(live, personA, FaceVerificationPage.APPROVED, 8)
        assertAll(
            { assertSame(live.key, accessLog.firstRow()?.let(::passKey), "Bước 8: lượt mới ở đầu bảng") },
            { assertEquals(document, face.documentIdentity(), "Bước 8: trang không tải lại") },
        )
        finishWithBlockers()
    }

    @Test
    @Tag("TCFACE_012") @Tag("AccuracyAcceptanceCase")
    @DisplayName("TCFACE_012 Xác minh mức event theo kết quả ở cổng: người đeo khẩu trang ra Unknown và sinh event Medium; hồ sơ hết hạn và người chưa đăng ký ra Denied và sinh event Critical; cả 3 lượt đều có ảnh bằng chứng.")
    fun TCFACE_012() {
        requirePeople()
        requireDedicatedPipeline()
        requireActiveProfile(requireConfig(PERSON_A))
        val personC = requireConfig(PERSON_C)
        requireProfile(personC, "đã qua Access Valid To") { dateOf(it.text(ProfileField.VALID_TO))?.isBefore(today) == true }
        val camera = faceCamera(running = true)
        openModule()
        chooseCamera(camera)
        val oldEvents = eventIds(camera, 1)
        val screens = listOf(recentScreen())
        val masked = arrival(2, "person-a-masked", "Người A đeo khẩu trang đứng trong hình bầu dục rồi rời đi", screens)
        assertEquals(FaceVerificationPage.UNKNOWN, masked.key.last(), "Bước 2: người A đeo khẩu trang ra Unknown")
        val expired = arrival(3, "person-c", "Người C có hồ sơ hết hạn đứng trong hình bầu dục rồi rời đi", screens)
        assertPersonPass(expired, personC, FaceVerificationPage.DENIED, 3)
        val stranger = arrival(4, "person-b", "Người B chưa đăng ký đứng trong hình bầu dục rồi rời đi", screens)
        assertNobodyPass(stranger, FaceVerificationPage.DENIED, 4)

        openLog(5)
        val passes = listOf(stranger, expired, masked)
        assertTrue(face.waitUntil { logRows(camera, 3).map(::passKey) == passes.map { it.key } }, "Bước 5: 3 dòng mới nhất khớp 3 lượt (tên, giờ, kết quả)")
        val rows = logRows(camera, 3)
        val reasons = rows.map { it.text(FaceLogPage.REASON) }
        assertAll(
            { assertEquals(MASKED, reasons[2], "Bước 5: lý do của người A") },
            { assertEquals(EXPIRED, reasons[1], "Bước 5: lý do của người C") },
            { assertDevText(UNREGISTERED_KEY, listOf(reasons[0]), 5, "lý do người chưa đăng ký") },
            { assertEquals(List(3) { FaceLogPage.PHOTO }, rows.map { it.text(FaceLogPage.EVIDENCE) }, "Bước 5: cả 3 dòng có ảnh bằng chứng") },
        )
        assertEvents(camera, oldEvents, mapOf(masked to MEDIUM, expired to CRITICAL, stranger to CRITICAL))
        finishWithBlockers()
    }

    /** Mỗi lượt có đúng một event mới của camera, cùng giờ, đúng mức ở bảng AI Events và ở API. */
    private fun assertEvents(camera: FaceCamera, old: Set<String>, severities: Map<Arrival, String>) {
        fun added() = eventsOf(camera, 7).filterNot { EventResponseSpec.id(it) in old }
        face.waitUntil(OPEN_LIMIT) { added().size >= severities.size }
        val new = added()
        val expected = severities.map { (pass, severity) -> pass.key[1] to severity }.sortedBy { it.first }
        navBar.clickMenu(NavBarPage.EVENTS_MENU_EN)
        assertTrue(events.waitForRows(), "Bước 6: danh sách AI Events hiện")
        val ids = new.mapNotNull(EventResponseSpec::id).toSet()
        val shown = events.rows().filter { it.id in ids }
        val severity = severityColumn()
        assertAll(
            { assertEquals(expected.size, shown.size, "Bước 6: bảng có 3 event mới của camera") },
            { expected.forEach { (clock, level) ->
                assertEquals(listOf<String?>(level), shown.filter { row -> row.values.any { clock in it } }.map { it.values.getOrNull(severity) }, "Bước 6: event lúc $clock")
            } },
            { assertEquals(expected, new.map { eventClock(it) to EventResponseSpec.severity(it) }.sortedBy { it.first }, "Bước 7: giờ, mức của event mới trên API") },
        )
    }

    private companion object {
        /** Sai số vị trí hình bầu dục, tính theo % khung hình. */
        const val GUIDE_TOLERANCE = 3.0
    }
}
