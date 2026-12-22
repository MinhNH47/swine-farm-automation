package com.nextrobotics.swinefarm.tests.vehicle

import com.google.gson.JsonObject
import com.nextrobotics.swinefarm.api.client.EventApiClient
import com.nextrobotics.swinefarm.api.spec.EventResponseSpec
import com.nextrobotics.swinefarm.api.spec.VehicleGateSpec.ZoneType
import com.nextrobotics.swinefarm.api.spec.VehicleLogSpec
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.utils.CssColor
import com.nextrobotics.swinefarm.pages.common.LayoutPage
import com.nextrobotics.swinefarm.pages.common.NavBarPage
import com.nextrobotics.swinefarm.pages.events.EventsPage
import com.nextrobotics.swinefarm.pages.vehicle.VehicleAccessPage
import com.nextrobotics.swinefarm.pages.vehicle.VehicleAccessPage.Box
import com.nextrobotics.swinefarm.pages.vehicle.VehicleAccessPage.Tab
import com.nextrobotics.swinefarm.pages.vehicle.VehicleGatePage.Duration
import com.nextrobotics.swinefarm.pages.vehicle.VehicleGatePage.RecentRow
import com.nextrobotics.swinefarm.pages.vehicle.VehicleGatePage.Step
import com.nextrobotics.swinefarm.pages.vehicle.VehicleLogPage
import com.nextrobotics.swinefarm.pages.vehicle.VehicleLogPage.Row
import com.nextrobotics.swinefarm.tests.support.InstallationCheckpoints
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.assertNotNull
import java.nio.file.Path
import java.time.Instant
import java.time.Duration as Elapsed

/**
 * Lượt xe do dev phát: test ghi tệp `ready` kèm biển số và kịch bản, chờ tệp `confirmed` có mốc giờ kết thúc giai đoạn.
 * Không gửi MQTT hay ghi API để giả lượt xe; dev không xác nhận thì TC Blocked.
 */
abstract class VehiclePassSupport : VehicleTestSupport() {
    protected val events = EventsPage()
    protected val layout = LayoutPage()

    protected enum class Outcome { PASSED, FAILED, NOT_APPLICABLE }

    /** Thứ tự trùng với các chữ khai báo trong `SF_TCVEH_EN_REASONS`. */
    protected enum class Reason { ALL_PASSED, PREWASH, DISINFECTION, ISOLATION, UNREGISTERED, EXPIRED }

    /** [since] là lúc yêu cầu dev phát, [done] là mốc dev ghi khi xe rời khu của giai đoạn. */
    protected class Pass(val plate: String, val since: Instant, val done: Instant)

    private var checkpoints: InstallationCheckpoints? = null

    /** Điều kiện chung của đợt 4, kiểm trước khi mở web. */
    protected fun requireDevReady() {
        if (!EnvConfig.boolean("SF_TCVEH_DEV_READY", false)) blocked(1, "cần dev sẵn sàng phát lượt xe (SF_TCVEH_DEV_READY=true)")
        requireConfig(CHECKPOINTS)
    }

    /** Khu vực đủ 3 bước, pipeline đang chạy, camera khử trùng có Vùng phun thuốc. */
    protected fun flowGate(): Gate {
        requireDevReady()
        val area = gateOf(GateSet.THREE_STEPS, running = true)
        if (zonesOf(area.codes[DISINFECTION_CAMERA], 1).map { it.type }.toSet() != ZoneType.entries.toSet()) {
            blocked(1, "camera khử trùng cần đủ Vùng phương tiện và Vùng phun thuốc")
        }
        return area
    }

    /** Mở trang, chọn khu vực và kiểm thời gian yêu cầu 60 giây, 2 phút; sai thì Blocked, không tự đổi. */
    protected fun openFlow(area: Gate): Map<Box, Int?> {
        openModule()
        assertTrue(gate.zoneCanBeChanged() || gate.selectedZone() == area.zone, "Bước 1: chọn được khu vực")
        if (gate.selectedZone() != area.zone) chooseZone(area)
        assertTrue(gate.waitForCameras(area.cameras.size), "Bước 1: danh sách camera của khu vực hiện")
        val required = Duration.entries.map { gate.duration(it)?.value }
        if (required != listOf("60", "2")) blocked(1, "khu vực cần khử trùng 60 giây, cách ly 2 phút, đang là $required")
        return boxes(1)
    }

    /** Xe tải dùng chung cho 003, 013–016, 020, 028: đã đăng ký, có lịch hẹn hôm nay. */
    protected fun flowPlate(): String {
        val plate = requireConfig("SF_TCVEH_FLOW_PLATE")
        val saved = requireVehicle(plate)
        if (saved.status != "active" || saved.vendor != VENDOR || saved.driver != DRIVER) blocked(1, "xe $plate cần Active, vendor $VENDOR, driver $DRIVER")
        return plate
    }

    protected fun pass(plate: String, step: Int, label: String, scenario: String): Pass {
        val since = Instant.now().minus(CLOCK_SKEW)
        return Pass(plate, since, confirm(step, label, listOf(plate, scenario)))
    }

    /** Chờ người thao tác xác nhận [label]; hết hạn thì Blocked. */
    protected fun confirm(step: Int, label: String, details: List<String>): Instant {
        val points = checkpoints ?: InstallationCheckpoints(Path.of(requireConfig(CHECKPOINTS)), testId).also { checkpoints = it }
        val request = points.request(label, details)
        log.info("Chờ dev: {} ({})", request.label, details)
        return points.await(request) ?: blocked(step, "hết hạn chờ dev xác nhận $label")
    }

    /** Chờ [condition] trong 5 giây tính từ mốc dev; tệp đến muộn thì kiểm trong 1 giây còn lại. */
    protected fun within5s(pass: Pass, condition: () -> Boolean): Boolean =
        vehicle.waitUntil((LIVE_LIMIT - Elapsed.between(pass.done, Instant.now()).toMillis()).coerceIn(1_000L, LIVE_LIMIT), condition)

    // ── Nhật ký ───────────────────────────────────────────────────────────────

    protected fun entries(area: Gate, pass: Pass, step: Int): List<VehicleLogSpec.Entry> =
        VehicleLogSpec.entries(assertOk(api { log(LOG_LIMIT, area.areaId) }, step, "API nhật ký"))
            .filter { it.plate == pass.plate && it.time?.isBefore(pass.since) == false }

    /** Lượt tìm theo biển số và mốc giờ, có đúng một dòng. */
    protected fun entryOf(area: Gate, pass: Pass, step: Int): VehicleLogSpec.Entry {
        assertTrue(vehicle.waitUntil(OPEN_LIMIT) { entries(area, pass, step).isNotEmpty() }, "Bước $step: lượt ${pass.plate} được ghi")
        val found = entries(area, pass, step)
        assertEquals(1, found.size, "Bước $step: lượt ${pass.plate} chỉ có 1 dòng")
        return found.single()
    }

    /** Dòng đầu nhật ký là lượt [pass], sau khi API xác nhận lượt đã ghi. */
    protected fun topRow(area: Gate, pass: Pass, step: Int): Row {
        entryOf(area, pass, step)
        openLog(step)
        assertTrue(vehicle.waitUntil { accessLog.firstRow()?.first(VehicleLogPage.PLATE) == pass.plate }, "Bước $step: dòng đầu là ${pass.plate}")
        return accessLog.rows().first()
    }

    protected fun assertRow(row: Row, step: Int, expected: Map<String, String>) =
        assertEquals(expected, expected.mapValues { row.first(it.key) }, "Bước $step: dòng ${row.first(VehicleLogPage.PLATE)}")

    protected fun assertReason(row: Row, reason: Reason, step: Int) {
        val actual = row.lines(VehicleLogPage.DECISION).drop(1).joinToString(" ")
        assertTrue(actual.isNotEmpty(), "Bước $step: DECISION có lý do")
        val texts = devTexts("SF_TCVEH_EN_REASONS", step, "6 lý do: đạt, rửa sơ bộ, khử trùng, cách ly, chưa đăng ký, hết hạn") ?: return
        assertEquals(texts[reason.ordinal], actual, "Bước $step: lý do DECISION")
    }

    /** Cột kết quả xịt rửa, kết quả cách ly và người quyết định; null nghĩa là bước chưa có kết quả nên không so. */
    protected fun assertExtraColumns(row: Row, prewash: Outcome?, isolation: Outcome?, step: Int) {
        val columns = devTexts("SF_TCVEH_EN_LOG_EXTRA", step, "tên cột kết quả xịt rửa, kết quả cách ly, người quyết định") ?: return
        assertTrue(row.cells.keys.containsAll(columns), "Bước $step: nhật ký có các cột $columns")
        assertTrue(row.text(columns.last()).isNotEmpty(), "Bước $step: có người quyết định")
        val outcomes = outcomeTexts(step) ?: return
        listOf(prewash, isolation).zip(columns).forEach { (outcome, column) ->
            if (outcome != null) assertEquals(outcomes[outcome.ordinal], row.text(column), "Bước $step: $column")
        }
    }

    /** Kết quả từng bước trong response, theo tên trường và giá trị dev cung cấp. */
    protected fun assertApiResults(entry: VehicleLogSpec.Entry, step: Int, decision: String, compliance: String, vararg outcomes: Outcome?) {
        assertAll(
            { assertTrue(entry.decision.equals(decision, ignoreCase = true), "Bước $step: decision ${entry.decision}, cần $decision") },
            { assertEquals(compliance, entry.compliance, "Bước $step: compliance") },
        )
        val fields = devTexts("SF_TCVEH_LOG_FIELDS", step, "tên trường kết quả rửa sơ bộ, khử trùng, cách ly") ?: return
        val values = devTexts("SF_TCVEH_LOG_VALUES", step, "giá trị đạt, không đạt, không áp dụng của các trường kết quả") ?: return
        outcomes.zip(fields).forEach { (outcome, field) ->
            if (outcome != null) assertEquals(values[outcome.ordinal], entry.value(field), "Bước $step: trường $field")
        }
    }

    // ── Khối giám sát, kết quả gần đây, box ───────────────────────────────────

    private fun outcomeTexts(step: Int): List<String>? = devTexts("SF_TCVEH_EN_OUTCOMES", step, "chữ trạng thái đạt, không đạt, không áp dụng")

    /** Thẻ [kind] có đủ [times]; trạng thái theo chữ dev cung cấp, không đạt thì có chữ đỏ. */
    protected fun assertStep(kind: Step, outcome: Outcome, step: Int, vararg times: String) {
        val state = gate.step(kind)
        assertNotNull(state, "Bước $step: có thẻ ${kind.name}")
        assertAll(
            { times.forEach { time -> assertTrue(state.lines.any { time in it }, "Bước $step: ${kind.name} ghi $time, đang là ${state.lines}") } },
            { assertEquals(outcome == Outcome.FAILED, state.colors.values.any(CssColor.Rgba::isRed), "Bước $step: chữ đỏ ở ${kind.name}") },
            { outcomeTexts(step)?.let { texts -> assertTrue(texts[outcome.ordinal] in state.lines, "Bước $step: trạng thái ${kind.name}") } },
        )
    }

    /** Thẻ chưa có kết quả: không ghi đạt hay không đạt. */
    protected fun assertPending(kind: Step, step: Int) {
        val state = gate.step(kind)
        assertNotNull(state, "Bước $step: có thẻ ${kind.name}")
        outcomeTexts(step)?.let { texts -> assertTrue(texts.take(2).none { it in state.lines }, "Bước $step: ${kind.name} chưa có kết quả") }
    }

    protected fun assertCompliance(expected: String, step: Int) {
        val label = devTexts("SF_TCVEH_EN_COMPLIANCE_LABEL", step, "nhãn Trạng thái tuân thủ")?.first() ?: return
        assertTrue(vehicle.waitUntil { gate.compliance(label) == expected }, "Bước $step: $label là $expected")
    }

    /** Mỗi box trong [boxes] tăng đúng 1 so với [before]. */
    protected fun assertBoxesUp(before: Map<Box, Int?>, pass: Pass, step: Int, vararg boxes: Box) {
        val expected = boxes.associateWith { box -> before[box]?.plus(1) }
        fun shown() = vehicle.boxValues().filterKeys { it in expected }
        within5s(pass) { shown() == expected }
        assertEquals(expected, shown(), "Bước $step: box tăng 1 trong 5 giây, không F5")
    }

    protected fun assertRecent(pass: Pass, step: Int, colors: List<String>, vararg description: String): RecentRow {
        assertTrue(within5s(pass) { gate.recentRows().firstOrNull()?.lines?.contains(pass.plate) == true }, "Bước $step: dòng đầu Recent results là ${pass.plate}")
        val row = gate.recentRows().first()
        assertPaint(colors, row.badgePaint, "Bước $step: nhãn kết quả")
        description.forEach { text -> assertTrue(row.lines.any { text in it }, "Bước $step: mô tả ghi $text, đang là ${row.lines}") }
        return row
    }

    // ── AI Events ─────────────────────────────────────────────────────────────

    /** Event của lượt, tìm theo biển số và mốc giờ. Giả định nội dung event có biển số. */
    protected fun eventsOf(pass: Pass, step: Int): List<JsonObject> =
        EventResponseSpec.items(assertOk(EventApiClient(tokenOf()).use { it.list(EVENT_LIMIT) }, step, "API events"))
            .filter { pass.plate in it.toString() && EventResponseSpec.time(it)?.isBefore(pass.since) == false }

    protected fun openEvents(step: Int) {
        navBar.clickMenu(NavBarPage.EVENTS_MENU_EN)
        assertTrue(events.waitForRows(), "Bước $step: danh sách AI Events hiện")
    }

    protected fun assertEvent(pass: Pass, step: Int, severity: String) {
        assertTrue(vehicle.waitUntil(OPEN_LIMIT) { eventsOf(pass, step).isNotEmpty() }, "Bước $step: có event của lượt ${pass.plate}")
        val event = eventsOf(pass, step).first()
        assertEquals(severity, EventResponseSpec.severity(event), "Bước $step: mức event trên API")
        val title = EventResponseSpec.title(event) ?: blocked(step, "event trên API không có tên để tìm trong bảng")
        openEvents(step)
        assertTrue(events.waitForEvent(title), "Bước $step: bảng AI Events có event của lượt")
        val labels = events.labels(title)
        assertEquals(listOf(severity, "New"), listOf(labels?.severity, labels?.status), "Bước $step: mức và Status event")
    }

    /** Chỉ gọi khi lượt đã có trong nhật ký: quan sát hết khoảng chờ rồi mới kết luận không có event. */
    protected fun assertNoEvent(pass: Pass, step: Int) {
        val appeared = vehicle.waitUntil(EVENT_WINDOW) { eventsOf(pass, step).isNotEmpty() }
        assertTrue(!appeared, "Bước $step: lượt đạt của ${pass.plate} không có event")
    }

    /** Số ở box New Events của trang AI Events. */
    protected fun newEvents(step: Int): Int {
        openEvents(step)
        return layout.metricNumber(EventsPage.NEW_EVENTS) ?: blocked(step, "không đọc được box New Events")
    }

    protected fun unreadBadge(step: Int): Int {
        val text = layout.bellBadgeText() ?: return 0
        return text.toIntOrNull() ?: blocked(step, "số chuông đang là $text, không đo được mức tăng 1")
    }

    protected fun returnToGate(step: Int) {
        navBar.clickMenu(VehicleAccessPage.TITLE_EN)
        vehicle.openTab(Tab.VERIFICATION)
        boxes(step)
    }

    protected companion object {
        const val WASHED = "Rửa sơ bộ đạt: phun đủ các góc theo cấu hình"
        const val MISSED = "Rửa sơ bộ bỏ phun 1 vùng trong: mặt trước, 2 bên, mặt sau, bánh xe"
        const val SPRAYED = "Phun khử trùng 65 giây"
        const val ISOLATED = "Ở khu cách ly 130 giây"
        const val FULL_PASS = "$WASHED; $SPRAYED; $ISOLATED. Xác nhận lúc xe rời khu cách ly"
        const val EVENT_WINDOW = 10_000L
        const val LIVE_LIMIT = 5_000L
        private const val CHECKPOINTS = "SF_TCVEH_CHECKPOINT_DIR"
        private const val DISINFECTION_CAMERA = 2
        private const val EVENT_LIMIT = 50
        private val CLOCK_SKEW: Elapsed = Elapsed.ofSeconds(10)
    }
}
