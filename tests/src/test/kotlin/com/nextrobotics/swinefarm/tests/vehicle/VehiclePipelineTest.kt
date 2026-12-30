package com.nextrobotics.swinefarm.tests.vehicle

import com.nextrobotics.swinefarm.api.spec.VehicleGateSpec.Zone
import com.nextrobotics.swinefarm.api.spec.VehicleGateSpec.ZoneType
import com.nextrobotics.swinefarm.api.spec.VehicleGateSpec
import com.nextrobotics.swinefarm.api.spec.VehicleGateSpec.PipelineState
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.pages.camera.CameraManagementPage
import com.nextrobotics.swinefarm.pages.common.NavBarPage
import com.nextrobotics.swinefarm.pages.vehicle.VehicleAccessPage
import com.nextrobotics.swinefarm.pages.vehicle.VehicleGatePage
import com.nextrobotics.swinefarm.pages.vehicle.VehicleGatePage.Duration
import com.nextrobotics.swinefarm.pages.vehicle.VehicleGatePage.DurationBlock
import com.nextrobotics.swinefarm.pages.vehicle.VehicleZoneDialog.Type
import com.nextrobotics.swinefarm.tests.support.CAMERA_OFFLINE_LIMIT
import com.nextrobotics.swinefarm.tests.support.SharedCameras
import com.nextrobotics.swinefarm.tests.support.ActionTime
import com.nextrobotics.swinefarm.tests.support.NETWORK_RECOVERY_LIMIT
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import org.junit.jupiter.api.function.Executable
import java.time.Instant
import kotlin.math.abs
import java.time.Duration as Elapsed

/** Đổi cấu hình khu vực và pipeline. Khu vực phải chưa chạy; teardown trả mọi thứ về trạng thái đầu. */
@Tag("TCVEH")
class VehiclePipelineTest : VehicleTestSupport() {

    @Test
    @Tag("TCVEH_006") @Tag("HappyCase")
    @DisplayName("TCVEH_006 Thời gian khử trùng của khu vực tính bằng phút: mặc định 3, lưu 1, Use default về 3")
    fun TCVEH_006() {
        val area = gateOf(GateSet.THREE_CAMERAS)
        if (disinfectionSeconds(area, 1) != DEFAULT_DISINFECTION * 60) blocked(1, "khu vực đã lưu thời gian khử trùng khác mặc định $DEFAULT_DISINFECTION phút")
        openModule()
        chooseZone(area)
        val block = requireDuration(Duration.DISINFECTION, 2)
        assertAll(
            { assertColor("#EFF6FF", block.paint.background, "Bước 2: nền khối") },
            { assertTrue(block.paint.background.a in HALF_OPAQUE, "Bước 2: nền khối mờ 0.5") },
            { assertColor("#DBEAFE", block.paint.border, "Bước 2: viền khối") },
            { assertColor(BLUE, block.iconColor, "Bước 2: icon đồng hồ") },
            { listOf("Required disinfection time", "Applies to the whole area").forEach { assertTrue(it in block.lines, "Bước 2: có chữ $it") } },
            { assertTrue(block.lines.none { it.contains("second", ignoreCase = true) }, "Bước 2: khối không ghi seconds") },
            { devTexts("SF_TCVEH_EN_DISINFECTION_UNIT", 2, "chữ đơn vị phút cạnh ô số")?.let { (unit) -> assertTrue(unit in block.lines, "Bước 2: đơn vị $unit cạnh ô số") } },
            { assertEquals(DEFAULT_DISINFECTION.toString(), block.value, "Bước 2: ô số") },
            { assertEquals("Save", block.save?.text, "Bước 2: nút Save") },
            { assertEquals(true, block.save?.hasIcon, "Bước 2: icon đĩa ở Save") },
            { assertTrue(block.useDefault?.paint?.border?.let { it.a > 0 } == true, "Bước 2: Use default có viền") },
            { assertTrue(block.lines.any { formatted(DEFAULT_DISINFECTION * 60) in it }, "Bước 2: dòng dưới ghi 3m 00s") },
            { assertDevShown("SF_TCVEH_EN_DEFAULT_TIME", 2, "dòng đang dùng mặc định") },
            { assertTrue(block.save?.enabled == false && block.save?.dimmed == true, "Bước 3: Save mờ, không bấm được") },
        )
        keepDisinfection(area, DEFAULT_DISINFECTION)
        gate.typeDuration(Duration.DISINFECTION, NEW_MINUTES.toString())
        gate.pressSaveDuration(Duration.DISINFECTION)
        assertTrue(waitApplied(Duration.DISINFECTION, formatted(NEW_MINUTES * 60)), "Bước 4: dòng dưới ghi đang áp dụng 1m 00s")
        assertDevShown("SF_TCVEH_EN_APPLIED_TIME", 4, "dòng đang áp dụng cho cả 3 camera")
        assertEquals(NEW_MINUTES * 60, disinfectionSeconds(area, 5), "Bước 5: số giây khử trùng trên API")
        gate.pressDefaultDuration(Duration.DISINFECTION)
        assertTrue(waitApplied(Duration.DISINFECTION, formatted(DEFAULT_DISINFECTION * 60)), "Bước 6: dòng dưới ghi 3m 00s")
        assertEquals(DEFAULT_DISINFECTION.toString(), gate.duration(Duration.DISINFECTION)?.value, "Bước 6: ô số")
        assertEquals(DEFAULT_DISINFECTION * 60, disinfectionSeconds(area, 7), "Bước 7: số giây khử trùng trên API")
        finishWithBlockers()
    }

    @Test
    @Tag("TCVEH_008") @Tag("HappyCase")
    @DisplayName("TCVEH_008 Thời gian cách ly của khu vực: lưu 45 phút, giá trị sai không lưu, dùng mặc định")
    fun TCVEH_008() {
        val area = gateOf(GateSet.THREE_CAMERAS)
        val default = isolationDefault()
        val original = wholeMinutes(isolationSeconds(area, 1), 1)
        if (original == ISOLATION_MINUTES) blocked(1, "khu vực đang đặt sẵn $ISOLATION_MINUTES phút, không thấy được thay đổi")
        openModule()
        chooseZone(area)
        val block = requireDuration(Duration.ISOLATION, 2)
        assertAll(
            { assertEquals(original.toString(), block.value, "Bước 2: ô số") },
            { assertNotNull(block.useDefault, "Bước 2: nút dùng mặc định") },
            { assertTrue(block.save?.enabled == false && block.save?.dimmed == true, "Bước 2: nút lưu mờ, không bấm được") },
            { assertTrue(isApplied(block.lines, original.toString()), "Bước 2: dòng đang áp dụng ghi $original phút") },
            { assertDevShown("SF_TCVEH_EN_ISOLATION_TEXTS", 2, "nhãn, đơn vị phút và 2 nút") },
        )
        keepDuration(area, Duration.ISOLATION, original, default)
        gate.typeDuration(Duration.ISOLATION, ISOLATION_MINUTES.toString())
        gate.pressSaveDuration(Duration.ISOLATION)
        assertTrue(waitApplied(Duration.ISOLATION, ISOLATION_MINUTES.toString()), "Bước 3: dòng đang áp dụng ghi 45 phút")
        assertEquals(ISOLATION_MINUTES * 60, isolationSeconds(area, 4), "Bước 4: số giây cách ly trên API")
        val errors = mutableListOf<String>()
        INVALID_NUMBERS.forEach { value ->
            gate.typeDuration(Duration.ISOLATION, value)
            val writes = writesDuring { gate.pressSaveDuration(Duration.ISOLATION) }
            val state = requireDuration(Duration.ISOLATION, 5)
            val error = state.error
            assertNotNull(error, "Bước 5: \"$value\" báo tại ô")
            if (!error.native) errors += error.text
            assertAll(
                { assertEquals(emptyList<String>(), writes, "Bước 5: \"$value\" không gửi request lưu") },
                { assertTrue(isApplied(state.lines, ISOLATION_MINUTES.toString()), "Bước 5: vẫn đang áp dụng 45 phút sau \"$value\"") },
            )
        }
        if (errors.isNotEmpty()) assertDevText("SF_TCVEH_EN_ISOLATION_ERRORS", errors.distinct(), 5, "chữ lỗi tại ô")
        assertEquals(ISOLATION_MINUTES * 60, isolationSeconds(area, 6), "Bước 6: số giây cách ly trên API")
        gate.pressDefaultDuration(Duration.ISOLATION)
        assertTrue(waitApplied(Duration.ISOLATION, default.toString()), "Bước 7: dòng đang áp dụng về mặc định")
        assertEquals(default.toString(), gate.duration(Duration.ISOLATION)?.value, "Bước 7: ô số")
        assertEquals(default * 60, isolationSeconds(area, 8), "Bước 8: số giây cách ly trên API")
        finishWithBlockers()
    }

    private fun requireDuration(kind: Duration, step: Int): DurationBlock {
        val block = gate.duration(kind)
        assertNotNull(block, "Bước $step: có khối ${kind.name}")
        return block
    }

    @Test
    @Tag("TCVEH_009") @Tag("E2ECase")
    @DisplayName("TCVEH_009 Camera chưa vẽ vùng vẫn bật được pipeline trên toàn khung hình; 1 camera bật, giữ khi F5, đăng nhập lại, rồi tắt")
    fun TCVEH_009() {
        val area = gateOf(GateSet.THREE_CAMERAS)
        startLimit()
        val first = area.codes.first()
        val undrawn = area.codes.last()
        openModule()
        chooseZone(area)
        keepStopped(area)
        tickOnly(area, undrawn)
        issueStart { gate.pressStartZone() }
        assertTrue(waitRunning(undrawn, true, 1), "Bước 1: pipeline của $undrawn chạy dù chưa vẽ vùng")
        assertTrue(vehicle.waitUntil { gate.showsRunning() }, "Bước 1: khung xanh hiện")
        assertTrue(vehicle.waitUntil(OPEN_LIMIT) { gate.isPlaying(undrawn, area.codes) }, "Bước 2: ô video của $undrawn có hình")
        assertEquals(false, gate.tile(undrawn, area.codes)?.zoneDashed, "Bước 2: ô video không có vùng viền đứt")
        assertFullFrame(undrawn, 2)
        gate.pressStopZone()
        assertTrue(waitRunning(undrawn, false, 3), "Bước 3: pipeline dừng")

        assertTrue(vehicle.waitUntil { gate.zoneCanBeChanged() }, "Bước 3: khối thiết lập mở khóa")
        tickOnly(area, first)
        assertTrue(vehicle.waitUntil { gate.canStart() }, "Bước 3: nút bật pipeline bấm được")
        issueStart { gate.pressStartZone() }
        assertTrue(waitRunning(first, true, 4), "Bước 4: pipeline chạy trong thời gian khởi động tối đa")
        assertTrue(vehicle.waitUntil { gate.showsRunning() }, "Bước 5: có khung xanh")
        val frame = gate.runningFrame()
        val stop = gate.stopZone()
        assertNotNull(frame, "Bước 5: có khung xanh")
        assertNotNull(stop, "Bước 5: có nút tắt")
        assertAll(
            { assertColor("#F0FDF4", frame.paint.background, "Bước 5: nền khung") },
            { assertColor("#B9F8CF", frame.paint.border, "Bước 5: viền khung") },
            { assertColor("#016630", frame.paint.color, "Bước 5: chữ khung") },
            { assertTrue(frame.lines.any { first in it } && showsCount(frame.lines, area, 1), "Bước 5: dòng phụ ghi 1 camera $first") },
            { assertDevText("SF_TCVEH_EN_RUNNING_ONE", frame.lines.take(1), 5, "chữ pipeline đang theo dõi camera này") },
            { assertTrue(gate.startZone()?.let { !it.enabled && it.dimmed } == true, "Bước 5: nút bật mờ") },
            { assertColor("#4A5565", stop.paint.background, "Bước 5: nền nút tắt") },
            { assertColor(WHITE, stop.paint.color, "Bước 5: chữ nút tắt") },
            { assertFalse(gate.zoneCanBeChanged(), "Bước 6: dropdown Zone khóa") },
        )
        vehicle.reload()
        assertStillRunning(area, first, "F5")
        navBar.clickMenu(NavBarPage.MENU_EN.first())
        navBar.clickMenu(VehicleAccessPage.TITLE_EN)
        assertStillRunning(area, first, "chuyển trang")
        navBar.logout()
        openModule(step = 7)
        assertStillRunning(area, first, "đăng nhập lại")
        assertTrue(isRunning(first, 8), "Bước 8: API ghi $first đang chạy")
        gate.pressStopZone()
        assertTrue(waitRunning(first, false, 9), "Bước 9: pipeline dừng")
        assertTrue(vehicle.waitUntil { !gate.showsRunning() && gate.zoneCanBeChanged() }, "Bước 9: khung xanh mất, Zone chọn lại được")
        finishWithBlockers()
    }

    /** Vùng dịch vụ đang xét đọc bằng request và dấu hiệu toàn khung hình do dev cung cấp. */
    private fun assertFullFrame(camera: String, step: Int) {
        val call = devCall("SF_TCVEH_API_ZONE_SCOPE", step, mapOf("cameraId" to camera)) ?: return
        val mark = devTexts("SF_TCVEH_FULL_FRAME_MARK", step, "đoạn response cho biết dịch vụ xét toàn khung hình")?.first() ?: return
        val body = assertOk(api { send(call) }, step, "API vùng dịch vụ đang xét").body
        assertTrue(mark.filterNot(Char::isWhitespace) in body.filterNot(Char::isWhitespace), "Bước $step: dịch vụ xét toàn khung hình của $camera")
    }

    /** [count] đứng riêng trong [lines], không tính số nằm trong mã camera. */
    private fun showsCount(lines: List<String>, area: Gate, count: Int): Boolean =
        lines.any { line -> Regex("""\b$count\b""").containsMatchIn(area.codes.fold(line) { text, code -> text.replace(code, "") }) }

    private fun assertStillRunning(area: Gate, camera: String, after: String) {
        assertTrue(vehicle.waitUntil(OPEN_LIMIT) { gate.showsRunning(camera) }, "Bước 7: $camera vẫn chạy sau $after")
        assertAll(
            { assertEquals(area.zone, gate.selectedZone(), "Bước 7: khu vực sau $after") },
            { assertEquals(true, gate.stopZone()?.enabled, "Bước 7: nút tắt bấm được sau $after") },
        )
    }

    @Test
    @Tag("TCVEH_010") @Tag("E2ECase")
    @DisplayName("TCVEH_010 Hai camera chung pipeline, mục Per camera, tắt bật riêng, thêm và gỡ camera khi đang chạy")
    fun TCVEH_010() {
        val area = gateOf(GateSet.ALL_DRAWN)
        startLimit()
        val (first, second, third) = area.codes
        openModule()
        chooseZone(area)
        tickOnly(area, first, second)
        assertEquals(listOf(true, true, false), area.codes.map { gate.camera(it)?.checked }, "Bước 1: 2 camera được tick")
        assertButton(gate.startZone()?.text, "Start pipeline for zone (2)", 2)
        keepStopped(area)
        issueStart { gate.pressStartZone() }
        assertTrue(waitRunning(first, true, 2) && waitRunning(second, true, 2), "Bước 2: cả 2 camera chạy")
        assertTrue(vehicle.waitUntil { gate.showsRunning(first, second) }, "Bước 3: khung xanh ghi mã 2 camera")
        assertAll(
            { assertTrue(showsCount(gate.runningFrame()?.lines.orEmpty(), area, 2), "Bước 3: khung xanh ghi 2 camera") },
            { assertTrue(gate.hasPerCameraSection(), "Bước 3: có mục Per camera") },
            { listOf(first, second).forEach { code ->
                val row = gate.perCamera(code)
                assertNotNull(row, "Bước 3: mục Per camera có $code")
                assertColor("#00C950", row.dot, "Bước 3: chấm $code")
                assertColor("#008236", row.status, "Bước 3: chữ Running $code")
            } },
            { assertEquals(null, gate.perCamera(third), "Bước 3: mục Per camera chỉ có 2 dòng") },
            { assertButton(gate.startZone()?.text, "Start pipeline for zone (0)", 3) },
            { assertEquals(false, gate.startZone()?.enabled, "Bước 3: nút bật mờ") },
            { assertButton(gate.stopZone()?.text, "Stop pipeline for zone (2)", 3) },
            { assertEquals(true, gate.stopZone()?.enabled, "Bước 3: nút tắt bấm được") },
            { assertDevShown("SF_TCVEH_EN_BATCH_NOTE", 3, "ghi chú dựng lại batch mất hình khoảng 10 giây") },
        )
        gate.pressPerCamera(second)
        assertTrue(waitRunning(second, false, 4), "Bước 4: $second dừng")
        assertAll(
            { assertTrue(vehicle.waitUntil { gate.listsStopped(second) }, "Bước 4: $second vẫn trong danh sách, không chạy") },
            { assertTrue(waitRunning(first, true, 4), "Bước 4: $first vẫn chạy") },
        )
        assertButton(gate.perCameraButton(second)?.text, "Start pipeline for this camera", 5)
        issueStart { gate.pressPerCamera(second) }
        assertTrue(waitRunning(second, true, 5), "Bước 5: $second chạy lại")
        issueStart { gate.pressCamera(third) }
        assertTrue(waitRunning(third, true, 6), "Bước 6: $third được thêm vào pipeline")
        assertTrue(vehicle.waitUntil { gate.stopText() == "Stop pipeline for zone (3)" }, "Bước 6: nút tắt ghi 3 camera")
        gate.pressCamera(third)
        assertTrue(waitRunning(third, false, 7), "Bước 7: $third bị gỡ khỏi pipeline")
        assertTrue(vehicle.waitUntil { gate.stopText() == "Stop pipeline for zone (2)" }, "Bước 8: nút tắt ghi 2 camera")
        gate.pressStopZone()
        area.codes.forEach { assertTrue(waitRunning(it, false, 8), "Bước 8: $it dừng") }
        finishWithBlockers()
    }

    private fun assertButton(actual: String?, expected: String, step: Int) = assertEquals(expected, actual, "Bước $step: chữ nút")

    @Test
    @Tag("TCVEH_023") @Tag("E2ECase")
    @DisplayName("TCVEH_023 Lưu vùng: tối đa 1 vùng phương tiện, 8 vùng thuật toán, tên 60 ký tự; lưu khi pipeline đang chạy")
    fun TCVEH_023() {
        requireConfig(SAVE_ZONES) // thiếu request này thì không trả được vùng ban đầu
        startLimit()
        val area = gateOf(GateSet.THREE_CAMERAS)
        val camera = area.codes.first()
        val original = zonesOf(camera, 1)
        openModule()
        chooseZone(area)
        keepZones(camera)
        openZones(camera, 1)
        zoneDialog.deleteAllZones()
        assertEquals(0, zoneDialog.zoneCount(), "Bước 1: không còn vùng")

        zoneDialog.chooseType(Type.VEHICLE)
        zoneDialog.draw(VEHICLE_SHAPE)
        assertTrue(vehicle.waitUntil { zoneDialog.zoneCount() == 1 }, "Bước 2: vẽ được vùng phương tiện")
        val vertices = zoneDialog.vertexCount()
        zoneDialog.chooseType(Type.VEHICLE)
        zoneDialog.addPoint(FREE_POINT.first, FREE_POINT.second)
        assertFalse(vehicle.waitUntil(REJECT_WINDOW) { zoneDialog.vertexCount() > vertices || zoneDialog.zoneCount() > 1 }, "Bước 2: không thêm được vùng phương tiện thứ 2")

        ALGORITHM_SHAPES.forEachIndexed { index, shape ->
            zoneDialog.chooseType(algorithmType(index))
            if (index > 0) zoneDialog.addAlgorithmZone()
            zoneDialog.draw(shape)
            assertTrue(vehicle.waitUntil { zoneDialog.zoneCount() == index + 2 }, "Bước 3: vẽ được vùng thuật toán ${index + 1}")
        }
        val full = zoneDialog.vertexCount()
        zoneDialog.chooseType(Type.WASH)
        zoneDialog.addAlgorithmZone()
        zoneDialog.addPoint(FREE_POINT.first, FREE_POINT.second)
        assertFalse(vehicle.waitUntil(REJECT_WINDOW) { zoneDialog.vertexCount() > full || zoneDialog.zoneCount() > MAX_ZONES }, "Bước 3: không thêm được vùng thuật toán thứ 9")

        zoneDialog.typeZoneName(1, "A".repeat(61))
        assertTrue(zoneDialog.zoneName(1).length <= 60 || zoneDialog.zoneNameError(1) != null, "Bước 4: tên quá 60 ký tự bị chặn hoặc báo lỗi")
        zoneDialog.typeZoneName(1, SHORT_NAME)
        saveZones(5)

        assertTrue(vehicle.waitUntil { gate.cameraLines(camera).any { Regex("""· 9 zones?$""").containsMatchIn(it) && camera in it } }, "Bước 6: dòng $camera ghi 9 zone")
        tickOnly(area, camera)
        assertTrue(vehicle.waitUntil { gate.showsDashedZone(camera, area.codes) }, "Bước 6: vùng phương tiện viền đứt trên ô video")
        val saved = zonesOf(camera, 7)
        assertAll(
            { assertEquals(1, saved.count { it.type == ZoneType.VEHICLE }, "Bước 7: số vùng phương tiện") },
            { assertEquals(8, saved.count { it.type == ZoneType.ALGORITHM }, "Bước 7: số vùng thuật toán") },
            { assertTrue(saved.any { it.name == SHORT_NAME }, "Bước 7: tên vùng đã sửa") },
            { assertClose(VEHICLE_SHAPE, percent(saved.single { it.type == ZoneType.VEHICLE }), "Bước 7: tọa độ vùng phương tiện theo % khung hình") },
            { ALGORITHM_SHAPES.forEachIndexed { index, shape ->
                assertTrue(saved.any { it.type == ZoneType.ALGORITHM && isClose(shape, percent(it)) }, "Bước 7: tọa độ vùng thuật toán ${index + 1} theo % khung hình")
            } },
        )
        // Tên loại vùng trong API chưa có tài liệu: suy ra từ 8 vùng vừa vẽ để bước 9 chọn đúng nút.
        val typesOfKind = ALGORITHM_SHAPES.withIndex().groupBy(
            { (_, shape) -> saved.first { isClose(shape, percent(it)) }.kind }, { algorithmType(it.index) },
        ).mapValues { it.value.distinct() }

        keepStopped(area)
        issueStart { gate.pressStartZone() }
        assertTrue(waitRunning(camera, true, 8), "Bước 8: pipeline của $camera chạy")
        openZones(camera, 8)
        zoneDialog.dragVertex(0, DRAG, DRAG)
        saveZones(8)
        assertDevShown("SF_TCVEH_EN_ZONE_RESTART", 8, "báo pipeline vẫn dùng vùng cũ tới khi khởi động lại")

        openZones(camera, 9)
        zoneDialog.deleteAllZones()
        original.forEachIndexed { index, zone ->
            val type = if (zone.type == ZoneType.VEHICLE) Type.VEHICLE else typesOfKind[zone.kind]?.singleOrNull()
            zoneDialog.chooseType(type ?: blocked(9, "API không phân biệt loại của vùng thuật toán ${zone.kind}, không vẽ lại đúng loại được"))
            if (original.take(index).any { it.type == ZoneType.ALGORITHM } && zone.type == ZoneType.ALGORITHM) zoneDialog.addAlgorithmZone()
            zoneDialog.draw(percent(zone))
            zone.name?.let { zoneDialog.typeZoneName(index, it) }
        }
        saveZones(9)
        val restored = zonesOf(camera, 9)
        assertEquals(original.size, restored.size, "Bước 9: số vùng về như ban đầu")
        original.forEach { zone ->
            assertTrue(restored.any { it.kind == zone.kind && (zone.name == null || it.name == zone.name) && isClose(percent(zone), percent(it)) },
                "Bước 9: vùng ${zone.name ?: zone.type} về như ban đầu")
        }
        gate.pressStopZone()
        assertTrue(waitRunning(camera, false, 9), "Bước 9: pipeline dừng")
        finishWithBlockers()
    }

    /** Chia đều 8 vùng thuật toán cho 3 loại. */
    private fun algorithmType(index: Int): Type = ALGORITHM_TYPES[index % ALGORITHM_TYPES.size]

    private fun openZones(camera: String, step: Int) {
        gate.openZones(camera)
        assertTrue(dialog.waitForOpen(), "Bước $step: hộp Draw zone mở")
    }

    private fun saveZones(step: Int) {
        zoneDialog.pressSave()
        assertTrue(vehicle.waitUntil { !dialog.isOpen() }, "Bước $step: lưu thành công, hộp đóng")
    }

    /** API ghi tọa độ 0–1 hoặc 0–100. */
    private fun percent(zone: Zone): List<Pair<Double, Double>> =
        if (zone.points.all { (x, y) -> x <= 1 && y <= 1 }) zone.points.map { (x, y) -> x * 100 to y * 100 } else zone.points

    private fun assertClose(expected: List<Pair<Double, Double>>, actual: List<Pair<Double, Double>>, what: String) =
        assertTrue(isClose(expected, actual), "$what, đang là $actual")

    private fun isClose(expected: List<Pair<Double, Double>>, actual: List<Pair<Double, Double>>): Boolean =
        expected.size == actual.size && expected.zip(actual).all { (a, b) -> abs(a.first - b.first) <= 1 && abs(a.second - b.second) <= 1 }

    @Test
    @Tag("TCVEH_024") @Tag("SecurityPermissionCase")
    @DisplayName("TCVEH_024 Operator xem được, không bật pipeline, không lưu thời gian, không vẽ vùng; API trả 403")
    fun TCVEH_024() {
        requireDefaultOperator()
        val area = gateOf(GateSet.THREE_CAMERAS)
        startLimit()
        val camera = area.codes.first()
        val seconds = disinfectionSeconds(area, 1)
        val forbidden = FORBIDDEN_MINUTES * 60
        if (seconds == forbidden) blocked(1, "khu vực đang đặt sẵn $FORBIDDEN_MINUTES phút, không phân biệt được request bị từ chối")
        val zones = zonesOf(camera, 1)
        openModule(Role.OPERATOR)
        boxes(1)
        chooseZone(area, 2)
        tickOnly(area, camera)
        assertTrue(vehicle.waitUntil(OPEN_LIMIT) { gate.isPlaying(camera, area.codes) }, "Bước 2: ô video phát")
        assertPageSettled(vehicle, 3)
        // Save vốn mờ khi giá trị chưa đổi, nên đổi số trước nếu ô cho nhập.
        val editable = gate.duration(Duration.DISINFECTION)?.editable == true
        if (editable) gate.typeDuration(Duration.DISINFECTION, FORBIDDEN_MINUTES.toString())
        val block = requireDuration(Duration.DISINFECTION, 3)
        val buttons = mapOf(
            "bật pipeline" to gate.startZone(), "tắt pipeline" to gate.stopZone(), "Save" to block.save,
            "Use default" to block.useDefault, "Draw zone" to gate.drawState(camera),
        ) + if (gate.hasPerCameraSection()) mapOf("pipeline từng camera" to gate.perCameraButton(camera)) else emptyMap()
        assertAll(buttons.map { (name, state) -> Executable {
            assertNotNull(state, "Bước 3: nút $name hiện")
            assertTrue(state.dimmed && !state.enabled, "Bước 3: nút $name mờ, không bấm được")
        } })
        keepStopped(area)
        keepDisinfection(area, wholeMinutes(seconds, 1))
        keepZones(camera)
        val writes = writesDuring {
            issueStart { gate.pressStartZone() }
            gate.pressStopZone()
            gate.pressSaveDuration(Duration.DISINFECTION)
            gate.pressDefaultDuration(Duration.DISINFECTION)
            gate.pressDraw(camera)
            if ("pipeline từng camera" in buttons) issueStart { gate.pressPerCamera(camera) }
        }
        assertAll(
            { assertEquals(emptyList<String>(), writes, "Bước 4: bấm nút không gửi request") },
            { assertFalse(dialog.isOpen(), "Bước 4: hộp Draw zone không mở") },
        )
        val values = mapOf("areaId" to area.areaId, "cameraId" to camera)
        devCall("SF_TCVEH_API_START", 5, values)?.let { call -> issueStart { assertForbidden(call, 5, "API bật pipeline") } }
        assertEquals(PipelineState.STOPPED, pipeline(camera, 6, Role.OPERATOR), "Bước 6: $camera không chạy")
        devCall("SF_TCVEH_API_SAVE_DISINFECTION", 7, values + mapOf("minutes" to "$FORBIDDEN_MINUTES", "seconds" to "$forbidden"))?.let { assertForbidden(it, 7, "API lưu thời gian khử trùng") }
        assertEquals(seconds, disinfectionSeconds(area, 8, Role.OPERATOR), "Bước 8: thời gian khử trùng giữ nguyên")
        val raw = VehicleGateSpec.rawZones(api { zones(camera) }) ?: blocked(9, "không đọc được vùng của camera")
        devCall(SAVE_ZONES, 9, values + ("zones" to raw))?.let { assertForbidden(it, 9, "API lưu vùng") }
        assertEquals(zones, zonesOf(camera, 9), "Bước 9: vùng không đổi")
        finishWithBlockers()
    }

    /** Cửa sổ của Farm Manager, Pigpro mở sẵn trước bước 1; mỗi phần sau bước 2 kiểm riêng để lỗi ở vai này không che vai kia. */
    @Test
    @Tag("TCVEH_062") @Tag("SecurityPermissionCase")
    @DisplayName("TCVEH_062 Operator không đổi được thời gian cách ly trên web và API; Farm Manager, Pigpro đổi được thời gian khử trùng và cách ly")
    fun TCVEH_062() {
        requireDefaultPermissions()
        credentialsOf(Role.OPERATOR)
        val area = gateOf(GateSet.THREE_CAMERAS)
        val disinfection = wholeMinutes(disinfectionSeconds(area, 1), 1)
        val isolation = wholeMinutes(isolationSeconds(area, 1), 1)
        val used = listOf(MANAGER_TIMES, PIGPRO_TIMES)
        if (disinfection in used.map { it.first } || isolation in used.map { it.second } + FORBIDDEN_ISOLATION) {
            blocked(1, "khu vực đang đặt khử trùng $disinfection phút, cách ly $isolation phút, trùng giá trị ở Data input nên không phân biệt được lệnh lưu")
        }
        val default = isolationDefault()
        val manager = openWindow(Role.FARM_MANAGER, area)
        val pigpro = openWindow(Role.PIGPRO, area)
        openModule(Role.OPERATOR)
        chooseZone(area)
        assertPageSettled(vehicle, 1)
        assertAll(
            { assertTrue(waitApplied(Duration.DISINFECTION, formatted(disinfection * 60)), "Bước 1: khối khử trùng ghi $disinfection phút") },
            { assertTrue(waitApplied(Duration.ISOLATION, "$isolation"), "Bước 1: khối cách ly ghi $isolation phút") },
        )
        // Nút lưu vốn mờ khi giá trị chưa đổi, nên đổi số trước nếu ô cho nhập.
        mapOf(Duration.DISINFECTION to PIGPRO_TIMES.first, Duration.ISOLATION to FORBIDDEN_ISOLATION).forEach { (kind, minutes) ->
            if (requireDuration(kind, 1).editable) gate.typeDuration(kind, "$minutes")
            val block = requireDuration(kind, 1)
            assertAll(listOf("lưu" to block.save, "dùng mặc định" to block.useDefault).map { (name, state) -> Executable {
                assertNotNull(state, "Bước 1: nút $name của ${kind.name} hiện")
                assertTrue(state.dimmed && !state.enabled, "Bước 1: nút $name của ${kind.name} mờ, không bấm được")
            } })
        }
        keepDisinfection(area, disinfection)
        keepDuration(area, Duration.ISOLATION, isolation, default)
        val writes = writesDuring {
            gate.pressSaveDuration(Duration.ISOLATION)
            gate.pressDefaultDuration(Duration.ISOLATION)
        }
        assertAll(
            { assertEquals(emptyList<String>(), writes, "Bước 2: bấm nút không gửi request") },
            { assertTrue(waitApplied(Duration.ISOLATION, "$isolation"), "Bước 2: khối cách ly vẫn ghi $isolation phút") },
        )
        independently(
            {
                val values = mapOf("areaId" to area.areaId, "minutes" to "$FORBIDDEN_ISOLATION", "seconds" to "${FORBIDDEN_ISOLATION * 60}")
                assertForbidden(confirmedCall("SF_TCVEH_API_SAVE_ISOLATION", 3, values, "areaId"), 3, "API lưu thời gian cách ly")
            },
            { assertEquals(isolation * 60, isolationSeconds(area, 4, Role.OPERATOR), "Bước 4: thời gian cách ly giữ nguyên") },
            { saveAllowed(area, 5, MANAGER_TIMES.first, MANAGER_TIMES.second, manager) },
            {
                pigpro.reload()
                chooseZone(area, 6, pigpro)
                saveAllowed(area, 6, PIGPRO_TIMES.first, PIGPRO_TIMES.second, pigpro)
                val seconds = disinfectionSeconds(area, 7, Role.OPERATOR) to isolationSeconds(area, 7, Role.OPERATOR)
                assertEquals(PIGPRO_TIMES.first * 60 to PIGPRO_TIMES.second * 60, seconds, "Bước 7: số giây khử trùng, cách ly đọc bằng token Operator")
                saveAllowed(area, 8, disinfection, isolation, pigpro)
            },
        )
        finishWithBlockers()
    }

    private fun openWindow(role: Role, area: Gate): VehicleGatePage {
        val tab = newSecondSession(role)
        val view = VehicleGatePage(tab)
        view.setViewport(1440, 900)
        view.navigate(VehicleAccessPage.PATH)
        assertTrue(VehicleAccessPage(tab).waitForTitle(VehicleAccessPage.TITLE_EN, OPEN_LIMIT), "Bước 1: cửa sổ ${role.name} mở Vehicle Access Control")
        chooseZone(area, 1, view)
        return view
    }

    /** Lưu cả 2 thời gian và mọi request lưu đều được chấp nhận, không lỗi quyền. */
    private fun saveAllowed(area: Gate, step: Int, disinfection: Int, isolation: Int, view: VehicleGatePage) {
        clearNetwork()
        saveTimes(area, step, disinfection, isolation, view)
        val answers = apiCalls().filter { it.method != "GET" }
        assertTrue(answers.isNotEmpty() && answers.all { it.status in 200..299 }, "Bước $step: lưu thành công, không lỗi quyền: $answers")
    }

    /** Người thao tác ngắt và nối lại camera đầu của khu vực GATE; teardown luôn yêu cầu nối lại. */
    @Test
    @Tag("TCVEH_058") @Tag("NegativeCase") @Tag("partial")
    @DisplayName("TCVEH_058 Camera mất kết nối thì không bật được pipeline, web báo lý do, API từ chối; Online lại thì bật được")
    fun TCVEH_058() {
        requireConfig(checkpointKey)
        val area = gateOf(GateSet.THREE_CAMERAS)
        startLimit()
        val camera = area.codes.first()
        SharedCameras.keyOf(camera, area.cameras.first().name, GateSet.THREE_CAMERAS.camerasKey)?.let {
            blocked(1, "camera đầu của ${GateSet.THREE_CAMERAS.camerasKey} bị ngắt kết nối nên không được trùng camera của $it")
        }
        openModule()
        chooseZone(area)
        tickOnly(area, camera)
        assertEquals(true, gate.camera(camera)?.checked, "Bước 1: $camera được tick")
        assertTrue(vehicle.waitUntil { gate.canStart() }, "Bước 1: nút bật pipeline bấm được")
        assertButton(gate.startZone()?.text, START_ONE, 1)

        val management = loginPage.newTab().onSameTab(::CameraManagementPage)
        management.navigate(CameraManagementPage.PATH)
        assertTrue(management.waitUntil(OPEN_LIMIT) { management.statusText(camera) == ONLINE }, "Bước 2: Camera Management ghi $camera $ONLINE")
        val cameraName = area.cameras.first().name ?: blocked(2, "API chưa có tên camera để đối chiếu Camera Wall")
        val wall = watchWall(listOf(cameraName to area.zone), 2)
        keepStopped(area)
        var connected = false
        fun reconnect(step: Int, label: String, observe: () -> Unit = {}): Instant {
            val at = confirm(step, label, listOf(camera, "Nối lại dây mạng, ghi đúng mốc vừa nối xong"), observe = observe)
            connected = true
            return at
        }
        onTeardown("$camera có kết nối") {
            if (!connected) {
                val at = reconnect(0, "camera-reconnected-teardown")
                assertStatus(management, camera, ONLINE, at, NETWORK_RECOVERY_LIMIT, 0)
            }
        }
        val cut = confirm(2, "camera-disconnected", listOf(camera, "Rút dây mạng, giữ nguồn camera và ghi mốc lúc ngắt"))
        assertStatus(management, camera, OFFLINE, cut, CAMERA_OFFLINE_LIMIT, 2)

        assertStartStopped(gate, 3, { press -> issueStart(press) }) { assertDevShown("SF_TCVEH_EN_CAMERA_LOST", 3, "báo camera mất kết nối") }
        assertFalse(vehicle.waitUntil(startRemaining()) { gate.showsRunning() }, "Bước 3: không có khung xanh đang chạy")
        assertStartRefused(area, camera)
        assertFalse(isRunning(camera, 5), "Bước 5: API ghi $camera không chạy")

        val online = mutableListOf<Instant>()
        var lastOffline: Instant? = null
        fun observeRecovery() {
            wall.observe()
            when (management.statusText(camera)) {
                ONLINE -> online += Instant.now()
                OFFLINE -> lastOffline = Instant.now()
            }
        }
        val restored = reconnect(6, "camera-reconnected", ::observeRecovery)
        val deadline = restored + NETWORK_RECOVERY_LIMIT
        val remaining = Elapsed.between(Instant.now(), deadline).toMillis()
        fun onlineInTime() = online.any { it in restored..deadline }
        if (!onlineInTime() && remaining > 0) management.waitUntil(remaining) { observeRecovery(); onlineInTime() }
        independently(
            {
                if (!onlineInTime()) {
                    observeRecovery()
                    assertTrue(lastOffline?.isBefore(deadline) != false, "Bước 6: Camera Management vẫn Offline sau 2 phút")
                    if (!onlineInTime()) block("Bước 6 chưa xác định được lúc Camera Management về Online trong hạn 2 phút")
                }
            },
            { wall.verify(6, ActionTime(restored, restored)) },
        )
        vehicle.reload()
        chooseZone(area, 7)
        tickOnly(area, camera)
        assertTrue(vehicle.waitUntil { gate.canStart() }, "Bước 7: nút bật pipeline bấm được")
        assertButton(gate.startZone()?.text, START_ONE, 7)
        issueStart { gate.pressStartZone() }
        assertTrue(waitRunning(camera, true, 7), "Bước 7: pipeline chạy")
        assertTrue(vehicle.waitUntil { gate.showsRunning(camera) }, "Bước 7: khung xanh ghi mã $camera")
        assertTrue(vehicle.waitUntil { gate.canStop() }, "Bước 8: nút tắt pipeline bấm được")
        assertButton(gate.stopZone()?.text, "Stop pipeline for zone (1)", 8)
        gate.pressStopZone()
        assertTrue(waitRunning(camera, false, 8), "Bước 8: pipeline dừng")
        finishWithBlockers()
    }

    /** [since] là mốc người thao tác ghi; tệp đến muộn hơn [limit] thì không đo được thời hạn. */
    private fun assertStatus(view: CameraManagementPage, camera: String, status: String, since: Instant, limit: Elapsed, step: Int) {
        val seconds = limit.seconds
        val left = Elapsed.between(Instant.now(), since.plus(limit)).toMillis()
        if (left <= 0) block("Bước $step chưa đo được mức $seconds giây: tệp confirmed đến muộn")
        assertTrue(view.waitUntil(left.coerceAtLeast(1_000)) { view.statusText(camera) == status }, "Bước $step: $camera chuyển $status trong tối đa $seconds giây")
    }

    /** Mã và chữ báo lý do do dev cung cấp; mọi mã ngoài 4xx là lỗi dù chưa có cấu hình. */
    private fun assertStartRefused(area: Gate, camera: String) {
        val call = devCall("SF_TCVEH_API_START", 4, mapOf("areaId" to area.areaId, "cameraId" to camera)) ?: return
        val result = issueStart { api { send(call) } }
        assertTrue(result.status in 400..499, "Bước 4: API từ chối bật pipeline, đang trả ${result.status}")
        val (status, reason) = devTexts("SF_TCVEH_API_START_REFUSAL", 4, "mã trả về và chữ báo camera mất kết nối", 2) ?: return
        assertAll(
            { assertEquals(status, result.status.toString(), "Bước 4: mã từ chối") },
            { assertTrue(reason in result.body, "Bước 4: response nêu lý do camera mất kết nối") },
        )
    }

    private companion object {
        const val START_ONE = "Start pipeline for zone (1)"
        const val ONLINE = "Online"
        const val OFFLINE = "Offline"
        const val NEW_MINUTES = 1
        const val FORBIDDEN_MINUTES = 2

        /** TCVEH_062: phút cách ly trong request của Operator; phút khử trùng và cách ly Farm Manager, Pigpro lần lượt lưu. */
        const val FORBIDDEN_ISOLATION = 7
        val MANAGER_TIMES = 2 to 4
        val PIGPRO_TIMES = 5 to 6
        const val ISOLATION_MINUTES = 45
        const val REJECT_WINDOW = 1_000L
        const val DRAG = 20.0
        const val MAX_ZONES = 9
        const val SHORT_NAME = "Vùng phun1"
        val HALF_OPAQUE = 120..135
        val ALGORITHM_TYPES = listOf(Type.WASH, Type.DISINFECTION, Type.ISOLATION)
        val VEHICLE_SHAPE = listOf(5.0 to 5.0, 35.0 to 5.0, 35.0 to 45.0, 5.0 to 45.0)

        /** Tám tam giác không chồng nhau, chừa chỗ cho [FREE_POINT]. */
        val ALGORITHM_SHAPES = (0 until 8).map { index ->
            val x = 5.0 + index % 4 * 22
            val y = if (index < 4) 55.0 else 78.0
            listOf(x to y, x + 14 to y, x + 14 to y + 14)
        }
        val FREE_POINT = 60.0 to 20.0
    }
}
