package com.nextrobotics.swinefarm.tests.vehicle

import com.google.gson.JsonObject
import com.nextrobotics.swinefarm.api.client.EventApiClient
import com.nextrobotics.swinefarm.api.spec.EventResponseSpec
import com.nextrobotics.swinefarm.api.spec.VehicleGateSpec.ZoneType
import com.nextrobotics.swinefarm.api.spec.VehicleLogSpec
import com.nextrobotics.swinefarm.api.spec.VehicleWhitelistSpec
import com.nextrobotics.swinefarm.core.config.EnvConfig
import com.nextrobotics.swinefarm.core.config.Role
import com.nextrobotics.swinefarm.core.utils.CssColor
import com.nextrobotics.swinefarm.core.utils.TimeText
import com.nextrobotics.swinefarm.pages.common.LayoutPage
import com.nextrobotics.swinefarm.pages.common.NavBarPage
import com.nextrobotics.swinefarm.pages.events.EventsPage
import com.nextrobotics.swinefarm.pages.vehicle.VehicleAccessPage
import com.nextrobotics.swinefarm.pages.vehicle.VehicleAccessPage.Box
import com.nextrobotics.swinefarm.pages.vehicle.VehicleAccessPage.Tab
import com.nextrobotics.swinefarm.pages.vehicle.VehicleGatePage
import com.nextrobotics.swinefarm.pages.vehicle.VehicleGatePage.Duration
import com.nextrobotics.swinefarm.pages.vehicle.VehicleGatePage.Panel
import com.nextrobotics.swinefarm.pages.vehicle.VehicleGatePage.Step
import com.nextrobotics.swinefarm.pages.vehicle.VehicleLogPage
import com.nextrobotics.swinefarm.pages.common.AccessLogPage.Row
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.assertNotNull
import java.time.Instant
import java.util.concurrent.TimeUnit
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
    protected enum class Reason { ALL_PASSED, PREWASH, DISINFECTION, ISOLATION, UNREGISTERED, EXPIRED, LOCKED, UNREADABLE, UNOBSERVED }

    /** [since] là lúc yêu cầu dev phát, [done] là mốc dev ghi khi xe rời khu của giai đoạn. */
    protected class Pass(val area: Gate, val plate: String, val since: Instant, val done: Instant) {
        /** Lượt không đọc được biển: chỉ nhận được theo khu vực và mốc giờ. */
        val unread: Boolean get() = plate == UNREAD_PLATE

        fun hasPlateOf(entry: VehicleLogSpec.Entry): Boolean {
            val logged = entry.plate.orEmpty()
            return if (unread) logged.isBlank() || logged.equals(UNREAD_PLATE, ignoreCase = true) else VehicleWhitelistSpec.samePlate(logged, plate)
        }
    }

    /** Điều phải hiện trong 5 giây sau mốc dev. [what] bắt đầu bằng "Bước N:"; [shown] phải còn sai trước khi phát lượt. */
    protected class Live(val what: String, val shown: () -> Boolean)

    /** Điều kiện chung của đợt 4, kiểm trước khi mở web. */
    protected fun requireDevReady() {
        if (!EnvConfig.boolean("SF_TCVEH_DEV_READY", false)) blocked(1, "cần dev sẵn sàng phát lượt xe (SF_TCVEH_DEV_READY=true)")
        requireConfig(checkpointKey)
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

    /** Bật pipeline cho 2 camera đã vẽ vùng của khu vực chưa chạy ([GateSet.THREE_CAMERAS]); teardown dừng lại. */
    protected fun startDrawn(area: Gate) {
        val drawn = area.codes.dropLast(1)
        chooseZone(area)
        tickOnly(area, *drawn.toTypedArray())
        keepStopped(area)
        issueStart { gate.pressStartZone() }
        drawn.forEach { assertTrue(waitRunning(it, true, 1), "Bước 1: pipeline của $it chạy") }
    }

    /** Mở trang, chọn khu vực và kiểm thời gian yêu cầu 1 phút, 2 phút; sai thì Blocked, không tự đổi. */
    protected fun openFlow(area: Gate, role: Role = Role.SYSTEM_ADMIN): Map<Box, Int?> {
        openModule(role)
        chooseZone(area)
        val required = Duration.entries.map { gate.duration(it)?.value }
        if (required != listOf("1", "2")) blocked(1, "khu vực cần khử trùng 1 phút, cách ly 2 phút, đang là $required")
        return boxes(1)
    }

    /** Xe tải dùng chung cho 003, 013–016, 020, 028: đã đăng ký, có lịch hẹn hôm nay. */
    protected fun flowPlate(): String {
        val plate = requireConfig("SF_TCVEH_FLOW_PLATE")
        val saved = requireVehicle(plate)
        if (saved.status != "active" || saved.vendor != VENDOR || saved.driver != DRIVER) blocked(1, "xe $plate cần Active, vendor $VENDOR, driver $DRIVER")
        return plate
    }

    /**
     * Nhờ dev phát lượt rồi kiểm mọi [live] trong 5 giây tính từ mốc dev, thêm dòng đầu Recent results nếu có [recentStep].
     * Khối biển số, giám sát không ghi giờ lượt: trang đã đúng điều kiện từ trước thì Blocked vì có thể là kết quả của lượt cũ.
     * [sameVehicle] là giai đoạn hoặc lượt sau của cùng xe trong TC. [since] là mốc bắt đầu khi lượt đã qua giai đoạn trước.
     */
    protected fun pass(
        area: Gate, plate: String, step: Int, label: String, scenario: String, vararg live: Live,
        recentStep: Int? = null, sameVehicle: Boolean = false, since: Instant = Instant.now().minus(CLOCK_SKEW),
    ): Pass {
        fun requireFresh() {
            if (!sameVehicle && gate.plateShown()?.lines?.contains(plate) == true) blocked(step, "trang đang hiện lượt cũ của $plate, cần xe khác qua cổng trước")
            live.firstOrNull { it.shown() }?.let { blocked(step, "trang đã đúng trước khi phát lượt, không phân biệt được lượt mới (${it.what})") }
        }
        if (gate.hasTitle(Panel.PLATE, Panel.PLATE.en) && !vehicle.waitUntil(OPEN_LIMIT, ::plateLoaded)) blocked(step, "khối biển số chưa tải xong")
        requireFresh()
        // Kiểm lại sau khi ghi tệp ready: kết quả của lượt cũ có thể vừa tải xong.
        val pass = Pass(area, plate, since, confirm(step, label, listOf(plate, scenario), requested = ::requireFresh))
        val recent = recentStep?.let { Live("Bước $it: dòng đầu Recent results là lượt $plate") { recentIs(area, pass, it) } }
        assertLive(pass, step, live.toList() + listOfNotNull(recent))
        return pass
    }

    private fun plateLoaded(): Boolean =
        gate.plateShown() != null || gate.unregisteredBlock() != null || VehicleGatePage.NO_RESULT in gate.panelLines(Panel.PLATE)

    /** Kiểm mọi điều kiện trong cùng một lần chờ. Tệp của dev đến quá 5 giây thì không đo được, ghi blocker thay vì Đạt. */
    private fun assertLive(pass: Pass, step: Int, checks: List<Live>) {
        if (checks.isEmpty()) return
        val deadline = pass.done.plusMillis(LIVE_LIMIT)
        val left = Elapsed.between(Instant.now(), deadline).toMillis()
        val waiting = checks.toMutableList()
        vehicle.waitUntil(if (left > 0) left else LATE_WINDOW) { waiting.removeAll { it.shown() }; waiting.isEmpty() }
        val late = Instant.now().isAfter(deadline)
        assertEquals(emptyList<String>(), waiting.map { it.what }, "Bước $step: chưa hiện trong 5 giây sau mốc dev")
        if (late) block("Bước $step chưa đo được mức 5 giây: tệp confirmed đến muộn hoặc đọc trang quá 5 giây sau mốc dev")
    }

    private fun recentIs(area: Gate, pass: Pass, step: Int): Boolean {
        val time = entries(area, pass, step).singleOrNull()?.time ?: return false
        val lines = gate.recentRows().firstOrNull()?.lines.orEmpty()
        return pass.plate in lines && lines.windowed(2).any { it == TimeText.vietnamLines(time) }
    }

    // ── Nhật ký ───────────────────────────────────────────────────────────────

    /** Các dòng của xe từ lúc phát lượt; [limit] theo request ở Data input của TC. */
    protected fun entries(area: Gate, pass: Pass, step: Int, limit: Int = LOG_LIMIT): List<VehicleLogSpec.Entry> {
        val found = VehicleLogSpec.entries(assertOk(api { log(limit, area.areaId) }, step, "API nhật ký"))
            .filter(pass::hasPlateOf)
        if (found.any { it.time == null }) blocked(step, "chưa nhận ra giờ lượt ${pass.plate} trong response nhật ký")
        return found.filter { it.time?.isBefore(pass.since) == false }
    }

    /** Lượt tìm theo biển số và mốc giờ, có đúng một dòng. */
    protected fun entryOf(area: Gate, pass: Pass, step: Int, limit: Int = LOG_LIMIT): VehicleLogSpec.Entry {
        assertTrue(vehicle.waitUntil(OPEN_LIMIT) { entries(area, pass, step, limit).isNotEmpty() }, "Bước $step: lượt ${pass.plate} được ghi")
        val found = entries(area, pass, step, limit)
        assertEquals(1, found.size, "Bước $step: lượt ${pass.plate} chỉ có 1 dòng")
        return found.single()
    }

    /** Dòng đầu nhật ký là lượt [pass], sau khi API xác nhận lượt đã ghi. */
    protected fun topRow(area: Gate, pass: Pass, step: Int): Row {
        val entry = entryOf(area, pass, step)
        openLog(step)
        assertTrue(vehicle.waitUntil { accessLog.firstRow()?.let { isRowOf(it, pass, entry) } == true }, "Bước $step: dòng đầu là lượt vừa phát của ${pass.plate}")
        return accessLog.rows().first()
    }

    /** So cả giờ vì các TC dùng chung một xe. */
    protected fun isRowOf(row: Row, pass: Pass, entry: VehicleLogSpec.Entry): Boolean =
        row.first(VehicleLogPage.PLATE) == pass.plate && row.lines(VehicleLogPage.TIME) == entry.time?.let(TimeText::vietnamLines)

    protected fun assertRow(row: Row, step: Int, expected: Map<String, String>) =
        assertEquals(expected, expected.mapValues { row.first(it.key) }, "Bước $step: dòng ${row.first(VehicleLogPage.PLATE)}")

    protected fun reasonOf(row: Row): String = row.lines(VehicleLogPage.DECISION).drop(1).joinToString(" ")

    protected fun assertReason(row: Row, reason: Reason, step: Int) {
        val actual = reasonOf(row)
        assertTrue(actual.isNotEmpty(), "Bước $step: DECISION có lý do")
        val texts = devTexts("SF_TCVEH_EN_REASONS", step, "các lý do Decision") ?: return
        if (texts.size != Reason.entries.size) return block("Bước $step cần SF_TCVEH_EN_REASONS đủ ${Reason.entries.size} lý do theo thứ tự ghi ở .env.example")
        assertEquals(texts[reason.ordinal], actual, "Bước $step: lý do DECISION")
    }

    /** Cột kết quả xịt rửa, kết quả cách ly, thời gian cách ly; null nghĩa là TC không nêu giá trị nên chỉ kiểm có cột. */
    protected fun assertExtraColumns(row: Row, prewash: Outcome?, isolation: Outcome?, step: Int, isolationTime: String? = null) {
        val columns = extraColumns(step) ?: return
        assertTrue(row.cells.keys.containsAll(columns), "Bước $step: nhật ký có các cột $columns")
        if (isolationTime != null) assertTrue(isolationTime in row.text(columns.last()), "Bước $step: ${columns.last()} ghi $isolationTime")
        val outcomes = outcomeTexts(step) ?: return
        listOf(prewash, isolation).zip(columns).forEach { (outcome, column) ->
            if (outcome != null) assertTrue(outcomes[outcome.ordinal] in row.lines(column), "Bước $step: $column là ${outcomes[outcome.ordinal]}")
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

    /** Khối kết quả và banner không ghi lượt đang hiện là Approved. */
    protected fun assertNotApproved(step: Int) = assertAll(
        { assertFalse(gate.hasBanner("Entry APPROVED"), "Bước $step: không có banner Entry APPROVED") },
        { assertTrue(gate.panelLines(Panel.PLATE).none { it.equals("Approved", ignoreCase = true) }, "Bước $step: kết quả của lượt không phải Approved") },
    )

    private fun outcomeTexts(step: Int): List<String>? = devTexts("SF_TCVEH_EN_OUTCOMES", step, "chữ trạng thái đạt, không đạt, không áp dụng")

    /** Thẻ [kind] có đủ [times]; trạng thái theo chữ dev cung cấp, không đạt thì có chữ đỏ. */
    protected fun assertStep(kind: Step, outcome: Outcome, step: Int, vararg times: String) {
        vehicle.waitUntil { gate.step(kind)?.lines?.let { lines -> times.all { time -> lines.any { time in it } } } == true }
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

    /** Mỗi box trong [boxes] tăng đúng 1 so với [before], không F5. */
    protected fun boxesUp(before: Map<Box, Int?>, step: Int, vararg boxes: Box): Live {
        val expected = boxes.associateWith { box -> before[box]?.plus(1) }
        return Live("Bước $step: các box thành $expected") { vehicle.boxValues().filterKeys { it in expected } == expected }
    }

    /** Thẻ [kind] ghi [time]. */
    protected fun stepShows(kind: Step, time: String, step: Int) =
        Live("Bước $step: thẻ ${kind.name} ghi $time") { gate.step(kind)?.lines?.any { time in it } == true }

    /** Kiểm dòng đầu Recent results, sau khi [pass] đã xác nhận dòng đó là lượt vừa phát. */
    protected fun assertRecent(step: Int, colors: List<String>, vararg description: String) {
        val row = gate.recentRows().first()
        assertPaint(colors, row.badgePaint, "Bước $step: nhãn kết quả")
        description.forEach { text -> assertTrue(row.lines.any { text in it }, "Bước $step: mô tả ghi $text, đang là ${row.lines}") }
    }

    // ── AI Events ─────────────────────────────────────────────────────────────

    private fun apiEvents(step: Int): List<JsonObject> =
        EventResponseSpec.items(assertOk(EventApiClient(tokenOf()).use { it.list(EVENT_LIMIT) }, step, "API events"))

    /** Event của lượt, tìm theo mốc giờ và biển số (giả định nội dung event có biển); lượt không đọc được biển thì tìm theo khu vực. */
    protected fun eventsOf(pass: Pass, step: Int): List<JsonObject> {
        val scope = scopeOf(pass.area, pass)
        return apiEvents(step).filter { event ->
            (if (pass.unread) scope.owns(event) else scope.names(event.toString())) && EventResponseSpec.time(event)?.isBefore(pass.since) == false
        }
    }

    protected fun openEvents(step: Int) {
        navBar.clickMenu(NavBarPage.EVENTS_MENU_EN)
        assertTrue(events.waitForRows(), "Bước $step: danh sách AI Events hiện")
    }

    protected fun assertEvent(pass: Pass, step: Int, severity: String): JsonObject {
        assertTrue(vehicle.waitUntil(OPEN_LIMIT) { eventsOf(pass, step).isNotEmpty() }, "Bước $step: có event của lượt ${pass.plate}")
        val event = eventsOf(pass, step).first()
        assertEquals(severity, EventResponseSpec.severity(event), "Bước $step: mức event trên API")
        val title = EventResponseSpec.title(event) ?: blocked(step, "event trên API không có tên để tìm trong bảng")
        openEvents(step)
        assertTrue(events.waitForEvent(title), "Bước $step: bảng AI Events có event của lượt")
        val labels = events.labels(title)
        assertEquals(listOf(severity, "New"), listOf(labels?.severity, labels?.status), "Bước $step: mức và Status event")
        return event
    }

    protected fun scopeOf(area: Gate, pass: Pass) =
        PassScope(pass.plate.takeUnless { pass.unread }, pass.since, area.codes.toSet() + area.cameras.mapNotNull { it.name }, area.zone)

    /** Event mức Critical, High, Medium đến sau [before] và là của lượt. */
    protected fun ownEvents(before: EventBoard, scope: PassScope, step: Int): List<JsonObject> =
        before.arrivals(apiEvents(step)).filter(scope::owns)

    /** Mở AI Events rồi đọc tới khi event và 4 box đứng yên 5 giây, vì box có thể đổi sau danh sách. */
    protected fun eventBoard(step: Int): EventBoard {
        openEvents(step)
        var last: EventBoard? = null
        var changedAt = System.nanoTime()
        var nextRead = changedAt
        val settled = events.waitUntil(BOARD_LIMIT) {
            if (System.nanoTime() < nextRead) return@waitUntil false
            val board = readBoard(step)
            nextRead = System.nanoTime() + TimeUnit.SECONDS.toNanos(1)
            if (board != last) {
                last = board
                changedAt = System.nanoTime()
            }
            board != null && System.nanoTime() - changedAt >= TimeUnit.MILLISECONDS.toNanos(LIVE_LIMIT)
        }
        val board = last ?: blocked(step, "không đọc đủ 4 box ở AI Events")
        return if (settled) board else blocked(step, "event khác đến liên tục, 4 box ở AI Events không đứng yên")
    }

    private fun readBoard(step: Int): EventBoard? {
        val values = events.summaryValues()
        val counts = values.take(3).mapNotNull { it.replace(",", "").toIntOrNull() }
        val rate = events.falsePositiveRate(vietnamese = false) ?: return null
        val percent = rate.removeSuffix("%").toDoubleOrNull()
        if (values.size != 4 || counts.size != 3 || (percent == null && rate != DASH)) return null
        val listed = apiEvents(step)
        if (listed.any { EventResponseSpec.id(it) == null }) blocked(step, "API events có event không đọc được mã")
        val closed = EventApiClient(tokenOf()).use { api ->
            listOf(EventsPage.RESOLVED, EventsPage.FALSE_POSITIVE).map { status ->
                EventResponseSpec.list(assertOk(api.list(mapOf("status" to status, "limit" to 1)), step, "API events theo $status"))?.total
            }
        }
        return EventBoard(today, listed, events.rows().associate { it.id to it.values.joinToString(" ") }, counts, percent, closed)
    }

    /** Chỉ gọi khi lượt đã có trong nhật ký: lượt không có event trong danh sách, 4 box không tăng vì lượt này so với [before]. */
    protected fun assertNoEvent(before: EventBoard, scope: PassScope, step: Int) {
        vehicle.waitUntil(EVENT_WINDOW) { ownEvents(before, scope, step).isNotEmpty() }
        assertEquals(emptyList<String>(), ownEvents(before, scope, step).map(EventResponseSpec::id), "Bước $step: lượt đạt không có event")
        val change = before.changeTo(eventBoard(step), scope)
        assertEquals(emptyList<String>(), change.failures, "Bước $step: lượt đạt không hiện trong AI Events và không làm tăng 4 box")
        change.unclear.forEach { block("Bước $step $it") }
    }

    /** Event đến sau [before] mà không phải của lượt, cũng không ghi biển số [nextPlate] của lượt sau. */
    protected fun otherEvents(before: EventBoard, scope: PassScope, step: Int, nextPlate: String? = null): List<JsonObject> =
        before.arrivals(apiEvents(step))
            .filterNot { scope.owns(it) || (nextPlate != null && VehicleWhitelistSpec.mentions(it.toString(), nextPlate)) }

    /** Số chuông là của cả tài khoản, nên có event ngoài lượt thì không đo tiếp được. */
    protected fun requireNoOtherEvent(before: EventBoard, scope: PassScope, step: Int, nextPlate: String? = null) {
        val others = otherEvents(before, scope, step, nextPlate)
        if (others.isNotEmpty()) blocked(step, EventBoard.otherEventNote(others))
    }

    protected fun unreadBadge(step: Int): Int {
        val text = layout.bellBadgeText() ?: return 0
        return text.toIntOrNull() ?: blocked(step, "số chuông đang là $text, không đo được mức tăng 1")
    }

    protected fun returnToGate(area: Gate, step: Int) {
        navBar.clickMenu(VehicleAccessPage.TITLE_EN)
        vehicle.openTab(Tab.VERIFICATION)
        chooseZone(area, step)
        boxes(step)
    }

    protected companion object {
        const val WASHED = "Rửa sơ bộ đạt: phun đủ mặt trước, 2 bên, mặt sau"
        const val MISSED_SIDE = "Rửa sơ bộ bỏ phun 1 bên hông xe, vẫn phun mặt trước, bên còn lại, mặt sau"
        const val MISSED_BACK = "Rửa sơ bộ bỏ phun mặt sau xe, vẫn phun mặt trước, 2 bên"
        const val SPRAYED = "Phun khử trùng 65 giây"
        const val ISOLATED = "Ở khu cách ly 130 giây"
        const val OTHERS_STOPPED = "Trong lúc chạy TC, tạm dừng pipeline AI của các camera khác"
        const val FULL_PASS = "$WASHED; $SPRAYED; $ISOLATED. Xác nhận lúc xe rời khu cách ly"
        const val EVENT_WINDOW = 10_000L
        const val LIVE_LIMIT = 5_000L

        /** Số dòng của request nhật ký ở TCVEH_053, 055–057. */
        const val API_ROWS = 20
        private const val BOARD_LIMIT = 30_000L
        private const val LATE_WINDOW = 1_000L
        private const val DISINFECTION_CAMERA = 2
        private const val EVENT_LIMIT = 50
        private val CLOCK_SKEW: Elapsed = Elapsed.ofSeconds(10)
    }
}
