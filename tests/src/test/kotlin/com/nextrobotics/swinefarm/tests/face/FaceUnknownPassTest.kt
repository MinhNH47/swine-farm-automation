package com.nextrobotics.swinefarm.tests.face

import com.google.gson.JsonElement
import com.nextrobotics.swinefarm.api.client.EventApiClient
import com.nextrobotics.swinefarm.api.spec.EventResponseSpec
import com.nextrobotics.swinefarm.api.spec.FaceSpec.LogField
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.core.utils.TimeText
import com.nextrobotics.swinefarm.pages.common.NavBarPage
import com.nextrobotics.swinefarm.pages.events.EventDetailPage
import com.nextrobotics.swinefarm.pages.events.EventsPage
import com.nextrobotics.swinefarm.pages.face.FaceAccessPage
import com.nextrobotics.swinefarm.pages.face.FaceLogPage
import com.nextrobotics.swinefarm.pages.face.FaceVerificationPage
import com.nextrobotics.swinefarm.pages.face.GateDecisionPage
import com.nextrobotics.swinefarm.pages.face.GateDecisionPage.Choice
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import java.time.Instant

/** Lượt Unknown tại cổng do bảo vệ (Operator) xử lý ở chi tiết event. Lựa chọn đã lưu ở event không hoàn tác được. */
@Tag("TCFACE")
class FaceUnknownPassTest : FacePassSupport() {

    /** Các màn hình ở cửa sổ của Operator, Local Storage tách riêng với phiên chính. */
    private inner class Guard {
        private val tab = newSecondSession(Role.OPERATOR)
        val menu = NavBarPage(tab)
        val events = EventsPage(tab)
        val detail = EventDetailPage(tab)
        val decision = GateDecisionPage(tab)
        val access = FaceAccessPage(tab)
        val log = FaceLogPage(tab)
    }

    @Test
    @Tag("TCFACE_019") @Tag("E2ECase")
    @DisplayName("TCFACE_019 Operator ghi lý do rồi chọn Approve hoặc Deny ở event của lượt Unknown; Access Log giữ nguyên kết quả của AI")
    fun TCFACE_019() {
        requirePeople()
        requireDedicatedPipeline()
        requireDefaultOperator()
        val personA = requireConfig(PERSON_A)
        requireActiveProfile(personA)
        val camera = runningCamera()
        val guard = Guard()
        val reason = "Đeo khẩu trang, đã kiểm tra thẻ $code"

        val (first, firstEvent) = maskedPass(camera, 1)
        openEvent(guard, firstEvent, 2)
        assertTrue(guard.decision.waitForPhoto(), "Bước 1: event của lượt có ảnh")
        assertReasonRequired(guard, firstEvent, 2)
        decide(guard, firstEvent, Choice.APPROVE, reason, 3)

        val approved = arrival(4, "person-a", "Người A bỏ khẩu trang, đứng lại trong hình bầu dục rồi rời đi", listOf(recentScreen()))
        assertPersonPass(approved, personA, FaceVerificationPage.APPROVED, 4)

        val (second, secondEvent) = maskedPass(camera, 5)
        openEvent(guard, secondEvent, 5)
        decide(guard, secondEvent, Choice.DENY, reason, 5)

        val passes = listOf(second, approved, first).map { it.key }
        guard.menu.clickMenu(NavBarPage.FACEID_MENU_EN)
        assertTrue(guard.access.waitForTitle(FaceAccessPage.TITLE_EN, OPEN_LIMIT), "Bước 6: trang FaceID mở ở cửa sổ Operator")
        openLog(6, guard.log, guard.access)
        assertTrue(guard.log.waitUntil { logRows(camera, 3, guard.log).map(::passKey) == passes }, "Bước 6: 3 lượt mới nhất giữ nguyên kết quả của AI (không in dữ liệu)")
        logEntries(api(Role.OPERATOR) { accessLog(LOG_LIMIT) }, 7)?.let { entries ->
            val shown = entries.filter { it.text(LogField.CAMERA) == camera.code }.take(3)
                .map { listOf(it.time(LogField.TIME)?.let(TimeText::vietnamLines)?.last(), it.text(LogField.STATUS)?.lowercase()) }
            assertEquals(passes.map { (_, clock, result) -> listOf(clock, result.lowercase()) }, shown, "Bước 7: giờ, trạng thái 3 lượt trên API")
        }
        finishWithBlockers()
    }

    /** Người A đeo khẩu trang: 1 lượt Unknown và 1 event Medium mới cùng giờ; trả về lượt và id event. */
    private fun maskedPass(camera: FaceCamera, step: Int): Pair<Arrival, String> {
        val old = eventsOf(camera, step).mapNotNull(EventResponseSpec::id).toSet()
        val pass = arrival(step, "person-a-masked-$step", "Người A đeo khẩu trang đứng trong hình bầu dục rồi rời đi", listOf(recentScreen()))
        assertEquals(FaceVerificationPage.UNKNOWN, pass.key.last(), "Bước $step: người A đeo khẩu trang ra Unknown")
        fun added() = eventsOf(camera, step).filter { EventResponseSpec.id(it) !in old && eventClock(it) == pass.key[1] }
        face.waitUntil(OPEN_LIMIT) { added().isNotEmpty() }
        val event = added().singleOrNull()
        assertNotNull(event, "Bước $step: có đúng một event mới cùng giờ với lượt Unknown")
        assertEquals(MEDIUM, EventResponseSpec.severity(event), "Bước $step: mức event của lượt Unknown")
        return pass to (EventResponseSpec.id(event) ?: blocked(step, "API events không trả id"))
    }

    private fun openEvent(guard: Guard, id: String, step: Int) {
        guard.menu.clickMenu(NavBarPage.EVENTS_MENU_EN)
        assertTrue(guard.events.waitForRows(), "Bước $step: AI Events mở ở cửa sổ Operator")
        assertTrue(guard.events.waitUntil { guard.events.hasEventId(id) } && guard.events.clickViewById(id), "Bước $step: bảng có event của lượt, bấm được icon mắt")
        assertEquals(id, guard.detail.waitForDetail(OPEN_LIMIT), "Bước $step: mở đúng chi tiết event")
        assertForm(guard, step)
    }

    private fun assertForm(guard: Guard, step: Int) {
        assertTrue(guard.decision.waitUntil(OPEN_LIMIT) { guard.decision.hasReasonField() }, "Bước $step: trang chi tiết có ô lý do")
        Choice.entries.forEach { assertNotNull(guard.decision.button(it), "Bước $step: có nút ${it.en}") }
    }

    private fun eventJson(id: String, step: Int): JsonElement? =
        assertOk(EventApiClient(tokenOf()).use { it.byId(id) }, step, "API chi tiết event").json

    /** Để trống lý do: web báo cần nhập, toàn bộ event trên API giữ nguyên trong 5 giây. */
    private fun assertReasonRequired(guard: Guard, id: String, step: Int) {
        val before = eventJson(id, step)
        assertEquals(true, guard.decision.button(Choice.APPROVE)?.enabled, "Bước $step: nút Approve bấm được")
        guard.decision.press(Choice.APPROVE)
        devTexts("SF_TCFACE_EN_REASON_REQUIRED", step, "câu báo cần nhập lý do")?.let { texts ->
            assertTrue(guard.decision.waitUntil { texts.all(guard.decision::contains) }, "Bước $step: web báo cần nhập lý do")
        }
        assertFalse(guard.decision.waitUntil(LIVE_LIMIT) { eventJson(id, step) != before }, "Bước $step: event không được lưu khi thiếu lý do")
    }

    /** Lưu lựa chọn, mở lại event rồi mới đọc phần đã ghi, để không nhầm với chữ còn trong ô nhập. */
    private fun decide(guard: Guard, id: String, choice: Choice, reason: String, step: Int) {
        val before = eventJson(id, step)
        guard.decision.typeReason(reason)
        val pressed = Instant.now()
        guard.decision.press(choice)
        assertTrue(guard.decision.waitUntil(SAVE_LIMIT) { eventJson(id, step) != before }, "Bước $step: lưu lựa chọn ${choice.en}")
        guard.detail.open(id)
        assertTrue(guard.decision.waitUntil(OPEN_LIMIT) { guard.decision.contains(reason) }, "Bước $step: event ghi lý do")
        val labels = devTexts("SF_TCFACE_EN_DECISION_LABELS", step, "nhãn lựa chọn|lý do|người xử lý|thời điểm ở chi tiết event") ?: return
        if (labels.size != 4) blocked(step, "SF_TCFACE_EN_DECISION_LABELS cần 4 nhãn: lựa chọn|lý do|người xử lý|thời điểm")
        val (chosen, written, handler, time) = labels.map(guard.decision::valueOf)
        assertAll(
            { assertTrue(choice.en.equals(chosen, ignoreCase = true), "Bước $step: event ghi lựa chọn ${choice.en}, đang là $chosen") },
            { assertEquals(reason, written, "Bước $step: lý do ở event") },
            { assertTrue(handler != null && handler in operatorNames(), "Bước $step: người xử lý là tài khoản Operator (không in dữ liệu)") },
            { assertJustNow(time.orEmpty(), pressed, step, "thời điểm xử lý") },
        )
    }

    private fun operatorNames(): Set<String> {
        val username = credentialsOf(Role.OPERATOR).username
        return setOfNotNull(username, userDirectory().find(username)?.fullName)
    }
}
