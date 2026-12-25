package com.nextrobotics.swinefarm.tests.vehicle

import com.nextrobotics.swinefarm.api.spec.EventResponseSpec
import com.nextrobotics.swinefarm.api.spec.VehicleLogSpec
import com.nextrobotics.swinefarm.api.spec.VehicleWhitelistSpec
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.core.utils.TimeText
import com.nextrobotics.swinefarm.pages.common.NavBarPage
import com.nextrobotics.swinefarm.pages.events.EventDetailPage
import com.nextrobotics.swinefarm.pages.vehicle.RegisteredVehiclesPage
import com.nextrobotics.swinefarm.pages.vehicle.RegisteredVehiclesPage.Column
import com.nextrobotics.swinefarm.pages.vehicle.VehicleAccessPage
import com.nextrobotics.swinefarm.pages.vehicle.VehicleAccessPage.Box
import com.nextrobotics.swinefarm.pages.vehicle.VehicleAccessPage.Tab
import com.nextrobotics.swinefarm.pages.vehicle.VehicleEventPage
import com.nextrobotics.swinefarm.pages.vehicle.VehicleGatePage.Duration
import com.nextrobotics.swinefarm.pages.vehicle.VehicleGatePage.Step
import com.nextrobotics.swinefarm.pages.vehicle.VehicleLogPage
import com.nextrobotics.swinefarm.pages.vehicle.VehicleRegistrationPage.Field
import com.nextrobotics.swinefarm.pages.vehicle.VehicleRegistrationPage.SubTab
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import java.time.Instant
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/** Lượt xe do dev phát: quyết định theo biển số, hồ sơ, điều kiện giám sát, mốc thời gian và event đi kèm. */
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

    @Test
    @Tag("TCVEH_051") @Tag("NegativeCase")
    @DisplayName("TCVEH_051 Xe đã khóa hồ sơ bị Denied dù còn hạn, Not Performed, event Medium; mở khóa thì lượt sau không bị từ chối vì lý do này")
    fun TCVEH_051() {
        requireDevReady()
        val area = gateOf(GateSet.THREE_CAMERAS)
        startLimit()
        val plate = newPlates("60C-8").single()
        openModule()
        registerLocked(plate)
        vehicle.openTab(Tab.VERIFICATION)
        startDrawn(area)
        val locked = pass(area, plate, 1, "pass-1", LOCKED_SCENARIO,
            Live("Bước 2: License Plate Result hiện $plate") { gate.plateShown()?.lines?.contains(plate) == true })
        entryOf(area, locked, 1)
        assertNotApproved(2)
        val row = topRow(area, locked, 3)
        assertRow(row, 3, mapOf(VehicleLogPage.DECISION to DENIED, VehicleLogPage.COMPLIANCE to "Not Performed"))
        assertReason(row, Reason.LOCKED, 3)
        assertEvent(locked, 4, MEDIUM)
        val entry = entryOf(area, locked, 5, LOCKED_ROWS)
        assertTrue(entry.decision.equals(DENIED, ignoreCase = true), "Bước 5: quyết định trên API là ${entry.decision}")
        devTexts(LOCKED_REASON, 5, "tên trường lý do và giá trị khi hồ sơ đã khóa")?.let { texts ->
            if (texts.size != 2) block("Bước 5 cần $LOCKED_REASON đủ tên trường và giá trị")
            else assertEquals(texts[1], entry.value(texts[0]), "Bước 5: lý do trên API")
        }

        navBar.clickMenu(VehicleAccessPage.TITLE_EN)
        setLock(plate, RegisteredVehiclesPage.ACTIVE, 6)
        returnToGate(area, 6)
        val unlocked = pass(area, plate, 6, "pass-2", LOCKED_SCENARIO, sameVehicle = true)
        val next = topRow(area, unlocked, 6)
        assertNotEquals(reasonOf(row), reasonOf(next), "Bước 6: lượt sau khi mở khóa không còn lý do hồ sơ đã khóa")
        setLock(plate, RegisteredVehiclesPage.DISABLED, 7)
        finishWithBlockers()
    }

    private fun registerLocked(plate: String) {
        openRegistration()
        registration.type(Field.PLATE, plate)
        registration.choose(Field.TYPE, "Truck")
        registration.type(Field.VENDOR, VENDOR)
        registration.type(Field.VALID_FROM, displayDate(today))
        registration.type(Field.VALID_TO, displayDate(FAR_DATE))
        onTeardown("hồ sơ $plate ở trạng thái khóa") {
            if (VehicleWhitelistSpec.find(whitelist(0), plate) != null) {
                vehicle.navigate(VehicleAccessPage.PATH)
                setLock(plate, RegisteredVehiclesPage.DISABLED, 0)
            }
        }
        registerVehicles(listOf(plate), 1) { registration.pressSubmit() }
        setLock(plate, RegisteredVehiclesPage.DISABLED, 1)
    }

    /** Khóa hoặc mở khóa hồ sơ ở Registered Vehicles cho tới khi dòng ghi [status]. */
    private fun setLock(plate: String, status: String, step: Int) {
        openRegistration(SubTab.VEHICLES, step)
        val row = findVehicle(plate, step)
        if (row.text(Column.STATUS) == status) return
        assertEquals(true, fleet.lock(row)?.enabled, "Bước $step: thao tác khóa hồ sơ bấm được")
        fleet.pressLock(row)
        if (vehicle.waitUntil(DIALOG_WINDOW) { dialog.isOpen() }) {
            val actions = requireConfig(LOCK_CONFIRM).split('|').map(String::trim)
            if (actions.size != 2) blocked(step, "$LOCK_CONFIRM cần chữ nút khóa và chữ nút mở khóa")
            dialog.confirmAction(if (status == RegisteredVehiclesPage.DISABLED) actions.first() else actions.last())
        }
        assertTrue(vehicle.waitUntil { fleet.rows().singleOrNull { it.text(Column.PLATE) == plate }?.text(Column.STATUS) == status }, "Bước $step: hồ sơ $plate về $status")
    }

    @Test
    @Tag("TCVEH_053") @Tag("E2ECase")
    @DisplayName("TCVEH_053 Không đủ điều kiện giám sát phun khử trùng: kết quả và quyết định Unknown, event Medium, không tính là không đạt")
    fun TCVEH_053() {
        val area = flowGate()
        val plate = flowPlate()
        val before = openFlow(area)
        val pass = pass(area, plate, 2, "pass",
            "$OTHERS_STOPPED. $WASHED; trong nhà khử trùng hình bị tối hoặc mưa che, không thấy tia phun suốt 65 giây. Xác nhận lúc phiên đóng",
            Live("Bước 2: License Plate Result hiện $plate") { gate.plateShown()?.lines?.contains(plate) == true },
            boxesUp(before, 4, Box.TODAY))
        assertStep(Step.PREWASH, Outcome.PASSED, 3)
        val disinfection = gate.step(Step.DISINFECTION)
        assertNotNull(disinfection, "Bước 3: có thẻ khử trùng")
        assertTrue(disinfection.lines.none { it.contains("Failed", ignoreCase = true) }, "Bước 3: khử trùng không ghi Failed, đang là ${disinfection.lines}")
        devTexts("SF_TCVEH_EN_UNDETERMINED", 3, "chữ không xác định ở bước khử trùng")?.let { (text) ->
            assertTrue(text in disinfection.lines, "Bước 3: khử trùng ghi $text, đang là ${disinfection.lines}")
        }
        val unchanged = listOf(Box.DENIED, Box.VIOLATIONS)
        assertEquals(before.filterKeys(unchanged::contains), vehicle.boxValues().filterKeys(unchanged::contains), "Bước 4: Denied Entries, Disinfection Violations không tăng")
        val row = topRow(area, pass, 5)
        assertRow(row, 5, mapOf(VehicleLogPage.DECISION to UNKNOWN))
        assertReason(row, Reason.UNOBSERVED, 5)
        assertEvent(pass, 6, MEDIUM)
        vehicle.waitUntil(EVENT_WINDOW) { CRITICAL in severities(pass, 6) }
        assertFalse(CRITICAL in severities(pass, 6), "Bước 6: lượt không có event $CRITICAL")
        val entry = entryOf(area, pass, 7, API_ROWS)
        assertTrue(entry.decision.equals(UNKNOWN, ignoreCase = true), "Bước 7: quyết định trên API là ${entry.decision}")
        finishWithBlockers()
    }

    private fun severities(pass: Pass, step: Int): List<String?> = eventsOf(pass, step).map(EventResponseSpec::severity)

    @Test
    @Tag("TCVEH_056") @Tag("AccuracyAcceptanceCase")
    @DisplayName("TCVEH_056 Quyết định đúng ở 4 trường hợp: đạt đủ Approved, chưa đăng ký Denied, khử trùng thiếu Denied, không đọc được biển Unknown")
    fun TCVEH_056() {
        val area = flowGate()
        val plate = flowPlate()
        val unregistered = newPlates("72B-4").single()
        openFlow(area)
        fun decided(pass: Pass, step: Int, decision: String, severity: String? = null): Pass {
            assertRow(topRow(area, pass, step), step, mapOf(VehicleLogPage.PLATE to pass.plate, VehicleLogPage.DECISION to decision))
            if (severity != null) assertEvent(pass, step, severity)
            returnToGate(area, step)
            return pass
        }
        val passed = decided(pass(area, plate, 1, "case-1", FULL_PASS), 1, "Approved")
        val unknown = decided(pass(area, unregistered, 2, "case-2", "Biển chưa đăng ký, không phun. Xác nhận lúc phiên đóng"), 2, DENIED, MEDIUM)
        val short = decided(pass(area, plate, 3, "case-3", "$WASHED; phun khử trùng 45 giây; dừng trước khu cách ly. Xác nhận lúc phiên đóng",
            sameVehicle = true), 3, DENIED, CRITICAL)
        // Lượt không đọc được biển chỉ nhận theo khu vực và giờ: tính từ lúc yêu cầu để không lẫn event của trường hợp 3.
        val unread = decided(pass(area, UNREAD_PLATE, 4, "case-4", "Biển bị che hoặc mờ, không đọc được. Xác nhận lúc phiên đóng",
            sameVehicle = true, since = Instant.now()), 4, UNKNOWN, MEDIUM)
        val decisions = listOf(passed, unknown, short, unread).map { pass -> entries(area, pass, 5, API_ROWS).minByOrNull { it.time ?: Instant.MAX }?.decision?.lowercase() }
        assertEquals(listOf("approved", "denied", "denied", "unknown"), decisions, "Bước 5: quyết định của 4 lượt trên API")
        finishWithBlockers()
    }

    @Test
    @Tag("TCVEH_057") @Tag("E2ECase")
    @DisplayName("TCVEH_057 Đổi thời gian khử trùng, cách ly khi đang có xe: lượt đang chạy giữ mốc cũ, lượt sau theo mốc mới")
    fun TCVEH_057() {
        val area = flowGate()
        val plate = flowPlate()
        val default = isolationDefault()
        openFlow(area)
        if (isolationSeconds(area, 1) != OLD_ISOLATION * 60) blocked(1, "API ghi thời gian cách ly khác $OLD_ISOLATION phút")
        val spraying = pass(area, plate, 1, "pass-1-spraying", "$WASHED; $SPRAYED. Xác nhận NGAY KHI bắt đầu phun, vẫn phun tiếp đủ 65 giây", sameVehicle = true)
        keepDisinfection(area, OLD_DISINFECTION)
        keepDuration(area, Duration.ISOLATION, OLD_ISOLATION, default) { isolationSeconds(area, 0) }
        saveTimes(area, 2, NEW_DISINFECTION, NEW_ISOLATION)
        if (Instant.now().isAfter(spraying.done.plusSeconds(SPRAY_SECONDS))) block("Bước 2 lưu xong khi lượt 1 đã hết phun, chưa chứng minh được việc đổi mốc giữa lượt")
        assertEquals(emptyList<String>(), area.codes.filterNot { isRunning(it, 2) }, "Bước 2: camera có pipeline bị dừng")

        val first = pass(area, plate, 3, "pass-1", "$ISOLATED. Xác nhận lúc xe rời khu cách ly",
            stepShows(Step.ISOLATION, "2m 10s", 3), sameVehicle = true, since = spraying.since)
        assertStep(Step.DISINFECTION, Outcome.PASSED, 3, "1m 00s", "1m 05s")
        assertStep(Step.ISOLATION, Outcome.PASSED, 3, "2m 00s", "2m 10s")
        entryOf(area, first, 3)

        pass(area, plate, 4, "pass-2", "Xe đã rời hẳn khu vực rồi vào lại. $FULL_PASS, hoặc lúc phiên đóng nếu sớm hơn",
            stepShows(Step.DISINFECTION, "2m 00s", 5), stepShows(Step.ISOLATION, "3m 00s", 5), sameVehicle = true)
        assertStep(Step.DISINFECTION, Outcome.FAILED, 5, "2m 00s", "1m 05s")
        assertTrue(vehicle.waitUntil(OPEN_LIMIT) { entries(area, first, 6, API_ROWS).size >= 2 }, "Bước 6: lượt 2 được ghi")
        val decisions = entries(area, first, 6, API_ROWS).sortedBy { it.time }.map { it.decision?.lowercase() }
        assertEquals(listOf("approved", "denied"), decisions, "Bước 6: quyết định của lượt 1, lượt 2 trên API")
        saveTimes(area, 7, OLD_DISINFECTION, OLD_ISOLATION)
        finishWithBlockers()
    }

    private fun saveTimes(area: Gate, step: Int, disinfection: Int, isolation: Int) {
        listOf(Duration.DISINFECTION to disinfection, Duration.ISOLATION to isolation).forEach { (kind, minutes) ->
            gate.typeDuration(kind, minutes.toString())
            assertTrue(vehicle.waitUntil { gate.duration(kind)?.save?.enabled == true }, "Bước $step: nút lưu của ${kind.name} bấm được")
            gate.pressSaveDuration(kind)
        }
        assertAll(
            { assertTrue(waitApplied(Duration.DISINFECTION, formatted(disinfection * 60)), "Bước $step: dòng đang áp dụng ghi khử trùng $disinfection phút") },
            { assertTrue(waitApplied(Duration.ISOLATION, isolation.toString()), "Bước $step: dòng đang áp dụng ghi cách ly $isolation phút") },
        )
        assertEquals(listOf(disinfection * 60, isolation * 60), listOf(disinfectionSeconds(area, step), isolationSeconds(area, step)), "Bước $step: số giây khử trùng, cách ly trên API")
    }

    private fun momentsIn(text: String): List<Instant> = MOMENT.findAll(text).map { found ->
        LocalDateTime.parse(found.destructured.toList().joinToString(" "), MOMENT_FORMAT).atZone(TimeText.VN_ZONE).toInstant()
    }.toList()

    private companion object {
        const val UNKNOWN = "Unknown"
        const val DENIED = "Denied"
        const val MEDIUM = "Medium"
        const val CRITICAL = "Critical"
        const val LOCKED_SCENARIO = "Xe đã đăng ký còn hạn, không phun. Xác nhận lúc phiên đóng"
        const val LOCKED_REASON = "SF_TCVEH_LOG_LOCKED_REASON"
        const val LOCK_CONFIRM = "SF_TCVEH_EN_LOCK_CONFIRM"
        const val LOCKED_ROWS = 5
        const val DIALOG_WINDOW = 1_000L
        const val OLD_DISINFECTION = 1
        const val OLD_ISOLATION = 2
        const val NEW_DISINFECTION = 2
        const val NEW_ISOLATION = 3
        const val SPRAY_SECONDS = 65L
        const val REVIEW_LABELS = "SF_TCVEH_EN_EVENT_REVIEW"
        const val CLOCK_DRIFT = 10L
        val MOMENT = Regex("""(\d{2}/\d{2}/\d{4})\s+(\d{2}:\d{2}:\d{2})""")
        val MOMENT_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm:ss")
    }
}
