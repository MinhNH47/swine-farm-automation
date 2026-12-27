package com.nextrobotics.swinefarm.tests.vehicle

import com.nextrobotics.swinefarm.api.spec.CameraListSpec
import com.nextrobotics.swinefarm.api.spec.VehicleLogSpec
import com.nextrobotics.swinefarm.core.utils.TimeText
import com.nextrobotics.swinefarm.pages.vehicle.VehicleAccessPage
import com.nextrobotics.swinefarm.pages.vehicle.VehicleAccessPage.Box
import com.nextrobotics.swinefarm.pages.vehicle.VehicleAccessPage.Tab
import com.nextrobotics.swinefarm.pages.vehicle.VehicleGatePage
import com.nextrobotics.swinefarm.pages.vehicle.VehicleGatePage.Duration
import com.nextrobotics.swinefarm.pages.vehicle.VehicleGatePage.Panel
import com.nextrobotics.swinefarm.pages.vehicle.VehicleGatePage.Step
import com.nextrobotics.swinefarm.pages.vehicle.VehicleRegistrationPage
import com.nextrobotics.swinefarm.pages.vehicle.VehicleZoneDialog.Type
import com.nextrobotics.swinefarm.tests.support.below
import com.nextrobotics.swinefarm.tests.support.leftOf
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import org.junit.jupiter.api.function.Executable
import kotlin.math.abs

/** Đợt 1a: tab Vehicle Verification, chỉ xem. Không TC nào ở đây bật pipeline hay lưu cấu hình. */
@Tag("TCVEH")
class VehicleVerificationTest : VehicleTestSupport() {

    @Test
    @Tag("TCVEH_001") @Tag("HappyCase")
    @DisplayName("TCVEH_001 Bố cục EN: tiêu đề không icon, 5 box, 3 tab, 2 cột và các thành phần đã bỏ")
    fun TCVEH_001() {
        openModule()
        boxes(3)
        assertTrue(gate.waitForPanel(Panel.RECENT, OPEN_LIMIT), "Bước 5: khối Recent results hiện")
        vehicle.waitUntil { vehicle.tabs().firstOrNull()?.underline?.matches(BLUE) == true } // chờ hết hiệu ứng (PB-009)
        val states = Box.entries.associateWith(vehicle::box)
        val tabs = vehicle.tabs()
        val setup = gate.panelBox(Panel.SETUP)
        val plate = gate.panelBox(Panel.PLATE)
        val live = gate.panelBox(Panel.LIVE)
        val recent = gate.panelBox(Panel.RECENT)
        val shown = vehicle.shownText()
        assertAll(
            { assertFalse(vehicle.titleHasIcon(), "Bước 2: tiêu đề không có icon") },
            { assertEquals(VehicleAccessPage.SUBTITLE_EN, vehicle.subtitle(), "Bước 2: phụ đề") },
            { BOX_COLORS.forEach { (box, colors) ->
                val state = states[box]
                assertNotNull(state, "Bước 3: box ${box.label} có nhãn, số và icon")
                assertColor(colors.first, state.color, "Bước 3: số ${box.label}")
                assertColor(colors.first, state.iconColor, "Bước 3: icon ${box.label}")
                assertColor(colors.second, state.iconBackground, "Bước 3: nền icon ${box.label}")
                assertTrue(state.iconOnRight, "Bước 3: icon ${box.label} ở góc phải")
            } },
            { assertTrue(Box.entries.map { states[it]?.position }.zipWithNext().all { (left, right) -> leftOf(left, right) }, "Bước 3: 5 box đúng thứ tự") },
            { assertEquals(Tab.entries.map { it.en }, tabs.map { it.text }, "Bước 4: 3 tab") },
            { assertColor(BLUE, tabs.first().color, "Bước 4: chữ tab đang chọn") },
            { assertColor(BLUE, tabs.first().underline, "Bước 4: gạch dưới tab đang chọn") },
            { assertTrue(tabs.drop(1).none { it.color.matches(BLUE) }, "Bước 4: chỉ tab đầu đang chọn") },
            { assertTrue(below(plate, setup), "Bước 5: License Plate Result dưới Vehicle Gate Setup") },
            { assertTrue(below(gate.safetyBox(), plate) || gate.unregisteredBlock() != null, "Bước 5: khối giám sát 3 bước hoặc khối biển chưa đăng ký ở cuối cột trái") },
            { assertTrue(leftOf(setup, live), "Bước 5: Live Gate Monitoring ở cột phải") },
            { assertTrue(below(recent, live), "Bước 5: Recent results dưới Live Gate Monitoring") },
            { assertFalse("Avg Disinfection Time" in shown, "Bước 6: không có box Avg Disinfection Time") },
            { assertFalse(vehicle.hasButtonNamed("Test Camera"), "Bước 6: không có nút Test Camera") },
            { assertFalse(vehicle.hasStepBar(), "Bước 6: không có thanh bước") },
            { assertFalse("Farm" in vehicle.fieldLabels(), "Bước 6: không có ô Farm") },
        )
    }

    @Test
    @Tag("TCVEH_002") @Tag("AccuracyAcceptanceCase")
    @DisplayName("TCVEH_002 Số 5 box bằng số đếm nhật ký hôm nay giờ Việt Nam và không đổi khi sang trang 2")
    fun TCVEH_002() {
        openModule()
        // Lượt xe có thể đến giữa lúc đọc web và API: chỉ so khi box giống nhau trước và sau khi gọi API.
        var day = today
        var shown = boxes(1)
        var entries = emptyList<VehicleLogSpec.Entry>()
        val stable = vehicle.waitUntil {
            day = today
            shown = boxes(1)
            entries = VehicleLogSpec.entries(assertOk(api { log(LOG_LIMIT) }, 2, "API nhật ký"))
            shown == vehicle.boxValues()
        }
        if (!stable) blocked(2, "có lượt xe đến liên tục, chưa chụp được số ổn định")
        if (day != today) blocked(2, "qua 00:00 trong lúc đọc nên 5 box đã đếm lại, cần chạy lại")
        if (entries.any { it.date == null }) blocked(2, "chưa nhận ra giờ lượt xe trong response nhật ký")
        if (entries.size >= LOG_LIMIT && entries.none { it.date?.isBefore(day) == true }) blocked(2, "hôm nay có hơn $LOG_LIMIT lượt, API không trả đủ để đếm")
        val passes = entries.filter { it.date == day }
        assertEquals(passes.size, shown[Box.TODAY], "Bước 2: Vehicles Today bằng số lượt hôm nay")
        assertAll(
            { assertEquals(passes.count { it.decision.equals("Approved", ignoreCase = true) }, shown[Box.APPROVED], "Bước 3: Approved Entries") },
            { assertEquals(passes.count { it.decision.equals("Denied", ignoreCase = true) }, shown[Box.DENIED], "Bước 3: Denied Entries") },
            { assertEquals(passes.count { it.compliance == "Failed" }, shown[Box.VIOLATIONS], "Bước 4: Disinfection Violations") },
        )
        if (passes.any { it.plate.isNullOrBlank() }) block("Bước 4 cần dev cho biết trường biển số và giá trị của lượt không đọc được biển trong response nhật ký")
        else assertEquals(passes.count { it.plate.equals(UNREAD_PLATE, ignoreCase = true) }, shown[Box.UNKNOWN], "Bước 4: Unknown Plates")
        openLog(5)
        if (accessLog.nextPageEnabled()) {
            val before = vehicle.boxValues()
            assertTrue(accessLog.openNextPage(), "Bước 5: mở trang 2 của nhật ký")
            assertEquals(before, vehicle.boxValues(), "Bước 5: 5 box không đổi khi tải trang 2")
        } else {
            block("Bước 5 cần nhật ký có trang 2")
        }
        finishWithBlockers()
    }

    @Test
    @Tag("TCVEH_004") @Tag("HappyCase")
    @DisplayName("TCVEH_004 Chưa chọn khu vực: ô Camera khóa, có gợi ý, 2 nút pipeline không bấm được")
    fun TCVEH_004() {
        openModule()
        boxes(1)
        assertTrue(gate.waitForPanel(Panel.SETUP, OPEN_LIMIT), "Bước 1: khối thiết lập hiện")
        assertTrue(gate.zoneIsUnset(), "Bước 1: dropdown Zone chưa chọn khu vực")
        val camera = gate.cameraField()
        val hint = gate.hint()
        val start = gate.startZone()
        val stop = gate.stopZone()
        assertNotNull(camera, "Bước 2: có ô Camera")
        assertNotNull(hint, "Bước 2: có khung gợi ý")
        assertNotNull(start, "Bước 2: có nút Start")
        assertNotNull(stop, "Bước 2: có nút Stop")
        assertAll(
            { assertTrue(gate.hasZoneLabel("Zone"), "Bước 1: nhãn Zone") },
            { assertDevText("SF_TCVEH_EN_ZONE_HINT", listOf(gate.selectedZone()), 1, "chữ dropdown khi chưa chọn") },
            { assertFalse(camera.enabled, "Bước 2: ô Camera khóa") },
            { assertDevText("SF_TCVEH_EN_CAMERA_HINT", listOf(camera.text), 2, "chữ ô Camera khi khóa") },
            { assertColor("#F9FAFB", hint.paint.background, "Bước 2: nền khung gợi ý") },
            { assertDevText("SF_TCVEH_EN_GATE_HINT", listOf(hint.lines.joinToString(" ")), 2, "chữ khung gợi ý") },
            { assertColor("#F3F4F6", camera.paint.background, "Bước 3: nền ô Camera") },
            { assertColor("#8EC5FF", start.paint.background, "Bước 3: nền nút Start") },
            { assertColor("#F3F4F6", stop.paint.background, "Bước 3: nền nút Stop") },
            { assertColor("#99A1AF", stop.paint.color, "Bước 3: chữ nút Stop") },
        )
        val before = gate.setupLines()
        val writes = writesDuring {
            gate.pressStartZone()
            gate.pressStopZone()
        }
        assertAll(
            { assertFalse(start.enabled || stop.enabled, "Bước 4: 2 nút không bấm được") },
            { assertEquals(emptyList<String>(), writes, "Bước 4: bấm nút không gửi request") },
            { assertEquals(before, gate.setupLines(), "Bước 4: khối thiết lập không đổi") },
        )
        finishWithBlockers()
    }

    @Test
    @Tag("TCVEH_005") @Tag("HappyCase")
    @DisplayName("TCVEH_005 Chọn khu vực hiện 4 camera, ô Camera đếm số đã tick, chọn tất cả, khớp API")
    fun TCVEH_005() {
        val area = gateOf(GateSet.FOUR_CAMERAS)
        openModule()
        chooseZone(area)
        val rows = area.codes.associateWith(gate::camera)
        assertAll(
            { assertTrue(vehicle.shows(VehicleGatePage.CAMERAS_TITLE), "Bước 1: tiêu đề Cameras in this area") },
            { assertFalse(gate.camerasOfferRole(), "Bước 1: không có ô chọn vai trò camera") },
            { area.cameras.zip(GateSet.FOUR_CAMERAS.drawn).forEach { (camera, drawn) ->
                val code = camera.identity.orEmpty()
                val row = rows[code]
                assertNotNull(row, "Bước 2: có dòng $code")
                assertTrue(row.lines.any { it == camera.name }, "Bước 2: dòng $code có tên camera")
                assertTrue(row.canDraw, "Bước 2: dòng $code có nút Draw zone")
                if (drawn) assertTrue(row.lines.any { ZONE_COUNT.containsMatchIn(it) && code in it }, "Bước 2: dòng $code ghi mã và số vùng")
            } },
            { assertTrue(gate.grayNotesBelowCameras().isNotEmpty(), "Bước 2: có dòng ghi chú chữ xám dưới danh sách") },
        )
        val undrawn = area.codes.last()
        val status = rows[undrawn]?.lines.orEmpty().firstOrNull { undrawn in it }?.substringAfter("·", "")?.trim().orEmpty()
        assertAll(
            { assertTrue(status.isNotEmpty() && !ZONE_COUNT.containsMatchIn(status), "Bước 3: dòng $undrawn ghi chưa vẽ vùng") },
            { assertColor("#E17100", gate.textColorInCamera(undrawn, status), "Bước 3: chữ chưa vẽ vùng") },
            { assertDevText("SF_TCVEH_EN_NO_ZONE", listOf(status), 3, "chữ chưa vẽ vùng") },
        )
        tickOnly(area, area.codes.first())
        assertEquals("1 of 4 selected", gate.cameraField()?.text, "Bước 4: ô Camera")
        assertDevText("SF_TCVEH_EN_SELECT_ALL", listOfNotNull(gate.selectAllText()), 5, "chữ link chọn tất cả")
        gate.selectAll()
        assertTrue(vehicle.waitUntil { area.codes.all(gate::isTicked) }, "Bước 5: cả 4 camera được tick")
        assertEquals("4 of 4 selected", gate.cameraField()?.text, "Bước 5: ô Camera")
        val api = assertOk(api { areaCameras(area.zone) }, 6, "API camera của khu vực")
        assertEquals(area.codes.toSet(), CameraListSpec.cameras(api).map { it.identity }.toSet(), "Bước 6: API khớp 4 camera")
        assertEquals(4, gate.cameraCount(), "Bước 6: danh sách trên trang có 4 camera")
        finishWithBlockers()
    }

    @Test
    @Tag("TCVEH_007") @Tag("NegativeCase")
    @DisplayName("TCVEH_007 Thời gian khử trùng (phút) không nhận 0, số âm, số thập phân, chữ, ký tự đặc biệt, để trống")
    fun TCVEH_007() {
        val area = gateOf(GateSet.THREE_CAMERAS)
        val original = disinfectionSeconds(area, 1)
        keepDisinfection(area, wholeMinutes(original, 1))
        openModule()
        chooseZone(area)
        val before = gate.duration(Duration.DISINFECTION)
        assertNotNull(before, "Bước 1: khối thời gian khử trùng hiện")
        val applied = before.lines.filter(APPLIED_TIME::containsMatchIn)
        assertTrue(applied.isNotEmpty(), "Bước 1: có dòng thời gian đang áp dụng")
        val errors = mutableListOf<String>()
        INVALID_NUMBERS.forEach { value ->
            gate.typeDuration(Duration.DISINFECTION, value)
            val writes = writesDuring { gate.pressSaveDuration(Duration.DISINFECTION) }
            val state = gate.duration(Duration.DISINFECTION)
            assertNotNull(state, "Bước 2: khối thời gian còn hiện sau khi nhập \"$value\"")
            assertAll(
                { assertEquals(emptyList<String>(), writes, "Bước 2: \"$value\" không gửi request lưu") },
                { assertEquals(original, disinfectionSeconds(area, 2), "Bước 2: \"$value\" không được lưu") },
                { assertTrue(state.error != null || state.save?.enabled == false, "Bước 2: \"$value\" báo lỗi tại ô hoặc Save không bấm được") },
                { assertFalse(state.value.any { it.isLetter() || it in "@#" }, "Bước 2: ô số không nhận \"$value\"") },
            )
            state.error?.takeUnless { it.native }?.let { errors += it.text }
            assertEquals(applied, state.lines.filter(APPLIED_TIME::containsMatchIn), "Bước 3: dòng đang áp dụng giữ nguyên sau \"$value\"")
        }
        if (errors.isNotEmpty()) assertDevText("SF_TCVEH_EN_DURATION_ERRORS", errors.distinct(), 2, "chữ lỗi tại ô")
        finishWithBlockers()
    }

    @Test
    @Tag("TCVEH_011") @Tag("HappyCase")
    @DisplayName("TCVEH_011 Live Gate Monitoring khi chưa chọn, chọn 1 và 2 camera")
    fun TCVEH_011() {
        val area = gateOf(GateSet.THREE_CAMERAS)
        val (first, second) = area.codes
        openModule()
        assertTrue(gate.waitForPanel(Panel.LIVE, OPEN_LIMIT), "Bước 1: khối Live Gate Monitoring hiện")
        if (!gate.zoneIsUnset()) gate.clearZone()
        val idle = gate.idleFrame()
        assertNotNull(idle, "Bước 2: có khung tối")
        assertAll(
            { assertColor("#101828", idle.paint.background, "Bước 2: nền khung") },
            { assertTrue(idle.hasIcon, "Bước 2: icon camera") },
            { assertTrue(idle.lines.isNotEmpty(), "Bước 2: chữ hướng dẫn chọn camera") },
            { assertEquals(DASH, gate.liveHeader(), "Bước 2: góc phải đầu khối") },
        )
        chooseZone(area, 3)
        tickOnly(area, first)
        assertTrue(vehicle.waitUntil { gate.showsZone(first, area.codes) }, "Bước 4: ô video của $first có vùng phương tiện")
        val tile = gate.tile(first, area.codes)
        assertNotNull(tile, "Bước 4: có ô video của $first")
        assertAll(
            { assertEquals("$first — ${area.zone}", gate.liveHeader(), "Bước 4: góc phải đầu khối") },
            { assertTrue("LIVE" in tile.lines, "Bước 4: nhãn LIVE") },
            { assertColor("#FB2C36", tile.dot, "Bước 4: chấm LIVE") },
            { assertTrue("Vehicle zone" in tile.lines, "Bước 4: nhãn Vehicle zone") },
            { assertTrue(tile.zoneDashed, "Bước 4: vùng viền đứt") },
            { assertColor("#3B82F6", tile.zoneStroke, "Bước 4: viền vùng") },
            { assertColor(BLUE, tile.zoneLabel?.background, "Bước 4: nền nhãn vùng") },
            { assertColor(WHITE, tile.zoneLabel?.color, "Bước 4: chữ nhãn vùng") },
            { assertEquals(first, tile.lines.dropLast(1).lastOrNull(), "Bước 4: mã camera bên trái thanh dưới") },
            { assertTrue(tile.lines.last().matches(CLOCK_TEXT), "Bước 4: giờ hh:mm:ss bên phải thanh dưới") },
        )
        gate.setCamera(second, true)
        assertTrue(vehicle.waitUntil { gate.showsTile(second, area.codes) }, "Bước 5: có ô video của $second")
        assertAll(
            { assertTrue(leftOf(gate.tile(first, area.codes)?.box, gate.tile(second, area.codes)?.box), "Bước 5: 2 ô video cạnh nhau") },
            { assertTrue(first in gate.liveHeader() && second in gate.liveHeader(), "Bước 5: đầu khối liệt kê mã 2 camera") },
        )
    }

    @Test
    @Tag("TCVEH_012") @Tag("HappyCase")
    @DisplayName("TCVEH_012 License Plate Result khi chưa có lượt xe không tự điền biển số")
    fun TCVEH_012() {
        val area = gateOf(GateSet.THREE_CAMERAS)
        openModule()
        chooseZone(area)
        assertTrue(vehicle.waitUntil { VehicleGatePage.NO_RESULT in gate.panelLines(Panel.PLATE) }, "Bước 2: dòng No recognition result yet")
        val lines = gate.panelLines(Panel.PLATE)
        assertAll(
            { assertTrue(VehicleGatePage.NO_RESULT_NOTE in lines, "Bước 2: câu giải thích") },
            { assertTrue(gate.plateShown() == null && lines.none(PLATE_TEXT::containsMatchIn), "Bước 2: không có biển số") },
            { assertColor("#99A1AF", gate.plateTextColor(VehicleGatePage.NO_RESULT_NOTE), "Bước 3: chữ câu giải thích") },
        )
    }

    @Test
    @Tag("TCVEH_021") @Tag("HappyCase")
    @DisplayName("TCVEH_021 Recent results: 5 lượt mới nhất của khu vực, ngày giờ, nhãn, làm mới, khớp API")
    fun TCVEH_021() {
        val area = gateOf(GateSet.THREE_CAMERAS)
        val available = VehicleLogSpec.entries(assertOk(api { log(LOG_LIMIT, area.areaId) }, 1, "API nhật ký của khu vực"))
        if (available.size < 6) blocked(1, "khu vực cần ít nhất 6 lượt")
        openModule()
        assertTrue(gate.waitForPanel(Panel.RECENT, OPEN_LIMIT), "Bước 1: khối Recent results hiện")
        if (!gate.zoneIsUnset()) gate.clearZone()
        val message = gate.panelLines(Panel.RECENT).lastOrNull().orEmpty()
        assertAll(
            { assertNotEquals(Panel.RECENT.en, message, "Bước 1: có dòng yêu cầu chọn khu vực") },
            { assertTrue(gate.recentMessageColor(message)?.isGray == true, "Bước 1: dòng yêu cầu chữ xám") },
            { assertDevText("SF_TCVEH_EN_RECENT_HINT", listOf(message), 1, "chữ yêu cầu chọn khu vực") },
        )
        chooseZone(area, 2)
        assertAll(
            { assertTrue(gate.recentHasTitleIcon(), "Bước 2: icon ở đầu khối") },
            { assertColor(GRAY_TEXT, gate.refreshIconColor(), "Bước 2: icon nút làm mới") },
        )
        fun entries() = VehicleLogSpec.entries(assertOk(api { log(RECENT_LIMIT, area.areaId) }, 4, "API 5 lượt gần nhất"))
        var expected = entries()
        if (expected.any { it.time == null || it.plate == null }) blocked(4, "chưa nhận ra biển số hoặc giờ trong response nhật ký")
        fun rowsMatch(): Boolean {
            val rows = gate.recentLines()
            expected = entries()
            return rows.size == expected.size && rows.zip(expected).all { (lines, entry) ->
                val time = entry.time
                entry.plate in lines && time != null && lines.windowed(2).any { it == TimeText.vietnamLines(time) }
            }
        }
        assertTrue(vehicle.waitUntil { rowsMatch() }, "Bước 3, 4: 5 dòng mới nhất ở trên, có biển số, ngày trên giờ dưới, khớp API")
        assertAll(gate.recentRows().zip(expected).flatMapIndexed { index, (row, entry) ->
            val tag = when {
                entry.registered == null -> null
                entry.registered == false -> AMBER_TAG
                entry.compliance == "Passed" -> GREEN_TAG
                entry.compliance == "Failed" -> RED_TAG
                else -> null
            }
            if (tag == null) block("Bước 3 dòng ${index + 1}: API không cho biết xe đã đăng ký hay chưa, hoặc xe đã đăng ký không có kết quả khử trùng")
            listOf(
                Executable { assertTrue(row.hasImage, "Bước 3: dòng ${index + 1} có ảnh thu nhỏ") },
                Executable { if (tag != null) assertPaint(tag, row.badgePaint, "Bước 3: nhãn kết quả dòng ${index + 1}") },
                Executable {
                    val description = row.lines.filterNot { it == entry.plate || it == row.badge || it.matches(DATE_TEXT) || it.matches(CLOCK_TEXT) }
                    assertTrue(description.isNotEmpty(), "Bước 3: dòng ${index + 1} có mô tả")
                },
            )
        })
        assertDevShown("SF_TCVEH_EN_RECENT_LABELS", 3, "nhãn đạt, không đạt, chưa đăng ký")
        // Bấm hai lần: request tự cập nhật của trang khó trùng cả hai lần nên không làm nút hỏng thành đạt.
        repeat(2) {
            val refresh = gate.refreshRecent()
            assertNotNull(refresh, "Bước 5: Refresh gửi GET /api/vehicle-access/log")
            assertAll(
                { assertEquals(area.areaId, refresh.areaId, "Bước 5: areaId của request") },
                { assertEquals(200, refresh.status, "Bước 5: HTTP status") },
            )
        }
        finishWithBlockers()
    }

    @Test
    @Tag("TCVEH_022") @Tag("HappyCase")
    @DisplayName("TCVEH_022 Hộp Draw zone: 4 loại vùng, thêm, khép, kéo, xóa đỉnh, xóa vùng; Cancel và X không lưu")
    fun TCVEH_022() {
        val area = gateOf(GateSet.THREE_CAMERAS)
        val camera = area.cameras.last()
        val code = camera.identity.orEmpty()
        keepZones(code)
        openModule()
        chooseZone(area)
        val rowBefore = gate.camera(code)?.lines
        gate.openZones(code)
        assertTrue(dialog.waitForOpen(), "Bước 1: hộp Draw zone mở")
        val lines = zoneDialog.lines()
        val save = zoneDialog.save()
        val types = zoneDialog.typeNames()
        val dots = zoneDialog.typeDots()
        assertNotNull(save, "Bước 2: có nút lưu")
        assertAll(
            { assertTrue(dialog.isCentered(), "Bước 1: hộp giữa màn hình") },
            { assertTrue(dialog.coversPage(), "Bước 1: nền trang phủ tối") },
            { assertEquals("Draw camera zones", zoneDialog.title(), "Bước 2: tiêu đề") },
            { assertTrue("$code — ${camera.name}" in lines, "Bước 2: dòng phụ mã và tên camera") },
            { assertTrue(zoneDialog.hasCloseButton(), "Bước 2: nút X") },
            { assertEquals(Type.entries.size, types.size, "Bước 2: 4 nút loại vùng, đang là $types") },
            { assertEquals("Vehicle zone", types.firstOrNull(), "Bước 2: nút loại vùng đầu tiên") },
            { assertDevText("SF_TCVEH_EN_ZONE_TYPES", types.drop(1), 2, "nút vùng rửa xe, vùng khử trùng, vùng cách ly") },
            { TYPE_DOTS.forEach { (type, hex) -> assertColor(hex, dots.getOrNull(type.ordinal), "Bước 2: chấm nút ${type.name}") } },
            { devTexts("SF_TCVEH_ZONE_COLORS", 2, "mã màu vùng rửa xe, vùng cách ly", 2)?.let { colors ->
                listOf(Type.WASH, Type.ISOLATION).zip(colors).forEach { (type, hex) -> assertColor(hex, dots.getOrNull(type.ordinal), "Bước 2: chấm nút ${type.name}") }
            } },
            { assertEquals(listOf("Get new frame", "Undo last vertex", "Close zone"), zoneDialog.toolNames(), "Bước 2: 3 nút dưới khung hình") },
            { assertTrue(lines.any { it.equals("Legend", ignoreCase = true) }, "Bước 2: khối Legend") },
            { assertEquals(listOf("Save", "Cancel"), listOf(save.text, zoneDialog.cancelState()?.text), "Bước 2: 2 nút ở chân hộp") },
            { assertColor(BLUE, save.paint.background, "Bước 2: nền nút lưu") },
            { assertTrue(zoneDialog.cancelState()?.paint?.border?.let { it.a > 0 } == true, "Bước 2: nút Hủy có viền") },
            { assertTrue(lines.none { REMOVED_FIELDS.containsMatchIn(it) }, "Bước 2: không có Điểm neo, Số khung liên tiếp") },
        )
        zoneDialog.chooseType(Type.VEHICLE)
        TRIANGLE.take(2).forEach { (x, y) -> zoneDialog.addPoint(x, y) }
        assertTrue(vehicle.waitUntil { zoneDialog.vertexCount() == 2 }, "Bước 3: có 2 đỉnh")
        assertEquals(false, zoneDialog.save()?.enabled, "Bước 3: nút lưu mờ khi vùng chưa đủ 3 đỉnh")
        TRIANGLE.last().let { (x, y) -> zoneDialog.addPoint(x, y) }
        assertTrue(vehicle.waitUntil { zoneDialog.vertexCount() == 3 }, "Bước 4: có đỉnh thứ 3")
        zoneDialog.closeShapeAt(0)
        assertTrue(vehicle.waitUntil { zoneDialog.shapeCount() == 1 }, "Bước 4: vùng khép")
        val shape = zoneDialog.shapes().single()
        assertAll(
            { assertColor("#3B82F6", shape.stroke, "Bước 4: viền vùng phương tiện") },
            { assertColor(BLUE, shape.labelBackground, "Bước 4: nền nhãn vùng phương tiện") },
            { assertTrue(zoneDialog.zoneName(0).contains("vehicle", ignoreCase = true) || zoneDialog.zoneRows().single().contains("vehicle", ignoreCase = true), "Bước 4: danh sách ghi vùng xe") },
            { assertTrue(zoneDialog.zoneRows().singleOrNull()?.contains(Regex("""\b3\b""")) == true, "Bước 4: danh sách ghi vùng và 3 điểm") },
        )
        val start = zoneDialog.vertexBox(1)
        zoneDialog.dragVertex(1, DRAG, DRAG)
        assertTrue(vehicle.waitUntil {
            val moved = zoneDialog.vertexBox(1)
            start != null && moved != null && abs(moved.x - start.x - DRAG) <= DRAG_TOLERANCE && abs(moved.y - start.y - DRAG) <= DRAG_TOLERANCE
        }, "Bước 5: đỉnh dời theo chuột")
        zoneDialog.removeVertex(1)
        assertTrue(vehicle.waitUntil { zoneDialog.vertexCount() == 2 }, "Bước 5: chuột phải xóa đỉnh")
        zoneDialog.chooseType(Type.DISINFECTION)
        SPRAY_TRIANGLE.forEach { (x, y) -> zoneDialog.addPoint(x, y) }
        assertTrue(vehicle.waitUntil { zoneDialog.vertexCount() == 5 }, "Bước 6: vùng khử trùng có 3 đỉnh")
        (2..4).forEach { assertColor(SPRAY_COLOR, zoneDialog.vertexColor(it), "Bước 6: đỉnh vùng khử trùng") }
        zoneDialog.undoLastPoint()
        assertTrue(vehicle.waitUntil { zoneDialog.vertexCount() == 4 }, "Bước 6: bỏ đỉnh cuối")
        // TC không khép vùng khử trùng; khép thêm để thấy viền và nhãn nêu ở Data input trước khi xóa.
        SPRAY_TRIANGLE.last().let { (x, y) -> zoneDialog.addPoint(x, y) }
        assertTrue(vehicle.waitUntil { zoneDialog.vertexCount() == 5 }, "Bước 6: thêm lại đỉnh thứ 3")
        zoneDialog.closeShapeAt(2)
        // Vùng phương tiện chỉ còn 2 đỉnh nên web có thể không vẽ: tìm vùng khử trùng theo màu viền, không theo số hình.
        fun spray() = zoneDialog.shapes().firstOrNull { it.stroke.matches(SPRAY_COLOR) }
        assertTrue(vehicle.waitUntil { zoneDialog.shapeStrokes().any { it.matches(SPRAY_COLOR) } }, "Bước 6: vùng khử trùng khép, viền $SPRAY_COLOR")
        assertColor("#009966", spray()?.labelBackground, "Bước 6: nền nhãn vùng khử trùng")
        val listed = zoneDialog.zoneCount()
        assertEquals(2, listed, "Bước 7: danh sách có 2 vùng trước khi xóa")
        zoneDialog.deleteZone(1)
        assertTrue(vehicle.waitUntil { zoneDialog.zoneCount() == listed - 1 }, "Bước 7: vùng khử trùng bị xóa khỏi danh sách")
        val writes = writesDuring { zoneDialog.cancel() }
        assertAll(
            { assertFalse(dialog.isOpen(), "Bước 8: hộp đóng") },
            { assertEquals(emptyList<String>(), writes, "Bước 8: Cancel không gửi request lưu") },
            { assertEquals(rowBefore, gate.camera(code)?.lines, "Bước 8: dòng $code vẫn chưa vẽ vùng") },
        )
        gate.openZones(code)
        assertTrue(dialog.waitForOpen(), "Bước 8: mở lại hộp để thử nút X")
        zoneDialog.chooseType(Type.VEHICLE)
        zoneDialog.draw(TRIANGLE)
        assertTrue(vehicle.waitUntil { zoneDialog.zoneCount() == 1 }, "Bước 8: vẽ lại 1 vùng trước khi bấm X")
        val writesOfX = writesDuring { zoneDialog.closeByX() }
        assertAll(
            { assertFalse(dialog.isOpen(), "Bước 8: X đóng hộp") },
            { assertEquals(emptyList<String>(), writesOfX, "Bước 8: X không gửi request lưu") },
            { assertEquals(rowBefore, gate.camera(code)?.lines, "Bước 8: dòng $code vẫn chưa vẽ vùng sau khi bấm X") },
            { assertEquals(0, zonesOf(code, 8).size, "Bước 8: server không có vùng của $code") },
        )
        finishWithBlockers()
    }

    @Test
    @Tag("TCVEH_031") @Tag("HappyCase")
    @DisplayName("TCVEH_031 Chữ VI của tab Xác minh xe và Nhật ký truy cập, đổi ngôn ngữ không gọi API")
    fun TCVEH_031() {
        val area = gateOf(GateSet.THREE_CAMERAS, running = null)
        val first = area.codes.first()
        openModule()
        val document = vehicle.documentIdentity()
        changeLanguage(VI, 1) { vehicle.waitForTitle(VehicleAccessPage.TITLE_VI, OPEN_LIMIT) }
        assertAll(
            { assertEquals(document, vehicle.documentIdentity(), "Bước 1: không tải lại trang") },
            { assertEquals(VehicleAccessPage.SUBTITLE_VI, vehicle.subtitle(), "Bước 2: phụ đề") },
            { assertEquals(Tab.entries.map { it.vi }, vehicle.tabs().map { it.text }, "Bước 2: 3 tab") },
        )
        chooseZone(area, 3)
        if (gate.zoneCanBeChanged()) {
            tickOnly(area, first)
            assertDevText("SF_TCVEH_VI_ONE_SELECTED", listOfNotNull(gate.cameraField()?.text), 3, "ô Camera khi chọn 1/3")
        } else {
            block("Bước 3 cần pipeline chưa chạy để chọn đúng 1 trong 3 camera")
        }
        assertAll(
            { Panel.entries.forEach { assertTrue(gate.hasTitle(it, it.vi), "Bước 4: tiêu đề ${it.vi}") } },
            { assertTrue(gate.hasZoneLabel("Khu vực quan sát"), "Bước 4: nhãn Khu vực quan sát") },
            { assertTrue(vehicle.waitUntil { "TRỰC TIẾP" in gate.panelLines(Panel.LIVE) }, "Bước 4: nhãn TRỰC TIẾP") },
            { STEPS_VI.forEach { (step, name) -> assertTrue(gate.stepLines(step).any { name in it }, "Bước 4: bước $name") } },
            { assertEquals(emptyList<String>(), gate.clippedTexts(), "Bước 4: chữ không tràn khỏi khối") },
        )
        if (gate.plateShown() == null) block("Bước 4 cần một lượt xe trong phiên để thấy Vehicle Type, Driver, Vendor / Company, View Details")
        else assertDevShown("SF_TCVEH_VI_RESULT_LABELS", 4, "chữ VI khối kết quả và khối giám sát")
        openLog(5)
        val rows = accessLog.rows().map { row -> row.cells.values.toList() }
        val decisions = rows.flatten().filter { it.firstOrNull() in DECISIONS && it.size > 1 }
        val reasons = decisions.map { it.drop(1).joinToString(" ") }
        assertAll(
            { assertTrue(rows.any { row -> row.any { "Xe tải" in it } }, "Bước 5: loại xe ghi Xe tải") },
            { assertTrue(rows.flatten().flatten().none { it in VehicleRegistrationPage.TYPES_EN }, "Bước 5: không còn loại xe tiếng Anh") },
            { DECISIONS.forEach { decision -> assertTrue(decisions.any { it.first() == decision }, "Bước 5: nhật ký có lượt $decision kèm lý do") } },
            { assertTrue(reasons.all { it in REASONS_VI || VIETNAMESE.containsMatchIn(it) }, "Bước 5: lý do Decision là tiếng Việt") },
            { assertTrue(reasons.any { it in REASONS_VI }, "Bước 5: có lý do đúng Data input") },
        )
        assertDevShown("SF_TCVEH_VI_LOG_TEXTS", 5, "tiêu đề khối và tên cột")
        changeLanguageOffline(vehicle, EN, 6) { vehicle.waitForTitle(VehicleAccessPage.TITLE_EN, OPEN_LIMIT) }
        finishWithBlockers()
    }

    private companion object {
        val BOX_COLORS = mapOf(
            Box.TODAY to ("#155DFC" to "#EFF6FF"),
            Box.APPROVED to ("#00A63E" to "#F0FDF4"),
            Box.DENIED to ("#E7000B" to "#FEF2F2"),
            Box.VIOLATIONS to ("#F54900" to "#FFF7ED"),
            Box.UNKNOWN to ("#D08700" to "#FEFCE8"),
        )
        const val RECENT_LIMIT = 5
        const val SPRAY_COLOR = "#10B981"
        const val DRAG = 20.0
        const val DRAG_TOLERANCE = 3.0
        val ZONE_COUNT = Regex("""· \d+ zones?$""")
        val APPLIED_TIME = Regex("""\d+m \d{2}s""")
        val PLATE_TEXT = Regex("""\d{2}[A-Z]\d?-?\d{3}""")
        val TYPE_DOTS = mapOf(Type.VEHICLE to "#2B7FFF", Type.DISINFECTION to "#00BC7D")
        val REMOVED_FIELDS = Regex("anchor point|consecutive frames", RegexOption.IGNORE_CASE)
        val TRIANGLE = listOf(20.0 to 20.0, 45.0 to 20.0, 45.0 to 50.0)
        val SPRAY_TRIANGLE = listOf(60.0 to 60.0, 80.0 to 60.0, 80.0 to 85.0)
        val STEPS_VI = mapOf(Step.PREWASH to "Rửa sơ bộ", Step.DISINFECTION to "Khử trùng", Step.ISOLATION to "Cách ly")
        val DECISIONS = listOf("Approved", "Denied")
        val REASONS_VI = listOf(
            "Đã đăng ký và khử trùng đạt", "Biển số chưa đăng ký", "Đăng ký biển số đã hết hạn", "Thời gian khử trùng chưa đủ mức bắt buộc",
        )
        val VIETNAMESE = Regex("[ăâđêôơưàáảãạằắẳẵặầấẩẫậèéẻẽẹềếểễệìíỉĩịòóỏõọồốổỗộờớởỡợùúủũụừứửữựỳýỷỹỵ]", RegexOption.IGNORE_CASE)
    }
}
