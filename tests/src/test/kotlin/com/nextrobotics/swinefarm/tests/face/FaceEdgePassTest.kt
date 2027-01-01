package com.nextrobotics.swinefarm.tests.face

import com.nextrobotics.swinefarm.api.spec.EventResponseSpec
import com.nextrobotics.swinefarm.pages.common.AccessLogPage.Row
import com.nextrobotics.swinefarm.pages.common.NavBarPage
import com.nextrobotics.swinefarm.pages.events.EventsPage
import com.nextrobotics.swinefarm.pages.face.FaceAccessPage.Box
import com.nextrobotics.swinefarm.pages.face.FaceLogPage
import com.nextrobotics.swinefarm.pages.face.FaceProfilesPage.Column
import com.nextrobotics.swinefarm.pages.face.FaceProfilesPage.EditField
import com.nextrobotics.swinefarm.pages.face.FaceRegistrationPage.SubTab
import com.nextrobotics.swinefarm.pages.face.FaceVerificationPage
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull

@Tag("TCFACE")
@Tag("manual")
class FaceEdgePassTest : FaceRecordSupport() {
    @Test
    @Tag("TCFACE_047") @Tag("EdgeCase")
    @DisplayName("TCFACE_047 Đội mũ, cúi mặt hoặc đứng xa cho ba lượt Unknown, ba event Medium có ảnh")
    fun TCFACE_047() {
        requirePeople()
        requireDedicatedPipeline()
        requireActiveProfile(requireConfig(PERSON_A))
        val distance = requireConfig("SF_TCFACE_047_DISTANCE")
        val reasons = requireConfig("SF_TCFACE_047_REASONS").split('|').map(String::trim)
        if (reasons.size != 3 || reasons.any(String::isBlank)) blocked(6, "Cần ba lý do Unknown theo thứ tự")
        val camera = runningCamera()
        val baseline = boxes(1)[Box.UNKNOWN]
        assertNotNull(baseline, "Bước 1: Số Unknown Faces")
        val old = eventIds(camera, 1)
        val screen = recentScreen()
        val instructions = listOf(
            "Người A đội mũ che một phần mặt, đứng trong hình bầu dục rồi rời đi",
            "Người A bỏ mũ, cúi mặt trong hình bầu dục rồi rời đi",
            "Người A đứng cách camera $distance, hướng mặt về camera rồi rời đi",
        )
        val passes = instructions.mapIndexed { index, action ->
            val step = index + 2
            arrival(step, "unknown-$step", action, listOf(screen)).also {
                assertNobodyPass(it, FaceVerificationPage.UNKNOWN, step)
            }
        }
        assertTrue(face.waitUntil(LIVE_LIMIT) { face.boxValues()[Box.UNKNOWN] == baseline + 3 }, "Bước 5: Box Unknown Faces tăng đúng ba")
        openLog(6)
        val userId = userColumn()
        assertNotNull(userId, "Bước 6: Cột mã người dùng")
        val rows = latest(camera, passes, 6)
        rows.zip(reasons.asReversed()).forEach { (row, reason) ->
            assertEquals(reason, row.text(FaceLogPage.REASON), "Bước 6: Lý do Unknown theo lượt")
            assertTrue(listOf(userId, FaceLogPage.PERSON).all { row.text(it) in emptyCells }, "Bước 6: Mã và họ tên để trống")
        }
        rows.forEach { checkPhoto(it, 7) }
        val ids = passes.map { pass ->
            val event = eventOf(pass, camera, old, 8)
            assertEquals(MEDIUM, EventResponseSpec.severity(event), "Bước 8: Event Medium")
            val id = EventResponseSpec.id(event)
            assertNotNull(id, "Bước 8: Mã event")
            id
        }
        navBar.clickMenu(NavBarPage.EVENTS_MENU_EN)
        ids.forEach { checkEvent(it, MEDIUM, 8) }
        checkEvents(camera, old, ids, MEDIUM, 9)
        finishWithBlockers()
    }

    @Test
    @Tag("TCFACE_048") @Tag("NegativeCase")
    @DisplayName("TCFACE_048 Sai cổng tạo Denied và một event Critical, cổng trống hoặc đúng tạo Approved")
    fun TCFACE_048() {
        requirePeople()
        requireDedicatedPipeline()
        val personA = requireConfig(PERSON_A)
        val personB = requireConfig("SF_TCFACE_048_PERSON_B")
        val gateOne = requireConfig("SF_TCFACE_048_GATE_1")
        val gateTwo = requireConfig("SF_TCFACE_048_GATE_2")
        val reason = requireConfig("SF_TCFACE_048_REASON")
        if (gateOne == gateTwo || personA == personB) blocked(1, "Cần hai cổng và hai hồ sơ khác nhau")
        requireActiveProfile(personA)
        requireActiveProfile(personB)
        val camera = runningCamera()
        listOf(Box.APPROVED, Box.DENIED).forEach { assertNotNull(boxes(1)[it], "Bước 1: Số ${it.label}") }
        openRegistration(SubTab.PROFILES, 1)
        openEdit(findNamed(personB, 1), 1)
        assertTrue(profiles.gateIsEmpty(), "Bước 1: Hồ sơ B để trống cổng")
        profiles.closeEdit()
        val profile = findNamed(personA, 1)
        openEdit(profile, 1)
        assertEquals(gateTwo, profiles.editValue(EditField.GATE), "Bước 1: Hồ sơ A được phép ở cổng 2")
        assertTrue(profiles.gateOptions().containsAll(listOf(gateOne, gateTwo)), "Bước 1: Dropdown có cả hai cổng")
        profiles.closeEdit()

        val screen = returnToCamera(camera, 2)
        val old = eventIds(camera, 1)
        val denied = arrival(2, "gate-denied", personAInstruction, listOf(screen), within = LIVE_LIMIT)
        assertPersonPass(denied, personA, FaceVerificationPage.DENIED, 2)
        val approved = arrival(3, "blank-gate-approved", "Người B nhìn thẳng, đứng trong hình bầu dục rồi rời đi", listOf(screen))
        assertPersonPass(approved, personB, FaceVerificationPage.APPROVED, 3)
        openLog(4)
        val deniedRow = latest(camera, listOf(denied, approved), 4).last()
        assertEquals(reason, deniedRow.text(FaceLogPage.REASON), "Bước 4: Lý do từ chối do sai cổng")
        checkPhoto(deniedRow, 4)
        val deniedEvent = eventOf(denied, camera, old, 5)
        val id = EventResponseSpec.id(deniedEvent)
        assertNotNull(id, "Bước 5: Mã event")
        assertCriticalEvent(id, 5)
        navBar.clickMenu(NavBarPage.EVENTS_MENU_EN)
        checkEvent(id, CRITICAL, 5)
        checkEvents(camera, old, listOf(id), CRITICAL, 5)

        returnToModule(6)
        openRegistration(SubTab.PROFILES, 6)
        val original = findNamed(personA, 6)
        keepProfile(generatedId(original, 6), mapOf(EditField.GATE to gateTwo))
        changeGate(personA, gateOne, 6)
        val second = arrival(7, "correct-gate-approved", personAInstruction, listOf(returnToCamera(camera, 7)))
        assertPersonPass(second, personA, FaceVerificationPage.APPROVED, 7)
        openLog(7)
        latest(camera, listOf(second), 7)
        checkEvents(camera, old, listOf(id), CRITICAL, 8)
        openRegistration(SubTab.PROFILES, 9)
        changeGate(personA, gateTwo, 9)
        finishWithBlockers()
    }

    private fun latest(camera: FaceCamera, passes: List<Arrival>, step: Int): List<Row> {
        val keys = passes.asReversed().map { it.key }
        assertTrue(face.waitUntil { logRows(camera, keys.size).map(::passKey) == keys }, "Bước $step: Các dòng đầu Access Log đúng lượt")
        return logRows(camera, keys.size)
    }

    private fun checkPhoto(row: Row, step: Int) {
        assertTrue(accessLog.openEvidence(row), "Bước $step: Mở ảnh từ chính dòng của lượt")
        assertTrue(accessLog.waitForEvidenceContent(), "Bước $step: Tải được ảnh bằng chứng của lượt")
        assertTrue(accessLog.closeEvidence(), "Bước $step: Đóng ảnh")
    }

    private fun checkEvent(id: String, level: String, step: Int) {
        assertTrue(events.waitUntil { events.hasEventId(id) }, "Bước $step: AI Events có mã event của lượt")
        assertSeverity(level, id, events, step)
        val status = events.columns().indexOfFirst { it.equals("STATUS", true) }
        assertEquals("New", events.rows().single { it.id == id }.values.getOrNull(status), "Bước $step: Trạng thái New")
    }

    private fun checkEvents(camera: FaceCamera, old: Set<String>, ids: List<String>, level: String, step: Int) {
        val fresh = eventsOf(camera, step).filter { EventResponseSpec.id(it) !in old }
        assertEquals(ids.size, fresh.size, "Bước $step: Số event mới của camera")
        assertEquals(ids.toSet(), fresh.map(EventResponseSpec::id).toSet(), "Bước $step: API trả đúng các event đã thấy trên UI")
        assertTrue(fresh.all { EventResponseSpec.severity(it) == level }, "Bước $step: Mức event")
    }

    private fun changeGate(name: String, gate: String, step: Int) {
        openEdit(findNamed(name, step), step)
        profiles.typeEdit(EditField.GATE, gate)
        saveEdit(step)
        assertSame(gate, findNamed(name, step).text(Column.GATE), "Bước $step: Hồ sơ đã lưu cổng")
    }

    private companion object {
        val emptyCells = setOf("", "-", "–", "—")
        const val personAInstruction = "Người A nhìn thẳng camera, đứng trong hình bầu dục rồi rời đi"
    }
}
