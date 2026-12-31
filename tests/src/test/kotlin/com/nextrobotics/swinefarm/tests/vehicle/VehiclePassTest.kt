package com.nextrobotics.swinefarm.tests.vehicle

import com.nextrobotics.swinefarm.api.client.EventApiClient
import com.nextrobotics.swinefarm.api.spec.EventResponseSpec
import com.nextrobotics.swinefarm.api.spec.VehicleLogSpec
import com.nextrobotics.swinefarm.api.spec.VehicleWhitelistSpec
import com.nextrobotics.swinefarm.core.utils.TimeText
import com.nextrobotics.swinefarm.pages.common.DashboardPage
import com.nextrobotics.swinefarm.pages.common.EventBellPage
import com.nextrobotics.swinefarm.pages.vehicle.VehicleAccessPage.Box
import com.nextrobotics.swinefarm.pages.vehicle.VehicleAccessPage.Tab
import com.nextrobotics.swinefarm.pages.vehicle.VehicleGatePage.Step
import com.nextrobotics.swinefarm.pages.vehicle.VehicleLogPage
import com.nextrobotics.swinefarm.pages.vehicle.VehicleRegistrationPage.Field
import com.nextrobotics.swinefarm.tests.support.InstallationCheckpoints
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

/** Dev phát lượt xe. 016 và 020 đo số chuông nên chạy riêng (PB-012, PB-035). */
@Tag("TCVEH") @Tag("partial")
class VehiclePassTest : VehiclePassSupport() {

    @Test
    @Tag("TCVEH_003") @Tag("EdgeCase")
    @DisplayName("TCVEH_003 Qua 00:00 giờ Việt Nam 5 box về 0, lượt hôm trước còn trong nhật ký")
    fun TCVEH_003() {
        // Lượt phải bắt đầu 23:54 nên sau đó không còn chạy được; ngoài khung thì dừng ngay, không chờ.
        if (LocalTime.now(TimeText.VN_ZONE) !in START_WINDOW) blocked(1, "chỉ bắt đầu được từ 23:50 đến 23:54 giờ Việt Nam")
        val area = flowGate()
        val plate = flowPlate()
        val day = today
        val before = openFlow(area)
        if ((before[Box.TODAY] ?: 0) == 0) blocked(1, "cần ít nhất 1 lượt xe trong ngày trước 23:50")
        val pass = pass(area, plate, 2, "pass", "Bắt đầu lúc 23:54. $FULL_PASS, trước 23:59", boxesUp(before, 3, Box.TODAY))
        if (!pass.done.atZone(TimeText.VN_ZONE).toLocalDate().isEqual(day)) blocked(2, "lượt xong sau 00:00")
        val entry = entryOf(area, pass, 3)
        val checkAt = day.plusDays(1).atStartOfDay(TimeText.VN_ZONE).toInstant().plusSeconds(AFTER_MIDNIGHT)
        val remaining = Duration.between(Instant.now(), checkAt).toMillis().coerceAtLeast(0)
        assertTrue(vehicle.waitUntil(remaining + LIVE_LIMIT) { !Instant.now().isBefore(checkAt) }, "Bước 4: chờ qua 00:01, không F5")
        assertBoxesReset(vehicle.boxValues(), day.plusDays(1))
        openLog(5)
        val row = accessLog.rows().firstOrNull { isRowOf(it, pass, entry) }
        assertNotNull(row, "Bước 5: lượt vừa phát vẫn trong nhật ký")
        assertEquals(displayDate(day), row.first(VehicleLogPage.TIME), "Bước 5: lượt ghi ngày hôm trước")
        finishWithBlockers()
    }

    /** Lượt của ngày [day] đọc sau box nên không ít hơn số box đã đếm. Có lượt mới thì box đúng cũng khác 0, chỉ bắt được box chưa đếm lại. */
    private fun assertBoxesReset(shown: Map<Box, Int?>, day: LocalDate) {
        if (boxesNotReset(shown, 0).isEmpty()) return
        val logged = VehicleLogSpec.entries(assertOk(api { log(LOG_LIMIT) }, 4, "API nhật ký"))
        if (logged.any { it.date == null }) blocked(4, "chưa nhận ra giờ lượt trong response nhật ký")
        val passes = logged.count { it.date == day }
        assertEquals(emptyMap<Box, Int?>(), boxesNotReset(shown, passes), "Bước 4: 5 box về 0, ngày mới có $passes lượt")
        if (passes > 0) block("Bước 4 có $passes lượt xe sau 00:00 nên chưa thấy được 5 box ở số 0, cần chạy lại khi không có xe qua cổng")
    }

    @Test
    @Tag("TCVEH_013") @Tag("E2ECase")
    @DisplayName("TCVEH_013 Xe đăng ký đạt đủ 3 bước: kết quả biển số, 3 bước đạt, Approved, nhật ký, không tự mở cổng")
    fun TCVEH_013() {
        val area = flowGate()
        val plate = flowPlate()
        val before = openFlow(area)
        val washed = pass(area, plate, 2, "prewash", "$WASHED. Xác nhận lúc xe rời khu rửa sơ bộ", plateShows(plate, 3))
        val shown = gate.plateShown()
        assertNotNull(shown, "Bước 3: có khung biển số")
        assertAll(
            { assertColor("#101828", shown.paint.background, "Bước 3: nền biển số") },
            { assertColor(WHITE, gate.plateTextColor(plate), "Bước 3: chữ biển số") },
            { assertEquals("Truck", gate.plateField(PLATE_FIELDS.first()), "Bước 3: Vehicle Type") },
            { assertTrue(PLATE_FIELDS.drop(1).map(gate::plateField) == listOf(requireConfig(DRIVER), VENDOR), "Bước 3: Driver, Vendor đúng hồ sơ xe") },
            { assertNoSchedule() },
            { assertColor(BLUE, gate.plateTextColor("View Details"), "Bước 3: link View Details") },
        )
        assertStep(Step.PREWASH, Outcome.PASSED, 4)
        pass(area, plate, 5, "disinfection", "$SPRAYED. Xác nhận lúc xe rời khu khử trùng",
            stepShows(Step.DISINFECTION, "1m 05s", 5), previous = washed)
        assertStep(Step.DISINFECTION, Outcome.PASSED, 5, "1m 00s", "1m 05s")
        assertColor("#00A63E", gate.step(Step.DISINFECTION)?.colors?.entries?.firstOrNull { "1m 05s" in it.key }?.value, "Bước 5: chữ thời gian thực tế")
        val whole = pass(area, plate, 6, "isolation", "$ISOLATED. Xác nhận lúc xe rời khu cách ly",
            stepShows(Step.ISOLATION, "2m 10s", 6), boxesUp(before, 8, Box.TODAY, Box.APPROVED),
            recentStep = 8, previous = washed)
        assertStep(Step.ISOLATION, Outcome.PASSED, 6, "2m 00s", "2m 10s")
        assertCompliance("Passed", 6)
        assertTrue(vehicle.waitUntil { gate.hasBanner("Entry APPROVED") }, "Bước 7: banner Entry APPROVED")
        val duty = requestAction("gate-opened", listOf(plate) + GateReport.NOTE)
        // Câu trả lời có thể tới sau vài phút, nên kiểm bước 8–10 trước khi dòng của lượt trôi xuống.
        independently({ assertPassedPass(area, whole) }, { assertGateStayedClosed(7, duty) })
        finishWithBlockers()
    }

    /** Chưa có câu trả lời thì TC Blocked ở bước này, không phải Đạt. */
    private fun assertGateStayedClosed(step: Int, duty: InstallationCheckpoints.Request) {
        val warned = mutableSetOf<String>()
        fun opened(): Boolean? = GateReport.read(duty) { text ->
            if (warned.add(text)) log.warn("{}.confirmed sai dạng, ghi lại theo hướng dẫn trong tệp ready", duty.label)
        }
        vehicle.waitUntil(ANSWER_LIMIT) { opened() != null }
        val opened = opened() ?: blocked(step, "chưa có câu trả lời của người trực: cổng vật lý có tự mở không")
        assertFalse(opened, "Bước $step: cổng vật lý tự mở, hệ thống chỉ được đề xuất quyết định")
    }

    private fun assertPassedPass(area: Gate, whole: Pass) {
        assertRecent(8, GREEN_TAG)
        assertDevShown("SF_TCVEH_EN_RECENT_PASSED", 8, "mô tả đạt đủ các bước")

        val row = topRow(area, whole, 9)
        assertRow(row, 9, mapOf(
            VehicleLogPage.DISINFECTION to "1m 05s", VehicleLogPage.SPRAYING to "Detected",
            VehicleLogPage.COMPLIANCE to "Passed", VehicleLogPage.DECISION to "Approved",
        ))
        assertReason(row, Reason.ALL_PASSED, 9)
        assertExtraColumns(row, Outcome.PASSED, Outcome.PASSED, 9, isolationTime = "2m 10s")
        assertApiResults(entryOf(area, whole, 10, LATEST_ROWS), 10, "Approved", "Passed", Outcome.PASSED, Outcome.PASSED, Outcome.PASSED)
    }

    @Test
    @Tag("TCVEH_014") @Tag("NegativeCase")
    @DisplayName("TCVEH_014 Khử trùng thiếu thời gian: 45s không đạt, Denied, event Critical")
    fun TCVEH_014() {
        val area = flowGate()
        val before = openFlow(area)
        val pass = pass(area, flowPlate(), 2, "pass", "$WASHED; phun khử trùng 45 giây; dừng trước khu cách ly. Xác nhận lúc phiên đóng",
            boxesUp(before, 4, Box.DENIED, Box.VIOLATIONS), recentStep = 4)
        assertStep(Step.PREWASH, Outcome.PASSED, 3)
        assertStep(Step.DISINFECTION, Outcome.FAILED, 3, "45s")
        assertCompliance("Failed", 3)
        assertRecent(4, RED_TAG, "15s")
        val row = topRow(area, pass, 5)
        assertRow(row, 5, mapOf(
            VehicleLogPage.DISINFECTION to "45s", VehicleLogPage.SPRAYING to "Detected",
            VehicleLogPage.COMPLIANCE to "Failed", VehicleLogPage.DECISION to "Denied",
        ))
        assertPaint(RED_TAG, accessLog.paint(row, VehicleLogPage.COMPLIANCE, "Failed"), "Bước 5: nhãn Failed")
        assertReason(row, Reason.DISINFECTION, 5)
        assertExtraColumns(row, Outcome.PASSED, null, 5)
        assertEvent(pass, 6, "Critical")
        finishWithBlockers()
    }

    @Test
    @Tag("TCVEH_015") @Tag("NegativeCase")
    @DisplayName("TCVEH_015 Không tuân thủ rửa xung quanh xe: 1 kết quả chung không đạt, COMPLIANCE Failed, Denied, event Critical")
    fun TCVEH_015() {
        val area = flowGate()
        val before = openFlow(area)
        val pass = pass(area, flowPlate(), 2, "pass", "$NOT_WASHED; dừng sau bước rửa sơ bộ. Xác nhận lúc phiên đóng",
            boxesUp(before, 4, Box.DENIED, Box.VIOLATIONS), recentStep = 4)
        assertStep(Step.PREWASH, Outcome.FAILED, 3)
        assertSingleOutcome(Step.PREWASH, 3)
        assertPending(Step.DISINFECTION, 3)
        assertPending(Step.ISOLATION, 3)
        assertCompliance("Failed", 3)
        assertRecent(4, RED_TAG)
        assertDevShown("SF_TCVEH_EN_RECENT_PREWASH", 4, "mô tả rửa sơ bộ không đạt")
        val row = topRow(area, pass, 5)
        assertRow(row, 5, mapOf(VehicleLogPage.DISINFECTION to NO_SPRAY, VehicleLogPage.COMPLIANCE to "Failed", VehicleLogPage.DECISION to "Denied"))
        assertReason(row, Reason.PREWASH, 5)
        assertExtraColumns(row, Outcome.FAILED, null, 5)
        assertEvent(pass, 6, "Critical")
        assertApiResults(entryOf(area, pass, 7, LATEST_ROWS), 7, "Denied", "Failed", Outcome.FAILED)
        finishWithBlockers()
    }

    @Test
    @Tag("TCVEH_016") @Tag("NegativeCase")
    @DisplayName("TCVEH_016 Cách ly thiếu thời gian: Denied, Dashboard Live có sự kiện Critical trong 5 giây")
    fun TCVEH_016() {
        val area = flowGate()
        val before = openFlow(area)
        val unread = unreadBadge(1)
        val plate = flowPlate()
        val dashboard = loginPage.newTab().onSameTab(::DashboardPage)
        dashboard.navigate(DashboardPage.PATH)
        assertTrue(dashboard.waitForPath(DashboardPage.PATH, OPEN_LIMIT), "Bước 1: mở Dashboard ở cửa sổ thứ hai")
        assertPageSettled(dashboard, 1)
        val previousRows = dashboard.liveRows()
        val document = dashboard.documentIdentity()
        val observed = mutableMapOf<List<String>, Instant>()
        fun observeDashboard() {
            val at = Instant.now()
            (dashboard.liveRows() - previousRows.toSet()).filter { row -> row.any { VehicleWhitelistSpec.mentions(it, plate) } }
                .forEach { observed.putIfAbsent(it, at) }
        }
        val pass = pass(area, plate, 2, "pass", "$WASHED; $SPRAYED; ở khu cách ly 90 giây. Xác nhận lúc xe rời khu cách ly",
            Live("Bước 5: chuông tăng 1") { observeDashboard(); unreadBadge(5) == unread + 1 },
            boxesUp(before, 5, Box.DENIED, Box.VIOLATIONS), recentStep = 5, distinctTurn = true, observe = ::observeDashboard)
        val deadline = pass.done.plusMillis(LIVE_LIMIT)
        val remaining = Duration.between(Instant.now(), deadline).toMillis()
        if (remaining > 0) dashboard.waitUntil(remaining) { observeDashboard(); false }
        assertStep(Step.PREWASH, Outcome.PASSED, 3)
        assertStep(Step.DISINFECTION, Outcome.PASSED, 3, "1m 05s")
        assertStep(Step.ISOLATION, Outcome.FAILED, 3, "2m 00s", "1m 30s")
        assertCompliance("Failed", 3)
        assertRecent(5, RED_TAG, "30s")
        val row = topRow(area, pass, 6)
        assertRow(row, 6, mapOf(
            VehicleLogPage.DISINFECTION to "1m 05s", VehicleLogPage.SPRAYING to "Detected",
            VehicleLogPage.COMPLIANCE to "Failed", VehicleLogPage.DECISION to "Denied",
        ))
        assertReason(row, Reason.ISOLATION, 6)
        assertExtraColumns(row, Outcome.PASSED, Outcome.FAILED, 6, isolationTime = "1m 30s")
        val event = assertEvent(pass, 7, "Critical")
        val title = EventResponseSpec.title(event)
        assertNotNull(title, "Bước 4: event Critical có tiêu đề để đối chiếu")
        assertEquals(document, dashboard.documentIdentity(), "Bước 4: Dashboard không tự tải lại")
        assertTrue(observed.any { (row, at) -> title in row && at <= deadline }, "Bước 4: Dashboard Live hiện đúng sự kiện Critical của lượt trong 5 giây")
        val entry = entryOf(area, pass, 8, LATEST_ROWS)
        assertApiResults(entry, 8, "Denied", "Failed", Outcome.PASSED, Outcome.PASSED, Outcome.FAILED)
        devTexts("SF_TCVEH_LOG_ISOLATION_SECONDS", 8, "tên trường số giây cách ly")?.let { (field) ->
            assertEquals("90", entry.value(field), "Bước 8: số giây cách ly")
        }
        finishWithBlockers()
    }

    @Test
    @Tag("TCVEH_017") @Tag("HappyCase")
    @DisplayName("TCVEH_017 Xe máy chỉ qua rửa sơ bộ: đạt thì Approved không có event, không đạt thì Denied có event Critical")
    fun TCVEH_017() {
        val area = flowGate()
        val saved = requireVehicle(MOTORBIKE_PLATE)
        if (saved.status != "active" || !saved.vehicleType.equals("Motorbike", ignoreCase = true)) blocked(1, "xe ở $MOTORBIKE_PLATE cần là Motorbike, Active")
        val plate = saved.plate
        openFlow(area)
        val board = eventBoard(1)
        returnToGate(area, 1)
        val good = pass(area, plate, 2, "pass-1", "$OTHERS_STOPPED. $WASHED. Xác nhận lúc phiên đóng",
            Live("Bước 3: banner Entry APPROVED") { gate.hasBanner("Entry APPROVED") })
        assertStep(Step.PREWASH, Outcome.PASSED, 3)
        listOf(Step.DISINFECTION, Step.ISOLATION).forEach { assertStep(it, Outcome.NOT_APPLICABLE, 3) }
        assertCompliance("Passed", 3)
        val first = topRow(area, good, 4)
        assertRow(first, 4, mapOf(
            VehicleLogPage.VEHICLE to "Motorbike", VehicleLogPage.DISINFECTION to NO_SPRAY, VehicleLogPage.SPRAYING to "N/A",
            VehicleLogPage.COMPLIANCE to "Passed", VehicleLogPage.DECISION to "Approved",
        ))
        assertExtraColumns(first, Outcome.PASSED, Outcome.NOT_APPLICABLE, 4)
        assertNoEvent(board, scopeOf(area, good), 5)
        returnToGate(area, 6)

        val before = boxCounts(6)
        val bad = pass(area, plate, 6, "pass-2", "$NOT_WASHED. Xác nhận lúc phiên đóng",
            boxesUp(before, 7, Box.DENIED, Box.VIOLATIONS), sameVehicle = true)
        assertStep(Step.PREWASH, Outcome.FAILED, 7)
        assertCompliance("Failed", 7)
        val second = topRow(area, bad, 8)
        assertRow(second, 8, mapOf(VehicleLogPage.COMPLIANCE to "Failed", VehicleLogPage.DECISION to "Denied"))
        assertReason(second, Reason.PREWASH, 8)
        assertEvent(bad, 9, "Critical")
        val both = entries(area, good, 10, LATEST_ROWS).sortedBy { it.time }
        assertEquals(2, both.size, "Bước 10: API có 2 lượt xe máy")
        assertApiResults(both[0], 10, "Approved", "Passed", Outcome.PASSED, Outcome.NOT_APPLICABLE, Outcome.NOT_APPLICABLE)
        assertApiResults(both[1], 10, "Denied", "Failed", Outcome.FAILED)
        finishWithBlockers()
    }

    @Test
    @Tag("TCVEH_018") @Tag("NegativeCase")
    @DisplayName("TCVEH_018 Biển chưa đăng ký: khối đăng ký, Denied; đăng ký xong lượt cũ giữ nguyên, lượt sau kiểm đủ 3 bước")
    fun TCVEH_018() {
        requireVehicleCreation()
        val area = flowGate()
        val plate = newPlates("72B-1").single()
        val before = openFlow(area)
        val unknown = pass(area, plate, 2, "pass-1", "Biển chưa đăng ký, không phun. Xác nhận lúc phiên đóng",
            Live("Bước 4: khối biển số chưa đăng ký hiện") { gate.showsUnregistered() }, boxesUp(before, 5, Box.DENIED), recentStep = 5)
        assertBoxesKept(before, 5, Box.UNKNOWN)
        val block = gate.unregisteredBlock()
        val button = gate.unregisteredButton()
        assertNotNull(block, "Bước 4: có khối biển số chưa đăng ký")
        assertNotNull(button, "Bước 4: có nút đến tab đăng ký")
        assertAll(
            { assertTrue(plate in gate.plateLines(), "Bước 3: biển số") },
            { assertFalse(gate.plateField("Vehicle Type").isNullOrEmpty(), "Bước 3: Vehicle Type") },
            { assertEquals(listOf(DASH, DASH), PLATE_FIELDS.drop(1).map(gate::plateField), "Bước 3: Driver, Vendor") },
            { assertNoSchedule() },
            { assertColor("#FFD230", block.paint.border, "Bước 4: viền khối") },
            { assertColor("#E17100", gate.unregisteredIconColor(), "Bước 4: icon cấm") },
            { assertColor("#973C00", gate.unregisteredTitleColor(), "Bước 4: chữ tiêu đề") },
            { assertColor("#E17100", button.paint.background, "Bước 4: nền nút") },
            { assertColor(WHITE, button.paint.color, "Bước 4: chữ nút") },
            { assertFalse(gate.hasSafetyPanel(), "Bước 4: khối thay cho giám sát 3 bước") },
            { assertDevText("SF_TCVEH_EN_UNREGISTERED", block.lines, 4, "chữ khối biển số chưa đăng ký") },
        )
        assertRecent(5, AMBER_TAG)

        gate.openRegistration()
        assertTrue(registration.waitForForm(OPEN_LIMIT), "Bước 6: tab Manual Registration mở")
        assertEquals(plate, registration.value(Field.PLATE), "Bước 6: biển số điền sẵn")
        registration.choose(Field.TYPE, "Truck")
        registration.type(Field.VENDOR, VENDOR)
        registration.type(Field.VALID_FROM, displayDate(today))
        registration.type(Field.VALID_TO, displayDate(FAR_DATE))
        registerVehicles(listOf(plate), 7) { registration.pressSubmit() }
        val old = topRow(area, unknown, 7)
        assertRow(old, 7, mapOf(VehicleLogPage.DECISION to "Denied", VehicleLogPage.SPRAYING to "N/A", VehicleLogPage.COMPLIANCE to "Not Performed"))
        assertReason(old, Reason.UNREGISTERED, 7)

        vehicle.openTab(Tab.VERIFICATION)
        boxes(8)
        val next = pass(area, plate, 8, "pass-2", FULL_PASS, stepShows(Step.ISOLATION, "2m 10s", 9), sameVehicle = true)
        assertStep(Step.PREWASH, Outcome.PASSED, 9)
        assertStep(Step.DISINFECTION, Outcome.PASSED, 9, "1m 05s")
        assertStep(Step.ISOLATION, Outcome.PASSED, 9, "2m 10s")
        assertCompliance("Passed", 9)
        assertEquals(null, gate.unregisteredBlock(), "Bước 9: không còn khối biển số chưa đăng ký")
        entryOf(area, next, 10, LATEST_ROWS)
        val both = entries(area, unknown, 10, LATEST_ROWS).sortedBy { it.time }
        assertEquals(2, both.size, "Bước 10: API có 2 lượt của biển vừa đăng ký")
        assertApiResults(both[1], 10, "Approved", "Passed", Outcome.PASSED, Outcome.PASSED, Outcome.PASSED)
        assertApiResults(both[0], 10, "Denied", "Not Performed")
        finishWithBlockers()
    }

    /** Điều kiện của TC vừa ghi pipeline chưa chạy vừa ghi đang chạy: test tự bật ở khu vực chưa chạy rồi tắt. */
    @Test
    @Tag("TCVEH_019") @Tag("NegativeCase")
    @DisplayName("TCVEH_019 Xe hết hạn đăng ký đến cổng: Denied lý do hết hạn, Not Performed, event Medium")
    fun TCVEH_019() {
        requireDevReady()
        val area = gateOf(GateSet.THREE_CAMERAS, running = null)
        val saved = requireVehicle(EXPIRED_PLATE)
        if (!saved.expired(today)) blocked(1, "xe ở $EXPIRED_PLATE cần Expired (Valid to đã qua)")
        val plate = saved.plate
        openModule()
        useRunningGate(area)
        val pass = pass(area, plate, 2, "pass", "Xe đã hết hạn đăng ký, không phun. Xác nhận lúc phiên đóng", plateShows(plate, 3))
        entryOf(area, pass, 3)
        assertNotApproved(3)
        val row = topRow(area, pass, 4)
        assertRow(row, 4, mapOf(VehicleLogPage.DECISION to "Denied", VehicleLogPage.COMPLIANCE to "Not Performed"))
        assertReason(row, Reason.EXPIRED, 4)
        assertEvent(pass, 5, "Medium")
        finishWithBlockers()
    }

    /** Bấm chuông đánh dấu đã đọc mọi event của tài khoản, nên chạy riêng. */
    @Test
    @Tag("TCVEH_020") @Tag("AccuracyAcceptanceCase")
    @DisplayName("TCVEH_020 Lượt đạt không hiện trong AI Events, không tăng chuông; biển chưa đăng ký có phun sinh event Medium, chuông tăng 1")
    fun TCVEH_020() {
        val area = flowGate()
        val plate = flowPlate()
        val unknown = newPlates("72B-3").single()
        openFlow(area)
        val board = eventBoard(1)
        val bell = EventBellPage()
        assertTrue(bell.open(), "Bước 1: hộp chuông mở")
        fun unread() = assertOk(EventApiClient(tokenOf()).use { it.unreadCount() }, 1, "API unread-count")
        assertTrue(vehicle.waitUntil { EventResponseSpec.count(unread()) == 0 && layout.bellBadgeText() == null }, "Bước 1: số chưa đọc về 0")
        assertEquals("{\"count\":0}", unread().body.filterNot(Char::isWhitespace), "Bước 1: body")
        bell.toggle()
        returnToGate(area, 2)

        val good = pass(area, plate, 2, "pass-1", "$OTHERS_STOPPED. $FULL_PASS", stepShows(Step.ISOLATION, "2m 10s", 2))
        Step.entries.forEach { assertStep(it, Outcome.PASSED, 2) }
        assertCompliance("Passed", 2)
        entryOf(area, good, 2)
        val scope = scopeOf(area, good)
        vehicle.waitUntil(EVENT_WINDOW) { layout.bellBadgeText() != null }
        val badge = unreadBadge(3)
        assertTrue(badge <= otherEvents(board, scope, 3).size, "Bước 3: chuông có ô đỏ số $badge trong 10 giây")
        assertNoEvent(board, scope, 4)
        requireNoOtherEvent(board, scope, 3)

        val bad = pass(area, unknown, 5, "pass-2", "Biển chưa đăng ký, có phun 30 giây. Xác nhận lúc phiên đóng",
            Live("Bước 6: chuông hiện số 1") {
                val shown = layout.bellBadgeText()
                if (shown != null && shown != "1") requireNoOtherEvent(board, scope, 6, unknown)
                shown == "1"
            })
        entryOf(area, bad, 5)
        assertEvent(bad, 6, "Medium")
        val ofBad = eventsOf(bad, 7)
        val rest = ownEvents(board, scope, 7).map(EventResponseSpec::id) - ofBad.map(EventResponseSpec::id).toSet()
        assertAll(
            { assertEquals(listOf("Medium"), ofBad.map(EventResponseSpec::severity), "Bước 7: event lượt 2") },
            { assertEquals(emptyList<String>(), rest, "Bước 7: ngoài event lượt 2, khu vực không có event mức Critical, High, Medium") },
        )
        requireNoOtherEvent(board, scope, 7, unknown)
        finishWithBlockers()
    }

    @Test
    @Tag("TCVEH_028") @Tag("HappyCase")
    @DisplayName("TCVEH_028 Bốn camera theo dõi 1 lượt chỉ ghi 1 dòng, hiện trong 5 giây; 50 dòng mỗi trang")
    fun TCVEH_028() {
        val area = flowGate()
        val plate = flowPlate()
        openFlow(area)
        if (!area.codes.all(gate::isTicked)) blocked(1, "cả 4 camera của khu vực cần được tick")
        openLog()
        val badge = accessLog.badgeCount()
        assertNotNull(badge, "Bước 1: badge có số")
        if (badge <= PAGE_SIZE) blocked(1, "nhật ký cần hơn $PAGE_SIZE lượt")
        val top = accessLog.firstRow()
        val pass = pass(area, plate, 2, "pass", FULL_PASS, Live("Bước 3: lượt vừa phát ở dòng đầu, Decision Approved, không F5") {
            val row = accessLog.firstRow()
            row != top && row?.first(VehicleLogPage.PLATE) == plate && row.first(VehicleLogPage.DECISION) == "Approved"
        })
        val entry = entryOf(area, pass, 3)
        val rows = accessLog.rows()
        assertAll(
            { assertTrue(isRowOf(rows.first(), pass, entry), "Bước 3: dòng đầu đúng giờ của lượt vừa phát") },
            { assertEquals(badge + 1, accessLog.badgeCount(), "Bước 3: badge tăng 1") },
            { assertTrue(top?.cells == rows.getOrNull(1)?.cells, "Bước 3: chỉ có 1 dòng mới, dòng đầu cũ xuống dòng 2") },
            { assertEquals(PAGE_SIZE, rows.size, "Bước 4: trang đầu có 50 dòng") },
        )
        assertTrue(accessLog.openNextPage(), "Bước 4: mở trang 2")
        val next = accessLog.rows()
        assertTrue(next.isNotEmpty() && next.none { row -> rows.any { it.cells == row.cells } }, "Bước 4: trang 2 có các lượt tiếp theo")
        finishWithBlockers()
    }

    private companion object {
        const val PAGE_SIZE = 50
        const val AFTER_MIDNIGHT = 65L
        const val ANSWER_LIMIT = 600_000L
        val START_WINDOW = LocalTime.of(23, 50)..LocalTime.of(23, 54)
        val PLATE_FIELDS = listOf("Vehicle Type", "Driver", "Vendor / Company")
    }
}
