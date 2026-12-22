package com.nextrobotics.swinefarm.tests.vehicle

import com.nextrobotics.swinefarm.api.client.EventApiClient
import com.nextrobotics.swinefarm.api.spec.EventResponseSpec
import com.nextrobotics.swinefarm.core.utils.TimeText
import com.nextrobotics.swinefarm.pages.common.EventBellPage
import com.nextrobotics.swinefarm.pages.vehicle.VehicleAccessPage.Box
import com.nextrobotics.swinefarm.pages.vehicle.VehicleAccessPage.Tab
import com.nextrobotics.swinefarm.pages.vehicle.VehicleGatePage.Step
import com.nextrobotics.swinefarm.pages.vehicle.VehicleLogPage
import com.nextrobotics.swinefarm.pages.vehicle.VehicleRegistrationPage.Field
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
import java.time.LocalTime

/** Đợt 4 (Hybrid): dev phát lượt xe. 016 và 020 đo số chuông nên chạy riêng (PB-012, PB-035). */
@Tag("TCVEH")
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
        val pass = pass(plate, 2, "pass", "Bắt đầu lúc 23:54. $FULL_PASS, trước 23:59")
        if (!pass.done.atZone(TimeText.VN_ZONE).toLocalDate().isEqual(day)) blocked(2, "lượt xong sau 00:00")
        assertBoxesUp(before, pass, 3, Box.TODAY)
        entryOf(area, pass, 3)
        val checkAt = day.plusDays(1).atStartOfDay(TimeText.VN_ZONE).toInstant().plusSeconds(AFTER_MIDNIGHT)
        val remaining = Duration.between(Instant.now(), checkAt).toMillis().coerceAtLeast(0)
        assertTrue(vehicle.waitUntil(remaining + LIVE_LIMIT) { !Instant.now().isBefore(checkAt) }, "Bước 4: chờ qua 00:01, không F5")
        assertEquals(Box.entries.associateWith { 0 }, vehicle.boxValues(), "Bước 4: 5 box về 0")
        openLog(5)
        val row = accessLog.rows().firstOrNull { it.first(VehicleLogPage.PLATE) == plate }
        assertNotNull(row, "Bước 5: lượt $plate vẫn trong nhật ký")
        assertEquals(displayDate(day), row.first(VehicleLogPage.TIME), "Bước 5: lượt ghi ngày hôm trước")
    }

    @Test
    @Tag("TCVEH_013") @Tag("E2ECase")
    @DisplayName("TCVEH_013 Xe đăng ký đạt đủ 3 bước: kết quả biển số, 3 bước đạt, Approved, nhật ký, không tự mở cổng")
    fun TCVEH_013() {
        val area = flowGate()
        val plate = flowPlate()
        val before = openFlow(area)
        val washed = pass(plate, 2, "prewash", "$WASHED. Xác nhận lúc xe rời khu rửa sơ bộ")
        assertTrue(within5s(washed) { gate.plateShown()?.lines?.contains(plate) == true }, "Bước 3: License Plate Result hiện $plate trong 5 giây")
        val shown = gate.plateShown()
        assertNotNull(shown, "Bước 3: có khung biển số")
        assertAll(
            { assertColor("#101828", shown.paint.background, "Bước 3: nền biển số") },
            { assertColor(WHITE, gate.plateTextColor(plate), "Bước 3: chữ biển số") },
            { assertEquals(listOf("Truck", DRIVER, VENDOR), PLATE_FIELDS.map(gate::plateField), "Bước 3: Vehicle Type, Driver, Vendor") },
            { listOf("Scheduled", "Whitelisted").forEach { assertPaint(GREEN_TAG, gate.plateTag(it), "Bước 3: nhãn $it") } },
            { assertColor(BLUE, gate.plateTextColor("View Details"), "Bước 3: link View Details") },
        )
        assertStep(Step.PREWASH, Outcome.PASSED, 4)
        val sprayed = pass(plate, 5, "disinfection", "$SPRAYED. Xác nhận lúc xe rời khu khử trùng")
        assertTrue(within5s(sprayed) { gate.step(Step.DISINFECTION)?.lines?.any { "1m 05s" in it } == true }, "Bước 5: khử trùng thực tế 1m 05s trong 5 giây")
        assertStep(Step.DISINFECTION, Outcome.PASSED, 5, "1m 00s", "1m 05s")
        assertColor("#00A63E", gate.step(Step.DISINFECTION)?.colors?.entries?.firstOrNull { "1m 05s" in it.key }?.value, "Bước 5: chữ thời gian thực tế")
        val isolated = pass(plate, 6, "isolation", "$ISOLATED. Xác nhận lúc xe rời khu cách ly")
        assertTrue(within5s(isolated) { gate.step(Step.ISOLATION)?.lines?.any { "2m 10s" in it } == true }, "Bước 6: cách ly thực tế 2m 10s trong 5 giây")
        assertBoxesUp(before, isolated, 8, Box.TODAY, Box.APPROVED)
        assertStep(Step.ISOLATION, Outcome.PASSED, 6, "2m 00s", "2m 10s")
        assertCompliance("Passed", 6)
        assertTrue(vehicle.waitUntil { gate.hasBanner("Entry APPROVED") }, "Bước 7: banner Entry APPROVED")
        confirm(7, "gate-stayed-closed", listOf(plate, "Hỏi người trực cổng. Chỉ xác nhận khi cổng vật lý không tự mở; cổng tự mở thì không xác nhận và báo lỗi"))
        assertRecent(isolated, 8, GREEN_TAG)
        assertDevShown("SF_TCVEH_EN_RECENT_PASSED", 8, "mô tả đạt đủ các bước")

        val whole = Pass(plate, washed.since, isolated.done)
        val row = topRow(area, whole, 9)
        assertRow(row, 9, mapOf(
            VehicleLogPage.DISINFECTION to "1m 05s", VehicleLogPage.SPRAYING to "Detected",
            VehicleLogPage.COMPLIANCE to "Passed", VehicleLogPage.DECISION to "Approved",
        ))
        assertReason(row, Reason.ALL_PASSED, 9)
        assertExtraColumns(row, Outcome.PASSED, Outcome.PASSED, 9)
        assertApiResults(entryOf(area, whole, 10), 10, "Approved", "Passed", Outcome.PASSED, Outcome.PASSED, Outcome.PASSED)
        finishWithBlockers()
    }

    @Test
    @Tag("TCVEH_014") @Tag("NegativeCase")
    @DisplayName("TCVEH_014 Khử trùng thiếu thời gian: 45s không đạt, Denied, event Critical")
    fun TCVEH_014() {
        val area = flowGate()
        val before = openFlow(area)
        val pass = pass(flowPlate(), 2, "pass", "$WASHED; phun khử trùng 45 giây; dừng trước khu cách ly. Xác nhận lúc phiên đóng")
        assertBoxesUp(before, pass, 4, Box.DENIED, Box.VIOLATIONS)
        assertStep(Step.PREWASH, Outcome.PASSED, 3)
        assertStep(Step.DISINFECTION, Outcome.FAILED, 3, "45s")
        assertCompliance("Failed", 3)
        assertRecent(pass, 4, RED_TAG, "15s")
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
    @DisplayName("TCVEH_015 Rửa sơ bộ thiếu một mặt xe: không đạt, Denied, event Critical")
    fun TCVEH_015() {
        val area = flowGate()
        val before = openFlow(area)
        val pass = pass(flowPlate(), 2, "pass", "$MISSED; dừng sau bước rửa sơ bộ. Xác nhận lúc phiên đóng")
        assertBoxesUp(before, pass, 4, Box.DENIED, Box.VIOLATIONS)
        assertStep(Step.PREWASH, Outcome.FAILED, 3)
        assertPending(Step.DISINFECTION, 3)
        assertPending(Step.ISOLATION, 3)
        assertCompliance("Failed", 3)
        assertRecent(pass, 4, RED_TAG)
        assertDevShown("SF_TCVEH_EN_RECENT_PREWASH", 4, "mô tả rửa sơ bộ thiếu vùng phun")
        val row = topRow(area, pass, 5)
        assertRow(row, 5, mapOf(VehicleLogPage.DISINFECTION to NO_SPRAY, VehicleLogPage.COMPLIANCE to "Failed", VehicleLogPage.DECISION to "Denied"))
        assertReason(row, Reason.PREWASH, 5)
        assertExtraColumns(row, Outcome.FAILED, null, 5)
        assertEvent(pass, 6, "Critical")
        assertApiResults(entryOf(area, pass, 7), 7, "Denied", "Failed", Outcome.FAILED)
        finishWithBlockers()
    }

    @Test
    @Tag("TCVEH_016") @Tag("NegativeCase")
    @DisplayName("TCVEH_016 Cách ly thiếu thời gian: 1m 30s không đạt, Denied, chuông tăng 1 trong 5 giây")
    fun TCVEH_016() {
        val area = flowGate()
        val before = openFlow(area)
        val unread = unreadBadge(1)
        val pass = pass(flowPlate(), 2, "pass", "$WASHED; $SPRAYED; ở khu cách ly 90 giây. Xác nhận lúc xe rời khu cách ly")
        assertTrue(within5s(pass) { unreadBadge(4) == unread + 1 }, "Bước 4: chuông tăng 1 trong 5 giây")
        assertBoxesUp(before, pass, 4, Box.DENIED, Box.VIOLATIONS)
        assertStep(Step.PREWASH, Outcome.PASSED, 3)
        assertStep(Step.DISINFECTION, Outcome.PASSED, 3, "1m 05s")
        assertStep(Step.ISOLATION, Outcome.FAILED, 3, "2m 00s", "1m 30s")
        assertCompliance("Failed", 3)
        assertRecent(pass, 4, RED_TAG, "30s")
        val row = topRow(area, pass, 5)
        assertRow(row, 5, mapOf(
            VehicleLogPage.DISINFECTION to "1m 05s", VehicleLogPage.SPRAYING to "Detected",
            VehicleLogPage.COMPLIANCE to "Failed", VehicleLogPage.DECISION to "Denied",
        ))
        assertReason(row, Reason.ISOLATION, 5)
        assertExtraColumns(row, Outcome.PASSED, Outcome.FAILED, 5)
        assertEvent(pass, 6, "Critical")
        val entry = entryOf(area, pass, 7)
        assertApiResults(entry, 7, "Denied", "Failed", Outcome.PASSED, Outcome.PASSED, Outcome.FAILED)
        devTexts("SF_TCVEH_LOG_ISOLATION_SECONDS", 7, "tên trường số giây cách ly")?.let { (field) ->
            assertEquals("90", entry.value(field), "Bước 7: số giây cách ly")
        }
        finishWithBlockers()
    }

    @Test
    @Tag("TCVEH_017") @Tag("HappyCase")
    @DisplayName("TCVEH_017 Xe máy chỉ qua rửa sơ bộ: đạt thì Approved không có event, không đạt thì Denied có event Critical")
    fun TCVEH_017() {
        val area = flowGate()
        val plate = requireConfig("SF_TCVEH_MOTORBIKE_PLATE")
        val saved = requireVehicle(plate)
        if (saved.status != "active" || !saved.vehicleType.equals("Motorbike", ignoreCase = true)) blocked(1, "xe $plate cần là Motorbike, Active")
        openFlow(area)
        val newBefore = newEvents(1)
        returnToGate(1)
        val good = pass(plate, 2, "pass-1", "$WASHED. Xác nhận lúc phiên đóng")
        assertTrue(within5s(good) { gate.hasBanner("Entry APPROVED") }, "Bước 3: banner Entry APPROVED")
        assertStep(Step.PREWASH, Outcome.PASSED, 3)
        listOf(Step.DISINFECTION, Step.ISOLATION).forEach { assertStep(it, Outcome.NOT_APPLICABLE, 3) }
        assertCompliance("Passed", 3)
        val first = topRow(area, good, 4)
        assertRow(first, 4, mapOf(
            VehicleLogPage.VEHICLE to "Motorbike", VehicleLogPage.DISINFECTION to NO_SPRAY, VehicleLogPage.SPRAYING to "N/A",
            VehicleLogPage.COMPLIANCE to "Passed", VehicleLogPage.DECISION to "Approved",
        ))
        assertExtraColumns(first, Outcome.PASSED, Outcome.NOT_APPLICABLE, 4)
        assertNoEvent(good, 5)
        assertTrue(newEvents(5) <= newBefore, "Bước 5: box New Events không tăng")
        returnToGate(6)

        val before = boxes(6)
        val bad = pass(plate, 6, "pass-2", "$MISSED. Xác nhận lúc phiên đóng")
        assertBoxesUp(before, bad, 7, Box.DENIED, Box.VIOLATIONS)
        assertStep(Step.PREWASH, Outcome.FAILED, 7)
        assertCompliance("Failed", 7)
        val second = topRow(area, bad, 8)
        assertRow(second, 8, mapOf(VehicleLogPage.COMPLIANCE to "Failed", VehicleLogPage.DECISION to "Denied"))
        assertReason(second, Reason.PREWASH, 8)
        assertEvent(bad, 9, "Critical")
        val both = entries(area, good, 10).sortedBy { it.time }
        assertEquals(2, both.size, "Bước 10: API có 2 lượt xe máy")
        assertApiResults(both[0], 10, "Approved", "Passed", Outcome.PASSED, Outcome.NOT_APPLICABLE, Outcome.NOT_APPLICABLE)
        assertApiResults(both[1], 10, "Denied", "Failed", Outcome.FAILED)
        finishWithBlockers()
    }

    @Test
    @Tag("TCVEH_018") @Tag("NegativeCase")
    @DisplayName("TCVEH_018 Biển chưa đăng ký: khối đăng ký, Denied; đăng ký xong lượt cũ giữ nguyên, lượt sau kiểm đủ 3 bước")
    fun TCVEH_018() {
        val area = flowGate()
        val plate = newPlates("72B-1").single()
        val before = openFlow(area)
        val unknown = pass(plate, 2, "pass-1", "Biển chưa đăng ký, không phun. Xác nhận lúc phiên đóng")
        assertTrue(within5s(unknown) { gate.unregisteredBlock() != null }, "Bước 4: khối biển số chưa đăng ký hiện trong 5 giây")
        assertBoxesUp(before, unknown, 5, Box.UNKNOWN)
        val block = gate.unregisteredBlock()
        val button = gate.unregisteredButton()
        assertNotNull(block, "Bước 4: có khối biển số chưa đăng ký")
        assertNotNull(button, "Bước 4: có nút đến tab đăng ký")
        assertAll(
            { assertTrue(gate.plateShown()?.lines?.contains(plate) == true, "Bước 3: biển số") },
            { assertFalse(gate.plateField("Vehicle Type").isNullOrEmpty(), "Bước 3: Vehicle Type") },
            { assertEquals(listOf(DASH, DASH), PLATE_FIELDS.drop(1).map(gate::plateField), "Bước 3: Driver, Vendor") },
            { listOf("Not Scheduled", "Not Whitelisted").forEach { assertNotNull(gate.plateTag(it), "Bước 3: nhãn $it") } },
            { assertColor("#FFD230", block.paint.border, "Bước 4: viền khối") },
            { assertColor("#E17100", gate.unregisteredIconColor(), "Bước 4: icon cấm") },
            { assertColor("#973C00", gate.unregisteredTitleColor(), "Bước 4: chữ tiêu đề") },
            { assertColor("#E17100", button.paint.background, "Bước 4: nền nút") },
            { assertColor(WHITE, button.paint.color, "Bước 4: chữ nút") },
            { assertFalse(gate.hasSafetyPanel(), "Bước 4: khối thay cho giám sát 3 bước") },
            { assertDevText("SF_TCVEH_EN_UNREGISTERED", block.lines, 4, "chữ khối biển số chưa đăng ký") },
        )
        assertRecent(unknown, 5, AMBER_TAG)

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
        val next = pass(plate, 8, "pass-2", FULL_PASS)
        assertTrue(within5s(next) { gate.step(Step.ISOLATION)?.lines?.any { "2m 10s" in it } == true }, "Bước 9: cách ly thực tế 2m 10s")
        assertStep(Step.PREWASH, Outcome.PASSED, 9)
        assertStep(Step.DISINFECTION, Outcome.PASSED, 9, "1m 05s")
        assertStep(Step.ISOLATION, Outcome.PASSED, 9, "2m 10s")
        assertCompliance("Passed", 9)
        assertEquals(null, gate.unregisteredBlock(), "Bước 9: không còn khối biển số chưa đăng ký")
        entryOf(area, next, 10)
        val both = entries(area, unknown, 10).sortedBy { it.time }
        assertEquals(2, both.size, "Bước 10: API có 2 lượt của $plate")
        assertApiResults(both[1], 10, "Approved", "Passed", Outcome.PASSED, Outcome.PASSED, Outcome.PASSED)
        assertApiResults(both[0], 10, "Denied", "Not Performed")
        finishWithBlockers()
    }

    /** Điều kiện của TC vừa ghi pipeline chưa chạy vừa ghi đang chạy: test tự bật ở khu vực chưa chạy rồi tắt. */
    @Test
    @Tag("TCVEH_019") @Tag("NegativeCase")
    @DisplayName("TCVEH_019 Xe hết hạn đăng ký: Not Whitelisted, Denied, Not Performed, event Medium")
    fun TCVEH_019() {
        requireDevReady()
        val area = gateOf(GateSet.THREE_CAMERAS)
        startLimit()
        val plate = requireConfig("SF_TCVEH_EXPIRED_PLATE")
        if (requireVehicle(plate).status != "expired") blocked(1, "xe $plate cần Expired")
        val drawn = area.codes.dropLast(1)
        openModule()
        chooseZone(area)
        tickOnly(area, *drawn.toTypedArray())
        keepStopped(area)
        gate.pressStartZone()
        drawn.forEach { assertTrue(waitRunning(it, true, 1), "Bước 1: pipeline của $it chạy") }
        val pass = pass(plate, 2, "pass", "Xe đã hết hạn đăng ký, không phun. Xác nhận lúc phiên đóng")
        assertTrue(within5s(pass) { gate.plateTag("Not Whitelisted") != null }, "Bước 3: nhãn Not Whitelisted")
        assertEquals(true, gate.plateTag("Not Whitelisted")?.color?.isRed, "Bước 3: nhãn Not Whitelisted màu đỏ")
        val row = topRow(area, pass, 4)
        assertRow(row, 4, mapOf(VehicleLogPage.DECISION to "Denied", VehicleLogPage.COMPLIANCE to "Not Performed"))
        assertReason(row, Reason.EXPIRED, 4)
        assertEvent(pass, 5, "Medium")
        finishWithBlockers()
    }

    /** Bấm chuông đánh dấu đã đọc mọi event của tài khoản, nên chạy riêng. */
    @Test
    @Tag("TCVEH_020") @Tag("AccuracyAcceptanceCase")
    @DisplayName("TCVEH_020 Lượt đạt không sinh event và không tăng chuông; biển chưa đăng ký có phun sinh event Medium")
    fun TCVEH_020() {
        val area = flowGate()
        val plate = flowPlate()
        val unknown = newPlates("72B-3").single()
        openFlow(area)
        val newBefore = newEvents(1)
        val bell = EventBellPage()
        assertTrue(bell.open(), "Bước 1: hộp chuông mở")
        fun unread() = assertOk(EventApiClient(tokenOf()).use { it.unreadCount() }, 1, "API unread-count")
        assertTrue(vehicle.waitUntil { EventResponseSpec.count(unread()) == 0 && layout.bellBadgeText() == null }, "Bước 1: số chưa đọc về 0")
        assertEquals("{\"count\":0}", unread().body.filterNot(Char::isWhitespace), "Bước 1: body")
        bell.toggle()
        returnToGate(2)
        if (gate.selectedZone() != area.zone) chooseZone(area, 2)

        val good = pass(plate, 2, "pass-1", FULL_PASS)
        assertTrue(within5s(good) { gate.step(Step.ISOLATION)?.lines?.any { "2m 10s" in it } == true }, "Bước 2: khối giám sát hiện lượt $plate")
        Step.entries.forEach { assertStep(it, Outcome.PASSED, 2) }
        assertCompliance("Passed", 2)
        entryOf(area, good, 2)
        assertFalse(vehicle.waitUntil(EVENT_WINDOW) { layout.bellBadgeText() != null }, "Bước 3: chuông không có số trong 10 giây")
        assertNoEvent(good, 4)
        assertTrue(newEvents(4) <= newBefore, "Bước 4: box New Events không tăng")

        val bad = pass(unknown, 5, "pass-2", "Biển chưa đăng ký, có phun 30 giây. Xác nhận lúc phiên đóng")
        assertTrue(within5s(bad) { layout.bellBadgeText() == "1" }, "Bước 6: chuông hiện số 1 trong 5 giây")
        entryOf(area, bad, 5)
        assertEvent(bad, 6, "Medium")
        assertAll(
            { assertEquals(listOf("Medium"), eventsOf(bad, 7).map { EventResponseSpec.severity(it) }, "Bước 7: event lượt 2") },
            { assertEquals(0, eventsOf(good, 7).size, "Bước 7: lượt 1 không có event") },
        )
        finishWithBlockers()
    }

    @Test
    @Tag("TCVEH_028") @Tag("HappyCase")
    @DisplayName("TCVEH_028 Bốn camera theo dõi 1 lượt chỉ ghi 1 dòng, hiện trong 5 giây; 50 dòng mỗi trang")
    fun TCVEH_028() {
        val area = flowGate()
        val plate = flowPlate()
        openFlow(area)
        if (area.codes.any { gate.camera(it)?.checked != true }) blocked(1, "cả 4 camera của khu vực cần được tick")
        openLog()
        val badge = accessLog.badgeCount()
        assertNotNull(badge, "Bước 1: badge có số")
        if (badge <= PAGE_SIZE) blocked(1, "nhật ký cần hơn $PAGE_SIZE lượt")
        val top = accessLog.firstRow()
        val pass = pass(plate, 2, "pass", FULL_PASS)
        val arrived = within5s(pass) {
            val row = accessLog.firstRow()
            row != top && row?.first(VehicleLogPage.PLATE) == plate && row.first(VehicleLogPage.DECISION) == "Approved"
        }
        assertTrue(arrived, "Bước 3: lượt $plate ở dòng đầu, Decision Approved trong 5 giây, không F5")
        entryOf(area, pass, 3)
        val rows = accessLog.rows()
        assertAll(
            { assertEquals(badge + 1, accessLog.badgeCount(), "Bước 3: badge tăng 1") },
            { assertEquals(top?.cells, rows.getOrNull(1)?.cells, "Bước 3: chỉ có 1 dòng mới, dòng đầu cũ xuống dòng 2") },
            { assertEquals(PAGE_SIZE, rows.size, "Bước 4: trang đầu có 50 dòng") },
        )
        assertTrue(accessLog.openNextPage(), "Bước 4: mở trang 2")
        val next = accessLog.rows()
        assertTrue(next.isNotEmpty() && next.none { row -> rows.any { it.cells == row.cells } }, "Bước 4: trang 2 có các lượt tiếp theo")
    }

    private companion object {
        const val PAGE_SIZE = 50
        const val AFTER_MIDNIGHT = 65L
        val START_WINDOW = LocalTime.of(23, 50)..LocalTime.of(23, 54)
        val PLATE_FIELDS = listOf("Vehicle Type", "Driver", "Vendor / Company")
    }
}
