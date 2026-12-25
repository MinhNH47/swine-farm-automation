package com.nextrobotics.swinefarm.tests.vehicle

import com.nextrobotics.swinefarm.api.spec.EventResponseSpec
import com.nextrobotics.swinefarm.api.spec.VehicleLogSpec
import com.nextrobotics.swinefarm.api.spec.VehicleWhitelistSpec
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.core.utils.TimeText
import com.nextrobotics.swinefarm.pages.common.NavBarPage
import com.nextrobotics.swinefarm.pages.events.EventDetailPage
import com.nextrobotics.swinefarm.pages.vehicle.VehicleAccessPage
import com.nextrobotics.swinefarm.pages.vehicle.VehicleAccessPage.Box
import com.nextrobotics.swinefarm.pages.vehicle.VehicleEventPage
import com.nextrobotics.swinefarm.pages.vehicle.VehicleLogPage
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import java.time.Instant
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/** Lượt xe do dev phát: các trường hợp Decision là Unknown hoặc Denied và event đi kèm. */
@Tag("TCVEH") @Tag("partial")
class VehicleDecisionTest : VehiclePassSupport() {
    private val detail = EventDetailPage()
    private val review = VehicleEventPage()

    @Test
    @Tag("TCVEH_029") @Tag("E2ECase")
    @DisplayName("TCVEH_029 Biển không đọc được: Unknown, event Medium; Operator nhập lý do và biển ở event, nhật ký vẫn Unknown")
    fun TCVEH_029() {
        requireDefaultOperator()
        val area = flowGate()
        val plate = newPlates("60C-9").single()
        val note = "Bien so bi bun che $runId"
        val before = openFlow(area, Role.OPERATOR)
        val pass = pass(area, UNREAD_PLATE, 1, "pass", "Xe biển thật $plate, biển bị che hoặc mờ tới mức không đọc được. Xác nhận lúc phiên đóng",
            boxesUp(before, 1, Box.UNKNOWN), sameVehicle = true)
        val row = topRow(area, pass, 2)
        assertRow(row, 2, mapOf(VehicleLogPage.PLATE to UNREAD_PLATE, VehicleLogPage.DECISION to UNKNOWN))
        assertReason(row, Reason.UNREADABLE, 2)
        val event = EventResponseSpec.id(assertEvent(pass, 3, "Medium")) ?: blocked(4, "event trên API không có mã để mở chi tiết")
        assertTrue(events.viewById(event), "Bước 4: mở được event của lượt trong bảng")
        assertEquals(event, detail.waitForDetail(), "Bước 4: trang chi tiết đúng event")
        assertTrue(detail.waitForContent(OPEN_LIMIT), "Bước 4: chi tiết event hiện")
        assertFalse(listOf("Approve", "Deny").any(review::hasButton), "Bước 4: không có nút Approve, Deny")
        reviewUnreadPlate(note, plate)

        navBar.clickMenu(VehicleAccessPage.TITLE_EN)
        openLog(8)
        val entry = entryOf(area, pass, 8)
        assertTrue(vehicle.waitUntil { accessLog.rows().any { isRowOf(it, pass, entry) } }, "Bước 8: lượt vẫn ở trang đầu nhật ký, PLATE $UNREAD_PLATE")
        val kept = accessLog.rows().filter { it.lines(VehicleLogPage.TIME) == row.lines(VehicleLogPage.TIME) }
        assertEquals(1, kept.size, "Bước 8: vẫn là 1 dòng")
        assertRow(kept.single(), 8, mapOf(VehicleLogPage.PLATE to UNREAD_PLATE, VehicleLogPage.DECISION to UNKNOWN))
        assertTrue(accessLog.rows().none { it.first(VehicleLogPage.PLATE) == plate }, "Bước 8: không tạo lượt mới cho $plate")
        val listed = VehicleLogSpec.entries(assertOk(api(Role.OPERATOR) { log(5, area.areaId) }, 9, "API nhật ký bằng token Operator"))
        val saved = listed.firstOrNull { it.time == entry.time }
        assertNotNull(saved, "Bước 9: lượt có trong response")
        assertAll(
            { assertTrue(saved.plate.equals(UNKNOWN, ignoreCase = true), "Bước 9: biển số trên API là ${saved.plate}") },
            { assertTrue(saved.decision.equals(UNKNOWN, ignoreCase = true), "Bước 9: quyết định trên API là ${saved.decision}") },
            { assertTrue(listed.none { VehicleWhitelistSpec.samePlate(it.plate.orEmpty(), plate) }, "Bước 9: API không có lượt mới của $plate") },
        )
        finishWithBlockers()
    }

    /** Bước 4–7: thiếu nhãn của khối nhập thì ghi blocker, các bước ở nhật ký vẫn chạy. */
    private fun reviewUnreadPlate(note: String, plate: String) {
        val labels = devTexts(REVIEW_LABELS, 4, "nhãn ô lý do, ô biển số và chữ nút lưu ở chi tiết event") ?: return
        if (labels.size != 3) return block("Bước 4 cần $REVIEW_LABELS đủ 3 chữ: ô lý do, ô biển số, nút lưu")
        val (reasonField, plateField, save) = labels
        val card = navBar.accountCard()
        val names = listOfNotNull(card.fullName, credentialsOf(Role.OPERATOR).username)
        val mentioned = names.map(review::countOf)
        assertAll(
            { assertTrue(review.hasField(reasonField), "Bước 4: có ô $reasonField") },
            { assertTrue(review.hasField(plateField), "Bước 4: có ô $plateField") },
            { assertTrue(review.hasButton(save), "Bước 4: có nút $save") },
        )
        review.type(plateField, plate)
        val rejected = writesDuring { review.press(save) }
        assertAll(
            { assertEquals(emptyList<String>(), rejected, "Bước 5: thiếu lý do thì không gửi request lưu") },
            { assertNotNull(review.error(reasonField), "Bước 5: ô $reasonField báo cần nhập") },
        )
        review.type(reasonField, note)
        val from = Instant.now().minusSeconds(CLOCK_DRIFT)
        val sent = writesDuring { review.press(save) }
        assertTrue(sent.isNotEmpty(), "Bước 6: bấm $save gửi request lưu")
        fun answers() = apiCalls().filter { it.method != "GET" }
        assertTrue(review.waitUntil(OPEN_LIMIT) { answers().size >= sent.size }, "Bước 6: request lưu có kết quả")
        assertTrue(answers().all { it.status in 200..299 }, "Bước 6: lưu thành công, không lỗi quyền: ${answers()}")
        assertEquals(null, review.error(reasonField), "Bước 6: ô $reasonField không còn báo lỗi")
        val until = Instant.now().plusSeconds(CLOCK_DRIFT)
        review.reload()
        assertTrue(detail.waitForContent(OPEN_LIMIT), "Bước 7: chi tiết event hiện lại sau F5")
        assertTrue(review.waitUntil { review.keeps(plate) }, "Bước 7: event còn biển số $plate")
        assertAll(
            { assertTrue(review.keeps(note), "Bước 7: event còn lý do đã nhập") },
            { assertTrue(names.map(review::countOf).zip(mentioned).any { (now, old) -> now > old }, "Bước 7: event ghi người nhập") },
            { assertTrue(momentsIn(review.shownText()).any { it in from..until }, "Bước 7: event ghi thời điểm nhập") },
        )
    }

    private fun momentsIn(text: String): List<Instant> = MOMENT.findAll(text).map { found ->
        LocalDateTime.parse(found.destructured.toList().joinToString(" "), MOMENT_FORMAT).atZone(TimeText.VN_ZONE).toInstant()
    }.toList()

    private companion object {
        const val UNKNOWN = "Unknown"
        const val REVIEW_LABELS = "SF_TCVEH_EN_EVENT_REVIEW"
        const val CLOCK_DRIFT = 10L
        val MOMENT = Regex("""(\d{2}/\d{2}/\d{4})\s+(\d{2}:\d{2}:\d{2})""")
        val MOMENT_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm:ss")
    }
}
